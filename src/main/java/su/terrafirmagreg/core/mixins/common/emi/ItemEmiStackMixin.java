package su.terrafirmagreg.core.mixins.common.emi;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.FoodTrait;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.recipes.outputs.ItemStackModifier;
import net.dries007.tfc.common.recipes.outputs.ItemStackProvider;
import net.minecraft.world.item.ItemStack;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ItemEmiStack;

import su.terrafirmagreg.core.compat.emi.IFoodTraitEmiHolder;
import su.terrafirmagreg.core.compat.emi.IItemStackModifierEmiHolder;

@SuppressWarnings("UnstableApiUsage")
@Mixin(value = ItemEmiStack.class, remap = false)
public abstract class ItemEmiStackMixin implements IFoodTraitEmiHolder, IItemStackModifierEmiHolder {

    @Unique
    private List<FoodTrait> tfg$foodTraits = List.of();

    @Unique
    private List<ItemStackModifier> tfg$modifiers = List.of();

    @Override
    public List<FoodTrait> tfg$getFoodTraits() {
        return tfg$foodTraits != null ? tfg$foodTraits : List.of();
    }

    @Override
    public void tfg$setFoodTraits(List<FoodTrait> traits) {
        this.tfg$foodTraits = traits != null ? traits : List.of();
    }

    @Override
    public List<ItemStackModifier> tfg$getModifiers() {
        return tfg$modifiers != null ? tfg$modifiers : List.of();
    }

    @Override
    public void tfg$setModifiers(List<ItemStackModifier> modifiers) {
        this.tfg$modifiers = modifiers != null ? modifiers : List.of();
    }

    @Inject(method = "<init>(Lnet/minecraft/world/item/ItemStack;J)V", at = @At("RETURN"))
    private void tfg$captureFoodTraits(ItemStack stack, long amount, CallbackInfo ci) {
        if (!stack.isEmpty()) {
            IFood food = FoodCapability.get(stack);
            if (food != null && !food.getTraits().isEmpty()) {
                this.tfg$foodTraits = List.copyOf(food.getTraits());
            }
            List<ItemStackModifier> modifiers = ItemStackProvider.getModifiers(stack);
            if (!modifiers.isEmpty()) {
                this.tfg$modifiers = modifiers;
            }
        }
    }

    @ModifyReturnValue(method = "copy()Ldev/emi/emi/api/stack/EmiStack;", at = @At("RETURN"))
    private EmiStack tfg$copyFoodTraits(EmiStack copy) {
        if (this.tfg$foodTraits != null && !this.tfg$foodTraits.isEmpty() && copy instanceof IFoodTraitEmiHolder holder) {
            holder.tfg$setFoodTraits(this.tfg$foodTraits);
        }
        if (this.tfg$modifiers != null && !this.tfg$modifiers.isEmpty() && copy instanceof IItemStackModifierEmiHolder holder) {
            holder.tfg$setModifiers(this.tfg$modifiers);
        }
        return copy;
    }

    /**
     * Исправляет баг, когда еда в EMI может пропасть.
     * Ensures that food in EMI always appears fresh and retains recipe food traits.
     */
    @ModifyReturnValue(method = "getItemStack", at = @At(value = "RETURN"))
    private ItemStack getItemStack(final ItemStack stack) {
        if (this.tfg$foodTraits != null && !this.tfg$foodTraits.isEmpty()) {
            for (FoodTrait trait : this.tfg$foodTraits) {
                FoodCapability.applyTrait(stack, trait);
            }
        }
        if (this.tfg$modifiers != null && !this.tfg$modifiers.isEmpty()) {
            IItemStackModifierEmiHolder.EMI_STACK_MODIFIERS.put(stack, this.tfg$modifiers);
        }
        return FoodCapability.setStackNonDecaying(stack);
    }

}
