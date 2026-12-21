package com.marco.otherside.hearth.village;

import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 1.86.0: the trades of the Hearthlands villagers. Each trade waits for a village level: a young village sells bread and
 * stone tools, a grown town diamonds and enchanted gear. The personality of the one selling scales every price.
 */
public final class Trades {

    public enum Job {
        FARMER("farmer"), SMITH("weaponsmith"), LIBRARIAN("librarian"), CLERIC("cleric"), BUTCHER("butcher"),
        MASON("mason"), FLETCHER("fletcher"), SHEPHERD("shepherd"), CARTOGRAPHER("cartographer");

        /** The vanilla profession skin ({@code textures/entity/villager/profession/<name>.png}). */
        public final String skin;

        Job(String skin) {
            this.skin = skin;
        }

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** The order the jobs are handed out in as a village fills up. */
        public static final Job[] ORDER = {FARMER, MASON, SMITH, BUTCHER, FARMER, LIBRARIAN, SHEPHERD, CLERIC, FLETCHER,
                CARTOGRAPHER, SMITH, FARMER, MASON, LIBRARIAN};
    }

    /**
     * One trade: from {@code level}; {@code buy} the player buys {@code count} of {@code item} for {@code emeralds},
     * otherwise the villager buys them; {@code enchant} enchants the item at that power.
     */
    private record Deal(int level, boolean buy, Item item, int count, int emeralds, int enchant) {
    }

    private static Deal sell(int level, Item item, int count, int emeralds) {
        return new Deal(level, true, item, count, emeralds, 0);
    }

    private static Deal take(int level, Item item, int count) {
        return new Deal(level, false, item, count, 1, 0);
    }

    private static Deal magic(int level, Item item, int emeralds, int power) {
        return new Deal(level, true, item, 1, emeralds, power);
    }

    private static List<Deal> deals(Job job) {
        return switch (job) {
            case FARMER -> List.of(take(0, Items.WHEAT, 20), take(0, Items.CARROT, 22), sell(0, Items.BREAD, 6, 1),
                    take(1, Items.POTATO, 24), sell(1, Items.CAKE, 1, 1), sell(1, Items.PUMPKIN_PIE, 4, 1),
                    sell(2, Items.GOLDEN_CARROT, 3, 3), sell(3, Items.GLISTERING_MELON_SLICE, 3, 4),
                    sell(4, Items.GOLDEN_APPLE, 1, 7), sell(5, Items.ENCHANTED_GOLDEN_APPLE, 1, 48));
            case SMITH -> List.of(take(0, Items.COAL, 15), sell(0, Items.STONE_SWORD, 1, 1), sell(0, Items.STONE_PICKAXE, 1, 1),
                    take(1, Items.IRON_INGOT, 4), sell(1, Items.IRON_SWORD, 1, 3), sell(1, Items.SHIELD, 1, 4),
                    sell(2, Items.IRON_CHESTPLATE, 1, 8), sell(2, Items.IRON_PICKAXE, 1, 4), sell(2, Items.BELL, 1, 18),
                    sell(3, Items.DIAMOND_SWORD, 1, 14), sell(3, Items.DIAMOND_PICKAXE, 1, 16),
                    sell(4, Items.DIAMOND_CHESTPLATE, 1, 24), sell(4, Items.DIAMOND_HELMET, 1, 16),
                    magic(5, Items.DIAMOND_SWORD, 30, 30), magic(5, Items.DIAMOND_PICKAXE, 32, 30));
            case LIBRARIAN -> List.of(take(0, Items.PAPER, 24), sell(0, Items.BOOKSHELF, 1, 9), sell(0, Items.LANTERN, 1, 1),
                    take(1, Items.BOOK, 4), magic(1, Items.BOOK, 8, 8), sell(2, Items.CLOCK, 1, 5), sell(2, Items.COMPASS, 1, 4),
                    magic(3, Items.BOOK, 16, 18), sell(4, Items.NAME_TAG, 1, 20), magic(5, Items.BOOK, 28, 30));
            case CLERIC -> List.of(take(0, Items.ROTTEN_FLESH, 32), sell(0, Items.REDSTONE, 2, 1), sell(1, Items.LAPIS_LAZULI, 1, 1),
                    take(2, Items.GOLD_INGOT, 3), sell(2, Items.GLOWSTONE, 1, 4), sell(3, Items.ENDER_PEARL, 1, 5),
                    sell(4, Items.EXPERIENCE_BOTTLE, 1, 3), sell(5, Items.TOTEM_OF_UNDYING, 1, 60));
            case BUTCHER -> List.of(take(0, Items.CHICKEN, 14), take(0, Items.PORKCHOP, 7), sell(0, Items.COOKED_PORKCHOP, 5, 1),
                    sell(1, Items.RABBIT_STEW, 1, 1), sell(2, Items.COOKED_BEEF, 5, 1), take(3, Items.SWEET_BERRIES, 10),
                    sell(3, Items.COOKED_MUTTON, 6, 1), sell(5, Items.GOLDEN_CARROT, 6, 4));
            case MASON -> List.of(take(0, Items.CLAY_BALL, 10), sell(0, Items.BRICKS, 10, 1), sell(1, Items.STONE_BRICKS, 8, 1),
                    take(2, Items.GRANITE, 16), sell(2, Items.POLISHED_ANDESITE, 8, 1), sell(3, Items.QUARTZ_BLOCK, 1, 1),
                    sell(4, Items.DEEPSLATE_TILES, 8, 1), sell(5, Items.AMETHYST_BLOCK, 2, 1));
            case FLETCHER -> List.of(take(0, Items.STICK, 32), sell(0, Items.ARROW, 16, 1), take(1, Items.STRING, 14),
                    sell(1, Items.BOW, 1, 2), sell(2, Items.CROSSBOW, 1, 3), take(3, Items.FEATHER, 24),
                    magic(4, Items.BOW, 12, 20), magic(5, Items.CROSSBOW, 16, 30));
            case SHEPHERD -> List.of(take(0, Items.WHITE_WOOL, 18), sell(0, Items.SHEARS, 1, 2), sell(1, Items.PURPLE_WOOL, 1, 1),
                    sell(1, Items.WHITE_BED, 1, 3), sell(2, Items.PAINTING, 3, 2), sell(3, Items.LOOM, 1, 2),
                    sell(4, Items.WHITE_BANNER, 1, 3));
            case CARTOGRAPHER -> List.of(take(0, Items.GLASS_PANE, 11), sell(0, Items.MAP, 1, 7), sell(1, Items.ITEM_FRAME, 1, 7),
                    take(2, Items.COMPASS, 1), sell(3, Items.SPYGLASS, 1, 6), sell(4, Items.GLOBE_BANNER_PATTERN, 1, 8));
        };
    }

    private Trades() {
    }

    /**
     * The offers of a villager of {@code job} and {@code personality} in a village of {@code level}: everything the level
     * allows, the newest last; with a cheerful seller, the day's {@code sale} (an index into them) at half price.
     */
    public static MerchantOffers offers(Job job, Personality personality, int level, RandomSource random, RegistryAccess registries, int sale) {
        MerchantOffers offers = new MerchantOffers();
        List<Deal> open = new ArrayList<>();
        for (Deal deal : deals(job)) {
            if (deal.level <= level) {
                open.add(deal);
            }
        }
        for (Deal deal : open) {
            float mult = personality.price;
            MerchantOffer offer;
            int uses = 12 + 2 * level;
            int xp = 2 + deal.level * 3;
            if (deal.buy) {
                int price = Math.max(1, Math.round(deal.emeralds * mult));
                ItemStack result = new ItemStack(deal.item, deal.count);
                if (deal.enchant > 0) {
                    result = EnchantmentHelper.enchantItem(random, result, deal.enchant, registries, Optional.empty());
                }
                ItemCost cost = price <= 64 ? new ItemCost(Items.EMERALD, price) : new ItemCost(Items.EMERALD_BLOCK, Math.max(1, price / 9));
                offer = new MerchantOffer(cost, result, uses, xp, 0.05F);
            } else {
                int count = Math.max(1, Math.min(64, Math.round(deal.count * mult)));
                offer = new MerchantOffer(new ItemCost(deal.item, count), new ItemStack(Items.EMERALD, deal.emeralds), uses, xp, 0.05F);
            }
            offers.add(offer);
        }
        if (personality.sales && !offers.isEmpty()) {
            MerchantOffer deal = offers.get(Math.floorMod(sale, offers.size()));
            deal.setSpecialPriceDiff(-Math.max(0, deal.getBaseCostA().getCount() / 2));
        }
        return offers;
    }

    /** The emeralds a trade moved (what it adds to the village's wealth). */
    public static int emeralds(MerchantOffer offer) {
        int n = 0;
        if (offer.getResult().is(Items.EMERALD)) {
            n += offer.getResult().getCount();
        }
        if (offer.getBaseCostA().is(Items.EMERALD)) {
            n += offer.getBaseCostA().getCount();
        }
        if (offer.getBaseCostA().is(Items.EMERALD_BLOCK)) {
            n += 9 * offer.getBaseCostA().getCount();
        }
        return n;
    }
}
