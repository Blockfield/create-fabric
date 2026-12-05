package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.MultiStateCopycatBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Six-sided hollow decorative box where each of the six faces can hold an independent copycat
 * material.
 */
public class CopycatBoxBlock extends MultiStateCopycatBlock {

    private static final Map<String, List<CopycatPart>> PARTS = new LinkedHashMap<>();

    static {
        PARTS.put("down", List.of(CopycatPart.of(0, 0, 0, 16, 2, 16)));
        PARTS.put("up", List.of(CopycatPart.of(0, 14, 0, 16, 16, 16)));
        PARTS.put("north", List.of(CopycatPart.of(0, 2, 0, 16, 14, 2)));
        PARTS.put("south", List.of(CopycatPart.of(0, 2, 14, 16, 14, 16)));
        PARTS.put("west", List.of(CopycatPart.of(0, 2, 2, 2, 14, 14)));
        PARTS.put("east", List.of(CopycatPart.of(14, 2, 2, 16, 14, 14)));
    }

    public CopycatBoxBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        return PARTS;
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
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }
}
