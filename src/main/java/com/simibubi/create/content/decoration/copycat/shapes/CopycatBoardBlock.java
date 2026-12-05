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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CopycatBoardBlock extends MultiStateCopycatBlock {

    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION =
            new EnumMap<>(Direction.class);
    private static final Map<Direction, CopycatPart> PART_BY_DIRECTION =
            new EnumMap<>(Direction.class);

    static {
        PROPERTY_BY_DIRECTION.put(Direction.UP, UP);
        PROPERTY_BY_DIRECTION.put(Direction.DOWN, DOWN);
        PROPERTY_BY_DIRECTION.put(Direction.NORTH, NORTH);
        PROPERTY_BY_DIRECTION.put(Direction.SOUTH, SOUTH);
        PROPERTY_BY_DIRECTION.put(Direction.EAST, EAST);
        PROPERTY_BY_DIRECTION.put(Direction.WEST, WEST);

        PART_BY_DIRECTION.put(Direction.DOWN, CopycatPart.of(0, 0, 0, 16, 1, 16));
        PART_BY_DIRECTION.put(Direction.UP, CopycatPart.of(0, 15, 0, 16, 16, 16));
        PART_BY_DIRECTION.put(Direction.NORTH, CopycatPart.of(0, 0, 0, 16, 16, 1));
        PART_BY_DIRECTION.put(Direction.SOUTH, CopycatPart.of(0, 0, 15, 16, 16, 16));
        PART_BY_DIRECTION.put(Direction.WEST, CopycatPart.of(0, 0, 0, 1, 16, 16));
        PART_BY_DIRECTION.put(Direction.EAST, CopycatPart.of(15, 0, 0, 16, 16, 16));
    }

    public CopycatBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(DOWN, true)
                        .setValue(UP, false)
                        .setValue(NORTH, false)
                        .setValue(SOUTH, false)
                        .setValue(EAST, false)
                        .setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(UP, DOWN, NORTH, SOUTH, EAST, WEST));
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        for (Direction dir : Direction.values()) {
            if (state.getValue(PROPERTY_BY_DIRECTION.get(dir))) {
                map.put(dir.getSerializedName(), List.of(PART_BY_DIRECTION.get(dir)));
            }
        }
        return map;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace().getOpposite();
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            return existing.setValue(PROPERTY_BY_DIRECTION.get(face), true);
        }
        BlockState base = super.getStateForPlacement(context);
        for (BooleanProperty prop : PROPERTY_BY_DIRECTION.values()) {
            base = base.setValue(prop, false);
        }
        return base.setValue(PROPERTY_BY_DIRECTION.get(face), true);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem())) return false;
        Direction face = context.getClickedFace().getOpposite();
        return !state.getValue(PROPERTY_BY_DIRECTION.get(face));
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        return state.getValue(PROPERTY_BY_DIRECTION.get(face));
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
        BlockState out = state;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            out =
                    out.setValue(
                            PROPERTY_BY_DIRECTION.get(rot.rotate(dir)),
                            state.getValue(PROPERTY_BY_DIRECTION.get(dir)));
        }
        return out;
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            out =
                    out.setValue(
                            PROPERTY_BY_DIRECTION.get(mirror.mirror(dir)),
                            state.getValue(PROPERTY_BY_DIRECTION.get(dir)));
        }
        return out;
    }
}
