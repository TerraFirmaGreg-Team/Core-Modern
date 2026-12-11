/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.recipes.outputs;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import net.dries007.tfc.common.capabilities.food.FoodCapability;

public enum CopyFoodModifier implements ItemStackModifier.SingleInstance<CopyFoodModifier>
{
    INSTANCE;

    @Override
    public ItemStack apply(ItemStack stack, ItemStack input)
    {
        return FoodCapability.updateFoodFromPrevious(input, stack);
    }

    @Override
    public void addTooltipInfo(List<Component> tooltip)
    {
        tooltip.add(Component.translatable("tfg.tooltip.isp.copy_food"));
    }

    @Override
    public CopyFoodModifier instance()
    {
        return INSTANCE;
    }
}
