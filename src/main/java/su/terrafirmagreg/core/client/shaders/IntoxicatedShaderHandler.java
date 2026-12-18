package su.terrafirmagreg.core.client.shaders;

import java.io.IOException;

import javax.annotation.Nullable;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.effect.IntoxicatedEffect;
import su.terrafirmagreg.core.mixins.client.minecraft.PostChainAccessor;

public class IntoxicatedShaderHandler {

    private static final ResourceLocation SHADER_LOCATION = TFGCore.id("shaders/post/intoxicated.json");

    @Nullable
    private static PostChain postChain;
    private static int lastWidth = -1;
    private static int lastHeight = -1;

    private static float fadeProgress = 0.0f;
    private static float shaderTime = 0.0f;
    private static long lastFrameMillis = -1L;

    public static void renderPostEffect(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            cleanup();
            return;
        }

        long now = Util.getMillis();
        float deltaSeconds = (lastFrameMillis < 0L) ? 0.016f : Mth.clamp((now - lastFrameMillis) / 1000.0f, 0.0f, 0.05f);
        lastFrameMillis = now;

        // Check for IntoxicatedEffect with affectsVision.
        MobEffectInstance activeInstance = null;
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.getEffect() instanceof IntoxicatedEffect intoxicated && intoxicated.affectsVision()) {
                activeInstance = instance;
                break;
            }
        }

        float intoxicationLevel = IntoxicatedEffect.getPlayerIntoxicationLevel(player);
        boolean shouldBeActive = activeInstance != null && intoxicationLevel > 0.0f;

        // Fade in and fade out.
        float fadeStep = 0.40f * deltaSeconds;
        if (shouldBeActive) {
            fadeProgress = Mth.clamp(fadeProgress + fadeStep, 0.0f, 1.0f);
        } else {
            fadeProgress = Mth.clamp(fadeProgress - fadeStep, 0.0f, 1.0f);
        }

        if (fadeProgress <= 0.001f) {
            if (postChain != null) {
                cleanup();
            }
            return;
        }

        if (!ensurePostChain(mc)) {
            return;
        }

        int amplifier = activeInstance != null ? activeInstance.getAmplifier() : 0;

        // Scaling up with amplifier and intoxication ticks.
        float baseAmplitude = Mth.clamp((0.33f + (amplifier * 0.33f)) * intoxicationLevel, 0.0f, 2.0f);
        shaderTime += deltaSeconds;
        float cycleWave = 0.70f + 0.30f * Mth.sin(shaderTime * 0.52f);

        float finalIntensity = baseAmplitude * fadeProgress * cycleWave;

        if (postChain != null) {
            for (PostPass pass : ((PostChainAccessor) postChain).tfg$getPasses()) {
                var timeUniform = pass.getEffect().getUniform("EffectTime");
                if (timeUniform != null) {
                    timeUniform.set(shaderTime);
                }
                var intensityUniform = pass.getEffect().getUniform("Intensity");
                if (intensityUniform != null) {
                    intensityUniform.set(finalIntensity);
                }
            }

            boolean wasBlendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
            boolean wasDepthTestEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            boolean wasDepthMaskEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();

            try {
                postChain.process(partialTick);
            } finally {
                mc.getMainRenderTarget().bindWrite(true);
                if (wasDepthTestEnabled) {
                    RenderSystem.enableDepthTest();
                } else {
                    RenderSystem.disableDepthTest();
                }
                RenderSystem.depthMask(wasDepthMaskEnabled);
                RenderSystem.depthFunc(GL11.GL_LEQUAL);
                RenderSystem.defaultBlendFunc();
                if (wasBlendEnabled) {
                    RenderSystem.enableBlend();
                } else {
                    RenderSystem.disableBlend();
                }
                RenderSystem.colorMask(true, true, true, true);
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
                RenderSystem.activeTexture(GL13.GL_TEXTURE0);
            }
        }
    }

    private static boolean ensurePostChain(Minecraft mc) {
        int width = mc.getMainRenderTarget().width;
        int height = mc.getMainRenderTarget().height;

        if (postChain == null) {
            try {
                postChain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), SHADER_LOCATION);
                postChain.resize(width, height);
                lastWidth = width;
                lastHeight = height;
            } catch (IOException e) {
                TFGCore.LOGGER.error("Failed to load intoxicated post-processing shader", e);
                return false;
            }
        } else if (width != lastWidth || height != lastHeight) {
            postChain.resize(width, height);
            lastWidth = width;
            lastHeight = height;
        }

        return true;
    }

    public static void cleanup() {
        if (postChain != null) {
            postChain.close();
            postChain = null;
        }
        lastWidth = -1;
        lastHeight = -1;
        lastFrameMillis = -1L;
        fadeProgress = 0.0f;
    }
}
