package com.orcasword;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FeedingBasinBlockEntity extends BlockEntity {
    private ItemStack food = ItemStack.EMPTY;

    public FeedingBasinBlockEntity(BlockPos pos, BlockState state) {
        super(OrcaSwordMod.BASIN_BE.get(), pos, state);
    }

    public ItemStack getFood() {
        return food;
    }

    public void setFood(ItemStack stack) {
        this.food = stack;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!food.isEmpty()) {
            tag.put("Food", food.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.food = tag.contains("Food")
                ? ItemStack.parse(registries, tag.getCompound("Food")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
    }
}