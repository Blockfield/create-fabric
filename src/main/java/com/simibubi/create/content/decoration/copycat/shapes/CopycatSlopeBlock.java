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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.ArrayList;
import java.util.List;

public class CopycatSlopeBlock extends CopycatShapeBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    public CopycatSlopeBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(HALF, Half.BOTTOM));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, HALF));
    }

    @Override
    public List<CopycatPart> getParts(BlockState state) {
        // 8-step collision approximation matching the 45-degree wedge (high side = FACING)
        List<CopycatPart> steps = new ArrayList<>(8);
        // Authored for FACING=NORTH (high at z=0, low at z=16), then rotated from NORTH
        for (int i = 0; i < 8; i++) {
            double z0 = i * 2.0;
            double z1 = z0 + 2.0;
            double h = (8 - i) * 2.0;
            steps.add(CopycatPart.of(0, 0, z0, 16, h, z1));
        }
        List<CopycatPart> oriented = CopycatPart.rotateAllFromNorth(steps, state.getValue(FACING));
        return state.getValue(HALF) == Half.TOP ? CopycatPart.mirrorAllY(oriented) : oriented;
    }

    public static CopycatSlopeSpec toSlopeSpec(BlockState state) {
        return new CopycatSlopeSpec.Horizontal(
                state.getValue(FACING), state.getValue(HALF), 0f, 1f);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Half half =
                clicked == Direction.DOWN
                                || (clicked != Direction.UP
                                        && context.getClickLocation().y
                                                        - context.getClickedPos().getY()
                                                > 0.5)
                        ? Half.TOP
                        : Half.BOTTOM;
        return super.getStateForPlacement(context)
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(HALF, half);
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        Half half = state.getValue(HALF);
        return face == state.getValue(FACING)
                || face == (half == Half.TOP ? Direction.UP : Direction.DOWN);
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
