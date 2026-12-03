/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.client.render.blockentity;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dries007.tfc.TerraFirmaCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import net.dries007.tfc.client.RenderHelpers;
import net.dries007.tfc.common.blockentities.BowlBlockEntity;
import net.dries007.tfc.common.capabilities.Capabilities;
import net.dries007.tfc.util.Helpers;

public class BowlBlockEntityRenderer implements BlockEntityRenderer<BowlBlockEntity> {
    private static final Map<Item, ResourceLocation> TEXTURES = new HashMap<>();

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

    // Outer UV coordinates.
    private static final double UV_OUTER_MIN = 0D;
    private static final double UV_OUTER_MAX = 16D;

    @Override
    public void render(BowlBlockEntity bowl, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int combinedLight, int combinedOverlay) {
        final var inv = Helpers.getCapability(bowl, Capabilities.ITEM);
        if (inv == null)
            return;
        final ItemStack item = inv.getStackInSlot(0);
        if (item.isEmpty())
            return;

        final ResourceLocation texture = TEXTURES.computeIfAbsent(item.getItem(), i -> {
            final ResourceLocation key = BuiltInRegistries.ITEM.getKey(item.getItem());
            String path = key.getPath();
            if (path.contains("_dust")) {
                path = path.substring("gtceu:".length(), path.indexOf("_dust"));
                return Helpers.resourceLocation(TerraFirmaCraft.MOD_ID, "block/powder/" + path);
            } else {
                if (!path.contains("powder/"))
                    path = "powder/" + path;
                return Helpers.resourceLocation(key.getNamespace(), "block/" + path);
            }
        });

        final Function<ResourceLocation, TextureAtlasSprite> atlas = Minecraft.getInstance().getTextureAtlas(RenderHelpers.BLOCKS_ATLAS);
        final TextureAtlasSprite sprite = atlas.apply(texture);
        final VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutout());

        final float fill = Mth.clamp((float) item.getCount() / (float) BowlBlockEntity.MAX_POWDER, 0f, 1f);
        final float topY = Mth.lerp(fill, BASE_Y, MAX_Y);
        final float innerMin = Mth.lerp(fill, INNER_MIN_START, INNER_MIN_END);
        final float innerMax = Mth.lerp(fill, INNER_MAX_START, INNER_MAX_END);

        // Proportional UVs.
        final double uvInnerMin = Mth.map(innerMin, OUTER_MIN, OUTER_MAX, UV_OUTER_MIN, UV_OUTER_MAX);
        final double uvInnerMax = Mth.map(innerMax, OUTER_MIN, OUTER_MAX, UV_OUTER_MIN, UV_OUTER_MAX);

        final float rise = topY - BASE_Y;
        final float run = innerMin - OUTER_MIN;

        // Slope vector for side faces.
        final float invLen = 1.0f / Mth.sqrt(run * run + rise * rise);
        final float slopeH = rise * invLen;
        final float slopeY = run * invLen;

        // Top inner square.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, 0f, 1f, 0f,
                innerMin, topY, innerMin, uvInnerMin, uvInnerMin,
                innerMin, topY, innerMax, uvInnerMin, uvInnerMax,
                innerMax, topY, innerMax, uvInnerMax, uvInnerMax,
                innerMax, topY, innerMin, uvInnerMax, uvInnerMin
        );

        // North sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, 0f, slopeY, -slopeH,
                OUTER_MIN, BASE_Y, OUTER_MIN, UV_OUTER_MIN, UV_OUTER_MIN,
                innerMin, topY, innerMin, uvInnerMin, uvInnerMin,
                innerMax, topY, innerMin, uvInnerMax, uvInnerMin,
                OUTER_MAX, BASE_Y, OUTER_MIN, UV_OUTER_MAX, UV_OUTER_MIN
        );

        // South sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, 0f, slopeY, slopeH,
                innerMin, topY, innerMax, uvInnerMin, uvInnerMax,
                OUTER_MIN, BASE_Y, OUTER_MAX, UV_OUTER_MIN, UV_OUTER_MAX,
                OUTER_MAX, BASE_Y, OUTER_MAX, UV_OUTER_MAX, UV_OUTER_MAX,
                innerMax, topY, innerMax, uvInnerMax, uvInnerMax
        );

        // West sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, -slopeH, slopeY, 0f,
                OUTER_MIN, BASE_Y, OUTER_MIN, UV_OUTER_MIN, UV_OUTER_MIN,
                OUTER_MIN, BASE_Y, OUTER_MAX, UV_OUTER_MIN, UV_OUTER_MAX,
                innerMin, topY, innerMax, uvInnerMin, uvInnerMax,
                innerMin, topY, innerMin, uvInnerMin, uvInnerMin
        );

        // East sloped face.
        putQuad(poseStack, buffer, sprite, combinedLight, combinedOverlay, slopeH, slopeY, 0f,
                innerMax, topY, innerMin, uvInnerMax, uvInnerMin,
                innerMax, topY, innerMax, uvInnerMax, uvInnerMax,
                OUTER_MAX, BASE_Y, OUTER_MAX, UV_OUTER_MAX, UV_OUTER_MAX,
                OUTER_MAX, BASE_Y, OUTER_MIN, UV_OUTER_MAX, UV_OUTER_MIN
        );
    }

    private static void putQuad(
            PoseStack poseStack, VertexConsumer buffer, TextureAtlasSprite sprite,
            int light, int overlay, float nx, float ny, float nz,
            float x1, float y1, float z1, double u1, double v1,
            float x2, float y2, float z2, double u2, double v2,
            float x3, float y3, float z3, double u3, double v3,
            float x4, float y4, float z4, double u4, double v4) {
        RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x1, y1, z1, sprite.getU(u1), sprite.getV(v1), nx, ny, nz);
        RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x2, y2, z2, sprite.getU(u2), sprite.getV(v2), nx, ny, nz);
        RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x3, y3, z3, sprite.getU(u3), sprite.getV(v3), nx, ny, nz);
        RenderHelpers.renderTexturedVertex(poseStack, buffer, light, overlay, x4, y4, z4, sprite.getU(u4), sprite.getV(v4), nx, ny, nz);
    }
}
