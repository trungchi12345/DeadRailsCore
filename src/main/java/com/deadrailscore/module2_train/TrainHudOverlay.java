package com.deadrailscore.module2_train;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.config.DeadRailsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Minimalist Train HUD rendered when near the Train Boiler controls:
 * Shows Fuel %, Speed (km/h), and Distance Traveled (up to 80km).
 */
@Mod.EventBusSubscriber(modid = DeadRailsCore.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TrainHudOverlay {

    public static final IGuiOverlay TRAIN_HUD = (gui, guiGraphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !ClientTrainHudData.isNearTrain()) {
            return;
        }

        int panelW = 156;
        int panelH = 54;
        int x = screenWidth / 2 - panelW / 2;
        int y = screenHeight - 98;

        // Clean dark Roblox-style card
        guiGraphics.fill(x, y, x + panelW, y + panelH, 0xAA121418);
        guiGraphics.renderOutline(x, y, panelW, panelH, 0xFF3A414E);

        double fuel = ClientTrainHudData.getFuelPercent();
        double speed = ClientTrainHudData.getSpeedKmh();
        double dist = ClientTrainHudData.getDistanceKm();
        double goal = DeadRailsConfig.GOAL_KM.get();

        // Fuel bar
        int barX = x + 8;
        int barY = y + 8;
        int barW = panelW - 16;
        guiGraphics.fill(barX, barY, barX + barW, barY + 8, 0xFF2A2E35);
        int fillW = (int) Math.round((Math.max(0.0, Math.min(100.0, fuel)) / 100.0) * barW);
        int fuelColor = fuel > 30.0 ? 0xFFFF8C24 : 0xFFFF3B30;
        guiGraphics.fill(barX, barY, barX + fillW, barY + 8, fuelColor);

        String fuelText = String.format("FUEL: %.0f%% %s", fuel, ClientTrainHudData.isThrottleOn() ? "[ON]" : "[OFF]");
        String speedText = String.format("SPEED: %.1f km/h", speed);
        String distText = String.format("DIST: %.2f / %.0f km", dist, goal);

        renderText(guiGraphics, mc, fuelText, x + 8, y + 20, 0xFFFFCC66);
        renderText(guiGraphics, mc, speedText, x + 8, y + 31, 0xFFFFFFFF);
        renderText(guiGraphics, mc, distText, x + 8, y + 42, 0xFF7BE382);
    };

    private static void renderText(GuiGraphics g, Minecraft mc, String text, int x, int y, int color) {
        g.drawString(mc.font, text, x, y, color, true);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("train_hud", TRAIN_HUD);
    }
}
