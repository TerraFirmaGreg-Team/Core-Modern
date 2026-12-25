package su.terrafirmagreg.core.mixins.common.ad_astra;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import earth.terrarium.adastra.common.constants.PlanetConstants;
import earth.terrarium.adastra.common.systems.TemperatureApiImpl;

import su.terrafirmagreg.core.common.environment.DimensionEnvironment;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;

/**
 * Intercepts Ad Astra's temperature queries to check our EnvironmentSystem first.
 */
@Mixin(value = TemperatureApiImpl.class, remap = false)
public abstract class TemperatureApiImplMixin {

    @Inject(method = "getTemperature(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)S", at = @At("HEAD"), cancellable = true)
    private void tfg$getTemperature(Level level, BlockPos pos, CallbackInfoReturnable<Short> cir) {
        if (!(level instanceof ServerLevel))
            return;
        float temperature = EnvironmentSystem.getAverageTemperature(level, pos);
        if (level.dimension() == Level.OVERWORLD) {
            temperature = Math.max(temperature, PlanetConstants.FREEZE_TEMPERATURE);
        }
        cir.setReturnValue((short) temperature);
    }

    @ModifyConstant(method = { "isHot", "isLiveable" }, constant = @Constant(intValue = 70))
    private int tfg$hotThreshold(int original) {
        return DimensionEnvironment.HOT_TEMPERATURE_THRESHOLD;
    }

    // Prevent Ad Astra's damage ticks and let player temperature damage be handled by TFC Ambiental
    @Inject(method = "freezeEntity(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"), cancellable = true)
    private void tfg$freezeEntity(LivingEntity entity, ServerLevel level, CallbackInfo ci) {
        if (entity instanceof ServerPlayer) {
            ci.cancel();
        }
    }

    @Inject(method = "burnEntity(Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"), cancellable = true)
    private void tfg$burnEntity(LivingEntity entity, CallbackInfo ci) {
        if (entity instanceof ServerPlayer) {
            ci.cancel();
        }
    }
}
