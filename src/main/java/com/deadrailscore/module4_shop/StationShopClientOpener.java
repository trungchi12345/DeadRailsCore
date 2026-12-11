package com.deadrailscore.module4_shop;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class StationShopClientOpener {
    public static void open(BlockPos merchantPos, MerchantType merchantType) {
        Minecraft.getInstance().setScreen(new StationShopScreen(merchantPos, merchantType));
    }
}