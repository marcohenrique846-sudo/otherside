package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 1.74.0: how the Little Angel (the armoured angel, {@code mesh/angel.json}) holds itself: the animations made in Blockbench
 * ({@code mesh/angel_anim.json}) mixed for what it is doing. Kept apart from the renderer so the tests can pose it.
 * <ul>
 * <li>"flutuar" always (it fades out for the arrival and the death), "bater_asas" over it as it flies hard;</li>
 * <li>the attack's own animation from the tick the attack began, faded in over a few ticks while the one before fades out;</li>
 * <li>"roubada" on its left arm while it holds a stolen sword;</li>
 * <li>its head turned toward its prey.</li>
 * </ul>
 */
public final class AngelPose {

    public static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "angel");
    /** Ticks an attack's animation takes to come in (and the one before to go). */
    public static final float BLEND = 4.0F;
    /** The left arm and hand: the ones a stolen sword takes over. */
    private static final Set<String> LEFT_ARM = Set.of("braco_esquerdo", "antebraco_esquerdo", "giro_antebraco_esquerdo",
            "mao_esquerda", "manga_esquerda", "polegar_1_esquerda", "polegar_2_esquerda",
            "indicador_1_esquerda", "indicador_2_esquerda", "indicador_3_esquerda", "medio_1_esquerda", "medio_2_esquerda",
            "medio_3_esquerda", "anelar_1_esquerda", "anelar_2_esquerda", "anelar_3_esquerda", "minimo_1_esquerda",
            "minimo_2_esquerda", "minimo_3_esquerda");

    /**
     * What it is doing: its age; its state and the ticks in it, and the state before and the ticks that one had run; how hard
     * it flies (0..1); where its head looks (degrees from its body); the ticks since it fell (negative: alive); and whether it
     * holds a stolen sword.
     */
    public record Doing(float age, int state, float stateAge, int previous, float previousAge, float flap, float headYaw,
                        float headPitch, float death, boolean stolen) {
        /** Hovering with nothing to do (the bestiary's picture of it). */
        public static Doing idle(float age) {
            return new Doing(age, LittleAngelEntity.STATE_IDLE, 100.0F, LittleAngelEntity.STATE_IDLE, 100.0F, 0.0F, 0.0F, 0.0F, -1.0F, false);
        }
    }

    private AngelPose() {
    }

    /** The animation of a state (null: none of its own). A stolen sword is thrown with the left hand. */
    @Nullable
    public static String clipFor(int state, boolean stolen) {
        return switch (state) {
            case LittleAngelEntity.STATE_DESCENDING, LittleAngelEntity.STATE_DORMANT -> "chegada";
            case LittleAngelEntity.STATE_SLASH -> "corte";
            case LittleAngelEntity.STATE_TELEPORT -> "investida";
            case LittleAngelEntity.STATE_SPEARS -> "lancas";
            case LittleAngelEntity.STATE_FEATHERS -> "penas";
            case LittleAngelEntity.STATE_SWORD_THROW -> stolen ? "arremesso_esquerdo" : "arremesso";
            case LittleAngelEntity.STATE_STEAL -> "roubo";
            case LittleAngelEntity.STATE_ASCEND -> "ascensao";
            case LittleAngelEntity.STATE_SPEAR_RAIN -> "chuva";
            case LittleAngelEntity.STATE_JUDGMENT -> "julgamento";
            case LittleAngelEntity.STATE_HALO_BURST -> "explosao";
            case LittleAngelEntity.STATE_LEAVING -> "partida";
            case LittleAngelEntity.STATE_RAY -> "raio";
            case LittleAngelEntity.STATE_HALOS -> "aureolas";
            case LittleAngelEntity.STATE_CROSS -> "cruz";
            case LittleAngelEntity.STATE_PHANTOM -> "fantasma";
            case LittleAngelEntity.STATE_SINGULARITY -> "gravidade";
            case LittleAngelEntity.STATE_WRATH -> "ira";
            default -> null;
        };
    }

    public static BlockbenchMesh.Pose pose(BlockbenchMesh mesh, MeshAnimation anims, Doing d) {
        BlockbenchMesh.Pose p = mesh.pose();
        boolean dead = d.death() >= 0.0F;
        String now = dead ? "morte" : clipFor(d.state(), d.stolen());
        String before = clipFor(d.previous(), d.stolen());
        boolean arriving = "chegada".equals(now);
        float since = dead ? d.death() : d.stateAge();
        // the arrival begins where it begins; everything else eases in
        float in = arriving ? 1.0F : Mth.clamp(since / BLEND, 0.0F, 1.0F);
        in = in * in * (3.0F - 2.0F * in);
        float idle = dead ? 1.0F - in : arriving ? Mth.clamp((since - 92.0F) / 18.0F, 0.0F, 1.0F) : 1.0F;
        float flap = dead || arriving ? 0.0F : Mth.clamp(d.flap(), 0.0F, 1.0F);

        apply(mesh, anims, p, "flutuar", d.age(), idle * (1.0F - 0.75F * flap), null);
        apply(mesh, anims, p, "bater_asas", d.age(), flap, null);

        boolean holds = d.stolen() && !dead && !arriving && !"arremesso_esquerdo".equals(now);
        Predicate<String> rest = holds ? bone -> !LEFT_ARM.contains(bone) : null;
        if (now != null) {
            apply(mesh, anims, p, now, since, in, rest);
        }
        if (in < 1.0F && before != null) {
            float then = dead ? d.stateAge() : d.previousAge() + d.stateAge();
            apply(mesh, anims, p, before, then, 1.0F - in, rest);
        }
        if (holds) {
            apply(mesh, anims, p, "roubada", d.age(), 1.0F, LEFT_ARM::contains);
        }
        // the head follows its prey: wholly while it hovers, a little in the middle of an attack
        float look = dead || arriving ? 0.0F : now == null ? 1.0F : 0.35F;
        float yaw = Mth.clamp(d.headYaw(), -60.0F, 60.0F) * Mth.DEG_TO_RAD * look;
        float pitch = Mth.clamp(d.headPitch(), -35.0F, 35.0F) * Mth.DEG_TO_RAD * look;
        p.rotate(mesh.bone("pescoco"), -pitch * 0.2F, -yaw * 0.25F, 0.0F);
        p.rotate(mesh.bone("cabeca"), -pitch * 0.45F, -yaw * 0.55F, 0.0F);
        return p;
    }

    private static void apply(BlockbenchMesh mesh, MeshAnimation anims, BlockbenchMesh.Pose pose, String name, float tick,
                              float weight, @Nullable Predicate<String> which) {
        MeshAnimation.Clip clip = anims.clip(name);
        if (clip != null && weight > 0.0F) {
            clip.apply(mesh, pose, tick, weight, which);
        }
    }
}
