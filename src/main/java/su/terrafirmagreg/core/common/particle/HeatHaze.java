package su.terrafirmagreg.core.common.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;

public class HeatHaze extends FlatHaze {

    public HeatHaze(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet);

        this.scale = this.random.nextFloat() * 8F + 8F;
        this.setAlpha(0.4f);
        this.setColor(227f / 256f, 103f / 256f, 32f / 256f);
    }

    @Override
    public void tick() {
        super.tick();
        this.yd *= 3;
    }
}
