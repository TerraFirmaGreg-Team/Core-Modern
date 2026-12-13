package su.terrafirmagreg.core.compat.emi.widgets;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import lombok.Getter;

@SuppressWarnings({ "NoTranslation", "SameParameterValue" })
public class OreVeinGraphWidget extends Widget {

    @Getter
    public enum VeinShape {
        CLUSTER("tfg.emi.ore_veins.shape.cluster"),
        DISC("tfg.emi.ore_veins.shape.disc"),
        PIPE("tfg.emi.ore_veins.shape.pipe");

        private final String translationKey;

        VeinShape(String translationKey) {
            this.translationKey = translationKey;
        }

        public Component getDisplayName() {
            return Component.translatable(translationKey);
        }

        public static VeinShape from(int height, int radius) {
            if (radius > 0) {
                return PIPE;
            } else if (height > 0) {
                return DISC;
            } else {
                return CLUSTER;
            }
        }
    }

    /**
     * Ore speckle color and its relative weight in the vein composition.
     */
    public record WeightedColor(int color, int weight) {
    }

    private static final int SURFACE_Y = 70;
    private static final ResourceLocation OVERWORLD_DIMENSION = ResourceLocation.withDefaultNamespace("overworld");

    private static final int BG_SKY_COLOR = 0xFF26303D;
    private static final int BG_BASE_COLOR = 0xFF262628;
    private static final int GRID_COLOR = 0xFF343438;
    private static final int ZERO_LINE_COLOR = 0xFF52525C;
    private static final int AXIS_COLOR = 0xFFA8A8A8;
    private static final int SURFACE_COLOR = 0xFF55AA55;
    private static final int VEIN_BASE_COLOR = 0xFFE8A338;
    private static final int VEIN_FILL_BASE_COLOR = 0xFF4A3D2E;
    private static final int VEIN_SPECKLE_COLOR = 0xFFFFD275;
    private static final int LAVA_COLOR = 0xFFCF4A1F;
    private static final int INDICATOR_COLOR = 0xFF55FFFF;
    private static final int CROSSHAIR_COLOR = 0x60FFFFFF;

    private static final int AXIS_GUTTER_WIDTH = 22;

    private final Bounds bounds;
    private final VeinShape shape;
    private final int minY;
    private final int maxY;
    private final int effectiveMinY;
    private final int effectiveMaxY;
    private final int size;
    private final int height;
    private final int radius;
    private final double density;
    private final boolean project;
    private final boolean nearLava;
    private final int indicatorDepth;
    private final boolean isOverworld;
    private final List<WeightedColor> speckleColors;
    private final int totalSpeckleWeight;

    private final int graphMinY;
    private final int graphMaxY;

    public OreVeinGraphWidget(int x, int y, int width, int height,
            int minY, int maxY, int size,
            int heightVal, int radius,
            double density, boolean project,
            int indicatorDepth) {
        this(x, y, width, height,
                VeinShape.from(heightVal, radius),
                OVERWORLD_DIMENSION,
                minY, maxY, size, heightVal, radius,
                density, project, false, indicatorDepth, List.of());
    }

    public OreVeinGraphWidget(int x, int y, int width, int height,
            ResourceLocation dimension,
            int minY, int maxY, int size,
            int heightVal, int radius,
            double density, boolean project,
            boolean nearLava, int indicatorDepth) {
        this(x, y, width, height,
                VeinShape.from(heightVal, radius),
                dimension,
                minY, maxY, size, heightVal, radius,
                density, project, nearLava, indicatorDepth, List.of());
    }

    public OreVeinGraphWidget(int x, int y, int width, int height,
            ResourceLocation dimension,
            int minY, int maxY, int size,
            int heightVal, int radius,
            double density, boolean project,
            boolean nearLava, int indicatorDepth,
            List<WeightedColor> speckleColors) {
        this(x, y, width, height,
                VeinShape.from(heightVal, radius),
                dimension,
                minY, maxY, size, heightVal, radius,
                density, project, nearLava, indicatorDepth, speckleColors);
    }

    public OreVeinGraphWidget(int x, int y, int width, int height,
            VeinShape shape, ResourceLocation dimension,
            int minY, int maxY, int size, int heightVal, int radius,
            double density, boolean project,
            boolean nearLava, int indicatorDepth) {
        this(x, y, width, height, shape, dimension, minY, maxY, size, heightVal, radius,
                density, project, nearLava, indicatorDepth, List.of());
    }

    public OreVeinGraphWidget(int x, int y, int width, int height,
            VeinShape shape, ResourceLocation dimension,
            int minY, int maxY, int size, int heightVal, int radius,
            double density, boolean project,
            boolean nearLava, int indicatorDepth,
            List<WeightedColor> speckleColors) {
        this.bounds = new Bounds(x, y, width, height);
        this.shape = shape;
        this.minY = minY;
        this.maxY = maxY;
        this.size = size;
        this.height = heightVal;
        this.radius = radius;
        this.density = density;
        this.project = project;
        this.nearLava = nearLava;
        this.indicatorDepth = indicatorDepth;
        this.isOverworld = OVERWORLD_DIMENSION.equals(dimension);
        this.speckleColors = speckleColors != null ? List.copyOf(speckleColors) : List.of();
        int weightSum = 0;
        for (WeightedColor wc : this.speckleColors) {
            weightSum += Math.max(1, wc.weight());
        }
        this.totalSpeckleWeight = weightSum;

        int effMin = project ? (SURFACE_Y + minY) : minY;
        int effMax = project ? (SURFACE_Y + maxY) : maxY;
        this.effectiveMinY = Math.min(effMin, effMax);
        this.effectiveMaxY = Math.max(effMin, effMax);

        int span = this.effectiveMaxY - this.effectiveMinY;
        int margin = Math.max(12, span / 4);
        int targetMin = this.effectiveMinY - margin;
        int targetMax = this.effectiveMaxY + margin;

        if (project) {
            targetMax = Math.max(targetMax, SURFACE_Y + 14);
            targetMin = Math.min(targetMin, SURFACE_Y - 16);
        } else if (isOverworld && this.effectiveMaxY >= 35 && this.effectiveMinY <= 90) {
            targetMax = Math.max(targetMax, SURFACE_Y + 10);
            targetMin = Math.min(targetMin, SURFACE_Y - 16);
        }

        int gMin = (int) (Math.floor(targetMin / 16.0) * 16);
        int gMax = (int) (Math.ceil(targetMax / 16.0) * 16);
        if (gMax - gMin < 32) {
            gMax = gMin + 32;
        }
        this.graphMinY = gMin;
        this.graphMaxY = gMax;
    }

    @Override
    public Bounds getBounds() {
        return this.bounds;
    }

    private int worldToScreenY(int worldY, int plotTop, int plotBottom) {
        double ratio = (double) (worldY - this.graphMinY) / (this.graphMaxY - this.graphMinY);
        return plotBottom - (int) Math.round(ratio * (plotBottom - plotTop));
    }

    private int screenToWorldY(int screenY, int plotTop, int plotBottom) {
        double ratio = (double) (plotBottom - screenY) / (plotBottom - plotTop);
        return (int) Math.round(this.graphMinY + ratio * (this.graphMaxY - this.graphMinY));
    }

    private int surfaceProfileOffset(int x, int plotLeft, int plotRight) {
        if (!this.project) {
            return 0;
        }
        int plotWidth = Math.max(1, plotRight - plotLeft);
        double t = (double) (x - plotLeft) / plotWidth;
        double wave = Math.sin(t * Math.PI * 2.0 - 0.5) * 3.5;
        return (int) Math.round(wave);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        var font = Minecraft.getInstance().font;

        int left = this.bounds.x();
        int top = this.bounds.y();
        int width = this.bounds.width();
        int height = this.bounds.height();
        int right = left + width;
        int bottom = top + height;

        int plotLeft = left + AXIS_GUTTER_WIDTH;
        int plotRight = right - 2;
        int plotTop = top + 2;
        int plotBottom = bottom - 2;

        // Strata background
        guiGraphics.fill(left, top, right, bottom, BG_BASE_COLOR);
        if ((this.project || this.isOverworld) && SURFACE_Y >= this.graphMinY) {
            int surfY = Mth.clamp(worldToScreenY(SURFACE_Y, plotTop, plotBottom), plotTop, plotBottom);
            if (surfY > plotTop) {
                guiGraphics.fill(plotLeft, plotTop, plotRight, surfY, BG_SKY_COLOR);
            }
        }

        // Grid lines.
        for (int yLevel = this.graphMinY; yLevel <= this.graphMaxY; yLevel += 16) {
            int sy = worldToScreenY(yLevel, plotTop, plotBottom);
            if (sy >= plotTop && sy <= plotBottom) {
                int lineColor = (yLevel == 0) ? ZERO_LINE_COLOR : GRID_COLOR;
                guiGraphics.fill(plotLeft, sy, plotRight, sy + 1, lineColor);
            }
        }

        // Near-lava bottom color.
        if (this.nearLava) {
            guiGraphics.fill(plotLeft, plotBottom - 2, plotRight, plotBottom, LAVA_COLOR);
        }

        // Y-axis line and ticks.
        int axisX = plotLeft - 1;
        guiGraphics.fill(axisX, plotTop, axisX + 1, plotBottom, AXIS_COLOR);

        // Vein Y bounds.
        int veinBottomY = worldToScreenY(this.effectiveMinY, plotTop, plotBottom);
        int veinTopY = worldToScreenY(this.effectiveMaxY, plotTop, plotBottom);
        if (veinTopY > veinBottomY) {
            int tmp = veinTopY;
            veinTopY = veinBottomY;
            veinBottomY = tmp;
        }

        // Guide lines for vein bounds (only when fixed Y, since projected veins curve with surface).
        int guideColor = (90 << 24) | (VEIN_BASE_COLOR & 0x00FFFFFF);
        if (!this.project) {
            drawDashedHLine(guiGraphics, plotLeft, plotRight, veinTopY, guideColor);
            drawDashedHLine(guiGraphics, plotLeft, plotRight, veinBottomY, guideColor);
        }

        // Vein shape.
        int centerX = plotLeft + (plotRight - plotLeft) / 2;
        int veinH = Math.max(4, veinBottomY - veinTopY);
        int centerY = (veinTopY + veinBottomY) / 2;
        int alpha = (int) Mth.clamp(this.density * 135 + 55, 55, 190);
        int fillColor = (alpha << 24) | (VEIN_FILL_BASE_COLOR & 0x00FFFFFF);

        renderVeinShape(guiGraphics, centerX, centerY, veinTopY, veinBottomY, veinH,
                plotLeft, plotRight, plotTop, plotBottom, fillColor, VEIN_BASE_COLOR);

        // Surface reference line.
        if ((this.project || this.isOverworld) && SURFACE_Y >= this.graphMinY && SURFACE_Y <= this.graphMaxY) {
            int surfaceScreenY = worldToScreenY(SURFACE_Y, plotTop, plotBottom);
            if (surfaceScreenY >= plotTop && surfaceScreenY <= plotBottom) {
                if (this.project) {
                    for (int x = plotLeft; x < plotRight; x++) {
                        int sy = Mth.clamp(surfaceScreenY + surfaceProfileOffset(x, plotLeft, plotRight), plotTop, plotBottom);
                        guiGraphics.fill(x, sy, x + 1, sy + 1, SURFACE_COLOR);
                    }
                } else {
                    drawDashedHLine(guiGraphics, plotLeft, plotRight, surfaceScreenY, SURFACE_COLOR);
                }
                if (this.indicatorDepth > 0) {
                    int indY = Mth.clamp(surfaceScreenY + surfaceProfileOffset(centerX, plotLeft, plotRight), plotTop + 1, plotBottom - 1);
                    guiGraphics.fill(centerX - 1, indY - 2, centerX + 2, indY + 1, INDICATOR_COLOR);
                }
            }
        }

        // Y-axis labels inside left gutter.
        drawAxisLabels(guiGraphics, font, left + 2, axisX - 2, plotTop, plotBottom, veinTopY, veinBottomY);

        // Hover crosshair.
        if (this.bounds.contains(mouseX, mouseY) && mouseX >= plotLeft && mouseX < plotRight) {
            guiGraphics.fill(plotLeft, mouseY, plotRight, mouseY + 1, CROSSHAIR_COLOR);
            guiGraphics.fill(mouseX, plotTop, mouseX + 1, plotBottom, CROSSHAIR_COLOR);
        }
    }

    private void drawAxisLabels(GuiGraphics guiGraphics, Font font,
            int minX, int labelRightX, int plotTop, int plotBottom, int veinTopY, int veinBottomY) {
        int lineH = font.lineHeight;
        if (this.project) {
            int surfY = worldToScreenY(SURFACE_Y, plotTop, plotBottom);
            int surfLabelY = Mth.clamp(surfY - lineH / 2, plotTop, plotBottom - lineH);
            String surfLabel = "0";
            guiGraphics.drawString(font, surfLabel, Math.max(minX, labelRightX - font.width(surfLabel)), surfLabelY, SURFACE_COLOR, false);

            String minLabel = formatSignedOffset(this.minY);
            int minLabelY = Mth.clamp(veinBottomY - lineH / 2, surfLabelY + lineH + 1, plotBottom - lineH);
            if (minLabelY <= plotBottom - lineH) {
                guiGraphics.drawString(font, minLabel, Math.max(minX, labelRightX - font.width(minLabel)), minLabelY, VEIN_SPECKLE_COLOR, false);
            }
        } else {
            String maxLabel = String.valueOf(this.effectiveMaxY);
            String minLabel = String.valueOf(this.effectiveMinY);

            int maxLabelY = Mth.clamp(veinTopY - lineH / 2, plotTop, plotBottom - lineH * 2 - 2);
            int minLabelY = Mth.clamp(veinBottomY - lineH / 2, maxLabelY + lineH + 2, plotBottom - lineH);

            guiGraphics.drawString(font, maxLabel, Math.max(minX, labelRightX - font.width(maxLabel)), maxLabelY, VEIN_SPECKLE_COLOR, false);
            guiGraphics.drawString(font, minLabel, Math.max(minX, labelRightX - font.width(minLabel)), minLabelY, VEIN_SPECKLE_COLOR, false);

            // Show tick label if it doesn't collide with min/max labels.
            if (this.graphMinY < 0 && this.graphMaxY > 0) {
                int zeroY = worldToScreenY(0, plotTop, plotBottom) - lineH / 2;
                if (zeroY >= plotTop && zeroY <= plotBottom - lineH
                        && Math.abs(zeroY - maxLabelY) >= lineH + 1
                        && Math.abs(zeroY - minLabelY) >= lineH + 1) {
                    String zeroLabel = "0";
                    guiGraphics.drawString(font, zeroLabel, Math.max(minX, labelRightX - font.width(zeroLabel)), zeroY, AXIS_COLOR, false);
                }
            }
        }
    }

    private void renderVeinShape(GuiGraphics guiGraphics, int centerX, int centerY,
            int topY, int bottomY, int veinH,
            int plotLeft, int plotRight, int plotTop, int plotBottom,
            int fillColor, int outlineColor) {
        int plotW = plotRight - plotLeft;
        int maxRadiusX = Math.max(6, plotW / 2 - 4);

        switch (this.shape) {
            case CLUSTER -> {
                int scaledSize = this.size > 0 ? Mth.clamp((int) Math.round(this.size * 0.55), 8, maxRadiusX) : 14;
                int rx = Math.min(maxRadiusX, scaledSize);
                int ry = Math.max(3, veinH / 2);
                drawClusterShape(guiGraphics, centerX, centerY, rx, ry, plotLeft, plotRight, plotTop, plotBottom, fillColor, outlineColor);
            }
            case DISC -> {
                int scaledSize = this.size > 0 ? Mth.clamp((int) Math.round(this.size * 0.75), 14, maxRadiusX) : maxRadiusX - 2;
                int rx = Math.min(maxRadiusX, scaledSize);
                int halfH = Math.max(3, veinH / 2);
                int discTop = centerY - halfH;
                int discBottom = centerY + halfH;
                drawSlabShape(guiGraphics, centerX, rx, discTop, discBottom, plotLeft, plotRight, plotTop, plotBottom, fillColor, outlineColor);
            }
            case PIPE -> {
                int rx = Math.min(maxRadiusX, Mth.clamp(this.radius > 0 ? this.radius : 6, 4, 16));
                drawSlabShape(guiGraphics, centerX, rx, topY, bottomY, plotLeft, plotRight, plotTop, plotBottom, fillColor, outlineColor);
            }
        }
    }

    private void drawClusterShape(GuiGraphics graphics, int cx, int cy, int rx, int ry,
            int plotLeft, int plotRight, int plotTop, int plotBottom,
            int fillColor, int outlineColor) {
        if (rx <= 0 || ry <= 0) {
            return;
        }
        int xStart = Math.max(plotLeft, cx - rx);
        int xEnd = Math.min(plotRight - 1, cx + rx);
        for (int x = xStart; x <= xEnd; x++) {
            int dx = x - cx;
            double ratio = (double) (dx * dx) / (rx * rx);
            if (ratio <= 1.0) {
                int halfH = (int) Math.round(ry * Math.sqrt(1.0 - ratio));
                int surfShift = surfaceProfileOffset(x, plotLeft, plotRight);
                int colTop = Mth.clamp(cy - halfH + surfShift, plotTop, plotBottom);
                int colBottom = Mth.clamp(cy + halfH + surfShift, plotTop, plotBottom);
                if (colBottom >= colTop) {
                    graphics.fill(x, colTop, x + 1, colBottom + 1, fillColor);
                    graphics.fill(x, colTop, x + 1, colTop + 1, outlineColor);
                    graphics.fill(x, colBottom, x + 1, colBottom + 1, outlineColor);
                    drawOreSpecklesColumn(graphics, x, colTop + 1, colBottom - 1, plotLeft, plotTop);
                }
            }
        }
    }

    private void drawSlabShape(GuiGraphics graphics, int cx, int rx, int yTop, int yBottom,
            int plotLeft, int plotRight, int plotTop, int plotBottom,
            int fillColor, int outlineColor) {
        int xStart = Math.max(plotLeft, cx - rx);
        int xEnd = Math.min(plotRight - 1, cx + rx);
        for (int x = xStart; x <= xEnd; x++) {
            int surfShift = surfaceProfileOffset(x, plotLeft, plotRight);
            int colTop = Mth.clamp(yTop + surfShift, plotTop, plotBottom);
            int colBottom = Mth.clamp(yBottom + surfShift, plotTop, plotBottom);
            if (colBottom >= colTop) {
                graphics.fill(x, colTop, x + 1, colBottom + 1, fillColor);
                if (x == xStart || x == xEnd) {
                    graphics.fill(x, colTop, x + 1, colBottom + 1, outlineColor);
                } else {
                    graphics.fill(x, colTop, x + 1, colTop + 1, outlineColor);
                    graphics.fill(x, colBottom, x + 1, colBottom + 1, outlineColor);
                    drawOreSpecklesColumn(graphics, x, colTop + 1, colBottom - 1, plotLeft, plotTop);
                }
            }
        }
    }

    private void drawOreSpecklesColumn(GuiGraphics graphics, int x, int yStart, int yEnd, int plotLeft, int plotTop) {
        if (yEnd < yStart) {
            return;
        }
        int threshold = (int) Mth.clamp(this.density * 48.0, 6.0, 50.0);
        int relX = x - plotLeft;
        for (int y = yStart; y <= yEnd; y += 2) {
            int relY = y - plotTop;
            int hash = Math.floorMod((relX * 73856093) ^ (relY * 19349663), 100);
            if (hash < threshold) {
                int speckleColor = pickSpeckleColor(relX, relY);
                graphics.fill(x, y, x + 1, y + 1, speckleColor);
            }
        }
    }

    private int pickSpeckleColor(int relX, int relY) {
        if (this.speckleColors.isEmpty() || this.totalSpeckleWeight <= 0) {
            return VEIN_SPECKLE_COLOR;
        }
        if (this.speckleColors.size() == 1) {
            return this.speckleColors.get(0).color();
        }
        int mixed = (relX * 0x9E3779B9) ^ (relY * 0x85EBCA77);
        mixed ^= (mixed >>> 16);
        int roll = Math.floorMod(mixed, this.totalSpeckleWeight);
        int cumulative = 0;
        for (WeightedColor entry : this.speckleColors) {
            cumulative += Math.max(1, entry.weight());
            if (roll < cumulative) {
                return entry.color();
            }
        }
        return this.speckleColors.get(this.speckleColors.size() - 1).color();
    }

    private void drawDashedHLine(GuiGraphics graphics, int x1, int x2, int y, int color) {
        for (int x = x1; x < x2; x += 4) {
            int endX = Math.min(x + 2, x2);
            graphics.fill(x, y, endX, y + 1, color);
        }
    }

    private static String formatSignedOffset(int val) {
        return val > 0 ? "+" + val : String.valueOf(val);
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        List<ClientTooltipComponent> tooltips = new ArrayList<>();

        if (this.bounds.contains(mouseX, mouseY)) {
            tooltips.add(ClientTooltipComponent.create(
                    this.shape.getDisplayName().copy().withStyle(ChatFormatting.GOLD).getVisualOrderText()));

            MutableComponent rangeStr = Component.translatable("tfg.emi.ore_veins.graph.y_range")
                    .withStyle(ChatFormatting.GRAY);
            if (this.project) {
                rangeStr.append(Component.translatable("tfg.emi.ore_veins.graph.surface_offset",
                        formatSignedOffset(this.minY), formatSignedOffset(this.maxY))
                        .withStyle(ChatFormatting.GREEN));
            } else {
                rangeStr.append(Component.literal(this.effectiveMinY + " -> " + this.effectiveMaxY)
                        .withStyle(ChatFormatting.WHITE));
            }
            tooltips.add(ClientTooltipComponent.create(rangeStr.getVisualOrderText()));

            tooltips.add(ClientTooltipComponent.create(
                    Component.translatable("tfg.emi.ore_veins.graph.density", Math.round(this.density * 100))
                            .withStyle(ChatFormatting.GRAY).getVisualOrderText()));

            switch (this.shape) {
                case CLUSTER -> {
                    if (this.size > 0) {
                        tooltips.add(ClientTooltipComponent.create(
                                Component.translatable("tfg.emi.ore_veins.graph.cluster_size", this.size)
                                        .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
                    }
                }
                case DISC -> tooltips.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.graph.disc_size", this.size, this.height)
                                .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
                case PIPE -> tooltips.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.graph.pipe_size", this.radius, this.height)
                                .withStyle(ChatFormatting.GRAY).getVisualOrderText()));
            }

            if (this.indicatorDepth > 0) {
                tooltips.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.graph.indicator_depth", this.indicatorDepth)
                                .withStyle(ChatFormatting.AQUA).getVisualOrderText()));
            }

            int plotTop = this.bounds.y() + 2;
            int plotBottom = this.bounds.y() + this.bounds.height() - 2;
            if (this.project) {
                int hoverOffset = screenToWorldY(mouseY, plotTop, plotBottom) - SURFACE_Y;
                tooltips.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.graph.hover_surface", formatSignedOffset(hoverOffset))
                                .withStyle(ChatFormatting.GREEN).getVisualOrderText()));
            } else {
                int hoverY = screenToWorldY(mouseY, plotTop, plotBottom);
                tooltips.add(ClientTooltipComponent.create(
                        Component.translatable("tfg.emi.ore_veins.graph.hover_y", hoverY)
                                .withStyle(ChatFormatting.YELLOW).getVisualOrderText()));
            }
        }

        return tooltips;
    }
}
