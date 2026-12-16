package su.terrafirmagreg.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec2;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@SuppressWarnings("unused")
@OnlyIn(Dist.CLIENT)
public final class TFGClientHelpers {

    public static Vec2 nextVec2InRadius(RandomSource random, float radius) {
        float x, y;
        do {
            x = random.nextFloat() * 2 - 1; // [-1, 1]
            y = random.nextFloat() * 2 - 1; // [-1, 1]
        } while (Mth.lengthSquared(x, y) > 1);
        return new Vec2(x * radius, y * radius);
    }

    /**
     * Tinted nine-slice blit helper method.
     *
     * @param graphics GuiGraphics.
     * @param texture  Parent resource location texture.
     * @param imageW   Parent texture image width.
     * @param imageH   Parent texture image height.
     * @param x        X of the placed blit.
     * @param y        Y of the placed blit.
     * @param width    Width of the placed blit.
     * @param height   Height of the placed blit.
     * @param u        U from the parent texture.
     * @param v        V from the parent texture.
     * @param texW     9S texture section full width.
     * @param texH     9S texture section full height.
     * @param slice    9S corner/border thickness.
     * @param argb     ARGB tint.
     */
    public static void blitNineSliceTinted(GuiGraphics graphics, ResourceLocation texture, int imageW, int imageH,
            int x, int y, int width, int height,
            int u, int v, int texW, int texH, int slice, int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;

        int centerTexW = texW - slice * 2;
        int centerTexH = texH - slice * 2;
        int midW = Math.max(0, width - slice * 2);
        int midH = Math.max(0, height - slice * 2);

        graphics.setColor(r, g, b, a);
        try {
            // Corners
            graphics.blit(texture, x, y, u, v, slice, slice, imageW, imageH);
            graphics.blit(texture, x + width - slice, y, u + texW - slice, v, slice, slice, imageW, imageH);
            graphics.blit(texture, x, y + height - slice, u, v + texH - slice, slice, slice, imageW, imageH);
            graphics.blit(texture, x + width - slice, y + height - slice, u + texW - slice, v + texH - slice, slice, slice, imageW, imageH);

            // Top & Bottom Edges
            if (midW > 0) {
                graphics.blit(texture, x + slice, y, midW, slice, u + slice, v, centerTexW, slice, imageW, imageH);
                graphics.blit(texture, x + slice, y + height - slice, midW, slice, u + slice, v + texH - slice, centerTexW, slice, imageW, imageH);
            }

            // Left & Right Edges
            if (midH > 0) {
                graphics.blit(texture, x, y + slice, slice, midH, u, v + slice, slice, centerTexH, imageW, imageH);
                graphics.blit(texture, x + width - slice, y + slice, slice, midH, u + texW - slice, v + slice, slice, centerTexH, imageW, imageH);
            }

            // Center
            if (midW > 0 && midH > 0) {
                graphics.blit(texture, x + slice, y + slice, midW, midH, u + slice, v + slice, centerTexW, centerTexH, imageW, imageH);
            }
        } finally {
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }

    /**
     * Tinted four-slice blit helper method.
     *
     * @param graphics GuiGraphics.
     * @param texture  Parent resource location texture.
     * @param imageW   Parent texture image width.
     * @param imageH   Parent texture image height.
     * @param x        X of the placed blit.
     * @param y        Y of the placed blit.
     * @param width    Width of the placed blit.
     * @param height   Height of the placed blit.
     * @param u        U from the parent texture.
     * @param v        V from the parent texture.
     * @param texW     4S texture section full width.
     * @param texH     4S texture section full height.
     * @param sliceX   Horizontal split offset inside the texture section.
     * @param sliceY   Vertical split offset inside the texture section.
     * @param argb     ARGB tint.
     */
    public static void blitFourSliceTinted(GuiGraphics graphics, ResourceLocation texture, int imageW, int imageH,
            int x, int y, int width, int height,
            int u, int v, int texW, int texH, int sliceX, int sliceY, int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;

        int rightTexW = Math.max(0, texW - sliceX);
        int bottomTexH = Math.max(0, texH - sliceY);

        int leftW = Math.min(sliceX, width);
        int rightW = Math.max(0, width - leftW);
        int topH = Math.min(sliceY, height);
        int bottomH = Math.max(0, height - topH);

        graphics.setColor(r, g, b, a);
        try {
            // Top-Left
            if (leftW > 0 && topH > 0) {
                graphics.blit(texture, x, y, leftW, topH, u, v, sliceX, sliceY, imageW, imageH);
            }
            // Top-Right
            if (rightW > 0 && topH > 0) {
                graphics.blit(texture, x + leftW, y, rightW, topH, u + sliceX, v, rightTexW, sliceY, imageW, imageH);
            }
            // Bottom-Left
            if (leftW > 0 && bottomH > 0) {
                graphics.blit(texture, x, y + topH, leftW, bottomH, u, v + sliceY, sliceX, bottomTexH, imageW, imageH);
            }
            // Bottom-Right
            if (rightW > 0 && bottomH > 0) {
                graphics.blit(texture, x + leftW, y + topH, rightW, bottomH, u + sliceX, v + sliceY, rightTexW, bottomTexH, imageW, imageH);
            }
        } finally {
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }

    public enum SliceDirection {
        HORIZONTAL,
        VERTICAL
    }

    /**
     * Tinted three-slice blit helper method.
     *
     * @param graphics  GuiGraphics.
     * @param texture   Parent resource location texture.
     * @param imageW    Parent texture image width.
     * @param imageH    Parent texture image height.
     * @param x         X of the placed blit.
     * @param y         Y of the placed blit.
     * @param width     Width of the placed blit.
     * @param height    Height of the placed blit.
     * @param u         U from the parent texture.
     * @param v         V from the parent texture.
     * @param texW      3S texture section full width.
     * @param texH      3S texture section full height.
     * @param slice     3S end-cap thickness along the stretch axis.
     * @param direction Stretch direction (HORIZONTAL or VERTICAL).
     * @param argb      ARGB tint.
     */
    public static void blitThreeSliceTinted(GuiGraphics graphics, ResourceLocation texture, int imageW, int imageH,
            int x, int y, int width, int height,
            int u, int v, int texW, int texH, int slice, SliceDirection direction, int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;

        graphics.setColor(r, g, b, a);
        try {
            if (direction == SliceDirection.HORIZONTAL) {
                int centerTexW = texW - slice * 2;
                int midW = Math.max(0, width - slice * 2);

                // Left & Right Caps
                graphics.blit(texture, x, y, slice, height, u, v, slice, texH, imageW, imageH);
                graphics.blit(texture, x + width - slice, y, slice, height, u + texW - slice, v, slice, texH, imageW, imageH);

                // Center
                if (midW > 0) {
                    graphics.blit(texture, x + slice, y, midW, height, u + slice, v, centerTexW, texH, imageW, imageH);
                }
            } else {
                int centerTexH = texH - slice * 2;
                int midH = Math.max(0, height - slice * 2);

                // Top & Bottom Caps
                graphics.blit(texture, x, y, width, slice, u, v, texW, slice, imageW, imageH);
                graphics.blit(texture, x, y + height - slice, width, slice, u, v + texH - slice, texW, slice, imageW, imageH);

                // Center
                if (midH > 0) {
                    graphics.blit(texture, x, y + slice, width, midH, u, v + slice, texW, centerTexH, imageW, imageH);
                }
            }
        } finally {
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }

    /**
     * Lightens an input color by a given factor.
     *
     * @param argb   The input color in ARGB.
     * @param factor The factor by which to lighten the color.
     * @return The lightened color in ARGB.
     */
    @SuppressWarnings("SameParameterValue")
    public static int lightenColor(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        r = Mth.clamp((int) (r + (255 - r) * factor), 0, 255);
        g = Mth.clamp((int) (g + (255 - g) * factor), 0, 255);
        b = Mth.clamp((int) (b + (255 - b) * factor), 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Darkens an input color by a given factor.
     *
     * @param argb   The input color in ARGB.
     * @param factor The factor by which to darken the color.
     * @return The darkened color in ARGB.
     */
    @SuppressWarnings("SameParameterValue")
    private static int darkenColor(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Mth.clamp(Math.round(((argb >>> 16) & 0xFF) * factor), 0, 255);
        int g = Mth.clamp(Math.round(((argb >>> 8) & 0xFF) * factor), 0, 255);
        int b = Mth.clamp(Math.round((argb & 0xFF) * factor), 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
