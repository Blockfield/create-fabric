package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;

import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.List;

public class CopycatBeamBlock extends CopycatShapeBlock {

    public static final EnumProperty<Axis> AXIS = BlockStateProperties.AXIS;

    private static final List<CopycatPart> X_PART = List.of(CopycatPart.of(0, 4, 4, 16, 12, 12));
    private static final List<CopycatPart> Y_PART = List.of(CopycatPart.of(4, 0, 4, 12, 16, 12));
    private static final List<CopycatPart> Z_PART = List.of(CopycatPart.of(4, 4, 0, 12, 12, 16));

    public CopycatBeamBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Axis.Y));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(AXIS));
    }

    @Override
    public List<CopycatPart> getParts(BlockState state) {
        return switch (state.getValue(AXIS)) {
            case X -> X_PART;
            case Y -> Y_PART;
            case Z -> Z_PART;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context)
                .setValue(AXIS, context.getClickedFace().getAxis());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return switch (rot) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 ->
                    switch (state.getValue(AXIS)) {
                        case X -> state.setValue(AXIS, Axis.Z);
                        case Z -> state.setValue(AXIS, Axis.X);
                        case Y -> state;
                    };
            default -> state;
        };
    }
}
