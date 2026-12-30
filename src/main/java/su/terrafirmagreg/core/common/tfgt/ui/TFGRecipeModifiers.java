package su.terrafirmagreg.core.common.tfgt.ui;

import com.gregtechceu.gtceu.api.recipe.gui.RecipeUIModifier;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.FluidStack;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.drawable.GuiTextures;
import brachy.modularui.integration.recipeviewer.RecipeSlotRole;
import brachy.modularui.integration.recipeviewer.RecipeViewerSlotWidget;
import brachy.modularui.integration.recipeviewer.entry.fluid.FluidTagList;
import brachy.modularui.widgets.layout.Flow;

import su.terrafirmagreg.core.api.pattern.TFGPredicates;
import su.terrafirmagreg.core.common.data.tfgt.multiblock.CircuitManufacturer;

public class TFGRecipeModifiers {

    public static final RecipeUIModifier ME_ASSEMBLER = (recipe, widget) -> {

        Flow row = Flow.row().coverChildren().childPadding(2);

        for (int t = 1; t <= 4; t++) {
            Block block = TFGPredicates.getBuddingBlockForTier(t);
            row.child(RecipeViewerSlotWidget.create(ItemStack.class).recipeSlotRole(RecipeSlotRole.RENDER_ONLY).value(block.asItem().getDefaultInstance()));
        }
        widget.textComponents.child(row);
    };

    public static final RecipeUIModifier BUDDING_CHARGER = (recipe, widget) -> {
        if (!recipe.data.contains("budding_max_tier"))
            return;
        int tier = recipe.data.getInt("budding_max_tier");
        int charge = recipe.data.getInt("budding_charge");

        widget.textComponents.child(Text.lang("tfg.recipe.budding_charge", charge).asWidget());

        Flow row = Flow.row().coverChildren().childPadding(2);
        row.child(Text.lang("tfg.recipe.budding_max_tier_label",
                Component.translatable("tfg.budding_tier." + tier)).asWidget());

        Block block = TFGPredicates.getBuddingBlockForTier(tier);

        row.child(RecipeViewerSlotWidget.create(ItemStack.class)
                .recipeSlotRole(RecipeSlotRole.RENDER_ONLY)
                .value(block.asItem().getDefaultInstance()));

        widget.textComponents.child(row);
    };

    public static final RecipeUIModifier CIRCUIT_MANUFACTURER = (recipe, widget) -> {
        Flow row = Flow.row().coverChildren().childPadding(2);
        row.child(RecipeViewerSlotWidget.create(ItemStack.class)
                .recipeSlotRole(RecipeSlotRole.RENDER_ONLY)
                .value(CircuitManufacturer.CIRCUIT_MANUFACTURER.asStack()));

        for (var tier : CircuitManufacturer.GAS_TIERS) {
            FluidTagList gas = new FluidTagList();
            gas.add(tier.gas(), 1000, null);
            row.child(RecipeViewerSlotWidget.create(FluidStack.class)
                    .recipeSlotRole(RecipeSlotRole.RENDER_ONLY)
                    .value(gas)
                    .background(GuiTextures.SLOT_FLUID));
            row.child(Text.lang("tfg.recipe.circuit_manufacturer.gas_bonus", tier.parallelPerAmp()).asWidget()
                    .tooltip(t -> t.addLine(Text.lang("tfg.recipe.circuit_manufacturer.gas_bonus.tooltip", tier.parallelPerAmp()))));
        }
        widget.textComponents.child(row);
    };
}
