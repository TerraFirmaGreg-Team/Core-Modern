package su.terrafirmagreg.core.common.tfgt.recipe.condition.environment;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;

/**
 * Recipe condition that requires the environment gravity to be within some bounds.
 */
public class GravityCondition extends AbstractEnvironmentCondition<GravityCondition> {

    public static final Codec<GravityCondition> CODEC = AbstractEnvironmentCondition.codec(GravityCondition::new);

    public GravityCondition() {
        this(null, null);
    }

    public GravityCondition(@Nullable Float min, @Nullable Float max) {
        super(TFGRecipeConditions.GRAVITY, min, max, 1f, "%.2f");
    }

    @Override
    protected float getValue(ServerLevel level, BlockPos pos) {
        return EnvironmentSystem.getGravity(level, pos);
    }

    @Override
    protected String getTranslationKey() {
        return "tfg.tooltip.recipe_condition.gravity";
    }
}
