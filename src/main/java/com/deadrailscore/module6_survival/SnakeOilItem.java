package com.deadrailscore.module6_survival;

import com.deadrailscore.config.DeadRailsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Snake Oil: instant consumption on Right-Click.
 * Heals 50% HP and grants temporary Speed II & Regeneration.
 */
public class SnakeOilItem extends Item {
    public SnakeOilItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            float healAmount = (float) (player.getMaxHealth() * DeadRailsConfig.SNAKE_OIL_HEAL_PERCENT.get());
            player.heal(healAmount);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1)); // Speed II (15s)
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));  // Regeneration (10s)

            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0f, 1.1f);
            player.getCooldowns().addCooldown(this, 20);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.deadrailscore.snake_oil")
                .withStyle(ChatFormatting.GREEN));
    }
}
