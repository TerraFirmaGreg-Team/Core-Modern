package su.terrafirmagreg.core.common.tfgt.recipe.condition.environment;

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
 * Base for recipe conditions that compare an environment value against some bounds.
 */
public abstract class AbstractEnvironmentCondition<C extends AbstractEnvironmentCondition<C>> extends RecipeCondition<C> {

    @FunctionalInterface
    public interface Factory<C> {
        C create(@Nullable Float min, @Nullable Float max);
    }

    public static <C extends AbstractEnvironmentCondition<C>> Codec<C> codec(Factory<C> factory) {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("min").forGetter(cond -> Optional.ofNullable(cond.getMin())),
                Codec.FLOAT.optionalFieldOf("max").forGetter(cond -> Optional.ofNullable(cond.getMax())))
                .apply(instance, (min, max) -> factory.create(min.orElse(null), max.orElse(null))));
    }

    private final RecipeConditionType<C> type;
    private final @Nullable Float min;
    private final @Nullable Float max;
    private final float displayScale;
    private final String displayFormat;

    protected AbstractEnvironmentCondition(RecipeConditionType<C> type, @Nullable Float min, @Nullable Float max,
            float displayScale, String displayFormat) {
        super();
        this.type = type;
        this.min = min;
        this.max = max;
        this.displayScale = displayScale;
        this.displayFormat = displayFormat;
    }

    public @Nullable Float getMin() {
        return min;
    }

    public @Nullable Float getMax() {
        return max;
    }

    protected abstract float getValue(ServerLevel level, BlockPos pos);

    protected abstract String getTranslationKey();

    @Override
    public RecipeConditionType<C> getType() {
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
            return label.copy().append(Component.literal(" < " + format(max)));
        if (max == null)
            return label.copy().append(Component.literal(" > " + format(min)));
        return label.copy().append(Component.literal(": " + format(min) + " - " + format(max)));
    }

    private String format(float value) {
        return String.format(Locale.ROOT, displayFormat, value * displayScale);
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
    public C createTemplate() {
        return type.factory.createDefault();
    }
}
