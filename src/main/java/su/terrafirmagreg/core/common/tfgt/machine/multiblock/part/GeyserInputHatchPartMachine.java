package su.terrafirmagreg.core.common.tfgt.machine.multiblock.part;

import static com.gregtechceu.gtceu.api.GTValues.IV;

import javax.annotation.ParametersAreNonnullByDefault;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.mui.MachineUIPanel;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidType;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.api.widget.IWidget;
import brachy.modularui.factory.PosGuiData;
import brachy.modularui.screen.UISettings;
import brachy.modularui.utils.Alignment;
import brachy.modularui.value.sync.FluidSlotSyncHandler;
import brachy.modularui.value.sync.PanelSyncManager;
import brachy.modularui.widget.ParentWidget;
import brachy.modularui.widgets.layout.Flow;
import brachy.modularui.widgets.slot.FluidSlot;

/**
 * Protected reserve of the Geyser Harvester.
 * <p>
 * Absolutely nothing can fill or drain from it. The capability IO is {@link IO#NONE}
 * Only the geyser fills it (through the GeyserTrait) and only a recipe can drain it.
 * <p>
 * Slot 0 holds the geyser fluid and slot 1 the degraded fluid. Both share the reserve capacity.
 * The GeyserTrait enforces it since it is the only thing that inserts.
 * <p>
 * The tier sets two things: the capacity and the intake rate.
 */

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class GeyserInputHatchPartMachine extends FluidHatchPartMachine {

    public static final int GEYSER_FLUID_SLOT = 0;
    public static final int DEGRADED_FLUID_SLOT = 1;

    public static final int BASE_CAPACITY = 64 * FluidType.BUCKET_VOLUME;
    public static final int BASE_INTAKE = 8 * FluidType.BUCKET_VOLUME;

    public GeyserInputHatchPartMachine(BlockEntityCreationInfo info, int tier) {
        super(info, tier, IO.IN, new NotifiableFluidTank(2, getCapacityForTier(tier), IO.IN, IO.NONE));
        circuitSlot.setEnabled(false);
    }

    private static int tierShift(int tier) {
        return Math.max(0, Math.min(4, tier - IV));
    }

    public static int getCapacityForTier(int tier) {
        return BASE_CAPACITY << tierShift(tier);
    }

    public static int getIntakeForTier(int tier) {
        return BASE_INTAKE << (2 * tierShift(tier));
    }

    public CustomFluidTank getGeyserFluidStorage() {
        return tank.getStorages()[GEYSER_FLUID_SLOT];
    }

    public CustomFluidTank getDegradedFluidStorage() {
        return tank.getStorages()[DEGRADED_FLUID_SLOT];
    }

    /**
     * @return geyser fluid + degraded fluid, both share the reserve capacity
     */

    public int getStoredAmount() {
        return getGeyserFluidStorage().getFluidAmount() + getDegradedFluidStorage().getFluidAmount();
    }

    /**
     * Disable fully its IO capability
     */

    @Override
    protected void updateTankSubscription(Direction newFacing) {
        if (autoIOSubs != null) {
            autoIOSubs.unsubscribe();
            autoIOSubs = null;
        }
    }

    @Override
    public boolean swapIO() {
        return false;
    }

    @Override
    public boolean canShared(MultiblockControllerMachine controller, String substructureName) {
        return false;
    }

    // GUI

    @Override
    public void buildMainUI(ParentWidget<?> mainWidget, PosGuiData guiData, PanelSyncManager syncManager,
            UISettings settings) {
        mainWidget.child(Flow.col()
                .width(MachineUIPanel.DEFAULT_CONTENT_WIDTH)
                .height(MachineUIPanel.DEFAULT_CONTENT_HEIGHT)
                .mainAxisAlignment(Alignment.MainAxis.CENTER)
                .childPadding(4)
                .child(Text.lang("tfg.machine.geyser_input_hatch.locked").asWidget()
                        .horizontalCenter())
                .child(Flow.row()
                        .childPadding(2)
                        .coverChildren()
                        .child(createLockedSlot(GEYSER_FLUID_SLOT, "geyserFluid"))
                        .child(createLockedSlot(DEGRADED_FLUID_SLOT, "degradedFluid"))));
    }

    private IWidget createLockedSlot(int slot, String name) {
        return new FluidSlot()
                .name(name)
                .syncHandler(new FluidSlotSyncHandler(tank.getStorages()[slot])
                        .canFillSlot(false)
                        .canDrainSlot(false));
    }
}
