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
 * Vertical half-layer resting against a horizontal wall face, split left/right into two independent
 * 0..8 layer halves.
 */
public class CopycatVerticalHalfLayerBlock extends MultiStateCopycatBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty POSITIVE_LAYERS =
            IntegerProperty.create("positive_layers", 0, 8);
    public static final IntegerProperty NEGATIVE_LAYERS =
            IntegerProperty.create("negative_layers", 0, 8);

    public CopycatVerticalHalfLayerBlock(Properties properties) {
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
        int neg = state.getValue(NEGATIVE_LAYERS);
        int pos = state.getValue(POSITIVE_LAYERS);
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        // Authored for FACING=NORTH (resting against NORTH z=0 wall, growing toward +z)
        if (neg > 0) {
            map.put(
                    "negative",
                    List.of(CopycatPart.of(0, 0, 0, 8, 16, neg * 2).rotateFromNorth(facing)));
        }
        if (pos > 0) {
            map.put(
                    "positive",
                    List.of(CopycatPart.of(8, 0, 0, 16, 16, pos * 2).rotateFromNorth(facing)));
        }
        return map;
    }

    private static boolean isPositiveHalf(Direction facing, Vec3 hit) {
        return switch (facing) {
            case NORTH -> hit.x >= 0.5;
            case SOUTH -> hit.x < 0.5;
            case EAST -> hit.z >= 0.5;
            case WEST -> hit.z < 0.5;
            default -> true;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        BlockState existing = context.getLevel().getBlockState(pos);
        if (existing.is(this)) {
            boolean positive = isPositiveHalf(existing.getValue(FACING), hit);
            IntegerProperty prop = positive ? POSITIVE_LAYERS : NEGATIVE_LAYERS;
            int next = Math.min(8, existing.getValue(prop) + 1);
            BlockState updated = existing.setValue(prop, next);
            if (updated.getValue(POSITIVE_LAYERS) == 8 && updated.getValue(NEGATIVE_LAYERS) == 8)
                updated = updated.setValue(WATERLOGGED, false);
            return updated;
        }

        Direction facing = context.getHorizontalDirection();
        boolean positive = isPositiveHalf(facing, hit);
        return super.getStateForPlacement(context)
                .setValue(FACING, facing)
                .setValue(POSITIVE_LAYERS, positive ? 1 : 0)
                .setValue(NEGATIVE_LAYERS, positive ? 0 : 1);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem())) return false;
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        boolean positive = isPositiveHalf(state.getValue(FACING), hit);
        return state.getValue(positive ? POSITIVE_LAYERS : NEGATIVE_LAYERS) < 8;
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
