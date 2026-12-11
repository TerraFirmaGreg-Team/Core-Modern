package su.terrafirmagreg.core.common.container;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.capabilities.Capabilities;
import net.dries007.tfc.common.container.BlockEntityContainer;
import net.dries007.tfc.common.container.ButtonHandlerContainer;
import net.dries007.tfc.common.container.CallbackSlot;
import net.dries007.tfc.util.Helpers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import su.terrafirmagreg.core.common.blockentity.appliances.CeramicPotBlockEntity;
import su.terrafirmagreg.core.common.blockentity.appliances.CookingApplianceBlockEntity;
import su.terrafirmagreg.core.common.data.TFGContainers;
import su.terrafirmagreg.core.common.data.TFGTags;

public class CeramicPotContainer extends BlockEntityContainer<CeramicPotBlockEntity> implements ButtonHandlerContainer {
    public static final int BUTTON_FLUID_INPUT_START = 0;
    public static final int BUTTON_FLUID_OUTPUT_START = 10;
    public static final int INPUT_SLOT_X = 56;
    public static final int INPUT_SLOT_Y = 33;
    public static final int FUEL_SLOT_X = 5;
    public static final int FUEL_SLOT_Y = 80;

    public static CeramicPotContainer create(CeramicPotBlockEntity appliance, Inventory inventory, int windowId) {
        return new CeramicPotContainer(appliance, windowId).init(inventory, 35, 12);
    }

    private CeramicPotContainer(CeramicPotBlockEntity appliance, int windowId) {
        super(TFGContainers.CERAMIC_POT.get(), windowId, appliance);
        addDataSlots(appliance.getSyncableData());
    }

    @Override
    public void onButtonPress(int buttonId, @Nullable CompoundTag extraNbt) {
        if (player == null || getCarried().isEmpty())
            return;
        if (buttonId >= BUTTON_FLUID_INPUT_START && buttonId < BUTTON_FLUID_INPUT_START + blockEntity.getFluidInputCount()) {
            CookingApplianceBlockEntity.interactFluid(getCarried(), blockEntity, player, buttonId - BUTTON_FLUID_INPUT_START, false, this::setCarried);
        } else if (buttonId >= BUTTON_FLUID_OUTPUT_START && buttonId < BUTTON_FLUID_OUTPUT_START + blockEntity.getFluidOutputCount()) {
            CookingApplianceBlockEntity.interactFluid(getCarried(), blockEntity, player, buttonId - BUTTON_FLUID_OUTPUT_START, true, this::setCarried);
        }
    }

    @Override
    protected boolean moveStack(@NotNull ItemStack stack, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return false;
        }

        switch (typeOf(slotIndex)) {
            case MAIN_INVENTORY, HOTBAR -> {
                if (blockEntity.isFirepit() && Helpers.isItem(stack, TFCTags.Items.FIREPIT_FUEL)) {
                    int fuelStart = containerSlots - 4;
                    return !moveItemStackTo(stack, fuelStart, containerSlots, false);
                }
                int inputs = blockEntity.getItemInputCount();
                if (stack.is(TFGTags.Items.APPLIANCE_CATALYSTS)) {
                    return !moveItemStackTo(stack, inputs, inputs + 1, false);
                }
                if (stack.is(TFGTags.Items.APPLIANCE_TOOLS)) {
                    return !moveItemStackTo(stack, inputs + 1, inputs + 2, false);
                }
                return !moveItemStackTo(stack, 0, inputs, false);
            }
            case CONTAINER -> {
                return !moveItemStackTo(stack, containerSlots, slots.size(), false);
            }
        }
        return false;
    }

    @Override
    protected void addContainerSlots() {
        blockEntity.getCapability(Capabilities.ITEM).ifPresent(handler -> {
            // Input Items
            for (int i = 0; i < blockEntity.getItemInputCount(); i++) {
                addSlot(new CallbackSlot(blockEntity, handler, i, INPUT_SLOT_X + i % 2 * 18, INPUT_SLOT_Y + i / 2 * 18));
            }
            // Catalyst
            int catalystX = INPUT_SLOT_X + (18 * 3) + 14;
            int catalystY = INPUT_SLOT_Y + 29;
            addSlot(new CallbackSlot(blockEntity, handler, blockEntity.getCatalystSlot(), catalystX, catalystY));
            // Tool
            addSlot(new CallbackSlot(blockEntity, handler, blockEntity.getToolSlot(), catalystX, catalystY + 18));
            // Output Items
            int outputX = catalystX + 32;
            int outputY = INPUT_SLOT_Y + 2;
            for (int i = 0; i < blockEntity.getItemOutputCount(); i++) {
                addSlot(new CallbackSlot(blockEntity, handler, blockEntity.getItemOutputStartSlot() + i, outputX + i * 18, outputY));
            }
        });
        // Fuel
        if (blockEntity.isFirepit()) {
            for (int i = 0; i < 4; i++) {
                addSlot(new CallbackSlot(blockEntity.getFuelCallback(), blockEntity.getFuelInventory(), i, FUEL_SLOT_X, FUEL_SLOT_Y - 18 * i));
            }
        }
    }

    public @NotNull CeramicPotBlockEntity getBlockEntity() {
        return blockEntity;
    }
}
