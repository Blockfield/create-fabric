package com.simibubi.create.infrastructure.gametest.tests;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllEntityTypes;
import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.sync.ClientMotionPacket;
import com.simibubi.create.content.contraptions.wrench.RadialWrenchMenuSubmitPacket;
import com.simibubi.create.content.equipment.zapper.PlacementPatterns;
import com.simibubi.create.content.equipment.zapper.terrainzapper.DynamicBrush;
import com.simibubi.create.content.equipment.zapper.terrainzapper.PlacementOptions;
import com.simibubi.create.content.equipment.zapper.terrainzapper.TerrainBrushes;
import com.simibubi.create.content.equipment.zapper.terrainzapper.TerrainTools;
import com.simibubi.create.content.equipment.zapper.terrainzapper.WorldshaperItem;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import com.simibubi.create.content.kinetics.chainConveyor.ChainPackageInteractionPacket;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmPlacementPacket;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.depot.EjectorBlock;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.logistics.depot.EjectorPlacementPacket;
import com.simibubi.create.content.schematics.SchematicExport;
import com.simibubi.create.content.schematics.packet.SchematicUploadPacket;
import com.simibubi.create.content.schematics.table.SchematicTableBlockEntity;
import com.simibubi.create.foundation.fabric.MenuUtil;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.gametest.CreateGameTestHelper;
import com.simibubi.create.infrastructure.gametest.GameTestGroup;

import io.netty.channel.embedded.EmbeddedChannel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * Serverbound packets that any connected client can send, whatever it holds or looks at: the
 * handlers must refuse what the legitimate UI would never produce.
 */
@GameTestGroup(path = "misc")
public class TestPackets {
    private static ServerPlayer playerAt(
            CreateGameTestHelper helper, BlockPos pos, GameType mode, ItemStack mainHand) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(mode);
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        player.moveTo(at.x, at.y, at.z);
        return player;
    }

    private static void leave(CreateGameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "shearing")
    public static void radialWrenchNeedsWrenchBuilderAndReach(CreateGameTestHelper helper) {
        BlockPos block = new BlockPos(1, 1, 1);
        BlockPos standing = new BlockPos(3, 1, 3);
        // A hopper's FACING is one of the properties the radial menu really rotates.
        BlockState bottom = Blocks.HOPPER.defaultBlockState();
        BlockState top = bottom.setValue(HopperBlock.FACING, Direction.NORTH);
        helper.setBlock(block, bottom);
        BlockPos abs = helper.absolutePos(block);
        RadialWrenchMenuSubmitPacket packet = new RadialWrenchMenuSubmitPacket(abs, top);

        // No wrench in hand: refused.
        ServerPlayer bare = playerAt(helper, standing, GameType.CREATIVE, ItemStack.EMPTY);
        packet.handle(bare);
        helper.assertBlockState(block, state -> state == bottom, () -> "rewritten without wrench");
        leave(helper, bare);

        // Adventure players cannot build, wrench or not.
        ServerPlayer adventure =
                playerAt(helper, standing, GameType.ADVENTURE, AllItems.WRENCH.asStack());
        packet.handle(adventure);
        helper.assertBlockState(
                block, state -> state == bottom, () -> "rewritten by an adventure player");
        leave(helper, adventure);

        // A builder with a wrench, but far from the block: refused.
        ServerPlayer far =
                playerAt(
                        helper,
                        new BlockPos(1, 1, 3).south(30),
                        GameType.CREATIVE,
                        AllItems.WRENCH.asStack());
        packet.handle(far);
        helper.assertBlockState(block, state -> state == bottom, () -> "rewritten from afar");
        leave(helper, far);

        // The legitimate case still works.
        ServerPlayer builder =
                playerAt(helper, standing, GameType.CREATIVE, AllItems.WRENCH.asStack());
        packet.handle(builder);
        helper.assertBlockState(block, state -> state == top, () -> "builder with wrench refused");
        leave(helper, builder);
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void radialWrenchWritesOnlyMenuProperties(CreateGameTestHelper helper) {
        BlockPos slab = new BlockPos(1, 1, 1);
        BlockPos hopper = new BlockPos(3, 1, 1);
        BlockPos wheel = new BlockPos(1, 1, 3);
        BlockState bottom = Blocks.OAK_SLAB.defaultBlockState();
        BlockState hopperDown = Blocks.HOPPER.defaultBlockState();
        BlockState wheelY = AllBlocks.LARGE_WATER_WHEEL.getDefaultState();
        helper.setBlock(slab, bottom);
        helper.setBlock(hopper, hopperDown);
        helper.setBlock(wheel, wheelY);
        // A survival builder with a wrench in reach: allowed to rotate, nothing else.
        ServerPlayer builder =
                playerAt(
                        helper,
                        new BlockPos(3, 1, 3),
                        GameType.SURVIVAL,
                        AllItems.WRENCH.asStack());

        // The menu never offers a slab a different type or waterlogging.
        new RadialWrenchMenuSubmitPacket(
                        helper.absolutePos(slab), bottom.setValue(SlabBlock.TYPE, SlabType.DOUBLE))
                .handle(builder);
        new RadialWrenchMenuSubmitPacket(
                        helper.absolutePos(slab), bottom.setValue(SlabBlock.WATERLOGGED, true))
                .handle(builder);
        helper.assertBlockState(slab, state -> state == bottom, () -> "slab rewritten");

        // A rotation goes through, but a forged second property riding along does not.
        new RadialWrenchMenuSubmitPacket(
                        helper.absolutePos(hopper),
                        hopperDown
                                .setValue(HopperBlock.FACING, Direction.NORTH)
                                .setValue(HopperBlock.ENABLED, false))
                .handle(builder);
        helper.assertBlockState(
                hopper,
                state ->
                        state.getValue(HopperBlock.FACING) == Direction.NORTH
                                && state.getValue(HopperBlock.ENABLED),
                () -> "hopper: " + helper.getBlockState(hopper));

        // Blacklisted blocks are refused even though they have a rotation property.
        new RadialWrenchMenuSubmitPacket(
                        helper.absolutePos(wheel),
                        wheelY.setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.X))
                .handle(builder);
        helper.assertBlockState(wheel, state -> state == wheelY, () -> "water wheel rotated");
        leave(helper, builder);
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void clientMotionNeedsAContraption(CreateGameTestHelper helper) {
        BlockPos standing = new BlockPos(3, 1, 3);
        ServerPlayer player = playerAt(helper, standing, GameType.ADVENTURE, ItemStack.EMPTY);
        player.setDeltaMovement(Vec3.ZERO);

        // Nothing to ride: neither fast, forged nor finite values may reach the player.
        new ClientMotionPacket(new Vec3(3.9, 0, 0), true, 0).handle(player);
        helper.assertTrue(
                player.getDeltaMovement().equals(Vec3.ZERO),
                "motion accepted away from contraptions");
        new ClientMotionPacket(new Vec3(Double.NaN, 0, 0), false, 0).handle(player);
        helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO), "NaN motion accepted");

        // Next to a contraption, finite and plausible motion is still taken ...
        helper.spawn(AllEntityTypes.CONTROLLED_CONTRAPTION.get(), standing);
        new ClientMotionPacket(new Vec3(0.5, 0, 0), false, 0).handle(player);
        helper.assertTrue(
                player.getDeltaMovement().equals(new Vec3(0.5, 0, 0)),
                "rider motion refused: " + player.getDeltaMovement());
        // ... but not forged or implausible values.
        new ClientMotionPacket(new Vec3(0, 0, Double.POSITIVE_INFINITY), false, 0).handle(player);
        new ClientMotionPacket(new Vec3(900, 0, 0), false, 0).handle(player);
        helper.assertTrue(
                player.getDeltaMovement().equals(new Vec3(0.5, 0, 0)),
                "forged motion accepted: " + player.getDeltaMovement());
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void worldshaperSizesAreClampedOnTheServer(CreateGameTestHelper helper) {
        ItemStack stack = AllItems.WORLDSHAPER.asStack();
        WorldshaperItem.configureSettings(
                stack,
                PlacementPatterns.Solid,
                TerrainBrushes.Sphere,
                Integer.MAX_VALUE,
                -5,
                100_000,
                TerrainTools.Fill,
                PlacementOptions.Merged);
        BlockPos params = stack.get(AllDataComponents.SHAPER_BRUSH_PARAMS);
        helper.assertTrue(
                params.getX() >= 0
                        && params.getX() <= 64
                        && params.getY() >= 0
                        && params.getY() <= 64
                        && params.getZ() >= 0
                        && params.getZ() <= 64,
                "brush parameters kept as sent: " + params);
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void worldshaperKeepsConnectivityFlags(CreateGameTestHelper helper) {
        for (TerrainBrushes brush :
                new TerrainBrushes[] {TerrainBrushes.Surface, TerrainBrushes.Cluster}) {
            ItemStack stack = AllItems.WORLDSHAPER.asStack();
            // 0 means "on" for follow diagonals (Y) and across materials (Z); X is the range.
            WorldshaperItem.configureSettings(
                    stack,
                    PlacementPatterns.Solid,
                    brush,
                    1_000_000,
                    0,
                    0,
                    TerrainTools.Replace,
                    PlacementOptions.Merged);
            BlockPos params = stack.get(AllDataComponents.SHAPER_BRUSH_PARAMS);
            helper.assertTrue(
                    params.getX() == DynamicBrush.MAX_RADIUS,
                    brush + " range not clamped: " + params);
            helper.assertTrue(
                    params.getY() == 0 && params.getZ() == 0, brush + " flags changed: " + params);

            WorldshaperItem.configureSettings(
                    stack,
                    PlacementPatterns.Solid,
                    brush,
                    3,
                    7,
                    -4,
                    TerrainTools.Replace,
                    PlacementOptions.Merged);
            params = stack.get(AllDataComponents.SHAPER_BRUSH_PARAMS);
            helper.assertTrue(
                    params.getX() == 3 && params.getY() == 1 && params.getZ() == 0,
                    brush + " flags not limited to 0/1: " + params);
        }
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void instantSchematicStaysInOwnFolder(CreateGameTestHelper helper)
            throws IOException {
        Path other = SchematicExport.SCHEMATICS.resolve("uploaded/Other");
        Files.createDirectories(other);
        Path escaped = other.resolve("escaped.nbt");
        Files.deleteIfExists(escaped);
        ServerPlayer player =
                playerAt(
                        helper,
                        new BlockPos(3, 1, 3),
                        GameType.CREATIVE,
                        AllItems.SCHEMATIC_AND_QUILL.asStack());
        try {
            Create.SCHEMATIC_RECEIVER.handleInstantSchematic(
                    player,
                    "../Other/escaped.nbt",
                    helper.getLevel(),
                    helper.absolutePos(BlockPos.ZERO),
                    new BlockPos(2, 2, 2));
            helper.assertTrue(!Files.exists(escaped), "wrote into another player's folder");
        } finally {
            Files.deleteIfExists(escaped);
            leave(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void schematicUploadNullFieldsAreIgnored(CreateGameTestHelper helper) {
        BlockPos table = new BlockPos(1, 1, 1);
        helper.setBlock(table, AllBlocks.SCHEMATIC_TABLE.getDefaultState());
        SchematicTableBlockEntity be =
                helper.getBlockEntity(AllBlockEntityTypes.SCHEMATIC_TABLE.get(), table);
        ServerPlayer player =
                playerAt(helper, new BlockPos(3, 1, 3), GameType.CREATIVE, ItemStack.EMPTY);
        MenuUtil.open(player, be, be::sendToMenu);
        try {
            // The codec decodes both fields as nullable; these used to throw NullPointerException.
            new SchematicUploadPacket(SchematicUploadPacket.BEGIN, 10, null, null).handle(player);
            SchematicUploadPacket.begin("nulls.nbt", 10).handle(player);
            new SchematicUploadPacket(SchematicUploadPacket.WRITE, 0, "nulls.nbt", null)
                    .handle(player);
            new SchematicUploadPacket(SchematicUploadPacket.FINISH, 0, null, null).handle(player);
        } catch (NullPointerException e) {
            helper.fail("null schematic field threw " + e);
        } finally {
            Create.SCHEMATIC_RECEIVER.shutdown();
            leave(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void schematicUploadWithoutTableIsIgnored(CreateGameTestHelper helper) {
        ServerPlayer player =
                playerAt(helper, new BlockPos(3, 1, 3), GameType.CREATIVE, ItemStack.EMPTY);
        try {
            SchematicUploadPacket.begin("x.nbt", 10).handle(player);
        } catch (ClassCastException e) {
            helper.fail("BEGIN without a schematic table open threw " + e);
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }

    /** The vanilla mock is always creative, which skips every survival-only cost and check. */
    private static ServerPlayer survivalPlayerAt(CreateGameTestHelper helper, BlockPos pos) {
        MinecraftServer server = helper.getLevel().getServer();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "survivor");
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player =
                new ServerPlayer(server, helper.getLevel(), profile, cookie.clientInformation()) {
                    @Override
                    public boolean isSpectator() {
                        return false;
                    }

                    @Override
                    public boolean isCreative() {
                        return false;
                    }
                };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        player.moveTo(at.x, at.y, at.z);
        return player;
    }

    @GameTest(template = "shearing")
    public static void chainConveyorCannotMintItems(CreateGameTestHelper helper) {
        BlockPos a = new BlockPos(1, 1, 1);
        BlockPos b = new BlockPos(4, 1, 1);
        helper.setBlock(a, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        helper.setBlock(b, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        ChainConveyorBlockEntity conveyor =
                helper.getBlockEntity(AllBlockEntityTypes.CHAIN_CONVEYOR.get(), a);
        // Their connection stats exist only once the block entities have ticked.
        conveyor.prepareStats();
        helper.getBlockEntity(AllBlockEntityTypes.CHAIN_CONVEYOR.get(), b).prepareStats();
        BlockPos absA = helper.absolutePos(a);
        BlockPos absB = helper.absolutePos(b);
        ServerPlayer player = survivalPlayerAt(helper, new BlockPos(2, 1, 3));
        player.getInventory().add(new ItemStack(Items.DIRT, 16));
        ItemStack wrench = AllItems.WRENCH.asStack();

        // The cost is paid in chains, not in whatever stack the client names.
        new ChainConveyorConnectionPacket(absA, absB, new ItemStack(Items.DIRT), true)
                .handle(player);
        helper.assertTrue(conveyor.connections.isEmpty(), "connected for dirt");
        helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 16, "dirt was consumed");

        // Disconnecting what is not connected refunds nothing.
        new ChainConveyorConnectionPacket(absA, absB, wrench, false).handle(player);
        helper.assertTrue(
                player.getInventory().countItem(Items.CHAIN) == 0, "chains refunded from nothing");

        // Only a package the player holds goes onto the conveyor.
        new ChainPackageInteractionPacket(absA, BlockPos.ZERO, 0, new ItemStack(Items.DIAMOND, 64))
                .handle(player);
        helper.assertTrue(
                conveyor.getLoopingPackages().isEmpty(), "diamonds minted onto the chain");

        // The honest flow still works: connect for a chain, disconnect for the chain back.
        player.getInventory().add(new ItemStack(Items.CHAIN, 4));
        new ChainConveyorConnectionPacket(absA, absB, new ItemStack(Items.CHAIN), true)
                .handle(player);
        helper.assertTrue(conveyor.connections.size() == 1, "honest connect refused");
        helper.assertTrue(
                player.getInventory().countItem(Items.CHAIN) == 3, "chain cost not charged");
        new ChainConveyorConnectionPacket(absA, absB, wrench, false).handle(player);
        helper.assertTrue(conveyor.connections.isEmpty(), "honest disconnect refused");
        helper.assertTrue(player.getInventory().countItem(Items.CHAIN) == 4, "chain not refunded");

        ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.DIRT)));
        player.setItemInHand(InteractionHand.MAIN_HAND, box.copy());
        // A non-finite position would be stored in the conveyor.
        new ChainPackageInteractionPacket(absA, BlockPos.ZERO, Float.NaN, box).handle(player);
        new ChainPackageInteractionPacket(absA, BlockPos.ZERO, Float.POSITIVE_INFINITY, box)
                .handle(player);
        helper.assertTrue(conveyor.getLoopingPackages().isEmpty(), "non-finite position stored");
        helper.assertTrue(!player.getMainHandItem().isEmpty(), "package taken for a bad position");
        new ChainPackageInteractionPacket(absA, BlockPos.ZERO, 0, box).handle(player);
        helper.assertTrue(conveyor.getLoopingPackages().size() == 1, "held package refused");
        helper.assertTrue(
                player.getMainHandItem().isEmpty(), "held package not taken from the hand");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void armPlacementNeedsBuilderAndReach(CreateGameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos standing = new BlockPos(3, 1, 3);
        helper.setBlock(pos, AllBlocks.MECHANICAL_ARM.getDefaultState());
        ArmBlockEntity arm = helper.getBlockEntity(AllBlockEntityTypes.MECHANICAL_ARM.get(), pos);
        BlockPos abs = helper.absolutePos(pos);

        ListTag forged = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("Type", "forged");
        forged.add(entry);
        ArmPlacementPacket packet = new ArmPlacementPacket(forged, abs);

        ServerPlayer adventure = playerAt(helper, standing, GameType.ADVENTURE, ItemStack.EMPTY);
        packet.handle(adventure);
        helper.assertTrue(
                !forged.equals(
                        arm.getUpdateTag(helper.getLevel().registryAccess())
                                .get("InteractionPoints")),
                "adventure rewrote arm points");
        leave(helper, adventure);

        ServerPlayer spectator = playerAt(helper, standing, GameType.SPECTATOR, ItemStack.EMPTY);
        packet.handle(spectator);
        helper.assertTrue(
                !forged.equals(
                        arm.getUpdateTag(helper.getLevel().registryAccess())
                                .get("InteractionPoints")),
                "spectator rewrote arm points");
        leave(helper, spectator);

        ServerPlayer far = playerAt(helper, standing.south(30), GameType.SURVIVAL, ItemStack.EMPTY);
        packet.handle(far);
        helper.assertTrue(
                !forged.equals(
                        arm.getUpdateTag(helper.getLevel().registryAccess())
                                .get("InteractionPoints")),
                "far player rewrote arm points");
        leave(helper, far);

        ServerPlayer builder = playerAt(helper, standing, GameType.SURVIVAL, ItemStack.EMPTY);
        packet.handle(builder);
        helper.assertTrue(
                forged.equals(
                        arm.getUpdateTag(helper.getLevel().registryAccess())
                                .get("InteractionPoints")),
                "nearby builder arm placement refused");
        leave(helper, builder);
        helper.succeed();
    }

    @GameTest(template = "shearing")
    public static void ejectorPlacementNeedsBuilderReachAndValidFacing(
            CreateGameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos standing = new BlockPos(3, 1, 3);
        BlockState initial =
                AllBlocks.WEIGHTED_EJECTOR
                        .getDefaultState()
                        .setValue(EjectorBlock.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(pos, initial);
        EjectorBlockEntity ejector =
                helper.getBlockEntity(AllBlockEntityTypes.WEIGHTED_EJECTOR.get(), pos);
        BlockPos abs = helper.absolutePos(pos);

        EjectorPlacementPacket packet = new EjectorPlacementPacket(5, 2, abs, Direction.EAST);

        ServerPlayer adventure = playerAt(helper, standing, GameType.ADVENTURE, ItemStack.EMPTY);
        packet.handle(adventure);
        helper.assertBlockState(
                pos,
                s -> s.getValue(EjectorBlock.HORIZONTAL_FACING) == Direction.NORTH,
                () -> "adventure rotated ejector");
        leave(helper, adventure);

        ServerPlayer spectator = playerAt(helper, standing, GameType.SPECTATOR, ItemStack.EMPTY);
        packet.handle(spectator);
        helper.assertBlockState(
                pos,
                s -> s.getValue(EjectorBlock.HORIZONTAL_FACING) == Direction.NORTH,
                () -> "spectator rotated ejector");
        leave(helper, spectator);

        ServerPlayer far = playerAt(helper, standing.south(30), GameType.SURVIVAL, ItemStack.EMPTY);
        packet.handle(far);
        helper.assertBlockState(
                pos,
                s -> s.getValue(EjectorBlock.HORIZONTAL_FACING) == Direction.NORTH,
                () -> "far player rotated ejector");
        leave(helper, far);

        ServerPlayer builder = playerAt(helper, standing, GameType.SURVIVAL, ItemStack.EMPTY);
        // Non-horizontal facing used to throw IllegalArgumentException on
        // EjectorBlock.HORIZONTAL_FACING.
        new EjectorPlacementPacket(5, 2, abs, Direction.UP).handle(builder);
        helper.assertBlockState(
                pos,
                s -> s.getValue(EjectorBlock.HORIZONTAL_FACING) == Direction.NORTH,
                () -> "vertical facing accepted");

        // Huge distances are clamped to the configured max ejector distance.
        int max = AllConfigs.server().kinetics.maxEjectorDistance.get();
        new EjectorPlacementPacket(9999, 9999, abs, Direction.EAST).handle(builder);
        helper.assertBlockState(
                pos,
                s -> s.getValue(EjectorBlock.HORIZONTAL_FACING) == Direction.EAST,
                () -> "nearby builder ejector placement refused");
        int expectedV = Math.min(9999, max);
        int expectedH = Math.max(1, expectedV);
        helper.assertTrue(
                ejector.getTargetPosition()
                        .equals(abs.relative(Direction.EAST, expectedH).above(expectedV)),
                "ejector target not clamped: " + ejector.getTargetPosition());
        leave(helper, builder);
        helper.succeed();
    }
}
