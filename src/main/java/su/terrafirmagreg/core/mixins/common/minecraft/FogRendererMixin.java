package su.terrafirmagreg.core.mixins.common.minecraft;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.shaders.FogShape;

import net.dries007.tfc.util.Helpers;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.phys.Vec3;

import earth.terrarium.adastra.api.planets.Planet;

import su.terrafirmagreg.core.world.dimension_effects.VenusEffects;

@Mixin(value = FogRenderer.class, remap = true)
public class FogRendererMixin {

    // Changes the distance of fog in dimensions where the dimension effects return true for "isFoggyAt", such
    // as the nether, so the end plane of the fog is much further away.
    // This keeps the fog feeling while still letting the player actually see more of the world

    @Redirect(method = "setupFog", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/FogRenderer$FogData;end:F", ordinal = 9, opcode = Opcodes.PUTFIELD), remap = true)
    private static void tfg$setupFog(FogRenderer.FogData fogData, float value,
            @Local(argsOnly = true, ordinal = 0) float farPlaneDistance,
            @Local(argsOnly = true) Camera camera) {

        final var cameraEnt = camera.getEntity();

        // Make venus get foggier the deeper you go
        if (cameraEnt.level().dimension() == Planet.VENUS) {
            final double y = cameraEnt.position().y();
            fogData.start = 0;
            if (y > 30) {
                // Mimic non-foggy dimension effects
                fogData.end = farPlaneDistance;
                fogData.shape = FogShape.CYLINDER;
            } else if (y < -64) {
                fogData.end = 25f;
                fogData.shape = FogShape.SPHERE;
            } else {
                fogData.end = (float) Helpers.lerp(Math.abs(y - 30) / (30 + 64), farPlaneDistance, 25f);
                fogData.shape = FogShape.SPHERE;
            }
        } else {
            fogData.end = farPlaneDistance;
        }
    }

    // On venus, keep the fog color the same color near bedrock
    @Redirect(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;getClearColorScale()F"))
    private static float tfg$removeBedrockDarkening(ClientLevel.ClientLevelData instance, @Local(argsOnly = true) ClientLevel clientLevel) {
        if (clientLevel.dimension() == Planet.VENUS) {
            return 1.0F;
        }
        return instance.getClearColorScale();
    }

    // Disable the venus underground fog darkening at night
    @Redirect(method = "lambda$setupColor$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getBrightnessDependentFogColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 tfg$removeUndergroundVenusDarkening(DimensionSpecialEffects instance, Vec3 vec3, float v) {
        if (instance instanceof VenusEffects) {
            // This is very hacky, but since we're inside a lambda we don't have access to the camera position or biome here,
            // so instead, check the biome fog color. This will break if the biome fog color changes, but at the time of writing,
            // the surface biomes all had an R of 0x2B or 43/256 or 0.167, while the underground biome has an R of 0x61 or 97/256 or 0.37
            if (vec3.x() > 0.2f)
                return vec3;
        }
        return instance.getBrightnessDependentFogColor(vec3, v);
    }
}
