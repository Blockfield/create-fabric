package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.CopycatSlopeSpec;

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

import java.util.ArrayList;
import java.util.List;

public class CopycatVerticalSlopeBlock extends CopycatShapeBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public CopycatVerticalSlopeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING));
    }

    @Override
    public List<CopycatPart> getParts(BlockState state) {
        // Matches VerticalSlope(NORTH): solid on NORTH (z=0) and EAST (x=16)
        List<CopycatPart> strips = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) {
            double z0 = i * 2.0;
            double z1 = z0 + 2.0;
            double x0 = i * 2.0;
            strips.add(CopycatPart.of(x0, 0, z0, 16, 16, z1));
        }
        return CopycatPart.rotateAllFromNorth(strips, state.getValue(FACING));
    }

    public static CopycatSlopeSpec toSlopeSpec(BlockState state) {
        return new CopycatSlopeSpec.Vertical(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Vec3 hit =
                context.getClickLocation()
                        .subtract(
                                context.getClickedPos().getX(),
                                context.getClickedPos().getY(),
                                context.getClickedPos().getZ());
        boolean east = hit.x >= 0.5;
        boolean south = hit.z >= 0.5;
        // NORTH=NE corner (NORTH+EAST), EAST=SE, SOUTH=SW, WEST=NW
        Direction facing =
                !south
                        ? (east ? Direction.NORTH : Direction.WEST)
                        : (east ? Direction.EAST : Direction.SOUTH);
        return super.getStateForPlacement(context).setValue(FACING, facing);
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        Direction f = state.getValue(FACING);
        return face == f || face == f.getClockWise();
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
