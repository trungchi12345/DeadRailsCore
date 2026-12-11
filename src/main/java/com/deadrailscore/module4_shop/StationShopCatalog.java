package com.deadrailscore.module4_shop;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.capability.PlayerEconomyCapability;
import com.deadrailscore.module3_economy.MobDropHandler;
import com.deadrailscore.registry.ModItems;
import com.deadrailscore.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

public class StationShopCatalog {

    public record ShopEntry(String itemId, String nbtJson, String displayName, int price, int count) {
        public ItemStack createStack() {
            ResourceLocation rl = ResourceLocation.tryParse(itemId);
            Item item = rl != null ? ForgeRegistries.ITEMS.getValue(rl) : null;
            if (item == null || item == Items.AIR) {
                item = resolveFallbackItem(itemId);
            }
            ItemStack stack = new ItemStack(item, Math.max(1, count));
            if (nbtJson != null && !nbtJson.isBlank()) {
                try {
                    CompoundTag tag = TagParser.parseTag(nbtJson);
                    stack.setTag(tag);
                } catch (Exception e) {
                    DeadRailsCore.LOGGER.warn("Invalid NBT JSON in shopEntries for '{}': {}", itemId, nbtJson, e);
                }
            }
            return stack;
        }

        private static Item resolveFallbackItem(String id) {
            if (id.contains("gun")) return ModItems.REVOLVER.get();
            if (id.contains("ammo")) return ModItems.AMMO_BOX.get();
            return Items.BARRIER;
        }
    }

    public static List<ShopEntry> getEntries(MerchantType type) {
        List<? extends String> rawList = type.getRawEntries();
        List<ShopEntry> parsed = new ArrayList<>(rawList.size());
        for (String raw : rawList) {
            ShopEntry entry = parseEntry(raw);
            if (entry != null) {
                parsed.add(entry);
            }
        }
        return parsed;
    }

    private static ShopEntry parseEntry(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] parts = raw.split("\\|", -1);
        if (parts.length < 4) {
            DeadRailsCore.LOGGER.warn("Skipping malformed shopEntries line (expected at least 4 pipe-separated fields): {}", raw);
            return null;
        }
        String itemId = parts[0].trim();
        String nbtJson = parts[1].trim();
        String displayName = parts[2].trim();
        int price;
        int count = 1;
        try {
            price = Math.max(0, Integer.parseInt(parts[3].trim()));
            if (parts.length >= 5 && !parts[4].trim().isEmpty()) {
                count = Math.max(1, Integer.parseInt(parts[4].trim()));
            }
        } catch (NumberFormatException e) {
            DeadRailsCore.LOGGER.warn("Skipping shopEntries line with invalid price/count: {}", raw);
            return null;
        }
        return new ShopEntry(itemId, nbtJson, displayName, price, count);
    }

    public static void tryPurchase(ServerPlayer player, BlockPos merchantPos, MerchantType type, int entryIndex) {
        List<ShopEntry> entries = getEntries(type);
        if (entryIndex < 0 || entryIndex >= entries.size()) return;
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        if (player.distanceToSqr(Vec3.atCenterOf(merchantPos)) > 64.0) return;

        BlockState state = serverLevel.getBlockState(merchantPos);
        if (!(state.getBlock() instanceof StationMerchantBlock merchantBlock)
                || merchantBlock.getMerchantType() != type) {
            return;
        }

        ShopEntry entry = entries.get(entryIndex);
        player.getCapability(PlayerEconomyCapability.INSTANCE).ifPresent(cap -> {
            if (!cap.spendBalance(entry.price())) {
                player.displayClientMessage(
                        Component.translatable("message.deadrailscore.insufficient_funds", entry.price())
                                .withStyle(ChatFormatting.RED), true);
                serverLevel.playSound(null, merchantPos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.8f, 1.0f);
                return;
            }

            MobDropHandler.syncBalance(player);

            Direction facing = state.getValue(StationMerchantBlock.FACING);
            Vec3 dropPos = Vec3.atCenterOf(merchantPos)
                    .add(facing.getStepX() * 0.65, 0.65, facing.getStepZ() * 0.65);

            ItemEntity drop = new ItemEntity(serverLevel, dropPos.x, dropPos.y, dropPos.z, entry.createStack());
            drop.setDeltaMovement(facing.getStepX() * 0.08, 0.15, facing.getStepZ() * 0.08);
            drop.setDefaultPickUpDelay();
            serverLevel.addFreshEntity(drop);

            serverLevel.playSound(null, merchantPos, ModSounds.CASH_REGISTER.get(), SoundSource.BLOCKS, 0.9f, 1.15f);
            player.displayClientMessage(
                    Component.translatable("message.deadrailscore.purchased_item", entry.displayName(), entry.price())
                            .withStyle(ChatFormatting.GREEN), true);
        });
    }
}