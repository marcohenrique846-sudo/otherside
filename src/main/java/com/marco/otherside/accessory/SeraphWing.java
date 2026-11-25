package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * The Seraph Wing (1.58.0), the Little Angel's wing as a back accessory: the Bat Wings' flight and glide (faster, up to
 * {@link #TOP_SPEED}) and two powers on the back-accessory key:
 * <ul>
 *   <li><b>Seraph Dash</b> (gliding): a magic circle opens behind the player and they shoot ahead along the look, hurting
 *       and throwing aside every hostile creature they pass ({@link #DASH_DAMAGE}); recharges in {@link #DASH_COOLDOWN}.</li>
 *   <li><b>Crystal Crown</b> (otherwise): the wings rise for {@link #CROWN_WINDUP} ticks, then spread wide with a flash;
 *       a ring of violet crystals bursts out along the ground under a golden halo, hurting and throwing back every hostile
 *       creature within {@link #CROWN_RADIUS} ({@link #CROWN_DAMAGE}); recharges in {@link #CROWN_COOLDOWN}.</li>
 * </ul>
 * Only creatures that are hostile (monsters, or mobs after the player) are hurt, never players nor tamed animals. The
 * server sends {@link Fx} to everyone near so they all see the effects ({@link #client}).
 */
public final class SeraphWing {

    public static final double TOP_SPEED = 2.2D;
    public static final double DASH_SPEED = 2.6D;
    public static final int DASH_TICKS = 12;
    public static final int DASH_COOLDOWN = 60;
    public static final float DASH_DAMAGE = 8.0F;
    public static final int CROWN_WINDUP = 10;
    public static final int CROWN_COOLDOWN = 300;
    public static final double CROWN_RADIUS = 9.0D;
    public static final float CROWN_DAMAGE = 12.0F;

    public static final int DASH = 0;
    public static final int CROWN = 1;
    /** The crown's crystals burst ({@link Fx} only: the windup is {@link #CROWN}). */
    public static final int CROWN_BURST = 2;

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    /** Client: effects to show ({@code entity} the wearer). */
    public static Consumer<Fx> client = fx -> {
    };

    private static final class State {
        long dashReady;
        long crownReady;
        int dashLeft;
        int crownIn = -1;
        final Set<Integer> dashHit = new HashSet<>();
    }

    private SeraphWing() {
    }

    public static boolean worn(Player player) {
        return Accessories.of(player).getStackInSlot(Accessories.BACK).is(OtherSide.SERAPH_WING_ITEM.get());
    }

    private static State state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    /** Ticks until {@code power} can be used again by {@code player} (server side). */
    public static int cooldown(Player player, int power) {
        State s = state(player);
        long now = player.level().getGameTime();
        return (int) Math.max(0L, (power == DASH ? s.dashReady : s.crownReady) - now);
    }

    /** The back-accessory key: a dash while gliding, the crown otherwise. Returns whether it went off. */
    public static boolean use(ServerPlayer player) {
        if (!worn(player) || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        State s = state(player);
        long now = player.level().getGameTime();
        ServerLevel level = player.serverLevel();
        if (player.isFallFlying()) {
            if (now < s.dashReady && !player.getAbilities().instabuild) {
                return false;
            }
            s.dashReady = now + DASH_COOLDOWN;
            s.dashLeft = DASH_TICKS;
            s.dashHit.clear();
            Vec3 look = player.getLookAngle();
            // (the owner's client moves them; this keeps the server's copy in step until it hears back)
            player.setDeltaMovement(look.scale(DASH_SPEED));
            send(player, DASH, player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D), look);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 0.9F, 1.4F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.6F);
            return true;
        }
        if ((now < s.crownReady && !player.getAbilities().instabuild) || s.crownIn >= 0) {
            return false;
        }
        s.crownReady = now + CROWN_COOLDOWN;
        s.crownIn = CROWN_WINDUP;
        send(player, CROWN, player.position(), player.getLookAngle());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.6F);
        return true;
    }

    /** Every server tick of a player: the dash cutting through what it passes, the crown going off. */
    public static void tick(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s == null) {
            return;
        }
        if (!worn(player) || !player.isAlive()) {
            s.dashLeft = 0;
            s.crownIn = -1;
            return;
        }
        ServerLevel level = player.serverLevel();
        if (s.dashLeft > 0) {
            s.dashLeft--;
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.0D), e -> hostile(player, e))) {
                if (s.dashHit.add(target.getId())) {
                    target.hurt(level.damageSources().indirectMagic(player, player), DASH_DAMAGE);
                    Vec3 aside = target.position().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                    target.push(aside.x * 0.9D, 0.45D, aside.z * 0.9D);
                    target.hurtMarked = true;
                    level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY(0.6D), target.getZ(), 10, 0.2D, 0.3D, 0.2D, 0.15D);
                }
            }
        }
        if (s.crownIn >= 0) {
            if (s.crownIn-- == 0) {
                crown(player, level);
            } else {
                player.resetFallDistance();
            }
        }
    }

    private static void crown(ServerPlayer player, ServerLevel level) {
        Vec3 at = player.position();
        send(player, CROWN_BURST, at, player.getLookAngle());
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.0F, 0.7F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2F, 1.4F);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(CROWN_RADIUS, 4.0D, CROWN_RADIUS),
                e -> hostile(player, e) && e.distanceToSqr(player) <= CROWN_RADIUS * CROWN_RADIUS)) {
            target.hurt(level.damageSources().indirectMagic(player, player), CROWN_DAMAGE);
            Vec3 out = target.position().subtract(at).multiply(1.0D, 0.0D, 1.0D);
            out = out.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : out.normalize();
            target.push(out.x * 1.3D, 0.6D, out.z * 1.3D);
            target.hurtMarked = true;
        }
    }

    /** Whether the wing's powers hurt {@code e}: hostile creatures only (monsters, or mobs after the wearer). */
    public static boolean hostile(Player wearer, LivingEntity e) {
        if (e == wearer || !e.isAlive() || e instanceof Player || e.isAlliedTo(wearer)) {
            return false;
        }
        if (e instanceof TamableAnimal tame && tame.isTame()) {
            return false;
        }
        return e instanceof Enemy || e instanceof Mob mob && mob.getTarget() == wearer;
    }

    private static void send(ServerPlayer player, int kind, Vec3 at, Vec3 dir) {
        Fx fx = new Fx(player.getId(), kind, (float) at.x, (float) at.y, (float) at.z, (float) dir.x, (float) dir.y, (float) dir.z);
        for (ServerPlayer viewer : player.serverLevel().players()) {
            if (viewer.distanceToSqr(player) < 128.0D * 128.0D && viewer.connection != null && viewer.connection.hasChannel(Fx.TYPE)) {
                viewer.connection.send(fx);
            }
        }
    }

    public static void forget(Player player) {
        STATES.remove(player.getUUID());
    }

    // ---------------------------------------------------------------------
    // Network
    // ---------------------------------------------------------------------

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Use.TYPE, Use.CODEC, SeraphWing::handleUse);
        registrar.playToClient(Fx.TYPE, Fx.CODEC, (payload, context) -> client.accept(payload));
    }

    private static void handleUse(Use payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            use(player);
        }
    }

    /** Client to server: the back-accessory key with the Seraph Wing worn. */
    public record Use() implements CustomPacketPayload {
        public static final Type<Use> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "seraph_wing_use"));
        public static final StreamCodec<FriendlyByteBuf, Use> CODEC = StreamCodec.unit(new Use());

        @Override
        public Type<Use> type() {
            return TYPE;
        }
    }

    /** Server to client: a power of the wing worn by {@code entity} went off at {@code (x, y, z)}, along {@code (dx, dy, dz)}. */
    public record Fx(int entity, int kind, float x, float y, float z, float dx, float dy, float dz) implements CustomPacketPayload {
        public static final Type<Fx> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "seraph_wing_fx"));
        public static final StreamCodec<FriendlyByteBuf, Fx> CODEC = CustomPacketPayload.codec(
                (f, buf) -> {
                    buf.writeVarInt(f.entity);
                    buf.writeVarInt(f.kind);
                    buf.writeFloat(f.x);
                    buf.writeFloat(f.y);
                    buf.writeFloat(f.z);
                    buf.writeFloat(f.dx);
                    buf.writeFloat(f.dy);
                    buf.writeFloat(f.dz);
                },
                buf -> new Fx(buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                        buf.readFloat(), buf.readFloat()));

        @Override
        public Type<Fx> type() {
            return TYPE;
        }
    }
}
