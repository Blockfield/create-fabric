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
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.ArrayList;
import java.util.List;

public class CopycatSlopeLayerBlock extends CopycatShapeBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;

    public CopycatSlopeLayerBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(FACING, Direction.SOUTH)
                        .setValue(HALF, Half.BOTTOM)
                        .setValue(LAYERS, 1));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, HALF, LAYERS));
    }

    @Override
    public List<CopycatPart> getParts(BlockState state) {
        int layers = state.getValue(LAYERS);
        double low = (layers - 1) * 2.0;
        // 4 steps across 16px depth rising from low to low+2
        List<CopycatPart> steps = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            double z0 = i * 4.0;
            double z1 = z0 + 4.0;
            double h = low + (4 - i) * 0.5;
            steps.add(CopycatPart.of(0, 0, z0, 16, h, z1));
        }
        List<CopycatPart> oriented = CopycatPart.rotateAllFromNorth(steps, state.getValue(FACING));
        return state.getValue(HALF) == Half.TOP ? CopycatPart.mirrorAllY(oriented) : oriented;
    }

    public static CopycatSlopeSpec toSlopeSpec(BlockState state) {
        int layers = state.getValue(LAYERS);
        return new CopycatSlopeSpec.Horizontal(
                state.getValue(FACING), state.getValue(HALF), (layers - 1) / 8f, layers / 8f);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            int next = Math.min(8, existing.getValue(LAYERS) + 1);
            return existing.setValue(LAYERS, next);
        }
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
                .setValue(HALF, half)
                .setValue(LAYERS, 1);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return context.getItemInHand().is(asItem()) && state.getValue(LAYERS) < 8;
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        Half half = state.getValue(HALF);
        return face == (half == Half.TOP ? Direction.UP : Direction.DOWN)
                || (state.getValue(LAYERS) == 8 && face == state.getValue(FACING));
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
