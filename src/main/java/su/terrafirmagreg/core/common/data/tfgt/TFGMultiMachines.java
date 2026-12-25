package su.terrafirmagreg.core.common.data.tfgt;

import static com.gregtechceu.gtceu.api.GTValues.*;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;
import static com.gregtechceu.gtceu.common.data.GCYMBlocks.MOLYBDENUM_DISILICIDE_COIL_BLOCK;
import static com.gregtechceu.gtceu.common.data.GTBlocks.ALL_FIREBOXES;
import static fi.dea.mc.deafission.common.data.FissionMachines.HeatPortEv;
import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import java.util.*;
import java.util.function.Supplier;

import org.joml.Vector3f;

import com.eerussianguy.firmalife.common.FLTags;
import com.eerussianguy.firmalife.common.blocks.FLBlocks;
import com.eerussianguy.firmalife.common.blocks.greenhouse.Greenhouse;
import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.MetaMachineBlock;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.OverclockingLogic;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderHelper;
import com.gregtechceu.gtceu.client.util.TooltipHelper;
import com.gregtechceu.gtceu.common.block.BoilerFireboxType;
import com.gregtechceu.gtceu.common.data.*;
import com.gregtechceu.gtceu.common.data.machines.GTAEMachines;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.ActiveTransformerMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.DistillationTowerMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.simibubi.create.AllBlocks;

import net.dries007.tfc.common.TFCTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.registries.ForgeRegistries;

import appeng.core.definitions.AEBlocks;
import brachy.modularui.api.drawable.Text;
import brachy.modularui.value.sync.BooleanSyncValue;
import brachy.modularui.value.sync.IntSyncValue;
import earth.terrarium.adastra.common.registry.ModBlocks;
import fi.dea.mc.deafission.common.data.FissionGtRecipeTypes;
import fi.dea.mc.deafission.common.data.FissionTags;
import fi.dea.mc.deafission.common.data.FisssionGtPartAbilities;
import fi.dea.mc.deafission.common.data.machine.hb.HbMachine;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.api.pattern.TFGPredicates;
import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Asphalt;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Casings;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Girders;
import su.terrafirmagreg.core.common.data.tfgt.multiblock.DynamicTank;
import su.terrafirmagreg.core.common.tfgt.interdim_logistics.machine.InterplanetaryItemLauncherMachine;
import su.terrafirmagreg.core.common.tfgt.interdim_logistics.machine.InterplanetaryItemReceiverMachine;
import su.terrafirmagreg.core.common.tfgt.machine.TFGMachineInstanceFactories;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.*;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.steam.GasWellMachine;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.steam.TFGLargeBoilerMachine;
import su.terrafirmagreg.core.common.tfgt.machine.render.BouleRender;
import su.terrafirmagreg.core.common.tfgt.machine.trait.ContinuousOperationTrait;
import su.terrafirmagreg.core.common.tfgt.machine.trait.GasWellTrait;
import su.terrafirmagreg.core.common.tfgt.machine.trait.ISPOutputRecipeLogic;
import su.terrafirmagreg.core.common.tfgt.recipe.modifier.AnimalProductModifier;
import su.terrafirmagreg.core.common.tfgt.recipe.modifier.DiversityModifier;
import su.terrafirmagreg.core.common.tfgt.recipe.modifier.MicrobialCultivatorModifier;
import su.terrafirmagreg.core.utils.TFGHelpers;

@SuppressWarnings({ "unused", "SpellCheckingInspection" })
public class TFGMultiMachines {

    public static void init() {
        DynamicTank.init();
    }

    private static BlockState orientedBlockState(String namespace, String path, Direction dir) {
        Block block = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(namespace, path));
        if (block == null)
            return Blocks.AIR.defaultBlockState();
        BlockState state = block.defaultBlockState();
        if (dir.getAxis().isHorizontal() && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, dir);
        }
        return state;
    }

    // spotless:off
    public static final MultiblockMachineDefinition INTERPLANETARY_ITEM_LAUNCHER = REGISTRATE
            .multiblock("interplanetary_item_launcher", InterplanetaryItemLauncherMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
            .recipeType(GTRecipeTypes.DUMMY_RECIPES)
            .noRecipeModifier()
            .appearanceBlock(GTBlocks.CASING_STAINLESS_CLEAN)
            .workableCasingModel(GTCEu.id("block/casings/solid/machine_casing_clean_stainless_steel"),
                    TFGCore.id("block/machines/interplanetary_item_launcher"))
            .pattern(definition -> {
                MetaMachineBlock[] inputBuses = Arrays.stream(TFGMachines.RAILGUN_ITEM_LOADER_IN)
                        .map(MachineDefinition::get).toArray(MetaMachineBlock[]::new);
                return MultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.FRONT, RelativeDirection.RIGHT)
                        .slice("F###F", "#SSS#", "#SSS#", "#ESE#", "F###F")
                        .slice("FsssF", "sSCSs", "sCCCs", "sSCSs", "FsysF")
                        .slice("F###F", "#LCL#", "#R R#", "#LCL#", "F###F")
                        .slice("FFFFF", "FLCLF", "FR RF", "FLCLF", "FFFFF")
                        .sliceRepeatable(1, 3,"#####", "#L#L#", "#R R#", "#L#L#", "#####")
                        .slice("#####", "#CHC#", "#R R#", "#CHC#", "#####")
                        .sliceRepeatable(1, 3, "#####", "#M#M#", "#R R#", "#M#M#", "#####")
                        .slice("#####", "#CHC#", "#R R#", "#CHC#", "#####")
                        .sliceRepeatable(1, 3, "#####", "#C#C#", "#R R#", "#C#C#", "#####")
                        .where('y', controller(definition))
                        .where(' ', air())
                        .where('#', any())
                        .where('F', frames(GTMaterials.Aluminium))
                        .where('H', frames(GTMaterials.HSLASteel))
                        .where('S', blocks(GTBlocks.CASING_STAINLESS_CLEAN.get()))
                        .where('C', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()))
                        .where('E', abilities(PartAbility.INPUT_ENERGY).setExactLimit(2))
                        .where('s', blocks(GTBlocks.CASING_STAINLESS_CLEAN.get())
                                .and(blocks(inputBuses).setMinGlobalLimited(1))
                                .and(blocks(TFGMachines.RAILGUN_AMMO_LOADER.get()).setExactLimit(1)))
                        .where('L', blocks(TFGBlocks_Casings.SUPERCONDUCTOR_COIL_LARGE_BLOCK.get()))
                        .where('M', blocks(TFGBlocks_Casings.SUPERCONDUCTOR_COIL_SMALL_BLOCK.get()))
                        .where('R', blocks(TFGBlocks_Casings.ELECTROMAGNETIC_ACCELERATOR_BLOCK.get()))
                        .build();
            }).register();

    public static final MultiblockMachineDefinition INTERPLANETARY_ITEM_RECEIVER = REGISTRATE
            .multiblock("interplanetary_item_receiver", InterplanetaryItemReceiverMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowExtendedFacing(false)
            .recipeType(GTRecipeTypes.DUMMY_RECIPES)
            .noRecipeModifier()
            .appearanceBlock(TFGBlocks_Casings.MACHINE_CASING_ALUMINIUM_PLATED_STEEL)
            .workableCasingModel(
                    TFGCore.id( "block/casings/machine_casing_aluminium_plated_steel"),
                    TFGCore.id("block/machines/interplanetary_item_receiver"))
            .pattern(def -> {
                MetaMachineBlock[] inputBuses = Arrays.stream(TFGMachines.RAILGUN_ITEM_LOADER_OUT)
                        .map(MachineDefinition::get).toArray(MetaMachineBlock[]::new);
                return MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                        .slice("B     B", "BB   BB", " B   B ", "  CCC  ", "       ")
                        .slice("       ", "B     B", "BBbbbBB", " CEFEC ", "  GGG  ")
                        .slice("       ", "       ", " b   b ", "CF   FC", " G   G ")
                        .slice("       ", "       ", " b   b ", "CE   EC", " G   G ")
                        .slice("       ", "       ", " b   b ", "CF   FC", " G   G ")
                        .slice("       ", "B     B", "BBbDbBB", " CEFEC ", "  GGG  ")
                        .slice("B     B", "BB   BB", " B   B ", "  CCC  ", "       ")
                        .where('B', blocks(TFGBlocks_Casings.MACHINE_CASING_ALUMINIUM_PLATED_STEEL.get()))
                        .where('b', blocks(TFGBlocks_Casings.MACHINE_CASING_ALUMINIUM_PLATED_STEEL.get())
                                .and(abilities(PartAbility.INPUT_ENERGY)
                                        .and(blocks(inputBuses))))
                        .where('C', frames(GTMaterials.Aluminium))
                        .where('D', controller(def))
                        .where('E', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                        .where('F', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()))
                        .where('G', blocks(GTBlocks.YELLOW_STRIPES_BLOCK_A.get())
                                .and(blocks(GTBlocks.YELLOW_STRIPES_BLOCK_B.get())))
                        .where(' ', any())
                        .build();
            })
            .register();

    public static final MultiblockMachineDefinition ELECTRIC_GREENHOUSE = REGISTRATE
            .multiblock("electric_greenhouse", GreenhouseMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
            .recipeType(TFGTRecipeTypes.GREENHOUSE_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(GTBlocks.STEEL_HULL)
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.electric_greenhouse_1"),
					Component.translatable("tfg.tooltip.machine.electric_greenhouse_2"),
					Component.translatable("tfg.tooltip.machine.customize_greenhouse"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .model(GTMachineModels.createWorkableCasingMachineModel(
                            GTCEu.id("block/casings/steam/steel/side"),
                            TFGCore.id("block/machines/electric_greenhouse"))
                    .andThen(b -> b.addDynamicRenderer(() -> DynamicRenderHelper.makeGrowingPlantRender(List.of(
                            new Vector3f(-1f, 1.4f, -1f), new Vector3f(1f, 1.4f, -1f),
                            new Vector3f(-1f, 1.4f, -2f), new Vector3f(1f, 1.4f, -2f),
                            new Vector3f(-1f, 1.4f, -3f), new Vector3f(1f, 1.4f, -3f),
                            new Vector3f(-1f, 1.4f, -4f), new Vector3f(1f, 1.4f, -4f),
                            new Vector3f(-1f, 1.4f, -5f), new Vector3f(1f, 1.4f, -5f)
                    )))))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AAAAA", "BBBBB", "BBBBB", "BBBBB", "BBBBB")
                    .slice("AFFFA", "BG GB", "B   B", "BH HB", "BBBBB")
                    .slice("AFFFA", "BG GB", "B   B", "BH HB", "BBBBB")
                    .slice("AFFFA", "BG GB", "B   B", "BH HB", "BBBBB")
                    .slice("AFFFA", "BG GB", "B   B", "BH HB", "BBBBB")
                    .slice("AFFFA", "BG GB", "B   B", "BH HB", "BBBBB")
                    .slice("AAIAA", "BBBBB", "BBBBB", "BBBBB", "BBBBB")
                    .where('I', controller(definition))
                    .where(' ', any())
                    .where('A', blocks(GTBlocks.STEEL_HULL.get()).setMinGlobalLimited(10)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where('B', blockTag(FLTags.Blocks.ALL_IRON_GREENHOUSE)
                            .and(blockTag(FLTags.Blocks.STAINLESS_STEEL_GREENHOUSE)))
                    .where('G', blocks(FLBlocks.LARGE_PLANTER.get()))
                    .where('F', blockTag(TFCTags.Blocks.BLOOMERY_INSULATION)
                            .and(blockTag(TagKey.create(Registries.BLOCK, TFGCore.id( "iron_greenhouse_casings"))))
                            .and(blocks(FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.IRON).get(Greenhouse.BlockType.TRAPDOOR).get()))
                            .and(blocks(FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.RUSTED_IRON).get(Greenhouse.BlockType.TRAPDOOR).get()))
                            .and(blocks(FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.STAINLESS_STEEL).get(Greenhouse.BlockType.TRAPDOOR).get())))
                    .where('H', blocks(TFGBlocks_Casings.GROW_LIGHT.get()))
                    .build())
            .register();

    public static final MultiblockMachineDefinition BIOREACTOR = REGISTRATE
            .multiblock("bioreactor", (info) -> new WorkableElectricMultiblockMachine(info, new ISPOutputRecipeLogic()))
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .recipeType(TFGTRecipeTypes.BIOREACTOR_RECIPES)
            .appearanceBlock(TFGBlocks_Casings.BIOCULTURE_CASING)
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_bioculture"),
                    TFGCore.id("block/machines/bioreactor"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("#A#A#BCB#", "#BBB#DDD#", "#EEE#DDD#", "#EEE#FFF#", "#EEE#EEE#", "#EEE#EEE#", "#EEE#BCB#", "#BBB#####")
                    .slice("AGGGABBBB", "BBBBDHHHD", "E   DHHHD", "E   BBBBF", "E   EI IE", "E   EI IE", "E   BBBBB", "BBBBB####")
                    .slice("#GGGABBBC", "BBBBDHHHD", "E J DHHHD", "E J BBBBF", "E J E K E", "E   E   E", "E   BBBBC", "BBBBB####")
                    .slice("AGGGABBBB", "BBBBDHHHD", "E   DHHHD", "E   BBBBF", "E   EI IE", "E   EI IE", "E   BBBBB", "BBBBB####")
                    .slice("#A#A#BCB#", "#BBB#DDD#", "#EEE#DDD#", "#EEE#FLF#", "#EEE#EEE#", "#EEE#EEE#", "#EEE#BCB#", "#BBB#####")
                    .where(' ', air())
                    .where('#', any())
                    .where('A', blocks(GTBlocks.CASING_PTFE_INERT.get()))
                    .where('B', blocks(TFGBlocks_Casings.BIOCULTURE_CASING.get()))
                    .where('C', blocks(GTBlocks.CASING_EXTREME_ENGINE_INTAKE.get()))
                    .where('D', blocks(TFGBlocks_Casings.ULTRAVIOLET_CASING.get()))
                    .where('E', blocks(TFGBlocks_Casings.BIOCULTURE_GLASS_CASING.get()))
                    .where('F', blocks(TFGBlocks_Casings.BIOCULTURE_CASING.get())
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where('G', blocks(GTBlocks.CASING_POLYTETRAFLUOROETHYLENE_PIPE.get()))
                    .where('H', blocks(GTBlocks.FILTER_CASING.get()))
                    .where('I', blocks(GTBlocks.LAMPS.get(DyeColor.PURPLE).get()))
                    .where('J', blocks(TFGBlocks_Casings.BIOCULTURE_ROTOR_PRIMARY.get()))
                    .where('K', blocks(TFGBlocks_Casings.BIOCULTURE_ROTOR_SECONDARY.get()))
                    .where('L', controller(definition))
                    .build())
            .register();

    public static final MultiblockMachineDefinition MICROBIAL_CULTIVATOR = REGISTRATE
            .multiblock("microbial_cultivator", MicrobialCultivatorMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .recipeType(TFGTRecipeTypes.MICROBIAL_CULTIVATION_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT, MicrobialCultivatorModifier.INSTANCE,
                    DiversityModifier.of(x -> (float) (0.1 * Math.pow(x, 2))))
            .appearanceBlock(TFGBlocks_Casings.BIOCULTURE_CASING)
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_bioculture"),
                    TFGCore.id("block/machines/bioreactor"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AXA", "AGA", "AGA", "AAA")
                    .slice("AAA", "G G", "G G", "AAA")
                    .slice("AAA", "AGA", "AGA", "AAA")
                    .where('X', controller(definition))
                    .where('G', blocks(TFGBlocks_Casings.BIOCULTURE_GLASS_CASING.get()))
                    .where('A', blocks(TFGBlocks_Casings.BIOCULTURE_CASING.get())
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where(' ', air())
                    .build())
            .register();

    public static final MultiblockMachineDefinition NUCLEAR_TURBINE = REGISTRATE
            .multiblock("nuclear_turbine", (holder) -> new NuclearLargeTurbineMachine(holder, GTValues.EV))
            .rotationState(RotationState.NON_Y_AXIS)
            .allowExtendedFacing(false)
			.tooltips(
					Component.translatable("tfg.tooltip.component.nuclear_turbine_1"),
					Component.translatable("tfg.tooltip.component.nuclear_turbine_2"))
            .recipeType(TFGTRecipeTypes.NUCLEAR_TURBINE)
            .recipeModifier(NuclearLargeTurbineMachine::recipeModifier, true)
            .generator(true)
            .appearanceBlock(GTBlocks.CASING_STEEL_TURBINE)
            .workableCasingModel(
                    GTCEu.id("block/casings/mechanic/machine_casing_turbine_steel"),
                    GTCEu.id("block/multiblock/generator/large_steam_turbine"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("A   A", "A   A", "CCCCC", "CDCDC", "CDCDC", "CCCCC", "BBBBB", "     ", "     ", "     ", "     ")
                    .slice("     ", "     ", "CCCCC", "DEFED", "DEFED", "CAAAC", "BAAAB", " AAA ", "  A  ", "  A  ", "  A  ")
                    .slice("     ", "     ", "CCGCC", "CFHFC", "CFHFC", "CAFAC", "BAFAB", " A A ", " A A ", " A A ", " A A ")
                    .slice("     ", "     ", "CCCCC", "DEFED", "DEFED", "CAAAC", "BAAAB", " AAA ", "  A  ", "  A  ", "  A  ")
                    .slice("A   A", "A   A", "CCCCC", "CDYDC", "CDCDC", "CCCCC", "BBBBB", "     ", "     ", "     ", "     ")
                    .where('*', air())
                    .where(' ', any())
                    .where('Y', controller(definition))
                    .where('A', blocks(TFGBlocks_Casings.MACHINE_CASING_ALUMINIUM_PLATED_STEEL.get()))
                    .where('B', frames(GTMaterials.StainlessSteel))
                    .where('C', blocks(GTBlocks.CASING_STEEL_TURBINE.get()).setMinGlobalLimited(50)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false))
                            .and(abilities(PartAbility.OUTPUT_ENERGY).setExactLimit(1).setPreviewCount(1)))
                    .where('D', blocks(ModBlocks.VENT.get()))
                    .where('E', blocks(GTBlocks.COIL_CUPRONICKEL.get()))
                    .where('F', blocks(GTBlocks.CASING_TITANIUM_PIPE.get()))
                    .where('G', blocks(PartAbility.ROTOR_HOLDER.getBlockRange(GTValues.EV, GTValues.UHV).toArray(Block[]::new)))
                    .where('H', blocks(GTBlocks.CASING_TITANIUM_GEARBOX.get()))
                    .build())
            .register();

    public static final MultiblockMachineDefinition EVAPORATION_TOWER = REGISTRATE
            .multiblock("evaporation_tower", DistillationTowerMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowExtendedFacing(false)
            .recipeType(TFGTRecipeTypes.EVAPORATION_TOWER)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT_SUBTICK, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(TFGBlocks_Casings.STAINLESS_EVAPORATION_CASING)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.evaporation_tower_1"),
					Component.translatable("tfg.tooltip.machine.evaporation_tower_2"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_stainless_evaporation"),
                    GTCEu.id("block/multiblock/implosion_compressor"))
            .pattern(definition -> {
                MultiPredicate exportPredicate = abilities(PartAbility.EXPORT_FLUIDS_1X)
                        .xor(blocks(GTAEMachines.FLUID_EXPORT_HATCH_ME.get()))
                        .setMaxLayerLimited(1);
                MultiPredicate maint = autoAbilities(true, false, false).setMaxGlobalLimited(1);
                return MultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.BACK, RelativeDirection.RIGHT)
                        .slice("YSY", "YYY", "YYY")
                        .slice("ZZZ", "Z#Z", "ZZZ")
                        .sliceRepeatable(0, 10, "XXX", "X#X", "XXX")
                        .slice("XXX", "XXX", "XXX")
                        .where('S', controller(definition))
                        .where('Y', blocks(TFGBlocks_Casings.STAINLESS_EVAPORATION_CASING.get())
                                .and(abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(1))
                                .and(abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(1))
                                .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                                .and(abilities(PartAbility.IMPORT_FLUIDS).setExactLimit(1))
                                .and(maint))
                        .where('Z', blocks(TFGBlocks_Casings.STAINLESS_EVAPORATION_CASING.get())
                                .and(exportPredicate)
                                .and(maint))
                        .where('X', blocks(TFGBlocks_Casings.STAINLESS_EVAPORATION_CASING.get())
                                .and(exportPredicate))
                        .where('#', air())
                        .build();
            })
            .allowExtendedFacing(false)
            .partSorter(Comparator.comparingInt(p -> p.getBlockPos().getY()))
            .register();

    private static final Supplier<Block> titanium_concrete = () -> ForgeRegistries.BLOCKS
            .getValue(TFGCore.id( "polished_titanium_concrete"));
    private static final Supplier<Block> steel_catwalk = () -> ForgeRegistries.BLOCKS
            .getValue(ResourceLocation.fromNamespaceAndPath("createdeco", "industrial_iron_catwalk"));
    private static final Supplier<Block> titanium_exhaust = () -> ForgeRegistries.BLOCKS
            .getValue(TFGCore.id( "titanium_exhaust_vent"));


    public static final MultiblockMachineDefinition COOLING_TOWER = REGISTRATE
            .multiblock("cooling_tower", TFGMachineInstanceFactories.COOLING_TOWER)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowExtendedFacing(false)
            .recipeType(TFGTRecipeTypes.COOLING_TOWER)
            .recipeModifier(GTRecipeModifiers.OC_PERFECT_SUBTICK)
            .appearanceBlock(TFGBlocks_Casings.OSTRUM_CARBON_CASING)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.cooling_tower_1"),
					Component.translatable("tfg.tooltip.machine.cooling_tower_2"),
					Component.translatable("tfg.tooltip.machine.perfect_overclock"),
					Component.translatable("tfg.tooltip.machine.subtick"),
					Component.translatable("tfg.tooltip.machine.one_energy_hatch"))
            .workableCasingModel(TFGCore.id("block/casings/machine_casing_ostrum_carbon"), GTCEu.id("block/multiblock/gcym/large_mixer"))
            .additionalDisplay((controller, syncManager) -> controller.getTraitOrThrow(ContinuousOperationTrait.class)
                    .createDisplayWidgets(syncManager))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("********A  A  A********", "********A  A  A********", "********BBBBBBB********", "*********DDDDD*********", "***********D***********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************")
                    .slice("******A         A******", "******A         A******", "******BBEEEEEEEBB******", "******DDD     DDD******", "*******DDDD DDDD*******", "********DDDDDDD********", "**********DDD**********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************")
                    .slice("****A             A****", "****A             A****", "****BBEEEEEEEEEEEBB****", "*****D           D*****", "*****DD         DD*****", "******DD       DD******", "*******DDD   DDD*******", "********DDDDDDD********", "*********DDDDD*********", "***********D***********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************")
                    .slice("***                 ***", "***                 ***", "***BEEEEE     EEEEEB***", "***DD    EEEEE    DD***", "****D     F F     D****", "*****D    G G    D*****", "*****DD         DD*****", "******DD       DD******", "*******DD     DD*******", "********DDD DDD********", "********DDDDDDD********", "*********DDDDD*********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "**********EEE**********")
                    .slice("**A                 A**", "**A                 A**", "**BEEEE         EEEEB**", "***D   EEEEEEEEE   D***", "***D    F     F    D***", "****D   G G G G   D****", "****D             D****", "*****D           D*****", "*****DD         DD*****", "******DD       DD******", "******DD       DD******", "*******DD     DD*******", "********DDDDDDD********", "********DDDDDDD********", "*********DDDDD*********", "**********DDD**********", "***********D***********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********D***********", "**********DDD**********", "*********DDDDD*********", "********EEEEEEE********")
                    .slice("**                   **", "**                   **", "**BEEE           EEEB**", "**D   EEEEEEEEEEE   D**", "**D   F    F        D**", "***D  G G GFG G G  D***", "***D       F       D***", "****D      F      D****", "****D      G      D****", "*****D           D*****", "*****D           D*****", "******D    H    D******", "******DD       DD******", "*******D       D*******", "*******DD     DD*******", "********DD   DD********", "********DDD DDD********", "********DDDDDDD********", "*********DDDDD*********", "*********DDDDD*********", "*********EEEEE*********", "*********DDDDD*********", "*********DDDDD*********", "********DDDDDDD********", "********DDD DDD********", "********DD   DD********", "*******DDD   DDD*******", "******EEEEMMMEEEE******")
                    .slice("*A                   A*", "*A                   A*", "*BEEE             EEEB*", "*D  FEEEEEEEEEEEEE   D*", "**D F  F       F    D**", "**D G GFG G G GFG G D**", "***D   F       F   D***", "***D   F       F   D***", "****D  GGGGGGGGG  D****", "****D             D****", "****D             D****", "*****D   H H H   D*****", "*****D     I     D*****", "******D    I    D******", "******D    I    D******", "*******DJJJIJJJD*******", "*******D   I   D*******", "*******D   I   D*******", "*******DD  I  DD*******", "********DD I DD********", "********EEEEEEE********", "********DD   DD********", "*******DD     DD*******", "*******D       D*******", "*******D       D*******", "*******D       D*******", "******DD       DD******", "*****EEEMMMMMMMEEE*****")
                    .slice("*         DDD         *", "*         DDD         *", "*BEE      DDD      EEB*", "*D  EEEEEEDDDEEEEEE  D*", "*D        KKK        D*", "**D G G G G G G G G D**", "**D                 D**", "***D               D***", "***D       G       D***", "****D             D****", "****D             D****", "****D    H H H    D****", "*****D   I   I   D*****", "*****D   I   I   D*****", "*****D   I   I   D*****", "******DJJIJJJIJJD******", "******D  I   I  D******", "******DD I   I DD******", "******DD I   I DD******", "*******DDI   IDD*******", "*******EEE   EEE*******", "*******DD     DD*******", "******DD       DD******", "******DD       DD******", "******D         D******", "******D         D******", "*****DD         DD*****", "*****EEMMMMMMMMMEE*****")
                    .slice("A       DDBBBDD       A", "A       DDKKKDD       A", "BEEE    DDKKKDD    EEEB", "*D  EEEEDDKKKDDEEEE  D*", "*D   F  KKKKKKK  F   D*", "*D  GFG G G G G GFG  D*", "**D  F           F  D**", "**D  F           F  D**", "***D GGGGGGGGGGGGG D***", "***D               D***", "***D               D***", "****D  H H H H H  D****", "****D             D****", "****D             D****", "*****D           D*****", "*****DJJJJJJJJJJJD*****", "*****D           D*****", "*****D           D*****", "******D         D******", "******DD       DD******", "******EEE     EEE******", "******DD       DD******", "******D         D******", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "****EEMMMMMMMMMMMEE****")
                    .slice("        DBBBBBD        ", "        DKKKKKD        ", "BEE     DK   KD     EEB", "D  EEEEEDK   KDEEEEE  D", "*D      KKKKKKK      D*", "*D  G G G GFG G G G  D*", "**D        F        D**", "**D        F        D**", "**D        G        D**", "***D               D***", "***D               D***", "***D   H H H H H   D***", "****D  I       I  D****", "****D  I       I  D****", "****D  I       I  D****", "*****DJIJJJJJJJIJD*****", "*****D I       I D*****", "*****D I       I D*****", "*****D I       I D*****", "*****DDI       IDD*****", "*****EEE       EEE*****", "*****DD         DD*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "****DD           DD****", "****EEMMMMMMMMMMMEE****")
                    .slice("       DBBBBBBBD       ", "       DKKKKKKKD       ", "BEE    DK     KD    EEB", "D  EEEEDK     KDEEEE  D", "*D   F KKKKKKKKK F   D*", "*D  GFG G G G G GFG  D*", "*D   F           F   D*", "**D  F           F  D**", "**D  GGGGGGGGGGGGG  D**", "***D               D***", "***D               D***", "***D   H H H H H   D***", "****D             D****", "****D             D****", "****D             D****", "****D JJJJJJJJJJJ D****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****EE         EE*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "****D             D****", "****D             D****", "***EEMMMMMMMMMMMMMEE***")
                    .slice("A      DBBBBBBBD      A", "A      DKKKKKKKD      A", "BEE    DK  H  KD    EEB", "D  EEEEDK  H  KDEEEE  D", "D  F   KKKKHKKKK   F  D", "*D GGGGGGGGGGGGGGGGG D*", "*D         G         D*", "**D        G        D**", "**D        G        D**", "**D                 D**", "***D               D***", "***D   H H L H H   D***", "***D              D****", "****D             D****", "****D             D****", "****DJJJJJJJJJJJJJD****", "****D             D****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****EE         EE*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "****D             D****", "****D             D****", "****D             D****", "***EEMMMMMMMMMMMMMEE***")
                    .slice("       DBBBBBBBD       ", "       DKKKKKKKD       ", "BEE    DK     KD    EEB", "D  EEEEDK     KDEEEE  D", "*D   F KKKKKKKKK F   D*", "*D  GFG G G G G GFG  D*", "*D   F           F   D*", "**D  F           F  D**", "**D  GGGGGGGGGGGGG  D**", "***D               D***", "***D               D***", "***D   H H H H H   D***", "****D             D****", "****D             D****", "****D             D****", "****D JJJJJJJJJJJ D****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****EE         EE*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "****D             D****", "****D             D****", "***EEMMMMMMMMMMMMMEE***")
                    .slice("        DBBBBBD        ", "        DKKKKKD        ", "BEE     DK   KD     EEB", "D  EEEEEDK   KDEEEEE  D", "*D      KKKKKKK      D*", "*D  G G G GFG G G G  D*", "**D        F        D**", "**D        F        D**", "**D        G        D**", "***D               D***", "***D               D***", "***D   H H H H H   D***", "****D  I       I  D****", "****D  I       I  D****", "****D  I       I  D****", "*****DJIJJJJJJJIJD*****", "*****D I       I D*****", "*****D I       I D*****", "*****D I       I D*****", "*****DDI       IDD*****", "*****EEE       EEE*****", "*****DD         DD*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "****DD           DD****", "****EEMMMMMMMMMMMEE****")
                    .slice("A       DDBBBDD       A", "A       DDKKKDD       A", "BEEE    DDKKKDD    EEEB", "*D  EEEEDDKKKDDEEEE  D*", "*D   F  KKKKKKK  F   D*", "*D  GFG G G G G GFG  D*", "**D  F           F  D**", "**D  F           F  D**", "***D GGGGGGGGGGGGG D***", "***D               D***", "***D               D***", "****D  H H H H H  D****", "****D             D****", "****D             D****", "*****D           D*****", "*****DJJJJJJJJJJJD*****", "*****D           D*****", "*****D           D*****", "******D         D******", "******DD       DD******", "******EEE     EEE******", "******DD       DD******", "******D         D******", "*****D           D*****", "*****D           D*****", "*****D           D*****", "*****D           D*****", "****EEMMMMMMMMMMMEE****")
                    .slice("*         DDD         *", "*         DDD         *", "*BEE      DDD      EEB*", "*D  EEEEEEDDDEEEEEE  D*", "*D        KKK        D*", "**D G G G G G G G G D**", "**D                 D**", "***D               D***", "***D       G       D***", "****D             D****", "****D             D****", "****D    H H H    D****", "*****D   I   I   D*****", "*****D   I   I   D*****", "*****D   I   I   D*****", "******DJJIJJJIJJD******", "******D  I   I  D******", "******DD I   I DD******", "******DD I   I DD******", "*******DDI   IDD*******", "*******EEE   EEE*******", "*******DD     DD*******", "******DD       DD******", "******DD       DD******", "******D         D******", "******D         D******", "*****DD         DD*****", "*****EEMMMMMMMMMEE*****")
                    .slice("*A                   A*", "*A                   A*", "*BEEE             EEEB*", "*D  FEEEEEEEEEEEEEF  D*", "**D F  F       F  F D**", "**D G GFG G G GFG G D**", "***D   F       F   D***", "***D   F       F   D***", "****D  GGGGGGGGG  D****", "****D             D****", "****D             D****", "*****D   H H H   D*****", "*****D     I     D*****", "******D    I    D******", "******D    I    D******", "*******DJJJIJJJD*******", "*******D   I   D*******", "*******D   I   D*******", "*******DD  I  DD*******", "********DD I DD********", "********EEEEEEE********", "********DD   DD********", "*******DD     DD*******", "*******D       D*******", "*******D       D*******", "*******D       D*******", "******DD       DD******", "*****EEEMMMMMMMEEE*****")
                    .slice("**                   **", "**                   **", "**BEEE           EEEB**", "**D   EEEEEEEEEEE   D**", "**D   F    F    F   D**", "***D  G G GFG G G  D***", "***D       F       D***", "****D      F      D****", "****D      G      D****", "*****D           D*****", "*****D           D*****", "******D    H    D******", "******DD       DD******", "*******D       D*******", "*******DD     DD*******", "********DD   DD********", "********DDD DDD********", "********DDDDDDD********", "*********DDDDD*********", "*********DDDDD*********", "*********EEEEE*********", "*********DDDDD*********", "*********DDDDD*********", "********DDDDDDD********", "********DDD DDD********", "********DD   DD********", "*******DDD   DDD*******", "******EEEEMMMEEEE******")
                    .slice("**A                 A**", "**A                 A**", "**BEEEE         EEEEB**", "***D   EEEEEEEEE   D***", "***D    F     F    D***", "****D   G G G G   D****", "****D             D****", "*****D           D*****", "*****DD         DD*****", "******DD       DD******", "******DD       DD******", "*******DD     DD*******", "********DDD DDD********", "********DDDDDDD********", "*********DDDDD*********", "**********DDD**********", "***********D***********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********D***********", "**********DDD**********", "*********DDDDD*********", "********EEEEEEE********")
                    .slice("***                 ***", "***                 ***", "***BEEEEE     EEEEEB***", "***DD    EEEEE    DD***", "****D     F F     D****", "*****D    G G    D*****", "*****DD         DD*****", "******DD       DD******", "*******DD     DD*******", "********DDD DDD********", "********DDDDDDD********", "*********DDDDD*********", "***********D***********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "**********EEE**********")
                    .slice("****A             A****", "****A             A****", "****BBEEEEEEEEEEEBB****", "*****D           D*****", "*****DD         DD*****", "******DD       DD******", "*******DDD   DDD*******", "********DDDDDDD********", "*********DDDDD*********", "***********D***********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************")
                    .slice("******A         A******", "******A         A******", "******BBEEEEEEEBB******", "******DDD     DDD******", "*******DDDD DDDD*******", "********DDDDDDD********", "**********DDD**********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************")
                    .slice("********A  A  A********", "********A  A  A********", "********BBBCBBB********", "*********DDDDD*********", "***********D***********", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************", "***********************")
                    .where('*', any())
                    .where(' ', air())
                    .where('A', frames(GTMaterials.TungstenSteel))
                    .where('B', blocks(TFGBlocks_Casings.OSTRUM_CARBON_CASING.get())
                            .and(autoAbilities(true, false, false))
                            .and(abilities(PartAbility.IMPORT_FLUIDS_1X, PartAbility.IMPORT_FLUIDS_4X, PartAbility.IMPORT_FLUIDS_9X)
                                    .or(abilities(TFGPartAbility.STEAM_FLUID_INPUT))
                                    .setMaxGlobalLimited(4, 1))
                            .and(abilities(PartAbility.EXPORT_FLUIDS_1X, PartAbility.EXPORT_FLUIDS_4X, PartAbility.EXPORT_FLUIDS_9X)
                                    .or(abilities(TFGPartAbility.STEAM_FLUID_OUTPUT))
                                    .setMaxGlobalLimited(4, 1)))
                    .where('C', controller(definition))
                    .where('D', blocks(titanium_concrete.get())
                            .and(blockTag(TFGTags.Blocks.TitaniumConcrete)))
                    .where('E', blocks(TFGBlocks_Casings.OSTRUM_CARBON_CASING.get()))
                    .where('F', frames(GTMaterials.WatertightSteel))
                    .where('G', blocks(TFGBlocks_Casings.HEAT_PIPE_CASING.get()))
                    .where('H', blocks(GTBlocks.CASING_TITANIUM_PIPE.get()))
                    .where('I', frames(GTMaterials.StainlessSteel))
                    .where('J', blocks(steel_catwalk.get()))
                    .where('K', blocks(GCYMBlocks.CASING_CORROSION_PROOF.get()))
                    .where('L', blocks(titanium_exhaust.get()))
                    .where('M', air()
                            .and(blocks(ModBlocks.VENT.get())))
                    .build())
            .register();

    public static final MultiblockMachineDefinition GROWTH_CHAMBER = REGISTRATE
            .multiblock("growth_chamber", GrowthChamberMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .recipeType(TFGTRecipeTypes.GROWTH_CHAMBER_RECIPES)
            .recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, GTRecipeModifiers.OC_NON_PERFECT_SUBTICK, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(TFGBlocks_Casings.BIOCULTURE_CASING)
            .tooltips(
					Component.translatable("tfg.tooltip.machine.growth_chamber_1"),
					Component.translatable("tfg.tooltip.machine.growth_chamber_2"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"),
					Component.translatable("tfg.tooltip.machine.parallel"),
                    Component.translatable("tfg.tooltip.growth_chamber"))
            .workableCasingModel(TFGCore.id("block/casings/machine_casing_bioculture"),
                    TFGCore.id("block/machines/growth_chamber"))
            .pattern(definition -> MultiblockPatternBuilder
                    .start(RelativeDirection.LEFT, RelativeDirection.FRONT, RelativeDirection.DOWN)
                    .sliceRepeatable(1, 5, "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "             ANA             ", "             NBN             ", "             AAA             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ")
                    .slice("                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "             HLH             ", "             HHH             ", "           HHAAAHH           ", "           LHAAAHL           ", "           HHAAAHH           ", "             HHH             ", "             HLH             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ")
                    .slice("                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "              K              ", "                             ", "             AAA             ", "           K AAA K           ", "             AAA             ", "                             ", "              K              ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ")
                    .slice("                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "              K              ", "                             ", "             MMM             ", "           K MAM K           ", "             MMM             ", "                             ", "              K              ", "                             ", "                             ", "                             ", "                             ", "              O              ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ")
                    .slice("                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ", "              K              ", "                             ", "             AAA             ", "           K AAA K           ", "             AAA             ", "                             ", "              K              ", "                             ", "                             ", "                             ", "                             ", "              A              ", "                             ", "                             ", "                             ", "                             ", "                             ", "                             ")
                    .slice("          AAAAAAAAA          ", "       AAAACCCCCCCAAAA       ", "      AACCCFDFDFDFCCCAA      ", "    AAACDFDFDFDFDFDFDCAAA    ", "   AACCDDFDFDFDFDFDFDDCCAA   ", "   ACCDFDFDCCCCCCCDFDFDCCA   ", "  AAFDCDFCCAAAAAAACCFDCDCAA  ", " AACDFDCCAAAIIJIIAAACCDFDCAA ", " ACDDDFCAAIIIIJIIIIAACFDDDCA ", " ACFFFCAAIIIIIJIIIIIAACFFFCA ", "AACDDDCAIIIIIIJIIIIIIACDDDCAA", "ACFFFCAAIIIIJJKJJIIIIAACFFFCA", "ACDDDCAIIIIJ  A  JIIIIACDDDCA", "ACFFFCAIIIIJ AAA JIIIIACFFFCA", "ACDDDCAJJJJKAAAAAKJJJJACDDDCA", "ACFFFCAIIIIJ AAA JIIIIACFFFCA", "ACDDDCAIIIIJ  A  JIIIIACDDDCA", "ACFFFCAAIIIIJJKJJIIIIAACFFFCA", "AACDDDCAIIIIIIJIIIIIIACDDDCAA", " ACFFFCAAIIIIIJIIIIIAACFFFCA ", " ACDDDFCAAIIIIJIIIIAACFDDDCA ", " AACDFDCCAAAIIJIIAAACCDFDCAA ", "  AACDCDFCCAAAAAAACCFDCDCAA  ", "   ACCDFDFDCCCCCCCDFDFDCCA   ", "   AACCDDFDFDFDFDFDFDDCCAA   ", "    AAACDFDFDFDFDFDFDCAAA    ", "      AACCCFDFDFDFCCCAA      ", "       AAAACCCCCCCAAAA       ", "          AAAAAAAAA          ")
                    .slice("                             ", "           DDDDDDD           ", "        DDD       DDD        ", "       D             D       ", "     DD               DD     ", "    DC     CCCCCCC     CD    ", "    D C  CC       CC  C D    ", "   D   CC           CC   D   ", "  D    C             C    D  ", "  D   C               C   D  ", "  D   C               C   D  ", " D   C        K        C   D ", " D   C                 C   D ", " D   C                 C   D ", " D   C     K     K     C   D ", " D   C                 C   D ", " D   C                 C   D ", " D   C        K        C   D ", "  D   C               C   D  ", "  D   C               C   D  ", "  D    C             C    D  ", "   D   CC           CC   D   ", "    D C  CC       CC  C D    ", "    DC     CCCCCCC     CD    ", "     DD               DD     ", "       D             D       ", "        DDD       DDD        ", "           DDDDDDD           ", "                             ")
                    .slice("                             ", "           DDDDDDD           ", "        DDDE E E EDDD        ", "       D E E E E E E D       ", "     DD  E E E E E E  DD     ", "    DC E E CCCCCCC E E CD    ", "    D C ECC       CCE C D    ", "   D E CC           CC E D   ", "  D   EC             CE   D  ", "  DEEEC               CEEED  ", "  D   C               C   D  ", " DEEEC        K        CEEED ", " D   C                 C   D ", " DEEEC                 CEEED ", " D   C     K     K     C   D ", " DEEEC                 CEEED ", " D   C                 C   D ", " DEEEC        K        CEEED ", "  D   C               C   D  ", "  DEEEC               CEEED  ", "  D   EC             CE   D  ", "   D E CC           CC E D   ", "    D C ECC       CCE C D    ", "    DC E E CCCCCCC E E CD    ", "     DD  E E E E E E  DD     ", "       D E E E E E E D       ", "        DDDE E E EDDD        ", "           DDDDDDD           ", "                             ")
                    .slice("                             ", "           DDDDDDD           ", "        DDDE E E EDDD        ", "       D E E E E E E D       ", "     DD  E E E E E E  DD     ", "    DC E E CGCCCGC E E CD    ", "    D C ECC   H   CCE C D    ", "   D E CC     H     CC E D   ", "  D   EC      H      CE   D  ", "  DEEEC       H       CEEED  ", "  D   C       H       C   D  ", " DEEEC        H        CEEED ", " D   G                 G   D ", " DEEEC                 CEEED ", " D   CHHHHHH     HHHHHHC   D ", " DEEEC                 CEEED ", " D   G                 G   D ", " DEEEC        H        CEEED ", "  D   C       H       C   D  ", "  DEEEC       H       CEEED  ", "  D   EC      H      CE   D  ", "   D E CC     H     CC E D   ", "    D C ECC   H   CCE C D    ", "    DC E E CGCCCGC E E CD    ", "     DD  E E E E E E  DD     ", "       D E E E E E E D       ", "        DDDE E E EDDD        ", "           DDDDDDD           ", "                             ")
                    .slice("                             ", "           DDDDDDD           ", "        DDDE E E EDDD        ", "       D E E E E E E D       ", "     DD  E E E E E E  DD     ", "    DC E E CCCCCCC E E CD    ", "    D C ECC       CCE C D    ", "   D E CC           CC E D   ", "  D   EC             CE   D  ", "  DEEEC               CEEED  ", "  D   C               C   D  ", " DEEEC                 CEEED ", " D   C                 C   D ", " DEEEC                 CEEED ", " D   C                 C   D ", " DEEEC                 CEEED ", " D   C                 C   D ", " DEEEC                 CEEED ", "  D   C               C   D  ", "  DEEEC               CEEED  ", "  D   EC             CE   D  ", "   D E CC           CC E D   ", "    D C ECC       CCE C D    ", "    DC E E CCCCCCC E E CD    ", "     DD  E E E E E E  DD     ", "       D E E E E E E D       ", "        DDDE E E EDDD        ", "           DDDDDDD           ", "                             ")
                    .slice("           AAAAAAA           ", "        AAACCCCCCCAAA        ", "       ACCCAAAAAAACCCA       ", "     AACAAAAAAAAAAAAACAA     ", "    ACCAAAAAAAAAAAAAAACCA    ", "   ACAAAAAACCCCCCCAAAAAACA   ", "   ACAAAACC       CCAAAACA   ", "  ACAAAAC           CAAAACA  ", " ACAAAAC             CAAAACA ", " ACAAAC               CAAACA ", " ACAAAC               CAAACA ", "ACAAAC                 CAAACA", "ACAAAC                 CAAACA", "ACAAAC                 CAAACA", "ACAAAC                 CAAACA", "ACAAAC                 CAAACA", "ACAAAC                 CAAACA", "ACAAAC                 CAAACA", " ACAAAC               CAAACA ", " ACAAAC               CAAACA ", " ACAAAAC             CAAAACA ", "  ACAAAAC           CAAAACA  ", "   ACAAAACC       CCAAAACA   ", "   ACAAAAAACCCCCCCAAAAAACA   ", "    ACCAAAAAAAAAAAAAAACCA    ", "     AACAAAAAAAAAAAAACAA     ", "       ACCCAAAAAAACCCA       ", "        AAACCCCCCCAAA        ", "           AAAAAAA           ")
                    .where('C', blocks(GTBlocks.PLASTCRETE.get()))
                    .where('E', blocks(TFGBlocks.SAMPLE_RACK.get()))
                    .where('G', blocks(GTBlocks.FILTER_CASING.get()))
                    .where('I', blocks(GTBlocks.CLEANROOM_GLASS.get()))
                    .where('J', frames(GTMaterials.HastelloyC276))
                    .where('K', blocks(TFGBlocks_Casings.STERILIZING_PIPE_CASING.get()))
                    .where('L', blocks(TFGBlocks.GROWTH_MONITOR.get()))
                    .where('M', blocks(TFGBlocks_Casings.BIOCULTURE_CASING.get())
                            .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                            .and(abilities(PartAbility.IMPORT_FLUIDS))
                            .and(abilities(PartAbility.EXPORT_FLUIDS))
                            .and(abilities(PartAbility.EXPORT_ITEMS))
                            .and(abilities(PartAbility.MAINTENANCE).setMinGlobalLimited(1))
                            .and(abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1)))
                    .where('N', blocks(TFGMachines.SINGLE_ITEMSTACK_BUS.get()))
                    .where(' ', any())
                    .where('H', blocks(GTBlocks.CASING_PTFE_INERT.get()))
                    .where('A', blocks(TFGBlocks_Casings.BIOCULTURE_CASING.get()))
                    .where('F', blocks(TFGBlocks_Casings.ULTRAVIOLET_CASING.get()))
                    .where('D', blocks(TFGBlocks_Casings.BIOCULTURE_GLASS_CASING.get()))
                    .where('B', blocks(ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("megacells", "mega_crafting_unit"))))
                    .where('O', controller(definition))
                    .build())
            .register();

    public static final MultiblockMachineDefinition OSTRUM_LINEAR_ACCELERATOR = REGISTRATE
            .multiblock("ostrum_linear_accelerator", CustomAuxExchangerMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(TFGTRecipeTypes.OSTRUM_LINEAR_ACCELERATOR)
            .appearanceBlock(TFGBlocks_Casings.MARS_CASING)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.ostrum_linear_accelerator_1"),
					Component.translatable("tfg.tooltip.machine.ostrum_linear_accelerator_2"),
					Component.translatable("tfg.tooltip.machine.ostrum_linear_accelerator_3"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .workableCasingModel(TFGCore.id( "block/casings/machine_casing_mars"),
                    TFGCore.id("block/machines/ostrum_linear_accelerator"))
            .pattern(definition -> {
                return MultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.BACK, RelativeDirection.LEFT)
                        .slice("A     AFA", "BEBEBEAAA", "AAAAAAAAA", "BAAAAAAAA", "AAAAAAAAA")
                        .slice("A     AXA", "BEBEBEA#D", "K#######D", "B#######D", "AAAAAAAAA")
                        .sliceRepeatable(0, 4, "A     AFA", "BEBEBEA#D", "K#######D", "B#######D", "AAAAAAAAA")
                        .slice("AAAAAAAAA", "BBBBBBBAA", "BB###BBAA", "BBBBBBBAA", "AAAAAAAAA")
                        .slice("         ", " BCCCB   ", " C###C   ", " BCCCB   ", "         ")
                        .slice("         ", " BBBBB   ", " BHHHB   ", " BBBBB   ", "         ")
                        .where('X', controller(definition))
                        .where('A', blocks(TFGBlocks_Casings.MARS_CASING.get())
                                .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2)))
                        .where('B', blocks(TFGBlocks_Casings.OSTRUM_CARBON_CASING.get()))
                        .where('C', blocks(TFGBlocks_Casings.VACUUM_ENGINE_INTAKE.get()))
                        .where('D', blocks(GCYMBlocks.HEAT_VENT.get()))
                        .where('E', blocks(TFGBlocks_Casings.MARS_CASING.get())
                                .and(abilities(PartAbility.IMPORT_FLUIDS))
                                .and(abilities(PartAbility.IMPORT_ITEMS))
                                .and(abilities(PartAbility.EXPORT_ITEMS))
                                .and(abilities(PartAbility.EXPORT_FLUIDS)))
                        .where('F', blocks(TFGBlocks_Casings.MARS_CASING.get())
                                .and(abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                        .where('H', blocks(TFGBlocks_Casings.MARS_CASING.get())
                                .and(abilities(PartAbility.EXPORT_ITEMS))
                                .and(abilities(PartAbility.EXPORT_FLUIDS)))
                        .where('K', blocks(TFGBlocks_Casings.MARS_CASING.get())
                                .and(abilities(FisssionGtPartAbilities.USE_HEAT)))
                        .where('#', air())
                        .where(' ', any())
                        .build();
            })
            .register();

    public static final MultiblockMachineDefinition SMR_GENERATOR = REGISTRATE
            .multiblock("smr_generator", (holder) -> new SMRGenerator2(holder, GTValues.EV))
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(TFGTRecipeTypes.SMR_GENERATOR)
            .recipeModifier(SMRGenerator2::recipeModifier, true)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.smt_1"),
					Component.translatable("tfg.tooltip.machine.smt_2"),
					Component.translatable("tfg.tooltip.machine.smt_3"))
            .generator(true)
            .appearanceBlock(TFGBlocks_Casings.DESH_PTFE_CASING)
            .workableCasingModel(TFGCore.id( "block/casings/machine_casing_desh_ptfe"), TFGCore.id("block/machines/smr"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AAA", "ABA", "ABA", "AAA")
                    .slice("AEA", "BDB", "BDB", "AEA")
                    .slice("AAA", "AXA", "ABA", "AAA")
                    .where('X', controller(definition))
                    .where('A', blocks(TFGBlocks_Casings.OSTRUM_CARBON_CASING.get()))
                    .where('B', blocks(TFGBlocks_Casings.DESH_PTFE_CASING.get()).setMinGlobalLimited(1)
                            .and(abilities(TFGPartAbility.SMR_FLUID_INPUT).setMaxGlobalLimited(3, 3))
                            .and(abilities(PartAbility.EXPORT_FLUIDS).setMaxGlobalLimited(1, 1))
                            .and(autoAbilities(true, false, false))
                            .and(abilities(PartAbility.OUTPUT_ENERGY).setExactLimit(1).setPreviewCount(1)))
                    .where('D', blocks(TFGBlocks_Casings.HEAT_PIPE_CASING.get()))
                    .where('E', blocks(MOLYBDENUM_DISILICIDE_COIL_BLOCK.get()))
                    .build())
            .register();


    public static final MultiblockMachineDefinition ACTIVE_POWER_TRANSFORMER = REGISTRATE
            .multiblock("active_power_transformer", ActiveTransformerMachine::new)
            .rotationState(RotationState.ALL)
            .recipeType(GTRecipeTypes.DUMMY_RECIPES)
            .appearanceBlock(TFGBlocks_Casings.MACHINE_CASING_POWER_CASING)
            .tooltips(Component.translatable("gtceu.machine.active_transformer.tooltip.0"),
                    Component.translatable("gtceu.machine.active_transformer.tooltip.1"))
            .tooltipBuilder(
                    (stack,
                     components) -> components.add(Component.translatable("gtceu.machine.active_transformer.tooltip.2")
                            .append(Component.translatable("gtceu.machine.active_transformer.tooltip.3")
                                    .withStyle(TooltipHelper.RAINBOW_HSL_SLOW))))
            .pattern((definition) -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("XXX", "XXX", "XXX")
                    .slice("XXX", "XCX", "XXX")
                    .slice("XXX", "XSX", "XXX")
                    .where('S', controller(definition))
                    .where('X', blocks(TFGBlocks_Casings.MACHINE_CASING_POWER_CASING.get()).setMinGlobalLimited(12)
                            .and(ActiveTransformerMachine.getHatchPredicates()))
                    .where('C', blocks(TFGBlocks_Casings.SUPERCONDUCTOR_COIL_LARGE_BLOCK.get()))
                    .build())
            .workableCasingModel(TFGCore.id("block/casings/machine_casing_power_casing"),
                    GTCEu.id("block/multiblock/data_bank"))
            .register();

    public static final MultiblockMachineDefinition HYDROPONICS_FACILITY = REGISTRATE
            .multiblock("hydroponics_facility", GreenhouseMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.hydroponics_facility_1"),
					Component.translatable("tfg.tooltip.machine.hydroponics_facility_2"),
					Component.translatable("tfg.tooltip.machine.parallel"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .recipeType(TFGTRecipeTypes.HYDROPONICS_FACILITY_RECIPES)
            .recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, GTRecipeModifiers.OC_NON_PERFECT_SUBTICK, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(TFGBlocks_Casings.EGH_CASING)
            .model(GTMachineModels.createWorkableCasingMachineModel(
                            TFGCore.id( "block/casings/machine_casing_egh"),
                            TFGCore.id("block/machines/hydroponics_facility"))
                    .andThen(b -> b.addDynamicRenderer(() -> DynamicRenderHelper.makeGrowingPlantRender(List.of(
                            // Layer 1
                            new Vector3f(-1, 0, -5), new Vector3f(-1,0,-6),new Vector3f(-1,0,-7),new Vector3f(-1,0,-8),new Vector3f(-1,0,-9),new Vector3f(-1,0,-10),
                            new Vector3f(1, 0, -5), new Vector3f(1,0,-6),new Vector3f(1,0,-7),new Vector3f(1,0,-8),new Vector3f(1,0,-9),new Vector3f(1,0,-10),
                            // Layer 2
                            new Vector3f(-1, 3, -5), new Vector3f(-1,3,-6),new Vector3f(-1,3,-7),new Vector3f(-1,3,-8),new Vector3f(-1,3,-9),new Vector3f(-1,3,-10),
                            new Vector3f(1, 3, -5), new Vector3f(1,3,-6),new Vector3f(1,3,-7),new Vector3f(1,3,-8),new Vector3f(1,3,-9),new Vector3f(1,3,-10),
                            // Layer 3
                            new Vector3f(-1, 6, -5), new Vector3f(-1,6,-6),new Vector3f(-1,6,-7),new Vector3f(-1,6,-8),new Vector3f(-1,6,-9),new Vector3f(-1,6,-10),
                            new Vector3f(1, 6, -5), new Vector3f(1,6,-6),new Vector3f(1,6,-7),new Vector3f(1,6,-8),new Vector3f(1,6,-9),new Vector3f(1,6,-10)
                    )))))
            .pattern((definition) -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AGGGA", "BBGBB", "BBGBB", "BBGBB", "BBGBB", "BBGBB", "BBGBB", "BBGBB", "BBGBB", " BBB ")
                    .sliceRepeatable(1, 2, "AHIHA", "B A B", "B A B", "BHIHB", "B A B", "B A B", "BHIHB", "B A B", "BDADB", " BBB ")
                    .sliceRepeatable(1, 2, "EHIHE", "B A B", "B A B", "BHIHB", "B A B", "B A B", "BHIHB", "B A B", "BDADB", " BBB ")
                    .sliceRepeatable(1, 2, "AHIHA", "B A B", "B A B", "BHIHB", "B A B", "B A B", "BHIHB", "B A B", "BDADB", " BBB ")
                    .sliceRepeatable(1, 2, "AAAAA", "B A B", "B A B", "B A B", "B A B", "B A B", "B A B", "B A B", "B A B", " BBB ")
                    .slice(" AAA ", " B B ", " B B ", " B B ", " B B ", " B B ", " BFB ", " B B ", " B B ", " BBB ")
                    .slice(" EEE ", " B B ", " B B ", " B B ", " B B ", " B B ", " B B ", " B B ", " B B ", " BBB ")
                    .slice(" AAA ", " BCB ", " BBB ", " BBB ", " BBB ", " BBB ", " BBB ", " BBB ", " BBB ", " BBB ")
                    .where(' ', any())
                    .where('A', blocks(TFGBlocks_Casings.EGH_CASING.get()))
                    .where('B', blockTag(TFGTags.Blocks.StainlessSteelGreenhouseCasings))
                    .where('C', controller(definition))
                    .where('D', blocks(TFGBlocks_Casings.GROW_LIGHT.get()))
                    .where('E', blocks(GTBlocks.FILTER_CASING.get()))
                    .where('F', blocks(TFGBlocks.CULTIVATION_MONITOR.get()))
                    .where('G', blocks(TFGBlocks_Casings.EGH_CASING.get())
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, true)))
                    .where('H', blocks(TFGBlocks_Casings.EGH_PLANTER.get()))
                    .where('I', blocks(GTBlocks.PLASTCRETE.get()))
                    .build())
            .register();

    public static final MultiblockMachineDefinition PISCICULTURE_FISHERY = REGISTRATE
            .multiblock("pisciculture_fishery", GreenhouseMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.pisciculture_fishery_1"),
					Component.translatable("tfg.tooltip.machine.pisciculture_fishery_2"),
					Component.translatable("tfg.tooltip.machine.parallel"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .recipeType(TFGTRecipeTypes.PISCICULTURE_FISHERY_RECIPES)
            .recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, GTRecipeModifiers.OC_NON_PERFECT_SUBTICK, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(TFGBlocks_Casings.MACHINE_CASING_ALUMINIUM_PLATED_STEEL)
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
            .workableCasingModel(
                    TFGCore.id( "block/casings/machine_casing_aluminium_plated_steel"),
                    TFGCore.id("block/machines/pisciculture_fishery"))
            .pattern((definition) -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("    AAAAA    ", "    BBBBB    ", "    BBBBB    ", "    CCCCC    ")
                    .slice("   ACCECCA   ", "   CFFFFFC   ", "   CFFFFFC   ", "   CFFFFFC   ")
                    .slice("  ACGCECGCA  ", "  BFFFFFFFB  ", "  BFFFFFFFB  ", "  CFFFFFFFC  ")
                    .slice(" ACCGCECGCCA ", " CFFFFFFFFFC ", " CFFFFFFFFFC ", " CFFFFFFFFFC ")
                    .slice("ACGGGCECGGGCA", "BFFFFFFFFFFFB", "BFFFFFFFFFFFB", "CFFFFFFFFFFFC")
                    .slice("ACCCCCECCCCCA", "BFFFFFFFFFFFB", "BFFFFFFFFFFFB", "CFFFFFFFFFFFC")
                    .slice("AEEEEEIEEEEEA", "BFFFFFFFFFFFB", "BFFFFFFFFFFFB", "CFFFFFFFFFFFC")
                    .slice("ACCCCCECCCCCA", "BFFFFFFFFFFFB", "BFFFFFFFFFFFB", "CFFFFFFFFFFFC")
                    .slice("ACGGGCECGGGCA", "BFFFFFFFFFFFB", "BFFFFFFFFFFFB", "CFFFFFFFFFFFC")
                    .slice(" ACCGCECGCCA ", " CFFFFFFFFFC ", " CFFFFFFFFFC ", " CFFFFFFFFFC ")
                    .slice("  ACGCECGCA  ", "  BFFFFFFFB  ", "  BFFFFFFFB  ", "  CFFFFFFFC  ")
                    .slice("   ACCECCA   ", "   CFFFFFC   ", "   CFFFFFC   ", "   CFFFFFC   ")
                    .slice("    AAAAA    ", "    BBBBB    ", "    BBBBB    ", "    CCJCC    ")
                    .where(' ', any())
                    .where('A', blocks(TFGBlocks_Casings.MACHINE_CASING_ALUMINIUM_PLATED_STEEL.get()).setMinGlobalLimited(20)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, true)))
                    .where('B', blockTag(TFGTags.Blocks.StainlessSteelGreenhouseCasings))
                    .where('C', blocks(TFGBlocks_Casings.MACHINE_CASING_ALUMINIUM_PLATED_STEEL.get()))
                    .where('E', blocks(GTBlocks.CASING_PTFE_INERT.get()))
                    .where('F', fluidTag(TagKey.create(Registries.FLUID, TFGCore.id( "pisciculture_fishery_fluids"))))
                    .where('G', blockTag(TagKey.create(Registries.BLOCK, TFGCore.id( "gtceu_concrete_blocks"))))
                    .where('I', blocks(TFGBlocks_Casings.PISCICULTURE_CORE.get()))
                    .where('J', controller(definition))
                    .build())
            .register();

    public static final MultiblockMachineDefinition STEAM_BLOOMERY = REGISTRATE
            .multiblock("steam_bloomery", SteamParallelMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowExtendedFacing(false)
            .recipeType(TFGTRecipeTypes.STEAM_BLOOMERY)
            .appearanceBlock(GTBlocks.CASING_BRONZE_BRICKS)
            .recipeModifier(SteamParallelMultiblockMachine::recipeModifier, true)
            .addOutputLimit(ItemRecipeCapability.CAP, 1)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.steam_bloomery_1"),
					Component.translatable("tfg.tooltip.machine.steam_bloomery_2"),
					Component.translatable("tfg.tooltip.machine.steam_bloomery_3"),
					Component.translatable("tfg.tooltip.machine.steam_parallel"))
            .workableCasingModel(
                    GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                    TFGCore.id( "block/machines/steam_bloomery"))
            .pattern((definition) -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice(" F ", " C ", " E ", " E ", " E ")
                    .slice("FCF", "C#C", "E#E", "E#E", "E#E")
                    .slice(" F ", "CXC", " E ", " E ", " E ")
                    .where('X', controller(definition))
                    .where('C', blockTag(TFCTags.Blocks.BLOOMERY_INSULATION))
                    .where('F', blocks(GTBlocks.FIREBOX_BRONZE.get())
                            .and(abilities(PartAbility.STEAM).setExactLimit(1)))
                    .where('E', abilities(PartAbility.STEAM_IMPORT_ITEMS).setMaxGlobalLimited(2)
                            .and(abilities(PartAbility.STEAM_EXPORT_ITEMS).setMaxGlobalLimited(1))
                            .and(blockTag(TFCTags.Blocks.BLOOMERY_INSULATION)))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .register();

    public final static MultiblockMachineDefinition STEAM_THERMAL_CENTRIFUGE = REGISTRATE
            .multiblock("steam_thermal_centrifuge", SteamParallelMultiblockMachine::new)
            .rotationState(RotationState.ALL)
            .recipeTypes(GTRecipeTypes.THERMAL_CENTRIFUGE_RECIPES)
			.tooltips(
					Component.translatable("gtceu.machine.lv_thermal_centrifuge.tooltip"),
					Component.translatable("tfg.tooltip.machine.steam_parallel"))
            .recipeModifier((machine, recipe) -> {
                int parallelAmount = ParallelLogic.getParallelAmount(machine, recipe, 8);
                return ModifierFunction.builder()
                        .inputModifier(ContentModifier.multiplier(parallelAmount))
                        .outputModifier(ContentModifier.multiplier(parallelAmount))
                        .eutMultiplier(parallelAmount)
                        .parallels(parallelAmount)
                        .build();
            }, true)
            .appearanceBlock(GCYMBlocks.CASING_INDUSTRIAL_STEAM)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice(" FFF ", "BBBBB", " BBB ")
                    .slice("FXXXF", "B#P#B", "BBBBB")
                    .slice("FXXXF", "BPGPB", "BBBBB")
                    .slice("FXXXF", "B#P#B", "BBBBB")
                    .slice(" FFF ", "BBSBB", " BBB ")
                    .where('S', controller(definition))
                    .where('F', blocks(GTBlocks.FIREBOX_STEEL.get())
                            .and(abilities(PartAbility.STEAM).setExactLimit(1)))
                    .where('X', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('G', blocks(GTBlocks.CASING_STEEL_GEARBOX.get()))
                    .where('P', blocks(GTBlocks.CASING_BRONZE_PIPE.get())
                            .and(blocks(GTBlocks.CASING_STEEL_PIPE.get()))
                            .and(blocks(GTBlocks.CASING_POLYTETRAFLUOROETHYLENE_PIPE.get()))
                            .and(blocks(GTBlocks.CASING_TITANIUM_PIPE.get()))
                            .and(blocks(GTBlocks.CASING_TUNGSTENSTEEL_PIPE.get())))
                    .where('B', blocks(GCYMBlocks.CASING_INDUSTRIAL_STEAM.get())
                            .and(abilities(PartAbility.STEAM_IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.STEAM_EXPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
            .model(GTMachineModels.createWorkableCasingMachineModel(
                            GTCEu.id("block/casings/gcym/industrial_steam_casing"),
                            GTCEu.id("block/machines/thermal_centrifuge"))
                    .andThen(b -> b.addDynamicRenderer(
                            () -> DynamicRenderHelper.makeBoilerPartRender(BoilerFireboxType.STEEL_FIREBOX, GCYMBlocks.CASING_INDUSTRIAL_STEAM))))
            .register();

    public static final MultiblockMachineDefinition STEAM_FUSER = REGISTRATE
            .multiblock("steam_fuser", SteamParallelMultiblockMachine::new)
            .rotationState(RotationState.ALL)
            .appearanceBlock(GTBlocks.CASING_BRONZE_BRICKS)
            .recipeType(GTRecipeTypes.ALLOY_SMELTER_RECIPES)
            .recipeModifier(SteamParallelMultiblockMachine::recipeModifier, true)
            .addOutputLimit(ItemRecipeCapability.CAP, 1)
			.tooltips(
					Component.translatable("gtceu.machine.hp_steam_alloy_smelter.tooltip"),
					Component.translatable("tfg.tooltip.machine.steam_parallel"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("FFF", "XXX", "   ")
                    .slice("FFF", "X#X", "XXX")
                    .slice("FFF", "XSX", "   ")
                    .where('S', controller(definition))
                    .where('#', air())
                    .where(' ', any())
                    .where('X', blocks(GTBlocks.CASING_BRONZE_BRICKS.get()).setMinGlobalLimited(6)
                            .and(abilities(PartAbility.STEAM_IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.STEAM_EXPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1)))
                    .where('F', blocks(GTBlocks.FIREBOX_BRONZE.get())
                            .and(abilities(PartAbility.STEAM).setExactLimit(1)))
                    .build())
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
            .model(GTMachineModels.createWorkableCasingMachineModel(
                            GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                            GTCEu.id("block/machines/alloy_smelter"))
                    .andThen(b -> b.addDynamicRenderer(
                            () -> DynamicRenderHelper.makeBoilerPartRender(BoilerFireboxType.BRONZE_FIREBOX, GTBlocks.CASING_BRONZE_BRICKS))))
            .register();

    public static final MultiblockMachineDefinition STEAM_SQUASHER = REGISTRATE
            .multiblock("steam_squasher", SteamParallelMultiblockMachine::new)
            .rotationState(RotationState.ALL)
            .appearanceBlock(GTBlocks.CASING_BRONZE_BRICKS)
            .recipeType(GTRecipeTypes.COMPRESSOR_RECIPES)
            .recipeModifier(SteamParallelMultiblockMachine::recipeModifier, true)
            .addOutputLimit(ItemRecipeCapability.CAP, 1)
			.tooltips(
					Component.translatable("gtceu.machine.hp_steam_compressor.tooltip"),
					Component.translatable("tfg.tooltip.machine.steam_parallel"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("XXX", "FXF", "   ")
                    .slice("XXX", "A#A", "FAF")
                    .slice("XXX", "FSF", "   ")
                    .where('S', controller(definition))
                    .where('#', air())
                    .where(' ', any())
                    .where('A', blocks(GTBlocks.BRONZE_HULL.get()))
                    .where('F', frames(GTMaterials.Steel))
                    .where('X', blocks(GTBlocks.CASING_BRONZE_BRICKS.get()).setMinGlobalLimited(7)
                            .and(abilities(PartAbility.STEAM_IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.STEAM_EXPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.STEAM).setExactLimit(1)))
                    .build())
            .workableCasingModel(
                    GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                    GTCEu.id("block/machines/compressor"))
            .register();

    public static final MultiblockMachineDefinition STEAM_PRESSER = REGISTRATE
            .multiblock("steam_presser", SteamParallelMultiblockMachine::new)
            .rotationState(RotationState.ALL)
            .appearanceBlock(GTBlocks.CASING_BRONZE_BRICKS)
            .recipeType(GTRecipeTypes.FORGE_HAMMER_RECIPES)
            .recipeModifier(SteamParallelMultiblockMachine::recipeModifier, true)
            .addOutputLimit(ItemRecipeCapability.CAP, 1)
			.tooltips(
					Component.translatable("gtceu.machine.hp_steam_forge_hammer.tooltip"),
					Component.translatable("tfg.tooltip.machine.steam_parallel"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("XXX", "G G", "G G", "XXX")
                    .slice("XAX", " A ", " A ", "XAX")
                    .slice("XSX", "G G", "G G", "XXX")
                    .where('S', controller(definition))
                    .where(' ', any())
                    .where('A', blocks(GTBlocks.STEEL_HULL.get()))
                    .where('G', blocks(AllBlocks.METAL_GIRDER.get()))
                    .where('X', blocks(GTBlocks.CASING_BRONZE_BRICKS.get()).setMinGlobalLimited(12)
                            .and(abilities(PartAbility.STEAM_IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.STEAM_EXPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.STEAM).setExactLimit(1)))
                    .build())
            .workableCasingModel(
                    GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                    GTCEu.id("block/machines/forge_hammer"))
            .register();

    public static final MultiblockMachineDefinition HEAT_EXCHANGER = REGISTRATE
            .multiblock("heat_exchanger", TFGMachineInstanceFactories.HEAT_EXCHANGER)
            .rotationState(RotationState.ALL)
            .appearanceBlock(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING)
            .recipeType(TFGTRecipeTypes.HEAT_EXCHANGER)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.heat_exchanger_1"),
					Component.translatable("tfg.tooltip.machine.heat_exchanger_2"),
					Component.translatable("tfg.tooltip.machine.perfect_overclock"),
					Component.translatable("tfg.tooltip.machine.subtick"),
					Component.translatable("tfg.tooltip.machine.one_energy_hatch"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("       ","BBBBBBB","BCCCCCB","BBBBBBB","       ")
                    .slice("AAAAAAA","A#####A","LDDDDDL","A#####A","AAAAAAA")
                    .slice("AFFFFFA","L#####L","LEEEEEL","L#####L","AFFFFFA")
                    .slice("AAAAAAA","A#####A","LDDDDDL","A#####A","AAAAAAA")
                    .slice("       ","BBBXBBB","BCCCCCB","BBBMBBB","       ")
                    .where('X', controller(definition))
                    .where('A', blocks(GCYMBlocks.CASING_ATOMIC.get()))
                    .where('B', blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()))
                    .where('C', blocks(GTBlocks.CASING_LAMINATED_GLASS.get()))
                    .where('D', blocks(GTBlocks.FIREBOX_TITANIUM.get()))
                    .where('E', blocks(GTBlocks.CASING_TITANIUM_PIPE.get()))
                    .where('F', blocks(GTBlocks.CASING_ENGINE_INTAKE.get()))
                    .where('L', blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get())
                            .and(abilities(PartAbility.IMPORT_FLUIDS_1X, PartAbility.IMPORT_FLUIDS_4X, PartAbility.IMPORT_FLUIDS_9X)
                                    .or(abilities(TFGPartAbility.STEAM_FLUID_INPUT))
                                    .setMaxGlobalLimited(4, 1))
                            .and(abilities(PartAbility.EXPORT_FLUIDS_1X, PartAbility.EXPORT_FLUIDS_4X, PartAbility.EXPORT_FLUIDS_9X)
                                    .or(abilities(TFGPartAbility.STEAM_FLUID_OUTPUT))
                                    .setMaxGlobalLimited(4, 1)))
                    .where('M', abilities(PartAbility.MAINTENANCE).setExactLimit(1)
                            .and(blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get())))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .workableCasingModel(
                    GTCEu.id("gtceu:block/casings/gcym/high_temperature_smelting_casing"),
                    GTCEu.id("gtceu:block/machines/fluid_heater"))
            .additionalDisplay((controller, syncManager) -> controller.getTraitOrThrow(ContinuousOperationTrait.class)
                    .createDisplayWidgets(syncManager))
            .register();

    public static final MultiblockMachineDefinition HEAT_BATTERY_MK_1 = REGISTRATE
            .multiblock("heat_battery_mk1", HbMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.heat_battery_1"),
					Component.translatable("tfg.tooltip.machine.heat_battery_2"),
					Component.translatable("tfg.tooltip.machine.heat_battery_3"))
            .recipeType(FissionGtRecipeTypes.HbImportRecipe)
            .recipeType(FissionGtRecipeTypes.HbExportRecipe)
            .modelProperty(GTMachineModelProperties.IS_FORMED, false)
            .appearanceBlock(TFGBlocks_Casings.MARS_CASING)
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.bioreactor_1"),
					Component.translatable("tfg.tooltip.machine.bioreactor_2"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .workableCasingModel(
                    TFGCore.id( "block/casings/machine_casing_mars"),
                    TFGCore.id("block/machines/bioreactor"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("##BBB##", "##CCC##", "##CDC##", "##CDC##", "##CDC##", "##CCC##", "##BBB##")
                    .slice("#BBBBB#", "#BAAAB#", "#BAAAB#", "#BAAAB#", "#BAAAB#", "#BAAAB#", "#BBBBB#")
                    .slice("BBFFFBB", "CAFFFAC", "CAFAFAC", "CAFAFAC", "CAFAFAC", "CAFFFAC", "BBFFFBB")
                    .slice("BBFFFBB", "CAFFFAC", "DAAGAAD", "DAAGAAD", "DAAGAAD", "CAFFFAC", "BBFFFBB")
                    .slice("BBFFFBB", "CAFFFAC", "CAFAFAC", "CAFAFAC", "CAFAFAC", "CAFFFAC", "BBFFFBB")
                    .slice("#BBBBB#", "#BAAAB#", "#BAAAB#", "#BAAAB#", "#BAAAB#", "#BAAAB#", "#BBBBB#")
                    .slice("##BBB##", "##CYC##", "##CDC##", "##CDC##", "##CDC##", "##CCC##", "##BBB##")
                    .where('Y', controller(definition))
                    .where('#', any())
                    .where('A', air())
                    .where('B', blocks(TFGBlocks_Casings.OSTRUM_CARBON_CASING.get()))
                    .where('C', blocks(TFGBlocks_Casings.MARS_CASING.get())
                            .and(abilities(PartAbility.IMPORT_FLUIDS_1X, PartAbility.IMPORT_FLUIDS_4X, PartAbility.IMPORT_FLUIDS_9X)
                                    .setMaxGlobalLimited(6).setPreviewCount(1))
                            .and(abilities(PartAbility.EXPORT_FLUIDS_1X, PartAbility.EXPORT_FLUIDS_4X, PartAbility.EXPORT_FLUIDS_9X)
                                    .setMaxGlobalLimited(6).setPreviewCount(1)))
                    .where('D', blocks(GTBlocks.CASING_LAMINATED_GLASS.get())
                            .and(blocks(HeatPortEv.get()).setMaxGlobalLimited(1).setPreviewCount(1)))
                    .where('F', blocks(TFGBlocks_Casings.HEAT_PIPE_CASING.get()))
                    .where('G', blockTag(FissionTags.COMPONENT_HB)
                            .and(air()))
                    .build())
            .register();
    public static final MultiblockMachineDefinition PRECISION_FABRICATOR = REGISTRATE
            .multiblock("high_temp_precision_fabricator", PrecisionFabricatorMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowExtendedFacing(false)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.high_temp_precision_fabricator_1"),
                    Component.translatable("tfg.tooltip.machine.high_temp_precision_fabricator_2"),
                    Component.translatable("tfg.tooltip.machine.high_temp_precision_fabricator_3"),
					Component.translatable("gtceu.machine.electric_blast_furnace.tooltip.0"),
					Component.translatable("gtceu.machine.electric_blast_furnace.tooltip.1"),
					Component.translatable("gtceu.machine.electric_blast_furnace.tooltip.2"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .recipeType(TFGTRecipeTypes.PRECISION_FABRICATOR_RECIPES)
            .recipeModifiers(GTRecipeModifiers::ebfOverclock, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(TFGBlocks_Casings.STERLING_SILVER_CASING)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("ACABB", "ACABA", "AAAAA", "     ")
                    .slice("CDCBB", "C#C#B", "AFFFB", " AAAB")
                    .slice("AXABB", "AEABA", "AAAAA", "     ")
                    .where('X', controller(definition))
                    .where('A', blocks(TFGBlocks_Casings.STERLING_SILVER_CASING.get()).setMinGlobalLimited(15)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false))
                            .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2)))
                    .where('B', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('C', heatingCoils())
                    .where('D', blocks(PrecisionFabricatorMachine.getCrucibleBlocks()))
                    .where('E', blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                    .where('F', blocks(GTBlocks.CASING_STEEL_GEARBOX.get()))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .model(GTMachineModels.createWorkableCasingMachineModel(
                            TFGCore.id("block/casings/sterling_silver_casing"),
                            GTCEu.id("block/multiblock/gcym/large_chemical_bath"))
                    .andThen(b -> b.addDynamicRenderer(BouleRender::makeRender))
            )
            .additionalDisplay((controller, syncManager) -> {
                if (!(controller instanceof PrecisionFabricatorMachine coilMachine))
                    return Collections.emptyList();
                BooleanSyncValue isFormed = syncManager.getOrCreateSyncHandler("isFormed", BooleanSyncValue.class,
                        () -> new BooleanSyncValue(controller::isFormed));
                IntSyncValue coilTemperature = syncManager.getOrCreateSyncHandler("coilTemperature", IntSyncValue.class,
                        () -> new IntSyncValue(() -> coilMachine.getCoilType().getCoilTemperature()));
                IntSyncValue machineTier = syncManager.getOrCreateSyncHandler("machineTier", IntSyncValue.class,
                        () -> new IntSyncValue(coilMachine::getTier));
                IntSyncValue crucibleTier = syncManager.getOrCreateSyncHandler("crucibleTier", IntSyncValue.class, // ← 2 : nouvelle ligne
                        () -> new IntSyncValue(coilMachine::getCrucibleTier));

                return List.of(Text
                                .dynamic(() -> Component.translatable("gtceu.multiblock.blast_furnace.max_temperature",
                                        Component.literal(
                                                        FormattingUtil.formatNumbers(coilTemperature.getIntValue() +
                                                                100L * Math.max(0, machineTier.getIntValue() - GTValues.MV)) + "K")
                                                .setStyle(Style.EMPTY.withColor(ChatFormatting.RED))))
                                .asWidget().setEnabledIf(w -> isFormed.getBoolValue()),
                        Text.dynamic(() -> Component.translatable("tfg.multiblock.precision_fabricator.crucible",
                                        PrecisionFabricatorMachine.getCrucibleName(crucibleTier.getIntValue()).copy()
                                                .setStyle(Style.EMPTY.withColor(ChatFormatting.AQUA))))
                                .asWidget().setEnabledIf(w -> isFormed.getBoolValue()));
            })
            .register();

    public static final MultiblockMachineDefinition LARGE_BOILER_BRONZE = REGISTRATE
            .multiblock("large_bronze_boiler",
                    holder -> new TFGLargeBoilerMachine(holder, 480, 1))
            .langValue("Large Bronze Boiler")
            .allowExtendedFacing(false)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(GTRecipeTypes.LARGE_BOILER_RECIPES)
            .recipeModifier(TFGLargeBoilerMachine::recipeModifier, true)
            .appearanceBlock(GTBlocks.CASING_BRONZE_BRICKS)
            .partAppearance((controller, part, side) ->
                    controller.getBlockPos().below().getY() == part.getBlockPos().getY() ?
                            GTBlocks.FIREBOX_BRONZE.get().defaultBlockState() :
                            GTBlocks.CASING_BRONZE_BRICKS.get().defaultBlockState())
            .pattern((definition) -> {
                MultiPredicate fireboxPred = blocks(ALL_FIREBOXES.get(BoilerFireboxType.BRONZE_FIREBOX).get())
                        .setMinGlobalLimited(3)
                        .and(abilities(PartAbility.IMPORT_FLUIDS).setMinGlobalLimited(1).setPreviewCount(1))
                        .and(abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                        .and(abilities(PartAbility.MUFFLER).setExactLimit(1));
                if (ConfigHolder.INSTANCE.machines.enableMaintenance) {
                    fireboxPred = fireboxPred.and(abilities(PartAbility.MAINTENANCE).setExactLimit(1));
                }
                return MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                        .slice("XXX", "CCC", "CCC", "CCC")
                        .slice("XXX", "CPC", "CPC", "CCC")
                        .slice("XXX", "CSC", "CCC", "CCC")
                        .where('S', controller(definition))
                        .where('P', blocks(GTBlocks.CASING_BRONZE_PIPE.get()))
                        .where('X', fireboxPred)
                        .where('C', blocks(GTBlocks.CASING_BRONZE_BRICKS.get()).setMinGlobalLimited(20)
                                .and(abilities(PartAbility.EXPORT_FLUIDS).setMinGlobalLimited(1).setPreviewCount(1)))
                        .build();
            })
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
            .model(GTMachineModels.createWorkableCasingMachineModel(
                            GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                            GTCEu.id("block/multiblock/generator/large_bronze_boiler"))
                    .andThen(b -> b.addDynamicRenderer(
                            () -> DynamicRenderHelper.makeBoilerPartRender(
                                    BoilerFireboxType.BRONZE_FIREBOX, GTBlocks.CASING_BRONZE_BRICKS))))
            .tooltips(
                    Component.translatable("tfg.multiblock.large_boiler.max_temperature", 480, 480),
                    Component.translatable("gtceu.multiblock.large_boiler.heat_time_tooltip", 480 / 20),
                    Component.translatable("gtceu.multiblock.large_boiler.explosion_tooltip")
                            .withStyle(ChatFormatting.DARK_RED))
            .register();

    public static final MultiblockMachineDefinition LARGE_STEAM_TURBINE = REGISTRATE
            .multiblock("large_steam_turbine", holder -> new LargeSteamTurbine(holder, GTValues.HV))
            .rotationState(RotationState.ALL)
            .recipeType(GTRecipeTypes.STEAM_TURBINE_FUELS)
            .generator(true)
            .recipeModifier(LargeSteamTurbine::recipeModifier, true)
            .appearanceBlock(GTBlocks.CASING_STEEL_TURBINE)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("CCCC", "CHHC", "CCCC")
                    .slice("CHHC", "RGGR", "CHHC")
                    .slice("CCCC", "CSHC", "CCCC")
                    .where('S', controller(definition))
                    .where('G', blocks(GTBlocks.CASING_STEEL_GEARBOX.get()))
                    .where('C', blocks(GTBlocks.CASING_STEEL_TURBINE.get()))
                    .where('R', blocks(PartAbility.ROTOR_HOLDER.getBlockRange(GTValues.HV, GTValues.EV).toArray(Block[]::new))
                            .addTooltips(Component.translatable("gtceu.multiblock.pattern.clear_amount_3"))
                            .addTooltips(Component.translatable("gtceu.multiblock.pattern.error.limited.1",
                                    VN[GTValues.HV]))
                            .setExactLimit(1)
                            .and(abilities(PartAbility.OUTPUT_ENERGY).setExactLimit(1)))
                    .where('H', blocks(GTBlocks.CASING_STEEL_TURBINE.get())
                            .and(abilities(PartAbility.IMPORT_FLUIDS)
                                    .or(abilities(TFGPartAbility.STEAM_FLUID_INPUT)))
                            .and(abilities(PartAbility.EXPORT_FLUIDS)
                                    .or(abilities(TFGPartAbility.STEAM_FLUID_OUTPUT)))
                            .and(autoAbilities(true, false, false))) // needsMuffler = false
                    .build())
            .recoveryItems(
                    () -> new ItemLike[] {
                            GTMaterialItems.MATERIAL_ITEMS.get(TagPrefix.dustTiny, GTMaterials.Ash).get() })
            .workableCasingModel(
                    GTCEu.id("block/casings/mechanic/machine_casing_turbine_steel"),
                    GTCEu.id("block/multiblock/generator/large_steam_turbine"))
            .tooltips(
                    Component.translatable("gtceu.universal.tooltip.base_production_eut", V[GTValues.HV] * 4),
                    Component.translatable("gtceu.multiblock.turbine.efficiency_tooltip", VNF[GTValues.HV]))
            .register();

    public static final MultiblockMachineDefinition GAS_WELL = REGISTRATE
            .multiblock("gas_well", GasWellMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(GTRecipeTypes.DUMMY_RECIPES)
            .noRecipeModifier()
            .appearanceBlock(GTBlocks.STEEL_HULL)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.gas_well_1"),
                    Component.translatable("tfg.tooltip.machine.gas_well_2",
                            GasWellTrait.EXPLOSIVE_CONSUMPTION_INTERVAL))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AAA", "FXF")
                    .slice("AAA", "XBX")
                    .slice("AAA", "FSF")
                    .where('S', controller(definition))
                    .where('X', blocks(GTBlocks.STEEL_HULL.get()).setMinGlobalLimited(1)
                            .and(abilities(PartAbility.IMPORT_FLUIDS_1X).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1)))
                    .where('A', blocks(GTBlocks.STEEL_BRICKS_HULL.get()))
                    .where('F', frames(GTMaterials.Steel))
                    .where('B', abilities(PartAbility.EXPORT_FLUIDS_1X).setMinGlobalLimited(1).setMaxGlobalLimited(1).setPreviewCount(1))
                    .build())
            .workableCasingModel(
                    GTCEu.id("block/casings/steam/steel/side"),
                    GTCEu.id("block/generators/naquadah_reactor_solid"))
            .register();

    public static final MultiblockMachineDefinition PASTORAL_ENGINE = REGISTRATE
            .multiblock("pastoral_engine", PastoralEngineMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
            .recipeType(TFGTRecipeTypes.PASTORAL_ENGINE_RECIPES)
            .recipeModifiers(AnimalProductModifier.INSTANCE)
            .appearanceBlock(GTBlocks.CASING_STEEL_SOLID)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.pastoral_engine_1"),
                    Component.translatable("tfg.tooltip.machine.pastoral_engine_2"))
            .workableCasingModel(
                    GTCEu.id("block/casings/solid/machine_casing_solid_steel"),
                    TFGCore.id("block/machines/pisciculture_fishery"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("BBBBBBBBB", "AAAAAAAAA", "AAAAAAAAA", "AAAAAAAAA")
                    .slice("BFFFFFFFB", "AAAAAAAAA", "AAAAAAAAA", "AAAAAAAAA")
                    .slice("BFFFFFFFB", "AAAAAAAAA", "AAAAAAAAA", "AAAAAAAAA")
                    .slice("BFFFFFFFB", "AAAAAAAAA", "AAAAAAAAA", "AAAAAAAAA")
                    .slice("BFFFBBBBB", "AAAACEEEC", "AAAACEEEC", "AAAACCCCC")
                    .slice("BFFFBEEEB", "AAAAEHHGA", "AAAAEHHGA", "AAAACEEEC")
                    .slice("BFFFBEEEB", "AAAAEGGGA", "AAAAEGSGA", "AAAACEEEC")
                    .slice("BBBBBBBBB", "AAAACAAAC", "AAAACAAAC", "AAAACCCCC")
                    .where('S', controller(definition))
                    .where('A', any())
                    .where('B', blocks(GTBlocks.STEEL_HULL.get()))
                    .where('C', blockTag(TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("forge", "stone_bricks"))))
                    .where('E', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('F', blockTag(BlockTags.DIRT)
                            .and(blockTag(TFCTags.Blocks.GRASS)))
                    .where('G', blocks(GTBlocks.CASING_STEEL_SOLID.get())
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where('H', blocks(GTBlocks.CASING_STEEL_GEARBOX.get()))
                    .build())
            .register();

    public static final MultiblockMachineDefinition ORE_PROCESSING_BENEATH = REGISTRATE
            .multiblock("ore_processing_beneath", OreProcessingBeneathMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(TFGTRecipeTypes.ORE_PROCESSING_GAS)
            .recipeModifiers(
                    OreProcessingBeneathMachine::parallelModifier,
                    GTRecipeModifiers.OC_NON_PERFECT,
                    OreProcessingBeneathMachine::recipeModifier)
            .appearanceBlock(GCYMBlocks.CASING_INDUSTRIAL_STEAM)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.ore_proc_beneath_1"),
                    Component.translatable("tfg.tooltip.machine.ore_proc_beneath_2"),
                    Component.translatable("tfg.tooltip.machine.ore_proc_beneath_3"),
                    Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .workableCasingModel(
                    GTCEu.id("block/casings/gcym/industrial_steam_casing"),
                    GTCEu.id("block/machines/electromagnetic_separator"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AAAAA", "BCCCB", "BCCCB", "BCCCB", "BCCCB", "BACAB", "AAAAA")
                    .slice("ADDDA", "C#F#C", "C#F#C", "C#F#C", "C#F#C", "A#F#A", "AAAAA")
                    .slice("ADDDA", "CFGFC", "CFGFC", "CFGFC", "CFGFC", "AFGFA", "AAHAA")
                    .slice("AAAAA", "BAFAB", "B#F#B", "B#F#B", "B#F#B", "B#F#B", "AAAAA")
                    .slice(" AAA ", " AXA ", "     ", "     ", "     ", "     ", " AAA ")
                    .where('X', controller(definition))
                    .where('A', blocks(GCYMBlocks.CASING_INDUSTRIAL_STEAM.get()).setMinGlobalLimited(6)
                            .and(abilities(PartAbility.IMPORT_FLUIDS_1X).setExactLimit(2).setPreviewCount(2))
                            .and(abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(autoAbilities(true, false, false))
                            .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2)))
                    .where('B', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('C', blocks(GTBlocks.CASING_BRONZE_BRICKS.get()))
                    .where('D', blocks(GTBlocks.STEEL_BRICKS_HULL.get()))
                    .where('#', air())
                    .where('F', frames(GTMaterials.Bronze))
                    .where('G', blocks(GTBlocks.FIREBOX_BRONZE.get()))
                    .where('H', abilities(PartAbility.MUFFLER).setExactLimit(1))
                    .build())
            .additionalDisplay((controller, syncManager) -> controller instanceof OreProcessingBeneathMachine machine ?
                    machine.createGasDisplayWidgets(syncManager) : List.of())
            .register();

    // I made this beautiful and well-designed multiblock that looks aesthetically perfect especially for Tom
    public static final MultiblockMachineDefinition OXYGEN_DISTRIBUTOR = REGISTRATE
            .multiblock("oxygen_distributor", OxygenDistributorMultiblock::new)
            .rotationState(RotationState.ALL)
            .recipeType(TFGTRecipeTypes.OXYGEN_DISTRIBUTION)
            .recipeModifier(OxygenDistributorMultiblock::recipeModifier, true)
            .appearanceBlock(GTBlocks.CASING_STAINLESS_TURBINE)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.oxygen_distributor_1"),
                    Component.translatable("tfg.tooltip.machine.oxygen_distributor_2"),
                    Component.translatable("tfg.tooltip.machine.one_energy_hatch"))
            .workableCasingModel(
                    GTCEu.id("block/casings/mechanic/machine_casing_turbine_stainless_steel"),
                    GTCEu.id("block/multiblock/implosion_compressor"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("APA", "AAA")
                    .slice("PPP", "ARA")
                    .slice("AXA", "AAA")
                    .where('X', controller(definition))
                    .where('A', blocks(GTBlocks.CASING_STAINLESS_TURBINE.get())
                            .and(abilities(PartAbility.IMPORT_FLUIDS).setExactLimit(1))
                            .and(abilities(PartAbility.INPUT_ENERGY).setExactLimit(1))
                            .and(abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                    .where('P', blocks(GTBlocks.CASING_POLYTETRAFLUOROETHYLENE_PIPE.get()))
                    .where('R', blocks(TFGMachines.ROTOR_VENT.getBlock())
                            .addTooltips(Component.translatable("tfg.multiblock.pattern.rotor_vent")))
                    .build())
            .register();

    public static final MultiblockMachineDefinition HIGGS_EMITTER = REGISTRATE
            .multiblock("higgs_emitter",
                    HiggsEmitterMultiblock::new)
            .rotationState(RotationState.ALL)
            .recipeType(TFGTRecipeTypes.GRAVITY_EMISSION)
            .recipeModifier(GTRecipeModifiers.ELECTRIC_OVERCLOCK.apply(
                    OverclockingLogic.create(1.0, OverclockingLogic.STD_VOLTAGE_FACTOR, false)))
            .appearanceBlock(TFGBlocks_Casings.AE2_CASING)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.higgs_emitter_1"),
                    Component.translatable("tfg.tooltip.machine.higgs_emitter_2"),
                    Component.translatable("tfg.tooltip.machine.one_energy_hatch"))
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_ae2"),
                    GTCEu.id("block/multiblock/implosion_compressor"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("  F  ", "  F  ", "FFFFF", "  F  ", "  F  ")
                    .slice("  F  ", " III ", "FIGIF", " III ", "  F  ")
                    .slice("FFFFF", "FIGIF", "FGGGF", "FIGIF", "FFFFF")
                    .slice("  F  ", " III ", "FIGIF", " III ", "  F  ")
                    .slice("  F  ", "  F  ", "FFXFF", "  F  ", "  F  ")
                    .where('X', controller(definition))
                    .where('F', frames(GTMaterials.get("desh")))
                    .where('I', blocks(TFGBlocks_Casings.AE2_CASING.get())
                            .and(abilities(PartAbility.INPUT_ENERGY).setExactLimit(1))
                            .and(abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                    .where('G', blocks(ChemicalHelper.getBlock(TagPrefix.block, GTMaterials.EnderPearl)))
                    .build())
            .register();

    public static final MultiblockMachineDefinition HEAT_PUMP = REGISTRATE
            .multiblock("heat_pump", HeatPumpMultiblock::new)
            .rotationState(RotationState.ALL)
            .recipeType(TFGTRecipeTypes.SPACE_HEATING)
            .recipeModifier(HeatPumpMultiblock::recipeModifier, true)
            .appearanceBlock(TFGBlocks_Casings.PRESSURE_CASING_DARK)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.heat_pump_1"),
                    Component.translatable("tfg.tooltip.machine.heat_pump_2"),
                    Component.translatable("tfg.tooltip.machine.heat_pump_3"),
                    Component.translatable("tfg.tooltip.machine.one_energy_hatch"))
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_pressure_dark"),
                    GTCEu.id("block/multiblock/implosion_compressor"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("SXS", "VFV", "SSS")
                    .slice("SSS", "SPS", "SSS")
                    .sliceRepeatable(1, 10, "   ", " P ", "   ")
                    .slice("SSS", "SBS", "SSS")
                    .where('X', controller(definition))
                    .where('S', blocks(TFGBlocks_Casings.PRESSURE_CASING_DARK.get())
                            .and(abilities(PartAbility.INPUT_ENERGY).setExactLimit(1))
                            .and(abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                    .where('P', blocks(GTBlocks.CASING_STEEL_PIPE.get()))
                    .where('V', blocks(ModBlocks.VENT.get()))
                    // GTm8 no longer has a MatchContext: HeatPumpMultiblock finds the front/back vents itself in formStructure
                    .where('F', blocks(ModBlocks.VENT.get())
                            .addTooltips(Component.translatable("tfg.multiblock.pattern.heat_pump.front_vent")))
                    .where('B', blocks(TFGMachines.ROTOR_VENT.getBlock())
                            .addTooltips(Component.translatable("tfg.multiblock.pattern.heat_pump.back_vent")))
                    .build())
            .register();

    public static final MultiblockMachineDefinition ME_ASSEMBLER = REGISTRATE
            .multiblock("me_assembler", MEAssemblerMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(TFGTRecipeTypes.ME_ASSEMBLER)
            .alwaysTryModifyRecipe(true)
            .recipeModifiers(MEAssemblerMachine::buddingModifier)
            .appearanceBlock(TFGBlocks_Casings.PTFE_BLACK_CASING)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.me_assembler_1"),
                    Component.translatable("tfg.tooltip.machine.me_assembler_2"),
                    Component.translatable("tfg.tooltip.machine.me_assembler_3"),
                    Component.translatable("tfg.tooltip.machine.me_assembler_4"),
                    Component.translatable("tfg.tooltip.machine.no_oc"),
                    Component.translatable("tfg.tooltip.machine.one_energy_hatch"),
                    Component.translatable("tfg.tooltip.machine.subtick"))
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_ptfe_black"),
                    GTCEu.id("block/machines/laser_engraver"))
            .pattern(definition -> {
                return MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                        .slice("  TTTTT  ", "TTT H TTT", "TCT   TCT", "TTT   TTT", "  TTTTT  ")
                        .slice("AAACCCAAA", "ICGFDDGCI", "ICGD  GCI", "ICGD  GCI", "AAACCCAAA")
                        .slice("ACCCCCCCA", "ICGDB GCI", "ICG Q GCI", "ICG B GCI", "ACCCCCCCA")
                        .slice("AAACCCAAA", "ICGD  GCI", "ICG   GCI", "ICG   GCI", "AAACCCAAA")
                        .slice("  TTTTT  ", "TTT X TTT", "TCT   TCT", "TTT   TTT", "  TTTTT  ")
                        .where('X', controller(definition))
                        .where('A', blocks(TFGBlocks_Casings.PTFE_BLACK_CASING.get()))
                        .where('B', frames(GTMaterials.StainlessSteel))
                        .where('C', blocks(TFGBlocks_Casings.AE2_CASING.get()))
                        .where('I', blocks(TFGBlocks_Casings.PTFE_BLACK_CASING.get())
                                .and(abilities(PartAbility.IMPORT_ITEMS)))
                        .where('T', blocks(TFGBlocks_Casings.PTFE_BLACK_CASING.get())
                                .and(autoAbilities(true, false, false))
                                .and(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(3))
                                .and(abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(1))
                                .and(abilities(TFGPartAbility.ME_REDSTONE_PORT).setMaxGlobalLimited(1))
                                .and(abilities(PartAbility.INPUT_ENERGY)
                                        .setMinGlobalLimited(1)
                                        .setMaxGlobalLimited(1)
                                        .setPreviewCount(1)))
                        .where('G', blocks(AEBlocks.QUARTZ_VIBRANT_GLASS.block()))
                        .where('H', dataHatchPredicate() == null ?
                                blocks(TFGBlocks_Casings.PTFE_BLACK_CASING.get())  : Objects.requireNonNull(dataHatchPredicate()))
                        .where('Q', MultiPredicate.ofSingle(TFGPredicates.buddingBlocks()))
                        .where('D', any()
                                .and(blocks(AEBlocks.SPATIAL_PYLON.block())))
                        .where('F', any()
                                .and(blocks(AEBlocks.SPATIAL_IO_PORT.block())))
                        .build();
            })
            .register();

    public static final MultiblockMachineDefinition BUDDING_CHARGER = REGISTRATE
            .multiblock("budding_charge", BuddingChargerMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(TFGTRecipeTypes.BUDDING_CHARGE_RECIPES)
            .allowExtendedFacing(false)
            .alwaysTryModifyRecipe(true)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT_SUBTICK ,GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(TFGBlocks_Casings.PTFE_BLACK_CASING)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.budding_charge_1"),
                    Component.translatable("tfg.tooltip.machine.budding_charge_2"),
                    Component.translatable("tfg.tooltip.machine.budding_charge_3"),
                    Component.translatable("tfg.tooltip.machine.one_energy_hatch"),
                    Component.translatable("tfg.tooltip.machine.subtick"))
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_ptfe_black"),
                    TFGCore.id("block/machines/wireless_charger"))
            .pattern(definition -> {
                return MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                        .slice("TTTTT", "B   B", "     ", "     ")
                        .slice("TCCCT", " FDD ", " D   ", " D   ")
                        .slice("TCCCT", " DB  ", "  Q  ", "     ")
                        .slice("TCCCT", " D   ", "     ", "     ")
                        .slice("TTXTT", "B   B", "     ", "     ")
                        .where('X', controller(definition))
                        .where('B', frames(GTMaterials.StainlessSteel))
                        .where('C', blocks(TFGBlocks_Casings.AE2_CASING.get()))
                        .where('T', blocks(TFGBlocks_Casings.PTFE_BLACK_CASING.get())
                                .and(autoAbilities(true, false, false))
                                .and(abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(2))
                                .and(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(2))
                                .and(abilities(TFGPartAbility.ME_REDSTONE_PORT).setMaxGlobalLimited(1))
                                .and(abilities(PartAbility.INPUT_ENERGY).setExactLimit(1)))
                        .where('Q', MultiPredicate.ofSingle(TFGPredicates.buddingBlocks()))
                        .where('D', any()
                                .and(blocks(AEBlocks.SPATIAL_PYLON.block())))
                        .where('F', any()
                                .and(blocks(AEBlocks.SPATIAL_IO_PORT.block())))
                        .build();
            })
            .register();

    public static final MultiblockMachineDefinition AUTOMOTIVE_WORKSHOP = REGISTRATE
            .multiblock("automotive_workshop", WorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.automotive_workshop_1"),
					Component.translatable("tfg.tooltip.machine.automotive_workshop_2"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
            .recipeType(TFGTRecipeTypes.AUTOMOTIVE_WORKSHOP_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT_SUBTICK, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(GCYMBlocks.CASING_INDUSTRIAL_STEAM)
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
            .workableCasingModel(
                    GTCEu.id("block/casings/gcym/industrial_steam_casing"),
                    TFGCore.id("block/machines/automotive_workshop"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("EBBBBBE", "       ", "       ", "       ", "       ", "       ")
                    .slice("ECCDCCE", "       ", "       ", "       ", "       ", "       ")
                    .slice("ECCDCCE", "       ", "       ", "       ", "       ", "       ")
                    .slice("ECCDCCE", "E     E", "F     E", "H     H", "H     H", "HHHHHHH")
                    .slice("ECCDCCE", "       ", "       ", "       ", "       ", "       ")
                    .slice("ECCDCCE", "       ", "       ", "       ", "       ", "       ")
                    .slice("EBBBBBE", "       ", "       ", "       ", "       ", "       ")
                    .where(' ', any())
                    .where('B', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('C', blockTag(TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("rnr", "functional_concrete_roads")))
                            .or(blocks(TFGBlocks_Asphalt.ASPHALT_ROAD.get())))
                    .where('D', blocks(steel_catwalk.get()))
                    .where('E', blocks(GCYMBlocks.CASING_INDUSTRIAL_STEAM.get())
                            .and(autoAbilities(true, false, false))
                            .and(abilities(PartAbility.IMPORT_ITEMS).setMaxGlobalLimited(3).setPreviewCount(3))
                            .and(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(3).setPreviewCount(3))
                            .and(abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(1))
                            .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2).setPreviewCount(1)))
                    .where('F', controller(definition))
                    .where('H', blockTag(TFGTags.Blocks.GIRDER)
                            .or(blockTag(TFGTags.Blocks.TRUSS)))
                    .build())
            .register();

    public static final MultiblockMachineDefinition PYROLYSE_OVEN = REGISTRATE
            .multiblock("pyrolyse_oven", CoilWorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.ALL)
            .recipeType(GTRecipeTypes.PYROLYSE_RECIPES)
            .recipeModifiers(GTRecipeModifiers::pyrolyseOvenOverclock, GTRecipeModifiers.BATCH_MODE)
            .appearanceBlock(TFGBlocks_Casings.MALDONITE_CASING)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("XXX", "XXX", "XXX")
                    .slice("CCC", "C#C", "CCC")
                    .slice("CCC", "C#C", "CCC")
                    .slice("XXX", "XSX", "XXX")
                    .where('S', controller(definition))
                    .where('X', blocks(TFGBlocks_Casings.MALDONITE_CASING.get()).setMinGlobalLimited(6)
							.and(autoAbilities(definition.getRecipeTypes()))
							.and(autoAbilities(true, true, false)))
                    .where('C', heatingCoils())
                    .where('#', air())
                    .build())
            .workableCasingModel(TFGCore.id("block/casings/machine_casing_maldonite"),
                    GTCEu.id("block/multiblock/pyrolyse_oven"))
            .tooltips(Component.translatable("gtceu.machine.pyrolyse_oven.tooltip.1"))
            .additionalDisplay((controller, syncManager) -> {
                if (!(controller instanceof CoilWorkableElectricMultiblockMachine coilMachine))
                    return Collections.emptyList();
                BooleanSyncValue isFormed = syncManager.getOrCreateSyncHandler("isFormed", BooleanSyncValue.class,
                        () -> new BooleanSyncValue(controller::isFormed));
                IntSyncValue coilTier = syncManager.getOrCreateSyncHandler("coilTier", IntSyncValue.class,
                        () -> new IntSyncValue(coilMachine::getCoilTier));

                return Collections.singletonList(Text
                        .dynamic(() -> Component.translatable("gtceu.multiblock.pyrolyse_oven.speed",
                                coilTier.getIntValue() == 0 ? 75 : 50 * (coilTier.getIntValue() + 1)))
                        .asWidget().setEnabledIf(w -> isFormed.getBoolValue()));
            })
            .register();

    public static final MultiblockMachineDefinition ORE_GRINDER = REGISTRATE
            .multiblock("ore_grinder", OreGrinderMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.SECURE_PULVERIZATION_CASING)
            .recipeType(TFGTRecipeTypes.TFG_ORE_MACERATOR_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT, GTRecipeModifiers.BATCH_MODE)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AAAAA", "BBABB", "BBBBB")
                    .slice("ALLLA", "BCCCB", "B###B")
                    .slice("ALLLA", "ACCCA", "B###B")
                    .slice("ALLLA", "BCCCB", "B###B")
                    .slice("AAAAA", "BBXBB", "BBBBB")
                    .where('X', controller(definition))
                    .where('A', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('B', blocks(TFGBlocks_Casings.SECURE_PULVERIZATION_CASING.get()).setMinGlobalLimited(16)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where('C', blocks(TFGBlocks_Casings.CRUSHING_WHEELS_RED.get()))
                    .where('L', blocks(TFGBlocks_Casings.SECURE_PULVERIZATION_CASING.get()))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/unique/secure_maceration_red_casing"),
                    GTCEu.id("block/multiblock/gcym/large_maceration_tower"))
            .register();

    public static final MultiblockMachineDefinition ORE_THERMAL_CENTRIFUGE = REGISTRATE
            .multiblock("ore_thermal_centrifuge", WorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.ROBUST_BLUE_STEEL_CASING)
            .recipeType(TFGTRecipeTypes.TFG_THERMAL_CENTRIFUGE_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT, GTRecipeModifiers.BATCH_MODE)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("BBBBB", "EEEEE", "EEEEE")
                    .slice("BAAAB", "C###F", "EDDDE")
                    .slice("BBBBB", "EEXEE", "EEEEE")
                    .where('X', controller(definition))
                    .where('A', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('B', blocks(GTBlocks.FIREBOX_STEEL.get()))
                    .where('C', blocks(GTBlocks.CASING_STEEL_PIPE.get()))
                    .where('D', blocks(GTBlocks.CASING_GRATE.get()))
                    .where('E', blocks(TFGBlocks_Casings.ROBUST_BLUE_STEEL_CASING.get()).setMinGlobalLimited(16)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                    .where('F', abilities(PartAbility.MUFFLER).setExactLimit(1))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/robust_blue_steel"),
                    GTCEu.id("block/machines/thermal_centrifuge"))
            .register();

    public static final MultiblockMachineDefinition ORE_BATH = REGISTRATE
            .multiblock("ore_bath", WorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.STERLING_SILVER_CASING)
            .recipeTypes(TFGTRecipeTypes.TFG_ORE_WASHER_RECIPES, TFGTRecipeTypes.TFG_CHEMICAL_BATH_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT, GTRecipeModifiers.BATCH_MODE)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AAAAA", "EDDDE", "EEEEE")
                    .slice("AAAAA", "B###B", "EBBBE")
                    .slice("AAAAA", "EEXEE", "E   E")
                    .where('X', controller(definition))
                    .where('A', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('B', blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                    .where('D', blocks(ModBlocks.VENT.get()))
                    .where('E', blocks(TFGBlocks_Casings.STERLING_SILVER_CASING.get()).setMinGlobalLimited(8)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/sterling_silver_casing"),
                    GTCEu.id("block/machines/chemical_bath"))
            .register();

    public static final MultiblockMachineDefinition ORE_SIFTER = REGISTRATE
            .multiblock("ore_sifter", WorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.MALDONITE_CASING)
            .recipeTypes(TFGTRecipeTypes.TFG_SIFTER_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT, GTRecipeModifiers.BATCH_MODE)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice("AAA", "EEE", "EEE", "CCC", "EEE")
                    .slice("AAA", "EDE", "EDE", "CDC", "EDE")
                    .slice("AAA", "EXE", "EEE", "CCC", "EEE")
                    .where('X', controller(definition))
                    .where('A', blocks(TFGBlocks_Casings.STERLING_SILVER_CASING.get()))
                    .where('C', blocks(TFGBlocks_Casings.STERLING_SILVER_CASING.get()))
                    .where('D', blocks(GTBlocks.CASING_GRATE.get()))
                    .where('E', blocks(TFGBlocks_Casings.MALDONITE_CASING.get()).setMinGlobalLimited(8)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_maldonite"),
                    GTCEu.id("block/machines/sifter"))
            .register();

    public static final MultiblockMachineDefinition ORE_CENTRIFUGE = REGISTRATE
            .multiblock("ore_centrifuge", WorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.ROBUST_BLUE_STEEL_CASING)
            .recipeType(TFGTRecipeTypes.TFG_ORE_CENTRIFUGE_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT, GTRecipeModifiers.BATCH_MODE)
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                    .slice(" DDD ", "EEEEE", " EEE ")
                    .slice("DAAAD", "EB#BE", "EEDEE")
                    .slice("DAAAD", "E#C#E", "EDDDE")
                    .slice("DAAAD", "EB#BE", "EEDEE")
                    .slice(" DDD ", "EEXEE", " EEE ")
                    .where('X', controller(definition))
                    .where('A', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                    .where('B', blocks(TFGBlocks_Casings.ROBUST_BLUE_STEEL_CASING.get()))
                    .where('C', blocks(GTBlocks.CASING_STEEL_PIPE.get()))
                    .where('D', blocks(GTBlocks.CASING_GRATE.get()))
                    .where('E', blocks(TFGBlocks_Casings.ROBUST_BLUE_STEEL_CASING.get()).setMinGlobalLimited(16)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                    .where('#', air())
                    .where(' ', any())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/robust_blue_steel"),
                    GTCEu.id("block/machines/centrifuge"))
            .register();

    // Multiblock Generator

    public static final MultiblockMachineDefinition LARGE_COMBUSTION_GENERATOR = REGISTRATE
            .multiblock("large_combustion_generator",
                    holder -> new TFGTieredGeneratorMachine(holder, TFGBlocks_Casings.COMBUSTION_EXHAUST_CASING))
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.BLACK_STEEL_CASING)
            .recipeType(GTRecipeTypes.COMBUSTION_GENERATOR_FUELS)
            .recipeModifiers(TFGTieredGeneratorMachine::recipeModifier, TFGTieredGeneratorMachine::batchModifier)
            .generator(true)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.large_combustion_generator"),
                    Component.translatable("tfg.tooltip.machine.large_generator_1"),
                    Component.translatable("tfg.tooltip.machine.large_generator_2"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
                    .slice("AAA", "BXB", "AAA")
                    .slice("AAA", "A#A", "AAA")
                    .slice("AAA", "BEB", "AAA")
                    .where('X', controller(definition))
                    .where('A', blocks(TFGBlocks_Casings.BLACK_STEEL_CASING.get()).setMinGlobalLimited(16)
                            .and(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(ability(TFGPartAbility.BATTERY_DYNAMO, LV, MV, HV).setExactLimit(1).setPreviewCount(1))
                            .and(autoAbilities(true, false, false)))
                    .where('B', blocks(AllBlocks.METAL_GIRDER.get()))
                    .where('E', blocks(TFGBlocks_Casings.COMBUSTION_EXHAUST_CASING.values().stream()
                            .map(Supplier::get).toArray(Block[]::new)))
                    .where('#', air())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_black_steel"),
                    TFGCore.id("block/machines/combustion_generator"))
            .register();

    public static final MultiblockMachineDefinition LARGE_GAS_GENERATOR = REGISTRATE
            .multiblock("large_gas_generator",
                    holder -> new TFGTieredGeneratorMachine(holder, TFGBlocks_Casings.GAS_EXHAUST_CASING))
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.BLACK_STEEL_CASING)
            .recipeType(GTRecipeTypes.GAS_TURBINE_FUELS)
            .recipeModifiers(TFGTieredGeneratorMachine::recipeModifier, TFGTieredGeneratorMachine::batchModifier)
            .generator(true)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.large_gas_generator"),
                    Component.translatable("tfg.tooltip.machine.large_generator_1"),
                    Component.translatable("tfg.tooltip.machine.large_generator_2"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
                    .slice("AAA", "BXB", "AAA")
                    .slice("AAA", "A#A", "AAA")
                    .slice("AAA", "BEB", "AAA")
                    .where('X', controller(definition))
                    .where('A', blocks(TFGBlocks_Casings.BLACK_STEEL_CASING.get()).setMinGlobalLimited(16)
                            .and(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(ability(TFGPartAbility.BATTERY_DYNAMO, LV, MV, HV).setExactLimit(1).setPreviewCount(1))
                            .and(autoAbilities(true, false, false)))
                    .where('B', blocks(TFGBlocks_Girders.BRASS_BEAM.get()))
                    .where('E', blocks(TFGBlocks_Casings.GAS_EXHAUST_CASING.values().stream()
                            .map(Supplier::get).toArray(Block[]::new)))
                    .where('#', air())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_black_steel"),
                    TFGCore.id("block/machines/gas_generator"))
            .register();

    public static final MultiblockMachineDefinition LARGE_STEAM_GENERATOR = REGISTRATE
            .multiblock("large_steam_generator",
                    holder -> new TFGTieredGeneratorMachine(holder, TFGBlocks_Casings.STEAM_EXHAUST_CASING))
            .rotationState(RotationState.NON_Y_AXIS)
            .appearanceBlock(TFGBlocks_Casings.BLACK_STEEL_CASING)
            .recipeType(GTRecipeTypes.STEAM_TURBINE_FUELS)
            .recipeModifiers(TFGTieredGeneratorMachine::recipeModifier, TFGTieredGeneratorMachine::batchModifier)
            .addOutputLimit(FluidRecipeCapability.CAP, 0)
            .generator(true)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.large_steam_generator_1"),
                    Component.translatable("tfg.tooltip.machine.large_steam_generator_2"),
                    Component.translatable("tfg.tooltip.machine.large_generator_1"),
                    Component.translatable("tfg.tooltip.machine.large_generator_2"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
                    .slice("AAA", "BXB", "AAA")
                    .slice("AAA", "A#A", "AAA")
                    .slice("AAA", "BEB", "AAA")
                    .where('X', controller(definition))
                    .where('A', blocks(TFGBlocks_Casings.BLACK_STEEL_CASING.get()).setMinGlobalLimited(16)
                            .and(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(1).setPreviewCount(1))
                            .and(ability(TFGPartAbility.BATTERY_DYNAMO, LV, MV, HV).setExactLimit(1).setPreviewCount(1))
                            .and(autoAbilities(true, false, false)))
                    .where('B', blocks(TFGBlocks_Girders.WROUGHT_IRON_BEAM.get()))
                    .where('E', blocks(TFGBlocks_Casings.STEAM_EXHAUST_CASING.values().stream()
                            .map(Supplier::get).toArray(Block[]::new)))
                    .where('#', air())
                    .build())
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_black_steel"),
                    TFGCore.id("block/machines/steam_generator"))
            .register();

	public static final MultiblockMachineDefinition NUCLEAR_FUEL_FACTORY = REGISTRATE
			.multiblock("nuclear_fuel_factory", CoilWorkableElectricMultiblockMachine::new)
			.rotationState(RotationState.NON_Y_AXIS)
			.recipeType(TFGTRecipeTypes.NUCLEAR_FUEL_FACTORY)
			.recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, GTRecipeModifiers.BATCH_MODE, GTRecipeModifiers::pyrolyseOvenOverclock)
			.appearanceBlock(GCYMBlocks.CASING_ATOMIC)
			.workableCasingModel(GTCEu.id("block/casings/gcym/atomic_casing"), GTCEu.id("block/machines/fermenter"))
			.tooltips(
					Component.translatable("tfg.tooltip.machine.nuclear_fuel_factory_1"),
					Component.translatable("tfg.tooltip.machine.nuclear_fuel_factory_2"),
					Component.translatable("tfg.tooltip.machine.coil_speed_discount"),
					Component.translatable("tfg.tooltip.machine.one_energy_hatch"))
			.pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
					.slice("RLLLR", "I   I", "I   I", "I   I", "RLLLR")
					.slice("LRRRL", " KPK ", " KPK ", " KPK ", "LRRRL")
					.slice("LRSRL", " PCP ", " PCP ", " PCP ", "LRSRL")
					.slice("LRRRL", " KPK ", " KPK ", " KPK ", "LRRRL")
					.slice("RLXLR", "I   I", "I   I", "I   I", "RLLLR")
					.where('X', controller(definition))
					.where('R', blocks(GCYMBlocks.CASING_ATOMIC.get()))
					.where('I', frames(GTMaterials.StainlessSteel))
					.where('G', blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()))
					.where('P', blocks(GTBlocks.CASING_LAMINATED_GLASS.get()))
					.where('S', blocks(GTBlocks.CASING_ENGINE_INTAKE.get()))
					.where('K', blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()))
					.where('C', heatingCoils())
					.where('L', blocks(GCYMBlocks.CASING_ATOMIC.get())
									.and(autoAbilities(definition.getRecipeTypes()))
									.and(autoAbilities(true, false, true)))
					.where('#', air())
					.where(' ', any())
					.build())
			.register();

	public static final MultiblockMachineDefinition OSTRUM_HARVESTER = REGISTRATE
			.multiblock("ostrum_harvester", CoilWorkableElectricMultiblockMachine::new)
			.rotationState(RotationState.NON_Y_AXIS)
			.recipeType(TFGTRecipeTypes.OSTRUM_HARVESTER)
			.recipeModifiers(GTRecipeModifiers.BATCH_MODE, GTRecipeModifiers::crackerOverclock)
			.appearanceBlock(GCYMBlocks.CASING_NONCONDUCTING)
			.workableCasingModel(GTCEu.id("block/casings/gcym/nonconducting_casing"), GTCEu.id("block/multiblocks/distillation_tower"))
			.tooltips(
					Component.translatable("tfg.tooltip.machine.ostrum_harvester_1"),
					Component.translatable("tfg.tooltip.machine.ostrum_harvester_2"),
					Component.translatable("tfg.tooltip.machine.ostrum_harvester_3"),
					Component.translatable("tfg.tooltip.machine.coil_energy_discount"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
			.pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
					.slice("     " ,"A   A", "AAAAA", "ACCCA", "AACAA", " AAA ")
					.slice("  G  " ,"     ", "BBBBB", "B###B", "BB#BB", " BFB ")
					.slice(" GGG " ,"     ", "ADDDA", "D###D", "A###A", " BFB ")
					.slice("GGGGG" ,"     ", "ADDDA", "D###D", "A###A", " BFB ")
					.slice(" GGG " ,"     ", "ADDDA", "D###D", "A###A", " BFB ")
					.slice("  G  " ,"     ", "BBBBB", "B###B", "BB#BB", " BFB ")
					.slice("     " ,"A   A", "AAAAA", "ACXCA", "AACAA", " AAA ")
					.where('X', controller(definition))
					.where('A', blocks(GCYMBlocks.CASING_SECURE_MACERATION.get()))
					.where('B', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()))
					.where('C', blocks(GCYMBlocks.CASING_NONCONDUCTING.get())
							.and(autoAbilities(definition.getRecipeTypes()))
							.and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
							.and(autoAbilities(true, false, false)))
					.where('D', blocks(TFGBlocks_Casings.VACUUM_ENGINE_INTAKE.get()))
					.where('F', heatingCoils())
					.where('G', blocks(ForgeRegistries.BLOCKS.getValue(TFGCore.id("spice"))))
					.where('#', air())
					.where(' ', any())
					.build())
			.register();

	public static final MultiblockMachineDefinition MOON_DUST_HARVESTER = REGISTRATE
			.multiblock("moon_dust_harvester", CoilWorkableElectricMultiblockMachine::new)
			.rotationState(RotationState.NON_Y_AXIS)
			.recipeType(TFGTRecipeTypes.MOON_DUST_HARVESTER)
			.recipeModifiers(GTRecipeModifiers::crackerOverclock, GTRecipeModifiers.BATCH_MODE)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.moon_dust_harvester_1"),
					Component.translatable("tfg.tooltip.machine.moon_dust_harvester_2"),
					Component.translatable("tfg.tooltip.machine.coil_energy_discount"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
			.appearanceBlock(GCYMBlocks.CASING_NONCONDUCTING)
			.workableCasingModel(GTCEu.id("block/casings/gcym/nonconducting_casing"), GTCEu.id("block/multiblock/distillation_tower"))
			.pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
					.slice("A   A", "AAAAA", "ACCCA", "AACAA", " AAA ")
					.slice("     ", "BBBBB", "B###B", "BB#BB", " BFB ")
					.slice("     ", "ADDDA", "D###D", "A###A", " BFB ")
					.slice("     ", "ADDDA", "D###D", "A###A", " BFB ")
					.slice("     ", "ADDDA", "D###D", "A###A", " BFB ")
					.slice("     ", "BBBBB", "B###B", "BB#BB", " BFB ")
					.slice("A   A", "AAAAA", "ACXCA", "AACAA", " AAA ")
					.where('X', controller(definition))
					.where('A', blocks(TFGBlocks_Casings.IRON_DESH_CASING.get()))
					.where('B', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()))
					.where('C', blocks(GCYMBlocks.CASING_NONCONDUCTING.get())
							.and(autoAbilities(definition.getRecipeTypes()))
							.and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(1).setPreviewCount(2))
							.and(autoAbilities(true, false, false)))
					.where('D', blocks(TFGBlocks_Casings.VACUUM_ENGINE_INTAKE.get()))
					.where('F', heatingCoils())
					.where('#', air())
					.where(' ', any())
					.build())
			.register();

	public static final MultiblockMachineDefinition LIQUEFACTION_TOWER = REGISTRATE
			.multiblock("coal_liquefaction_tower", CoilWorkableElectricMultiblockMachine::new)
			.rotationState(RotationState.NON_Y_AXIS)
			.recipeType(TFGTRecipeTypes.COAL_LIQUEFACTION_TOWER)
			.recipeModifiers(GTRecipeModifiers::pyrolyseOvenOverclock, GTRecipeModifiers.BATCH_MODE)
			.tooltips(
					Component.translatable("tfg.tooltip.machine.coal_liquefaction_tower_1"),
					Component.translatable("tfg.tooltip.machine.coal_liquefaction_tower_2"),
					Component.translatable("tfg.tooltip.machine.coil_speed_discount"),
					Component.translatable("tfg.tooltip.machine.two_energy_hatches"))
			.appearanceBlock(GTBlocks.CASING_STEEL_SOLID)
			.workableCasingModel(GTCEu.id("block/casings/solid/machine_casing_solid_steel"), GTCEu.id("block/multiblock/distillation_tower"))
			.pattern(definition -> {
				var maintAndEnergy = abilities(PartAbility.MAINTENANCE).setExactLimit(1).setPreviewCount(1)
					.and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2).setPreviewCount(2));

				return MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
					.slice("CCC", "D D", "D D", "DED", "DED", "BBB")
					.slice("CCC", " Y ", " E ", "E#E", "EEE", "BMB")
					.slice("CXC", "D D", "D D", "DED", "DED", "BBB")
					.where('X', controller(definition))
					.where('B', blocks(GTBlocks.CASING_STEEL_SOLID.get())
							.and(abilities(PartAbility.IMPORT_FLUIDS).setPreviewCount(2))
							.and(abilities(PartAbility.IMPORT_ITEMS).setPreviewCount(1))
							.and(maintAndEnergy))
					.where('C', blocks(GTBlocks.CASING_STEEL_SOLID.get())
							.and(abilities(PartAbility.EXPORT_FLUIDS).setPreviewCount(2))
							.and(maintAndEnergy))
					.where('D', blockTag(TFGTags.Blocks.GIRDER))
					.where('E', blocks(GTBlocks.BRONZE_HULL.get()))
					.where('Y', heatingCoils())
					.where('M', abilities(PartAbility.MUFFLER).setExactLimit(1).setPreviewCount(1))
					.where('#', air())
					.where(' ', any())
					.build();
			})
			.register();

	public static final MultiblockMachineDefinition LARGE_SOLAR_ARRAY_1 = REGISTRATE
			.multiblock("large_solar_panel", WorkableElectricMultiblockMachine::new)
			.rotationState(RotationState.NON_Y_AXIS)
			.allowFlip(false)
			.allowExtendedFacing(false)
			.generator(true)
			.regressWhenWaiting(false)
			.recipeType(TFGTRecipeTypes.LARGE_SOLAR_ARRAY_1)
			.noRecipeModifier()
			.tooltips(Component.translatable("tfg.tooltip.solar_panel.large_tier1"))
			.appearanceBlock(TFGBlocks_Casings.IRON_DESH_CASING)
			.workableCasingModel(TFGCore.id("block/casings/machine_casing_iron_desh"), GTCEu.id("block/multiblock/hpca"))
			.pattern(definition -> MultiblockPatternBuilder.start()
					.slice("       S   S       ", "       S   S       ", "       CCCCC       ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("     S       S     ", "     S       S     ", "    CC       CC    ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("       S   S       ", "       CCCCC       ", "   CC         CC   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("     S       S     ", "    CC       CC    ", "  C             C  ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("        CCC        ", "   CC         CC   ", " CC             CC ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice(" S S CC     CC S S ", " S C           C S ", " C               C ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("     C       C     ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("S S             S S", "S C             C S", "C                 C", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("    C   FFF   C    ", "  C     B B     C  ", "C       B B       C", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        EEE        ", "        GGG        ", "        GGG        ", "        GGG        ")
					.slice("    C   FIF   C    ", "  C      I      C  ", "C        I        C", "         I         ", "         I         ", "         I         ", "         I         ", "         I         ", "         I         ", "         I         ", "        EIE        ", "        GIG        ", "        GKG        ", "        GGG        ")
					.slice("    C   FHF   C    ", "  C     B B     C  ", "C       B B       C", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        B B        ", "        EEE        ", "        GGG        ", "        GGG        ", "        GGG        ")
					.slice("S S             S S", "S C             C S", "C                 C", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("     C       C     ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice(" S S CC     CC S S ", " S C           C S ", " C               C ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("        CCC        ", "   CC         CC   ", " CC             CC ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("     S       S     ", "    CC       CC    ", "  C             C  ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("       S   S       ", "       CCCCC       ", "   CC         CC   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("     S       S     ", "     S       S     ", "    CC       CC    ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.slice("       S   S       ", "       S   S       ", "       CCCCC       ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ", "                   ")
					.where('H', controller(definition))
					.where('B', frames(GTMaterials.StainlessSteel))
					.where('S', frames(GTMaterials.Steel))
					.where('C', blocks(TFGBlocks_Casings.BLUE_SOLAR_PANEL_CASING.get()))
					.where('E', blocks(ModBlocks.IRON_PLATEBLOCK.get()))
					.where('F', blocks(TFGBlocks_Casings.IRON_DESH_CASING.get())
							.and(autoAbilities(true, false, false)))
					.where('G', blocks(AEBlocks.QUARTZ_GLASS.block()))
					.where('I', blocks(TFGBlocks_Casings.IRON_DESH_CASING.get()))
					.where('K', blocks(TFGBlocks_Casings.REFLECTOR_BLOCK.get()))
					.where(' ', any())
					.build())
			.register();

	public static final MultiblockMachineDefinition LARGE_SOLAR_ARRAY_2 = REGISTRATE
			.multiblock("large_solar_panel_tier2", WorkableElectricMultiblockMachine::new)
			.rotationState(RotationState.NON_Y_AXIS)
			.allowFlip(false)
			.allowExtendedFacing(false)
			.generator(true)
			.recipeType(TFGTRecipeTypes.LARGE_SOLAR_ARRAY_2)
			.regressWhenWaiting(false)
			.noRecipeModifier()
			.tooltips(Component.translatable("tfg.tooltip.solar_panel.large_tier2"))
			.appearanceBlock(TFGBlocks_Casings.IRON_DESH_CASING)
			.workableCasingModel(TFGCore.id("block/casings/machine_casing_iron_desh"), GTCEu.id("block/multiblock/hpca"))
			.pattern(definition -> MultiblockPatternBuilder.start()
					.slice("          A     A          ", "          A     A          ", "          S     S          ", "          S     S          ", "          CCCCCCC          ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("        A         A        ", "        A         A        ", "        S         S        ", "        S         S        ", "      CCC         CCC      ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("          S     S          ", "          S     S          ", "          S     S          ", "          CCCCCCC          ", "     CC             CC     ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("     A  S         S  A     ", "     A  S         S  A     ", "     S  S         S  S     ", "     S CC         CC S     ", "     C               C     ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("           S   S           ", "           S   S           ", "           CCCCC           ", "      C             C      ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("   A     S       S     A   ", "   A     S       S     A   ", "   S    CC       CC    S   ", "   S CC             CC S   ", "  CC                   CC  ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("           S   S           ", "           CCCCC           ", "       CC         CC       ", "    CC               CC    ", " CC                     CC ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("         S       S         ", "        CC       CC        ", "      C             C      ", "   C                   C   ", " C                       C ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice(" A S        CCC        S A ", " A S   CC         CC   S A ", " S S CC             CC S S ", " S C                   C S ", " C                       C ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("     S S CC     CC S S     ", "     S C           C S     ", "     C               C     ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("A S      C       C      S A", "A S                     S A", "S S                     S S", "S C                     C S", "C                         C", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("    S S             S S    ", "    S C             C S    ", "    C                 C    ", "  C                     C  ", "C                         C", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("        C   III   C        ", "      C     B B     C      ", "    C       B B       C    ", "  C         B B         C  ", "C           B B           C", "            B B            ", "            B B            ", "            B B            ", "            B B            ", "            B B            ", "            DDD            ", "            EEE            ", "            EEE            ", "            EEE            ")
					.slice("        C   IFI   C        ", "      C      F      C      ", "    C        F        C    ", "  C          F          C  ", "C            F            C", "             F             ", "             F             ", "             F             ", "             F             ", "             F             ", "            DFD            ", "            EFE            ", "            EGE            ", "            EEE            ")
					.slice("        C   IHI   C        ", "      C     B B     C      ", "    C       B B       C    ", "  C         B B         C  ", "C           B B           C", "            B B            ", "            B B            ", "            B B            ", "            B B            ", "            B B            ", "            DDD            ", "            EEE            ", "            EEE            ", "            EEE            ")
					.slice("    S S             S S    ", "    S C             C S    ", "    C                 C    ", "  C                     C  ", "C                         C", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("A S      C       C      S A", "A S                     S A", "S S                     S S", "S C                     C S", "C                         C", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("     S S CC     CC S S     ", "     S C           C S     ", "     C               C     ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice(" A S        CCC        S A ", " A S   CC         CC   S A ", " S S CC             CC S S ", " S C                   C S ", " C                       C ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("         S       S         ", "        CC       CC        ", "      C             C      ", "   C                   C   ", " C                       C ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("           S   S           ", "           CCCCC           ", "       CC         CC       ", "    CC               CC    ", " CC                     CC ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("   A     S       S     A   ", "   A     S       S     A   ", "   S    CC       CC    S   ", "   S CC             CC S   ", "  CC                   CC  ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("           S   S           ", "           S   S           ", "           CCCCC           ", "      C             C      ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("     A  S         S  A     ", "     A  S         S  A     ", "     S  S         S  S     ", "     S CC         CC S     ", "     C               C     ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("          S     S          ", "          S     S          ", "          S     S          ", "          CCCCCCC          ", "     CC             CC     ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("        A         A        ", "        A         A        ", "        S         S        ", "        S         S        ", "      CCC         CCC      ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.slice("          A     A          ", "          A     A          ", "          S     S          ", "          S     S          ", "          CCCCCCC          ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ", "                           ")
					.where('A', blockTag(TagKey.create(Registries.BLOCK, TFGCore.id("gtceu_concrete_blocks"))))
					.where('B', frames(GTMaterials.TungstenSteel))
					.where('S', frames(GTMaterials.Aluminium))
					.where('C', blocks(TFGBlocks_Casings.GREEN_SOLAR_PANEL_CASING.get()))
					.where('D', blocks(ModBlocks.IRON_PLATEBLOCK.get()))
					.where('E', blocks(AEBlocks.QUARTZ_GLASS.block()))
					.where('F', blocks(TFGBlocks_Casings.IRON_DESH_CASING.get()))
					.where('G', blocks(TFGBlocks_Casings.REFLECTOR_BLOCK.get()))
					.where('H', controller(definition))
					.where('I', blocks(TFGBlocks_Casings.IRON_DESH_CASING.get())
							.and(autoAbilities(true, false, false)))
					.where(' ', any())
					.build())
			.register();

	public static final MultiblockMachineDefinition LARGE_SOLAR_ARRAY_3 = REGISTRATE
			.multiblock("large_solar_panel_tier3", WorkableElectricMultiblockMachine::new)
			.rotationState(RotationState.NON_Y_AXIS)
			.allowFlip(false)
			.allowExtendedFacing(false)
			.generator(true)
			.regressWhenWaiting(false)
			.recipeType(TFGTRecipeTypes.LARGE_SOLAR_ARRAY_3)
			.recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH)
			.tooltips(
					Component.translatable("tfg.tooltip.solar_panel.large_tier3"),
					Component.translatable("tfg.tooltip.machine.parallel"))
			.appearanceBlock(TFGBlocks_Casings.IRON_DESH_CASING)
			.workableCasingModel(TFGCore.id("block/casings/machine_casing_iron_desh"), GTCEu.id("block/multiblock/hpca"))
			.pattern(definition -> MultiblockPatternBuilder.start()
					.slice("             A       A             ", "             A       A             ", "             A       A             ", "             S       S             ", "             S       S             ", "             S       S             ", "             CCCCCCCCC             ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("           A           A           ", "           A           A           ", "           A           A           ", "           S           S           ", "           S           S           ", "           S           S           ", "          CC           CC          ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("              A     A              ", "              A     A              ", "              S     S              ", "              S     S              ", "              S     S              ", "              CCCCCCC              ", "        CCC             CCC        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("        A   A         A   A        ", "        A   A         A   A        ", "        A   S         S   A        ", "        S   S         S   S        ", "        S   S         S   S        ", "        S CCC         CCC S        ", "        C                 C        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("      A A     S     S     A A      ", "      A A     S     S     A A      ", "      A S     S     S     S A      ", "      S S     S     S     S S      ", "      S S     CCCCCCC     S S      ", "      S CCC             CCC S      ", "     CC                     CC     ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("       A    S         S    A       ", "       A    S         S    A       ", "       S    S         S    S       ", "       S    S         S    S       ", "       S  CCC         CCC  S       ", "       C                   C       ", "    CC                       CC    ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("    A         S     S         A    ", "    A         S     S         A    ", "    A         S     S         A    ", "    S         CCCCCCC         S    ", "    S    CC             CC    S    ", "    S CC                   CC S    ", "    C                         C    ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("     A   S  S         S  S   A     ", "     A   S  S         S  S   A     ", "     S   S  S         S  S   S     ", "     S   S CC         CC S   S     ", "     S   C               C   S     ", "     CC                     CC     ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("   AA          S   S          AA   ", "   AA          S   S          AA   ", "   AS          CCCCC          SA   ", "   SS     C             C     SS   ", "   SS                         SS   ", "   SC                         CS   ", "  CC                           CC  ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("       S     S       S     S       ", "       S     S       S     S       ", "       S    CC       CC    S       ", "       S CC             CC S       ", "      CC                   CC      ", "    C                         C    ", "  C                             C  ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("               S   S               ", "               CCCCC               ", "           CC         CC           ", "        CC               CC        ", "     CC                     CC     ", "   CC                         CC   ", " CC                             CC ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice(" A           S       S           A ", " A          CC       CC          A ", " A        C             C        A ", " S     C                   C     S ", " S   C                       C   S ", " S C                           C S ", " C                               C ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("   A S S        CCC        S S A   ", "   A S S   CC         CC   S S A   ", "   S S S CC             CC S S S   ", "   S S C                   C S S   ", "   S C                       C S   ", "   C                           C   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("A        S S CC     CC S S        A", "A        S C           C S        A", "A        C               C        A", "S                                 S", "S                                 S", "S                                 S", "C                                 C", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("  A S S      C       C      S S A  ", "  A S S                     S S A  ", "  S S S                     S S S  ", "  S S C                     C S S  ", "  S C                         C S  ", "  C                             C  ", "C                                 C", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("        S S             S S        ", "        S C             C S        ", "        C                 C        ", "      C                     C      ", "    C                         C    ", "  C                             C  ", "C                                 C", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("            C   III   C            ", "          C     B B     C          ", "        C       B B       C        ", "      C         B B         C      ", "    C           B B           C    ", "  C             B B             C  ", "C               B B               C", "                B B                ", "                B B                ", "                B B                ", "                DDD                ", "                EEE                ", "                EEE                ", "                EEE                ")
					.slice("            C   IFI   C            ", "          C      I      C          ", "        C        I        C        ", "      C          I          C      ", "    C            I            C    ", "  C              I              C  ", "C                I                C", "                 I                 ", "                 I                 ", "                 I                 ", "                DFD                ", "                EFE                ", "                EGE                ", "                EEE                ")
					.slice("            C   IHI   C            ", "          C     B B     C          ", "        C       B B       C        ", "      C         B B         C      ", "    C           B B           C    ", "  C             B B             C  ", "C               B B               C", "                B B                ", "                B B                ", "                B B                ", "                DDD                ", "                EEE                ", "                EEE                ", "                EEE                ")
					.slice("        S S             S S        ", "        S C             C S        ", "        C                 C        ", "      C                     C      ", "    C                         C    ", "  C                             C  ", "C                                 C", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("  A S S      C       C      S S A  ", "  A S S                     S S A  ", "  S S S                     S S S  ", "  S S C                     C S S  ", "  S C                         C S  ", "  C                             C  ", "C                                 C", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("A        S S CC     CC S S        A", "A        S C           C S        A", "A        C               C        A", "S                                 S", "S                                 S", "S                                 S", "C                                 C", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("   A S S        CCC        S S A   ", "   A S S   CC         CC   S S A   ", "   S S S CC             CC S S S   ", "   S S C                   C S S   ", "   S C                       C S   ", "   C                           C   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice(" A           S       S           A ", " A          CC       CC          A ", " A        C             C        A ", " S     C                   C     S ", " S   C                       C   S ", " S C                           C S ", " C                               C ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("               S   S               ", "               CCCCC               ", "           CC         CC           ", "        CC               CC        ", "     CC                     CC     ", "   CC                         CC   ", " CC                             CC ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("       S     S       S     S       ", "       S     S       S     S       ", "       S    CC       CC    S       ", "       S CC             CC S       ", "      CC                   CC      ", "    C                         C    ", "  C                             C  ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("   AA          S   S          AA   ", "   AA          S   S          AA   ", "   AS          CCCCC          SA   ", "   SS     C             C     SS   ", "   SS                         SS   ", "   SC                         CS   ", "  CC                           CC  ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("     A   S  S         S  S   A     ", "     A   S  S         S  S   A     ", "     S   S  S         S  S   S     ", "     S   S CC         CC S   S     ", "     S   C               C   S     ", "     CC                     CC     ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("    A         S     S         A    ", "    A         S     S         A    ", "    A         S     S         A    ", "    S         CCCCCCC         S    ", "    S    CC             CC    S    ", "    S CC                   CC S    ", "    C                         C    ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("       A    S         S    A       ", "       A    S         S    A       ", "       S    S         S    S       ", "       S    S         S    S       ", "       S  CCC         CCC  S       ", "       C                   C       ", "    CC                       CC    ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("      A A     S     S     A A      ", "      A A     S     S     A A      ", "      A S     S     S     S A      ", "      S S     S     S     S S      ", "      S S     CCCCCCC     S S      ", "      S CCC             CCC S      ", "     CC                     CC     ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("        A   A         A   A        ", "        A   A         A   A        ", "        A   S         S   A        ", "        S   S         S   S        ", "        S   S         S   S        ", "        S CCC         CCC S        ", "        C                 C        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("              A     A              ", "              A     A              ", "              S     S              ", "              S     S              ", "              S     S              ", "              CCCCCCC              ", "        CCC             CCC        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("           A           A           ", "           A           A           ", "           A           A           ", "           S           S           ", "           S           S           ", "           S           S           ", "          CC           CC          ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.slice("             A       A             ", "             A       A             ", "             A       A             ", "             S       S             ", "             S       S             ", "             S       S             ", "             CCCCCCCCC             ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ")
					.where('A', blockTag(TagKey.create(Registries.BLOCK, TFGCore.id("gtceu_concrete_blocks"))))
					.where('B', frames(GTMaterials.RhodiumPlatedPalladium))
					.where('S', frames(GTMaterials.StainlessSteel))
					.where('C', blocks(TFGBlocks_Casings.RED_SOLAR_PANEL_CASING.get()))
					.where('D', blocks(ModBlocks.IRON_PLATEBLOCK.get()))
					.where('E', blocks(AEBlocks.QUARTZ_GLASS.block()))
					.where('F', blocks(TFGBlocks_Casings.IRON_DESH_CASING.get()))
					.where('G', blocks(TFGBlocks_Casings.REFLECTOR_BLOCK.get()))
					.where('H', controller(definition))
					.where('I', blocks(TFGBlocks_Casings.IRON_DESH_CASING.get())
							.and(autoAbilities(true, false, true)))
					.where(' ', any())
					.build())
			.register();

    public static final MultiblockMachineDefinition GEYSER_HARVESTER_MK1 = REGISTRATE
            .multiblock("geyser_harvester_mk1", GeyserHarvesterMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
            .recipeType(TFGTRecipeTypes.GEYSER_HARVESTER_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_PERFECT_SUBTICK)
            .appearanceBlock(TFGBlocks_Casings.PTFE_CALORITE_CASING)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.geyser_harvester_1"),
                    Component.translatable("tfg.tooltip.machine.geyser_harvester_2"),
                    Component.translatable("tfg.tooltip.machine.geyser_harvester_3"))
            .workableCasingModel(
                    TFGCore.id("block/casings/ptfe_calorite_casing"),
                    GTCEu.id("block/generators/naquadah_reactor_fluid"))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
                    .slice("BBAAABB", "A     A", "A     A", "A     A", "ABAAABA", "       ", "       ", "       ", "       ", "       ", "       ", "       ")
                    .slice("BCAAACB", "  FXF  ", "  FAF  ", "  FAF  ", "BBBBBBB", " A   A ", " A   A ", " A   A ", " AAAAA ", "       ", "       ", "       ")
                    .slice("AA   AA", " FEEEF ", " F###F ", " F###F ", "ABCDCBA", "  CDC  ", "  CDC  ", "  CDC  ", " AADAA ", "  ADA  ", "  AAA  ", "       ")
                    .slice("AA   AA", " FEGEF ", " A#C#A ", " A#C#A ", "ABDCDBA", "  DCD  ", "  DCD  ", "  DCD  ", " ADCDA ", "  DCD  ", "  ACA  ", "   C   ")
                    .slice("AA   AA", " FEEEF ", " F###F ", " F###F ", "ABCDCBA", "  CDC  ", "  CDC  ", "  CDC  ", " AADAA ", "  ADA  ", "  AAA  ", "       ")
                    .slice("BCAAACB", "  FFF  ", "  FAF  ", "  FAF  ", "BBBBBBB", " A   A ", " A   A ", " A   A ", " AAAAA ", "       ", "       ", "       ")
                    .slice("BBAAABB", "A     A", "A     A", "A     A", "ABAAABA", "       ", "       ", "       ", "       ", "       ", "       ", "       ")
                    .where(' ', any())
                    .where('#', air())
                    .where('A', frames(TFGHelpers.getMaterial("calorite")))
                    .where('B', blocks(TFGBlocks_Casings.PTFE_CALORITE_CASING.get()))
                    .where('C', blocks(ModBlocks.GLOWING_CALORITE_PILLAR.get()))
                    .where('D', blocks(TFGBlocks_Casings.DESH_CALORITE_CASING.get()))
                    .where('E', blocks(ModBlocks.CALORITE_PLATEBLOCK.get()))
                    .where('F', blocks(TFGBlocks_Casings.PTFE_CALORITE_CASING.get()).setMinGlobalLimited(10)
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, false)))
                    .where('G', abilities(TFGPartAbility.GEYSER_INPUT).setExactLimit(1).setPreviewCount(1))
                    .where('X', controller(definition))
                    .build())
            .register();

    // spotless:on
}
