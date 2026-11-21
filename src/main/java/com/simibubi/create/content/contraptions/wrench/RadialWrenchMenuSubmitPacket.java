package com.simibubi.create.content.contraptions.wrench;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllPackets;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.utility.AdventureUtil;

import io.netty.buffer.ByteBuf;

import net.createmod.catnip.codecs.stream.CatnipStreamCodecs;
import net.createmod.catnip.net.base.ServerboundPacketPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public record RadialWrenchMenuSubmitPacket(BlockPos blockPos, BlockState newState)
        implements ServerboundPacketPayload {
    public static final StreamCodec<ByteBuf, RadialWrenchMenuSubmitPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    RadialWrenchMenuSubmitPacket::blockPos,
                    CatnipStreamCodecs.BLOCK_STATE,
                    RadialWrenchMenuSubmitPacket::newState,
                    RadialWrenchMenuSubmitPacket::new);

    @Override
    public PacketTypeProvider getTypeProvider() {
        return AllPackets.RADIAL_WRENCH_MENU_SUBMIT;
    }

    @Override
    public void handle(ServerPlayer player) {
        // The menu opens only for a builder holding a wrench next to the block; require the same,
        // or any client could rewrite any block in the world (getBlockState also loads chunks).
        if (player == null || player.isSpectator() || AdventureUtil.isAdventure(player)) return;
        if (!AllItems.WRENCH.isIn(player.getMainHandItem())) return;
        Level level = player.level();
        if (!level.isLoaded(blockPos)) return;
        double reach = player.blockInteractionRange() + 3;
        if (player.distanceToSqr(Vec3.atCenterOf(blockPos)) > reach * reach) return;
        if (!level.mayInteract(player, blockPos)) return;

        // Only the menu's rotation properties of a menu-eligible block: matching the block type
        // alone let a client write any other property (slab TYPE=double, waterlogged, powered).
        BlockState allowed = RadialWrenchRules.apply(level.getBlockState(blockPos), newState);
        if (allowed == null) return;

        BlockState updatedState = Block.updateFromNeighbourShapes(allowed, level, blockPos);
        KineticBlockEntity.switchToBlockState(level, blockPos, updatedState);

        IWrenchable.playRotateSound(level, blockPos);
    }
}
