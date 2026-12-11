/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.client.render.blockentity;

import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialStack;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import net.dries007.tfc.client.RenderHelpers;
import net.dries007.tfc.common.blockentities.BowlBlockEntity;
import net.dries007.tfc.common.capabilities.Capabilities;
import net.dries007.tfc.util.Helpers;
import net.minecraftforge.registries.ForgeRegistries;

public class BowlBlockEntityRenderer implements BlockEntityRenderer<BowlBlockEntity> {
    private static final Map<Item, ResourceLocation> TEXTURES = new HashMap<>();
    private static final ResourceLocation POWDER_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "block/white_concrete_powder");

    // Outer square bounds (bowl rim).
    private static final float OUTER_MIN = 4f / 16f;
    private static final float OUTER_MAX = 12f / 16f;
    private static final float BASE_Y = 0.5f / 16f;
    private static final float MAX_Y = 10f / 16f;

    // Inner square bounds from empty to full.
    private static final float INNER_MIN_START = 5f / 16f;
    private static final float INNER_MIN_END = 7f / 16f;
    private static final float INNER_MAX_START = 11f / 16f;
    private static final float INNER_MAX_END = 9f / 16f;

    @Override
    public void render(BowlBlockEntity bowl, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int combinedLight, int combinedOverlay) {
        final var inv = Helpers.getCapability(bowl, Capabilities.ITEM);
        if (inv == null)
            return;
        final ItemStack item = inv.getStackInSlot(0);
        if (item.isEmpty())
            return;

        MaterialStack material;
        try {
            material = ChemicalHelper.getMaterialStack(item);
        } catch (ArrayIndexOutOfBoundsException | ConcurrentModificationException ex) {
            return;
        }

        final boolean isGTMaterial = !material.isEmpty();
        final int primaryColor = isGTMaterial ? material.material().getMaterialARGB(0) : 0xFFFFFFFF;
        final int secondaryColor = isGTMaterial ? material.material().getMaterialARGB(1) : 0xFFFFFFFF;

        final ResourceLocation texture = isGTMaterial
                ? POWDER_TEXTURE
                : TEXTURES.computeIfAbsent(item.getItem(), i -> {
            final ResourceLocation key = ForgeRegistries.ITEMS.getKey(i);
            if (key != null) {
                String path = key.getPath();
                if (!path.contains("powder/"))
                    path = "powder/" + path;
                return Helpers.resourceLocation(key.getNamespace(), "block/" + path);
            }
            return POWDER_TEXTURE;
        });

        final Function<ResourceLocation, TextureAtlasSprite> atlas = Minecraft.getInstance().getTextureAtlas(RenderHelpers.BLOCKS_ATLAS);
        final TextureAtlasSprite sprite = atlas.apply(texture);
        final VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutout());

        // Change max height for small and tiny dusts.
        final TagPrefix prefix = ChemicalHelper.getPrefix(item.getItem());
        float heightScale = 1.0f;
        if (prefix == TagPrefix.dustSmall) {
            heightScale = 0.25f;
        } else if (prefix == TagPrefix.dustTiny) {
            heightScale = 1.0f / 9.0f;
        }

        final float effectiveMaxY = Mth.lerp(heightScale, BASE_Y, MAX_Y);
        final float fill = Mth.clamp((float) item.getCount() / (float) BowlBlockEntity.MAX_POWDER, 0f, 1f);
        final float scaledFill = fill * heightScale;

        final float topY = Mth.lerp(fill, BASE_Y, effectiveMaxY);
        final float innerMin = Mth.lerp(scaledFill, INNER_MIN_START, INNER_MIN_END);
        final float innerMax = Mth.lerp(scaledFill, INNER_MAX_START, INNER_MAX_END);

        final float rise = topY - BASE_Y;
        final float run = innerMin - OUTER_MIN;
        final float slantLen = Mth.sqrt(run * run + rise * rise);

        // Slope vector for side faces.
        final float invLen = 1.0f / slantLen;
        final float slopeH = rise * invLen;
        final float slopeY = run * invLen;

        // Top inner square UVs.
        final double innerWidthPixels = (innerMax - innerMin) * 16.0D;
        final double uvTopMin = 8.0D - (innerWidthPixels * 0.5D);
        final double uvTopMax = 8.0D + (innerWidthPixels * 0.5D);

        // Sloped side face UVs adjusting texel density.
        final double outerWidthPixels = (OUTER_MAX - OUTER_MIN) * 16.0D;

        final double sideUOuterMin = 8.0D - (outerWidthPixels * 0.5D);
        final double sideUOuterMax = 8.0D + (outerWidthPixels * 0.5D);
        final double sideUInnerMin = 8.0D - (innerWidthPixels * 0.5D);
        final double sideUInnerMax = 8.0D + (innerWidthPixels * 0.5D);

        final double slantPixels = Math.min(16.0D, slantLen * 16.0D);
        final double sideVBase = 16.0D;
        final double sideVPeak = 16.0D - slantPixels;

        // Top inner square.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, 0f, 1f, 0f, isGTMaterial, primaryColor, secondaryColor,
                innerMin, topY, innerMin, uvTopMin, uvTopMin,
                innerMin, topY, innerMax, uvTopMin, uvTopMax,
                innerMax, topY, innerMax, uvTopMax, uvTopMax,
                innerMax, topY, innerMin, uvTopMax, uvTopMin
        );

        // North sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, 0f, slopeY, -slopeH, isGTMaterial, primaryColor, secondaryColor,
                OUTER_MIN, BASE_Y, OUTER_MIN, sideUOuterMin, sideVBase,
                innerMin, topY, innerMin, sideUInnerMin, sideVPeak,
                innerMax, topY, innerMin, sideUInnerMax, sideVPeak,
                OUTER_MAX, BASE_Y, OUTER_MIN, sideUOuterMax, sideVBase
        );

        // South sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, 0f, slopeY, slopeH, isGTMaterial, primaryColor, secondaryColor,
                innerMin, topY, innerMax, sideUInnerMin, sideVPeak,
                OUTER_MIN, BASE_Y, OUTER_MAX, sideUOuterMin, sideVBase,
                OUTER_MAX, BASE_Y, OUTER_MAX, sideUOuterMax, sideVBase,
                innerMax, topY, innerMax, sideUInnerMax, sideVPeak
        );

        // West sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, -slopeH, slopeY, 0f, isGTMaterial, primaryColor, secondaryColor,
                OUTER_MIN, BASE_Y, OUTER_MIN, sideUOuterMin, sideVBase,
                OUTER_MIN, BASE_Y, OUTER_MAX, sideUOuterMax, sideVBase,
                innerMin, topY, innerMax, sideUInnerMax, sideVPeak,
                innerMin, topY, innerMin, sideUInnerMin, sideVPeak
        );

        // East sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, slopeH, slopeY, 0f, isGTMaterial, primaryColor, secondaryColor,
                innerMax, topY, innerMin, sideUInnerMin, sideVPeak,
                innerMax, topY, innerMax, sideUInnerMax, sideVPeak,
                OUTER_MAX, BASE_Y, OUTER_MAX, sideUOuterMax, sideVBase,
                OUTER_MAX, BASE_Y, OUTER_MIN, sideUOuterMin, sideVBase
        );
    }

    private static void putQuad(
            PoseStack poseStack, VertexConsumer buffer, TextureAtlasSprite sprite,
            int light, int overlay, float nx, float ny, float nz,
            boolean tinted, int primaryColor, int secondaryColor,
            float x1, float y1, float z1, double u1, double v1,
            float x2, float y2, float z2, double u2, double v2,
            float x3, float y3, float z3, double u3, double v3,
            float x4, float y4, float z4, double u4, double v4) {
        if (tinted) {
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x1, y1, z1, sprite.getU(u1), sprite.getV(v1), nx, ny, nz, primaryColor, secondaryColor);
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x2, y2, z2, sprite.getU(u2), sprite.getV(v2), nx, ny, nz, primaryColor, secondaryColor);
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x3, y3, z3, sprite.getU(u3), sprite.getV(v3), nx, ny, nz, primaryColor, secondaryColor);
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x4, y4, z4, sprite.getU(u4), sprite.getV(v4), nx, ny, nz, primaryColor, secondaryColor);
        } else {
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x1, y1, z1, sprite.getU(u1), sprite.getV(v1), nx, ny, nz);
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x2, y2, z2, sprite.getU(u2), sprite.getV(v2), nx, ny, nz);
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x3, y3, z3, sprite.getU(u3), sprite.getV(v3), nx, ny, nz);
            RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x4, y4, z4, sprite.getU(u4), sprite.getV(v4), nx, ny, nz);
        }
    }
}
