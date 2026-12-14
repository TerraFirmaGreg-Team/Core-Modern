package su.terrafirmagreg.core.common.tfgt.geyser;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;

import lombok.Getter;

/**
 * Size of an eruption which is rolled when it starts.
 * The duration of the dormant stage scales with the size of the eruption
 * Short more often and Long less often
 */

@Getter
public enum GeyserEruptionSize {

    SHORT(1.2F, 0.4F, ChatFormatting.YELLOW),
    LONG(5.4F, 3.2F, ChatFormatting.GOLD);

    private static final GeyserEruptionSize[] VALUES = values();

    /** Multiplies {@link GeyserType#getEruptionTicks()}. */
    private final float durationFactor;
    /** Multiplies {@link GeyserType#getEruptionPeakFlow()}. */
    private final float peakFactor;
    private final ChatFormatting color;

    GeyserEruptionSize(float durationFactor, float peakFactor, ChatFormatting color) {
        this.durationFactor = durationFactor;
        this.peakFactor = peakFactor;
        this.color = color;
    }

    public String getLangKey() {
        return "tfg.machine.geyser_harvester.eruption_size." + name().toLowerCase();
    }

    @Nullable
    public static GeyserEruptionSize byOrdinal(int ordinal) {
        return ordinal < 0 || ordinal >= VALUES.length ? null : VALUES[ordinal];
    }

    public static GeyserEruptionSize byName(String name) {
        for (GeyserEruptionSize size : VALUES) {
            if (size.name().equals(name))
                return size;
        }
        return LONG;
    }
}
