package su.terrafirmagreg.core.common.tfgt.machine.trait;

import java.util.Iterator;
import java.util.List;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.ActionResult;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;

import lombok.Getter;
import lombok.Setter;

/**
 * RecipeLogic for environment machines.
 * Can handle recipes with no inputs and recipes with fractional fluid consumption.
 */
public class EnvironmentRecipeLogic extends RecipeLogic {

    @Getter
    @Setter
    private double fluidCostPerTick = 0.0;

    private double accumulator = 0.0;

    public EnvironmentRecipeLogic() {
        super();
    }

    @Override
    public @NotNull Iterator<GTRecipe> searchRecipe() {
        return getRLMachine().getRecipeType().getCategories().stream()
                .flatMap(cat -> getRLMachine().getRecipeType().getRecipesInCategory(cat).stream())
                .iterator();
    }

    /**
     * Replaces the recipe's base per-tick consumption (which is per 10k blocks) with the actual per-tick consumption.
     * In case of fractional per-tick consumption the unconsumed fluid will be buffered. 
     */
    @Override
    protected ActionResult handleTickRecipeIO(GTRecipe recipe, IO io) {
        List<Content> fluids = io == IO.IN ? recipe.getTickInputContents(FluidRecipeCapability.CAP) : List.of();
        if (fluidCostPerTick <= 0 || fluids.isEmpty())
            return super.handleTickRecipeIO(recipe, io);

        accumulator = Math.min(accumulator + fluidCostPerTick, fluidCostPerTick + 1.0);
        int owed = (int) accumulator;
        if (owed < 1) {
            recipe.tickInputs.remove(FluidRecipeCapability.CAP);
            return super.handleTickRecipeIO(recipe, io);
        }

        if (fluids.get(0).content() instanceof FluidIngredient ingredient) {
            FluidIngredient drain = ingredient.copy();
            drain.setAmount(owed);
            fluids.set(0, new Content(drain, fluids.get(0).chance(), fluids.get(0).maxChance()));
        }

        ActionResult result = super.handleTickRecipeIO(recipe, io);
        if (result.isSuccess())
            accumulator -= owed;
        return result;
    }
}
