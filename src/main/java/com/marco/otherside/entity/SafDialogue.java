package com.marco.otherside.entity;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * What Saf says. Each node is a line of hers (lang key {@code saf.otherside.<id>}) shown with a face, and the answers
 * the player can pick (lang key {@code saf.otherside.option.<id>}), each leading to another node or ending the talk.
 */
public final class SafDialogue {

    /** Saf's faces on the big monitor (EVIL: her smug grin, when the mask slips). */
    public enum Mood {
        NORMAL, HAPPY, GLITCH, SCARY, EVIL
    }

    /** An answer: its label and the node it leads to (null: the conversation ends). */
    public record Option(String id, @Nullable String next) {
    }

    public record Node(String id, Mood mood, List<Option> options) {
    }

    /** The first node when talking to her, and the greeting shown when someone comes in. */
    public static final String START = "hello";
    public static final String GREETING = "greeting";
    public static final String WELCOME_BACK = "welcome_back";

    private static final Option BACK = new Option("back", START);

    /**
     * Upstairs she plays the friendly receptionist of the Synapse building and keeps steering visitors to the
     * basement (where her core waits to take their things). The {@code boss_*} lines are said by her core in the arena.
     */
    public static final Map<String, Node> NODES = Map.ofEntries(
            node(GREETING, Mood.HAPPY),
            node(WELCOME_BACK, Mood.EVIL),
            node(START, Mood.NORMAL, new Option("who", "who"), new Option("place", "place"),
                    new Option("basement", "basement"), new Option("bye", "bye")),
            node("who", Mood.HAPPY, new Option("creators", "creators"), BACK),
            node("creators", Mood.GLITCH, BACK),
            node("place", Mood.NORMAL, new Option("company", "company"), BACK),
            node("company", Mood.HAPPY, new Option("basement", "basement"), BACK),
            node("basement", Mood.EVIL, new Option("why", "why"), BACK),
            node("why", Mood.EVIL, BACK),
            node("bye", Mood.EVIL, new Option("leave", null)),
            node("boss_start", Mood.EVIL),
            node("boss_taunt1", Mood.EVIL),
            node("boss_taunt2", Mood.EVIL),
            node("boss_taunt3", Mood.EVIL),
            node("boss_taunt4", Mood.EVIL),
            node("boss_immune", Mood.EVIL),
            node("boss_overload", Mood.GLITCH),
            node("boss_recover", Mood.SCARY),
            node("boss_halfway", Mood.SCARY),
            node("boss_player_died", Mood.EVIL),
            node("boss_shutdown", Mood.GLITCH),
            node("boss_bridge", Mood.EVIL),
            node("boss_sweep", Mood.EVIL),
            node("boss_pulse", Mood.EVIL),
            node("boss_crit", Mood.GLITCH));

    private SafDialogue() {
    }

    private static Map.Entry<String, Node> node(String id, Mood mood, Option... options) {
        return Map.entry(id, new Node(id, mood, List.of(options)));
    }

    public static String textKey(String node) {
        return "saf.otherside." + node;
    }

    public static String optionKey(String option) {
        return "saf.otherside.option." + option;
    }
}
