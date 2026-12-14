/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.capabilities.food;

import java.util.Locale;

import lombok.Getter;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;

public enum Nutrient implements StringRepresentable
{
    // Original Positive Nutrients
    GRAIN(ChatFormatting.GOLD, false, false),
    FRUIT(ChatFormatting.GREEN, false, false),
    VEGETABLES(ChatFormatting.DARK_GREEN, false, false),
    PROTEIN(ChatFormatting.RED, false, false),
    DAIRY(ChatFormatting.DARK_PURPLE, false, false),

    // Negative Nutrients
    TOXINS(ChatFormatting.LIGHT_PURPLE, true, false),
    MICROPLASTICS(ChatFormatting.DARK_AQUA, true, false),
    PARASITES(ChatFormatting.DARK_RED, true, false),

    // Transient Nutrients
    DEADLY(ChatFormatting.WHITE, false, true),
    COOLING(ChatFormatting.WHITE, false, true),
    WARMING(ChatFormatting.WHITE, false, true),
    FREEZING(ChatFormatting.WHITE, false, true),
    BLAZING(ChatFormatting.WHITE, false, true),
    RADIATING(ChatFormatting.WHITE, false, true),
    NAUSEATING(ChatFormatting.WHITE, false, true),
    PARCHING(ChatFormatting.WHITE, false, true),
    QUENCHING(ChatFormatting.WHITE, false, true),
    BOLSTERING(ChatFormatting.WHITE, false, true),
    HEARTY(ChatFormatting.WHITE, false, true),
    REJUVENATING(ChatFormatting.WHITE, false, true),

    SUGARY(ChatFormatting.WHITE, false, true),
    SPICY(ChatFormatting.WHITE, false, true),
    FULFILLING(ChatFormatting.WHITE, false, true);

    public static final int ORIGINAL_COUNT = 5;
    public static final int POSITIVE_COUNT = ORIGINAL_COUNT;
    public static final int TOTAL = values().length;
    public static final int EXTENDED_COUNT = TOTAL - POSITIVE_COUNT;
    public static final Nutrient[] VALUES = values();

    public static Nutrient valueOf(int i)
    {
        return i >= 0 && i < VALUES.length ? VALUES[i] : GRAIN;
    }

    private final String serializedName;
    @Getter
    private final ChatFormatting color;
    @Getter
    private final boolean negative;
    @Getter
    private final boolean isTransient;

    Nutrient(ChatFormatting color, boolean negative, boolean isTransient)
    {
        this.serializedName = name().toLowerCase(Locale.ROOT);
        this.color = color;
        this.negative = negative;
        this.isTransient = isTransient;
    }

    @Override
    public String getSerializedName()
    {
        return serializedName;
    }

    public boolean isPositive()
    {
        return !negative && !isTransient;
    }

    public boolean isOriginal()
    {
        return ordinal() < ORIGINAL_COUNT;
    }

    public boolean isExtended()
    {
        return ordinal() >= ORIGINAL_COUNT;
    }
}
