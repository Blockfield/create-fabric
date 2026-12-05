package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.api.schematic.nbt.PartialSafeNBT;
import com.simibubi.create.api.schematic.requirement.SpecialBlockEntityItemRequirement;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.decoration.copycat.CopycatMaterialStorage;
import com.simibubi.create.content.decoration.copycat.ICopycatBlockEntity;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

public class CopycatFluidPipeBlockEntity extends FluidPipeBlockEntity
        implements ICopycatBlockEntity, SpecialBlockEntityItemRequirement, PartialSafeNBT {

    public record RenderData(@Nullable Object pipeData, BlockState material) {}

    private final CopycatMaterialStorage storage = new CopycatMaterialStorage();

    public CopycatFluidPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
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
    }

    @Override
    public boolean cycleMaterial() {
        return storage.cycleMaterial(this);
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
        super.transform(be, transform);
        storage.transform(this, transform);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        storage.read(this, tag, registries, clientPacket);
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
    @Nullable
    public Object getRenderData() {
        return new RenderData(super.getRenderData(), storage.getMaterial());
    }
}
