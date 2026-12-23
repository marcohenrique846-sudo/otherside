package com.marco.otherside.world;

import com.marco.otherside.world.StarAtlas.Place;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1.91.0: the leaves of the atlas one can read ({@code client.AtlasPagesScreen}): how to use it, a leaf for each world, and,
 * only in the Radiant Atlas, those the older Mit had hidden. In the Star Atlas {@link #GLUED} stands in their place: it
 * hints at where she is. Words: {@code atlas.otherside.leaf.<id>.title/.body/.note} (tools/radiant_191_assets.py).
 */
public enum AtlasLeaf {
    GUIDE(null, false),
    OVERWORLD(Place.OVERWORLD, false),
    FOUNTAIN_PLAZA(Place.FOUNTAIN_PLAZA, false),
    VOID_CASTLE(Place.VOID_CASTLE, false),
    SKY_SANCTUARY(Place.SKY_SANCTUARY, false),
    COLOSSUS_ISLE(Place.COLOSSUS_ISLE, false),
    GLUED(null, false),
    HEARTHLANDS(Place.HEARTHLANDS, true),
    CRYSTAL_GARDEN(Place.CRYSTAL_GARDEN, true),
    STAR_OBSERVATORY(Place.STAR_OBSERVATORY, true),
    GUARDIANS(null, true),
    SECRETS(null, true),
    LETTER(null, true);

    /** The world it tells of (null: none). */
    @Nullable
    public final Place place;
    /** Only in the Radiant Atlas. */
    public final boolean hidden;

    AtlasLeaf(@Nullable Place place, boolean hidden) {
        this.place = place;
        this.hidden = hidden;
    }

    /** The leaves of the one atlas or the other, in order. */
    public static List<AtlasLeaf> of(boolean radiant) {
        List<AtlasLeaf> out = new ArrayList<>();
        for (AtlasLeaf leaf : values()) {
            if (radiant ? leaf != GLUED : !leaf.hidden) {
                out.add(leaf);
            }
        }
        return out;
    }

    public String key(String part) {
        return "atlas.otherside.leaf." + this.name().toLowerCase(Locale.ROOT) + "." + part;
    }
}
