package com.simibubi.create.content.decoration.copycat.shapes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.decoration.copycat.CopycatModel;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.model.BakedModelHelper;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;

import org.joml.Quaternionf;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CopycatKineticBlockEntityRenderer
        extends KineticBlockEntityRenderer<CopycatKineticBlockEntity> {

    private record CacheKey(BakedModel template, TextureAtlasSprite targetSprite) {}

    private static final int MAX_CACHE = 256;
    private static final Map<CacheKey, BakedModel> MODEL_CACHE = new ConcurrentHashMap<>();

    public CopycatKineticBlockEntityRenderer(Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(
            CopycatKineticBlockEntity be,
            float partialTicks,
            PoseStack ms,
            MultiBufferSource buffer,
            int light,
            int overlay) {
        BlockState state = be.getBlockState();
        BlockState material = CopycatModel.getMaterial(be.getMaterial());
        TextureAtlasSprite materialSprite = CopycatModel.getModelOf(material).getParticleIcon();

        int tint =
                Minecraft.getInstance()
                        .getBlockColors()
                        .getColor(material, be.getLevel(), be.getBlockPos(), 0);
        float r = tint == -1 ? 1f : ((tint >> 16) & 0xFF) / 255f;
        float g = tint == -1 ? 1f : ((tint >> 8) & 0xFF) / 255f;
        float b = tint == -1 ? 1f : (tint & 0xFF) / 255f;

        RenderType chunkType = ItemBlockRenderTypes.getChunkRenderType(material);
        RenderType renderType =
                chunkType == RenderType.translucent()
                        ? Sheets.translucentCullBlockSheet()
                        : RenderType.cutoutMipped();
        VertexConsumer vc = buffer.getBuffer(renderType);

        Axis axis = getRotationAxisOf(be);
        float angle = getAngleForBe(be, be.getBlockPos(), axis);

        if (ICogWheel.isLargeCog(state)) {
            renderRotatingModel(
                    ms,
                    vc,
                    material,
                    swapped(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, materialSprite),
                    axis,
                    angle,
                    r,
                    g,
                    b,
                    light,
                    overlay);
            float shaftAngle =
                    BracketedKineticBlockEntityRenderer.getAngleForLargeCogShaft(be, axis);
            renderRotatingModel(
                    ms,
                    vc,
                    material,
                    swapped(AllPartialModels.COGWHEEL_SHAFT, materialSprite),
                    axis,
                    shaftAngle,
                    r,
                    g,
                    b,
                    light,
                    overlay);
            return;
        }

        PartialModel partial =
                ICogWheel.isSmallCog(state) ? AllPartialModels.COGWHEEL : AllPartialModels.SHAFT;
        renderRotatingModel(
                ms,
                vc,
                material,
                swapped(partial, materialSprite),
                axis,
                angle,
                r,
                g,
                b,
                light,
                overlay);
    }

    private static BakedModel swapped(PartialModel partial, TextureAtlasSprite targetSprite) {
        BakedModel template = partial.get();
        CacheKey key = new CacheKey(template, targetSprite);
        BakedModel cached = MODEL_CACHE.get(key);
        if (cached != null) return cached;
        if (MODEL_CACHE.size() >= MAX_CACHE) MODEL_CACHE.clear();
        BakedModel generated = BakedModelHelper.generateModel(template, s -> targetSprite);
        MODEL_CACHE.put(key, generated);
        return generated;
    }

    private static void renderRotatingModel(
            PoseStack ms,
            VertexConsumer vc,
            BlockState material,
            BakedModel model,
            Axis axis,
            float angleRad,
            float r,
            float g,
            float b,
            int light,
            int overlay) {
        ms.pushPose();
        ms.translate(0.5, 0.5, 0.5);
        // Template models (SHAFT, COGWHEEL, LARGE_COGWHEEL) are authored upright along Y axis
        if (axis == Axis.X) {
            ms.mulPose(new Quaternionf().rotationZ((float) (-Math.PI / 2.0)));
        } else if (axis == Axis.Z) {
            ms.mulPose(new Quaternionf().rotationX((float) (Math.PI / 2.0)));
        }
        ms.mulPose(new Quaternionf().rotationY(angleRad));
        ms.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance()
                .getBlockRenderer()
                .getModelRenderer()
                .renderModel(ms.last(), vc, material, model, r, g, b, light, overlay);
        ms.popPose();
    }
}
