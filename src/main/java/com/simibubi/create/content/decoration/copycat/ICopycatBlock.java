package com.simibubi.create.content.decoration.copycat;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags.AllBlockTags;
import com.simibubi.create.foundation.utility.AdventureUtil;

import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomFrictionBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomLandingEffectsBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.CustomRunningEffectsBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.EnchantmentBonusBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.ExplosionResistanceBlock;
import io.github.fabricators_of_create.porting_lib.blocks.extensions.LightEmissiveBlock;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.block.BlockPickInteractionAware;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Function;

public interface ICopycatBlock {

    default boolean isAcceptedRegardless(BlockState material) {
        return false;
    }

    default BlockState prepareMaterial(
            Level level,
            BlockPos pos,
            BlockState state,
            Player player,
            InteractionHand hand,
            BlockHitResult hit,
            BlockState material) {
        return material;
    }

    @Nullable
    default BlockState getAcceptedBlockState(
            @Nullable Level level, BlockPos pos, ItemStack item, @Nullable Direction face) {
        if (!(item.getItem() instanceof BlockItem bi)) return null;

        Block block = bi.getBlock();
        if (block instanceof ICopycatBlock) return null;

        BlockState appliedState = block.defaultBlockState();
        boolean hardCodedAllow = isAcceptedRegardless(appliedState);

        if (!AllBlockTags.COPYCAT_ALLOW.matches(block) && !hardCodedAllow) {
            if (AllBlockTags.COPYCAT_DENY.matches(block)) return null;
            if (block instanceof EntityBlock) return null;
            if (block instanceof StairBlock) return null;

            if (level != null) {
                VoxelShape shape = appliedState.getShape(level, pos);
                if (shape.isEmpty() || !shape.bounds().equals(Shapes.block().bounds())) return null;

                VoxelShape collisionShape = appliedState.getCollisionShape(level, pos);
                if (collisionShape.isEmpty()) return null;
            }
        }

        if (face != null) {
            Axis axis = face.getAxis();

            if (appliedState.hasProperty(BlockStateProperties.FACING))
                appliedState = appliedState.setValue(BlockStateProperties.FACING, face);
            if (appliedState.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && axis != Axis.Y)
                appliedState = appliedState.setValue(BlockStateProperties.HORIZONTAL_FACING, face);
            if (appliedState.hasProperty(BlockStateProperties.AXIS))
                appliedState = appliedState.setValue(BlockStateProperties.AXIS, axis);
            if (appliedState.hasProperty(BlockStateProperties.HORIZONTAL_AXIS) && axis != Axis.Y)
                appliedState = appliedState.setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
        }

        return appliedState;
    }

    default boolean isIgnoredConnectivitySide(
            BlockAndTintGetter reader,
            BlockState state,
            Direction face,
            @Nullable BlockPos fromPos,
            @Nullable BlockPos toPos) {
        return false;
    }

    boolean canConnectTexturesToward(
            BlockAndTintGetter reader, BlockPos fromPos, BlockPos toPos, BlockState state);

    default boolean canFaceBeOccluded(BlockState state, Direction face) {
        return false;
    }

    default boolean shouldFaceAlwaysRender(BlockState state, Direction face) {
        return false;
    }

    static BlockState getMaterial(BlockGetter reader, BlockPos targetPos) {
        if (reader.getBlockEntity(targetPos) instanceof ICopycatBlockEntity cbe)
            return cbe.getMaterial();
        return Blocks.AIR.defaultBlockState();
    }

    static ItemInteractionResult useItemOnCopycat(
            ICopycatBlock self,
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult) {
        if (player == null || AdventureUtil.isAdventure(player))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        Direction face = hitResult.getDirection();
        BlockState materialIn = self.getAcceptedBlockState(level, pos, stack, face);

        if (materialIn != null)
            materialIn =
                    self.prepareMaterial(level, pos, state, player, hand, hitResult, materialIn);
        if (materialIn == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ICopycatBlockEntity cbe))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        BlockState material = materialIn;
        if (cbe.getMaterial().is(material.getBlock())) {
            if (!cbe.cycleMaterial())
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            level.playSound(
                    null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .75f, .95f);
            return ItemInteractionResult.SUCCESS;
        }
        if (cbe.hasCustomMaterial()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        cbe.setMaterial(material);
        cbe.setConsumedItem(stack);
        level.playSound(
                null, pos, material.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, .75f);

        if (player.isCreative()) return ItemInteractionResult.SUCCESS;

        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, ItemStack.EMPTY);
        return ItemInteractionResult.SUCCESS;
    }

    static InteractionResult onWrenchedCopycat(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof ICopycatBlockEntity cbe))
            return InteractionResult.PASS;
        ItemStack consumedItem = cbe.getConsumedItem();
        if (!cbe.hasCustomMaterial()) return InteractionResult.PASS;
        Player player = context.getPlayer();
        if (player != null && !player.isCreative())
            player.getInventory().placeItemBackInInventory(consumedItem);
        level.levelEvent(2001, pos, Block.getId(state));
        cbe.setMaterial(AllBlocks.COPYCAT_BASE.getDefaultState());
        cbe.setConsumedItem(ItemStack.EMPTY);
        return InteractionResult.SUCCESS;
    }

    static void setPlacedByCopycat(
            ICopycatBlock self,
            Level level,
            BlockPos pos,
            BlockState state,
            @Nullable LivingEntity placer,
            ItemStack stack) {
        if (placer == null) return;
        ItemStack offhandItem = placer.getItemInHand(InteractionHand.OFF_HAND);
        BlockState appliedState =
                self.getAcceptedBlockState(
                        level, pos, offhandItem, Direction.orderedByNearest(placer)[0]);
        if (appliedState == null) return;
        if (!(level.getBlockEntity(pos) instanceof ICopycatBlockEntity cbe)) return;
        if (cbe.hasCustomMaterial()) return;

        cbe.setMaterial(appliedState);
        cbe.setConsumedItem(offhandItem);

        if (placer instanceof Player player && player.isCreative()) return;
        offhandItem.shrink(1);
        if (offhandItem.isEmpty()) placer.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    }

    static void onRemoveCopycat(
            BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.hasBlockEntity() || state.getBlock() == newState.getBlock()) return;
        if (!isMoving && level.getBlockEntity(pos) instanceof ICopycatBlockEntity cbe) {
            ItemStack consumed = cbe.getConsumedItem();
            if (!consumed.isEmpty()) Block.popResource(level, pos, consumed);
        }
        level.removeBlockEntity(pos);
    }

    static void playerWillDestroyCopycat(
            Level level, BlockPos pos, BlockState state, Player player) {
        if (player.isCreative() && level.getBlockEntity(pos) instanceof ICopycatBlockEntity cbe)
            cbe.setConsumedItem(ItemStack.EMPTY);
    }

    @Environment(EnvType.CLIENT)
    static BlockState getAppearanceCopycat(
            ICopycatBlock self,
            BlockState state,
            BlockAndTintGetter level,
            BlockPos pos,
            Direction side,
            @Nullable BlockState queryState,
            @Nullable BlockPos queryPos) {
        if (self.isIgnoredConnectivitySide(level, state, side, pos, queryPos)) return state;
        return CopycatModel.getMaterial(getMaterial(level, pos));
    }

    static SoundType getSoundTypeCopycat(BlockGetter level, BlockPos pos) {
        return getMaterial(level, pos).getSoundType();
    }

    static float getFrictionCopycat(
            BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return maybeMaterialAs(
                level,
                pos,
                CustomFrictionBlock.class,
                (material, block) -> block.getFriction(material, level, pos, entity),
                material -> material.getBlock().getFriction());
    }

    static int getLightEmissionCopycat(BlockState state, BlockGetter level, BlockPos pos) {
        return maybeMaterialAs(
                level,
                pos,
                LightEmissiveBlock.class,
                (material, block) -> block.getLightEmission(material, level, pos),
                BlockStateBase::getLightEmission);
    }

    static float getExplosionResistanceCopycat(
            BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return maybeMaterialAs(
                level,
                pos,
                ExplosionResistanceBlock.class,
                (material, block) -> block.getExplosionResistance(material, level, pos, explosion),
                material -> material.getBlock().getExplosionResistance());
    }

    static ItemStack getPickedStackCopycat(
            Block self,
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            @Nullable Player player,
            @Nullable HitResult result) {
        BlockState material = getMaterial(level, pos);
        if (AllBlocks.COPYCAT_BASE.has(material)
                || material.isAir()
                || (player != null && player.isShiftKeyDown())) return new ItemStack(self);
        return maybeMaterialAs(
                level,
                pos,
                BlockPickInteractionAware.class,
                (mat, block) -> block.getPickedStack(mat, level, pos, player, result),
                mat ->
                        level instanceof LevelReader reader
                                ? mat.getBlock().getCloneItemStack(reader, pos, mat)
                                : new ItemStack(mat.getBlock()));
    }

    static boolean addLandingEffectsCopycat(
            BlockState state1,
            ServerLevel level,
            BlockPos pos,
            BlockState state2,
            LivingEntity entity,
            int numberOfParticles) {
        return maybeMaterialAs(
                level,
                pos,
                CustomLandingEffectsBlock.class,
                (material, block) ->
                        block.addLandingEffects(
                                material, level, pos, material, entity, numberOfParticles),
                material -> false);
    }

    static boolean addRunningEffectsCopycat(
            BlockState state, Level level, BlockPos pos, Entity entity) {
        return maybeMaterialAs(
                level,
                pos,
                CustomRunningEffectsBlock.class,
                (material, block) -> block.addRunningEffects(material, level, pos, entity),
                material -> false);
    }

    static int getEnchantPowerBonusCopycat(BlockState state, LevelReader level, BlockPos pos) {
        return maybeMaterialAs(
                level,
                pos,
                EnchantmentBonusBlock.class,
                (material, block) -> block.getEnchantPowerBonus(material, level, pos),
                material -> 0);
    }

    static void fallOnCopycat(
            Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        BlockState material = getMaterial(level, pos);
        material.getBlock().fallOn(level, material, pos, entity, fallDistance);
    }

    static float getDestroyProgressCopycat(
            BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState material = getMaterial(level, pos);
        if (material.isAir()) return 0.05f;
        return material.getDestroyProgress(player, level, pos);
    }

    static <T, R> R maybeMaterialAs(
            BlockGetter level,
            BlockPos pos,
            Class<T> clazz,
            BiFunction<BlockState, T, R> ifType,
            Function<BlockState, R> ifNot) {
        BlockState material = getMaterial(level, pos);
        Block block = material.getBlock();
        if (clazz.isInstance(block)) return ifType.apply(material, clazz.cast(block));
        return ifNot.apply(material);
    }
}
