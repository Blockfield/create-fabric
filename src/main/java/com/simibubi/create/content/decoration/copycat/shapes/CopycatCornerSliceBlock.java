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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class CopycatCornerSliceBlock extends CopycatShapeBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;

    public CopycatCornerSliceBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(FACING, Direction.NORTH)
                        .setValue(HALF, Half.BOTTOM)
                        .setValue(LAYERS, 1));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, HALF, LAYERS));
    }

    @Override
    public List<CopycatPart> getParts(BlockState state) {
        int size = state.getValue(LAYERS) * 2;
        CopycatPart part =
                CopycatPart.of(0, 0, 0, size, size, size).rotateFromNorth(state.getValue(FACING));
        if (state.getValue(HALF) == Half.TOP) part = part.mirrorY();
        return List.of(part);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            int next = Math.min(8, existing.getValue(LAYERS) + 1);
            return existing.setValue(LAYERS, next)
                    .setValue(WATERLOGGED, next < 8 && existing.getValue(WATERLOGGED));
        }
        Vec3 hit =
                context.getClickLocation()
                        .subtract(
                                context.getClickedPos().getX(),
                                context.getClickedPos().getY(),
                                context.getClickedPos().getZ());
        boolean east = hit.x >= 0.5;
        boolean south = hit.z >= 0.5;
        Direction facing =
                !south
                        ? (east ? Direction.EAST : Direction.NORTH)
                        : (east ? Direction.SOUTH : Direction.WEST);
        Direction clicked = context.getClickedFace();
        Half half =
                clicked == Direction.DOWN || (clicked != Direction.UP && hit.y > 0.5)
                        ? Half.TOP
                        : Half.BOTTOM;
        return super.getStateForPlacement(context)
                .setValue(FACING, facing)
                .setValue(HALF, half)
                .setValue(LAYERS, 1);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return context.getItemInHand().is(asItem()) && state.getValue(LAYERS) < 8;
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        return state.getValue(LAYERS) == 8;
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
