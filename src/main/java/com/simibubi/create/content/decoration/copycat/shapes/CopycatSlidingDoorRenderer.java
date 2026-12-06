package com.simibubi.create.content.decoration.copycat.shapes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.decoration.copycat.CopycatModel;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.model.BakedModelHelper;

import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.AngleHelper;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CopycatSlidingDoorRenderer
        extends SafeBlockEntityRenderer<CopycatSlidingDoorBlockEntity> {

    private static final int MAX_CACHE = 256;

    private enum PanelKind {
        SLIDING_FULL(0, 16, 13, 16, 0, 0),
        FOLD_LEFT(0, 8, 13, 16, 0, -16),
        FOLD_RIGHT(8, 16, 13, 16, -8, -16);
        final double minX, maxX, minZ, maxZ, shiftX, shiftZ;

        PanelKind(
                double minX, double maxX, double minZ, double maxZ, double shiftX, double shiftZ) {
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.shiftX = shiftX;
            this.shiftZ = shiftZ;
        }
    }

    private record CacheKey(BlockState material, BakedModel model, PanelKind kind) {}

    private static final Map<CacheKey, BakedModel> PANEL_CACHE = new ConcurrentHashMap<>();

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

        int upperLight =
                be.getLevel() != null
                        ? LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above())
                        : light;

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
                    upperLight,
                    overlay);
            return;
        }

        Vec3 offset =
                Vec3.atLowerCornerOf(movementDirection.getNormal())
                        .scale(value * value * 13 / 16f)
                        .add(Vec3.atLowerCornerOf(facing.getNormal()).scale(value2 * 1 / 32f));
        BakedModel panelModel = getCroppedPanel(material, materialModel, PanelKind.SLIDING_FULL);

        for (int half = 0; half < 2; half++) {
            ms.pushPose();
            ms.translate(offset.x, half == 1 ? 1 - 1 / 512f : 0, offset.z);
            ms.translate(0.5, 0, 0.5);
            ms.mulPose(Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(facing.getOpposite())));
            ms.translate(-0.5, 0, -0.5);
            Minecraft.getInstance()
                    .getBlockRenderer()
                    .getModelRenderer()
                    .renderModel(
                            ms.last(),
                            vb,
                            material,
                            panelModel,
                            r,
                            g,
                            b,
                            half == 1 ? upperLight : light,
                            overlay);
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
            int lowerLight,
            int upperLight,
            int overlay) {
        float f = flip ? -1f : 1f;
        float angle1 = 91f * f * value * value;
        float angle2 = -181f * f * value * value;

        BakedModel leftLeaf = getCroppedPanel(material, materialModel, PanelKind.FOLD_LEFT);
        BakedModel rightLeaf = getCroppedPanel(material, materialModel, PanelKind.FOLD_RIGHT);
        Vec3 push = Vec3.atLowerCornerOf(facing.getNormal()).scale(value2 * 1 / 32f);

        for (int half = 0; half < 2; half++) {
            int halfLight = half == 1 ? upperLight : lowerLight;
            for (int leaf = 0; leaf < 2; leaf++) {
                BakedModel leafModel = ((leaf == 0) ^ flip) ? leftLeaf : rightLeaf;
                ms.pushPose();
                ms.translate(push.x, half == 1 ? 1 - 1 / 512f : -1 / 512f, push.z);
                ms.translate(0.5, 0, 0.5);
                ms.mulPose(
                        Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(facing.getOpposite())));
                ms.translate(-0.5, 0, -0.5);

                // Hinge sits at the outer back edge (z = 1.0, x = 0 for LEFT or x = 1 for RIGHT).
                // Leaf meshes span x in [0, 0.5], z in [-DOOR_THICKNESS, 0].
                if (flip) ms.translate(1.0, 0, 0);
                ms.translate(0, 0, 1.0);
                ms.mulPose(Axis.YP.rotationDegrees(angle1));
                if (leaf == 1) {
                    ms.translate(flip ? -0.5 : 0.5, 0, 0);
                    ms.mulPose(Axis.YP.rotationDegrees(angle2));
                }
                if (flip) ms.translate(-0.5, 0, 0);

                Minecraft.getInstance()
                        .getBlockRenderer()
                        .getModelRenderer()
                        .renderModel(
                                ms.last(), vb, material, leafModel, r, g, b, halfLight, overlay);
                ms.popPose();
            }
        }
    }

    private static BakedModel getCroppedPanel(
            BlockState material, BakedModel materialModel, PanelKind kind) {
        CacheKey key = new CacheKey(material, materialModel, kind);
        BakedModel cached = PANEL_CACHE.get(key);
        if (cached != null) return cached;
        if (PANEL_CACHE.size() >= MAX_CACHE) PANEL_CACHE.clear();
        BakedModel built = buildCroppedPanel(material, materialModel, kind);
        PANEL_CACHE.put(key, built);
        return built;
    }

    private static BakedModel buildCroppedPanel(
            BlockState material, BakedModel materialModel, PanelKind kind) {
        RandomSource random = RandomSource.create();
        List<BakedQuad> sourceQuads = new ArrayList<>();
        for (Direction dir : Iterate.directions) {
            random.setSeed(42L);
            sourceQuads.addAll(materialModel.getQuads(material, dir, random));
        }
        random.setSeed(42L);
        sourceQuads.addAll(materialModel.getQuads(material, null, random));

        var renderer = RendererAccess.INSTANCE.getRenderer();
        if (renderer == null || sourceQuads.isEmpty()) return materialModel;

        MeshBuilder meshBuilder = renderer.meshBuilder();
        QuadEmitter emitter = meshBuilder.getEmitter();
        var defaultMaterial = renderer.materialFinder().find();

        AxisSpan[] xSpans = splitAxis(kind.minX, kind.maxX);
        AxisSpan[] zSpans = splitAxis(kind.minZ, kind.maxZ);
        double shiftX = kind.shiftX / 16.0;
        double shiftZ = kind.shiftZ / 16.0;

        List<BakedQuad> outQuads = new ArrayList<>();
        for (BakedQuad quad : sourceQuads) {
            Direction face = quad.getDirection();
            for (AxisSpan xs : xSpans) {
                if (xs.skipNeg && face == Direction.WEST) continue;
                if (xs.skipPos && face == Direction.EAST) continue;
                for (AxisSpan zs : zSpans) {
                    if (zs.skipNeg && face == Direction.NORTH) continue;
                    if (zs.skipPos && face == Direction.SOUTH) continue;

                    AABB crop = new AABB(xs.cropMin, 0.0, zs.cropMin, xs.cropMax, 1.0, zs.cropMax);
                    Vec3 move = new Vec3(xs.move + shiftX, 0.0, zs.move + shiftZ);

                    emitter.fromVanilla(quad, defaultMaterial, null);
                    BakedModelHelper.cropAndMove(emitter, quad.getSprite(), crop, move);
                    outQuads.add(emitter.toBakedQuad(quad.getSprite()));
                }
            }
        }

        Map<Direction, List<BakedQuad>> emptyCulled = new EnumMap<>(Direction.class);
        for (Direction dir : Iterate.directions) emptyCulled.put(dir, List.of());

        return new SimpleBakedModel(
                outQuads,
                emptyCulled,
                materialModel.useAmbientOcclusion(),
                materialModel.usesBlockLight(),
                materialModel.isGui3d(),
                materialModel.getParticleIcon(),
                ItemTransforms.NO_TRANSFORMS,
                ItemOverrides.EMPTY);
    }

    private static AxisSpan[] splitAxis(double minPx, double maxPx) {
        if (minPx <= 1e-4 && maxPx >= 16.0 - 1e-4) {
            return new AxisSpan[] {new AxisSpan(0.0, 1.0, 0.0, false, false)};
        }
        double width = maxPx - minPx;
        double low = width >= 2.0 ? Math.floor(width / 2.0) : width / 2.0;
        double high = width - low;
        return new AxisSpan[] {
            new AxisSpan(0.0, low / 16.0, minPx / 16.0, false, true),
            new AxisSpan((16.0 - high) / 16.0, 1.0, (maxPx - 16.0) / 16.0, true, false)
        };
    }

    private record AxisSpan(
            double cropMin, double cropMax, double move, boolean skipNeg, boolean skipPos) {}
}
