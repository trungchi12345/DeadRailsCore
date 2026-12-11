package com.deadrailscore.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlayerEconomyCapability {
    public static final Capability<PlayerEconomyCapability> INSTANCE =
            CapabilityManager.get(new CapabilityToken<>() {});
    public static final ResourceLocation ID = new ResourceLocation("deadrailscore", "economy");

    private int balance = 0;

    public int getBalance() {
        return balance;
    }

    public void setBalance(int balance) {
        this.balance = Math.max(0, balance);
    }

    public void addBalance(int amount) {
        if (amount > 0) {
            this.balance = Math.max(0, this.balance + amount);
        }
    }

    public boolean spendBalance(int amount) {
        if (amount <= 0) return true;
        if (this.balance >= amount) {
            this.balance -= amount;
            return true;
        }
        return false;
    }

    public void copyFrom(PlayerEconomyCapability other) {
        this.balance = other.balance;
    }

    public void saveNBTData(CompoundTag nbt) {
        nbt.putInt("Balance", balance);
    }

    public void loadNBTData(CompoundTag nbt) {
        balance = Math.max(0, nbt.getInt("Balance"));
    }

    public static class Provider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
        private final PlayerEconomyCapability capability = new PlayerEconomyCapability();
        private final LazyOptional<PlayerEconomyCapability> optional = LazyOptional.of(() -> capability);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return cap == INSTANCE ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            CompoundTag nbt = new CompoundTag();
            capability.saveNBTData(nbt);
            return nbt;
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            capability.loadNBTData(nbt);
        }
    }
}
