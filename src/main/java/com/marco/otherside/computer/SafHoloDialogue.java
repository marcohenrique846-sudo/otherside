package com.marco.otherside.computer;

import com.marco.otherside.entity.SafDialogue.Mood;
import com.marco.otherside.entity.SafDialogue.Node;
import com.marco.otherside.entity.SafDialogue.Option;

import java.util.List;
import java.util.Map;

/**
 * What Saf says in a Holographic Projector, off duty and in her everyday clothes (lang keys
 * {@code holo.otherside.saf.<id>} and {@code holo.otherside.saf.option.<id>}; her voice: {@code voice.saf.<lang>.holo.<id>}).
 * Since 1.41.0 she is a flat picture (the poses of the user's sheet, textures/entity/saf_holo/<pose>.png): each line
 * has its own pose ({@link #POSES}); the moods are kept for the rest of the dialogue system.
 */
public final class SafHoloDialogue {

    public static final String START = "hello";
    private static final Option BACK = new Option("back", START);
    private static final Option MORE = new Option("more", "chat");

    public static final Map<String, Node> NODES = Map.ofEntries(
            node(START, Mood.HAPPY, new Option("outfit", "outfit"), new Option("work", "work"), new Option("talk", "chat"), new Option("bye", "bye")),
            node("outfit", Mood.GLITCH, BACK),
            node("work", Mood.NORMAL, new Option("trapped", "trapped"), BACK),
            node("trapped", Mood.SCARY, BACK),
            node("chat", Mood.NORMAL, new Option("spirit", "spirit"), new Option("vampire", "vampire"), new Option("combat", "combat"),
                    new Option("joke", "joke"), BACK),
            node("spirit", Mood.SCARY, MORE, BACK),
            node("vampire", Mood.EVIL, MORE, BACK),
            node("combat", Mood.HAPPY, MORE, BACK),
            node("joke", Mood.HAPPY, MORE, BACK),
            node("bye", Mood.EVIL, new Option("leave", null)));

    /** The pose Saf takes while saying each line. */
    public static final Map<String, String> POSES = Map.ofEntries(
            Map.entry(START, "peace"), Map.entry("outfit", "pocket_lean"), Map.entry("work", "front"), Map.entry("trapped", "shy"),
            Map.entry("chat", "cross_legs"), Map.entry("spirit", "thinking"), Map.entry("vampire", "surprised"),
            Map.entry("combat", "annoyed"), Map.entry("joke", "hands_head"), Map.entry("bye", "back"));
    /** Every pose drawn (one texture each). */
    public static final List<String> ALL_POSES = List.of("front", "pocket", "back", "cross_legs", "shy", "arms_crossed", "lean",
            "peace", "thinking", "annoyed", "surprised", "hands_head", "crouch", "pocket_lean");
    /** What she does alone, a few seconds each. */
    public static final List<String> IDLE_POSES = List.of("front", "pocket", "cross_legs", "pocket_lean", "lean", "arms_crossed",
            "crouch", "hands_head", "shy");

    private SafHoloDialogue() {
    }

    private static Map.Entry<String, Node> node(String id, Mood mood, Option... options) {
        return Map.entry(id, new Node(id, mood, List.of(options)));
    }

    public static String textKey(String node) {
        return "holo.otherside.saf." + node;
    }

    public static String optionKey(String option) {
        return "holo.otherside.saf.option." + option;
    }
}
