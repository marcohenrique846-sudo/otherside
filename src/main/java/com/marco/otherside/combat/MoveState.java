package com.marco.otherside.combat;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/** A blow under way on the server (a player's or an armed monster's), and the combo it belongs to. */
public final class MoveState {

    @Nullable
    Move move;
    /** Ticks into the move ({@link #speed} a tick: the monsters swing slower). */
    float time;
    float speed = 1.0F;
    /** The direction of a dodge (degrees, the way the yaw counts). */
    float angle;
    /** The blow of the combo the next click strikes, and ticks since the last blow ended. */
    int combo;
    int sinceEnd = 100;
    /** A click while the blow was under way: the next one follows as soon as it ends. */
    boolean queued;
    /** Who the current swing has hit (each once per strike). */
    final Set<Integer> hit = new HashSet<>();

    @Nullable
    public Move move() {
        return this.move;
    }

    public boolean busy() {
        return this.move != null;
    }

    public float time() {
        return this.time;
    }

    public int combo() {
        return this.combo;
    }

    void start(Move move, float speed, float angle) {
        this.move = move;
        this.time = 0.0F;
        this.speed = speed;
        this.angle = angle;
        this.queued = false;
        this.hit.clear();
    }

    void stop() {
        this.move = null;
        this.sinceEnd = 0;
        this.hit.clear();
    }
}
