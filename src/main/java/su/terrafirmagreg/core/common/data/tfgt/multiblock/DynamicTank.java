package su.terrafirmagreg.core.common.data.tfgt.multiblock;

import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import java.util.List;

import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.registry.registrate.MachineBuilder;
import com.gregtechceu.gtceu.client.model.machine.overlays.WorkableOverlays;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.client.model.generators.BlockModelBuilder;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Casings;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.DynamicTankMachine;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.part.DynamicTankValvePartMachine;
import su.terrafirmagreg.core.common.tfgt.machine.render.DynamicTankFluidRender;
import su.terrafirmagreg.core.common.tfgt.machine.render.DynamicTankPartRender;

@SuppressWarnings({ "unused", "SpellCheckingInspection" })

public class DynamicTank {

    public static void init() {
    }

    private static MultiblockMachineDefinition registerDynamicTank(String name, String displayName,
            List<DynamicTankMachine.Tier> tiers) {
        int size = DynamicTankMachine.MAX_INTERIOR;
        IntegerProperty tierProperty = IntegerProperty.create("tank_tier", 0, tiers.size());
        return REGISTRATE
                .multiblock(name, info -> new DynamicTankMachine(info, tiers, tierProperty))
                .langValue(displayName)
                .tooltips(
                        Component.translatable("tfg.tooltip.machine.dynamic_tank"),
                        Component.translatable("tfg.tooltip.machine.dynamic_tank.structure"),
                        Component.translatable("tfg.tooltip.machine.dynamic_tank.size", size, size, size))
                .tooltipBuilder((stack, list) -> {
                    if (!GTUtil.isShiftDown()) {
                        list.add(Component.translatable("tfg.tooltip.machine.dynamic_tank.hold_shift"));
                        return;
                    }
                    for (var tier : tiers) {
                        list.add(Component.translatable("tfg.tooltip.machine.dynamic_tank.tier",
                                tier.casing().get().getName().withStyle(ChatFormatting.WHITE),
                                Component.literal(FormattingUtil.formatBuckets(tier.capacityPerBlock()))
                                        .withStyle(ChatFormatting.AQUA)));
                        if (tier.filter() != null)
                            tier.filter().appendTooltips(list, false, true);
                    }
                })
                .rotationState(RotationState.ALL)
                .allowFlip(false)
                .recipeType(GTRecipeTypes.DUMMY_RECIPES)
                .appearanceBlock(TFGBlocks_Casings.DYNAMIC_TANK_WALL)
                .partAppearance((controller, part, side) -> ((DynamicTankMachine) controller).getCasingState())
                .pattern(definition -> DynamicTankMachine.createPattern(definition, tiers))
                .hasBER(true)
                .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
                .modelProperty(tierProperty, 0)
                .model(createTieredCasingModel(tiers, tierProperty, TFGCore.id("block/casings/dynamic_tank_wall"),
                        TFGCore.id("block/machines/dynamic_tank"))
                        .andThen(b -> b.addDynamicRenderer(DynamicTankFluidRender::makeRender))
                        .andThen(b -> b.addDynamicRenderer(DynamicTankPartRender::makeRender)))
                .register();
    }

    // Copied from GTMachineModels.createWorkableCasingMachineModel and createSidedWorkableCasingMachineModel

    private static MachineBuilder.ModelInitializer createTieredCasingModel(List<DynamicTankMachine.Tier> tiers,
            IntegerProperty tierProperty, ResourceLocation wallTexture, ResourceLocation overlayDir) {
        return (ctx, prov, builder) -> {
            WorkableOverlays overlays = WorkableOverlays.get(overlayDir, prov.getExistingFileHelper());

            builder.forAllStatesModelsExcept(state -> {
                RecipeLogic.Status status = state.getValue(GTMachineModelProperties.RECIPE_LOGIC_STATUS);
                int value = state.getValue(tierProperty);
                var tier = value == 0 ? null : tiers.get(value - 1);

                BlockModelBuilder model = prov.models().nested();
                if (tier != null && tier.sidedTexture()) {
                    model.parent(prov.models().getExistingFile(GTMachineModels.SIDED_SIDED_OVERLAY_MODEL));
                    GTMachineModels.casingTextures(model, tier.casingTexture());
                } else {
                    model.parent(prov.models().getExistingFile(GTMachineModels.CUBE_ALL_SIDED_OVERLAY_MODEL))
                            .texture("all", tier == null ? wallTexture : tier.casingTexture());
                }
                return GTMachineModels.addWorkableOverlays(overlays, status, model);
            }, GTMachineModelProperties.IS_FORMED);
        };
    }

    public static final MachineDefinition DYNAMIC_TANK_VALVE = REGISTRATE
            .machine("dynamic_tank_valve", DynamicTankValvePartMachine::new)
            .langValue("Dynamic Tank Valve")
            .tooltips(Component.translatable("gtceu.machine.tank_valve.tooltip"),
                    Component.translatable("gtceu.part_sharing.disabled"))
            .rotationState(RotationState.ALL)
            .modelProperty(GTMachineModelProperties.IS_FORMED, false)
            .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
            .model(GTMachineModels.createWorkableCasingMachineModel(TFGCore.id("block/casings/dynamic_tank_wall"),
                    TFGCore.id("block/machines/dynamic_tank_valve"))
                    .andThen((ctx, prov, model) -> model.addReplaceableTextures("all")))
            .register();

    public static final MultiblockMachineDefinition DYNAMIC_TANK = registerDynamicTank("dynamic_tank", "Dynamic Tank",
            DynamicTankMachine.TIERS);
}
