/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.recipes;


import net.dries007.tfc.util.tracker.CollapseTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.common.entities.misc.TFCFallingBlockEntity;
import net.dries007.tfc.common.recipes.ingredients.BlockIngredient;
import net.dries007.tfc.common.recipes.inventory.BlockInventory;
import net.dries007.tfc.util.collections.IndirectHashCollection;

/**
 * This handles recipes relating to block collapses.
 * The recipe itself only handles *transformations*, not actually if a block can or cannot collapse. Those are handled by tags.
 *
 * @see TFCFallingBlockEntity
 */
public class CollapseRecipe extends SimpleBlockRecipe
{
    public static final IndirectHashCollection<Block, CollapseRecipe> CACHE = IndirectHashCollection.createForRecipe(recipe -> recipe.getBlockIngredient().blocks(), TFCRecipeTypes.COLLAPSE);

    @Nullable
    public static CollapseRecipe getRecipe(Level world, BlockInventory wrapper)
    {
        for (CollapseRecipe recipe : CACHE.getAll(wrapper.getState().getBlock()))
        {
            if (recipe.matches(wrapper, world))
            {
                return recipe;
            }
        }
        return null;
    }

    CollapseRecipe(ResourceLocation id, BlockIngredient ingredient, BlockState outputState, boolean copyInputState)
    {
        super(id, ingredient, outputState, copyInputState);
    }

    @Override
    public RecipeSerializer<?> getSerializer()
    {
        return TFCRecipeSerializers.COLLAPSE.get();
    }

    @Override
    public RecipeType<?> getType()
    {
        return TFCRecipeTypes.COLLAPSE.get();
    }

    /**
     * Called to attempt to trigger a collapse, from when a player mines a block.
     *
     * @return true if a collapse occurred.
     */
//    @SuppressWarnings("deprecation") // Level.isAreaLoaded
    @Deprecated
    public static boolean tryTriggerCollapse(Level level, BlockPos pos)
    {
        return CollapseTracker.tryTriggerCollapse(level, pos);
    }

    /**
     * Checks if a single block is possible to be the locus of a collapse
     */
    @Deprecated
    public static boolean canStartCollapse(LevelAccessor level, BlockPos pos)
    {
        return CollapseTracker.canStartCollapse(level, pos);
    }

    /**
     * Starts a collapse from a given location
     * - at this point, any supports are ignored completely.
     * - many more blocks can collapse, even if they can't trigger or start collapses.
     * - this is much more in-depth than previous implementations, and searches aggressively for next-tick collapse blocks
     *
     * @return {@code true} if any blocks started collapsing.
     */
    @Deprecated
    public static boolean startCollapse(Level level, BlockPos centerPos)
    {
        return CollapseTracker.startCollapse(level, centerPos);
    }

    /**
     * Responsible for actually collapsing a singular block. Queries the collapse recipe, replaces the block, and spawns the falling block entity
     *
     * @return true if the collapse actually occurred
     */
    @Deprecated
    public static boolean collapseBlock(Level level, BlockPos pos, BlockState state)
    {
        return CollapseTracker.collapseBlock(level, pos, state);
    }

    @Deprecated
    public static boolean collapseBlock(Level level, BlockPos pos, BlockState state, boolean destroyBlockBelow)
    {
        return CollapseTracker.collapseBlock(level, pos, state, destroyBlockBelow);
    }
}