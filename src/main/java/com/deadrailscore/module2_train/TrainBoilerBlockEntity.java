package com.deadrailscore.module2_train;

import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.module3_economy.CorpseItem;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.network.SyncTrainHudS2CPacket;
import com.deadrailscore.registry.ModBlockEntities;
import com.deadrailscore.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class TrainBoilerBlockEntity extends BlockEntity {
    private double fuelPercent = 0.0;
    private double speedKmh = 0.0;
    private boolean throttleOn = false;

    public TrainBoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRAIN_BOILER.get(), pos, state);
    }

    public double getFuelPercent() {
        return fuelPercent;
    }

    public double getSpeedKmh() {
        return speedKmh;
    }

    public boolean isThrottleOn() {
        return throttleOn;
    }

    public boolean addFuelPercent(double amount) {
        if (amount <= 0.0 || this.fuelPercent >= 100.0) {
            return false;
        }
        this.fuelPercent = Math.min(100.0, this.fuelPercent + amount);
        setChanged();
        return true;
    }

    public boolean toggleThrottle() {
        this.throttleOn = !this.throttleOn;
        setChanged();
        if (level != null) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
        return this.throttleOn;
    }

    public int getRedstoneOutput() {
        if (!throttleOn || fuelPercent <= 0.0) return 0;
        return Math.max(1, (int) Math.round((fuelPercent / 100.0) * 15.0));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TrainBoilerBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        // 1. Physical fuel feeding every 4 ticks
        if (level.getGameTime() % 4 == 0) {
            AABB intakeBox = new AABB(pos).inflate(0.45);
            List<ItemEntity> items = serverLevel.getEntitiesOfClass(ItemEntity.class, intakeBox);
            for (ItemEntity itemEntity : items) {
                if (!itemEntity.isAlive()) continue;
                double fuelPerItem = getFuelValue(itemEntity.getItem());
                if (fuelPerItem <= 0.0 || be.fuelPercent >= 100.0) continue;

                ItemStack stack = itemEntity.getItem();
                while (!stack.isEmpty() && be.fuelPercent < 100.0) {
                    be.fuelPercent = Math.min(100.0, be.fuelPercent + fuelPerItem);
                    stack.shrink(1);
                }

                if (stack.isEmpty()) {
                    itemEntity.discard();
                } else {
                    itemEntity.setItem(stack);
                }

                be.setChanged();
                serverLevel.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 1.0f);
                serverLevel.sendParticles(ParticleTypes.FLAME,
                        pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                        10, 0.25, 0.2, 0.25, 0.03);
            }
        }

        // 2. Static block on ground: consume fuel if throttle is ON, speed remains 0.0 km/h
        boolean active = be.throttleOn && be.fuelPercent > 0.0;
        if (active) {
            be.fuelPercent = Math.max(0.0, be.fuelPercent - 0.025);
            if (be.fuelPercent <= 0.0) {
                be.throttleOn = false;
                active = false;
            }
        }
        be.speedKmh = 0.0;

        boolean shouldBeLit = active;
        if (state.getValue(TrainBoilerBlock.LIT) != shouldBeLit) {
            serverLevel.setBlock(pos, state.setValue(TrainBoilerBlock.LIT, shouldBeLit), 3);
            serverLevel.updateNeighborsAt(pos, state.getBlock());
        }

        // 3. Sync HUD to nearby players every 5 ticks (and hide when leaving)
        if (level.getGameTime() % 5 == 0) {
            double blocksPerKm = DeadRailsConfig.BLOCKS_PER_KM.get();
            double goalKm = DeadRailsConfig.GOAL_KM.get();
            for (ServerPlayer player : serverLevel.players()) {
                double distSq = player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                if (distSq <= 64.0) {
                    double distanceKm = Math.min(goalKm, Math.abs(player.getZ()) / blocksPerKm);
                    NetworkHandler.sendToPlayer(
                            new SyncTrainHudS2CPacket(true, be.fuelPercent, 0.0, distanceKm, be.throttleOn),
                            player);
                } else if (distSq <= 100.0) {
                    NetworkHandler.sendToPlayer(
                            new SyncTrainHudS2CPacket(false, 0.0, 0.0, 0.0, false),
                            player);
                }
            }
        }
    }

    public static double getFuelValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0;
        }
        if (stack.getItem() instanceof CorpseItem corpse) {
            return corpse.getFuelValue(stack);
        }
        if (stack.is(ModItems.NEWSPAPER.get())) {
            return DeadRailsConfig.FUEL_NEWSPAPER.get();
        }
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(ItemTags.COALS)) {
            return DeadRailsConfig.FUEL_COAL.get();
        }
        if (stack.is(ModItems.WOODEN_PLANK.get()) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.LOGS)) {
            return DeadRailsConfig.FUEL_WOOD.get();
        }
        return 0.0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("FuelPercent", fuelPercent);
        tag.putDouble("SpeedKmh", speedKmh);
        tag.putBoolean("ThrottleOn", throttleOn);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fuelPercent = tag.getDouble("FuelPercent");
        speedKmh = tag.getDouble("SpeedKmh");
        throttleOn = tag.getBoolean("ThrottleOn");
    }

    public void setRuntimeState(double fuelPercent, double speedKmh, boolean throttleOn) {
        this.fuelPercent = Math.max(0.0, Math.min(100.0, fuelPercent));
        this.speedKmh = Math.max(0.0, speedKmh);
        this.throttleOn = throttleOn;
        setChanged();
    }
}