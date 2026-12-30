package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.joml.Vector3f;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The magic system, unlocked by reading the Magic Book (see {@link MagicData}): the server side of casting,
 * learning and training spells, mana refilling, and keeping the client's copy in sync.
 */
public final class Magic {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<MagicData>> DATA = ATTACHMENTS.register("magic",
            () -> AttachmentType.serializable(MagicData::new).copyOnDeath().build());
    /** Magic XP for a cast, and extra when it hit a hostile mob. */
    public static final int XP_PER_CAST = 1;
    public static final int XP_PER_HIT = 2;
    /** Shortest time between two casts, whatever the spells. */
    private static final int GLOBAL_COOLDOWN = 8;
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.45F, 0.95F, 1.0F), 1.0F);
    /** Practice and Magic XP from a cast are multiplied by this while a grimoire is equipped. */
    public static final int GRIMOIRE_TRAINING = 2;

    /** Client: a player cast a spell (set by the client setup: they raise their arm). */
    public static Consumer<MagicPayloads.Cast> clientCast = payload -> {
    };

    /** Client: a player cast a spell from their grimoire (its entity id; set by the client setup). */
    public static java.util.function.IntConsumer clientGrimoireCast = id -> {
    };

    /** Client: receives the player's own magic (set by the client setup). */
    public static Consumer<MagicPayloads.Sync> clientSync = payload -> {
    };

    private Magic() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(Magic::registerPayloads);
        NeoForge.EVENT_BUS.addListener(Magic::onPlayerTick);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> sync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> sync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            SpellMenu.forget(e.getEntity());
            sync(e.getEntity());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SpellMenu.forget(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getEntity() instanceof Player player) {
                SpellMenu.forget(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(Cataclysm::onServerTick);
        NeoForge.EVENT_BUS.addListener(Judgment::onServerTick);
        NeoForge.EVENT_BUS.addListener(UtilitySpells::onServerTick);
        NeoForge.EVENT_BUS.addListener(Meteor::onServerTick);
        NeoForge.EVENT_BUS.addListener(Building::onServerTick);
        NeoForge.EVENT_BUS.addListener(Shaping::onServerTick);
        NeoForge.EVENT_BUS.addListener(Tentacles::onServerTick);
        NeoForge.EVENT_BUS.addListener(Lasso::onServerTick);
        Recruits.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(Barrier::onDamage);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Barrier.forget(e.getEntity().getUUID()));
        MagicPower.register();
        MobSpells.register();
        Grounding.register();
    }

    public static MagicData of(Player player) {
        return player.getData(DATA);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(MagicPayloads.Sync.TYPE, MagicPayloads.Sync.CODEC, (payload, context) -> clientSync.accept(payload));
        registrar.playToServer(MagicPayloads.Action.TYPE, MagicPayloads.Action.CODEC, Magic::handleAction);
        registrar.playToClient(MagicPayloads.GrimoireCast.TYPE, MagicPayloads.GrimoireCast.CODEC,
                (payload, context) -> clientGrimoireCast.accept(payload.entity()));
        registrar.playToClient(MagicPayloads.Cast.TYPE, MagicPayloads.Cast.CODEC, (payload, context) -> clientCast.accept(payload));
        registrar.playToServer(SpellMenu.Toggle.TYPE, SpellMenu.Toggle.CODEC, SpellMenu::handleToggle);
        registrar.playToClient(SpellMenu.Shown.TYPE, SpellMenu.Shown.CODEC, (payload, context) -> SpellMenu.client.accept(payload));
        registrar.playToClient(Cataclysm.Shown.TYPE, Cataclysm.Shown.CODEC, (payload, context) -> Cataclysm.client.accept(payload));
        registrar.playToClient(Judgment.Shown.TYPE, Judgment.Shown.CODEC, (payload, context) -> Judgment.client.accept(payload));
        registrar.playToClient(UtilitySpells.Moved.TYPE, UtilitySpells.Moved.CODEC, (payload, context) -> UtilitySpells.clientMoved.accept(payload));
        registrar.playToClient(Meteor.Shown.TYPE, Meteor.Shown.CODEC, (payload, context) -> Meteor.client.accept(payload));
        registrar.playToClient(Building.Built.TYPE, Building.Built.CODEC, (payload, context) -> Building.client.accept(payload));
        registrar.playToClient(Tentacles.Shown.TYPE, Tentacles.Shown.CODEC, (payload, context) -> Tentacles.client.accept(payload));
        registrar.playToClient(Lasso.Shown.TYPE, Lasso.Shown.CODEC, (payload, context) -> Lasso.client.accept(payload));
        registrar.playToServer(Building.Request.TYPE, Building.Request.CODEC, Building.Request::handle);
    }

    /**
     * {@code /ots magic xp set|add <amount> [targets]}, {@code /ots magic mana set <amount> [targets]}, {@code practice}
     * and {@code cooldown} (operators; registered under {@code /ots} by {@link com.marco.otherside.command.OtsCommand}):
     * set the Magic XP, or the mana (above the mana bar's maximum, the maximum goes up with it, to 3000).
     */
    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
        return net.minecraft.commands.Commands.literal("magic").requires(source -> source.hasPermission(2))
                .then(net.minecraft.commands.Commands.literal("xp")
                        .then(net.minecraft.commands.Commands.literal("set").then(amount(false, false)))
                        .then(net.minecraft.commands.Commands.literal("add").then(amount(false, true))))
                .then(net.minecraft.commands.Commands.literal("mana")
                        .then(net.minecraft.commands.Commands.literal("set").then(amount(true, false))))
                .then(net.minecraft.commands.Commands.literal("practice")
                        .then(net.minecraft.commands.Commands.literal("set").then(practice(false)))
                        .then(net.minecraft.commands.Commands.literal("add").then(practice(true))))
                .then(net.minecraft.commands.Commands.literal("cooldown")
                        .then(cooldown(false))
                        .then(cooldown(true)));
    }

    /** The highest Magic Practice level the command sets. */
    public static final int MAX_PRACTICE_LEVEL = MagicData.MAX_PRACTICE_LEVEL;

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> cooldown(boolean on) {
        return net.minecraft.commands.Commands.literal(on ? "on" : "off")
                .executes(c -> setCooldown(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()), !on))
                .then(net.minecraft.commands.Commands.argument("targets", net.minecraft.commands.arguments.EntityArgument.players())
                        .executes(c -> setCooldown(c.getSource(), net.minecraft.commands.arguments.EntityArgument.getPlayers(c, "targets"), !on)));
    }

    /** {@code /magic cooldown off|on [targets]}: the spells' cooldowns taken away (every spell ready at once, always) or back. */
    public static int setCooldown(net.minecraft.commands.CommandSourceStack source, java.util.Collection<ServerPlayer> players, boolean off) {
        for (ServerPlayer player : players) {
            of(player).setNoCooldown(off);
            sync(player);
        }
        String key = off ? "commands.otherside.magic.cooldown_off" : "commands.otherside.magic.cooldown_on";
        if (players.size() == 1) {
            ServerPlayer one = players.iterator().next();
            source.sendSuccess(() -> Component.translatable(key, one.getDisplayName()), true);
        } else {
            source.sendSuccess(() -> Component.translatable(key + "_many", players.size()), true);
        }
        return players.size();
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<net.minecraft.commands.CommandSourceStack, Integer> practice(boolean add) {
        return net.minecraft.commands.Commands.argument("level", com.mojang.brigadier.arguments.IntegerArgumentType.integer(add ? -MAX_PRACTICE_LEVEL : 0, MAX_PRACTICE_LEVEL))
                .executes(c -> setPractice(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()),
                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "level"), add))
                .then(net.minecraft.commands.Commands.argument("targets", net.minecraft.commands.arguments.EntityArgument.players())
                        .executes(c -> setPractice(c.getSource(), net.minecraft.commands.arguments.EntityArgument.getPlayers(c, "targets"),
                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "level"), add)));
    }

    /** {@code /magic practice set|add <level> [targets]}: the Magic Practice level (set, or raised by that many levels). */
    public static int setPractice(net.minecraft.commands.CommandSourceStack source, java.util.Collection<ServerPlayer> players, int level, boolean add) {
        for (ServerPlayer player : players) {
            MagicData data = of(player);
            data.setPracticeLevel(Mth.clamp(add ? data.practiceLevel() + level : level, 0, MAX_PRACTICE_LEVEL));
            sync(player);
        }
        if (players.size() == 1) {
            ServerPlayer one = players.iterator().next();
            source.sendSuccess(() -> Component.translatable("commands.otherside.magic.practice", one.getDisplayName(), of(one).practiceLevel()), true);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.otherside.magic.practice_many", players.size()), true);
        }
        return players.size();
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<net.minecraft.commands.CommandSourceStack, Integer> amount(boolean mana, boolean add) {
        return net.minecraft.commands.Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(add ? -1000000 : 0, 1000000))
                .executes(c -> setMagic(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()),
                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "amount"), mana, add))
                .then(net.minecraft.commands.Commands.argument("targets", net.minecraft.commands.arguments.EntityArgument.players())
                        .executes(c -> setMagic(c.getSource(), net.minecraft.commands.arguments.EntityArgument.getPlayers(c, "targets"),
                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "amount"), mana, add)));
    }

    private static int setMagic(net.minecraft.commands.CommandSourceStack source, java.util.Collection<ServerPlayer> players, int amount, boolean mana, boolean add) {
        for (ServerPlayer player : players) {
            MagicData data = of(player);
            if (mana) {
                data.setManaRaising(amount);
            } else {
                data.setXp(add ? data.getXp() + amount : amount);
            }
            sync(player);
        }
        String key = mana ? "commands.otherside.magic.mana" : add ? "commands.otherside.magic.xp_add" : "commands.otherside.magic.xp";
        if (players.size() == 1) {
            ServerPlayer one = players.iterator().next();
            source.sendSuccess(() -> Component.translatable(key, one.getDisplayName(), mana ? (int) of(one).getMana() : of(one).getXp()), true);
        } else {
            source.sendSuccess(() -> Component.translatable(key + "_many", players.size(), amount), true);
        }
        return players.size();
    }

    private static void handleAction(MagicPayloads.Action action, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        Spell spell = Spell.byIndex(action.spell());
        switch (action.action()) {
            case MagicPayloads.Action.CAST -> cast(player);
            case MagicPayloads.Action.RELEASE -> Judgment.release(player);
            case MagicPayloads.Action.BUILD_MODE -> {
                if (of(player).level(Spell.BUILD) > 0) {
                    Building.choose(player, Building.Shape.byIndex(action.spell()));
                }
            }
            case MagicPayloads.Action.BUILD_UNDO -> {
                if (of(player).level(Spell.BUILD) > 0) {
                    Building.undo(player);
                }
            }
            case MagicPayloads.Action.BUILD_REDO -> {
                if (of(player).level(Spell.BUILD) > 0) {
                    Building.redo(player);
                }
            }
            case MagicPayloads.Action.TRAIN -> train(player, spell);
            case MagicPayloads.Action.PRACTICE -> buyPractice(player, Math.max(1, Math.min(10, action.spell())));
            case MagicPayloads.Action.SELECT -> {
                if (of(player).select(spell)) {
                    sync(player);
                    SpellMenu.chosen(player);
                }
            }
            default -> {
            }
        }
    }

    /** The Magic Book is read: magic unlocked. Returns false if it already was. */
    public static boolean unlock(ServerPlayer player) {
        MagicData data = of(player);
        if (data.isUnlocked()) {
            return false;
        }
        data.unlock();
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2D, player.getZ(), 80, 0.6D, 0.8D, 0.6D, 0.6D);
        level.sendParticles(CYAN, player.getX(), player.getY() + 1.0D, player.getZ(), 30, 0.5D, 0.8D, 0.5D, 0.0D);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.0F);
        sync(player);
        return true;
    }

    /** Buys {@code points} points of Magic Practice with Magic XP ({@link MagicData#PRACTICE_COST} each). */
    public static int buyPractice(ServerPlayer player, int points) {
        MagicData data = of(player);
        int before = data.practiceLevel();
        int bought = data.buyPractice(points);
        if (bought > 0) {
            boolean up = data.practiceLevel() > before;
            player.level().playSound(null, player.blockPosition(), up ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                    up ? 0.5F : 0.4F, up ? 1.8F : 1.2F);
            sync(player);
        }
        return bought;
    }

    /** Learns or trains {@code spell} with Magic XP. */
    public static boolean train(ServerPlayer player, Spell spell) {
        MagicData data = of(player);
        boolean learning = data.level(spell) == 0;
        if (!data.train(spell)) {
            return false;
        }
        if (learning) {
            data.select(spell);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);
        sync(player);
        return true;
    }

    // ---------------------------------------------------------------------
    // Ticking and syncing
    // ---------------------------------------------------------------------

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MagicData data = of(player);
        boolean barrier = Barrier.tick(player);
        boolean held = UtilitySpells.tickFlight(player) || barrier;
        if (!data.isUnlocked() || data.getMana() >= data.getMaxMana() || Morph.isMorphed(player) || held) {
            return; // a shape (Shapeshift) and the Flight spell (below level 3) hold the mana back
        }
        data.setMana(data.getMana() + data.regenPerTick());
        if (player.tickCount % 10 == 0 || data.getMana() >= data.getMaxMana()) {
            sync(player);
        }
    }

    /** Sends the player their own magic. */
    public static void sync(Player player) {
        if (!(player instanceof ServerPlayer sp) || sp.connection == null || !sp.connection.hasChannel(MagicPayloads.Sync.TYPE)) {
            return;
        }
        MagicData data = of(player);
        int[] levels = new int[Spell.count()];
        int[] cooldowns = new int[Spell.count()];
        long now = player.level().getGameTime();
        for (Spell spell : Spell.values()) {
            levels[spell.ordinal()] = data.level(spell);
            cooldowns[spell.ordinal()] = (int) Math.max(0L, data.readyAt(spell) - now);
        }
        sp.connection.send(new MagicPayloads.Sync(data.isUnlocked(), data.getMana(), data.getMaxMana(), data.getGrowth(), data.getXp(),
                levels, data.getSelected().ordinal(), cooldowns, data.getPractice(), data.noCooldown(), data.spellFlight(),
                Building.shape(player).ordinal()));
    }

    // ---------------------------------------------------------------------
    // The grimoire
    // ---------------------------------------------------------------------

    /** The equipped grimoire's power (1: none). */
    public static float grimoirePower(Player player) {
        return com.marco.otherside.accessory.Accessories.grimoire(player).getItem() instanceof com.marco.otherside.item.GrimoireItem grimoire
                ? grimoire.power : 1.0F;
    }

    public static boolean hasGrimoire(Player player) {
        return com.marco.otherside.accessory.Accessories.grimoire(player).getItem() instanceof com.marco.otherside.item.GrimoireItem;
    }

    /** 1.77.0: whether the grimoire's spells can be cast: with a grimoire, or in the Archmage's whole attire. */
    public static boolean knowsGrimoireSpells(Player player) {
        return hasGrimoire(player) || com.marco.otherside.armor.MageAttire.whole(player);
    }

    /**
     * Whether {@code player} can use {@code spell} with what they wear (both sides): the grimoire's spells need a
     * grimoire equipped (or the Archmage's attire), Shapeshift the Druid Gem Necklace (or to be in a shape already, to turn back). The spells they
     * cannot use stay out of the spell menu.
     */
    public static boolean canUse(Player player, Spell spell) {
        if (spell == Spell.MORPH) {
            return Morph.isMorphed(player) || Morph.hasNecklace(player);
        }
        return !spell.grimoire || knowsGrimoireSpells(player);
    }

    /** What {@code spell} does at {@code level} for {@code player} (stronger with a grimoire). */
    public static float power(Player player, Spell spell, int level) {
        return spell.boosted() ? spell.power(level) * grimoirePower(player) : spell.power(level);
    }

    /**
     * Where the grimoire flying around {@code player} (standing at {@code at}) is at {@code time} (game ticks, the same on
     * the server and the clients): circling them about shoulder high, rising and dipping and drifting in and out as it
     * goes. Each player's starts at its own place on the circle. It is only drawn: it goes through walls and creatures and
     * nothing can hit it.
     */
    public static Vec3 grimoirePos(Player player, Vec3 at, double time) {
        double phase = (player.getUUID().getLeastSignificantBits() & 1023L) / 1024.0D * Math.PI * 2.0D;
        double angle = time * GRIMOIRE_ORBIT + phase;
        double radius = GRIMOIRE_RADIUS + Math.sin(time * 0.031D + phase) * 0.18D;
        double height = GRIMOIRE_HEIGHT + Math.sin(time * 0.047D + phase) * 0.25D;
        return at.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    /** The grimoire's flight: radians a tick round its owner (a turn in about 7 seconds), how far out and how high. */
    public static final double GRIMOIRE_ORBIT = 0.045D;
    public static final double GRIMOIRE_RADIUS = 1.15D;
    public static final double GRIMOIRE_HEIGHT = 1.3D;

    /** Where the spells leave from: the grimoire when one is equipped, else the eyes. */
    public static Vec3 castOrigin(Player player) {
        return hasGrimoire(player) ? grimoirePos(player, player.position(), player.level().getGameTime()).add(0.0D, 0.15D, 0.0D) : player.getEyePosition();
    }

    /** A spell leaves the grimoire: a burst of runes in the spell's colour from it, and its pages flip (clients). */
    private static void fromGrimoire(ServerPlayer player, Spell spell) {
        ServerLevel world = player.serverLevel();
        Vec3 at = castOrigin(player);
        DustParticleOptions dust = new DustParticleOptions(new Vector3f((spell.color >> 16 & 255) / 255.0F, (spell.color >> 8 & 255) / 255.0F,
                (spell.color & 255) / 255.0F), 1.2F);
        world.sendParticles(dust, at.x, at.y, at.z, 10, 0.18D, 0.12D, 0.18D, 0.0D);
        world.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.3D, at.z, 14, 0.2D, 0.2D, 0.2D, 0.6D);
        sound(player, SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.2F);
        MagicPayloads.GrimoireCast cast = new MagicPayloads.GrimoireCast(player.getId());
        for (ServerPlayer viewer : world.players()) {
            if (viewer.distanceToSqr(player) < 96.0D * 96.0D && viewer.connection != null && viewer.connection.hasChannel(MagicPayloads.GrimoireCast.TYPE)) {
                viewer.connection.send(cast);
            }
        }
    }

    // ---------------------------------------------------------------------
    // Casting
    // ---------------------------------------------------------------------

    /** Casts the chosen spell. Returns true if it was cast. */
    public static boolean cast(ServerPlayer player) {
        MagicData data = of(player);
        if (!data.isUnlocked() || player.isSpectator() || com.marco.otherside.cyber.Rebirth.robot(player)) {
            return false;
        }
        Spell spell = data.getSelected();
        int level = data.level(spell);
        long now = player.level().getGameTime();
        if (level <= 0) {
            return false;
        }
        if (spell == Spell.MORPH && Morph.isMorphed(player)) {
            // turning back is free and always allowed
            Morph.revert(player);
            sync(player);
            return true;
        }
        net.minecraft.world.phys.BlockHitResult transferTo = null;
        if (spell == Spell.TRANSFER) {
            // marking (or unmarking) the container to empty is free and always allowed
            transferTo = UtilitySpells.aimTransfer(player, level);
            if (transferTo == null) {
                return false;
            }
        }
        if (spell == Spell.FLIGHT && data.spellFlight()) {
            // landing is free and always allowed
            UtilitySpells.stopFlight(player, null);
            castMotion(player, spell);
            return true;
        }
        if (spell == Spell.TENTACLE && Tentacles.holding(player)) {
            // the held creature raised and slammed: free and always allowed
            Tentacles.slam(player);
            castMotion(player, spell);
            return true;
        }
        if (spell == Spell.LASSO && Lasso.tied(player)) {
            // letting the tied creature go is free and always allowed
            Lasso.release(player);
            castMotion(player, spell);
            return true;
        }
        if (spell == Spell.BARRIER && Barrier.up(player)) {
            // lowering it is free and always allowed
            Barrier.lower(player);
            castMotion(player, spell);
            return true;
        }
        if (spell.held() && Judgment.isCharging(player)) {
            return false; // already held
        }
        if (now < data.readyAt(spell)) {
            return false;
        }
        if (spell == Spell.MORPH && !Morph.hasNecklace(player)) {
            player.displayClientMessage(Component.translatable("message.otherside.no_necklace").withStyle(ChatFormatting.GREEN), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return false;
        }
        if (spell.grimoire && !knowsGrimoireSpells(player)) {
            player.displayClientMessage(Component.translatable("message.otherside.no_grimoire").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return false;
        }
        if (defending(player)) {
            player.displayClientMessage(Component.translatable("message.otherside.no_magic_shield").withStyle(ChatFormatting.GRAY), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return false;
        }
        if (spell.merged()) {
            return false; // (a mode of Building now)
        }
        if (data.getMana() < cost(player, spell) && !player.getAbilities().instabuild) {
            player.displayClientMessage(Component.translatable("message.otherside.no_mana").withStyle(ChatFormatting.AQUA), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return false;
        }
        if (spell == Spell.FLIGHT && Grounding.isGrounded(player)) {
            UtilitySpells.startFlight(player); // says why
            return false;
        }
        int moved = 0;
        boolean hit = switch (spell) {
            case ARCANE_BOLT -> arcaneBolt(player, level);
            case MANA_SHIELD -> manaShield(player, level);
            case BLINK -> blink(player, level);
            case HEAL -> heal(player, level);
            case SPIRIT_ROOTS -> spiritRoots(player, level);
            case FLAME -> flame(player, level);
            case GUST -> gust(player, level);
            case FROST -> frost(player, level);
            case MORPH -> Morph.cast(player, level);
            case CATACLYSM -> {
                Cataclysm.cast(player, level);
                yield false;
            }
            case TRANSFER -> {
                moved = UtilitySpells.transfer(player, transferTo);
                yield false;
            }
            case FLIGHT -> {
                UtilitySpells.startFlight(player);
                yield false;
            }
            case JUDGMENT -> {
                Judgment.start(player, level, Judgment.RADIUS);
                yield false;
            }
            case METEOR -> {
                Meteor.cast(player, level);
                yield false;
            }
            case BUILD -> {
                moved = Building.cast(player, level);
                yield false;
            }
            case TENTACLE -> {
                moved = Tentacles.cast(player, level);
                yield moved > 1;
            }
            case LASSO -> {
                moved = Lasso.cast(player, level) ? 1 : 0;
                yield false;
            }
            case BARRIER -> {
                Barrier.raise(player, level);
                yield false;
            }
            case LOCK -> {
                moved = lock(player, level) ? 1 : 0;
                yield false;
            }
            case RECRUIT -> {
                moved = Recruits.cast(player, level) ? 1 : 0;
                yield false;
            }
            case EXCAVATE, SWAP, FLATTEN -> false;
        };
        if (spell == Spell.MORPH && !Morph.isMorphed(player)) {
            return false; // nothing to become: nothing spent
        }
        if ((spell == Spell.TRANSFER || spell == Spell.BUILD || spell == Spell.TENTACLE || spell == Spell.LASSO || spell == Spell.LOCK || spell == Spell.RECRUIT) && moved <= 0) {
            return false; // nothing went (or was built): nothing spent
        }
        if (spell.held()) {
            return true; // spent when it fires (Judgment.fire), nothing if let go before
        }
        finish(player, spell, hit);
        return true;
    }

    /**
     * A spell went off: its mana spent, Magic XP for it ({@code hit}: it hit a hostile mob), its cooldown started, the
     * caster seen casting it.
     */
    public static void finish(ServerPlayer player, Spell spell, boolean hit) {
        MagicData data = of(player);
        long now = player.level().getGameTime();
        if (!player.getAbilities().instabuild) {
            data.spend(cost(player, spell));
        }
        // a grimoire trains magic faster, and so does the Archmage's attire (1.77.0: both together, four times)
        int training = (hasGrimoire(player) ? GRIMOIRE_TRAINING : 1)
                * (com.marco.otherside.armor.MageAttire.whole(player) ? com.marco.otherside.armor.MageAttire.TRAINING : 1);
        data.addXp((XP_PER_CAST + (hit ? XP_PER_HIT : 0)) * training);
        if (hasGrimoire(player)) {
            fromGrimoire(player, spell);
        }
        if (!data.noCooldown()) {
            for (Spell other : Spell.values()) {
                data.setReadyAt(other, Math.max(data.readyAt(other), now + GLOBAL_COOLDOWN));
            }
            data.setReadyAt(spell, now + data.cooldown(spell));
        }
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        castMotion(player, spell);
        sync(player);
    }

    /** The mana {@code spell} costs {@code player} now (Building: the marked shape's, by its blocks; 1.61.0). */
    public static int cost(Player player, Spell spell) {
        return spell == Spell.BUILD ? Building.cost(player) : spell.manaCost;
    }

    /** Those around (and the caster) see {@code player} cast {@code spell}: they raise their arm (both, for the big ones). */
    static void castMotion(ServerPlayer player, Spell spell) {
        MagicPayloads.Cast cast = new MagicPayloads.Cast(player.getId(), spell.ordinal());
        for (ServerPlayer viewer : player.serverLevel().players()) {
            if ((viewer == player || viewer.distanceToSqr(player) < 96.0D * 96.0D) && viewer.connection != null
                    && viewer.connection.hasChannel(MagicPayloads.Cast.TYPE)) {
                viewer.connection.send(cast);
            }
        }
    }

    /** Whether {@code player} is holding a shield up (from the moment it is raised): no magic then. */
    public static boolean defending(Player player) {
        return player.isUsingItem() && player.getUseItem().canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHIELD_BLOCK);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Arcane Lock: seals the Arcane Door looked at, or unseals it (a stronger seal than one's own stays). */
    private static boolean lock(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        net.minecraft.world.phys.BlockHitResult hit = world.clip(new ClipContext(from, from.add(player.getLookAngle().scale(8.0D)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        var state = world.getBlockState(hit.getBlockPos());
        if (hit.getType() == HitResult.Type.MISS || !(state.getBlock() instanceof com.marco.otherside.block.ArcaneDoorBlock)) {
            player.displayClientMessage(Component.translatable("message.otherside.no_arcane_door"), true);
            return false;
        }
        int seal = state.getValue(com.marco.otherside.block.ArcaneDoorBlock.LOCK);
        if (seal > level) {
            player.displayClientMessage(Component.translatable("message.otherside.seal_too_strong"), true);
            return false;
        }
        com.marco.otherside.block.ArcaneDoorBlock.seal(world, hit.getBlockPos(), seal > 0 ? 0 : level);
        Vec3 at = Vec3.atCenterOf(hit.getBlockPos());
        beam(world, new DustParticleOptions(new Vector3f(0.84F, 0.55F, 1.0F), 1.0F), castOrigin(player).add(0.0D, -0.2D, 0.0D), at, 0.3D);
        world.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 40, 0.4D, 0.8D, 0.4D, 0.5D);
        world.playSound(null, hit.getBlockPos(), seal > 0 ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 1.4F);
        world.playSound(null, hit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, seal > 0 ? 1.6F : 0.8F);
        player.displayClientMessage(Component.translatable(seal > 0 ? "message.otherside.door_unsealed" : "message.otherside.door_sealed"), true);
        return true;
    }

    /** Arcane Bolt: a beam of cyan light up to 24 blocks; the first creature on its path takes magic damage. */
    private static boolean arcaneBolt(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        Vec3 to = from.add(dir.scale(24.0D));
        HitResult block = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            to = block.getLocation();
        }
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(world, player, from, to,
                new AABB(from, to).inflate(1.0D), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player, 0.3F);
        boolean hostile = false;
        if (entityHit != null) {
            to = entityHit.getLocation();
            Entity target = entityHit.getEntity();
            target.hurt(MagicPower.spell(player), power(player, Spell.ARCANE_BOLT, level));
            hostile = target instanceof Enemy;
            world.sendParticles(ParticleTypes.FLASH, to.x, to.y, to.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        Vec3 start = hasGrimoire(player) ? castOrigin(player) : from.add(dir.scale(0.6D)).subtract(0.0D, 0.15D, 0.0D);
        beam(world, CYAN, start, to, 0.35D);
        world.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 8, 0.15D, 0.15D, 0.15D, 0.05D);
        world.sendParticles(ParticleTypes.ENCHANT, start.x, start.y, start.z, 6, 0.1D, 0.1D, 0.1D, 0.3D);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1.6F);
        sound(player, SoundEvents.EVOKER_CAST_SPELL, 0.5F, 1.8F);
        return hostile;
    }

    /** Particles in a line from {@code from} to {@code to}, every {@code step} blocks. */
    private static void beam(ServerLevel world, net.minecraft.core.particles.ParticleOptions particle, Vec3 from, Vec3 to, double step) {
        double length = from.distanceTo(to);
        Vec3 dir = to.subtract(from).normalize();
        for (double d = 0.0D; d < length; d += step) {
            Vec3 p = from.add(dir.scale(d));
            world.sendParticles(particle, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    /** What the caster aims at, up to {@code range}: the point hit and the creature there (null: none). */
    private record Aim(Vec3 to, @javax.annotation.Nullable LivingEntity target) {
    }

    private static Aim aim(ServerPlayer player, double range) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        HitResult block = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            to = block.getLocation();
        }
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(world, player, from, to,
                new AABB(from, to).inflate(1.0D), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player, 0.3F);
        return entityHit != null ? new Aim(entityHit.getLocation(), (LivingEntity) entityHit.getEntity()) : new Aim(to, null);
    }

    /** Arcane Flame (grimoire): a jet of fire up to 16 blocks: damage and the target burns as many seconds. */
    private static boolean flame(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Aim aim = aim(player, 16.0D);
        float power = power(player, Spell.FLAME, level);
        beam(world, ParticleTypes.FLAME, castOrigin(player), aim.to(), 0.3D);
        world.sendParticles(ParticleTypes.LAVA, aim.to().x, aim.to().y, aim.to().z, 4, 0.1D, 0.1D, 0.1D, 0.0D);
        sound(player, SoundEvents.FIRECHARGE_USE, 0.8F, 1.3F);
        if (aim.target() == null) {
            return false;
        }
        aim.target().hurt(MagicPower.spell(player), power);
        if (!MagicPower.immune(aim.target())) {
            aim.target().igniteForSeconds(power);
        }
        return aim.target() instanceof Enemy;
    }

    /** Gust (grimoire): every creature up to 6 blocks in front of the caster is blown away. */
    private static boolean gust(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z).normalize();
        float power = power(player, Spell.GUST, level);
        boolean any = false;
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6.0D),
                e -> e != player && e.isAlive() && !e.isSpectator() && e.distanceToSqr(player) <= 36.0D)) {
            Vec3 to = victim.position().subtract(player.position());
            if (to.horizontalDistanceSqr() < 1.0E-4D || new Vec3(to.x, 0.0D, to.z).normalize().dot(flat) < 0.5D) {
                continue;
            }
            Vec3 push = new Vec3(to.x, 0.0D, to.z).normalize().scale(power);
            victim.push(push.x, 0.35D + 0.1D * power, push.z);
            victim.hurtMarked = true;
            victim.hurt(MagicPower.spell(player), 1.0F + level);
            any |= victim instanceof Enemy;
        }
        Vec3 origin = castOrigin(player);
        for (int i = 1; i <= 6; i++) {
            Vec3 p = player.getEyePosition().add(flat.scale(i)).subtract(0.0D, 0.4D, 0.0D);
            world.sendParticles(ParticleTypes.GUST, p.x, p.y, p.z, 1, 0.3D * i / 3.0D, 0.2D, 0.3D * i / 3.0D, 0.0D);
        }
        world.sendParticles(ParticleTypes.CLOUD, origin.x, origin.y, origin.z, 8, 0.1D, 0.1D, 0.1D, 0.15D);
        sound(player, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.9F, 1.2F);
        return any;
    }

    /** Frost Touch (grimoire): a frozen ray up to 16 blocks: damage, the target frozen and slowed. */
    private static boolean frost(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Aim aim = aim(player, 16.0D);
        beam(world, ParticleTypes.SNOWFLAKE, castOrigin(player), aim.to(), 0.3D);
        world.sendParticles(ParticleTypes.ITEM_SNOWBALL, aim.to().x, aim.to().y, aim.to().z, 10, 0.2D, 0.2D, 0.2D, 0.05D);
        sound(player, SoundEvents.POWDER_SNOW_PLACE, 1.0F, 1.4F);
        sound(player, SoundEvents.GLASS_BREAK, 0.4F, 1.8F);
        if (aim.target() == null) {
            return false;
        }
        LivingEntity target = aim.target();
        target.hurt(MagicPower.spell(player), power(player, Spell.FROST, level));
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 60 + 20 * level));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + 20 * level, 1, false, true), player);
        return target instanceof Enemy;
    }

    /** Mana Shield: absorption hearts for 10 seconds. */
    private static boolean manaShield(ServerPlayer player, int level) {
        int amplifier = Math.max(0, Math.round(power(player, Spell.MANA_SHIELD, level) / 4.0F) - 1);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, amplifier, false, true));
        ServerLevel world = player.serverLevel();
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2.0D * i / 24.0D;
            world.sendParticles(CYAN, player.getX() + Math.cos(a) * 0.9D, player.getY() + 0.2D + (i % 3) * 0.6D, player.getZ() + Math.sin(a) * 0.9D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.6F);
        return false;
    }

    /** Ethereal Step: a short teleport where the caster looks, stopped short of walls. */
    private static boolean blink(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 dir = player.getLookAngle();
        Vec3 flat = new Vec3(dir.x, Math.max(-0.4D, Math.min(0.4D, dir.y)), dir.z).normalize();
        Vec3 start = player.position();
        double distance = power(player, Spell.BLINK, level);
        HitResult wall = world.clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(flat.scale(distance)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double reach = wall.getType() == HitResult.Type.MISS ? distance : Math.max(0.0D, player.getEyePosition().distanceTo(wall.getLocation()) - 0.6D);
        Vec3 target = null;
        for (double d = reach; d >= 1.0D; d -= 0.5D) {
            Vec3 at = start.add(flat.scale(d));
            if (world.noCollision(player, player.getBoundingBox().move(at.subtract(start)))) {
                target = at;
                break;
            }
        }
        if (target == null) {
            return false;
        }
        world.sendParticles(ParticleTypes.REVERSE_PORTAL, start.x, start.y + 1.0D, start.z, 30, 0.3D, 0.6D, 0.3D, 0.05D);
        player.teleportTo(target.x, target.y, target.z);
        player.fallDistance = 0.0F;
        world.sendParticles(ParticleTypes.PORTAL, target.x, target.y + 1.0D, target.z, 40, 0.3D, 0.6D, 0.3D, 0.4D);
        world.sendParticles(CYAN, target.x, target.y + 1.0D, target.z, 15, 0.3D, 0.6D, 0.3D, 0.0D);
        sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.6F);
        return false;
    }

    /** Heal: restores health. */
    private static boolean heal(ServerPlayer player, int level) {
        player.heal(power(player, Spell.HEAL, level));
        ServerLevel world = player.serverLevel();
        world.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.8D, player.getZ(), 3 + level, 0.4D, 0.2D, 0.4D, 0.0D);
        world.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.4D, 0.6D, 0.4D, 0.0D);
        sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.8F);
        return false;
    }

    /** Spirit Roots: every hostile mob around is grabbed by roots: magic damage and a strong slow. */
    private static boolean spiritRoots(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        double radius = power(player, Spell.SPIRIT_ROOTS, level);
        boolean any = false;
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(player) <= radius * radius)) {
            victim.hurt(MagicPower.spell(player), 1.0F + level);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 + 20 * level, 3, false, true), player);
            for (int i = 0; i < 4; i++) {
                world.sendParticles(CYAN, victim.getX(), victim.getY() + 0.2D + i * 0.35D, victim.getZ(), 4, 0.3D, 0.05D, 0.3D, 0.0D);
            }
            any = true;
        }
        int points = Mth.ceil(radius * 8.0D);
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0D * i / points;
            world.sendParticles(CYAN, player.getX() + Math.cos(a) * radius, player.getY() + 0.15D, player.getZ() + Math.sin(a) * radius,
                    1, 0.0D, 0.05D, 0.0D, 0.0D);
        }
        sound(player, SoundEvents.ROOTED_DIRT_BREAK, 1.2F, 0.6F);
        sound(player, SoundEvents.SCULK_BLOCK_SPREAD, 1.0F, 0.8F);
        return any;
    }
}
