package su.terrafirmagreg.core.common.tfgt.machine.multiblock.part;

import javax.annotation.ParametersAreNonnullByDefault;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;

import net.minecraft.core.BlockPos;
import net.minecraftforge.fluids.FluidType;

import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.data.tfgt.TFGMachines;

/**
 * Single high capacity fluid hatch that only accepts the fluids in {@link TFGTags.Fluids#STEAM_HATCH_FLUIDS}
 * Used by every multiblocks handling Steam
 */
@ParametersAreNonnullByDefault
public class SteamFluidHatchPartMachine extends FluidHatchPartMachine {

    public static final int BASE_CAPACITY = 64 * FluidType.BUCKET_VOLUME;

    public SteamFluidHatchPartMachine(BlockEntityCreationInfo info, int tier, IO io) {
        super(info, tier, io, new NotifiableFluidTank(1, getCapacityForTier(tier), io)
                .setFilter(stack -> stack.getFluid().builtInRegistryHolder().is(TFGTags.Fluids.STEAM_HATCH_FLUIDS)));
    }

    public static int getCapacityForTier(int tier) {
        return BASE_CAPACITY * (1 << Math.min(8, tier));
    }

    @Override
    public boolean swapIO() {
        var definitions = io == IO.IN ? TFGMachines.STEAM_FLUID_EXPORT_HATCH : TFGMachines.STEAM_FLUID_IMPORT_HATCH;
        var newDefinition = definitions[getTier()];
        if (newDefinition == null)
            return false;

        var level = getLevel();
        BlockPos pos = getBlockPos();
        level.setBlockAndUpdate(pos, newDefinition.getBlock().defaultBlockState());

        if (level.getBlockEntity(pos) instanceof SteamFluidHatchPartMachine newMachine) {
            newMachine.setFrontFacing(getFrontFacing());
            newMachine.setUpwardsFacing(getUpwardsFacing());
            newMachine.setPaintingColor(getPaintingColor());
            for (int i = 0; i < tank.getTanks(); i++) {
                newMachine.tank.setFluidInTank(i, tank.getFluidInTank(i));
            }
        }
        return true;
    }
}
