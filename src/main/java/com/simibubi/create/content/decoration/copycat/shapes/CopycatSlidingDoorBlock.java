package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;

import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomFrictionBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomLandingEffectsBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomRunningEffectsBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomSoundTypeBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.EnchantmentBonusBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.ExplosionResistanceBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.LightEmissiveBlock;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.block.BlockPickInteractionAware;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import org.jetbrains.annotations.Nullable;

public class CopycatSlidingDoorBlock extends SlidingDoorBlock
        implements ICopycatBlock,
                CustomFrictionBlock,
                CustomSoundTypeBlock,
                LightEmissiveBlock,
                ExplosionResistanceBlock,
                BlockPickInteractionAware,
                CustomLandingEffectsBlock,
                CustomRunningEffectsBlock,
                EnchantmentBonusBlock {

    public static CopycatSlidingDoorBlock sliding(Properties properties) {
        return new CopycatSlidingDoorBlock(properties, false);
    }

    public static CopycatSlidingDoorBlock folding(Properties properties) {
        return new CopycatSlidingDoorBlock(properties, true);
    }

    public CopycatSlidingDoorBlock(Properties properties, boolean folds) {
        super(properties, TRAIN_SET_TYPE.get(), folds);
    }

    private static BlockPos lowerPos(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    public BlockEntityType<? extends SlidingDoorBlockEntity> getBlockEntityType() {
        return AllBlockEntityTypes.COPYCAT_SLIDING_DOOR.get();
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
        BlockPos bePos = lowerPos(state, pos);
        ItemInteractionResult res =
                ICopycatBlock.useItemOnCopycat(
                        this, stack, state, level, bePos, player, hand, hitResult);
        if (res.consumesAction()) return res;
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        BlockPos bePos = lowerPos(state, context.getClickedPos());
        UseOnContext lowered =
                bePos.equals(context.getClickedPos())
                        ? context
                        : new UseOnContext(
                                context.getLevel(),
                                context.getPlayer(),
                                context.getHand(),
                                context.getItemInHand(),
                                new BlockHitResult(
                                        context.getClickLocation(),
                                        context.getClickedFace(),
                                        bePos,
                                        context.isInside()));
        InteractionResult res = ICopycatBlock.onWrenchedCopycat(state, lowered);
        if (res.consumesAction()) return res;
        return super.onWrenched(state, context);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockPos bePos = lowerPos(state, context.getClickedPos());
        if (!bePos.equals(context.getClickedPos())) {
            BlockState lowerState = context.getLevel().getBlockState(bePos);
            if (lowerState.is(this)) {
                UseOnContext lowered =
                        new UseOnContext(
                                context.getLevel(),
                                context.getPlayer(),
                                context.getHand(),
                                context.getItemInHand(),
                                new BlockHitResult(
                                        context.getClickLocation(),
                                        context.getClickedFace(),
                                        bePos,
                                        context.isInside()));
                onWrenched(lowerState, lowered);
                return super.onSneakWrenched(lowerState, lowered);
            }
        }
        onWrenched(state, context);
        return super.onSneakWrenched(state, context);
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        ICopycatBlock.setPlacedByCopycat(this, level, lowerPos(state, pos), state, placer, stack);
    }

    @Override
    public void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            ICopycatBlock.onRemoveCopycat(state, level, pos, newState, isMoving);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public BlockState playerWillDestroy(
            Level level, BlockPos pos, BlockState state, Player player) {
        ICopycatBlock.playerWillDestroyCopycat(level, lowerPos(state, pos), state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public boolean canConnectTexturesToward(
            BlockAndTintGetter reader, BlockPos fromPos, BlockPos toPos, BlockState state) {
        return true;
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
                this, state, level, lowerPos(state, pos), side, queryState, queryPos);
    }

    @Override
    public SoundType getSoundType(
            BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return ICopycatBlock.getSoundTypeCopycat(level, lowerPos(state, pos));
    }

    @Override
    public float getFriction(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return ICopycatBlock.getFrictionCopycat(state, level, lowerPos(state, pos), entity);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return ICopycatBlock.getLightEmissionCopycat(state, level, lowerPos(state, pos));
    }

    @Override
    public float getExplosionResistance(
            BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return ICopycatBlock.getExplosionResistanceCopycat(
                state, level, lowerPos(state, pos), explosion);
    }

    @Override
    public ItemStack getPickedStack(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            @Nullable Player player,
            @Nullable HitResult result) {
        return ICopycatBlock.getPickedStackCopycat(
                this, state, level, lowerPos(state, pos), player, result);
    }

    @Override
    public boolean addLandingEffects(
            BlockState state1,
            ServerLevel level,
            BlockPos pos,
            BlockState state2,
            LivingEntity entity,
            int numberOfParticles) {
        return ICopycatBlock.addLandingEffectsCopycat(
                state1, level, lowerPos(state1, pos), state2, entity, numberOfParticles);
    }

    @Override
    public boolean addRunningEffects(BlockState state, Level level, BlockPos pos, Entity entity) {
        return ICopycatBlock.addRunningEffectsCopycat(state, level, lowerPos(state, pos), entity);
    }

    @Override
    public int getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
        return ICopycatBlock.getEnchantPowerBonusCopycat(state, level, lowerPos(state, pos));
    }

    @Override
    public void fallOn(
            Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        ICopycatBlock.fallOnCopycat(level, state, lowerPos(state, pos), entity, fallDistance);
    }

    @Override
    public float getDestroyProgress(
            BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return ICopycatBlock.getDestroyProgressCopycat(state, player, level, lowerPos(state, pos));
    }
}
