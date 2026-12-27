package com.marco.otherside.client;

import com.marco.otherside.nether.FrozenSpires;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/**
 * 1.95.0: the Nether's own light is orange, on snow and ice too. In the Frozen Spires it turns cold and a little brighter (as
 * snow throws light back), by and by as one walks in. Done to the game's light map, so it holds with any shader pack.
 */
public final class FrozenLight {

    private static float amount;
    private static float before;

    private FrozenLight() {
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        before = amount;
        if (mc.level == null || mc.player == null || mc.level.dimension() != Level.NETHER) {
            amount = before = 0.0F;
            return;
        }
        BlockPos at = mc.gameRenderer.getMainCamera().getBlockPosition();
        int in = 0;
        for (int i = 0; i < 9; i++) {
            if (FrozenSpires.here(mc.level, at.offset((i % 3 - 1) * 12, 0, (i / 3 - 1) * 12))) {
                in++;
            }
        }
        amount = Mth.approach(amount, in / 9.0F, 0.04F);
    }

    /** One colour of the light map (before the brightness setting) as it is seen there. */
    public static Vector3f cool(Vector3f light) {
        float k = Mth.lerp(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false), before, amount);
        if (k > 0.0F) {
            float luma = light.x * 0.30F + light.y * 0.59F + light.z * 0.11F;
            // (what is full of light keeps its own colour)
            float share = k * (1.0F - 0.35F * luma);
            float bright = luma * 1.6F;
            light.lerp(new Vector3f(bright * 0.88F, bright, bright * 1.18F), share);
        }
        return light;
    }
}
