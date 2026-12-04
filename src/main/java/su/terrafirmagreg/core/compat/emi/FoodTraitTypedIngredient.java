package su.terrafirmagreg.core.compat.emi;

import java.util.List;
import java.util.Optional;

import net.dries007.tfc.common.capabilities.food.FoodTrait;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;

/**
 * Wraps a JEI {@link ITypedIngredient} to preserve TFC {@link FoodTrait}s across TMRV's capability-stripping
 * {@code TypedItemStack} normalization.
 */
@SuppressWarnings("NonExtendableApiUsage")
public class FoodTraitTypedIngredient implements ITypedIngredient<ItemStack>, IFoodTraitEmiHolder {

    private final ITypedIngredient<ItemStack> delegate;
    private List<FoodTrait> foodTraits;

    public FoodTraitTypedIngredient(ITypedIngredient<ItemStack> delegate, List<FoodTrait> foodTraits) {
        this.delegate = delegate;
        this.foodTraits = foodTraits;
    }

    @Override
    public IIngredientType<ItemStack> getType() {
        return delegate.getType();
    }

    @Override
    public ItemStack getIngredient() {
        return delegate.getIngredient();
    }

    @Override
    public Optional<ItemStack> getItemStack() {
        return delegate.getItemStack();
    }

    @Override
    public List<FoodTrait> tfg$getFoodTraits() {
        return foodTraits;
    }

    @Override
    public void tfg$setFoodTraits(List<FoodTrait> traits) {
        this.foodTraits = traits;
    }
}
