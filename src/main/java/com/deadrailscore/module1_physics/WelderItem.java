package com.deadrailscore.module1_physics;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Welder tool:
 * - Can be held while telekinetically grabbing items.
 * - Pressing F (or right-clicking a block while holding a weldable item) welds it as Train Armor.
 */
public class WelderItem extends Item {
    public WelderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (!context.getLevel().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            GrabManager.tryWeldGrabbed(sp, context.getClickedPos(), context.getClickedFace());
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.deadrailscore.welder")
                .withStyle(ChatFormatting.GRAY));
    }
}
