package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import java.util.Map;
import java.util.function.Supplier;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.multiblock.error.PatternStringError;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import lombok.Getter;

import su.terrafirmagreg.core.api.pattern.TFGPredicates;
import su.terrafirmagreg.core.common.block.FormedActiveBlock;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.part.BatteryDynamoHatchPartMachine;

/**
 * To upgrade a Large Generator you need to have the same tier for Battery Dynamo Hatch and the Exhaust Casing
 */

public class TFGTieredGeneratorMachine extends WorkableElectricMultiblockMachine {

    private final Map<Integer, ? extends Supplier<? extends Block>> casings;

    @Getter
    private int casingTier = -1;

    public TFGTieredGeneratorMachine(BlockEntityCreationInfo info,
            Map<Integer, ? extends Supplier<? extends Block>> casings) {
        super(info);
        this.casings = casings;
    }

    @Override
    public void formStructure(String substructureName) {
        super.formStructure(substructureName);

        int tier = -1;
        for (var entry : patternStates.get(substructureName).getCache().long2ObjectEntrySet()) {
            int blockTier = TFGPredicates.getCasingTier(casings, entry.getValue().getBlockState().getBlock());
            if (blockTier == -1)
                continue;
            if (tier == -1) {
                tier = blockTier;
            } else if (blockTier != tier) {
                failFormation(substructureName,
                        Component.translatable("tfg.multiblock.pattern.error.mixed_casing_tiers"));
                return;
            }
        }

        for (MultiblockPartMachine part : getParts()) {
            if (part instanceof BatteryDynamoHatchPartMachine hatch && hatch.getTier() != tier) {
                failFormation(substructureName,
                        Component.translatable("tfg.multiblock.pattern.error.battery_dynamo_tier",
                                GTValues.VNF[tier]));
                return;
            }
        }

        casingTier = tier;
        updateFormedBlocks(true);
    }

    @Override
    public void invalidateStructure(String name) {
        updateFormedBlocks(false);
        super.invalidateStructure(name);
        casingTier = -1;
    }

    private void failFormation(String substructureName, Component error) {
        patternStates.get(substructureName).setError(new PatternStringError(error));
        invalidateStructure(substructureName);
    }

    public static ModifierFunction recipeModifier(@NotNull MetaMachine machine, @NotNull GTRecipe recipe) {
        if (!(machine instanceof TFGTieredGeneratorMachine generator)) {
            return RecipeModifier.nullWrongType(TFGTieredGeneratorMachine.class, machine);
        }
        long eut = recipe.getOutputEUt().getTotalEU();
        if (eut <= 0)
            return ModifierFunction.NULL;

        var dynamo = generator.getEnergyContainer();
        long maxOutput = dynamo.getOutputVoltage() * dynamo.getOutputAmperage();
        int maxParallel = (int) Math.max(1, Math.min(Integer.MAX_VALUE, maxOutput / eut));
        int parallels = ParallelLogic.getParallelAmountFast(generator, recipe, maxParallel);
        if (parallels <= 1)
            return ModifierFunction.IDENTITY;

        return ModifierFunction.builder()
                .inputModifier(ContentModifier.multiplier(parallels))
                .outputModifier(ContentModifier.multiplier(parallels))
                .eutMultiplier(parallels)
                .parallels(parallels)
                .build();
    }

    public static ModifierFunction batchModifier(@NotNull MetaMachine machine, @NotNull GTRecipe recipe) {
        if (recipe.duration <= 0 || recipe.duration >= 20)
            return ModifierFunction.IDENTITY;

        int batch = (20 + recipe.duration - 1) / recipe.duration;
        batch = ParallelLogic.getParallelAmountWithoutEU(machine, recipe, batch);
        if (batch <= 1)
            return ModifierFunction.IDENTITY;

        return ModifierFunction.builder()
                .inputModifier(ContentModifier.multiplier(batch))
                .outputModifier(ContentModifier.multiplier(batch))
                .durationMultiplier(batch)
                .batchParallels(batch)
                .build();
    }

    private void updateFormedBlocks(boolean formed) {
        if (isRemote() || activeBlocks == null)
            return;
        for (long pos : activeBlocks) {
            BlockPos blockPos = BlockPos.of(pos);
            BlockState state = getLevel().getBlockState(blockPos);
            if (state.hasProperty(FormedActiveBlock.FORMED) && state.getValue(FormedActiveBlock.FORMED) != formed) {
                getLevel().setBlock(blockPos, state.setValue(FormedActiveBlock.FORMED, formed),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }
}
