package su.terrafirmagreg.core.compat.emi;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.gregtechceu.gtceu.api.block.OreBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.registries.ForgeRegistries;

import su.terrafirmagreg.core.TFGCore;

public final class OreVeinInfoLoader {

    private static final Map<String, String> PLANETS = ImmutableMap.of(
            "earth", "minecraft:overworld",
            "mars", "ad_astra:mars",
            "moon", "ad_astra:moon",
            "nether", "minecraft:the_nether",
            "venus", "ad_astra:venus");
    private static final List<String> PLANET_ORDER = List.copyOf(PLANETS.keySet());
    private static final PathMatcher VEIN_FILE = FileSystems.getDefault().getPathMatcher("glob:*/vein/*.json");
    private static final String[] PROJECTED_INFO = { "tfg.emi.ore_veins.projected.emi.0", "tfg.emi.ore_veins.projected.emi.1" };

    public static List<OreVeinInfoRecipe> load() {
        Path worldgen = Minecraft.getInstance().gameDirectory.toPath().resolve("kubejs/data/tfg/worldgen");
        Path configured = worldgen.resolve("configured_feature");
        List<OreVeinInfoRecipe> recipes = new ArrayList<>();

        try (var files = Files.walk(configured, 3)) {
            var veins = files.map(configured::relativize)
                    .filter(VEIN_FILE::matches)
                    .sorted(Comparator.comparingInt(OreVeinInfoLoader::planetOrder).thenComparing(Path::toString))
                    .toList();
            for (Path vein : veins) {
                String planet = vein.getName(0).toString();
                String fileName = vein.getFileName().toString();
                String id = fileName.substring(0, fileName.length() - ".json".length());
                try {
                    recipes.add(parseVein(id, planet, read(configured.resolve(vein)), read(worldgen.resolve("placed_feature").resolve(vein))));
                } catch (Exception ex) {
                    TFGCore.LOGGER.error("Failed to read ore vein {}: {}", vein, ex.getMessage());
                }
            }
        } catch (Exception ex) {
            TFGCore.LOGGER.warn("Failed to list ore veins in {}: {}", configured, ex.getMessage());
        }
        return recipes;
    }

    private static int planetOrder(Path vein) {
        int index = PLANET_ORDER.indexOf(vein.getName(0).toString());
        return index == -1 ? PLANET_ORDER.size() : index;
    }

    private static JsonObject read(Path file) throws IOException {
        if (!Files.isRegularFile(file))
            return new JsonObject();
        try (Reader reader = Files.newBufferedReader(file)) {
            return GsonHelper.parse(reader);
        }
    }

    private static OreVeinInfoRecipe parseVein(String id, String planet, JsonObject vein, JsonObject placed) {
        var config = GsonHelper.getAsJsonObject(vein, "config");
        var blocks = GsonHelper.getAsJsonArray(config, "blocks");
        boolean project = GsonHelper.getAsBoolean(config, "project");
        String biomeTag = config.has("biomes") ? GsonHelper.getAsString(config, "biomes").replaceFirst("^#", "") : null;
        var climate = climate(placed);

        return new OreVeinInfoRecipe(id, PLANETS.getOrDefault(planet, "ad_astra:" + planet),
                GsonHelper.getAsInt(config, "rarity"), GsonHelper.getAsDouble(config, "density"),
                GsonHelper.getAsInt(config, "min_y"), GsonHelper.getAsInt(config, "max_y"),
                GsonHelper.getAsInt(config, "size", 0), GsonHelper.getAsInt(config, "height", 0), GsonHelper.getAsInt(config, "radius", 0),
                GsonHelper.getAsBoolean(config, "near_lava"), project, GsonHelper.getAsBoolean(config, "project_offset"),
                GsonHelper.getAsInt(GsonHelper.getAsJsonObject(config, "indicator"), "depth"),
                blocks.asList().stream()
                        .map(b -> GsonHelper.getAsJsonArray(b.getAsJsonObject(), "replace").get(0).getAsString())
                        .toArray(String[]::new),
                parseOres(GsonHelper.getAsJsonArray(blocks.get(0).getAsJsonObject(), "with"), id),
                biomeTag, biomeTag == null ? null : expandBiomeTag(biomeTag),
                nullableInt(climate, "min_rainfall"), nullableInt(climate, "max_rainfall"),
                nullableInt(climate, "min_temperature"), nullableInt(climate, "max_temperature"),
                project ? PROJECTED_INFO : null);
    }

    // Weights of a vein are identical for every rock, so the first entry is enough. Raw ore blocks are not counted.
    private static OreVeinInfoRecipe.WeightedBlock[] parseOres(JsonArray with, String veinId) {
        var ores = with.asList().stream()
                .map(JsonElement::getAsJsonObject)
                .filter(e -> GsonHelper.getAsString(e, "block").endsWith("_ore"))
                .toList();
        int total = ores.stream().mapToInt(e -> GsonHelper.getAsInt(e, "weight")).sum();

        var result = new ArrayList<OreVeinInfoRecipe.WeightedBlock>();
        for (var ore : ores) {
            String blockId = GsonHelper.getAsString(ore, "block");
            if (ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse(blockId)) instanceof OreBlock block) {
                result.add(new OreVeinInfoRecipe.WeightedBlock(block.material.getName(), GsonHelper.getAsInt(ore, "weight") * 100 / total));
            } else {
                TFGCore.LOGGER.warn("Ore vein {} references unknown ore block {}", veinId, blockId);
            }
        }
        return result.toArray(OreVeinInfoRecipe.WeightedBlock[]::new);
    }

    private static String[] expandBiomeTag(String biomeTag) {
        var level = Minecraft.getInstance().level;
        if (level == null)
            return new String[0];
        return level.registryAccess().registryOrThrow(Registries.BIOME)
                .getTag(TagKey.create(Registries.BIOME, ResourceLocation.parse(biomeTag)))
                .map(set -> set.stream()
                        .flatMap(holder -> holder.unwrapKey().stream())
                        .map(key -> "biome." + key.location().getNamespace() + "." + key.location().getPath())
                        .toArray(String[]::new))
                .orElse(new String[0]);
    }

    private static JsonObject climate(JsonObject placed) {
        return GsonHelper.getAsJsonArray(placed, "placement", new JsonArray()).asList().stream()
                .filter(JsonElement::isJsonObject)
                .map(JsonElement::getAsJsonObject)
                .filter(modifier -> GsonHelper.getAsString(modifier, "type", "").equals("tfc:climate"))
                .findFirst()
                .orElseGet(JsonObject::new);
    }

    @Nullable
    private static Integer nullableInt(JsonObject object, String key) {
        return object.has(key) ? object.get(key).getAsInt() : null;
    }
}
