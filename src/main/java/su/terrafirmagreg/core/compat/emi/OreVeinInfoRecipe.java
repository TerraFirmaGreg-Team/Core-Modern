package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import lombok.Getter;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.client.TFGClientHelpers;
import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.compat.emi.widgets.OreVeinGraphWidget;

@SuppressWarnings({ "NoTranslation", "unused" })
public class OreVeinInfoRecipe implements EmiRecipe {
    public record WeightedBlock(String ore, int weightPercent) {
    }

    public record WeightedItem(Item ore, int weightPercent) {
    }

    private record RockEntry(Item item, String category, String subtype, String grade) {
    }

    private static final class RockCategorySummary {
        private int count;
        private final Set<String> subtypes = new LinkedHashSet<>();
        private final Set<String> grades = new LinkedHashSet<>();
    }

    public static final ResourceLocation ORE_BACKGROUND = ResourceLocation.fromNamespaceAndPath(TFGCore.MOD_ID, "textures/gui/emi/ore_emi_background.png");

    private static final int PADDING_X = 1;
    private static final int TOP_PADDING = 1;
    private static final int BOTTOM_PADDING = 1;
    private static final int SECTION_GAP = 1;
    private static final int COL_GAP = 1;
    private static final int SLOT_SIZE = 18;

    private static final int COMP_BAR_HEIGHT = 6;

    private static final int GRAPH_U = 0;
    private static final int GRAPH_V = 0;
    private static final int GRAPH_WIDTH = 256;
    private static final int GRAPH_HEIGHT = 124;
    private static final int GRAPH_BLIT_HEIGHT = GRAPH_HEIGHT + 4 + (COMP_BAR_HEIGHT + 2);
    private static final int INNER_WIDTH = GRAPH_WIDTH - 4;
    private static final int DISPLAY_WIDTH = GRAPH_WIDTH + (PADDING_X * 2);
    private static final int LEFT_COL_WIDTH = (GRAPH_WIDTH - COL_GAP) / 2;
    private static final int RIGHT_COL_WIDTH = GRAPH_WIDTH - LEFT_COL_WIDTH - COL_GAP;

    public static final EmiTexture GRAPH_AND_COMP_BAR_BACKGROUND = new EmiTexture(
            ORE_BACKGROUND,
            GRAPH_U, GRAPH_V,
            GRAPH_WIDTH, GRAPH_BLIT_HEIGHT,
            GRAPH_WIDTH, GRAPH_BLIT_HEIGHT,
            256, 256);

    private static final int ORE_CARD_WIDTH = 24;
    private static final int ORE_CARD_HEIGHT = 34;
    private static final int ORE_CARD_U = 0;
    private static final int ORE_CARD_V = GRAPH_V + GRAPH_BLIT_HEIGHT;
    private static final int ORE_CARD_GAP = 1;

    public static final EmiTexture ORE_CARD_BACKGROUND = new EmiTexture(
            ORE_BACKGROUND,
            ORE_CARD_U, ORE_CARD_V,
            ORE_CARD_WIDTH, ORE_CARD_HEIGHT,
            ORE_CARD_WIDTH, ORE_CARD_HEIGHT,
            256, 256);

    private static final int PARAM_HEIGHT = 14;
    private static final int PARAM_COLOR_WIDTH = 4;
    private static final int PARAM_COLOR_U = ORE_CARD_U + ORE_CARD_WIDTH;
    private static final int PARAM_COLOR_V = GRAPH_V + GRAPH_BLIT_HEIGHT;
    private static final int PARAM_3S_U = PARAM_COLOR_U + PARAM_COLOR_WIDTH;
    private static final int PARAM_3S_V = PARAM_COLOR_V;
    private static final int PARAM_GAP_Y = 1;

    private static final int ROCK_CHIP_HEIGHT = 12;
    private static final int ROCK_CHIP_GAP = 1;
    private static final int ROCK_CHIP_U = 3;
    private static final int ROCK_CHIP_V = ORE_CARD_V + ORE_CARD_HEIGHT;
    private static final int ROCK_CHIP_TEX_W = 3;
    private static final int ROCK_CHIP_TEX_H = 3;
    private static final int ROCK_CHIP_SLICE = 1;
    private static final int ROCK_CARD_WIDTH = 19;
    private static final int ROCK_CARD_HEIGHT = SLOT_SIZE + 3;
    private static final int ROCKS_PER_ROW = Math.max(1, (INNER_WIDTH - 3) / ROCK_CARD_WIDTH);

    // ========================= Colors =============================

    private static final int COMP_BAR_DIVIDER_COLOR = 0x6017171A;
    private static final int TEXT_COLOR = 0xFFF7F7F7;

    private static final int[] ORE_COLORS = {
            0xFFE6A12E,
            0xFF38A8BC,
            0xFF4CA85B,
            0xFF9E62CC,
            0xFFD95F4B,
            0xFF5C7EE0,
            // Extras just in case we have larger veins in the future.
            0xFFFFE600,
            0xFF00E5FF,
            0xFF00FF75,
            0xFF0011FF,
            0xFFFF2C00,
            0xFFFF00D4
    };

    private static int rockCategoryAccentColor(String category) {
        return switch (category) {
            case "sedimentary" -> 0xFFD4A359;
            case "igneous_extrusive" -> 0xFFE07048;
            case "igneous_intrusive" -> 0xFFAB316E;
            case "metamorphic" -> 0xFFA478D8;
            case "sand" -> 0xFFE2C86B;
            default -> 0xFF7A7A84;
        };
    }

    private int rarityAccentColor() {
        if (rarity <= 100)
            return 0xFF4E9A46;
        else if (rarity <= 200)
            return 0xFFE6C83A;
        else if (rarity <= 300)
            return 0xFFE68A2E;
        else
            return 0xFFCC3B3B;
    }

    private static final List<String> ROCK_CATEGORY_ORDER = List.of(
            "sedimentary",
            "igneous_extrusive",
            "igneous_intrusive",
            "metamorphic",
            "sand");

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
    private final List<RockEntry> rockEntries;
    private final Map<String, RockCategorySummary> rockCategoryDetails;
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

                // Raw Ores
                var normalTag = itemTagRegistry.getTag(itemTagRegistry
                        .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "raw_materials/" + ore.ore)));
                normalTag.forEach(v -> {
                    if (!Helpers.isItem(v, TFGTags.Items.HIDDEN))
                        validRawOres.add(v);
                });

                // Gems (for coals)
                if (validRawOres.isEmpty()) {
                    normalTag = itemTagRegistry.getTag(itemTagRegistry
                            .createTagKey(ResourceLocation.fromNamespaceAndPath("forge", "gems/" + ore.ore)));
                    normalTag.forEach(v -> {
                        if (!Helpers.isItem(v, TFGTags.Items.HIDDEN))
                            validRawOres.add(v);
                    });
                }
                if (validRawOres.isEmpty())
                    continue;

                rawOres.add(new WeightedItem(validRawOres.get(0), ore.weightPercent));
            }

            oreItems = rawOres.toArray(WeightedItem[]::new);
        }

        this.rockEntries = new ArrayList<>();
        this.rockCategoryDetails = new LinkedHashMap<>();
    }

    private void populateRockCategoryDetails() {
        if (!rockEntries.isEmpty()) {
            return;
        }
        List<RockEntry> parsed = new ArrayList<>();
        for (String rockBlock : rockTypes) {
            Item item = parseRockBlock(rockBlock);
            if (item == null) {
                continue;
            }
            var rocksMap = ExportedOreVeinInfo.ROCKS;
            var rockInfo = rocksMap.get(rockBlock);
            String rawType = (rockInfo != null && !rockInfo.rockType().isEmpty()) ? rockInfo.rockType() : "";
            String subtype = (rockInfo != null && !rockInfo.rockSubtype().isEmpty()) ? rockInfo.rockSubtype() : "";
            String grade = (rockInfo != null && !rockInfo.rockGrade().isEmpty()) ? rockInfo.rockGrade() : "";

            String category = ("igneous".equals(rawType) && !subtype.isEmpty())
                    ? rawType + "_" + subtype
                    : rawType;

            parsed.add(new RockEntry(item, category, subtype, grade));
        }

        parsed.sort(Comparator.comparingInt((RockEntry entry) -> {
            int idx = ROCK_CATEGORY_ORDER.indexOf(entry.category());
            return idx >= 0 ? idx : Integer.MAX_VALUE;
        }).thenComparing(RockEntry::subtype));

        rockEntries.addAll(parsed);
        for (RockEntry entry : rockEntries) {
            if (!entry.category().isEmpty()) {
                RockCategorySummary summary = rockCategoryDetails.computeIfAbsent(entry.category(), k -> new RockCategorySummary());
                summary.count++;
                if (!entry.subtype().isEmpty()) {
                    summary.subtypes.add(entry.subtype());
                }
                if (!entry.grade().isEmpty()) {
                    summary.grades.add(entry.grade());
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
        return DISPLAY_WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        populateRockCategoryDetails();
        return layoutOrMeasure(null);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        populateRockCategoryDetails();
        layoutOrMeasure(widgets);
    }

    private int layoutOrMeasure(@Nullable WidgetHolder holder) {
        int offsetY = TOP_PADDING;
        offsetY = createOreItemWidgets(holder, offsetY);
        offsetY = createVeinGraphSection(holder, offsetY);
        offsetY = createConditionsSection(holder, offsetY);
        offsetY = createRockTypesWidget(holder, offsetY);
        offsetY = createInfoWidget(holder, offsetY);
        return offsetY + BOTTOM_PADDING;
    }

    // ========================= Ore Cards =============================

    private int createOreItemWidgets(@Nullable WidgetHolder holder, int offsetY) {
        if (oreItems.length == 0) {
            return offsetY;
        }

        int count = oreItems.length;
        int cardWidth = Math.min(ORE_CARD_WIDTH, (GRAPH_WIDTH - (count - 1) * ORE_CARD_GAP) / count);
        int totalRowWidth = count * cardWidth + (count - 1) * ORE_CARD_GAP;
        int startX = (DISPLAY_WIDTH - totalRowWidth) / 2;
        int slotOffsetY = 2;

        if (holder != null) {
            int cardsY = offsetY;
            holder.add(new Widget() {
                private final Bounds bounds = new Bounds(startX, cardsY, totalRowWidth, ORE_CARD_HEIGHT);

                @Override
                public Bounds getBounds() {
                    return bounds;
                }

                @Override
                public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                    Font font = Minecraft.getInstance().font;
                    int x = startX;
                    int barY = cardsY + slotOffsetY + SLOT_SIZE;
                    int barH = 3;
                    int textY = barY + barH + 1;
                    float textScale = 0.8f;
                    for (int i = 0; i < count; i++) {
                        WeightedItem oreItem = oreItems[i];
                        int color = ORE_COLORS[i % ORE_COLORS.length];
                        int pct = oreItem.weightPercent == 0 ? 1 : oreItem.weightPercent;

                        ORE_CARD_BACKGROUND.render(graphics, x, cardsY, delta);

                        // Mini percent bar under the 18x18 slots.
                        int barX = x + 3;
                        int barW = cardWidth - 6;
                        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF141417);
                        int fillW = Math.max(1, Math.round(barW * (Mth.clamp(pct, 0, 100) / 100.0f)));
                        graphics.fill(barX, barY, barX + fillW, barY + barH, color);
                        graphics.fill(barX, barY, barX + fillW, barY + 1, TFGClientHelpers.lightenColor(color, 0.35f));

                        // Percent text.
                        String pctText = pct + "%";
                        drawScaledCenteredText(graphics, font, Component.literal(pctText),
                                x + cardWidth / 2, textY, cardWidth - 2, textScale, color);

                        x += cardWidth + ORE_CARD_GAP;
                    }
                }
            });

            int slotX = startX;
            for (WeightedItem oreItem : oreItems) {
                int centeredSlotX = slotX + (cardWidth - SLOT_SIZE) / 2;
                var widget = new SlotWidget(EmiIngredient.of(Ingredient.of(oreItem.ore), 1), centeredSlotX, offsetY + slotOffsetY);
                widget.large(false);
                widget.drawBack(true);
                widget.recipeContext(this);
                holder.add(widget);
                slotX += cardWidth + ORE_CARD_GAP;
            }
        }
        offsetY += ORE_CARD_HEIGHT + 2;
        return offsetY;
    }

    private List<ClientTooltipComponent> buildCompositionTooltip() {
        List<ClientTooltipComponent> tooltip = new ArrayList<>();
        tooltip.add(ClientTooltipComponent.create(
                Component.translatable("tfg.emi.ore_veins.composition")
                        .withStyle(ChatFormatting.GOLD).getVisualOrderText()));
        for (int i = 0; i < oreItems.length; i++) {
            WeightedItem item = oreItems[i];
            int color = ORE_COLORS[i % ORE_COLORS.length];
            int pct = item.weightPercent == 0 ? 1 : item.weightPercent;
            MutableComponent line = Component.literal("■ ").withStyle(style -> style.withColor(color & 0x00FFFFFF))
                    .append(item.ore.getDescription().copy().withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(": " + pct + "%").withStyle(ChatFormatting.GRAY));
            tooltip.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
        return tooltip;
    }

    // ========================= Composition Bar & Vein Graph =============================

    private int createVeinGraphSection(@Nullable WidgetHolder holder, int offsetY) {
        if (holder != null) {
            holder.add(new Widget() {
                private final Bounds bounds = new Bounds(PADDING_X, offsetY, GRAPH_WIDTH, GRAPH_BLIT_HEIGHT);

                @Override
                public Bounds getBounds() {
                    return bounds;
                }

                @Override
                public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                    GRAPH_AND_COMP_BAR_BACKGROUND.render(graphics, PADDING_X, offsetY, delta);
                }
            });

            if (oreItems.length > 0) {
                int barX = PADDING_X + 1;
                int barY = offsetY + 1;
                int barW = GRAPH_WIDTH - 2;
                List<ClientTooltipComponent> compTooltip = buildCompositionTooltip();
                holder.add(new Widget() {
                    private final Bounds bounds = new Bounds(barX, barY, barW, COMP_BAR_HEIGHT);

                    @Override
                    public Bounds getBounds() {
                        return bounds;
                    }

                    @Override
                    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                        int totalWeight = 0;
                        for (WeightedItem item : oreItems) {
                            totalWeight += Math.max(1, item.weightPercent);
                        }
                        totalWeight = Math.max(1, totalWeight);

                        int curX = barX;
                        for (int i = 0; i < oreItems.length; i++) {
                            int weight = Math.max(1, oreItems[i].weightPercent);
                            int segW = (i == oreItems.length - 1)
                                    ? (barX + barW - curX)
                                    : Math.max(2, Math.round((float) weight / totalWeight * barW));
                            segW = Math.min(segW, barX + barW - curX);
                            if (segW <= 0) {
                                continue;
                            }
                            int color = ORE_COLORS[i % ORE_COLORS.length];
                            graphics.fill(curX, barY, curX + segW, barY + COMP_BAR_HEIGHT, color);
                            graphics.fill(curX, barY, curX + segW, barY + 1, TFGClientHelpers.lightenColor(color, 0.35f));
                            // Divider between comp bar colors.
                            if (i < oreItems.length - 1 && curX + segW < barX + barW) {
                                graphics.fill(curX + segW - 1, barY, curX + segW, barY + COMP_BAR_HEIGHT, COMP_BAR_DIVIDER_COLOR);
                            }
                            curX += segW;
                        }
                    }

                    @Override
                    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
                        return compTooltip;
                    }
                });
            }

            List<OreVeinGraphWidget.WeightedColor> speckleColors = buildSpeckleColors();
            var graphWidget = new OreVeinGraphWidget(PADDING_X + 2, offsetY + 10, INNER_WIDTH, GRAPH_HEIGHT,
                    dimension, minY, maxY, size, height, radius, density, project, nearLava, indicatorDepth, speckleColors);
            holder.add(graphWidget);
        }
        return offsetY + GRAPH_BLIT_HEIGHT + SECTION_GAP;
    }

    // Gets speckle colors based on the ores assigned color.
    private List<OreVeinGraphWidget.WeightedColor> buildSpeckleColors() {
        int count = oreItems.length > 0 ? oreItems.length : ores.length;
        List<OreVeinGraphWidget.WeightedColor> colors = new ArrayList<>(count);
        if (oreItems.length > 0) {
            for (int i = 0; i < oreItems.length; i++) {
                int color = ORE_COLORS[i % ORE_COLORS.length];
                int weight = Math.max(1, oreItems[i].weightPercent());
                colors.add(new OreVeinGraphWidget.WeightedColor(color, weight));
            }
        } else {
            for (int i = 0; i < ores.length; i++) {
                int color = ORE_COLORS[i % ORE_COLORS.length];
                int weight = Math.max(1, ores[i].weightPercent());
                colors.add(new OreVeinGraphWidget.WeightedColor(color, weight));
            }
        }
        return colors;
    }

    // ================================ Spawn Parameters =============================

    private int createConditionsSection(@Nullable WidgetHolder holder, int offsetY) {
        int rightColX = PADDING_X + LEFT_COL_WIDTH + COL_GAP;

        // Row 1: Rarity & Density.
        if (holder != null) {
            Component rarityLine = Component.translatable("tfg.emi.ore_veins.rarity", rarity).append(rarityText());
            List<ClientTooltipComponent> rarityTooltip = List.of(ClientTooltipComponent.create(
                    Component.translatable("tfg.emi.ore_veins.rarity.tooltip", rarity).getVisualOrderText()));
            holder.add(new InfoBadgeWidget(PADDING_X, offsetY, LEFT_COL_WIDTH, PARAM_HEIGHT,
                    rarityAccentColor(), rarityLine, null, 0.0f, rarityTooltip));

            int densityPct = (int) Math.round(density * 100);
            Component densityLine = Component.translatable("tfg.emi.ore_veins.density", densityPct)
                    .append(Component.literal("%"));
            List<ClientTooltipComponent> densityTooltip = List.of(ClientTooltipComponent.create(
                    Component.translatable("tfg.emi.ore_veins.graph.density", densityPct)
                            .withStyle(ChatFormatting.GOLD).getVisualOrderText()));
            holder.add(new InfoBadgeWidget(rightColX, offsetY, RIGHT_COL_WIDTH, PARAM_HEIGHT,
                    0xFFE6A12E, densityLine, null, Mth.clamp((float) density, 0.0f, 1.0f), densityTooltip));
        }
        offsetY += PARAM_HEIGHT + PARAM_GAP_Y;

        // Row 2: Elevation/Surface Projection & Shape/Dimensions.
        if (holder != null) {
            Component rangeLine = project
                    ? Component.translatable("tfg.emi.ore_veins.projected", minY, maxY)
                    : Component.translatable("tfg.emi.ore_veins.y_ranges", minY, maxY);
            int rangeAccent = project ? 0xFF55AA55 : 0xFF5C8AE6;
            List<ClientTooltipComponent> rangeTooltip = List.of(ClientTooltipComponent.create(rangeLine.getVisualOrderText()));
            holder.add(new InfoBadgeWidget(PADDING_X, offsetY, LEFT_COL_WIDTH, PARAM_HEIGHT,
                    rangeAccent, rangeLine, null, 0.0f, rangeTooltip));

            var shape = OreVeinGraphWidget.VeinShape.from(height, radius);
            Component shapeLine = Component.translatable("tfg.emi.ore_veins.shape", shape.getDisplayName());
            List<ClientTooltipComponent> shapeTooltip = buildShapeTooltip(shape);
            holder.add(new InfoBadgeWidget(rightColX, offsetY, RIGHT_COL_WIDTH, PARAM_HEIGHT,
                    0xFFD4883A, shapeLine, shapeDimensionShortText(shape), 0.0f, shapeTooltip));
        }
        offsetY += PARAM_HEIGHT + PARAM_GAP_Y;

        // Row 3: Indicator Depth & Near Lava.
        if (indicatorDepth > 0 || nearLava) {
            if (holder != null) {
                if (indicatorDepth > 0 && nearLava) {
                    Component indLine = Component.translatable("tfg.emi.ore_veins.indicator_depth").append(depthText());
                    holder.add(new InfoBadgeWidget(PADDING_X, offsetY, LEFT_COL_WIDTH, PARAM_HEIGHT,
                            0xFF55FFFF, indLine, null, 0.0f, List.of()));
                    Component lavaLine = Component.translatable("tfg.emi.ore_veins.near_lava");
                    holder.add(new InfoBadgeWidget(rightColX, offsetY, RIGHT_COL_WIDTH, PARAM_HEIGHT,
                            0xFFCF4A1F, lavaLine, null, 0.0f, List.of()));
                } else if (indicatorDepth > 0) {
                    Component indLine = Component.translatable("tfg.emi.ore_veins.indicator_depth").append(depthText());
                    holder.add(new InfoBadgeWidget(PADDING_X, offsetY, GRAPH_WIDTH, PARAM_HEIGHT,
                            0xFF55FFFF, indLine, null, 0.0f, List.of()));
                } else {
                    Component lavaLine = Component.translatable("tfg.emi.ore_veins.near_lava");
                    holder.add(new InfoBadgeWidget(PADDING_X, offsetY, GRAPH_WIDTH, PARAM_HEIGHT,
                            0xFFCF4A1F, lavaLine, null, 0.0f, List.of()));
                }
            }
            offsetY += PARAM_HEIGHT + PARAM_GAP_Y;
        }

        // Row 4: Biomes.
        if (holder != null) {
            MutableComponent biomeLine = Component.translatable("tfg.emi.ore_veins.biomes").copy()
                    .append(Component.literal(" "));
            Component rightTag = null;
            List<ClientTooltipComponent> biomeTooltip = new ArrayList<>();

            if (biomeTag == null) {
                biomeLine.append(Component.translatable("tfg.emi.ore_veins.biome_any").withStyle(ChatFormatting.GRAY));
            } else {
                String tagKey = biomeTag.replace("tfg:", "tfg.ore_vein_tag.").replace('/', '.');
                biomeLine.append(Component.translatable(tagKey).withStyle(ChatFormatting.GREEN));
                if (biomeList != null && biomeList.length > 0) {
                    int validCount = 0;
                    for (String b : biomeList) {
                        if (b != null) {
                            validCount++;
                        }
                    }
                    if (validCount > 0) {
                        rightTag = Component.literal("[" + validCount + "]").withStyle(ChatFormatting.DARK_GREEN);
                    }
                    biomeTooltip = buildBiomeTooltip();
                }
            }
            holder.add(new InfoBadgeWidget(PADDING_X, offsetY, GRAPH_WIDTH, PARAM_HEIGHT,
                    0xFF4E9A46, biomeLine, rightTag, 0.0f, biomeTooltip));
        }
        offsetY += PARAM_HEIGHT + PARAM_GAP_Y;

        // Row 5: Climate.
        boolean hasRain = minRainfall != null && maxRainfall != null;
        boolean hasTemp = minTemperature != null || maxTemperature != null;
        if (hasRain || hasTemp) {
            if (holder != null) {
                Component rainLine = hasRain
                        ? Component.translatable("tfg.emi.ore_veins.rainfall")
                                .append(Component.translatable("tfg.emi.ore_veins.rainfall_range", minRainfall, maxRainfall)
                                        .withStyle(ChatFormatting.AQUA))
                        : null;

                Component tempLine = null;
                int tempAccent = 0xFF55FF55;
                if (hasTemp) {
                    if (minTemperature == null) {
                        tempLine = Component.translatable("tfg.emi.ore_veins.temperature")
                                .append(Component.translatable("tfg.emi.ore_veins.temperature_and_below", maxTemperature)
                                        .withStyle(ChatFormatting.AQUA));
                        tempAccent = 0xFF55FFFF;
                    } else if (maxTemperature == null) {
                        tempLine = Component.translatable("tfg.emi.ore_veins.temperature")
                                .append(Component.translatable("tfg.emi.ore_veins.temperature_and_above", minTemperature)
                                        .withStyle(ChatFormatting.RED));
                        tempAccent = 0xFFFF5555;
                    } else {
                        tempLine = Component.translatable("tfg.emi.ore_veins.temperature")
                                .append(Component.translatable("tfg.emi.ore_veins.temperature_range", minTemperature, maxTemperature)
                                        .withStyle(ChatFormatting.GREEN));
                    }
                }

                if (hasRain && hasTemp) {
                    holder.add(new InfoBadgeWidget(PADDING_X, offsetY, LEFT_COL_WIDTH, PARAM_HEIGHT,
                            0xFF4A90E2, rainLine, null, 0.0f, List.of()));
                    holder.add(new InfoBadgeWidget(rightColX, offsetY, RIGHT_COL_WIDTH, PARAM_HEIGHT,
                            tempAccent, tempLine, null, 0.0f, List.of()));
                } else if (hasRain) {
                    holder.add(new InfoBadgeWidget(PADDING_X, offsetY, GRAPH_WIDTH, PARAM_HEIGHT,
                            0xFF4A90E2, rainLine, null, 0.0f, List.of()));
                } else {
                    holder.add(new InfoBadgeWidget(PADDING_X, offsetY, GRAPH_WIDTH, PARAM_HEIGHT,
                            tempAccent, tempLine, null, 0.0f, List.of()));
                }
            }
            offsetY += PARAM_HEIGHT + PARAM_GAP_Y;
        }

        return offsetY + (SECTION_GAP - PARAM_GAP_Y);
    }

    /**
     * Vein Shape Tooltip.
     */
    private List<ClientTooltipComponent> buildShapeTooltip(OreVeinGraphWidget.VeinShape shape) {
        List<ClientTooltipComponent> list = new ArrayList<>();
        list.add(ClientTooltipComponent.create(
                shape.getDisplayName().copy().withStyle(ChatFormatting.GOLD).getVisualOrderText()));
        switch (shape) {
            case CLUSTER -> list.add(ClientTooltipComponent.create(
                    Component.translatable("tfg.emi.ore_veins.size", size)
                            .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
            case DISC -> {
                list.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.size", size)
                                .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
                list.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.height", height)
                                .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
            }
            case PIPE -> {
                list.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.radius", radius)
                                .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
                list.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.height", height)
                                .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
            }
        }
        return list;
    }

    private Component shapeDimensionShortText(OreVeinGraphWidget.VeinShape shape) {
        return switch (shape) {
            case CLUSTER -> Component.literal(String.valueOf(size)).withStyle(ChatFormatting.GOLD);
            case DISC -> Component.literal(size + "×" + height).withStyle(ChatFormatting.GOLD);
            case PIPE -> Component.literal(radius + "×" + height).withStyle(ChatFormatting.GOLD);
        };
    }

    /**
     * Biome Tooltip.
     */
    private List<ClientTooltipComponent> buildBiomeTooltip() {
        List<ClientTooltipComponent> lines = new ArrayList<>();
        if (biomeList == null) {
            return lines;
        }
        List<Component> validBiomes = new ArrayList<>();
        for (String biome : biomeList) {
            if (biome != null) {
                validBiomes.add(Component.translatable(biome));
            }
        }
        int perLine = 3;
        for (int i = 0; i < validBiomes.size(); i += perLine) {
            MutableComponent line = Component.empty().withStyle(ChatFormatting.GRAY);
            int end = Math.min(i + perLine, validBiomes.size());
            for (int j = i; j < end; j++) {
                if (j > i) {
                    line.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                }
                line.append(validBiomes.get(j).copy().withStyle(ChatFormatting.WHITE));
            }
            if (end < validBiomes.size()) {
                line.append(Component.literal(",").withStyle(ChatFormatting.DARK_GRAY));
            }
            lines.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
        return lines;
    }

    /**
     * Rarity Tooltip.
     */
    private Component rarityText() {
        Component rarityKey;

        if (rarity <= 100)
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.common").withStyle(ChatFormatting.GREEN);
        else if (rarity <= 200)
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.uncommon").withStyle(ChatFormatting.YELLOW);
        else if (rarity <= 300)
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.rare").withStyle(ChatFormatting.GOLD);
        else
            rarityKey = Component.translatable("tfg.emi.ore_veins.rarity.very_rare").withStyle(ChatFormatting.RED);

        return Component.empty().append(" [").append(rarityKey).append("]");
    }

    /**
     * Depth Tooltip.
     */
    private Component depthText() {
        if (indicatorDepth < 20)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.RED);
        else if (indicatorDepth < 50)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.GOLD);
        else if (indicatorDepth < 70)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.YELLOW);
        else if (indicatorDepth < 100)
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.DARK_GREEN);
        else
            return Component.literal(String.valueOf(indicatorDepth)).withStyle(ChatFormatting.GREEN);
    }

    // ========================= Rock Types ============================

    private record RockDisplaySlot(EmiIngredient ingredient, String category) {
    }

    private static final ResourceLocation OVERWORLD_DIMENSION = ResourceLocation.withDefaultNamespace("overworld");

    // Compact rock types into stacks for earth.
    private List<RockDisplaySlot> buildRockDisplaySlots() {
        if (rockEntries.isEmpty()) {
            return List.of();
        }
        if (!OVERWORLD_DIMENSION.equals(dimension)) {
            List<RockDisplaySlot> individual = new ArrayList<>(rockEntries.size());
            for (RockEntry entry : rockEntries) {
                individual.add(new RockDisplaySlot(EmiStack.of(entry.item()), entry.category()));
            }
            return individual;
        }

        Map<String, List<EmiStack>> grouped = new LinkedHashMap<>();
        for (RockEntry entry : rockEntries) {
            grouped.computeIfAbsent(entry.category(), k -> new ArrayList<>())
                    .add(EmiStack.of(entry.item()));
        }

        List<RockDisplaySlot> compacted = new ArrayList<>(grouped.size());
        for (var group : grouped.entrySet()) {
            compacted.add(new RockDisplaySlot(EmiIngredient.of(group.getValue()), group.getKey()));
        }
        return compacted;
    }

    private int createRockTypesWidget(@Nullable WidgetHolder holder, int offsetY) {
        populateRockCategoryDetails();
        Font font = Minecraft.getInstance().font;

        Component headerLabel = Component.translatable("tfg.emi.ore_veins.rock_types");
        if (rockCategoryDetails.isEmpty()) {
            if (holder != null) {
                holder.add(new InfoBadgeWidget(PADDING_X, offsetY, GRAPH_WIDTH, PARAM_HEIGHT,
                        0xFF8A8A94, headerLabel, null, 0.0f, List.of()));
            }
            offsetY += PARAM_HEIGHT + PARAM_GAP_Y;
        } else {
            // Geological Categorys
            int headerWidth = font.width(headerLabel) + 6;
            int firstChipW = 0;
            for (var entry : rockCategoryDetails.entrySet()) {
                MutableComponent chipText = Component.translatable("tfg.emi.ore_veins.rock_category." + entry.getKey())
                        .append(Component.literal(" (" + entry.getValue().count + ")"));
                firstChipW = Mth.clamp(Math.round(font.width(chipText) * 0.85f) + 8, 36, GRAPH_WIDTH);
                break;
            }
            boolean inlineFits = (headerWidth + firstChipW <= GRAPH_WIDTH);
            int curX = inlineFits ? (PADDING_X + headerWidth) : PADDING_X;
            int rowY = inlineFits ? offsetY : (offsetY + font.lineHeight + 2);

            if (holder != null) {
                int labelY = inlineFits ? (offsetY + (ROCK_CHIP_HEIGHT - font.lineHeight) / 2 + 1) : (offsetY + 1);
                holder.addText(headerLabel, PADDING_X, labelY, TEXT_COLOR, true);
            }

            for (var entry : rockCategoryDetails.entrySet()) {
                String category = entry.getKey();
                RockCategorySummary summary = entry.getValue();
                MutableComponent chipText = Component.translatable("tfg.emi.ore_veins.rock_category." + category)
                        .append(Component.literal(" (" + summary.count + ")"));
                int chipW = Mth.clamp(Math.round(font.width(chipText) * 0.85f) + 8, 36, GRAPH_WIDTH);

                if (curX + chipW > PADDING_X + GRAPH_WIDTH && curX > PADDING_X) {
                    rowY += ROCK_CHIP_HEIGHT + PARAM_GAP_Y;
                    curX = PADDING_X;
                }

                if (holder != null) {
                    int chipX = curX;
                    int chipY = rowY;
                    int accentColor = rockCategoryAccentColor(category);
                    int textOffsetY = Math.max(1, (ROCK_CHIP_HEIGHT - Math.round(font.lineHeight * 0.82f)) / 2);
                    List<ClientTooltipComponent> chipTooltip = buildSingleCategoryTooltip(category, summary);
                    holder.add(new Widget() {
                        private final Bounds bounds = new Bounds(chipX, chipY, chipW, ROCK_CHIP_HEIGHT);

                        @Override
                        public Bounds getBounds() {
                            return bounds;
                        }

                        @Override
                        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                            TFGClientHelpers.blitNineSliceTinted(graphics, ORE_BACKGROUND, 256, 256,
                                    chipX, chipY, chipW, ROCK_CHIP_HEIGHT,
                                    ROCK_CHIP_U, ROCK_CHIP_V, ROCK_CHIP_TEX_W, ROCK_CHIP_TEX_H, ROCK_CHIP_SLICE,
                                    accentColor);

                            drawScaledCenteredText(graphics, font, chipText,
                                    chipX + chipW / 2, chipY + textOffsetY, chipW - 6, 0.82f, TFGClientHelpers.lightenColor(accentColor, 0.35f));
                        }

                        @Override
                        public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
                            return chipTooltip;
                        }
                    });
                }

                curX += chipW + ROCK_CHIP_GAP;
            }
            offsetY = rowY + ROCK_CHIP_HEIGHT + 3;
        }

        List<RockDisplaySlot> displaySlots = buildRockDisplaySlots();
        if (displaySlots.isEmpty()) {
            return offsetY;
        }

        int totalRocks = displaySlots.size();
        int rows = (int) Math.ceil((double) totalRocks / ROCKS_PER_ROW);
        int maxCols = Math.min(ROCKS_PER_ROW, totalRocks);
        int trayW = maxCols * ROCK_CARD_WIDTH + 3;
        int trayH = rows * ROCK_CARD_HEIGHT + 3;
        int trayX = (DISPLAY_WIDTH - trayW) / 2;
        int trayY = offsetY;

        if (holder != null) {
            holder.add(new Widget() {
                private final Bounds bounds = new Bounds(trayX, trayY, trayW, trayH);

                @Override
                public Bounds getBounds() {
                    return bounds;
                }

                @Override
                public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                    for (int idx = 0; idx < totalRocks; idx++) {
                        int r = idx / ROCKS_PER_ROW;
                        int c = idx % ROCKS_PER_ROW;
                        int colsInRow = Math.min(ROCKS_PER_ROW, totalRocks - r * ROCKS_PER_ROW);
                        int rowStartX = trayX + (trayW - (colsInRow * ROCK_CARD_WIDTH - (ROCK_CARD_WIDTH - SLOT_SIZE))) / 2;
                        int sx = rowStartX + c * ROCK_CARD_WIDTH;
                        int sy = trayY + 2 + r * ROCK_CARD_HEIGHT;
                        int catColor = rockCategoryAccentColor(displaySlots.get(idx).category());
                        int barH = Math.max(1, ROCK_CARD_HEIGHT - SLOT_SIZE - 1);
                        graphics.fill(sx, sy + SLOT_SIZE, sx + SLOT_SIZE, sy + SLOT_SIZE + barH, catColor);
                    }
                }
            });

            for (int idx = 0; idx < totalRocks; idx++) {
                int r = idx / ROCKS_PER_ROW;
                int c = idx % ROCKS_PER_ROW;
                int colsInRow = Math.min(ROCKS_PER_ROW, totalRocks - r * ROCKS_PER_ROW);
                int rowStartX = trayX + (trayW - (colsInRow * ROCK_CARD_WIDTH - (ROCK_CARD_WIDTH - SLOT_SIZE))) / 2;
                int sx = rowStartX + c * ROCK_CARD_WIDTH;
                int sy = trayY + 2 + r * ROCK_CARD_HEIGHT;

                var widget = new SlotWidget(displaySlots.get(idx).ingredient(), sx, sy);
                widget.large(false);
                widget.drawBack(true);
                widget.recipeContext(this);
                holder.add(widget);
            }
        }

        return offsetY + trayH + PARAM_GAP_Y;
    }

    private List<ClientTooltipComponent> buildSingleCategoryTooltip(String category, RockCategorySummary summary) {
        List<ClientTooltipComponent> tooltip = new ArrayList<>();
        int accent = rockCategoryAccentColor(category);
        MutableComponent title = Component.translatable("tfg.emi.ore_veins.rock_category." + category)
                .withStyle(style -> style.withColor(accent & 0x00FFFFFF));
        tooltip.add(ClientTooltipComponent.create(title.getVisualOrderText()));

        if (!summary.subtypes.isEmpty()) {
            MutableComponent subLine = Component.empty();
            int i = 0;
            for (String subtype : summary.subtypes) {
                if (i++ > 0) {
                    subLine.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                }
                subLine.append(Component.translatable("tfg.emi.ore_veins.rock_subtype." + subtype)
                        .withStyle(ChatFormatting.WHITE));
            }
            tooltip.add(ClientTooltipComponent.create(subLine.getVisualOrderText()));
        }

        if (!summary.grades.isEmpty()) {
            MutableComponent gradeLine = Component.empty();
            int i = 0;
            for (String grade : summary.grades) {
                if (i++ > 0) {
                    gradeLine.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                }
                gradeLine.append(Component.translatable("tfg.emi.ore_veins.rock_grade." + grade)
                        .withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(ClientTooltipComponent.create(gradeLine.getVisualOrderText()));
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

    // Extra Info Params
    private int createInfoWidget(@Nullable WidgetHolder holder, int offsetY) {
        if (emiInfo == null) {
            return offsetY;
        }

        Set<String> ignoredKeys = Set.of("tfg.emi.ore_veins.projected.emi.1", "tfg.ore_vein.oilsands.emi.1");
        boolean hasAny = false;
        for (String part : emiInfo) {
            if (part != null && !ignoredKeys.contains(part)) {
                hasAny = true;
                break;
            }
        }
        if (!hasAny) {
            return offsetY;
        }

        offsetY += PARAM_GAP_Y;
        for (String part : emiInfo) {
            if (part != null && !ignoredKeys.contains(part)) {
                if (holder != null) {
                    Component infoText = Component.translatable(part);
                    List<ClientTooltipComponent> infoTooltip = List.of(
                            ClientTooltipComponent.create(infoText.getVisualOrderText()));
                    holder.add(new InfoBadgeWidget(PADDING_X, offsetY, GRAPH_WIDTH, PARAM_HEIGHT,
                            0xFF4A90E2, infoText, null, 0.0f, infoTooltip));
                }
                offsetY += PARAM_HEIGHT + 1;
            }
        }
        return offsetY;
    }

    // ============================ Rendering Helpers ==========================

    private static void drawScaledCenteredText(GuiGraphics graphics, Font font, Component text,
            int centerX, int y, int maxWidth, float defaultScale, int color) {
        int rawW = font.width(text);
        if (rawW <= 0) {
            return;
        }
        float scale = defaultScale;
        if (rawW * scale > maxWidth) {
            scale = (float) maxWidth / rawW;
        }
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(centerX - (rawW * scale) / 2.0f, y, 0);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.drawString(font, text, 0, 0, color, true);
        } finally {
            graphics.pose().popPose();
        }
    }

    private static final class InfoBadgeWidget extends Widget {
        private final Bounds bounds;
        private final int accentColor;
        private final Component label;
        @Nullable
        private final Component rightBadge;
        private final float progressFill;
        private final List<ClientTooltipComponent> tooltip;

        private InfoBadgeWidget(int x, int y, int width, int height,
                int accentColor, Component label, @Nullable Component rightBadge,
                float progressFill, List<ClientTooltipComponent> tooltip) {
            this.bounds = new Bounds(x, y, width, height);
            this.accentColor = accentColor;
            this.label = label;
            this.rightBadge = rightBadge;
            this.progressFill = progressFill;
            this.tooltip = tooltip;
        }

        @Override
        public Bounds getBounds() {
            return bounds;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            int x = bounds.x();
            int y = bounds.y();
            int w = bounds.width();
            int h = bounds.height();

            // Parameter Color Flags
            graphics.blit(ORE_BACKGROUND, x, y, PARAM_COLOR_U, PARAM_COLOR_V, PARAM_COLOR_WIDTH, PARAM_HEIGHT, 256, 256);
            int tintColor = (0xA8 << 24) | (accentColor & 0x00FFFFFF);
            graphics.fill(x, y, x + PARAM_COLOR_WIDTH, y + h, tintColor);

            int middleW = Math.max(0, w - PARAM_COLOR_WIDTH);
            TFGClientHelpers.blitThreeSliceTinted(
                    graphics, ORE_BACKGROUND,
                    256, 256,
                    x + PARAM_COLOR_WIDTH, y,
                    middleW, PARAM_HEIGHT,
                    PARAM_3S_U, PARAM_3S_V, 3, PARAM_HEIGHT, 1,
                    TFGClientHelpers.SliceDirection.HORIZONTAL,
                    0x00FFFFFF);

            if (progressFill > 0.0f) {
                int barLeft = x + PARAM_COLOR_WIDTH + 1;
                int barMaxW = Math.max(0, w - PARAM_COLOR_WIDTH - 2);
                int fillW = Math.max(1, Math.round(barMaxW * progressFill));
                graphics.fill(barLeft, y + h - 2, barLeft + fillW, y + h - 1, accentColor);
            }

            Font font = Minecraft.getInstance().font;
            int rightReserved = 0;
            if (rightBadge != null) {
                float rScale = 0.8f;
                int rWidth = Math.round(font.width(rightBadge) * rScale);
                rightReserved = rWidth + 4;
                graphics.pose().pushPose();
                try {
                    graphics.pose().translate(x + w - rWidth - 3, y + (h - font.lineHeight * rScale) / 2.0f + 0.5f, 0);
                    graphics.pose().scale(rScale, rScale, 1.0f);
                    graphics.drawString(font, rightBadge, 0, 0, TEXT_COLOR, true);
                } finally {
                    graphics.pose().popPose();
                }
            }

            int maxTextW = Math.max(16, w - PARAM_COLOR_WIDTH - 6 - rightReserved);
            int rawW = font.width(label);
            if (rawW > 0) {
                float scale = Math.min(0.88f, (float) maxTextW / rawW);
                float textY = y + (h - font.lineHeight * scale) / 2.0f + 0.5f;
                graphics.pose().pushPose();
                try {
                    graphics.pose().translate(x + PARAM_COLOR_WIDTH + 3, textY, 0);
                    graphics.pose().scale(scale, scale, 1.0f);
                    graphics.drawString(font, label, 0, 0, TEXT_COLOR, true);
                } finally {
                    graphics.pose().popPose();
                }
            }
        }

        @Override
        public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
            return tooltip;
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
