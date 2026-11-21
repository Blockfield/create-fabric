package com.simibubi.create.content.contraptions.wrench;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlock;
import com.simibubi.create.content.redstone.DirectedDirectionalBlock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * What the radial wrench menu may change, shared by the client screen and the server handler: the
 * screen cannot be trusted to enforce it, and the server must not load the screen class.
 */
public final class RadialWrenchRules {
    public static final Map<Property<?>, String> VALID_PROPERTIES = new HashMap<>();

    static {
        registerRotationProperty(RotatedPillarKineticBlock.AXIS, "Axis");
        registerRotationProperty(DirectionalKineticBlock.FACING, "Facing");
        registerRotationProperty(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, "Axis");
        registerRotationProperty(HorizontalKineticBlock.HORIZONTAL_FACING, "Facing");
        registerRotationProperty(HopperBlock.FACING, "Facing");
        registerRotationProperty(DirectedDirectionalBlock.TARGET, "Target");

        registerRotationProperty(SequencedGearshiftBlock.VERTICAL, "Vertical");
    }

    public static final Set<ResourceLocation> BLOCK_BLACKLIST = new HashSet<>();

    static {
        registerBlacklistedBlock(AllBlocks.LARGE_WATER_WHEEL.getId());
        registerBlacklistedBlock(AllBlocks.WATER_WHEEL_STRUCTURAL.getId());
    }

    private RadialWrenchRules() {}

    public static void registerRotationProperty(Property<?> property, String label) {
        if (VALID_PROPERTIES.containsKey(property)) return;

        VALID_PROPERTIES.put(property, label);
    }

    public static void registerBlacklistedBlock(ResourceLocation location) {
        if (BLOCK_BLACKLIST.contains(location)) return;

        BLOCK_BLACKLIST.add(location);
    }

    public static boolean isBlacklisted(BlockState state) {
        return BLOCK_BLACKLIST.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    /**
     * The state to write for a client-proposed one: {@code current} with only the menu's rotation
     * properties taken from {@code proposed}. Null when the menu cannot act on this block or
     * nothing would change; every other property (slab type, waterlogged, powered, ...) keeps its
     * current value.
     */
    @Nullable
    public static BlockState apply(BlockState current, BlockState proposed) {
        if (isBlacklisted(current) || !current.is(proposed.getBlock())) return null;
        BlockState result = current;
        for (Property<?> property : VALID_PROPERTIES.keySet())
            if (current.hasProperty(property)) result = copy(result, proposed, property);
        return result == current ? null : result;
    }

    private static <T extends Comparable<T>> BlockState copy(
            BlockState to, BlockState from, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }
}
