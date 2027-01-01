package com.marco.otherside.client.rift;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.core.BlockPos;

import java.util.function.BooleanSupplier;

/** In place of "Loading terrain" while one falls from one world into the other: the white at the end of the tunnel, until the land is there. */
final class RiftScreen extends ReceivingLevelScreen {

    /** The longest it waits for the land round the landing once the game says the world is there, and altogether (milliseconds). */
    private static final long LAND = 7000L;
    private static final long MOST = 15000L;

    private final BooleanSupplier received;
    private final boolean toEden;
    private final long since = System.currentTimeMillis();
    private long there = -1L;
    private int settled;

    RiftScreen(BooleanSupplier received, Reason reason, boolean toEden) {
        super(received, reason);
        this.received = received;
        this.toEden = toEden;
    }

    @Override
    public void tick() {
        long now = System.currentTimeMillis();
        if (this.there < 0L && this.received.getAsBoolean()) {
            this.there = now;
        }
        // (a few ticks more, for what has come to be drawn)
        this.settled = this.there >= 0L && land() ? this.settled + 1 : 0;
        if (this.settled > 12 || this.there >= 0L && now - this.there > LAND || now - this.since > MOST) {
            this.onClose();
        }
    }

    /** Whether the land one is about to look down on has come. */
    private boolean land() {
        if (this.minecraft.level == null || this.minecraft.player == null) {
            return false;
        }
        int around = Math.min(4, this.minecraft.options.getEffectiveRenderDistance() - 1);
        int x = this.minecraft.player.chunkPosition().x, z = this.minecraft.player.chunkPosition().z;
        for (int i = -around; i <= around; i++) {
            for (int j = -around; j <= around; j++) {
                if (!this.minecraft.level.getChunkSource().hasChunk(x + i, z + j)) {
                    return false;
                }
            }
        }
        BlockPos feet = this.minecraft.player.blockPosition();
        return this.minecraft.levelRenderer.isSectionCompiled(feet.below());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        RiftTunnel.paper(g, (System.currentTimeMillis() - this.since) / 50.0F, 1.0F, this.toEden ? RiftTunnel.WHITE : RiftTunnel.WHITE_HOME, this.toEden);
        RiftTunnel.petals(g, 1.0F, this.toEden);
    }
}
