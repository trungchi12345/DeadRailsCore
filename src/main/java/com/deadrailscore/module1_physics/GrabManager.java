package com.deadrailscore.module1_physics;

import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.network.SyncGrabbedStateS2CPacket;
import com.deadrailscore.registry.ModBlocks;
import com.deadrailscore.registry.ModItems;
import com.deadrailscore.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages telekinetic grabbing, spring-physics velocity pulling,
 * throwing, welding onto blocks/contraptions, and Burlap Sack contact storage.
 */
public class GrabManager {

    public static class GrabState {
        public final int entityId;
        public double distance;

        public GrabState(int entityId, double distance) {
            this.entityId = entityId;
            this.distance = distance;
        }
    }

    private static final Map<UUID, GrabState> SERVER_GRABS = new ConcurrentHashMap<>();
    private static final Map<UUID, GrabState> CLIENT_GRABS = new ConcurrentHashMap<>();

    public static boolean isEntityGrabbed(ItemEntity entity) {
        int id = entity.getId();
        Map<UUID, GrabState> map = entity.level().isClientSide ? CLIENT_GRABS : SERVER_GRABS;
        for (GrabState state : map.values()) {
            if (state.entityId == id) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public static GrabState getClientGrab(UUID playerUuid) {
        return CLIENT_GRABS.get(playerUuid);
    }

    public static void handleClientSync(UUID playerUuid, int entityId, boolean grabbed, double distance) {
        if (grabbed) {
            CLIENT_GRABS.put(playerUuid, new GrabState(entityId, distance));
        } else {
            CLIENT_GRABS.remove(playerUuid);
        }
    }

    public static void tryStartGrab(ServerPlayer player, int entityId, double requestedDistance) {
        Level level = player.level();
        Entity entity = level.getEntity(entityId);
        if (!(entity instanceof ItemEntity itemEntity) || !itemEntity.isAlive()) {
            return;
        }

        double maxReach = DeadRailsConfig.GRAB_MAX_REACH.get();
        if (player.getEyePosition().distanceTo(itemEntity.position()) > maxReach + 1.0) {
            return;
        }

        // Prevent two players from grabbing the exact same ItemEntity simultaneously
        for (Map.Entry<UUID, GrabState> entry : SERVER_GRABS.entrySet()) {
            if (entry.getValue().entityId == entityId && !entry.getKey().equals(player.getUUID())) {
                return;
            }
        }

        double clampedDist = clampDistance(requestedDistance);
        SERVER_GRABS.put(player.getUUID(), new GrabState(entityId, clampedDist));
        itemEntity.setNoGravity(true);

        NetworkHandler.sendToTrackingAndSelf(
                new SyncGrabbedStateS2CPacket(player.getUUID(), entityId, true, clampedDist), player);
    }

    public static void releaseGrab(ServerPlayer player) {
        GrabState removed = SERVER_GRABS.remove(player.getUUID());
        if (removed != null) {
            Entity entity = player.level().getEntity(removed.entityId);
            if (entity instanceof ItemEntity itemEntity) {
                itemEntity.setNoGravity(false);
            }
            NetworkHandler.sendToTrackingAndSelf(
                    new SyncGrabbedStateS2CPacket(player.getUUID(), removed.entityId, false, 0.0), player);
        }
    }

    public static void setGrabDistance(ServerPlayer player, double newDistance) {
        GrabState state = SERVER_GRABS.get(player.getUUID());
        if (state != null) {
            state.distance = clampDistance(newDistance);
            NetworkHandler.sendToTrackingAndSelf(
                    new SyncGrabbedStateS2CPacket(player.getUUID(), state.entityId, true, state.distance), player);
        }
    }

    public static void throwGrabbed(ServerPlayer player) {
        GrabState state = SERVER_GRABS.remove(player.getUUID());
        if (state == null) return;

        Entity entity = player.level().getEntity(state.entityId);
        if (entity instanceof ItemEntity itemEntity) {
            itemEntity.setNoGravity(false);
            Vec3 throwVel = player.getLookAngle().normalize().scale(DeadRailsConfig.GRAB_THROW_VELOCITY.get());
            itemEntity.setDeltaMovement(throwVel);
            itemEntity.hasImpulse = true;
            itemEntity.hurtMarked = true;
        }

        NetworkHandler.sendToTrackingAndSelf(
                new SyncGrabbedStateS2CPacket(player.getUUID(), state.entityId, false, 0.0), player);
    }

    public static void tryWeldGrabbed(ServerPlayer player, BlockPos hitPos, Direction hitFace) {
        GrabState state = SERVER_GRABS.get(player.getUUID());
        if (state == null) return;

        Level level = player.level();
        Entity entity = level.getEntity(state.entityId);
        if (!(entity instanceof ItemEntity itemEntity) || !itemEntity.isAlive()) {
            releaseGrab(player);
            return;
        }

        ItemStack stack = itemEntity.getItem();
        if (!isWeldableItem(stack)) {
            return;
        }

        // Check if player is holding Welder or pressing F with a weldable item
        BlockPos placePos = hitPos.relative(hitFace);
        if (player.getEyePosition().distanceTo(Vec3.atCenterOf(placePos)) > DeadRailsConfig.GRAB_MAX_REACH.get() + 1.5) {
            return;
        }

        if (!level.getBlockState(placePos).canBeReplaced()) {
            return;
        }

        boolean isWood = stack.is(ItemTags.PLANKS) || stack.is(ModItems.WOODEN_PLANK.get());
        BlockState armorState = ModBlocks.WELDED_ARMOR.get().defaultBlockState()
                .setValue(WeldedArmorBlock.FACING, hitFace)
                .setValue(WeldedArmorBlock.WOOD_VARIANT, isWood);

        level.setBlockAndUpdate(placePos, armorState);
        if (level.getBlockEntity(placePos) instanceof WeldedArmorBlockEntity armorBe) {
            int baseDurability = DeadRailsConfig.WELDED_ARMOR_DURABILITY.get();
            armorBe.setDurability(isWood ? Math.max(8, baseDurability / 2) : baseDurability);
            armorBe.setMaterialWood(isWood);
        }

        // Consume 1 item from stack
        stack.shrink(1);
        if (stack.isEmpty()) {
            itemEntity.discard();
            releaseGrab(player);
        } else {
            itemEntity.setItem(stack);
        }

        if (level instanceof ServerLevel serverLevel) {
            Vec3 center = Vec3.atCenterOf(placePos);
            serverLevel.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 12, 0.25, 0.25, 0.25, 0.1);
            serverLevel.playSound(null, placePos, ModSounds.WELDER_SPARK.get(), SoundSource.BLOCKS, 0.8f, 1.1f);
        }
    }

    public static boolean isWeldableItem(ItemStack stack) {
        return stack.is(ModItems.IRON_PLATE.get())
                || stack.is(ModItems.METAL_SHEET.get())
                || stack.is(ModItems.WOODEN_PLANK.get())
                || stack.is(Items.IRON_INGOT)
                || stack.is(ItemTags.PLANKS);
    }

    @Nullable
    public static ItemEntity raycastItemEntity(Player player, double maxReach) {
        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookVec = player.getLookAngle();
        Vec3 endPos = eyePos.add(lookVec.scale(maxReach));
        AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(maxReach)).inflate(1.0);

        ItemEntity closest = null;
        double closestDistSq = maxReach * maxReach;

        for (ItemEntity candidate : player.level().getEntitiesOfClass(ItemEntity.class, searchBox)) {
            if (!candidate.isAlive()) continue;
            AABB box = candidate.getBoundingBox().inflate(0.35);
            Optional<Vec3> hit = box.clip(eyePos, endPos);
            if (hit.isPresent()) {
                double distSq = eyePos.distanceToSqr(hit.get());
                if (distSq < closestDistSq) {
                    closestDistSq = distSq;
                    closest = candidate;
                }
            }
        }
        return closest;
    }

    public static void applySpringPhysics(Player player, ItemEntity itemEntity, double distance) {
        Vec3 anchor = player.getEyePosition(1.0F).add(player.getLookAngle().scale(distance));
        Vec3 currentPos = itemEntity.position().add(0, itemEntity.getBbHeight() * 0.5, 0);
        Vec3 delta = anchor.subtract(currentPos);

        double stiffness = DeadRailsConfig.GRAB_SPRING_STIFFNESS.get();
        double damping = DeadRailsConfig.GRAB_DAMPING.get();

        Vec3 velocity = itemEntity.getDeltaMovement().scale(damping).add(delta.scale(stiffness));
        // Clamp max speed to prevent tunneling
        double maxSpeed = 1.6;
        if (velocity.lengthSqr() > maxSpeed * maxSpeed) {
            velocity = velocity.normalize().scale(maxSpeed);
        }

        itemEntity.setDeltaMovement(velocity);
        itemEntity.hasImpulse = true;
    }

    private static double clampDistance(double d) {
        return Math.max(DeadRailsConfig.GRAB_MIN_DISTANCE.get(),
                Math.min(DeadRailsConfig.GRAB_MAX_DISTANCE.get(), d));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;

        if (player.level().isClientSide) {
            GrabState clientState = CLIENT_GRABS.get(player.getUUID());
            if (clientState != null) {
                Entity e = player.level().getEntity(clientState.entityId);
                if (e instanceof ItemEntity itemEntity && itemEntity.isAlive()) {
                    itemEntity.setNoGravity(true);
                    applySpringPhysics(player, itemEntity, clientState.distance);
                }
            }
            return;
        }

        if (!(player instanceof ServerPlayer serverPlayer)) return;
        GrabState state = SERVER_GRABS.get(serverPlayer.getUUID());
        if (state == null) return;

        Entity entity = serverPlayer.level().getEntity(state.entityId);
        if (!(entity instanceof ItemEntity itemEntity) || !itemEntity.isAlive()) {
            releaseGrab(serverPlayer);
            return;
        }

        // Release if player gets too far
        if (serverPlayer.getEyePosition().distanceTo(itemEntity.position()) > DeadRailsConfig.GRAB_MAX_DISTANCE.get() + 4.0) {
            releaseGrab(serverPlayer);
            return;
        }

        itemEntity.setNoGravity(true);
        applySpringPhysics(serverPlayer, itemEntity, state.distance);
        itemEntity.hurtMarked = true;

        // Check Burlap Sack contact storage (touching dragged item to held Burlap Sack)
        ItemStack sackStack = findHeldSack(serverPlayer);
        if (!sackStack.isEmpty()) {
            Vec3 handPos = serverPlayer.getEyePosition().add(serverPlayer.getLookAngle().scale(0.85));
            if (itemEntity.position().distanceTo(handPos) <= 1.25 || state.distance <= 1.65) {
                if (BurlapSackItem.tryStoreItemEntity(serverPlayer, sackStack, itemEntity)) {
                    releaseGrab(serverPlayer);
                }
            }
        }
    }

    private static ItemStack findHeldSack(Player player) {
        ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (main.getItem() instanceof BurlapSackItem) return main;
        ItemStack off = player.getItemInHand(InteractionHand.OFF_HAND);
        if (off.getItem() instanceof BurlapSackItem) return off;
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            releaseGrab(sp);
        }
    }
}
