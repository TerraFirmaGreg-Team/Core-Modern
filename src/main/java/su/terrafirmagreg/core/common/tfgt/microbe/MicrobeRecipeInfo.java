package su.terrafirmagreg.core.common.tfgt.microbe;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.gui.GTRecipeViewerWidget;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.crafting.Ingredient;

import brachy.modularui.api.drawable.Text;

/**
 * Adds the microbe requirements of a recipe in EMI.
 * Mouseover a line show what each accepted value means.
 * Registered on every recipe type so it works for any machine.
 * Does nothing for recipes without a MicrobeIngredient.
 */

public final class MicrobeRecipeInfo {

    private MicrobeRecipeInfo() {
    }

    /** Call once in client setup after every recipe type is registered and its UI built. */
    public static void register() {
        for (var entry : GTRegistries.RECIPE_TYPES.entries()) {
            entry.getValue().getUiLayout().getRecipeUIModifiers().add(MicrobeRecipeInfo::addRequirements);
        }
    }

    public static void addRequirements(GTRecipe recipe, GTRecipeViewerWidget widget) {
        MicrobeIngredient ingredient = findIngredient(recipe);
        if (ingredient == null)
            return;

        if (ingredient.getSpecies() != null) {
            Component line = Component.translatable("tfg.microbe.label.species",
                    speciesName(ingredient.getSpecies()).copy().withStyle(ChatFormatting.WHITE))
                    .withStyle(ChatFormatting.DARK_GRAY);
            widget.textComponents.child(Text.of(line).asWidget());
        }
        for (MicrobeIngredient.Requirement requirement : ingredient.getRequirements()) {
            addRequirementLine(widget, requirement);
        }
    }

    private static void addRequirementLine(GTRecipeViewerWidget widget, MicrobeIngredient.Requirement requirement) {
        MutableComponent values = Component.empty();
        List<MicrobeTraits.Trait> traits = new ArrayList<>();
        List<String> list = requirement.values();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0)
                values.append(Component.translatable("tfg.microbe.or").withStyle(ChatFormatting.DARK_GRAY));
            MicrobeTraits.Trait trait = MicrobeTraits.traitOf(requirement.trait(), list.get(i));
            if (trait != null) {
                values.append(trait.displayName());
                traits.add(trait);
            } else {
                values.append(Component.literal(list.get(i)));
            }
        }

        Component line = Component.translatable("tfg.microbe.label." + labelKey(requirement.trait()), values)
                .withStyle(ChatFormatting.DARK_GRAY);
        widget.textComponents.child(Text.of(line).asWidget().tooltipBuilder(tooltip -> {
            for (MicrobeTraits.Trait trait : traits) {
                tooltip.addLine(trait.displayName()
                        .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(trait.description()));
            }
        }));
    }

    private static @Nullable MicrobeIngredient findIngredient(GTRecipe recipe) {
        List<Content> contents = recipe.inputs.get(ItemRecipeCapability.CAP);
        if (contents == null)
            return null;
        for (Content content : contents) {
            if (content.content() instanceof Ingredient ingredient
                    && SizedIngredient.getInner(ingredient) instanceof MicrobeIngredient microbe)
                return microbe;
        }
        return null;
    }

    private static String labelKey(String trait) {
        return trait.equals("resistance") || trait.equals(MicrobeTraits.KEY_RESISTANCES) ? "resistance" : trait;
    }

    private static Component speciesName(String id) {
        for (Material material : MicrobeHelper.allMicrobes().keySet()) {
            if (material.getResourceLocation().toString().equals(id))
                return material.getLocalizedName();
        }
        return Component.literal(id);
    }
}
