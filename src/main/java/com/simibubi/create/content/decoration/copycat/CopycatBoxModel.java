package com.simibubi.create.content.decoration.copycat;

import com.simibubi.create.foundation.model.BakedModelHelper;

import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.SpriteFinder;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public class CopycatBoxModel extends CopycatModel {

    private static final double EPS = 1e-4;

    private final Function<BlockState, List<CopycatPart>> partProvider;

    public CopycatBoxModel(
            BakedModel originalModel, Function<BlockState, List<CopycatPart>> partProvider) {
        super(originalModel);
        this.partProvider = partProvider;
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
        List<CopycatPart> parts = partProvider.apply(state);
        emitParts(
                blockView,
                pos,
                randomSupplier,
                context,
                material,
                parts,
                cullFaceRemovalData,
                occlusionData);
    }

    public static void emitParts(
            BlockAndTintGetter blockView,
            BlockPos pos,
            Supplier<RandomSource> randomSupplier,
            RenderContext context,
            BlockState material,
            List<CopycatPart> parts,
            CullFaceRemovalData cullFaceRemovalData,
            OcclusionData occlusionData) {
        if (parts.isEmpty()) return;

        BakedModel model = getModelOf(material);

        // Fast path for a full 16x16x16 cube with no skipped faces
        if (parts.size() == 1 && isFullCube(parts.get(0))) {
            context.pushTransform(
                    quad -> {
                        Direction cull = quad.cullFace();
                        if (cull != null) {
                            if (cullFaceRemovalData.shouldRemove(cull)) {
                                quad.cullFace(null);
                            } else if (occlusionData.isOccluded(cull)) {
                                return false;
                            }
                        }
                        return true;
                    });
            try {
                ((FabricBakedModel) model)
                        .emitBlockQuads(blockView, material, pos, randomSupplier, context);
            } finally {
                context.popTransform();
            }
            return;
        }

        SpriteFinder spriteFinder =
                SpriteFinder.get(
                        Minecraft.getInstance()
                                .getModelManager()
                                .getAtlas(InventoryMenu.BLOCK_ATLAS));
        MeshBuilder meshBuilder = RendererAccess.INSTANCE.getRenderer().meshBuilder();
        QuadEmitter emitter = meshBuilder.getEmitter();

        // Precompute per-part axis spans outside the per-quad lambda
        AxisSpan[][] xSpans = new AxisSpan[parts.size()][];
        AxisSpan[][] ySpans = new AxisSpan[parts.size()][];
        AxisSpan[][] zSpans = new AxisSpan[parts.size()][];
        for (int i = 0; i < parts.size(); i++) {
            CopycatPart p = parts.get(i);
            xSpans[i] = splitAxis(p.minX(), p.maxX());
            ySpans[i] = splitAxis(p.minY(), p.maxY());
            zSpans[i] = splitAxis(p.minZ(), p.maxZ());
        }

        context.pushTransform(
                quad -> {
                    Direction face = quad.lightFace();
                    RenderMaterial quadMaterial = quad.material();

                    for (int i = 0; i < parts.size(); i++) {
                        CopycatPart part = parts.get(i);
                        if (part.skips(face)) continue;

                        boolean onOuterFace = isOnOuterBoundary(part, face);
                        if (onOuterFace && occlusionData.isOccluded(face)) continue;

                        Direction emittedCull =
                                (onOuterFace && !cullFaceRemovalData.shouldRemove(face))
                                        ? quad.cullFace()
                                        : null;

                        for (AxisSpan xs : xSpans[i]) {
                            if (xs.skipNeg && face == Direction.WEST) continue;
                            if (xs.skipPos && face == Direction.EAST) continue;

                            for (AxisSpan ys : ySpans[i]) {
                                if (ys.skipNeg && face == Direction.DOWN) continue;
                                if (ys.skipPos && face == Direction.UP) continue;

                                for (AxisSpan zs : zSpans[i]) {
                                    if (zs.skipNeg && face == Direction.NORTH) continue;
                                    if (zs.skipPos && face == Direction.SOUTH) continue;

                                    AABB crop =
                                            new AABB(
                                                    xs.cropMin,
                                                    ys.cropMin,
                                                    zs.cropMin,
                                                    xs.cropMax,
                                                    ys.cropMax,
                                                    zs.cropMax);
                                    Vec3 move = new Vec3(xs.move, ys.move, zs.move);

                                    quad.copyTo(emitter);
                                    emitter.material(quadMaterial);
                                    emitter.cullFace(emittedCull);
                                    BakedModelHelper.cropAndMove(
                                            emitter, spriteFinder.find(emitter, 0), crop, move);
                                    emitter.emit();
                                }
                            }
                        }
                    }

                    return false;
                });
        try {
            ((FabricBakedModel) model)
                    .emitBlockQuads(blockView, material, pos, randomSupplier, context);
        } finally {
            context.popTransform();
        }
        context.meshConsumer().accept(meshBuilder.build());
    }

    private static boolean isFullCube(CopycatPart part) {
        return part.skipFacesMask() == 0
                && part.minX() <= EPS
                && part.minY() <= EPS
                && part.minZ() <= EPS
                && part.maxX() >= 16.0 - EPS
                && part.maxY() >= 16.0 - EPS
                && part.maxZ() >= 16.0 - EPS;
    }

    private static boolean isOnOuterBoundary(CopycatPart part, Direction face) {
        return switch (face) {
            case DOWN -> part.minY() <= EPS;
            case UP -> part.maxY() >= 16.0 - EPS;
            case NORTH -> part.minZ() <= EPS;
            case SOUTH -> part.maxZ() >= 16.0 - EPS;
            case WEST -> part.minX() <= EPS;
            case EAST -> part.maxX() >= 16.0 - EPS;
        };
    }

    private static AxisSpan[] splitAxis(double minPx, double maxPx) {
        if (minPx <= EPS && maxPx >= 16.0 - EPS) {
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
