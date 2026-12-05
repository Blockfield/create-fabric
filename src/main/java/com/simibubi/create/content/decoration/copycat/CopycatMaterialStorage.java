package com.simibubi.create.content.decoration.copycat;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.redstone.RoseQuartzLampBlock;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement.ItemUseType;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Reusable material + consumed-item state holder for copycat block entities that extend another
 * Create base block entity (sliding doors, fluid pipes, kinetic relays).
 */
public final class CopycatMaterialStorage {

    private BlockState material = AllBlocks.COPYCAT_BASE.getDefaultState();
    private ItemStack consumedItem = ItemStack.EMPTY;

    public BlockState getMaterial() {
        return material;
    }

    public boolean hasCustomMaterial() {
        return !AllBlocks.COPYCAT_BASE.has(material);
    }

    public ItemStack getConsumedItem() {
        return consumedItem;
    }

    public void setConsumedItem(SmartBlockEntity owner, ItemStack stack) {
        consumedItem = stack.copyWithCount(1);
        owner.setChanged();
    }

    public void setMaterial(SmartBlockEntity owner, BlockState blockState) {
        material = blockState;
        Level level = owner.getLevel();
        if (level != null && !level.isClientSide()) {
            owner.notifyUpdate();
            return;
        }
        redraw(owner);
    }

    public boolean cycleMaterial(SmartBlockEntity owner) {
        if (material.hasProperty(TrapDoorBlock.HALF)
                && material.getOptionalValue(TrapDoorBlock.OPEN).orElse(false))
            setMaterial(owner, material.cycle(TrapDoorBlock.HALF));
        else if (material.hasProperty(BlockStateProperties.FACING))
            setMaterial(owner, material.cycle(BlockStateProperties.FACING));
        else if (material.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            setMaterial(
                    owner,
                    material.setValue(
                            BlockStateProperties.HORIZONTAL_FACING,
                            material.getValue(BlockStateProperties.HORIZONTAL_FACING)
                                    .getClockWise()));
        else if (material.hasProperty(BlockStateProperties.AXIS))
            setMaterial(owner, material.cycle(BlockStateProperties.AXIS));
        else if (material.hasProperty(BlockStateProperties.HORIZONTAL_AXIS))
            setMaterial(owner, material.cycle(BlockStateProperties.HORIZONTAL_AXIS));
        else if (material.hasProperty(BlockStateProperties.LIT))
            setMaterial(owner, material.cycle(BlockStateProperties.LIT));
        else if (material.hasProperty(RoseQuartzLampBlock.POWERING))
            setMaterial(owner, material.cycle(RoseQuartzLampBlock.POWERING));
        else return false;
        return true;
    }

    public void transform(SmartBlockEntity owner, StructureTransform transform) {
        material = transform.apply(material);
        owner.notifyUpdate();
    }

    public ItemRequirement getRequiredItems() {
        if (consumedItem.isEmpty()) return ItemRequirement.NONE;
        return new ItemRequirement(ItemUseType.CONSUME, consumedItem);
    }

    public void read(
            SmartBlockEntity owner,
            CompoundTag tag,
            HolderLookup.Provider registries,
            boolean clientPacket) {
        consumedItem = ItemStack.parseOptional(registries, tag.getCompound("Item"));
        BlockState prevMaterial = material;
        if (!tag.contains("Material")) {
            consumedItem = ItemStack.EMPTY;
            return;
        }
        material = NbtUtils.readBlockState(owner.blockHolderGetter(), tag.getCompound("Material"));
        if (material != null && !clientPacket) {
            BlockState blockState = owner.getBlockState();
            if (blockState != null && blockState.getBlock() instanceof ICopycatBlock cb) {
                BlockState accepted =
                        cb.getAcceptedBlockState(
                                owner.getLevel(), owner.getBlockPos(), consumedItem, null);
                if (accepted == null || !material.is(accepted.getBlock())) {
                    consumedItem = ItemStack.EMPTY;
                    material = AllBlocks.COPYCAT_BASE.getDefaultState();
                }
            }
        }
        if (clientPacket && prevMaterial != material) redraw(owner);
    }

    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean safe) {
        ItemStack stack = consumedItem;
        if (safe && !stack.isEmpty()) {
            stack =
                    new ItemStack(
                            stack.getItemHolder(), stack.getCount(), DataComponentPatch.EMPTY);
        }
        tag.put("Item", stack.saveOptional(registries));
        tag.put("Material", NbtUtils.writeBlockState(material));
    }

    private static void redraw(SmartBlockEntity owner) {
        if (owner.hasLevel()) {
            Level level = owner.getLevel();
            BlockPos pos = owner.getBlockPos();
            level.sendBlockUpdated(pos, owner.getBlockState(), owner.getBlockState(), 16);
            level.getChunkSource().getLightEngine().checkBlock(pos);
        }
    }
}
