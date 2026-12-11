package com.deadrailscore.module1_physics;

import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 10-Slot Burlap Sack:
 * - Touching dragged items to the Sack stores up to 10 physical items inside NBT data.
 * - Holding Shift + Right-Click dumps all stored items out as physical ItemEntity drops.
 */
public class BurlapSackItem extends Item {
    private static final String TAG_SACK_ITEMS = "SackItems";

    public BurlapSackItem(Properties properties) {
        super(properties);
    }

    public static int getStoredCount(ItemStack sackStack) {
        CompoundTag tag = sackStack.getTag();
        if (tag == null || !tag.contains(TAG_SACK_ITEMS, Tag.TAG_LIST)) return 0;
        return tag.getList(TAG_SACK_ITEMS, Tag.TAG_COMPOUND).size();
    }

    public static boolean tryStoreItemEntity(Player player, ItemStack sackStack, ItemEntity itemEntity) {
        if (itemEntity.getItem().getItem() instanceof BurlapSackItem) {
            return false; // Prevent nesting sacks inside sacks
        }

        int capacity = DeadRailsConfig.BURLAP_SACK_CAPACITY.get();
        CompoundTag tag = sackStack.getOrCreateTag();
        ListTag list = tag.getList(TAG_SACK_ITEMS, Tag.TAG_COMPOUND);

        if (list.size() >= capacity) {
            player.displayClientMessage(
                    Component.translatable("message.deadrailscore.sack_full", capacity)
                            .withStyle(ChatFormatting.RED), true);
            return false;
        }

        ItemStack source = itemEntity.getItem();
        ItemStack single = source.copy();
        single.setCount(1);

        CompoundTag itemTag = new CompoundTag();
        single.save(itemTag);
        list.add(itemTag);
        tag.put(TAG_SACK_ITEMS, list);

        source.shrink(1);
        if (source.isEmpty()) {
            itemEntity.discard();
        } else {
            itemEntity.setItem(source);
        }

        player.level().playSound(null, player.blockPosition(), ModSounds.SACK_STORE.get(),
                SoundSource.PLAYERS, 0.8f, 1.15f);
        player.displayClientMessage(
                Component.translatable("message.deadrailscore.sack_stored", list.size(), capacity)
                        .withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack sackStack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(sackStack);
        }

        CompoundTag tag = sackStack.getTag();
        if (tag == null || !tag.contains(TAG_SACK_ITEMS, Tag.TAG_LIST)) {
            return InteractionResultHolder.pass(sackStack);
        }

        ListTag list = tag.getList(TAG_SACK_ITEMS, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return InteractionResultHolder.pass(sackStack);
        }

        if (!level.isClientSide) {
            Vec3 look = player.getLookAngle().normalize();
            Vec3 dropOrigin = player.getEyePosition().add(look.scale(1.2));

            for (int i = 0; i < list.size(); i++) {
                ItemStack stored = ItemStack.of(list.getCompound(i));
                if (!stored.isEmpty()) {
                    double jitterX = (level.random.nextDouble() - 0.5) * 0.35;
                    double jitterZ = (level.random.nextDouble() - 0.5) * 0.35;
                    ItemEntity drop = new ItemEntity(level,
                            dropOrigin.x + jitterX,
                            dropOrigin.y - 0.2,
                            dropOrigin.z + jitterZ,
                            stored);
                    drop.setDeltaMovement(look.scale(0.25).add(jitterX * 0.3, 0.12, jitterZ * 0.3));
                    drop.setDefaultPickUpDelay();
                    level.addFreshEntity(drop);
                }
            }

            tag.remove(TAG_SACK_ITEMS);
            level.playSound(null, player.blockPosition(), ModSounds.SACK_DUMP.get(),
                    SoundSource.PLAYERS, 0.9f, 0.95f);
        }

        return InteractionResultHolder.sidedSuccess(sackStack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int count = getStoredCount(stack);
        int capacity = DeadRailsConfig.BURLAP_SACK_CAPACITY.get();
        tooltip.add(Component.translatable("tooltip.deadrailscore.sack_capacity", count, capacity)
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.deadrailscore.sack_controls")
                .withStyle(ChatFormatting.GRAY));
    }
}
