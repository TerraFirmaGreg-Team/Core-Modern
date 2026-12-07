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

        default ChatFormatting color() {
            return ChatFormatting.GRAY;
        }

        default MutableComponent displayName() {
            return Component.translatable(translationKey()).withStyle(color());
        }

        default MutableComponent description() {
            return Component.translatable(descriptionKey()).withStyle(ChatFormatting.DARK_GRAY);
        }
    }

    public enum Temperature implements Trait {

        PSYCHROPHILE(ChatFormatting.AQUA),
        MESOPHILE(ChatFormatting.GREEN),
        THERMOPHILE(ChatFormatting.GOLD),
        HYPERTHERMOPHILE(ChatFormatting.RED);

        private final ChatFormatting color;

        Temperature(ChatFormatting color) {
            this.color = color;
        }

        @Override
        public ChatFormatting color() {
            return color;
        }
    }

    public enum Ph implements Trait {

        ACIDOPHILE(ChatFormatting.RED),
        NEUTROPHILE(ChatFormatting.GREEN),
        ALKALIPHILE(ChatFormatting.BLUE);

        private final ChatFormatting color;

        Ph(ChatFormatting color) {
            this.color = color;
        }

        @Override
        public ChatFormatting color() {
            return color;
        }
    }

    public enum Oxygen implements Trait {

        OBLIGATE_AEROBE(ChatFormatting.YELLOW),
        FACULTATIVE(ChatFormatting.GREEN),
        MICROAEROPHILE(ChatFormatting.DARK_AQUA),
        OBLIGATE_ANAEROBE(ChatFormatting.DARK_PURPLE);

        private final ChatFormatting color;

        Oxygen(ChatFormatting color) {
            this.color = color;
        }

        @Override
        public ChatFormatting color() {
            return color;
        }
    }

    /** Cell size modifies the consume chance of regeneration, look up KubeJS @tfg/microbes/data.microbes.js. */
    public enum CellSize implements Trait {
        SMALL,
        MEDIUM,
        LARGE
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

        STREPTOMYCIN(ChatFormatting.DARK_PURPLE),
        PENICILLIN(ChatFormatting.LIGHT_PURPLE),
        TETRACYCLINE(ChatFormatting.DARK_GREEN),
        COPPER(ChatFormatting.GOLD),
        ARSENIC(ChatFormatting.DARK_GRAY),
        MERCURY(ChatFormatting.GRAY),
        SILVER(ChatFormatting.YELLOW);

        private final ChatFormatting color;

        Resistance(ChatFormatting color) {
            this.color = color;
        }

        @Override
        public ChatFormatting color() {
            return color;
        }

        @Override
        public String translationKey() {
            return "tfg.microbe.resistance." + getSerializedName();
        }
    }
}
