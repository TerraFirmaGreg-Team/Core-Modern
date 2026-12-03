package su.terrafirmagreg.core.common.tfgt.recipe.condition.environment;

import java.util.Locale;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;
import su.terrafirmagreg.core.common.tfgt.recipe.condition.AbstractRangeCondition;

/**
 * Recipe condition that requires the environment temperature to be within some bounds.
 */
public class TemperatureCondition extends AbstractRangeCondition<TemperatureCondition> {

    public static final Codec<TemperatureCondition> CODEC = AbstractRangeCondition.codec(TemperatureCondition::new);

    public TemperatureCondition() {
        this(null, null);
    }

    public TemperatureCondition(@Nullable Float min, @Nullable Float max) {
        super(TFGRecipeConditions.TEMPERATURE, min, max);
    }

    @Override
    protected float getValue(ServerLevel level, BlockPos pos) {
        return EnvironmentSystem.getAverageTemperature(level, pos);
    }

    @Override
    protected String getTranslationKey() {
        return "tfg.tooltip.recipe_condition.temperature";
    }

    @Override
    protected String formatValue(float value) {
        return String.format(Locale.ROOT, "%.0f", value);
    }
}
