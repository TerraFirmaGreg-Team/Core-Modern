package su.terrafirmagreg.core.common.data.tfgt.multiblock;

import static su.terrafirmagreg.core.TFGCore.REGISTRATE;

import java.util.List;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.registry.registrate.MachineBuilder;
import com.gregtechceu.gtceu.client.model.machine.overlays.WorkableOverlays;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import com.gregtechceu.gtceu.utils.FormattingUtil;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.client.model.generators.BlockModelBuilder;

import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.DynamicTankMachine;
import su.terrafirmagreg.core.common.tfgt.machine.render.DynamicTankFluidRender;
import su.terrafirmagreg.core.common.tfgt.machine.render.DynamicTankPartRender;

@SuppressWarnings({ "unused", "SpellCheckingInspection" })

public class DynamicTank {

    public static void init() {
    }

    private static MultiblockMachineDefinition registerDynamicTank(String name, String displayName,
            List<DynamicTankMachine.Tier> tiers) {
        int size = DynamicTankMachine.MAX_INTERIOR;
        IntegerProperty tierProperty = IntegerProperty.create("tank_tier", 0, tiers.size() - 1);
        return REGISTRATE
                .multiblock(name, info -> new DynamicTankMachine(info, tiers, tierProperty))
                .langValue(displayName)
                .tooltips(
                        Component.translatable("tfg.tooltip.machine.dynamic_tank"),
                        Component.translatable("tfg.tooltip.machine.dynamic_tank.structure"),
                        Component.translatable("tfg.tooltip.machine.dynamic_tank.size", size, size, size))
                .tooltipBuilder((stack, list) -> {
                    for (var tier : tiers) {
                        list.add(Component.translatable("tfg.tooltip.machine.dynamic_tank.tier",
                                tier.casing().get().getName(), FormattingUtil.formatBuckets(tier.capacityPerBlock())));
                        if (tier.filter() != null)
                            tier.filter().appendTooltips(list, false, true);
                    }
                })
                .rotationState(RotationState.ALL)
                .allowFlip(false)
                .recipeType(GTRecipeTypes.DUMMY_RECIPES)
                .appearanceBlock(tiers.get(0).casing())
                .partAppearance((controller, part, side) -> ((DynamicTankMachine) controller).getCasingState())
                .pattern(definition -> DynamicTankMachine.createPattern(definition, tiers))
                .hasBER(true)
                .modelProperty(GTMachineModelProperties.RECIPE_LOGIC_STATUS, RecipeLogic.Status.IDLE)
                .modelProperty(tierProperty, 0)
                .model(createTieredCasingModel(tiers, tierProperty, GTCEu.id("block/multiblock/multiblock_tank"))
                        .andThen(b -> b.addDynamicRenderer(DynamicTankFluidRender::makeRender))
                        .andThen(b -> b.addDynamicRenderer(DynamicTankPartRender::makeRender)))
                .register();
    }

    // Copied from GTMachineModels.createWorkableCasingMachineModel and createSidedWorkableCasingMachineModel

    private static MachineBuilder.ModelInitializer createTieredCasingModel(List<DynamicTankMachine.Tier> tiers,
            IntegerProperty tierProperty, ResourceLocation overlayDir) {
        return (ctx, prov, builder) -> {
            WorkableOverlays overlays = WorkableOverlays.get(overlayDir, prov.getExistingFileHelper());

            builder.forAllStatesModelsExcept(state -> {
                RecipeLogic.Status status = state.getValue(GTMachineModelProperties.RECIPE_LOGIC_STATUS);
                var tier = tiers.get(state.getValue(tierProperty));

                BlockModelBuilder model = prov.models().nested();
                if (tier.sidedTexture()) {
                    model.parent(prov.models().getExistingFile(GTMachineModels.SIDED_SIDED_OVERLAY_MODEL));
                    GTMachineModels.casingTextures(model, tier.casingTexture());
                } else {
                    model.parent(prov.models().getExistingFile(GTMachineModels.CUBE_ALL_SIDED_OVERLAY_MODEL))
                            .texture("all", tier.casingTexture());
                }
                return GTMachineModels.addWorkableOverlays(overlays, status, model);
            }, GTMachineModelProperties.IS_FORMED);
        };
    }

    public static final MultiblockMachineDefinition DYNAMIC_TANK = registerDynamicTank("dynamic_tank", "Dynamic Tank",
            DynamicTankMachine.TIERS);
}
