package su.terrafirmagreg.core.common.tfgt.machine.render;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.client.model.machine.IControllerModelRenderer;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderType;
import com.gregtechceu.gtceu.client.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;

import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.DynamicTankMachine;

/**
 * Renders the hatches of a {@link DynamicTankMachine} with the casing of its current tier.
 * Copy of GTm BoilerMultiPartRender without the firebox.
 */

public class DynamicTankPartRender extends DynamicRender<DynamicTankMachine, DynamicTankPartRender>
        implements IControllerModelRenderer {
    public static DynamicRender<?, ?> makeRender() {
        return new DynamicTankPartRender();
    }

    public static final Codec<DynamicTankPartRender> CODEC = Codec.unit(DynamicTankPartRender::new);
    public static final DynamicRenderType<DynamicTankMachine, DynamicTankPartRender> TYPE = new DynamicRenderType<>(DynamicTankPartRender.CODEC);

    @Override
    public @NotNull DynamicRenderType<DynamicTankMachine, DynamicTankPartRender> getType() {
        return TYPE;
    }

    @Override
    public void render(DynamicTankMachine machine, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
            int packedLight, int packedOverlay) {
    }

    @Override
    public boolean shouldRender(DynamicTankMachine machine, Vec3 cameraPos) {
        return false;
    }

    @Override
    public boolean isBlockEntityRenderer() {
        return false;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void renderPartModel(List<BakedQuad> quads, MultiblockControllerMachine controller,
            MultiblockPartMachine part, Direction frontFacing, @Nullable Direction side, RandomSource rand,
            ModelData modelData, @Nullable RenderType renderType) {
        if (!(controller instanceof DynamicTankMachine tank))
            return;

        BlockState casing = tank.getCasingState();
        BakedModel model = RenderUtil.getModelForState(casing);
        modelData = model.getModelData(controller.getLevel(), part.getBlockPos(), casing, modelData);
        quads.addAll(model.getQuads(casing, side, rand, modelData, renderType));
    }
}
