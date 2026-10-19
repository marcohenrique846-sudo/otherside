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
import net.minecraft.util.FormattedCharSequence;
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
 * Draws the players' spell menus in the world ({@link SpellMenu}): a dark panel floating in front of each owner, a title
 * and one row per spell, like the bestiary's list: the spell's icon, its name, its level (pips) and its mana cost. The
 * chosen row is marked in the spell's colour, the row looked at lit and lifted toward its owner. Opening, the panel flies
 * out of the owner's chest and unfolds, the rows sliding in one after the other; closing, it folds back. Only the owner
 * can pick from it (look at a row, right-click); the owner's own panel also shows which spells are recharging.
 */
public final class SpellMenuRenderer {

    /** Milliseconds the menu takes to open or close. */
    private static final float OPEN_MS = 260.0F;
    /** The hint's strip under the rows (blocks). */
    private static final float FOOT = 0.09F;
    /** Text sizes: names, small print, the title (blocks per font pixel). */
    private static final float NAME = 0.0072F;
    private static final float SMALL = 0.0055F;
    private static final float TITLE = 0.0085F;
    private static final int GOLD = 0xFFD8B860;
    private static final int TEXT = 0xFFE8E2D6;
    private static final int FADED = 0xFF77716A;
    private static final int MANA = 0xFF7FC8FF;

    /** A menu as last told: open or closing, its place and spells, when it last opened or closed. */
    private static final class Menu {
        boolean open;
        float yaw;
        int[] spells = new int[0];
        int[] levels = new int[0];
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
            own.levels = shown.levels();
            own.selected = shown.selected();
            return;
        }
        set(shown.entity(), shown.open(), shown.yaw(), shown.spells(), shown.levels(), shown.selected());
    }

    private static void set(int entity, boolean open, float yaw, int[] spells, int[] levels, int selected) {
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
            menu.levels = levels;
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
        int[] levels = new int[spells.length];
        for (int i = 0; i < spells.length; i++) {
            levels[i] = state.levels()[spells[i]];
        }
        Menu menu = MENUS.get(mc.player.getId());
        set(mc.player.getId(), open && spells.length > 0, open ? mc.player.getYHeadRot() : menu != null ? menu.yaw : 0.0F, spells, levels, state.selected());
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
        Vec3 center = SpellMenu.center(eye, menu.yaw);
        // it flies out of the chest
        Vec3 chest = eye.add(SpellMenu.forward(menu.yaw).scale(0.35D)).add(0.0D, -0.45D, 0.0D);
        Vec3 at = chest.lerp(center, open);
        float time = (now % 100_000L) / 1000.0F;
        float bob = Mth.sin(time * 1.6F) * 0.012F;
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y + bob, at.z - camera.z);
        // turned toward the owner
        pose.mulPose(Axis.YP.rotation((float) -Math.atan2(eye.z - center.z, eye.x - center.x) - Mth.HALF_PI));
        float grow = 0.35F + 0.65F * open;
        pose.scale(grow, grow, grow);
        // turned like that, +x is on the owner's left: flipped, the rows read left to right
        pose.scale(-1.0F, 1.0F, 1.0F);
        // both faces: the owner reads one, those in front of them the other
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            if (side == 1) {
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            }
            face(mc, pose, buffers, owner, menu, open, pointed, own);
            pose.popPose();
        }
        pose.popPose();
    }

    /** One face of the panel: its back, the title, the rows, the hint. Origin: the panel's middle at eye height. */
    private static void face(Minecraft mc, PoseStack pose, MultiBufferSource buffers, Player owner, Menu menu, float open,
                             @Nullable Spell pointed, boolean own) {
        int n = menu.spells.length;
        float w = (float) SpellMenu.WIDTH / 2.0F;
        float row = (float) SpellMenu.ROW;
        float rowsTop = (float) (SpellMenu.rowY(0, n) + SpellMenu.ROW / 2.0D);
        float rowsBottom = (float) (SpellMenu.rowY(n - 1, n) - SpellMenu.ROW / 2.0D);
        float top = rowsTop + (float) SpellMenu.HEADER;
        float bottom = rowsBottom - FOOT;
        // it unfolds from its middle
        float unfold = Mth.clamp(open * 1.25F, 0.0F, 1.0F);
        float mid = (top + bottom) / 2.0F;
        pose.pushPose();
        pose.translate(0.0F, mid, 0.0F);
        pose.scale(1.0F, Math.max(0.02F, unfold), 1.0F);
        pose.translate(0.0F, -mid, 0.0F);
        Matrix4f m = pose.last().pose();
        int light = LightTexture.FULL_BRIGHT;
        VertexConsumer panel = buffers.getBuffer(RenderType.textBackground());
        quad(panel, m, -w, bottom, w, top, 0.0F, 0xF20C0B10, light);
        // the rest well in front of the back, so the other face's never shows through
        pose.translate(0.0F, 0.0F, -0.01F);
        m = pose.last().pose();
        // a thin frame and the title's gold rule
        float t = 0.006F;
        int edge = 0x38E2D5BC;
        quad(panel, m, -w, top - t, w, top, -0.001F, edge, light);
        quad(panel, m, -w, bottom, w, bottom + t, -0.001F, edge, light);
        quad(panel, m, -w, bottom, -w + t, top, -0.001F, edge, light);
        quad(panel, m, w - t, bottom, w, top, -0.001F, edge, light);
        float ruleW = (w * 2.0F - 0.16F) * Mth.clamp(open * 1.6F - 0.3F, 0.0F, 1.0F);
        quad(panel, m, -w + 0.08F, rowsTop + 0.012F, -w + 0.08F + ruleW, rowsTop + 0.012F + 0.005F, -0.002F, 0xA0D8B860, light);

        if (open > 0.45F) {
            Component title = own ? Component.translatable("spell_menu.otherside.title")
                    : Component.translatable("spell_menu.otherside.title_of", owner.getDisplayName());
            text(mc, pose, buffers, title, -w + 0.08F, rowsTop + (float) SpellMenu.HEADER / 2.0F + 0.012F, TITLE, alpha(GOLD, open));
        }
        for (int i = 0; i < n; i++) {
            // each a little after the one before
            float k = Mth.clamp(open * 1.6F - 0.3F - i * 0.5F / Math.max(1, n), 0.0F, 1.0F);
            if (k <= 0.0F) {
                continue;
            }
            Spell spell = Spell.byIndex(menu.spells[i]);
            int level = i < menu.levels.length ? menu.levels[i] : 1;
            float c = (float) SpellMenu.rowY(i, n);
            pose.pushPose();
            // sliding in from the left
            pose.translate(-(1.0F - k) * 0.12F, 0.0F, spell == pointed ? -0.025F : 0.0F);
            row(mc, pose, buffers, spell, level, c, row, w, k, spell.ordinal() == menu.selected, spell == pointed, own, light);
            pose.popPose();
        }
        if (own && open > 0.9F) {
            text(mc, pose, buffers, Component.translatable("spell_menu.otherside.hint"), -w + 0.08F, rowsBottom - FOOT / 2.0F, SMALL, FADED);
        }
        pose.popPose();
    }

    /** One spell's row, its middle at height {@code c}. */
    private static void row(Minecraft mc, PoseStack pose, MultiBufferSource buffers, Spell spell, int level, float c, float row, float w, float k,
                            boolean chosen, boolean lit, boolean own, int light) {
        Matrix4f m = pose.last().pose();
        VertexConsumer panel = buffers.getBuffer(RenderType.textBackground());
        float y0 = c - row / 2.0F + 0.008F;
        float y1 = c + row / 2.0F - 0.008F;
        float x0 = -w + 0.04F;
        float x1 = w - 0.04F;
        boolean usable = !own || usable(mc, spell);
        int back = lit ? 0x40FFFFFF : chosen ? (0x30 << 24) | spell.color : 0x10FFFFFF;
        quad(panel, m, x0, y0, x1, y1, -0.003F, back, light);
        if (chosen) {
            // the chosen one's mark: a bar of its colour on the left
            quad(panel, m, x0, y0, x0 + 0.014F, y1, -0.004F, 0xFF000000 | spell.color, light);
        }
        if (lit) {
            float t = 0.005F;
            quad(panel, m, x0, y1 - t, x1, y1, -0.004F, 0xFFFFFFFF, light);
            quad(panel, m, x0, y0, x1, y0 + t, -0.004F, 0xFFFFFFFF, light);
        }
        if (own) {
            // recharging: how long left, a thin line under the row
            int left = MagicClient.cooldownLeft(spell);
            if (left > 0 && spell.cooldown > 0) {
                float part = Mth.clamp(left / (float) spell.cooldown, 0.0F, 1.0F);
                quad(panel, m, x0, y0, x0 + (x1 - x0) * part, y0 + 0.007F, -0.005F, 0xC0000000 | spell.color & 0xFFFFFF, light);
            }
        }
        // the icon
        float icon = row * 0.72F;
        pose.pushPose();
        pose.translate(x0 + 0.03F + icon / 2.0F, c, -0.006F);
        pose.scale(icon * k, icon * k, 0.001F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        mc.getItemRenderer().renderStatic(new ItemStack(spell.icon), ItemDisplayContext.GUI, light, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        pose.popPose();
        if (k < 0.5F) {
            return;
        }
        // the cost and the level pips, on the right
        String mana = String.valueOf(spell.manaCost);
        float manaX = x1 - 0.03F - mc.font.width(mana) * SMALL;
        text(mc, pose, buffers, Component.literal(mana), manaX, c, SMALL, alpha(usable ? MANA : FADED, k));
        // the icon and the text ended the panel's batch: a fresh one
        panel = buffers.getBuffer(RenderType.textBackground());
        float pip = 0.022F;
        float px = manaX - 0.05F - Spell.MAX_LEVEL * (pip + 0.01F);
        for (int l = 0; l < Spell.MAX_LEVEL; l++) {
            float x = px + l * (pip + 0.01F);
            int color = l < level ? (lit ? 0xFFFFFFFF : 0xFF000000 | spell.color) : 0x30FFFFFF;
            quad(panel, pose.last().pose(), x, c - pip / 2.0F, x + pip, c + pip / 2.0F, -0.006F, color, light);
        }
        // the name, cut to fit
        float nameX = x0 + 0.06F + icon;
        int room = (int) ((px - 0.03F - nameX) / NAME);
        String name = Component.translatable(spell.nameKey()).getString();
        if (mc.font.width(name) > room) {
            name = mc.font.plainSubstrByWidth(name, room - mc.font.width("…")) + "…";
        }
        int color = lit ? 0xFFFFFFFF : !usable ? FADED : chosen ? 0xFF000000 | brighten(spell.color) : TEXT;
        text(mc, pose, buffers, Component.literal(name), nameX, c, NAME, alpha(color, k));
    }

    /** {@code text} at {@code scale}, its left end at {@code x} and its middle at height {@code y}. */
    private static void text(Minecraft mc, PoseStack pose, MultiBufferSource buffers, Component text, float x, float y, float scale, int color) {
        Font font = mc.font;
        FormattedCharSequence line = text.getVisualOrderText();
        pose.pushPose();
        pose.translate(x, y + font.lineHeight * scale / 2.0F - scale, -0.007F);
        pose.scale(scale, -scale, scale);
        font.drawInBatch(line, 0.0F, 0.0F, color, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** {@code argb} with its alpha scaled by {@code k} (never so low that the font draws it opaque). */
    private static int alpha(int argb, float k) {
        int a = Math.max(0x10, Math.round((argb >>> 24) * Mth.clamp(k, 0.0F, 1.0F)));
        return a << 24 | argb & 0xFFFFFF;
    }

    /** A colour halfway to white (names on the dark panel). */
    private static int brighten(int rgb) {
        int r = (rgb >> 16 & 255) + 255 >> 1;
        int g = (rgb >> 8 & 255) + 255 >> 1;
        int b = (rgb & 255) + 255 >> 1;
        return r << 16 | g << 8 | b;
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

    /** A flat rectangle, seen from both sides. */
    private static void quad(VertexConsumer buffer, Matrix4f m, float x0, float y0, float x1, float y1, float z, int argb, int light) {
        buffer.addVertex(m, x0, y0, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x0, y1, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x1, y1, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x1, y0, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x1, y0, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x1, y1, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x0, y1, z).setColor(argb).setLight(light);
        buffer.addVertex(m, x0, y0, z).setColor(argb).setLight(light);
    }
}
