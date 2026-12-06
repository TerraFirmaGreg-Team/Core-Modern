/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.blockentities;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.capabilities.PartialItemHandler;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.Helpers;

import static net.dries007.tfc.TerraFirmaCraft.*;

public class BowlBlockEntity extends InventoryBlockEntity<ItemStackHandler> {
    public static final int MAX_POWDER = 256;
    public static final Component NAME = Component.translatable(MOD_ID + ".block_entity.bowl");

    public static boolean isValidPowder(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        TagPrefix prefix = ChemicalHelper.getPrefix(stack.getItem());
        return Helpers.isItem(stack, TFCTags.Items.POWDERS)
                || prefix == TagPrefix.dust
                || prefix == TagPrefix.dustImpure
                || prefix == TagPrefix.dustPure
                || prefix == TagPrefix.dustSmall
                || prefix == TagPrefix.dustTiny;
    }

    public BowlBlockEntity(BlockPos pos, BlockState state) {
        this(TFCBlockEntities.BOWL.get(), pos, state);
    }

    public BowlBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, self -> new ItemStackHandler(1) {
            @Override
            public int getSlotLimit(int slot) {
                return MAX_POWDER;
            }

            @Override
            protected int getStackLimit(int slot, ItemStack stack) {
                return MAX_POWDER;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return self.isItemValid(slot, stack);
            }

            @Override
            protected void onContentsChanged(int slot) {
                self.setAndUpdateSlots(slot);
            }
        }, NAME);

        if (TFCConfig.SERVER.powderBowlEnableAutomation.get()) {
            sidedInventory
                    .on(new PartialItemHandler(inventory).insertAll().extractAll(), Direction.Plane.HORIZONTAL)
                    .on(new PartialItemHandler(inventory).insertAll(), Direction.UP)
                    .on(new PartialItemHandler(inventory).extractAll(), Direction.DOWN);
        }
    }

    @Override
    public void setAndUpdateSlots(int slot) {
        markForSync();
    }

    @Override
    public int getSlotStackLimit(int slot) {
        return MAX_POWDER;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (!isValidPowder(stack)) {
            return false;
        }
        ItemStack existing = inventory.getStackInSlot(slot);
        return existing.isEmpty() || ItemStack.isSameItemSameTags(existing, stack);
    }

    @Override
    public void loadAdditional(CompoundTag nbt) {
        int realCount = nbt.contains("powderCount") ? Math.min(MAX_POWDER, nbt.getInt("powderCount")) : -1;

        // Prevent signed byte overflow at 128.
        if (realCount > 0 && nbt.contains("inventory", CompoundTag.TAG_COMPOUND)) {
            CompoundTag invTag = nbt.getCompound("inventory");
            if (invTag.contains("Items", CompoundTag.TAG_LIST)) {
                var itemsList = invTag.getList("Items", CompoundTag.TAG_COMPOUND);
                if (!itemsList.isEmpty()) {
                    itemsList.getCompound(0).putByte("Count", (byte) 1);
                }
            }
        }

        super.loadAdditional(nbt);

        if (realCount > 0) {
            ItemStack stored = inventory.getStackInSlot(0);
            if (!stored.isEmpty()) {
                stored.setCount(realCount);
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        ItemStack stored = inventory.getStackInSlot(0);
        if (!stored.isEmpty()) {
            nbt.putInt("powderCount", stored.getCount());
        }
    }
}
