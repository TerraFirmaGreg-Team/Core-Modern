package su.terrafirmagreg.core.common.data.tfgt.multiblock;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.abilities;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.air;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.any;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.autoAbilities;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.blocks;
import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.CleanroomType;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.OverclockingLogic;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import com.gregtechceu.gtceu.common.machine.trait.CleanroomReceiverTrait;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Casings;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;
import su.terrafirmagreg.core.common.tfgt.machine.render.PartAppearanceRender;
import su.terrafirmagreg.core.common.tfgt.ui.TFGRecipeModifiers;

public class CircuitManufacturer {

    public static void init() {
        GTRecipeTypes.CIRCUIT_ASSEMBLER_RECIPES.getUiLayout().getRecipeUIModifiers().add(TFGRecipeModifiers.CIRCUIT_MANUFACTURER);
    }

    public static final MultiblockMachineDefinition CIRCUIT_MANUFACTURER = REGISTRATE
            .multiblock("circuit_manufacturer", WorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(GTRecipeTypes.CIRCUIT_ASSEMBLER_RECIPES)
            .recipeModifiers(CircuitManufacturer::recipeModifier, GTRecipeModifiers.BATCH_MODE)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.circuit_manufacturer_1"),
                    Component.translatable("tfg.tooltip.machine.circuit_manufacturer_2"),
                    Component.translatable("tfg.tooltip.machine.circuit_manufacturer_3"),
                    Component.translatable("tfg.tooltip.machine.one_energy_hatch"))
            .appearanceBlock(TFGBlocks_Casings.DESH_PTFE_CASING)
            .partAppearance(
                    (controller, part, side) -> isBlackPart(part) ? TFGBlocks_Casings.PTFE_BLACK_CASING.get().defaultBlockState() : TFGBlocks_Casings.DESH_PTFE_CASING.get().defaultBlockState())
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
            .model(GTMachineModels.createWorkableCasingMachineModel(
                    TFGCore.id("block/casings/machine_casing_desh_ptfe"),
                    GTCEu.id("block/multiblock/distillation_tower"))
                    .andThen(b -> b.addDynamicRenderer(PartAppearanceRender::makeRender)))
            .pattern(definition -> {
                var maintAndEnergy = abilities(PartAbility.MAINTENANCE).setExactLimit(1).setPreviewCount(1)
                        .and(abilities(PartAbility.INPUT_ENERGY).setExactLimit(1).setPreviewCount(1));

                return MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
                        .slice("    BBB", "    AXA", "    AAA", "       ")
                        .slice("BBBBBCB", "ADDAA#D", "ADDAACA", "AAAA   ")
                        .slice("BCCCCCB", "B#####D", "B##CCCA", "ACCC   ")
                        .slice("BBBBBBB", "ADDDDDA", "ADDAAAA", "AAAA   ")
                        .where(' ', any())
                        .where('#', air())
                        .where('A', blocks(TFGBlocks_Casings.PTFE_BLACK_CASING.get())
                                .and(maintAndEnergy))
                        .where('B', blocks(TFGBlocks_Casings.DESH_PTFE_CASING.get())
                                .and(autoAbilities(definition.getRecipeTypes(), false, false, true, true, true, true)))
                        .where('C', blocks(TFGBlocks_Casings.AE2_CASING.get()))
                        .where('D', blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                        .where('X', controller(definition))
                        .build();
            })
            .register();

    private static boolean isBlackPart(MultiblockPartMachine part) {
        Block block = part.getBlockState().getBlock();
        return PartAbility.MAINTENANCE.isApplicable(block) || PartAbility.INPUT_ENERGY.isApplicable(block);
    }

    public record GasTier(TagKey<Fluid> gas, int parallelPerAmp) {
    }

    public static final List<GasTier> GAS_TIERS = List.of(
            new GasTier(TFGTags.Fluids.CircuitGas1, 1),
            new GasTier(TFGTags.Fluids.CircuitGas2, 2),
            new GasTier(TFGTags.Fluids.CircuitGas3, 4));

    /**
     * If there isn't any gas, we use the normal OC_NON_PERFECT_SUBTICK
     * But if we have the right gas in the environment each Amp will be used to increase the amount of parallel
     */

    private static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        GasTier gasTier = getGasTier(machine);
        if (!(machine instanceof WorkableElectricMultiblockMachine multiblock) || gasTier == null)
            return GTRecipeModifiers.OC_NON_PERFECT_SUBTICK.getModifier(machine, recipe);

        if (RecipeHelper.getRecipeEUtTier(recipe) > multiblock.getTier())
            return ModifierFunction.cancel(Component.translatable("gtceu.recipe_modifier.insufficient_voltage"));

        var energy = multiblock.getEnergyContainer();
        long voltage = energy.getHighestInputVoltage();
        int amps = (int) (energy.getInputVoltage() * energy.getInputAmperage() / voltage);

        ModifierFunction overclock = OverclockingLogic.NON_PERFECT_OVERCLOCK_SUBTICK.getModifier(machine, recipe, voltage);
        GTRecipe overclocked = overclock.apply(recipe);

        int parallels = ParallelLogic.getParallelAmountWithoutEU(machine, overclocked, amps * gasTier.parallelPerAmp());
        if (parallels <= 1)
            return overclock;

        return overclock.andThen(ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallels))
                .eutMultiplier((double) parallels / gasTier.parallelPerAmp())
                .parallels(parallels)
                .build());
    }

    @Nullable
    private static GasTier getGasTier(MetaMachine machine) {
        var receiver = machine.getTrait(CleanroomReceiverTrait.class);
        if (receiver == null || !receiver.hasActiveCleanroom(CleanroomType.CLEANROOM))
            return null;

        Fluid gas = EnvironmentSystem.getAtmosphere(machine.getLevel(), machine.getBlockPos());
        if (gas == null)
            return null;
        for (GasTier tier : GAS_TIERS) {
            if (gas.is(tier.gas()))
                return tier;
        }
        return null;
    }
}
