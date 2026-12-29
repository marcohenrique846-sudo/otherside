package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.world.StarAtlas.Place;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The Star Atlas's galaxy (1.49.0): a spiral galaxy in 3D (a warm bulge, four arms of blue-white stars with pink and violet
 * nebulae along them) turning slowly in the dark, seen from a camera that flies in when the atlas opens. The worlds one can go
 * to are planets on faint orbits; one's own world is marked. Drag to turn it, scroll to come closer; pointing at a planet shows
 * its name and what it is, and clicking it flies the camera into it and takes one there.
 * <p>1.57.0: a sealed world (the Sky Sanctuary) is dark, bound by a ring of gold with a padlock on it; clicking it opens the
 * seal's panel, which shows the Celestial Key and how many one carries, and a button that spends one to break the seal: the
 * padlock shakes, its shackle springs open, it falls away in pieces and a ring of gold light rolls out as the world lights up.
 * <p>1.71.0: the islands are little floating islands of blocks ({@link AtlasIslands}), and the atlas opens with an animation:
 * the book rises before the camera (eased, overshooting), its cover swings open about the spine (in perspective, the near
 * edge growing as it comes toward one), light and a little turning galaxy pour out of its pages, and the camera dives into
 * the page, the book swelling past the screen as the real galaxy shows; a click skips it.
 * <p>1.91.0: a button opens the book's leaves ({@link AtlasPagesScreen}); the worlds only the Radiant Atlas knows show as dark
 * shapes without a name in the Star Atlas; the Radiant Atlas opens with its own covers, of pearl and rose gold.
 * <p>1.73.0: the galaxy is seen from above ({@link AtlasView}): its spiral laid out below, the islands showing their tops.
 */
public class StarAtlasScreen extends Screen {

    private static final ResourceLocation GLOW = tex("glow");
    private static final ResourceLocation STAR = tex("star");

    /** The stars: x, y, z, size, r, g, b, twinkle phase. */
    private static final float[][] STARS;
    /** The nebulae: big faint glows. */
    private static final float[][] NEBULAE;

    static {
        RandomSource r = RandomSource.create(1490L);
        List<float[]> stars = new ArrayList<>();
        // the bulge: a warm ball of stars in the middle
        for (int n = 0; n < 420; n++) {
            float d = (float) Math.pow(r.nextFloat(), 1.8F) * 34.0F;
            float a = r.nextFloat() * Mth.TWO_PI;
            float b = (r.nextFloat() - 0.5F) * Mth.PI;
            stars.add(new float[]{Mth.cos(a) * Mth.cos(b) * d, Mth.sin(b) * d * 0.55F, Mth.sin(a) * Mth.cos(b) * d,
                    0.8F + r.nextFloat() * 1.4F, 1.0F, 0.85F + r.nextFloat() * 0.1F, 0.6F + r.nextFloat() * 0.2F, r.nextFloat() * 6.0F});
        }
        // four arms winding out of it
        for (int n = 0; n < 1700; n++) {
            int arm = n % 4;
            float t = r.nextFloat();
            float rad = 24.0F + t * 170.0F;
            float spread = (float) r.nextGaussian() * (0.12F + t * 0.18F);
            float a = (float) (arm * Math.PI / 2.0D + Math.log(rad / 24.0F) * 2.1D) + spread;
            float y = (float) r.nextGaussian() * (5.0F - t * 3.0F);
            float hot = r.nextFloat();
            float cr = hot < 0.15F ? 1.0F : 0.7F + r.nextFloat() * 0.2F;
            float cg = hot < 0.15F ? 0.75F : 0.8F + r.nextFloat() * 0.15F;
            float cb = hot < 0.15F ? 0.85F : 1.0F;
            stars.add(new float[]{Mth.cos(a) * rad, y, Mth.sin(a) * rad, 0.5F + r.nextFloat() * (1.6F - t), cr, cg, cb, r.nextFloat() * 6.0F});
        }
        // a thin haze of stars all round, out of the disc
        for (int n = 0; n < 260; n++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            float rad = 30.0F + r.nextFloat() * 220.0F;
            stars.add(new float[]{Mth.cos(a) * rad, (float) r.nextGaussian() * 40.0F, Mth.sin(a) * rad, 0.4F + r.nextFloat() * 0.6F,
                    0.9F, 0.9F, 1.0F, r.nextFloat() * 6.0F});
        }
        STARS = stars.toArray(new float[0][]);
        List<float[]> nebulae = new ArrayList<>();
        nebulae.add(new float[]{0.0F, 0.0F, 0.0F, 70.0F, 1.0F, 0.75F, 0.45F, 0.35F});
        for (int n = 0; n < 90; n++) {
            int arm = n % 4;
            float t = 0.1F + r.nextFloat() * 0.85F;
            float rad = 24.0F + t * 170.0F;
            float a = (float) (arm * Math.PI / 2.0D + Math.log(rad / 24.0F) * 2.1D) + (float) r.nextGaussian() * 0.12F;
            boolean pink = r.nextFloat() < 0.35F;
            nebulae.add(new float[]{Mth.cos(a) * rad, (float) r.nextGaussian() * 2.0F, Mth.sin(a) * rad, 16.0F + r.nextFloat() * 26.0F,
                    pink ? 1.0F : 0.45F, pink ? 0.35F : 0.4F, pink ? 0.7F : 1.0F, 0.07F + r.nextFloat() * 0.06F});
        }
        NEBULAE = nebulae.toArray(new float[0][]);
    }

    private int ticks;
    private float yaw = 35.0F;
    private float pitch = AtlasView.PITCH;
    private float distance = 900.0F;
    private float distanceBefore = 900.0F;
    private float target = AtlasView.DISTANCE;
    private boolean dragging;
    @Nullable
    private Place hovered;
    @Nullable
    private Place chosen;
    private int flying;
    @Nullable
    private final Place here;
    /** The sealed place whose panel is open (null: none). */
    @Nullable
    private Place panel;
    private int panelTicks;
    @Nullable
    private Button unsealButton;
    @Nullable
    private Button cancelButton;
    /** The place being unsealed and how far its animation is (ticks; -1: none). */
    @Nullable
    private Place unsealing;
    private int unsealTicks = -1;
    /** The padlock's pieces flying off: x, y, vx, vy, spin, size. */
    private final List<float[]> shards = new ArrayList<>();
    public static final int UNSEAL_TICKS = 34;
    /** 1.71.0: the opening animation (ticks): the book rises, its cover opens, the camera dives in; then the galaxy. */
    public static final int INTRO_OPEN = 9;
    public static final int INTRO_DIVE = 23;
    public static final int INTRO = 38;
    private int intro;
    /** 1.91.0: whether it is the Radiant Atlas that was opened. */
    private final boolean radiant;
    private final Button leavesButton;

    public StarAtlasScreen() {
        this(Minecraft.getInstance().player != null && StarAtlas.isRadiant(StarAtlas.held(Minecraft.getInstance().player)));
    }

    public StarAtlasScreen(boolean radiant) {
        super(Component.translatable(radiant ? "item.otherside.radiant_atlas" : "item.otherside.star_atlas"));
        this.radiant = radiant;
        this.leavesButton = com.marco.otherside.client.gui.MotionButton.builder(Component.translatable("atlas.otherside.leaves"),
                b -> Minecraft.getInstance().setScreen(new AtlasPagesScreen(this, radiant))).bounds(0, 0, 100, 18).build();
        Minecraft mc = Minecraft.getInstance();
        this.here = mc.level != null ? Place.of(mc.level.dimension()) : null;
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/star_atlas/" + name + ".png");
    }

    private static ResourceLocation planet(Place p) {
        return tex("planet_" + p.id());
    }

    @Override
    protected void init() {
        if (this.ticks == 0) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.0F));
        }
        this.unsealButton = null;
        this.cancelButton = null;
        this.leavesButton.setPosition(this.width - 108, 7);
        this.leavesButton.setFocused(false);
        if (this.panel != null) {
            this.addPanelButtons();
        }
    }

    /** Opened for this player (the unsealed places are always open). */
    public static boolean isOpen(Place place) {
        return !place.sealed && !place.radiant || (StarAtlas.clientOpened & 1 << place.ordinal()) != 0;
    }

    /** 1.91.0: a world whose leaf is still stuck shut (only the Radiant Atlas shows it). */
    private static boolean unknown(Place place) {
        return place.radiant && !isOpen(place);
    }

    /** How many of the key that opens {@code place} the player carries. */
    private static int keys(Place place) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 0;
        }
        int n = 0;
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (place.key() != null && inventory.getItem(i).is(place.key())) {
                n += inventory.getItem(i).getCount();
            }
        }
        return n;
    }

    private int panelX() {
        return this.width / 2 - 130;
    }

    private int panelY() {
        return this.height - 118;
    }

    /** Skips the opening animation (a click does too; the older demos). */
    public void skipIntro() {
        this.intro = INTRO;
    }

    /** Whether the opening animation is over. */
    public boolean introDone() {
        return this.intro >= INTRO;
    }

    /** Demo only: opens a sealed place's panel. */
    public void demoOpenPanel(Place place) {
        this.openPanel(place);
    }

    private void openPanel(Place place) {
        this.panel = place;
        this.panelTicks = 0;
        this.addPanelButtons();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHAIN_PLACE, 1.0F, 0.8F));
    }

    private void addPanelButtons() {
        int x = this.panelX();
        int y = this.panelY();
        this.unsealButton = this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(Component.translatable("atlas.otherside.seal.unlock"), b -> {
            if (this.panel != null && keys(this.panel) > 0) {
                PacketDistributor.sendToServer(new StarAtlas.Unseal(this.panel.ordinal()));
                b.active = false;
            }
        }).bounds(x + 20, y + 74, 104, 20).build());
        this.cancelButton = this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(Component.translatable("atlas.otherside.seal.cancel"), b -> this.closePanel())
                .bounds(x + 136, y + 74, 104, 20).build());
        this.unsealButton.active = this.panel != null && keys(this.panel) > 0;
    }

    private void closePanel() {
        this.panel = null;
        if (this.unsealButton != null) {
            this.removeWidget(this.unsealButton);
        }
        if (this.cancelButton != null) {
            this.removeWidget(this.cancelButton);
        }
        this.unsealButton = null;
        this.cancelButton = null;
    }

    /** The server opened {@code index}: break its seal. */
    public void onUnsealed(int index) {
        if (index < 0 || index >= Place.values().length) {
            return;
        }
        this.closePanel();
        this.unsealing = Place.values()[index];
        this.unsealTicks = 0;
        this.shards.clear();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VAULT_INSERT_ITEM, 1.0F, 1.0F));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.ticks++;
        this.panelTicks++;
        if (this.intro < INTRO) {
            this.intro++;
            if (this.intro == INTRO_OPEN) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.8F, 1.0F));
            }
            if (this.intro == INTRO_DIVE) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 0.9F));
            }
        }
        if (this.unsealButton != null) {
            this.unsealButton.active = this.unsealButton.active && keys(this.panel) > 0;
        }
        if (this.unsealTicks >= 0) {
            this.unsealTicks++;
            if (this.unsealTicks == UNSEAL_TICKS / 3) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VAULT_OPEN_SHUTTER, 1.2F, 1.0F));
            }
            if (this.unsealTicks == UNSEAL_TICKS / 2) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4F, 1.0F));
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHAIN_BREAK, 1.0F, 1.0F));
            }
            if (this.unsealTicks > UNSEAL_TICKS) {
                this.unsealTicks = -1;
                this.unsealing = null;
            }
        }
        for (float[] sh : this.shards) {
            sh[0] += sh[2];
            sh[1] += sh[3];
            sh[3] += 0.35F;
            sh[4] += 0.2F;
        }
        this.shards.removeIf(sh -> sh[1] > this.height + 20);
        this.distanceBefore = this.distance;
        if (this.chosen != null) {
            this.flying++;
            if (this.flying == 26) {
                PacketDistributor.sendToServer(new StarAtlas.Travel(this.chosen.ordinal()));
                this.onClose();
                return;
            }
            this.distance += (40.0F - this.distance) * 0.16F;
        } else if (this.intro >= INTRO_DIVE + 6) {
            // flies in when it opens (once the camera has dived into the book), eased to a stop
            this.distance += (this.target - this.distance) * 0.12F;
            if (!this.dragging) {
                this.yaw += 0.12F;
            }
        }
    }

    /** Where the camera looks at: the galaxy's middle, or the chosen planet while it flies in. */
    private float[] focus(float partial) {
        if (this.chosen == null) {
            return new float[]{0.0F, 0.0F, 0.0F};
        }
        float k = Mth.clamp((this.flying + partial) / 14.0F, 0.0F, 1.0F);
        k = k * k * (3.0F - 2.0F * k);
        return new float[]{this.chosen.x * k, this.chosen.y * k, this.chosen.z * k};
    }

    /** Screen x, y and the scale at a point of the galaxy, or null behind the camera. */
    @Nullable
    private float[] project(float x, float y, float z, float[] f, float dist) {
        return AtlasView.project(x - f[0], y - f[1], z - f[2], this.yaw, this.pitch, dist, this.width, this.height);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xFF020309, 0xFF0B0716);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        graphics.flush();
        float dist = Mth.lerp(partial, this.distanceBefore, this.distance);
        float[] f = this.focus(partial);
        float time = this.ticks + partial;
        Matrix4f m = graphics.pose().last().pose();
        float introT = Math.min(INTRO, this.intro + partial);
        // the galaxy shows as the camera dives into the book (faint while still far, then as it flies in)
        float shown = Mth.clamp((introT - INTRO_DIVE - 3.0F) / 9.0F, 0.0F, 1.0F);
        float fade = Math.max(Mth.clamp((900.0F - dist) / 300.0F, 0.0F, 1.0F), 0.6F) * shown;

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        // the nebulae, then the stars (light adds up, so in any order)
        RenderSystem.setShaderTexture(0, GLOW);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] n : NEBULAE) {
            float[] p = this.project(n[0], n[1], n[2], f, dist);
            if (p != null) {
                quad(buf, m, p[0], p[1], n[3] * p[2], n[4], n[5], n[6], n[7] * fade);
            }
        }
        // the orbits of the worlds round the middle, as faint dotted rings
        for (Place pl : StarAtlas.shown()) {
            float rad = Mth.sqrt(pl.x * pl.x + pl.z * pl.z);
            for (int k = 0; k < 90; k++) {
                float a = k * Mth.TWO_PI / 90.0F;
                float[] p = this.project(Mth.cos(a) * rad, pl.y, Mth.sin(a) * rad, f, dist);
                if (p != null) {
                    quad(buf, m, p[0], p[1], 1.6F * p[2], red(pl.color), green(pl.color), blue(pl.color), (unknown(pl) ? 0.08F : 0.22F) * fade);
                }
            }
        }
        draw(buf);
        RenderSystem.setShaderTexture(0, STAR);
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] s : STARS) {
            float[] p = this.project(s[0], s[1], s[2], f, dist);
            if (p != null) {
                float tw = 0.75F + 0.25F * Mth.sin(time * 0.15F + s[7]);
                float size = Math.max(1.2F, s[3] * 2.4F * p[2]);
                quad(buf, m, p[0], p[1], size, s[4], s[5], s[6], tw * fade);
            }
        }
        draw(buf);

        // the worlds, far first
        List<float[]> planets = new ArrayList<>();
        this.hovered = null;
        float best = Float.MAX_VALUE;
        for (Place pl : StarAtlas.shown()) {
            float bob = Mth.sin(time * 0.05F + pl.ordinal()) * 1.5F;
            float[] p = this.project(pl.x, pl.y + bob, pl.z, f, dist);
            if (p == null) {
                continue;
            }
            float rad = pl.size * p[2];
            float dx = mouseX - p[0];
            float dy = mouseY - p[1];
            float d2 = dx * dx + dy * dy;
            if (this.chosen == null && this.intro >= INTRO && d2 < Math.max(rad * rad * 1.6F, 100.0F) && d2 < best) {
                best = d2;
                this.hovered = pl;
            }
            planets.add(new float[]{pl.ordinal(), p[0], p[1], rad, p[3], bob});
        }
        planets.sort(Comparator.comparingDouble(p -> -p[4]));
        for (float[] p : planets) {
            Place pl = Place.values()[(int) p[0]];
            float rad = p[3];
            boolean lit = pl == this.hovered || pl == this.chosen;
            float pulse = 0.5F + 0.5F * Mth.sin(time * 0.2F);
            // its halo
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.setShaderTexture(0, GLOW);
            buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            quad(buf, m, p[1], p[2], rad * (lit ? 4.2F : 3.0F), red(pl.color), green(pl.color), blue(pl.color), (lit ? 0.75F : 0.45F) * (unknown(pl) ? 0.35F : 1.0F) * fade);
            if (pl == this.here) {
                // where one is: a ring pulsing round it
                for (int k = 0; k < 40; k++) {
                    float a = k * Mth.TWO_PI / 40.0F + time * 0.02F;
                    float rr = rad * (1.7F + 0.15F * pulse);
                    quad(buf, m, p[1] + Mth.cos(a) * rr, p[2] + Mth.sin(a) * rr * 0.9F, Math.max(2.0F, rad * 0.25F), 1.0F, 1.0F, 1.0F, 0.6F * fade);
                }
            }
            if (pl == Place.VOID_CASTLE) {
                // the castle's world: a tilted ring of square clouds wheeling round it
                for (int k = 0; k < 28; k++) {
                    float a = k * Mth.TWO_PI / 28.0F + time * 0.03F;
                    quad(buf, m, p[1] + Mth.cos(a) * rad * 2.0F, p[2] + Mth.sin(a) * rad * 0.55F, Math.max(2.0F, rad * 0.35F), 0.8F, 0.7F, 1.0F, 0.5F * fade);
                }
            }
            if (!isOpen(pl) && !pl.radiant || pl == this.unsealing) {
                // the seal: a ring of gold bound round it, turning slowly (it rolls out and fades as it breaks)
                float burst = pl == this.unsealing && this.unsealTicks >= 0
                        ? Mth.clamp((this.unsealTicks + partial - UNSEAL_TICKS / 2.0F) / 14.0F, 0.0F, 1.0F) : 0.0F;
                for (int k = 0; k < 36; k++) {
                    float a = k * Mth.TWO_PI / 36.0F - time * 0.015F;
                    float rr = rad * (1.45F + burst * 3.0F);
                    quad(buf, m, p[1] + Mth.cos(a) * rr, p[2] + Mth.sin(a) * rr * 0.35F, Math.max(2.0F, rad * 0.2F),
                            1.0F, 0.82F, 0.35F, 0.7F * fade * (1.0F - burst));
                }
            }
            draw(buf);
            // its body
            RenderSystem.defaultBlendFunc();
            float lightUp = isOpen(pl) ? 1.0F : pl.radiant ? 0.1F : 0.3F;
            if (pl == this.unsealing && this.unsealTicks >= 0) {
                float k = Mth.clamp((this.unsealTicks + partial - UNSEAL_TICKS / 2.0F) / 10.0F, 0.0F, 1.0F);
                lightUp = Mth.lerp(k * k * (3.0F - 2.0F * k), 0.3F, 1.0F);
            }
            if (AtlasIslands.isIsland(pl)) {
                // 1.71.0: an island world is a little floating island of blocks, turning slowly
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                RenderSystem.disableCull();
                buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                AtlasIslands.draw(buf, m, (x, y, z) -> this.project(x, y, z, f, dist), pl, pl.x, pl.y + p[5], pl.z, pl.size * 1.7F,
                        time * 0.012F + pl.ordinal() * 1.7F, lightUp, fade);
                draw(buf);
                RenderSystem.enableCull();
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                continue;
            }
            RenderSystem.setShaderTexture(0, planet(pl));
            buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            // (1.69.0: the blue kept at most 1; at 1.05 it overflowed the colour's byte, leaving the planets almost without blue,
            // which made the Overworld look yellow-green)
            quad(buf, m, p[1], p[2], rad * 2.0F, lightUp, lightUp, Math.min(1.0F, lightUp * 1.05F), fade);
            draw(buf);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();

        // names under the worlds, and what the pointed one is
        for (float[] p : planets) {
            Place pl = Place.values()[(int) p[0]];
            boolean lit = pl == this.hovered;
            int alpha = (int) (fade * (lit ? 255 : 170)) << 24;
            if (alpha >>> 24 > 8) {
                graphics.drawCenteredString(this.font, Component.translatable(unknown(pl) ? "atlas.otherside.unknown" : "atlas.otherside.place." + pl.id()), (int) p[1], (int) (p[2] + p[3] + 6),
                        (lit ? 0xFFFFFF : pl.color & 0xFFFFFF) | alpha);
            }
        }
        for (float[] p : planets) {
            Place pl = Place.values()[(int) p[0]];
            if (!isOpen(pl) && !pl.radiant || pl == this.unsealing) {
                this.drawPadlock(graphics, pl, p[1], p[2], p[3], time, partial, fade);
            }
        }
        this.drawShards(graphics, partial);
        if (this.intro < INTRO) {
            this.drawIntro(graphics, introT, time);
        }
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xE0D6FF);
        graphics.drawCenteredString(this.font, Component.translatable("atlas.otherside.hint"), this.width / 2, this.height - 16, 0x8A80A8);
        if (this.leavesShown()) {
            this.leavesButton.render(graphics, mouseX, mouseY, partial);
        }
        if (this.panel != null) {
            // (on a layer above the names drawn so far, which would show through it)
            graphics.flush();
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 400.0F);
            this.drawPanel(graphics, partial, mouseX, mouseY);
            graphics.pose().popPose();
        }
        if (this.hovered != null && this.chosen == null && this.panel == null) {
            List<Component> lines = new ArrayList<>();
            String about = unknown(this.hovered) ? "atlas.otherside.unknown" : "atlas.otherside.place." + this.hovered.id();
            lines.add(Component.translatable(about).withColor(this.hovered.color));
            lines.add(Component.translatable(about + ".desc").withColor(0xB8B0D0));
            if (unknown(this.hovered)) {
                lines.add(Component.translatable("atlas.otherside.unknown.hint").withColor(0xFF9BE0));
            } else if (!isOpen(this.hovered)) {
                lines.add(Component.translatable("atlas.otherside.sealed", this.hovered.key().getDescription()).withColor(0xFFC04A));
            } else {
                lines.add(this.hovered == this.here ? Component.translatable("atlas.otherside.here").withColor(0xFFE08A)
                        : Component.translatable("atlas.otherside.go").withColor(0x8AF0FF));
            }
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
        if (this.chosen != null) {
            // a flash as one goes
            float k = Mth.clamp((this.flying + partial - 14.0F) / 12.0F, 0.0F, 1.0F);
            int a = (int) (k * k * 255.0F);
            graphics.fill(0, 0, this.width, this.height, a << 24 | 0xEAF4FF);
        }
    }

    private boolean leavesShown() {
        return this.intro >= INTRO && this.panel == null && this.chosen == null;
    }

    /**
     * The padlock on a sealed world: gold, its shackle over it. While it is being broken it shakes (anticipation), its shackle
     * springs up past open and settles, then the lock bursts into pieces.
     */
    private void drawPadlock(GuiGraphics graphics, Place pl, float x, float y, float rad, float time, float partial, float fade) {
        float t = pl == this.unsealing && this.unsealTicks >= 0 ? this.unsealTicks + partial : -1.0F;
        float burstAt = UNSEAL_TICKS / 2.0F;
        if (t >= burstAt) {
            if (this.shards.isEmpty() && t < burstAt + 2.0F) {
                RandomSource r = RandomSource.create();
                for (int i = 0; i < 14; i++) {
                    float a = r.nextFloat() * Mth.TWO_PI;
                    float v = 2.0F + r.nextFloat() * 4.0F;
                    this.shards.add(new float[]{x, y, Mth.cos(a) * v, Mth.sin(a) * v - 3.0F, r.nextFloat() * 6.0F, 2.0F + r.nextFloat() * 3.0F});
                }
            }
            return;
        }
        float w = Math.max(8.0F, rad * 0.62F);
        float h = w * 0.78F;
        float shake = 0.0F;
        float lift = 0.0F;
        if (t >= 0.0F) {
            // shakes harder and harder, then the shackle springs open (out past, back a little)
            float shakeK = Mth.clamp(t / (UNSEAL_TICKS / 3.0F), 0.0F, 1.0F);
            shake = Mth.sin(t * 2.6F) * 2.2F * shakeK;
            float open = Mth.clamp((t - UNSEAL_TICKS / 3.0F) / 4.0F, 0.0F, 1.0F) - 1.0F;
            lift = (open * open * (2.9F * open + 1.9F) + 1.0F) * h * 0.45F;
        } else {
            shake = Mth.sin(time * 0.1F) * 0.4F;
        }
        int alpha = (int) (fade * 255.0F) << 24;
        int gold = alpha | 0xE8B83A;
        int dark = alpha | 0x7A5410;
        int bx0 = Math.round(x - w / 2.0F + shake);
        y += rad * 0.55F; // hung on the front of the planet, low, so the planet shows above it
        int by0 = Math.round(y - h / 2.0F + h * 0.25F);
        int bx1 = Math.round(x + w / 2.0F + shake);
        int by1 = Math.round(y + h / 2.0F + h * 0.25F);
        // the shackle: an arch of three bars over the body
        int sw = Math.max(2, Math.round(w * 0.14F));
        int sx0 = Math.round(x - w * 0.32F + shake);
        int sx1 = Math.round(x + w * 0.32F + shake);
        int sTop = Math.round(by0 - h * 0.6F - lift);
        graphics.fill(sx0, sTop, sx0 + sw, by0 + Math.round(lift > 0.5F ? -lift + h * 0.25F : 0), gold);
        graphics.fill(sx1 - sw, sTop, sx1, by0, gold);
        graphics.fill(sx0, sTop, sx1, sTop + sw, gold);
        // the body, rimmed darker, with its keyhole
        graphics.fill(bx0 - 1, by0 - 1, bx1 + 1, by1 + 1, dark);
        graphics.fill(bx0, by0, bx1, by1, gold);
        int kx = Math.round(x + shake);
        int ky = Math.round(y + h * 0.18F);
        int kr = Math.max(1, Math.round(w * 0.09F));
        graphics.fill(kx - kr, ky - kr, kx + kr, ky + kr, alpha | 0x2A1A06);
        graphics.fill(kx - Math.max(1, kr / 2), ky, kx + Math.max(1, kr / 2), ky + kr * 3, alpha | 0x2A1A06);
    }

    private void drawShards(GuiGraphics graphics, float partial) {
        for (float[] sh : this.shards) {
            int x = Math.round(sh[0] + sh[2] * partial);
            int y = Math.round(sh[1] + sh[3] * partial);
            int r = Math.round(sh[5]);
            graphics.fill(x - r, y - r, x + r, y + r, 0xFFE8B83A);
            graphics.fill(x - r + 1, y - r + 1, x + r - 1, y + r - 1, 0xFFFFE08A);
        }
    }

    /** The seal's panel: what it is, the key it asks for, how many one carries. Slides up as it opens. */
    private void drawPanel(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        Place pl = this.panel;
        float k = Mth.clamp((this.panelTicks + partial) / 6.0F, 0.0F, 1.0F);
        k = 1.0F - (1.0F - k) * (1.0F - k);
        int x = this.panelX();
        int y = this.panelY() + Math.round((1.0F - k) * 30.0F);
        int w = 260;
        int h = 102;
        int a = (int) (k * 230.0F) << 24;
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, a | 0xC89A2E);
        graphics.fill(x, y, x + w, y + h, a | 0x0E0A1C);
        graphics.fill(x, y, x + w, y + 16, a | 0x241A3A);
        graphics.drawCenteredString(this.font, Component.translatable("atlas.otherside.seal.title",
                Component.translatable("atlas.otherside.place." + pl.id())), x + w / 2, y + 4, 0xFFD46B);
        // the key it asks for, gently turning to catch the light
        graphics.pose().pushPose();
        float bob = Mth.sin((this.ticks + partial) * 0.15F) * 1.5F;
        graphics.pose().translate(x + 14.0F, y + 26.0F + bob, 0.0F);
        graphics.pose().scale(2.0F, 2.0F, 1.0F);
        graphics.renderItem(new net.minecraft.world.item.ItemStack(pl.key()), 0, 0);
        graphics.pose().popPose();
        int keys = keys(pl);
        graphics.drawWordWrap(this.font, Component.translatable("atlas.otherside.seal.text", pl.key().getDescription()), x + 54, y + 24, w - 64, 0xD8D0F0);
        graphics.drawString(this.font, Component.translatable("atlas.otherside.seal.keys", pl.key().getDescription(), keys), x + 54, y + 56,
                keys > 0 ? 0x8AF0A0 : 0xFF7A7A);
        // (the screen draws its widgets first, under the galaxy: again on top of the panel)
        if (this.unsealButton != null) {
            this.unsealButton.render(graphics, mouseX, mouseY, partial);
        }
        if (this.cancelButton != null) {
            this.cancelButton.render(graphics, mouseX, mouseY, partial);
        }
    }

    private static void quad(BufferBuilder buf, Matrix4f m, float x, float y, float size, float r, float g, float b, float a) {
        float h = size / 2.0F;
        buf.addVertex(m, x - h, y - h, 0.0F).setUv(0.0F, 0.0F).setColor(r, g, b, a);
        buf.addVertex(m, x - h, y + h, 0.0F).setUv(0.0F, 1.0F).setColor(r, g, b, a);
        buf.addVertex(m, x + h, y + h, 0.0F).setUv(1.0F, 1.0F).setColor(r, g, b, a);
        buf.addVertex(m, x + h, y - h, 0.0F).setUv(1.0F, 0.0F).setColor(r, g, b, a);
    }

    private static void draw(BufferBuilder buf) {
        var mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private static float red(int c) {
        return (c >> 16 & 255) / 255.0F;
    }

    private static float green(int c) {
        return (c >> 8 & 255) / 255.0F;
    }

    private static float blue(int c) {
        return (c & 255) / 255.0F;
    }

    private static float easeOutBack(float k) {
        float t = k - 1.0F;
        return 1.0F + 2.7F * t * t * t + 1.7F * t * t;
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    /**
     * The opening animation at {@code t} ticks: the atlas (navy, trimmed with gold, a star on its cover) rises into view,
     * its cover swings open about the spine, light and a little galaxy pour out of its pages, and the camera dives into the
     * right-hand page (the book swells past the screen and fades as the galaxy shows), with a flash as it goes through.
     */
    private void drawIntro(GuiGraphics graphics, float t, float time) {
        graphics.flush();
        Matrix4f m = graphics.pose().last().pose();
        // its covers: navy and gold, or the Radiant Atlas's pearl and rose gold
        int cover = this.radiant ? 0xE9DCEB : 0x1E2C5E;
        int back = this.radiant ? 0xCDB4D6 : 0x18234A;
        int trim = this.radiant ? 0xD98F8A : 0xE8B83A;
        int paper = this.radiant ? 0xFBF5FA : 0xF2E8CC;
        int edge = this.radiant ? 0xD8C6DC : 0xD8CBA8;
        int inner = this.radiant ? 0xF4EAF6 : 0xEFE4C6;
        int night0 = this.radiant ? 0x1C0E3A : 0x0B0E24;
        float h = this.height * 0.46F;
        float w = h * 0.74F;
        float rise = easeOutBack(Mth.clamp(t / INTRO_OPEN, 0.0F, 1.0F));
        float open = smooth((t - INTRO_OPEN) / (INTRO_DIVE - INTRO_OPEN - 2.0F));
        float dive = Mth.clamp((t - INTRO_DIVE) / (INTRO - INTRO_DIVE), 0.0F, 1.0F);
        float zoom = 1.0F + 16.0F * dive * dive * dive;
        float alpha = 1.0F - smooth((dive - 0.45F) / 0.4F);
        // the spine: left of the middle while shut (the closed book is centred), in the middle once open
        float spineX = this.width / 2.0F - w / 2.0F * (1.0F - open);
        float cy = this.height / 2.0F + (1.0F - rise) * this.height * 0.75F + Mth.sin(time * 0.2F) * 1.5F * (1.0F - dive);
        // anticipation: a small shudder as the cover is about to open
        float pre = Mth.clamp((t - (INTRO_OPEN - 3.0F)) / 3.0F, 0.0F, 1.0F) * (1.0F - Mth.clamp(open * 4.0F, 0.0F, 1.0F));
        spineX += Mth.sin(t * 3.1F) * 1.5F * pre;
        float ox = spineX + w / 2.0F;
        float oy = cy;
        float[] xs = new float[4];
        float[] ys = new float[4];

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float hh = h / 2.0F;
        // the back cover and the pages' block (its edge a little darker)
        this.rect(buf, m, spineX - 1.0F, cy - hh - 3.0F, spineX + w + 3.0F, cy + hh + 3.0F, ox, oy, zoom, back, alpha);
        this.rect(buf, m, spineX + 1.0F, cy - hh + 1.0F, spineX + w, cy + hh - 1.0F, ox, oy, zoom, edge, alpha);
        this.rect(buf, m, spineX + 1.0F, cy - hh + 1.0F, spineX + w - 3.0F, cy + hh - 1.0F, ox, oy, zoom, paper, alpha);
        // as it opens, the right page darkens into a night sky (its galaxy shows on it)
        float night = smooth((t - INTRO_OPEN - 4.0F) / 8.0F);
        this.rect(buf, m, spineX + 6.0F, cy - hh + 6.0F, spineX + w - 8.0F, cy + hh - 6.0F, ox, oy, zoom, night0, night * alpha);
        // the front cover, swung about the spine by up to half a turn; its free edge comes toward one (grows) on the way
        float angle = open * Mth.PI;
        float near = 1.0F + Mth.sin(angle) * 0.32F;
        float edgeX = spineX + (w + 3.0F) * Mth.cos(angle) * near;
        float edgeH = (hh + 3.0F) * near;
        xs[0] = spineX;
        ys[0] = cy - hh - 3.0F;
        xs[1] = edgeX;
        ys[1] = cy - edgeH;
        xs[2] = edgeX;
        ys[2] = cy + edgeH;
        xs[3] = spineX;
        ys[3] = cy + hh + 3.0F;
        boolean outside = Mth.cos(angle) > 0.0F;
        this.poly(buf, m, xs, ys, 0.0F, 0.0F, 1.0F, 1.0F, ox, oy, zoom, outside ? cover : back, alpha);
        if (outside) {
            // its gold frame
            this.poly(buf, m, xs, ys, 0.08F, 0.06F, 0.92F, 0.94F, ox, oy, zoom, trim, alpha);
            this.poly(buf, m, xs, ys, 0.11F, 0.085F, 0.89F, 0.915F, ox, oy, zoom, cover, alpha);
        } else {
            // the inside: the first page, glued to the cover
            this.poly(buf, m, xs, ys, 0.04F, 0.03F, 0.96F, 0.97F, ox, oy, zoom, inner, alpha);
        }
        draw(buf);

        // light: the star on the cover, the glow out of the pages and a little galaxy turning in them (light adds up)
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, GLOW);
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float pageX = spineX + w / 2.0F;
        float shine = open * open;
        float[] c = this.zoomed(pageX, cy, ox, oy, zoom);
        quad(buf, m, c[0], c[1], w * 2.2F * (0.6F + 0.4F * shine) * zoom, 0.45F, 0.75F, 1.0F, 0.28F * shine * alpha);
        quad(buf, m, c[0], c[1], w * 0.5F * zoom, 1.0F, 0.9F, 0.75F, 0.3F * shine * alpha);
        float[] star = this.bilinear(xs, ys, 0.5F, 0.42F);
        float[] sc = this.zoomed(star[0], star[1], ox, oy, zoom);
        if (outside) {
            quad(buf, m, sc[0], sc[1], w * 0.55F * zoom * (0.9F + 0.1F * Mth.sin(time * 0.3F)), this.radiant ? 0.4F : 1.0F, 0.8F,
                    this.radiant ? 1.0F : 0.35F, 0.8F * alpha);
        }
        draw(buf);
        RenderSystem.setShaderTexture(0, STAR);
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        if (outside) {
            quad(buf, m, sc[0], sc[1], w * 0.3F * zoom, this.radiant ? 0.55F : 1.0F, this.radiant ? 0.95F : 0.85F, this.radiant ? 1.0F : 0.45F, alpha);
        }
        // the page's galaxy: two arms of stars winding out of a warm middle, turning
        float spin = time * 0.05F;
        float galaxyA = shine * alpha;
        for (int n = 0; n < 90; n++) {
            float k = n / 90.0F;
            float rad = (0.06F + k * 0.4F) * w;
            float a = (n % 2) * Mth.PI + Mth.sqrt(k) * 4.2F + spin;
            float[] p = this.zoomed(pageX + Mth.cos(a) * rad, cy + Mth.sin(a) * rad * 0.62F, ox, oy, zoom);
            float tw = 0.7F + 0.3F * Mth.sin(time * 0.3F + n);
            quad(buf, m, p[0], p[1], Math.max(2.0F, (7.0F - k * 4.0F) * zoom), 0.75F + 0.25F * (1.0F - k), 0.85F, 1.0F, tw * galaxyA);
        }
        draw(buf);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        // the flash as the camera goes through the page
        float flash = Mth.clamp(1.0F - Math.abs(dive - 0.5F) / 0.22F, 0.0F, 1.0F);
        if (flash > 0.0F) {
            graphics.fill(0, 0, this.width, this.height, (int) (flash * flash * 200.0F) << 24 | 0xDDF6FF);
        }
    }

    private float[] zoomed(float x, float y, float ox, float oy, float zoom) {
        return new float[]{ox + (x - ox) * zoom, oy + (y - oy) * zoom};
    }

    /** The point at {@code u, v} (0..1) of the quad {@code xs, ys} (top-left, top-right, bottom-right, bottom-left). */
    private float[] bilinear(float[] xs, float[] ys, float u, float v) {
        float tx = Mth.lerp(u, xs[0], xs[1]);
        float ty = Mth.lerp(u, ys[0], ys[1]);
        float bx = Mth.lerp(u, xs[3], xs[2]);
        float by = Mth.lerp(u, ys[3], ys[2]);
        return new float[]{Mth.lerp(v, tx, bx), Mth.lerp(v, ty, by)};
    }

    /** The part {@code u0..u1, v0..v1} of the quad {@code xs, ys}, filled with {@code color}. */
    private void poly(BufferBuilder buf, Matrix4f m, float[] xs, float[] ys, float u0, float v0, float u1, float v1, float ox, float oy,
                      float zoom, int color, float alpha) {
        float[][] corners = {this.bilinear(xs, ys, u0, v0), this.bilinear(xs, ys, u1, v0), this.bilinear(xs, ys, u1, v1),
                this.bilinear(xs, ys, u0, v1)};
        for (float[] p : corners) {
            float[] z = this.zoomed(p[0], p[1], ox, oy, zoom);
            buf.addVertex(m, z[0], z[1], 0.0F).setColor(red(color), green(color), blue(color), alpha);
        }
    }

    private void rect(BufferBuilder buf, Matrix4f m, float x0, float y0, float x1, float y1, float ox, float oy, float zoom, int color,
                      float alpha) {
        this.poly(buf, m, new float[]{x0, x1, x1, x0}, new float[]{y0, y0, y1, y1}, 0.0F, 0.0F, 1.0F, 1.0F, ox, oy, zoom, color, alpha);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.intro < INTRO) {
            // a click skips the opening
            this.intro = INTRO;
            return true;
        }
        if (this.panel != null) {
            if (super.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            boolean inside = mouseX >= this.panelX() && mouseX < this.panelX() + 260 && mouseY >= this.panelY() && mouseY < this.panelY() + 102;
            if (!inside) {
                this.closePanel();
            }
            return true;
        }
        if (this.leavesShown() && this.leavesButton.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && this.hovered != null && this.chosen == null && this.unsealTicks < 0) {
            if (unknown(this.hovered)) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F, 1.0F));
                return true;
            }
            if (!isOpen(this.hovered)) {
                this.openPanel(this.hovered);
                return true;
            }
            if (this.hovered == this.here) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F, 1.0F));
                return true;
            }
            this.chosen = this.hovered;
            this.flying = 0;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 1.4F, 0.8F));
            return true;
        }
        this.dragging = button == 0;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.chosen == null) {
            this.yaw -= (float) dragX * 0.5F;
            this.pitch = Mth.clamp(this.pitch + (float) dragY * 0.4F, AtlasView.PITCH_MIN, AtlasView.PITCH_MAX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.chosen == null) {
            this.target = Mth.clamp(this.target * (float) Math.pow(0.88D, scrollY), 150.0F, 700.0F);
        }
        return true;
    }
}
