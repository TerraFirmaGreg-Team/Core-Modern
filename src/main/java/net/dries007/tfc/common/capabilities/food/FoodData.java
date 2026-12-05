/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.capabilities.food;

import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import net.dries007.tfc.util.JsonHelpers;

/**
 * An immutable collection of data about a certain piece of food.
 *
 * @param hunger Hunger amount. In TFC, it is almost always 4.
 * @param saturation Saturation, only provided by some basic foods and meal bonuses.
 * @param water Water, provided by some foods.
 * @param decayModifier Decay modifier - higher = shorter decay.
 */
public record FoodData(int hunger, float water, float saturation, float grain, float fruit, float vegetables, float protein, float dairy, float decayModifier, float[] extendedNutrients)
{
    private static final float[] EMPTY_EXTENDED = new float[0];

    public static final FoodData EMPTY = new FoodData(0, 0, 0, 0, 0, 0, 0, 0, 0, EMPTY_EXTENDED);

    public FoodData
    {
        if (extendedNutrients.length == 0)
        {
            extendedNutrients = EMPTY_EXTENDED;
        }
        else
        {
            boolean hasAny = false;
            for (float v : extendedNutrients)
            {
                if (v != 0f)
                {
                    hasAny = true;
                    break;
                }
            }
            if (!hasAny)
            {
                extendedNutrients = EMPTY_EXTENDED;
            }
            else if (extendedNutrients.length != Nutrient.EXTENDED_COUNT)
            {
                float[] normalized = new float[Nutrient.EXTENDED_COUNT];
                System.arraycopy(extendedNutrients, 0, normalized, 0, Math.min(extendedNutrients.length, normalized.length));
                extendedNutrients = normalized;
            }
            else
            {
                extendedNutrients = extendedNutrients.clone();
            }
        }
    }

    public FoodData(int hunger, float water, float saturation, float grain, float fruit, float vegetables, float protein, float dairy, float decayModifier)
    {
        this(hunger, water, saturation, grain, fruit, vegetables, protein, dairy, decayModifier, EMPTY_EXTENDED);
    }

    public static FoodData create(int hunger, float water, float saturation, float[] nutrients, float decayModifier)
    {
        float[] extended = EMPTY_EXTENDED;
        if (nutrients.length > Nutrient.POSITIVE_COUNT)
        {
            extended = new float[Nutrient.EXTENDED_COUNT];
            System.arraycopy(nutrients, Nutrient.POSITIVE_COUNT, extended, 0, Math.min(nutrients.length - Nutrient.POSITIVE_COUNT, extended.length));
        }
        return new FoodData(hunger, water, saturation, nutrients[0], nutrients[1], nutrients[2], nutrients[3], nutrients[4], decayModifier, extended);
    }

    public static FoodData decayOnly(float decayModifier)
    {
        return new FoodData(0, 0f, 0f, 0f, 0f, 0f, 0f, 0f, decayModifier, EMPTY_EXTENDED);
    }

    public static FoodData decode(FriendlyByteBuf buffer)
    {
        final int hunger = buffer.readVarInt();
        final float saturation = buffer.readFloat();
        final float water = buffer.readFloat();
        final float decayModifier = buffer.readFloat();

        final float[] nutrition = new float[Nutrient.TOTAL];
        for (int i = 0; i < Nutrient.POSITIVE_COUNT; i++)
        {
            nutrition[i] = buffer.readFloat();
        }

        final int extendedCount = buffer.readVarInt();
        for (int i = 0; i < extendedCount; i++)
        {
            float value = buffer.readFloat();
            if (Nutrient.POSITIVE_COUNT + i < nutrition.length)
            {
                nutrition[Nutrient.POSITIVE_COUNT + i] = value;
            }
        }

        return FoodData.create(hunger, water, saturation, nutrition, decayModifier);
    }

    public static FoodData read(JsonObject json)
    {
        final int hunger = JsonHelpers.getAsInt(json, "hunger", 4);
        final float saturation = JsonHelpers.getAsFloat(json, "saturation", 0);
        final float water = JsonHelpers.getAsFloat(json, "water", 0);
        final float decayModifier = JsonHelpers.getAsFloat(json, "decay_modifier", 1);

        final float[] nutrition = new float[Nutrient.TOTAL];
        for (Nutrient nutrient : Nutrient.VALUES)
        {
            nutrition[nutrient.ordinal()] = JsonHelpers.getAsFloat(json, nutrient.getSerializedName(), 0);
        }

        return FoodData.create(hunger, water, saturation, nutrition, decayModifier);
    }

    public static FoodData read(CompoundTag nbt)
    {
        float[] extended = EMPTY_EXTENDED;
        if (Nutrient.EXTENDED_COUNT > 0)
        {
            for (int i = Nutrient.POSITIVE_COUNT; i < Nutrient.VALUES.length; i++)
            {
                String key = Nutrient.VALUES[i].getSerializedName();
                if (nbt.contains(key))
                {
                    if (extended == EMPTY_EXTENDED)
                    {
                        extended = new float[Nutrient.EXTENDED_COUNT];
                    }
                    extended[i - Nutrient.POSITIVE_COUNT] = nbt.getFloat(key);
                }
            }
        }
        return new FoodData(
            nbt.getInt("food"),
            nbt.getFloat("water"),
            nbt.getFloat("sat"),
            nbt.getFloat("grain"),
            nbt.getFloat("fruit"),
            nbt.getFloat("veg"),
            nbt.getFloat("meat"),
            nbt.getFloat("dairy"),
            nbt.getFloat("decay"),
            extended
        );
    }

    public float nutrient(Nutrient nutrient)
    {
        return switch (nutrient)
            {
                case GRAIN -> grain;
                case FRUIT -> fruit;
                case VEGETABLES -> vegetables;
                case PROTEIN -> protein;
                case DAIRY -> dairy;
                default -> {
                    int index = nutrient.ordinal() - Nutrient.POSITIVE_COUNT;
                    yield index >= 0 && index < extendedNutrients.length ? extendedNutrients[index] : 0f;
                }
            };
    }

    public float[] nutrients()
    {
        return new float[] {grain, fruit, vegetables, protein, dairy};
    }

    public float[] allNutrients()
    {
        float[] all = new float[Nutrient.TOTAL];
        all[0] = grain;
        all[1] = fruit;
        all[2] = vegetables;
        all[3] = protein;
        all[4] = dairy;
        if (extendedNutrients.length > 0)
        {
            System.arraycopy(extendedNutrients, 0, all, Nutrient.POSITIVE_COUNT, Math.min(extendedNutrients.length, Nutrient.EXTENDED_COUNT));
        }
        return all;
    }

    public CompoundTag write()
    {
        final CompoundTag nbt = new CompoundTag();
        nbt.putInt("food", hunger);
        nbt.putFloat("sat", Math.round(saturation * 100f) / 100f);
        nbt.putFloat("water", water);
        nbt.putFloat("decay", decayModifier);
        nbt.putFloat("grain", grain);
        nbt.putFloat("veg", vegetables);
        nbt.putFloat("fruit", fruit);
        nbt.putFloat("meat", protein);
        nbt.putFloat("dairy", dairy);
        if (extendedNutrients.length > 0)
        {
            for (int i = Nutrient.POSITIVE_COUNT; i < Nutrient.VALUES.length; i++)
            {
                int index = i - Nutrient.POSITIVE_COUNT;
                if (index < extendedNutrients.length && extendedNutrients[index] != 0f)
                {
                    nbt.putFloat(Nutrient.VALUES[i].getSerializedName(), extendedNutrients[index]);
                }
            }
        }
        return nbt;
    }

    public void encode(FriendlyByteBuf buffer)
    {
        buffer.writeVarInt(hunger);
        buffer.writeFloat(saturation);
        buffer.writeFloat(water);
        buffer.writeFloat(decayModifier);

        for (int i = 0; i < Nutrient.POSITIVE_COUNT; i++)
        {
            buffer.writeFloat(nutrient(Nutrient.VALUES[i]));
        }

        buffer.writeVarInt(extendedNutrients.length);
        for (float value : extendedNutrients)
        {
            buffer.writeFloat(value);
        }
    }
}
