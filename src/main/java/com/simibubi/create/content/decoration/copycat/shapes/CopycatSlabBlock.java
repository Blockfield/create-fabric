package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;
import com.simibubi.create.content.decoration.copycat.MultiStateCopycatBlock;

import io.github.fabricators_of_create.porting_lib.blocks.extensions.FaceHidingBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CopycatSlabBlock extends MultiStateCopycatBlock implements FaceHidingBlock {

    public static final EnumProperty<Axis> AXIS = BlockStateProperties.AXIS;
    public static final EnumProperty<SlabType> SLAB_TYPE = BlockStateProperties.SLAB_TYPE;

    public static final String SLOT_BOTTOM = "bottom";
    public static final String SLOT_TOP = "top";

    public CopycatSlabBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState().setValue(AXIS, Axis.Y).setValue(SLAB_TYPE, SlabType.BOTTOM));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(AXIS, SLAB_TYPE));
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        Axis axis = state.getValue(AXIS);
        SlabType type = state.getValue(SLAB_TYPE);
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
            CopycatPart part =
                    switch (axis) {
                        case Y -> CopycatPart.of(0, 0, 0, 16, 8, 16);
                        case X -> CopycatPart.of(0, 0, 0, 8, 16, 16);
                        case Z -> CopycatPart.of(0, 0, 0, 16, 16, 8);
                    };
            map.put(SLOT_BOTTOM, List.of(part));
        }
        if (type == SlabType.TOP || type == SlabType.DOUBLE) {
            CopycatPart part =
                    switch (axis) {
                        case Y -> CopycatPart.of(0, 8, 0, 16, 16, 16);
                        case X -> CopycatPart.of(8, 0, 0, 16, 16, 16);
                        case Z -> CopycatPart.of(0, 0, 8, 16, 16, 16);
                    };
            map.put(SLOT_TOP, List.of(part));
        }
        return map;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState existing = context.getLevel().getBlockState(pos);
        if (existing.is(this)) {
            return existing.setValue(SLAB_TYPE, SlabType.DOUBLE).setValue(WATERLOGGED, false);
        }

        BlockState placed = super.getStateForPlacement(context);
        Direction clicked = context.getClickedFace();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());

        boolean vertical =
                context.getPlayer() != null
                        && context.getPlayer().isShiftKeyDown()
                        && clicked.getAxis().isHorizontal();

        if (vertical) {
            Axis axis = clicked.getAxis();
            boolean positiveHalf = clicked.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
            return placed.setValue(AXIS, axis)
                    .setValue(SLAB_TYPE, positiveHalf ? SlabType.TOP : SlabType.BOTTOM);
        }

        boolean top = clicked == Direction.DOWN || (clicked != Direction.UP && hit.y > 0.5);
        return placed.setValue(AXIS, Axis.Y)
                .setValue(SLAB_TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        SlabType type = state.getValue(SLAB_TYPE);
        if (type == SlabType.DOUBLE || !context.getItemInHand().is(asItem())) return false;
        if (!context.replacingClickedOnBlock()) return true;

        Axis axis = state.getValue(AXIS);
        Direction clicked = context.getClickedFace();
        if (clicked.getAxis() == axis) {
            return type == SlabType.BOTTOM
                    ? clicked.getAxisDirection() == Direction.AxisDirection.POSITIVE
                    : clicked.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
        }
        Vec3 hit =
                context.getClickLocation()
                        .subtract(
                                context.getClickedPos().getX(),
                                context.getClickedPos().getY(),
                                context.getClickedPos().getZ());
        double coord = axis.choose(hit.x, hit.y, hit.z);
        return type == SlabType.BOTTOM ? coord > 0.5 : coord < 0.5;
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        SlabType type = state.getValue(SLAB_TYPE);
        if (type == SlabType.DOUBLE) return true;
        Axis axis = state.getValue(AXIS);
        if (face.getAxis() != axis) return false;
        return type == SlabType.BOTTOM
                ? face.getAxisDirection() == Direction.AxisDirection.NEGATIVE
                : face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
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
    public boolean supportsExternalFaceHiding(BlockState state) {
        return true;
    }

    @Override
    public boolean hidesNeighborFace(
            BlockGetter level,
            BlockPos pos,
            BlockState state,
            BlockState neighborState,
            Direction dir) {
        if (!canFaceBeOccluded(state, dir)) return false;
        BlockState selfMat = getMaterial(level, pos);
        BlockState neighborMat =
                neighborState.getBlock() instanceof ICopycatBlock
                        ? getMaterial(level, pos.relative(dir))
                        : neighborState;
        return selfMat.skipRendering(neighborMat, dir.getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        Axis axis = state.getValue(AXIS);
        SlabType type = state.getValue(SLAB_TYPE);
        if (axis == Axis.Y) return state;
        Direction dir =
                Direction.fromAxisAndDirection(
                        axis,
                        type == SlabType.TOP
                                ? Direction.AxisDirection.POSITIVE
                                : Direction.AxisDirection.NEGATIVE);
        Direction rotated = rot.rotate(dir);
        return state.setValue(AXIS, rotated.getAxis())
                .setValue(
                        SLAB_TYPE,
                        type == SlabType.DOUBLE
                                ? SlabType.DOUBLE
                                : rotated.getAxisDirection() == Direction.AxisDirection.POSITIVE
                                        ? SlabType.TOP
                                        : SlabType.BOTTOM);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Axis axis = state.getValue(AXIS);
        SlabType type = state.getValue(SLAB_TYPE);
        if (axis == Axis.Y || type == SlabType.DOUBLE) return state;
        Direction dir =
                Direction.fromAxisAndDirection(
                        axis,
                        type == SlabType.TOP
                                ? Direction.AxisDirection.POSITIVE
                                : Direction.AxisDirection.NEGATIVE);
        Direction mirrored = mirror.mirror(dir);
        return state.setValue(
                SLAB_TYPE,
                mirrored.getAxisDirection() == Direction.AxisDirection.POSITIVE
                        ? SlabType.TOP
                        : SlabType.BOTTOM);
    }
}
