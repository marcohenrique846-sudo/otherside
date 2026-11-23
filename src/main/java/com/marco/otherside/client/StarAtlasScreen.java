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
    private float pitch = 32.0F;
    private float distance = 900.0F;
    private float distanceBefore = 900.0F;
    private float target = 360.0F;
    private boolean dragging;
    @Nullable
    private Place hovered;
    @Nullable
    private Place chosen;
    private int flying;
    @Nullable
    private final Place here;

    public StarAtlasScreen() {
        super(Component.translatable("item.otherside.star_atlas"));
        Minecraft mc = Minecraft.getInstance();
        this.here = mc.level != null ? Place.of(mc.level.dimension()) : null;
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/star_atlas/" + name + ".png");
    }

    private static ResourceLocation planet(Place p) {
        return tex("planet_" + p.key());
    }

    @Override
    protected void init() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.0F));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.ticks++;
        this.distanceBefore = this.distance;
        if (this.chosen != null) {
            this.flying++;
            if (this.flying == 26) {
                PacketDistributor.sendToServer(new StarAtlas.Travel(this.chosen.ordinal()));
                this.onClose();
                return;
            }
            this.distance += (40.0F - this.distance) * 0.16F;
        } else {
            // flies in when it opens, eased to a stop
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
        float px = x - f[0];
        float py = y - f[1];
        float pz = z - f[2];
        float ya = this.yaw * Mth.DEG_TO_RAD;
        float pa = this.pitch * Mth.DEG_TO_RAD;
        float rx = px * Mth.cos(ya) - pz * Mth.sin(ya);
        float rz = px * Mth.sin(ya) + pz * Mth.cos(ya);
        float ry = py * Mth.cos(pa) - rz * Mth.sin(pa);
        float depth = py * Mth.sin(pa) + rz * Mth.cos(pa) + dist;
        if (depth < 4.0F) {
            return null;
        }
        float scale = this.height * 1.1F / depth;
        return new float[]{this.width / 2.0F + rx * scale, this.height / 2.0F - ry * scale, scale, depth};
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
        float fade = Mth.clamp((900.0F - dist) / 300.0F, 0.0F, 1.0F);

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
        for (Place pl : Place.values()) {
            float rad = Mth.sqrt(pl.x * pl.x + pl.z * pl.z);
            for (int k = 0; k < 90; k++) {
                float a = k * Mth.TWO_PI / 90.0F;
                float[] p = this.project(Mth.cos(a) * rad, pl.y, Mth.sin(a) * rad, f, dist);
                if (p != null) {
                    quad(buf, m, p[0], p[1], 1.6F * p[2], red(pl.color), green(pl.color), blue(pl.color), 0.22F * fade);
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
        for (Place pl : Place.values()) {
            float bob = Mth.sin(time * 0.05F + pl.ordinal()) * 1.5F;
            float[] p = this.project(pl.x, pl.y + bob, pl.z, f, dist);
            if (p == null) {
                continue;
            }
            float rad = pl.size * p[2];
            float dx = mouseX - p[0];
            float dy = mouseY - p[1];
            float d2 = dx * dx + dy * dy;
            if (this.chosen == null && d2 < Math.max(rad * rad * 1.6F, 100.0F) && d2 < best) {
                best = d2;
                this.hovered = pl;
            }
            planets.add(new float[]{pl.ordinal(), p[0], p[1], rad, p[3]});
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
            quad(buf, m, p[1], p[2], rad * (lit ? 4.2F : 3.0F), red(pl.color), green(pl.color), blue(pl.color), (lit ? 0.75F : 0.45F) * fade);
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
            draw(buf);
            // its body
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderTexture(0, planet(pl));
            buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            quad(buf, m, p[1], p[2], rad * 2.0F, 1.0F, 1.0F, 1.0F, fade);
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
                graphics.drawCenteredString(this.font, Component.translatable("atlas.otherside.place." + pl.key()), (int) p[1], (int) (p[2] + p[3] + 6),
                        (lit ? 0xFFFFFF : pl.color & 0xFFFFFF) | alpha);
            }
        }
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xE0D6FF);
        graphics.drawCenteredString(this.font, Component.translatable("atlas.otherside.hint"), this.width / 2, this.height - 16, 0x8A80A8);
        if (this.hovered != null && this.chosen == null) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("atlas.otherside.place." + this.hovered.key()).withColor(this.hovered.color));
            lines.add(Component.translatable("atlas.otherside.place." + this.hovered.key() + ".desc").withColor(0xB8B0D0));
            lines.add(this.hovered == this.here ? Component.translatable("atlas.otherside.here").withColor(0xFFE08A)
                    : Component.translatable("atlas.otherside.go").withColor(0x8AF0FF));
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
        if (this.chosen != null) {
            // a flash as one goes
            float k = Mth.clamp((this.flying + partial - 14.0F) / 12.0F, 0.0F, 1.0F);
            int a = (int) (k * k * 255.0F);
            graphics.fill(0, 0, this.width, this.height, a << 24 | 0xEAF4FF);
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.hovered != null && this.chosen == null) {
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
            this.pitch = Mth.clamp(this.pitch + (float) dragY * 0.4F, 6.0F, 85.0F);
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
