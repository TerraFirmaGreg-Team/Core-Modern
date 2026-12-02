package su.terrafirmagreg.core.common.tfgt.recipe.condition;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;

/**
 * Recipe condition that checks TFC average temperature at the machine position.
 * <p>Modes:
 * <p>- GT: passes when temperature > value
 * <p>- LT: passes when temperature < value
 * <p>- BETWEEN: passes when start < temperature < end
 */
public class AverageTemperatureCondition extends RecipeCondition<AverageTemperatureCondition> {

    public enum Mode {
        GT,
        LT,
        BETWEEN
    }

    /**
     * Codec for serializing recipes.
     * <p>- mode: GT|LT|BETWEEN
     * <p>- optional value, start, end bounds
     */
    public static final Codec<AverageTemperatureCondition> CODEC = RecordCodecBuilder.create(instance -> RecipeCondition.isReverse(instance)
            .and(Codec.STRING.xmap(Mode::valueOf, Enum::name).fieldOf("mode").forGetter(c -> c.mode))
            .and(Codec.FLOAT.optionalFieldOf("value").forGetter(c -> c.valuePresent ? java.util.Optional.of(c.value) : java.util.Optional.empty()))
            .and(Codec.FLOAT.optionalFieldOf("start").forGetter(c -> c.startPresent ? java.util.Optional.of(c.start) : java.util.Optional.empty()))
            .and(Codec.FLOAT.optionalFieldOf("end").forGetter(c -> c.endPresent ? java.util.Optional.of(c.end) : java.util.Optional.empty()))
            .apply(instance, (isReverse, mode, valueOpt, startOpt, endOpt) -> {
                float v = valueOpt.orElse(0f);
                float s = startOpt.orElse(0f);
                float e = endOpt.orElse(0f);
                return new AverageTemperatureCondition(isReverse, mode, v, valueOpt.isPresent(), s, startOpt.isPresent(), e, endOpt.isPresent());
            }));

    private final Mode mode;
    private final float value;
    private final boolean valuePresent;
    private final float start;
    private final boolean startPresent;
    private final float end;
    private final boolean endPresent;

    // Default template.
    public AverageTemperatureCondition() {
        super(false);
        this.mode = Mode.BETWEEN;
        this.value = 0f;
        this.valuePresent = false;
        this.start = -1000f;
        this.startPresent = true;
        this.end = 1000f;
        this.endPresent = true;
    }

    /**
     * Constructor.
     *
     * @param isReverse invert result.
     * @param mode comparison mode.
     * @param value single bound.
     * @param valuePresent whether value is provided.
     * @param start range start.
     * @param startPresent whether start is provided.
     * @param end range end.
     * @param endPresent whether end is provided.
     */
    public AverageTemperatureCondition(boolean isReverse, Mode mode, float value, boolean valuePresent, float start, boolean startPresent, float end, boolean endPresent) {
        super(isReverse);
        this.mode = mode;
        this.value = value;
        this.valuePresent = valuePresent;
        this.start = start;
        this.startPresent = startPresent;
        this.end = end;
        this.endPresent = endPresent;
    }

    @Override
    public RecipeConditionType<AverageTemperatureCondition> getType() {
        return TFGRecipeConditions.CLIMATE_AVG_TEMPERATURE;
    }

    @Override
    public boolean isOr() {
        return true;
    }

    // Tooltip (with rounded values)
    @Override
    public Component getTooltips() {
        Component label = Component.translatable("tfg.tooltip.recipe_condition.climate_temp");
        switch (mode) {
            case GT -> {
                long rounded = Math.round(value);
                return label.copy().append(Component.literal(" > " + rounded));
            }
            case LT -> {
                long rounded = Math.round(value);
                return label.copy().append(Component.literal(" < " + rounded));
            }
            case BETWEEN -> {
                float s = Math.min(start, end);
                float e = Math.max(start, end);
                long rs = Math.round(s);
                long re = Math.round(e);
                return label.copy().append(Component.literal(": " + rs + " - " + re));
            }
            default -> {
                return label;
            }
        }
    }

    /**
     * Condition at the machine position.
     *
     * @param recipe current recipe.
     * @param recipeLogic machine recipe logic.
     * @return result with reverse applied.
     */
    @Override
    public boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        var machine = recipeLogic.getMachine();
        var level = machine.getLevel();
        if (!(level instanceof ServerLevel serverLevel))
            return false;

        BlockPos pos = machine.getBlockPos();
        // add the ability to check the Heat Pump temperature otherwise the TFC climate average
        float temperature = EnvironmentSystem.getHeatPumpTemperature(serverLevel, pos)
                .orElseGet(() -> Climate.getAverageTemperature(serverLevel, pos));

        boolean passes;
        switch (mode) {
            case GT -> passes = temperature > value;
            case LT -> passes = temperature < value;
            case BETWEEN -> {
                float s = Math.min(start, end);
                float e = Math.max(start, end);
                passes = temperature > s && temperature < e;
            }
            default -> passes = false;
        }
        return passes;
    }

    @Override
    public AverageTemperatureCondition createTemplate() {
        return new AverageTemperatureCondition();
    }

    // Template factories.

    public static AverageTemperatureCondition greaterThan(float value) {
        return new AverageTemperatureCondition(false, Mode.GT, value, true, 0f, false, 0f, false);
    }

    public static AverageTemperatureCondition lessThan(float value) {
        return new AverageTemperatureCondition(false, Mode.LT, value, true, 0f, false, 0f, false);
    }

    public static AverageTemperatureCondition ofRange(boolean reverse, float start, float end) {
        return new AverageTemperatureCondition(reverse, Mode.BETWEEN, 0f, false, start, true, end, true);
    }
}
