package com.marco.otherside.hearth.village;

import net.minecraft.ChatFormatting;
import net.minecraft.util.RandomSource;

/**
 * 1.86.0: how a Hearthlands villager takes life, and so what they charge. Cheerful ones sell cheap and put one thing on
 * sale each day; grumpy and stressed ones ask more (and take more of what they buy from you).
 */
public enum Personality {
    CHEERFUL("cheerful", 0.75F, true, ChatFormatting.GREEN),
    FRIENDLY("friendly", 0.9F, false, ChatFormatting.AQUA),
    CALM("calm", 1.0F, false, ChatFormatting.GRAY),
    GRUMPY("grumpy", 1.25F, false, ChatFormatting.GOLD),
    STRESSED("stressed", 1.45F, false, ChatFormatting.RED);

    public final String key;
    /** What their prices are multiplied by. */
    public final float price;
    /** Whether one of their offers is half price each day. */
    public final boolean sales;
    public final ChatFormatting color;

    Personality(String key, float price, boolean sales, ChatFormatting color) {
        this.key = key;
        this.price = price;
        this.sales = sales;
        this.color = color;
    }

    /** Cheerful and calm folk are commoner than the stressed. */
    public static Personality random(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 22 ? CHEERFUL : roll < 46 ? FRIENDLY : roll < 70 ? CALM : roll < 87 ? GRUMPY : STRESSED;
    }

    public static Personality byKey(String key) {
        for (Personality p : values()) {
            if (p.key.equals(key)) {
                return p;
            }
        }
        return CALM;
    }
}
