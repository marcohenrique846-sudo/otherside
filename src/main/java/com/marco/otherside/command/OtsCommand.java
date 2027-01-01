package com.marco.otherside.command;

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
 * cooldowns: {@link Magic#command()}),
 * {@code /ots race ...} (the race: human or cyber-human) and
 * {@code /ots reincarnation points ...} (the reincarnation points).
 */
public final class OtsCommand {

    private OtsCommand() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(OtsCommand::registerCommands);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ots").requires(source -> source.hasPermission(2) || keeper(source))
                .then(Magic.command().requires(source -> source.hasPermission(2)))
                .then(com.marco.otherside.city.Bytecoins.command().requires(source -> source.hasPermission(2)))
                .then(com.marco.otherside.hearth.Hearthlands.command().requires(source -> source.hasPermission(2)))
                .then(com.marco.otherside.eden.CrimsonEden.command().requires(source -> source.hasPermission(2))) // (1.104.0)
                .then(com.marco.otherside.hearth.village.Villages.command().requires(source -> source.hasPermission(2)))
                .then(race().requires(source -> source.hasPermission(2)))
                .then(reincarnation()));
    }

    /** Whether {@code source} is the one the points' command is for (1.101.0). */
    private static boolean keeper(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer player && com.marco.otherside.reincarnation.Reincarnation.keeper(
                player.getGameProfile().getName(), source.hasPermission(2), source.getServer().isSingleplayerOwner(player.getGameProfile()));
    }

    /** {@code /ots reincarnation points set|add <amount> [targets]} (since 1.42.0; since 1.101.0 for Marco alone). */
    public static LiteralArgumentBuilder<CommandSourceStack> reincarnation() {
        return Commands.literal("reincarnation").requires(OtsCommand::keeper)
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

    /** {@code /ots race ...}: the race set (human or cyber-human). */
    public static LiteralArgumentBuilder<CommandSourceStack> race() {
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set");
        for (com.marco.otherside.race.Race race : com.marco.otherside.race.Race.values()) {
            set.then(racePlayers(Commands.literal(race.key()), p -> com.marco.otherside.race.Races.setRace(p, race), "set"));
        }
        return Commands.literal("race").then(set);
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T racePlayers(T node, java.util.function.Consumer<ServerPlayer> what, String key) {
        return node.executes(c -> raceEach(c.getSource(), List.of(c.getSource().getPlayerOrException()), what, key))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> raceEach(c.getSource(), EntityArgument.getPlayers(c, "targets"), what, key)));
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
                    Component.translatable("race.otherside.race." + data.race().key())), true);
        } else {
            source.sendSuccess(() -> Component.translatable(full + "_many", players.size()), true);
        }
        return players.size();
    }
}
