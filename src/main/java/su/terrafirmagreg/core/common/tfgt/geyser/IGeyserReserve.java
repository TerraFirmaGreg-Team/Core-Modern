package su.terrafirmagreg.core.common.tfgt.geyser;

import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * Protected reserve of a Geyser Harvester: the geyser fluid and the degraded fluid share the capacity given by
 * the harvester (GeyserHarvesterMachine#getReserveCapacity()).
 * <p>
 * Mk1: the two slots of the Geyser Input Hatch. Mk2: the tank substructure owned by the controller.
 * <p>
 * Only the GeyserTrait inserts, so it is the one enforcing the shared capacity. Only the recipes drain it.
 */

public interface IGeyserReserve {

    long getGeyserFluidAmount();

    long getDegradedFluidAmount();

    default long getStoredAmount() {
        return getGeyserFluidAmount() + getDegradedFluidAmount();
    }

    /**
     * @return amount that fits (simulate) or entered (execute)
     */

    long fillGeyserFluid(Fluid fluid, long amount, FluidAction action);

    /**
     * Turns up to amount of geyser fluid into degraded fluid.
     * @return amount converted
     */

    long degrade(Fluid degradedFluid, long amount);
}
