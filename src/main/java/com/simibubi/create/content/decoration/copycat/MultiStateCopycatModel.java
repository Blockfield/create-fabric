package com.simibubi.create.content.decoration.copycat;

import com.simibubi.create.AllBlocks;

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

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class MultiStateCopycatModel extends CopycatModel {

    public MultiStateCopycatModel(BakedModel originalModel) {
        super(originalModel);
    }

    @Override
    public void emitBlockQuads(
            BlockAndTintGetter blockView,
            BlockState state,
            BlockPos pos,
            Supplier<RandomSource> randomSupplier,
            RenderContext context) {
        if (!(state.getBlock() instanceof MultiStateCopycatBlock multiBlock)) {
            super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
            return;
        }

        MultiStateCopycatBlockEntity.RenderData renderData = null;
        if (blockView instanceof RenderAttachedBlockView attachmentView) {
            Object raw = attachmentView.getBlockEntityRenderAttachment(pos);
            if (raw instanceof MultiStateCopycatBlockEntity.RenderData data) {
                renderData = data;
            }
        }

        CullFaceRemovalData cullFaceRemovalData = new CullFaceRemovalData();
        for (Direction cullFace : Iterate.directions) {
            if (multiBlock.shouldFaceAlwaysRender(state, cullFace)) {
                cullFaceRemovalData.remove(cullFace);
            }
        }

        Map<String, List<CopycatPart>> partMap = multiBlock.getPartMap(state);
        BlockState baseState = AllBlocks.COPYCAT_BASE.getDefaultState();

        for (Map.Entry<String, List<CopycatPart>> entry : partMap.entrySet()) {
            List<CopycatPart> parts = entry.getValue();
            if (parts.isEmpty()) continue;

            BlockState material =
                    renderData != null ? renderData.getMaterial(entry.getKey()) : baseState;
            OcclusionData occlusionData = new OcclusionData();
            gatherOcclusionData(blockView, pos, state, material, occlusionData, multiBlock);

            boolean shouldTransform = material != baseState;
            if (shouldTransform) context.pushTransform(MaterialFixer.create(material));
            try {
                CopycatBoxModel.emitParts(
                        blockView,
                        pos,
                        randomSupplier,
                        context,
                        material,
                        parts,
                        cullFaceRemovalData,
                        occlusionData);
            } finally {
                if (shouldTransform) context.popTransform();
            }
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
        if (data instanceof MultiStateCopycatBlockEntity.RenderData renderData) {
            return getIcon(getModelOf(getMaterial(renderData.primary())), null);
        }
        return super.getParticleIcon(data);
    }
}
