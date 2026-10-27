package com.marco.otherside.entity;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * What Saf says. Each node is a line of hers (lang key {@code saf.otherside.<id>}) shown with a face, and the answers
 * the player can pick (lang key {@code saf.otherside.option.<id>}), each leading to another node or ending the talk.
 */
public final class SafDialogue {

    /** Saf's faces on the big monitor. */
    public enum Mood {
        NORMAL, HAPPY, GLITCH, SCARY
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

    public static final Map<String, Node> NODES = Map.ofEntries(
            node(GREETING, Mood.HAPPY),
            node(WELCOME_BACK, Mood.HAPPY),
            node(START, Mood.NORMAL, new Option("who", "who"), new Option("place", "place"), new Option("servers", "servers"),
                    new Option("basement", "basement"), new Option("bye", "bye")),
            node("who", Mood.HAPPY, new Option("creators", "creators"), BACK),
            node("creators", Mood.GLITCH, BACK),
            node("place", Mood.NORMAL, new Option("book", "book"), BACK),
            node("book", Mood.HAPPY, BACK),
            node("servers", Mood.HAPPY, BACK),
            node("basement", Mood.SCARY, new Option("tests", "tests"), BACK),
            node("tests", Mood.SCARY, BACK),
            node("bye", Mood.HAPPY, new Option("leave", null)));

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
