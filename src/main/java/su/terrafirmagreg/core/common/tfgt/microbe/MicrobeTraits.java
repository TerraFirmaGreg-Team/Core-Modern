package su.terrafirmagreg.core.common.tfgt.microbe;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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

    public boolean has(String trait, String value) {
        return switch (trait) {
            case KEY_TEMPERATURE -> temperature.getSerializedName().equals(value);
            case KEY_PH -> ph.getSerializedName().equals(value);
            case KEY_OXYGEN -> oxygen.getSerializedName().equals(value);
            case KEY_CELL_SIZE -> cellSize.getSerializedName().equals(value);
            case KEY_GROWTH_FORM -> growthForm.getSerializedName().equals(value);
            case KEY_MOTILITY -> motility.getSerializedName().equals(value);
            case KEY_RESISTANCES, "resistance" ->
                resistances.stream().anyMatch(r -> r.getSerializedName().equals(value));
            default -> false;
        };
    }

    public static @Nullable Trait traitOf(String trait, String value) {
        return switch (trait) {
            case KEY_TEMPERATURE -> byName(Temperature.values(), value);
            case KEY_PH -> byName(Ph.values(), value);
            case KEY_OXYGEN -> byName(Oxygen.values(), value);
            case KEY_CELL_SIZE -> byName(CellSize.values(), value);
            case KEY_GROWTH_FORM -> byName(GrowthForm.values(), value);
            case KEY_MOTILITY -> byName(Motility.values(), value);
            case KEY_RESISTANCES, "resistance" -> byName(Resistance.values(), value);
            default -> null;
        };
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

    /** Shared naming for every trait enum and display. */
    public interface Trait extends StringRepresentable {

        String name();

        @Override
        default String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        default String translationKey() {
            return "tfg.microbe.trait." + getSerializedName();
        }

        default String descriptionKey() {
            return translationKey() + ".desc";
        }

        default int color() {
            return 0x8C8C8C;
        }

        default MutableComponent displayName() {
            return Component.translatable(translationKey()).withStyle(style -> style.withColor(color()));
        }

        default MutableComponent description() {
            return Component.translatable(descriptionKey()).withStyle(ChatFormatting.GRAY);
        }
    }

    public enum Temperature implements Trait {

        PSYCHROPHILE(0x4FA8D9),
        MESOPHILE(0x5BAE5F),
        THERMOPHILE(0xE0913A),
        HYPERTHERMOPHILE(0xD9473A);

        private final int color;

        Temperature(int color) {
            this.color = color;
        }

        @Override
        public int color() {
            return color;
        }
    }

    public enum Ph implements Trait {

        ACIDOPHILE(0xD9534A),
        NEUTROPHILE(0x7AAE3F),
        ALKALIPHILE(0x5B7BD9);

        private final int color;

        Ph(int color) {
            this.color = color;
        }

        @Override
        public int color() {
            return color;
        }
    }

    public enum Oxygen implements Trait {

        OBLIGATE_AEROBE(0x4AA8D9),
        FACULTATIVE(0x3FA68C),
        MICROAEROPHILE(0x7A88D0),
        OBLIGATE_ANAEROBE(0xA35BC4);

        private final int color;

        Oxygen(int color) {
            this.color = color;
        }

        @Override
        public int color() {
            return color;
        }
    }

    /** Cell size modifies the consume chance of regeneration, look up KubeJS @tfg/microbes/data.microbes.js. */
    public enum CellSize implements Trait {

        SMALL(0x8FA3B8),
        MEDIUM(0x7389A3),
        LARGE(0x5C718C);

        private final int color;

        CellSize(int color) {
            this.color = color;
        }

        @Override
        public int color() {
            return color;
        }
    }

    /** Growth Form modifies the regeneration recipe, look up KubeJS @tfg/microbes/data.microbes.js. */
    public enum GrowthForm implements Trait {

        FREE_LIVING(0x45AFA3),
        COLONIAL(0xC9963A),
        BIOFILM(0x86A33F),
        FILAMENTOUS(0xBF6FAE);

        private final int color;

        GrowthForm(int color) {
            this.color = color;
        }

        @Override
        public int color() {
            return color;
        }
    }

    public enum Motility implements Trait {

        FLAGELLA(0x4F96D9),
        PILI(0xCC8445),
        NONE(0x8C8C8C);

        private final int color;

        Motility(int color) {
            this.color = color;
        }

        @Override
        public int color() {
            return color;
        }
    }

    /**
     * Antimicrobial and toxic metals a microbe can resist. Will be used to gate some recipes to some specific microbes.
     * For now, it's mostly a placeholder though the idea is there.
     */
    public enum Resistance implements Trait {

        STREPTOMYCIN(0x9F63C9),
        PENICILLIN(0xCC5F9E),
        TETRACYCLINE(0xC4A23A),
        COPPER(0xC9733F),
        ARSENIC(0x7F8C66),
        MERCURY(0x6B97A3),
        SILVER(0x8796AB);

        private final int color;

        Resistance(int color) {
            this.color = color;
        }

        @Override
        public int color() {
            return color;
        }

        @Override
        public String translationKey() {
            return "tfg.microbe.resistance." + getSerializedName();
        }
    }
}
