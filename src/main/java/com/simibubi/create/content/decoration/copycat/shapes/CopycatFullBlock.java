package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatBlock;
import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;

import io.github.fabricators_of_create.porting_lib.blocks.extensions.FaceHidingBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public class CopycatFullBlock extends CopycatBlock implements FaceHidingBlock {

    public static final List<CopycatPart> FULL_CUBE = List.of(CopycatPart.of(0, 0, 0, 16, 16, 16));

    public CopycatFullBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        return true;
    }

    @Override
    public boolean canConnectTexturesToward(
            BlockAndTintGetter reader, BlockPos fromPos, BlockPos toPos, BlockState state) {
        return true;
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
        BlockState selfMat = getMaterial(level, pos);
        BlockState neighborMat =
                neighborState.getBlock() instanceof ICopycatBlock
                        ? getMaterial(level, pos.relative(dir))
                        : neighborState;
        return selfMat.skipRendering(neighborMat, dir.getOpposite());
    }
}
