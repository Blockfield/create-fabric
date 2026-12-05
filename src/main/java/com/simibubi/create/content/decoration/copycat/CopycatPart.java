package com.simibubi.create.content.decoration.copycat;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Pixel-space axis-aligned sub-box (coordinates in [0, 16]) shared between VoxelShape collision
 * bounds and FRAPI CopycatBoxModel rendering so hitbox and mesh stay identical.
 */
public record CopycatPart(
        double minX,
        double minY,
        double minZ,
        double maxX,
        double maxY,
        double maxZ,
        int skipFacesMask) {

    public static CopycatPart of(
            double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return new CopycatPart(minX, minY, minZ, maxX, maxY, maxZ, 0);
    }

    public static CopycatPart of(
            double minX,
            double minY,
            double minZ,
            double maxX,
            double maxY,
            double maxZ,
            Direction... skipFaces) {
        int mask = 0;
        for (Direction d : skipFaces) mask |= 1 << d.get3DDataValue();
        return new CopycatPart(minX, minY, minZ, maxX, maxY, maxZ, mask);
    }

    public boolean skips(Direction face) {
        return (skipFacesMask & (1 << face.get3DDataValue())) != 0;
    }

    public VoxelShape toVoxelShape() {
        return Block.box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static VoxelShape toVoxelShape(List<CopycatPart> parts) {
        VoxelShape shape = Shapes.empty();
        for (CopycatPart part : parts) {
            shape = Shapes.or(shape, part.toVoxelShape());
        }
        return shape;
    }

    /** Rotate clockwise around Y by 90*steps degrees (NORTH=0, EAST=1, SOUTH=2, WEST=3). */
    public CopycatPart rotateY(int clockwiseSteps) {
        int steps = Math.floorMod(clockwiseSteps, 4);
        double x0 = minX, z0 = minZ, x1 = maxX, z1 = maxZ;
        int mask = skipFacesMask;
        for (int i = 0; i < steps; i++) {
            double nx0 = 16.0 - z1;
            double nx1 = 16.0 - z0;
            double nz0 = x0;
            double nz1 = x1;
            x0 = nx0;
            x1 = nx1;
            z0 = nz0;
            z1 = nz1;
            mask = rotateMaskY(mask);
        }
        return new CopycatPart(x0, minY, z0, x1, maxY, z1, mask);
    }

    /** Rotate a NORTH-authored part to face the given horizontal direction. */
    public CopycatPart rotateFromNorth(Direction facing) {
        return switch (facing) {
            case NORTH -> this;
            case EAST -> rotateY(1);
            case SOUTH -> rotateY(2);
            case WEST -> rotateY(3);
            default -> this;
        };
    }

    /** Mirror vertically around y=8 (turns a bottom-authored part into a top part). */
    public CopycatPart mirrorY() {
        int newMask = 0;
        for (Direction d : Direction.values()) {
            if (!skips(d)) continue;
            Direction mapped =
                    d == Direction.UP ? Direction.DOWN : (d == Direction.DOWN ? Direction.UP : d);
            newMask |= 1 << mapped.get3DDataValue();
        }
        return new CopycatPart(minX, 16.0 - maxY, minZ, maxX, 16.0 - minY, maxZ, newMask);
    }

    /** Orient a DOWN-resting (facing UP, i.e., bottom-aligned) part to rest against any face. */
    public CopycatPart orientFromUp(Direction facing) {
        return switch (facing) {
            case UP -> this;
            case DOWN -> mirrorY();
            case NORTH ->
                    new CopycatPart(
                            minX,
                            minZ,
                            16.0 - maxY,
                            maxX,
                            maxZ,
                            16.0 - minY,
                            mapMask(
                                    skipFacesMask,
                                    d ->
                                            switch (d) {
                                                case UP -> Direction.NORTH;
                                                case DOWN -> Direction.SOUTH;
                                                case NORTH -> Direction.DOWN;
                                                case SOUTH -> Direction.UP;
                                                default -> d;
                                            }));
            case SOUTH ->
                    new CopycatPart(
                            minX,
                            minZ,
                            minY,
                            maxX,
                            maxZ,
                            maxY,
                            mapMask(
                                    skipFacesMask,
                                    d ->
                                            switch (d) {
                                                case UP -> Direction.SOUTH;
                                                case DOWN -> Direction.NORTH;
                                                case NORTH -> Direction.DOWN;
                                                case SOUTH -> Direction.UP;
                                                default -> d;
                                            }));
            case WEST ->
                    new CopycatPart(
                            16.0 - maxY,
                            minZ,
                            minX,
                            16.0 - minY,
                            maxZ,
                            maxX,
                            mapMask(
                                    skipFacesMask,
                                    d ->
                                            switch (d) {
                                                case UP -> Direction.WEST;
                                                case DOWN -> Direction.EAST;
                                                case NORTH -> Direction.DOWN;
                                                case SOUTH -> Direction.UP;
                                                case WEST -> Direction.NORTH;
                                                case EAST -> Direction.SOUTH;
                                            }));
            case EAST ->
                    new CopycatPart(
                            minY,
                            minZ,
                            minX,
                            maxY,
                            maxZ,
                            maxX,
                            mapMask(
                                    skipFacesMask,
                                    d ->
                                            switch (d) {
                                                case UP -> Direction.EAST;
                                                case DOWN -> Direction.WEST;
                                                case NORTH -> Direction.DOWN;
                                                case SOUTH -> Direction.UP;
                                                case WEST -> Direction.NORTH;
                                                case EAST -> Direction.SOUTH;
                                            }));
        };
    }

    public static List<CopycatPart> rotateAllFromNorth(List<CopycatPart> parts, Direction facing) {
        if (facing == Direction.NORTH) return parts;
        List<CopycatPart> result = new ArrayList<>(parts.size());
        for (CopycatPart part : parts) result.add(part.rotateFromNorth(facing));
        return result;
    }

    public static List<CopycatPart> mirrorAllY(List<CopycatPart> parts) {
        List<CopycatPart> result = new ArrayList<>(parts.size());
        for (CopycatPart part : parts) result.add(part.mirrorY());
        return result;
    }

    private static int rotateMaskY(int mask) {
        int out = 0;
        for (Direction d : Direction.values()) {
            if ((mask & (1 << d.get3DDataValue())) == 0) continue;
            Direction mapped = d.getAxis().isHorizontal() ? d.getClockWise() : d;
            out |= 1 << mapped.get3DDataValue();
        }
        return out;
    }

    private static int mapMask(int mask, java.util.function.UnaryOperator<Direction> mapper) {
        int out = 0;
        for (Direction d : Direction.values()) {
            if ((mask & (1 << d.get3DDataValue())) == 0) continue;
            out |= 1 << mapper.apply(d).get3DDataValue();
        }
        return out;
    }
}
