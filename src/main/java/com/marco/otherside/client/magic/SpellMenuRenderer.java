package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Spell;
import com.marco.otherside.magic.SpellMenu;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Draws the players' spell menus in the world ({@link SpellMenu}): the spells float in an arc in front of each owner,
 * small dark panels with the spell's icon, the chosen one framed in its colour and named above it. Opening, they fly out
 * from the owner's chest; closing, back in. The owner's own menu also lights the spell they look at; a right-click
 * then picks it (only theirs: the others' menus cannot be used).
 */
public final class SpellMenuRenderer {

    /** Milliseconds the menu takes to open or close. */
    private static final float OPEN_MS = 220.0F;
    /** Size of a spell's panel (blocks). */
    private static final float PANEL = 0.42F;

    /** A menu as last told: open or closing, its arc and spells, when it last opened or closed. */
    private static final class Menu {
        boolean open;
        float yaw;
        int[] spells = new int[0];
        int selected;
        long changedAt;
        /** How far open (0 to 1) when it last opened or closed (it eases on from there). */
        float from;

        float amount(long now) {
            float t = Mth.clamp((now - this.changedAt) / OPEN_MS, 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            return this.open ? Mth.lerp(eased, this.from, 1.0F) : Mth.lerp(eased, this.from, 0.0F);
        }
    }

    private static final Map<Integer, Menu> MENUS = new HashMap<>();

    private SpellMenuRenderer() {
    }

    public static void init() {
        SpellMenu.client = SpellMenuRenderer::told;
    }

    private static void told(SpellMenu.Shown shown) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && shown.entity() == mc.player.getId() && shown.open() && MENUS.containsKey(shown.entity())
                && MENUS.get(shown.entity()).open) {
            // our own, already shown at once when Alt went down: keep its place, take the server's spells
            Menu own = MENUS.get(shown.entity());
            own.spells = shown.spells();
            own.selected = shown.selected();
            return;
        }
        set(shown.entity(), shown.open(), shown.yaw(), shown.spells(), shown.selected());
    }

    private static void set(int entity, boolean open, float yaw, int[] spells, int selected) {
        long now = Util.getMillis();
        Menu menu = MENUS.computeIfAbsent(entity, id -> new Menu());
        if (menu.open != open) {
            menu.from = menu.amount(now);
            menu.changedAt = now;
            menu.open = open;
        }
        if (open) {
            menu.yaw = yaw;
            menu.spells = spells;
        }
        menu.selected = selected;
    }

    /** Our own menu, shown at once as Alt goes down (the server confirms it to the others). */
    static void openOwn(boolean open) {
        Minecraft mc = Minecraft.getInstance();
        MagicPayloads.Sync state = MagicClient.state();
        if (mc.player == null || state == null) {
            return;
        }
        int[] spells = MagicClient.known().stream().mapToInt(Spell::ordinal).toArray();
        Menu menu = MENUS.get(mc.player.getId());
        set(mc.player.getId(), open && spells.length > 0, open ? mc.player.getYHeadRot() : menu != null ? menu.yaw : 0.0F, spells, state.selected());
    }

    /** Our own menu's chosen spell changed (shown at once). */
    static void chosenOwn(int selected) {
        Minecraft mc = Minecraft.getInstance();
        Menu menu = mc.player != null ? MENUS.get(mc.player.getId()) : null;
        if (menu != null) {
            menu.selected = selected;
        }
    }

    static boolean ownOpen() {
        Minecraft mc = Minecraft.getInstance();
        Menu menu = mc.player != null ? MENUS.get(mc.player.getId()) : null;
        return menu != null && menu.open;
    }

    /** The spell our own open menu is pointed at (null: none). */
    @Nullable
    static Spell pointed(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Menu menu = mc.player != null ? MENUS.get(mc.player.getId()) : null;
        if (menu == null || !menu.open || menu.amount(Util.getMillis()) < 0.8F) {
            return null;
        }
        int slot = SpellMenu.slotAt(mc.player.getEyePosition(partialTick), mc.player.getViewVector(partialTick), menu.yaw, menu.spells.length);
        return slot < 0 ? null : Spell.byIndex(menu.spells[slot]);
    }

    /** Right-click with our menu open, looking at a spell: it is chosen (and nothing else is used). */
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || !ownOpen()) {
            return;
        }
        Spell spell = pointed(1.0F);
        if (spell != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            MagicClient.pick(spell);
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || MENUS.isEmpty()) {
            return;
        }
        long now = Util.getMillis();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Spell pointed = pointed(partialTick);
        for (Iterator<Map.Entry<Integer, Menu>> it = MENUS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Menu> entry = it.next();
            Menu menu = entry.getValue();
            float open = menu.amount(now);
            Entity entity = mc.level.getEntity(entry.getKey());
            if (!(entity instanceof Player owner) || !menu.open && open <= 0.001F) {
                if (!menu.open) {
                    it.remove();
                }
                continue;
            }
            if (open <= 0.001F || owner.isInvisible() && owner != mc.player) {
                continue;
            }
            boolean own = owner == mc.player;
            drawMenu(mc, pose, buffers, camera, owner, menu, open, own ? pointed : null, own, partialTick, now);
        }
        buffers.endBatch();
    }

    private static void drawMenu(Minecraft mc, PoseStack pose, MultiBufferSource buffers, Vec3 camera, Player owner, Menu menu, float open,
                                 @Nullable Spell pointed, boolean own, float partialTick, long now) {
        Vec3 eye = owner.getEyePosition(partialTick);
        int n = menu.spells.length;
        float yawRad = menu.yaw * Mth.DEG_TO_RAD;
        // they fly out from the chest
        Vec3 chest = eye.add(-Mth.sin(yawRad) * 0.35D, -0.45D, Mth.cos(yawRad) * 0.35D);
        float time = (now % 100_000L) / 1000.0F;
        // the arc: a thin line of light joining the spells
        if (n > 1) {
            VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
            int segments = 24;
            Vec3 last = null;
            for (int k = 0; k <= segments; k++) {
                float slot = k / (float) segments * (n - 1);
                float a = (menu.yaw + (slot - (n - 1) / 2.0F) * SpellMenu.step(n)) * Mth.DEG_TO_RAD;
                Vec3 p = eye.add(-Mth.sin(a) * SpellMenu.RADIUS * open, -SpellMenu.BELOW - PANEL * 0.62D, Mth.cos(a) * SpellMenu.RADIUS * open);
                if (last != null) {
                    line(pose, glow, camera, last, p, 0.012F, 0.25F * open, 0.7F, 0.95F, 1.0F);
                }
                last = p;
            }
        }
        for (int i = 0; i < n; i++) {
            Spell spell = Spell.byIndex(menu.spells[i]);
            // each a little after the one before
            float k = Mth.clamp(open * 1.3F - i * 0.3F / Math.max(1, n), 0.0F, 1.0F);
            if (k <= 0.0F) {
                continue;
            }
            Vec3 at = chest.lerp(SpellMenu.slotPos(eye, menu.yaw, i, n), k);
            boolean chosen = spell.ordinal() == menu.selected;
            boolean lit = spell == pointed;
            float bob = Mth.sin(time * 2.2F + i * 0.9F) * 0.03F;
            float size = PANEL * k * (lit ? 1.18F : 1.0F);
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y + bob, at.z - camera.z);
            // turned toward the owner
            pose.mulPose(Axis.YP.rotation((float) -Math.atan2(eye.z - at.z, eye.x - at.x) - Mth.HALF_PI));
            // both faces: the owner sees one, those in front of them the other
            for (int side = 0; side < 2; side++) {
                pose.pushPose();
                if (side == 1) {
                    pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                }
                face(mc, pose, buffers, spell, size, chosen, lit, own, k);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    /** One face of a spell's panel: its back, frame, icon and (chosen or looked at) name. */
    private static void face(Minecraft mc, PoseStack pose, MultiBufferSource buffers, Spell spell, float size, boolean chosen, boolean lit,
                             boolean own, float k) {
            Matrix4f m = pose.last().pose();
            float h = size / 2.0F;
            int light = LightTexture.FULL_BRIGHT;
            VertexConsumer panel = buffers.getBuffer(RenderType.textBackground());
            int back = lit ? 0xE0241838 : chosen ? 0xD01A1030 : 0xB00C0814;
            quad(panel, m, -h, -h, h, h, 0.0F, back, light);
            // the frame: the spell's colour when chosen, white when looked at
            int frame = lit ? 0xFFFFFFFF : chosen ? 0xFF000000 | spell.color : 0x60FFFFFF;
            float t = size * 0.06F;
            quad(panel, m, -h, h - t, h, h, -0.002F, frame, light);
            quad(panel, m, -h, -h, h, -h + t, -0.002F, frame, light);
            quad(panel, m, -h, -h, -h + t, h, -0.002F, frame, light);
            quad(panel, m, h - t, -h, h, h, -0.002F, frame, light);
            if (own && !usable(mc, spell)) {
                quad(panel, m, -h + t, -h + t, h - t, h - t, -0.006F, 0x80000000, light);
            }
            // the icon
            pose.pushPose();
            pose.translate(0.0F, 0.0F, -0.004F);
            pose.scale(size * 0.7F, size * 0.7F, 0.001F);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            mc.getItemRenderer().renderStatic(new ItemStack(spell.icon), ItemDisplayContext.GUI, light, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            pose.popPose();
            // the name over the chosen one (and over the one looked at)
            if ((chosen || lit) && k > 0.9F) {
                Component name = Component.translatable(spell.nameKey());
                Font font = mc.font;
                pose.pushPose();
                pose.translate(0.0F, h + 0.12F, -0.004F);
                pose.scale(0.012F, -0.012F, 0.012F);
                float x = -font.width(name) / 2.0F;
                font.drawInBatch(name, x, 0.0F, 0xFF000000 | (lit ? 0xFFFFFF : spell.color), false, pose.last().pose(), buffers,
                        Font.DisplayMode.NORMAL, 0x80000000, light);
                pose.popPose();
            }
    }

    /** False for a spell the owner cannot cast now (recharging, too little mana, no grimoire, a shield up). */
    private static boolean usable(Minecraft mc, Spell spell) {
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null || mc.player == null) {
            return true;
        }
        return MagicClient.cooldownLeft(spell) <= 0 && state.mana() >= spell.manaCost && !Magic.defending(mc.player)
                && (!spell.grimoire || Magic.hasGrimoire(mc.player));
    }

    private static void quad(VertexConsumer buffer, Matrix4f m, float x0, float y0, float x1, float y1, float z, int argb, int light) {
        buffer.addVertex(m, x0, y0, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x0, y1, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x1, y1, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x1, y0, z).setColor(argb).setLight(light);
    }

    /** A thin glowing ribbon from {@code a} to {@code b}, flat and upright. */
    static void line(PoseStack pose, VertexConsumer buffer, Vec3 camera, Vec3 a, Vec3 b, float width, float alpha, float r, float g, float bl) {
        Matrix4f m = pose.last().pose();
        float ax = (float) (a.x - camera.x);
        float ay = (float) (a.y - camera.y);
        float az = (float) (a.z - camera.z);
        float bx = (float) (b.x - camera.x);
        float by = (float) (b.y - camera.y);
        float bz = (float) (b.z - camera.z);
        buffer.addVertex(m, ax, ay - width, az).setColor(r, g, bl, alpha);
        buffer.addVertex(m, ax, ay + width, az).setColor(r, g, bl, alpha);
        buffer.addVertex(m, bx, by + width, bz).setColor(r, g, bl, alpha);
        buffer.addVertex(m, bx, by - width, bz).setColor(r, g, bl, alpha);
    }
}
