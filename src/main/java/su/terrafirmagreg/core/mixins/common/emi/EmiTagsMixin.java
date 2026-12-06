package su.terrafirmagreg.core.mixins.common.emi;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.dries007.tfc.common.capabilities.food.FoodTrait;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ItemEmiStack;
import dev.emi.emi.api.stack.ListEmiIngredient;
import dev.emi.emi.api.stack.TagEmiIngredient;
import dev.emi.emi.registry.EmiTags;

import su.terrafirmagreg.core.compat.emi.IFoodTraitEmiHolder;

@SuppressWarnings("UnstableApiUsage")
@Mixin(value = EmiTags.class, remap = false)
public class EmiTagsMixin {

    /**
     * Preserves common TFC food traits when EMI collapses item stacks into tag ingredients.
     */
    @ModifyReturnValue(method = "getIngredient", at = @At("RETURN"))
    private static EmiIngredient tfg$preserveFoodTraits(EmiIngredient original, Class<?> type, List<EmiStack> stacks, long amount) {
        if (stacks == null || stacks.isEmpty()) {
            return original;
        }

        List<FoodTrait> commonTraits = null;
        for (EmiStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!(stack instanceof IFoodTraitEmiHolder holder) || holder.tfg$getFoodTraits().isEmpty()) {
                return original;
            }
            if (commonTraits == null) {
                commonTraits = new ArrayList<>(holder.tfg$getFoodTraits());
            } else {
                commonTraits.retainAll(holder.tfg$getFoodTraits());
                if (commonTraits.isEmpty()) {
                    return original;
                }
            }
        }

        if (commonTraits == null || commonTraits.isEmpty()) {
            return original;
        }

        List<FoodTrait> immutableTraits = List.copyOf(commonTraits);
        if ((original instanceof TagEmiIngredient || original instanceof ItemEmiStack) && original instanceof IFoodTraitEmiHolder holder) {
            holder.tfg$setFoodTraits(immutableTraits);
        } else if (original instanceof ListEmiIngredient listIngredient) {
            for (EmiIngredient inner : listIngredient.getIngredients()) {
                if ((inner instanceof TagEmiIngredient || inner instanceof ItemEmiStack) && inner instanceof IFoodTraitEmiHolder holder) {
                    holder.tfg$setFoodTraits(immutableTraits);
                }
            }
        }

        return original;
    }
}
