package com.simibubi.create.content.decoration.copycat;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.redstone.RoseQuartzLampBlock;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement.ItemUseType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MultiStateCopycatBlockEntity extends CopycatBlockEntity {

    public record MaterialSlot(BlockState material, ItemStack consumedItem) {
        public static final MaterialSlot EMPTY =
                new MaterialSlot(AllBlocks.COPYCAT_BASE.getDefaultState(), ItemStack.EMPTY);

        public boolean hasCustomMaterial() {
            return !AllBlocks.COPYCAT_BASE.has(material);
        }
    }

    public record RenderData(Map<String, BlockState> materials, BlockState primary) {
        public BlockState getMaterial(String slot) {
            BlockState state = materials.get(slot);
            return state == null ? AllBlocks.COPYCAT_BASE.getDefaultState() : state;
        }
    }

    private final Map<String, MaterialSlot> slots = new LinkedHashMap<>();

    public MultiStateCopycatBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public BlockState getSlotMaterial(String slot) {
        MaterialSlot entry = slots.get(slot);
        return entry == null ? AllBlocks.COPYCAT_BASE.getDefaultState() : entry.material();
    }

    public ItemStack getSlotConsumedItem(String slot) {
        MaterialSlot entry = slots.get(slot);
        return entry == null ? ItemStack.EMPTY : entry.consumedItem();
    }

    public boolean hasCustomMaterial(String slot) {
        MaterialSlot entry = slots.get(slot);
        return entry != null && entry.hasCustomMaterial();
    }

    public Collection<ItemStack> getAllConsumedItems() {
        List<ItemStack> items = new ArrayList<>();
        for (MaterialSlot entry : slots.values()) {
            if (!entry.consumedItem().isEmpty()) items.add(entry.consumedItem());
        }
        return items;
    }

    public void clearAllConsumedItems() {
        for (Map.Entry<String, MaterialSlot> entry : slots.entrySet()) {
            entry.setValue(new MaterialSlot(entry.getValue().material(), ItemStack.EMPTY));
        }
        consumedItem = ItemStack.EMPTY;
        setChanged();
    }

    public int getMaxLightEmission() {
        int max = 0;
        for (MaterialSlot entry : slots.values()) {
            max = Math.max(max, entry.material().getLightEmission());
        }
        return max;
    }

    @Override
    public void setMaterial(BlockState blockState) {
        BlockState state = getBlockState();
        if (state != null && state.getBlock() instanceof MultiStateCopycatBlock multi) {
            for (String key : multi.getPartMap(state).keySet()) {
                if (AllBlocks.COPYCAT_BASE.has(blockState)) {
                    slots.remove(key);
                } else {
                    slots.put(key, new MaterialSlot(blockState, consumedItem));
                }
            }
            refreshPrimary();
            if (level != null && !level.isClientSide()) {
                notifyUpdate();
            } else {
                redraw();
            }
            return;
        }
        super.setMaterial(blockState);
    }

    public void setSlotMaterial(String slot, BlockState blockState, ItemStack stack) {
        if (AllBlocks.COPYCAT_BASE.has(blockState)) {
            slots.remove(slot);
        } else {
            slots.put(slot, new MaterialSlot(blockState, stack.copyWithCount(1)));
        }
        refreshPrimary();
        if (level != null && !level.isClientSide()) {
            notifyUpdate();
            return;
        }
        redraw();
    }

    public boolean cycleSlotMaterial(String slot) {
        MaterialSlot current = slots.get(slot);
        if (current == null || !current.hasCustomMaterial()) return false;
        BlockState cycled = cycleState(current.material());
        if (cycled == null) return false;
        slots.put(slot, new MaterialSlot(cycled, current.consumedItem()));
        refreshPrimary();
        if (level != null && !level.isClientSide()) {
            notifyUpdate();
        } else {
            redraw();
        }
        return true;
    }

    private static BlockState cycleState(BlockState mat) {
        if (mat.hasProperty(TrapDoorBlock.HALF)
                && mat.getOptionalValue(TrapDoorBlock.OPEN).orElse(false))
            return mat.cycle(TrapDoorBlock.HALF);
        if (mat.hasProperty(BlockStateProperties.FACING))
            return mat.cycle(BlockStateProperties.FACING);
        if (mat.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            return mat.setValue(
                    BlockStateProperties.HORIZONTAL_FACING,
                    mat.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise());
        if (mat.hasProperty(BlockStateProperties.AXIS)) return mat.cycle(BlockStateProperties.AXIS);
        if (mat.hasProperty(BlockStateProperties.HORIZONTAL_AXIS))
            return mat.cycle(BlockStateProperties.HORIZONTAL_AXIS);
        if (mat.hasProperty(BlockStateProperties.LIT)) return mat.cycle(BlockStateProperties.LIT);
        if (mat.hasProperty(RoseQuartzLampBlock.POWERING))
            return mat.cycle(RoseQuartzLampBlock.POWERING);
        return null;
    }

    private void refreshPrimary() {
        for (MaterialSlot entry : slots.values()) {
            if (entry.hasCustomMaterial()) {
                this.material = entry.material();
                this.consumedItem = entry.consumedItem();
                return;
            }
        }
        this.material = AllBlocks.COPYCAT_BASE.getDefaultState();
        this.consumedItem = ItemStack.EMPTY;
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state) {
        List<ItemStack> required = new ArrayList<>();
        for (MaterialSlot entry : slots.values()) {
            if (!entry.consumedItem().isEmpty()) required.add(entry.consumedItem());
        }
        if (required.isEmpty()) return ItemRequirement.NONE;
        return new ItemRequirement(ItemUseType.CONSUME, required);
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        for (Map.Entry<String, MaterialSlot> entry : slots.entrySet()) {
            MaterialSlot slot = entry.getValue();
            entry.setValue(new MaterialSlot(transform.apply(slot.material()), slot.consumedItem()));
        }
        refreshPrimary();
        notifyUpdate();
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        Map<String, BlockState> prev = snapshotMaterials();
        super.read(tag, registries, clientPacket);
        slots.clear();

        if (tag.contains("Materials")) {
            CompoundTag materialsTag = tag.getCompound("Materials");
            BlockState blockState = getBlockState();
            ICopycatBlock cb =
                    blockState != null && blockState.getBlock() instanceof ICopycatBlock c
                            ? c
                            : null;
            for (String key : materialsTag.getAllKeys()) {
                CompoundTag entryTag = materialsTag.getCompound(key);
                ItemStack stack = ItemStack.parseOptional(registries, entryTag.getCompound("Item"));
                if (!entryTag.contains("Material")) continue;
                BlockState mat =
                        NbtUtils.readBlockState(
                                blockHolderGetter(), entryTag.getCompound("Material"));
                if (mat == null || AllBlocks.COPYCAT_BASE.has(mat)) continue;
                if (!clientPacket && cb != null) {
                    BlockState accepted =
                            cb.getAcceptedBlockState(level, worldPosition, stack, null);
                    if (accepted == null || !mat.is(accepted.getBlock())) continue;
                }
                slots.put(key, new MaterialSlot(mat, stack));
            }
        } else if (hasCustomMaterial()) {
            // Fallback: single-material NBT applied via /setblock or command -> apply to all active
            // slots
            BlockState state = getBlockState();
            if (state != null && state.getBlock() instanceof MultiStateCopycatBlock multi) {
                for (String key : multi.getPartMap(state).keySet()) {
                    slots.put(key, new MaterialSlot(material, consumedItem));
                }
            }
        }

        refreshPrimary();
        if (clientPacket && !prev.equals(snapshotMaterials())) redraw();
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        writeSlots(tag, registries, true);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        writeSlots(tag, registries, false);
    }

    private void writeSlots(CompoundTag tag, HolderLookup.Provider registries, boolean safe) {
        CompoundTag materialsTag = new CompoundTag();
        for (Map.Entry<String, MaterialSlot> entry : slots.entrySet()) {
            MaterialSlot slot = entry.getValue();
            if (!slot.hasCustomMaterial()) continue;
            ItemStack item = slot.consumedItem();
            if (safe && !item.isEmpty()) {
                item =
                        new ItemStack(
                                item.getItemHolder(), item.getCount(), DataComponentPatch.EMPTY);
            }
            CompoundTag entryTag = new CompoundTag();
            entryTag.put("Item", item.saveOptional(registries));
            entryTag.put("Material", NbtUtils.writeBlockState(slot.material()));
            materialsTag.put(entry.getKey(), entryTag);
        }
        tag.put("Materials", materialsTag);
    }

    private Map<String, BlockState> snapshotMaterials() {
        if (slots.isEmpty()) return Collections.emptyMap();
        Map<String, BlockState> copy = new LinkedHashMap<>(slots.size());
        for (Map.Entry<String, MaterialSlot> entry : slots.entrySet()) {
            copy.put(entry.getKey(), entry.getValue().material());
        }
        return Collections.unmodifiableMap(copy);
    }

    @Override
    public Object getRenderData() {
        return new RenderData(snapshotMaterials(), material);
    }
}
