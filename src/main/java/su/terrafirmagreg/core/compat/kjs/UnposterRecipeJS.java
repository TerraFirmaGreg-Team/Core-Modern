package su.terrafirmagreg.core.compat.kjs;

import dev.latvian.mods.kubejs.recipe.RecipeJS;

public class UnposterRecipeJS extends RecipeJS {
    public UnposterRecipeJS plant(Object ingredient) {
        if (ingredient instanceof String str) {
            json.addProperty("plant", str);
        }

        return this;
    }
}
