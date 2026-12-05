package com.simibubi.create.content.decoration.copycat;

import static net.createmod.catnip.render.SpriteShiftEntry.getUnInterpolatedU;
import static net.createmod.catnip.render.SpriteShiftEntry.getUnInterpolatedV;

import com.simibubi.create.foundation.model.BakedModelHelper;
import com.simibubi.create.foundation.model.BakedQuadHelper;

import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.SpriteFinder;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;
import java.util.function.Supplier;

public class CopycatSlopeModel extends CopycatModel {

    private final Function<BlockState, CopycatSlopeSpec> specProvider;

    public CopycatSlopeModel(
            BakedModel originalModel, Function<BlockState, CopycatSlopeSpec> specProvider) {
        super(originalModel);
        this.specProvider = specProvider;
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
        CopycatSlopeSpec spec = specProvider.apply(state);
        BakedModel model = getModelOf(material);
        SpriteFinder spriteFinder =
                SpriteFinder.get(
                        Minecraft.getInstance()
                                .getModelManager()
                                .getAtlas(InventoryMenu.BLOCK_ATLAS));
        MeshBuilder meshBuilder = RendererAccess.INSTANCE.getRenderer().meshBuilder();
        QuadEmitter emitter = meshBuilder.getEmitter();

        if (spec instanceof CopycatSlopeSpec.Horizontal hs) {
            emitHorizontal(
                    blockView,
                    pos,
                    randomSupplier,
                    context,
                    material,
                    model,
                    spriteFinder,
                    emitter,
                    hs,
                    cullFaceRemovalData,
                    occlusionData);
        } else if (spec instanceof CopycatSlopeSpec.Vertical vs) {
            emitVertical(
                    blockView,
                    pos,
                    randomSupplier,
                    context,
                    material,
                    model,
                    spriteFinder,
                    emitter,
                    vs,
                    cullFaceRemovalData,
                    occlusionData);
        }

        context.meshConsumer().accept(meshBuilder.build());
    }

    private static void emitHorizontal(
            BlockAndTintGetter blockView,
            BlockPos pos,
            Supplier<RandomSource> randomSupplier,
            RenderContext context,
            BlockState material,
            BakedModel model,
            SpriteFinder spriteFinder,
            QuadEmitter emitter,
            CopycatSlopeSpec.Horizontal spec,
            CullFaceRemovalData cullFaceRemovalData,
            OcclusionData occlusionData) {
        Direction facing = spec.facing();
        Direction opp = facing.getOpposite();
        boolean top = spec.half() == Half.TOP;
        float low = spec.lowFrac();
        float high = spec.highFrac();
        float dy = high - low;

        Direction baseFace = top ? Direction.UP : Direction.DOWN;
        Direction slopedFace = top ? Direction.DOWN : Direction.UP;

        Vec3 slopeNormal =
                new Vec3(-facing.getStepX() * dy, top ? -1.0 : 1.0, -facing.getStepZ() * dy)
                        .normalize();

        context.pushTransform(
                quad -> {
                    Direction face = quad.lightFace();
                    RenderMaterial quadMaterial = quad.material();

                    if (face == opp && low <= 1e-4f) return false;
                    if (face != slopedFace && occlusionData.isOccluded(face)) return false;

                    quad.copyTo(emitter);
                    emitter.material(quadMaterial);
                    TextureAtlasSprite sprite = spriteFinder.find(emitter, 0);

                    if (face == baseFace) {
                        if (cullFaceRemovalData.shouldRemove(face)) emitter.cullFace(null);
                        emitter.emit();
                        return false;
                    }

                    if (face == facing) {
                        if (high < 1f - 1e-4f) {
                            AABB crop =
                                    top
                                            ? new AABB(0, 1.0 - high, 0, 1, 1, 1)
                                            : new AABB(0, 0, 0, 1, high, 1);
                            BakedModelHelper.cropAndMove(emitter, sprite, crop, Vec3.ZERO);
                        }
                        if (cullFaceRemovalData.shouldRemove(face)) emitter.cullFace(null);
                        emitter.emit();
                        return false;
                    }

                    if (face == opp) {
                        AABB crop =
                                top
                                        ? new AABB(0, 1.0 - low, 0, 1, 1, 1)
                                        : new AABB(0, 0, 0, 1, low, 1);
                        BakedModelHelper.cropAndMove(emitter, sprite, crop, Vec3.ZERO);
                        if (cullFaceRemovalData.shouldRemove(face)) emitter.cullFace(null);
                        emitter.emit();
                        return false;
                    }

                    if (face == slopedFace) {
                        emitter.cullFace(null);
                        for (int v = 0; v < 4; v++) {
                            float x = emitter.x(v);
                            float z = emitter.z(v);
                            float t = tAlong(facing, x, z);
                            float h = low + t * dy;
                            float newY = top ? (1f - h) : h;
                            emitter.pos(v, x, newY, z);
                            emitter.normal(
                                    v,
                                    (float) slopeNormal.x,
                                    (float) slopeNormal.y,
                                    (float) slopeNormal.z);
                        }
                        emitter.emit();
                        return false;
                    }

                    // Side triangular/trapezoidal faces
                    UvFrame uv = UvFrame.from(emitter, sprite);
                    for (int v = 0; v < 4; v++) {
                        Vec3 xyz = BakedQuadHelper.getXYZ(emitter, v);
                        boolean movable = top ? (xyz.y < 0.5) : (xyz.y > 0.5);
                        if (!movable) continue;
                        float t = tAlong(facing, (float) xyz.x, (float) xyz.z);
                        float h = low + t * dy;
                        double newY = top ? (1.0 - h) : h;
                        Vec3 newXyz = new Vec3(xyz.x, newY, xyz.z);
                        uv.moveVertex(emitter, v, xyz, newXyz);
                    }
                    if (cullFaceRemovalData.shouldRemove(face)) emitter.cullFace(null);
                    emitter.emit();
                    return false;
                });
        try {
            ((FabricBakedModel) model)
                    .emitBlockQuads(blockView, material, pos, randomSupplier, context);
        } finally {
            context.popTransform();
        }
    }

    private static void emitVertical(
            BlockAndTintGetter blockView,
            BlockPos pos,
            Supplier<RandomSource> randomSupplier,
            RenderContext context,
            BlockState material,
            BakedModel model,
            SpriteFinder spriteFinder,
            QuadEmitter emitter,
            CopycatSlopeSpec.Vertical spec,
            CullFaceRemovalData cullFaceRemovalData,
            OcclusionData occlusionData) {
        Direction facing = spec.facing();
        Direction side = facing.getClockWise();
        Direction oppFacing = facing.getOpposite();
        Direction oppSide = side.getOpposite();

        Vec3 diagNormal =
                new Vec3(
                                oppFacing.getStepX() + oppSide.getStepX(),
                                0,
                                oppFacing.getStepZ() + oppSide.getStepZ())
                        .normalize();

        context.pushTransform(
                quad -> {
                    Direction face = quad.lightFace();
                    RenderMaterial quadMaterial = quad.material();

                    if (face == oppSide) return false;
                    if (face != oppFacing && occlusionData.isOccluded(face)) return false;

                    quad.copyTo(emitter);
                    emitter.material(quadMaterial);
                    TextureAtlasSprite sprite = spriteFinder.find(emitter, 0);

                    if (face == facing || face == side) {
                        if (cullFaceRemovalData.shouldRemove(face)) emitter.cullFace(null);
                        emitter.emit();
                        return false;
                    }

                    if (face == oppFacing) {
                        emitter.cullFace(null);
                        for (int v = 0; v < 4; v++) {
                            float x = emitter.x(v);
                            float y = emitter.y(v);
                            float z = emitter.z(v);
                            if (tAlong(oppSide, x, z) > 0.5f) {
                                x += facing.getStepX();
                                z += facing.getStepZ();
                            }
                            emitter.pos(v, x, y, z);
                            emitter.normal(
                                    v,
                                    (float) diagNormal.x,
                                    (float) diagNormal.y,
                                    (float) diagNormal.z);
                        }
                        emitter.emit();
                        return false;
                    }

                    // UP and DOWN triangular caps: pull the (oppFacing, oppSide) corner to
                    // (facing, oppSide)
                    UvFrame uv = UvFrame.from(emitter, sprite);
                    for (int v = 0; v < 4; v++) {
                        Vec3 xyz = BakedQuadHelper.getXYZ(emitter, v);
                        if (tAlong(oppFacing, (float) xyz.x, (float) xyz.z) > 0.5f
                                && tAlong(oppSide, (float) xyz.x, (float) xyz.z) > 0.5f) {
                            Vec3 newXyz =
                                    new Vec3(
                                            xyz.x + facing.getStepX(),
                                            xyz.y,
                                            xyz.z + facing.getStepZ());
                            uv.moveVertex(emitter, v, xyz, newXyz);
                        }
                    }
                    if (cullFaceRemovalData.shouldRemove(face)) emitter.cullFace(null);
                    emitter.emit();
                    return false;
                });
        try {
            ((FabricBakedModel) model)
                    .emitBlockQuads(blockView, material, pos, randomSupplier, context);
        } finally {
            context.popTransform();
        }
    }

    private static float tAlong(Direction dir, float x, float z) {
        return switch (dir) {
            case SOUTH -> z;
            case NORTH -> 1f - z;
            case EAST -> x;
            case WEST -> 1f - x;
            default -> 0f;
        };
    }

    private record UvFrame(
            TextureAtlasSprite sprite, Vec3 uAxis, Vec3 vAxis, float uScale, float vScale) {
        static UvFrame from(MutableQuadView quad, TextureAtlasSprite sprite) {
            Vec3 xyz0 = BakedQuadHelper.getXYZ(quad, 0);
            Vec3 xyz1 = BakedQuadHelper.getXYZ(quad, 1);
            Vec3 xyz2 = BakedQuadHelper.getXYZ(quad, 2);
            Vec3 xyz3 = BakedQuadHelper.getXYZ(quad, 3);

            Vec3 uAxis = xyz3.add(xyz2).scale(.5);
            Vec3 vAxis = xyz1.add(xyz2).scale(.5);
            Vec3 center = xyz3.add(xyz2).add(xyz0).add(xyz1).scale(.25);

            float u0 = quad.spriteU(0, 0);
            float u3 = quad.spriteU(3, 0);
            float v0 = quad.spriteV(0, 0);
            float v1 = quad.spriteV(1, 0);

            double d30 = xyz3.distanceTo(xyz0);
            double d10 = xyz1.distanceTo(xyz0);
            float uScale =
                    d30 > 1e-5
                            ? (float)
                                    Math.round(
                                            (getUnInterpolatedU(sprite, u3)
                                                            - getUnInterpolatedU(sprite, u0))
                                                    / d30)
                            : 0f;
            float vScale =
                    d10 > 1e-5
                            ? (float)
                                    Math.round(
                                            (getUnInterpolatedV(sprite, v1)
                                                            - getUnInterpolatedV(sprite, v0))
                                                    / d10)
                            : 0f;

            if (uScale == 0 && d10 > 1e-5 && d30 > 1e-5) {
                float v3 = quad.spriteV(3, 0);
                float u1 = quad.spriteU(1, 0);
                uAxis = xyz1.add(xyz2).scale(.5);
                vAxis = xyz3.add(xyz2).scale(.5);
                uScale =
                        (float)
                                Math.round(
                                        (getUnInterpolatedU(sprite, u1)
                                                        - getUnInterpolatedU(sprite, u0))
                                                / d10);
                vScale =
                        (float)
                                Math.round(
                                        (getUnInterpolatedV(sprite, v3)
                                                        - getUnInterpolatedV(sprite, v0))
                                                / d30);
            }

            Vec3 uDir = uAxis.subtract(center);
            Vec3 vDir = vAxis.subtract(center);
            return new UvFrame(
                    sprite,
                    uDir.lengthSqr() > 1e-8 ? uDir.normalize() : Vec3.ZERO,
                    vDir.lengthSqr() > 1e-8 ? vDir.normalize() : Vec3.ZERO,
                    uScale,
                    vScale);
        }

        void moveVertex(MutableQuadView quad, int vertex, Vec3 oldXyz, Vec3 newXyz) {
            Vec3 diff = newXyz.subtract(oldXyz);
            if (diff.lengthSqr() > 0) {
                float u = quad.spriteU(vertex, 0);
                float v = quad.spriteV(vertex, 0);
                float uDiff = (float) uAxis.dot(diff) * uScale;
                float vDiff = (float) vAxis.dot(diff) * vScale;
                quad.sprite(
                        vertex,
                        0,
                        sprite.getU(getUnInterpolatedU(sprite, u) + uDiff),
                        sprite.getV(getUnInterpolatedV(sprite, v) + vDiff));
            }
            BakedQuadHelper.setXYZ(quad, vertex, newXyz);
        }
    }
}
