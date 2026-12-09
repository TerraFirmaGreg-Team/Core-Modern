package su.terrafirmagreg.core.config;

import static su.terrafirmagreg.core.TFGCore.LOGGER;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

import net.dries007.tfc.util.Metal;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;

import earth.terrarium.adastra.api.planets.Planet;

import su.terrafirmagreg.core.config.tools.PropickConfig;
import su.terrafirmagreg.core.config.tools.RenderingPropickConfig;
import su.terrafirmagreg.core.world.WorldgenData;

/**
 * Server Config - Synced from server to client, can have default config settings be customized by users. - Default to
 * this config for most things, and only use client/common when appropriate.
 */
public final class ServerConfig {

    private static final List<ResourceKey<Level>> planetDimensions = List.of(Planet.EARTH_ORBIT, Planet.MOON_ORBIT,
            Planet.MARS_ORBIT, Planet.VENUS_ORBIT, Planet.MERCURY_ORBIT, Planet.GLACIO_ORBIT, Planet.MOON, Planet.MARS,
            Planet.VENUS, Planet.MERCURY, Planet.GLACIO);
    public final HashMap<ResourceKey<Level>, ForgeConfigSpec.BooleanValue> glidersWorkOnPlanets;

    public final ForgeConfigSpec.BooleanValue enableQuestBroadcasts;

    public final PropickConfig copperPropickConfig;
    public final PropickConfig bronzePropickConfig;
    public final PropickConfig wroughtIronPropickConfig;
    public final PropickConfig steelPropickConfig;
    public final PropickConfig blackSteelPropickConfig;
    public final RenderingPropickConfig blueSteelPropickConfig;
    public final RenderingPropickConfig redSteelPropickConfig;

    public final ForgeConfigSpec.IntValue CHAMELEON_SPRAY_CAN_CAPACITY;
    public final ForgeConfigSpec.IntValue CHAMELEON_SPRAY_CAN_COST_PER_OPERATION;
    public final ForgeConfigSpec.DoubleValue CHAMELEON_SPRAY_CAN_BULK_MULTIPLIER;

    public final ForgeConfigSpec.IntValue GLASSBLOWING_COOLDOWN;
    public final ForgeConfigSpec.IntValue GLASSBLOWING_DURATION;

    public final ForgeConfigSpec.DoubleValue QUERN_STRESS_IMPACT;
    public final ForgeConfigSpec.IntValue QUERN_STRESS_LIMIT;
    public final ForgeConfigSpec.IntValue QUERN_RPM_LIMIT;
    public final ForgeConfigSpec.DoubleValue BELLOWS_STRESS_IMPACT;
    public final ForgeConfigSpec.IntValue BELLOWS_STRESS_LIMIT;
    public final ForgeConfigSpec.IntValue BELLOWS_RPM_LIMIT;
    public final ForgeConfigSpec.DoubleValue COMPOSTER_STRESS_IMPACT;
    public final ForgeConfigSpec.IntValue COMPOSTER_STRESS_LIMIT;
    public final ForgeConfigSpec.IntValue COMPOSTER_RPM_LIMIT;

    public final ForgeConfigSpec.IntValue gasBurnerCapacity;
    public final ForgeConfigSpec.DoubleValue gasBurnerHeatDelta;
    public final ForgeConfigSpec.DoubleValue gasBurnerCoolDelta;

    public final ForgeConfigSpec.DoubleValue fireBoxEfficiencyMultiplier;
    public final ForgeConfigSpec.DoubleValue fireBoxHeatDelta;
    public final ForgeConfigSpec.DoubleValue fireBoxCoolDelta;
    public final ForgeConfigSpec.IntValue fireBoxTopOvenHeatLoss;

    public final ForgeConfigSpec.IntValue HARVEST_BASKET_RANGE;

    public final ForgeConfigSpec.ConfigValue<List<? extends String>> SYRINGE_BLACKLIST;

    public final ForgeConfigSpec.BooleanValue finiteContinents;
    public final ForgeConfigSpec.ConfigValue<String> mountainScalingOverride;
    public final ForgeConfigSpec.BooleanValue snowCaps;
    public final ForgeConfigSpec.DoubleValue mountainMacroVariation;
    public final ForgeConfigSpec.DoubleValue mountainMacroVariationScale;
    public final ForgeConfigSpec.DoubleValue mountainTextureAmplitude;
    public final ForgeConfigSpec.DoubleValue mountainTextureFrequency;

    public final ForgeConfigSpec.IntValue sandAccumulateChance;
    public final ForgeConfigSpec.IntValue sandDecumulateChance;
    public final ForgeConfigSpec.BooleanValue enableVenusAcidFire;
    public final ForgeConfigSpec.BooleanValue enableSnowCorrection;
    public final ForgeConfigSpec.IntValue snowMaxAccumulationOnUpdate;
    public final ForgeConfigSpec.BooleanValue enableTFGFoodDebuffs;
    public final ForgeConfigSpec.BooleanValue enableTFGFoodBuffs;
    public final ForgeConfigSpec.IntValue javelinLeashMaxDistance;

    public final ForgeConfigSpec.BooleanValue enableBeneathMiningRestrictions;
    public final ForgeConfigSpec.IntValue disabledBeneathMiningYLevel;
    public final ForgeConfigSpec.BooleanValue enableHotPlanetMiningRestrictions;

    // Atmosphere system config
    public final ForgeConfigSpec.IntValue atmosphereMaxHorizontalDimension;
    public final ForgeConfigSpec.IntValue atmosphereRevalidationBaseTicks;

    ServerConfig(ForgeConfigSpec.Builder builder) {
        builder.push("quests");
        enableQuestBroadcasts = builder
                .comment("Enables announcing certain quests in chat when players complete them.")
                .define("enableQuestBroadcasts", false);
        builder.pop().push("hang_glider");

        glidersWorkOnPlanets = new HashMap<>();
        for (ResourceKey<Level> dimension : planetDimensions) {

            String dimensionName = dimension.location().getPath();
            String dimensionPath = "can_glide_on_" + dimensionName;
            glidersWorkOnPlanets.put(dimension, builder
                    .comment(String.format("\nIf true, gliders will function in the Ad Astra dimension %s",
                            ConfigHelpers.toTitleCase(dimensionName)))
                    .define(dimensionPath, false));
        }

        builder.pop().push("prospector_picks").push("copper");
        copperPropickConfig = PropickConfig.build(builder, Metal.Default.COPPER, 15, 5);
        builder.pop().push("bronze");
        bronzePropickConfig = PropickConfig.build(builder, Metal.Default.BRONZE, 20, 8);
        builder.pop().push("wrought_iron");
        wroughtIronPropickConfig = PropickConfig.build(builder, Metal.Default.WROUGHT_IRON, 30, 10);
        builder.pop().push("steel");
        steelPropickConfig = PropickConfig.build(builder, Metal.Default.STEEL, 40, 12);
        builder.pop().push("black_steel");
        blackSteelPropickConfig = PropickConfig.build(builder, Metal.Default.BLACK_STEEL, 50, 15);
        builder.pop().push("blue_steel");
        blueSteelPropickConfig = RenderingPropickConfig.build(builder, Metal.Default.BLUE_STEEL, 75, 15, true);
        builder.pop().push("red_steel");
        redSteelPropickConfig = RenderingPropickConfig.build(builder, Metal.Default.RED_STEEL, 50, 25, false);

        builder.pop(2).push("harvest_basket");
        HARVEST_BASKET_RANGE = builder
                .comment("\nRadius of the harvest basket collection. Set to 0 to disable. Default: 7")
                .defineInRange("HarvestBasketRange", 7, 0, 20);

        builder.pop().push("syringe_blacklist");
        SYRINGE_BLACKLIST = builder
                .comment("\nBlacklist of entity IDs that cannot be sampled by the DNA syringe. Can be empty.")
                .defineListAllowEmpty(
                        "syringeBlacklist", List.of(),
                        o -> {
                            if (!(o instanceof String s))
                                return false;
                            ResourceLocation id = ResourceLocation.tryParse(s);
                            if (id == null) {
                                LOGGER.warn("[TFG Config] Invalid entity ID syntax in syringeBlacklist: {}", s);
                                return false;
                            }
                            if (!ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
                                LOGGER.warn("[TFG Config] Unknown entity ID in syringeBlacklist: {}", id);
                                return false;
                            }
                            return true;
                        });

        builder.pop().push("world_generation");
        finiteContinents = builder
                .comment("\nRestricts the continent generation to one \"cycle\" of the climates.\nEverything outside of that area becomes ocean.")
                .define("finite_continents", false);
        mountainScalingOverride = builder
                .comment("""
                        Mountain scaling override. Normally the version used during world\s
                        creation is stored in SavedData and used automatically. Set an entry here to force\s
                        a specific scaling regardless of what was recorded at generation time.\s
                        Changing this for an existing world can cause chunk boundary artifacts.\s
                        "None" is the most performant and will result in mountains\s
                        similar in height to base TerraFirmaCraft, while "High" can reach around\s
                        750 blocks tall and will have a higher performance impact.\s
                        Valid values: unset,\s""" +
                        WorldgenData.ALL_SCALINGS.values().stream().map(WorldgenData.MountainScaling::id).collect(Collectors.joining(", ")))
                .define("mountainScalingOverride", "unset",
                        o -> {
                            if (!(o instanceof String s))
                                return false;
                            if (s.equals("unset"))
                                return true;
                            if (!WorldgenData.ALL_SCALINGS.containsKey(s)) {
                                LOGGER.warn("[TFG Config] Unknown mountain scaling ID in mountainScalingOverride: {}", s);
                                return false;
                            }
                            return true;
                        });
        snowCaps = builder
                .comment("\nIf true, all mountains will generate snow caps regardless of the surrounding climate. Has no effect if \"mountainScalingOverride\" is set to \"none\".")
                .define("snowCaps", true);
        mountainMacroVariation = builder
                .comment("\nAdds large scale variation to overall peak height along a mountain range, so " +
                        "some massifs tower over their neighbors and others are noticeably lower, rather " +
                        "than a uniform ridgeline of similar-height peaks. 0 disables this.")
                .defineInRange("mountainMacroVariation", 1.5, 0.0, 5.0);
        mountainMacroVariationScale = builder
                .comment("\nControls how wide each tall/short stretch produced by macroVariation is. Lower " +
                        "values make each section wider and more spread out, higher values pack them closer together.")
                .defineInRange("mountainMacroVariationScale", 1.0, 0.1, 5.0);
        mountainTextureAmplitude = builder
                .comment("\nAmplitude of TFC's fine-grained surface texture noise applied everywhere on these " +
                        "biomes. Distinct from erosionNoise (which only affects slopes/peaks).")
                .defineInRange("mountainTextureNoiseAmplitude", 50.0, 0.0, 100.0);
        mountainTextureFrequency = builder
                .comment("\nFrequency of the surface texture noise. Lower values produce larger surface " +
                        "undulations, higher values produce finer, rockier texture.")
                .defineInRange("mountainTextureNoiseFrequency", 1.2, 0.05, 4.0);

        builder.pop().push("mars_climate");
        sandAccumulateChance = builder
                .comment("\nThe chance that sand piles will accumulate during a sandstorm. Lower values = faster sand pile accumulation, but also more block updates (aka lag).")
                .defineInRange("sandAccumulateChance", 20, 1, Integer.MAX_VALUE);

        sandDecumulateChance = builder
                .comment("\nThe chance that sand piles will decumulate during a sandstoem. Lower values = faster sand dispersal, but also more block updates (aka lag).")
                .defineInRange("sandDecumulateChance", 36, 1, Integer.MAX_VALUE);

        builder.pop().push("venus_climate");
        enableVenusAcidFire = builder
                .comment("\nEnables acid rain on Venus setting fire to blocks that are not in the #tfg:venus_fire_immune tag (Low performance impact mostly from the block updates of burning blocks.")
                .define("enableVenusAcidFire", true);

        builder.pop().push("overworld_climate");
        enableSnowCorrection = builder
                .comment("\nEnables instant snow and ice removal as chunks are loaded in and the temperature is warm enough.")
                .define("enableSnowCorrection", true);
        snowMaxAccumulationOnUpdate = builder
                .comment("\nThe maximum amount of snow update to apply for each correction tick")
                .defineInRange("snowMaxAccumulationOnUpdate", 256, 1, Integer.MAX_VALUE);

        builder.pop().push("tfg_food_effects");
        enableTFGFoodDebuffs = builder
                .comment("\nEnables TFG food debuff effects. Allows receiving harmful effects from contaminants like Toxins, or transient nutrients like Freezing.")
                .define("enableTFGFoodDebuffs", true);
        enableTFGFoodBuffs = builder
                .comment("\nEnables TFG food buff effects. Allows receiving helpful effects from nutrients like Fruits, or transient nutrients like Fulfilling.")
                .define("enableTFGFoodBuffs", true);

        javelinLeashMaxDistance = builder
                .comment("\nThe maximum distance a javelin can travel from the player when leashed before it stops (in blocks). Default: 16")
                .defineInRange("javelinLeashMaxDistance", 16, 1, 64);

        builder.pop().push("mining_restrictions");
        enableBeneathMiningRestrictions = builder
                .comment("\nEnables restrictions on automatic mining machines in the Beneath.")
                .define("enableBeneathMiningRestrictions", true);
        disabledBeneathMiningYLevel = builder
                .comment("\nBelow this Y level, single block gregtech miners and create contraptions cannot mine ores.")
                .defineInRange("disabledBeneathMiningYLevel", 80, 1, Integer.MAX_VALUE);
        enableHotPlanetMiningRestrictions = builder
                .comment("\nEnables restrictions on automatic mining machines on hot planets.")
                .define("enableHotPlanetMiningRestrictions", true);

        builder.pop().push("chameleon_spray_can");
        CHAMELEON_SPRAY_CAN_CAPACITY = builder
                .comment("\nThe maximum Prismatic Paint capacity of the Chameleon Spray Can (in mB). Default: 8000")
                .defineInRange("chameleonSprayCanCapacity", 2000, 1, Integer.MAX_VALUE);

        CHAMELEON_SPRAY_CAN_COST_PER_OPERATION = builder
                .comment("\nThe amount of Prismatic Paint consumed per block/entity recolored (in mB). Default: 1")
                .defineInRange("chameleonSprayCanCostPerOperation", 1, 0, Integer.MAX_VALUE);

        CHAMELEON_SPRAY_CAN_BULK_MULTIPLIER = builder
                .comment("\nThe fluid consumption multiplier applied when chain-painting/bulk-painting blocks (e.g. 0.85 equals a 15% discount). Set to 1.0 to disable discounts.")
                .defineInRange("chameleonSprayCanBulkMultiplier", 1.0, 0.0, 10.0);

        builder.pop().push("glassblowing");
        GLASSBLOWING_COOLDOWN = builder
                .comment("\nBase glassblowing cooldown in ticks. Default: 20, min: 2, max: maxInt")
                .defineInRange("baseGlassblowingCooldown", 20, 2, Integer.MAX_VALUE);
        GLASSBLOWING_DURATION = builder
                .comment("\nBase glassblowing duration in ticks. Default: 40, min: 2, max: maxInt")
                .defineInRange("baseGlassblowingDuration", 40, 2, Integer.MAX_VALUE);

        builder.pop().push("tfc_create_compatibility");
        QUERN_STRESS_IMPACT = builder
                .comment("\nStress impact multiplier for the quern. Default: 0.25, min: 0, max: 64")
                .defineInRange("quernStressImpact", 0.25, 0, 64);
        QUERN_RPM_LIMIT = builder
                .comment("\nRPM limit of the quern. Values over 32 may lead to broken animations! Default: 32, min: 1, max: intMax")
                .defineInRange("quernRpmLimit", 32, 1, Integer.MAX_VALUE);
        QUERN_STRESS_LIMIT = builder
                .comment("\nStress limit of the quern. Default: 8, min: 1, max: intMax")
                .defineInRange("quernStressLimit", 8, 1, Integer.MAX_VALUE);
        BELLOWS_STRESS_IMPACT = builder
                .comment("\nStress impact multiplier for the bellows. Default: 0.5, min: 0, max: 64")
                .defineInRange("bellowsStressImpact", 0.5, 0, 64);
        BELLOWS_STRESS_LIMIT = builder
                .comment("\nStress limit of the bellows. Default: 8, min: 1, max: intMax")
                .defineInRange("bellowsStressLimit", 8, 1, Integer.MAX_VALUE);
        BELLOWS_RPM_LIMIT = builder
                .comment("\nRPM limit of the bellows. Values over 16 may lead to broken animations! Default: 16, min: 1, max: intMax")
                .defineInRange("bellowsRpmLimit", 16, 1, Integer.MAX_VALUE);
        COMPOSTER_STRESS_IMPACT = builder
                .comment("\nStress impact multiplier for the compost tumbler. Default: 0.25, min: 0, max: 64")
                .defineInRange("composterStressImpact", 0.25, 0, 64);
        COMPOSTER_STRESS_LIMIT = builder
                .comment("\nStress limit of the compost tumbler. Default: 8, min: 1, max: intMax")
                .defineInRange("composterStressLimit", 8, 1, Integer.MAX_VALUE);
        COMPOSTER_RPM_LIMIT = builder
                .comment(
                        "\nRPM limit of the compost tumbler. Values over 32 may lead to broken animations! RPM does not have any affect on the compost tumbler functionality. Default: 32, min: 1, max: intMax")
                .defineInRange("composterRpmLimit", 32, 1, Integer.MAX_VALUE);

        builder.pop().push("gas_burner");
        gasBurnerCapacity = builder
                .comment("\nFluid capacity of the gas burner in mB. Default: 4000, min: 1000, max: 100000")
                .defineInRange("gasBurnerCapacity", 4000, 1000, 100000);
        gasBurnerHeatDelta = builder
                .comment("\nHow quickly the gas burner raises in temperature. Default: 4.0, min: 0.1, max: intMax")
                .defineInRange("gasBurnerHeatDelta", 4.0, 0.1, Integer.MAX_VALUE);
        gasBurnerCoolDelta = builder
                .comment("\nHow quickly the gas burner lowers in temperature. Default: 2.0, min: 0.1, max: intMax")
                .defineInRange("gasBurnerCoolDelta", 2.0, 0.1, Integer.MAX_VALUE);

        builder.pop().push("atmosphere_system");

        atmosphereMaxHorizontalDimension = builder
                .comment("\nMaximum horizontal distance (in blocks) that environment rooms can extend from the machine.")
                .defineInRange("maxHorizontalDimension", 128, 16, 512);

        atmosphereRevalidationBaseTicks = builder
                .comment("\nBase delay (in ticks) between room revalidation checks. Larger rooms get longer delays.")
                .defineInRange("revalidationBaseTicks", 10, 1, 100);

        builder.pop().push("Fire Box");
        fireBoxEfficiencyMultiplier = builder
                .comment("\nHow efficiently the fire box uses fuel and air ticks. Default: 1.5, min: 0.1, max: intMax")
                .defineInRange("Fire Box Efficiency Multiplier", 1.5, 0.1, Integer.MAX_VALUE);
        fireBoxHeatDelta = builder
                .comment("\nHow quickly the fire box raises in temperature. Default: 3.0, min: 0.1, max: intMax")
                .defineInRange("Fire Box Heat Delta", 3.0, 0.1, Integer.MAX_VALUE);
        fireBoxCoolDelta = builder
                .comment("\nHow quickly the fire box lowers in temperature. Default: 2.0, min: 0.1, max: intMax")
                .defineInRange("Fire Box Cool Delta", 2.0, 0.1, Integer.MAX_VALUE);
        fireBoxTopOvenHeatLoss = builder
                .comment("\nHow much heat is lost when fire box top ovens spread their heat to other blocks (in C). Default: 300, min: 100, max: intMax")
                .defineInRange("Fire Box Top Oven Heat Loss", 300, 100, Integer.MAX_VALUE);

        builder.pop();
    }
}
