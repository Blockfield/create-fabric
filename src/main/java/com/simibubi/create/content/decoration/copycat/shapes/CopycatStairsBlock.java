package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CopycatStairsBlock extends StairBlock implements IVanillaCopycatBlock {

    public CopycatStairsBlock(Properties properties) {
        super(AllBlocks.COPYCAT_BASE.getDefaultState(), properties);
    }

    public static List<CopycatPart> getParts(BlockState state) {
        Direction facing = state.getValue(FACING);
        Half half = state.getValue(HALF);
        StairsShape shape = state.getValue(SHAPE);

        // Authored for FACING=NORTH, HALF=BOTTOM (high step on NORTH z=0..8)
        List<CopycatPart> parts = new ArrayList<>(3);
        parts.add(CopycatPart.of(0, 0, 0, 16, 8, 16));
        switch (shape) {
            case STRAIGHT -> parts.add(CopycatPart.of(0, 8, 0, 16, 16, 8, Direction.DOWN));
            case OUTER_LEFT -> parts.add(CopycatPart.of(0, 8, 0, 8, 16, 8, Direction.DOWN));
            case OUTER_RIGHT -> parts.add(CopycatPart.of(8, 8, 0, 16, 16, 8, Direction.DOWN));
            case INNER_LEFT -> {
                parts.add(CopycatPart.of(0, 8, 0, 16, 16, 8, Direction.DOWN));
                parts.add(CopycatPart.of(0, 8, 8, 8, 16, 16, Direction.DOWN, Direction.NORTH));
            }
            case INNER_RIGHT -> {
                parts.add(CopycatPart.of(0, 8, 0, 16, 16, 8, Direction.DOWN));
                parts.add(CopycatPart.of(8, 8, 8, 16, 16, 16, Direction.DOWN, Direction.NORTH));
            }
        }

        List<CopycatPart> oriented = CopycatPart.rotateAllFromNorth(parts, facing);
        return half == Half.TOP ? CopycatPart.mirrorAllY(oriented) : oriented;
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
        ItemInteractionResult res =
                ICopycatBlock.useItemOnCopycat(
                        this, stack, state, level, pos, player, hand, hitResult);
        if (res.consumesAction()) return res;
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        ICopycatBlock.setPlacedByCopycat(this, level, pos, state, placer, stack);
    }

    @Override
    public void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        ICopycatBlock.onRemoveCopycat(state, level, pos, newState, isMoving);
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public BlockState playerWillDestroy(
            Level level, BlockPos pos, BlockState state, Player player) {
        ICopycatBlock.playerWillDestroyCopycat(level, pos, state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        Half half = state.getValue(HALF);
        if (face == (half == Half.TOP ? Direction.UP : Direction.DOWN)) return true;
        return state.getValue(SHAPE) == StairsShape.STRAIGHT && face == state.getValue(FACING);
    }

    @Override
    @Environment(EnvType.CLIENT)
    public BlockState getAppearance(
            BlockState state,
            BlockAndTintGetter level,
            BlockPos pos,
            Direction side,
            @Nullable BlockState queryState,
            @Nullable BlockPos queryPos) {
        return ICopycatBlock.getAppearanceCopycat(
                this, state, level, pos, side, queryState, queryPos);
    }

    @Override
    public void fallOn(
            Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        ICopycatBlock.fallOnCopycat(level, state, pos, entity, fallDistance);
    }

    @Override
    public float getDestroyProgress(
            BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return ICopycatBlock.getDestroyProgressCopycat(state, player, level, pos);
    }
}
