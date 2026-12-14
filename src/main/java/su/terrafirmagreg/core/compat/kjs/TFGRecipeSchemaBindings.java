package su.terrafirmagreg.core.compat.kjs;

import java.util.Arrays;

import com.gregtechceu.gtceu.integration.kjs.recipe.GTRecipeSchema.GTRecipeJS;

import net.minecraft.resources.ResourceLocation;

import su.terrafirmagreg.core.common.tfgt.recipe.condition.*;
import su.terrafirmagreg.core.common.tfgt.recipe.condition.environment.*;

/**
 * KubeJS recipe schema bindings for TFG.
 */
@SuppressWarnings("unused")
public final class TFGRecipeSchemaBindings {

    // Environment Conditions.
    public static GTRecipeJS isOxygenated(GTRecipeJS recipe, boolean isOxygenated) {
        if (!isOxygenated)
            throw new IllegalArgumentException("isOxygenated(false) is not supported");
        return recipe.addCondition(AtmosphereCondition.breathable());
    }

    public static GTRecipeJS isInert(GTRecipeJS recipe) {
        return recipe.addCondition(AtmosphereCondition.inert());
    }

    public static GTRecipeJS hasAtmosphere(GTRecipeJS recipe, String atmosphere) {
        return recipe.addCondition(AtmosphereCondition.of(atmosphere));
    }

    public static GTRecipeJS isVacuum(GTRecipeJS recipe) {
        return recipe.addCondition(AtmosphereCondition.vacuum());
    }

    public static GTRecipeJS notAtmosphere(GTRecipeJS recipe, String atmosphere) {
        return recipe.addCondition(AtmosphereCondition.notAtmosphere(atmosphere));
    }

    public static GTRecipeJS pressure(GTRecipeJS recipe, Float min, Float max) {
        return recipe.addCondition(new PressureCondition(min, max));
    }

    public static GTRecipeJS temperature(GTRecipeJS recipe, Float min, Float max) {
        return recipe.addCondition(new TemperatureCondition(min, max));
    }

    public static GTRecipeJS gravity(GTRecipeJS recipe, Float min, Float max) {
        return recipe.addCondition(new GravityCondition(min, max));
    }

    // Month Conditions.
    public static GTRecipeJS months(GTRecipeJS recipe, String... monthNames) {
        return recipe.addCondition(MonthCondition.ofMonths(false, Arrays.asList(monthNames)));
    }

    public static GTRecipeJS months(GTRecipeJS recipe, boolean reverse, String... monthNames) {
        return recipe.addCondition(MonthCondition.ofMonths(reverse, Arrays.asList(monthNames)));
    }

    public static GTRecipeJS monthsRange(GTRecipeJS recipe, String start, String end) {
        return recipe.addCondition(MonthCondition.ofRange(false, start, end));
    }

    public static GTRecipeJS monthsRange(GTRecipeJS recipe, String start, String end, boolean reverse) {
        return recipe.addCondition(MonthCondition.ofRange(reverse, start, end));
    }

    // Season Conditions.
    public static GTRecipeJS seasons(GTRecipeJS recipe, String... seasonNames) {
        return recipe.addCondition(SeasonCondition.ofSeasons(false, Arrays.asList(seasonNames)));
    }

    public static GTRecipeJS seasons(GTRecipeJS recipe, boolean reverse, String... seasonNames) {
        return recipe.addCondition(SeasonCondition.ofSeasons(reverse, Arrays.asList(seasonNames)));
    }

    public static GTRecipeJS seasonsRange(GTRecipeJS recipe, String start, String end) {
        return recipe.addCondition(SeasonCondition.ofRange(false, start, end));
    }

    public static GTRecipeJS seasonsRange(GTRecipeJS recipe, String start, String end, boolean reverse) {
        return recipe.addCondition(SeasonCondition.ofRange(reverse, start, end));
    }

    // Temperature Conditions.
    public static GTRecipeJS climateAvgTemperatureRange(GTRecipeJS recipe, float start, float end) {
        return recipe.addCondition(AverageTemperatureCondition.ofRange(false, start, end));
    }

    public static GTRecipeJS climateAvgTemperatureRange(GTRecipeJS recipe, float start, float end, boolean reverse) {
        return recipe.addCondition(AverageTemperatureCondition.ofRange(reverse, start, end));
    }

    public static GTRecipeJS climateAvgTemperatureGreaterThan(GTRecipeJS recipe, float value) {
        return recipe.addCondition(AverageTemperatureCondition.greaterThan(value));
    }

    public static GTRecipeJS climateAvgTemperatureLessThan(GTRecipeJS recipe, float value) {
        return recipe.addCondition(AverageTemperatureCondition.lessThan(value));
    }

    // Rainfall Conditions.
    public static GTRecipeJS climateAvgRainfallRange(GTRecipeJS recipe, float start, float end) {
        return recipe.addCondition(AverageRainfallCondition.ofRange(false, start, end));
    }

    public static GTRecipeJS climateAvgRainfallRange(GTRecipeJS recipe, float start, float end, boolean reverse) {
        return recipe.addCondition(AverageRainfallCondition.ofRange(reverse, start, end));
    }

    public static GTRecipeJS climateAvgRainfallGreaterThan(GTRecipeJS recipe, float value) {
        return recipe.addCondition(AverageRainfallCondition.greaterThan(value));
    }

    public static GTRecipeJS climateAvgRainfallLessThan(GTRecipeJS recipe, float value) {
        return recipe.addCondition(AverageRainfallCondition.lessThan(value));
    }

    // Animal Present Conditions
    public static GTRecipeJS animalPresent(GTRecipeJS recipe, String animalType) {
        return recipe.addCondition(new AnimalPresentCondition(false, animalType, null));
    }

    public static GTRecipeJS animalPresentEntity(GTRecipeJS recipe, String entityTypeId) {
        return recipe.addCondition(AnimalPresentCondition.ofEntityType(entityTypeId));
    }

    public static GTRecipeJS animalPresentEntity(GTRecipeJS recipe, String entityTypeId, boolean reverse) {
        return recipe.addCondition(new AnimalPresentCondition(
                reverse, "any", ResourceLocation.tryParse(entityTypeId)));
    }
}
