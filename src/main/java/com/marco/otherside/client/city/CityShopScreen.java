package com.marco.otherside.client.city;

import com.marco.otherside.OtherSide;
import com.marco.otherside.city.Bytecoins;
import com.marco.otherside.entity.PlazaMerchantEntity;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A shop of the retro-future city: its wares and their price in Bytecoins, or the scrapper's trade. Since 1.85.0 a
 * terminal of its own, in each shop's colours: it opens like a screen switching on, its cards slide in one after another,
 * the keeper's words are typed out, the chosen ware turns in a holo-window, the balance counts up and down, coins fly at
 * a deal and the window shakes when there is not enough.
 */
public class CityShopScreen extends Screen {

    private static final int W = 330;
    private static final int H = 190;
    private static final int LIST_X = 128;
    private static final int ROW = 28;

    /** A coin (or a spark) flying from where the deal was made to the balance, or away from it. */
    private record Coin(float x, float y, float tx, float ty, float born, float lift) {
    }

    private final PlazaMerchantEntity.Shop shop;
    private final int accent;
    private final List<Coin> coins = new ArrayList<>();
    private final Random random = new Random();
    private float age;
    private float shownBalance;
    private int lastBalance;
    private float changedAt = -100.0F;
    private boolean gained;
    private float refusedAt = -100.0F;
    private int selected;
    private float cursorY = -1.0F;
    private final float[] hover = new float[4];
    private final float[] pressedAt = {-100.0F, -100.0F, -100.0F, -100.0F};
    private float lastFrame;

    public CityShopScreen(int shop, int balance) {
        super(PlazaMerchantEntity.Shop.of(shop).title());
        this.shop = PlazaMerchantEntity.Shop.of(shop);
        Bytecoins.clientBalance = balance;
        this.lastBalance = balance;
        this.shownBalance = balance;
        this.accent = switch (this.shop) {
            case SCRAPPER -> 0xFFA030;
            case ARMORY -> 0x30E0FF;
            default -> 0xFF48C8;
        };
    }

    private int rows() {
        return this.shop == PlazaMerchantEntity.Shop.SCRAPPER ? 3 : Bytecoins.wares(this.shop).size();
    }

    private int left() {
        return (this.width - W) / 2;
    }

    private int top() {
        return (this.height - H) / 2;
    }

    private int rowTop(int i) {
        return this.top() + 44 + (4 - this.rows()) * ROW / 2 + i * ROW;
    }

    private static final int[] SCRAP_AMOUNTS = {1, 16, 0};

    private int have() {
        return this.minecraft.player == null ? 0 : this.minecraft.player.getInventory().countItem(OtherSide.SCRAP.get());
    }

    private boolean affordable(int i) {
        if (this.shop == PlazaMerchantEntity.Shop.SCRAPPER) {
            return this.have() >= Math.max(1, SCRAP_AMOUNTS[i]);
        }
        return Bytecoins.clientBalance >= Bytecoins.wares(this.shop).get(i).price();
    }

    private int rowAt(double mouseX, double mouseY) {
        int x = this.left() + LIST_X;
        for (int i = 0; i < this.rows(); i++) {
            if (mouseX >= x && mouseX < x + W - LIST_X - 8 && mouseY >= this.rowTop(i) && mouseY < this.rowTop(i) + ROW - 3) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i = this.rowAt(mouseX, mouseY);
        if (i < 0 || button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        this.press(i, (float) mouseX, (float) mouseY);
        return true;
    }

    /** Asks the server for deal {@code i} (also used by the demo). */
    public void press(int i, float x, float y) {
        this.selected = i;
        this.pressedAt[i] = this.age;
        boolean ok = this.affordable(i);
        PacketDistributor.sendToServer(new Bytecoins.Deal(this.shop.ordinal(),
                this.shop == PlazaMerchantEntity.Shop.SCRAPPER ? SCRAP_AMOUNTS[i] : i));
        if (!ok) {
            this.refusedAt = this.age;
        }
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), ok ? 1.5F : 0.7F));
        if (ok) {
            boolean earning = this.shop == PlazaMerchantEntity.Shop.SCRAPPER;
            float bx = this.left() + W - 40;
            float by = this.top() + 14;
            for (int c = 0; c < 14; c++) {
                float jx = (this.random.nextFloat() - 0.5F) * 30.0F;
                float jy = (this.random.nextFloat() - 0.5F) * 14.0F;
                this.coins.add(new Coin(earning ? x + jx : bx, earning ? y + jy : by, earning ? bx : x + jx * 2, earning ? by : y + jy * 2,
                        this.age + c * 0.6F, 20.0F + this.random.nextFloat() * 30.0F));
            }
        }
    }

    @Override
    public void tick() {
        this.age++;
        if (Bytecoins.clientBalance != this.lastBalance) {
            this.gained = Bytecoins.clientBalance > this.lastBalance;
            this.lastBalance = Bytecoins.clientBalance;
            this.changedAt = this.age;
        }
        this.coins.removeIf(c -> this.age - c.born() > 14.0F);
    }

    private static float outBack(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + t * t * (2.7F * t + 1.7F);
    }

    private static float outCubic(float t) {
        t = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - t * t * t;
    }

    private int color(int alpha) {
        return alpha << 24 | this.accent;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float now = this.age + partialTick;
        g.fillGradient(0, 0, this.width, this.height, (int) (150 * outCubic(now / 6.0F)) << 24 | 0x05020C,
                (int) (200 * outCubic(now / 6.0F)) << 24 | 0x100420);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick); // (the dimmed background)
        float now = this.age + partialTick;
        float frame = Math.min(1.0F, Math.max(0.0F, now - this.lastFrame));
        this.lastFrame = now;
        int x = this.left();
        int y = this.top();
        // switching on: a line widens, then the line opens into the window
        float wide = outCubic(now / 5.0F);
        float tall = outBack((now - 3.0F) / 8.0F);
        float shake = Math.max(0.0F, 1.0F - (now - this.refusedAt) / 8.0F);
        g.pose().pushPose();
        g.pose().translate(Mth.sin(now * 3.4F) * 5.0F * shake, 0.0F, 0.0F);
        g.pose().translate(x + W / 2.0F, y + H / 2.0F, 0.0F);
        g.pose().scale(Math.max(0.01F, wide), Math.max(0.012F, tall), 1.0F);
        g.pose().translate(-x - W / 2.0F, -y - H / 2.0F, 0.0F);

        g.fill(x, y, x + W, y + H, 0xF00C0818);
        // a drifting grid and a sweeping scan line
        for (int gx = (int) (now * 0.4F) % 16; gx < W; gx += 16) {
            g.fill(x + gx, y + 26, x + gx + 1, y + H, this.color(14));
        }
        for (int gy = 26 + (int) (now * 0.6F) % 16; gy < H; gy += 16) {
            g.fill(x, y + gy, x + W, y + gy + 1, this.color(14));
        }
        int scan = y + 26 + (int) (now * 2.0F) % (H - 30);
        g.fillGradient(x, scan - 8, x + W, scan, this.color(0), this.color(28));
        g.fill(x, y, x + W, y + 25, this.color(46));
        g.fill(x, y + 25, x + W, y + 26, this.color(255));
        this.border(g, x, y, now, shake);

        // the title, with a flicker of misregistered colour now and then
        if ((int) now % 47 < 2) {
            g.drawString(this.font, this.title, x + 11, y + 9, 0x9000FFFF, false);
            g.drawString(this.font, this.title, x + 7, y + 9, 0x90FF0060, false);
        }
        g.drawString(this.font, this.title, x + 9, y + 9, 0xFFFFFFFF, false);
        this.balance(g, x, y, now, frame);

        if (this.shop == PlazaMerchantEntity.Shop.SCRAPPER) {
            g.drawString(this.font, Component.translatable("screen.otherside.city.scrap", this.have(), Bytecoins.PER_SCRAP), x + LIST_X, y + 30,
                    0xFFC8B8E0, false);
        }
        int over = this.rowAt(mouseX, mouseY);
        if (over >= 0) {
            this.selected = over;
        }
        this.rowsOf(g, x, over, now, frame);
        this.holo(g, x, y, now);
        this.words(g, x, y, now);
        g.pose().popPose();
        this.flying(g, now);
    }

    /** The edge, with two lights running round it. */
    private void border(GuiGraphics g, int x, int y, float now, float shake) {
        g.renderOutline(x, y, W, H, shake > 0.0F ? 0xFFFF3040 : this.color(150));
        int round = 2 * (W + H);
        for (int light = 0; light < 2; light++) {
            for (int i = 0; i < 40; i += 2) {
                int d = Math.floorMod((int) (now * 6.0F) + light * round / 2 - i, round);
                int px = d < W ? d : d < W + H ? W - 1 : d < 2 * W + H ? 2 * W + H - d - 1 : 0;
                int py = d < W ? 0 : d < W + H ? d - W : d < 2 * W + H ? H - 1 : round - d - 1;
                g.fill(x + px - 1, y + py - 1, x + px + 1, y + py + 1, (255 - i * 6) << 24 | 0xFFFFFF);
            }
        }
    }

    private void balance(GuiGraphics g, int x, int y, float now, float frame) {
        this.shownBalance += (Bytecoins.clientBalance - this.shownBalance) * Math.min(1.0F, 0.25F * frame);
        if (Math.abs(this.shownBalance - Bytecoins.clientBalance) < 1.0F) {
            this.shownBalance = Bytecoins.clientBalance;
        }
        Component text = Component.translatable("screen.otherside.bytecoins", Math.round(this.shownBalance));
        float pop = Math.max(0.0F, 1.0F - (now - this.changedAt) / 10.0F);
        int w = this.font.width(text);
        g.pose().pushPose();
        g.pose().translate(x + W - 9 - w / 2.0F, y + 13, 0.0F);
        g.pose().scale(1.0F + 0.35F * pop, 1.0F + 0.35F * pop, 1.0F);
        int tint = pop > 0.0F ? this.gained ? 0xFF60FF90 : 0xFFFF6070 : 0xFFFFE070;
        g.drawString(this.font, text, -w / 2, -4, tint, false);
        g.pose().popPose();
    }

    private void rowsOf(GuiGraphics g, int x, int over, float now, float frame) {
        int rx = x + LIST_X;
        int rw = W - LIST_X - 8;
        // the cursor glides from card to card
        float to = this.rowTop(Math.min(this.selected, this.rows() - 1));
        this.cursorY = this.cursorY < 0.0F ? to : this.cursorY + (to - this.cursorY) * Math.min(1.0F, 0.45F * frame);
        g.fill(rx - 5, (int) this.cursorY + 3, rx - 2, (int) this.cursorY + ROW - 6, this.color(255));
        for (int i = 0; i < this.rows(); i++) {
            float in = outBack((now - 7.0F - i * 2.0F) / 9.0F);
            if (now < 7.0F + i * 2.0F) {
                continue;
            }
            this.hover[i] += ((over == i ? 1.0F : 0.0F) - this.hover[i]) * Math.min(1.0F, 0.4F * frame);
            int ry = this.rowTop(i);
            int slide = (int) ((1.0F - in) * 120.0F - this.hover[i] * 4.0F);
            float press = Math.max(0.0F, 1.0F - (now - this.pressedAt[i]) / 7.0F);
            boolean can = this.affordable(i);
            int cx = rx + slide;
            g.fill(cx, ry, cx + rw, ry + ROW - 3, 0xC0181028);
            g.fill(cx, ry, cx + (int) (rw * this.hover[i]), ry + ROW - 3, this.color(48));
            g.renderOutline(cx, ry, rw, ROW - 3, this.color(60 + (int) (180 * this.hover[i])));
            if (press > 0.0F) {
                g.fill(cx, ry, cx + rw, ry + ROW - 3, (int) (150 * press) << 24 | (can ? 0xFFFFFF : 0xFF2030));
            }
            if (this.hover[i] > 0.05F) {
                int shine = (int) ((now * 7.0F) % (rw + 60)) - 30;
                int from = Mth.clamp(shine, 0, rw - 1);
                g.fill(cx + from, ry + 1, cx + Mth.clamp(shine + 14, from, rw - 1), ry + ROW - 4, (int) (30 * this.hover[i]) << 24 | 0xFFFFFF);
            }
            ItemStack icon;
            Component name;
            Component price;
            if (this.shop == PlazaMerchantEntity.Shop.SCRAPPER) {
                int amount = SCRAP_AMOUNTS[i];
                int count = amount == 0 ? this.have() : amount;
                icon = new ItemStack(OtherSide.SCRAP.get(), Math.max(1, Math.min(64, count)));
                name = amount == 0 ? Component.translatable("screen.otherside.city.sell_all")
                        : Component.translatable("screen.otherside.city.sell", amount, amount * Bytecoins.PER_SCRAP);
                price = Component.literal("+" + count * Bytecoins.PER_SCRAP + " BC");
            } else {
                Bytecoins.Ware ware = Bytecoins.wares(this.shop).get(i);
                icon = ware.stack().get();
                name = icon.getHoverName();
                price = Component.literal(ware.price() + " BC");
            }
            g.renderItem(icon, cx + 5, ry + 4);
            g.renderItemDecorations(this.font, icon, cx + 5, ry + 4);
            int room = rw - 34 - this.font.width(price) - 10;
            float fit = Math.min(1.0F, room / (float) Math.max(1, this.font.width(name)));
            g.pose().pushPose();
            g.pose().translate(cx + 27, ry + 13 - 4 * fit, 0.0F);
            g.pose().scale(fit, fit, 1.0F);
            g.drawString(this.font, name, 0, 0, can ? 0xFFF0E8FF : 0xFF807090, false);
            g.pose().popPose();
            g.drawString(this.font, price, cx + rw - 6 - this.font.width(price), ry + 9, can ? 0xFFFFE070 : 0xFFFF6070, false);
        }
    }

    /** The holo-window: what is chosen, floating and turning over a lit ring. */
    private void holo(GuiGraphics g, int x, int y, float now) {
        int hx = x + 8;
        int hy = y + 32;
        g.fill(hx, hy, hx + 108, hy + 108, 0x90050310);
        g.renderOutline(hx, hy, 108, 108, this.color(110));
        int mx = hx + 54;
        for (int ring = 0; ring < 3; ring++) {
            float t = (now * 0.03F + ring / 3.0F) % 1.0F;
            int r = 14 + (int) (t * 30);
            int ry = hy + 88 - (int) (t * 8);
            g.fill(mx - r, ry, mx + r, ry + 1, this.color((int) (150 * (1.0F - t))));
        }
        g.fillGradient(mx - 30, hy + 20, mx + 30, hy + 88, this.color(0), this.color(55));
        ItemStack stack = this.shop == PlazaMerchantEntity.Shop.SCRAPPER ? new ItemStack(OtherSide.SCRAP.get())
                : Bytecoins.wares(this.shop).get(Math.min(this.selected, this.rows() - 1)).stack().get();
        if (stack.isEmpty()) {
            stack = new ItemStack(Items.BARRIER);
        }
        float grow = outBack((now - Math.max(6.0F, this.pressedAt[this.selected])) / 8.0F);
        float turn = Mth.cos(now * 0.07F);
        g.pose().pushPose();
        g.pose().translate(mx, hy + 50 + Mth.sin(now * 0.12F) * 4.0F, 100.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(Mth.sin(now * 0.05F) * 6.0F));
        g.pose().scale(3.4F * grow * (0.35F + 0.65F * Math.abs(turn)), 3.4F * grow, 1.0F);
        g.renderItem(stack, -8, -8);
        g.pose().popPose();
        // specks rising through the light
        for (int i = 0; i < 12; i++) {
            float t = (now * (0.012F + i % 4 * 0.004F) + i * 0.371F) % 1.0F;
            int px = mx - 30 + (i * 17) % 60;
            int py = hy + 92 - (int) (t * 78);
            g.fill(px, py, px + 1, py + 2, this.color((int) (200 * (1.0F - t))));
        }
        int sweep = hy + 2 + (int) (now * 1.3F) % 104;
        g.fill(hx + 1, sweep, hx + 107, sweep + 1, this.color(90));
    }

    /** What the keeper says, typed out, with a little sound wave while talking. */
    private void words(GuiGraphics g, int x, int y, float now) {
        String key = "screen.otherside.city.greet." + this.shop.name().toLowerCase(java.util.Locale.ROOT);
        if (now - this.refusedAt < 50.0F) {
            key = "screen.otherside.city.refused";
        } else if (now - this.changedAt < 50.0F) {
            key = "screen.otherside.city.thanks";
        }
        float since = now - (now - this.refusedAt < 50.0F ? this.refusedAt : now - this.changedAt < 50.0F ? this.changedAt : 12.0F);
        String line = Component.translatable(key).getString();
        int shown = Mth.clamp((int) (since * 2.0F), 0, line.length());
        boolean talking = shown < line.length();
        for (int i = 0; i < 6; i++) {
            int h = talking ? 2 + (int) (Math.abs(Mth.sin(now * 0.9F + i * 1.7F)) * 9) : 2;
            g.fill(x + 10 + i * 4, y + 166 - h / 2, x + 12 + i * 4, y + 167 + h / 2, this.color(220));
        }
        int ly = y + 158;
        for (var part : this.font.getSplitter().splitLines(line.substring(0, shown), W - 52, net.minecraft.network.chat.Style.EMPTY)) {
            g.drawString(this.font, part.getString(), x + 40, ly, 0xFFC8F4FF, false);
            ly += 10;
        }
        if (talking || (int) now % 16 < 8) {
            g.fill(x + W - 12, y + H - 10, x + W - 8, y + H - 8, this.color(255));
        }
    }

    private void flying(GuiGraphics g, float now) {
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 300.0F);
        for (Coin c : this.coins) {
            float t = (now - c.born()) / 12.0F;
            if (t < 0.0F || t > 1.0F) {
                continue;
            }
            float k = t * t * (3.0F - 2.0F * t);
            int px = (int) Mth.lerp(k, c.x(), c.tx());
            int py = (int) (Mth.lerp(k, c.y(), c.ty()) - Mth.sin(t * Mth.PI) * c.lift());
            int half = 1 + (int) (Math.abs(Mth.sin(now * 0.8F + c.born())) * 2);
            g.fill(px - half, py - 3, px + half, py + 3, 0xFFFFD040);
            g.fill(px - half + 1, py - 2, px + Math.max(0, half - 1), py - 1, 0xFFFFF8C0);
        }
        g.pose().popPose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
