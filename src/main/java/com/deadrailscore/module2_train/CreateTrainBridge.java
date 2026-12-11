package com.deadrailscore.module2_train;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.network.SyncTrainHudS2CPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DeadRailsCore.MOD_ID)
public final class CreateTrainBridge {
    private static final String CREATE_MOD_ID = "create";
    private static final String[] CONTRAPTION_ENTITY_CLASS_CANDIDATES = {
            "com.simibubi.create.content.contraptions.AbstractContraptionEntity",
            "com.simibubi.create.content.contraptions.entity.AbstractContraptionEntity",
            "com.simibubi.create.content.contraptions.ContraptionEntity",
            "com.simibubi.create.content.contraptions.components.structure.AbstractContraptionEntity",
            "com.simibubi.create.content.contraptions.structure.AbstractContraptionEntity"
    };

    private static Boolean createLoadedCache = null;
    private static Class<? extends Entity> contraptionEntityClassCache = null;
    private static boolean lookupAttempted = false;

    private record ContraptionKey(ResourceKey<Level> dimension, UUID entityUuid) {
    }

    private static final Map<ContraptionKey, ContraptionBoilerRuntime> CONTRAPTION_BOILERS = new HashMap<>();

    public static final class ContraptionBoilerRuntime {
        public double fuelPercent = 0.0;
        public double speedKmh = 0.0;
        public boolean throttleOn = false;
        public BlockPos lastWorldPos = BlockPos.ZERO;
        public Direction lastFacing = Direction.NORTH;
    }

    public record BoilerHitTarget(Entity contraptionEntity, BlockPos localPos, BlockState blockState, Vec3 hitWorldPos) {
    }

    private CreateTrainBridge() {
    }

    public static boolean isCreateLoaded() {
        if (createLoadedCache == null) {
            createLoadedCache = ModList.get().isLoaded(CREATE_MOD_ID);
        }
        return createLoadedCache;
    }

    @SuppressWarnings("unchecked")
    private static Class<? extends Entity> getContraptionEntityClass() {
        if (lookupAttempted) {
            return contraptionEntityClassCache;
        }
        lookupAttempted = true;
        if (!isCreateLoaded()) {
            return null;
        }
        for (String className : CONTRAPTION_ENTITY_CLASS_CANDIDATES) {
            try {
                Class<?> raw = Class.forName(className);
                if (Entity.class.isAssignableFrom(raw)) {
                    contraptionEntityClassCache = (Class<? extends Entity>) raw;
                    DeadRailsCore.LOGGER.info("CreateTrainBridge bound contraption entity class: {}", className);
                    break;
                }
            } catch (Throwable ignored) {
            }
        }
        return contraptionEntityClassCache;
    }

    private static Method findMethod(Class<?> clazz, String methodName, Class<?>... parameterTypes) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                Method m = current.getDeclaredMethod(methodName, parameterTypes);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException e) {
                try {
                    Method m = current.getMethod(methodName, parameterTypes);
                    m.setAccessible(true);
                    return m;
                } catch (NoSuchMethodException ignored) {
                }
            }
            current = current.getSuperclass();
        }
        return null;
    }

    private static Field findField(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                Field f = current.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                try {
                    Field f = current.getField(fieldName);
                    f.setAccessible(true);
                    return f;
                } catch (NoSuchFieldException ignored) {
                }
            }
            current = current.getSuperclass();
        }
        return null;
    }

    public static List<? extends Entity> findNearbyContraptions(Level level, BlockPos center, double radius) {
        Class<? extends Entity> clazz = getContraptionEntityClass();
        if (clazz == null) {
            return List.of();
        }
        try {
            AABB area = new AABB(center).inflate(radius);
            return level.getEntitiesOfClass(clazz, area, Entity::isAlive);
        } catch (Throwable t) {
            DeadRailsCore.LOGGER.debug("Failed querying Create contraptions: {}", t.getMessage());
            return List.of();
        }
    }

    public static boolean hasAttachedOrNearbyContraption(ServerLevel level, BlockPos boilerPos, double radius) {
        return !findNearbyContraptions(level, boilerPos, radius).isEmpty();
    }

    public static ContraptionBoilerRuntime getOrCreateRuntime(Entity contraptionEntity, BlockPos worldPos, Direction facing) {
        ContraptionKey key = new ContraptionKey(contraptionEntity.level().dimension(), contraptionEntity.getUUID());
        ContraptionBoilerRuntime rt = CONTRAPTION_BOILERS.computeIfAbsent(key, k -> {
            ContraptionBoilerRuntime created = new ContraptionBoilerRuntime();
            tryLoadContraptionBoilerNbt(contraptionEntity, created);
            return created;
        });
        rt.lastWorldPos = worldPos;
        rt.lastFacing = facing;
        return rt;
    }

    public static void syncFromBlockEntity(Entity contraptionEntity, TrainBoilerBlockEntity be, BlockPos worldPos, Direction facing) {
        ContraptionBoilerRuntime rt = getOrCreateRuntime(contraptionEntity, worldPos, facing);
        if (rt.fuelPercent <= 0.0 && be.getFuelPercent() > 0.0) {
            rt.fuelPercent = be.getFuelPercent();
        }
    }

    public static void syncToBlockEntity(Entity contraptionEntity, TrainBoilerBlockEntity be) {
        ContraptionKey key = new ContraptionKey(contraptionEntity.level().dimension(), contraptionEntity.getUUID());
        ContraptionBoilerRuntime rt = CONTRAPTION_BOILERS.get(key);
        if (rt != null) {
            be.setRuntimeState(rt.fuelPercent, rt.speedKmh, rt.throttleOn);
        }
    }

    public static BoilerHitTarget raycastBoilerOnContraption(Player player, double maxReach) {
        Class<? extends Entity> clazz = getContraptionEntityClass();
        if (clazz == null) {
            return null;
        }
        Level level = player.level();
        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookVec = player.getLookAngle().normalize();
        Vec3 endPos = eyePos.add(lookVec.scale(maxReach));

        AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(maxReach)).inflate(6.0);
        List<? extends Entity> candidates = level.getEntitiesOfClass(clazz, searchBox, Entity::isAlive);

        BoilerHitTarget best = null;
        double bestDistSq = maxReach * maxReach;

        for (Entity entity : candidates) {
            Map<BlockPos, BlockState> boilerBlocks = extractContraptionBoilerBlocks(entity);
            if (boilerBlocks.isEmpty()) {
                continue;
            }
            for (Map.Entry<BlockPos, BlockState> entry : boilerBlocks.entrySet()) {
                BlockPos localPos = entry.getKey();
                Vec3 worldCenter = toContraptionWorldPos(entity, localPos);
                AABB blockBox = new AABB(
                        worldCenter.x - 0.6, worldCenter.y - 0.6, worldCenter.z - 0.6,
                        worldCenter.x + 0.6, worldCenter.y + 0.6, worldCenter.z + 0.6
                );

                var hitOpt = blockBox.clip(eyePos, endPos);
                if (hitOpt.isPresent()) {
                    double distSq = eyePos.distanceToSqr(hitOpt.get());
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq;
                        best = new BoilerHitTarget(entity, localPos, entry.getValue(), hitOpt.get());
                    }
                }
            }
        }
        return best;
    }

    private static Map<BlockPos, BlockState> extractContraptionBoilerBlocks(Entity contraptionEntity) {
        Map<BlockPos, BlockState> result = new HashMap<>();
        try {
            Method getContraption = findMethod(contraptionEntity.getClass(), "getContraption");
            if (getContraption == null) return result;
            Object contraption = getContraption.invoke(contraptionEntity);
            if (contraption == null) {
                return result;
            }
            Map<?, ?> blocksMap = null;
            Method getBlocks = findMethod(contraption.getClass(), "getBlocks");
            if (getBlocks != null) {
                Object blocksObj = getBlocks.invoke(contraption);
                if (blocksObj instanceof Map<?, ?> map) {
                    blocksMap = map;
                }
            }
            if (blocksMap == null) {
                Field blocksField = findField(contraption.getClass(), "blocks");
                if (blocksField != null) {
                    Object blocksObj = blocksField.get(contraption);
                    if (blocksObj instanceof Map<?, ?> map) {
                        blocksMap = map;
                    }
                }
            }
            if (blocksMap == null) {
                return result;
            }
            for (Map.Entry<?, ?> mapEntry : blocksMap.entrySet()) {
                Object keyObj = mapEntry.getKey();
                Object info = mapEntry.getValue();
                if (!(keyObj instanceof BlockPos localPos) || info == null) {
                    continue;
                }
                BlockState blockState = extractBlockStateFromInfo(info);
                if (blockState != null && blockState.getBlock() instanceof TrainBoilerBlock) {
                    result.put(localPos, blockState);
                }
            }
        } catch (Throwable ignored) {
        }
        return result;
    }

    private static BlockState extractBlockStateFromInfo(Object info) {
        if (info == null) return null;
        if (info instanceof StructureTemplate.StructureBlockInfo blockInfo) {
            return blockInfo.state();
        }
        try {
            Method stateMethod = findMethod(info.getClass(), "state");
            if (stateMethod == null) {
                stateMethod = findMethod(info.getClass(), "getState");
            }
            if (stateMethod != null) {
                Object res = stateMethod.invoke(info);
                if (res instanceof BlockState bs) {
                    return bs;
                }
            }
            Field stateField = findField(info.getClass(), "state");
            if (stateField != null) {
                Object res = stateField.get(info);
                if (res instanceof BlockState bs) {
                    return bs;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static Vec3 toContraptionWorldPos(Entity contraptionEntity, BlockPos localPos) {
        try {
            Method toGlobalVec = findMethod(contraptionEntity.getClass(), "toGlobalVector", Vec3.class, float.class);
            if (toGlobalVec != null) {
                Vec3 localCenter = new Vec3(localPos.getX() + 0.5, localPos.getY() + 0.5, localPos.getZ() + 0.5);
                Object globalObj = toGlobalVec.invoke(contraptionEntity, localCenter, 1.0F);
                if (globalObj instanceof Vec3 globalVec) {
                    return globalVec;
                }
            }
        } catch (Throwable ignored) {
        }
        return contraptionEntity.position().add(localPos.getX() + 0.5, localPos.getY() + 0.5, localPos.getZ() + 0.5);
    }

    public static void handleServerBoilerInteract(ServerPlayer player, int contraptionEntityId,
                                                  BlockPos localPos, boolean feedHeldFuel) {
        ServerLevel level = player.serverLevel();
        Entity contraptionEntity = level.getEntity(contraptionEntityId);
        Class<? extends Entity> clazz = getContraptionEntityClass();
        if (contraptionEntity == null || !contraptionEntity.isAlive()
                || clazz == null || !clazz.isInstance(contraptionEntity)) {
            return;
        }

        Map<BlockPos, BlockState> boilerBlocks = extractContraptionBoilerBlocks(contraptionEntity);
        BlockState blockState = boilerBlocks.get(localPos);
        if (blockState == null || !(blockState.getBlock() instanceof TrainBoilerBlock)) {
            return;
        }

        Vec3 targetWorldPos = toContraptionWorldPos(contraptionEntity, localPos);
        if (player.distanceToSqr(targetWorldPos) > 64.0) {
            return;
        }

        Direction facing = blockState.hasProperty(TrainBoilerBlock.FACING)
                ? blockState.getValue(TrainBoilerBlock.FACING)
                : Direction.NORTH;
        ContraptionBoilerRuntime rt = getOrCreateRuntime(contraptionEntity, BlockPos.containing(targetWorldPos), facing);

        if (feedHeldFuel) {
            ItemStack mainHand = player.getMainHandItem();
            ItemStack offHand = player.getOffhandItem();
            ItemStack fuelStack = ItemStack.EMPTY;

            if (TrainBoilerBlockEntity.getFuelValue(mainHand) > 0.0) {
                fuelStack = mainHand;
            } else if (TrainBoilerBlockEntity.getFuelValue(offHand) > 0.0) {
                fuelStack = offHand;
            }

            double fuelVal = TrainBoilerBlockEntity.getFuelValue(fuelStack);
            if (fuelVal > 0.0) {
                if (rt.fuelPercent >= 100.0) {
                    player.displayClientMessage(
                            Component.translatable("message.deadrailscore.boiler_full")
                                    .withStyle(ChatFormatting.RED),
                            true);
                    return;
                }
                int added = 0;
                while (!fuelStack.isEmpty() && rt.fuelPercent < 100.0) {
                    rt.fuelPercent = Math.min(100.0, rt.fuelPercent + fuelVal);
                    if (!player.getAbilities().instabuild) {
                        fuelStack.shrink(1);
                    }
                    added++;
                }
                if (added > 0) {
                    level.playSound(null, BlockPos.containing(targetWorldPos),
                            SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 1.05f);
                    player.displayClientMessage(
                            Component.literal(String.format("Boiler Fuel: %.0f%%", rt.fuelPercent))
                                    .withStyle(ChatFormatting.GOLD),
                            true);

                    double distanceKm = Math.min(DeadRailsConfig.GOAL_KM.get(),
                            Math.abs(player.getZ()) / DeadRailsConfig.BLOCKS_PER_KM.get());
                    NetworkHandler.sendToPlayer(
                            new SyncTrainHudS2CPacket(true, rt.fuelPercent, rt.speedKmh, distanceKm, rt.throttleOn),
                            player);
                    trySaveContraptionBoilerNbt(contraptionEntity, rt);
                    return;
                }
            }
        }

        // Bật / Tắt Throttle (chỉ cho phép bật khi có nhiên liệu)
        if (!rt.throttleOn && rt.fuelPercent <= 0.0) {
            player.displayClientMessage(
                    Component.translatable("message.deadrailscore.boiler_no_fuel")
                            .withStyle(ChatFormatting.RED),
                    true);
            rt.throttleOn = false;
        } else {
            rt.throttleOn = !rt.throttleOn;
            level.playSound(null, BlockPos.containing(targetWorldPos), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.8f,
                    rt.throttleOn ? 1.15f : 0.85f);
            player.displayClientMessage(
                    Component.translatable(rt.throttleOn
                                    ? "message.deadrailscore.boiler_throttle_on"
                                    : "message.deadrailscore.boiler_throttle_off")
                            .withStyle(rt.throttleOn ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                    true);
        }

        double distanceKm = Math.min(DeadRailsConfig.GOAL_KM.get(),
                Math.abs(player.getZ()) / DeadRailsConfig.BLOCKS_PER_KM.get());
        NetworkHandler.sendToPlayer(
                new SyncTrainHudS2CPacket(true, rt.fuelPercent, rt.speedKmh, distanceKm, rt.throttleOn),
                player);
        trySaveContraptionBoilerNbt(contraptionEntity, rt);
    }

    @SubscribeEvent
    public static void onServerLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        if (!isCreateLoaded()) {
            return;
        }

        // Dọn dẹp định kỳ mỗi 100 tick các contraption không còn tồn tại trong dimension này
        if (level.getGameTime() % 100 == 0) {
            ResourceKey<Level> dim = level.dimension();
            CONTRAPTION_BOILERS.keySet().removeIf(key ->
                    key.dimension().equals(dim) && level.getEntity(key.entityUuid()) == null);
        }

        tickMovingContraptionBoilers(level, BlockPos.ZERO, Direction.NORTH, DeadRailsConfig.MAX_TRAIN_SPEED_KMH.get());
    }

    public static void tickMovingContraptionBoilers(ServerLevel level, BlockPos fallbackPos,
                                                    Direction fallbackFacing, double maxSpeedKmh) {
        Class<? extends Entity> clazz = getContraptionEntityClass();
        if (clazz == null) {
            return;
        }

        double blocksPerKm = DeadRailsConfig.BLOCKS_PER_KM.get();
        double goalKm = DeadRailsConfig.GOAL_KM.get();

        List<Entity> contraptions = new ArrayList<>();
        if (fallbackPos.equals(BlockPos.ZERO)) {
            for (Entity e : level.getAllEntities()) {
                if (clazz.isInstance(e) && e.isAlive()) {
                    contraptions.add(e);
                }
            }
        } else {
            AABB searchArea = new AABB(fallbackPos).inflate(32.0);
            contraptions.addAll(level.getEntitiesOfClass(clazz, searchArea, Entity::isAlive));
        }

        for (Entity contraptionEntity : contraptions) {
            Map<BlockPos, BlockState> boilerBlocks = extractContraptionBoilerBlocks(contraptionEntity);
            if (boilerBlocks.isEmpty()) {
                continue;
            }

            Direction facing = fallbackFacing;
            for (BlockState bs : boilerBlocks.values()) {
                if (bs.hasProperty(TrainBoilerBlock.FACING)) {
                    facing = bs.getValue(TrainBoilerBlock.FACING);
                    break;
                }
            }

            ContraptionBoilerRuntime rt = getOrCreateRuntime(contraptionEntity, contraptionEntity.blockPosition(), facing);

            // 1. Hút vật phẩm nhiên liệu rơi gần Boiler mỗi 4 tick
            if (level.getGameTime() % 4 == 0 && rt.fuelPercent < 100.0) {
                AABB intakeBox = contraptionEntity.getBoundingBox().inflate(1.25);
                List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, intakeBox);
                for (ItemEntity itemEntity : items) {
                    if (!itemEntity.isAlive()) continue;
                    double fuelPerItem = TrainBoilerBlockEntity.getFuelValue(itemEntity.getItem());
                    if (fuelPerItem <= 0.0) continue;

                    ItemStack stack = itemEntity.getItem();
                    while (!stack.isEmpty() && rt.fuelPercent < 100.0) {
                        rt.fuelPercent = Math.min(100.0, rt.fuelPercent + fuelPerItem);
                        stack.shrink(1);
                    }
                    if (stack.isEmpty()) {
                        itemEntity.discard();
                    } else {
                        itemEntity.setItem(stack);
                    }
                    level.playSound(null, contraptionEntity.blockPosition(),
                            SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.75f, 1.0f);
                }
            }

            // 2. Đốt nhiên liệu & cập nhật trạng thái hoạt động
            boolean active = rt.throttleOn && rt.fuelPercent > 0.0;
            if (active) {
                rt.fuelPercent = Math.max(0.0, rt.fuelPercent - 0.025);
                if (rt.fuelPercent <= 0.0) {
                    rt.throttleOn = false;
                    active = false;
                }
            } else {
                rt.throttleOn = false;
            }

            // 3. Ưu tiên điều khiển Tàu ray Create; fallback sang setDeltaMovement cho contraption thường
            boolean handledAsCreateTrain = handleCreateTrainPropulsion(contraptionEntity, rt, active, maxSpeedKmh);
            if (!handledAsCreateTrain) {
                Vec3 vel = contraptionEntity.getDeltaMovement();
                double actualVelocity = vel.horizontalDistance();
                if (actualVelocity < 0.001) {
                    actualVelocity = 0.0;
                }
                rt.speedKmh = Math.min(maxSpeedKmh, actualVelocity * 72.0);

                Vec3 forward = new Vec3(facing.getStepX(), 0.0, facing.getStepZ());
                if (forward.lengthSqr() >= 1.0E-4) {
                    forward = forward.normalize();
                    if (active) {
                        double maxBlocksPerTick = (maxSpeedKmh / 72.0);
                        double currentForwardSpeed = vel.x * forward.x + vel.z * forward.z;
                        if (currentForwardSpeed < maxBlocksPerTick) {
                            contraptionEntity.setDeltaMovement(vel.add(forward.scale(0.015)));
                            contraptionEntity.hasImpulse = true;
                        }
                    } else if (vel.horizontalDistance() > 0.0) {
                        Vec3 newVel = vel.multiply(0.88, 1.0, 0.88);
                        if (newVel.horizontalDistance() < 0.001) {
                            newVel = new Vec3(0.0, newVel.y, 0.0);
                        }
                        contraptionEntity.setDeltaMovement(newVel);
                        contraptionEntity.hasImpulse = true;
                    }
                }
            }

            // 4. Đồng bộ Train HUD cho người chơi ở gần (và ẩn HUD khi đi ra xa)
            if (level.getGameTime() % 5 == 0) {
                for (ServerPlayer player : level.players()) {
                    double distSq = player.distanceToSqr(contraptionEntity);
                    if (distSq <= 144.0) {
                        double distanceKm = Math.min(goalKm, Math.abs(player.getZ()) / blocksPerKm);
                        NetworkHandler.sendToPlayer(
                                new SyncTrainHudS2CPacket(true, rt.fuelPercent, rt.speedKmh, distanceKm, rt.throttleOn),
                                player);
                    } else if (distSq <= 256.0) {
                        NetworkHandler.sendToPlayer(
                                new SyncTrainHudS2CPacket(false, 0.0, 0.0, 0.0, false),
                                player);
                    }
                }
            }

            trySaveContraptionBoilerNbt(contraptionEntity, rt);
        }
    }

    private static boolean handleCreateTrainPropulsion(Entity contraptionEntity, ContraptionBoilerRuntime rt,
                                                       boolean active, double maxSpeedKmh) {
        try {
            Method getCarriage = findMethod(contraptionEntity.getClass(), "getCarriage");
            if (getCarriage == null) return false;

            Object carriage = getCarriage.invoke(contraptionEntity);
            if (carriage == null) return false;

            Field trainField = findField(carriage.getClass(), "train");
            if (trainField == null) return false;
            Object train = trainField.get(carriage);
            if (train == null) return false;

            Field fuelField = findField(train.getClass(), "fuelTicks");
            Field speedField = findField(train.getClass(), "speed");
            Field targetSpeedField = findField(train.getClass(), "targetSpeed");
            Field throttleField = findField(train.getClass(), "throttle");

           if (!active) {
                if (fuelField != null) fuelField.setInt(train, 0);
                if (speedField != null) speedField.setDouble(train, 0.0);
                if (targetSpeedField != null) targetSpeedField.setDouble(train, 0.0);
                if (throttleField != null) throttleField.setDouble(train, 0.0);
                rt.speedKmh = 0.0;
            } else {
                if (fuelField != null) fuelField.setInt(train, 200);
                if (throttleField != null && throttleField.getDouble(train) <= 0.0) {
                    throttleField.setDouble(train, 1.0);
                }
                if (speedField != null) {
                    double trainBlocksPerTick = Math.abs(speedField.getDouble(train));
                    rt.speedKmh = Math.min(maxSpeedKmh, trainBlocksPerTick * 72.0);
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void tryLoadContraptionBoilerNbt(Entity contraptionEntity, ContraptionBoilerRuntime rt) {
        try {
            Method getContraption = findMethod(contraptionEntity.getClass(), "getContraption");
            if (getContraption == null) return;
            Object contraption = getContraption.invoke(contraptionEntity);
            if (contraption == null) return;
            for (Field f : contraption.getClass().getFields()) {
                if (CompoundTag.class.isAssignableFrom(f.getType())) {
                    Object tagObj = f.get(contraption);
                    if (tagObj instanceof CompoundTag tag) {
                        if (tag.contains("DeadRailsBoilerFuel")) {
                            rt.fuelPercent = tag.getDouble("DeadRailsBoilerFuel");
                        }
                        if (tag.contains("DeadRailsBoilerThrottle")) {
                            rt.throttleOn = tag.getBoolean("DeadRailsBoilerThrottle");
                        }
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void trySaveContraptionBoilerNbt(Entity contraptionEntity, ContraptionBoilerRuntime rt) {
        try {
            Method getContraption = findMethod(contraptionEntity.getClass(), "getContraption");
            if (getContraption == null) return;
            Object contraption = getContraption.invoke(contraptionEntity);
            if (contraption == null) return;
            for (Field f : contraption.getClass().getFields()) {
                if (CompoundTag.class.isAssignableFrom(f.getType())) {
                    Object tagObj = f.get(contraption);
                    if (tagObj instanceof CompoundTag tag) {
                        tag.putDouble("DeadRailsBoilerFuel", rt.fuelPercent);
                        tag.putBoolean("DeadRailsBoilerThrottle", rt.throttleOn);
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void tickBoilerContraptionDrive(ServerLevel level, BlockPos boilerPos, Direction facing,
                                                  double speedKmh, double maxSpeedKmh, boolean active) {
        tickMovingContraptionBoilers(level, boilerPos, facing, maxSpeedKmh);
    }

    public static List<BlockPos> getContraptionFeedPositions(ServerLevel level, BlockPos boilerPos, double radius) {
        List<BlockPos> positions = new ArrayList<>();
        positions.add(boilerPos);
        for (Entity entity : findNearbyContraptions(level, boilerPos, radius)) {
            positions.add(entity.blockPosition());
        }
        return positions;
    }

    public static ContraptionBoilerRuntime getRuntimeForPosition(Level level, BlockPos pos) {
        ResourceKey<Level> dim = level.dimension();
        for (Entity entity : findNearbyContraptions(level, pos, 24.0)) {
            ContraptionBoilerRuntime rt = CONTRAPTION_BOILERS.get(new ContraptionKey(dim, entity.getUUID()));
            if (rt != null) {
                return rt;
            }
        }
        return null;
    }
}