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

import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.DynamicTankMachine;

/**
 * Renders the fluid of a {@link DynamicTankMachine} as one cuboid filling its interior.
 * Based on GTm's QuantumTankFluidRender.
 */

public class DynamicTankFluidRender extends DynamicRender<DynamicTankMachine, DynamicTankFluidRender> {
    public static DynamicRender<?, ?> makeRender() {
        return new DynamicTankFluidRender();
    }

    public static final Codec<DynamicTankFluidRender> CODEC = Codec.unit(DynamicTankFluidRender::new);
    public static final DynamicRenderType<DynamicTankMachine, DynamicTankFluidRender> TYPE = new DynamicRenderType<>(DynamicTankFluidRender.CODEC);

    private static final float INSET = 0.01f;

    @Override
    public @NotNull DynamicRenderType<DynamicTankMachine, DynamicTankFluidRender> getType() {
        return TYPE;
    }

    @Override
    public boolean shouldRenderOffScreen(DynamicTankMachine machine) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(DynamicTankMachine machine) {
        int[] interior = machine.getInterior();
        BlockPos pos = machine.getBlockPos();
        return new AABB(
                pos.getX() + interior[0], pos.getY() + interior[1], pos.getZ() + interior[2],
                pos.getX() + interior[3] + 1, pos.getY() + interior[4] + 1, pos.getZ() + interior[5] + 1);
    }

    @Override
    public void render(DynamicTankMachine machine, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!ConfigHolder.INSTANCE.client.renderer.renderFluids)
            return;
        FluidStack fluid = machine.getStored();
        if (!machine.isFormed() || fluid.isEmpty() || machine.getMaxAmount() <= 0)
            return;

        int[] interior = machine.getInterior();
        float minX = interior[0] + INSET, minY = interior[1] + INSET, minZ = interior[2] + INSET;
        float maxX = interior[3] + 1 - INSET, maxY = interior[4] + 1 - INSET, maxZ = interior[5] + 1 - INSET;

        float height = (maxY - minY) * Math.min(1f, (float) machine.getStoredAmount() / machine.getMaxAmount());
        if (fluid.getFluid().getFluidType().isLighterThanAir())
            minY = maxY - height;
        else
            maxY = minY + height;

        var ext = IClientFluidTypeExtensions.of(fluid.getFluid());
        var sprite = RenderUtil.FluidTextureType.STILL.map(ext, fluid);
        int color = ext.getTintColor(fluid) | 0xff000000;
        int light = getLight(machine, fluid);
        VertexConsumer consumer = buffer.getBuffer(Sheets.translucentCullBlockSheet());

        // One cube per block so the texture tiles instead of stretching over the whole tank
        // Though some fluid textures aren't perfectly made for it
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

    // Trying to get the light working from the top
    private static int getLight(DynamicTankMachine machine, FluidStack fluid) {
        int[] interior = machine.getInterior();
        BlockPos top = machine.getBlockPos().offset(
                (interior[0] + interior[3]) / 2, interior[4], (interior[2] + interior[5]) / 2);
        int light = LevelRenderer.getLightColor(machine.getLevel(), top);
        int luminosity = fluid.getFluid().getFluidType().getLightLevel(fluid);
        return LightTexture.pack(Math.max(LightTexture.block(light), luminosity), LightTexture.sky(light));
    }
}
