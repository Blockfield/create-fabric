package com.simibubi.create.content.decoration.copycat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public interface ICopycatBlockEntity {

    BlockState getMaterial();

    boolean hasCustomMaterial();

    void setMaterial(BlockState material);

    boolean cycleMaterial();

    ItemStack getConsumedItem();

    void setConsumedItem(ItemStack stack);
}
