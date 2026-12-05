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

/**
 * Industrial catwalk deck with a 2px base floor and optional 1px side railings on each horizontal
 * edge, each supporting its own copycat material.
 */
public class CopycatCatwalkBlock extends MultiStateCopycatBlock {

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    private static final Map<Direction, BooleanProperty> SIDE_PROPS =
            new EnumMap<>(Direction.class);
    private static final CopycatPart FLOOR_PART = CopycatPart.of(0, 0, 0, 16, 2, 16);
    private static final Map<Direction, CopycatPart> RAIL_PARTS = new EnumMap<>(Direction.class);

    static {
        SIDE_PROPS.put(Direction.NORTH, NORTH);
        SIDE_PROPS.put(Direction.SOUTH, SOUTH);
        SIDE_PROPS.put(Direction.EAST, EAST);
        SIDE_PROPS.put(Direction.WEST, WEST);

        RAIL_PARTS.put(Direction.NORTH, CopycatPart.of(0, 2, 0, 16, 16, 1, Direction.DOWN));
        RAIL_PARTS.put(Direction.SOUTH, CopycatPart.of(0, 2, 15, 16, 16, 16, Direction.DOWN));
        RAIL_PARTS.put(Direction.WEST, CopycatPart.of(0, 2, 0, 1, 16, 16, Direction.DOWN));
        RAIL_PARTS.put(Direction.EAST, CopycatPart.of(15, 2, 0, 16, 16, 16, Direction.DOWN));
    }

    public CopycatCatwalkBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(NORTH, false)
                        .setValue(SOUTH, false)
                        .setValue(EAST, false)
                        .setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(NORTH, SOUTH, EAST, WEST));
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        map.put("floor", List.of(FLOOR_PART));
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (state.getValue(SIDE_PROPS.get(dir))) {
                map.put(dir.getSerializedName(), List.of(RAIL_PARTS.get(dir)));
            }
        }
        return map;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            Direction side = context.getHorizontalDirection();
            return existing.setValue(SIDE_PROPS.get(side), true);
        }
        return super.getStateForPlacement(context);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem())) return false;
        Direction side = context.getHorizontalDirection();
        return !state.getValue(SIDE_PROPS.get(side));
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        return face == Direction.DOWN;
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
                            SIDE_PROPS.get(rot.rotate(dir)), state.getValue(SIDE_PROPS.get(dir)));
        }
        return out;
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            out =
                    out.setValue(
                            SIDE_PROPS.get(mirror.mirror(dir)),
                            state.getValue(SIDE_PROPS.get(dir)));
        }
        return out;
    }
}
