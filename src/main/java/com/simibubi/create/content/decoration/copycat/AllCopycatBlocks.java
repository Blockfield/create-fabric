package com.simibubi.create.content.decoration.copycat;

import static com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour.interactionBehaviour;
import static com.simibubi.create.api.behaviour.movement.MovementBehaviour.movementBehaviour;
import static com.simibubi.create.foundation.data.ModelGen.customItemModel;

import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.AllTags;
import com.simibubi.create.AllTags.AllBlockTags;
import com.simibubi.create.AllTags.AllItemTags;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.behaviour.DoorMovingInteraction;
import com.simibubi.create.content.contraptions.behaviour.TrapdoorMovingInteraction;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatBeamBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatBoardBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatBoxBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatButtonBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatByteBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatBytePanelBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatCatwalkBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatCogwheelBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatCornerSliceBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatDoorBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFenceBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFenceGateBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFlatPaneBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFluidPipeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatFullBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatGhostBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatHalfLayerBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatHalfPanelBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatLadderBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatLayerBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatPaneBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatPressurePlateBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatShaftBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatShapeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlabBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSliceBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlidingDoorBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlopeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatSlopeLayerBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatStackedHalfLayerBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatStairsBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatTrapdoorBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatVerticalHalfLayerBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatVerticalSliceBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatVerticalSlopeBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatVerticalStairsBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatVerticalStepBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatWallBlock;
import com.simibubi.create.content.decoration.copycat.shapes.CopycatWeightedPressurePlateBlock;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorMovementBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockModel;
import com.simibubi.create.content.kinetics.simpleRelays.CogwheelBlockItem;
import com.simibubi.create.foundation.data.BuilderTransformers;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.infrastructure.config.CStress;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.DataIngredient;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;

import java.util.List;

public final class AllCopycatBlocks {

    private static final CreateRegistrate REGISTRATE = Create.registrate();

    static {
        REGISTRATE.setCreativeTab(AllCreativeModeTabs.BASE_CREATIVE_TAB.key());
    }

    // Group 1: Core building & slope shapes (15)

    public static final BlockEntry<CopycatFullBlock> COPYCAT_BLOCK =
            REGISTRATE
                    .block("copycat_block", CopycatFullBlock::new)
                    .transform(BuilderTransformers.copycat())
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.fullBlock()))
                    .item()
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "block"))
                    .register();

    public static final BlockEntry<CopycatGhostBlock> COPYCAT_GHOST_BLOCK =
            REGISTRATE
                    .block("copycat_ghost_block", CopycatGhostBlock::new)
                    .transform(BuilderTransformers.copycat())
                    .properties(p -> p.noCollission())
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.fullBlock()))
                    .item()
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "block"))
                    .register();

    public static final BlockEntry<CopycatSlabBlock> COPYCAT_SLAB =
            multiState("copycat_slab", CopycatSlabBlock::new)
                    .tag(BlockTags.SLABS)
                    .loot((lr, block) -> lr.add(block, lr.createSlabItemTable(block)))
                    .item()
                    .tag(ItemTags.SLABS)
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "slab"))
                    .register();

    public static final BlockEntry<CopycatStairsBlock> COPYCAT_STAIRS =
            REGISTRATE
                    .block("copycat_stairs", CopycatStairsBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .tag(BlockTags.STAIRS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.stairs()))
                    .item()
                    .tag(ItemTags.STAIRS)
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "stairs"))
                    .register();

    public static final BlockEntry<CopycatVerticalStairsBlock> COPYCAT_VERTICAL_STAIRS =
            simpleShape(
                    "copycat_vertical_stairs",
                    CopycatVerticalStairsBlock::new,
                    "vertical_stairs",
                    1);

    public static final BlockEntry<CopycatVerticalStepBlock> COPYCAT_VERTICAL_STEP =
            simpleShape("copycat_vertical_step", CopycatVerticalStepBlock::new, "vertical_step", 4);

    public static final BlockEntry<CopycatBeamBlock> COPYCAT_BEAM =
            simpleShape("copycat_beam", CopycatBeamBlock::new, "beam", 4);

    public static final BlockEntry<CopycatLayerBlock> COPYCAT_LAYER =
            simpleShape("copycat_layer", CopycatLayerBlock::new, "layer", 8);

    public static final BlockEntry<CopycatSliceBlock> COPYCAT_SLICE =
            simpleShape("copycat_slice", CopycatSliceBlock::new, "slice", 8);

    public static final BlockEntry<CopycatVerticalSliceBlock> COPYCAT_VERTICAL_SLICE =
            simpleShape(
                    "copycat_vertical_slice", CopycatVerticalSliceBlock::new, "vertical_slice", 8);

    public static final BlockEntry<CopycatCornerSliceBlock> COPYCAT_CORNER_SLICE =
            simpleShape("copycat_corner_slice", CopycatCornerSliceBlock::new, "corner_slice", 8);

    public static final BlockEntry<CopycatHalfPanelBlock> COPYCAT_HALF_PANEL =
            simpleShape("copycat_half_panel", CopycatHalfPanelBlock::new, "half_panel", 8);

    public static final BlockEntry<CopycatSlopeBlock> COPYCAT_SLOPE =
            REGISTRATE
                    .block("copycat_slope", CopycatSlopeBlock::new)
                    .transform(BuilderTransformers.copycat())
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.slope()))
                    .item()
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "slope"))
                    .register();

    public static final BlockEntry<CopycatVerticalSlopeBlock> COPYCAT_VERTICAL_SLOPE =
            REGISTRATE
                    .block("copycat_vertical_slope", CopycatVerticalSlopeBlock::new)
                    .transform(BuilderTransformers.copycat())
                    .onRegister(
                            CreateRegistrate.blockModel(() -> CopycatClientModels.verticalSlope()))
                    .item()
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "vertical_slope"))
                    .register();

    public static final BlockEntry<CopycatSlopeLayerBlock> COPYCAT_SLOPE_LAYER =
            REGISTRATE
                    .block("copycat_slope_layer", CopycatSlopeLayerBlock::new)
                    .transform(BuilderTransformers.copycat())
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.slopeLayer()))
                    .item()
                    .recipe(zincStonecutting(8))
                    .transform(customItemModel("copycat_base", "slope_layer"))
                    .register();

    // Group 2: Multi-state precision & flat pane shapes (9)

    public static final BlockEntry<CopycatByteBlock> COPYCAT_BYTE =
            multiState("copycat_byte", CopycatByteBlock::new)
                    .item()
                    .recipe(zincStonecutting(8))
                    .transform(customItemModel("copycat_base", "byte"))
                    .register();

    public static final BlockEntry<CopycatBytePanelBlock> COPYCAT_BYTE_PANEL =
            multiState("copycat_byte_panel", CopycatBytePanelBlock::new)
                    .item()
                    .recipe(zincStonecutting(8))
                    .transform(customItemModel("copycat_base", "byte_panel"))
                    .register();

    public static final BlockEntry<CopycatBoardBlock> COPYCAT_BOARD =
            multiState("copycat_board", CopycatBoardBlock::new)
                    .item()
                    .recipe(zincStonecutting(8))
                    .transform(customItemModel("copycat_base", "board"))
                    .register();

    public static final BlockEntry<CopycatBoxBlock> COPYCAT_BOX =
            multiState("copycat_box", CopycatBoxBlock::new)
                    .item()
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "box"))
                    .register();

    public static final BlockEntry<CopycatCatwalkBlock> COPYCAT_CATWALK =
            multiState("copycat_catwalk", CopycatCatwalkBlock::new)
                    .item()
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "catwalk"))
                    .register();

    public static final BlockEntry<CopycatHalfLayerBlock> COPYCAT_HALF_LAYER =
            multiState("copycat_half_layer", CopycatHalfLayerBlock::new)
                    .item()
                    .recipe(zincStonecutting(8))
                    .transform(customItemModel("copycat_base", "half_layer"))
                    .register();

    public static final BlockEntry<CopycatVerticalHalfLayerBlock> COPYCAT_VERTICAL_HALF_LAYER =
            multiState("copycat_vertical_half_layer", CopycatVerticalHalfLayerBlock::new)
                    .item()
                    .recipe(zincStonecutting(8))
                    .transform(customItemModel("copycat_base", "vertical_half_layer"))
                    .register();

    public static final BlockEntry<CopycatStackedHalfLayerBlock> COPYCAT_STACKED_HALF_LAYER =
            multiState("copycat_stacked_half_layer", CopycatStackedHalfLayerBlock::new)
                    .item()
                    .recipe(zincStonecutting(8))
                    .transform(customItemModel("copycat_base", "stacked_half_layer"))
                    .register();

    public static final BlockEntry<CopycatFlatPaneBlock> COPYCAT_FLAT_PANE =
            simpleShape("copycat_flat_pane", CopycatFlatPaneBlock::new, "flat_pane", 4);

    // Group 3: Structural, connecting & redstone vanilla-subclass shapes (15)

    public static final BlockEntry<CopycatFenceBlock> COPYCAT_FENCE =
            REGISTRATE
                    .block("copycat_fence", CopycatFenceBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .tag(BlockTags.FENCES, BlockTags.WOODEN_FENCES)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.fence()))
                    .item()
                    .tag(ItemTags.FENCES, ItemTags.WOODEN_FENCES)
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "fence"))
                    .register();

    public static final BlockEntry<CopycatFenceGateBlock> COPYCAT_FENCE_GATE =
            REGISTRATE
                    .block("copycat_fence_gate", CopycatFenceGateBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .tag(BlockTags.FENCE_GATES)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.fenceGate()))
                    .item()
                    .tag(ItemTags.FENCE_GATES)
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "fence_gate"))
                    .register();

    public static final BlockEntry<CopycatWallBlock> COPYCAT_WALL =
            REGISTRATE
                    .block("copycat_wall", CopycatWallBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .tag(BlockTags.WALLS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.wall()))
                    .item()
                    .tag(ItemTags.WALLS)
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "wall"))
                    .register();

    public static final BlockEntry<CopycatPaneBlock> COPYCAT_PANE =
            REGISTRATE
                    .block("copycat_pane", CopycatPaneBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.pane()))
                    .item()
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "pane"))
                    .register();

    public static final BlockEntry<CopycatDoorBlock> COPYCAT_DOOR =
            REGISTRATE
                    .block("copycat_door", p -> new CopycatDoorBlock(BlockSetType.OAK, p))
                    .transform(BuilderTransformers.copycatShape())
                    .onRegister(interactionBehaviour(new DoorMovingInteraction()))
                    .tag(BlockTags.DOORS, BlockTags.WOODEN_DOORS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.door()))
                    .item()
                    .tag(ItemTags.DOORS, ItemTags.WOODEN_DOORS)
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "door"))
                    .register();

    public static final BlockEntry<CopycatDoorBlock> COPYCAT_IRON_DOOR =
            REGISTRATE
                    .block("copycat_iron_door", p -> new CopycatDoorBlock(BlockSetType.IRON, p))
                    .transform(BuilderTransformers.copycatShape())
                    .tag(BlockTags.DOORS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.door()))
                    .item()
                    .tag(ItemTags.DOORS)
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "door"))
                    .register();

    public static final BlockEntry<CopycatTrapdoorBlock> COPYCAT_TRAPDOOR =
            REGISTRATE
                    .block("copycat_trapdoor", p -> new CopycatTrapdoorBlock(BlockSetType.OAK, p))
                    .transform(BuilderTransformers.copycatShape())
                    .onRegister(interactionBehaviour(new TrapdoorMovingInteraction()))
                    .tag(BlockTags.TRAPDOORS, BlockTags.WOODEN_TRAPDOORS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.trapdoor()))
                    .item()
                    .tag(ItemTags.TRAPDOORS, ItemTags.WOODEN_TRAPDOORS)
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "trapdoor"))
                    .register();

    public static final BlockEntry<CopycatTrapdoorBlock> COPYCAT_IRON_TRAPDOOR =
            REGISTRATE
                    .block(
                            "copycat_iron_trapdoor",
                            p -> new CopycatTrapdoorBlock(BlockSetType.IRON, p))
                    .transform(BuilderTransformers.copycatShape())
                    .tag(BlockTags.TRAPDOORS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.trapdoor()))
                    .item()
                    .tag(ItemTags.TRAPDOORS)
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "trapdoor"))
                    .register();

    public static final BlockEntry<CopycatButtonBlock> COPYCAT_WOODEN_BUTTON =
            REGISTRATE
                    .block(
                            "copycat_wooden_button",
                            p -> new CopycatButtonBlock(BlockSetType.OAK, 30, p))
                    .transform(BuilderTransformers.copycatShape())
                    .properties(p -> p.noCollission())
                    .tag(BlockTags.BUTTONS, BlockTags.WOODEN_BUTTONS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.button()))
                    .item()
                    .tag(ItemTags.BUTTONS, ItemTags.WOODEN_BUTTONS)
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "button"))
                    .register();

    public static final BlockEntry<CopycatButtonBlock> COPYCAT_STONE_BUTTON =
            REGISTRATE
                    .block(
                            "copycat_stone_button",
                            p -> new CopycatButtonBlock(BlockSetType.STONE, 20, p))
                    .transform(BuilderTransformers.copycatShape())
                    .properties(p -> p.noCollission())
                    .tag(BlockTags.BUTTONS, BlockTags.STONE_BUTTONS)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.button()))
                    .item()
                    .tag(ItemTags.BUTTONS, ItemTags.STONE_BUTTONS)
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "button"))
                    .register();

    public static final BlockEntry<CopycatPressurePlateBlock> COPYCAT_WOODEN_PRESSURE_PLATE =
            REGISTRATE
                    .block(
                            "copycat_wooden_pressure_plate",
                            p -> new CopycatPressurePlateBlock(BlockSetType.OAK, p))
                    .transform(BuilderTransformers.copycatShape())
                    .properties(p -> p.noCollission())
                    .tag(BlockTags.PRESSURE_PLATES, BlockTags.WOODEN_PRESSURE_PLATES)
                    .onRegister(
                            CreateRegistrate.blockModel(() -> CopycatClientModels.pressurePlate()))
                    .item()
                    .tag(ItemTags.WOODEN_PRESSURE_PLATES)
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "pressure_plate"))
                    .register();

    public static final BlockEntry<CopycatPressurePlateBlock> COPYCAT_STONE_PRESSURE_PLATE =
            REGISTRATE
                    .block(
                            "copycat_stone_pressure_plate",
                            p -> new CopycatPressurePlateBlock(BlockSetType.STONE, p))
                    .transform(BuilderTransformers.copycatShape())
                    .properties(p -> p.noCollission())
                    .tag(BlockTags.PRESSURE_PLATES, BlockTags.STONE_PRESSURE_PLATES)
                    .onRegister(
                            CreateRegistrate.blockModel(() -> CopycatClientModels.pressurePlate()))
                    .item()
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "pressure_plate"))
                    .register();

    public static final BlockEntry<CopycatWeightedPressurePlateBlock>
            COPYCAT_LIGHT_WEIGHTED_PRESSURE_PLATE =
                    REGISTRATE
                            .block(
                                    "copycat_light_weighted_pressure_plate",
                                    p ->
                                            new CopycatWeightedPressurePlateBlock(
                                                    15, BlockSetType.GOLD, p))
                            .transform(BuilderTransformers.copycatShape())
                            .properties(p -> p.noCollission())
                            .tag(BlockTags.PRESSURE_PLATES)
                            .onRegister(
                                    CreateRegistrate.blockModel(
                                            () -> CopycatClientModels.weightedPressurePlate()))
                            .item()
                            .recipe(zincStonecutting(4))
                            .transform(customItemModel("copycat_base", "pressure_plate"))
                            .register();

    public static final BlockEntry<CopycatWeightedPressurePlateBlock>
            COPYCAT_HEAVY_WEIGHTED_PRESSURE_PLATE =
                    REGISTRATE
                            .block(
                                    "copycat_heavy_weighted_pressure_plate",
                                    p ->
                                            new CopycatWeightedPressurePlateBlock(
                                                    150, BlockSetType.IRON, p))
                            .transform(BuilderTransformers.copycatShape())
                            .properties(p -> p.noCollission())
                            .tag(BlockTags.PRESSURE_PLATES)
                            .onRegister(
                                    CreateRegistrate.blockModel(
                                            () -> CopycatClientModels.weightedPressurePlate()))
                            .item()
                            .recipe(zincStonecutting(4))
                            .transform(customItemModel("copycat_base", "pressure_plate"))
                            .register();

    public static final BlockEntry<CopycatLadderBlock> COPYCAT_LADDER =
            REGISTRATE
                    .block("copycat_ladder", CopycatLadderBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .tag(BlockTags.CLIMBABLE)
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.ladder()))
                    .item()
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "ladder"))
                    .register();

    // Group 4: Create-integrated doors, fluid pipe & kinetics (6)

    public static final BlockEntry<CopycatSlidingDoorBlock> COPYCAT_SLIDING_DOOR =
            REGISTRATE
                    .block("copycat_sliding_door", CopycatSlidingDoorBlock::sliding)
                    .transform(BuilderTransformers.copycatShape())
                    .onRegister(interactionBehaviour(new DoorMovingInteraction()))
                    .onRegister(movementBehaviour(new SlidingDoorMovementBehaviour()))
                    .tag(BlockTags.DOORS, BlockTags.WOODEN_DOORS, AllBlockTags.NON_DOUBLE_DOOR.tag)
                    .onRegister(
                            CreateRegistrate.blockModel(() -> CopycatClientModels.slidingDoor()))
                    .item()
                    .tag(ItemTags.DOORS, AllItemTags.CONTRAPTION_CONTROLLED.tag)
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "door"))
                    .register();

    public static final BlockEntry<CopycatSlidingDoorBlock> COPYCAT_FOLDING_DOOR =
            REGISTRATE
                    .block("copycat_folding_door", CopycatSlidingDoorBlock::folding)
                    .transform(BuilderTransformers.copycatShape())
                    .onRegister(interactionBehaviour(new DoorMovingInteraction()))
                    .onRegister(movementBehaviour(new SlidingDoorMovementBehaviour()))
                    .tag(BlockTags.DOORS, BlockTags.WOODEN_DOORS, AllBlockTags.NON_DOUBLE_DOOR.tag)
                    .onRegister(
                            CreateRegistrate.blockModel(() -> CopycatClientModels.slidingDoor()))
                    .item()
                    .tag(ItemTags.DOORS, AllItemTags.CONTRAPTION_CONTROLLED.tag)
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "door"))
                    .register();

    public static final BlockEntry<CopycatFluidPipeBlock> COPYCAT_FLUID_PIPE =
            REGISTRATE
                    .block("copycat_fluid_pipe", CopycatFluidPipeBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .properties(p -> p.forceSolidOff())
                    .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.fluidPipe()))
                    .item()
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "fluid_pipe"))
                    .register();

    public static final BlockEntry<CopycatShaftBlock> COPYCAT_SHAFT =
            REGISTRATE
                    .block("copycat_shaft", CopycatShaftBlock::new)
                    .transform(BuilderTransformers.copycatShape())
                    .properties(p -> p.forceSolidOff())
                    .transform(CStress.setNoImpact())
                    .onRegister(CreateRegistrate.blockModel(() -> BracketedKineticBlockModel::new))
                    .item()
                    .recipe(zincStonecutting(4))
                    .transform(customItemModel("copycat_base", "shaft"))
                    .register();

    public static final BlockEntry<CopycatCogwheelBlock> COPYCAT_COGWHEEL =
            REGISTRATE
                    .block("copycat_cogwheel", CopycatCogwheelBlock::small)
                    .transform(BuilderTransformers.copycatShape())
                    .transform(CStress.setNoImpact())
                    .onRegister(CreateRegistrate.blockModel(() -> BracketedKineticBlockModel::new))
                    .item(CogwheelBlockItem::new)
                    .recipe(zincStonecutting(2))
                    .transform(customItemModel("copycat_base", "cogwheel"))
                    .register();

    public static final BlockEntry<CopycatCogwheelBlock> COPYCAT_LARGE_COGWHEEL =
            REGISTRATE
                    .block("copycat_large_cogwheel", CopycatCogwheelBlock::large)
                    .transform(BuilderTransformers.copycatShape())
                    .transform(CStress.setNoImpact())
                    .onRegister(CreateRegistrate.blockModel(() -> BracketedKineticBlockModel::new))
                    .item(CogwheelBlockItem::new)
                    .recipe(zincStonecutting(1))
                    .transform(customItemModel("copycat_base", "large_cogwheel"))
                    .register();

    public static final List<BlockEntry<? extends Block>> ALL =
            List.of(
                    COPYCAT_BLOCK,
                    COPYCAT_GHOST_BLOCK,
                    COPYCAT_SLAB,
                    COPYCAT_STAIRS,
                    COPYCAT_VERTICAL_STAIRS,
                    COPYCAT_VERTICAL_STEP,
                    COPYCAT_BEAM,
                    COPYCAT_LAYER,
                    COPYCAT_SLICE,
                    COPYCAT_VERTICAL_SLICE,
                    COPYCAT_CORNER_SLICE,
                    COPYCAT_HALF_PANEL,
                    COPYCAT_SLOPE,
                    COPYCAT_VERTICAL_SLOPE,
                    COPYCAT_SLOPE_LAYER,
                    COPYCAT_BYTE,
                    COPYCAT_BYTE_PANEL,
                    COPYCAT_BOARD,
                    COPYCAT_BOX,
                    COPYCAT_CATWALK,
                    COPYCAT_HALF_LAYER,
                    COPYCAT_VERTICAL_HALF_LAYER,
                    COPYCAT_STACKED_HALF_LAYER,
                    COPYCAT_FLAT_PANE,
                    COPYCAT_FENCE,
                    COPYCAT_FENCE_GATE,
                    COPYCAT_WALL,
                    COPYCAT_PANE,
                    COPYCAT_DOOR,
                    COPYCAT_IRON_DOOR,
                    COPYCAT_TRAPDOOR,
                    COPYCAT_IRON_TRAPDOOR,
                    COPYCAT_WOODEN_BUTTON,
                    COPYCAT_STONE_BUTTON,
                    COPYCAT_WOODEN_PRESSURE_PLATE,
                    COPYCAT_STONE_PRESSURE_PLATE,
                    COPYCAT_LIGHT_WEIGHTED_PRESSURE_PLATE,
                    COPYCAT_HEAVY_WEIGHTED_PRESSURE_PLATE,
                    COPYCAT_LADDER,
                    COPYCAT_SLIDING_DOOR,
                    COPYCAT_FOLDING_DOOR,
                    COPYCAT_FLUID_PIPE,
                    COPYCAT_SHAFT,
                    COPYCAT_COGWHEEL,
                    COPYCAT_LARGE_COGWHEEL);

    private static <T extends CopycatShapeBlock> BlockEntry<T> simpleShape(
            String name, NonNullFunction<Properties, T> factory, String modelName, int count) {
        return REGISTRATE
                .block(name, factory)
                .transform(BuilderTransformers.copycat())
                .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.shape()))
                .item()
                .recipe(zincStonecutting(count))
                .transform(customItemModel("copycat_base", modelName))
                .register();
    }

    private static <T extends MultiStateCopycatBlock> BlockBuilder<T, CreateRegistrate> multiState(
            String name, NonNullFunction<Properties, T> factory) {
        return REGISTRATE
                .block(name, factory)
                .transform(BuilderTransformers.copycat())
                .onRegister(CreateRegistrate.blockModel(() -> CopycatClientModels.multiState()));
    }

    private static <I extends net.minecraft.world.item.Item>
            com.tterrag.registrate.util.nullness.NonNullBiConsumer<
                            com.tterrag.registrate.providers.DataGenContext<
                                    net.minecraft.world.item.Item, I>,
                            com.tterrag.registrate.providers.RegistrateRecipeProvider>
                    zincStonecutting(int count) {
        return (c, p) ->
                p.stonecutting(
                        DataIngredient.tag(AllTags.commonItemTag("ingots/zinc")),
                        RecipeCategory.BUILDING_BLOCKS,
                        c::get,
                        count);
    }

    private AllCopycatBlocks() {}

    public static void register() {}
}
