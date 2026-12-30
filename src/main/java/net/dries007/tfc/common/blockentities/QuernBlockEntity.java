/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.blockentities;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import electrolyte.greate.GreateValues;
import electrolyte.greate.content.kinetics.simpleRelays.ITieredKineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.client.TFCSounds;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.blocks.devices.QuernBlock;
import net.dries007.tfc.common.capabilities.Capabilities;
import net.dries007.tfc.common.capabilities.InventoryItemHandler;
import net.dries007.tfc.common.capabilities.PartialItemHandler;
import net.dries007.tfc.common.capabilities.SidedHandler;
import net.dries007.tfc.common.container.ISlotCallback;
import net.dries007.tfc.common.items.TFCItems;
import net.dries007.tfc.common.recipes.QuernRecipe;
import net.dries007.tfc.common.recipes.inventory.ItemStackInventory;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.Helpers;

public class QuernBlockEntity extends KineticBlockEntity implements ITieredKineticBlockEntity, ISlotCallback, Clearable
{
    public static final int SLOT_HANDSTONE = 0;
    public static final int SLOT_INPUT = 1;
    public static final int SLOT_OUTPUT = 2;

    public static final int MANUAL_TICKS = 90;
    public static final float MANUAL_SPEED = Mth.TWO_PI / MANUAL_TICKS; // In radians / tick

    private static final float MANUAL_RECIPE_PER_TICK = 1f; // Exactly 90 ticks at 1/tick
    private static final float NETWORK_RECIPE_PER_SPEED = MANUAL_TICKS / Mth.TWO_PI; // progress / radian

    public static void serverTick(Level level, BlockPos pos, BlockState state, QuernBlockEntity quern)
    {
        final ServerLevel serverLevel = (ServerLevel) level;

        quern.checkForLastTickSync();
        if (quern.needsStateUpdate)
        {
            quern.updateHandstone();
        }

        final boolean wasGrinding = quern.recipeTimer > 0;

        clientTick(level, pos, state, quern);

        if (wasGrinding)
        {
            final ItemStack inputStack = quern.inventory.getStackInSlot(SLOT_INPUT);
            if (!inputStack.isEmpty())
            {
                sendParticle(serverLevel, pos, inputStack, 1);
            }
        }

        if (wasGrinding && quern.recipeTimer <= 0)
        {
            quern.finishGrinding();
            Helpers.playSound(level, pos, SoundEvents.ARMOR_STAND_FALL);

            final ItemStack handstone = quern.inventory.getStackInSlot(SLOT_HANDSTONE);
            final ItemStack undamagedHandstoneStack = handstone.copy();
            Helpers.damageItem(handstone, 1);

            if (!quern.hasHandstone())
            {
                Helpers.playSound(level, pos, SoundEvents.STONE_BREAK);
                Helpers.playSound(level, pos, SoundEvents.ITEM_BREAK);
                sendParticle(serverLevel, pos, undamagedHandstoneStack, 15);
            }
            quern.setAndUpdateSlots(SLOT_HANDSTONE);

            if (quern.isConnectedToNetwork())
            {
                // If possible, immediately restart
                quern.startGrinding();
            }
        }

        if (quern.isConnectedToNetwork() && !quern.isGrinding() && level.getGameTime() % 10 == 0)
        {
            quern.startGrinding();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, QuernBlockEntity quern)
    {
        if (quern.recipeTimer > 0)
        {
            if (quern.getSpeed() != 0)
            {
                quern.previousRotationDirection = Math.signum(quern.getSpeed());
                quern.previousRotationSpeed = quern.getRotationSpeed();
            }
            quern.recipeTimer -= quern.isConnectedToNetwork()
                ? quern.getRotationSpeed() * NETWORK_RECIPE_PER_SPEED
                : MANUAL_RECIPE_PER_TICK;
        }
    }

    private static void sendParticle(ServerLevel level, BlockPos pos, ItemStack item, int count)
    {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, item), pos.getX() + 0.5D, pos.getY() + 0.875D, pos.getZ() + 0.5D, count, Helpers.triangle(level.random) / 2.0D, level.random.nextDouble() / 4.0D, Helpers.triangle(level.random) / 2.0D, 0.15f);
    }

    private final int tier;
    private final InventoryItemHandler inventory;
    private final SidedHandler.Builder<IItemHandler> sidedInventory;

    private float recipeTimer;
    private boolean needsStateUpdate = false;
    private boolean needsClientUpdate = false;
    private float previousRotationDirection = 1;
    private float previousRotationSpeed = MANUAL_SPEED;

    public QuernBlockEntity(BlockPos pos, BlockState state)
    {
        super(TFCBlockEntities.QUERN.get(), pos, state);
        this.tier = ((QuernBlock) state.getBlock()).getTier();

        this.inventory = new InventoryItemHandler(this, 3);
        this.sidedInventory = new SidedHandler.Builder<>(inventory);
        this.recipeTimer = 0;

        if (Helpers.getValueOrDefault(TFCConfig.SERVER.quernEnableAutomation))
        {
            sidedInventory
                .on(new PartialItemHandler(inventory).insert(SLOT_INPUT, SLOT_HANDSTONE), Direction.Plane.HORIZONTAL)
                .on(new PartialItemHandler(inventory).extract(SLOT_OUTPUT), Direction.DOWN);
        }
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level.isClientSide)
        {
            clientTick(level, worldPosition, getBlockState(), this);
        }
        else
        {
            serverTick(level, worldPosition, getBlockState(), this);
        }
    }

    public void updateHandstone()
    {
        assert level != null;
        BlockState state = level.getBlockState(worldPosition);
        BlockState newState = Helpers.setProperty(state, QuernBlock.HAS_HANDSTONE, hasHandstone());
        if (hasHandstone() != state.getValue(QuernBlock.HAS_HANDSTONE))
        {
            level.setBlockAndUpdate(worldPosition, newState);
            if (hasNetwork())
            {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
        }
        needsStateUpdate = false;
    }

    @Override
    public void setAndUpdateSlots(int slot)
    {
        setChanged();
        needsStateUpdate = true;
        markForSync();
    }

    @Override
    public int getSlotStackLimit(int slot)
    {
        return slot == SLOT_HANDSTONE ? 1 : 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack)
    {
        return slot != SLOT_HANDSTONE || Helpers.isItem(stack.getItem(), TFCTags.Items.HANDSTONE);
    }

    @Override
    protected void read(CompoundTag nbt, boolean clientPacket)
    {
        super.read(nbt, clientPacket);
        recipeTimer = nbt.getFloat("recipeTimer");
        inventory.deserializeNBT(nbt.getCompound("inventory"));
        needsStateUpdate = true;
    }

    @Override
    protected void write(CompoundTag nbt, boolean clientPacket)
    {
        super.write(nbt, clientPacket);
        nbt.putFloat("recipeTimer", recipeTimer);
        nbt.put("inventory", inventory.serializeNBT());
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

    public void markForSync()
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

    @Override
    public void clearContent()
    {
        for (int i = 0; i < inventory.getSlots(); i++)
        {
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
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

    /**
     * @return if a recipe is being executed
     */
    public boolean isGrinding()
    {
        return recipeTimer > 0;
    }

    public boolean hasHandstone()
    {
        return !inventory.getStackInSlot(SLOT_HANDSTONE).isEmpty();
    }

    /**
     * Attempts to start grinding. Returns {@code true} if it did.
     */
    public boolean startGrinding()
    {
        assert level != null;
        final ItemStack inputStack = inventory.getStackInSlot(SLOT_INPUT);

        if (!inputStack.isEmpty() && hasHandstone())
        {
            final ItemStackInventory wrapper = new ItemStackInventory(inputStack);
            final QuernRecipe recipe = QuernRecipe.getRecipe(level, wrapper);
            if (recipe != null && recipe.matches(wrapper, level))
            {
                recipeTimer = MANUAL_TICKS;
                level.playSound(null, worldPosition, TFCSounds.QUERN_DRAG.get(), SoundSource.BLOCKS, 1, 1 + ((level.random.nextFloat() - level.random.nextFloat()) / 16));
                markForSync();
                previousRotationDirection = 1;
                previousRotationSpeed = MANUAL_SPEED;
                return true;
            }
        }
        return false;
    }

    public float getRotationSpeed()
    {
        return getSpeed() != 0 ? Mth.abs(getSpeed()) * Mth.PI / 600f : (isGrinding() ? previousRotationSpeed : 0f); // RPM to radians per tick
    }

    public float getRotationAngle(float partialTick)
    {
        assert level != null;
        return isConnectedToNetwork()
            ? (float) ((level.getGameTime() + partialTick) * (double) getSpeed() * Mth.PI / 600f % Mth.TWO_PI)
            : -recipeTimer * previousRotationSpeed * previousRotationDirection;
    }

    public boolean isConnectedToNetwork()
    {
        return getSpeed() != 0 && hasHandstone();
    }

    @Override
    public float calculateStressApplied()
    {
        if (!hasHandstone())
        {
            lastStressApplied = 0;
            return 0;
        }
        return super.calculateStressApplied();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking)
    {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return ITieredKineticBlockEntity.super.addToGoggleTooltip(tooltip, isPlayerSneaking, GreateValues.TM[tier], capacity, stress);
    }

    public void setHandstoneFromOutsideWorld()
    {
        inventory.setStackInSlot(SLOT_HANDSTONE, new ItemStack(TFCItems.HANDSTONE.get()));
    }

    private void finishGrinding()
    {
        assert level != null;
        final ItemStack inputStack = inventory.getStackInSlot(SLOT_INPUT);
        if (!inputStack.isEmpty())
        {
            final ItemStackInventory wrapper = new ItemStackInventory(inputStack);
            final QuernRecipe recipe = QuernRecipe.getRecipe(level, wrapper);
            if (recipe != null && recipe.matches(wrapper, level))
            {
                ItemStack outputStack = recipe.assemble(wrapper, level.registryAccess());
                outputStack = Helpers.mergeInsertStack(inventory, SLOT_OUTPUT, outputStack);
                if (!outputStack.isEmpty() && !level.isClientSide)
                {
                    Helpers.spawnItem(level, worldPosition, outputStack);
                }

                // Shrink the input stack after the recipe is done assembling
                inputStack.shrink(1);
                markForSync();
            }
        }

        recipeTimer = 0f;
    }
}
