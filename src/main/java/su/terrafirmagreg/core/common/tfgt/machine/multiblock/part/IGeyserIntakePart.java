package su.terrafirmagreg.core.common.tfgt.machine.multiblock.part;

import net.minecraft.core.BlockPos;

/**
 * Part through which a Geyser Harvester takes the geyser fluid. The geyser is searched under it and its tier sets
 * the intake rate.
 * <p>
 * Mk1: {@link GeyserInputHatchPartMachine} (also the reserve). Mk2: an intake only hatch.
 */

public interface IGeyserIntakePart {

    int getTier();

    BlockPos getIntakePos();
}
