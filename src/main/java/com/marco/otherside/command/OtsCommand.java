package com.marco.otherside.command;

import com.marco.otherside.combat.Combat;
import com.marco.otherside.combat.CombatData;
import com.marco.otherside.combat.CombatSkill;
import com.marco.otherside.magic.Magic;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * {@code /ots}, the mod's command (operators): {@code /ots magic ...} (the Magic XP, the mana, the practice, the
 * cooldowns: {@link Magic#command()}), {@code /ots combat ...} (the combat mode: on or off, the Combat Points, the
 * skills learned or forgotten, the stamina and the fury filled, monsters armed to fight in combos) and
 * {@code /ots race ...} (the race: human, vampire or cyber-human, the Blood, the gifts unlocked) and
 * {@code /ots reincarnation points ...} (the reincarnation points).
 */
public final class OtsCommand {

    private static final SimpleCommandExceptionType UNKNOWN_SKILL = new SimpleCommandExceptionType(Component.translatable("commands.otherside.combat.unknown_skill"));

    private OtsCommand() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(OtsCommand::registerCommands);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ots").requires(source -> source.hasPermission(2))
                .then(Magic.command())
                .then(com.marco.otherside.city.Bytecoins.command())
                .then(com.marco.otherside.hearth.Hearthlands.command())
                .then(com.marco.otherside.hearth.village.Villages.command())
                .then(combat())
                .then(race())
                .then(reincarnation()));
    }

    /** {@code /ots reincarnation points set|add <amount> [targets]} (since 1.42.0). */
    public static LiteralArgumentBuilder<CommandSourceStack> reincarnation() {
        return Commands.literal("reincarnation")
                .then(Commands.literal("points")
                        .then(Commands.literal("set").then(soulPoints(false)))
                        .then(Commands.literal("add").then(soulPoints(true))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> soulPoints(boolean add) {
        java.util.function.BiFunction<CommandContext<CommandSourceStack>, Collection<ServerPlayer>, Integer> run = (c, players) -> {
            int amount = IntegerArgumentType.getInteger(c, "amount");
            for (ServerPlayer player : players) {
                var data = com.marco.otherside.reincarnation.Reincarnation.of(player);
                if (add) {
                    data.addPoints(amount);
                } else {
                    data.setPoints(amount);
                }
                com.marco.otherside.reincarnation.Reincarnation.syncNow(player);
                c.getSource().sendSuccess(() -> Component.translatable("commands.otherside.reincarnation.points", player.getDisplayName(), data.points()), true);
            }
            return players.size();
        };
        return Commands.argument("amount", IntegerArgumentType.integer(add ? -100000 : 0, 100000))
                .executes(c -> run.apply(c, List.of(c.getSource().getPlayerOrException())))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> run.apply(c, EntityArgument.getPlayers(c, "targets"))));
    }

    /** {@code /ots combat ...}. */
    public static LiteralArgumentBuilder<CommandSourceStack> combat() {
        return Commands.literal("combat")
                .then(Commands.literal("mode")
                        .then(players(Commands.literal("on"), (p, d) -> Combat.setMode(p, true), "mode_on"))
                        .then(players(Commands.literal("off"), (p, d) -> Combat.setMode(p, false), "mode_off")))
                .then(Commands.literal("points")
                        .then(Commands.literal("set").then(points(false)))
                        .then(Commands.literal("add").then(points(true))))
                .then(Commands.literal("learn")
                        .then(players(Commands.literal("all"), (p, d) -> {
                            for (CombatSkill skill : CombatSkill.values()) {
                                d.grant(skill);
                            }
                        }, "learn_all"))
                        .then(skill()))
                .then(players(Commands.literal("forget"), (p, d) -> d.forget(), "forget"))
                .then(players(Commands.literal("fill"), (p, d) -> d.fill(), "fill"))
                .then(Commands.literal("arm")
                        .then(Commands.argument("monsters", EntityArgument.entities())
                                .executes(c -> arm(c.getSource(), EntityArgument.getEntities(c, "monsters")))));
    }

    /** {@code /ots race ...}: the race set (human or vampire), the Blood set or added, the gifts unlocked. */
    public static LiteralArgumentBuilder<CommandSourceStack> race() {
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set");
        for (com.marco.otherside.race.Race race : com.marco.otherside.race.Race.values()) {
            set.then(racePlayers(Commands.literal(race.key()), p -> com.marco.otherside.race.Races.setRace(p, race), "set"));
        }
        LiteralArgumentBuilder<CommandSourceStack> learn = Commands.literal("learn")
                .then(racePlayers(Commands.literal("all"), p -> {
                    for (com.marco.otherside.race.RaceSkill skill : com.marco.otherside.race.RaceSkill.values()) {
                        com.marco.otherside.race.Races.of(p).grant(skill);
                    }
                }, "learn_all"));
        for (com.marco.otherside.race.RaceSkill skill : com.marco.otherside.race.RaceSkill.values()) {
            if (!skill.innate) {
                learn.then(racePlayers(Commands.literal(skill.key()), p -> com.marco.otherside.race.Races.of(p).grant(skill), "learn"));
            }
        }
        return Commands.literal("race")
                .then(set)
                .then(Commands.literal("blood")
                        .then(Commands.literal("set").then(blood(false)))
                        .then(Commands.literal("add").then(blood(true))))
                .then(learn);
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T racePlayers(T node, java.util.function.Consumer<ServerPlayer> what, String key) {
        return node.executes(c -> raceEach(c.getSource(), List.of(c.getSource().getPlayerOrException()), what, key))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> raceEach(c.getSource(), EntityArgument.getPlayers(c, "targets"), what, key)));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> blood(boolean add) {
        java.util.function.BiFunction<CommandContext<CommandSourceStack>, Collection<ServerPlayer>, Integer> run = (c, players) -> {
            int amount = IntegerArgumentType.getInteger(c, "amount");
            return raceEach(c.getSource(), players, p -> {
                var data = com.marco.otherside.race.Races.of(p);
                if (add) {
                    data.addBlood(amount);
                } else {
                    data.setBlood(amount);
                }
            }, "blood");
        };
        return Commands.argument("amount", IntegerArgumentType.integer(add ? -100000 : 0, 100000))
                .executes(c -> run.apply(c, List.of(c.getSource().getPlayerOrException())))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> run.apply(c, EntityArgument.getPlayers(c, "targets"))));
    }

    private static int raceEach(CommandSourceStack source, Collection<ServerPlayer> players, java.util.function.Consumer<ServerPlayer> what, String key) {
        for (ServerPlayer player : players) {
            what.accept(player);
            com.marco.otherside.race.Races.syncNow(player);
        }
        String full = "commands.otherside.race." + key;
        if (players.size() == 1) {
            ServerPlayer one = players.iterator().next();
            var data = com.marco.otherside.race.Races.of(one);
            source.sendSuccess(() -> Component.translatable(full, one.getDisplayName(),
                    Component.translatable("race.otherside.race." + data.race().key()), data.blood()), true);
        } else {
            source.sendSuccess(() -> Component.translatable(full + "_many", players.size()), true);
        }
        return players.size();
    }

    /** {@code node} run for the player running it, or with a {@code [targets]} argument for others. */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T players(T node, BiConsumer<ServerPlayer, CombatData> what, String key) {
        return node.executes(c -> each(c.getSource(), List.of(c.getSource().getPlayerOrException()), what, key))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> each(c.getSource(), EntityArgument.getPlayers(c, "targets"), what, key)));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> points(boolean add) {
        return Commands.argument("amount", IntegerArgumentType.integer(add ? -100000 : 0, 100000))
                .executes(c -> setPoints(c, List.of(c.getSource().getPlayerOrException()), add))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> setPoints(c, EntityArgument.getPlayers(c, "targets"), add)));
    }

    private static int setPoints(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players, boolean add) {
        int amount = IntegerArgumentType.getInteger(c, "amount");
        return each(c.getSource(), players, (p, d) -> {
            if (add) {
                d.addPoints(amount);
            } else {
                d.setPoints(amount);
            }
        }, "points");
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> skill() {
        return Commands.argument("skill", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(CombatSkill.values()).map(CombatSkill::key), b))
                .executes(c -> learn(c, List.of(c.getSource().getPlayerOrException())))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> learn(c, EntityArgument.getPlayers(c, "targets"))));
    }

    private static int learn(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        CombatSkill skill = skillNamed(StringArgumentType.getString(c, "skill"));
        if (skill == null) {
            throw UNKNOWN_SKILL.create();
        }
        return each(c.getSource(), players, (p, d) -> d.grant(skill), "learn");
    }

    /** The skill called {@code name} (its key, as in the suggestions), or null. */
    public static CombatSkill skillNamed(String name) {
        for (CombatSkill skill : CombatSkill.values()) {
            if (skill.key().equals(name.toLowerCase(Locale.ROOT))) {
                return skill;
            }
        }
        return null;
    }

    private static int each(CommandSourceStack source, Collection<ServerPlayer> players, BiConsumer<ServerPlayer, CombatData> what, String key) {
        for (ServerPlayer player : players) {
            CombatData data = Combat.data(player);
            what.accept(player, data);
            Combat.syncNow(player);
        }
        String full = "commands.otherside.combat." + key;
        if (players.size() == 1) {
            ServerPlayer one = players.iterator().next();
            source.sendSuccess(() -> Component.translatable(full, one.getDisplayName(), Combat.data(one).points()), true);
        } else {
            source.sendSuccess(() -> Component.translatable(full + "_many", players.size()), true);
        }
        return players.size();
    }

    /** {@code /ots combat arm <monsters>}: each one given a weapon of the mode, fighting in combos from then on. */
    private static int arm(CommandSourceStack source, Collection<? extends Entity> entities) {
        List<Mob> armed = new ArrayList<>();
        for (Entity entity : entities) {
            if (entity instanceof Mob mob && !(entity instanceof Player)) {
                Combat.arm(mob, Combat.pickWeapon(mob));
                armed.add(mob);
            }
        }
        source.sendSuccess(() -> Component.translatable("commands.otherside.combat.arm", armed.size()), true);
        return armed.size();
    }
}
