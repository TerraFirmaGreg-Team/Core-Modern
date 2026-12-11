package su.terrafirmagreg.core.compat.emi;

import java.util.List;
import java.util.Map;

import com.google.common.collect.MapMaker;

import net.dries007.tfc.common.recipes.outputs.ItemStackModifier;
import net.minecraft.world.item.ItemStack;

/**
 * Interface for EMI stack/ingredient wrappers that carry TFC {@link ItemStackModifier}s.
 */
public interface IItemStackModifierEmiHolder {

    Map<ItemStack, List<ItemStackModifier>> EMI_STACK_MODIFIERS = new MapMaker().weakKeys().makeMap();

    List<ItemStackModifier> tfg$getModifiers();

    void tfg$setModifiers(List<ItemStackModifier> modifiers);
}
