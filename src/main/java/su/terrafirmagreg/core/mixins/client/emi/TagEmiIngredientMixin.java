package su.terrafirmagreg.core.mixins.client.emi;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.dries007.tfc.common.capabilities.food.FoodTrait;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.TagEmiIngredient;

import su.terrafirmagreg.core.compat.emi.IFoodTraitEmiHolder;

@SuppressWarnings("UnstableApiUsage")
@Mixin(value = TagEmiIngredient.class, remap = false)
public class TagEmiIngredientMixin implements IFoodTraitEmiHolder {

    @Unique
    private List<FoodTrait> tfg$foodTraits = List.of();

    @Override
    public List<FoodTrait> tfg$getFoodTraits() {
        return tfg$foodTraits != null ? tfg$foodTraits : List.of();
    }

    @Override
    public void tfg$setFoodTraits(List<FoodTrait> traits) {
        this.tfg$foodTraits = traits != null ? traits : List.of();
    }

    @ModifyReturnValue(method = "copy()Ldev/emi/emi/api/stack/EmiIngredient;", at = @At("RETURN"))
    private EmiIngredient tfg$copyFoodTraits(EmiIngredient copy) {
        if (this.tfg$foodTraits != null && !this.tfg$foodTraits.isEmpty() && copy instanceof IFoodTraitEmiHolder holder) {
            holder.tfg$setFoodTraits(this.tfg$foodTraits);
        }
        return copy;
    }

    @ModifyReturnValue(method = "getTooltip()Ljava/util/List;", at = @At("RETURN"))
    private List<ClientTooltipComponent> tfg$appendFoodTraitTooltips(List<ClientTooltipComponent> tooltip) {
        if (this.tfg$foodTraits != null && !this.tfg$foodTraits.isEmpty()) {
            List<Component> traitComponents = new ArrayList<>();
            for (FoodTrait trait : this.tfg$foodTraits) {
                trait.addTooltipInfo(ItemStack.EMPTY, traitComponents);
            }
            for (Component component : traitComponents) {
                tooltip.add(ClientTooltipComponent.create(component.getVisualOrderText()));
            }
        }
        return tooltip;
    }
}
