package su.terrafirmagreg.core.compat.emi.widgets;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;

import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import lombok.Getter;

public class OreVeinGraphWidget extends Widget {

    @Getter
    public enum VeinShape {
        CLUSTER("Cluster Vein"),
        DISC("Disc Vein"),
        PIPE("Pipe Vein");

        private final String displayName;

        VeinShape(String displayName) {
            this.displayName = displayName;
        }

        public static VeinShape from(int size, int height, int radius) {
            if (radius > 0) {
                return PIPE;
            } else if (height > 0) {
                return DISC;
            } else {
                return CLUSTER;
            }
        }
    }

    private static final int SURFACE_Y = 70;

    private static final int MAIN_COLOR = 0xFFEA097B;
    private static final int BG_COLOR = 0xFF1A0318;
    private static final int SURFACE_COLOR = 0xFFF28730;
    private static final int GRID_COLOR = 0xFF360431;
    private static final int SECONDARY_COLOR = 0xFFFD6C7F;
    private static final int TERTIARY_COLOR = 0xFF970378;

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
    private final int indicatorDepth;

    private final int graphMinY;
    private final int graphMaxY;

    public OreVeinGraphWidget(int x, int y, int width, int height,
            int minY, int maxY, int size,
            int heightVal, int radius,
            double density, boolean project,
            int indicatorDepth) {
        this(x, y, width, height,
                VeinShape.from(size, heightVal, radius),
                minY, maxY, size, heightVal, radius,
                density, project, indicatorDepth);
    }

    public OreVeinGraphWidget(int x, int y, int width, int height,
            VeinShape shape, int minY, int maxY,
            int size, int heightVal, int radius,
            double density, boolean project,
            int indicatorDepth) {
        this.bounds = new Bounds(x, y, width, height);
        this.shape = shape;
        this.minY = minY;
        this.maxY = maxY;
        this.size = size;
        this.height = heightVal;
        this.radius = radius;
        this.density = density;
        this.project = project;
        this.indicatorDepth = indicatorDepth;

        int effMin = project ? (SURFACE_Y + minY) : minY;
        int effMax = project ? (SURFACE_Y + maxY) : maxY;
        this.effectiveMinY = Math.min(effMin, effMax);
        this.effectiveMaxY = Math.max(effMin, effMax);

        int span = this.effectiveMaxY - this.effectiveMinY;
        int margin = Math.max(12, span / 4);
        int targetMin = this.effectiveMinY - margin;
        int targetMax = this.effectiveMaxY + margin;

        if (project || (this.effectiveMinY <= 75 && this.effectiveMaxY >= 40)) {
            targetMax = Math.max(targetMax, SURFACE_Y + 8);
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

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {

        var font = Minecraft.getInstance().font;
        int fontHeight = font.lineHeight;

        int left = this.bounds.x();
        int top = this.bounds.y();
        int width = this.bounds.width();
        int height = this.bounds.height();
        int right = left + width;
        int bottom = top + height;

        int plotLeft = left + 1;
        int plotRight = right - 1;
        int plotTop = top + 2;
        int plotBottom = bottom - 2;

        // Background.
        guiGraphics.fill(left, top, right, bottom, BG_COLOR);

        // Grid lines.
        for (int yLevel = this.graphMinY; yLevel <= this.graphMaxY; yLevel += 5) {
            int sy = worldToScreenY(yLevel, plotTop, plotBottom);
            if (sy >= plotTop && sy <= plotBottom) {
                guiGraphics.fill(plotLeft, sy, plotRight, sy + 1, GRID_COLOR);
            }
        }

        // Axis Line.
        int axisLineX = left + 10;
        guiGraphics.fill(axisLineX, plotTop - 1, axisLineX + 1, plotBottom + 1, MAIN_COLOR);
        String yAxisLabel = "Y";
        guiGraphics.drawString(font, yAxisLabel, left + 3, top + 3, MAIN_COLOR, false);
        for (int yLevel = this.graphMinY; yLevel <= this.graphMaxY; yLevel += 10) {
            int sy = worldToScreenY(yLevel, plotTop, plotBottom);
            if (sy >= plotTop && sy <= plotBottom) {
                guiGraphics.fill(axisLineX - 2, sy, axisLineX, sy + 1, MAIN_COLOR);
            }
        }

        // Center vertical axis line.
        int centerX = left + (width / 2);
        //        guiGraphics.fill(centerX, plotTop, centerX + 1, plotBottom, GRID_COLOR);

        // Min Y and Max Y marker lines.
        int veinBottomY = worldToScreenY(this.effectiveMinY, plotTop, plotBottom);
        int veinTopY = worldToScreenY(this.effectiveMaxY, plotTop, plotBottom);

        if (veinTopY > veinBottomY) {
            int tmp = veinTopY;
            veinTopY = veinBottomY;
            veinBottomY = tmp;
        }

        // Guide lines for vein bounds.
        int guideLineColor = (100 << 24) | (MAIN_COLOR & 0x00FFFFFF);
        drawDashedHLine(guiGraphics, plotLeft, plotRight, veinTopY, guideLineColor);
        drawDashedHLine(guiGraphics, plotLeft, plotRight, veinBottomY, guideLineColor);

        // Surface reference line.
        if (SURFACE_Y >= this.graphMinY && SURFACE_Y <= this.graphMaxY) {
            int surfaceScreenY = worldToScreenY(SURFACE_Y, plotTop, plotBottom);
            if (surfaceScreenY >= plotTop && surfaceScreenY <= plotBottom) {
                drawDashedHLine(guiGraphics, plotLeft, plotRight, surfaceScreenY, SURFACE_COLOR);
            }
            if (this.project) {
                guiGraphics.drawString(font, "Surface", axisLineX + 3, surfaceScreenY - fontHeight - 1, SURFACE_COLOR, false);
            }
        }

        // Vein Shape.
        int veinH = Math.max(4, veinBottomY - veinTopY);
        int centerY = (veinTopY + veinBottomY) / 2;

        // Opacity scaled with vein density.
        int alpha = (int) Mth.clamp(this.density * 180 + 35, 30, 215);
        int baseRgb = MAIN_COLOR;
        int fillColor = (alpha << 24) | (baseRgb & 0x00FFFFFF);

        renderVeinShape(guiGraphics, centerX, centerY, veinTopY, veinBottomY, veinH, plotLeft, plotRight, fillColor, baseRgb);

        // Border.
        int borderColor = MAIN_COLOR;
        guiGraphics.fill(left, top, right, top + 1, borderColor);
        guiGraphics.fill(left, bottom - 1, right, bottom, borderColor);
        guiGraphics.fill(left, top, left + 1, bottom, borderColor);
        guiGraphics.fill(right - 1, top, right, bottom, borderColor);

        // Labels for Min Y & Max Y.
        String maxText = String.valueOf(this.effectiveMaxY);
        String minText = String.valueOf(this.effectiveMinY);

        int maxTextY = Math.max(top + 2, Math.min(bottom - 18, veinTopY - 8));
        int minTextY = Math.min(bottom - 10, Math.max(top + 10, veinBottomY + 1));

        if (!this.project) {
            guiGraphics.drawString(font, maxText, axisLineX + 3, maxTextY, MAIN_COLOR, false);
            guiGraphics.drawString(font, minText, axisLineX + 3, minTextY, MAIN_COLOR, false);
        }

        // Shape type indicator.
        String shapeLabel = this.shape.getDisplayName();
        guiGraphics.drawString(font, shapeLabel, right - font.width(shapeLabel) - 2, top + 2, SECONDARY_COLOR, false);

        // Hover effect.
        if (this.bounds.contains(mouseX, mouseY)) {
            guiGraphics.fill(plotLeft, mouseY, plotRight, mouseY + 1, guideLineColor);
            guiGraphics.fill(mouseX, plotTop, mouseX + 1, plotBottom, guideLineColor);
        }
    }

    private void renderVeinShape(GuiGraphics guiGraphics, int centerX, int centerY,
            int topY, int bottomY, int veinH,
            int plotLeft, int plotRight,
            int fillColor, int outlineColor) {
        int maxRadiusX = Math.max(6, (plotRight - plotLeft) / 2 - 4);

        switch (this.shape) {
            case CLUSTER -> {
                int rx = Math.min(maxRadiusX, Math.max(8, (int) (veinH * 0.65)));
                int ry = Math.max(2, veinH / 2);
                drawFilledEllipse(guiGraphics, centerX, centerY, rx, ry, fillColor);
                drawEllipseOutline(guiGraphics, centerX, centerY, rx, ry, outlineColor);
            }
            case DISC -> {
                int rx = Math.min(maxRadiusX, Math.max(12, (int) (maxRadiusX * 0.85)));
                int halfH = Math.max(2, veinH / 2);
                int discTop = centerY - halfH;
                int discBottom = centerY + halfH;
                guiGraphics.fill(centerX - rx, discTop, centerX + rx + 1, discBottom + 1, fillColor);
                drawRectOutline(guiGraphics, centerX - rx, discTop, centerX + rx + 1, discBottom + 1, outlineColor);
                drawRectOutline(guiGraphics, centerX - rx + 4, discTop, centerX + rx - 3, discBottom + 1, (200 << 24) | (outlineColor & 0x00FFFFFF));
                drawRectOutline(guiGraphics, centerX - rx + 16, discTop, centerX + rx - 15, discBottom + 1, (100 << 24) | (outlineColor & 0x00FFFFFF));
                drawRectOutline(guiGraphics, centerX - rx + 32, discTop, centerX + rx - 31, discBottom + 1, (50 << 24) | (outlineColor & 0x00FFFFFF));
            }
            case PIPE -> {
                int rx = Math.min(maxRadiusX, Math.max(4, Math.min(12, this.radius > 0 ? this.radius * 2 : 6)));
                guiGraphics.fill(centerX - rx, topY, centerX + rx + 1, bottomY + 1, fillColor);
                drawRectOutline(guiGraphics, centerX - rx, topY, centerX + rx + 1, bottomY + 1, outlineColor);
            }
        }
    }

    private void drawFilledEllipse(GuiGraphics graphics, int cx, int cy, int rx, int ry, int fillColor) {
        if (rx <= 0 || ry <= 0)
            return;
        for (int y = cy - ry; y <= cy + ry; y++) {
            int dy = y - cy;
            double ratio = (double) (dy * dy) / (ry * ry);
            if (ratio <= 1.0) {
                int dx = (int) Math.round(rx * Math.sqrt(1.0 - ratio));
                graphics.fill(cx - dx, y, cx + dx + 1, y + 1, fillColor);
            }
        }
    }

    private void drawEllipseOutline(GuiGraphics graphics, int cx, int cy, int rx, int ry, int outlineColor) {
        if (rx <= 0 || ry <= 0)
            return;
        int prevDx = -1;
        for (int y = cy - ry; y <= cy + ry; y++) {
            int dy = y - cy;
            double ratio = (double) (dy * dy) / (ry * ry);
            if (ratio <= 1.0) {
                int dx = (int) Math.round(rx * Math.sqrt(1.0 - ratio));
                graphics.fill(cx - dx, y, cx - dx + 1, y + 1, outlineColor);
                graphics.fill(cx + dx, y, cx + dx + 1, y + 1, outlineColor);

                if (dy == -ry || dy == ry) {
                    graphics.fill(cx - dx, y, cx + dx + 1, y + 1, outlineColor);
                } else if (prevDx != -1 && Math.abs(dx - prevDx) > 1) {
                    int minX = Math.min(dx, prevDx);
                    int maxX = Math.max(dx, prevDx);
                    graphics.fill(cx - maxX, y, cx - minX + 1, y + 1, outlineColor);
                    graphics.fill(cx + minX, y, cx + maxX + 1, y + 1, outlineColor);
                }
                prevDx = dx;
            }
        }
    }

    private void drawRectOutline(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y1 + 1, color);
        graphics.fill(x1, y2 - 1, x2, y2, color);
        graphics.fill(x1, y1, x1 + 1, y2, color);
        graphics.fill(x2 - 1, y1, x2, y2, color);
    }

    private void drawDashedHLine(GuiGraphics graphics, int x1, int x2, int y, int color) {
        for (int x = x1; x <= x2; x += 4) {
            int endX = Math.min(x + 2, x2);
            graphics.fill(x, y, endX, y + 1, color);
        }
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        List<ClientTooltipComponent> tooltips = new ArrayList<>();

        if (this.bounds.contains(mouseX, mouseY)) {
            tooltips.add(ClientTooltipComponent.create(Component.literal(this.shape.getDisplayName()).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(TERTIARY_COLOR))).getVisualOrderText()));

            MutableComponent rangeStr = Component.literal("§7Y Range: ");
            if (this.project) {
                rangeStr.append("Surface Height §f").setStyle(Style.EMPTY.withColor(TextColor.fromRgb(SURFACE_COLOR)))
                        .append((this.minY > 0 ? "§f+" + this.minY : "§f" + this.minY) + "§7 → §f" + (this.maxY > 0 ? "§f+" + this.maxY : "§f" + this.maxY));
            } else {
                rangeStr.append("§f" + this.effectiveMinY + "§7 → §f" + this.effectiveMaxY);
            }
            tooltips.add(ClientTooltipComponent.create(rangeStr.getVisualOrderText()));

            tooltips.add(ClientTooltipComponent.create(
                    Component.literal(String.format("§7Density: §f%.0f%%", this.density * 100)).getVisualOrderText()));

            switch (this.shape) {
                case CLUSTER -> {
                    if (this.size > 0) {
                        tooltips.add(ClientTooltipComponent.create(Component.literal("§7Cluster Size: §f" + this.size).getVisualOrderText()));
                    }
                }
                case DISC -> {
                    tooltips.add(ClientTooltipComponent.create(
                            Component.literal("§7Radius: §f" + this.size + (this.height > 0 ? " §7| Height: §f" + this.height : "")).getVisualOrderText()));
                }
                case PIPE -> {
                    tooltips.add(ClientTooltipComponent.create(
                            Component.literal("§7Radius: §f" + this.radius + (this.height > 0 ? " §7| Height: §f" + this.height : "")).getVisualOrderText()));
                }
            }

            int plotTop = this.bounds.y() + 2;
            int plotBottom = this.bounds.y() + this.bounds.height() - 2;
            int hoverY;
            MutableComponent hoverYTxt;

            if (this.project) {
                hoverY = screenToWorldY(mouseY, plotTop, plotBottom) - SURFACE_Y;
                hoverYTxt = Component.literal("Surface Distance§f: ").setStyle(Style.EMPTY.withColor(TextColor.fromRgb(SURFACE_COLOR)));
            } else {
                hoverY = screenToWorldY(mouseY, plotTop, plotBottom);
                hoverYTxt = Component.literal("§eY§f: ");
            }
            tooltips.add(ClientTooltipComponent.create(hoverYTxt.append("§f" + hoverY).getVisualOrderText()));

            if (this.indicatorDepth > 0) {
                tooltips.add(ClientTooltipComponent.create(Component.literal("Indicator Depth§f: ").setStyle(Style.EMPTY.withColor(TextColor.fromRgb(SECONDARY_COLOR)))
                        .append("§f" + this.indicatorDepth + " blocks").getVisualOrderText()));
            }
        }

        return tooltips;
    }
}
