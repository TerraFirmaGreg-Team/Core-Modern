package su.terrafirmagreg.core.common.tfgt.machine.multiblock.part;

import javax.annotation.ParametersAreNonnullByDefault;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;

/**
 * Intake of the Geyser Harvester Mk2, the geyser is searched under it and its tier sets the intake rate
 * (same as {@link GeyserInputHatchPartMachine#getIntakeForTier(int)}).
 * <p>
 * But it stores nothing as the reserve of the Mk2 is within the tank substructure.
 */

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class GeyserIntakeHatchPartMachine extends TieredPartMachine implements IGeyserIntakePart {

    public GeyserIntakeHatchPartMachine(BlockEntityCreationInfo info, int tier) {
        super(info, tier);
    }

    @Override
    public BlockPos getIntakePos() {
        return getBlockPos();
    }

    @Override
    public boolean canShared(MultiblockControllerMachine controller, String substructureName) {
        return false;
    }
}
