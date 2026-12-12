package su.terrafirmagreg.core.common.tfgt.recipe.condition;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;

/**
 * Recipe condition that requires the block in front of the machine to see the sky.
 * Used by phototrophic microbes before but now useless, I'm honestly just keeping it for Solar, maybe.
 */
public class SkyAccessCondition extends RecipeCondition<SkyAccessCondition> {

    public static final Codec<SkyAccessCondition> CODEC = RecipeCondition.simpleCodec(SkyAccessCondition::new);

    public SkyAccessCondition() {
        super(false);
    }

    public SkyAccessCondition(boolean isReverse) {
        super(isReverse);
    }

    @Override
    public RecipeConditionType<SkyAccessCondition> getType() {
        return TFGRecipeConditions.SKY_ACCESS;
    }

    @Override
    public Component getTooltips() {
        return Component.translatable(isReverse
                ? "tfg.tooltip.recipe_condition.sky_access.false"
                : "tfg.tooltip.recipe_condition.sky_access.true");
    }

    @Override
    protected boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        Level level = recipeLogic.getLevel();
        if (level == null)
            return false;
        BlockPos front = recipeLogic.getBlockPos().relative(recipeLogic.getMachine().getFrontFacing());
        return level.canSeeSky(front);
    }

    @Override
    public SkyAccessCondition createTemplate() {
        return new SkyAccessCondition();
    }
}
