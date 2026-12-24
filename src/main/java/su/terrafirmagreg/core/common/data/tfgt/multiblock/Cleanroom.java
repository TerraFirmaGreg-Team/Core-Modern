package su.terrafirmagreg.core.common.data.tfgt.multiblock;

import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.network.chat.Component;

import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.TFGCleanroomMachine;

@SuppressWarnings("unused")

public class Cleanroom {

    public static void init() {
    }

    public static final MultiblockMachineDefinition CLEANROOM = REGISTRATE
            .multiblock("cleanroom", TFGCleanroomMachine::new)
            .langValue("Cleanroom")
            .rotationState(RotationState.NONE)
            .recipeType(GTRecipeTypes.DUMMY_RECIPES)
            .appearanceBlock(GTBlocks.PLASTCRETE)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.cleanroom_1"),
                    Component.translatable("tfg.tooltip.machine.cleanroom_2"),
                    Component.translatable("tfg.tooltip.machine.cleanroom_3"),
                    Component.translatable("tfg.tooltip.machine.cleanroom_4"))
            .pattern(TFGCleanroomMachine::createPattern)
            .allowExtendedFacing(false)
            .allowFlip(false)
            .workableCasingModel(
                    GTCEu.id("block/casings/cleanroom/plascrete"),
                    GTCEu.id("block/multiblock/cleanroom"))
            .register();
}
