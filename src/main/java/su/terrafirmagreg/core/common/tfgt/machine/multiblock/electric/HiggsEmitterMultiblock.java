package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.mui.GTMultiblockTextUtil;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.api.widget.IWidget;
import brachy.modularui.value.sync.PanelSyncManager;
import brachy.modularui.value.sync.SyncHandlers;
import brachy.modularui.widgets.layout.Flow;
import brachy.modularui.widgets.textfield.TextFieldWidget;
import lombok.Getter;

import su.terrafirmagreg.core.common.environment.*;
import su.terrafirmagreg.core.common.tfgt.machine.trait.EnvironmentRecipeLogic;

/**
 * Higgs Emitter multiblock that creates a sphere of normal gravity around itself based on the provided hatch.
 */
public class HiggsEmitterMultiblock extends WorkableElectricMultiblockMachine implements IEnvironmentMachine {

    public static final float MAX_TARGET_GRAVITY = 100f;

    @SaveField
    @SyncToClient
    @Getter
    private float targetGravity = DimensionEnvironment.EARTH_GRAVITY;

    @SaveField
    @SyncToClient
    private int radius = 16;

    @Nullable
    private GravityProvider provider;

    private @Nullable DimEnvManager manager;

    public HiggsEmitterMultiblock(BlockEntityCreationInfo info) {
        super(info, new EnvironmentRecipeLogic());
        recipeLogic.setRegressWhenWaiting(false);
    }

    /** @return the current bubble radius, derived from the compacted energy input of the hatches. */
    public int getRadius() {
        return radius;
    }

    // ==================== Recipe ====================

    @Override
    public boolean isWorking() {
        return recipeLogic.isWorking();
    }

    // ==================== UI ====================

    @Override
    public List<IWidget> getWidgetsForDisplay(PanelSyncManager syncManager) {
        List<IWidget> widgets = new ArrayList<>(super.getWidgetsForDisplay(syncManager));

        widgets.add(GTMultiblockTextUtil.addWorkingStatusLine(this, syncManager, () -> Component.translatable("tfg.machine.oxygen_distributor.active").withStyle(ChatFormatting.GREEN)));

        widgets.add(Flow.row()
                .coverChildren()
                .childPadding(4)
                .child(Text.lang("tfg.machine.higgs_emitter.gravity").asWidget())
                .child(new TextFieldWidget()
                        .size(74, 14)
                        .setNumbersDouble(v -> Math.max(0, Math.min(v, MAX_TARGET_GRAVITY)))
                        .setDefaultNumber(DimensionEnvironment.EARTH_GRAVITY)
                        .value(SyncHandlers.doubleNumber(() -> Math.round(targetGravity * 1000.0) / 1000.0, v -> setTargetGravity((float) v))
                                .allowC2S())
                        .tooltip(t -> t.addLine(Component.translatable("tfg.machine.higgs_emitter.gravity.tooltip",
                                String.format(Locale.ROOT, "%.3f", DimensionEnvironment.EARTH_GRAVITY))))));

        widgets.add(Text.lang("tfg.machine.higgs_emitter.radius",
                FormattingUtil.formatNumbers(getRadius())).withStyle(ChatFormatting.AQUA).asWidget());

        return widgets;
    }

    private void setTargetGravity(float value) {
        targetGravity = value;
        if (!isRemote()) {
            getSyncDataHolder().markClientSyncFieldDirty("targetGravity");
            applyGravityToProvider();
        }
    }

    private void applyGravityToProvider() {
        if (manager == null) {
            if (!(getLevel() instanceof ServerLevel serverLevel))
                return;
            manager = EnvironmentSystem.getManager(serverLevel);
        }
        manager.setGravityProviderValue(getPos(), targetGravity);
    }

    // ==================== Lifecycle ====================

    @Override
    public void onLoad() {
        super.onLoad();
    }

    @Override
    public void formStructure(@NotNull String substructureName) {
        super.formStructure(substructureName);
        radius = 16 * (GTUtil.getFloorTierByVoltage(getOverclockVoltage()) + 1);
        getSyncDataHolder().markClientSyncFieldDirty("radius");
        if (!(getLevel() instanceof ServerLevel serverLevel))
            return;

        manager = EnvironmentSystem.getManager(serverLevel);
        int radius = getRadius();
        float gravity = targetGravity;
        if (manager.getGravityProviders().containsKey(getPos())) {
            provider = manager.updateGravityProvider(getPos(), radius, gravity);
        } else {
            provider = manager.getOrCreateGravityProvider(getPos(), radius, gravity);
        }
        provider.attach(this);
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        if (provider != null) {
            provider.detach();
            provider = null;
        }
    }

    @Override
    public void invalidateStructure(String name) {
        super.invalidateStructure(name);
        if (DEFAULT_STRUCTURE.equals(name)) {
            removeProvider();
        }
    }

    @Override
    public void onUnload() {
        super.onUnload();
        detachProvider();
    }

    @Override
    public void onMachineDestroyed() {
        removeProvider();
    }

    private void detachProvider() {
        if (provider != null) {
            provider.detach();
            provider = null;
        }
    }

    private void removeProvider() {
        if (manager != null) {
            manager.removeGravityProvider(getPos());
        }
        provider = null;
    }

    // ==================== IEnvironmentMachine ====================

    @Override
    public BlockPos getPos() {
        return super.getBlockPos();
    }

    @Override
    public Level getEnvironmentLevel() {
        return getLevel();
    }
}
