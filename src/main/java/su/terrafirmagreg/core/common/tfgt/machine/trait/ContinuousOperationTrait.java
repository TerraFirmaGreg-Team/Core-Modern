package su.terrafirmagreg.core.common.tfgt.machine.trait;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait;
import com.gregtechceu.gtceu.api.machine.trait.feature.IRecipeLogicModifierTrait;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.api.widget.IWidget;
import brachy.modularui.value.sync.BooleanSyncValue;
import brachy.modularui.value.sync.IntSyncValue;
import brachy.modularui.value.sync.PanelSyncManager;
import lombok.Getter;

/**
 * Allow a multiblock scale its parallels with the available inputs and push the player towards passive production.
 * <p>
 * When the machine work it warms up increasing the parallel limit from {@code minRatio * maxParallels}
 * to {@code maxParallels} over {@code warmupTicks}.
 * When it stops, it cools down back to 0 over {@code cooldownTicks}.
 */

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ContinuousOperationTrait extends MachineTrait implements IRecipeLogicModifierTrait {

    @Getter
    private final int maxParallels;
    private final int warmupTicks;
    private final int cooldownTicks;
    private final int idleGraceTicks;
    private final double minRatio;

    @SaveField
    private int warmup = 0;
    @SaveField
    private long lastWorkingTick = 0;

    /**
     * @param maxParallels   parallel limit once fully warmed up
     * @param warmupTicks    working ticks needed to go from 0 % to 100 %
     * @param cooldownTicks  idle ticks needed to go from 100 % back to 0 %
     * @param idleGraceTicks ticks allowed between two recipes before the cool-down starts
     * @param minRatio       fraction of maxParallels allowed at 0 % (min 1)
     */

    public ContinuousOperationTrait(int maxParallels, int warmupTicks, int cooldownTicks, int idleGraceTicks,
            double minRatio) {
        this.maxParallels = Math.max(1, maxParallels);
        this.warmupTicks = Math.max(1, warmupTicks);
        this.cooldownTicks = Math.max(1, cooldownTicks);
        this.idleGraceTicks = Math.max(0, idleGraceTicks);
        this.minRatio = Math.max(0.0, Math.min(1.0, minRatio));
    }

    @Override
    protected List<Class<?>> validMachineClasses() {
        return List.of(WorkableMultiblockMachine.class);
    }

    public WorkableMultiblockMachine getWorkableMachine() {
        return (WorkableMultiblockMachine) getMachine();
    }

    public int getCurrentWarmup() {
        var level = getLevel();
        if (level == null)
            return warmup;
        long cooling = level.getGameTime() - lastWorkingTick - idleGraceTicks;
        if (cooling <= 0)
            return warmup;
        long lost = cooling * warmupTicks / cooldownTicks;
        return (int) Math.max(0, warmup - lost);
    }

    public double getWarmupRatio() {
        return (double) getCurrentWarmup() / warmupTicks;
    }

    public int getParallelLimit() {
        double ratio = minRatio + (1.0 - minRatio) * getWarmupRatio();
        return Math.max(1, (int) Math.floor(maxParallels * ratio));
    }

    // Recipe Logic

    @Override
    public @Nullable GTRecipe modifyRecipe(GTRecipe recipe) {
        int parallels = ParallelLogic.getParallelAmountWithoutEU(getMachine(), recipe, getParallelLimit());
        if (parallels <= 0)
            return null;
        if (parallels == 1)
            return recipe;

        return ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallels))
                .parallels(parallels)
                .build()
                .apply(recipe);
    }

    // Required because GTm recipes don't change their parallel after not being able to run
    @Override
    public void recipeLogicStatusChanged(RecipeLogic.Status oldStatus, RecipeLogic.Status newStatus) {
        if (newStatus == RecipeLogic.Status.IDLE)
            getWorkableMachine().getRecipeLogic().markLastRecipeDirty();
    }

    @Override
    public boolean onWorking() {
        var level = getLevel();
        if (level == null)
            return true;

        var running = getWorkableMachine().getRecipeLogic().getLastUnrolledRecipe();
        if (running != null && !running.tickInputs.isEmpty() && running.parallels > getParallelLimit())
            return false;

        warmup = Math.min(warmupTicks, getCurrentWarmup() + 1);
        lastWorkingTick = level.getGameTime();
        return true;
    }

    // GUI

    public int getCurrentParallels() {
        var logic = getWorkableMachine().getRecipeLogic();
        var lastRecipe = logic.getLastUnrolledRecipe();
        return logic.isWorking() && lastRecipe != null ? lastRecipe.parallels : 0;
    }

    public List<IWidget> createDisplayWidgets(PanelSyncManager syncManager) {
        List<IWidget> widgets = new ArrayList<>();
        var machine = getWorkableMachine();

        BooleanSyncValue isFormed = syncManager.getOrCreateSyncHandler("isFormed", BooleanSyncValue.class,
                () -> new BooleanSyncValue(machine::isFormed));
        IntSyncValue warmupPercent = new IntSyncValue(() -> (int) (getWarmupRatio() * 100));
        IntSyncValue parallels = new IntSyncValue(this::getCurrentParallels);
        IntSyncValue parallelLimit = new IntSyncValue(this::getParallelLimit);

        syncManager.syncValue("continuousWarmup", warmupPercent);
        syncManager.syncValue("continuousParallels", parallels);
        syncManager.syncValue("continuousParallelLimit", parallelLimit);

        widgets.add(Text.dynamic(() -> Component.translatable("tfg.machine.continuous_operation.efficiency",
                Component.literal(warmupPercent.getIntValue() + "%")
                        .withStyle(efficiencyColor(warmupPercent.getIntValue()))))
                .asWidget()
                .tooltip(t -> t.addLine(Component.translatable("tfg.machine.continuous_operation.efficiency.tooltip")))
                .setEnabledIf($ -> isFormed.getBoolValue()));

        widgets.add(Text.dynamic(() -> Component.translatable("tfg.machine.continuous_operation.parallels",
                Component.literal(parallels.getIntValue() + "/" + parallelLimit.getIntValue())
                        .withStyle(ChatFormatting.AQUA)))
                .asWidget()
                .tooltip(t -> t.addLine(Component.translatable("tfg.machine.continuous_operation.parallels.tooltip",
                        maxParallels)))
                .setEnabledIf($ -> isFormed.getBoolValue()));

        return widgets;
    }

    private static ChatFormatting efficiencyColor(int percent) {
        if (percent >= 100)
            return ChatFormatting.GREEN;
        if (percent >= 50)
            return ChatFormatting.YELLOW;
        return ChatFormatting.RED;
    }
}
