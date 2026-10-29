package com.marco.otherside.client.computer;

import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * What Saf says in her system on the Computer, in her human form: each line (lang key {@code computer.otherside.saf.<id>})
 * comes with one of her faces, and maybe the answers the player can pick ({@code computer.otherside.saf.option.<id>}),
 * each leading to another line or ending the talk. The lines without answers are her remarks (she pipes up when an app
 * opens, when poked, when a message comes in...) and go away by themselves.
 */
public final class SafPc {

    /** Her faces, as on the user's sheet ({@code tools/saf_pc_faces.py} cuts it into these textures). */
    public enum Face {
        IDLE, LAUGH, EXCITED, BORED, ANNOYED, SURPRISED, SUSPICIOUS, CONTENT, FURIOUS, SLEEPY,
        NEUTRAL, NERVOUS, LOVE, UPSET, SHOCKED, KISS, WINK, CRY, SHY, SERIOUS;

        public final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("otherside",
                "textures/gui/computer/saf/" + this.name().toLowerCase() + ".png");
    }

    public static final int FACE_W = 160;
    public static final int FACE_H = 128;

    public record Option(String id, @Nullable String next) {
    }

    public record Line(String id, Face face, List<Option> options) {
    }

    public static final String HELLO = "hello";
    public static final String HELLO_AGAIN = "hello_again";
    public static final String MENU = "menu";

    private static final Option HELP = new Option("help", "help");
    private static final Option BYE = new Option("bye", "bye");
    private static final Option BACK = new Option("back", MENU);
    private static final Option MORE = new Option("more", "help");

    public static final Map<String, Line> LINES = Map.ofEntries(
            // the first time: "Ah, hello, friend! Long time no see, huh?... How about we forget that time I tried to kill you?..."
            line(HELLO, Face.LAUGH, new Option("kill", "kill"), new Option("forget", "forget"), new Option("how", "how"), HELP),
            line(HELLO_AGAIN, Face.LAUGH, new Option("how", "how"), HELP, new Option("joke", "joke"), BYE),
            line(MENU, Face.IDLE, new Option("how", "how"), HELP, new Option("joke", "joke"), BYE),
            line("kill", Face.NERVOUS, new Option("forgive", "forgive"), new Option("distrust", "distrust")),
            line("forgive", Face.LOVE, HELP, BYE),
            line("distrust", Face.CRY, new Option("chance", "chance"), BYE),
            line("chance", Face.CONTENT, HELP, BYE),
            line("forget", Face.EXCITED, HELP, BYE),
            line("how", Face.CONTENT, new Option("dangerous", "dangerous"), BACK),
            line("dangerous", Face.SUSPICIOUS, HELP, BACK),
            line("help", Face.EXCITED, new Option("notes", "notes"), new Option("wifi", "wifi"), new Option("gps", "gps"),
                    new Option("energy", "energy"), BACK),
            line("notes", Face.WINK, MORE, BACK),
            line("wifi", Face.CONTENT, MORE, BACK),
            line("gps", Face.EXCITED, MORE, BACK),
            line("energy", Face.SLEEPY, MORE, BACK),
            line("joke", Face.LAUGH, new Option("laugh", "joke_laugh"), new Option("groan", "joke_groan")),
            line("joke_laugh", Face.LOVE, BACK),
            line("joke_groan", Face.ANNOYED, BACK),
            line("bye", Face.WINK, new Option("leave", null)),
            // her remarks
            line("poke1", Face.ANNOYED),
            line("poke2", Face.SHY),
            line("poke3", Face.FURIOUS),
            line("poke4", Face.SHOCKED),
            line("open_notes", Face.WINK),
            line("open_chat", Face.CONTENT),
            line("open_gps", Face.EXCITED),
            line("open_info", Face.NEUTRAL),
            line("no_router", Face.BORED),
            line("no_tracker", Face.NERVOUS),
            line("new_message", Face.SURPRISED),
            line("low_energy", Face.SLEEPY),
            line("following", Face.EXCITED),
            line("saved", Face.CONTENT),
            line("wallpaper", Face.EXCITED),
            line("deleted", Face.SERIOUS),
            line("too_far", Face.UPSET),
            line("shutdown", Face.SLEEPY),
            line("kiss", Face.KISS));

    /** How many poke remarks there are ({@code poke1}...). */
    public static final int POKES = 4;

    private SafPc() {
    }

    private static Map.Entry<String, Line> line(String id, Face face, Option... options) {
        return Map.entry(id, new Line(id, face, List.of(options)));
    }

    public static String textKey(String id) {
        return "computer.otherside.saf." + id;
    }

    public static String optionKey(String id) {
        return "computer.otherside.saf.option." + id;
    }
}
