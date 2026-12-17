package su.terrafirmagreg.core.common.data;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import su.terrafirmagreg.core.TFGCore;

public class TFGParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister
            .create(ForgeRegistries.PARTICLE_TYPES, TFGCore.MOD_ID);

    // Register Particles
    public static final RegistryObject<SimpleParticleType> RAILGUN_BOOM = PARTICLES.register("railgun_boom",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> RAILGUN_AMMO = PARTICLES.register("railgun_ammo",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> ORE_PROSPECTOR = PARTICLES.register("ore_prospector",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> ORE_PROSPECTOR_VEIN = PARTICLES.register("ore_prospector_vein",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> COOLING_STEAM = PARTICLES.register("cooling_steam",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> GEOTHERMAL_STEAM = PARTICLES.register("geothermal_steam",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> GEYSER_POOF = PARTICLES.register("geyser_poof",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> NOXIOUS_GAS = PARTICLES.register("noxious_gas",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> VOLCANO_SMOKE = PARTICLES.register("volcano_smoke",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> FISH_SCHOOL = PARTICLES.register("fish_school",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DECOMPRESSION = PARTICLES.register("decompression",
            () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> LARGE_SMOKE = PARTICLES.register("large_smoke",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> FLAT_HAZE = PARTICLES.register("flat_haze",
            () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> HEAT_HAZE = PARTICLES.register("heat_haze",
            () -> new SimpleParticleType(true));

    // Martian wind dust
    public static final RegistryObject<SimpleParticleType> DARK_MARS_WIND = PARTICLES.register("dark_mars_wind",
            () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> MEDIUM_MARS_WIND = PARTICLES.register("medium_mars_wind",
            () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> LIGHT_MARS_WIND = PARTICLES.register("light_mars_wind",
            () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }

    public static ParticleRenderType PARTICLE_SHEET_TWO_SIDED = new ParticleRenderType() {

        @Override
        public void begin(BufferBuilder bufferBuilder, TextureManager textureManager) {
            RenderSystem.depthMask(true);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            RenderSystem.enableCull();
            tesselator.end();
        }

        @Override
        public String toString() {
            return "PARTICLE_SHEET_TWO_SIDED";
        }
    };
}
