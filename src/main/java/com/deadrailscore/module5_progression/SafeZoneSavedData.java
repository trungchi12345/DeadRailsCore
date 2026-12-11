package com.deadrailscore.module5_progression;

import com.deadrailscore.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/**
 * Persists generated 10km Safe Zone checkpoints and Blood Moon state per world.
 */
public class SafeZoneSavedData extends SavedData {
    private static final String DATA_NAME = "deadrailscore_progression";

    private final Set<Integer> generatedCheckpoints = new HashSet<>();
    private boolean bloodMoonActive = false;
    private long lastEvaluatedDay = -1;

    public static SafeZoneSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                SafeZoneSavedData::load,
                SafeZoneSavedData::new,
                DATA_NAME
        );
    }

    public static SafeZoneSavedData load(CompoundTag tag) {
        SafeZoneSavedData data = new SafeZoneSavedData();
        for (int cp : tag.getIntArray("Checkpoints")) {
            data.generatedCheckpoints.add(cp);
        }
        data.bloodMoonActive = tag.getBoolean("BloodMoon");
        data.lastEvaluatedDay = tag.getLong("LastDay");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("Checkpoints", new IntArrayTag(generatedCheckpoints.stream().mapToInt(Integer::intValue).toArray()));
        tag.putBoolean("BloodMoon", bloodMoonActive);
        tag.putLong("LastDay", lastEvaluatedDay);
        return tag;
    }

    public boolean isBloodMoonActive() {
        return bloodMoonActive;
    }

    public void setBloodMoonActive(boolean active, long day) {
        this.bloodMoonActive = active;
        this.lastEvaluatedDay = day;
        setDirty();
    }

    public long getLastEvaluatedDay() {
        return lastEvaluatedDay;
    }

    public boolean hasCheckpoint(int km) {
        return generatedCheckpoints.contains(km);
    }

    public void generateCheckpoint(ServerLevel level, int km, int centerX, int centerZ) {
        if (generatedCheckpoints.contains(km)) return;
        generatedCheckpoints.add(km);
        setDirty();

        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centerX, centerZ);
        BlockPos origin = new BlockPos(centerX, surfaceY, centerZ);

        // Build 9x9 Safe Zone platform
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                BlockPos floorPos = origin.offset(dx, -1, dz);
                boolean border = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                level.setBlockAndUpdate(floorPos, (border ? Blocks.STONE_BRICKS : Blocks.OAK_PLANKS).defaultBlockState());
                // Clear space above
                for (int dy = 0; dy <= 3; dy++) {
                    level.setBlockAndUpdate(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }

        // Station Merchant & Trading Mat in center
        // 4 Specialized Merchants & Trading Mat in Safe Zone
        level.setBlockAndUpdate(origin, ModBlocks.GENERAL_STORE_MERCHANT.get().defaultBlockState());
        level.setBlockAndUpdate(origin.relative(Direction.EAST), ModBlocks.TRADING_MAT.get().defaultBlockState());
        level.setBlockAndUpdate(origin.offset(-2, 0, -2), ModBlocks.GUNSMITH_MERCHANT.get().defaultBlockState());
        level.setBlockAndUpdate(origin.offset(0, 0, -2), ModBlocks.DOCTOR_MERCHANT.get().defaultBlockState());
        level.setBlockAndUpdate(origin.offset(2, 0, -2), ModBlocks.ENGINEER_MERCHANT.get().defaultBlockState());
        level.setBlockAndUpdate(origin.relative(Direction.EAST), ModBlocks.TRADING_MAT.get().defaultBlockState());

        // Automated Sentry Turrets on corners
        int[][] corners = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] c : corners) {
            level.setBlockAndUpdate(origin.offset(c[0], 0, c[1]), Blocks.STONE_BRICK_WALL.defaultBlockState());
            level.setBlockAndUpdate(origin.offset(c[0], 1, c[1]), ModBlocks.SENTRY_TURRET.get().defaultBlockState());
        }

        // Lighting
        level.setBlockAndUpdate(origin.offset(-2, 0, 0), Blocks.LANTERN.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(2, 0, 0), Blocks.LANTERN.defaultBlockState());

        Component msg = km >= 80
                ? Component.literal("FINAL SAFE ZONE REACHED (80 km)! You survived the Dead Rails!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                : Component.literal("Safe Zone Checkpoint generated at " + km + " km!").withStyle(ChatFormatting.GREEN);
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(msg);
        }
    }
}
