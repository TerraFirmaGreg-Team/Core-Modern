package su.terrafirmagreg.core.common.tfgt.recipe.condition;

import java.util.Arrays;

import com.gregtechceu.gtceu.api.recipe.RecipeCondition;

import net.minecraft.resources.ResourceLocation;

import su.terrafirmagreg.core.common.tfgt.recipe.condition.environment.AtmosphereCondition;
import su.terrafirmagreg.core.common.tfgt.recipe.condition.environment.GravityCondition;
import su.terrafirmagreg.core.common.tfgt.recipe.condition.environment.PressureCondition;
import su.terrafirmagreg.core.common.tfgt.recipe.condition.environment.TemperatureCondition;

/**
 * Exposed core condition to KubeJS as "TFGConditions".
 * Usage: {@code recipe.addCondition(TFGConditions.oxygenated(false))}
 * To invert a condition, wrap it with {@link #not}:
 * {@code recipe.addCondition(TFGConditions.not(TFGConditions.skyAccess()))}
 */

@SuppressWarnings("unused")
public final class TFGConditions {

    private TFGConditions() {
    }

    //

    public static RecipeCondition<?> atmosphere(String atmosphere) {
        return AtmosphereCondition.of(atmosphere);
    }

    //

    public static RecipeCondition<?> temperatureRange(float min, float max) {
        return new TemperatureCondition(Math.min(min, max), Math.max(min, max));
    }

    public static RecipeCondition<?> temperatureGreaterThan(float value) {
        return new TemperatureCondition(value, null);
    }

    public static RecipeCondition<?> temperatureLessThan(float value) {
        return new TemperatureCondition(null, value);
    }

    //

    public static RecipeCondition<?> pressureRange(float min, float max) {
        return new PressureCondition(Math.min(min, max), Math.max(min, max));
    }

    public static RecipeCondition<?> pressureGreaterThan(float value) {
        return new PressureCondition(value, null);
    }

    public static RecipeCondition<?> pressureLessThan(float value) {
        return new PressureCondition(null, value);
    }

    //

    public static RecipeCondition<?> gravityRange(float start, float end) {
        return new GravityCondition(Math.min(start, end), Math.max(start, end));
    }

    public static RecipeCondition<?> gravityGreaterThan(float value) {
        return new GravityCondition(value, null);
    }

    public static RecipeCondition<?> gravityLessThan(float value) {
        return new GravityCondition(null, value);
    }

    //

    public static RecipeCondition<?> skyAccess() {
        return new SkyAccessCondition(false);
    }

    public static RecipeCondition<?> lightLevel(int minLight) {
        return new LightLevelCondition(false, minLight);
    }

    //

    public static RecipeCondition<?> months(String... monthNames) {
        return MonthCondition.ofMonths(false, Arrays.asList(monthNames));
    }

    public static RecipeCondition<?> monthsRange(String start, String end) {
        return MonthCondition.ofRange(false, start, end);
    }

    //

    public static RecipeCondition<?> seasons(String... seasonNames) {
        return SeasonCondition.ofSeasons(false, Arrays.asList(seasonNames));
    }

    public static RecipeCondition<?> seasonsRange(String start, String end) {
        return SeasonCondition.ofRange(false, start, end);
    }

    //

    public static RecipeCondition<?> climateAvgTemperatureRange(float start, float end) {
        return AverageTemperatureCondition.ofRange(false, start, end);
    }

    public static RecipeCondition<?> climateAvgTemperatureGreaterThan(float value) {
        return AverageTemperatureCondition.greaterThan(value);
    }

    public static RecipeCondition<?> climateAvgTemperatureLessThan(float value) {
        return AverageTemperatureCondition.lessThan(value);
    }

    //

    public static RecipeCondition<?> climateAvgRainfallRange(float start, float end) {
        return AverageRainfallCondition.ofRange(false, start, end);
    }

    public static RecipeCondition<?> climateAvgRainfallGreaterThan(float value) {
        return AverageRainfallCondition.greaterThan(value);
    }

    public static RecipeCondition<?> climateAvgRainfallLessThan(float value) {
        return AverageRainfallCondition.lessThan(value);
    }

    //

    public static RecipeCondition<?> animalPresent(String animalType) {
        return new AnimalPresentCondition(false, animalType, null);
    }

    public static RecipeCondition<?> animalPresentEntity(String entityTypeId) {
        return AnimalPresentCondition.ofEntityType(entityTypeId);
    }

    //

    public static RecipeCondition<?> crucible(String crucibleId) {
        ResourceLocation id = ResourceLocation.tryParse(crucibleId);
        if (id == null)
            throw new IllegalArgumentException("Invalid crucible id: " + crucibleId);
        return new CrucibleCondition(false, id);
    }

    // Inversion

    public static RecipeCondition<?> not(RecipeCondition<?> condition) {
        condition.setReverse(!condition.isReverse());
        return condition;
    }
}
