package com.simibubi.create.content.decoration.copycat;

import com.simibubi.create.content.decoration.copycat.shapes.CopycatButtonBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatDoorBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFenceBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFenceGateBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFluidPipeModel;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFullBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatLadderBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatPaneBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatPressurePlateBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatShapeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlidingDoorModel;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlopeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlopeLayerBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatStairsBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatTrapdoorBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatVerticalSlopeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatWallBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatWeightedPressurePlateBlock;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import net.minecraft.client.resources.model.BakedModel;

/**
 * Client-only model factory references so {@link AllCopycatBlocks} never mentions {@link
 * BakedModel} in synthetic lambda signatures loaded on dedicated servers.
 */
public final class CopycatClientModels {

    private CopycatClientModels() {}

    public static NonNullFunction<BakedModel, ? extends BakedModel> fullBlock() {
        return m -> new CopycatBoxModel(m, s -> CopycatFullBlock.FULL_CUBE);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> shape() {
        return m -> new CopycatBoxModel(m, s -> ((CopycatShapeBlock) s.getBlock()).getParts(s));
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> multiState() {
        return MultiStateCopycatModel::new;
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> stairs() {
        return m -> new CopycatBoxModel(m, CopycatStairsBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> slope() {
        return m -> new CopycatSlopeModel(m, CopycatSlopeBlock::toSlopeSpec);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> verticalSlope() {
        return m -> new CopycatSlopeModel(m, CopycatVerticalSlopeBlock::toSlopeSpec);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> slopeLayer() {
        return m -> new CopycatSlopeModel(m, CopycatSlopeLayerBlock::toSlopeSpec);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> fence() {
        return m -> new CopycatBoxModel(m, CopycatFenceBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> fenceGate() {
        return m -> new CopycatBoxModel(m, CopycatFenceGateBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> wall() {
        return m -> new CopycatBoxModel(m, CopycatWallBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> pane() {
        return m -> new CopycatBoxModel(m, CopycatPaneBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> door() {
        return m -> new CopycatBoxModel(m, CopycatDoorBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> trapdoor() {
        return m -> new CopycatBoxModel(m, CopycatTrapdoorBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> button() {
        return m -> new CopycatBoxModel(m, CopycatButtonBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> pressurePlate() {
        return m -> new CopycatBoxModel(m, CopycatPressurePlateBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> weightedPressurePlate() {
        return m -> new CopycatBoxModel(m, CopycatWeightedPressurePlateBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> ladder() {
        return m -> new CopycatBoxModel(m, CopycatLadderBlock::getParts);
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> slidingDoor() {
        return CopycatSlidingDoorModel::new;
    }

    public static NonNullFunction<BakedModel, ? extends BakedModel> fluidPipe() {
        return CopycatFluidPipeModel::new;
    }
}
