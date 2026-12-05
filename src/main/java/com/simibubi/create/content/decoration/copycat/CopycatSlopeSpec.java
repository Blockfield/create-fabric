package com.simibubi.create.content.decoration.copycat;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.Half;

public sealed interface CopycatSlopeSpec
        permits CopycatSlopeSpec.Horizontal, CopycatSlopeSpec.Vertical {

    record Horizontal(Direction facing, Half half, float lowFrac, float highFrac)
            implements CopycatSlopeSpec {}

    record Vertical(Direction facing) implements CopycatSlopeSpec {}
}
