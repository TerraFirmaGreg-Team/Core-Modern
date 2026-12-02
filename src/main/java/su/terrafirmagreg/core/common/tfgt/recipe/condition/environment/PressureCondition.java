package su.terrafirmagreg.core.common.tfgt.recipe.condition.environment;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;

/**
 * Recipe condition that requires the ambient pressure to be within some bounds.
 */
public class PressureCondition extends AbstractEnvironmentCondition<PressureCondition> {

    public static final Codec<PressureCondition> CODEC = AbstractEnvironmentCondition.codec(PressureCondition::new);

    public PressureCondition() {
        this(null, null);
    }

    public PressureCondition(@Nullable Float min, @Nullable Float max) {
        super(TFGRecipeConditions.PRESSURE, min, max, 0.001f, "%.2f");
    }

    @Override
    protected float getValue(ServerLevel level, BlockPos pos) {
        return EnvironmentSystem.getPressure(level, pos);
    }

    @Override
    protected String getTranslationKey() {
        return "tfg.tooltip.recipe_condition.pressure";
    }
}
