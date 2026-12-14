package su.terrafirmagreg.core.common.tfgt.geyser;

import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import lombok.Getter;

import su.terrafirmagreg.core.utils.TFGHelpers;

/**
 * <p>- Dormant Stage = minimum + exponential part around the mean of the last eruption size, capped, then consumed at
 * the speed of the season multiplier (see {@link GeyserState}).
 */

@Getter
public enum GeyserType {

    // spotless:off
    SURFACE(
            () -> Blocks.GOLD_BLOCK,
            () -> TFGHelpers.getMaterial("super_heated_vadose_slurry").getFluid(),
            () -> TFGHelpers.getMaterial("heated_vadose_slurry").getFluid(),
            () -> TFGHelpers.getMaterial("geothermal_silica_brine").getFluid(),
            100,
            1,
            500_000,
            100,
            200,
            0.9F,
            6_000,
            40_000,
            160_000,
            360_000),
    UNDERGROUND(
            () -> Blocks.DIAMOND_BLOCK,
            () -> TFGHelpers.getMaterial("super_heated_phreatic_brine").getFluid(),
            () -> TFGHelpers.getMaterial("heated_phreatic_brine").getFluid(),
            () -> TFGHelpers.getMaterial("geothermal_silica_brine").getFluid(),
            100,
            1,
            500_000,
            100,
            200,
            0.9F,
            6_000,
            40_000,
            160_000,
            360_000);
    // spotless:on

    private static final GeyserType[] VALUES = values();

    private final Supplier<Block> block;
    private final Supplier<Fluid> geyserFluidSupplier;
    private final Supplier<Fluid> degradedFluidSupplier;
    private final Supplier<Fluid> coProductFluidSupplier;
    private final int geyserPerCoProduct;
    private final int baseFlow;
    private final int eruptionPeakFlow;
    private final int eruptionTicks;
    private final int rumbleTicks;
    private final float shortEruptionChance;
    private final int minDormancyTicks;
    private final int shortDormancyMeanTicks;
    private final int longDormancyMeanTicks;
    private final int maxDormancyTicks;

    GeyserType(Supplier<Block> block, Supplier<Fluid> geyserFluid, Supplier<Fluid> degradedFluid,
            Supplier<Fluid> coProductFluid, int geyserPerCoProduct, int baseFlow, int eruptionPeakFlow,
            int eruptionTicks, int rumbleTicks, float shortEruptionChance, int minDormancyTicks,
            int shortDormancyMeanTicks, int longDormancyMeanTicks, int maxDormancyTicks) {
        this.block = block;
        this.geyserFluidSupplier = geyserFluid;
        this.degradedFluidSupplier = degradedFluid;
        this.coProductFluidSupplier = coProductFluid;
        this.geyserPerCoProduct = Math.max(1, geyserPerCoProduct);
        this.baseFlow = baseFlow;
        this.eruptionPeakFlow = eruptionPeakFlow;
        this.eruptionTicks = eruptionTicks;
        this.rumbleTicks = rumbleTicks;
        this.shortEruptionChance = shortEruptionChance;
        this.minDormancyTicks = minDormancyTicks;
        this.shortDormancyMeanTicks = shortDormancyMeanTicks;
        this.longDormancyMeanTicks = longDormancyMeanTicks;
        this.maxDormancyTicks = maxDormancyTicks;
    }

    @Nullable
    public Fluid getGeyserFluid() {
        return geyserFluidSupplier.get();
    }

    @Nullable
    public Fluid getDegradedFluid() {
        return degradedFluidSupplier.get();
    }

    @Nullable
    public Fluid getCoProductFluid() {
        return coProductFluidSupplier.get();
    }

    public int getDormancyMeanTicks(GeyserEruptionSize size) {
        return size == GeyserEruptionSize.SHORT ? shortDormancyMeanTicks : longDormancyMeanTicks;
    }

    public String getLangKey() {
        return "tfg.machine.geyser_harvester.type." + name().toLowerCase();
    }

    @Nullable
    public static GeyserType fromBlockState(BlockState state) {
        for (GeyserType type : VALUES) {
            if (state.is(type.block.get()))
                return type;
        }
        return null;
    }

    @Nullable
    public static GeyserType byOrdinal(int ordinal) {
        return ordinal < 0 || ordinal >= VALUES.length ? null : VALUES[ordinal];
    }

    @Nullable
    public static GeyserType byName(String name) {
        for (GeyserType type : VALUES) {
            if (type.name().equals(name))
                return type;
        }
        return null;
    }
}
