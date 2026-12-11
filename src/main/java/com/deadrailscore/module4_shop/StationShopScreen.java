package com.deadrailscore.module4_shop;

import com.deadrailscore.module3_economy.ClientEconomyData;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.network.PurchaseShopItemC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class StationShopScreen extends Screen {
    private static final int COLS = 3;
    private static final int CELL_W = 122;
    private static final int CELL_H = 44;
    private static final int GAP = 6;

    private final BlockPos merchantPos;
    private final MerchantType merchantType;
    private int guiLeft;
    private int guiTop;
    private int guiWidth;
    private int guiHeight;

    public StationShopScreen(BlockPos merchantPos, MerchantType merchantType) {
        super(merchantType.getTitle());
        this.merchantPos = merchantPos;
        this.merchantType = merchantType;
    }

    @Override
    protected void init() {
        super.init();
        List<StationShopCatalog.ShopEntry> entries = StationShopCatalog.getEntries(merchantType);
        int rows = Math.max(1, (int) Math.ceil(entries.size() / (double) COLS));

        this.guiWidth = COLS * CELL_W + (COLS - 1) * GAP + 24;
        this.guiHeight = 42 + rows * (CELL_H + GAP) + 14;
        this.guiLeft = (this.width - this.guiWidth) / 2;
        this.guiTop = (this.height - this.guiHeight) / 2;

        for (int i = 0; i < entries.size(); i++) {
            final int index = i;
            StationShopCatalog.ShopEntry entry = entries.get(i);
            int col = i % COLS;
            int row = i / COLS;

            int cellX = guiLeft + 12 + col * (CELL_W + GAP);
            int cellY = guiTop + 34 + row * (CELL_H + GAP);

            Button buyBtn = Button.builder(
                            Component.literal("$" + entry.price()),
                            btn -> NetworkHandler.sendToServer(
                                    new PurchaseShopItemC2SPacket(merchantPos, merchantType, index)))
                    .bounds(cellX + CELL_W - 44, cellY + 20, 40, 18)
                    .build();
            this.addRenderableWidget(buyBtn);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);

        guiGraphics.fill(guiLeft, guiTop, guiLeft + guiWidth, guiTop + guiHeight, 0xEE14181F);
        guiGraphics.renderOutline(guiLeft, guiTop, guiWidth, guiHeight, 0xFF3E4A59);

        guiGraphics.drawString(this.font, this.title, guiLeft + 12, guiTop + 12, 0xFFFFFFFF, true);
        String balanceStr = "Balance: $" + ClientEconomyData.getBalance();
        int balW = this.font.width(balanceStr);
        guiGraphics.drawString(this.font, balanceStr, guiLeft + guiWidth - balW - 12, guiTop + 12, 0xFF39E75F, true);

        List<StationShopCatalog.ShopEntry> entries = StationShopCatalog.getEntries(merchantType);
        for (int i = 0; i < entries.size(); i++) {
            StationShopCatalog.ShopEntry entry = entries.get(i);
            int col = i % COLS;
            int row = i / COLS;
            int cellX = guiLeft + 12 + col * (CELL_W + GAP);
            int cellY = guiTop + 34 + row * (CELL_H + GAP);

            guiGraphics.fill(cellX, cellY, cellX + CELL_W, cellY + CELL_H, 0xFF1E242E);
            guiGraphics.renderOutline(cellX, cellY, CELL_W, CELL_H, 0xFF2E3846);

            ItemStack icon = entry.createStack();
            guiGraphics.renderItem(icon, cellX + 5, cellY + 14);
            guiGraphics.renderItemDecorations(this.font, icon, cellX + 5, cellY + 14);
            guiGraphics.drawString(this.font, entry.displayName(), cellX + 24, cellY + 6, 0xFFEAECEF, false);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}