package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.MultiStateCopycatBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CopycatHalfLayerBlock extends MultiStateCopycatBlock {

    public static final EnumProperty<Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final IntegerProperty POSITIVE_LAYERS =
            IntegerProperty.create("positive_layers", 0, 8);
    public static final IntegerProperty NEGATIVE_LAYERS =
            IntegerProperty.create("negative_layers", 0, 8);

    public CopycatHalfLayerBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(AXIS, Axis.X)
                        .setValue(HALF, Half.BOTTOM)
                        .setValue(POSITIVE_LAYERS, 1)
                        .setValue(NEGATIVE_LAYERS, 0));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(AXIS, HALF, POSITIVE_LAYERS, NEGATIVE_LAYERS));
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        Axis axis = state.getValue(AXIS);
        boolean top = state.getValue(HALF) == Half.TOP;
        int neg = state.getValue(NEGATIVE_LAYERS);
        int pos = state.getValue(POSITIVE_LAYERS);
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        if (neg > 0) {
            CopycatPart p =
                    axis == Axis.X
                            ? CopycatPart.of(0, 0, 0, 8, neg * 2, 16)
                            : CopycatPart.of(0, 0, 0, 16, neg * 2, 8);
            map.put("negative", List.of(top ? p.mirrorY() : p));
        }
        if (pos > 0) {
            CopycatPart p =
                    axis == Axis.X
                            ? CopycatPart.of(8, 0, 0, 16, pos * 2, 16)
                            : CopycatPart.of(0, 0, 8, 16, pos * 2, 16);
            map.put("positive", List.of(top ? p.mirrorY() : p));
        }
        return map;
    }

    private static boolean isPositiveHalf(Axis axis, Vec3 local) {
        return (axis == Axis.X ? local.x : local.z) >= 0.5;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        BlockState existing = context.getLevel().getBlockState(pos);
        if (existing.is(this)) {
            boolean positive = isPositiveHalf(existing.getValue(AXIS), hit);
            IntegerProperty prop = positive ? POSITIVE_LAYERS : NEGATIVE_LAYERS;
            int next = Math.min(8, existing.getValue(prop) + 1);
            BlockState updated = existing.setValue(prop, next);
            if (updated.getValue(POSITIVE_LAYERS) == 8 && updated.getValue(NEGATIVE_LAYERS) == 8)
                updated = updated.setValue(WATERLOGGED, false);
            return updated;
        }

        Axis axis = context.getHorizontalDirection().getAxis();
        Direction clicked = context.getClickedFace();
        Half half =
                clicked == Direction.DOWN || (clicked != Direction.UP && hit.y > 0.5)
                        ? Half.TOP
                        : Half.BOTTOM;
        boolean positive = isPositiveHalf(axis, hit);
        return super.getStateForPlacement(context)
                .setValue(AXIS, axis)
                .setValue(HALF, half)
                .setValue(POSITIVE_LAYERS, positive ? 1 : 0)
                .setValue(NEGATIVE_LAYERS, positive ? 0 : 1);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem())) return false;
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        boolean positive = isPositiveHalf(state.getValue(AXIS), hit);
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
        Axis axis = state.getValue(AXIS);
        int pos = state.getValue(POSITIVE_LAYERS);
        int neg = state.getValue(NEGATIVE_LAYERS);
        return switch (rot) {
            case NONE -> state;
            case CLOCKWISE_180 ->
                    state.setValue(POSITIVE_LAYERS, neg).setValue(NEGATIVE_LAYERS, pos);
            case CLOCKWISE_90 ->
                    axis == Axis.X
                            ? state.setValue(AXIS, Axis.Z)
                            : state.setValue(AXIS, Axis.X)
                                    .setValue(POSITIVE_LAYERS, neg)
                                    .setValue(NEGATIVE_LAYERS, pos);
            case COUNTERCLOCKWISE_90 ->
                    axis == Axis.Z
                            ? state.setValue(AXIS, Axis.X)
                            : state.setValue(AXIS, Axis.Z)
                                    .setValue(POSITIVE_LAYERS, neg)
                                    .setValue(NEGATIVE_LAYERS, pos);
        };
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Axis axis = state.getValue(AXIS);
        boolean flip =
                (mirror == Mirror.LEFT_RIGHT && axis == Axis.Z)
                        || (mirror == Mirror.FRONT_BACK && axis == Axis.X);
        if (!flip) return state;
        return state.setValue(POSITIVE_LAYERS, state.getValue(NEGATIVE_LAYERS))
                .setValue(NEGATIVE_LAYERS, state.getValue(POSITIVE_LAYERS));
    }
}
