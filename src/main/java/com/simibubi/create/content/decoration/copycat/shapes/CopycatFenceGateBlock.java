package com.simibubi.create.content.decoration.copycat.shapes;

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
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CopycatFenceGateBlock extends FenceGateBlock implements IVanillaCopycatBlock {

    public CopycatFenceGateBlock(Properties properties) {
        super(WoodType.OAK, properties);
    }

    public static List<CopycatPart> getParts(BlockState state) {
        Direction facing = state.getValue(FACING);
        boolean open = state.getValue(OPEN);
        double dy = state.getValue(IN_WALL) ? -3.0 : 0.0;

        // Authored for FACING=NORTH (opens toward NORTH z<7)
        List<CopycatPart> parts = new ArrayList<>(6);
        parts.add(CopycatPart.of(0, 5 + dy, 7, 2, 16 + dy, 9));
        parts.add(CopycatPart.of(14, 5 + dy, 7, 16, 16 + dy, 9));
        if (!open) {
            parts.add(CopycatPart.of(2, 6 + dy, 7, 14, 9 + dy, 9));
            parts.add(CopycatPart.of(2, 12 + dy, 7, 14, 15 + dy, 9));
            parts.add(CopycatPart.of(6, 9 + dy, 7, 10, 12 + dy, 9));
        } else {
            // Two swung-open leaves extending toward NORTH (z=1..7)
            parts.add(CopycatPart.of(0, 6 + dy, 1, 2, 9 + dy, 7));
            parts.add(CopycatPart.of(0, 12 + dy, 1, 2, 15 + dy, 7));
            parts.add(CopycatPart.of(0, 9 + dy, 1, 2, 12 + dy, 3));
            parts.add(CopycatPart.of(14, 6 + dy, 1, 16, 9 + dy, 7));
            parts.add(CopycatPart.of(14, 12 + dy, 1, 16, 15 + dy, 7));
            parts.add(CopycatPart.of(14, 9 + dy, 1, 16, 12 + dy, 3));
        }
        return CopycatPart.rotateAllFromNorth(parts, facing);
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
