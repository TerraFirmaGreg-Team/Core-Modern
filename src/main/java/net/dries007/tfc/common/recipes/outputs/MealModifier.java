/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.recipes.outputs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.dries007.tfc.common.capabilities.food.*;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.common.capabilities.heat.HeatCapability;
import net.dries007.tfc.common.recipes.RecipeHelpers;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.JsonHelpers;

public record MealModifier(FoodData baseFood, List<MealPortion> portions) implements ItemStackModifier
{
    @Override
    public ItemStack apply(ItemStack stack, ItemStack input)
    {
        final @Nullable IFood inputFood = FoodCapability.get(stack);
        if (!(inputFood instanceof FoodHandler.Dynamic handler))
        {
            return stack;
        }

        final List<ItemStack> itemIngredients = new ArrayList<>();
        for (final ItemStack item : RecipeHelpers.getCraftingInput())
        {
            if (FoodCapability.has(item))
            {
                boolean alreadyAdded = false;
                for (ItemStack existing : itemIngredients)
                {
                    if (existing.getItem() == item.getItem())
                    {
                        existing.grow(1);
                        alreadyAdded = true;
                        break;
                    }
                }
                if (!alreadyAdded)
                {
                    final ItemStack tooltipItem = item.copyWithCount(1);

                    // Clear any transient data that doesn't display, so we don't create weird stackability issues
                    FoodCapability.setNeverExpires(tooltipItem);
                    HeatCapability.setTemperature(tooltipItem, 0);

                    itemIngredients.add(tooltipItem);
                }
            }
        }

        if (itemIngredients.isEmpty())
        {
            return stack;
        }

        // Sort, so tooltips appear in consistent order, and also to prevent stackability issues
        itemIngredients.sort(Comparator.comparing(ItemStack::getCount)
            .thenComparing(item -> BuiltInRegistries.ITEM.getKey(item.getItem())));

        float[] nutrition = baseFood.allNutrients();
        float saturation = baseFood.saturation();
        float water = baseFood.water();

        final Map<ItemStack, MealPortion> map = new HashMap<>();
        // stuff we can match to portions
        for (ItemStack ingredient : itemIngredients)
        {
            MealPortion selected = null;
            for (MealPortion portion : portions)
            {
                if (portion.test(ingredient))
                {
                    selected = portion;
                    break;
                }
            }
            if (selected != null)
                map.put(ingredient, selected);
        }

        for (Map.Entry<ItemStack, MealPortion> entry : map.entrySet())
        {
            final ItemStack item = entry.getKey();
            final MealPortion portion = entry.getValue();
            final @Nullable IFood food = FoodCapability.get(item);
            if (food != null)
            {
                final var data = food.getData();
                for (Nutrient nutrient : Nutrient.VALUES)
                {
                    nutrition[nutrient.ordinal()] += data.nutrient(nutrient) * portion.nutrientModifier * item.getCount();
                }
                water += data.water() * portion.waterModifier * item.getCount();
                saturation += data.saturation() * portion.saturationModifier * item.getCount();
            }
        }


        handler.setFood(FoodData.create(baseFood.hunger(), water, saturation, nutrition, baseFood.decayModifier()));
        handler.setIngredients(itemIngredients);
        handler.setCreationDate(FoodCapability.getRoundedCreationDate());
        return stack;
    }

    @Override
    public void addTooltipInfo(List<Component> tooltip)
    {
        // Decay modifier to day(s) tooltip.
        float effectiveDecay = baseFood.decayModifier() * Helpers.getValueOrDefault(TFCConfig.SERVER.foodDecayModifier).floatValue();
        long freshnessTicks = (long) ((1.0f / effectiveDecay) * FoodHandler.DEFAULT_DECAY_TICKS);
        Component deltaText = Calendars.CLIENT.getTimeDelta(freshnessTicks);

        tooltip.add(Component.translatable("tfg.tooltip.isp.meal.header"));
        tooltip.add(Component.literal("  ").append(Component.translatable("tfg.tooltip.isp.meal.food")));
        tooltip.add(formatField("    ", "tfg.tooltip.isp.meal.hunger", Integer.toString(baseFood.hunger()))
                .append(Component.literal( " (" + (baseFood.hunger() * 5) + "%)").withStyle(ChatFormatting.GRAY)));
        tooltip.add(formatField("    ", "tfg.tooltip.isp.meal.water", formatFloat(baseFood.water()) + "%"));
        tooltip.add(formatField("    ", "tfg.tooltip.isp.meal.saturation", formatFloat(baseFood.saturation()))
                .append(Component.literal( " (" + (baseFood.saturation() * 5) + "%)").withStyle(ChatFormatting.GRAY)));
        tooltip.add(formatField("    ", "tfg.tooltip.isp.meal.decay_modifier", deltaText));
        for (Nutrient nutrient : Nutrient.VALUES)
        {
            float value = baseFood.nutrient(nutrient);
            if (value > 0f)
            {
                tooltip.add(formatField("    ", "tfc.enum.nutrient." + nutrient.getSerializedName(), formatFloat(value)));
            }
        }

        if (!portions.isEmpty())
        {
            tooltip.add(Component.literal("  ").append(Component.translatable("tfg.tooltip.isp.meal.portions")));
            for (int index = 0; index < portions.size(); index++)
            {
                MealPortion portion = portions.get(index);
                tooltip.add(Component.literal("    [" + index + "]:"));
                Component ingredientValue = portion.ingredient() != null
                    ? formatIngredient(portion.ingredient())
                    : Component.translatable("tfg.tooltip.isp.meal.ingredient_any");
                tooltip.add(formatField("      ", "tfg.tooltip.isp.meal.ingredient", ingredientValue));
                tooltip.add(formatField("      ", "tfg.tooltip.isp.meal.nutrient_modifier", formatFloat(portion.nutrientModifier())));
                tooltip.add(formatField("      ", "tfg.tooltip.isp.meal.water_modifier", formatFloat(portion.waterModifier())));
                tooltip.add(formatField("      ", "tfg.tooltip.isp.meal.saturation_modifier", formatFloat(portion.saturationModifier())));
            }
        }
    }

    private static MutableComponent formatField(String indent, String key, String value)
    {
        return formatField(indent, key, Component.literal(value).withStyle(ChatFormatting.WHITE));
    }

    private static MutableComponent formatField(String indent, String key, Component value)
    {
        return Component.literal(indent)
            .append(Component.translatable(key).withStyle(ChatFormatting.GRAY))
            .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
            .append(value);
    }

    private static String formatFloat(float value)
    {
        if (value == (long) value)
        {
            return Long.toString((long) value);
        }
        return Float.toString(value);
    }

    private static Component formatIngredient(Ingredient ingredient)
    {
        JsonElement json = ingredient.toJson();
        if (json.isJsonArray())
        {
            List<Component> entries = new ArrayList<>();
            for (JsonElement element : json.getAsJsonArray())
            {
                entries.add(formatJsonElement(element));
            }
            return ComponentUtils.formatList(entries, Component.literal(", "));
        }
        return formatJsonElement(json);
    }

    private static Component formatJsonElement(JsonElement json)
    {
        if (json.isJsonObject())
        {
            JsonObject obj = json.getAsJsonObject();
            if (obj.has("tag"))
            {
                return Component.literal("#" + obj.get("tag").getAsString());
            }
            if (obj.has("item"))
            {
                String itemId = obj.get("item").getAsString();
                ResourceLocation id = ResourceLocation.tryParse(itemId);
                if (id != null)
                {
                    Item item = ForgeRegistries.ITEMS.getValue(id);
                    if (item != null)
                    {
                        return item.getDescription();
                    }
                }
                return Component.literal(itemId);
            }
        }
        return Component.literal(json.toString());
    }

    @Override
    public Serializer serializer()
    {
        return Serializer.INSTANCE;
    }

    public enum Serializer implements ItemStackModifier.Serializer<MealModifier>
    {
        INSTANCE;

        @Override
        public MealModifier fromJson(JsonObject json)
        {
            final var food = FoodData.read(json.getAsJsonObject("food"));
            final List<MealPortion> portions = new ArrayList<>();
            final var array = JsonHelpers.getAsJsonArray(json, "portions", new JsonArray());
            if (!array.isEmpty())
            {
                for (JsonElement element : array)
                {
                    portions.add(MealPortion.fromJson(element.getAsJsonObject()));
                }
            }
            return new MealModifier(food, portions);
        }

        @Override
        public MealModifier fromNetwork(FriendlyByteBuf buffer)
        {
            final var food = FoodData.decode(buffer);
            final List<MealPortion> portions = Helpers.decodeAll(buffer, new ArrayList<>(), MealPortion::fromNetwork);
            return new MealModifier(food, portions);
        }

        @Override
        public void toNetwork(MealModifier modifier, FriendlyByteBuf buffer)
        {
            modifier.baseFood.encode(buffer);
            Helpers.encodeAll(buffer, modifier.portions, (por, buf) -> por.toNetwork(buffer));
        }
    }

    public record MealPortion(@Nullable Ingredient ingredient, float nutrientModifier, float waterModifier, float saturationModifier)
    {
        public boolean test(ItemStack stack)
        {
            return ingredient == null || ingredient.test(stack);
        }

        private static MealPortion fromJson(JsonObject json)
        {
            return new MealPortion(
                json.has("ingredient") ? Ingredient.fromJson(json.get("ingredient")) : null,
                JsonHelpers.getAsFloat(json, "nutrient_modifier", 1f),
                JsonHelpers.getAsFloat(json, "water_modifier", 1f),
                JsonHelpers.getAsFloat(json, "saturation_modifier", 1f)
            );
        }

        private static MealPortion fromNetwork(FriendlyByteBuf buffer)
        {
            return new MealPortion(
                Helpers.decodeNullable(buffer, Ingredient::fromNetwork),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readFloat()
            );
        }

        private void toNetwork(FriendlyByteBuf buffer)
        {
            Helpers.encodeNullable(ingredient, buffer, (i, buf) -> i.toNetwork(buffer));
            buffer.writeFloat(nutrientModifier);
            buffer.writeFloat(waterModifier);
            buffer.writeFloat(saturationModifier);
        }
    }
}
