package su.terrafirmagreg.core.common.tfgt.recipe.condition;

import java.util.Locale;
import java.util.Optional;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/**
 * Base for recipe conditions that compare a value against some bounds.
 */
public abstract class AbstractRangeCondition<T extends AbstractRangeCondition<T>> extends RecipeCondition<T> {

    @FunctionalInterface
    public interface Factory<T> {
        T create(@Nullable Float min, @Nullable Float max);
    }

    public static <T extends AbstractRangeCondition<T>> Codec<T> codec(Factory<T> factory) {
        return RecordCodecBuilder.<T>create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("min").forGetter(condition -> minOf(condition)),
                Codec.FLOAT.optionalFieldOf("max").forGetter(condition -> maxOf(condition)))
                .apply(instance, (min, max) -> factory.create(min.orElse(null), max.orElse(null))));
    }

    protected static <T extends AbstractRangeCondition<T>> Codec<T> codecWithReverse(Factory<T> factory) {
        return RecordCodecBuilder.<T>create(instance -> RecipeCondition.isReverse(instance)
                .and(Codec.FLOAT.optionalFieldOf("min").forGetter(condition -> minOf(condition)))
                .and(Codec.FLOAT.optionalFieldOf("max").forGetter(condition -> maxOf(condition)))
                .apply(instance, (isReverse, min, max) -> {
                    T condition = factory.create(min.orElse(null), max.orElse(null));
                    condition.setReverse(isReverse);
                    return condition;
                }));
    }

    private static Optional<Float> minOf(AbstractRangeCondition<?> condition) {
        return Optional.ofNullable(condition.min);
    }

    private static Optional<Float> maxOf(AbstractRangeCondition<?> condition) {
        return Optional.ofNullable(condition.max);
    }

    private final RecipeConditionType<T> type;
    private final @Nullable Float min;
    private final @Nullable Float max;

    protected AbstractRangeCondition(RecipeConditionType<T> type, @Nullable Float min, @Nullable Float max) {
        super();
        this.type = type;
        this.min = min;
        this.max = max;
    }

    protected abstract float getValue(ServerLevel level, BlockPos pos);

    protected abstract String getTranslationKey();

    protected String formatValue(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    @Override
    public RecipeConditionType<T> getType() {
        return type;
    }

    @Override
    public boolean isOr() {
        return true;
    }

    @Override
    public Component getTooltips() {
        Component label = Component.translatable(getTranslationKey());
        if (min == null && max == null)
            return label;
        if (min == null)
            return label.copy().append(Component.literal(" < " + formatValue(max)));
        if (max == null)
            return label.copy().append(Component.literal(" > " + formatValue(min)));
        return label.copy().append(Component.literal(": "))
                .append(Component.translatable("tfg.tooltip.recipe_condition.range", formatValue(min), formatValue(max)));
    }

    @Override
    protected boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        var machine = recipeLogic.getMachine();
        var level = machine.getLevel();
        if (!(level instanceof ServerLevel serverLevel))
            return false;

        float value = getValue(serverLevel, machine.getBlockPos());
        return (min == null || value > min) && (max == null || value < max);
    }

    @Override
    public T createTemplate() {
        return type.factory.createDefault();
    }
}
