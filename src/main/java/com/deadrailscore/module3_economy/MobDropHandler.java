package com.deadrailscore.module3_economy;

import com.deadrailscore.capability.PlayerEconomyCapability;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.network.SyncBalanceS2CPacket;
import com.deadrailscore.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Handles mob corpse drops on death and PlayerEconomyCapability lifecycle & sync.
 * Blocks TaCZ weapon drops for outlaw bandits.
 */
public class MobDropHandler {

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity instanceof Player) return;

        if (entity.getTags().contains("deadrailscore:bandit") || entity instanceof Pillager) {
            event.getDrops().removeIf(drop -> {
                ItemStack stack = drop.getItem();
                if (stack.isEmpty()) return false;
                ResourceLocation regKey = ForgeRegistries.ITEMS.getKey(stack.getItem());
                if (regKey != null && "tacz".equals(regKey.getNamespace())) {
                    return true;
                }
                return stack.is(Items.CROSSBOW) || stack.is(Items.BOW);
            });
        }

        ItemStack corpseStack = resolveCorpseForEntity(entity);
        if (!corpseStack.isEmpty()) {
            ItemEntity drop = new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.25, entity.getZ(), corpseStack);
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
    }

    private static ItemStack resolveCorpseForEntity(LivingEntity entity) {
        if (entity.getTags().contains("deadrailscore:vampire")) {
            return new ItemStack(ModItems.VAMPIRE_CORPSE.get());
        }
        if (entity.getTags().contains("deadrailscore:werewolf")) {
            return new ItemStack(ModItems.WEREWOLF_CORPSE.get());
        }
        if (entity.getTags().contains("deadrailscore:bandit")) {
            return new ItemStack(ModItems.BANDIT_CORPSE.get());
        }

        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        String path = key != null ? key.getPath().toLowerCase() : "";

        if (path.contains("vampire")) {
            return new ItemStack(ModItems.VAMPIRE_CORPSE.get());
        }
        if (path.contains("werewolf")) {
            return new ItemStack(ModItems.WEREWOLF_CORPSE.get());
        }
        if (entity instanceof AbstractIllager || path.contains("bandit") || path.contains("outlaw")) {
            return new ItemStack(ModItems.BANDIT_CORPSE.get());
        }
        if (entity instanceof Wolf || path.contains("wolf")) {
            return new ItemStack(ModItems.WOLF_CORPSE.get());
        }
        if (entity instanceof Zombie || path.contains("zombie")) {
            return new ItemStack(ModItems.ZOMBIE_CORPSE.get());
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(PlayerEconomyCapability.INSTANCE).isPresent()) {
                event.addCapability(PlayerEconomyCapability.ID, new PlayerEconomyCapability.Provider());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(PlayerEconomyCapability.INSTANCE).ifPresent(oldCap ->
                event.getEntity().getCapability(PlayerEconomyCapability.INSTANCE).ifPresent(newCap ->
                        newCap.copyFrom(oldCap)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncBalance(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncBalance(sp);
        }
    }

    public static void syncBalance(ServerPlayer player) {
        player.getCapability(PlayerEconomyCapability.INSTANCE).ifPresent(cap ->
                NetworkHandler.sendToPlayer(new SyncBalanceS2CPacket(cap.getBalance()), player));
    }
}
