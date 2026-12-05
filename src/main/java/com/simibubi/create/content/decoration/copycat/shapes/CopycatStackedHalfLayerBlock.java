package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.MultiStateCopycatBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vertically stacked half-layer resting against a horizontal wall face, split into bottom (0..8)
 * and top (8..16) halves each with independent 0..8 layer depth.
 */
public class CopycatStackedHalfLayerBlock extends MultiStateCopycatBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty POSITIVE_LAYERS =
            IntegerProperty.create("positive_layers", 0, 8);
    public static final IntegerProperty NEGATIVE_LAYERS =
            IntegerProperty.create("negative_layers", 0, 8);

    public CopycatStackedHalfLayerBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(FACING, Direction.NORTH)
                        .setValue(POSITIVE_LAYERS, 1)
                        .setValue(NEGATIVE_LAYERS, 0));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, POSITIVE_LAYERS, NEGATIVE_LAYERS));
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        Direction facing = state.getValue(FACING);
        int bottom = state.getValue(NEGATIVE_LAYERS);
        int top = state.getValue(POSITIVE_LAYERS);
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        if (bottom > 0) {
            map.put(
                    "negative",
                    List.of(CopycatPart.of(0, 0, 0, 16, 8, bottom * 2).rotateFromNorth(facing)));
        }
        if (top > 0) {
            map.put(
                    "positive",
                    List.of(CopycatPart.of(0, 8, 0, 16, 16, top * 2).rotateFromNorth(facing)));
        }
        return map;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        BlockState existing = context.getLevel().getBlockState(pos);
        boolean topHalf = hit.y >= 0.5;
        if (existing.is(this)) {
            IntegerProperty prop = topHalf ? POSITIVE_LAYERS : NEGATIVE_LAYERS;
            int next = Math.min(8, existing.getValue(prop) + 1);
            BlockState updated = existing.setValue(prop, next);
            if (updated.getValue(POSITIVE_LAYERS) == 8 && updated.getValue(NEGATIVE_LAYERS) == 8)
                updated = updated.setValue(WATERLOGGED, false);
            return updated;
        }
        return super.getStateForPlacement(context)
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(POSITIVE_LAYERS, topHalf ? 1 : 0)
                .setValue(NEGATIVE_LAYERS, topHalf ? 0 : 1);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem())) return false;
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        boolean topHalf = hit.y >= 0.5;
        return state.getValue(topHalf ? POSITIVE_LAYERS : NEGATIVE_LAYERS) < 8;
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        return state.getValue(POSITIVE_LAYERS) == 8 && state.getValue(NEGATIVE_LAYERS) == 8;
    }

    @Override
    public boolean canConnectTexturesToward(
            BlockAndTintGetter reader, BlockPos fromPos, BlockPos toPos, BlockState state) {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
