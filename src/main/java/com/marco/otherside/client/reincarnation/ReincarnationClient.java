package com.marco.otherside.client.reincarnation;

import com.marco.otherside.reincarnation.Reincarnation;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/** The client side of the reincarnation: the points and the soul's archive as the server told them. */
public final class ReincarnationClient {

    @Nullable
    private static Reincarnation.Sync state;
    /** When the archive last changed (the page glows). */
    static long changedAt;

    private ReincarnationClient() {
    }

    public static void init() {
        Reincarnation.clientSync = sync -> {
            if (state != null && (sync.archive() != state.archive() || sync.items().size() != state.items().size() || sync.awakened() != state.awakened())) {
                changedAt = net.minecraft.Util.getMillis();
            }
            state = sync;
        };
    }

    @Nullable
    public static Reincarnation.Sync state() {
        return state;
    }

    public static void send(int action, int value) {
        PacketDistributor.sendToServer(new Reincarnation.Action(action, value));
    }
}
