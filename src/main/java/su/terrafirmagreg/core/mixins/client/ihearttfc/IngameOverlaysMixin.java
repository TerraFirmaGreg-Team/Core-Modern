package su.terrafirmagreg.core.mixins.client.ihearttfc;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.alekiponi.ihearttfc.IngameOverlays;
import com.mojang.blaze3d.vertex.PoseStack;

import net.dries007.tfc.client.ClimateRenderCache;
import net.dries007.tfc.common.entities.livestock.horse.TFCHorse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.tfcambiental.capability.TemperatureCapability;

@Mixin(IngameOverlays.class)
public class IngameOverlaysMixin {
    @Unique
    private static final ResourceLocation TEXTURE_TFG = TFGCore.id("textures/gui/icons/overlay.png");

    @Unique
    private static int pixelTemp(float temp, float minTemp, float maxTemp) {
        return Mth.clamp((int) ((temp - minTemp) * 181 / (maxTemp - minTemp)) - 3, 4, 171);
    }

    @Unique
    private static int arrowOffset(int pixels) {
        return pixels <= 5 ? 0 : pixels >= 170 ? 14 : 7;
    }

    // avoid needing to reference mojang obfuscated method, instead inject at end of renderTemperature which is functionally the same thing
    @Inject(method = "renderTemperature", at = @At(value = "HEAD", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V", ordinal = 2), cancellable = true)
    private static void renderTemperature(ForgeGui gui, GuiGraphics graphics, float partialTicks, int width, int height, CallbackInfo ci) {
        float minTemp = -30f; // 30.0 - 3 to account for the "-" and "+" on the temp bar
        float maxTemp = 60f;
        int dimOffset = 0;
        int pixels;

        final PoseStack stack = graphics.pose();
        final Minecraft mc = Minecraft.getInstance();

        Player player = (Player) mc.getCameraEntity();
        if (player == null)
            return;
        if (player.isCreative() || player.isSpectator())
            return;
        Entity vehicle = player.getVehicle();
        if (vehicle instanceof AbstractHorse abstractHorse && abstractHorse.isTamed() && abstractHorse.isSaddled()) {
            return;
        }
        if (vehicle instanceof TFCHorse tfcHorse && tfcHorse.isTamed() && tfcHorse.isSaddled()) {
            return;
        }
        if (vehicle instanceof Camel camel && camel.isTamed() && camel.isSaddled()) {
            return;
        }

        stack.pushPose();
        stack.translate(width / 2 + 1, height - gui.rightHeight + 10, 0);

        final float currentTempPlayer = player
                .getCapability(TemperatureCapability.CAPABILITY)
                .map(TemperatureCapability::getTemperature)
                .orElse(15.0f);
        final float targetTempPlayer = player
                .getCapability(TemperatureCapability.CAPABILITY)
                .map(TemperatureCapability::getTargetTemperature)
                .orElse(15.0f);
        final float averageTempClimate = ClimateRenderCache.INSTANCE.getAverageTemperature();
        final float currentTempClimate = ClimateRenderCache.INSTANCE.getTemperature();

        // 1. draw bar
        graphics.blit(TEXTURE_TFG, -92, 0, 0, 65 + dimOffset, 182, 5);

        // 2. muted - for now - because Tom doesn't like climate temperature
        if (false && !Float.isNaN(averageTempClimate) && !Float.isNaN(currentTempClimate) && player.isShiftKeyDown()) {

            pixels = pixelTemp(averageTempClimate, minTemp, maxTemp);
            graphics.blit(TEXTURE_TFG, -92 + pixels, 2, arrowOffset(pixels), 31, 7, 5);
            pixels = pixelTemp(currentTempClimate, minTemp, maxTemp);
            graphics.blit(TEXTURE_TFG, -92 + pixels, -2, arrowOffset(pixels), 36, 7, 5);
        }

        // 3. target player temperature
        if (!Float.isNaN(targetTempPlayer) && Math.abs(targetTempPlayer - currentTempPlayer) > 2.5f) {
            pixels = pixelTemp(targetTempPlayer, minTemp, maxTemp);
            int vOffest = targetTempPlayer > 25 ? 27 : targetTempPlayer < 5 ? 9 : 18; // change colour based on hazard
            graphics.blit(TEXTURE_TFG, -92 + pixels, -2, arrowOffset(pixels), vOffest, 7, 5);
        }

        // 4. actual player temperature
        pixels = pixelTemp(currentTempPlayer, minTemp, maxTemp);
        graphics.blit(TEXTURE_TFG, -92 + pixels, -2, arrowOffset(pixels), 0, 7, 9);
        stack.popPose();

        ci.cancel();
    }
}
