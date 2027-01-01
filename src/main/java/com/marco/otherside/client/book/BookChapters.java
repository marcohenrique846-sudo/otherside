package com.marco.otherside.client.book;

import com.marco.otherside.OtherSide;
import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.bench.SoulBenchRecipe;
import com.marco.otherside.client.cyber.CyberClient;
import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.client.magic.MagicClient;
import com.marco.otherside.client.magic.SpellCard;
import com.marco.otherside.client.race.RaceClient;
import com.marco.otherside.client.reincarnation.ReincarnationClient;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.deeds.Deeds;
import com.marco.otherside.magic.Additions;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.MagicPower;
import com.marco.otherside.magic.Missions;
import com.marco.otherside.magic.Morph;
import com.marco.otherside.magic.Spell;
import com.marco.otherside.race.Race;
import com.marco.otherside.reincarnation.Memory;
import com.marco.otherside.reincarnation.Reincarnation;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The chapters of the Adventure Book: the missions, the deeds (1.105.0), the bestiary, the items, the Soul Bench, the spells, the implants and the soul. */
final class BookChapters {

    static final int MISSIONS = 0;
    static final int DEEDS = 1;
    static final int BEASTS = 2;
    static final int ITEMS = 3;
    static final int BENCH = 4;
    static final int MAGIC = 5;
    static final int BODY = 6;
    static final int SOUL = 7;
    static final String[] KEYS = {"missions", "deeds", "beasts", "items", "bench", "magic", "body", "soul"};

    /** One chapter: how many pages it has (as large as {@code size} is), and each of them drawn. */
    interface Chapter {
        int pages(BookScreen book, int w, int h);

        void draw(BookScreen book, BookPage p, int page);
    }

    static final Chapter[] ALL = {new MissionsChapter(), new DeedsChapter(), new BeastsChapter(), new ItemsChapter(), new BenchChapter(), new MagicChapter(), new BodyChapter(), new SoulChapter()};

    private static final Map<ResourceLocation, LivingEntity> MODELS = new HashMap<>();

    private BookChapters() {
    }

    /** Forgets the creatures made to read their numbers (they belong to a world). */
    static void forget() {
        MODELS.clear();
    }

    static Component tab(int chapter) {
        return Component.translatable("screen.otherside.book.tab." + KEYS[chapter]);
    }

    private static Component sm(String key, Object... with) {
        return Component.translatable("screen.otherside.magic." + key, with);
    }

    private static Component bk(String key, Object... with) {
        return Component.translatable("screen.otherside.book." + key, with);
    }

    static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    static String name(ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.get(id).getDescription().getString();
    }

    @Nullable
    private static LivingEntity model(ResourceLocation id) {
        var level = Minecraft.getInstance().level;
        return level == null ? null : MODELS.computeIfAbsent(id, key -> {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
            return type != null && type.create(level) instanceof LivingEntity living ? living : null;
        });
    }

    private static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static void popIn(GuiGraphics g, float k, float cx, float cy) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        g.pose().scale(0.6F + 0.4F * k, 0.6F + 0.4F * k, 1.0F);
        g.pose().translate(-cx, -cy, 0.0F);
    }

    // ---------------------------------------------------------------------
    // The missions
    // ---------------------------------------------------------------------

    /** A spread for each boss reached: on the left what is told of it and where it is, on the right the list, ticked, and its portrait. */
    private static final class MissionsChapter implements Chapter {

        @Override
        public int pages(BookScreen book, int w, int h) {
            return 2 * Mth.clamp(Missions.current(Bestiary.client) + 1, 1, Missions.ALL.size());
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            int at = page / 2;
            int now = Missions.current(Bestiary.client);
            var mission = Missions.ALL.get(Math.min(at, Missions.ALL.size() - 1));
            if (page % 2 == 0) {
                this.told(p, mission, at, now);
            } else {
                this.list(book, p, mission, at, now);
            }
        }

        private void told(BookPage p, Missions.Mission mission, int at, int now) {
            GuiGraphics g = p.g;
            float s = p.small;
            float y = p.title(Component.translatable("screen.otherside.book").getString());
            y = p.para(bk("chapter", at + 1, name(mission.boss())), p.x, y, p.w, BookPage.RED, 1.0F, p.bottom()) + 2;
            y = p.para(Component.translatable(mission.placeKey()), p.x, y, p.w, BookPage.INK, s, p.bottom()) + 2;
            y = p.para(Component.translatable(mission.hintKey()), p.x, y, p.w, BookPage.INK, s, p.bottom()) + 2;
            if (now >= Missions.ALL.size()) {
                y = p.para(bk("all_done"), p.x, y, p.w, BookPage.GREEN, s, p.bottom()) + 2;
            }
            BookScreen.askWhere(at);
            Missions.Located where = Missions.client.get(at);
            float left = p.bottom() - y;
            if (where == null) {
                p.para(sm("mission_searching"), p.x, y, p.w, BookPage.SOFT, s, p.bottom());
                return;
            }
            if (where.state() == Missions.FOUND) {
                // a compass drawn in ink, its needle turning to where the boss is
                float r = Mth.clamp((left - 30.0F) / 2.0F, 13.0F, 26.0F);
                float cx = p.x + r + 2.0F;
                float cy = y + r + 2.0F;
                float k = Math.min(1.0F, p.next());
                var player = Minecraft.getInstance().player;
                double dx = player == null ? 0.0D : where.x() + 0.5D - player.getX();
                double dz = player == null ? 0.0D : where.z() + 0.5D - player.getZ();
                float angle = player == null ? 0.0F : (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F - player.getYRot();
                this.compass(g, cx, cy, r * k, angle);
                float tx = p.x + 2.0F * r + 10.0F;
                p.line(sm("mission_coords"), tx, y + 2, p.x + p.w - tx, BookPage.SOFT, s);
                p.line("X ~" + where.x() + "  Z ~" + where.z(), tx, y + 13, p.x + p.w - tx, BookPage.INK, 1.0F);
                p.line(sm("mission_distance", Missions.approx((int) Math.sqrt(dx * dx + dz * dz))), tx, y + 25, p.x + p.w - tx, BookPage.INK, s);
                y += 2.0F * r + 8.0F;
            } else {
                y = p.para(sm(where.state() == Missions.NOT_OVERWORLD ? "mission_overworld" : where.state() == Missions.LOCKED ? "mission_locked" : "mission_not_found"),
                        p.x, y, p.w, BookPage.RED, s, p.bottom()) + 2;
            }
            if (y + 13 <= p.bottom()) {
                String again = sm("mission_search").getString();
                p.button("search", again, p.x, y, Math.min(p.w, p.font.width(again) * 0.875F + 14.0F), true, () -> {
                    Missions.client.remove(at);
                    BookScreen.forgetAsked(at);
                    play(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
                });
            }
        }

        private void compass(GuiGraphics g, float cx, float cy, float r, float angle) {
            Motion.disc(g, cx, cy, r, 0x30B86A22);
            Motion.ring(g, cx, cy, r, 1.2F, 0xFF5A2D10);
            Motion.ring(g, cx, cy, r * 0.78F, 0.7F, 0xA05A2D10);
            for (int i = 0; i < 16; i++) {
                float a = i * Mth.TWO_PI / 16.0F;
                float in = i % 4 == 0 ? 0.55F : i % 2 == 0 ? 0.68F : 0.72F;
                Motion.line(g, cx + Mth.cos(a) * r * in, cy + Mth.sin(a) * r * in, cx + Mth.cos(a) * r * 0.78F, cy + Mth.sin(a) * r * 0.78F, 0.8F, 0xC05A2D10, 0xC05A2D10);
            }
            // (turned on a spring, so that it swings past and settles)
            float now = Motion.spring("book.needle", angle, angle, 60.0F, 6.0F) * Mth.DEG_TO_RAD;
            float sway = Mth.sin(Motion.time() * 2.3F) * 0.05F;
            float ax = Mth.sin(now + sway);
            float ay = -Mth.cos(now + sway);
            Motion.line(g, cx, cy, cx + ax * r * 0.70F, cy + ay * r * 0.70F, 2.4F, 0xFFB02A14, 0xFFE04A24);
            Motion.line(g, cx, cy, cx - ax * r * 0.55F, cy - ay * r * 0.55F, 2.0F, 0xFF3A3A40, 0xFF8A8A92);
            Motion.disc(g, cx, cy, 2.0F, 0xFFE8B040);
        }

        private void list(BookScreen book, BookPage p, Missions.Mission shown, int at, int now) {
            float y = p.title(sm("missions_title").getString());
            float step = p.h >= 230 ? 17.0F : 14.0F;
            for (int i = 0; i < Missions.ALL.size(); i++) {
                ResourceLocation boss = Missions.ALL.get(i).boss();
                boolean done = Bestiary.client.getOrDefault(boss, 0) > 0;
                boolean open = i <= now;
                float k = Math.min(1.0F, p.next());
                boolean over = open && p.over(p.x, y, p.x + p.w, y + step);
                float lit = Motion.hover("mission." + i, over);
                float shake = Motion.spring("shake.mission." + i, 0.0F, 0.0F, 900.0F, 12.0F);
                p.g.pose().pushPose();
                p.g.pose().translate((1.0F - k) * 12.0F + 3.0F * lit + shake, 0.0F, 0.0F);
                if (i == at) {
                    Motion.across(p.g, p.x, y, p.x + p.w, y + step - 1.0F, 0x50E08A20, 0x00E08A20);
                }
                // (each tick is drawn in its turn, a moment after its line)
                BookArt.box(p.g, p.x, y - 1.0F, done ? Mth.clamp((p.since - 520.0F - i * 160.0F) / 260.0F, 0.0F, 1.0F) : 0.0F);
                p.line(open ? name(boss) : "???", p.x + 17, y + 3, p.w - 18, !open ? 0xFFB08A58 : done ? BookPage.SOFT : BookPage.INK, 1.0F);
                p.g.pose().popPose();
                int to = i;
                p.hit(p.x, y, p.x + p.w, y + step, () -> {
                    if (to <= now) {
                        book.turnTo(MISSIONS, to * 2);
                    } else {
                        Motion.kick("shake.mission." + to, 60.0F);
                        play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F);
                    }
                });
                y += step;
            }
            float room = p.bottom() - y;
            float scale = Math.min(1.0F, room / BookArt.LARGE);
            if (scale > 0.3F) {
                // (portraits from the start: the book tells whom to look for)
                p.sketch(shown.boss(), p.x + p.w / 2.0F, y + room / 2.0F, true, scale, true);
            }
        }
    }

    // ---------------------------------------------------------------------
    // The bestiary
    // ---------------------------------------------------------------------

    private static final class BeastsChapter implements Chapter {

        private static int cellH(int h) {
            return h < 200 ? 50 : 58;
        }

        private static int cols(int w) {
            return Math.max(2, w / 49);
        }

        /** How many plates a page holds ({@code first}: under the title). */
        private static int plates(int w, int h, boolean first) {
            return cols(w) * Math.max(1, (h - 9 - (first ? 40 : 4)) / cellH(h));
        }

        static List<ResourceLocation> creatures() {
            var met = Bestiary.client;
            List<ResourceLocation> out = new ArrayList<>(Bestiary.BOSSES);
            List<ResourceLocation> rest = new ArrayList<>();
            for (var id : met.keySet()) {
                if (!Bestiary.isBoss(id)) {
                    rest.add(id);
                }
            }
            rest.sort(Comparator.comparing((ResourceLocation id) -> !id.getNamespace().equals(OtherSide.MODID)).thenComparing(BookChapters::name));
            out.addAll(rest);
            return out;
        }

        @Override
        public int pages(BookScreen book, int w, int h) {
            if (book.detail() != null) {
                return Detail.pages(book.detail(), false, w, h);
            }
            int left = creatures().size() - plates(w, h, true);
            return 1 + Math.max(1, Mth.positiveCeilDiv(Math.max(0, left), plates(w, h, false)));
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            if (book.detail() != null) {
                Detail.draw(book, p, book.detail(), false, page);
                return;
            }
            var met = Bestiary.client;
            List<ResourceLocation> all = creatures();
            int from = page == 0 ? 0 : plates(p.w, p.h, true) + (page - 1) * plates(p.w, p.h, false);
            float y = p.y + 2;
            if (page == 0) {
                y = p.title(tab(BEASTS).getString());
                long beaten = met.values().stream().filter(n -> n > 0).count();
                p.centered(bk("beasts_count", met.size(), beaten).getString(), p.x + p.w / 2.0F, y - 1, p.w, BookPage.SOFT, p.small);
                y = Math.max(y + 9, p.y + 38);
            }
            int cols = cols(p.w);
            float cw = p.w / (float) cols;
            int cellH = cellH(p.h);
            int n = plates(p.w, p.h, page == 0);
            for (int i = 0; i < n && from + i < all.size(); i++) {
                ResourceLocation id = all.get(from + i);
                float cx = p.x + cw * (i % cols + 0.5F);
                float cy = y + (i / cols) * cellH;
                boolean known = met.containsKey(id);
                boolean boss = Bestiary.isBoss(id);
                boolean over = p.over(cx - cw / 2.0F, cy, cx + cw / 2.0F, cy + cellH - 2);
                float lift = Motion.spring("beast." + id, 0.0F, over && known ? 1.0F : 0.0F, 290.0F, 14.0F);
                float shake = Motion.spring("shake." + id, 0.0F, 0.0F, 900.0F, 12.0F);
                p.g.pose().pushPose();
                p.g.pose().translate(cx + shake, cy + 21.0F, 0.0F);
                p.g.pose().mulPose(Axis.ZP.rotationDegrees(Mth.sin(Motion.time() * 5.0F) * 3.0F * lift));
                p.g.pose().scale(1.0F + 0.18F * lift, 1.0F + 0.18F * lift, 1.0F);
                if (boss) {
                    float k = Math.min(1.0F, p.appear(i));
                    Motion.ring(p.g, 0.0F, 0.0F, 22.0F * k, 0.8F, known ? 0xB09A3C0C : 0x509A3C0C);
                }
                p.sketch(id, 0.0F, 0.0F, false, 1.0F, known);
                p.g.pose().popPose();
                String label = known ? name(id) : "???";
                p.centered(label, cx, cy + cellH - (cellH > 50 ? 15 : 10), cw - 3, known ? boss ? BookPage.RED : BookPage.INK : 0xFFB08A58, 0.75F);
                int kills = met.getOrDefault(id, 0);
                if (kills > 0) {
                    p.centered("× " + kills, cx + (cellH > 50 ? 0.0F : cw * 0.32F), cy + (cellH > 50 ? 50 : 1), cw - 4, BookPage.GREEN, 0.625F);
                }
                p.hit(cx - cw / 2.0F, cy, cx + cw / 2.0F, cy + cellH - 2, () -> {
                    if (known) {
                        Motion.kick("beast." + id, 9.0F);
                        book.openDetail(id);
                    } else {
                        Motion.kick("shake." + id, 60.0F);
                        play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F);
                    }
                });
            }
        }
    }

    // ---------------------------------------------------------------------
    // The items
    // ---------------------------------------------------------------------

    private static final class ItemsChapter implements Chapter {

        private static final int CELL = 24;
        @Nullable
        private static List<Item> modItems;

        static List<Item> modItems() {
            if (modItems == null) {
                List<Item> items = new ArrayList<>();
                for (Item item : BuiltInRegistries.ITEM) {
                    if (Bestiary.survivalItem(item)) {
                        items.add(item);
                    }
                }
                modItems = items;
            }
            return modItems;
        }

        private static int cells(int w, int h, boolean first) {
            return Math.max(3, w / CELL) * Math.max(1, (h - 11 - (first ? 40 : 4)) / CELL);
        }

        @Override
        public int pages(BookScreen book, int w, int h) {
            if (book.detail() != null) {
                return Detail.pages(book.detail(), true, w, h);
            }
            int left = modItems().size() - cells(w, h, true);
            return 1 + Math.max(1, Mth.positiveCeilDiv(Math.max(0, left), cells(w, h, false)));
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            if (book.detail() != null) {
                Detail.draw(book, p, book.detail(), true, page);
                return;
            }
            List<Item> items = new ArrayList<>(modItems());
            items.sort(Comparator.comparing(item -> !Bestiary.clientItems.contains(BuiltInRegistries.ITEM.getKey(item))));
            float y = p.y + 2;
            if (page == 0) {
                y = p.title(tab(ITEMS).getString());
                long found = items.stream().filter(item -> Bestiary.clientItems.contains(BuiltInRegistries.ITEM.getKey(item))).count();
                p.centered(bk("items_count", found, items.size()).getString(), p.x + p.w / 2.0F, y - 1, p.w, BookPage.SOFT, p.small);
                y = Math.max(y + 9, p.y + 38);
            }
            int from = page == 0 ? 0 : cells(p.w, p.h, true) + (page - 1) * cells(p.w, p.h, false);
            int cols = Math.max(3, p.w / CELL);
            float cw = p.w / (float) cols;
            int n = cells(p.w, p.h, page == 0);
            for (int i = 0; i < n && from + i < items.size(); i++) {
                Item item = items.get(from + i);
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                boolean known = Bestiary.clientItems.contains(id);
                float cx = p.x + cw * (i % cols + 0.5F);
                float cy = y + (i / cols + 0.5F) * CELL;
                float k = p.appear(i / 3);
                if (k <= 0.0F) {
                    continue;
                }
                boolean over = p.over(cx - cw / 2.0F, cy - 12, cx + cw / 2.0F, cy + 12);
                float lift = Motion.spring("beast." + id, 0.0F, over && known ? 1.0F : 0.0F, 290.0F, 14.0F);
                float shake = Motion.spring("shake." + id, 0.0F, 0.0F, 900.0F, 12.0F);
                Motion.ring(p.g, cx, cy, 10.5F * Math.min(1.0F, k), 0.6F, known ? 0x705A2D10 : 0x305A2D10);
                p.g.pose().pushPose();
                p.g.pose().translate(cx + shake, cy - 2.0F * lift, 0.0F);
                p.g.pose().mulPose(Axis.ZP.rotationDegrees(Mth.sin(Motion.time() * 6.0F) * 8.0F * lift));
                p.g.pose().scale(k + 0.35F * lift, k + 0.35F * lift, 1.0F);
                if (known) {
                    p.g.renderItem(new ItemStack(item), -8, -8);
                } else {
                    p.g.drawString(p.font, "?", -2, -4, 0x807A4A20, false);
                }
                p.g.pose().popPose();
                if (over) {
                    book.tip(known ? new ItemStack(item).getHoverName() : sm("unknown"));
                }
                p.hit(cx - cw / 2.0F, cy - 12, cx + cw / 2.0F, cy + 12, () -> {
                    if (known) {
                        book.openDetail(id);
                    } else {
                        Motion.kick("shake." + id, 60.0F);
                        play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F);
                    }
                });
            }
        }
    }

    // ---------------------------------------------------------------------
    // The Soul Bench
    // ---------------------------------------------------------------------

    /** What the Soul Bench makes, in the order of the names. */
    private static List<net.minecraft.world.item.crafting.RecipeHolder<SoulBenchRecipe>> benchRecipes() {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return List.of();
        }
        List<net.minecraft.world.item.crafting.RecipeHolder<SoulBenchRecipe>> all = new ArrayList<>(connection.getRecipeManager().getAllRecipesFor(SoulBench.RECIPE.get()));
        all.sort(Comparator.comparing(holder -> holder.value().result().getHoverName().getString()));
        return all;
    }

    /** The bench from above, in ink, {@code r} from its middle to its side: each ingredient on an arc with its number, and what they make in the circle. */
    private static void benchDrawing(BookPage p, SoulBenchRecipe recipe, float cx, float cy, float r) {
        GuiGraphics g = p.g;
        float time = Motion.time();
        float k = Math.min(1.0F, p.next());
        if (k <= 0.0F) {
            return;
        }
        int ink = 0xB05A2D10, faint = 0x505A2D10;
        // its edge, drawn round by the pen, with a second line inside it
        for (int inner = 0; inner < 2; inner++) {
            float a = (r - inner * 3.0F) * k;
            int c = inner == 0 ? ink : faint;
            Motion.box(g, cx - a, cy - a, cx + a, cy - a + 1, c);
            Motion.box(g, cx - a, cy + a - 1, cx + a, cy + a, c);
            Motion.box(g, cx - a, cy - a, cx - a + 1, cy + a, c);
            Motion.box(g, cx + a - 1, cy - a, cx + a, cy + a, c);
        }
        int n = recipe.ingredients().size();
        for (int i = 0; i < 4; i++) {
            float mid = (225.0F + 90.0F * i) * Mth.DEG_TO_RAD;
            boolean used = i < n;
            // the arc: two lines and its ends
            int parts = 10;
            float open = 0.56F * k;
            for (int j = 0; j < parts; j++) {
                float a0 = mid - open + 2.0F * open * j / parts, a1 = mid - open + 2.0F * open * (j + 1) / parts;
                for (float at : new float[]{0.56F, 0.95F}) {
                    Motion.line(g, cx + Mth.cos(a0) * r * at, cy + Mth.sin(a0) * r * at, cx + Mth.cos(a1) * r * at, cy + Mth.sin(a1) * r * at, 1.1F, used ? 0xE02B6A70 : faint, used ? 0xE02B6A70 : faint);
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                float a = mid + side * open;
                Motion.line(g, cx + Mth.cos(a) * r * 0.56F, cy + Mth.sin(a) * r * 0.56F, cx + Mth.cos(a) * r * 0.95F, cy + Mth.sin(a) * r * 0.95F, 1.1F, used ? 0xE02B6A70 : faint, used ? 0xE02B6A70 : faint);
            }
            if (!used) {
                continue;
            }
            // threads of light from it into the circle
            for (int j = 0; j < 4; j++) {
                float t = Mth.frac(time * 0.35F + j * 0.25F + i * 0.11F);
                float a = mid + t * 0.5F;
                float d = Mth.lerp(t * t * (3.0F - 2.0F * t), r * 0.58F, r * 0.22F);
                Motion.disc(g, cx + Mth.cos(a) * d, cy + Mth.sin(a) * d, 1.3F * Mth.sin(t * Mth.PI) + 0.2F, Motion.alpha(0.75F * k, 0x2FA0A0));
            }
        }
        float beat = 0.5F + 0.5F * Mth.sin(time * 2.0F);
        Motion.glow(g, cx, cy, r * (0.44F + 0.05F * beat) * k, r * (0.44F + 0.05F * beat) * k, Motion.alpha(0.30F + 0.12F * beat, 0x4FD0C8));
        Motion.ring(g, cx, cy, r * 0.29F * k, 1.0F, ink);
        Motion.ring(g, cx, cy, r * 0.35F * k, 0.6F, faint);
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12.0F + time * 0.15F;
            Motion.disc(g, cx + Mth.cos(a) * r * 0.42F * k, cy + Mth.sin(a) * r * 0.42F * k, 0.8F, ink);
        }
        int cycle = (int) (BookPage.now() / 1200L);
        for (int i = 0; i < n; i++) {
            float in = p.appear(5 + i * 2);
            ItemStack[] options = recipe.ingredients().get(i).getItems();
            if (in <= 0.0F || options.length == 0) {
                continue;
            }
            float a = (225.0F + 90.0F * i) * Mth.DEG_TO_RAD;
            float x = cx + Mth.cos(a) * r * 0.76F, y = cy + Mth.sin(a) * r * 0.76F;
            float size = Mth.clamp(r / 50.0F, 0.6F, 1.25F);
            ItemStack shown = options[cycle % options.length];
            popIn(g, in, x, y);
            g.pose().translate(x, y, 0.0F);
            g.pose().scale(size, size, 1.0F);
            g.renderItem(shown, -8, -8);
            // (how many, in a drop of ink: white alone is lost on the paper)
            String many = String.valueOf(recipe.ingredients().get(i).count());
            g.pose().translate(7.0F, 6.0F, 200.0F);
            Motion.disc(g, 0.0F, 0.0F, 5.0F, 0xF05A2D10);
            g.pose().scale(0.8F, 0.8F, 1.0F);
            g.drawString(p.font, many, Math.round(-p.font.width(many) / 2.0F + 0.5F), -4, 0xFFFFF3D0, false);
            g.pose().popPose();
        }
        float in = p.appear(14);
        if (in > 0.0F) {
            float size = Mth.clamp(r / 50.0F, 0.6F, 1.25F) * 1.15F;
            popIn(g, in, cx, cy);
            g.pose().translate(cx, cy + Mth.sin(time * 1.8F) * 1.2F, 10.0F);
            g.pose().scale(size, size, 1.0F);
            g.renderItem(recipe.result(), -8, -8);
            g.renderItemDecorations(p.font, recipe.result(), -8, -8);
            g.pose().popPose();
        }
    }

    /** The first page tells what the bench is and how it is made; then a page for each thing it makes, with what one has of what it takes. */
    /** 1.105.0: the achievements: the first page sums them up and names those within reach, the others hold them all, four or so to a page. */
    private static final class DeedsChapter implements Chapter {

        private static final float ROW = 28.0F;

        private static int perPage(int h) {
            return Math.max(2, (int) ((h - 9) / ROW));
        }

        @Override
        public int pages(BookScreen book, int w, int h) {
            return 1 + Math.max(1, Mth.positiveCeilDiv(Deeds.client.size(), perPage(h)));
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            var all = Deeds.client;
            if (page > 0) {
                int per = perPage(p.h);
                for (int i = 0; i < per && (page - 1) * per + i < all.size(); i++) {
                    row(book, p, all.get((page - 1) * per + i), p.y + i * Math.min(32.0F, (p.h - 9) / (float) per), i);
                }
                return;
            }
            float y = p.title(bk("deeds_title").getString());
            if (all.isEmpty()) {
                p.para(bk("deeds_none"), p.x, y, p.w, BookPage.SOFT, p.small, p.bottom());
                return;
            }
            int done = (int) all.stream().filter(Deeds.Deed::isDone).count();
            String count = bk("deeds_count", done, all.size()).getString();
            p.bar("deeds", p.x, y + 1, p.w - p.font.width(count) - 6, done / (float) all.size(), 0xFF6E9A3A);
            p.write(count, p.x + p.w - p.font.width(count), y, BookPage.INK, 1.0F);
            y += 13.0F;
            y = p.para(bk(done == all.size() ? "deeds_all" : "deeds_how"), p.x, y, p.w, done == all.size() ? BookPage.GREEN : BookPage.INK, p.small, p.bottom()) + 2.0F;
            // what comes next: those begun first, then the first that are not done
            var next = all.stream().filter(d -> !d.isDone()).sorted(Comparator.comparingInt((Deeds.Deed d) -> d.done() > 0 ? 0 : 1)).toList();
            if (!next.isEmpty() && y + 12 + ROW <= p.bottom() + 6) {
                p.write(bk("deeds_last"), p.x, y, BookPage.RED, p.small);
                y += 12.0F;
                for (int i = 0; i < next.size() && y + ROW <= p.bottom() + 6; i++, y += ROW) {
                    row(book, p, next.get(i), y, i + 2);
                }
            }
        }

        /** One of them: its picture in an inked frame (a great one's in gold, ticked when it is done), its name, what it asks. */
        private static void row(BookScreen book, BookPage p, Deeds.Deed deed, float y, int n) {
            GuiGraphics g = p.g;
            boolean done = deed.isDone();
            float in = p.appear(3 + n * 2);
            if (in <= 0.0F) {
                return;
            }
            float cx = p.x + 12.0F, cy = y + 12.0F;
            boolean over = p.over(p.x, y, p.x + p.w, y + ROW - 2);
            float lift = Motion.hover("book.deed." + deed.id(), over);
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0.0F);
            g.pose().scale(in * (1.0F + 0.08F * lift), in * (1.0F + 0.08F * lift), 1.0F);
            int line = done ? deed.great() ? 0xFFC08A1E : 0xFF5A2D10 : 0x805A2D10;
            if (deed.great()) { // (a lozenge behind it)
                g.pose().pushPose();
                g.pose().mulPose(Axis.ZP.rotationDegrees(45.0F));
                g.fill(-10, -10, 10, 10, line);
                g.fill(-9, -9, 9, 9, done ? 0xFFF2CF74 : 0xFFDDB877);
                g.pose().popPose();
            }
            g.fill(-11, -11, 11, 11, line);
            g.fill(-10, -10, 10, 10, done ? 0xFFF3D99A : 0xFFD9B374);
            g.renderItem(deed.icon(), -8, -8);
            if (!done) {
                g.pose().translate(0.0F, 0.0F, 200.0F);
                g.fill(-10, -10, 10, 10, 0x90D0A866); // (faded, as under the paper)
            }
            g.pose().popPose();
            float tx = p.x + 28.0F;
            float w = p.x + p.w - tx;
            String state = !done && deed.total() > 1 ? deed.done() + "/" + deed.total() : "";
            float wide = done ? 12.0F : state.isEmpty() ? 0.0F : p.font.width(state) * p.small + 5.0F;
            p.line(deed.title().getString(), tx, y + 1, w - wide, done ? deed.great() ? 0xFF9A5A08 : BookPage.INK : BookPage.SOFT, 0.95F);
            if (done) { // (ticked, in the two strokes of a pen)
                float k = p.appear(6 + n * 2);
                int x = Math.round(p.x + p.w) - 9;
                int ty = Math.round(y) + 1;
                for (int i = 0; i < 9 && i < k * 9.0F; i++) {
                    int up = i < 3 ? 4 + i : 9 - i;
                    g.fill(x + i, ty + up - 1, x + i + 1, ty + up + 1, BookPage.GREEN);
                }
            } else if (wide > 0.0F) {
                p.write(state, p.x + p.w - wide + 5.0F, y + 2, BookPage.RED, p.small);
            }
            p.para(deed.text(), tx, y + 11, w, done ? BookPage.INK : BookPage.SOFT, 0.75F, y + ROW);
            if (over) {
                book.tip(deed.text());
            }
        }
    }

    private static final class BenchChapter implements Chapter {

        @Override
        public int pages(BookScreen book, int w, int h) {
            return Math.max(2, 1 + benchRecipes().size());
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            if (page == 0) {
                float y = p.title(bk("bench_title").getString());
                y = p.para(bk("bench_how"), p.x, y, p.w, BookPage.INK, p.small, p.bottom() - 52);
                CraftingRecipe make = Detail.crafting(SoulBench.ITEM.get());
                if (make != null && y + 44 < p.bottom()) {
                    p.centered(bk("bench_make").getString(), p.x + p.w / 2.0F, y + 2, p.w, BookPage.RED, p.small);
                    Detail.grid(p, make, y + 13);
                }
                return;
            }
            var all = benchRecipes();
            if (page > all.size()) {
                return;
            }
            SoulBenchRecipe recipe = all.get(page - 1).value();
            float y = p.title(recipe.result().getHoverName().getString());
            int n = recipe.ingredients().size();
            float list = 12.0F + n * 11.0F + 11.0F;
            float r = Mth.clamp((p.bottom() - y - list - 6.0F) / 2.0F, 24.0F, Math.min(62.0F, p.w / 2.0F - 2.0F));
            float cx = p.x + p.w / 2.0F, cy = y + 2.0F + r;
            benchDrawing(p, recipe, cx, cy, r);
            // its own page, for who knows it
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(recipe.result().getItem());
            if (p.over(cx - 13, cy - 13, cx + 13, cy + 13)) {
                book.tip(recipe.result().getHoverName());
            }
            if (Bestiary.clientItems.contains(id)) {
                p.hit(cx - 13, cy - 13, cx + 13, cy + 13, () -> book.readItem(id));
            }
            y = cy + r + 6.0F;
            p.write(bk("bench_needs"), p.x, y, BookPage.RED, p.small);
            y += 11.0F;
            var player = Minecraft.getInstance().player;
            boolean whole = true;
            for (int i = 0; i < n; i++) {
                var need = recipe.ingredients().get(i);
                ItemStack[] options = need.getItems();
                if (options.length == 0) {
                    continue;
                }
                ItemStack shown = options[(int) (BookPage.now() / 1200L) % options.length];
                int have = 0;
                for (int s = 0; player != null && s < player.getInventory().getContainerSize(); s++) {
                    ItemStack stack = player.getInventory().getItem(s);
                    have += need.ingredient().test(stack) ? stack.getCount() : 0;
                }
                boolean enough = have >= need.count();
                whole &= enough;
                float in = p.appear(8 + i * 2);
                if (in > 0.0F && y + 9 < p.bottom() + 6) {
                    p.g.pose().pushPose();
                    p.g.pose().translate(p.x + 5.0F, y + 3.5F, 0.0F);
                    p.g.pose().scale(0.6F * in, 0.6F * in, 1.0F);
                    p.g.renderItem(shown, -8, -8);
                    p.g.pose().popPose();
                    String count = Math.min(have, 999) + "/" + need.count();
                    float wide = p.font.width(count) * p.small;
                    p.line(need.count() + "× " + shown.getHoverName().getString(), p.x + 13.0F, y, p.w - wide - 18.0F, BookPage.INK, p.small);
                    p.write(count, p.x + p.w - wide, y, enough ? BookPage.GREEN : BookPage.RED, p.small);
                    if (p.over(p.x, y - 2, p.x + p.w, y + 9)) {
                        book.tip(bk("bench_more", have, need.count()));
                    }
                }
                y += 11.0F;
            }
            if (whole && n > 0 && y + 6 < p.bottom() + 6) {
                p.centered(bk("bench_ready").getString(), cx, y, p.w, BookPage.GREEN, p.small);
            }
        }
    }

    // ---------------------------------------------------------------------
    // What is told at length of a creature or an item
    // ---------------------------------------------------------------------

    private static final class Detail {

        /** A line of the text on the right and on the pages after it. */
        private record Line(String text, float indent, int color, float scale, float height, boolean dot) {
        }

        private static List<Line> lines(ResourceLocation id, boolean item, int w) {
            String kind = item ? Additions.ITEM : Additions.CREATURE;
            float s = w >= 200 ? 0.875F : 0.75F;
            List<Line> out = new ArrayList<>();
            out.add(new Line(sm("about").getString(), 0, BookPage.RED, 1.0F, 12, false));
            String name = item ? new ItemStack(BuiltInRegistries.ITEM.get(id)).getHoverName().getString() : name(id);
            boolean locked = !item && !Bestiary.detailed(Bestiary.client, id);
            Component about = locked ? sm("locked", name) : Additions.described(kind, id) ? Component.translatable("about.otherside." + kind + "." + id.getPath())
                    : item ? sm("about_egg", name) : sm("about_vanilla", category(model(id)));
            add(out, about, 0, BookPage.INK, s, w);
            if (locked) {
                return out;
            }
            out.add(new Line("", 0, 0, 1.0F, 5, false));
            out.add(new Line(sm("history").getString(), 0, BookPage.RED, 1.0F, 12, false));
            List<String> history = Additions.history(kind, id);
            if (history.isEmpty()) {
                add(out, sm("history_vanilla"), 0, BookPage.SOFT, s, w);
            }
            for (String version : history) {
                String date = Additions.date(version);
                out.add(new Line(version + (date == null ? "" : "  ·  " + dateText(date)), 9, BookPage.BLUE, s, 10 * s + 1, true));
                add(out, Additions.described(kind, id) ? Component.translatable("history.otherside." + kind + "." + id.getPath() + "." + version) : sm("history_came"),
                        9, BookPage.INK, s, w);
                out.add(new Line("", 0, 0, 1.0F, 3, false));
            }
            return out;
        }

        private static void add(List<Line> out, Component text, float indent, int color, float scale, int w) {
            for (var line : Minecraft.getInstance().font.split(text, (int) ((w - indent) / scale))) {
                out.add(new Line(BookPage.plain(line), indent, color, scale, 10.0F * scale, false));
            }
        }

        /** Where each page of the text begins (the first page of it is the right one of the first spread). */
        private static List<Integer> breaks(List<Line> lines, int h) {
            List<Integer> out = new ArrayList<>(List.of(0));
            float y = 0.0F;
            for (int i = 0; i < lines.size(); i++) {
                Line line = lines.get(i);
                // (a heading goes on with what it is the heading of)
                float need = line.height + (line.dot || line.color == BookPage.RED ? 10.0F : 0.0F);
                if (y + need > h - 13 && y > 0.0F) {
                    out.add(i);
                    y = 0.0F;
                }
                y += line.height;
            }
            return out;
        }

        static int pages(ResourceLocation id, boolean item, int w, int h) {
            int n = 1 + breaks(lines(id, item, w), h).size();
            return n + n % 2;
        }

        static void draw(BookScreen book, BookPage p, ResourceLocation id, boolean item, int page) {
            if (page == 0) {
                front(book, p, id, item);
                return;
            }
            List<Line> lines = lines(id, item, p.w);
            List<Integer> breaks = breaks(lines, p.h);
            if (page - 1 >= breaks.size()) {
                return;
            }
            int to = page < breaks.size() ? breaks.get(page) : lines.size();
            float y = p.y + 1;
            float from = -1.0F;
            for (int i = breaks.get(page - 1); i < to; i++) {
                Line line = lines.get(i);
                if (line.dot) {
                    float k = p.written(p.x, y);
                    if (from >= 0.0F && k > 0.5F) {
                        p.g.fill(p.x + 3, Math.round(from), p.x + 4, Math.round(y), 0x705A2D10);
                    }
                    Motion.disc(p.g, p.x + 3.5F, y + 3.5F, 2.5F * k, 0xFF9A3C0C);
                    from = y + 6.0F;
                }
                p.write(line.text, p.x + line.indent, y, line.color, line.scale);
                y += line.height;
            }
        }

        private static void front(BookScreen book, BookPage p, ResourceLocation id, boolean item) {
            GuiGraphics g = p.g;
            float s = p.small;
            p.button("back", "‹ " + sm("back").getString(), p.x, p.y, Math.min(60, p.w / 2), true, book::closeDetail);
            Item theItem = item ? BuiltInRegistries.ITEM.get(id) : null;
            LivingEntity model = item ? null : model(id);
            boolean boss = !item && Bestiary.isBoss(id);
            // (an item leaves room below for how it is made)
            float box = item ? Mth.clamp(p.h - 116.0F, 44.0F, BookArt.LARGE) : Mth.clamp(p.h - 100.0F, 54.0F, BookArt.LARGE);
            float cx = p.x + p.w / 2.0F;
            float cy = p.y + 15 + box / 2.0F;
            if (theItem != null) {
                float k = p.next();
                float size = Math.min((box - 4.0F) * 0.65F, 48.0F);
                Motion.ring(g, cx, cy, size * 0.68F * Math.min(1.0F, k), 1.0F, 0x905A2D10);
                Motion.ring(g, cx, cy, size * 0.76F * Math.min(1.0F, k), 0.6F, 0x605A2D10);
                float time = Motion.time();
                g.pose().pushPose();
                g.pose().translate(cx, cy + Mth.sin(time * 2.0F) * 2.0F, 0.0F);
                g.pose().mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 1.3F) * 6.0F));
                g.pose().scale(size / 16.0F * k, size / 16.0F * k, 1.0F);
                g.renderItem(new ItemStack(theItem), -8, -8);
                g.pose().popPose();
            } else {
                p.sketch(id, cx, cy, true, box / BookArt.LARGE, true);
            }
            float y = p.y + 18 + box;
            String name = item ? new ItemStack(theItem).getHoverName().getString() : name(id);
            p.centered(name, cx, y, p.w, boss ? BookPage.RED : 0xFF5A2D10, p.w >= 200 ? 1.5F : 1.25F);
            y += p.w >= 200 ? 15 : 12;
            List<String> facts = facts(id, theItem, model, boss);
            int cols = p.w >= 200 && facts.size() > 4 ? 2 : 1;
            float cw = p.w / (float) cols;
            for (int i = 0; i < facts.size(); i++) {
                p.line(facts.get(i), p.x + (i % cols) * cw, y + (i / cols) * 9.0F, cw - 4, i == 0 ? BookPage.SOFT : BookPage.INK, s);
            }
            y += Mth.positiveCeilDiv(facts.size(), cols) * 9.0F + 3.0F;
            if (!item && knowsMorph() && Bestiary.client.getOrDefault(id, 0) > 0 && !boss && y + 13 <= p.bottom() + 6) {
                boolean chosen = id.equals(Morph.clientChosen);
                String label = sm(chosen ? "form_current" : "form_use").getString();
                p.button("form", label, p.x, y, Math.min(p.w, p.font.width(label) * 0.875F + 12.0F), true, () -> {
                    PacketDistributor.sendToServer(new Morph.Choose(chosen ? "" : id.toString()));
                    play(SoundEvents.AMETHYST_BLOCK_CHIME, chosen ? 0.8F : 1.3F);
                });
            }
            if (theItem != null) {
                recipe(p, theItem, y);
            }
        }

        private static List<String> facts(ResourceLocation id, @Nullable Item theItem, @Nullable LivingEntity model, boolean boss) {
            List<String> facts = new ArrayList<>();
            boolean ours = id.getNamespace().equals(OtherSide.MODID);
            if (theItem != null) {
                facts.add(sm(theItem instanceof SpawnEggItem ? "kind_egg" : theItem instanceof BlockItem ? "kind_block" : "kind_item").getString());
                ItemStack stack = new ItemStack(theItem);
                facts.add((stack.getMaxDamage() > 0 ? sm("stat_durability", stack.getMaxDamage()) : sm("stat_stack", stack.getMaxStackSize())).getString());
                facts.add(sm("stat_rarity", sm("rarity." + stack.getRarity().name().toLowerCase(Locale.ROOT))).getString());
            } else {
                facts.add((boss ? sm("kind_boss") : sm(ours ? "kind_mod" : "kind_vanilla", category(model))).getString());
                int kills = Bestiary.client.getOrDefault(id, 0);
                if (model != null && !Bestiary.detailed(Bestiary.client, id)) {
                    facts.add(sm("seen").getString());
                } else if (model != null && Bestiary.unbeatable(id)) {
                    facts.add(sm("unbeatable").getString());
                    facts.add(sm("size." + id.getPath()).getString());
                } else if (model != null) {
                    facts.add(sm("stat_health", number(model.getMaxHealth())).getString());
                    var attack = model.getAttribute(Attributes.ATTACK_DAMAGE);
                    if (attack != null && attack.getValue() > 0.0D) {
                        facts.add(sm("stat_attack", number((float) attack.getValue())).getString());
                    }
                    facts.add(sm("stat_size", number(model.getBbWidth()), number(model.getBbHeight())).getString());
                    int practice = MagicPower.practice(id);
                    if (practice > 0) {
                        MagicPayloads.Sync state = MagicClient.state();
                        int own = state == null ? 0 : MagicData.practiceLevel(state.practice());
                        float resisted = boss ? MagicPower.bossResistance(own, practice) : MagicPower.resistance(practice);
                        facts.add(sm("stat_practice", practice, Math.round(resisted * 100.0F)).getString());
                    }
                    facts.add((kills > 0 ? sm("defeated", kills) : sm("seen")).getString());
                }
            }
            return facts;
        }

        private static void recipe(BookPage p, Item item, float y) {
            var mc = Minecraft.getInstance();
            if (mc.getConnection() == null || mc.level == null || y + 28 > p.bottom()) {
                return;
            }
            CraftingRecipe found = crafting(item);
            if (found == null) {
                if (!cooking(p, item, y)) {
                    for (var holder : benchRecipes()) {
                        if (holder.value().result().is(item)) {
                            float room = p.bottom() - y;
                            float size = Math.min(1.0F, room / 108.0F);
                            benchDrawing(p, holder.value(), p.x + p.w / 2.0F, y + 54.0F * size, 50.0F * size);
                            return;
                        }
                    }
                }
                return;
            }
            grid(p, found, y);
        }

        @Nullable
        static CraftingRecipe crafting(Item item) {
            var mc = Minecraft.getInstance();
            if (mc.getConnection() != null && mc.level != null) {
                for (var holder : mc.getConnection().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
                    if (holder.value().getResultItem(mc.level.registryAccess()).is(item)) {
                        return holder.value();
                    }
                }
            }
            return null;
        }

        /** What a furnace makes it of: that, a flame, and it. */
        private static boolean cooking(BookPage p, Item item, float y) {
            var mc = Minecraft.getInstance();
            for (var holder : mc.getConnection().getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
                ItemStack made = holder.value().getResultItem(mc.level.registryAccess());
                ItemStack[] options = holder.value().getIngredients().getFirst().getItems();
                if (made.is(item) && options.length > 0) {
                    GuiGraphics g = p.g;
                    float k = Math.min(1.0F, p.next());
                    float cx = p.x + p.w / 2.0F, cy = Math.min(y + 18.0F, p.bottom() - 14.0F);
                    int cycle = (int) (BookPage.now() / 1400L);
                    ItemStack[] shown = {options[cycle % options.length], new ItemStack(net.minecraft.world.level.block.Blocks.FURNACE), made};
                    for (int i = 0; i < 3; i++) {
                        float in = p.appear(6 + i * 3);
                        if (in > 0.0F) {
                            float x = cx + (i - 1) * 34.0F;
                            Motion.ring(g, x, cy, 12.0F * k, 0.8F, 0xA05A2D10);
                            popIn(g, in, x, cy);
                            g.renderItem(shown[i], Math.round(x) - 8, Math.round(cy) - 8);
                            g.pose().popPose();
                        }
                    }
                    g.drawString(p.font, "→", Math.round(cx - 17 - 3), Math.round(cy) - 4, BookPage.INK, false);
                    g.drawString(p.font, "→", Math.round(cx + 17 - 3), Math.round(cy) - 4, BookPage.INK, false);
                    // the flame under it, never twice the same
                    float t = Motion.time();
                    for (int i = 0; i < 4; i++) {
                        float up = Mth.frac(t * 1.3F + i * 0.25F);
                        Motion.glow(g, cx + Mth.sin(i * 2.4F + t) * 4.0F, cy + 15.0F - up * 7.0F, 4.5F * (1.0F - up), 6.0F * (1.0F - up), Motion.alpha(0.5F * k, up < 0.5F ? 0xFF9A30 : 0xE05A20));
                    }
                    return true;
                }
            }
            return false;
        }

        /** A recipe of the crafting table. */
        static void grid(BookPage p, CraftingRecipe found, float y) {
            var mc = Minecraft.getInstance();
            // drawn as large as fits: a grid of ink, an arrow, what comes of it
            GuiGraphics g = p.g;
            float s = Math.min(1.0F, (p.bottom() - y) / 56.0F);
            float wide = 96.0F * s;
            float k = Math.min(1.0F, p.next());
            g.pose().pushPose();
            g.pose().translate(p.x + (p.w - wide) / 2.0F, y, 0.0F);
            g.pose().scale(s, s, 1.0F);
            for (int i = 0; i <= 3; i++) {
                Motion.box(g, 0, i * 18, 54.0F * k, i * 18 + 1, 0xA05A2D10);
                Motion.box(g, i * 18, 0, i * 18 + 1, 54.0F * k + 1, 0xA05A2D10);
            }
            int cols = found instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            var ingredients = found.getIngredients();
            int cycle = (int) (BookPage.now() / 1000L);
            for (int i = 0; i < 9; i++) {
                int c = i % 3;
                int index = c < cols ? i / 3 * cols + c : -1;
                if (index >= 0 && index < ingredients.size()) {
                    ItemStack[] options = ingredients.get(index).getItems();
                    float in = p.appear(6 + i);
                    if (options.length > 0 && in > 0.0F) {
                        popIn(g, in, c * 18 + 9.5F, i / 3 * 18 + 9.5F);
                        g.renderItem(options[cycle % options.length], c * 18 + 1, i / 3 * 18 + 1);
                        g.pose().popPose();
                    }
                }
            }
            g.drawString(p.font, "→", 60, 23, BookPage.INK, false);
            ItemStack result = found.getResultItem(mc.level.registryAccess());
            float in = p.appear(16);
            if (in > 0.0F) {
                popIn(g, in, 84, 27);
                g.renderItem(result, 76, 19);
                g.renderItemDecorations(p.font, result, 76, 19);
                g.pose().popPose();
            }
            g.pose().popPose();
        }
    }

    private static String category(@Nullable LivingEntity model) {
        String key = model == null ? "misc" : switch (model.getType().getCategory()) {
            case MONSTER -> "monster";
            case CREATURE -> "creature";
            case AMBIENT -> "ambient";
            case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> "water";
            default -> "misc";
        };
        return sm("category." + key).getString();
    }

    private static String dateText(String date) {
        String[] p = date.split("-");
        return p.length == 3 ? sm("date", p[0], p[1], p[2]).getString() : date;
    }

    private static boolean knowsMorph() {
        MagicPayloads.Sync state = MagicClient.state();
        return state != null && state.levels()[Spell.MORPH.ordinal()] > 0;
    }

    // ---------------------------------------------------------------------
    // The spells
    // ---------------------------------------------------------------------

    /** The first spread: the tree they grow on, in ink, and the one picked, at length; then a page of cards for every four known. */
    private static final class MagicChapter implements Chapter {

        private static Spell shown = Spell.ARCANE_BOLT;

        private static List<Spell> known(MagicPayloads.Sync state) {
            List<Spell> known = new ArrayList<>();
            for (Spell spell : Spell.values()) {
                if (state.levels()[spell.ordinal()] > 0 && !spell.merged()) {
                    known.add(spell);
                }
            }
            return known;
        }

        @Override
        public int pages(BookScreen book, int w, int h) {
            MagicPayloads.Sync state = MagicClient.state();
            if (state == null || !state.unlocked()) {
                return 2;
            }
            int n = 2 + Math.max(1, Mth.positiveCeilDiv(known(state).size(), 4));
            return n + n % 2;
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            MagicPayloads.Sync state = MagicClient.state();
            if (state == null || !state.unlocked()) {
                if (page == 0) {
                    float y = p.title(tab(MAGIC).getString());
                    p.para(bk("no_magic"), p.x, y + 4, p.w, BookPage.INK, 1.0F, p.bottom());
                }
                return;
            }
            if (page == 0) {
                this.tree(p, state);
            } else if (page == 1) {
                this.told(book, p, state);
            } else {
                this.cards(book, p, state, page - 2);
            }
        }

        private static int practice(MagicPayloads.Sync state) {
            return MagicData.practiceLevel(state.practice());
        }

        private static boolean rooted(MagicPayloads.Sync state, Spell spell) {
            return spell.parent() == null || state.levels()[spell.parent().ordinal()] > 0;
        }

        private static float boost(Spell spell) {
            var player = Minecraft.getInstance().player;
            return spell.boosted() && player != null ? Magic.grimoirePower(player) : 1.0F;
        }

        private static boolean knowsGrimoire() {
            var player = Minecraft.getInstance().player;
            return player != null && Magic.knowsGrimoireSpells(player);
        }

        private void tree(BookPage p, MagicPayloads.Sync state) {
            GuiGraphics g = p.g;
            float s = p.small;
            float y = p.title(tab(MAGIC).getString());
            float half = p.w / 2.0F - 4.0F;
            float x2 = p.x + p.w / 2.0F + 4.0F;
            p.line(sm("mana", Motion.count("mana", (int) state.mana()), state.maxMana()), p.x, y, half, BookPage.BLUE, s);
            p.bar("mana", p.x, y + 9, half, state.mana() / Math.max(1, state.maxMana()), 0xFF2F8FD8);
            int level = practice(state);
            p.line(sm("practice", level), x2, y, half, 0xFF8A5A08, s);
            p.bar("practice", x2, y + 9, half, MagicData.practiceProgress(state.practice()) / (float) MagicData.pointsToNext(level), 0xFFE8A020);
            if (p.over(x2, y, x2 + half, y + 14)) {
                BookScreen.hint(sm("practice_power", Math.round((MagicPower.damageFactor(level) - 1.0F) * 100.0F),
                        Math.round(MagicPower.resistance(level) * 100.0F), Math.round((1.0F - 1.0F / Spell.cooldownDivisor(level)) * 100.0F)));
            }
            y += 17;
            p.line(sm("xp", Motion.count("xp", state.xp())), p.x, y + 2, half, 0xFF6A2A98, s);
            boolean can = state.xp() >= MagicData.PRACTICE_COST;
            p.button("buy", sm("buy_practice", MagicData.PRACTICE_COST).getString(), x2, y, half, can, () -> {
                // (with Shift, ten points at once)
                PacketDistributor.sendToServer(new MagicPayloads.Action(MagicPayloads.Action.PRACTICE, Screen.hasShiftDown() ? 10 : 1));
                play(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F);
                Motion.burst(p.mouseX, p.mouseY, 0xE8A020, 10, 80.0F);
            });
            if (p.over(x2, y, x2 + half, y + 13)) {
                BookScreen.hint(sm("buy_practice_hint", MagicData.PRACTICE_COST));
            }
            y += 11;
            p.line(Component.translatable("screen.otherside.bytecoins", com.marco.otherside.city.Bytecoins.clientBalance), p.x, y, half, BookPage.GREEN, s);
            y += 11;
            // the tree: every spell where it grows, as wide as the page
            float minX = 99, maxX = -99, minY = 99, maxY = -99;
            for (Spell spell : Spell.values()) {
                if (!spell.merged()) {
                    minX = Math.min(minX, spell.treeX);
                    maxX = Math.max(maxX, spell.treeX);
                    minY = Math.min(minY, spell.treeY);
                    maxY = Math.max(maxY, spell.treeY);
                }
            }
            minY = Math.min(minY, 0.0F);
            float r = p.w >= 200 ? 8.5F : 6.5F;
            float ux = (p.w - 2.0F * r - 2.0F) / (maxX - minX);
            float uy = Math.min(ux * 2.2F, (p.bottom() - y - 2.0F * r - 6.0F) / (maxY - minY));
            float ox = p.x + r + 1.0F - minX * ux;
            float oy = y + r + 2.0F - minY * uy + Math.max(0.0F, (p.bottom() - y - 2.0F * r - 6.0F - uy * (maxY - minY)) / 2.0F);
            float time = Motion.time();
            for (Spell spell : Spell.values()) {
                if (spell.merged()) {
                    continue;
                }
                Spell parent = spell.parent();
                float x0 = ox + (parent == null ? 0.0F : parent.treeX) * ux;
                float y0 = oy + (parent == null ? 0.0F : parent.treeY) * uy;
                float x1 = ox + spell.treeX * ux;
                float y1 = oy + spell.treeY * uy;
                boolean have = state.levels()[spell.ordinal()] > 0;
                this.branch(g, x0, y0, x1, y1, p.written(p.x, y0), have, time);
            }
            // its root: the Magic Book
            float beat = 1.0F + 0.04F * Mth.sin(time * 2.0F);
            popIn(g, p.next(), ox, oy);
            Motion.disc(g, ox, oy, (r + 3.0F) * beat, 0xFFF6D98C);
            Motion.ring(g, ox, oy, (r + 3.0F) * beat, 1.0F, 0xFF5A2D10);
            icon(g, new ItemStack(OtherSide.MAGIC_BOOK.get()), ox, oy, r * 1.5F);
            g.pose().popPose();
            for (Spell spell : Spell.values()) {
                if (!spell.merged()) {
                    this.node(p, state, spell, ox + spell.treeX * ux, oy + spell.treeY * uy, r, time);
                }
            }
        }

        private static void icon(GuiGraphics g, ItemStack stack, float cx, float cy, float size) {
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0.0F);
            g.pose().scale(size / 16.0F, size / 16.0F, 1.0F);
            g.renderItem(stack, -8, -8);
            g.pose().popPose();
        }

        /** A branch: a bent stroke of ink; broken while the spell on it is not known, sap running along it once it is. */
        private void branch(GuiGraphics g, float x0, float y0, float x1, float y1, float done, boolean have, float time) {
            int n = 14;
            float bend = (x1 - x0) * 0.10F;
            float px = x0;
            float py = y0;
            for (int i = 1; i <= n * done; i++) {
                float t = i / (float) n;
                float x = Mth.lerp(t, x0, x1);
                float y = Mth.lerp(t, y0, y1) - Mth.sin(t * Mth.PI) * bend;
                if (have || i % 2 == 0) {
                    Motion.line(g, px, py, x, y, have ? 1.8F - 0.8F * t : 0.8F, have ? 0xFF6A3A14 : 0x906A3A14, have ? 0xFF6A3A14 : 0x906A3A14);
                }
                px = x;
                py = y;
            }
            if (have) {
                float t = Mth.frac(time * 0.4F + x1 * 0.013F);
                Motion.disc(g, Mth.lerp(t, x0, x1), Mth.lerp(t, y0, y1) - Mth.sin(t * Mth.PI) * bend, 1.3F, 0xFFE8A020);
            }
        }

        private void node(BookPage p, MagicPayloads.Sync state, Spell spell, float cx, float cy, float r, float time) {
            GuiGraphics g = p.g;
            int level = state.levels()[spell.ordinal()];
            boolean open = practice(state) >= spell.practice && rooted(state, spell);
            boolean over = p.over(cx - r, cy - r, cx + r, cy + r);
            float lift = Motion.spring("node." + spell, 0.0F, over ? 1.0F : 0.0F, 290.0F, 13.0F);
            float in = p.next();
            if (in <= 0.0F) {
                return;
            }
            popIn(g, in, cx, cy);
            g.pose().translate(cx, cy - 1.5F * lift, 0.0F);
            g.pose().scale(1.0F + 0.25F * lift, 1.0F + 0.25F * lift, 1.0F);
            if (shown == spell) {
                Motion.ring(g, 0, 0, r + 2.5F + 0.6F * Mth.sin(time * 4.0F), 1.2F, 0xFFC03A18);
            }
            Motion.disc(g, 0, 0, r, level > 0 ? Motion.mix(0xFFF8E0A0, 0xFF000000 | spell.color, 0.45F) : open ? 0xFFF3D48A : 0xFFD9B87A);
            Motion.ring(g, 0, 0, r, level > 0 ? 1.3F : 0.8F, level > 0 ? 0xFF5A2D10 : 0xA05A2D10);
            icon(g, new ItemStack(spell.icon), 0, 0, r * 1.45F);
            if (level == 0) {
                Motion.disc(g, 0, 0, r - 0.5F, open ? 0x60F3D48A : 0xA8E0C080); // (faint: not learned yet)
            }
            for (int i = 0; i < level; i++) {
                Motion.disc(g, (i - (level - 1) / 2.0F) * 4.0F, r + 1.0F, 1.5F, 0xFFC03A18);
            }
            if (state.selected() == spell.ordinal()) {
                float a = time * 2.0F;
                for (int i = 0; i < 3; i++) {
                    Motion.disc(g, Mth.cos(a + i * 2.094F) * (r + 3.0F), Mth.sin(a + i * 2.094F) * (r + 3.0F), 1.1F, 0xFFE8A020);
                }
            }
            g.pose().popPose();
            if (over) {
                BookScreen.hint(Component.translatable(spell.nameKey()));
            }
            p.hit(cx - r, cy - r, cx + r, cy + r, () -> {
                shown = spell;
                Motion.kick("node." + spell, 8.0F);
                Motion.set("book.told", 0.0F);
                Motion.burst(p.mouseX, p.mouseY, spell.color, 10, 80.0F);
                play(SoundEvents.BOOK_PAGE_TURN, 1.3F);
            });
        }

        private SpellCard.Face face(MagicPayloads.Sync state, Spell spell, boolean lit) {
            int level = state.levels()[spell.ordinal()];
            int cooldown = MagicClient.cooldownOf(spell);
            int left = MagicClient.cooldownLeft(spell);
            boolean usable = level > 0 ? MagicClient.castable(Minecraft.getInstance(), spell) : practice(state) >= spell.practice && rooted(state, spell);
            return new SpellCard.Face(spell, level, state.selected() == spell.ordinal(), lit, usable, left > 0 ? left / (float) Math.max(1, cooldown) : 0.0F,
                    cooldown, spell.power(Math.max(1, level)) * boost(spell), true, Motion.time());
        }

        /** A spell's card tucked into the page: it leans toward the mouse and answers on springs. */
        private void card(BookPage p, MagicPayloads.Sync state, Spell spell, float cx, float cy, float scale, float in, int seed) {
            GuiGraphics g = p.g;
            float w = SpellCard.W * scale;
            float h = SpellCard.H * scale;
            boolean over = p.over(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
            String key = "card." + spell;
            float lit = Motion.spring(key + ".lit", 0.0F, over ? 1.0F : 0.0F, 210.0F, 15.0F);
            float sx = Motion.spring(key + ".x", 0.0F, over ? (p.mouseX - cx) / (w / 2.0F) : 0.0F, 190.0F, 17.0F);
            float sy = Motion.spring(key + ".y", 0.0F, over ? (p.mouseY - cy) / (h / 2.0F) : 0.0F, 190.0F, 17.0F);
            float time = Motion.time();
            float on = Mth.clamp(lit, 0.0F, 1.0F);
            Motion.glow(g, cx + 2.0F, cy + 4.0F + 5.0F * on, w * 0.62F, h * 0.58F, Motion.alpha(0.35F * Math.min(1.0F, in), 0x301000));
            g.pose().pushPose();
            g.pose().translate(cx, cy - 5.0F * lit + (1.0F - Math.min(1.0F, in)) * 40.0F, 120.0F);
            g.pose().mulPose(Axis.ZP.rotationDegrees((seed % 2 == 0 ? -2.0F : 2.0F) * (1.0F - on) + Mth.sin(time * 0.9F + seed) * 0.8F));
            g.pose().mulPose(Axis.YP.rotationDegrees(sx * 18.0F));
            g.pose().mulPose(Axis.XP.rotationDegrees(-sy * 14.0F));
            float grow = scale * (0.7F + 0.3F * in) * (1.0F + 0.06F * lit);
            g.pose().scale(grow, grow, 1.0F);
            g.pose().translate(-SpellCard.W / 2.0F, -SpellCard.H / 2.0F, 0.0F);
            SpellCard.draw(new SpellCard.Gui(g), this.face(state, spell, over));
            g.pose().translate(0.0F, 0.0F, 7.0F);
            float shine = on > 0.02F ? 0.5F + sx * 0.33F : Mth.frac(time * 0.16F + seed * 0.37F) * 5.0F;
            Motion.sheen(g, 2.0F, 2.0F, SpellCard.W - 4.0F, SpellCard.H - 4.0F, shine, 0.22F, 0xFFFFFF);
            g.pose().popPose();
        }

        private void told(BookScreen book, BookPage p, MagicPayloads.Sync state) {
            Spell spell = shown;
            int level = state.levels()[spell.ordinal()];
            float s = p.small;
            float in = Motion.spring("book.told", 0.0F, 1.0F, 120.0F, 15.0F);
            float buttons = 30.0F;
            float scale = Mth.clamp(Math.min(p.w * 0.5F / SpellCard.W, (p.h - buttons - 60.0F) / SpellCard.H), 0.7F, 1.7F);
            float cw = SpellCard.W * scale;
            float ch = SpellCard.H * scale;
            this.card(p, state, spell, p.x + cw / 2.0F + 3.0F, p.y + ch / 2.0F + 3.0F, scale, Math.min(in, p.appear(2)), 1);
            float tx = p.x + cw + 10.0F;
            float tw = p.x + p.w - tx;
            float y = p.para(Component.translatable(spell.nameKey()), tx, p.y + 2, tw, 0xFF5A2D10, 1.0F, p.y + ch);
            p.line(Component.translatable(spell.group.nameKey()), tx, y, tw, BookPage.SOFT, 0.75F);
            y += 9;
            p.line(sm("level", level, Spell.MAX_LEVEL), tx, y, tw, BookPage.INK, 0.75F);
            y += 9;
            y = p.para(sm("cost", spell.manaCost, number(MagicClient.cooldownOf(spell) / 20.0F)), tx, y, tw, BookPage.BLUE, 0.75F, p.y + ch);
            if (spell.grimoire) {
                p.para(sm("needs_grimoire"), tx, y, tw, knowsGrimoire() ? BookPage.GREEN : 0xFF7A2A90, 0.75F, p.y + ch);
            } else if (boost(spell) > 1.0F) {
                p.para(sm("grimoire_bonus", Math.round((boost(spell) - 1.0F) * 100.0F), Magic.GRIMOIRE_TRAINING), tx, y, tw, 0xFF8A5A08, 0.75F, p.y + ch);
            }
            y = p.y + ch + 8.0F;
            // what learning needs, right above the buttons
            List<Component> needs = new ArrayList<>();
            List<Boolean> met = new ArrayList<>();
            int cost = level < Spell.MAX_LEVEL ? spell.costFrom(level) : 0;
            if (level < Spell.MAX_LEVEL) {
                needs.add(sm("needs_practice", spell.practiceFor(level + 1)));
                met.add(practice(state) >= spell.practiceFor(level + 1));
                if (spell.parent() != null && level == 0) {
                    needs.add(sm("needs_parent", Component.translatable(spell.parent().nameKey())));
                    met.add(rooted(state, spell));
                }
                needs.add(sm("needs_xp", cost));
                met.add(state.xp() >= cost);
            }
            float by = p.bottom() - buttons + 4.0F;
            float ny = by - needs.size() * 9.0F - 2.0F;
            y = p.para(Component.translatable(spell.descKey()), p.x, y, p.w, BookPage.INK, s, ny - 20.0F);
            if (level > 0) {
                y = p.para(sm("now").copy().append(Component.translatable(spell.effectKey(), number(spell.power(level) * boost(spell)))), p.x, y, p.w, BookPage.GREEN, s, ny);
            }
            if (level < Spell.MAX_LEVEL) {
                p.para(sm("next", level + 1).copy().append(Component.translatable(spell.effectKey(), number(spell.power(level + 1) * boost(spell)))), p.x, y, p.w, BookPage.BLUE, s, ny);
            }
            for (int i = 0; i < needs.size(); i++) {
                p.line(needs.get(i), p.x, ny + i * 9.0F, p.w, met.get(i) ? BookPage.GREEN : BookPage.RED, s);
            }
            boolean can = level < Spell.MAX_LEVEL && !met.contains(false);
            String train = (level >= Spell.MAX_LEVEL ? sm("max") : sm(level == 0 ? "learn" : "train", level + 1, cost)).getString();
            p.button("train", train, p.x, by, p.w, can, () -> {
                MagicClient.send(MagicPayloads.Action.TRAIN, spell);
                Motion.kick("node." + spell, 12.0F);
                Motion.burst(p.mouseX, p.mouseY, spell.color, 24, 130.0F);
                play(SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F);
            });
            boolean chosen = state.selected() == spell.ordinal();
            p.button("choose", sm(chosen ? "chosen" : "choose").getString(), p.x, by + 14.5F, p.w, level > 0 && !chosen, () -> {
                MagicClient.send(MagicPayloads.Action.SELECT, spell);
                play(SoundEvents.AMETHYST_BLOCK_HIT, 1.5F);
            });
        }

        private void cards(BookScreen book, BookPage p, MagicPayloads.Sync state, int page) {
            List<Spell> known = known(state);
            float y = p.y;
            if (page == 0) {
                y = p.title(bk("my_spells").getString());
                if (known.isEmpty()) {
                    p.para(bk("no_spells"), p.x, y, p.w, BookPage.SOFT, p.small, p.bottom());
                    return;
                }
            }
            y = Math.max(y, p.y + 22);
            float ch = (p.bottom() - y) / 2.0F;
            float scale = Math.min((ch - 8.0F) / SpellCard.H, (p.w / 2.0F - 8.0F) / SpellCard.W);
            for (int i = 0; i < 4 && page * 4 + i < known.size(); i++) {
                Spell spell = known.get(page * 4 + i);
                float cx = p.x + p.w * (0.25F + 0.5F * (i % 2));
                float cy = y + ch * (i / 2 + 0.5F);
                this.card(p, state, spell, cx, cy, scale, p.next(), i + page);
                float w = SpellCard.W * scale / 2.0F;
                float h = SpellCard.H * scale / 2.0F;
                if (state.selected() == spell.ordinal()) {
                    p.centered(sm("in_use").getString(), cx, cy + h + 1.0F, p.w / 2.0F, BookPage.RED, 0.75F);
                }
                p.hit(cx - w, cy - h, cx + w, cy + h, () -> {
                    MagicClient.send(MagicPayloads.Action.SELECT, spell);
                    Motion.kick("card." + spell + ".lit", 9.0F);
                    Motion.burst(p.mouseX, p.mouseY, spell.color, 14, 100.0F);
                    play(SoundEvents.AMETHYST_BLOCK_HIT, 1.5F);
                });
            }
        }
    }

    // ---------------------------------------------------------------------
    // The implants
    // ---------------------------------------------------------------------

    private static final class BodyChapter implements Chapter {

        @Override
        public int pages(BookScreen book, int w, int h) {
            return 2;
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            Cyber.Sync state = CyberClient.state();
            boolean cyber = RaceClient.race() == Race.CYBER;
            float y = p.y + 2;
            Implant[] all = Implant.values();
            int first = 3; // on the left page, under what is told of the body
            if (page == 0) {
                y = p.title(tab(BODY).getString());
                y = p.para(bk(cyber ? "cyber" : "human"), p.x, y, p.w, cyber ? BookPage.GREEN : BookPage.INK, p.small, p.bottom());
                int n = state == null ? 0 : Integer.bitCount(state.implants());
                p.line(Component.translatable("cyber.otherside.count", n, all.length), p.x, y, p.w, BookPage.RED, p.small);
                y += 9;
                p.line(Component.translatable("cyber.otherside.keys", RaceClient.POWER_KEY.getTranslatedKeyMessage()), p.x, y, p.w, BookPage.SOFT, p.small);
                y += 12;
            }
            int from = page == 0 ? 0 : first;
            int to = page == 0 ? first : all.length;
            float step = (p.bottom() - y) / (to - from);
            for (int i = from; i < to; i++) {
                this.implant(p, all[i], state, y + (i - from) * step, step);
            }
        }

        private void implant(BookPage p, Implant implant, @Nullable Cyber.Sync state, float y, float step) {
            GuiGraphics g = p.g;
            boolean has = state != null && state.has(implant);
            float k = p.next();
            boolean over = p.over(p.x, y, p.x + p.w, y + step - 2);
            float lift = Motion.spring("implant." + implant, 0.0F, over ? 1.0F : 0.0F, 290.0F, 14.0F);
            float cx = p.x + 11.0F;
            float cy = y + 12.0F;
            if (k > 0.0F) {
                popIn(g, k, cx, cy);
                Motion.disc(g, cx, cy, 10.5F, has ? 0x5030A060 : 0x20B86A22);
                Motion.ring(g, cx, cy, 10.5F, 0.9F, has ? 0xFF2C6A22 : 0x805A2D10);
                if (has) {
                    float beat = Mth.frac(Motion.time() * 0.7F);
                    Motion.ring(g, cx, cy, 10.5F + 5.0F * beat, 0.8F, Motion.alpha(0.6F * (1.0F - beat), 0x2C8A42));
                }
                g.pose().translate(cx, cy - 1.5F * lift, 0.0F);
                g.pose().scale(1.0F + 0.25F * lift, 1.0F + 0.25F * lift, 1.0F);
                g.renderItem(new ItemStack(Cyber.item(implant)), -8, -8);
                g.pose().popPose();
            }
            float tx = p.x + 26.0F;
            float tw = p.w - 26.0F;
            p.line(Component.translatable("item.otherside." + implant.key()), tx, y, tw, has ? BookPage.GREEN : BookPage.INK, p.small);
            String status = Component.translatable("cyber.otherside." + (has ? "installed_here" : "not_installed")).getString();
            if (has && implant == Implant.NEURAL_ACCELERATOR) {
                status = (state.active() > 0 ? Component.translatable("cyber.otherside.accel_running")
                        : state.cooldown() > 0 ? Component.translatable("cyber.otherside.accel_wait", (state.cooldown() + 19) / 20)
                        : Component.translatable("cyber.otherside.accel_ready", RaceClient.POWER_KEY.getTranslatedKeyMessage())).getString();
            }
            if (over) { // (the whole of it, where the page has no room)
                BookScreen.hint(Component.translatable("cyber.otherside.implant." + implant.key() + ".desc"));
            }
            p.line(status, tx, y + 8, tw, has ? BookPage.BLUE : BookPage.SOFT, 0.625F);
            p.para(Component.translatable("cyber.otherside.implant." + implant.key() + ".desc"), tx, y + 15, tw, BookPage.INK, 0.625F, y + step - 1);
        }
    }

    // ---------------------------------------------------------------------
    // The soul
    // ---------------------------------------------------------------------

    private static final class SoulChapter implements Chapter {

        private static final Memory[] SEALED = {Memory.RACE, Memory.SPELLS, Memory.MAGIC};

        @Override
        public int pages(BookScreen book, int w, int h) {
            return 2;
        }

        private static Component of(String key, Object... with) {
            return Component.translatable("reincarnation.otherside." + key, with);
        }

        private static void seal(BookPage p, String key, String label, float x, float y, float w, boolean can, int action, int value) {
            p.button(key, label, x, y, w, can, () -> {
                ReincarnationClient.send(action, value);
                boolean great = action == Reincarnation.Action.AWAKEN;
                Motion.burst(p.mouseX, p.mouseY, great ? 0xFFD98A : 0x8A60E0, great ? 70 : 32, 140.0F);
                play(great ? SoundEvents.TOTEM_USE : SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
            });
        }

        @Override
        public void draw(BookScreen book, BookPage p, int page) {
            Reincarnation.Sync state = ReincarnationClient.state();
            if (state == null) {
                return;
            }
            boolean waiting = state.archive() != 0 && !state.sealedHere();
            if (page == 0) {
                this.memories(p, state, waiting);
            } else {
                this.items(p, state, waiting);
            }
        }

        private void memories(BookPage p, Reincarnation.Sync state, boolean waiting) {
            float s = p.small;
            float y = p.title(of("title").getString());
            p.line(of("points", Motion.count("soul.points", state.points())), p.x, y, p.w, BookPage.RED, 1.0F);
            y += 11;
            p.bar("soul", p.x, y, p.w, state.kills() / (float) Reincarnation.KILLS_PER_POINT, 0xFF8A60E0);
            if (p.over(p.x, y - 1, p.x + p.w, y + 7)) {
                BookScreen.hint(of("next_point", state.kills(), Reincarnation.KILLS_PER_POINT));
            }
            y += 8;
            y = state.fair() ? p.para(of("earn", Reincarnation.BOSS_POINTS, Reincarnation.KILLS_PER_POINT), p.x, y, p.w, BookPage.SOFT, 0.75F, p.bottom())
                    : p.para(of("unfair"), p.x, y, p.w, BookPage.RED, 0.75F, p.bottom());
            if (state.canAwaken()) {
                p.write(of("awaken_title"), p.x, y, 0xFF6A2A98, 1.0F);
                y = p.para(of("awaken_text"), p.x, y + 11, p.w, BookPage.INK, 0.75F, p.bottom());
                StringBuilder held = new StringBuilder();
                for (Memory memory : SEALED) {
                    if (state.holds(memory)) {
                        held.append(held.isEmpty() ? "" : ", ").append(of("memory." + memory.key()).getString());
                    }
                }
                if (!held.isEmpty()) {
                    p.line(held.toString(), p.x, y, p.w, BookPage.GREEN, s);
                    y += 9;
                }
                float glow = 0.4F + 0.2F * Mth.sin(Motion.time() * 3.0F);
                Motion.glow(p.g, p.x + p.w / 2.0F, y + 7, p.w * 0.55F, 14.0F, Motion.alpha(glow, 0xE8A020));
                seal(p, "awaken", of("awaken").getString(), p.x, y, p.w, true, Reincarnation.Action.AWAKEN, 0);
                return;
            }
            if (state.awakened()) {
                p.line(of("awakened_here"), p.x, y, p.w, 0xFF6A2A98, 0.75F);
                y += 9;
            }
            p.line(of("seal_title"), p.x, y, p.w, 0xFF5A2D10, s);
            y += 11;
            float step = Math.min(38.0F, (p.bottom() - y) / SEALED.length);
            float bw = Math.min(78.0F, p.w * 0.46F);
            for (Memory memory : SEALED) {
                boolean held = state.holds(memory) && state.sealedHere();
                float k = Math.min(1.0F, p.next());
                Motion.box(p.g, p.x, y + step - 3, p.x + p.w * k, y + step - 2, 0x405A2D10);
                p.line(of("memory." + memory.key()), p.x, y, p.w - bw - 4, held ? BookPage.GREEN : BookPage.INK, s);
                p.para(of("memory." + memory.key() + ".desc"), p.x, y + 9, p.w - bw - 4, BookPage.SOFT, 0.625F, y + step - 3);
                seal(p, "seal." + memory, of(held ? "seal_again" : "seal", memory.cost).getString(), p.x + p.w - bw, y + 2, bw,
                        !waiting && state.points() >= memory.cost, Reincarnation.Action.SEAL, memory.ordinal());
                y += step;
            }
        }

        private void items(BookPage p, Reincarnation.Sync state, boolean waiting) {
            float s = p.small;
            float y = p.title(of("memory.item").getString());
            p.line(of("items_title", state.items().size(), Reincarnation.MAX_ITEMS), p.x, y, p.w, BookPage.INK, s);
            y += 11;
            float step = Math.min(24.0F, p.w / (float) Reincarnation.MAX_ITEMS);
            for (int i = 0; i < Reincarnation.MAX_ITEMS; i++) {
                float cx = p.x + step * (i + 0.5F);
                Motion.ring(p.g, cx, y + 10, step * 0.44F * Math.min(1.0F, p.next()), 0.8F, 0x905A2D10);
                if (i < state.items().size()) {
                    ItemStack stack = state.items().get(i);
                    MagicChapter.icon(p.g, stack, cx, y + 10 + Mth.sin(Motion.time() * 2.0F + i), 15.0F);
                    if (p.over(cx - step / 2, y, cx + step / 2, y + 20)) {
                        BookScreen.hint(stack.getHoverName());
                    }
                }
            }
            y += 25;
            var player = Minecraft.getInstance().player;
            boolean any = false;
            if (player != null) {
                var inventory = player.getInventory();
                float bw = Math.min(70.0F, p.w * 0.42F);
                for (int slot = 0; slot < inventory.getContainerSize() && y + 16 <= p.bottom(); slot++) {
                    ItemStack stack = inventory.getItem(slot);
                    if (stack.isEmpty() || !stack.is(Reincarnation.ITEMS)) {
                        continue;
                    }
                    any = true;
                    MagicChapter.icon(p.g, stack, p.x + 8, y + 7, 15.0F);
                    p.line(stack.getHoverName(), p.x + 19, y + 3, p.w - bw - 23, BookPage.INK, s);
                    seal(p, "item." + slot, of("seal", Memory.ITEM.cost).getString(), p.x + p.w - bw, y, bw,
                            !waiting && state.points() >= Memory.ITEM.cost && state.items().size() < Reincarnation.MAX_ITEMS, Reincarnation.Action.SEAL_ITEM, slot);
                    y += 18;
                }
            }
            if (!any) {
                p.para(of("no_items"), p.x, y, p.w, BookPage.SOFT, s, p.bottom());
            }
        }
    }
}
