package com.marco.otherside.client;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.util.HashMap;
import java.util.Map;

/**
 * Grass and flowers moving: the tops of plants (cross-shaped models: grass, flowers, saplings, ferns...) sway gently
 * all the time ({@link #BREEZE}) and more in the wind ({@link WindClient}). It is done in the terrain's vertex shader:
 * <ul>
 * <li>vanilla: the cutout shader of the built-in pack {@code resourcepacks/plant_sway} (corner 0 or 3 of a quad is a
 * top corner), with the {@code OthersideWind} uniform;</li>
 * <li>Sodium (which draws the terrain with shaders of its own, read from its jar): the optional mixins in
 * {@code mixin.sodium} patch its chunk vertex shader ({@link #patchSodium}; a top corner is one on the top edge of its
 * sprite) and set {@code u_OthersideWind} each time it is used ({@link #uploadToCurrentProgram}).</li>
 * </ul>
 * With an Iris shader pack the pack's own shaders draw the terrain, so nothing sways there.
 */
public final class PlantSway {

    /** How much plants sway with no wind at all (0..1, the wind's own scale). */
    public static final float BREEZE = 0.22F;

    /** This frame's values: strength (0..1), the way it bends (x, z) and the time (seconds). */
    static float strength;
    static float dirX;
    static float dirZ;
    static float seconds;

    /** Uniform locations by shader program. */
    private static final Map<Integer, Integer> LOCATIONS = new HashMap<>();

    private PlantSway() {
    }

    static void set(float strength, float dirX, float dirZ, float seconds) {
        PlantSway.strength = strength;
        PlantSway.dirX = dirX;
        PlantSway.dirZ = dirZ;
        PlantSway.seconds = seconds;
    }

    /** The bending, shared by both shaders: {@code P} the vertex's chunk-local position, {@code W} the uniform. */
    private static String bend(String position, String uniform, String top) {
        return "    if (" + uniform + ".x > 0.0) {\n"
                + "        vec3 swayF = fract(" + position + ");\n"
                + "        bool swayTop = (" + top + ") && (swayF.y < 0.02 || swayF.y > 0.98);\n"
                + "        bool swayInside = swayF.x > 0.02 && swayF.x < 0.98 && swayF.z > 0.02 && swayF.z < 0.98;\n"
                // only the crossed planes of a plant: their corners lie on the block's diagonals, near the corners (a wall's
                // post, a candle or a lantern has corners off the edges too, but not there)
                + "        vec2 swayD = abs(swayF.xz - 0.5);\n"
                + "        swayInside = swayInside && swayD.x > 0.3 && abs(swayD.x - swayD.y) < 0.06;\n"
                + "        if (swayTop && swayInside) {\n"
                + "            float swayT = " + uniform + ".w;\n"
                + "            float swayWave = 0.5 + 0.5 * sin(swayT * 2.3 + " + position + ".x * 0.55 + " + position + ".z * 0.4);\n"
                + "            float swayGust = 0.6 + 0.4 * sin(swayT * 0.8 + " + position + ".x * 0.13 - " + position + ".z * 0.09);\n"
                + "            float swayBend = " + uniform + ".x * (0.04 + 0.11 * swayWave * swayGust);\n"
                + "            position.xz += " + uniform + ".yz * swayBend;\n"
                + "            position.y -= swayBend * 0.25;\n"
                + "        }\n"
                + "    }\n";
    }

    /** Sodium's chunk vertex shader with the plants' swaying added (unchanged if it does not look as expected). */
    public static String patchSodium(String source) {
        String uniformAnchor = "uniform vec2 u_TexCoordShrink;";
        String positionAnchor = "    // Transform the vertex position into model-view-projection space";
        if (source == null || source.contains("u_OthersideWind") || !source.contains(uniformAnchor) || !source.contains(positionAnchor)) {
            return source;
        }
        com.marco.otherside.OtherSide.LOGGER.info("Other Side: plants sway in Sodium's terrain shader");
        return source.replace(uniformAnchor, uniformAnchor + "\nuniform vec4 u_OthersideWind;")
                .replace(positionAnchor, bend("_vert_position", "u_OthersideWind", "_vert_tex_diffuse_coord_bias.y > 0.0") + "\n" + positionAnchor);
    }

    /** Sets {@code u_OthersideWind} on the shader program in use (Sodium's, just bound for the terrain). */
    public static void uploadToCurrentProgram() {
        int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        if (program == 0) {
            return;
        }
        int location = LOCATIONS.computeIfAbsent(program, id -> GL20.glGetUniformLocation(id, "u_OthersideWind"));
        if (location >= 0) {
            GL20.glUniform4f(location, strength, dirX, dirZ, seconds);
        }
    }
}
