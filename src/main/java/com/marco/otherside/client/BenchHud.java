package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.bench.SoulBenchBlock;
import com.marco.otherside.bench.SoulBenchBlockEntity;
import com.marco.otherside.bench.SoulBenchRecipe;
import com.marco.otherside.client.gui.Motion;
import com.mojang.math.Axis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.103.0: what lies on the Soul Bench that is looked at, beside the crosshair: the bench from above, turned as the player sees it, with what is on
 * each arc and how much of it; the same written out; and what it makes, or what is still missing for it.
 */
public final class BenchHud {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "soul_bench");
    private static final ResourceLocation TOP = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/soul_bench_alone.png");
    private static final int SIZE = 58;
    private static final int CYAN = 0xFF8FF2EC;
    private static final int PALE = 0xFFD6F4F0;
    private static final int VIOLET = 0xFFD9A8FF;

    /** How far it has come out (with a little too much on the way), its speed, and how the bench is turned in it. */
    private static float out;
    private static float speed;
    private static float turn;
    private static long last;
    private static BlockPos shown;
    private static final float[] JUMP = new float[4];
    private static final int[] COUNT = new int[4];

    private BenchHud() {
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = net.minecraft.Util.getMillis();
        float dt = Mth.clamp((now - last) / 1000.0F, 0.0F, 0.05F);
        last = now;
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            out = 0.0F;
            speed = 0.0F;
            shown = null;
            return;
        }
        BlockPos looked = null;
        int slot = -1;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            if (state.is(SoulBench.BLOCK.get()) && state.getValue(SoulBenchBlock.FORMED)) {
                looked = SoulBenchBlock.master(hit.getBlockPos(), state);
                BlockPos[] quarters = SoulBenchBlock.quarters(looked);
                for (int i = 0; i < 4 && !SoulBenchBlock.onCircle(state, hit.getBlockPos(), hit); i++) {
                    slot = quarters[i].equals(hit.getBlockPos()) ? i : slot;
                }
            }
        }
        boolean fresh = looked != null && !looked.equals(shown);
        if (looked != null) {
            shown = looked;
        }
        speed += ((looked != null ? 1.0F : 0.0F) - out) * 260.0F * dt - speed * 22.0F * dt;
        out += speed * dt;
        if (shown == null || looked == null && out < 0.05F) {
            out = Math.max(0.0F, out);
            shown = looked;
            return;
        }
        if (!(mc.level.getBlockEntity(shown) instanceof SoulBenchBlockEntity bench)) {
            shown = null;
            return;
        }
        List<SoulBenchBlockEntity> all = bench.all();
        if (all.size() < 4) {
            return;
        }
        List<ItemStack> laid = all.stream().map(SoulBenchBlockEntity::item).toList();
        // turned by quarters to the way the player looks (what is farthest is above), and not at once
        float to = Math.round(mc.player.getYRot() / 90.0F) * 90.0F + 180.0F;
        turn = fresh ? to : turn + Mth.wrapDegrees(to - turn) * (1.0F - (float) Math.exp(-dt * 12.0F));

        List<Component> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        lines.add(Component.translatable("hud.otherside.bench"));
        colors.add(CYAN);
        for (int i = 0; i < 4; i++) {
            ItemStack stack = laid.get(i);
            if (stack.getCount() != COUNT[i]) {
                JUMP[i] = fresh ? 0.0F : 1.0F;
                COUNT[i] = stack.getCount();
            }
            JUMP[i] = Math.max(0.0F, JUMP[i] - dt * 3.5F);
            if (!stack.isEmpty()) {
                lines.add(Component.literal(stack.getCount() + "× ").append(stack.getHoverName()));
                colors.add(i == slot ? 0xFFFFFFFF : PALE);
            }
        }
        told(mc, bench, laid, lines, colors);
        draw(g, mc.font, laid, bench.result(), slot, lines, colors);
    }

    /** What it makes and how to take it; or what is still missing for what it may become. */
    private static void told(Minecraft mc, SoulBenchBlockEntity bench, List<ItemStack> laid, List<Component> lines, List<Integer> colors) {
        if (!bench.result().isEmpty()) {
            lines.add(Component.literal("→ ").append(bench.result().getHoverName()));
            colors.add(VIOLET);
            lines.add(Component.translatable("hud.otherside.bench.take"));
            colors.add(CYAN);
            return;
        }
        if (laid.stream().allMatch(ItemStack::isEmpty)) {
            lines.add(Component.translatable("hud.otherside.bench.empty"));
            colors.add(PALE);
            return;
        }
        SoulBenchRecipe best = null;
        int[] missing = null;
        int most = 0;
        for (RecipeHolder<SoulBenchRecipe> one : mc.level.getRecipeManager().getAllRecipesFor(SoulBench.RECIPE.get())) {
            int[] left = new int[one.value().ingredients().size()];
            int met = one.value().fits(new SoulBenchRecipe.Slots(laid), left);
            if (met > most) {
                most = met;
                best = one.value();
                missing = left;
            }
        }
        if (best == null) {
            lines.add(Component.translatable("hud.otherside.bench.nothing"));
            colors.add(0xFFFF9C8C);
            return;
        }
        lines.add(Component.translatable("hud.otherside.bench.missing", best.result().getHoverName()));
        colors.add(VIOLET);
        for (int i = 0; i < missing.length; i++) {
            if (missing[i] > 0) {
                ItemStack[] options = best.ingredients().get(i).getItems();
                lines.add(Component.literal("  " + missing[i] + "× ").append(options.length == 0 ? Component.literal("?") : options[0].getHoverName()));
                colors.add(0xFFFFC98C);
            }
        }
    }

    private static void draw(GuiGraphics g, Font font, List<ItemStack> laid, ItemStack made, int slot, List<Component> lines, List<Integer> colors) {
        float time = Motion.time();
        int text = 0;
        for (Component line : lines) {
            text = Math.max(text, font.width(line));
        }
        float small = 0.75F;
        float w = SIZE + 12 + text * small, h = Math.max(SIZE + 6, lines.size() * 8 + 8);
        float room = g.guiWidth() / 2.0F - 24.0F;
        float scale = Math.min(1.0F, room / w) * out;
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2.0F + 16.0F, g.guiHeight() / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(0.0F, -h / 2.0F, 0.0F);
        Motion.box(g, 0, 0, w, h, 0xB0061A22);
        Motion.box(g, 0, 0, w, 1, 0xFF2C7F88);
        Motion.box(g, 0, h - 1, w, h, 0xFF2C7F88);
        Motion.box(g, 0, 0, 1, h, 0xFF2C7F88);
        Motion.box(g, w - 1, 0, w, h, 0xFF2C7F88);
        Motion.runner(g, 0, 0, w, h, Mth.frac(time * 0.16F), 40.0F, 0x9FFFF6, 0.8F);
        // the bench from above
        float cx = 3 + SIZE / 2.0F, cy = h / 2.0F, half = SIZE / 2.0F;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-turn));
        g.blit(TOP, Math.round(-half), Math.round(-half), SIZE, SIZE, 0.0F, 0.0F, 32, 32, 32, 32);
        g.pose().popPose();
        for (int i = 0; i < 4; i++) {
            // the quarters go round from the north-west one; the map is turned with the player
            float a = (225.0F + 90.0F * i - turn) * Mth.DEG_TO_RAD;
            float x = cx + Mth.cos(a) * SIZE * 0.36F, y = cy + Mth.sin(a) * SIZE * 0.36F;
            ItemStack stack = laid.get(i);
            if (i == slot) {
                Motion.glow(g, x, y, 15.0F, 15.0F, Motion.alpha(0.55F + 0.2F * Mth.sin(time * 6.0F), 0x9FFFF6));
                Motion.ring(g, x, y, 11.0F, 0.8F, 0xE0E8FFFC);
            }
            if (!stack.isEmpty()) {
                float jump = JUMP[i] > 0.0F ? Mth.sin(JUMP[i] * Mth.PI) * 0.35F : 0.0F;
                g.pose().pushPose();
                g.pose().translate(x, y, 0.0F);
                g.pose().scale(1.0F + jump, 1.0F + jump, 1.0F);
                g.renderItem(stack, -8, -8);
                g.renderItemDecorations(font, stack, -8, -8, String.valueOf(stack.getCount()));
                g.pose().popPose();
            }
        }
        if (!made.isEmpty()) {
            float beat = 1.0F + 0.08F * Mth.sin(time * 4.0F);
            Motion.glow(g, cx, cy, 16.0F * beat, 16.0F * beat, 0xA0B070FF);
            g.pose().pushPose();
            g.pose().translate(cx, cy + Mth.sin(time * 2.2F), 20.0F);
            g.pose().scale(beat, beat, 1.0F);
            g.renderItem(made, -8, -8);
            g.pose().popPose();
        }
        float y = (h - lines.size() * 8.0F) / 2.0F + 1.0F;
        for (int i = 0; i < lines.size(); i++) {
            g.pose().pushPose();
            g.pose().translate(SIZE + 8.0F, y + i * 8.0F, 0.0F);
            g.pose().scale(small, small, 1.0F);
            g.drawString(font, lines.get(i), 0, 0, colors.get(i), true);
            g.pose().popPose();
        }
        g.pose().popPose();
    }
}
