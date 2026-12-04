package su.terrafirmagreg.core.mixins.client.tmrv;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import dev.emi.emi.api.stack.EmiStack;
import dev.nolij.toomanyrecipeviewers.impl.jei.api.runtime.IngredientManager;
import mezz.jei.api.ingredients.ITypedIngredient;

import su.terrafirmagreg.core.compat.emi.IFoodTraitEmiHolder;

@Mixin(value = IngredientManager.class, remap = false)
public class TMRVIngredientManagerMixin {

    @ModifyReturnValue(method = "getEMIStack(Lmezz/jei/api/ingredients/ITypedIngredient;)Ldev/emi/emi/api/stack/EmiStack;", at = @At("RETURN"))
    private EmiStack tfg$preserveFoodTraits(EmiStack original, ITypedIngredient<?> typedIngredient) {
        if (typedIngredient instanceof IFoodTraitEmiHolder holder && !holder.tfg$getFoodTraits().isEmpty()
                && original instanceof IFoodTraitEmiHolder stackHolder) {
            stackHolder.tfg$setFoodTraits(holder.tfg$getFoodTraits());
        }
        return original;
    }
}
