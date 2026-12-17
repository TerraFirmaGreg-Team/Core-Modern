package su.terrafirmagreg.core.common.particle;

import org.jetbrains.annotations.NotNull;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.dries007.tfc.client.ClimateRenderCache;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class FlatHaze extends TextureSheetParticle implements IFlatParticleRenderer {
    private final float xWind;
    private final float zWind;
    private final SpriteSet spriteSet;
    protected float scale;

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        //return TFGParticles.PARTICLE_SHEET_TWO_SIDED;
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return this.scale;
    }

    public FlatHaze(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z);
        this.spriteSet = spriteSet;

        Vec2 wind = ClimateRenderCache.INSTANCE.getWind();
        xWind = wind.x;
        zWind = wind.y;

        this.lifetime = 1000;
        this.gravity = 0;

        this.scale = this.random.nextFloat() * 8F + 18F;
        this.setAlpha(0.25f);
        this.setColor(0.71f, 0.72f, 0.42f);

        this.setSpriteFromAge(this.spriteSet);
    }

    @Override
    public void tick() {
        super.tick();

        this.setSpriteFromAge(this.spriteSet);

        this.yd = -0.001f;

        float speed = 0.01f;
        this.xd = xWind * speed;
        this.zd = zWind * speed;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 view = camera.getPosition();
        double baseX = xo + (x - xo) * partialTicks - view.x;
        double baseY = yo + (y - yo) * partialTicks - view.y;
        double baseZ = zo + (z - zo) * partialTicks - view.z;

        float r = this.rCol;
        float g = this.gCol;
        float b = this.bCol;
        float a = this.alpha;
        int light = this.getLightColor(partialTicks);

        float half = this.scale / 2f;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();

        // Draw both front and back faces
        addQuad(buffer, baseX, baseY, baseZ, -half, half, u0, u1, v0, v1, r, g, b, a, light, false);
        addQuad(buffer, baseX, baseY, baseZ, -half, half, u0, u1, v0, v1, r, g, b, a, light, true);
    }
}
