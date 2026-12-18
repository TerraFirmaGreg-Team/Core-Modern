package su.terrafirmagreg.core.world.density_functions;

import org.jetbrains.annotations.NotNull;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.dries007.tfc.world.Seed;
import net.dries007.tfc.world.noise.Cellular3D;
import net.minecraft.core.Holder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

import lombok.Getter;

public class Cellular3DDensityFunction implements DensityFunction.SimpleFunction {

    private final Cellular3D cellularNoise;
    @Getter
    private final double scaleFactor;
    @Getter
    private final Holder<DensityFunction> noiseThreshold;

    public Cellular3DDensityFunction(double scaleFactor, Holder<DensityFunction> noiseThreshold) {
        this.scaleFactor = scaleFactor;
        this.noiseThreshold = noiseThreshold;
        this.cellularNoise = new Cellular3D(Seed.worldSeed + 43243).spread(scaleFactor);
    }

    public static final KeyDispatchDataCodec<Cellular3DDensityFunction> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.create(inst -> inst.group(
                    Codec.DOUBLE.fieldOf("scale_factor").forGetter(Cellular3DDensityFunction::getScaleFactor),
                    DensityFunction.CODEC.fieldOf("noise_threshold").forGetter(Cellular3DDensityFunction::getNoiseThreshold))
                    .apply(inst, Cellular3DDensityFunction::new)));

    @Override
    public @NotNull KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }

    @Override
    public double compute(@NotNull FunctionContext functionContext) {
        var cell = cellularNoise.cell(functionContext.blockX(), functionContext.blockY(), functionContext.blockZ());
        if (cell.noise() < noiseThreshold.get().compute(functionContext)) {
            return minValue();
        }

        // f2 - f1 returns [0,1], rescale to [-1,1]
        return ((cell.f2() - cell.f1()) * 2.0) - 1.0;
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }
}
