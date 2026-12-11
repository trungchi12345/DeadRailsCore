package com.deadrailscore.module1_physics;

import com.deadrailscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class WeldedArmorBlockEntity extends BlockEntity {
    private int durability = 25;
    private boolean materialWood = false;

    public WeldedArmorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WELDED_ARMOR.get(), pos, state);
    }

    public void setDurability(int durability) {
        this.durability = durability;
        setChanged();
    }

    public void setMaterialWood(boolean materialWood) {
        this.materialWood = materialWood;
        setChanged();
    }

    public int getDurability() {
        return durability;
    }

    public boolean isMaterialWood() {
        return materialWood;
    }

    /**
     * @return true if durability reached 0 and the block should break.
     */
    public boolean damage(int amount) {
        this.durability = Math.max(0, this.durability - amount);
        setChanged();
        return this.durability <= 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Durability", durability);
        tag.putBoolean("Wood", materialWood);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        durability = tag.getInt("Durability");
        materialWood = tag.getBoolean("Wood");
    }
}
