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
 * Recipe condition that requires the ambient pressure to be within some bounds.
 */
public class PressureCondition extends AbstractRangeCondition<PressureCondition> {

    public static final Codec<PressureCondition> CODEC = AbstractRangeCondition.codec(PressureCondition::new);

    public PressureCondition() {
        this(null, null);
    }

    public PressureCondition(@Nullable Float min, @Nullable Float max) {
        super(TFGRecipeConditions.PRESSURE, min, max);
    }

    @Override
    protected float getValue(ServerLevel level, BlockPos pos) {
        return EnvironmentSystem.getPressure(level, pos);
    }

    @Override
    protected String getTranslationKey() {
        return "tfg.tooltip.recipe_condition.pressure";
    }

    @Override
    protected String formatValue(float value) {
        return String.format(Locale.ROOT, "%.2f", value * 0.001f);
    }
}
