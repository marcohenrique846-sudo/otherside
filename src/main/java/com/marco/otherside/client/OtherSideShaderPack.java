package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 1.54.0: the mod's own shader pack for Iris, "Other Side Shaders" (in {@code resources/shaderpacks/otherside}): real
 * shadows of the sun and the moon, water that mirrors the world with moving waves and the sun's glint, relief on the blocks
 * (parallax), sun rays, glow, swaying plants and a film look, made to suit the mod's effects (its particles keep their
 * colours and glow, its rain leans in the wind, its downpour's fog closes in). Iris draws it; the pack has its own Simple
 * and High profiles.
 * <ul>
 * <li>When Iris is installed the pack is copied into the game's {@code shaderpacks} folder at start-up (again whenever the
 * pack changes; the pack's settings live in Iris's own {@code .txt} beside it and are kept).</li>
 * <li>{@link #use(boolean)} turns it on (picks it in Iris and enables shaders) or turns shaders off, from the mod's effects
 * settings ({@link ParticleSettingsScreen}).</li>
 * </ul>
 * Iris is reached through reflection only: without it all of this does nothing.
 */
public final class OtherSideShaderPack {

    /** The pack's folder name in {@code shaderpacks} (the name Iris shows). */
    public static final String NAME = "Other Side Shaders";
    private static final String SOURCE = "shaderpacks/otherside";
    private static final String MARKER = "otherside_version.txt";

    /** Whether the copy was changed at start-up (Iris is told to reload it if it is the pack in use). */
    private static boolean updated;
    private static boolean reloadChecked;

    private OtherSideShaderPack() {
    }

    public static boolean irisLoaded() {
        return ModList.get() != null && ModList.get().isLoaded("iris");
    }

    /** Copies the pack into {@code <game>/shaderpacks} if Iris is installed and the copy there is missing or older. */
    public static void install(Path gameDir) {
        if (!irisLoaded()) {
            return;
        }
        try {
            Path target = gameDir.resolve("shaderpacks").resolve(NAME);
            Path marker = target.resolve(MARKER);
            Path source = ModList.get().getModFileById(OtherSide.MODID).getFile().findResource(SOURCE.split("/"));
            if (!Files.isDirectory(source)) {
                OtherSide.LOGGER.warn("The Other Side shader pack is missing from the mod ({})", source);
                return;
            }
            List<Path> files;
            try (Stream<Path> walk = Files.walk(source)) {
                files = walk.filter(Files::isRegularFile).sorted(Comparator.comparing(p -> source.relativize(p).toString())).toList();
            }
            // the mod's version and a fingerprint of the pack's files: copied again whenever either changes
            java.util.zip.CRC32 crc = new java.util.zip.CRC32();
            for (Path file : files) {
                crc.update(source.relativize(file).toString().replace('\\', '/').getBytes(StandardCharsets.UTF_8));
                crc.update(Files.readAllBytes(file));
            }
            String version = ModList.get().getModContainerById(OtherSide.MODID).map(c -> c.getModInfo().getVersion().toString()).orElse("dev")
                    + " " + Long.toHexString(crc.getValue());
            if (Files.isRegularFile(marker) && version.equals(Files.readString(marker, StandardCharsets.UTF_8).trim())) {
                return;
            }
            if (Files.isDirectory(target)) {
                try (Stream<Path> old = Files.walk(target)) {
                    for (Path p : old.sorted(Comparator.reverseOrder()).toList()) {
                        Files.delete(p);
                    }
                }
            }
            for (Path file : files) {
                Path out = target.resolve(source.relativize(file).toString().replace('\\', '/'));
                Files.createDirectories(out.getParent());
                Files.copy(file, out);
            }
            Files.writeString(marker, version, StandardCharsets.UTF_8);
            updated = true;
            OtherSide.LOGGER.info("Installed the Other Side shader pack ({} files, version {}) into {}", files.size(), version, target);
        } catch (IOException | RuntimeException e) {
            OtherSide.LOGGER.warn("Could not install the Other Side shader pack", e);
        }
    }

    /** Once in a world: if the pack in use is this one and it was just updated, Iris loads the new copy. */
    public static void onClientTick(ClientTickEvent.Post event) {
        if (reloadChecked || Minecraft.getInstance().level == null) {
            return;
        }
        reloadChecked = true;
        if (updated && inUse()) {
            reload();
        }
    }

    /** Whether Iris is drawing with this pack now. */
    public static boolean inUse() {
        if (!irisLoaded()) {
            return false;
        }
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Object config = iris.getMethod("getIrisConfig").invoke(null);
            boolean enabled = (Boolean) config.getClass().getMethod("areShadersEnabled").invoke(config);
            Optional<?> name = (Optional<?>) config.getClass().getMethod("getShaderPackName").invoke(config);
            return enabled && name.isPresent() && NAME.equals(name.get());
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            return false;
        }
    }

    /** Picks this pack in Iris and turns shaders on ({@code on}), or turns shaders off; Iris reloads. */
    public static boolean use(boolean on) {
        if (!irisLoaded()) {
            return false;
        }
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Object config = iris.getMethod("getIrisConfig").invoke(null);
            if (on) {
                config.getClass().getMethod("setShaderPackName", String.class).invoke(config, NAME);
            }
            config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
            config.getClass().getMethod("save").invoke(config);
            reload();
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            OtherSide.LOGGER.warn("Could not switch the Other Side shader pack", e);
            return false;
        }
    }

    private static void reload() {
        try {
            Method reload = Class.forName("net.irisshaders.iris.Iris").getMethod("reload");
            reload.invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            OtherSide.LOGGER.warn("Iris could not reload the shader pack", e);
        }
    }
}
