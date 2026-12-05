package com.simibubi.create.infrastructure.gametest.tests;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.copycat.AllCopycatBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;
import com.simibubi.create.content.decoration.copycat.ICopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.MultiStateCopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatBoardBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatByteBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatCogwheelBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFluidPipeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatShaftBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlabBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlidingDoorBlock;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.infrastructure.gametest.CreateGameTestHelper;
import com.simibubi.create.infrastructure.gametest.GameTestGroup;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

@GameTestGroup(path = "misc")
public class TestCopycats {

    private static ServerPlayer mockPlayer(
            CreateGameTestHelper helper, BlockPos absPos, ItemStack stack) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.moveTo(absPos.getX() + 0.5, absPos.getY(), absPos.getZ() + 0.5);
        return player;
    }

    @GameTest(template = "shearing")
    public static void allShapesApplyAndResetMaterial(CreateGameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));

        // Provide solid floor and south support wall for buttons, plates, ladders, doors
        level.setBlock(abs.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(abs.south(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);

        if (AllCopycatBlocks.ALL.size() != 45) {
            helper.fail("Expected 45 copycat shapes, got " + AllCopycatBlocks.ALL.size());
        }

        ServerPlayer player = mockPlayer(helper, abs, ItemStack.EMPTY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);

        for (BlockEntry<? extends Block> entry : AllCopycatBlocks.ALL) {
            try {
                Block block = entry.get();
                BlockState state = block.defaultBlockState();
                level.setBlock(abs, state, Block.UPDATE_CLIENTS);
                if (block instanceof DoorBlock) {
                    level.setBlock(
                            abs.above(),
                            state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                            Block.UPDATE_CLIENTS);
                }

                BlockEntity be = level.getBlockEntity(abs);
                if (!(be instanceof ICopycatBlockEntity cbe)) {
                    helper.fail("Block " + entry.getId() + " did not create ICopycatBlockEntity");
                    return;
                }

                // Decorative & vanilla-subclass copycats must remain non-ticking
                boolean needsTicker =
                        block instanceof CopycatSlidingDoorBlock
                                || block instanceof CopycatFluidPipeBlock
                                || block instanceof CopycatShaftBlock
                                || block instanceof CopycatCogwheelBlock;
                if (!needsTicker && state.getTicker(level, be.getType()) != null) {
                    helper.fail("Decorative copycat " + entry.getId() + " must not have a ticker");
                    return;
                }

                // Apply stone material via useItemOn
                ItemStack stone = new ItemStack(Items.STONE);
                player.setItemInHand(InteractionHand.MAIN_HAND, stone);
                state.useItemOn(stone, level, player, InteractionHand.MAIN_HAND, hit);

                if (!cbe.getMaterial().is(Blocks.STONE)) {
                    helper.fail(
                            "Failed to apply stone material to "
                                    + entry.getId()
                                    + " (got "
                                    + cbe.getMaterial()
                                    + ")");
                    return;
                }

                // Reset material with wrench
                ItemStack wrench = AllItems.WRENCH.asStack();
                player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                if (block instanceof IWrenchable wrenchable) {
                    UseOnContext ctx =
                            new UseOnContext(level, player, InteractionHand.MAIN_HAND, wrench, hit);
                    wrenchable.onWrenched(level.getBlockState(abs), ctx);
                }
                if (!AllBlocks.COPYCAT_BASE.has(cbe.getMaterial())) {
                    helper.fail(
                            "Wrench did not reset material on "
                                    + entry.getId()
                                    + " (still "
                                    + cbe.getMaterial()
                                    + ")");
                    return;
                }

                if (block instanceof DoorBlock) {
                    level.setBlock(
                            abs.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            } catch (Throwable t) {
                String where =
                        t.getStackTrace().length > 0 ? t.getStackTrace()[0].toString() : "unknown";
                helper.fail(entry.getId() + " threw " + t + " @ " + where);
                return;
            }
        }

        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void ghostAndSlopeCollisions(CreateGameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));

        BlockState ghost = AllCopycatBlocks.COPYCAT_GHOST_BLOCK.getDefaultState();
        level.setBlock(abs, ghost, Block.UPDATE_ALL);
        if (!ghost.getCollisionShape(level, abs).isEmpty()) {
            helper.fail("copycat_ghost_block must have empty collision shape");
        }
        if (ghost.getShape(level, abs).isEmpty()) {
            helper.fail("copycat_ghost_block must keep non-empty outline shape");
        }

        for (BlockEntry<? extends Block> slopeEntry :
                java.util.List.of(
                        AllCopycatBlocks.COPYCAT_SLOPE,
                        AllCopycatBlocks.COPYCAT_VERTICAL_SLOPE,
                        AllCopycatBlocks.COPYCAT_SLOPE_LAYER)) {
            BlockState s = slopeEntry.getDefaultState();
            level.setBlock(abs, s, Block.UPDATE_ALL);
            if (s.getCollisionShape(level, abs).isEmpty()) {
                helper.fail(slopeEntry.getId() + " must have non-empty collision shape");
            }
        }

        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void multiStateSlotsIndependent(CreateGameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));

        // Double slab with stone on bottom and oak planks on top
        BlockState doubleSlab =
                AllCopycatBlocks.COPYCAT_SLAB
                        .getDefaultState()
                        .setValue(CopycatSlabBlock.SLAB_TYPE, SlabType.DOUBLE);
        level.setBlock(abs, doubleSlab, Block.UPDATE_ALL);

        ServerPlayer player = mockPlayer(helper, abs, new ItemStack(Items.STONE));
        BlockHitResult hitBottom =
                new BlockHitResult(
                        new Vec3(abs.getX() + 0.5, abs.getY() + 0.2, abs.getZ() + 0.5),
                        Direction.NORTH,
                        abs,
                        false);
        doubleSlab.useItemOn(
                player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hitBottom);

        ItemStack planks = new ItemStack(Items.OAK_PLANKS);
        player.setItemInHand(InteractionHand.MAIN_HAND, planks);
        BlockHitResult hitTop =
                new BlockHitResult(
                        new Vec3(abs.getX() + 0.5, abs.getY() + 0.8, abs.getZ() + 0.5),
                        Direction.NORTH,
                        abs,
                        false);
        doubleSlab.useItemOn(planks, level, player, InteractionHand.MAIN_HAND, hitTop);

        MultiStateCopycatBlockEntity mbe = (MultiStateCopycatBlockEntity) level.getBlockEntity(abs);
        if (mbe == null
                || !mbe.getSlotMaterial(CopycatSlabBlock.SLOT_BOTTOM).is(Blocks.STONE)
                || !mbe.getSlotMaterial(CopycatSlabBlock.SLOT_TOP).is(Blocks.OAK_PLANKS)) {
            helper.fail("Double copycat_slab did not retain independent slot materials");
        }

        // Byte with 2 octants
        BlockState byteState =
                AllCopycatBlocks.COPYCAT_BYTE
                        .getDefaultState()
                        .setValue(CopycatByteBlock.BOTTOM_NW, true)
                        .setValue(CopycatByteBlock.TOP_SE, true);
        level.setBlock(abs, byteState, Block.UPDATE_ALL);
        BlockHitResult hitNw =
                new BlockHitResult(
                        new Vec3(abs.getX() + 0.2, abs.getY() + 0.2, abs.getZ() + 0.2),
                        Direction.UP,
                        abs,
                        false);
        BlockHitResult hitSe =
                new BlockHitResult(
                        new Vec3(abs.getX() + 0.8, abs.getY() + 0.8, abs.getZ() + 0.8),
                        Direction.UP,
                        abs,
                        false);
        ItemStack glass = new ItemStack(Items.GLASS);
        player.setItemInHand(InteractionHand.MAIN_HAND, glass);
        byteState.useItemOn(glass, level, player, InteractionHand.MAIN_HAND, hitNw);
        player.setItemInHand(InteractionHand.MAIN_HAND, planks);
        byteState.useItemOn(planks, level, player, InteractionHand.MAIN_HAND, hitSe);

        mbe = (MultiStateCopycatBlockEntity) level.getBlockEntity(abs);
        if (mbe == null
                || !mbe.getSlotMaterial("bottom_nw").is(Blocks.GLASS)
                || !mbe.getSlotMaterial("top_se").is(Blocks.OAK_PLANKS)) {
            helper.fail("copycat_byte did not retain independent octant materials");
        }

        // Board with 2 faces
        BlockState boardState =
                AllCopycatBlocks.COPYCAT_BOARD
                        .getDefaultState()
                        .setValue(CopycatBoardBlock.DOWN, true)
                        .setValue(CopycatBoardBlock.UP, true);
        level.setBlock(abs, boardState, Block.UPDATE_ALL);
        mbe = (MultiStateCopycatBlockEntity) level.getBlockEntity(abs);
        if (mbe == null) {
            helper.fail("copycat_board missing MultiStateCopycatBlockEntity");
        }

        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void doorMaterialSurvivesReload(CreateGameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));

        level.setBlock(abs.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        BlockState lower = AllCopycatBlocks.COPYCAT_DOOR.getDefaultState();
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        level.setBlock(abs, lower, Block.UPDATE_ALL);
        level.setBlock(abs.above(), upper, Block.UPDATE_ALL);

        ItemStack glass = new ItemStack(Items.GLASS);
        ServerPlayer player = mockPlayer(helper, abs, glass);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        lower.useItemOn(glass, level, player, InteractionHand.MAIN_HAND, hit);

        // Verify both halves have glass and survive NBT round-trip validation
        for (BlockPos p : java.util.List.of(abs, abs.above())) {
            CopycatBlockEntity cbe = (CopycatBlockEntity) level.getBlockEntity(p);
            if (cbe == null || !cbe.getMaterial().is(Blocks.GLASS)) {
                helper.fail("Door half at " + p + " missing glass material");
                return;
            }
            CompoundTag saved = cbe.saveWithoutMetadata(level.registryAccess());
            cbe.loadWithComponents(saved, level.registryAccess());
            if (!cbe.getMaterial().is(Blocks.GLASS)) {
                helper.fail("Door half at " + p + " lost material after NBT reload");
                return;
            }
        }

        // Verify ICopycatBlock.getMaterial works on upper half too
        if (!ICopycatBlock.getMaterial(level, abs.above()).is(Blocks.GLASS)) {
            helper.fail("ICopycatBlock.getMaterial failed on upper door half");
        }

        helper.succeed();
    }
}
