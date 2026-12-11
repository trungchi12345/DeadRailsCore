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
import java.util.function.IntSupplier;

/**
 * Physical 3D valuable loot item with configurable / NBT-overridable cash value.
 */
public class LootItem extends Item {
    public static final String TAG_CASH_VALUE = "CashValue";

    private final IntSupplier defaultValueSupplier;

    public LootItem(Properties properties, IntSupplier defaultValueSupplier) {
        super(properties);
        this.defaultValueSupplier = defaultValueSupplier;
    }

    public int getCashValue(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_CASH_VALUE)) {
            return Math.max(0, tag.getInt(TAG_CASH_VALUE));
        }
        return defaultValueSupplier.getAsInt();
    }

    public static void setCashValue(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt(TAG_CASH_VALUE, Math.max(0, value));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int value = getCashValue(stack);
        tooltip.add(Component.translatable("tooltip.deadrailscore.cash_value", value)
                .withStyle(ChatFormatting.GREEN));
    }
}
