package com.marco.otherside.client.clockwork;

import com.marco.otherside.clockwork.Carriers;
import com.marco.otherside.clockwork.ClockMachine;
import com.marco.otherside.clockwork.Clockwork;
import com.marco.otherside.clockwork.Controls;
import com.marco.otherside.clockwork.DrumItem;
import com.marco.otherside.clockwork.Generators;
import com.marco.otherside.clockwork.KineticBlock;
import com.marco.otherside.clockwork.KineticBlockEntity;
import com.marco.otherside.clockwork.ShaftBlocks;
import com.marco.otherside.clockwork.Stores;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * 1.94.0: draws what moves in the clockwork. The models look north; each block's are turned to its front, and its parts then
 * moved about their own axis by how fast it goes round ({@link KineticBlockEntity#speed}).
 */
public class ClockRenderer implements BlockEntityRenderer<KineticBlockEntity> {

    private static final float PX = 1.0F / 16.0F;

    private PoseStack pose;
    private MultiBufferSource buffers;
    private int light;

    @Override
    public void render(KineticBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) {
            return;
        }
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        BlockState state = be.getBlockState();
        double time = be.getLevel().getGameTime() + (double) partial;
        if (be.speed() != 0.0F) {
            be.rest = (float) (time * be.speed() % 360.0D);
        }
        float angle = be.rest;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        face(pose, state);
        pose.translate(-0.5F, -0.5F, -0.5F);
        if (state.getBlock() instanceof ShaftBlocks.Clutch) {
            boolean apart = state.getValue(ShaftBlocks.Clutch.POWERED);
            this.spun("clutch_disc", angle, 0.0F, 0.0F, 0.0F);
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.translate(-0.5F, -0.5F, -0.5F);
            this.spun("clutch_disc", apart ? 0.0F : -angle, 0.0F, 0.0F, apart ? 0.0F : -0.4F * PX);
            pose.popPose();
        } else if (state.is(Clockwork.SHAFT.get())) {
            this.spun("rod", angle, 0.0F, 0.0F, 0.0F);
        } else if (state.is(Clockwork.GEARBOX.get())) {
            this.gearbox(angle);
        } else if (state.is(Clockwork.REDUCTION_GEAR.get())) {
            this.spun("large_gear", angle, 0.0F, 0.0F, 0.0F);
            this.spun("pinion", angle * 2.0F, 0.0F, 0.0F, 0.0F);
            pose.pushPose();
            pose.scale(1.0F, 1.0F, 0.6F);
            this.spun("rod", angle, 0.0F, 0.0F, 0.0F);
            pose.popPose();
            pose.pushPose();
            pose.translate(0.0F, 0.0F, 0.6F);
            pose.scale(1.0F, 1.0F, 0.4F);
            this.spun("rod", angle * 2.0F, 0.0F, 0.0F, 0.0F);
            pose.popPose();
        } else if (be instanceof Generators.Crank) {
            this.spun("crank", angle, 0.0F, 0.0F, 0.0F);
        } else if (be instanceof Generators.Wheel) {
            this.spun("wheel", angle, 0.0F, 0.0F, 0.0F);
        } else if (be instanceof Generators.Mill) {
            this.spun("sail_hub", angle, 0.0F, 0.0F, 0.0F);
            for (int i = 0; i < 4; i++) {
                pose.pushPose();
                pose.translate(0.5F, 0.5F, 0.0F);
                pose.mulPose(Axis.ZP.rotationDegrees(angle + 90.0F * i));
                pose.scale(1.6F, 1.6F, 1.0F);
                pose.translate(-0.5F, -0.5F, 0.0F);
                this.part("sail");
                pose.popPose();
            }
        } else if (be instanceof Generators.Furnace) {
            this.moved("piston", 0.0F, (be.speed() == 0.0F ? -3.0F : -1.5F + 1.5F * Mth.sin(angle * Mth.DEG_TO_RAD * 2.0F)) * PX, 0.0F);
        } else if (be instanceof Stores.Stand stand) {
            if (stand.drum().getItem() instanceof DrumItem drum) {
                this.spun("drum_" + drum.tier.id, angle, 0.0F, 0.0F, 0.0F);
            }
        } else if (be instanceof Stores.Weight weight) {
            this.weight(weight, angle, light);
        } else if (be instanceof Controls.Escapement escapement) {
            this.escapement(escapement, time, partial);
        } else if (be instanceof Controls.Cams cams) {
            this.cams(cams, time);
        } else if (be instanceof Carriers.Belt belt) {
            if (!belt.stack().isEmpty()) {
                pose.pushPose();
                pose.translate(0.5F, 4.4F * PX, 1.0F - belt.along(partial));
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                this.item(be, belt.stack(), 0.62F);
                pose.popPose();
            }
        } else if (be instanceof Carriers.Arm arm) {
            this.arm(arm, time, partial);
        } else if (be instanceof ClockMachine machine) {
            this.machine(machine, angle, time);
        }
        pose.popPose();
    }

    /** Turns from north to the way the block looks (a shaft: along its axis). */
    private static void face(PoseStack pose, BlockState state) {
        Direction to = Direction.NORTH;
        if (state.hasProperty(ShaftBlocks.Shaft.AXIS)) {
            to = switch (state.getValue(ShaftBlocks.Shaft.AXIS)) {
                case X -> Direction.EAST;
                case Y -> Direction.UP;
                case Z -> Direction.NORTH;
            };
        } else if (state.hasProperty(BlockStateProperties.FACING)) {
            to = state.getValue(BlockStateProperties.FACING);
        } else if (state.hasProperty(KineticBlock.FACING)) {
            to = state.getValue(KineticBlock.FACING);
        }
        switch (to) {
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            default -> pose.mulPose(Axis.YP.rotationDegrees(180.0F - to.toYRot()));
        }
    }

    private void part(String name) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(this.pose.last(), this.buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                mc.getModelManager().getModel(ClockClient.part(name)), 1.0F, 1.0F, 1.0F, this.light, OverlayTexture.NO_OVERLAY);
    }

    private void moved(String name, float x, float y, float z) {
        this.pose.pushPose();
        this.pose.translate(x, y, z);
        this.part(name);
        this.pose.popPose();
    }

    /** A part turned about the line from front to back through the block's middle. */
    private void spun(String name, float angle, float x, float y, float z) {
        this.about(name, Axis.ZP, angle, x, y, z);
    }

    private void about(String name, Axis axis, float angle, float x, float y, float z) {
        this.pose.pushPose();
        this.pose.translate(x + 0.5F, y + 0.5F, z + 0.5F);
        this.pose.mulPose(axis.rotationDegrees(angle));
        this.pose.translate(-0.5F, -0.5F, -0.5F);
        this.part(name);
        this.pose.popPose();
    }

    private void item(KineticBlockEntity be, ItemStack stack, float scale) {
        this.pose.pushPose();
        this.pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, this.light, OverlayTexture.NO_OVERLAY, this.pose, this.buffers, be.getLevel(), 0);
        this.pose.popPose();
    }

    private void gearbox(float angle) {
        for (int i = 0; i < 3; i++) {
            this.pose.pushPose();
            this.pose.translate(0.5F, 0.5F, 0.5F);
            if (i == 1) {
                this.pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
            } else if (i == 2) {
                this.pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            this.pose.translate(-0.5F, -0.5F, -0.5F);
            this.spun("rod", i == 1 ? -angle : angle, 0.0F, 0.0F, 0.0F);
            this.spun("small_gear", i == 1 ? -angle : angle, 0.0F, 0.0F, 0.0F);
            this.pose.popPose();
        }
    }

    private void weight(Stores.Weight weight, float angle, int light) {
        this.spun("spool", angle, 0.0F, 0.0F, 0.0F);
        ItemStack blocks = weight.blocks();
        float top = weight.drop() < 1 ? 0.0F : -(weight.drop() - 0.94F) * (1.0F - weight.height());
        // the rope, a block's length at a time
        float from = 0.3F;
        float to = blocks.isEmpty() ? -0.2F : top + 0.1F;
        while (from > to + 0.01F) {
            float length = Math.min(1.0F, from - to);
            this.pose.pushPose();
            this.pose.translate(0.0F, from - length, 0.0F);
            this.pose.scale(1.0F, length, 1.0F);
            this.part("rope");
            this.pose.popPose();
            from -= length;
        }
        this.moved("hook", 0.0F, to - 0.1F, 0.0F);
        if (blocks.getItem() instanceof BlockItem item) {
            // eight small ones make a block
            int n = blocks.getCount();
            for (int i = 0; i < n; i++) {
                this.pose.pushPose();
                this.pose.translate(0.05F + (i & 1) * 0.45F, top - 0.46F - (i >> 2) * 0.45F, 0.05F + (i >> 1 & 1) * 0.45F);
                if (n == 1) {
                    this.pose.translate(0.225F, 0.0F, 0.225F);
                }
                this.pose.scale(0.44F, 0.44F, 0.44F);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(item.getBlock().defaultBlockState(), this.pose, this.buffers, light, OverlayTexture.NO_OVERLAY);
                this.pose.popPose();
            }
        }
    }

    private void escapement(Controls.Escapement be, double time, float partial) {
        int size = be.getBlockState().getValue(Controls.EscapementBlock.PENDULUM);
        float period = be.period();
        float since = (float) (time - be.beatAt);
        float swing = 0.0F;
        if (since < period * 1.5F) {
            swing = 20.0F * Mth.cos(Mth.PI * since / period) * (be.beats % 2 == 0 ? 1.0F : -1.0F);
        }
        float step = Mth.clamp(since / 3.0F, 0.0F, 1.0F);
        this.spun("escape_wheel", (be.beats - 1 + step * step * (3.0F - 2.0F * step)) * 22.5F, 0.0F, 0.0F, 0.0F);
        float length = (5.0F + 2.5F * size) * PX;
        this.pose.pushPose();
        this.pose.translate(0.5F, 13.6F * PX, 0.0F);
        this.pose.mulPose(Axis.ZP.rotationDegrees(swing));
        this.pose.translate(-0.5F, -length, 0.0F);
        this.moved("bob", 0.0F, -0.5F + PX, 0.0F);
        this.pose.scale(1.0F, length, 1.0F);
        this.part("pendulum_rod");
        this.pose.popPose();
    }

    private void cams(Controls.Cams be, double time) {
        float step = Mth.clamp((float) (time - be.stepAt) / 4.0F, 0.0F, 1.0F);
        float at = be.step() - 1 + step * step * (3.0F - 2.0F * step);
        this.pose.pushPose();
        this.pose.translate(0.5F, 0.5F, 0.5F);
        this.pose.mulPose(Axis.XP.rotationDegrees(-45.0F * at));
        this.pose.translate(-0.5F, -0.5F, -0.5F);
        this.part("cylinder");
        for (int s = 0; s < Controls.Cams.STEPS; s++) {
            int tracks = be.tracks(s);
            for (int t = 0; t < Controls.Cams.TRACKS; t++) {
                if ((tracks & 1 << t) != 0) {
                    this.about("pin", Axis.XP, 45.0F * s, (t - 1.5F) * 2.5F * PX, 0.0F, 0.0F);
                }
            }
        }
        this.pose.popPose();
    }

    private void arm(Carriers.Arm arm, double time, float partial) {
        float yaw = Mth.lerp(partial, arm.yawO, arm.yaw);
        float reach = Mth.clamp((float) (time - arm.reachAt) / 9.0F, 0.0F, 1.0F);
        float dip = Mth.sin(reach * Mth.PI);
        this.pose.pushPose();
        this.pose.translate(0.5F, 0.0F, 0.5F);
        this.pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        this.pose.translate(-0.5F, 0.0F, -0.5F);
        this.part("arm_post");
        this.pose.translate(0.5F, 14.2F * PX, 0.5F);
        this.pose.mulPose(Axis.XP.rotationDegrees(-16.0F * dip));
        this.pose.translate(-0.5F, -14.2F * PX, -0.5F);
        this.part("arm_boom");
        this.moved("arm_claw", 0.0F, -1.0F * PX * dip, 0.0F);
        if (!arm.held().isEmpty()) {
            this.pose.translate(0.5F, (2.6F - dip) * PX, -7.25F * PX);
            this.item(arm, arm.held(), 0.55F);
        }
        this.pose.popPose();
    }

    /** Down hard, a moment there, and slowly up again: 1 up, 0 down. */
    private static float stroke(float since, float fall, float hold, float rise) {
        if (since < fall) {
            float t = since / fall;
            return 1.0F - t * t;
        }
        float t = Mth.clamp((since - fall - hold) / rise, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private void machine(ClockMachine machine, float angle, double time) {
        float since = (float) (time - machine.struckAt);
        ItemStack in = machine.items().getStackInSlot(ClockMachine.INPUT);
        switch (machine.kind()) {
            case SAWMILL -> {
                this.about("blade", Axis.XP, -angle * 3.0F, 0.0F, 2.5F * PX, 0.0F);
                if (!in.isEmpty()) {
                    this.pose.pushPose();
                    this.pose.translate(0.5F, 13.0F * PX, 0.72F + 0.04F * Mth.sin(angle * Mth.DEG_TO_RAD));
                    this.item(machine, in, in.getItem() instanceof BlockItem ? 0.55F : 0.5F);
                    this.pose.popPose();
                }
            }
            case GRINDER -> this.about("runner", Axis.YP, angle * 0.6F, 0.0F, 0.0F, 0.0F);
            case LOOM -> {
                this.moved("heddle", 0.0F, 0.9F * PX * Mth.sin(angle * Mth.DEG_TO_RAD * 2.0F), 0.0F);
                this.about("warp_beam", Axis.XP, angle, 0.0F, 2.4F * PX, 6.0F * PX);
            }
            case HAMMER -> {
                this.moved("hammer", 0.0F, 5.0F * PX * stroke(since, 1.6F, 2.0F, 10.0F), 0.0F);
                this.laid(machine, in, 9.3F, 6.5F);
            }
            case PRESS -> {
                float up = stroke(since, 5.0F, 4.0F, 9.0F);
                this.moved("press_plate", 0.0F, (5.0F * up - 1.0F) * PX, 0.0F);
                this.about("screw", Axis.YP, up * 180.0F, 0.0F, (5.0F * up - 1.0F) * PX, 0.0F);
                this.laid(machine, in, 7.3F, 8.0F);
            }
        }
    }

    /** What it is to work on, flat on its bed. */
    private void laid(ClockMachine machine, ItemStack stack, float y, float z) {
        if (!stack.isEmpty()) {
            this.pose.pushPose();
            this.pose.translate(0.5F, y * PX, z * PX);
            this.pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            this.item(machine, stack, 0.5F);
            this.pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(KineticBlockEntity be) {
        AABB box = new AABB(be.getBlockPos());
        if (be instanceof Generators.Mill) {
            return box.inflate(2.6D);
        }
        if (be instanceof Generators.Wheel) {
            return box.inflate(1.6D);
        }
        if (be instanceof Stores.Weight weight) {
            return box.expandTowards(0.0D, -weight.drop() - 1, 0.0D);
        }
        return be instanceof Carriers.Arm || be instanceof ClockMachine || be instanceof Generators.Furnace ? box.inflate(1.0D) : box;
    }
}
