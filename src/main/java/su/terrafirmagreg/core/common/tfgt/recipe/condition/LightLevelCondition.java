package su.terrafirmagreg.core.common.tfgt.recipe.condition;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;

/**
 * Recipe condition that requires a minimum light level (0-15) on the block in front of the machine.
 * TFGConditions.lightLevel(x)
 */
public class LightLevelCondition extends RecipeCondition<LightLevelCondition> {

    public static final Codec<LightLevelCondition> CODEC = RecordCodecBuilder.create(instance -> RecipeCondition.isReverse(instance)
            .and(Codec.intRange(0, 15).fieldOf("min_light").forGetter(c -> c.minLight))
            .apply(instance, LightLevelCondition::new));

    private final int minLight;

    public LightLevelCondition() {
        this(false, 0);
    }

    public LightLevelCondition(boolean isReverse, int minLight) {
        super(isReverse);
        this.minLight = minLight;
    }

    @Override
    public RecipeConditionType<LightLevelCondition> getType() {
        return TFGRecipeConditions.LIGHT_LEVEL;
    }

    @Override
    public Component getTooltips() {
        return Component.translatable("tfg.tooltip.recipe_condition.light_level", minLight);
    }

    @Override
    protected boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        Level level = recipeLogic.getLevel();
        if (level == null)
            return false;
        BlockPos front = recipeLogic.getBlockPos().relative(recipeLogic.getMachine().getFrontFacing());
        return level.getMaxLocalRawBrightness(front) >= minLight;
    }

    @Override
    public LightLevelCondition createTemplate() {
        return new LightLevelCondition();
    }
}
