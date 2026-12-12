package su.terrafirmagreg.core.common.data.tfgt;

import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.mojang.serialization.Codec;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.tfgt.recipe.condition.*;
import su.terrafirmagreg.core.common.tfgt.recipe.condition.environment.*;

/**
 * Registry class for TFG custom recipe conditions.
 */
public class TFGRecipeConditions {

    private TFGRecipeConditions() {
    }

    public static RecipeConditionType<AtmosphereCondition> ATMOSPHERE;
    public static RecipeConditionType<PressureCondition> PRESSURE;
    public static RecipeConditionType<TemperatureCondition> TEMPERATURE;
    public static RecipeConditionType<MonthCondition> MONTHS;
    public static RecipeConditionType<SeasonCondition> SEASONS;
    public static RecipeConditionType<AverageTemperatureCondition> CLIMATE_AVG_TEMPERATURE;
    public static RecipeConditionType<AverageRainfallCondition> CLIMATE_AVG_RAINFALL;
    public static RecipeConditionType<GravityCondition> GRAVITY;

    public static RecipeConditionType<AnimalPresentCondition> ANIMAL_PRESENT;

    public static RecipeConditionType<SkyAccessCondition> SKY_ACCESS;
    public static RecipeConditionType<LightLevelCondition> LIGHT_LEVEL;
    public static RecipeConditionType<CrucibleCondition> CRUCIBLE;

    public static void init() {
    }

    static {
        ATMOSPHERE = register("atmosphere", AtmosphereCondition::new, AtmosphereCondition.CODEC);
        PRESSURE = register("pressure", PressureCondition::new, PressureCondition.CODEC);
        TEMPERATURE = register("temperature", TemperatureCondition::new, TemperatureCondition.CODEC);
        MONTHS = register("months", MonthCondition::new, MonthCondition.CODEC);
        SEASONS = register("seasons", SeasonCondition::new, SeasonCondition.CODEC);
        CLIMATE_AVG_TEMPERATURE = register("climate_avg_temperature", AverageTemperatureCondition::new, AverageTemperatureCondition.CODEC);
        CLIMATE_AVG_RAINFALL = register("climate_avg_rainfall", AverageRainfallCondition::new, AverageRainfallCondition.CODEC);
        GRAVITY = register("gravity", GravityCondition::new, GravityCondition.CODEC);
        ANIMAL_PRESENT = register("animal_present", AnimalPresentCondition::new, AnimalPresentCondition.CODEC);
        SKY_ACCESS = register("sky_access", SkyAccessCondition::new, SkyAccessCondition.CODEC);
        LIGHT_LEVEL = register("light_level", LightLevelCondition::new, LightLevelCondition.CODEC);
        CRUCIBLE = register("crucible", CrucibleCondition::new, CrucibleCondition.CODEC);
    }

    private static <T extends RecipeCondition<T>> RecipeConditionType<T> register(
            String name,
            RecipeConditionType.ConditionFactory<T> factory,
            Codec<T> codec) {
        return GTRegistries.RECIPE_CONDITIONS.register(TFGCore.id(name), new RecipeConditionType<>(factory, codec));
    }
}
