package com.simibubi.create.content.contraptions.sync;

import com.simibubi.create.AllPackets;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;

import io.netty.buffer.ByteBuf;

import net.createmod.catnip.codecs.stream.CatnipStreamCodecs;
import net.createmod.catnip.net.base.ServerboundPacketPayload;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public record ClientMotionPacket(Vec3 motion, boolean onGround, float limbSwing)
        implements ServerboundPacketPayload {
    public static final StreamCodec<
                    ByteBuf, com.simibubi.create.content.contraptions.sync.ClientMotionPacket>
            STREAM_CODEC =
                    StreamCodec.composite(
                            CatnipStreamCodecs.VEC3,
                            com.simibubi.create.content.contraptions.sync.ClientMotionPacket
                                    ::motion,
                            ByteBufCodecs.BOOL,
                            com.simibubi.create.content.contraptions.sync.ClientMotionPacket
                                    ::onGround,
                            ByteBufCodecs.FLOAT,
                            com.simibubi.create.content.contraptions.sync.ClientMotionPacket
                                    ::limbSwing,
                            com.simibubi.create.content.contraptions.sync.ClientMotionPacket::new);

    @Override
    public PacketTypeProvider getTypeProvider() {
        return AllPackets.CLIENT_MOTION;
    }

    /** Blocks per tick; a rider of the fastest contraption stays far below this. */
    private static final double MAX_MOTION = 4;

    /** Blocks around the player in which a contraption must be, for its rider to report motion. */
    private static final double CONTRAPTION_REACH = 4;

    @Override
    public void handle(ServerPlayer sender) {
        if (sender == null) return;
        // The reported motion overrides the server's own, which the "moved too quickly" check
        // trusts: reject non-finite or fast values and senders far from any contraption.
        if (!Double.isFinite(motion.x)
                || !Double.isFinite(motion.y)
                || !Double.isFinite(motion.z)
                || !Float.isFinite(limbSwing)
                || motion.lengthSqr() > MAX_MOTION * MAX_MOTION) return;
        if (sender.level()
                .getEntitiesOfClass(
                        AbstractContraptionEntity.class,
                        sender.getBoundingBox().inflate(CONTRAPTION_REACH))
                .isEmpty()) return;
        sender.setDeltaMovement(motion);
        sender.setOnGround(onGround);
        if (onGround) {
            sender.causeFallDamage(sender.fallDistance, 1, sender.damageSources().fall());
            sender.fallDistance = 0;
            sender.connection.aboveGroundTickCount = 0;
            sender.connection.aboveGroundVehicleTickCount = 0;
        }
        CatnipServices.NETWORK.sendToClientsTrackingEntity(
                sender, new LimbSwingUpdatePacket(sender.getId(), sender.position(), limbSwing));
    }
}
