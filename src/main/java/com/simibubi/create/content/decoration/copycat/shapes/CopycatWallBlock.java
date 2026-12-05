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
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CopycatWallBlock extends WallBlock implements IVanillaCopycatBlock {

    private static final CopycatPart POST = CopycatPart.of(4, 0, 4, 12, 16, 12);
    private static final CopycatPart SIDE_LOW_NORTH = CopycatPart.of(5, 0, 0, 11, 14, 8);
    private static final CopycatPart SIDE_TALL_NORTH = CopycatPart.of(5, 0, 0, 11, 16, 8);

    public CopycatWallBlock(Properties properties) {
        super(properties);
    }

    public static List<CopycatPart> getParts(BlockState state) {
        List<CopycatPart> parts = new ArrayList<>(5);
        if (state.getValue(UP)) parts.add(POST);
        addSide(parts, state.getValue(NORTH_WALL), Direction.NORTH);
        addSide(parts, state.getValue(EAST_WALL), Direction.EAST);
        addSide(parts, state.getValue(SOUTH_WALL), Direction.SOUTH);
        addSide(parts, state.getValue(WEST_WALL), Direction.WEST);
        return parts;
    }

    private static void addSide(List<CopycatPart> parts, WallSide side, Direction dir) {
        if (side == WallSide.LOW) parts.add(SIDE_LOW_NORTH.rotateFromNorth(dir));
        else if (side == WallSide.TALL) parts.add(SIDE_TALL_NORTH.rotateFromNorth(dir));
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
