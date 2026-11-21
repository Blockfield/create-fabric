package com.simibubi.create.content.equipment.zapper.terrainzapper;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.zapper.PlacementPatterns;
import com.simibubi.create.content.equipment.zapper.ZapperItem;
import com.simibubi.create.foundation.utility.CreateLang;

import net.createmod.catnip.gui.ScreenOpener;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

public class WorldshaperItem extends ZapperItem {

    public WorldshaperItem(Properties properties) {
        super(properties);
    }

    @Override
    @Environment(value = EnvType.CLIENT)
    protected void openHandgunGUI(ItemStack item, InteractionHand hand) {
        ScreenOpener.open(new WorldshaperScreen(item, hand));
    }

    @Override
    protected int getZappingRange(ItemStack stack) {
        return 128;
    }

    @Override
    protected int getCooldownDelay(ItemStack item) {
        return 2;
    }

    @Override
    public Component validateUsage(ItemStack item) {
        if (!item.has(AllDataComponents.SHAPER_BRUSH_PARAMS))
            return CreateLang.translateDirect("terrainzapper.shiftRightClickToSet");
        return super.validateUsage(item);
    }

    @Override
    protected boolean canActivateWithoutSelectedBlock(ItemStack stack) {
        TerrainTools tool = stack.getOrDefault(AllDataComponents.SHAPER_TOOL, TerrainTools.Fill);
        return !tool.requiresSelectedBlock();
    }

    @Override
    protected boolean activate(
            Level world,
            Player player,
            ItemStack stack,
            BlockState stateToUse,
            BlockHitResult raytrace,
            CompoundTag data) {

        BlockPos targetPos = raytrace.getBlockPos();
        List<BlockPos> affectedPositions = new ArrayList<>();

        Brush brush =
                stack.getOrDefault(AllDataComponents.SHAPER_BRUSH, TerrainBrushes.Cuboid).get();
        BlockPos params = stack.get(AllDataComponents.SHAPER_BRUSH_PARAMS);
        PlacementOptions option =
                stack.getOrDefault(
                        AllDataComponents.SHAPER_PLACEMENT_OPTIONS, PlacementOptions.Merged);
        TerrainTools tool = stack.getOrDefault(AllDataComponents.SHAPER_TOOL, TerrainTools.Fill);

        brush.set(params.getX(), params.getY(), params.getZ());
        targetPos =
                targetPos.offset(
                        brush.getOffset(player.getLookAngle(), raytrace.getDirection(), option));
        brush.addToGlobalPositions(
                world, targetPos, raytrace.getDirection(), affectedPositions, tool);
        PlacementPatterns.applyPattern(affectedPositions, stack);
        brush.redirectTool(tool)
                .run(world, affectedPositions, raytrace.getDirection(), stateToUse, data, player);

        return true;
    }

    public static void configureSettings(
            ItemStack stack,
            PlacementPatterns pattern,
            TerrainBrushes brush,
            int brushParamX,
            int brushParamY,
            int brushParamZ,
            TerrainTools tool,
            PlacementOptions placement) {
        // Only the screen clamps the sizes; an unclamped client value would make activate() walk
        // an arbitrarily large volume. Surface and Cluster send two flags in Y and Z (0 = on,
        // 1 = off) that are not sizes, so they keep their own range.
        Brush shape = brush.get();
        brushParamX = Mth.clamp(brushParamX, shape.getMin(0), shape.getMax(0));
        if (shape.hasConnectivityOptions()) {
            brushParamY = Mth.clamp(brushParamY, 0, 1);
            brushParamZ = Mth.clamp(brushParamZ, 0, 1);
        } else {
            brushParamY = Mth.clamp(brushParamY, shape.getMin(1), shape.getMax(1));
            brushParamZ = Mth.clamp(brushParamZ, shape.getMin(2), shape.getMax(2));
        }
        stack.set(AllDataComponents.PLACEMENT_PATTERN, pattern);
        stack.set(AllDataComponents.SHAPER_BRUSH, brush);
        stack.set(
                AllDataComponents.SHAPER_BRUSH_PARAMS,
                new BlockPos(brushParamX, brushParamY, brushParamZ));
        stack.set(AllDataComponents.SHAPER_TOOL, tool);
        stack.set(AllDataComponents.SHAPER_PLACEMENT_OPTIONS, placement);
    }
}
