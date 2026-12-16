package su.terrafirmagreg.core.common.tfgt.recipe.condition;

import java.util.List;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.gregtechceu.gtceu.api.recipe.gui.RecipeUIModifier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import brachy.modularui.api.drawable.IDrawable;
import brachy.modularui.api.drawable.Text;
import brachy.modularui.integration.recipeviewer.RecipeSlotRole;
import brachy.modularui.integration.recipeviewer.RecipeViewerSlotWidget;
import brachy.modularui.integration.recipeviewer.entry.item.ItemStackList;
import brachy.modularui.widgets.TextWidget;
import brachy.modularui.widgets.layout.Flow;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.PrecisionFabricatorMachine;

/**
 * Recipe condition that requires a specific crucible block in the HTPF structure.
 * Works for previous tier too
 * TFGConditions.crucible("tfg:quartz_crucible")
 */

public class CrucibleCondition extends RecipeCondition<CrucibleCondition> {

    public static final Codec<CrucibleCondition> CODEC = RecordCodecBuilder.create(instance -> RecipeCondition.isReverse(instance)
            .and(ResourceLocation.CODEC.fieldOf("crucible").forGetter(c -> c.crucible))
            .apply(instance, CrucibleCondition::new));

    private final ResourceLocation crucible;

    public CrucibleCondition() {
        this(false, TFGCore.id("quartz_crucible"));
    }

    public CrucibleCondition(boolean isReverse, ResourceLocation crucible) {
        super(isReverse);
        this.crucible = crucible;
    }

    @Override
    public RecipeConditionType<CrucibleCondition> getType() {
        return TFGRecipeConditions.CRUCIBLE;
    }

    @Override
    public Component getTooltips() {
        Block block = ForgeRegistries.BLOCKS.getValue(crucible);
        Component name = block != null ? block.getName() : Component.literal(crucible.toString());
        return Component.translatable("tfg.tooltip.recipe_condition.crucible", name);
    }

    @Override
    protected boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        if (!(recipeLogic.getMachine() instanceof PrecisionFabricatorMachine fabricator))
            return false;
        fabricator.refreshCrucible();
        int required = PrecisionFabricatorMachine.getCrucibleTier(ForgeRegistries.BLOCKS.getValue(crucible));
        return required != -1 && fabricator.getCrucibleTier() >= required;
    }

    @Override
    public CrucibleCondition createTemplate() {
        return new CrucibleCondition();
    }

    /**
     * Same as GTRecipeUIModifiers.TEMP_COIL_INFO
     * Add info about the Crucible break chance
     */

    @Override
    public RecipeUIModifier modifyUI() {
        Block requiredBlock = ForgeRegistries.BLOCKS.getValue(crucible);
        int required = PrecisionFabricatorMachine.getCrucibleTier(requiredBlock);
        if (required == -1)
            return super.modifyUI();

        return (recipe, widget) -> {
            Flow crucibleRow = Flow.row().coverChildrenHeight();

            crucibleRow.child(new TextWidget<>(Text.lang("tfg.recipe.crucible",
                    requiredBlock.getName().getString())));

            var tiers = PrecisionFabricatorMachine.CRUCIBLE_TIERS;
            List<ItemStack> items = tiers.subList(required, tiers.size()).stream()
                    .map(block -> new ItemStack(block.get()))
                    .toList();

            crucibleRow.child(RecipeViewerSlotWidget.create(ItemStack.class)
                    .recipeSlotRole(RecipeSlotRole.CATALYST)
                    .value(ItemStackList.of(items))
                    .background(IDrawable.EMPTY)
                    .right(20));

            widget.textComponents.child(crucibleRow);

            int breakChance = recipe.data.getInt(PrecisionFabricatorMachine.CRUCIBLE_BREAK_CHANCE);
            if (breakChance > 0) {
                String percent = breakChance % 100 == 0 ?
                        String.valueOf(breakChance / 100) :
                        String.valueOf(breakChance / 100.0);
                widget.textComponents.child(new TextWidget<>(Text.lang("tfg.recipe.crucible_break_chance", percent)));
            }
        };
    }
}
