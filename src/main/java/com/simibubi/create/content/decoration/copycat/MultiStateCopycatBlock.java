package com.simibubi.create.content.decoration.copycat;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.utility.AdventureUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public abstract class MultiStateCopycatBlock extends WaterloggedCopycatBlock {

    public MultiStateCopycatBlock(Properties properties) {
        super(properties);
    }

    /** Returns an ordered map of active slot names to their pixel-space geometry parts. */
    public abstract Map<String, List<CopycatPart>> getPartMap(BlockState state);

    /** Default slot used when offhand-placing a fresh block. */
    public String getDefaultSlot(BlockState state) {
        Map<String, List<CopycatPart>> map = getPartMap(state);
        return map.isEmpty() ? "main" : map.keySet().iterator().next();
    }

    public String getSlotAt(BlockState state, BlockPos pos, Vec3 hitLocation, Direction face) {
        Map<String, List<CopycatPart>> map = getPartMap(state);
        if (map.size() == 1) return map.keySet().iterator().next();

        // Nudge slightly into the clicked face to disambiguate shared boundaries
        double px = (hitLocation.x - pos.getX() - face.getStepX() * 0.002) * 16.0;
        double py = (hitLocation.y - pos.getY() - face.getStepY() * 0.002) * 16.0;
        double pz = (hitLocation.z - pos.getZ() - face.getStepZ() * 0.002) * 16.0;

        String bestSlot = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Map.Entry<String, List<CopycatPart>> entry : map.entrySet()) {
            for (CopycatPart p : entry.getValue()) {
                double dx = clampDist(px, p.minX(), p.maxX());
                double dy = clampDist(py, p.minY(), p.maxY());
                double dz = clampDist(pz, p.minZ(), p.maxZ());
                double d2 = dx * dx + dy * dy + dz * dz;
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    bestSlot = entry.getKey();
                    if (d2 == 0.0) return bestSlot;
                }
            }
        }
        return bestSlot != null ? bestSlot : getDefaultSlot(state);
    }

    private static double clampDist(double v, double min, double max) {
        if (v < min) return min - v;
        if (v > max) return v - max;
        return 0.0;
    }

    @Override
    public BlockEntityType<? extends CopycatBlockEntity> getBlockEntityType() {
        return AllBlockEntityTypes.MULTI_STATE_COPYCAT.get();
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Shapes.empty();
        for (List<CopycatPart> parts : getPartMap(state).values()) {
            shape = Shapes.or(shape, CopycatPart.toVoxelShape(parts));
        }
        return shape;
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult) {
        if (player == null || AdventureUtil.isAdventure(player))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        Direction face = hitResult.getDirection();
        BlockState materialIn = getAcceptedBlockState(level, pos, stack, face);
        if (materialIn != null)
            materialIn = prepareMaterial(level, pos, state, player, hand, hitResult, materialIn);
        if (materialIn == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (!(level.getBlockEntity(pos) instanceof MultiStateCopycatBlockEntity mbe))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        String slot = getSlotAt(state, pos, hitResult.getLocation(), face);
        BlockState existing = mbe.getSlotMaterial(slot);
        if (existing.is(materialIn.getBlock())) {
            if (!mbe.cycleSlotMaterial(slot))
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            level.playSound(
                    null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .75f, .95f);
            return ItemInteractionResult.SUCCESS;
        }
        if (mbe.hasCustomMaterial(slot))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        mbe.setSlotMaterial(slot, materialIn, stack);
        level.playSound(
                null, pos, materialIn.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, .75f);

        if (player.isCreative()) return ItemInteractionResult.SUCCESS;

        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, ItemStack.EMPTY);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof MultiStateCopycatBlockEntity mbe))
            return InteractionResult.PASS;

        String slot = getSlotAt(state, pos, context.getClickLocation(), context.getClickedFace());
        if (!mbe.hasCustomMaterial(slot)) return InteractionResult.PASS;

        ItemStack consumed = mbe.getSlotConsumedItem(slot);
        Player player = context.getPlayer();
        if (player != null && !player.isCreative() && !consumed.isEmpty())
            player.getInventory().placeItemBackInInventory(consumed);
        level.levelEvent(2001, pos, Block.getId(state));
        mbe.setSlotMaterial(slot, AllBlocks.COPYCAT_BASE.getDefaultState(), ItemStack.EMPTY);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer == null) return;
        ItemStack offhandItem = placer.getItemInHand(InteractionHand.OFF_HAND);
        BlockState appliedState =
                getAcceptedBlockState(
                        level, pos, offhandItem, Direction.orderedByNearest(placer)[0]);
        if (appliedState == null) return;
        if (!(level.getBlockEntity(pos) instanceof MultiStateCopycatBlockEntity mbe)) return;

        String slot = getDefaultSlot(state);
        if (mbe.hasCustomMaterial(slot)) return;

        mbe.setSlotMaterial(slot, appliedState, offhandItem);
        if (placer instanceof Player player && player.isCreative()) return;
        offhandItem.shrink(1);
        if (offhandItem.isEmpty()) placer.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    }

    @Override
    public void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.hasBlockEntity() || state.getBlock() == newState.getBlock()) return;
        if (!isMoving && level.getBlockEntity(pos) instanceof MultiStateCopycatBlockEntity mbe) {
            for (ItemStack item : mbe.getAllConsumedItems()) {
                Block.popResource(level, pos, item);
            }
        }
        level.removeBlockEntity(pos);
    }

    @Override
    public BlockState playerWillDestroy(
            Level level, BlockPos pos, BlockState state, Player player) {
        super.playerWillDestroy(level, pos, state, player);
        if (player.isCreative()
                && level.getBlockEntity(pos) instanceof MultiStateCopycatBlockEntity mbe) {
            mbe.clearAllConsumedItems();
        }
        return state;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MultiStateCopycatBlockEntity mbe)
            return mbe.getMaxLightEmission();
        return super.getLightEmission(state, level, pos);
    }

    @Override
    public ItemStack getPickedStack(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            @Nullable Player player,
            @Nullable HitResult result) {
        if (player != null && player.isShiftKeyDown()) return new ItemStack(this);
        if (result instanceof BlockHitResult bhr
                && level.getBlockEntity(pos) instanceof MultiStateCopycatBlockEntity mbe) {
            String slot = getSlotAt(state, pos, bhr.getLocation(), bhr.getDirection());
            BlockState mat = mbe.getSlotMaterial(slot);
            if (AllBlocks.COPYCAT_BASE.has(mat)) return new ItemStack(this);
            return level instanceof LevelReader reader
                    ? mat.getBlock().getCloneItemStack(reader, pos, mat)
                    : new ItemStack(mat.getBlock());
        }
        return super.getPickedStack(state, level, pos, player, result);
    }
}
