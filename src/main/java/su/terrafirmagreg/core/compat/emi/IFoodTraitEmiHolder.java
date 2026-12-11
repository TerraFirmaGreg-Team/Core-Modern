package su.terrafirmagreg.core.compat.emi;

import java.util.List;

import net.dries007.tfc.common.capabilities.food.FoodTrait;

/**
 * Interface for EMI stack/ingredient wrappers that carry TFC food traits.
 */
public interface IFoodTraitEmiHolder {

    List<FoodTrait> tfg$getFoodTraits();

    void tfg$setFoodTraits(List<FoodTrait> traits);
}
