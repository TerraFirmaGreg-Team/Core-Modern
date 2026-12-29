package su.terrafirmagreg.core.common.data.tfgt.multiblock;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.abilities;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.air;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.any;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.autoAbilities;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.blocks;
import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Casings;
import su.terrafirmagreg.core.common.tfgt.machine.render.PartAppearanceRender;

public class CircuitManufacturer {

    public static void init() {
    }

    public static final MultiblockMachineDefinition CIRCUIT_MANUFACTURER = REGISTRATE
            .multiblock("circuit_manufacturer", WorkableElectricMultiblockMachine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(GTRecipeTypes.CIRCUIT_ASSEMBLER_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_NON_PERFECT_SUBTICK, GTRecipeModifiers.BATCH_MODE)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.circuit_manufacturer_1"),
                    Component.translatable("tfg.tooltip.machine.circuit_manufacturer_2"),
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
}
