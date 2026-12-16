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

public class FlatHaze extends TextureSheetParticle {
    private final float xWind;
    private final float zWind;
    private final SpriteSet spriteSet;
    private final float scale;

    @Override
    public @NotNull ParticleRenderType getRenderType() {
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

        this.lifetime = 300;
        this.gravity = 0;
        this.age = this.random.nextInt(20);

        this.scale = this.random.nextFloat() * 4F + 20F;
        this.setAlpha(0.2f);

        this.setSpriteFromAge(this.spriteSet);
    }

    @Override
    public void tick() {
        super.tick();

        this.setSpriteFromAge(this.spriteSet);

        float verticalSpeed = 0.015f;
        this.yd = (age * -0.003f + 1) * verticalSpeed;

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
        addQuad(buffer, baseX, baseY, baseZ, half, -half, u0, u1, v0, v1, r, g, b, a, light, false);
        addQuad(buffer, baseX, baseY, baseZ, half, -half, u0, u1, v0, v1, r, g, b, a, light, true);
    }

    private void addQuad(VertexConsumer buffer, double x, double y, double z, float leftOffset, float rightOffset,
            float u0, float u1, float v0, float v1,
            float r, float g, float b, float a, int light, boolean flip) {
        if (!flip) {
            buffer.vertex(x + leftOffset, y, z + rightOffset).uv(u0, v0).color(r, g, b, a).uv2(light).endVertex();
            buffer.vertex(x + leftOffset, y, z + leftOffset).uv(u0, v1).color(r, g, b, a).uv2(light).endVertex();
            buffer.vertex(x + rightOffset, y, z + leftOffset).uv(u1, v1).color(r, g, b, a).uv2(light).endVertex();
            buffer.vertex(x + rightOffset, y, z + rightOffset).uv(u1, v0).color(r, g, b, a).uv2(light).endVertex();
        } else {
            buffer.vertex(x + rightOffset, y, z + rightOffset).uv(u1, v0).color(r, g, b, a).uv2(light).endVertex();
            buffer.vertex(x + rightOffset, y, z + leftOffset).uv(u1, v1).color(r, g, b, a).uv2(light).endVertex();
            buffer.vertex(x + leftOffset, y, z + leftOffset).uv(u0, v1).color(r, g, b, a).uv2(light).endVertex();
            buffer.vertex(x + leftOffset, y, z + rightOffset).uv(u0, v0).color(r, g, b, a).uv2(light).endVertex();
        }
    }
}
