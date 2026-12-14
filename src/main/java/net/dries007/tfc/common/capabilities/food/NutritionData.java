/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.capabilities.food;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.function.ToDoubleFunction;

import lombok.Getter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import net.dries007.tfc.config.TFCConfig;

/**
 * A wrapper class for nutrition stats for a player
 * This acts as a FIFO queue for the last N foods eaten.
 * It has capability to manage the total hunger and averages over that value
 * <p>
 * This only executes logic on server side, on client side it simply sets the lastAverageNutrients
 */
public class NutritionData
{
    private final LinkedList<FoodData> records;
    private final float defaultNutritionValue, defaultDairyNutritionValue;
    @Getter
    private final float[] nutrients;
    @Getter
    private final float[] extendedNutrients;
    private float averageNutrients;
    private int hungerWindow;
    private int hunger;

    public NutritionData(float defaultNutritionValue, float defaultDairyNutritionValue)
    {
        this.records = new LinkedList<>();
        this.defaultNutritionValue = defaultNutritionValue;
        this.defaultDairyNutritionValue = defaultDairyNutritionValue;
        this.nutrients = new float[Nutrient.POSITIVE_COUNT];
        this.extendedNutrients = new float[Nutrient.EXTENDED_COUNT];
        this.hungerWindow = 0;
        this.hunger = TFCFoodData.MAX_HUNGER;

        calculateNutrition();
    }

    public void reset()
    {
        this.records.clear();
        Arrays.fill(this.extendedNutrients, 0f);
        calculateNutrition();
    }

    public void resetExtendedNutrients()
    {
        Arrays.fill(this.extendedNutrients, 0f);
    }

    /**
     * Set the current {@code hunger} value of the player, in {@code [0, PlayerInfo.MAX_HUNGER]}. This may update
     * the nutrition of the player.
     */
    public void setHunger(int hunger)
    {
        this.hunger = hunger;
        calculateNutrition();
    }

    public float getAverageNutrition()
    {
        return averageNutrients;
    }

    /**
     * @return The nutrient value, in [0, 1] for positive/negative nutrients or raw value for transient nutrients
     */
    public float getNutrient(Nutrient nutrient)
    {
        if (nutrient.isExtended())
        {
            return getExtendedNutrient(nutrient);
        }
        return nutrients[nutrient.ordinal()];
    }

    public float getExtendedNutrient(Nutrient nutrient)
    {
        if (nutrient.isOriginal())
        {
            return 0f;
        }
        int index = nutrient.ordinal() - Nutrient.ORIGINAL_COUNT;
        return index >= 0 && index < extendedNutrients.length ? extendedNutrients[index] : 0f;
    }

    public void setExtendedNutrient(Nutrient nutrient, float value)
    {
        if (nutrient.isOriginal())
        {
            return;
        }
        int index = nutrient.ordinal() - Nutrient.ORIGINAL_COUNT;
        if (index >= 0 && index < extendedNutrients.length)
        {
            if (nutrient.isTransient())
            {
                extendedNutrients[index] = Math.max(0f, value);
            }
            else
            {
                extendedNutrients[index] = Math.min(1f, Math.max(0f, value));
            }
        }
    }

    public void onClientExtendedUpdate(float[] extended)
    {
        if (extended.length == 0)
        {
            return;
        }
        System.arraycopy(extended, 0, this.extendedNutrients, 0, Math.min(this.extendedNutrients.length, extended.length));
    }

    /**
     * Sets data from a packet, received on client side. Does not contain the full data only the important information
     */
    public void onClientUpdate(float[] nutrients)
    {
        System.arraycopy(nutrients, 0, this.nutrients, 0, this.nutrients.length);
        updateAverageNutrients(); // Only need to update the average
    }

    /**
     * Applies nutrients to the food data
     * If the last meal you ate had hunger, and this one didn't have hunger, we will apply the meal
     * Use case: Milk drinking. We add milk as a meal if and only if you just ate something
     */
    public void addNutrients(FoodData data)
    {
        float weight = Math.max(data.hunger(), 4) / 100f;
        for (Nutrient nutrient : Nutrient.VALUES)
        {
            if (nutrient.isExtended())
            {
                int index = nutrient.ordinal() - Nutrient.ORIGINAL_COUNT;
                if (index >= 0 && index < extendedNutrients.length)
                {
                    float foodNutrient = data.nutrient(nutrient);
                    if (foodNutrient > 0)
                    {
                        if (nutrient.isTransient())
                        {
                            extendedNutrients[index] += foodNutrient;
                        }
                        else
                        {
                            extendedNutrients[index] = Math.min(1f, extendedNutrients[index] + foodNutrient * weight);
                        }
                    }
                }
            }
        }
        if (data.hunger() > 0 || records.isEmpty() || records.getFirst().hunger() > 0)
        {
            records.addFirst(data);
            calculateNutrition();
        }
    }

    public CompoundTag writeToNbt()
    {
        CompoundTag nbt = new CompoundTag();
        ListTag recordsNbt = new ListTag();
        for (FoodData data : records)
        {
            recordsNbt.add(data.write());
        }
        nbt.put("records", recordsNbt);

        CompoundTag extendedNbt = new CompoundTag();
        boolean hasAny = false;
        for (int i = Nutrient.ORIGINAL_COUNT; i < Nutrient.VALUES.length; i++)
        {
            Nutrient nutrient = Nutrient.VALUES[i];
            int index = i - Nutrient.ORIGINAL_COUNT;
            if (index < extendedNutrients.length && extendedNutrients[index] > 0)
            {
                extendedNbt.putFloat(nutrient.getSerializedName(), extendedNutrients[index]);
                hasAny = true;
            }
        }
        if (hasAny)
        {
            nbt.put("tfg_extended_nutrients", extendedNbt);
        }
        return nbt;
    }

    public void readFromNbt(CompoundTag nbt)
    {
        records.clear();
        Arrays.fill(extendedNutrients, 0f);
        ListTag recordsNbt = nbt.getList("records", Tag.TAG_COMPOUND);
        for (int i = 0; i < recordsNbt.size(); i++)
        {
            records.add(FoodData.read(recordsNbt.getCompound(i)));
        }

        CompoundTag extendedNbt = null;
        if (nbt.contains("tfg_extended_nutrients"))
        {
            extendedNbt = nbt.getCompound("tfg_extended_nutrients");
        }
        else if (nbt.contains("tfg_negative_nutrients"))
        {
            extendedNbt = nbt.getCompound("tfg_negative_nutrients");
        }
        if (extendedNbt != null)
        {
            for (int i = Nutrient.ORIGINAL_COUNT; i < Nutrient.VALUES.length; i++)
            {
                Nutrient nutrient = Nutrient.VALUES[i];
                int index = i - Nutrient.ORIGINAL_COUNT;
                if (index < extendedNutrients.length && extendedNbt.contains(nutrient.getSerializedName()))
                {
                    extendedNutrients[index] = extendedNbt.getFloat(nutrient.getSerializedName());
                }
            }
        }
        calculateNutrition();
    }

    private void calculateNutrition()
    {
        // Reset
        Arrays.fill(this.nutrients, 0);

        // Consider any hunger that isn't currently satisfied (i.e. < 20) to be a zero-nutrient gap in the current window. This has the effect
        // of pushing nutrient decay forward, into the time when hunger decays, and making food consumption always push total nutrients positively
        //
        // This does make it almost impossible to stay at "peak nutrition", so we re-weight the average nutrients, so values above 0.95 are
        // effectively 1.0, as far as health is concerned.
        int runningHungerTotal = Math.max(TFCFoodData.MAX_HUNGER - hunger, 0);

        // Reload from config
        hungerWindow = TFCConfig.SERVER.nutritionRotationHungerWindow.get();
        for (int i = 0; i < records.size(); i++)
        {
            FoodData record = records.get(i);
            int nextHunger = record.hunger() + runningHungerTotal;
            if (nextHunger <= this.hungerWindow)
            {
                // Add weighted nutrition, keep moving
                updateAllNutrients(nutrients, j -> nutrients[j.ordinal()] + record.nutrient(j) * Math.max(record.hunger(), 4));
                runningHungerTotal = nextHunger;
            }
            else
            {
                // Calculate overshoot, weight appropriately, and exit
                float actualHunger = hungerWindow - runningHungerTotal;
                updateAllNutrients(nutrients, j -> nutrients[j.ordinal()] + record.nutrient(j) * actualHunger);

                // Remove any excess elements, this has the side effect of exiting the loop
                while (records.size() > i + 1)
                {
                    records.remove(i + 1);
                }
            }
        }

        // Average over hunger window, using default value if beyond the hunger window
        updateAllNutrients(nutrients, j -> nutrients[j.ordinal()] / hungerWindow);
        if (runningHungerTotal < hungerWindow)
        {
            float defaultModifier = 1 - (float) runningHungerTotal / hungerWindow;
            for (Nutrient nutrient : Nutrient.VALUES)
            {
                if (nutrient.isPositive() && nutrient.ordinal() < nutrients.length)
                {
                    if (nutrient == Nutrient.DAIRY)
                    {
                        nutrients[nutrient.ordinal()] += defaultDairyNutritionValue * defaultModifier;
                    }
                    else
                    {
                        nutrients[nutrient.ordinal()] += defaultNutritionValue * defaultModifier;
                    }
                }
            }
        }
        updateAllNutrients(nutrients, j -> Math.min(1, nutrients[j.ordinal()])); // Cap all nutrient averages at 1
        updateAverageNutrients(); // Also calculate overall average
    }

    private void updateAverageNutrients()
    {
        averageNutrients = 0;
        for (int i = 0; i < Nutrient.POSITIVE_COUNT && i < nutrients.length; i++)
        {
            averageNutrients += nutrients[i];
        }
        averageNutrients /= Nutrient.POSITIVE_COUNT;
    }

    private void updateAllNutrients(float[] array, ToDoubleFunction<Nutrient> operator)
    {
        for (Nutrient nutrient : Nutrient.VALUES)
        {
            if (nutrient.isPositive() && nutrient.ordinal() < array.length)
            {
                array[nutrient.ordinal()] = (float) operator.applyAsDouble(nutrient);
            }
        }
    }
}