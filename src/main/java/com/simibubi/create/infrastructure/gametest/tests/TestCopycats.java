package com.simibubi.create.infrastructure.gametest.tests;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.copycat.AllCopycatBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;
import com.simibubi.create.content.decoration.copycat.ICopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.MultiStateCopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatBoardBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatByteBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatCogwheelBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatDoorBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFenceBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFluidPipeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatShaftBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlabBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlidingDoorBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatWallBlock;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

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

    private static int countItem(Player player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    private static Player survivalMockPlayer(
            CreateGameTestHelper helper, BlockPos absPos, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.moveTo(absPos.getX() + 0.5, absPos.getY(), absPos.getZ() + 0.5);
        return player;
    }

    @GameTest(template = "shearing")
    public static void doorGeometryCycleAndSneakWrench(CreateGameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(abs.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);

        // 1. Visual parts must match vanilla DoorBlock.getShape for all 16 facing/hinge/open states
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (DoorHingeSide hinge : DoorHingeSide.values()) {
                for (boolean open : new boolean[] {false, true}) {
                    BlockState st =
                            AllCopycatBlocks.COPYCAT_DOOR
                                    .getDefaultState()
                                    .setValue(DoorBlock.FACING, facing)
                                    .setValue(DoorBlock.HINGE, hinge)
                                    .setValue(DoorBlock.OPEN, open);
                    AABB visual = CopycatPart.toVoxelShape(CopycatDoorBlock.getParts(st)).bounds();
                    AABB hitbox = st.getShape(level, abs).bounds();
                    if (!visual.equals(hitbox)) {
                        helper.fail(
                                "Door parts mismatch for facing="
                                        + facing
                                        + " hinge="
                                        + hinge
                                        + " open="
                                        + open
                                        + ": visual="
                                        + visual
                                        + " hitbox="
                                        + hitbox);
                        return;
                    }
                }
            }
        }

        // 2. Apply oak_log, cycle orientation, verify both halves stay synced, open/close keeps mat
        BlockState lower = AllCopycatBlocks.COPYCAT_DOOR.getDefaultState();
        level.setBlock(abs, lower, Block.UPDATE_ALL);
        level.setBlock(
                abs.above(),
                lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                Block.UPDATE_ALL);

        Player survival = survivalMockPlayer(helper, abs, new ItemStack(Items.OAK_LOG, 2));
        BlockHitResult hitLower =
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        BlockHitResult hitUpper =
                new BlockHitResult(
                        Vec3.atCenterOf(abs.above()), Direction.NORTH, abs.above(), false);

        level.getBlockState(abs)
                .useItemOn(
                        survival.getMainHandItem(),
                        level,
                        survival,
                        InteractionHand.MAIN_HAND,
                        hitLower);
        BlockState matBeforeCycle = ICopycatBlock.getMaterial(level, abs);
        // Cycle oak_log axis via second right-click with oak_log
        level.getBlockState(abs)
                .useItemOn(
                        survival.getMainHandItem(),
                        level,
                        survival,
                        InteractionHand.MAIN_HAND,
                        hitLower);
        BlockState lowerMat = ICopycatBlock.getMaterial(level, abs);
        BlockState upperMat = ICopycatBlock.getMaterial(level, abs.above());
        if (lowerMat.equals(matBeforeCycle) || !lowerMat.equals(upperMat)) {
            helper.fail(
                    "Door material cycle did not sync both halves: lower="
                            + lowerMat
                            + " upper="
                            + upperMat);
            return;
        }

        // Open door by hand (useWithoutItem) and verify material persists
        level.getBlockState(abs).useWithoutItem(level, survival, hitLower);
        if (!level.getBlockState(abs).getValue(DoorBlock.OPEN)
                || !level.getBlockState(abs.above()).getValue(DoorBlock.OPEN)) {
            helper.fail("copycat_door failed to open both halves on useWithoutItem");
            return;
        }
        if (!ICopycatBlock.getMaterial(level, abs).equals(lowerMat)) {
            helper.fail("copycat_door lost material after opening");
            return;
        }

        // 3. Sneak-wrenching UPPER half in survival must return 1 door + 1 log (not 0 doors)
        survival.getInventory().clearContent();
        ItemStack wrench = AllItems.WRENCH.asStack();
        survival.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        UseOnContext upperCtx =
                new UseOnContext(level, survival, InteractionHand.MAIN_HAND, wrench, hitUpper);
        ((IWrenchable) AllCopycatBlocks.COPYCAT_DOOR.get())
                .onSneakWrenched(level.getBlockState(abs.above()), upperCtx);

        if (!level.getBlockState(abs).isAir() || !level.getBlockState(abs.above()).isAir()) {
            helper.fail("Sneak-wrenching upper copycat_door did not remove both halves");
            return;
        }
        int doors = countItem(survival, AllCopycatBlocks.COPYCAT_DOOR.asItem());
        int logs = countItem(survival, Items.OAK_LOG);
        if (doors != 1 || logs != 1) {
            helper.fail(
                    "Sneak-wrenching upper copycat_door returned doors="
                            + doors
                            + " logs="
                            + logs
                            + " (expected 1 and 1)");
            return;
        }

        // 4. Iron door rejects hand open
        BlockState ironLower = AllCopycatBlocks.COPYCAT_IRON_DOOR.getDefaultState();
        level.setBlock(abs, ironLower, Block.UPDATE_ALL);
        level.setBlock(
                abs.above(),
                ironLower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                Block.UPDATE_ALL);
        level.getBlockState(abs).useWithoutItem(level, survival, hitLower);
        if (level.getBlockState(abs).getValue(DoorBlock.OPEN)) {
            helper.fail("copycat_iron_door must not open by hand");
            return;
        }

        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void slidingAndFoldingDoorBehaviour(CreateGameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos leftPos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos rightPos = leftPos.east();
        level.setBlock(leftPos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(rightPos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);

        for (BlockEntry<CopycatSlidingDoorBlock> entry :
                List.of(
                        AllCopycatBlocks.COPYCAT_SLIDING_DOOR,
                        AllCopycatBlocks.COPYCAT_FOLDING_DOOR)) {
            BlockState base =
                    entry.getDefaultState()
                            .setValue(DoorBlock.FACING, Direction.NORTH)
                            .setValue(SlidingDoorBlock.VISIBLE, true);
            BlockState leftLower = base.setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
            BlockState rightLower = base.setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT);

            level.setBlock(leftPos, leftLower, Block.UPDATE_ALL);
            level.setBlock(
                    leftPos.above(),
                    leftLower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                    Block.UPDATE_ALL);
            level.setBlock(rightPos, rightLower, Block.UPDATE_ALL);
            level.setBlock(
                    rightPos.above(),
                    rightLower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                    Block.UPDATE_ALL);

            // Apply material via UPPER half
            Player survival = survivalMockPlayer(helper, leftPos, new ItemStack(Items.STONE, 2));
            BlockHitResult upperHit =
                    new BlockHitResult(
                            Vec3.atCenterOf(leftPos.above()),
                            Direction.NORTH,
                            leftPos.above(),
                            false);
            level.getBlockState(leftPos.above())
                    .useItemOn(
                            survival.getMainHandItem(),
                            level,
                            survival,
                            InteractionHand.MAIN_HAND,
                            upperHit);
            if (!ICopycatBlock.getMaterial(level, leftPos).is(Blocks.STONE)) {
                helper.fail(entry.getId() + " did not apply material when clicking upper half");
                return;
            }

            // Double door open via single click
            BlockHitResult lowerHit =
                    new BlockHitResult(Vec3.atCenterOf(leftPos), Direction.NORTH, leftPos, false);
            level.getBlockState(leftPos).useWithoutItem(level, survival, lowerHit);
            if (!level.getBlockState(leftPos).getValue(DoorBlock.OPEN)
                    || level.getBlockState(leftPos).getValue(SlidingDoorBlock.VISIBLE)
                    || !level.getBlockState(rightPos).getValue(DoorBlock.OPEN)) {
                helper.fail(entry.getId() + " double-door open did not open both paired doors");
                return;
            }

            // Sneak-wrenching UPPER half must return 1 door + 1 stone
            survival.getInventory().clearContent();
            ItemStack wrench = AllItems.WRENCH.asStack();
            survival.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            UseOnContext upperCtx =
                    new UseOnContext(level, survival, InteractionHand.MAIN_HAND, wrench, upperHit);
            entry.get().onSneakWrenched(level.getBlockState(leftPos.above()), upperCtx);

            if (!level.getBlockState(leftPos).isAir()
                    || !level.getBlockState(leftPos.above()).isAir()) {
                helper.fail("Sneak-wrenching upper " + entry.getId() + " left blocks behind");
                return;
            }
            int doors = countItem(survival, entry.asItem());
            int stones = countItem(survival, Items.STONE);
            if (doors != 1 || stones != 1) {
                helper.fail(
                        "Sneak-wrenching upper "
                                + entry.getId()
                                + " returned doors="
                                + doors
                                + " stones="
                                + stones);
                return;
            }

            level.setBlock(rightPos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(rightPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void functionalShapesConnectAndProtectAgainstConversion(
            CreateGameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(abs.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = mockPlayer(helper, abs, ItemStack.EMPTY);

        // 1. CopycatFence connects to both oak_fence and nether_brick_fence
        CopycatFenceBlock fence = AllCopycatBlocks.COPYCAT_FENCE.get();
        if (!fence.connectsTo(Blocks.OAK_FENCE.defaultBlockState(), false, Direction.NORTH)
                || !fence.connectsTo(
                        Blocks.NETHER_BRICK_FENCE.defaultBlockState(), false, Direction.SOUTH)) {
            helper.fail("copycat_fence must connect to both wooden and nether brick fences");
            return;
        }
        if (!Blocks.OAK_FENCE.defaultBlockState().is(net.minecraft.tags.BlockTags.WOODEN_FENCES)
                || !fence.defaultBlockState().is(net.minecraft.tags.BlockTags.WOODEN_FENCES)) {
            helper.fail("copycat_fence missing WOODEN_FENCES tag for two-way fence connection");
            return;
        }

        // 2. CopycatFluidPipe wrench on empty pipe must NOT convert to glass_fluid_pipe
        level.setBlock(
                abs, AllCopycatBlocks.COPYCAT_FLUID_PIPE.getDefaultState(), Block.UPDATE_ALL);
        ItemStack wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        BlockHitResult sideHit =
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        AllCopycatBlocks.COPYCAT_FLUID_PIPE
                .get()
                .onWrenched(
                        level.getBlockState(abs),
                        new UseOnContext(
                                level, player, InteractionHand.MAIN_HAND, wrench, sideHit));
        if (!level.getBlockState(abs).is(AllCopycatBlocks.COPYCAT_FLUID_PIPE.get())) {
            helper.fail(
                    "Wrenching empty copycat_fluid_pipe replaced block with "
                            + level.getBlockState(abs));
            return;
        }

        // 3. CopycatShaft right-click with metal_girder must NOT convert to girder_encased_shaft
        level.setBlock(
                abs,
                AllCopycatBlocks.COPYCAT_SHAFT
                        .getDefaultState()
                        .setValue(BlockStateProperties.AXIS, Direction.Axis.X),
                Block.UPDATE_ALL);
        ItemStack girder = AllBlocks.METAL_GIRDER.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, girder);
        level.getBlockState(abs)
                .useItemOn(girder, level, player, InteractionHand.MAIN_HAND, sideHit);
        if (!level.getBlockState(abs).is(AllCopycatBlocks.COPYCAT_SHAFT.get())) {
            helper.fail(
                    "Right-clicking copycat_shaft with metal_girder replaced block with "
                            + level.getBlockState(abs));
            return;
        }

        // 4. Trapdoor open/close & iron trapdoor hand-open guard
        level.setBlock(abs, AllCopycatBlocks.COPYCAT_TRAPDOOR.getDefaultState(), Block.UPDATE_ALL);
        level.getBlockState(abs).useWithoutItem(level, player, sideHit);
        if (!level.getBlockState(abs).getValue(TrapDoorBlock.OPEN)) {
            helper.fail("copycat_trapdoor failed to open on useWithoutItem");
            return;
        }
        level.setBlock(
                abs, AllCopycatBlocks.COPYCAT_IRON_TRAPDOOR.getDefaultState(), Block.UPDATE_ALL);
        level.getBlockState(abs).useWithoutItem(level, player, sideHit);
        if (level.getBlockState(abs).getValue(TrapDoorBlock.OPEN)) {
            helper.fail("copycat_iron_trapdoor must not open by hand");
            return;
        }

        // 5. Fence gate open/close & button redstone power
        level.setBlock(
                abs, AllCopycatBlocks.COPYCAT_FENCE_GATE.getDefaultState(), Block.UPDATE_ALL);
        level.getBlockState(abs).useWithoutItem(level, player, sideHit);
        if (!level.getBlockState(abs).getValue(FenceGateBlock.OPEN)) {
            helper.fail("copycat_fence_gate failed to open on useWithoutItem");
            return;
        }
        BlockState btn =
                AllCopycatBlocks.COPYCAT_WOODEN_BUTTON
                        .getDefaultState()
                        .setValue(ButtonBlock.FACE, AttachFace.FLOOR);
        level.setBlock(abs, btn, Block.UPDATE_ALL);
        level.getBlockState(abs).useWithoutItem(level, player, sideHit);
        BlockState pressedBtn = level.getBlockState(abs);
        if (!pressedBtn.getValue(ButtonBlock.POWERED)
                || pressedBtn.getSignal(level, abs, Direction.UP) != 15) {
            helper.fail("copycat_wooden_button did not emit signal 15 when pressed");
            return;
        }

        // 6. Wall with post + tall north arm must not overlap post Z bounds (4..12)
        BlockState wallState =
                AllCopycatBlocks.COPYCAT_WALL
                        .getDefaultState()
                        .setValue(WallBlock.UP, true)
                        .setValue(WallBlock.NORTH_WALL, WallSide.TALL);
        List<CopycatPart> wallParts = CopycatWallBlock.getParts(wallState);
        if (wallParts.size() != 2 || wallParts.get(1).maxZ() > 4.0) {
            helper.fail("copycat_wall arm overlaps post: " + wallParts);
            return;
        }

        // 7. Double copycat_slab loot drops 2 items
        BlockState doubleSlab =
                AllCopycatBlocks.COPYCAT_SLAB
                        .getDefaultState()
                        .setValue(CopycatSlabBlock.SLAB_TYPE, SlabType.DOUBLE);
        LootParams.Builder lootBuilder =
                new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(abs))
                        .withParameter(LootContextParams.TOOL, new ItemStack(Items.IRON_PICKAXE));
        int slabCount =
                doubleSlab.getDrops(lootBuilder).stream()
                        .filter(s -> s.is(AllCopycatBlocks.COPYCAT_SLAB.asItem()))
                        .mapToInt(ItemStack::getCount)
                        .sum();
        if (slabCount != 2) {
            helper.fail("Double copycat_slab loot dropped " + slabCount + " items (expected 2)");
            return;
        }

        helper.succeed();
    }
}
