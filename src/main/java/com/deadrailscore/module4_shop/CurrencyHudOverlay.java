package com.deadrailscore.module4_shop;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.module3_economy.ClientEconomyData;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Displays the player's current $ balance on the top-left screen
 * in a clean Roblox-style badge.
 */
@Mod.EventBusSubscriber(modid = DeadRailsCore.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CurrencyHudOverlay {

    public static final IGuiOverlay CURRENCY_HUD = (gui, guiGraphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        int balance = ClientEconomyData.getBalance();
        String text = "$ " + balance;
        int textWidth = mc.font.width(text);

        int x = 10;
        int y = 10;
        int padX = 8;
        int boxW = Math.max(64, (int) Math.round(textWidth * 1.35) + padX * 2);
        int boxH = 22;

        // Roblox-inspired dark pill with bright emerald border
        guiGraphics.fill(x, y, x + boxW, y + boxH, 0xCC11161C);
        guiGraphics.renderOutline(x, y, boxW, boxH, 0xFF2ECC71);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x + padX, y + 6, 0);
        guiGraphics.pose().scale(1.35F, 1.35F, 1.0F);
        guiGraphics.drawString(mc.font, text, 0, 0, 0xFF39E75F, true);
        guiGraphics.pose().popPose();
    };

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("currency_hud", CURRENCY_HUD);
    }
}
