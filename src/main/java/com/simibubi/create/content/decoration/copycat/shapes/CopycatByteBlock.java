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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CopycatByteBlock extends MultiStateCopycatBlock {

    public static final BooleanProperty BOTTOM_NW = BooleanProperty.create("bottom_nw");
    public static final BooleanProperty BOTTOM_NE = BooleanProperty.create("bottom_ne");
    public static final BooleanProperty BOTTOM_SW = BooleanProperty.create("bottom_sw");
    public static final BooleanProperty BOTTOM_SE = BooleanProperty.create("bottom_se");
    public static final BooleanProperty TOP_NW = BooleanProperty.create("top_nw");
    public static final BooleanProperty TOP_NE = BooleanProperty.create("top_ne");
    public static final BooleanProperty TOP_SW = BooleanProperty.create("top_sw");
    public static final BooleanProperty TOP_SE = BooleanProperty.create("top_se");

    private static final BooleanProperty[] BITS = {
        BOTTOM_NW, BOTTOM_NE, BOTTOM_SW, BOTTOM_SE, TOP_NW, TOP_NE, TOP_SW, TOP_SE
    };

    private static final String[] SLOT_NAMES = {
        "bottom_nw", "bottom_ne", "bottom_sw", "bottom_se",
        "top_nw", "top_ne", "top_sw", "top_se"
    };

    private static final CopycatPart[] PARTS = {
        CopycatPart.of(0, 0, 0, 8, 8, 8),
        CopycatPart.of(8, 0, 0, 16, 8, 8),
        CopycatPart.of(0, 0, 8, 8, 8, 16),
        CopycatPart.of(8, 0, 8, 16, 8, 16),
        CopycatPart.of(0, 8, 0, 8, 16, 8),
        CopycatPart.of(8, 8, 0, 16, 16, 8),
        CopycatPart.of(0, 8, 8, 8, 16, 16),
        CopycatPart.of(8, 8, 8, 16, 16, 16)
    };

    public CopycatByteBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                defaultBlockState()
                        .setValue(BOTTOM_NW, true)
                        .setValue(BOTTOM_NE, false)
                        .setValue(BOTTOM_SW, false)
                        .setValue(BOTTOM_SE, false)
                        .setValue(TOP_NW, false)
                        .setValue(TOP_NE, false)
                        .setValue(TOP_SW, false)
                        .setValue(TOP_SE, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(BITS));
    }

    @Override
    public Map<String, List<CopycatPart>> getPartMap(BlockState state) {
        Map<String, List<CopycatPart>> map = new LinkedHashMap<>();
        for (int i = 0; i < BITS.length; i++) {
            if (state.getValue(BITS[i])) map.put(SLOT_NAMES[i], List.of(PARTS[i]));
        }
        return map;
    }

    private static int bitIndex(Vec3 local) {
        int ix = local.x >= 0.5 ? 1 : 0;
        int iz = local.z >= 0.5 ? 2 : 0;
        int iy = local.y >= 0.5 ? 4 : 0;
        return iy | iz | ix;
    }

    private static Vec3 targetLocal(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        Vec3 loc = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        if (context.replacingClickedOnBlock()) {
            loc = loc.add(face.getStepX() * 0.01, face.getStepY() * 0.01, face.getStepZ() * 0.01);
        }
        return new Vec3(
                Math.max(0.0, Math.min(0.999, loc.x)),
                Math.max(0.0, Math.min(0.999, loc.y)),
                Math.max(0.0, Math.min(0.999, loc.z)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        int idx = bitIndex(targetLocal(context));
        if (existing.is(this)) {
            BlockState updated = existing.setValue(BITS[idx], true);
            if (isAllSet(updated)) updated = updated.setValue(WATERLOGGED, false);
            return updated;
        }
        BlockState base = super.getStateForPlacement(context);
        for (BooleanProperty prop : BITS) base = base.setValue(prop, false);
        return base.setValue(BITS[idx], true);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem()) || isAllSet(state)) return false;
        int idx = bitIndex(targetLocal(context));
        return !state.getValue(BITS[idx]);
    }

    private static boolean isAllSet(BlockState state) {
        for (BooleanProperty prop : BITS) {
            if (!state.getValue(prop)) return false;
        }
        return true;
    }

    @Override
    public boolean canFaceBeOccluded(BlockState state, Direction face) {
        return isAllSet(state);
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
        BlockState out = state;
        for (int y = 0; y < 2; y++) {
            int base = y * 4;
            boolean nw = state.getValue(BITS[base]);
            boolean ne = state.getValue(BITS[base + 1]);
            boolean sw = state.getValue(BITS[base + 2]);
            boolean se = state.getValue(BITS[base + 3]);
            out =
                    switch (rot) {
                        case NONE -> out;
                        case CLOCKWISE_90 ->
                                out.setValue(BITS[base], sw)
                                        .setValue(BITS[base + 1], nw)
                                        .setValue(BITS[base + 2], se)
                                        .setValue(BITS[base + 3], ne);
                        case CLOCKWISE_180 ->
                                out.setValue(BITS[base], se)
                                        .setValue(BITS[base + 1], sw)
                                        .setValue(BITS[base + 2], ne)
                                        .setValue(BITS[base + 3], nw);
                        case COUNTERCLOCKWISE_90 ->
                                out.setValue(BITS[base], ne)
                                        .setValue(BITS[base + 1], se)
                                        .setValue(BITS[base + 2], nw)
                                        .setValue(BITS[base + 3], sw);
                    };
        }
        return out;
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (int y = 0; y < 2; y++) {
            int base = y * 4;
            boolean nw = state.getValue(BITS[base]);
            boolean ne = state.getValue(BITS[base + 1]);
            boolean sw = state.getValue(BITS[base + 2]);
            boolean se = state.getValue(BITS[base + 3]);
            out =
                    switch (mirror) {
                        case NONE -> out;
                        case LEFT_RIGHT ->
                                out.setValue(BITS[base], sw)
                                        .setValue(BITS[base + 1], se)
                                        .setValue(BITS[base + 2], nw)
                                        .setValue(BITS[base + 3], ne);
                        case FRONT_BACK ->
                                out.setValue(BITS[base], ne)
                                        .setValue(BITS[base + 1], nw)
                                        .setValue(BITS[base + 2], se)
                                        .setValue(BITS[base + 3], sw);
                    };
        }
        return out;
    }
}
