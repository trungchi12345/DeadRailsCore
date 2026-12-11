package com.deadrailscore.module3_economy;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

/**
 * Physical Monster/Outlaw Corpse item:
 * - Can be dragged, stored in a Burlap Sack, burned in the Train Boiler, or sold on a Trading Mat.
 */
public class CorpseItem extends Item {
    public static final String TAG_BOUNTY_VALUE = "BountyValue";
    public static final String TAG_FUEL_VALUE = "FuelValue";

    private final IntSupplier defaultBountySupplier;
    private final DoubleSupplier defaultFuelSupplier;

    public CorpseItem(Properties properties, IntSupplier defaultBountySupplier, DoubleSupplier defaultFuelSupplier) {
        super(properties);
        this.defaultBountySupplier = defaultBountySupplier;
        this.defaultFuelSupplier = defaultFuelSupplier;
    }

    public int getBountyValue(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_BOUNTY_VALUE)) {
            return Math.max(0, tag.getInt(TAG_BOUNTY_VALUE));
        }
        return defaultBountySupplier.getAsInt();
    }

    public double getFuelValue(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_FUEL_VALUE)) {
            return Math.max(0.0, tag.getDouble(TAG_FUEL_VALUE));
        }
        return defaultFuelSupplier.getAsDouble();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int bounty = getBountyValue(stack);
        double fuel = getFuelValue(stack);
        tooltip.add(Component.translatable("tooltip.deadrailscore.bounty_value", bounty)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.deadrailscore.fuel_value", String.format("%.0f%%", fuel))
                .withStyle(ChatFormatting.RED));
    }
}
