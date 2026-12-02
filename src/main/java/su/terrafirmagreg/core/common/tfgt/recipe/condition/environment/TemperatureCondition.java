package su.terrafirmagreg.core.common.tfgt.recipe.condition.environment;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;

/**
 * Recipe condition that requires the environment temperature to be within some bounds.
 */
public class TemperatureCondition extends AbstractEnvironmentCondition<TemperatureCondition> {

    public static final Codec<TemperatureCondition> CODEC = AbstractEnvironmentCondition.codec(TemperatureCondition::new);

    public TemperatureCondition() {
        this(null, null);
    }

    public TemperatureCondition(@Nullable Float min, @Nullable Float max) {
        super(TFGRecipeConditions.TEMPERATURE, min, max, 1f, "%.0f");
    }

    @Override
    protected float getValue(ServerLevel level, BlockPos pos) {
        return EnvironmentSystem.getAverageTemperature(level, pos);
    }

    @Override
    protected String getTranslationKey() {
        return "tfg.tooltip.recipe_condition.temperature";
    }
}
