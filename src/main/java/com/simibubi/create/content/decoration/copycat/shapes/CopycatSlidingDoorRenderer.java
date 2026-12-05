package com.simibubi.create.content.decoration.copycat.shapes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.decoration.copycat.CopycatModel;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.math.AngleHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.Vec3;

public class CopycatSlidingDoorRenderer
        extends SafeBlockEntityRenderer<CopycatSlidingDoorBlockEntity> {

    private static final float DOOR_THICKNESS = 3f / 16f;

    public CopycatSlidingDoorRenderer(Context context) {}

    @Override
    protected void renderSafe(
            CopycatSlidingDoorBlockEntity be,
            float partialTicks,
            PoseStack ms,
            MultiBufferSource buffer,
            int light,
            int overlay) {
        BlockState blockState = be.getBlockState();
        if (!be.shouldRenderSpecial(blockState)) return;

        BlockState material = CopycatModel.getMaterial(be.getMaterial());
        BakedModel materialModel = CopycatModel.getModelOf(material);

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
        VertexConsumer vb = buffer.getBuffer(renderType);

        Direction facing = blockState.getValue(DoorBlock.FACING);
        Direction movementDirection = facing.getClockWise();
        if (blockState.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT)
            movementDirection = movementDirection.getOpposite();

        float value = be.getAnimationValue(partialTicks);
        float value2 = Mth.clamp(value * 10, 0, 1);

        if (((SlidingDoorBlock) blockState.getBlock()).isFoldingDoor()) {
            renderFolding(
                    ms,
                    vb,
                    material,
                    materialModel,
                    facing,
                    blockState.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT,
                    value,
                    value2,
                    r,
                    g,
                    b,
                    light,
                    overlay);
            return;
        }

        Vec3 offset =
                Vec3.atLowerCornerOf(movementDirection.getNormal())
                        .scale(value * value * 13 / 16f)
                        .add(Vec3.atLowerCornerOf(facing.getNormal()).scale(value2 * 1 / 32f));

        for (int half = 0; half < 2; half++) {
            ms.pushPose();
            ms.translate(offset.x, half == 1 ? 1 - 1 / 512f : 0, offset.z);
            orientDoorPanel(ms, facing);
            ms.scale(1f, 1f, DOOR_THICKNESS);
            Minecraft.getInstance()
                    .getBlockRenderer()
                    .getModelRenderer()
                    .renderModel(ms.last(), vb, material, materialModel, r, g, b, light, overlay);
            ms.popPose();
        }
    }

    private static void renderFolding(
            PoseStack ms,
            VertexConsumer vb,
            BlockState material,
            BakedModel materialModel,
            Direction facing,
            boolean flip,
            float value,
            float value2,
            float r,
            float g,
            float b,
            int light,
            int overlay) {
        float f = flip ? -1f : 1f;
        float angle1 = 91f * f * value * value;
        float angle2 = -181f * f * value * value;

        for (int half = 0; half < 2; half++) {
            for (int leaf = 0; leaf < 2; leaf++) {
                ms.pushPose();
                Vec3 push = Vec3.atLowerCornerOf(facing.getNormal()).scale(value2 * 1 / 32f);
                ms.translate(push.x, half == 1 ? 1 - 1 / 512f : -1 / 512f, push.z);
                ms.translate(0.5, 0, 0.5);
                ms.mulPose(Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(facing)));
                ms.translate(-0.5, 0, -0.5);

                // Hinge sits at x=0 (left) or x=1 (right), z=1-DOOR_THICKNESS
                if (flip) ms.translate(1.0, 0, 0);
                ms.translate(0, 0, 1.0 - DOOR_THICKNESS);
                ms.mulPose(Axis.YP.rotationDegrees(angle1));
                if (leaf == 1) {
                    ms.translate(flip ? -0.5 : 0.5, 0, 0);
                    ms.mulPose(Axis.YP.rotationDegrees(angle2));
                }
                if (flip) ms.translate(-0.5, 0, 0);
                ms.scale(0.5f, 1f, DOOR_THICKNESS);
                Minecraft.getInstance()
                        .getBlockRenderer()
                        .getModelRenderer()
                        .renderModel(
                                ms.last(), vb, material, materialModel, r, g, b, light, overlay);
                ms.popPose();
            }
        }
    }

    private static void orientDoorPanel(PoseStack ms, Direction facing) {
        ms.translate(0.5, 0, 0.5);
        ms.mulPose(Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(facing)));
        ms.translate(-0.5, 0, 0.5 - DOOR_THICKNESS);
    }
}
