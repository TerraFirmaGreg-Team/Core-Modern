package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

import lombok.Getter;

import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;

/**
 * Remembers which crucible tier sits in the structure.
 * A recipe requiring a crucible also runs with any higher-tier crucible.
 */

public class PrecisionFabricatorMachine extends CoilWorkableElectricMultiblockMachine {

    /** Crucible from lowest to highest tier */
    public static final List<Supplier<? extends Block>> CRUCIBLE_TIERS = List.of(
            TFGBlocks.QUARTZ_CRUCIBLE,
            TFGBlocks.COLD_CRUCIBLE);

    @Getter
    private int crucibleTier = -1;

    @SyncToClient
    @Getter
    private int renderProgress = 0;

    public PrecisionFabricatorMachine(BlockEntityCreationInfo info) {
        super(info);
    }

    public static int getCrucibleTier(@Nullable Block block) {
        if (block == null)
            return -1;
        for (int i = 0; i < CRUCIBLE_TIERS.size(); i++) {
            if (CRUCIBLE_TIERS.get(i).get() == block)
                return i;
        }
        return -1;
    }

    public static Block[] getCrucibleBlocks() {
        return CRUCIBLE_TIERS.stream().map(Supplier::get).toArray(Block[]::new);
    }

    public static Component getCrucibleName(int tier) {
        if (tier < 0 || tier >= CRUCIBLE_TIERS.size())
            return Component.translatable("tfg.multiblock.precision_fabricator.crucible.none");
        return CRUCIBLE_TIERS.get(tier).get().getName();
    }

    @Override
    public void formStructure(String substructureName) {
        super.formStructure(substructureName);

        crucibleTier = -1;
        for (var entry : patternStates.get(substructureName).getCache().long2ObjectEntrySet()) {
            int tier = getCrucibleTier(entry.getValue().getBlockState().getBlock());
            if (tier != -1) {
                crucibleTier = tier;
                break;
            }
        }
    }

    @Override
    public void invalidateStructure(String name) {
        super.invalidateStructure(name);
        crucibleTier = -1;
    }

    @Override
    public boolean beforeWorking(@Nullable GTRecipe recipe) {
        if (!super.beforeWorking(recipe))
            return false;
        renderProgress = 0;
        getSyncDataHolder().markClientSyncFieldDirty("renderProgress");
        return true;
    }

    @Override
    public boolean onWorking() {
        if (!super.onWorking())
            return false;
        renderProgress = getRecipeLogic().getProgress() + 1;
        getSyncDataHolder().markClientSyncFieldDirty("renderProgress");
        return true;
    }
}
