package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatBoxModel;
import com.simibubi.create.content.decoration.copycat.CopycatModel;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;

import net.createmod.catnip.data.Iterate;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.function.Supplier;

/**
 * Chunk-mesh FRAPI model for closed copycat sliding/folding doors. Upper halves read render data
 * from the lower half's block entity.
 */
public class CopycatSlidingDoorModel extends CopycatModel {

    public CopycatSlidingDoorModel(BakedModel originalModel) {
        super(originalModel);
    }

    @Override
    public void emitBlockQuads(
            BlockAndTintGetter blockView,
            BlockState state,
            BlockPos pos,
            Supplier<RandomSource> randomSupplier,
            RenderContext context) {
        BlockPos dataPos =
                state.getOptionalValue(DoorBlock.HALF).orElse(DoubleBlockHalf.LOWER)
                                == DoubleBlockHalf.UPPER
                        ? pos.below()
                        : pos;
        BlockState material = AllBlocks.COPYCAT_BASE.getDefaultState();
        if (blockView instanceof RenderAttachedBlockView attachmentView
                && attachmentView.getBlockEntityRenderAttachment(dataPos)
                        instanceof BlockState mat) {
            material = mat;
        }

        OcclusionData occlusionData = new OcclusionData();
        CullFaceRemovalData cullFaceRemovalData = new CullFaceRemovalData();
        if (state.getBlock() instanceof ICopycatBlock cb) {
            gatherOcclusionData(blockView, pos, state, material, occlusionData, cb);
            for (Direction cullFace : Iterate.directions) {
                if (cb.shouldFaceAlwaysRender(state, cullFace)) {
                    cullFaceRemovalData.remove(cullFace);
                }
            }
        }

        boolean shouldTransform = material != AllBlocks.COPYCAT_BASE.getDefaultState();
        if (shouldTransform) context.pushTransform(MaterialFixer.create(material));
        try {
            CopycatBoxModel.emitParts(
                    blockView,
                    pos,
                    randomSupplier,
                    context,
                    material,
                    CopycatDoorBlock.getParts(state.setValue(DoorBlock.OPEN, false)),
                    cullFaceRemovalData,
                    occlusionData);
        } finally {
            if (shouldTransform) context.popTransform();
        }
    }

    @Override
    protected void emitBlockQuadsInner(
            BlockAndTintGetter blockView,
            BlockState state,
            BlockPos pos,
            Supplier<RandomSource> randomSupplier,
            RenderContext context,
            BlockState material,
            CullFaceRemovalData cullFaceRemovalData,
            OcclusionData occlusionData) {
        // Handled in emitBlockQuads
    }
}
