package su.terrafirmagreg.core.common.tfgt.recipe.condition;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;

/**
 * Recipe condition that checks TFC average temperature at the machine position.
 */
public class AverageTemperatureCondition extends AbstractRangeCondition<AverageTemperatureCondition> {

    public static final Codec<AverageTemperatureCondition> CODEC = AbstractRangeCondition.codecWithReverse(AverageTemperatureCondition::new);

    public AverageTemperatureCondition() {
        this(-1000f, 1000f);
    }

    public AverageTemperatureCondition(@Nullable Float min, @Nullable Float max) {
        super(TFGRecipeConditions.CLIMATE_AVG_TEMPERATURE, min, max);
    }

    @Override
    protected float getValue(ServerLevel level, BlockPos pos) {
        return Climate.getAverageTemperature(level, pos);
    }

    @Override
    protected String getTranslationKey() {
        return "tfg.tooltip.recipe_condition.climate_temp";
    }

    @Override
    protected String formatValue(float value) {
        return String.valueOf(Math.round(value));
    }

    public static AverageTemperatureCondition greaterThan(float value) {
        return new AverageTemperatureCondition(value, null);
    }

    public static AverageTemperatureCondition lessThan(float value) {
        return new AverageTemperatureCondition(null, value);
    }

    public static AverageTemperatureCondition ofRange(boolean reverse, float start, float end) {
        AverageTemperatureCondition condition = new AverageTemperatureCondition(Math.min(start, end), Math.max(start, end));
        condition.setReverse(reverse);
        return condition;
    }
}
