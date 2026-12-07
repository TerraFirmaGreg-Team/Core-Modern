package su.terrafirmagreg.core.common.item;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

import su.terrafirmagreg.core.common.block.appliances.CeramicPotBlock;
import su.terrafirmagreg.core.common.blockentity.appliances.CeramicPotBlockEntity;

public class CeramicPotBlockItem extends CookingApplianceBlockItem {

    public CeramicPotBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new CookingApplianceItemStackFluidHandler(stack,
                CeramicPotBlockEntity.FLUID_INPUT_COUNT,
                CeramicPotBlockEntity.FLUID_OUTPUT_COUNT,
                CeramicPotBlockEntity.FLUID_INPUT_CAPACITY,
                CeramicPotBlockEntity.FLUID_OUTPUT_CAPACITY);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        InteractionResult result = CeramicPotBlock.tryPlaceInFirepit(context);
        return result == InteractionResult.PASS ? super.useOn(context) : result;
    }
}
