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
 * Draws the players' spell menus in the world ({@link SpellMenu}): a hand of cards in front of each owner, side by side
 * with a gap between them, each group of spells apart under its name (in rows when there are many), one
 * {@link SpellCard} per spell, a title above. The cards never stand still: each sways and bobs a little on its own; the
 * chosen one glows in its colour; the one looked at rises, comes nearer, grows and shines. Opening, the cards are dealt
 * out of the owner's chest one after the other, spinning into place; closing, they fly back. A card just picked turns
 * round once. Each card has the same face on both sides, so those in front of the owner see the hand too. Only the
 * owner can pick from it (look at a card, right-click); the owner's own cards also show which spells are recharging.
 */
public final class SpellMenuRenderer {

    /** Milliseconds the menu takes to open or close. */
    private static final float OPEN_MS = 260.0F;
    /** Milliseconds a card just picked takes to turn round. */
    private static final float FLIP_MS = 420.0F;
    /** Text sizes: small print, the title (blocks per font pixel). */
    private static final float SMALL = 0.0055F;
    private static final float TITLE = 0.0085F;
    private static final int GOLD = 0xFFD8B860;
    private static final int FADED = 0xFFA8A098;

    /** A menu as last told: open or closing, its place and spells, when it last opened or closed. */
    private static final class Menu {
        boolean open;
        float yaw;
        int[] spells = new int[0];
        int[] levels = new int[0];
        SpellMenu.Layout layout = SpellMenu.layout(new int[0]);
        int selected;
        long changedAt;
        /** How far open (0 to 1) when it last opened or closed (it eases on from there). */
        float from;
        /** When the chosen spell last changed (its card turns round). */
        long pickedAt;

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
            own.layout = SpellMenu.layout(own.spells);
            if (own.selected != shown.selected()) {
                own.pickedAt = Util.getMillis();
            }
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
            menu.layout = SpellMenu.layout(spells);
        }
        if (menu.selected != selected) {
            menu.pickedAt = now;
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
        int[] spells = SpellMenu.ordered(MagicClient.known().stream().filter(spell -> Magic.canUse(mc.player, spell)).toList());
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
            if (menu.selected != selected) {
                menu.pickedAt = Util.getMillis();
            }
            menu.selected = selected;
        }
    }

    public static boolean ownOpen() {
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
        int slot = SpellMenu.slotAt(mc.player.getEyePosition(partialTick), mc.player.getViewVector(partialTick), menu.yaw, menu.layout,
                com.marco.otherside.client.ParticleSettings.menuDistance(), com.marco.otherside.client.ParticleSettings.menuScale());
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
        // the player's own size and distance (client config), for every menu they see
        double distance = com.marco.otherside.client.ParticleSettings.menuDistance();
        float size = (float) com.marco.otherside.client.ParticleSettings.menuScale();
        Vec3 center = SpellMenu.center(eye, menu.yaw, distance);
        float time = (now % 100_000L) / 1000.0F;
        pose.pushPose();
        pose.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        // turned toward the owner
        pose.mulPose(Axis.YP.rotation((float) -Math.atan2(eye.z - center.z, eye.x - center.x) - Mth.HALF_PI));
        // turned like that, +x is on the owner's left: flipped, +x is on their right (and -z toward them)
        pose.scale(-size, size, size);
        int n = menu.spells.length;
        SpellMenu.Layout layout = menu.layout;
        if (layout.count() != n) {
            layout = menu.layout = SpellMenu.layout(menu.spells);
        }
        if (open > 0.45F) {
            // the title above the hand, on both sides
            Component title = own ? Component.translatable("spell_menu.otherside.title")
                    : Component.translatable("spell_menu.otherside.title_of", owner.getDisplayName());
            float y = (float) (layout.top() + SpellMenu.LIFT + 0.04F);
            int fade = (int) Mth.clamp((open - 0.45F) / 0.55F * 255.0F, 16.0F, 255.0F);
            for (int side = 0; side < 2; side++) {
                pose.pushPose();
                if (side == 1) {
                    pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                }
                centered(mc, pose, buffers, title, y, -0.02F, TITLE, alpha(GOLD, (open - 0.45F) / 0.55F));
                // each group's name over its cards, in its frame's colour
                for (SpellMenu.Label label : layout.labels()) {
                    pose.pushPose();
                    pose.translate((float) label.x() * (side == 1 ? -1.0F : 1.0F), 0.0F, 0.0F);
                    centered(mc, pose, buffers, Component.translatable(label.group().nameKey()), (float) label.y(), -0.02F, SMALL,
                            fade << 24 | lighter(label.group().frame));
                    pose.popPose();
                }
                if (own && side == 0 && open > 0.9F) {
                    centered(mc, pose, buffers, Component.translatable("spell_menu.otherside.hint"),
                            (float) (layout.bottom() - 0.06F), -0.02F, SMALL, FADED);
                }
                pose.popPose();
            }
        }
        // where the cards come from: the owner's chest (not so near the eyes that they fly into the face)
        float chestY = -0.55F;
        float chestZ = (-(float) distance + 0.8F) / size;
        for (int i = 0; i < n; i++) {
            // dealt one after the other
            float k = Mth.clamp(open * 1.7F - 0.2F - i * 0.5F / Math.max(1, n), 0.0F, 1.0F);
            if (k <= 0.0F) {
                continue;
            }
            float ease = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
            Spell spell = Spell.byIndex(menu.spells[i]);
            int level = i < menu.levels.length ? menu.levels[i] : 1;
            boolean lit = spell == pointed;
            boolean chosen = spell.ordinal() == menu.selected;
            float off = (float) layout.along()[i];
            // side by side, a gap between them; a slight fan: lower toward the ends of the row, leaning out
            float x = (float) layout.x()[i];
            float y = (float) layout.y()[i];
            float z = 0.0F;
            float roll = off * 4.0F;
            // never still: each sways and bobs on its own
            y += Mth.sin(time * 1.8F + i * 1.3F) * 0.006F;
            roll += Mth.sin(time * 1.2F + i * 0.9F) * 1.1F;
            float sway = Mth.sin(time * 0.9F + i * 0.7F) * 5.0F;
            float scale = 1.0F;
            float tilt = 0.0F;
            if (lit) {
                y += (float) SpellMenu.LIFT;
                z -= 0.09F;
                scale = 1.1F;
                roll *= 0.25F;
                sway *= 0.4F;
                tilt = -8.0F;
            }
            // dealt from the chest, spinning into place
            x = Mth.lerp(ease, 0.0F, x);
            y = Mth.lerp(ease, chestY, y);
            z = Mth.lerp(ease, chestZ, z);
            roll += (1.0F - ease) * (off < 0.0F ? 50.0F : -50.0F);
            scale *= 0.2F + 0.8F * ease;
            // a card just picked turns round once
            float flip = 0.0F;
            if (chosen && now - menu.pickedAt < FLIP_MS) {
                float f = (now - menu.pickedAt) / FLIP_MS;
                flip = 360.0F * (1.0F - (1.0F - f) * (1.0F - f));
            }
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            pose.mulPose(Axis.YP.rotationDegrees(sway + flip));
            pose.mulPose(Axis.XP.rotationDegrees(tilt));
            pose.scale(scale, scale, scale);
            int cooldown = own ? MagicClient.cooldownOf(spell) : spell.cooldown;
            int left = own ? MagicClient.cooldownLeft(spell) : 0;
            SpellCard.Face face = new SpellCard.Face(spell, level, chosen, lit, !own || usable(mc, spell),
                    left > 0 ? left / (float) Math.max(1, cooldown) : 0.0F, cooldown, Magic.power(owner, spell, Math.max(1, level)), false,
                    time + i * 0.37F);
            card(pose, buffers, face);
            pose.popPose();
        }
        pose.popPose();
    }

    /** A card at the pose's origin (its middle), the same face on both sides. */
    private static void card(PoseStack pose, MultiBufferSource buffers, SpellCard.Face face) {
        float u = (float) SpellMenu.CARD_H / SpellCard.H;
        SpellCard.World canvas = new SpellCard.World(pose, buffers);
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            if (side == 1) {
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            }
            pose.translate(-SpellCard.W * u / 2.0F, SpellCard.H * u / 2.0F, 0.0F);
            pose.scale(u, -u, u);
            SpellCard.draw(canvas, face);
            pose.popPose();
        }
    }

    /** {@code text} at {@code scale}, centred, its middle at height {@code y}, at depth {@code z}. */
    private static void centered(Minecraft mc, PoseStack pose, MultiBufferSource buffers, Component text, float y, float z, float scale, int color) {
        pose.pushPose();
        pose.translate(0.0F, 0.0F, z);
        text(mc, pose, buffers, text, -mc.font.width(text) * scale / 2.0F, y, scale, color);
        pose.popPose();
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

    /** A group's frame colour made lighter, for its name over the dark (rgb only). */
    private static int lighter(int argb) {
        int r = (argb >> 16 & 255) + (255 - (argb >> 16 & 255)) / 3;
        int g = (argb >> 8 & 255) + (255 - (argb >> 8 & 255)) / 3;
        int b = (argb & 255) + (255 - (argb & 255)) / 3;
        return r << 16 | g << 8 | b;
    }

    /** {@code argb} with its alpha scaled by {@code k} (never so low that the font draws it opaque). */
    private static int alpha(int argb, float k) {
        int a = Math.max(0x10, Math.round((argb >>> 24) * Mth.clamp(k, 0.0F, 1.0F)));
        return a << 24 | argb & 0xFFFFFF;
    }

    /** False for a spell the owner cannot cast now (recharging, too little mana, no grimoire, a shield up). */
    private static boolean usable(Minecraft mc, Spell spell) {
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null || mc.player == null) {
            return true;
        }
        return MagicClient.cooldownLeft(spell) <= 0 && state.mana() >= spell.manaCost && !Magic.defending(mc.player)
                && (!spell.grimoire || Magic.knowsGrimoireSpells(mc.player));
    }
}
