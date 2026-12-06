package com.simibubi.create.content.decoration.copycat.shapes;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.decoration.copycat.CopycatPart;
import com.simibubi.create.content.decoration.copycat.ICopycatBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;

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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CopycatFluidPipeBlock extends FluidPipeBlock
        implements ICopycatBlock,
                CustomFrictionBlock,
                CustomSoundTypeBlock,
                LightEmissiveBlock,
                ExplosionResistanceBlock,
                BlockPickInteractionAware,
                CustomLandingEffectsBlock,
                CustomRunningEffectsBlock,
                EnchantmentBonusBlock {

    private static final CopycatPart ARM_NORTH =
            CopycatPart.of(4, 4, 0, 12, 12, 4, Direction.SOUTH);
    private static final CopycatPart ARM_DOWN = CopycatPart.of(4, 0, 4, 12, 4, 12, Direction.UP);
    private static final CopycatPart ARM_UP = CopycatPart.of(4, 12, 4, 12, 16, 12, Direction.DOWN);

    public CopycatFluidPipeBlock(Properties properties) {
        super(properties);
    }

    public static List<CopycatPart> getParts(BlockState state) {
        List<CopycatPart> parts = new ArrayList<>(7);
        int coreSkipMask = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (state.getValue(PROPERTY_BY_DIRECTION.get(dir))) {
                coreSkipMask |= 1 << dir.get3DDataValue();
                parts.add(ARM_NORTH.rotateFromNorth(dir));
            }
        }
        if (state.getValue(DOWN)) {
            coreSkipMask |= 1 << Direction.DOWN.get3DDataValue();
            parts.add(ARM_DOWN);
        }
        if (state.getValue(UP)) {
            coreSkipMask |= 1 << Direction.UP.get3DDataValue();
            parts.add(ARM_UP);
        }
        parts.add(0, new CopycatPart(4, 4, 4, 12, 12, 12, coreSkipMask));
        return parts;
    }

    @Override
    public BlockEntityType<? extends FluidPipeBlockEntity> getBlockEntityType() {
        return AllBlockEntityTypes.COPYCAT_FLUID_PIPE.get();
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
        if (res.consumesAction()) return res;
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        InteractionResult res = ICopycatBlock.onWrenchedCopycat(state, context);
        if (res.consumesAction()) return res;
        // Never convert a copycat fluid pipe into a regular glass fluid pipe on wrench;
        // only remove an attached bracket if present.
        if (tryRemoveBracket(context)) return InteractionResult.SUCCESS;
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        onWrenched(state, context);
        return super.onSneakWrenched(state, context);
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        ICopycatBlock.setPlacedByCopycat(this, level, pos, state, placer, stack);
    }

    @Override
    public void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        ICopycatBlock.onRemoveCopycat(state, level, pos, newState, isMoving);
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public BlockState playerWillDestroy(
            Level level, BlockPos pos, BlockState state, Player player) {
        ICopycatBlock.playerWillDestroyCopycat(level, pos, state, player);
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
                this, state, level, pos, side, queryState, queryPos);
    }

    @Override
    public SoundType getSoundType(
            BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return ICopycatBlock.getSoundTypeCopycat(level, pos);
    }

    @Override
    public float getFriction(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return ICopycatBlock.getFrictionCopycat(state, level, pos, entity);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return ICopycatBlock.getLightEmissionCopycat(state, level, pos);
    }

    @Override
    public float getExplosionResistance(
            BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return ICopycatBlock.getExplosionResistanceCopycat(state, level, pos, explosion);
    }

    @Override
    public ItemStack getPickedStack(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            @Nullable Player player,
            @Nullable HitResult result) {
        return ICopycatBlock.getPickedStackCopycat(this, state, level, pos, player, result);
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
                state1, level, pos, state2, entity, numberOfParticles);
    }

    @Override
    public boolean addRunningEffects(BlockState state, Level level, BlockPos pos, Entity entity) {
        return ICopycatBlock.addRunningEffectsCopycat(state, level, pos, entity);
    }

    @Override
    public int getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
        return ICopycatBlock.getEnchantPowerBonusCopycat(state, level, pos);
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
