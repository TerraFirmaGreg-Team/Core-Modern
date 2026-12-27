package su.terrafirmagreg.core.common.data.tfgt;

import static com.gregtechceu.gtceu.api.capability.recipe.IO.OUT;
import static com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties.*;
import static com.gregtechceu.gtceu.common.data.models.GTMachineModels.*;
import static com.gregtechceu.gtceu.common.data.models.GTMachineModels.createTieredHullMachineModel;
import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.MetaMachineBlock;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.SimpleTieredMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.registry.registrate.MachineBuilder;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderHelper;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.machines.GTMachineUtils;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import com.gregtechceu.gtceu.common.data.models.GTModels;
import com.gregtechceu.gtceu.common.item.QuantumTankMachineItem;
import com.gregtechceu.gtceu.common.machine.multiblock.part.EnergyHatchPartMachine;
import com.gregtechceu.gtceu.common.machine.storage.QuantumChestMachine;
import com.gregtechceu.gtceu.common.machine.storage.QuantumTankMachine;
import com.gregtechceu.gtceu.data.model.builder.MachineModelBuilder;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.client.model.generators.BlockModelBuilder;
import net.minecraftforge.client.model.generators.BlockModelProvider;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.fluids.FluidType;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.tfgt.interdim_logistics.machine.InterplanetaryLogisticsMonitorMachine;
import su.terrafirmagreg.core.common.tfgt.machine.TFGMachineInstanceFactories;
import su.terrafirmagreg.core.common.tfgt.machine.electric.*;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.part.*;

@SuppressWarnings("unused")
public class TFGMachines {

    public static void init() {
    }

    // Left here for future reference, but remember that steam machines can't handle fluids

    //	public static final MachineDefinition STEAM_AQUEOUS_ACCUMULATOR =
    //		registerSteamMachine("aqueous_accumulator",
    //			SimpleSteamMachine::new, (pressure, builder) -> builder
    //				.rotationState(RotationState.ALL)
    //				.recipeType(TFGRecipeTypes.AQUEOUS_ACCUMULATOR_RECIPES)
    //				.recipeModifier(SimpleSteamMachine::recipeModifier)
    //				.renderer(() -> new WorkableSteamMachineRenderer(pressure, GTCEu.id("block/machines/aqueous_accumulator")))
    //				.register());

    public static final MachineDefinition BISMUTH_BRONZE_CRATE = GTMachineUtils.registerCrate(REGISTRATE, GTMaterials.BismuthBronze,
            54, 9, "Bismuth Bronze Crate");
    public static final MachineDefinition BLACK_BRONZE_CRATE = GTMachineUtils.registerCrate(REGISTRATE, GTMaterials.BlackBronze, 54,
            9, "Black Bronze Crate");
    public static final MachineDefinition BISMUTH_BRONZE_DRUM = GTMachineUtils.registerDrum(REGISTRATE, GTMaterials.BismuthBronze,
            32000, "Bismuth Bronze Drum");
    public static final MachineDefinition BLACK_BRONZE_DRUM = GTMachineUtils.registerDrum(REGISTRATE, GTMaterials.BlackBronze,
            32000, "Black Bronze Drum");

    public static final MachineDefinition[] FOOD_PROCESSOR = GTMachineUtils.registerTieredMachines(REGISTRATE, "food_processor",
            TFGMachineInstanceFactories.SIMPLE_FOOD_PROCESSOR, (tier, builder) -> builder
                    .langValue("%s Food Processor %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .recipeType(TFGTRecipeTypes.FOOD_PROCESSOR_RECIPES)
                    .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT)
                    .workableTieredHullModel(TFGCore.id("block/machines/food_processor"))
                    .tooltips(GTMachineUtils.workableTiered(tier, GTValues.V[tier], GTValues.V[tier] * 64,
                            TFGTRecipeTypes.FOOD_PROCESSOR_RECIPES, GTMachineUtils.defaultTankSizeFunction.apply(tier),
                            true))
                    .register(),
            GTMachineUtils.ELECTRIC_TIERS);

    public static final MachineDefinition[] FOOD_OVEN = GTMachineUtils.registerTieredMachines(REGISTRATE, "food_oven",
            TFGMachineInstanceFactories.SIMPLE_FOOD_PROCESSOR, (tier, builder) -> builder
                    .langValue("%s Electric Oven %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .recipeType(TFGTRecipeTypes.FOOD_OVEN_RECIPES)
                    .recipeModifier(GTRecipeModifiers.OC_NON_PERFECT)
                    .workableTieredHullModel(TFGCore.id("block/machines/food_oven"))
                    .tooltips(GTMachineUtils.workableTiered(tier, GTValues.V[tier], GTValues.V[tier] * 64,
                            TFGTRecipeTypes.FOOD_PROCESSOR_RECIPES, GTMachineUtils.defaultTankSizeFunction.apply(tier),
                            true))
                    .register(),
            GTMachineUtils.ELECTRIC_TIERS);

    public static final MachineDefinition[] FOOD_REFRIGERATOR = GTMachineUtils.registerTieredMachines(REGISTRATE, "food_refrigerator",
            FoodRefrigeratorMachine::new, (tier, builder) -> builder
                    .langValue("%s Refrigerator %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .tooltips(
                            Component.translatable("gtceu.universal.tooltip.voltage_in",
                                    FormattingUtil.formatNumbers(GTValues.V[tier]), GTValues.VNF[tier]),
                            Component.translatable("gtceu.universal.tooltip.energy_storage_capacity",
                                    FormattingUtil.formatNumbers(GTValues.V[tier] * 64)),
                            Component.translatable("gtceu.universal.tooltip.item_storage_capacity",
                                    FoodRefrigeratorMachine.INVENTORY_SIZE(tier)))
                    .tooltips(Component.translatable("tfg.machine.food_refrigerator_power_usage",
                            FormattingUtil.formatNumbers(GTValues.VA[GTValues.LV] * (FoodRefrigeratorMachine.INVENTORY_SIZE(tier) / 9))))
                    .workableTieredHullModel(TFGCore.id("block/machines/food_refrigerator"))
                    .register(),
            GTValues.tiersBetween(GTValues.MV, GTValues.IV));

    public static final MachineDefinition[] WIRELESS_CHARGER = GTMachineUtils.registerTieredMachines(REGISTRATE, "wireless_charger",
            WirelessChargerMachine::new, (tier, builder) -> builder
                    .langValue("%s Wireless Charger %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .tooltips(
                            Component.translatable("gtceu.universal.tooltip.voltage_in",
                                    FormattingUtil.formatNumbers(GTValues.V[tier]), GTValues.VNF[tier]),
                            Component.translatable("gtceu.universal.tooltip.energy_storage_capacity",
                                    FormattingUtil.formatNumbers(GTValues.V[tier] * 64)),
                            Component.translatable("tfg.tooltip.machine.wireless_charger.short_range",
                                    FormattingUtil.formatNumbers(WirelessChargerMachine.shortRangeFor(tier))),
                            Component.translatable("tfg.tooltip.machine.wireless_charger.long_range",
                                    FormattingUtil.formatNumbers(WirelessChargerMachine.longRangeFor(tier))),
                            Component.translatable("tfg.tooltip.machine.wireless_charger.usage"))
                    .workableTieredHullModel(TFGCore.id("block/machines/wireless_charger"))
                    .register(),
            GTValues.tiersBetween(GTValues.HV, GTValues.UHV));

    public static final MachineDefinition[] AQUEOUS_ACCUMULATOR = GTMachineUtils.registerTieredMachines(REGISTRATE, "aqueous_accumulator",
            TFGMachineInstanceFactories.AQUEOUS_ACCUMULATOR, (tier, builder) -> builder
                    .langValue("%s Aqueous Accumulator %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .recipeType(TFGTRecipeTypes.AQUEOUS_ACCUMULATOR_RECIPES)
                    .recipeModifier(GTRecipeModifiers.OC_NON_PERFECT)
                    .workableTieredHullModel(TFGCore.id("block/machines/aqueous_accumulator"))
                    .tooltips(GTMachineUtils.workableTiered(tier, GTValues.V[tier], GTValues.V[tier] * 64,
                            TFGTRecipeTypes.AQUEOUS_ACCUMULATOR_RECIPES,
                            GTMachineUtils.defaultTankSizeFunction.apply(tier), true))
                    .tooltips(GTMachineUtils.explosion())
                    .register(),
            GTMachineUtils.ELECTRIC_TIERS);

    public static final MachineDefinition[] GAS_PRESSURIZER = GTMachineUtils.registerTieredMachines(REGISTRATE, "gas_pressurizer",
            SimpleTieredMachine::new, (tier, builder) -> builder
                    .langValue("%s Gas Pressurizer %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .recipeType(TFGTRecipeTypes.GAS_PRESSURIZER_RECIPES)
                    .recipeModifier(GTRecipeModifiers.OC_NON_PERFECT)
                    .workableTieredHullModel(TFGCore.id("block/machines/gas_pressurizer"))
                    .tooltips(GTMachineUtils.workableTiered(tier, GTValues.V[tier], GTValues.V[tier] * 64,
                            TFGTRecipeTypes.GAS_PRESSURIZER_RECIPES, GTMachineUtils.defaultTankSizeFunction.apply(tier),
                            true))
                    .register(),
            GTMachineUtils.ELECTRIC_TIERS);

    public static final MachineDefinition[] RAILGUN_ITEM_LOADER_IN = GTMachineUtils.registerTieredMachines(REGISTRATE, "railgun_item_loader_in",
            (holder, tier) -> new RailgunItemBusMachine(holder, tier, IO.IN),
            (tier, builder) -> builder
                    .langValue(
                            "%s Interplanetary Railgun Loader %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.ALL)
                    .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                    .colorOverlayTieredHullModel(GTCEu.id("block/overlay/machine/overlay_pipe_in_emissive"), null,
                            GTCEu.id("block/overlay/machine/" + GTMachineModels.OVERLAY_ITEM_HATCH_INPUT))
                    .tooltips(Component.translatable("gtceu.machine.item_bus.import.tooltip"),
                            Component.translatable("gtceu.universal.tooltip.item_storage_capacity",
                                    (1 + Math.min(9, tier)) * (1 + Math.min(9, tier))))
                    .allowCoverOnFront(true)
                    .register(),
            GTMachineUtils.ALL_TIERS);

    public static final MachineDefinition[] RAILGUN_ITEM_LOADER_OUT = GTMachineUtils.registerTieredMachines(REGISTRATE, "railgun_item_loader_out",
            (holder, tier) -> new RailgunItemBusMachine(holder, tier, IO.OUT),
            (tier, builder) -> builder
                    .langValue(
                            "%s Interplanetary Railgun Unloader %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                    .rotationState(RotationState.ALL)
                    .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                    .colorOverlayTieredHullModel(GTCEu.id("block/overlay/machine/overlay_pipe_out_emissive"), null,
                            GTCEu.id("block/overlay/machine/" + OVERLAY_ITEM_HATCH_OUTPUT))
                    .tooltips(Component.translatable("gtceu.machine.item_bus.export.tooltip"),
                            Component.translatable("gtceu.universal.tooltip.item_storage_capacity",
                                    (1 + Math.min(9, tier)) * (1 + Math.min(9, tier))))
                    .allowCoverOnFront(true)
                    .register(),
            GTMachineUtils.ALL_TIERS);

    public static final MachineDefinition SINGLE_ITEMSTACK_BUS = REGISTRATE
            .machine("single_itemstack_bus", SingleItemstackBus::new)
            .rotationState(RotationState.ALL)
            .workableCasingModel(TFGCore.id("block/casings/machine_casing_bioculture"),
                    TFGCore.id("block/machines/single_itemstack_bus"))
            .modelProperty(GTMachineModelProperties.IS_FORMED, false)
            .tooltips(Component.translatable("gtceu.machine.item_bus.import.tooltip"),
                    Component.translatable("tfg.tooltip.single_itemstack_bus.0"),
                    Component.translatable("tfg.tooltip.single_itemstack_bus.1"))
            .register();

    public static final MachineDefinition RAILGUN_AMMO_LOADER = REGISTRATE
            .machine("railgun_ammo_loader", TFGMachineInstanceFactories.RAILGUN_AMMO_LOADER)
            .tier(GTValues.ULV)
            .colorOverlayTieredHullModel(GTCEu.id("block/overlay/machine/overlay_pipe_in_emissive"), null,
                    GTCEu.id("block/overlay/machine/" + GTMachineModels.OVERLAY_ITEM_HATCH_INPUT))
            .modelProperty(GTMachineModelProperties.IS_FORMED, false)
            .register();

    public static final MachineDefinition INTERPLANETARY_LOGISTICS_MONITOR = REGISTRATE
            .machine("interplanetary_logistics_monitor", InterplanetaryLogisticsMonitorMachine::new)
            .model((ctx, prov, builder) -> {
                BlockModelBuilder model = prov.models().nested()
                        .parent(prov.models().getExistingFile(TFGCore.id("block/machines/monitor")))
                        .texture("all", TFGCore.id("block/casings/machine_casing_inert_ptfe"))
                        .texture("overlay_front", TFGCore.id("block/machines/interplanetary_logistics_monitor/overlay_front"))
                        .texture("overlay_front_active_emissive", TFGCore.id("block/machines/interplanetary_logistics_monitor/overlay_front_active_emissive"));

                builder.forAllStates($ -> ConfiguredModel.builder().modelFile(model).build());
            })
            .rotationState(RotationState.NON_Y_AXIS)
            .register();

    // LV super chest is 1M, which is already crazy.
    // 10K is about as much as three steel crates holding items that stack to 64
    public static final MachineDefinition ULV_SUPER_CHEST = REGISTRATE.machine("ulv_super_chest",
            (holder) -> new QuantumChestMachine(holder, GTValues.ULV, 10_000))
            .langValue("ULV Super Chest")
            .blockProp(BlockBehaviour.Properties::dynamicShape)
            .rotationState(RotationState.ALL)
            .allowExtendedFacing(true)
            .model(createTieredHullMachineModel(GTCEu.id("block/machine/template/quantum/quantum_chest"))
                    .andThen(b -> b.addDynamicRenderer(DynamicRenderHelper::createQuantumChestRender)))
            .hasBER(true)
            .tooltipBuilder(GTMachineUtils.CHEST_TOOLTIPS)
            .tooltips(Component.translatable("gtceu.machine.quantum_chest.tooltip"),
                    Component.translatable("gtceu.universal.tooltip.item_storage_total",
                            FormattingUtil.formatNumbers(10_000)))
            .tier(GTValues.ULV)
            .register();

    // LV super tank is 4K, same as a bronze multiblock tank, so this being the same as the wood one feels appropriate
    public static final MachineDefinition ULV_SUPER_TANK = createULVTank();

    private static MachineDefinition createULVTank() {
        long maxAmount = 1000 * FluidType.BUCKET_VOLUME;
        var definition = REGISTRATE.machine("ulv_super_tank",
                MachineDefinition::new, MetaMachineBlock::new, QuantumTankMachineItem::new,
                (info) -> new QuantumTankMachine(info, GTValues.ULV, maxAmount))
                .langValue("ULV Super Tank")
                .blockProp(BlockBehaviour.Properties::dynamicShape)
                .rotationState(RotationState.ALL)
                .allowExtendedFacing(true)
                .model(createTieredHullMachineModel(GTCEu.id("block/machine/template/quantum/quantum_tank"))
                        .andThen(b -> b.addDynamicRenderer(DynamicRenderHelper::createQuantumTankRender)))
                .hasBER(true)
                .tooltipBuilder(GTMachineUtils.TANK_TOOLTIPS)
                .tooltips(Component.translatable("gtceu.machine.quantum_tank.tooltip"),
                        Component.translatable("gtceu.universal.tooltip.fluid_storage_capacity",
                                FormattingUtil.formatNumbers(maxAmount)))
                .tier(GTValues.ULV)
                .register();

        QuantumTankMachine.TANK_CAPACITY.put(definition, maxAmount);
        return definition;
    }

    public static final BlockEntry<Block> HERMETIC_CASING_ULV = REGISTRATE.block("ulv_hermetic_casing", Block::new)
            .lang("Basic Hermetic Casing")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.isValidSpawn((state, level, pos, end) -> false))
            .addLayer(() -> RenderType::cutoutMipped)
            .blockstate(GTModels.createHermeticCasingModel("ulv"))
            .tag(CustomTags.MINEABLE_WITH_CONFIG_VALID_PICKAXE_WRENCH)
            .item(BlockItem::new)
            .build()
            .register();

    // Needed so you can get the full 2A of EV out of the large solar array mk1 while in HV.
    public static final MachineDefinition HV_ENERGY_OUTPUT_HATCH_4A = REGISTRATE.machine("hv_energy_output_hatch_4a",
            (holder) -> new EnergyHatchPartMachine(holder, GTValues.HV, OUT, 4))
            .langValue(GTValues.VNF[GTValues.HV] + " 4A Dynamo Hatch")
            .rotationState(RotationState.ALL)
            .abilities(PartAbility.OUTPUT_ENERGY)
            .modelProperty(IS_FORMED, false)
            .tooltips(Component.translatable("gtceu.universal.tooltip.voltage_out",
                    FormattingUtil.formatNumbers(GTValues.V[GTValues.HV]), GTValues.VNF[GTValues.HV]),
                    Component.translatable("gtceu.universal.tooltip.amperage_out", 4),
                    Component.translatable("gtceu.universal.tooltip.energy_storage_capacity",
                            FormattingUtil
                                    .formatNumbers(EnergyHatchPartMachine.getHatchEnergyCapacity(GTValues.HV, 4))),
                    Component.translatable("gtceu.machine.energy_hatch.output_hi_amp.tooltip"))
            .overlayTieredHullModel(GTCEu.id("block/machine/part/energy_output_hatch_4a"))
            .tier(GTValues.HV)
            .register();

    public static final MachineDefinition HV_ENERGY_OUTPUT_HATCH_16A = REGISTRATE.machine("hv_energy_output_hatch_16a",
            (holder) -> new EnergyHatchPartMachine(holder, GTValues.HV, OUT, 16))
            .langValue(GTValues.VNF[GTValues.HV] + " 16A Dynamo Hatch")
            .rotationState(RotationState.ALL)
            .abilities(PartAbility.OUTPUT_ENERGY)
            .modelProperty(IS_FORMED, false)
            .tooltips(Component.translatable("gtceu.universal.tooltip.voltage_out",
                    FormattingUtil.formatNumbers(GTValues.V[GTValues.HV]), GTValues.VNF[GTValues.HV]),
                    Component.translatable("gtceu.universal.tooltip.amperage_out", 16),
                    Component.translatable("gtceu.universal.tooltip.energy_storage_capacity",
                            FormattingUtil
                                    .formatNumbers(EnergyHatchPartMachine.getHatchEnergyCapacity(GTValues.HV, 16))),
                    Component.translatable("gtceu.machine.energy_hatch.output_hi_amp.tooltip"))
            .overlayTieredHullModel(GTCEu.id("block/machine/part/energy_output_hatch_16a"))
            .tier(GTValues.HV)
            .register();

    public static final MachineDefinition[] SMR_FLUID_IMPORT_HATCH = registerSMRFluidImportHatch(
            "smr_fluid_import_hatch",
            "SMR Fluid Import Hatch",
            new int[] { GTValues.UV },
            TFGPartAbility.SMR_FLUID_INPUT);

    private static MachineDefinition[] registerSMRFluidImportHatch(
            String name,
            String displayName,
            int[] tiers,
            PartAbility... abilities) {
        return GTMachineUtils.registerTieredMachines(
                REGISTRATE,
                name,
                SMRFluidImportHatchPartMachine::new,
                (tier, builder) -> builder
                        .langValue(GTValues.VNF[tier] + " " + displayName)
                        .rotationState(RotationState.ALL)
                        .abilities(abilities)
                        .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                        .colorOverlayTieredHullModel(GTCEu.id("block/overlay/machine/overlay_pipe_in_emissive"), null,
                                GTCEu.id("block/overlay/machine/" + OVERLAY_FLUID_HATCH_INPUT))
                        .tooltips(
                                Component.translatable("gtceu.machine.fluid_hatch.import.tooltip"),
                                Component.translatable(
                                        "gtceu.universal.tooltip.fluid_storage_capacity",
                                        FormattingUtil.formatNumbers(
                                                SMRFluidImportHatchPartMachine.BASE_CAPACITY
                                                        * (1 << Math.min(6, tier)))))
                        .allowCoverOnFront(true)
                        .register(),
                tiers);

    }

    public static final MachineDefinition[] STEAM_FLUID_IMPORT_HATCH = registerSteamFluidHatch(
            "steam_fluid_import_hatch",
            "Steam Import Hatch",
            IO.IN,
            new int[] { GTValues.HV, GTValues.EV, GTValues.IV, GTValues.LuV, GTValues.ZPM, GTValues.UV },
            TFGPartAbility.STEAM_FLUID_INPUT);

    public static final MachineDefinition[] STEAM_FLUID_EXPORT_HATCH = registerSteamFluidHatch(
            "steam_fluid_export_hatch",
            "Steam Export Hatch",
            IO.OUT,
            new int[] { GTValues.HV, GTValues.EV, GTValues.IV, GTValues.LuV, GTValues.ZPM, GTValues.UV },
            TFGPartAbility.STEAM_FLUID_OUTPUT);

    private static MachineDefinition[] registerSteamFluidHatch(
            String name,
            String displayName,
            IO io,
            int[] tiers,
            PartAbility... abilities) {
        boolean isOutput = io == IO.OUT;
        return GTMachineUtils.registerTieredMachines(
                REGISTRATE,
                name,
                (info, tier) -> new SteamFluidHatchPartMachine(info, tier, io),
                (tier, builder) -> builder
                        .langValue(GTValues.VNF[tier] + " " + displayName)
                        .rotationState(RotationState.ALL)
                        .abilities(abilities)
                        .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                        .colorOverlayTieredHullModel(
                                GTCEu.id(isOutput ? "block/overlay/machine/overlay_pipe_out_emissive"
                                        : "block/overlay/machine/overlay_pipe_in_emissive"),
                                null,
                                GTCEu.id("block/overlay/machine/"
                                        + (isOutput ? OVERLAY_FLUID_HATCH_OUTPUT : OVERLAY_FLUID_HATCH_INPUT)))
                        .tooltips(
                                Component.translatable(isOutput ? "gtceu.machine.fluid_hatch.export.tooltip"
                                        : "gtceu.machine.fluid_hatch.import.tooltip"),
                                Component.translatable("tfg.tooltip.machine.steam_fluid_hatch"),
                                Component.translatable(
                                        "gtceu.universal.tooltip.fluid_storage_capacity",
                                        FormattingUtil.formatNumbers(SteamFluidHatchPartMachine.getCapacityForTier(tier))))
                        .allowCoverOnFront(true)
                        .register(),
                tiers);
    }

    public static final MachineDefinition ME_ASSEMBLER_REDSTONE_PORT = REGISTRATE
            .machine("me_assembler_redstone_port", MEAssemblerRedstonePort::new)
            .rotationState(RotationState.ALL)
            .tier(GTValues.HV)
            .abilities(TFGPartAbility.ME_REDSTONE_PORT)
            .workableCasingModel(
                    TFGCore.id("block/casings/machine_casing_ptfe_black"),
                    TFGCore.id("block/machines/redstone_port"))
            .modelProperty(GTMachineModelProperties.IS_FORMED, false)
            .register();

    public static final MachineDefinition ROTOR_VENT = REGISTRATE
            .machine("rotor_vent", holder -> new RotorVentPartMachine(holder, GTValues.MV))
            .rotationState(RotationState.ALL)
            .modelProperty(IS_FORMED, false)
            .modelProperty(HAS_ROTOR, false)
            .modelProperty(IS_ROTOR_SPINNING, false)
            .modelProperty(IS_EMISSIVE_ROTOR, false)
            .model(createHeatPumpVentModel())
            .tooltips(Component.translatable("tfg.tooltip.machine.rotor_vent"))
            .tooltips(Component.translatable("gtceu.part_sharing.disabled"))
            .register();

    public static MachineBuilder.ModelInitializer createHeatPumpVentModel() {
        return (ctx, prov, builder) -> {
            BlockModelProvider models = prov.models();

            // To change the texture of the Rotor Holder
            var blockModel = models.nested()
                    .parent(models.getExistingFile(ROTOR_HOLDER_BLOCK));
            tieredHullTextures(blockModel, GTValues.MV);

            builder.part(blockModel).end();
            builder.part(ROTOR_HOLDER_OVERLAY).condition(IS_FORMED, true).end();

            rotorState(builder, models, ROTOR_HOLDER_ROTOR_IDLE, false, false);
            rotorState(builder, models, ROTOR_HOLDER_ROTOR_IDLE.withSuffix(EMISSIVE_SUFFIX), false, true);
            rotorState(builder, models, ROTOR_HOLDER_ROTOR_SPINNING, true, false);
            rotorState(builder, models, ROTOR_HOLDER_ROTOR_SPINNING.withSuffix(EMISSIVE_SUFFIX), true, true);

            builder.addReplaceableTextures("bottom", "top", "side");
        };
    }

    public static final MachineDefinition[] BATTERY_DYNAMO_HATCH = GTMachineUtils.registerTieredMachines(REGISTRATE,
            "battery_dynamo_hatch",
            (holder, tier) -> new BatteryDynamoHatchPartMachine(holder, tier, 4),
            (tier, builder) -> builder
                    .langValue(GTValues.VNF[tier] + " Battery Dynamo Hatch")
                    .rotationState(RotationState.ALL)
                    .abilities(PartAbility.OUTPUT_ENERGY, TFGPartAbility.BATTERY_DYNAMO)
                    .modelProperty(IS_FORMED, false)
                    .tooltips(Component.translatable("gtceu.universal.tooltip.voltage_out",
                            FormattingUtil.formatNumbers(GTValues.V[tier]), GTValues.VNF[tier]),
                            Component.translatable("gtceu.universal.tooltip.amperage_out_till", 4),
                            Component.translatable("tfg.machine.battery_dynamo_hatch.tooltip", 4,
                                    GTValues.VNF[tier]),
                            Component.translatable("gtceu.machine.energy_hatch.output_hi_amp.tooltip"))
                    // Model is copied from the 4x Battery Buffer with a change of texture for the io_emissive
                    .model((ctx, prov, b) -> {
                        BlockModelBuilder model = prov.models().nested()
                                .parent(prov.models().getExistingFile(TRANSFORMER_LIKE))
                                .texture("overlay_in_io", GTCEu.id("block/overlay/machine/overlay_energy_4a_out"))
                                .texture("overlay_in_tinted", GTCEu.id("block/overlay/machine/overlay_energy_4a_tinted"))
                                .texture("overlay_in_io_emissive",
                                        TFGCore.id("block/machines/battery_dynamo_hatch/overlay_battery_dynamo_emissive"))
                                .texture("overlay_out_io", GTCEu.id("block/void"))
                                .texture("overlay_out_io_emissive", GTCEu.id("block/void"));
                        tieredHullTextures(model, b.getOwner().getTier());
                        b.partialState().setModel(model);
                    })
                    .register(),
            GTValues.tiersBetween(GTValues.LV, GTValues.UV));

    public static final MachineDefinition[] GEYSER_INPUT_HATCH = GTMachineUtils.registerTieredMachines(REGISTRATE,
            "geyser_input_hatch",
            GeyserInputHatchPartMachine::new,
            (tier, builder) -> builder
                    .langValue(GTValues.VNF[tier] + " Geyser Input Hatch")
                    .rotationState(RotationState.ALL)
                    .abilities(TFGPartAbility.GEYSER_INPUT)
                    .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                    .colorOverlayTieredHullModel(GTCEu.id("block/overlay/machine/overlay_pipe_in_emissive"), null,
                            GTCEu.id("block/overlay/machine/" + OVERLAY_FLUID_HATCH_INPUT))
                    .tooltips(
                            Component.translatable("tfg.machine.geyser_input_hatch.tooltip"),
                            Component.translatable("gtceu.universal.tooltip.fluid_storage_capacity",
                                    FormattingUtil.formatNumbers(GeyserInputHatchPartMachine.getCapacityForTier(tier))),
                            Component.translatable("tfg.machine.geyser_input_hatch.intake",
                                    FormattingUtil.formatNumbers(GeyserInputHatchPartMachine.getIntakeForTier(tier))))
                    .register(),
            GTValues.tiersBetween(GTValues.IV, GTValues.UV));

    public static final MachineDefinition[] GEYSER_INTAKE_HATCH = GTMachineUtils.registerTieredMachines(REGISTRATE,
            "geyser_intake_hatch",
            GeyserIntakeHatchPartMachine::new,
            (tier, builder) -> builder
                    .langValue(GTValues.VNF[tier] + " Geyser Intake Hatch")
                    .rotationState(RotationState.ALL)
                    .abilities(TFGPartAbility.GEYSER_INTAKE)
                    .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                    .colorOverlayTieredHullModel(GTCEu.id("block/overlay/machine/overlay_pipe_in_emissive"), null,
                            GTCEu.id("block/overlay/machine/" + OVERLAY_FLUID_HATCH_INPUT))
                    .tooltips(
                            Component.translatable("tfg.machine.geyser_intake_hatch.tooltip"),
                            Component.translatable("tfg.machine.geyser_input_hatch.intake",
                                    FormattingUtil.formatNumbers(GeyserInputHatchPartMachine.getIntakeForTier(tier))))
                    .register(),
            GTValues.tiersBetween(GTValues.IV, GTValues.UV));

    // Copy directly from GTm
    private static void rotorState(MachineModelBuilder<BlockModelBuilder> builder, BlockModelProvider models,
            ResourceLocation model, boolean spinning, boolean emissive) {
        builder.partialState()
                .with(IS_FORMED, true)
                .with(HAS_ROTOR, true)
                .with(IS_ROTOR_SPINNING, spinning)
                .with(IS_EMISSIVE_ROTOR, emissive)
                .setModel(models.getExistingFile(model));
    }

}
