package su.terrafirmagreg.core.common.tfgt.geyser;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;

import lombok.Getter;

/**
 * Lifecycle of a geyser. The cycle is always DORMANT -> RUMBLING -> ERUPTING -> DORMANT.
 */

@Getter
public enum GeyserPhase {

    /** The geyser recharges, only the base flow comes out. Random length, see {@link GeyserState}. */
    DORMANT(ChatFormatting.GRAY),
    /** Fixed warning before the eruption. */
    RUMBLING(ChatFormatting.GOLD),
    /** A few seconds of huge flow. */
    ERUPTING(ChatFormatting.RED);

    private static final GeyserPhase[] VALUES = values();

    private final ChatFormatting color;

    GeyserPhase(ChatFormatting color) {
        this.color = color;
    }

    public String getLangKey() {
        return "tfg.machine.geyser_harvester.phase." + name().toLowerCase();
    }

    @Nullable
    public static GeyserPhase byOrdinal(int ordinal) {
        return ordinal < 0 || ordinal >= VALUES.length ? null : VALUES[ordinal];
    }

    public static GeyserPhase byName(String name) {
        for (GeyserPhase phase : VALUES) {
            if (phase.name().equals(name))
                return phase;
        }
        return DORMANT;
    }
}
