package su.terrafirmagreg.core.common.tfgt.machine;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.feature.IMuiMachine;
import com.gregtechceu.gtceu.api.machine.mui.MachineUIPanelBuilder;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.common.mui.GTMuiWidgets;

import brachy.modularui.factory.PosGuiData;
import brachy.modularui.screen.UISettings;
import brachy.modularui.value.sync.PanelSyncManager;
import brachy.modularui.widget.ParentWidget;

/**
 * Only used to not show Power on Multiblocks - Temporary until a better solution can be found
 */

public class PassiveMultiblockMachine extends WorkableMultiblockMachine implements IMuiMachine {

    public PassiveMultiblockMachine(BlockEntityCreationInfo info) {
        super(info);
    }

    @Override
    public void buildMainUI(ParentWidget<?> mainWidget, PosGuiData guiData, PanelSyncManager syncManager,
            UISettings settings) {
        mainWidget.child(getMainTextPanel(syncManager).margin(4, 2));
    }

    @Override
    public MachineUIPanelBuilder getPanelBuilder(PosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        return MachineUIPanelBuilder.panelBuilder(this)
                .addDefaultConfigurators(false)
                .rightConfigurators(flow -> flow.child(GTMuiWidgets.createPowerButton(this)));
    }
}
