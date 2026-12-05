package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.WaterloggedCopycatBlock;

import io.github.fabricators_of_create.porting_lib.blocks.extensions.FaceHidingBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public abstract class CopycatShapeBlock extends WaterloggedCopycatBlock implements FaceHidingBlock {

    private final Map<BlockState, VoxelShape> shapeCache = new ConcurrentHashMap<>();

    public CopycatShapeBlock(Properties properties) {
        super(properties);
    }

    public abstract List<CopycatPart> getParts(BlockState state);

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeCache.computeIfAbsent(state, s -> CopycatPart.toVoxelShape(getParts(s)));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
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
        return canFaceBeOccluded(state, dir)
                && getMaterial(level, pos)
                        .skipRendering(
                                neighborState.getBlock() instanceof CopycatShapeBlock
                                        ? getMaterial(level, pos.relative(dir))
                                        : neighborState,
                                dir.getOpposite());
    }
}
