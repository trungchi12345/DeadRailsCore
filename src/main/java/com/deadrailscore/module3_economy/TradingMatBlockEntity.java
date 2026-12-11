package com.deadrailscore.module3_economy;

import com.deadrailscore.capability.PlayerEconomyCapability;
import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.registry.ModBlockEntities;
import com.deadrailscore.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class TradingMatBlockEntity extends BlockEntity {

    public TradingMatBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRADING_MAT.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TradingMatBlockEntity be) {
        if (level.getGameTime() % 4 != 0 || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        AABB scanBox = new AABB(pos).inflate(0.15, 0.75, 0.15);
        List<ItemEntity> items = serverLevel.getEntitiesOfClass(ItemEntity.class, scanBox);
        if (items.isEmpty()) return;

        for (ItemEntity itemEntity : items) {
            if (!itemEntity.isAlive()) continue;
            ItemStack stack = itemEntity.getItem();
            int unitValue = getSellValue(stack);
            if (unitValue <= 0) continue;

            int totalValue = unitValue * stack.getCount();
            creditPlayers(serverLevel, pos, itemEntity, totalValue);

            itemEntity.discard();
            serverLevel.playSound(null, pos, ModSounds.CASH_REGISTER.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                    12, 0.35, 0.25, 0.35, 0.05);
        }
    }

    public static int getSellValue(ItemStack stack) {
        if (stack.getItem() instanceof LootItem lootItem) {
            return lootItem.getCashValue(stack);
        }
        if (stack.getItem() instanceof CorpseItem corpseItem) {
            return corpseItem.getBountyValue(stack);
        }
        return 0;
    }

    private static void creditPlayers(ServerLevel level, BlockPos pos, ItemEntity itemEntity, int amount) {
        if (DeadRailsConfig.SHARED_TEAM_BALANCE.get()) {
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                addBalanceAndNotify(player, amount);
            }
            return;
        }

        ServerPlayer recipient = null;
        Entity owner = itemEntity.getOwner();
        if (owner instanceof ServerPlayer sp) {
            recipient = sp;
        } else {
            recipient = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16.0, false) instanceof ServerPlayer sp
                    ? sp : null;
        }

        if (recipient != null) {
            addBalanceAndNotify(recipient, amount);
        }
    }

    private static void addBalanceAndNotify(ServerPlayer player, int amount) {
        player.getCapability(PlayerEconomyCapability.INSTANCE).ifPresent(cap -> {
            cap.addBalance(amount);
            MobDropHandler.syncBalance(player);
            player.displayClientMessage(
                    Component.translatable("message.deadrailscore.sold_item", amount, cap.getBalance())
                            .withStyle(ChatFormatting.GREEN), true);
        });
    }
}
