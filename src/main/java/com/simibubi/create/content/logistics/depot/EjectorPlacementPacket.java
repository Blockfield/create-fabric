package com.simibubi.create.content.logistics.depot;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPackets;
import com.simibubi.create.foundation.utility.AdventureUtil;
import com.simibubi.create.infrastructure.config.AllConfigs;

import io.netty.buffer.ByteBuf;

import net.createmod.catnip.net.base.ClientboundPacketPayload;
import net.createmod.catnip.net.base.ServerboundPacketPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public record EjectorPlacementPacket(int h, int v, BlockPos pos, Direction facing)
        implements ServerboundPacketPayload {
    public static final StreamCodec<ByteBuf, EjectorPlacementPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT,
                    EjectorPlacementPacket::h,
                    ByteBufCodecs.INT,
                    EjectorPlacementPacket::v,
                    BlockPos.STREAM_CODEC,
                    EjectorPlacementPacket::pos,
                    Direction.STREAM_CODEC,
                    EjectorPlacementPacket::facing,
                    EjectorPlacementPacket::new);

    @Override
    public PacketTypeProvider getTypeProvider() {
        return AllPackets.PLACE_EJECTOR;
    }

    @Override
    public void handle(ServerPlayer player) {
        if (player == null || player.isSpectator() || AdventureUtil.isAdventure(player)) return;
        Level world = player.level();
        if (!world.isLoaded(pos)) return;
        if (!pos.closerThan(player.blockPosition(), 20)) return;
        if (!world.mayInteract(player, pos)) return;
        if (facing == null || !facing.getAxis().isHorizontal()) return;
        int max = AllConfigs.server().kinetics.maxEjectorDistance.get();
        int clampedH = Mth.clamp(h, 1, max);
        int clampedV = Mth.clamp(v, -max, max);
        BlockEntity blockEntity = world.getBlockEntity(pos);
        BlockState state = world.getBlockState(pos);
        if (blockEntity instanceof EjectorBlockEntity ejector)
            ejector.setTarget(clampedH, clampedV);
        if (AllBlocks.WEIGHTED_EJECTOR.has(state))
            world.setBlockAndUpdate(pos, state.setValue(EjectorBlock.HORIZONTAL_FACING, facing));
    }

    public record ClientBoundRequest(BlockPos pos) implements ClientboundPacketPayload {
        public static final StreamCodec<ByteBuf, ClientBoundRequest> STREAM_CODEC =
                BlockPos.STREAM_CODEC.map(ClientBoundRequest::new, ClientBoundRequest::pos);

        @Override
        public PacketTypeProvider getTypeProvider() {
            return AllPackets.S_PLACE_EJECTOR;
        }

        @Override
        @Environment(EnvType.CLIENT)
        public void handle(LocalPlayer player) {
            EjectorTargetHandler.flushSettings(pos);
        }
    }
}
