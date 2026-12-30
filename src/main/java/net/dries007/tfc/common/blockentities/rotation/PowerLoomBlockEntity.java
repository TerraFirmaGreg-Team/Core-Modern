/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.blockentities.rotation;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import electrolyte.greate.GreateValues;
import electrolyte.greate.content.kinetics.simpleRelays.ITieredKineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.client.TFCSounds;
import net.dries007.tfc.common.blockentities.TFCBlockEntities;
import net.dries007.tfc.common.blocks.devices.PowerLoomBlock;
import net.dries007.tfc.common.capabilities.Capabilities;
import net.dries007.tfc.common.capabilities.InventoryItemHandler;
import net.dries007.tfc.common.capabilities.PartialItemHandler;
import net.dries007.tfc.common.capabilities.SidedHandler;
import net.dries007.tfc.common.container.ISlotCallback;
import net.dries007.tfc.common.recipes.LoomRecipe;
import net.dries007.tfc.common.recipes.inventory.ItemStackInventory;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.Helpers;

public class PowerLoomBlockEntity extends KineticBlockEntity implements ITieredKineticBlockEntity, ISlotCallback, Clearable
{
    private static final int SLOT_RECIPE = 0;
    private static final int SLOT_OUTPUT = 1;
    private static final float PROGRESS_FOR_ONE_PUSH = Mth.TWO_PI / 4f;

    public static void powerLoomTick(Level level, BlockPos pos, BlockState state, PowerLoomBlockEntity loom)
    {
        if (loom.getSpeed() != 0)
        {
            loom.progressTicker += loom.getRotationSpeed();
            // 1.21 skips this push if a step is still in progress. We wait for it instead
            if (loom.progressTicker > PROGRESS_FOR_ONE_PUSH && !loom.needsProgressUpdate)
            {
                loom.progressTicker = 0;
                // Push the loom
                if (loom.recipe != null &&
                    loom.recipe.getInputCount() == loom.inventory.getStackInSlot(SLOT_RECIPE).getCount() &&
                    loom.progress < loom.recipe.getStepCount())
                {
                    level.playSound(null, pos, TFCSounds.LOOM_WEAVE.get(), SoundSource.BLOCKS, 1, 1 + ((level.random.nextFloat() - level.random.nextFloat()) / 16));
                    loom.lastPushed = level.getGameTime();
                    loom.needsProgressUpdate = true;
                    loom.markForSync();
                }

            }
        }

        // No access to the level when loading NBT, so it has to happen on the first tick
        if (loom.needsRecipeUpdate)
        {
            loom.updateCachedRecipe();
            loom.needsRecipeUpdate = false;
        }
        if (!level.isClientSide)
        {
            loom.checkForLastTickSync();
        }
        if (loom.recipe != null)
        {
            if (loom.lastTexture == null)
            {
                loom.lastTexture = loom.recipe.getInProgressTexture();
            }
            final LoomRecipe recipe = loom.recipe; // Avoids NPE on slot changes
            if (loom.needsProgressUpdate)
            {
                if (level.getGameTime() - loom.lastPushed >= 20)
                {
                    // Current order of operations when needsProgressUpdate == true:
                    // 1. client loads current progress from server
                    // 2. server runs this and increments progress by 1
                    // 3. client loads current progress again, this time incremented
                    // 4. client runs this
                    // Without checking if this is the client, it increments the already changed value on the server and gets desynced
                    // Causes this https://github.com/TerraFirmaCraft/TerraFirmaCraft/issues/3276 (actually a bug)
                    loom.needsProgressUpdate = false;
                    if (!level.isClientSide)
                    {
                        loom.progress++;
                    }

                    if (loom.progress == recipe.getStepCount())
                    {
                        loom.inventory.setStackInSlot(SLOT_RECIPE, ItemStack.EMPTY);
                        loom.inventory.setStackInSlot(SLOT_OUTPUT, recipe.assemble(new ItemStackInventory(loom.inventory.getStackInSlot(SLOT_RECIPE)), level.registryAccess()));
                    }
                    loom.markForSync();
                }
            }
        }
    }

    private final int tier;
    private final InventoryItemHandler inventory;
    private final SidedHandler.Builder<IItemHandler> sidedInventory;

    @Nullable private LoomRecipe recipe = null;
    @Nullable private ResourceLocation lastTexture;

    private int progress = 0;
    private long lastPushed = 0L;
    private float progressTicker = 0f;
    private boolean needsProgressUpdate = false;
    private boolean needsRecipeUpdate = false;
    private boolean needsClientUpdate = false;

    public PowerLoomBlockEntity(BlockPos pos, BlockState state)
    {
        super(TFCBlockEntities.POWER_LOOM.get(), pos, state);
        this.tier = ((PowerLoomBlock) state.getBlock()).getTier();
        this.inventory = new InventoryItemHandler(this, 2);
        this.sidedInventory = new SidedHandler.Builder<>(inventory);

        if (TFCConfig.SERVER.loomEnableAutomation.get())
        {
            sidedInventory.on(new PartialItemHandler(inventory).insert(SLOT_RECIPE), Direction.Plane.HORIZONTAL);
            sidedInventory.on(new PartialItemHandler(inventory).extract(SLOT_OUTPUT), Direction.DOWN);
        }
    }

    @Override
    public void tick()
    {
        super.tick();
        powerLoomTick(level, worldPosition, getBlockState(), this);
    }

    public InteractionResult onRightClick(Player player)
    {
        assert level != null;
        final ItemStack heldItem = player.getMainHandItem();

        // when shifting we let you remove items
        if (player.isShiftKeyDown())
        {
            if (!inventory.getStackInSlot(SLOT_RECIPE).isEmpty())
            {
                ItemHandlerHelper.giveItemToPlayer(player, inventory.extractItem(SLOT_RECIPE, Integer.MAX_VALUE, false));
                clearRecipe();
                markForSync();
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
        // loom is complete
        if (!inventory.getStackInSlot(SLOT_OUTPUT).isEmpty())
        {
            ItemHandlerHelper.giveItemToPlayer(player, inventory.getStackInSlot(SLOT_OUTPUT).copy());
            inventory.setStackInSlot(SLOT_OUTPUT, ItemStack.EMPTY);
            markForSync();
            clearRecipe();
            return InteractionResult.SUCCESS;
        }

        // Loom is empty, initialize
        final ItemStack recipeItem = inventory.getStackInSlot(SLOT_RECIPE);
        if (recipeItem.isEmpty() && isItemValid(SLOT_RECIPE, heldItem))
        {
            inventory.setStackInSlot(SLOT_RECIPE, heldItem.split(1));
            updateCachedRecipe();
            markForSync();
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        // Loom is not empty, add items.
        if (!recipeItem.isEmpty() && heldItem.getItem() == recipeItem.getItem() && recipe != null && recipe.getInputCount() > recipeItem.getCount())
        {
            inventory.getStackInSlot(SLOT_RECIPE).grow(1);
            heldItem.shrink(1);
            markForSync();
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    public int getCount()
    {
        return inventory.getStackInSlot(SLOT_RECIPE).getCount();
    }

    public int getProgress()
    {
        return progress;
    }

    @Nullable
    public LoomRecipe getRecipe()
    {
        return recipe;
    }

    @Nullable
    public ResourceLocation getLastTexture()
    {
        return lastTexture;
    }

    public float getRotationSpeed()
    {
        return Mth.abs(getSpeed()) * Mth.PI / 600f; // RPM to radians per tick
    }

    public float getRotationAngle(float partialTick)
    {
        assert level != null;
        return (float) ((level.getGameTime() + partialTick) * (double) getSpeed() * Mth.PI / 600f % Mth.TWO_PI);
    }

    private void clearRecipe()
    {
        progress = 0;
        recipe = null;
        lastTexture = null;
        markForSync();
    }

    @Override
    public void setAndUpdateSlots(int slot)
    {
        setChanged();
        needsRecipeUpdate = true;
        markForSync();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack)
    {
        assert level != null;
        if (slot == SLOT_RECIPE)
        {
            if (!inventory.getStackInSlot(SLOT_OUTPUT).isEmpty())
            {
                return false;
            }
            return LoomRecipe.getRecipe(level, stack) != null;
        }
        return true;
    }

    @Override
    public int getSlotStackLimit(int slot)
    {
        if (slot == SLOT_OUTPUT)
        {
            return 64;
        }
        return recipe != null ? recipe.getInputCount() : 1;
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket)
    {
        super.write(tag, clientPacket);
        tag.putInt("progress", progress);
        if (lastTexture != null)
        {
            tag.putString("lastTexture", lastTexture.toString());
        }
        tag.putLong("lastPushed", lastPushed);
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket)
    {
        super.read(tag, clientPacket);
        progress = tag.getInt("progress");
        lastTexture = tag.contains("lastTexture", Tag.TAG_STRING) ? Helpers.resourceLocation(tag.getString("lastTexture")) : null;
        needsRecipeUpdate = true;
        lastPushed = tag.getLong("lastPushed");
        inventory.deserializeNBT(tag.getCompound("inventory"));
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side)
    {
        if (cap == Capabilities.ITEM)
        {
            return sidedInventory.getSidedHandler(side).cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidate()
    {
        super.invalidate();
        sidedInventory.invalidate();
    }

    @Override
    public void destroy()
    {
        super.destroy();
        for (ItemStack stack : Helpers.iterate(inventory))
        {
            if (!stack.isEmpty())
            {
                Helpers.spawnItem(level, worldPosition, stack);
            }
        }
    }

    @Override
    public void clearContent()
    {
        for (int i = 0; i < inventory.getSlots(); i++)
        {
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking)
    {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return ITieredKineticBlockEntity.super.addToGoggleTooltip(tooltip, isPlayerSneaking, GreateValues.TM[tier], capacity, stress);
    }

    private void markForSync()
    {
        needsClientUpdate = true;
    }

    private void checkForLastTickSync()
    {
        if (needsClientUpdate)
        {
            needsClientUpdate = false;
            notifyUpdate();
        }
    }

    private void updateCachedRecipe()
    {
        assert level != null;
        this.recipe = LoomRecipe.getRecipe(level, inventory.getStackInSlot(SLOT_RECIPE));
        if (recipe == null && progress > 0)
        {
            progress = 0;
            markForSync();
        }
        if (inventory.getStackInSlot(SLOT_OUTPUT).isEmpty())
        {
            lastTexture = null;
            markForSync();
        }
    }
}
