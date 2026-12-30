package su.terrafirmagreg.core.compat.emi;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import su.terrafirmagreg.core.TFGCore;

public final class FieldGuideInfoLoader {
    private static final FileToIdConverter ENTRIES = FileToIdConverter.json("patchouli_books/field_guide/en_us/entries");
    private static final String TAG_PREFIX = "tag:";

    public static List<FieldGuideInfoRecipe> load() {
        var recipes = new ArrayList<FieldGuideInfoRecipe>();

        ENTRIES.listMatchingResources(Minecraft.getInstance().getResourceManager()).forEach((file, resource) -> {
            if (!file.getNamespace().equals(TFGCore.MOD_ID))
                return;

            try (Reader reader = resource.openAsReader()) {
                parseEntry(ENTRIES.fileToId(file), GsonHelper.parse(reader), recipes);
            } catch (Exception ex) {
                TFGCore.LOGGER.error("Failed to read field guide entry {}: {}", file, ex.getMessage());
            }
        });

        return recipes;
    }

    private static void parseEntry(ResourceLocation entryId, JsonObject entry, List<FieldGuideInfoRecipe> recipes) {
        var pages = GsonHelper.getAsJsonArray(entry, "pages", new JsonArray());
        Map<Integer, Set<String>> pageItems = new TreeMap<>();

        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i) instanceof JsonObject page && "patchouli:spotlight".equals(GsonHelper.getAsString(page, "type", ""))) {
                for (String item : GsonHelper.getAsString(page, "item", "").split(",")) {
                    add(pageItems, i, item);
                }
            }
        }

        GsonHelper.getAsJsonObject(entry, "extra_recipe_mappings", new JsonObject())
                .entrySet().forEach(mapping -> add(pageItems, mapping.getValue().getAsInt(), mapping.getKey()));

        String name = GsonHelper.getAsString(entry, "name", "");
        String icon = GsonHelper.getAsString(entry, "icon", "");

        pageItems.forEach((pageNumber, ids) -> {
            String title = pageNumber < pages.size() && pages.get(pageNumber) instanceof JsonObject page
                    ? GsonHelper.getAsString(page, "title", GsonHelper.getAsString(page, "name", ""))
                    : "";
            String[] items = ids.stream().filter(id -> !id.startsWith(TAG_PREFIX)).toArray(String[]::new);
            String[] tags = ids.stream().filter(id -> id.startsWith(TAG_PREFIX)).map(id -> id.substring(TAG_PREFIX.length())).toArray(String[]::new);

            recipes.add(new FieldGuideInfoRecipe(entryId.getPath() + "/" + pageNumber, name, title, entryId.toString(), pageNumber, icon, items, tags));
        });
    }

    private static void add(Map<Integer, Set<String>> pageItems, int page, String raw) {
        String id = raw.trim();
        if (id.isEmpty() || id.contains("{") || id.contains("}"))
            return;

        if (ResourceLocation.tryParse(id.startsWith(TAG_PREFIX) ? id.substring(TAG_PREFIX.length()) : id) == null) {
            TFGCore.LOGGER.warn("Skipping invalid field guide item reference '{}'", id);
            return;
        }

        pageItems.computeIfAbsent(page, k -> new LinkedHashSet<>()).add(id);
    }
}
