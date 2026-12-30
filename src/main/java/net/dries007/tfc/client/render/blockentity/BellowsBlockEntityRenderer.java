/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.client.render.blockentity;

import java.util.function.Function;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import electrolyte.greate.foundation.client.models.GreateModelUtils;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.dries007.tfc.client.RenderHelpers;
import net.dries007.tfc.common.blockentities.BellowsBlockEntity;
import net.dries007.tfc.common.blocks.devices.BellowsBlock;
import net.dries007.tfc.util.Helpers;

public class BellowsBlockEntityRenderer implements BlockEntityRenderer<BellowsBlockEntity>
{
    private static final ResourceLocation BACK_TEXTURE = Helpers.identifier("block/devices/bellows/back");
    private static final ResourceLocation SIDE_TEXTURE = Helpers.identifier("block/devices/bellows/side");
    // The number of planes each side of the bellows has
    private static final int planeCount = 4;
    private static final double texWidth = 16D / planeCount;

    // The width of the frond and back of the bellows. Each are 2/16th of a block wide
    private static final float headWidth = 0.125f;
    private static final float bellowsWidthMin = 0.125f;
    private static final float bellowsWidthMax = 0.875f;

    private static final float indentBase = 0.0125f;
    private static final float indentFactor = 1.8f;

    // How far the shaft reaches in from the back. The back of the bellows slides along it, and it ends short of the front
    private static final float shaftLength = 0.75f;

    public static float[][] getVertices(float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float changeX, float changeY)
    {
        return new float[][] {
            // Main +X Side
            {minX, minY, minZ, 0, 1},
            {minX + changeX, minY - changeY, maxZ, 1, 1},
            {minX + changeX, maxY + changeY, maxZ, 1, 0},
            {minX, maxY, minZ, 0, 0},

            // Main -X Side
            {maxX - changeX, minY - changeY, maxZ, 1, 0},
            {maxX, minY, minZ, 0, 0},
            {maxX, maxY, minZ, 0, 1},
            {maxX - changeX, maxY + changeY, maxZ, 1, 1},

            // Bottom
            {minX, maxY, minZ, 0, 1},
            {minX + changeX, maxY + changeY, maxZ, 1, 1},
            {maxX - changeX, maxY + changeY, maxZ, 1, 0},
            {maxX, maxY, minZ, 0, 0},

            // Top
            {minX + changeX, minY - changeY, maxZ, 1, 0},
            {minX, minY, minZ, 0, 0},
            {maxX, minY, minZ, 0, 1},
            {maxX - changeX, minY - changeY, maxZ, 1, 1}
        };
    }

    @Override
    public void render(BellowsBlockEntity bellows, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        final Level level = bellows.getLevel();

        if (level == null)
        {
            return;
        }

        final BlockState state = bellows.getBlockState();
        final Direction back = state.getValue(BellowsBlock.FACING).getOpposite();
        final BlockPos behindPos = bellows.getBlockPos().relative(back);
        final BlockState behindState = level.getBlockState(behindPos);

        // If a shaft meets the bellows from behind, then render it continuing into the bellows
        if (behindState.getBlock() instanceof IRotate behind && behind.hasShaftTowards(level, behindPos, behindState, back.getOpposite()))
        {
            final SuperByteBuffer shaft = CachedBuffers.partialFacing(GreateModelUtils.getPartialModel(state.getBlock(), "/shaft_half"), state, back);
            final float backX = 0.5f + 0.5f * back.getStepX();
            final float backZ = 0.5f + 0.5f * back.getStepZ();

            // The half shaft is stretched from the back face to the length needed
            poseStack.pushPose();
            poseStack.translate(backX, 0, backZ);
            poseStack.scale(back.getStepX() != 0 ? shaftLength * 2 : 1, 1, back.getStepZ() != 0 ? shaftLength * 2 : 1);
            poseStack.translate(-backX, 0, -backZ);
            KineticBlockEntityRenderer.standardKineticRotationTransform(shaft, bellows, packedLight).renderInto(poseStack, bufferSource.getBuffer(RenderType.cutoutMipped()));
            poseStack.popPose();
        }

        int meta = bellows.getBlockState().getValue(BellowsBlock.FACING).get2DDataValue();

        poseStack.pushPose();

        final Function<ResourceLocation, TextureAtlasSprite> atlas = Minecraft.getInstance().getTextureAtlas(RenderHelpers.BLOCKS_ATLAS);

        final TextureAtlasSprite endSprite = atlas.apply(BACK_TEXTURE);
        final TextureAtlasSprite sideSprite = atlas.apply(SIDE_TEXTURE);

        final VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutout());
        final float width = 1 - bellows.getExtensionLength(partialTicks);

        poseStack.translate(0.5d, 0, 0.5d);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - 90.0F * meta));
        poseStack.translate(-0.5d, 0.0d, -0.5d);

        drawMiddle(buffer, poseStack, sideSprite, width, packedLight, packedOverlay);
        RenderHelpers.renderTexturedCuboid(poseStack, buffer, endSprite, packedLight, packedOverlay, 0, 0, width, 1, 1, 0.125f + width);

        poseStack.popPose();
    }

    private void drawMiddle(VertexConsumer buffer, PoseStack poseStack, TextureAtlasSprite sprite, float width, int packedLight, int packedOverlay)
    {
        float widthPerSection = (width - headWidth) / planeCount;
        float currentWidth = headWidth;
        float lastWidth = currentWidth;
        float change = Math.min(indentBase * (indentFactor / width), 0.375f); // Capped, or the sides stretch past the frame
        for (int i = 0; i < planeCount; i++)
        {
            boolean isIndented = i % 2 == 0;
            currentWidth += widthPerSection;
            float min = isIndented ? bellowsWidthMin + change : bellowsWidthMin;
            float max = isIndented ? bellowsWidthMax - change : bellowsWidthMax;
            for (float[] v : getVertices(min, max, currentWidth, max, min, lastWidth, isIndented ? -change : change, isIndented ? -change : change))
            {
                // Texture needs to the reversed due to the direction the planes are rendered in
                // Otherwise the texture is cut up and displayed out of order
                RenderHelpers.renderTexturedVertex(poseStack, buffer, packedLight, packedOverlay, v[0], v[1], v[2], sprite.getU(v[3] * -texWidth + (texWidth * (i + 1))), sprite.getV(v[4] * 16D), 1, 0, 0); // todo: incorrect normal
            }
            lastWidth = currentWidth;
        }
    }
}
