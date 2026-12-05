package su.terrafirmagreg.core.mixins.client.gtceu.emi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.integration.emi.recipe.GTEmiRecipe;
import com.llamalad7.mixinextras.sugar.Local;
import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.IngredientIO;

import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.FoodTrait;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.recipes.outputs.AddRemoveTraitModifier;
import net.dries007.tfc.common.recipes.outputs.ItemStackModifier;
import net.dries007.tfc.common.recipes.outputs.ItemStackProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ListEmiIngredient;

import su.terrafirmagreg.core.common.tfgt.machine.trait.ISPOutputRecipeLogic;
import su.terrafirmagreg.core.common.tfgt.machine.trait.ISPOutputRecipeLogic.TFCRecipeData;
import su.terrafirmagreg.core.compat.emi.IFoodTraitEmiHolder;
import su.terrafirmagreg.core.compat.emi.IItemStackModifierEmiHolder;

/**
 * Mixin to allow GT EMI recipes to display ISP information.
 * TODO GT8: Check if this is still needed with GTm8
 */
@SuppressWarnings("UnstableApiUsage")
@Mixin(value = GTEmiRecipe.class, remap = false)
public abstract class GTEmiRecipeMixin extends ModularEmiRecipe<WidgetGroup> {

    @Shadow
    @Final
    GTRecipe recipe;

    protected GTEmiRecipeMixin(Supplier<WidgetGroup> widget) {
        super(widget);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tfg$enrichRecipeStacks(GTRecipe recipe, EmiRecipeCategory category, CallbackInfo ci) {
        TFCRecipeData recipeData = ISPOutputRecipeLogic.getRecipeData(recipe.id);
        for (EmiIngredient input : this.inputs) {
            tfg$enrichIngredient(input, IngredientIO.INPUT, recipe, recipeData);
        }
        if (recipeData != null) {
            for (EmiStack output : this.outputs) {
                tfg$enrichIngredient(output, IngredientIO.OUTPUT, recipe, recipeData);
            }
        }
    }

    @ModifyVariable(method = "addWidgets", at = @At("STORE"), name = "ingredients")
    private EmiIngredient tfg$enrichSlotIngredient(EmiIngredient ingredients, @Local(name = "io") IngredientIO io) {
        TFCRecipeData recipeData = ISPOutputRecipeLogic.getRecipeData(this.recipe.id);
        return tfg$enrichIngredient(ingredients, io, this.recipe, recipeData);
    }

    @Unique
    private static EmiIngredient tfg$enrichIngredient(EmiIngredient ingredient, IngredientIO io,
            GTRecipe recipe, TFCRecipeData recipeData) {
        if (ingredient == null || ingredient.isEmpty()) {
            return ingredient;
        }

        if (io == IngredientIO.INPUT || io == IngredientIO.BOTH) {
            boolean enriched = false;
            if (recipeData != null) {
                for (SizedIngredient sized : recipeData.inputs()) {
                    List<FoodTrait> commonTraits = tfg$getCommonFoodTraits(sized.getInner());
                    if (!commonTraits.isEmpty() && tfg$matchesIngredient(ingredient, sized.getInner())) {
                        tfg$applyFoodTraits(ingredient, commonTraits);
                        enriched = true;
                        break;
                    }
                }
            }
            if (!enriched) {
                for (Content content : recipe.getInputContents(ItemRecipeCapability.CAP)) {
                    if (content.content instanceof Ingredient gtIngredient) {
                        Ingredient inner = gtIngredient instanceof SizedIngredient sized
                                ? sized.getInner()
                                : gtIngredient;
                        List<FoodTrait> commonTraits = tfg$getCommonFoodTraits(inner);
                        if (!commonTraits.isEmpty() && tfg$matchesIngredient(ingredient, inner)) {
                            tfg$applyFoodTraits(ingredient, commonTraits);
                            break;
                        }
                    }
                }
            }
        }

        if ((io == IngredientIO.OUTPUT || io == IngredientIO.BOTH) && recipeData != null) {
            ItemStackProvider outputISP = recipeData.outputISP();
            if (outputISP != null) {
                ItemStack preview = outputISP.getEmptyStack();
                boolean matchesPrimary = !preview.isEmpty()
                        ? tfg$matchesOutput(ingredient, preview)
                        : !tfg$matchesAnyOutput(ingredient, recipeData.secondaryOutputs());

                if (matchesPrimary) {
                    ItemStackModifier[] modifiers = outputISP.modifiers();
                    if (modifiers.length > 0) {
                        tfg$applyModifiers(ingredient, List.of(modifiers));

                        List<FoodTrait> addedTraits = new ArrayList<>();
                        for (ItemStackModifier modifier : modifiers) {
                            if (modifier instanceof AddRemoveTraitModifier traitModifier && traitModifier.add()) {
                                addedTraits.add(traitModifier.trait());
                            }
                        }
                        if (!addedTraits.isEmpty()) {
                            tfg$applyFoodTraits(ingredient, List.copyOf(addedTraits));
                        }
                    }
                    if (!preview.isEmpty()) {
                        IFood food = FoodCapability.get(preview);
                        if (food != null && !food.getTraits().isEmpty()) {
                            tfg$applyFoodTraits(ingredient, List.copyOf(food.getTraits()));
                        }
                    }
                }
            }
        }

        return ingredient;
    }

    @Unique
    private static List<FoodTrait> tfg$getCommonFoodTraits(Ingredient inner) {
        ItemStack[] items = inner.getItems();
        if (items.length == 0) {
            return List.of();
        }

        List<FoodTrait> commonTraits = null;
        for (ItemStack item : items) {
            if (item.isEmpty()) {
                continue;
            }
            IFood food = FoodCapability.get(item);
            if (food == null || food.getTraits().isEmpty()) {
                return List.of();
            }
            if (commonTraits == null) {
                commonTraits = new ArrayList<>(food.getTraits());
            } else {
                commonTraits.retainAll(food.getTraits());
                if (commonTraits.isEmpty()) {
                    return List.of();
                }
            }
        }

        return commonTraits != null ? List.copyOf(commonTraits) : List.of();
    }

    @Unique
    private static boolean tfg$matchesIngredient(EmiIngredient emiIngredient, Ingredient tfcIngredient) {
        ItemStack[] items = tfcIngredient.getItems();
        if (items.length == 0) {
            return false;
        }
        for (EmiStack emiStack : emiIngredient.getEmiStacks()) {
            ItemStack candidate = emiStack.getItemStack();
            if (candidate.isEmpty()) {
                continue;
            }
            for (ItemStack item : items) {
                if (item.is(candidate.getItem())) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static boolean tfg$matchesOutput(EmiIngredient emiIngredient, ItemStack preview) {
        for (EmiStack emiStack : emiIngredient.getEmiStacks()) {
            ItemStack candidate = emiStack.getItemStack();
            if (!candidate.isEmpty() && candidate.is(preview.getItem())) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static boolean tfg$matchesAnyOutput(EmiIngredient emiIngredient, List<ItemStack> stacks) {
        if (stacks == null || stacks.isEmpty()) {
            return false;
        }
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty() && tfg$matchesOutput(emiIngredient, stack)) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static void tfg$applyFoodTraits(EmiIngredient ingredient, List<FoodTrait> traits) {
        if (ingredient instanceof IFoodTraitEmiHolder holder) {
            List<FoodTrait> existing = holder.tfg$getFoodTraits();
            if (existing.isEmpty()) {
                holder.tfg$setFoodTraits(traits);
            } else {
                List<FoodTrait> merged = new ArrayList<>(existing);
                for (FoodTrait trait : traits) {
                    if (!merged.contains(trait)) {
                        merged.add(trait);
                    }
                }
                holder.tfg$setFoodTraits(List.copyOf(merged));
            }
        } else if (ingredient instanceof ListEmiIngredient listIngredient) {
            for (EmiIngredient inner : listIngredient.getIngredients()) {
                tfg$applyFoodTraits(inner, traits);
            }
        }
    }

    @Unique
    private static void tfg$applyModifiers(EmiIngredient ingredient, List<ItemStackModifier> modifiers) {
        for (EmiStack emiStack : ingredient.getEmiStacks()) {
            if (emiStack instanceof IItemStackModifierEmiHolder holder) {
                holder.tfg$setModifiers(modifiers);
            }
        }
    }
}
