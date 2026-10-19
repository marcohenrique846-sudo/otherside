package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Level of an accessory, kept on its item stack (the {@code otherside:accessory_level} component) so it goes wherever
 * the item goes: the accessory panel, the inventory, a companion set free on the ground and back into the item.
 * <p>
 * It rises slowly with use; each accessory earns experience its own way and has its own levels:
 * <ul>
 *   <li>the Fairy: every flight it gives that runs out (its 30 s spent) is one experience point, and
 *       {@link #FAIRY_FLIGHTS_TO_LEVEL_2} of them make the Dark Fairy (level 2: endless flight, darker look, an aura
 *       around its owner in flight);</li>
 *   <li>the Battery Pack: every {@link ElectricForm#XP_TICKS} ticks in the Energy Form is one experience point, and
 *       {@link #BATTERY_XP_TO_LEVEL_2} of them make the Electric Ball (level 2: the wearer becomes a ball of
 *       electricity that shocks everything around, and is faster still);</li>
 *   <li>the X-Ray Vision: every reveal that finds a creature is one experience point, and
 *       {@link #XRAY_REVEALS_TO_LEVEL_2} of them make level 2 (looking at a creature shows its name, health, mana,
 *       Magic Practice, the item in its hand and its chosen spell).</li>
 * </ul>
 * A Power Bribe raises a worn accessory by one level at once.
 */
public record AccessoryLevel(int level, int xp) {

    public static final AccessoryLevel DEFAULT = new AccessoryLevel(1, 0);

    /** Flights the Fairy must spend to the end to become the Dark Fairy (level 2). */
    public static final int FAIRY_FLIGHTS_TO_LEVEL_2 = 20;
    /** Experience (20 s of Energy Form each: 10 minutes in all) the Battery Pack needs for the Electric Ball (level 2). */
    public static final int BATTERY_XP_TO_LEVEL_2 = 30;
    /** Reveals that found something the X-Ray Vision needs for level 2. */
    public static final int XRAY_REVEALS_TO_LEVEL_2 = 25;

    public static final Codec<AccessoryLevel> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 99).fieldOf("level").forGetter(AccessoryLevel::level),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("xp", 0).forGetter(AccessoryLevel::xp)
    ).apply(i, AccessoryLevel::new));
    public static final StreamCodec<ByteBuf, AccessoryLevel> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AccessoryLevel::level, ByteBufCodecs.VAR_INT, AccessoryLevel::xp, AccessoryLevel::new);

    public static AccessoryLevel of(ItemStack stack) {
        return stack.getOrDefault(OtherSide.ACCESSORY_LEVEL.get(), DEFAULT);
    }

    /** Highest level {@code item} can reach (1: it does not evolve yet). */
    public static int maxLevel(Item item) {
        return item == OtherSide.FAIRY.get() || item == OtherSide.BATTERY_PACK.get() || item == OtherSide.XRAY_MONOCLE.get() ? 2 : 1;
    }

    /** Experience {@code item} needs to rise from {@code level} to the next one (0 at its top level). */
    public static int xpToNext(Item item, int level) {
        if (level >= maxLevel(item)) {
            return 0;
        }
        return item == OtherSide.FAIRY.get() ? FAIRY_FLIGHTS_TO_LEVEL_2 : item == OtherSide.BATTERY_PACK.get() ? BATTERY_XP_TO_LEVEL_2
                : item == OtherSide.XRAY_MONOCLE.get() ? XRAY_REVEALS_TO_LEVEL_2 : 0;
    }

    public boolean isMax(Item item) {
        return this.level >= maxLevel(item);
    }

    /** This level with {@code amount} more experience, rising as many levels as it fills. */
    public AccessoryLevel plusXp(Item item, int amount) {
        int lvl = this.level;
        int exp = this.xp + amount;
        int need = xpToNext(item, lvl);
        while (need > 0 && exp >= need) {
            exp -= need;
            lvl++;
            need = xpToNext(item, lvl);
        }
        return new AccessoryLevel(lvl, need > 0 ? exp : 0);
    }

    /** One level up at once (the experience starts over), or this one at the top level. */
    public AccessoryLevel next(Item item) {
        return isMax(item) ? this : new AccessoryLevel(this.level + 1, 0);
    }
}
