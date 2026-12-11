package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.util.Helpers;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import lombok.Getter;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.compat.emi.widgets.OreVeinGraphWidget;

@SuppressWarnings({ "NoTranslation", "UnnecessaryLocalVariable" })
public class OreVeinInfoRecipe implements EmiRecipe {
    public record WeightedBlock(String ore, int weightPercent) {
    }

    public record WeightedItem(Item ore, int weightPercent) {
    }

    private static final int WIDTH = 200;
    private static final int PADDING_X = 2;
    private static final int GRAPH_X = 98;
    private static final int GRAPH_WIDTH = WIDTH - GRAPH_X - 2;
    private static final int GRAPH_HEIGHT = 86;
    private static final int SLOT_SIZE = 18;
    private static final int ORE_SLOT_STEP = 20;
    private static final int ROCKS_PER_ROW = 10;
    private static final int BOTTOM_PADDING = 4;

    private final String ID;
    @Nullable
    private final String[] emiInfo;
    @Getter
    private final ResourceLocation dimension;
    private final int rarity, minY, maxY, size, height, radius, indicatorDepth;
    private final boolean nearLava;
    private final boolean project;
    private final double density;
    @Nullable
    private final String biomeTag;
    @Nullable
    private final String[] biomeList;
    private final String[] rockTypes;
    private final WeightedBlock[] ores;
    private final WeightedItem[] oreItems;
    private final List<Item> rockItems;
    private final Map<String, Set<String>> rockCategoryDetails;
    @Nullable
    Integer minRainfall;
    @Nullable
    Integer maxRainfall;
    @Nullable
    Integer minTemperature;
    @Nullable
    Integer maxTemperature;

    public OreVeinInfoRecipe(String ID, String dimension, int rarity, double density, int minY, int maxY, int size,
            int height, int radius, boolean nearLava, boolean project, boolean projectOffset, int indicatorDepth,
            String[] types, WeightedBlock[] blocks, @Nullable String biomeTag, @Nullable String[] biomeList,
            @Nullable Integer minRainfall, @Nullable Integer maxRainfall, @Nullable Integer minTemperature, @Nullable Integer maxTemperature,
            @Nullable String[] emiInfo) {
        this.ID = ID;
        this.dimension = ResourceLocation.parse(dimension);
        this.rarity = rarity;
        this.density = density;
        this.minY = minY;
        this.maxY = maxY;
        this.size = size;
        this.height = height;
        this.radius = radius;
        this.nearLava = nearLava;
        this.project = project;
        this.indicatorDepth = indicatorDepth;
        this.rockTypes = types;
        this.ores = blocks;
        this.emiInfo = emiInfo;
        this.biomeTag = biomeTag;
        this.biomeList = biomeList;
        this.minRainfall = minRainfall;
        this.maxRainfall = maxRainfall;
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;

        var itemTagRegistry = ForgeRegistries.ITEMS.tags();
        if (itemTagRegistry == null) {
            oreItems = new WeightedItem[0];
        } else {
            List<WeightedItem> rawOres = new ArrayList<>();
            for (var ore : ores) {
                List<Item> validRawOres = new ArrayList<>();

                var normalTag = itemTagRegistry.getTag(itemTagRegistry
                        .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "raw_materials/" + ore.ore)));
                normalTag.forEach(v -> {
                    if (!Helpers.isItem(v, TFGTags.Items.HIDDEN))
                        validRawOres.add(v);
                });

                // No raw materials? Try again with gems, to handle coals
                if (validRawOres.isEmpty()) {
                    normalTag = itemTagRegistry.getTag(itemTagRegistry
                            .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "gems/" + ore.ore)));
                    normalTag.forEach(v -> {
                        if (!Helpers.isItem(v, TFGTags.Items.HIDDEN))
                            validRawOres.add(v);
                    });
                }
                // No raw ores or gems
                if (validRawOres.isEmpty())
                    continue;

                rawOres.add(new WeightedItem(validRawOres.get(0), ore.weightPercent));
            }

            oreItems = rawOres.toArray(WeightedItem[]::new);
        }

        this.rockItems = new ArrayList<>();
        this.rockCategoryDetails = new LinkedHashMap<>();
        for (String rockBlock : rockTypes) {
            Item item = parseRockBlock(rockBlock);
            if (item != null) {
                rockItems.add(item);
            }
        }
        populateRockCategoryDetails();
    }

    private void populateRockCategoryDetails() {
        if (!rockCategoryDetails.isEmpty() || ExportedOreVeinInfo.ROCKS == null) {
            return;
        }
        for (String rockBlock : rockTypes) {
            var rockInfo = ExportedOreVeinInfo.ROCKS.get(rockBlock);
            if (rockInfo != null && !rockInfo.rockType().isEmpty()) {
                Set<String> subtypes = rockCategoryDetails.computeIfAbsent(rockInfo.rockType(), k -> new LinkedHashSet<>());
                if (!rockInfo.rockSubtype().isEmpty()) {
                    subtypes.add(rockInfo.rockSubtype());
                }
            }
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return TFGEmiPlugin.getOreVeinCategory(dimension);
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return TFGCore.id("/" + ID + "_emi");
    }

    @Override
    public int getDisplayWidth() {
        return WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        int lineH = Minecraft.getInstance().font.lineHeight;
        int offsetY = 2;

        // Ore items row.
        if (oreItems.length > 0) {
            offsetY += SLOT_SIZE + lineH + 4;
        }

        int statsLines = 5;
        if (indicatorDepth > 0) {
            statsLines++;
        }
        if (nearLava) {
            statsLines++;
        }
        int leftHeight = statsLines * (lineH + 1);
        offsetY += Math.max(leftHeight, GRAPH_HEIGHT) + 4;

        // Biomes.
        offsetY += lineH * 2 + 2;

        // Climate.
        if (minRainfall != null && maxRainfall != null) {
            offsetY += lineH + 1;
        }
        if (minTemperature != null || maxTemperature != null) {
            offsetY += lineH + 1;
        }

        // Rock types header.
        offsetY += lineH + 2;
        if (!rockItems.isEmpty()) {
            int rows = (int) Math.ceil((double) rockItems.size() / ROCKS_PER_ROW);
            offsetY += rows * SLOT_SIZE + 2;
        }

        // Extra EMI info.
        if (emiInfo != null) {
            int nonNullLines = 0;
            for (String part : emiInfo) {
                if (part != null) {
                    nonNullLines++;
                }
            }
            if (nonNullLines > 0) {
                offsetY += 3 + nonNullLines * lineH;
            }
        }

        return offsetY + BOTTOM_PADDING;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int offsetY = 2;
        offsetY = createOreItemWidgets(widgets, offsetY);
        offsetY = createVeinInfoSection(widgets, offsetY);
        offsetY = createBiomeText(widgets, offsetY);
        offsetY = createClimateText(widgets, offsetY);
        offsetY = createRockTypesWidget(widgets, offsetY);
        createInfoWidget(widgets, offsetY);
    }

    private int createVeinInfoSection(WidgetHolder holder, int offsetY) {
        int graphY = offsetY;

        var graphWidget = new OreVeinGraphWidget(GRAPH_X, graphY, GRAPH_WIDTH, GRAPH_HEIGHT,
                dimension, minY, maxY, size, height, radius, density, project, nearLava, indicatorDepth);
        holder.add(graphWidget);

        int textOffsetY = createVeinInfoText(holder, offsetY);
        return Math.max(textOffsetY, graphY + GRAPH_HEIGHT) + 4;
    }

    private int createOreItemWidgets(WidgetHolder holder, int offsetY) {
        if (oreItems.length == 0) {
            return offsetY;
        }

        var offsetX = (getDisplayWidth() - (oreItems.length * ORE_SLOT_STEP)) / 2;
        var font = Minecraft.getInstance().font;
        for (WeightedItem oreItem : oreItems) {
            var widget = new SlotWidget(EmiIngredient.of(Ingredient.of(oreItem.ore), 1), offsetX + 1, offsetY);
            widget.large(false);
            widget.drawBack(true);
            widget.recipeContext(this);
            holder.add(widget);

            var oreChance = Component.literal((oreItem.weightPercent == 0 ? 1 : oreItem.weightPercent) + "%").getVisualOrderText();
            var textOffset = (ORE_SLOT_STEP - font.width(oreChance)) / 2;
            holder.addText(oreChance, offsetX + textOffset, offsetY + SLOT_SIZE, 0x404040, false);

            offsetX += ORE_SLOT_STEP;
        }
        return offsetY + SLOT_SIZE + font.lineHeight + 4;
    }

    private int createVeinInfoText(WidgetHolder holder, int offsetY) {
        Font font = Minecraft.getInstance().font;
        int lineStep = font.lineHeight + 1;

        var shape = OreVeinGraphWidget.VeinShape.from(size, height, radius);
        holder.addText(Component.translatable("tfg.emi.ore_veins.shape", shape.getDisplayName()), PADDING_X, offsetY, 0x404040, false);
        offsetY += lineStep;

        Component sizeText = switch (shape) {
            case CLUSTER -> Component.translatable("tfg.emi.ore_veins.size", size);
            case DISC -> Component.translatable("tfg.emi.ore_veins.disc_size", size, height);
            case PIPE -> Component.translatable("tfg.emi.ore_veins.pipe_size", radius, height);
        };
        holder.addText(sizeText, PADDING_X, offsetY, 0x404040, false);
        offsetY += lineStep;

        if (project) {
            holder.addText(Component.translatable("tfg.emi.ore_veins.projected", minY, maxY), PADDING_X, offsetY, 0x2A7A2A, false);
        } else {
            holder.addText(Component.translatable("tfg.emi.ore_veins.y_ranges", minY, maxY), PADDING_X, offsetY, 0x404040, false);
        }
        offsetY += lineStep;

        holder.addText(Component.translatable("tfg.emi.ore_veins.density", Math.round(density * 100)), PADDING_X, offsetY, 0x404040, false);
        offsetY += lineStep;

        Component rarityLine = Component.translatable("tfg.emi.ore_veins.rarity", rarity).append(rarityText());
        var rarityWidget = new TextWidget(rarityLine.getVisualOrderText(), PADDING_X, offsetY, 0x404040, false) {
            @Override
            public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
                return List.of(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.rarity.tooltip", rarity).getVisualOrderText()));
            }
        };
        holder.add(rarityWidget);
        offsetY += lineStep;

        if (indicatorDepth > 0) {
            holder.addText(Component.translatable("tfg.emi.ore_veins.indicator_depth").append(depthText()), PADDING_X, offsetY, 0x404040, false);
            offsetY += lineStep;
        }

        if (nearLava) {
            holder.addText(Component.translatable("tfg.emi.ore_veins.near_lava"), PADDING_X, offsetY, 0xCF4A1F, false);
            offsetY += lineStep;
        }

        return offsetY;
    }

    private int createBiomeText(WidgetHolder holder, int offsetY) {
        var lineH = Minecraft.getInstance().font.lineHeight;

        holder.addText(Component.translatable("tfg.emi.ore_veins.biomes"), PADDING_X, offsetY, 0x404040, false);
        offsetY += lineH;

        if (biomeTag == null) {
            holder.addText(Component.translatable("tfg.emi.ore_veins.biome_any"), 8, offsetY, 0x404040, false);
        } else {
            int i = 0;
            MutableComponent tooltip = Component.empty();

            if (biomeList != null) {
                for (String biome : biomeList) {
                    if (biome != null) {
                        tooltip.append(Component.translatable(biome)).append(++i == biomeList.length ? "" : ", ");
                    }
                }
            }

            var overflowText = new TextWidget(Component.translatable(biomeTag.replace("tfg:", "tfg.ore_vein_tag.").replace('/', '.')).getVisualOrderText(), 8, offsetY, 0x008800, false) {
                @Override
                public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
                    return List.of(ClientTooltipComponent.create(tooltip.getVisualOrderText()));
                }
            };
            holder.add(overflowText);
        }
        offsetY += lineH + 2;
        return offsetY;
    }

    private int createClimateText(WidgetHolder holder, int offsetY) {
        var lineH = Minecraft.getInstance().font.lineHeight;

        if (minRainfall != null && maxRainfall != null) {
            holder.addText(
                    Component.translatable("tfg.emi.ore_veins.rainfall")
                            .append(Component.translatable("tfg.emi.ore_veins.rainfall_range", minRainfall, maxRainfall).withStyle(ChatFormatting.BLUE)),
                    PADDING_X, offsetY, 0x404040, false);
            offsetY += lineH + 1;
        }

        if (minTemperature == null && maxTemperature != null) {
            holder.addText(
                    Component.translatable("tfg.emi.ore_veins.temperature")
                            .append(Component.translatable("tfg.emi.ore_veins.temperature_and_below", maxTemperature).withStyle(ChatFormatting.AQUA)),
                    PADDING_X, offsetY, 0x404040, false);
            offsetY += lineH + 1;
        } else if (minTemperature != null && maxTemperature == null) {
            holder.addText(
                    Component.translatable("tfg.emi.ore_veins.temperature")
                            .append(Component.translatable("tfg.emi.ore_veins.temperature_and_above", minTemperature).withStyle(ChatFormatting.RED)),
                    PADDING_X, offsetY, 0x404040, false);
            offsetY += lineH + 1;
        } else if (minTemperature != null) {
            holder.addText(Component.translatable("tfg.emi.ore_veins.temperature")
                    .append(Component.translatable("tfg.emi.ore_veins.temperature_range", minTemperature, maxTemperature).withStyle(ChatFormatting.DARK_GREEN)),
                    PADDING_X, offsetY, 0x404040, false);
            offsetY += lineH + 1;
        }

        return offsetY;
    }

    private Component rarityText() {
        Component rarityKey;

        if (rarity <= 100)
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.common").withStyle(ChatFormatting.DARK_GREEN);
        else if (rarity <= 200)
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.uncommon").withStyle(ChatFormatting.YELLOW);
        else if (rarity <= 300)
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.rare").withStyle(ChatFormatting.GOLD);
        else
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.very_rare").withStyle(ChatFormatting.DARK_RED);

        return Component.empty().append(" [").append(rarityKey).append("]");
    }

    private Component depthText() {
        if (indicatorDepth < 20)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.DARK_RED);
        else if (indicatorDepth < 50)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.GOLD);
        else if (indicatorDepth < 70)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.YELLOW);
        else if (indicatorDepth < 100)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.DARK_GREEN);
        else
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.GREEN);
    }

    private int createRockTypesWidget(WidgetHolder holder, int offsetY) {
        populateRockCategoryDetails();
        MutableComponent rockHeader = Component.translatable("tfg.emi.ore_veins.rock_types").copy();
        if (!rockCategoryDetails.isEmpty()) {
            MutableComponent categoryList = Component.empty();
            int idx = 0;
            for (String category : rockCategoryDetails.keySet()) {
                if (idx++ > 0) {
                    categoryList.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                }
                categoryList.append(Component.translatable("tfg.emi.ore_veins.rock_category." + category)
                        .withStyle(ChatFormatting.DARK_AQUA));
            }
            rockHeader.append(Component.literal(" ")).append(categoryList);
        }

        List<ClientTooltipComponent> categoryTooltip = buildRockCategoryTooltip();
        if (categoryTooltip.isEmpty()) {
            holder.addText(rockHeader, PADDING_X, offsetY, 0x404040, false);
        } else {
            holder.add(new TextWidget(rockHeader.getVisualOrderText(), PADDING_X, offsetY, 0x404040, false) {
                @Override
                public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
                    return categoryTooltip;
                }
            });
        }
        offsetY += Minecraft.getInstance().font.lineHeight + 2;

        if (rockItems.isEmpty()) {
            return offsetY;
        }

        int perLine = Math.min(ROCKS_PER_ROW, rockItems.size());
        int offsetStart = (getDisplayWidth() - (perLine * SLOT_SIZE)) / 2;
        int offsetX = offsetStart;
        int currentDrawPos = 1;
        for (Item blockItem : rockItems) {
            if (currentDrawPos > perLine) {
                offsetY += SLOT_SIZE;
                currentDrawPos = 1;
                offsetX = offsetStart;
            }

            var widget = new SlotWidget(EmiIngredient.of(Ingredient.of(blockItem), 1), offsetX, offsetY);
            widget.large(false);
            widget.drawBack(true);
            widget.recipeContext(this);
            holder.add(widget);

            offsetX += SLOT_SIZE;
            currentDrawPos += 1;
        }
        return offsetY + SLOT_SIZE + 2;
    }

    private List<ClientTooltipComponent> buildRockCategoryTooltip() {
        List<ClientTooltipComponent> tooltip = new ArrayList<>();
        for (var entry : rockCategoryDetails.entrySet()) {
            MutableComponent line = Component.translatable("tfg.emi.ore_veins.rock_category." + entry.getKey())
                    .withStyle(ChatFormatting.AQUA);
            if (!entry.getValue().isEmpty()) {
                line.append(Component.literal(": ").withStyle(ChatFormatting.GRAY));
                int i = 0;
                for (String subtype : entry.getValue()) {
                    if (i++ > 0) {
                        line.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
                    }
                    line.append(Component.translatable("tfg.emi.ore_veins.rock_subtype." + subtype)
                            .withStyle(ChatFormatting.WHITE));
                }
            }
            tooltip.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
        return tooltip;
    }

    @Nullable
    private Item parseRockBlock(String rockBlock) {
        var block = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse(rockBlock));
        if (block == null)
            return null;

        return block.asItem();
    }

    private void createInfoWidget(WidgetHolder holder, int offsetY) {
        if (emiInfo == null)
            return;

        var lineH = Minecraft.getInstance().font.lineHeight;
        offsetY += 3;

        for (String part : emiInfo) {
            if (part != null) {
                holder.addText(Component.translatable(part), PADDING_X, offsetY, 0x404040, false);
                offsetY += lineH;
            }
        }

    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        List<EmiIngredient> rockList = new ArrayList<>();

        for (String rockBlock : rockTypes) {
            var rockItem = parseRockBlock(rockBlock);
            if (rockItem == null)
                continue;
            rockList.add(EmiStack.of(rockItem));
        }

        return rockList;
    }

    @Override
    public List<EmiStack> getOutputs() {
        List<EmiStack> oreList = new ArrayList<>();
        var tagRegistry = ForgeRegistries.ITEMS.tags();
        if (tagRegistry == null)
            return oreList;
        for (var ore : ores) {
            var poorTag = tagRegistry.getTag(tagRegistry
                    .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "poor_raw_materials/" + ore.ore)));
            var normalTag = tagRegistry.getTag(tagRegistry
                    .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "raw_materials/" + ore.ore)));
            var richTag = tagRegistry.getTag(tagRegistry
                    .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "rich_raw_materials/" + ore.ore)));
            var gemTag = tagRegistry.getTag(tagRegistry
                    .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "gems/" + ore.ore)));

            poorTag.forEach(v -> oreList.add(EmiStack.of(v)));
            normalTag.forEach(v -> oreList.add(EmiStack.of(v)));
            richTag.forEach(v -> oreList.add(EmiStack.of(v)));
            gemTag.forEach(v -> oreList.add(EmiStack.of(v)));
        }
        return oreList;
    }
}
