package su.terrafirmagreg.core.common.effect;

import java.util.Objects;

import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.TFGEffects;

@Mod.EventBusSubscriber(modid = TFGCore.MOD_ID)
public final class IntoxicatedBlackoutHandler {

    public static final int BLACKOUT_AMPLIFIER = 8;
    private static final int BLACKOUT_TRIGGER_TICKS = 50;
    private static final double MIN_TELEPORT_RADIUS = 128.0;
    private static final double MAX_TELEPORT_RADIUS = 500.0;
    private static final int MAX_TELEPORT_ATTEMPTS = 16;
    private static final int VERTICAL_SEARCH_RANGE = 32;
    private static final String BLACKOUT_TICKS_TAG = "tfg_intoxicated_blackout_ticks";

    private IntoxicatedBlackoutHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }

        MobEffect intoxicatedEffect = TFGEffects.INTOXICATED.get();
        MobEffectInstance activeEffect = player.getEffect(intoxicatedEffect);
        if (activeEffect == null) {
            clearBlackoutTicks(player);
            return;
        }

        if (IntoxicatedEffect.getPlayerIntoxicationLevel(player) <= 0.0f) {
            player.removeEffect(intoxicatedEffect);
            clearBlackoutTicks(player);
            return;
        }

        if (activeEffect.getAmplifier() < BLACKOUT_AMPLIFIER || !player.isAlive() || player.isSpectator()) {
            clearBlackoutTicks(player);
            return;
        }

        int blackoutTicks = player.getPersistentData().getInt(BLACKOUT_TICKS_TAG) + 1;
        if (blackoutTicks < BLACKOUT_TRIGGER_TICKS) {
            player.getPersistentData().putInt(BLACKOUT_TICKS_TAG, blackoutTicks);
            return;
        }

        clearBlackoutTicks(player);
        performBlackoutTeleport(player);
        player.removeEffect(intoxicatedEffect);
        player.addEffect(new MobEffectInstance(Objects.requireNonNull(MobEffect.byId(9)), 360, 1, false, false, false));
    }

    private static void performBlackoutTeleport(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        WorldBorder worldBorder = level.getWorldBorder();
        double minX = worldBorder.getMinX() + 1.0;
        double maxX = worldBorder.getMaxX() - 1.0;
        double minZ = worldBorder.getMinZ() + 1.0;
        double maxZ = worldBorder.getMaxZ() - 1.0;
        int minY = level.getMinBuildHeight() + 1;
        int maxY = level.getMinBuildHeight() + level.getLogicalHeight() - 2;

        for (int attempt = 0; attempt < MAX_TELEPORT_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * (Math.PI * 2.0);
            double distance = Mth.lerp(Math.sqrt(random.nextDouble()), MIN_TELEPORT_RADIUS, MAX_TELEPORT_RADIUS);
            double targetX = Mth.clamp(player.getX() + Math.cos(angle) * distance, minX, maxX);
            double targetZ = Mth.clamp(player.getZ() + Math.sin(angle) * distance, minZ, maxZ);

            level.getChunk(SectionPos.blockToSectionCoord(targetX), SectionPos.blockToSectionCoord(targetZ));

            double targetY;
            if (level.dimensionType().hasCeiling()) {
                int yOffset = random.nextInt(VERTICAL_SEARCH_RANGE * 2 + 1) - VERTICAL_SEARCH_RANGE;
                targetY = Mth.clamp(player.getY() + yOffset, minY, maxY);
            } else {
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(targetX), Mth.floor(targetZ));
                targetY = Mth.clamp(surfaceY + 1.0, minY, maxY);
            }

            if (player.isPassenger()) {
                player.stopRiding();
            }

            Vec3 previousPos = player.position();
            EntityTeleportEvent.ChorusFruit teleportEvent = ForgeEventFactory.onChorusFruitTeleport(player, targetX, targetY, targetZ);
            if (teleportEvent.isCanceled()) {
                return;
            }

            if (player.randomTeleport(teleportEvent.getTargetX(), teleportEvent.getTargetY(), teleportEvent.getTargetZ(), false)) {
                level.gameEvent(GameEvent.TELEPORT, previousPos, GameEvent.Context.of(player));
                player.resetFallDistance();
                return;
            }
        }
    }

    private static void clearBlackoutTicks(ServerPlayer player) {
        if (player.getPersistentData().contains(BLACKOUT_TICKS_TAG)) {
            player.getPersistentData().remove(BLACKOUT_TICKS_TAG);
        }
    }
}
