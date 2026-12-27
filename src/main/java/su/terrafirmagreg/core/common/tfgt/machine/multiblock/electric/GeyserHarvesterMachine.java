package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import static com.gregtechceu.gtceu.api.GTValues.IV;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.utils.FormattingUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.api.widget.IWidget;
import brachy.modularui.value.sync.IntSyncValue;
import brachy.modularui.value.sync.LongSyncValue;
import brachy.modularui.value.sync.PanelSyncManager;
import lombok.Getter;

import su.terrafirmagreg.core.common.tfgt.geyser.GeyserEruptionSize;
import su.terrafirmagreg.core.common.tfgt.geyser.GeyserPhase;
import su.terrafirmagreg.core.common.tfgt.geyser.GeyserType;
import su.terrafirmagreg.core.common.tfgt.geyser.IGeyserReserve;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.part.GeyserInputHatchPartMachine;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.part.IGeyserIntakePart;
import su.terrafirmagreg.core.common.tfgt.machine.trait.GeyserTrait;

/**
 * Geyser Harvester placed on top of a geyser - can detect in a range specified
 * {@link GeyserTrait#DETECTION_RADIUS} and {@link GeyserTrait#DETECTION_INTERVAL}.
 * <p>
 * The geyser fills the protected reserve (Geyser Input Hatch) through the {@link GeyserTrait} and the recipes
 * of this machine are the only way to empty it. The geothermal_silica_brine goes to the normal output hatches.
 * <p>
 * This class is for the Mk1. The Mk2 extend it and override the hooks
 * <p>- capacity: {@link #getMaxGeyserHatchTier()}, {@link #getReserveCapacity()}, {@link #getIntakeRate()}
 * <p>- storage: {@link #getReserve()}
 * (Mk1: the Geyser Input Hatch, Mk2: a reserve owned by the controller and sized by its tank substructure)
 * <p>
 * Only the main structure is handled here, the Mk2 handles its tank substructure itself.
 */

public class GeyserHarvesterMachine extends WorkableElectricMultiblockMachine {

    @Getter
    private final GeyserTrait geyser;

    @Getter
    @Nullable
    private IGeyserIntakePart geyserPart = null;
    private final List<NotifiableFluidTank> outputTanks = new ArrayList<>();

    public GeyserHarvesterMachine(BlockEntityCreationInfo info) {
        super(info);
        this.geyser = attachTrait(new GeyserTrait());
    }

    @Override
    public void formStructure(@NotNull String substructureName) {
        super.formStructure(substructureName);
        if (!DEFAULT_STRUCTURE.equals(substructureName))
            return;
        geyserPart = null;
        outputTanks.clear();

        for (MultiblockPartMachine part : getParts()) {
            if (part instanceof IGeyserIntakePart intake) {
                geyserPart = intake;
                continue;
            }
            for (var handlerList : part.getRecipeHandlers()) {
                if (!handlerList.getHandlerIO().support(IO.OUT))
                    continue;
                for (var handler : handlerList.getCapability(FluidRecipeCapability.CAP)) {
                    if (handler instanceof NotifiableFluidTank tank)
                        outputTanks.add(tank);
                }
            }
        }

        geyser.start();
    }

    @Override
    public void invalidateStructure(String name) {
        super.invalidateStructure(name);
        if (DEFAULT_STRUCTURE.equals(name))
            stopGeyser();
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        stopGeyser();
    }

    private void stopGeyser() {
        geyser.stop();
        geyserPart = null;
        outputTanks.clear();
    }

    /*
     * Capacity hooks for Mk2
     */

    /**
     * Highest Geyser Input Hatch tier this harvester can use, a better hatch works at this tier.
     */

    public int getMaxGeyserHatchTier() {
        return IV;
    }

    public int getEffectiveHatchTier() {
        return geyserPart == null ? 0 : Math.min(geyserPart.getTier(), getMaxGeyserHatchTier());
    }

    /**
     * Total room for geyser fluid + degraded fluid.
     */

    public long getReserveCapacity() {
        return getReserve() == null ? 0 : GeyserInputHatchPartMachine.getCapacityForTier(getEffectiveHatchTier());
    }

    /**
     * Most mB the reserve can take in one tick.
     */

    public int getIntakeRate() {
        return geyserPart == null ? 0 : GeyserInputHatchPartMachine.getIntakeForTier(getEffectiveHatchTier());
    }

    /*
     * Storage hook for Mk2
     */

    /**
     * Where the geyser fluid and the degraded fluid are stored. For the Mk1 we use the Geyser Input Hatch.
     */

    @Nullable
    public IGeyserReserve getReserve() {
        return geyserPart instanceof GeyserInputHatchPartMachine hatch ? hatch : null;
    }

    public long getStoredGeyserFluid() {
        var reserve = getReserve();
        return reserve == null ? 0 : reserve.getGeyserFluidAmount();
    }

    public long getStoredDegradedFluid() {
        var reserve = getReserve();
        return reserve == null ? 0 : reserve.getDegradedFluidAmount();
    }

    /**
     * @return geyser fluid + degraded fluid, both share {@link #getReserveCapacity()}
     */

    public long getStoredAmount() {
        var reserve = getReserve();
        return reserve == null ? 0 : reserve.getStoredAmount();
    }

    /**
     * Pushes the geothermal_silica_brine into the output hatches.
     * @return amount that fits (simulate) or was inserted (execute)
     */
    public int fillCoProduct(FluidStack stack, FluidAction action) {
        int remaining = stack.getAmount();
        for (NotifiableFluidTank tank : outputTanks) {
            if (remaining <= 0)
                break;
            remaining -= tank.fillInternal(new FluidStack(stack, remaining), action);
        }
        return stack.getAmount() - remaining;
    }

    /*
     * GUI
     */

    @Override
    public List<IWidget> getWidgetsForDisplay(PanelSyncManager syncManager) {
        List<IWidget> widgets = super.getWidgetsForDisplay(syncManager);

        IntSyncValue typeSync = new IntSyncValue(geyser::getGeyserTypeOrdinal);
        IntSyncValue phaseSync = new IntSyncValue(geyser::getPhaseOrdinal);
        IntSyncValue eruptionSizeSync = new IntSyncValue(geyser::getEruptionSizeOrdinal);
        IntSyncValue seasonSync = new IntSyncValue(geyser::getSeasonPercent);
        LongSyncValue reserveSync = new LongSyncValue(this::getStoredGeyserFluid);
        LongSyncValue degradedSync = new LongSyncValue(this::getStoredDegradedFluid);
        LongSyncValue capacitySync = new LongSyncValue(this::getReserveCapacity);
        IntSyncValue intakeSync = new IntSyncValue(this::getIntakeRate);
        LongSyncValue lastCapturedSync = new LongSyncValue(geyser::getLastEruptionCaptured);
        LongSyncValue lastCapturableSync = new LongSyncValue(geyser::getLastEruptionCapturable);
        syncManager.syncValue("geyserType", typeSync);
        syncManager.syncValue("geyserPhase", phaseSync);
        syncManager.syncValue("geyserEruptionSize", eruptionSizeSync);
        syncManager.syncValue("geyserSeason", seasonSync);
        syncManager.syncValue("geyserReserve", reserveSync);
        syncManager.syncValue("geyserDegraded", degradedSync);
        syncManager.syncValue("geyserCapacity", capacitySync);
        syncManager.syncValue("geyserIntake", intakeSync);
        syncManager.syncValue("geyserLastCaptured", lastCapturedSync);
        syncManager.syncValue("geyserLastCapturable", lastCapturableSync);

        if (!isFormed())
            return widgets;

        widgets.add(Text.lang("tfg.machine.geyser_harvester.no_geyser").withStyle(ChatFormatting.RED).asWidget()
                .tooltip(t -> t.addLine(Text.lang("tfg.machine.geyser_harvester.no_geyser.tooltip")
                        .withStyle(ChatFormatting.GRAY)))
                .setEnabledIf(w -> typeSync.getIntValue() < 0));

        widgets.add(Text.dynamic(() -> {
            GeyserType type = GeyserType.byOrdinal(typeSync.getIntValue());
            Component name = type == null ? Component.empty() : Component.translatable(type.getLangKey());
            return Component.translatable("tfg.machine.geyser_harvester.geyser", name.copy()
                    .withStyle(ChatFormatting.AQUA))
                    .withStyle(ChatFormatting.GRAY);
        }).asWidget()
                .setEnabledIf(w -> typeSync.getIntValue() >= 0));

        widgets.add(Text.dynamic(() -> {
            GeyserPhase phase = GeyserPhase.byOrdinal(phaseSync.getIntValue());
            Component name = phase == null ? Component.empty()
                    : Component.translatable(phase.getLangKey())
                            .withStyle(phase.getColor());
            return Component.translatable("tfg.machine.geyser_harvester.phase", name)
                    .withStyle(ChatFormatting.GRAY);
        }).asWidget()
                .setEnabledIf(w -> phaseSync.getIntValue() >= 0));

        // Size of the current eruption, or of the last one: a short one usually comes back sooner
        widgets.add(Text.dynamic(() -> {
            GeyserEruptionSize size = GeyserEruptionSize.byOrdinal(eruptionSizeSync.getIntValue());
            Component name = size == null ? Component.empty()
                    : Component.translatable(size.getLangKey())
                            .withStyle(size.getColor());
            return Component.translatable("tfg.machine.geyser_harvester.eruption_size", name)
                    .withStyle(ChatFormatting.GRAY);
        }).asWidget()
                .tooltip(t -> t.addLine(Text.lang("tfg.machine.geyser_harvester.eruption_size.tooltip")
                        .withStyle(ChatFormatting.GRAY)))
                .setEnabledIf(w -> eruptionSizeSync.getIntValue() >= 0));

        widgets.add(Text.dynamic(() -> {
            int percent = seasonSync.getIntValue();
            return Component.translatable("tfg.machine.geyser_harvester.season",
                    Component.literal("x" + FormattingUtil.formatNumbers(percent / 100.0))
                            .withStyle(percent > 100 ? ChatFormatting.GREEN
                                    : percent < 100 ? ChatFormatting.RED : ChatFormatting.WHITE))
                    .withStyle(ChatFormatting.GRAY);
        }).asWidget()
                .setEnabledIf(w -> typeSync.getIntValue() >= 0));

        widgets.add(Text.dynamic(() -> Component.translatable("tfg.machine.geyser_harvester.reserve",
                Component.literal(FormattingUtil.formatNumbers(reserveSync.getLongValue() + degradedSync.getLongValue()))
                        .withStyle(ChatFormatting.BLUE),
                Component.literal(FormattingUtil.formatNumbers(capacitySync.getLongValue()))
                        .withStyle(ChatFormatting.BLUE))
                .withStyle(ChatFormatting.GRAY)).asWidget()
                .tooltip(t -> t.addLine(Text.lang("tfg.machine.geyser_harvester.reserve.tooltip",
                        Math.round(GeyserTrait.DEGRADATION_THRESHOLD * 100))
                        .withStyle(ChatFormatting.GRAY))));

        widgets.add(Text.dynamic(() -> Component.translatable("tfg.machine.geyser_harvester.degraded",
                Component.literal(FormattingUtil.formatNumbers(degradedSync.getLongValue()))
                        .withStyle(ChatFormatting.RED))
                .withStyle(ChatFormatting.GRAY)).asWidget()
                .setEnabledIf(w -> degradedSync.getLongValue() > 0));

        widgets.add(Text.dynamic(() -> Component.translatable("tfg.machine.geyser_harvester.intake",
                Component.literal(FormattingUtil.formatNumbers(intakeSync.getIntValue()))
                        .withStyle(ChatFormatting.BLUE))
                .withStyle(ChatFormatting.GRAY)).asWidget());

        /*
         * Measured against what the hatch could have taken not the whole eruption.
         * So the player has an idea of what they could get at that tier
         */

        widgets.add(Text.dynamic(() -> {
            long captured = lastCapturedSync.getLongValue();
            long capturable = lastCapturableSync.getLongValue();
            int percent = capturable <= 0 ? 0 : (int) (captured * 100 / capturable);
            return Component.translatable("tfg.machine.geyser_harvester.last_eruption",
                    Component.literal(FormattingUtil.formatNumbers(captured)).withStyle(ChatFormatting.BLUE),
                    Component.literal(percent + "%").withStyle(percent >= 90 ? ChatFormatting.GREEN
                            : percent >= 50 ? ChatFormatting.YELLOW : ChatFormatting.RED))
                    .withStyle(ChatFormatting.GRAY);
        }).asWidget()
                .tooltip(t -> t.addLine(Text.lang("tfg.machine.geyser_harvester.last_eruption.tooltip")
                        .withStyle(ChatFormatting.GRAY)))
                .setEnabledIf(w -> lastCapturableSync.getLongValue() > 0));

        return widgets;
    }
}
