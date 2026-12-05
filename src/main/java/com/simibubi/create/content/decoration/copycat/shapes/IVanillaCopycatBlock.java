package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomFrictionBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomLandingEffectsBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomRunningEffectsBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomSoundTypeBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.EnchantmentBonusBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.ExplosionResistanceBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.FaceHidingBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.LightEmissiveBlock;

import net.fabricmc.fabric.api.block.BlockPickInteractionAware;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

import org.jetbrains.annotations.Nullable;

/**
 * Shared mixin-free default wiring for copycat blocks that subclass vanilla blocks (doors, fences,
 * walls, trapdoors, buttons, pressure plates, panes, ladders) while using Create's non-ticking
 * {@link CopycatBlockEntity}.
 */
public interface IVanillaCopycatBlock
        extends ICopycatBlock,
                IBE<CopycatBlockEntity>,
                IWrenchable,
                CustomFrictionBlock,
                CustomSoundTypeBlock,
                LightEmissiveBlock,
                ExplosionResistanceBlock,
                BlockPickInteractionAware,
                CustomLandingEffectsBlock,
                CustomRunningEffectsBlock,
                EnchantmentBonusBlock,
                FaceHidingBlock {

    @Nullable
    @Override
    default <S extends BlockEntity> BlockEntityTicker<S> getTicker(
            Level level, BlockState state, BlockEntityType<S> type) {
        return null;
    }

    @Override
    default Class<CopycatBlockEntity> getBlockEntityClass() {
        return CopycatBlockEntity.class;
    }

    @Override
    default BlockEntityType<? extends CopycatBlockEntity> getBlockEntityType() {
        return AllBlockEntityTypes.COPYCAT.get();
    }

    @Override
    default InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        onWrenched(state, context);
        return IWrenchable.super.onSneakWrenched(state, context);
    }

    @Override
    default InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return ICopycatBlock.onWrenchedCopycat(state, context);
    }

    @Override
    default boolean canConnectTexturesToward(
            BlockAndTintGetter reader, BlockPos fromPos, BlockPos toPos, BlockState state) {
        return true;
    }

    @Override
    default boolean supportsExternalFaceHiding(BlockState state) {
        return true;
    }

    @Override
    default boolean hidesNeighborFace(
            BlockGetter level,
            BlockPos pos,
            BlockState state,
            BlockState neighborState,
            Direction dir) {
        if (!canFaceBeOccluded(state, dir)) return false;
        BlockState selfMat = ICopycatBlock.getMaterial(level, pos);
        BlockState neighborMat =
                neighborState.getBlock() instanceof ICopycatBlock
                        ? ICopycatBlock.getMaterial(level, pos.relative(dir))
                        : neighborState;
        return selfMat.skipRendering(neighborMat, dir.getOpposite());
    }

    @Override
    default SoundType getSoundType(
            BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return ICopycatBlock.getSoundTypeCopycat(level, pos);
    }

    @Override
    default float getFriction(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return ICopycatBlock.getFrictionCopycat(state, level, pos, entity);
    }

    @Override
    default int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return ICopycatBlock.getLightEmissionCopycat(state, level, pos);
    }

    @Override
    default float getExplosionResistance(
            BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return ICopycatBlock.getExplosionResistanceCopycat(state, level, pos, explosion);
    }

    @Override
    default ItemStack getPickedStack(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            @Nullable Player player,
            @Nullable HitResult result) {
        return ICopycatBlock.getPickedStackCopycat((Block) this, state, level, pos, player, result);
    }

    @Override
    default boolean addLandingEffects(
            BlockState state1,
            ServerLevel level,
            BlockPos pos,
            BlockState state2,
            LivingEntity entity,
            int numberOfParticles) {
        return ICopycatBlock.addLandingEffectsCopycat(
                state1, level, pos, state2, entity, numberOfParticles);
    }

    @Override
    default boolean addRunningEffects(BlockState state, Level level, BlockPos pos, Entity entity) {
        return ICopycatBlock.addRunningEffectsCopycat(state, level, pos, entity);
    }

    @Override
    default int getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
        return ICopycatBlock.getEnchantPowerBonusCopycat(state, level, pos);
    }
}
