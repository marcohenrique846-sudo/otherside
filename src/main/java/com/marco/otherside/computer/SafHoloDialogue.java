package com.marco.otherside.computer;

import com.marco.otherside.entity.SafDialogue.Mood;
import com.marco.otherside.entity.SafDialogue.Node;
import com.marco.otherside.entity.SafDialogue.Option;

import java.util.List;
import java.util.Map;

/**
 * What Saf says in a Holographic Projector, off duty and in her everyday clothes (lang keys
 * {@code holo.otherside.saf.<id>} and {@code holo.otherside.saf.option.<id>}; her voice: {@code voice.saf.<lang>.holo.<id>}).
 * The mood of each line picks her pose: NORMAL standing at ease, HAPPY a peace sign, GLITCH hands behind her head,
 * SCARY a hand on her chin (thinking), EVIL arms crossed.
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
