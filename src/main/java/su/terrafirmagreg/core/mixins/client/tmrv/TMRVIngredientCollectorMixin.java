package su.terrafirmagreg.core.mixins.client.tmrv;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.FoodTrait;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.recipes.outputs.ItemStackModifier;
import net.dries007.tfc.common.recipes.outputs.ItemStackProvider;
import net.minecraft.world.item.ItemStack;

import dev.nolij.toomanyrecipeviewers.impl.jei.api.gui.builder.TMRVIngredientCollector;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;

import su.terrafirmagreg.core.compat.emi.FoodTraitTypedIngredient;

@Mixin(value = TMRVIngredientCollector.class, remap = false)
public class TMRVIngredientCollectorMixin {

    @Shadow
    @Final
    private ArrayList<ITypedIngredient<?>> collectedIngredients;

    @SuppressWarnings("unchecked")
    @Inject(method = "addIngredient(Lmezz/jei/api/ingredients/IIngredientType;Ljava/lang/Object;)Ldev/nolij/toomanyrecipeviewers/impl/jei/api/gui/builder/TMRVIngredientCollector;", at = @At("RETURN"))
    private <I> void tfg$captureFoodTraits(IIngredientType<I> type, I ingredient, CallbackInfoReturnable<TMRVIngredientCollector> cir) {
        if (type == VanillaTypes.ITEM_STACK && ingredient instanceof ItemStack stack && !stack.isEmpty() && !collectedIngredients.isEmpty()) {
            IFood food = FoodCapability.get(stack);
            List<FoodTrait> traits = food != null && !food.getTraits().isEmpty() ? List.copyOf(food.getTraits()) : List.of();
            List<ItemStackModifier> modifiers = ItemStackProvider.getModifiers(stack);
            if (!traits.isEmpty() || !modifiers.isEmpty()) {
                int lastIndex = collectedIngredients.size() - 1;
                ITypedIngredient<?> last = collectedIngredients.get(lastIndex);
                if (last.getType() == VanillaTypes.ITEM_STACK) {
                    collectedIngredients.set(lastIndex, new FoodTraitTypedIngredient((ITypedIngredient<ItemStack>) last, traits, modifiers));
                }
            }
        }
    }
}
