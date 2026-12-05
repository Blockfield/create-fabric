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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class CopycatHalfPanelBlock extends CopycatShapeBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final IntegerProperty OFFSET = IntegerProperty.create("offset", 0, 3);

    private static final CopycatPart BASE = CopycatPart.of(0, 0, 0, 16, 3, 8);

    public CopycatHalfPanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState().setValue(FACING, Direction.UP).setValue(OFFSET, 0));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, OFFSET));
    }

    @Override
    public List<CopycatPart> getParts(BlockState state) {
        CopycatPart rotated = BASE.rotateY(state.getValue(OFFSET));
        return List.of(rotated.orientFromUp(state.getValue(FACING)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        Vec3 hit =
                context.getClickLocation()
                        .subtract(
                                context.getClickedPos().getX(),
                                context.getClickedPos().getY(),
                                context.getClickedPos().getZ());
        int offset = pickOffset(facing, hit);
        return super.getStateForPlacement(context)
                .setValue(FACING, facing)
                .setValue(OFFSET, offset);
    }

    private static int pickOffset(Direction facing, Vec3 hit) {
        double u;
        double v;
        switch (facing) {
            case UP, DOWN -> {
                u = hit.x - 0.5;
                v = hit.z - 0.5;
            }
            case NORTH, SOUTH -> {
                u = hit.x - 0.5;
                v = hit.y - 0.5;
            }
            case WEST, EAST -> {
                u = hit.z - 0.5;
                v = hit.y - 0.5;
            }
            default -> {
                u = 0;
                v = 0;
            }
        }
        if (Math.abs(v) >= Math.abs(u)) {
            return v < 0 ? 0 : 2;
        }
        return u >= 0 ? 1 : 3;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        Direction facing = state.getValue(FACING);
        int offset = state.getValue(OFFSET);
        if (facing.getAxis().isVertical()) {
            int steps =
                    switch (rot) {
                        case NONE -> 0;
                        case CLOCKWISE_90 -> 1;
                        case CLOCKWISE_180 -> 2;
                        case COUNTERCLOCKWISE_90 -> 3;
                    };
            return state.setValue(OFFSET, (offset + steps) & 3);
        }
        return state.setValue(FACING, rot.rotate(facing));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
