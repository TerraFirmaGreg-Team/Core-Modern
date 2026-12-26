package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

import lombok.Getter;

import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;

/**
 * Remembers which crucible tier sits in the structure.
 * A recipe requiring a crucible also runs with any higher-tier crucible.
 * A finished recipe can break the crucible use .addData("crucible_break_chance", x) out of 10 000
 */

public class PrecisionFabricatorMachine extends CoilWorkableElectricMultiblockMachine {

    /** Crucible from lowest to highest tier */
    public static final List<Supplier<? extends Block>> CRUCIBLE_TIERS = List.of(
            TFGBlocks.QUARTZ_CRUCIBLE,
            TFGBlocks.COLD_CRUCIBLE);

    public static final String CRUCIBLE_BREAK_CHANCE = "crucible_break_chance";

    @Getter
    private int crucibleTier = -1;

    @Nullable
    private BlockPos cruciblePos = null;

    @SaveField
    private boolean crucibleBreakPending = false;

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
        cruciblePos = null;
        for (var entry : patternStates.get(substructureName).getCache().long2ObjectEntrySet()) {
            int tier = getCrucibleTier(entry.getValue().getBlockState().getBlock());
            if (tier != -1) {
                crucibleTier = tier;
                cruciblePos = BlockPos.of(entry.getLongKey());
                break;
            }
        }
    }

    @Override
    public void invalidateStructure(String name) {
        super.invalidateStructure(name);
        crucibleTier = -1;
        cruciblePos = null;
    }

    @Override
    public boolean beforeWorking(@Nullable GTRecipe recipe) {
        // Called before the inputs are consumed and break without starting the next recipe
        if (crucibleBreakPending) {
            breakCrucible();
            return false;
        }
        // Spatial IO can swap or remove the crucible without GTm noticing so we refuse to start
        // the next attempt and checks CrucibleCondition again with the real tier
        if (refreshCrucible())
            return false;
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

    @Override
    public void afterWorking() {
        super.afterWorking();
        if (isRemote())
            return;
        RecipeLogic logic = getRecipeLogic();
        GTRecipe recipe = logic.getLastRecipe();
        // Be sure that the recipe is finished
        if (recipe == null || logic.getProgress() < logic.getDuration())
            return;
        int chance = recipe.data.getInt(CRUCIBLE_BREAK_CHANCE);
        if (chance > 0 && getLevel().getRandom().nextInt(10000) < chance)
            // At that point the outputs aren't there yet so we wait
            crucibleBreakPending = true;
    }

    @Override
    public void recipeLogicStatusChanged(RecipeLogic.Status oldStatus, RecipeLogic.Status newStatus) {
        super.recipeLogicStatusChanged(oldStatus, newStatus);
        if (crucibleBreakPending && newStatus == RecipeLogic.Status.IDLE)
            breakCrucible();
    }

    /**
     * Reads the block at the crucible position again.
     * @return true if the crucible changed since the structure was formed
     * Used in case the Crucible is removed by Spatial Pylon and the Multiblock doesn't unform
     */

    public boolean refreshCrucible() {
        if (isRemote() || cruciblePos == null)
            return false;
        int tier = getCrucibleTier(getLevel().getBlockState(cruciblePos).getBlock());
        if (tier == crucibleTier)
            return false;
        crucibleTier = tier;
        return true;
    }

    private void breakCrucible() {
        if (isRemote() || cruciblePos == null)
            return;
        if (getCrucibleTier(getLevel().getBlockState(cruciblePos).getBlock()) == -1)
            return;
        crucibleBreakPending = false;
        getLevel().destroyBlock(cruciblePos, false);
    }
}
