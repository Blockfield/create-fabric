package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.MultiStateCopycatBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CopycatBytePanelBlock extends MultiStateCopycatBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty NW = BooleanProperty.create("nw");
    public static final BooleanProperty NE = BooleanProperty.create("ne");
    public static final BooleanProperty SW = BooleanProperty.create("sw");
    public static final BooleanProperty SE = BooleanProperty.create("se");

    private static final BooleanProperty[] QUADS = {NW, NE, SW, SE};
    private static final String[] SLOT_NAMES = {"nw", "ne", "sw", "se"};
    private static final CopycatPart[] UP_PARTS = {
        CopycatPart.of(0, 0, 0, 8, 3, 8),
        CopycatPart.of(8, 0, 0, 16, 3, 8),
        CopycatPart.of(0, 0, 8, 8, 3, 16),
        CopycatPart.of(8, 0, 8, 16, 3, 16)
    };

    public CopycatBytePanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(FACING, Direction.UP)
                        .setValue(NW, true)
                        .setValue(NE, false)
                        .setValue(SW, false)
                        .setValue(SE, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, NW, NE, SW, SE));
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        Direction facing = state.getValue(FACING);
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        for (int i = 0; i < QUADS.length; i++) {
            if (state.getValue(QUADS[i])) {
                map.put(SLOT_NAMES[i], List.of(UP_PARTS[i].orientFromUp(facing)));
            }
        }
        return map;
    }

    private static int quadIndex(Direction facing, Vec3 hit) {
        double u;
        double v;
        switch (facing) {
            case UP, DOWN -> {
                u = hit.x;
                v = hit.z;
            }
            case NORTH, SOUTH -> {
                u = hit.x;
                v = hit.y;
            }
            case WEST, EAST -> {
                u = hit.z;
                v = hit.y;
            }
            default -> {
                u = 0;
                v = 0;
            }
        }
        int iu = u >= 0.5 ? 1 : 0;
        int iv = v >= 0.5 ? 2 : 0;
        return iv | iu;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState existing = context.getLevel().getBlockState(pos);
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        if (existing.is(this)) {
            int idx = quadIndex(existing.getValue(FACING), hit);
            return existing.setValue(QUADS[idx], true);
        }
        Direction facing = context.getClickedFace();
        int idx = quadIndex(facing, hit);
        BlockState base = super.getStateForPlacement(context).setValue(FACING, facing);
        for (BooleanProperty q : QUADS) base = base.setValue(q, false);
        return base.setValue(QUADS[idx], true);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem())) return false;
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        int idx = quadIndex(state.getValue(FACING), hit);
        return !state.getValue(QUADS[idx]);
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

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
