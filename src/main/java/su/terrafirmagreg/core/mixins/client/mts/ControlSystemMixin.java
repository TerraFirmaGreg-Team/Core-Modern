package su.terrafirmagreg.core.mixins.client.mts;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import minecrafttransportsimulator.baseclasses.ComputedVariable;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packets.instances.PacketEntityVariableIncrement;
import minecrafttransportsimulator.systems.ControlSystem;

import su.terrafirmagreg.core.common.effect.IntoxicatedEffect;

@OnlyIn(Dist.CLIENT)
@Mixin(value = ControlSystem.class, remap = false)
public abstract class ControlSystemMixin {

    @Unique
    private static final float INTOXICATION_TIME_SCALE = 0.07f;
    @Unique
    private static final float BASE_DRIFT_STRENGTH = 0.8f;
    @Unique
    private static final float AMPLIFIER_SCALE = 2.0f;
    @Unique
    private static final float AMPLIFIER_DIVISOR = 4.0f;
    @Unique
    private static final float STATIONARY_DRIFT_SCALE = 0.1f;
    @Unique
    private static final double ACTIVE_MOVEMENT_THRESHOLD = 0.01;
    @Unique
    private static final double MIN_VARIABLE_DELTA = 0.001;

    @Unique
    private static final double RUDDER_BOUNDS = 45.0;
    @Unique
    private static final double FLIGHT_SURFACE_BOUNDS = 25.0;
    @Unique
    private static final double RUDDER_DRIFT_RATE = 2.5;
    @Unique
    private static final double AILERON_DRIFT_RATE = 1.2;
    @Unique
    private static final double ELEVATOR_DRIFT_RATE = 1.0;
    @Unique
    private static final double THROTTLE_DRIFT_RATE = 0.03;

    @Inject(method = "controlMultipart", at = @At("TAIL"))
    private static void tfg$applyIntoxicationDrift(AEntityF_Multipart<?> multipart, boolean isPlayerController, double mouseXDelta, double mouseYDelta, CallbackInfo ci) {
        if (!isPlayerController || !(multipart instanceof EntityVehicleF_Physics vehicle)) {
            return;
        }

        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        float intoxicationLevel = IntoxicatedEffect.getPlayerIntoxicationLevel(player);
        if (intoxicationLevel <= 0.0f) {
            return;
        }

        MobEffectInstance activeInstance = tfg$findDrivingIntoxication(player);
        if (activeInstance == null) {
            return;
        }

        // Scale drift down when parked so stationary vehicles only twitch slightly.
        boolean isMoving = Math.abs(vehicle.axialVelocity) > ACTIVE_MOVEMENT_THRESHOLD
                || vehicle.throttleVar.currentValue > ACTIVE_MOVEMENT_THRESHOLD
                || Math.abs(vehicle.rudderInputVar.currentValue) > ACTIVE_MOVEMENT_THRESHOLD;
        float stationaryScale = isMoving ? 1.0f : STATIONARY_DRIFT_SCALE;

        int amplifier = activeInstance.getAmplifier();
        float time = player.tickCount * INTOXICATION_TIME_SCALE;
        float baseStrength = (BASE_DRIFT_STRENGTH + ((amplifier * AMPLIFIER_SCALE) / AMPLIFIER_DIVISOR)) * intoxicationLevel * stationaryScale;

        // Steering / yaw drift.
        double steerWave = Mth.sin(time) * 0.65f + Mth.sin(time * 2.37f + 1.4f) * 0.35f;
        tfg$sendVariableDrift(vehicle.rudderInputVar, steerWave * baseStrength * RUDDER_DRIFT_RATE, -RUDDER_BOUNDS, RUDDER_BOUNDS);

        JSONVehicle definition = vehicle.definition;
        boolean isAircraft = definition.motorized.isAircraft;
        boolean isBlimp = definition.motorized.isBlimp;

        if (isAircraft || isBlimp) {
            double pitchWave = Mth.sin(time * 1.19f + 2.1f) * 0.65f + Mth.sin(time * 2.71f + 0.3f) * 0.35f;
            tfg$sendVariableDrift(vehicle.elevatorInputVar, pitchWave * baseStrength * ELEVATOR_DRIFT_RATE, -FLIGHT_SURFACE_BOUNDS, FLIGHT_SURFACE_BOUNDS);

            if (!isBlimp) {
                double rollWave = Mth.sin(time * 0.87f + 0.9f) * 0.65f + Mth.sin(time * 2.09f + 1.9f) * 0.35f;
                tfg$sendVariableDrift(vehicle.aileronInputVar, rollWave * baseStrength * AILERON_DRIFT_RATE, -FLIGHT_SURFACE_BOUNDS, FLIGHT_SURFACE_BOUNDS);
            }
        }

        if (vehicle.throttleVar.currentValue > ACTIVE_MOVEMENT_THRESHOLD || Math.abs(vehicle.axialVelocity) > ACTIVE_MOVEMENT_THRESHOLD) {
            double throttleWave = Mth.sin(time * 1.53f + 0.8f);
            tfg$sendVariableDrift(vehicle.throttleVar, throttleWave * baseStrength * THROTTLE_DRIFT_RATE, 0.0, 1.0);
        }
    }

    @Unique
    private static MobEffectInstance tfg$findDrivingIntoxication(Player player) {
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.getEffect() instanceof IntoxicatedEffect intoxicated && intoxicated.affectsDriving()) {
                return instance;
            }
        }
        return null;
    }

    @Unique
    private static void tfg$sendVariableDrift(ComputedVariable variable, double delta, double minValue, double maxValue) {
        if (Math.abs(delta) > MIN_VARIABLE_DELTA) {
            InterfaceManager.packetInterface.sendToServer(new PacketEntityVariableIncrement(variable, delta, minValue, maxValue));
        }
    }
}
