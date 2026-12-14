package su.terrafirmagreg.core.common.tfgt.machine.trait;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import lombok.Getter;

import su.terrafirmagreg.core.common.tfgt.geyser.GeyserPhase;
import su.terrafirmagreg.core.common.tfgt.geyser.GeyserSavedData;
import su.terrafirmagreg.core.common.tfgt.geyser.GeyserSeasons;
import su.terrafirmagreg.core.common.tfgt.geyser.GeyserState;
import su.terrafirmagreg.core.common.tfgt.geyser.GeyserType;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.GeyserHarvesterMachine;

/**
 * Links a Geyser Harvester to the geyser under its Geyser Input Hatch.
 * <p>
 * Every tick: moves the geyser state forward (the season sets the speed of the dormancy). During an eruption,
 * captures its flow into the protected reserve.
 * Every second: captures the base flow in one batch, updates the season and, outside eruptions, degrades the
 * geyser fluid above {@link #DEGRADATION_THRESHOLD}.
 * <p>
 * The geyser fluid only enters if its co-product can leave through the output hatches at the same ratio.
 * The reserve is always reached through the harvester ({@link GeyserHarvesterMachine#getGeyserFluidStorage()}...),
 * so a harvester can keep it somewhere else than the hatch (Mk2: in the controller).
 * The trait keeps nothing important itself, everything lasting lives in {@link GeyserSavedData}.
 */

public class GeyserTrait extends MachineTrait {

    public static final int DETECTION_INTERVAL = 100;

    public static final int DETECTION_RADIUS = 1;
    public static final int DETECTION_DEPTH = 3;
    public static final int SLOW_UPDATE_INTERVAL = 20;

    public static final float DEGRADATION_THRESHOLD = 0.20F;
    public static final float DEGRADATION_RATE = 0.002F;

    @Nullable
    private TickableSubscription tickSubscription = null;
    @Nullable
    private GeyserSavedData cachedSavedData = null;

    @Getter
    @Nullable
    private BlockPos geyserPos = null;
    @Getter
    @Nullable
    private GeyserType geyserType = null;
    @Getter
    private float seasonMultiplier = 1F;
    @Getter
    private int lastOffered = 0;
    @Getter
    private int lastCaptured = 0;

    @Override
    protected List<Class<?>> validMachineClasses() {
        return List.of(GeyserHarvesterMachine.class);
    }

    public GeyserHarvesterMachine getHarvester() {
        return (GeyserHarvesterMachine) getMachine();
    }

    public void start() {
        detectGeyser();
        if (getLevel() instanceof ServerLevel serverLevel)
            seasonMultiplier = GeyserSeasons.getMultiplier(serverLevel);
        tickSubscription = subscribeServerTick(tickSubscription, this::tick);
    }

    public void stop() {
        unsubscribe(tickSubscription);
        tickSubscription = null;
        geyserPos = null;
        geyserType = null;
        lastOffered = 0;
        lastCaptured = 0;
    }

    @Override
    public void onMachineUnload() {
        super.onMachineUnload();
        tickSubscription = null;
        cachedSavedData = null;
    }

    public GeyserSavedData getSavedData(ServerLevel level) {
        if (cachedSavedData == null) {
            cachedSavedData = GeyserSavedData.getOrCreate(level);
        }
        return cachedSavedData;
    }

    /**
     * Server only, never creates a state.
     */
    @Nullable
    public GeyserState getState() {
        if (geyserPos == null || geyserType == null || !(getLevel() instanceof ServerLevel serverLevel))
            return null;
        return getSavedData(serverLevel).get(geyserPos);
    }

    public void detectGeyser() {
        geyserPos = null;
        geyserType = null;
        var hatch = getHarvester().getGeyserHatch();
        if (hatch == null)
            return;

        Level level = getLevel();
        BlockPos origin = hatch.getBlockPos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = 1; y <= DETECTION_DEPTH; y++) {
            for (int x = -DETECTION_RADIUS; x <= DETECTION_RADIUS; x++) {
                for (int z = -DETECTION_RADIUS; z <= DETECTION_RADIUS; z++) {
                    pos.setWithOffset(origin, x, -y, z);
                    GeyserType type = GeyserType.fromBlockState(level.getBlockState(pos));
                    if (type == null)
                        continue;
                    geyserPos = pos.immutable();
                    geyserType = type;
                    return;
                }
            }
        }
    }

    private void tick() {
        var harvester = getHarvester();
        if (!(harvester.getLevel() instanceof ServerLevel serverLevel))
            return;
        if (!harvester.isFormed() || harvester.getDefaultPatternState().hasErrors())
            return;

        long timer = harvester.getOffsetTimer();
        if (timer % DETECTION_INTERVAL == 0)
            detectGeyser();
        if (timer % SLOW_UPDATE_INTERVAL == 0)
            seasonMultiplier = GeyserSeasons.getMultiplier(serverLevel);

        if (geyserPos == null || geyserType == null) {
            lastOffered = 0;
            lastCaptured = 0;
            return;
        }

        var savedData = getSavedData(serverLevel);
        var state = savedData.getOrCreate(geyserPos, geyserType, serverLevel.getRandom());
        state.tick(seasonMultiplier, serverLevel.getRandom());

        int offered;
        if (state.getPhase() == GeyserPhase.ERUPTING) {
            offered = state.getEruptionFlow();
        } else {
            // When dormant only update every second for performance
            offered = timer % SLOW_UPDATE_INTERVAL == 0 ? geyserType.getBaseFlow() * SLOW_UPDATE_INTERVAL : 0;
        }
        int captured = capture(harvester, state, geyserType, offered);
        state.recordEruptionTick(offered, captured, harvester.getIntakeRate());
        lastOffered = offered;
        lastCaptured = captured;

        // Disable Degrade while Eruption is on going to reduce frustration
        if (timer % SLOW_UPDATE_INTERVAL == 0 && state.getPhase() != GeyserPhase.ERUPTING)
            degrade(harvester, geyserType);

        savedData.setDirty();
    }

    /**
     * Capture depend on min(offered, intake rate, free reserve, room for the co-product).
     * <p>
     * The CoProduct comes out at 1 mB for every {@link GeyserType#getGeyserPerCoProduct()} mB captured.
     * <p>
     * @return amount of geyser fluid that entered the reserve.
     */

    private int capture(GeyserHarvesterMachine harvester, GeyserState state, GeyserType type, int offered) {
        var storage = harvester.getGeyserFluidStorage();
        Fluid geyserFluid = type.getGeyserFluid();
        Fluid coProduct = type.getCoProductFluid();
        if (storage == null || offered <= 0 || geyserFluid == null || coProduct == null)
            return 0;

        int free = Math.max(0, harvester.getReserveCapacity() - harvester.getStoredAmount());
        int amount = Math.min(offered, Math.min(harvester.getIntakeRate(), free));
        if (amount <= 0)
            return 0;

        // The geyser fluid can only enter if its CoProduct can leave - else it couldn't be processed
        int perCoProduct = type.getGeyserPerCoProduct();
        int carry = state.getCoProductCarry();
        int coProductNeeded = (int) ((carry + (long) amount) / perCoProduct);
        if (coProductNeeded > 0) {
            int coProductRoom = harvester.fillCoProduct(new FluidStack(coProduct, coProductNeeded),
                    FluidAction.SIMULATE);
            if (coProductRoom < coProductNeeded) {
                long maxAmount = (coProductRoom + 1L) * perCoProduct - 1 - carry;
                amount = (int) Math.max(0, Math.min(amount, maxAmount));
            }
        }
        if (amount <= 0)
            return 0;

        amount = storage.fill(new FluidStack(geyserFluid, amount), FluidAction.SIMULATE);
        if (amount <= 0)
            return 0;

        storage.fill(new FluidStack(geyserFluid, amount), FluidAction.EXECUTE);
        long total = carry + (long) amount;
        int coProductOut = (int) (total / perCoProduct);
        state.setCoProductCarry((int) (total % perCoProduct));
        if (coProductOut > 0)
            harvester.fillCoProduct(new FluidStack(coProduct, coProductOut), FluidAction.EXECUTE);
        return amount;
    }

    /**
     * The geyser fluid above the threshold slowly turns into degraded fluid though it never goes below the threshold.
     * The degraded fluid keeps its room in the reserve until it can be removed either by a recipe or destroying the hatch.
     */

    private void degrade(GeyserHarvesterMachine harvester, GeyserType type) {
        var geyserStorage = harvester.getGeyserFluidStorage();
        var degradedStorage = harvester.getDegradedFluidStorage();
        Fluid degradedFluid = type.getDegradedFluid();
        if (geyserStorage == null || degradedStorage == null || degradedFluid == null)
            return;

        int threshold = (int) (harvester.getReserveCapacity() * DEGRADATION_THRESHOLD);
        int excess = geyserStorage.getFluidAmount() - threshold;
        if (excess <= 0)
            return;

        int amount = Math.max(1, (int) (excess * DEGRADATION_RATE));
        amount = degradedStorage.fill(new FluidStack(degradedFluid, amount), FluidAction.SIMULATE);
        if (amount <= 0)
            return;

        geyserStorage.drain(amount, FluidAction.EXECUTE);
        degradedStorage.fill(new FluidStack(degradedFluid, amount), FluidAction.EXECUTE);
    }

    // GUI

    public int getGeyserTypeOrdinal() {
        return geyserType == null ? -1 : geyserType.ordinal();
    }

    public int getPhaseOrdinal() {
        var state = getState();
        return state == null ? -1 : state.getPhase().ordinal();
    }

    public int getSeasonPercent() {
        return Math.round(seasonMultiplier * 100);
    }

    /**
     * @return size of the current eruption while erupting or of the last one otherwise but -1 if it never erupted
     */

    public int getEruptionSizeOrdinal() {
        var state = getState();
        if (state == null || (state.getEruptionCount() == 0 && state.getPhase() != GeyserPhase.ERUPTING))
            return -1;
        return state.getEruptionSize().ordinal();
    }

    public long getLastEruptionCaptured() {
        var state = getState();
        return state == null ? 0 : state.getLastCaptured();
    }

    public long getLastEruptionCapturable() {
        var state = getState();
        return state == null ? 0 : state.getLastCapturable();
    }
}
