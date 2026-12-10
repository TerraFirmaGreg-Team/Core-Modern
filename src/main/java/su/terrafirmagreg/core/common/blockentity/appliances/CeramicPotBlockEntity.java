package su.terrafirmagreg.core.common.blockentity.appliances;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.blockentities.AbstractFirepitBlockEntity;
import net.dries007.tfc.common.blockentities.BellowsBlockEntity;
import net.dries007.tfc.common.capabilities.heat.HeatCapability;
import net.dries007.tfc.common.container.ISlotCallback;
import net.dries007.tfc.common.items.Powder;
import net.dries007.tfc.common.items.TFCItems;
import net.dries007.tfc.util.Fuel;
import net.dries007.tfc.util.Helpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

import lombok.Getter;

import su.terrafirmagreg.core.common.block.appliances.CeramicPotBlock;
import su.terrafirmagreg.core.common.container.CeramicPotContainer;
import su.terrafirmagreg.core.common.data.TFGRecipeTypes;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;
import su.terrafirmagreg.core.common.recipe.CookingApplianceRecipe;

public class CeramicPotBlockEntity extends CookingApplianceBlockEntity {
    public static final int SLOT_FUEL_CONSUME = 0;
    public static final int SLOT_FUEL_INPUT = 3;
    public static final int FLUID_INPUT_CAPACITY = 2000;
    public static final int FLUID_OUTPUT_CAPACITY = 4000;
    public static final int FLUID_INPUT_COUNT = 2;
    public static final int FLUID_OUTPUT_COUNT = 2;
    public static final int ITEM_INPUT_COUNT = 6;
    public static final int ITEM_OUTPUT_COUNT = 2;

    private boolean needsSlotUpdate;

    @Getter
    private final ISlotCallback fuelCallback = new ISlotCallback() {
        @Override
        public int getSlotStackLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == SLOT_FUEL_INPUT && Fuel.get(stack) != null && Helpers.isItem(stack.getItem(), TFCTags.Items.FIREPIT_FUEL);
        }

        @Override
        public void setAndUpdateSlots(int slot) {
            cascadeFuelSlots();
            setChanged();
        }

        @Override
        public void onSlotTake(@NotNull Player player, int slot, @NotNull ItemStack stack) {
            cascadeFuelSlots();
            setChanged();
        }
    };

    private final ItemStackHandler fuel = new ItemStackHandler(4) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == SLOT_FUEL_INPUT && Fuel.get(stack) != null && Helpers.isItem(stack.getItem(), TFCTags.Items.FIREPIT_FUEL);
        }

        @Override
        protected void onContentsChanged(int slot) {
            needsSlotUpdate = true;
            markForSync();
            setChanged();
        }
    };

    @Getter
    private int burnTicks;
    @Getter
    private int airTicks;
    private int lastMaxBurnTicks = 1500;
    @Getter
    private float burnTemperature;
    @Getter
    private int ash;

    public CeramicPotBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, Component.translatable("tfg.block_entity.ceramic_pot"));
        airTicks = 0;
    }

    public boolean isFirepit() {
        return getBlockState().hasProperty(CeramicPotBlock.FIREPIT) && getBlockState().getValue(CeramicPotBlock.FIREPIT);
    }

    public IItemHandlerModifiable getFuelInventory() {
        return fuel;
    }

    public void setAsh(int ash) {
        this.ash = ash;
        markForSync();
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == HeatCapability.BLOCK_CAPABILITY && isFirepit()) {
            return LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public int getItemInputCount() {
        return ITEM_INPUT_COUNT;
    }

    @Override
    public int getFluidInputCount() {
        return FLUID_INPUT_COUNT;
    }

    @Override
    public int getItemOutputCount() {
        return ITEM_OUTPUT_COUNT;
    }

    @Override
    public int getFluidOutputCount() {
        return FLUID_OUTPUT_COUNT;
    }

    @Override
    public int getFluidInputCapacity() {
        return FLUID_INPUT_CAPACITY;
    }

    @Override
    public int getFluidOutputCapacity() {
        return FLUID_OUTPUT_CAPACITY;
    }

    @Override
    public boolean supportsAttachments() {
        return false;
    }

    @Override
    public RecipeType<? extends CookingApplianceRecipe> getRecipeType() {
        return TFGRecipeTypes.CERAMIC_POT.get();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, @NotNull Inventory inventory, @NotNull Player player) {
        return CeramicPotContainer.create(this, inventory, id);
    }

    @Override
    public void setTemperature(float value) {
        if (!isFirepit())
            super.setTemperature(value);
    }

    @Override
    public void setTemperatureIfWarmer(float value) {
        if (!isFirepit())
            super.setTemperatureIfWarmer(value);
    }

    public void copyFirepit(CompoundTag data) {
        burnTicks = data.getInt("burnTicks");
        airTicks = data.getInt("airTicks");
        burnTemperature = data.getFloat("burnTemperature");
        lastMaxBurnTicks = data.getInt("lastMaxBurnTicks");
        if (lastMaxBurnTicks <= 0)
            lastMaxBurnTicks = 1500;
        temperature = data.getFloat("temperature");
        targetTemperature = burnTemperature;
        ash = data.getInt("ash");
        cascadeFuelSlots();
        markForSync();
        setChanged();
    }

    public void cascadeFuelSlots() {
        int lowestOpenSlot = SLOT_FUEL_CONSUME;
        for (int i = SLOT_FUEL_CONSUME; i <= SLOT_FUEL_INPUT; i++) {
            ItemStack stack = fuel.getStackInSlot(i);
            if (!stack.isEmpty()) {
                if (i > lowestOpenSlot) {
                    fuel.setStackInSlot(lowestOpenSlot, stack.copy());
                    fuel.setStackInSlot(i, ItemStack.EMPTY);
                }
                lowestOpenSlot++;
            }
        }
        markForSync();
        setChanged();
        needsSlotUpdate = false;
    }

    public AbstractFirepitBlockEntity.BurnStage getBurnStage(int slot) {
        if (burnTemperature < 1f || temperature < 1f) {
            return slot < 2 ? AbstractFirepitBlockEntity.BurnStage.COLD : AbstractFirepitBlockEntity.BurnStage.FRESH;
        }

        final float pctFromFirepitTemp = Math.min(1f, temperature / burnTemperature);
        if (pctFromFirepitTemp < 0.1f) {
            return slot < 2 ? AbstractFirepitBlockEntity.BurnStage.COLD : AbstractFirepitBlockEntity.BurnStage.FRESH;
        }

        float lastMax = this.lastMaxBurnTicks < 1f ? 1500f : this.lastMaxBurnTicks;
        final float pctFromBurnTicks = Math.min(1f, (float) burnTicks / lastMax);
        if (slot == SLOT_FUEL_CONSUME) {
            return AbstractFirepitBlockEntity.BurnStage.HEAT_STAGES[Math.round(pctFromFirepitTemp * 3)];
        }
        if (slot == 1) {
            return AbstractFirepitBlockEntity.BurnStage.HEAT_STAGES[Math.round(2 * pctFromFirepitTemp + pctFromBurnTicks)];
        }
        if (slot == 2) {
            return AbstractFirepitBlockEntity.BurnStage.HEAT_STAGES[Math.round(pctFromFirepitTemp + 2 * pctFromBurnTicks)];
        }
        if (slot == SLOT_FUEL_INPUT) {
            return AbstractFirepitBlockEntity.BurnStage.HEAT_STAGES[Math.round(3 * pctFromBurnTicks)];
        }

        return AbstractFirepitBlockEntity.BurnStage.FRESH;
    }

    protected boolean canConsumeFuel() {
        return !fuel.getStackInSlot(SLOT_FUEL_CONSUME).isEmpty() && EnvironmentSystem.hasOxygen(level, worldPosition);
    }

    protected boolean consumeFuel() {
        final ItemStack fuelStack = fuel.getStackInSlot(SLOT_FUEL_CONSUME);
        if (!fuelStack.isEmpty() && EnvironmentSystem.hasOxygen(level, worldPosition)) {
            fuel.setStackInSlot(SLOT_FUEL_CONSUME, ItemStack.EMPTY);
            needsSlotUpdate = true;
            Fuel fuelData = Fuel.get(fuelStack);
            if (fuelData != null) {
                burnTicks += fuelData.getDuration();
                lastMaxBurnTicks = fuelData.getDuration();
                burnTemperature = fuelData.getTemperature();
            }
            if (level != null && level.random.nextFloat() < 0.5f) {
                ash = Math.min(8, ash + 1);
            }
            cascadeFuelSlots();
            markForSync();
            setChanged();
        }
        return burnTicks > 0;
    }

    public void extinguish(BlockState state) {
        if (level != null && state.getValue(CeramicPotBlock.LIT)) {
            Helpers.playSound(level, worldPosition, SoundEvents.FIRE_EXTINGUISH);
            level.setBlockAndUpdate(worldPosition, state.setValue(CeramicPotBlock.LIT, false));
            burnTicks = 0;
            airTicks = 0;
            burnTemperature = 0;
            targetTemperature = 0;
            markForSync();
            setChanged();
        }
    }

    public boolean light() {
        if (!isFirepit() || level == null) {
            return false;
        }
        BlockState state = getBlockState();
        if (state.getValue(CeramicPotBlock.LIT)) {
            return true;
        }
        if (burnTicks <= 0 && !canConsumeFuel()) {
            return false;
        }
        if (!level.isClientSide) {
            if (burnTicks <= 0 && !consumeFuel()) {
                return false;
            }
            level.setBlockAndUpdate(worldPosition, state.setValue(CeramicPotBlock.LIT, true));
            markForSync();
            setChanged();
        }
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CeramicPotBlockEntity pot) {
        if (pot.isFirepit()) {
            boolean isRaining = level.isRainingAt(pos);
            if (state.getValue(CeramicPotBlock.LIT)) {
                if (pot.burnTicks > 0) {
                    pot.burnTicks -= pot.airTicks > 0 || isRaining ? 2 : 1;
                    if (pot.burnTicks <= 0) {
                        pot.markForSync();
                    }
                }
                if (pot.burnTicks <= 0 && !pot.consumeFuel()) {
                    pot.extinguish(state);
                    state = level.getBlockState(pos);
                }
            } else if (pot.burnTemperature > 0) {
                pot.burnTicks = 0;
                pot.burnTemperature = 0;
                pot.targetTemperature = 0;
                pot.markForSync();
            }

            if (pot.airTicks > 0) {
                pot.airTicks--;
                if (pot.airTicks <= 0) {
                    pot.markForSync();
                }
            }

            if (pot.temperature > 0 || (state.getValue(CeramicPotBlock.LIT) && pot.burnTemperature > 0)) {
                pot.targetTemperature = state.getValue(CeramicPotBlock.LIT)
                        ? HeatCapability.targetDeviceTemp(pot.burnTemperature, pot.airTicks, isRaining)
                        : 0;
                pot.temperature = HeatCapability.adjustDeviceTemp(pot.temperature, state.getValue(CeramicPotBlock.LIT) ? pot.burnTemperature : 0, pot.airTicks, isRaining);
                pot.markForSync();
            }

            pot.targetTemperatureStabilityTicks = TARGET_TEMPERATURE_STABILITY_TICKS;
            if (pot.needsSlotUpdate) {
                pot.cascadeFuelSlots();
            }
            pot.setChanged();

            float savedTemp = pot.temperature;
            float savedTarget = pot.targetTemperature;
            CookingApplianceBlockEntity.serverTick(level, pos, state, pot);
            pot.temperature = savedTemp;
            pot.targetTemperature = savedTarget;
            return;
        }

        CookingApplianceBlockEntity.serverTick(level, pos, state, pot);
    }

    public void dropFirepitContents() {
        if (level == null || level.isClientSide || !isFirepit()) {
            return;
        }
        for (int i = 0; i < fuel.getSlots(); i++) {
            ItemStack stack = fuel.extractItem(i, 64, false);
            if (!stack.isEmpty())
                Helpers.spawnItem(level, worldPosition, stack);
        }
        if (ash > 0) {
            Helpers.spawnItem(level, worldPosition, new ItemStack(TFCItems.POWDERS.get(Powder.WOOD_ASH).get(), ash));
            ash = 0;
        }
    }

    public void intakeAir(int amount) {
        if (!isFirepit()) {
            return;
        }
        airTicks = Math.min(BellowsBlockEntity.MAX_DEVICE_AIR_TICKS, airTicks + amount);
        markForSync();
        setChanged();
    }

    @Override
    public void loadAdditional(CompoundTag nbt) {
        super.loadAdditional(nbt);
        if (nbt.contains("firepitFuel")) {
            fuel.deserializeNBT(nbt.getCompound("firepitFuel"));
        }
        burnTicks = nbt.getInt("firepitBurnTicks");
        airTicks = nbt.getInt("firepitAirTicks");
        lastMaxBurnTicks = nbt.contains("firepitLastMaxBurnTicks") ? nbt.getInt("firepitLastMaxBurnTicks") : 1500;
        burnTemperature = nbt.getFloat("firepitBurnTemperature");
        ash = nbt.getInt("firepitAsh");
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        nbt.put("firepitFuel", fuel.serializeNBT());
        nbt.putInt("firepitBurnTicks", burnTicks);
        nbt.putInt("firepitAirTicks", airTicks);
        nbt.putInt("firepitLastMaxBurnTicks", lastMaxBurnTicks);
        nbt.putFloat("firepitBurnTemperature", burnTemperature);
        nbt.putInt("firepitAsh", ash);
    }
}
