package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.api.schematic.nbt.PartialSafeNBT;
import com.simibubi.create.api.schematic.requirement.SpecialBlockEntityItemRequirement;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.decoration.copycat.CopycatMaterialStorage;
import com.simibubi.create.content.decoration.copycat.ICopycatBlockEntity;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.fabricmc.fabric.api.blockview.v2.RenderDataBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CopycatSlidingDoorBlockEntity extends SlidingDoorBlockEntity
        implements ICopycatBlockEntity,
                SpecialBlockEntityItemRequirement,
                TransformableBlockEntity,
                PartialSafeNBT,
                RenderDataBlockEntity {

    private final CopycatMaterialStorage storage = new CopycatMaterialStorage();

    public CopycatSlidingDoorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public BlockState getMaterial() {
        return storage.getMaterial();
    }

    @Override
    public boolean hasCustomMaterial() {
        return storage.hasCustomMaterial();
    }

    @Override
    public void setMaterial(BlockState material) {
        storage.setMaterial(this, material);
        if (hasLevel()) {
            BlockPos above = worldPosition.above();
            BlockState aboveState = level.getBlockState(above);
            level.sendBlockUpdated(above, aboveState, aboveState, 16);
        }
    }

    @Override
    public boolean cycleMaterial() {
        boolean changed = storage.cycleMaterial(this);
        if (changed && hasLevel()) {
            BlockPos above = worldPosition.above();
            BlockState aboveState = level.getBlockState(above);
            level.sendBlockUpdated(above, aboveState, aboveState, 16);
        }
        return changed;
    }

    @Override
    public ItemStack getConsumedItem() {
        return storage.getConsumedItem();
    }

    @Override
    public void setConsumedItem(ItemStack stack) {
        storage.setConsumedItem(this, stack);
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state) {
        return storage.getRequiredItems();
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        storage.transform(this, transform);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        storage.read(this, tag, registries, clientPacket);
        if (clientPacket && hasLevel()) {
            BlockPos above = worldPosition.above();
            BlockState aboveState = level.getBlockState(above);
            level.sendBlockUpdated(above, aboveState, aboveState, 16);
        }
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        storage.write(tag, registries, true);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        storage.write(tag, registries, false);
    }

    @Override
    public BlockState getRenderData() {
        return storage.getMaterial();
    }
}
