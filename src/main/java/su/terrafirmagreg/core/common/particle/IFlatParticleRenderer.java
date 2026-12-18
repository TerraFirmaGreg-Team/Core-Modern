package su.terrafirmagreg.core.common.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;

public interface IFlatParticleRenderer {

    default void addQuad(VertexConsumer buffer, double x, double y, double z, float leftOffset, float rightOffset,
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
