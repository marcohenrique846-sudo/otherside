package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.DuneGuardianEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 1.98.0: how the Dune Guardian stands at any moment, from the animations made with her model in Blockbench ({@code
 * mesh/dune_guardian_anim.json}, {@code tools/dune_guardian/motion.js}): one eases into the next, her face plays apart from
 * her body (lids, brows, one mouth or another), she blinks, and her irises slide in their sockets after whoever she watches.
 */
public final class GuardianPose {

    public static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "dune_guardian");
    /** Ticks of easing from one thing into the next. */
    private static final float EASE = 5.0F;
    /** Ticks of her stride for each unit the game counts her walk by. */
    private static final float STRIDE = 3.0F;

    /**
     * What she is doing.
     *
     * @param walk  how far she has walked; {@code pace}: how briskly (0..1)
     * @param gaze  where she looks past where her head is turned (degrees, to her right and up)
     * @param death ticks since she fell, or -1
     */
    public record Doing(float age, int state, float stateAge, int previous, float previousAge, float walk, float pace, float headYaw, float headPitch,
                        float gazeYaw, float gazePitch, boolean fighting, boolean enraged, float death) {

        public static Doing idle(float age) {
            return new Doing(age, DuneGuardianEntity.STATE_IDLE, 1000.0F, DuneGuardianEntity.STATE_IDLE, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, false, -1.0F);
        }

        public Doing back(float ticks) {
            return new Doing(this.age - ticks, this.state, Math.max(0.0F, this.stateAge - ticks), this.previous, this.previousAge, this.walk, this.pace, this.headYaw,
                    this.headPitch, this.gazeYaw, this.gazePitch, this.fighting, this.enraged, this.death);
        }
    }

    private GuardianPose() {
    }

    public static BlockbenchMesh.Pose pose(BlockbenchMesh mesh, MeshAnimation anims, Doing d) {
        BlockbenchMesh.Pose p = mesh.pose();
        if (d.death() >= 0.0F) {
            float in = smooth(d.death() / 4.0F);
            body(mesh, anims, p, d, d.state(), d.stateAge(), 1.0F - in);
            play(mesh, anims, p, "morrer", d.death(), in);
            face(mesh, anims, p, d.death() < 26.0F ? "rosto_dor" : "rosto_triste", 1.0F);
            play(mesh, anims, p, "rosto_piscar", 0.0F, smooth((d.death() - 44.0F) / 16.0F) * 0.65F);
            return p;
        }
        float in = d.state() == DuneGuardianEntity.STATE_IDLE && d.stateAge() > 100.0F ? 1.0F : smooth(d.stateAge() / ease(d.state()));
        if (in < 1.0F) {
            body(mesh, anims, p, d, d.previous(), d.previousAge() + d.stateAge(), 1.0F - in);
        }
        body(mesh, anims, p, d, d.state(), d.stateAge(), in);

        // her head follows whoever she watches, less while her body has a move of its own to make
        float free = d.state() == DuneGuardianEntity.STATE_IDLE ? 1.0F : aloft(d.state()) ? 0.7F : d.state() == DuneGuardianEntity.STATE_THRONE ? 0.0F : 0.25F;
        float yaw = Mth.clamp(d.headYaw(), -65.0F, 65.0F) * Mth.DEG_TO_RAD * free;
        float pitch = Mth.clamp(d.headPitch(), -40.0F, 40.0F) * Mth.DEG_TO_RAD * free;
        p.rotate(mesh.bone("tronco"), 0.0F, -yaw * 0.2F, 0.0F);
        p.rotate(mesh.bone("pescoco"), -pitch * 0.3F, -yaw * 0.25F, 0.0F);
        p.rotate(mesh.bone("cabeca"), -pitch * 0.7F, -yaw * 0.55F, 0.0F);

        expression(mesh, anims, p, d);
        gaze(mesh, p, d);
        return p;
    }

    private static float ease(int state) {
        return switch (state) {
            // struck out of the last move, no time to lose
            case DuneGuardianEntity.STATE_COMBO_2, DuneGuardianEntity.STATE_COMBO_3 -> 3.0F;
            case DuneGuardianEntity.STATE_LAND -> 1.5F;
            case DuneGuardianEntity.STATE_AWAKEN, DuneGuardianEntity.STATE_THRONE -> 0.5F;
            case DuneGuardianEntity.STATE_DESCEND -> 12.0F;
            case DuneGuardianEntity.STATE_STUNNED, DuneGuardianEntity.STATE_ENRAGE -> 9.0F;
            default -> EASE;
        };
    }

    private static boolean aloft(int s) {
        return s == DuneGuardianEntity.STATE_VORTEX || s == DuneGuardianEntity.STATE_RAY || s == DuneGuardianEntity.STATE_SUN || s == DuneGuardianEntity.STATE_RISE;
    }

    private static void body(BlockbenchMesh mesh, MeshAnimation anims, BlockbenchMesh.Pose p, Doing d, int state, float t, float w) {
        if (w <= 0.001F) {
            return;
        }
        switch (state) {
            case DuneGuardianEntity.STATE_AWAKEN -> play(mesh, anims, p, "despertar", t, w);
            case DuneGuardianEntity.STATE_THRONE -> play(mesh, anims, p, "trono", d.age(), w);
            case DuneGuardianEntity.STATE_DESCEND -> play(mesh, anims, p, "levantar", t, w);
            case DuneGuardianEntity.STATE_ENRAGE -> play(mesh, anims, p, "despertar", t + DuneGuardianEntity.ENRAGE_FROM, w);
            case DuneGuardianEntity.STATE_COMBO_1 -> play(mesh, anims, p, "golpe1", t, w);
            case DuneGuardianEntity.STATE_COMBO_2 -> play(mesh, anims, p, "golpe2", t, w);
            case DuneGuardianEntity.STATE_COMBO_3 -> play(mesh, anims, p, "golpe3", t, w);
            case DuneGuardianEntity.STATE_TAIL -> play(mesh, anims, p, "cauda", t, w);
            case DuneGuardianEntity.STATE_RISE -> {
                float fly = smooth((t - DuneGuardianEntity.RISE_TICKS + 4.0F) / 6.0F);
                play(mesh, anims, p, "subir", t, w * (1.0F - fly));
                play(mesh, anims, p, "voar", d.age(), w * fly);
            }
            case DuneGuardianEntity.STATE_DIVE -> play(mesh, anims, p, "mergulho", t, w);
            case DuneGuardianEntity.STATE_LAND -> play(mesh, anims, p, "pouso", t, w);
            case DuneGuardianEntity.STATE_FEATHERS -> play(mesh, anims, p, "penas", t, w);
            case DuneGuardianEntity.STATE_OBELISKS -> play(mesh, anims, p, "obeliscos", t, w);
            case DuneGuardianEntity.STATE_SUMMON -> play(mesh, anims, p, "invocar", t, w);
            case DuneGuardianEntity.STATE_VORTEX -> play(mesh, anims, p, "vortice", t, w);
            case DuneGuardianEntity.STATE_RAY -> play(mesh, anims, p, "raio", t, w);
            case DuneGuardianEntity.STATE_SUN -> play(mesh, anims, p, "sol", t, w);
            case DuneGuardianEntity.STATE_STUNNED -> play(mesh, anims, p, "atordoada", t, w);
            default -> {
                float walk = smooth(d.pace() * 2.2F);
                play(mesh, anims, p, "parado", d.age(), w * (1.0F - walk));
                play(mesh, anims, p, "andar", d.walk() * STRIDE, w * walk);
            }
        }
    }

    private static void play(BlockbenchMesh mesh, MeshAnimation anims, BlockbenchMesh.Pose p, String name, float tick, float w) {
        MeshAnimation.Clip clip = anims.clip(name);
        if (clip != null && w > 0.001F) {
            clip.apply(mesh, p, tick, w);
        }
    }

    // --- Her face

    private static void face(BlockbenchMesh mesh, MeshAnimation anims, BlockbenchMesh.Pose p, String name, float w) {
        if (name != null) {
            play(mesh, anims, p, name, 0.0F, w);
        }
    }

    /** The face she makes {@code t} ticks into {@code state} (null: at rest). */
    private static String expressionOf(Doing d, int state, float t) {
        return switch (state) {
            case DuneGuardianEntity.STATE_AWAKEN -> t < 30.0F ? null : t < 44.0F ? "rosto_bravo" : t < 66.0F ? "rosto_grito" : t < 92.0F ? "rosto_sorriso" : "rosto_bravo";
            case DuneGuardianEntity.STATE_THRONE -> null;
            case DuneGuardianEntity.STATE_DESCEND -> t < 26.0F ? null : t < 58.0F ? "rosto_sorriso" : t < 86.0F ? "rosto_bravo" : t < 104.0F ? "rosto_ataque"
                    : t < 126.0F ? "rosto_sorriso" : t < 146.0F ? "rosto_grito" : "rosto_bravo";
            case DuneGuardianEntity.STATE_ENRAGE -> t < 15.0F ? "rosto_dor" : t < 44.0F ? "rosto_grito" : "rosto_ataque";
            case DuneGuardianEntity.STATE_COMBO_1 -> t < 6.0F ? "rosto_bravo" : "rosto_ataque";
            case DuneGuardianEntity.STATE_COMBO_2, DuneGuardianEntity.STATE_TAIL -> "rosto_ataque";
            case DuneGuardianEntity.STATE_COMBO_3 -> t < 12.0F || t > 24.0F ? "rosto_ataque" : "rosto_grito";
            case DuneGuardianEntity.STATE_RISE -> t > 24.0F ? "rosto_sorriso" : "rosto_bravo";
            case DuneGuardianEntity.STATE_DIVE -> "rosto_grito";
            case DuneGuardianEntity.STATE_LAND -> t < 12.0F ? "rosto_ataque" : "rosto_bravo";
            case DuneGuardianEntity.STATE_FEATHERS -> t > 12.0F && t < 20.0F ? "rosto_grito" : "rosto_bravo";
            case DuneGuardianEntity.STATE_OBELISKS -> t > 11.0F && t < 18.0F ? "rosto_ataque" : "rosto_bravo";
            case DuneGuardianEntity.STATE_SUMMON -> "rosto_sorriso";
            case DuneGuardianEntity.STATE_VORTEX, DuneGuardianEntity.STATE_RAY -> "rosto_ataque";
            case DuneGuardianEntity.STATE_SUN -> t > DuneGuardianEntity.SUN_JUDGEMENT - 6 ? "rosto_grito" : "rosto_bravo";
            case DuneGuardianEntity.STATE_STUNNED -> t < 8.0F ? "rosto_surpresa" : "rosto_dor";
            default -> d.enraged() || d.fighting() ? "rosto_bravo" : null;
        };
    }

    private static void expression(BlockbenchMesh mesh, MeshAnimation anims, BlockbenchMesh.Pose p, Doing d) {
        // each look comes over the last in a few ticks
        String now = expressionOf(d, d.state(), d.stateAge());
        String before = d.stateAge() > 3.0F ? expressionOf(d, d.state(), d.stateAge() - 3.0F) : expressionOf(d, d.previous(), d.previousAge());
        if (java.util.Objects.equals(now, before)) {
            face(mesh, anims, p, now, 1.0F);
        } else {
            float k = 0.0F;
            for (int i = 0; i < 3; i++) {
                float then = d.stateAge() - i;
                if (then >= 0.0F && java.util.Objects.equals(expressionOf(d, d.state(), then), now)) {
                    k += 1.0F / 3.0F;
                } else {
                    break;
                }
            }
            k = Mth.clamp(k, 0.0F, 1.0F);
            face(mesh, anims, p, before, 1.0F - k);
            face(mesh, anims, p, now, k);
        }
        // her eyes stay shut while she sleeps on the altar, and open slowly
        float shut = 0.0F;
        if (d.state() == DuneGuardianEntity.STATE_AWAKEN) {
            shut = 1.0F - smooth((d.stateAge() - 22.0F) / 7.0F);
        } else if (d.state() == DuneGuardianEntity.STATE_THRONE) {
            shut = 1.0F;
        } else if (d.state() == DuneGuardianEntity.STATE_DESCEND) {
            // open: a slit first, then all the way
            float t = d.stateAge() - DuneGuardianEntity.DESCEND_EYES;
            shut = 1.0F - 0.4F * smooth(t / 5.0F) - 0.6F * smooth((t - 9.0F) / 5.0F);
        }
        // she blinks now and then, sometimes twice
        float beat = d.age() % 97.0F;
        float blink = Math.max(1.0F - Math.abs(beat - 3.0F) / 2.4F, d.age() % 291.0F < 97.0F ? 1.0F - Math.abs(beat - 10.0F) / 2.4F : 0.0F);
        play(mesh, anims, p, "rosto_piscar", 0.0F, Mth.clamp(Math.max(shut, blink), 0.0F, 1.0F));
    }

    private static void gaze(BlockbenchMesh mesh, BlockbenchMesh.Pose p, Doing d) {
        // small darts of the eye, so that it is never quite still
        float dart = d.age() * 0.045F;
        int step = Mth.floor(dart);
        float to = smooth((dart - step) * 7.0F);
        float jx = Mth.lerp(to, jitter(step - 1), jitter(step)) * 0.16F;
        float jy = Mth.lerp(to, jitter(step + 57), jitter(step + 58)) * 0.08F;
        float x = Mth.clamp(d.gazeYaw() / 32.0F, -1.0F, 1.0F) * 0.95F + jx;
        float y = Mth.clamp(d.gazePitch() / 30.0F, -1.0F, 1.0F) * 0.45F + jy;
        p.move(mesh.bone("iris_D"), x, y, 0.0F);
        p.move(mesh.bone("iris_E"), x, y, 0.0F);
    }

    private static float jitter(int i) {
        return Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F) * 2.0F - 1.0F;
    }

    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
