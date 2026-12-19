package su.terrafirmagreg.core.client.overlay;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiEvent;

import su.terrafirmagreg.core.common.data.TFGEffects;
import su.terrafirmagreg.core.common.effect.IntoxicatedBlackoutHandler;
import su.terrafirmagreg.core.common.effect.IntoxicatedEffect;

@OnlyIn(Dist.CLIENT)
public final class IntoxicatedBlackoutOverlay {

    private static final float FADE_IN_DURATION_SECONDS = 2.0f;
    private static final float HOLD_AFTER_TELEPORT_SECONDS = 0.75f;
    private static final float FADE_OUT_DURATION_SECONDS = 1.5f;
    private static final float MAX_FRAME_DELTA_SECONDS = 0.05f;
    private static final float FULL_BLACK_THRESHOLD = 0.99f;

    private static float blackoutAlpha = 0.0f;
    private static float holdTimerSeconds = 0.0f;
    private static long lastFrameMillis = -1L;

    private IntoxicatedBlackoutOverlay() {
    }

    public static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || !player.isAlive()) {
            reset();
            return;
        }

        long now = Util.getMillis();
        float deltaSeconds = (lastFrameMillis < 0L) ? 0.016f : Mth.clamp((now - lastFrameMillis) / 1000.0f, 0.0f, MAX_FRAME_DELTA_SECONDS);
        lastFrameMillis = now;

        MobEffectInstance activeEffect = player.getEffect(TFGEffects.INTOXICATED.get());
        boolean isBlackingOut = activeEffect != null
                && activeEffect.getAmplifier() >= IntoxicatedBlackoutHandler.BLACKOUT_AMPLIFIER
                && IntoxicatedEffect.getPlayerIntoxicationLevel(player) > 0.0f;

        if (isBlackingOut) {
            holdTimerSeconds = 0.0f;
            blackoutAlpha = Mth.clamp(blackoutAlpha + (deltaSeconds / FADE_IN_DURATION_SECONDS), 0.0f, 1.0f);
        } else if (blackoutAlpha >= FULL_BLACK_THRESHOLD && holdTimerSeconds < HOLD_AFTER_TELEPORT_SECONDS) {
            blackoutAlpha = 1.0f;
            holdTimerSeconds += deltaSeconds;
        } else if (blackoutAlpha > 0.0f) {
            blackoutAlpha = Mth.clamp(blackoutAlpha - (deltaSeconds / FADE_OUT_DURATION_SECONDS), 0.0f, 1.0f);
            if (blackoutAlpha <= 0.0f) {
                holdTimerSeconds = 0.0f;
            }
        }

        if (blackoutAlpha <= 0.001f) {
            return;
        }

        int alpha = Mth.clamp((int) (blackoutAlpha * 255.0f), 0, 255);
        int color = alpha << 24;
        GuiGraphics graphics = event.getGuiGraphics();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();

        graphics.fill(0, 0, width, height, color);
    }

    public static void reset() {
        blackoutAlpha = 0.0f;
        holdTimerSeconds = 0.0f;
        lastFrameMillis = -1L;
    }
}
