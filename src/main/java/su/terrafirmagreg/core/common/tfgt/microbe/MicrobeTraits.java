package su.terrafirmagreg.core.common.tfgt.microbe;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.StringRepresentable;

/**
 * Traits of a microbe. A species defines its base traits in its {@code MicrobeProperty}
 * a stack can override some of them through NBT (ZPM edited microbes)
 */

public record MicrobeTraits(
        Temperature temperature,
        Ph ph,
        Oxygen oxygen,
        CellSize cellSize,
        GrowthForm growthForm,
        Motility motility,
        Set<Resistance> resistances) {

    public static final String KEY_TEMPERATURE = "temperature";
    public static final String KEY_PH = "ph";
    public static final String KEY_OXYGEN = "oxygen";
    public static final String KEY_CELL_SIZE = "cell_size";
    public static final String KEY_GROWTH_FORM = "growth_form";
    public static final String KEY_MOTILITY = "motility";
    public static final String KEY_RESISTANCES = "resistances";

    public MicrobeTraits {
        resistances = Set.copyOf(resistances);
    }

    public boolean isResistantTo(Resistance resistance) {
        return resistances.contains(resistance);
    }

    /**
     * Returns these traits with the NBT overrides applied.
     * Only keys present in the tag are overridden. Resistances are added, never removed.
     * Unknown values are ignored, so a bad tag can't crash.
     */

    public MicrobeTraits withOverrides(@Nullable CompoundTag tag) {
        if (tag == null || tag.isEmpty())
            return this;

        Set<Resistance> merged = new HashSet<>(resistances);
        if (tag.contains(KEY_RESISTANCES, Tag.TAG_LIST)) {
            ListTag list = tag.getList(KEY_RESISTANCES, Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                Resistance resistance = byName(Resistance.values(), list.getString(i));
                if (resistance != null)
                    merged.add(resistance);
            }
        }

        return new MicrobeTraits(
                read(tag, KEY_TEMPERATURE, Temperature.values(), temperature),
                read(tag, KEY_PH, Ph.values(), ph),
                read(tag, KEY_OXYGEN, Oxygen.values(), oxygen),
                read(tag, KEY_CELL_SIZE, CellSize.values(), cellSize),
                read(tag, KEY_GROWTH_FORM, GrowthForm.values(), growthForm),
                read(tag, KEY_MOTILITY, Motility.values(), motility),
                merged);
    }

    private static <E extends Enum<E> & Trait> E read(CompoundTag tag, String key, E[] values, E fallback) {
        if (!tag.contains(key, Tag.TAG_STRING))
            return fallback;
        E value = byName(values, tag.getString(key));
        return value == null ? fallback : value;
    }

    private static <E extends Enum<E> & Trait> @Nullable E byName(E[] values, String name) {
        for (E value : values) {
            if (value.getSerializedName().equals(name))
                return value;
        }
        return null;
    }

    // Trait

    /** Shared naming for every trait enum. */
    public interface Trait extends StringRepresentable {

        String name();

        @Override
        default String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        default String translationKey() {
            return "tfg.microbe.trait." + getSerializedName();
        }
    }

    public enum Temperature implements Trait {
        PSYCHROPHILE,
        MESOPHILE,
        THERMOPHILE,
        HYPERTHERMOPHILE
    }

    public enum Ph implements Trait {
        ACIDOPHILE,
        NEUTROPHILE,
        ALKALIPHILE
    }

    public enum Oxygen implements Trait {
        OBLIGATE_AEROBE,
        FACULTATIVE,
        MICROAEROPHILE,
        OBLIGATE_ANAEROBE
    }

    /** Cell size sets the chance of the microbe being consumed by a recipe. */
    public enum CellSize implements Trait {

        SMALL(3000),
        MEDIUM(2000),
        LARGE(1000);

        private final int consumeChance;

        CellSize(int consumeChance) {
            this.consumeChance = consumeChance;
        }

        public int consumeChance() {
            return consumeChance;
        }
    }

    /** Growth Form modifies the regeneration recipe, look up KubeJS @tfg/microbes/data.microbes.js. */

    public enum GrowthForm implements Trait {

        FREE_LIVING,
        COLONIAL,
        BIOFILM,
        FILAMENTOUS;
    }

    public enum Motility implements Trait {
        FLAGELLA,
        PILI,
        NONE
    }

    /** Antimicrobial and toxic metals a microbe can resist. Will be used to gate some recipes to some specific microbes.
     * For now, it's mostly a placeholder though the idea is there.
     */

    public enum Resistance implements Trait {

        STREPTOMYCIN,
        PENICILLIN,
        TETRACYCLINE,
        COPPER,
        ARSENIC,
        MERCURY,
        SILVER;

        @Override
        public String translationKey() {
            return "tfg.microbe.resistance." + getSerializedName();
        }
    }
}
