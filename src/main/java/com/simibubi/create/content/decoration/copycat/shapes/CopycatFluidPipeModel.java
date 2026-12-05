package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatBoxModel;
import com.simibubi.create.content.decoration.copycat.CopycatModel;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;

import net.createmod.catnip.data.Iterate;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public class CopycatFluidPipeModel extends CopycatModel {

    public CopycatFluidPipeModel(BakedModel originalModel) {
        super(originalModel);
    }

    @Override
    public void emitBlockQuads(
            BlockAndTintGetter blockView,
            BlockState state,
            BlockPos pos,
            Supplier<RandomSource> randomSupplier,
            RenderContext context) {
        BlockState material = AllBlocks.COPYCAT_BASE.getDefaultState();
        if (blockView instanceof RenderAttachedBlockView attachmentView) {
            Object raw = attachmentView.getBlockEntityRenderAttachment(pos);
            if (raw instanceof CopycatFluidPipeBlockEntity.RenderData data) {
                material = CopycatModel.getMaterial(data.material());
            } else if (raw instanceof BlockState mat) {
                material = mat;
            }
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
                    CopycatFluidPipeBlock.getParts(state),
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

    @Override
    public TextureAtlasSprite getParticleIcon(Object data) {
        if (data instanceof CopycatFluidPipeBlockEntity.RenderData pipeData) {
            return getIcon(getModelOf(getMaterial(pipeData.material())), null);
        }
        return super.getParticleIcon(data);
    }
}
