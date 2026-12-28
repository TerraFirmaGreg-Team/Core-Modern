package su.terrafirmagreg.core.common.data.tfgt.multiblock;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.abilities;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.autoAbilities;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.blocks;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.controller;
import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.Predicates;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;

import net.minecraft.network.chat.Component;

import earth.terrarium.adastra.common.registry.ModBlocks;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Casings;
import su.terrafirmagreg.core.common.data.tfgt.TFGPartAbility;
import su.terrafirmagreg.core.common.data.tfgt.TFGTRecipeTypes;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.GeyserHarvesterMachine;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.GeyserHarvesterMk2Machine;
import su.terrafirmagreg.core.common.tfgt.machine.render.GeyserReserveFluidRender;
import su.terrafirmagreg.core.utils.TFGHelpers;

public class GeyserHarvester {

    public static void init() {
    }

    // spotless:off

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
                    TFGCore.id("block/machines/geyser_harvester"))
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

    public static final MultiblockMachineDefinition GEYSER_HARVESTER_MK2 = REGISTRATE
            .multiblock("geyser_harvester_mk2", GeyserHarvesterMk2Machine::new)
            .rotationState(RotationState.NON_Y_AXIS)
            .allowFlip(false)
            .allowExtendedFacing(false)
            .recipeType(TFGTRecipeTypes.GEYSER_HARVESTER_RECIPES)
            .recipeModifiers(GTRecipeModifiers.OC_PERFECT_SUBTICK, GTRecipeModifiers.PARALLEL_HATCH)
            .appearanceBlock(TFGBlocks_Casings.DESH_CALORITE_CASING)
            .tooltips(
                    Component.translatable("tfg.tooltip.machine.geyser_harvester_1"),
                    Component.translatable("tfg.tooltip.machine.geyser_harvester_2"),
                    Component.translatable("tfg.tooltip.machine.geyser_harvester_3"))
            .hasBER(true)
            .model(GTMachineModels.createWorkableCasingMachineModel(
                            TFGCore.id("block/casings/desh_calorite_casing"),
                            TFGCore.id("block/machines/geyser_harvester"))
                    .andThen(b -> b.addDynamicRenderer(GeyserReserveFluidRender::makeRender)))
            .pattern(definition -> MultiblockPatternBuilder.start(RelativeDirection.BACK, RelativeDirection.UP, RelativeDirection.RIGHT)
                    .slice("AAA       AAA", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ")
                    .slice("AAADDDDDDDAAA", " A         A ", " A         A ", " A         A ", " A         A ", " AAAAAAAAAAA ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "             ", "             ", "             ", "             ", "             ", "             ")
                    .slice("AAGGGGGGGGGAA", "  BBBAAABBB  ", "  E       E  ", "  E       E  ", "  E       E  ", " ABBBAAABBBA ", "  BBDDDDDBB  ", "  BED   DEB  ", "  BED   DEB  ", "  BED   DEB  ", "  BED   DEB  ", "  BED   DEB  ", "  BBDDDDDBB  ", "  AAAAAAAAA  ", "             ", "             ", "             ", "             ", "             ", "             ")
                    .slice(" DG       GD ", "  BAAAAAAAB  ", "             ", "             ", "             ", " ABDDDDDDDBA ", " AB       BA ", " AE       EA ", " AE       EA ", " AE       EA ", " AE       EA ", " AE       EA ", " AB       BA ", " AABBBABBBAA ", "   A A A A   ", "   A A A A   ", "   BBBABBB   ", "             ", "             ", "             ")
                    .slice(" DG E   E GD ", "  BAEGGGEAB  ", "    ERRRE    ", "    ERXRE    ", "    ERRRE    ", " ABDEGGGEDBA ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  ABEBABEBA  ", "    E   E    ", "    E   E    ", "   BEBABEB   ", "    E A E    ", "    E A E    ", "    BBBBB    ")
                    .slice(" DG       GD ", "  AAG   GAA  ", "    R   R    ", "    R   R    ", "    R   R    ", " AADG   GDAA ", "          D  ", "             ", "             ", "             ", "             ", "             ", "  D       D  ", "  ABBBABBBA  ", "   A A A A   ", "   A A A A   ", "   BBBABBB   ", "             ", "             ", "    BA AB    ")
                    .slice(" DG       GD ", "  AAG   GAA  ", "    R   R    ", "    R   R    ", "    R   R    ", " AADG I GDAA ", "          D  ", "             ", "             ", "             ", "             ", "             ", "  D       D  ", "  AAAAAAAAA  ", "             ", "             ", "   AAAAAAA   ", "    A E A    ", "    A E A    ", "    B E B    ")
                    .slice(" DG       GD ", "  AAG   GAA  ", "    R   R    ", "    R   R    ", "    R   R    ", " AADG   GDAA ", "          D  ", "             ", "             ", "             ", "             ", "             ", "  D       D  ", "  ABBBABBBA  ", "   A A A A   ", "   A A A A   ", "   BBBABBB   ", "             ", "             ", "    BA AB    ")
                    .slice(" DG E   E GD ", "  BAEGGGEAB  ", "    ERRRE    ", "    ERRRE    ", "    ERRRE    ", " ABDEGGGEDBA ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  D       D  ", "  ABEBABEBA  ", "    E   E    ", "    E   E    ", "   BEBABEB   ", "    E A E    ", "    E A E    ", "    BBBBB    ")
                    .slice(" DG       GD ", "  BAAAAAAAB  ", "             ", "             ", "             ", " ABDDDDDDDBA ", " AB       BA ", " AE       EA ", " AE       EA ", " AE       EA ", " AE       EA ", " AE       EA ", " AB       BA ", " AABBBABBBAA ", "   A A A A   ", "   A A A A   ", "   BBBABBB   ", "             ", "             ", "             ")
                    .slice("AAGGGGGGGGGAA", "  BBBAAABBB  ", "  E       E  ", "  E       E  ", "  E       E  ", " ABBBAAABBBA ", "  BDDDDDDBB  ", "  BED   DEB  ", "  BED   DEB  ", "  BED   DEB  ", "  BED   DEB  ", "  BED   DEB  ", "  BBDDDDDBB  ", "  AAAAAAAAA  ", "             ", "             ", "             ", "             ", "             ", "             ")
                    .slice("AAADDDDDDDAAA", " A         A ", " A         A ", " A         A ", " A         A ", " AAAAAAAAAAA ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "   A     A   ", "             ", "             ", "             ", "             ", "             ", "             ")
                    .slice("AAA       AAA", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ", "             ")
                    .where(' ', Predicates.any())
                    .where('A', frames(TFGHelpers.getMaterial("calorite")))
                    .where('B', blocks(TFGBlocks_Casings.DESH_CALORITE_CASING.get()))
                    .where('R', blocks(TFGBlocks_Casings.DESH_CALORITE_CASING.get())
                            .and(autoAbilities(definition.getRecipeTypes()))
                            .and(autoAbilities(true, false, true)))
                    .where('D', blocks(TFGBlocks_Casings.PTFE_CALORITE_CASING.get()))
                    .where('E', blocks(ModBlocks.GLOWING_CALORITE_PILLAR.get()))
                    .where('G', blocks(ModBlocks.CALORITE_PLATEBLOCK.get()))
                    .where('I', abilities(TFGPartAbility.GEYSER_INTAKE).setExactLimit(1).setPreviewCount(1))
                    .where('X', controller(definition))
                    .build())
            .pattern(GeyserHarvesterMk2Machine.RESERVE_STRUCTURE, GeyserHarvesterMk2Machine::createReservePattern)
            .register();

    // spotless:on

}
