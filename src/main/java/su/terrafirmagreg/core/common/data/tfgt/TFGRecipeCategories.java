package su.terrafirmagreg.core.common.data.tfgt;

import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.category.GTRecipeCategory;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.integration.recipeviewer.CategoryIcon;

import su.terrafirmagreg.core.TFGCore;

/**
 * Create new EMI tab for custom Category like Recycling or Ore Macerator in GTm.
 * Only used for microbe recipe variants for now so they don't flood the main tab of a machine.
 */

public final class TFGRecipeCategories {

    private TFGRecipeCategories() {
    }

    // Microbes
    public static final GTRecipeCategory MICROBE_REGENERATION;
    public static final GTRecipeCategory MICROBIAL_BIOREACTOR;
    public static final GTRecipeCategory MICROBIAL_LARGE_CHEMICAL;
    public static final GTRecipeCategory MICROBIAL_BIOREACTOR_HIDDEN;

    public static void init() {
    }

    static {
        MICROBE_REGENERATION = register("tfg_microbe_regeneration", TFGTRecipeTypes.GROWTH_CHAMBER_RECIPES)
                .setIcon(new CategoryIcon(TFGCore.id("textures/gui/icons/category/microbe_regeneration.png")));
        MICROBIAL_BIOREACTOR = register("tfg_microbial_bioreactor", TFGTRecipeTypes.BIOREACTOR_RECIPES)
                .setIcon(new CategoryIcon(TFGCore.id("textures/gui/icons/category/microbial_bioreactor.png")));
        MICROBIAL_LARGE_CHEMICAL = register("tfg_microbial_large_chemical", GTRecipeTypes.LARGE_CHEMICAL_RECIPES)
                .setIcon(new CategoryIcon(TFGCore.id("textures/gui/icons/category/microbial_large_chemical.png")));
        MICROBIAL_BIOREACTOR_HIDDEN = register("tfg_microbial_bioreactor_hidden", TFGTRecipeTypes.BIOREACTOR_RECIPES)
                .setXEIVisible(false);
    }

    private static GTRecipeCategory register(String name, GTRecipeType recipeType) {
        GTRecipeCategory category = new GTRecipeCategory(name, recipeType);
        GTRegistries.RECIPE_CATEGORIES.register(category.registryKey, category);
        return category;
    }
}
