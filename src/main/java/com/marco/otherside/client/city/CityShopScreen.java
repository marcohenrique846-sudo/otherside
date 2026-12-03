package com.marco.otherside.client.city;

import com.marco.otherside.OtherSide;
import com.marco.otherside.city.Bytecoins;
import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** 1.83.0: a shop of the retro-future city: its wares and their price in Bytecoins, or the scrapper's trade. */
public class CityShopScreen extends Screen {

    private static final int W = 220;
    private static final int ROW = 24;

    private final PlazaMerchantEntity.Shop shop;

    public CityShopScreen(int shop, int balance) {
        super(PlazaMerchantEntity.Shop.of(shop).title());
        this.shop = PlazaMerchantEntity.Shop.of(shop);
        Bytecoins.clientBalance = balance;
    }

    private int rows() {
        return this.shop == PlazaMerchantEntity.Shop.SCRAPPER ? 3 : Bytecoins.wares(this.shop).size();
    }

    private int top() {
        return (this.height - this.rows() * ROW - 40) / 2;
    }

    @Override
    protected void init() {
        int x = (this.width - W) / 2;
        int y = this.top() + 32;
        if (this.shop == PlazaMerchantEntity.Shop.SCRAPPER) {
            int[] amounts = {1, 16, 0};
            for (int i = 0; i < amounts.length; i++) {
                int amount = amounts[i];
                Component label = amount == 0 ? Component.translatable("screen.otherside.city.sell_all")
                        : Component.translatable("screen.otherside.city.sell", amount, amount * Bytecoins.PER_SCRAP);
                this.addRenderableWidget(Button.builder(label, b -> this.deal(amount)).bounds(x + 30, y + i * ROW, W - 60, 20).build());
            }
            return;
        }
        List<Bytecoins.Ware> wares = Bytecoins.wares(this.shop);
        for (int i = 0; i < wares.size(); i++) {
            int index = i;
            this.addRenderableWidget(Button.builder(Component.literal(wares.get(i).price() + " BC"), b -> this.deal(index))
                    .bounds(x + W - 66, y + i * ROW, 60, 20).build());
        }
    }

    private void deal(int index) {
        PacketDistributor.sendToServer(new Bytecoins.Deal(this.shop.ordinal(), index));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = (this.width - W) / 2;
        int y = this.top();
        int h = this.rows() * ROW + 40;
        g.fill(x, y, x + W, y + h, 0xE0100A20);
        g.renderOutline(x, y, W, h, 0xFF40E8FF);
        g.fill(x, y, x + W, y + 3, 0xFFFF48C8);
        g.drawString(this.font, this.title, x + 8, y + 9, 0xFFFFFFFF, false);
        Component coins = Component.translatable("screen.otherside.bytecoins", Bytecoins.clientBalance);
        g.drawString(this.font, coins, x + W - 8 - this.font.width(coins), y + 9, 0xFF40E8FF, false);
        if (this.shop == PlazaMerchantEntity.Shop.SCRAPPER) {
            int have = this.minecraft.player == null ? 0 : this.minecraft.player.getInventory().countItem(OtherSide.SCRAP.get());
            g.drawString(this.font, Component.translatable("screen.otherside.city.scrap", have, Bytecoins.PER_SCRAP), x + 8, y + 21, 0xFFB0A0C8, false);
            return;
        }
        List<Bytecoins.Ware> wares = Bytecoins.wares(this.shop);
        for (int i = 0; i < wares.size(); i++) {
            ItemStack stack = wares.get(i).stack().get();
            int ry = y + 32 + i * ROW;
            g.renderItem(stack, x + 8, ry + 2);
            g.renderItemDecorations(this.font, stack, x + 8, ry + 2);
            g.drawString(this.font, this.font.plainSubstrByWidth(stack.getHoverName().getString(), W - 100), x + 30, ry + 6, 0xFFE8E0F8, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
