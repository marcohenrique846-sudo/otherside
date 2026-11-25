package com.marco.otherside.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The textures of Saf's castle. Saf's faces (one texture per face, 128x128) and the monitor's screens (64x64) are taken
 * from the user's Blockbench models ({@code blockbench/saf.bbmodel}, {@code blockbench/saf_monitor.bbmodel}); Saf's
 * glowing screen, the server rack (animated lights), the glass door and its icon are painted here. Needs nothing from
 * Minecraft: run it from the project root with {@code java src/test/java/com/marco/otherside/tools/SafAssets.java .}
 */
public final class SafAssets {

    /** Saf's faces, in the order of the textures in the Blockbench model. */
    private static final String[] FACES = {"idle", "happy", "talk1", "talk2", "glitch1", "glitch2", "off", "scary1", "scary2", "evil", "evil_talk1",
            "evil_talk2"};
    /** The monitor's screens, in the order of the textures in the Blockbench model. */
    private static final String[] SCREENS = {"monitor_desktop", "monitor_saf", "monitor_off"};
    /** The front of Saf's body (box at 0,0 sized 44x27x11): where her screen is in the texture. */
    private static final int SCREEN_U = 11;
    private static final int SCREEN_V = 11;
    private static final int SCREEN_W = 44;
    private static final int SCREEN_H = 27;

    private SafAssets() {
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : "").toAbsolutePath();
        Path textures = root.resolve("src/main/resources/assets/otherside/textures");
        List<BufferedImage> faces = embedded(root.resolve("blockbench/saf.bbmodel"));
        for (int i = 0; i < FACES.length; i++) {
            write(faces.get(i), textures.resolve("entity/saf/" + FACES[i] + ".png"));
            if (!FACES[i].equals("off")) {
                write(glow(faces.get(i)), textures.resolve("entity/saf/" + FACES[i] + "_glow.png"));
            }
        }
        List<BufferedImage> screens = embedded(root.resolve("blockbench/saf_monitor.bbmodel"));
        for (int i = 0; i < SCREENS.length; i++) {
            write(screens.get(i), textures.resolve("block/" + SCREENS[i] + ".png"));
        }
        write(server(), textures.resolve("block/server.png"));
        write(serverTop(), textures.resolve("block/server_top.png"));
        write(serverBurnt(), textures.resolve("block/server_burnt.png"));
        write(shutter(), textures.resolve("block/saf_shutter.png"));
        write(processor(), textures.resolve("item/saf_processor.png"));
        for (int part = 0; part < 3; part++) {
            write(doorPane(part), textures.resolve("block/glass_door_" + part + ".png"));
        }
        write(doorIcon(), textures.resolve("item/glass_door.png"));
        System.out.println("Saf assets written to " + textures);
    }

    /** The textures embedded (as data URIs) in a Blockbench model, in order. */
    private static List<BufferedImage> embedded(Path model) throws IOException {
        String json = Files.readString(model);
        Matcher m = Pattern.compile("\"source\":\"data:image/png;base64,([A-Za-z0-9+/=]+)\"").matcher(json);
        List<BufferedImage> images = new ArrayList<>();
        while (m.find()) {
            images.add(ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(m.group(1)))));
        }
        return images;
    }

    /** Only the lit part of the screen (its coloured pixels), drawn again over the face so it glows in the dark. */
    private static BufferedImage glow(BufferedImage face) {
        BufferedImage out = new BufferedImage(face.getWidth(), face.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int x = SCREEN_U; x < SCREEN_U + SCREEN_W; x++) {
            for (int y = SCREEN_V; y < SCREEN_V + SCREEN_H; y++) {
                int argb = face.getRGB(x, y);
                int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
                int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
                // the screen is coloured; the grey bezel round it is not
                if ((argb >>> 24) > 0 && max - min > 40) {
                    out.setRGB(x, y, argb);
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Server rack: 4 frames of blinking lights (server.png.mcmeta)
    // ------------------------------------------------------------------

    private static final int RACK = 0x1B1D22;
    private static final int RACK_LIGHT = 0x3A3E47;
    private static final int RACK_DARK = 0x0D0E11;
    private static final int SLOT = 0x262930;
    private static final int[] LEDS = {0x3CFF6A, 0x46C8FF, 0xFFB43C};

    private static BufferedImage server() {
        int frames = 4;
        BufferedImage img = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(5);
        boolean[][] lit = new boolean[4][8];
        for (int f = 0; f < frames; f++) {
            int y0 = f * 16;
            fill(img, 0, y0, 16, 16, RACK);
            // frame round the rack
            for (int i = 0; i < 16; i++) {
                img.setRGB(i, y0, RACK_LIGHT);
                img.setRGB(0, y0 + i, RACK_LIGHT);
                img.setRGB(i, y0 + 15, RACK_DARK);
                img.setRGB(15, y0 + i, RACK_DARK);
            }
            // three drive bays, each with its lights, and a vent under them
            for (int x = 3; x < 13; x += 2) {
                img.setRGB(x, y0 + 13, RACK_DARK);
            }
            for (int bay = 0; bay < 3; bay++) {
                int by = y0 + 1 + bay * 4;
                fill(img, 2, by + 1, 12, 2, SLOT);
                for (int x = 3; x < 10; x += 2) {
                    img.setRGB(x, by + 2, RACK_DARK);
                }
                for (int led = 0; led < 2; led++) {
                    if (f == 0) {
                        lit[bay][led] = random.nextBoolean();
                    } else if (random.nextInt(3) == 0) {
                        lit[bay][led] = !lit[bay][led];
                    }
                    int color = LEDS[(bay + led) % LEDS.length];
                    img.setRGB(11 + led * 2, by + 1, lit[bay][led] ? color : darken(color, 0.25D));
                }
                for (int x = 1; x < 15; x++) {
                    img.setRGB(x, by + 3, RACK_DARK);
                }
            }
        }
        return opaque(img);
    }

    /**
     * Every pixel fully opaque (1.56.0: some colours above were written without their alpha, so those pixels were see-through;
     * the game draws solid blocks whole anyway, but shader packs cut holes there).
     */
    private static BufferedImage opaque(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                img.setRGB(x, y, img.getRGB(x, y) | 0xFF000000);
            }
        }
        return img;
    }

    private static BufferedImage serverTop() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        fill(img, 0, 0, 16, 16, RACK);
        for (int i = 0; i < 16; i++) {
            img.setRGB(i, 0, RACK_LIGHT);
            img.setRGB(0, i, RACK_LIGHT);
            img.setRGB(i, 15, RACK_DARK);
            img.setRGB(15, i, RACK_DARK);
        }
        // a vent grille
        for (int y = 3; y < 13; y += 2) {
            for (int x = 3; x < 13; x++) {
                img.setRGB(x, y, RACK_DARK);
            }
        }
        return opaque(img);
    }

    /** A rack fried by one of Saf's lasers: dark, scorched, one red light left. */
    private static BufferedImage serverBurnt() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage lit = server();
        Random random = new Random(9);
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                int rgb = lit.getRGB(x, y) & 0xFFFFFF;
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                int grey = (r + g + b) / 3;
                // soot: darker towards the middle, in patches
                double soot = 0.35D + 0.35D * random.nextDouble() * (1.0D - Math.abs(x - 7.5D) / 8.0D);
                int v = (int) (Math.min(grey, 70) * (1.0D - soot));
                img.setRGB(x, y, 0xFF000000 | (v + 6) << 16 | v << 8 | v);
            }
        }
        img.setRGB(11, 2, 0xFFFF2A1A);
        img.setRGB(13, 10, 0xFF5A1410);
        return img;
    }

    // ------------------------------------------------------------------
    // Security shutter: steel slats with a hazard stripe at the bottom
    // ------------------------------------------------------------------

    private static BufferedImage shutter() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int slat = y % 4;
                int rgb = slat == 0 ? 0x8C939C : slat == 3 ? 0x3E434A : 0x6A717A;
                if (x == 0 || x == 15) {
                    rgb = 0x2E3238;
                }
                img.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        // a hazard stripe across the middle slat
        for (int x = 1; x < 15; x++) {
            for (int y = 9; y < 11; y++) {
                img.setRGB(x, y, ((x + y) / 2) % 2 == 0 ? 0xFFF2C21B : 0xFF1C1C1C);
            }
        }
        return img;
    }

    // ------------------------------------------------------------------
    // Saf's processor: a green chip with gold pins and her face's glow
    // ------------------------------------------------------------------

    private static BufferedImage processor() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int gold = 0xFFE3B341, goldDark = 0xFF9C7322;
        for (int i = 3; i < 13; i += 2) {
            for (int k = 0; k < 2; k++) {
                img.setRGB(i, 1 + k, k == 0 ? goldDark : gold);
                img.setRGB(i, 13 + k, k == 1 ? goldDark : gold);
                img.setRGB(1 + k, i, k == 0 ? goldDark : gold);
                img.setRGB(13 + k, i, k == 1 ? goldDark : gold);
            }
        }
        for (int x = 3; x < 13; x++) {
            for (int y = 3; y < 13; y++) {
                boolean edge = x == 3 || y == 3 || x == 12 || y == 12;
                img.setRGB(x, y, edge ? (x == 12 || y == 12 ? 0xFF1A2416 : 0xFF4C5E45) : 0xFF26331F);
            }
        }
        // the die: Saf's green, with two eyes and a grin
        for (int x = 5; x < 11; x++) {
            for (int y = 5; y < 11; y++) {
                img.setRGB(x, y, 0xFF5FD13A);
            }
        }
        int dark = 0xFF1C4A12;
        img.setRGB(6, 6, dark);
        img.setRGB(9, 6, dark);
        img.setRGB(6, 8, dark);
        img.setRGB(7, 9, dark);
        img.setRGB(8, 9, dark);
        img.setRGB(9, 8, dark);
        img.setRGB(5, 5, 0xFFB9FF8C);
        return img;
    }

    // ------------------------------------------------------------------
    // Glass door: a pale pane in a steel frame (0 bottom, 1 middle, 2 top)
    // ------------------------------------------------------------------

    private static final int STEEL = 0xFFB8C0CA;
    private static final int STEEL_DARK = 0xFF6E7682;
    private static final int GLASS = 0x5AA8DCF0;
    private static final int GLASS_SHINE = 0x8CDDF6FF;

    private static BufferedImage doorPane(int part) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                img.setRGB(x, y, GLASS);
            }
        }
        // a few diagonal shines
        for (int i = 0; i < 16; i++) {
            int y = 15 - i - part * 5;
            if (y >= 0 && y < 16 && i > 2 && i < 13) {
                img.setRGB(i, y, GLASS_SHINE);
                if (y + 1 < 16) {
                    img.setRGB(i, y + 1, GLASS_SHINE);
                }
            }
        }
        for (int y = 0; y < 16; y++) {
            img.setRGB(0, y, STEEL);
            img.setRGB(15, y, STEEL_DARK);
        }
        if (part == 0) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, 15, STEEL_DARK);
                img.setRGB(x, 14, STEEL);
            }
        }
        if (part == 2) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, 0, STEEL);
                img.setRGB(x, 1, STEEL_DARK);
            }
        }
        if (part == 1) {
            // the handle bar
            for (int y = 3; y < 13; y++) {
                img.setRGB(12, y, STEEL);
            }
        }
        return img;
    }

    private static BufferedImage doorIcon() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 4; x < 12; x++) {
                boolean edge = x == 4 || x == 11 || y == 0 || y == 15;
                img.setRGB(x, y, edge ? (x == 11 || y == 15 ? STEEL_DARK : STEEL) : (x - 4 == 10 - y / 2 ? GLASS_SHINE : 0xA0A8DCF0));
            }
        }
        for (int y = 6; y < 10; y++) {
            img.setRGB(9, y, STEEL);
        }
        return img;
    }

    private static int darken(int rgb, double amount) {
        int r = (int) ((rgb >> 16 & 255) * amount), g = (int) ((rgb >> 8 & 255) * amount), b = (int) ((rgb & 255) * amount);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void fill(BufferedImage img, int x0, int y0, int w, int h, int rgb) {
        for (int x = x0; x < x0 + w; x++) {
            for (int y = y0; y < y0 + h; y++) {
                img.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
    }

    private static void write(BufferedImage img, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        ImageIO.write(img, "png", file.toFile());
    }
}
