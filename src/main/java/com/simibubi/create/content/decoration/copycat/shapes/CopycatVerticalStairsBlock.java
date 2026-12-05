package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class CopycatVerticalStairsBlock extends CopycatShapeBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final List<CopycatPart> NORTH_PARTS =
            List.of(
                    CopycatPart.of(0, 0, 0, 16, 16, 8),
                    CopycatPart.of(0, 0, 8, 8, 16, 16, Direction.NORTH));

    public CopycatVerticalStairsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING));
    }

    @Override
    public List<CopycatPart> getParts(BlockState state) {
        return CopycatPart.rotateAllFromNorth(NORTH_PARTS, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState placed = super.getStateForPlacement(context);
        Vec3 hit =
                context.getClickLocation()
                        .subtract(
                                context.getClickedPos().getX(),
                                context.getClickedPos().getY(),
                                context.getClickedPos().getZ());
        boolean east = hit.x >= 0.5;
        boolean south = hit.z >= 0.5;
        // NORTH=NW, EAST=NE, SOUTH=SE, WEST=SW
        Direction facing =
                !south
                        ? (east ? Direction.EAST : Direction.NORTH)
                        : (east ? Direction.SOUTH : Direction.WEST);
        return placed.setValue(FACING, facing);
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        Direction f = state.getValue(FACING);
        return face == f || face == f.getCounterClockWise();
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
