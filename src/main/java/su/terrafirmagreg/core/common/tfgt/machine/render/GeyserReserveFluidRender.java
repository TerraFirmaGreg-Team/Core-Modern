package su.terrafirmagreg.core.common.tfgt.machine.render;

import java.util.EnumSet;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderType;
import com.gregtechceu.gtceu.client.util.RenderBufferHelper;
import com.gregtechceu.gtceu.client.util.RenderUtil;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.Codec;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.GeyserHarvesterMk2Machine;

/**
 * Render for the {@link GeyserHarvesterMk2Machine} tank.
 * <p>
 * We make gas fill from the top and the liquid from the bottom. If too there is more than one fluid they stacked by priority.
 */

public class GeyserReserveFluidRender extends DynamicRender<GeyserHarvesterMk2Machine, GeyserReserveFluidRender> {

    public static DynamicRender<?, ?> makeRender() {
        return new GeyserReserveFluidRender();
    }

    public static final Codec<GeyserReserveFluidRender> CODEC = Codec.unit(GeyserReserveFluidRender::new);
    public static final DynamicRenderType<GeyserHarvesterMk2Machine, GeyserReserveFluidRender> TYPE = new DynamicRenderType<>(GeyserReserveFluidRender.CODEC);

    private static final float INSET = 0.01f;

    @Override
    public @NotNull DynamicRenderType<GeyserHarvesterMk2Machine, GeyserReserveFluidRender> getType() {
        return TYPE;
    }

    @Override
    public boolean shouldRenderOffScreen(GeyserHarvesterMk2Machine machine) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(GeyserHarvesterMk2Machine machine) {
        int[] interior = machine.getReserveInterior();
        BlockPos pos = machine.getBlockPos();
        return new AABB(
                pos.getX() + interior[0], pos.getY() + interior[1], pos.getZ() + interior[2],
                pos.getX() + interior[3] + 1, pos.getY() + interior[4] + 1, pos.getZ() + interior[5] + 1);
    }

    @Override
    public void render(GeyserHarvesterMk2Machine machine, float partialTick, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!ConfigHolder.INSTANCE.client.renderer.renderFluids)
            return;
        if (!machine.isFormed() || !machine.isReserveFormed())
            return;

        int[] interior = machine.getReserveInterior();
        float bottom = interior[1] + INSET;
        float top = interior[4] + 1 - INSET;
        float height = top - bottom;
        VertexConsumer consumer = buffer.getBuffer(Sheets.translucentCullBlockSheet());

        // Always have the geyser fluid first just in case
        for (int i = 0; i < 2; i++) {
            FluidStack fluid = i == 0 ? machine.getRenderGeyserFluid() : machine.getRenderDegradedFluid();
            int fill = i == 0 ? machine.getRenderGeyserFill() : machine.getRenderDegradedFill();
            float layerHeight = height * Math.min(1000, fill) / 1000f;
            if (fluid.isEmpty() || layerHeight <= 0)
                continue;

            if (fluid.getFluid().getFluidType().isLighterThanAir()) {
                renderLayer(machine, fluid, consumer, poseStack, Math.max(bottom, top - layerHeight), top);
                top -= layerHeight;
            } else {
                renderLayer(machine, fluid, consumer, poseStack, bottom, Math.min(top, bottom + layerHeight));
                bottom += layerHeight;
            }
            if (top <= bottom)
                return;
        }
    }

    // It's the same as the dynamic tank to not stretch the fluid
    private static void renderLayer(GeyserHarvesterMk2Machine machine, FluidStack fluid, VertexConsumer consumer,
            PoseStack poseStack, float minY, float maxY) {
        int[] interior = machine.getReserveInterior();
        float minX = interior[0] + INSET, minZ = interior[2] + INSET;
        float maxX = interior[3] + 1 - INSET, maxZ = interior[5] + 1 - INSET;

        var ext = IClientFluidTypeExtensions.of(fluid.getFluid());
        var sprite = RenderUtil.FluidTextureType.STILL.map(ext, fluid);
        int color = ext.getTintColor(fluid) | 0xff000000;
        int light = getLight(machine, fluid);

        var faces = EnumSet.noneOf(Direction.class);
        for (int x = interior[0]; x <= interior[3]; x++) {
            for (int y = interior[1]; y <= interior[4]; y++) {
                float y1 = Math.max(y, minY);
                float y2 = Math.min(y + 1, maxY);
                if (y2 <= y1)
                    continue;

                for (int z = interior[2]; z <= interior[5]; z++) {
                    faces.clear();
                    if (x == interior[0])
                        faces.add(Direction.WEST);
                    if (x == interior[3])
                        faces.add(Direction.EAST);
                    if (y1 == minY)
                        faces.add(Direction.DOWN);
                    if (y2 == maxY)
                        faces.add(Direction.UP);
                    if (z == interior[2])
                        faces.add(Direction.NORTH);
                    if (z == interior[5])
                        faces.add(Direction.SOUTH);
                    if (faces.isEmpty())
                        continue;

                    RenderBufferHelper.renderTexturedCube(consumer, poseStack.last(), faces, color, light, sprite,
                            Math.max(x, minX), y1, Math.max(z, minZ),
                            Math.min(x + 1, maxX), y2, Math.min(z + 1, maxZ));
                }
            }
        }
    }

    private static int getLight(GeyserHarvesterMk2Machine machine, FluidStack fluid) {
        int[] interior = machine.getReserveInterior();
        BlockPos top = machine.getBlockPos().offset(
                (interior[0] + interior[3]) / 2, interior[4], (interior[2] + interior[5]) / 2);
        int light = LevelRenderer.getLightColor(machine.getLevel(), top);
        int luminosity = fluid.getFluid().getFluidType().getLightLevel(fluid);
        return LightTexture.pack(Math.max(LightTexture.block(light), luminosity), LightTexture.sky(light));
    }
}
