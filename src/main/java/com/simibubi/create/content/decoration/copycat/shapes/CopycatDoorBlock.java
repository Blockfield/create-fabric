package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CopycatDoorBlock extends DoorBlock implements IVanillaCopycatBlock {

    private static final CopycatPart SOUTH_PANEL = CopycatPart.of(0, 0, 13, 16, 16, 16);

    public CopycatDoorBlock(BlockSetType type, Properties properties) {
        super(type, properties);
    }

    public static List<CopycatPart> getParts(BlockState state) {
        Direction facing = state.getValue(FACING);
        boolean open = state.getValue(OPEN);
        boolean rightHinge = state.getValue(HINGE) == DoorHingeSide.RIGHT;
        // Vanilla DoorBlock closed panel sits on the OPPOSITE side of FACING (FACING=NORTH ->
        // z=13..16). When open, a right-hinged door swings onto facing.getCounterClockWise()
        // (e.g. FACING=NORTH, HINGE=RIGHT -> WEST_AABB x=13..16).
        Direction panelSide =
                !open
                        ? facing
                        : (rightHinge ? facing.getCounterClockWise() : facing.getClockWise());
        return List.of(SOUTH_PANEL.rotateFromNorth(panelSide));
    }

    private BlockPos otherHalfPos(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
    }

    private void syncOtherHalf(Level level, BlockState state, BlockPos pos) {
        if (level.isClientSide()) return;
        if (!(level.getBlockEntity(pos) instanceof CopycatBlockEntity selfBe)) return;
        if (!selfBe.hasCustomMaterial()) return;
        BlockPos otherPos = otherHalfPos(state, pos);
        if (level.getBlockState(otherPos).is(this)
                && level.getBlockEntity(otherPos) instanceof CopycatBlockEntity otherBe) {
            otherBe.setMaterial(selfBe.getMaterial());
            otherBe.setConsumedItem(selfBe.getConsumedItem());
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult) {
        ItemInteractionResult res =
                ICopycatBlock.useItemOnCopycat(
                        this, stack, state, level, pos, player, hand, hitResult);
        if (res.consumesAction()) {
            syncOtherHalf(level, state, pos);
            return res;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        InteractionResult res = IVanillaCopycatBlock.super.onWrenched(state, context);
        if (res.consumesAction()) {
            BlockPos otherPos = otherHalfPos(state, pos);
            if (level.getBlockState(otherPos).is(this)
                    && level.getBlockEntity(otherPos) instanceof CopycatBlockEntity otherBe) {
                otherBe.setMaterial(AllBlocks.COPYCAT_BASE.getDefaultState());
                otherBe.setConsumedItem(ItemStack.EMPTY);
            }
        }
        return res;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            Level level = context.getLevel();
            BlockPos lowerPos = context.getClickedPos().below();
            BlockState lowerState = level.getBlockState(lowerPos);
            if (lowerState.is(this)) {
                UseOnContext lowered =
                        new UseOnContext(
                                level,
                                context.getPlayer(),
                                context.getHand(),
                                context.getItemInHand(),
                                new BlockHitResult(
                                        context.getClickLocation(),
                                        context.getClickedFace(),
                                        lowerPos,
                                        context.isInside()));
                return IVanillaCopycatBlock.super.onSneakWrenched(lowerState, lowered);
            }
        }
        return IVanillaCopycatBlock.super.onSneakWrenched(state, context);
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        ICopycatBlock.setPlacedByCopycat(this, level, pos, state, placer, stack);
        syncOtherHalf(level, state, pos);
    }

    @Override
    public void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.hasBlockEntity() && state.getBlock() != newState.getBlock()) {
            if (!isMoving
                    && state.getValue(HALF) == DoubleBlockHalf.LOWER
                    && level.getBlockEntity(pos) instanceof CopycatBlockEntity cbe) {
                ItemStack consumed = cbe.getConsumedItem();
                if (!consumed.isEmpty()) Block.popResource(level, pos, consumed);
            }
            level.removeBlockEntity(pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public BlockState playerWillDestroy(
            Level level, BlockPos pos, BlockState state, Player player) {
        if (player.isCreative()) {
            ICopycatBlock.playerWillDestroyCopycat(level, pos, state, player);
            BlockPos otherPos = otherHalfPos(state, pos);
            if (level.getBlockState(otherPos).is(this))
                ICopycatBlock.playerWillDestroyCopycat(level, otherPos, state, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    @Environment(EnvType.CLIENT)
    public BlockState getAppearance(
            BlockState state,
            BlockAndTintGetter level,
            BlockPos pos,
            Direction side,
            @Nullable BlockState queryState,
            @Nullable BlockPos queryPos) {
        return ICopycatBlock.getAppearanceCopycat(
                this, state, level, pos, side, queryState, queryPos);
    }

    @Override
    public void fallOn(
            Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        ICopycatBlock.fallOnCopycat(level, state, pos, entity, fallDistance);
    }

    @Override
    public float getDestroyProgress(
            BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return ICopycatBlock.getDestroyProgressCopycat(state, player, level, pos);
    }
}
