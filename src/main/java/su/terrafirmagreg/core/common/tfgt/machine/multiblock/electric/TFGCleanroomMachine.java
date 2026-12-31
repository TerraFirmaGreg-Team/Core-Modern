package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.ExpandableMultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.machine.electric.HullMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.CleanroomMachine;
import com.gregtechceu.gtceu.common.machine.trait.CleanroomProviderTrait;
import com.gregtechceu.gtceu.common.machine.trait.CleanroomReceiverTrait;
import com.gregtechceu.gtceu.data.recipe.CustomTags;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.api.widget.IWidget;
import brachy.modularui.utils.serialization.network.ByteBufAdapters;
import brachy.modularui.value.sync.FluidSlotSyncHandler;
import brachy.modularui.value.sync.GenericSyncValue;
import brachy.modularui.value.sync.PanelSyncManager;
import brachy.modularui.widgets.layout.Flow;
import brachy.modularui.widgets.slot.FluidSlot;
import it.unimi.dsi.fastutil.ints.IntIntPair;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.data.tfgt.multiblock.Cleanroom;
import su.terrafirmagreg.core.common.environment.AsyncBlockReader;
import su.terrafirmagreg.core.common.environment.DimEnvManager;
import su.terrafirmagreg.core.common.environment.DimensionEnvironment;
import su.terrafirmagreg.core.common.environment.EnclosedRoomEnergyCurve;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;
import su.terrafirmagreg.core.common.environment.FloodFill;
import su.terrafirmagreg.core.common.environment.IEnvironmentMachine;
import su.terrafirmagreg.core.common.environment.OxygenProvider;
import su.terrafirmagreg.core.common.environment.RoomScan;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.steam.GasWellMachine;

/**
 * GTm Cleanroom that can also be filled with a gas.
 * The gas is picked in the GUI, without one the room keeps the air it's built in.
 */

public class TFGCleanroomMachine extends CleanroomMachine implements IEnvironmentMachine.IAtmosphereMachine {

    /** Gas used once clean in mB/t for a room following {@link EnclosedRoomEnergyCurve#BASE_VOLUME} */
    private static final double GAS_UPKEEP = 1.0;

    /** Multiplier of EU usage until the Room is clean */
    private static final double GAS_PURGE_MULTIPLIER = 10.0;

    /** Biggest closed space a door can open on without resetting the room */
    private static final int AIRLOCK_MAX_BLOCKS = 64;
    private static final int DOOR_CHECK_TICKS = 5;

    private final List<NotifiableFluidTank> gasHatches = new ArrayList<>();

    @SaveField
    private final CustomFluidTank targetGas;

    /** What the room was cleaned with and will reset the room when it doesn't match the target anymore */
    @SaveField
    private FluidStack currentGas = FluidStack.EMPTY;

    private double gasAccumulator = 0.0;
    private boolean missingGas = false;

    private RoomScan room = RoomScan.empty();

    /** The whole room except its doors as we want the flood fill to fail if no airlock */
    private final LongOpenHashSet walls = new LongOpenHashSet();
    /** Blocks inside the room next to a door */
    private final Set<BlockPos> doorEntrances = new HashSet<>();
    private boolean openToOutside = false;

    @Nullable
    private DimEnvManager manager = null;
    @Nullable
    private OxygenProvider atmosphereProvider = null;

    public TFGCleanroomMachine(BlockEntityCreationInfo info) {
        super(info);
        this.targetGas = new CustomFluidTank(1000, stack -> stack.getFluid().is(TFGTags.Fluids.CompressedAir));
    }

    // Structure
    // Called again each time a block of the room changes, so nothing should be reset here

    @Override
    public void formStructure(String substructureName) {
        getCleanroomReceivers().forEach(CleanroomReceiverTrait::removeCleanroom);
        getCleanroomReceivers().clear();
        super.formStructure(substructureName);
        if (!isFormed())
            return;

        // The clean amount is saved but not the state, the room would stop working for a cycle when the chunk loads
        super.adjustCleanAmount(0);

        gasHatches.clear();
        for (MultiblockPartMachine part : getParts()) {
            if (part instanceof HullMachine)
                continue;
            for (var handlerList : part.getRecipeHandlers()) {
                if (!handlerList.getHandlerIO().support(IO.IN))
                    continue;
                for (var handler : handlerList.getCapability(FluidRecipeCapability.CAP)) {
                    if (handler instanceof NotifiableFluidTank tank)
                        gasHatches.add(tank);
                }
            }
        }

        room = createRoom();
        findDoors();
        checkDoors();
        if (getLevel() instanceof ServerLevel serverLevel) {
            manager = EnvironmentSystem.getManager(serverLevel);
            atmosphereProvider = manager.getOrCreateProvider(getBlockPos());
            atmosphereProvider.setPriority(true);
            atmosphereProvider.attach(this);
            updateAtmosphere();
        }
    }

    @Override
    public void invalidateStructure(String substructureName) {
        super.invalidateStructure(substructureName);
        gasHatches.clear();
        gasAccumulator = 0.0;
        missingGas = false;
        openToOutside = false;
        removeAtmosphere();
    }

    // The provider stays in the DimEnvManager so the room keeps its gas while the controller is unloaded

    @Override
    public void onUnload() {
        if (atmosphereProvider != null)
            atmosphereProvider.detach();
        atmosphereProvider = null;
        super.onUnload();
    }

    @Override
    public void onMachineDestroyed() {
        super.onMachineDestroyed();
        removeAtmosphere();
    }

    /** We use the Size of the Cleanroom to fill it and not the flood fill like an OxygenDistributor */
    private RoomScan createRoom() {
        var bounds = boundsFunction().apply(getLevel(), getBlockPos().mutable(), getFrontFacing(), getUpwardsFacing());
        Direction front = getFrontFacing();
        Direction left = front.getCounterClockWise();
        BlockPos a = getBlockPos().relative(left, bounds.getInt(2)).relative(front, bounds.getInt(4));
        BlockPos b = getBlockPos().relative(left, -bounds.getInt(3)).relative(front, -bounds.getInt(5)).below(bounds.getInt(1));

        var box = new AABB(a, b);
        var interior = new LongOpenHashSet();
        var envelope = new LongOpenHashSet();
        Set<ChunkPos> chunks = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(a, b)) {
            envelope.add(pos.asLong());
            chunks.add(new ChunkPos(pos));
            if (pos.getX() > box.minX && pos.getX() < box.maxX && pos.getY() > box.minY && pos.getY() < box.maxY &&
                    pos.getZ() > box.minZ && pos.getZ() < box.maxZ)
                interior.add(pos.asLong());
        }
        return new RoomScan(interior, envelope, RoomScan.Status.SEALED, null, null, box.expandTowards(1, 1, 1), chunks);
    }

    private void findDoors() {
        walls.clear();
        walls.addAll(room.envelope());
        doorEntrances.clear();
        for (long posLong : room.envelope()) {
            BlockPos pos = BlockPos.of(posLong);
            if (room.containsInterior(pos) || !getLevel().getBlockState(pos).is(CustomTags.CLEANROOM_DOORS))
                continue;
            walls.remove(posLong);
            for (Direction direction : Direction.values()) {
                BlockPos entrance = pos.relative(direction);
                if (room.containsInterior(entrance))
                    doorEntrances.add(entrance);
            }
        }
    }

    /**
     * Same flood fill as the OxygenDistributor but it only checks what is behind the doors.
     * A closed door stops it right away and an airlock keeps it sealed.
     * Check {@value #AIRLOCK_MAX_BLOCKS} for the max size
     */

    private boolean isOpenToOutside() {
        if (doorEntrances.isEmpty() || !(getLevel() instanceof ServerLevel serverLevel))
            return false;
        var reader = new AsyncBlockReader(serverLevel);
        for (BlockPos entrance : doorEntrances) {
            var scan = FloodFill.fill(reader, entrance, AIRLOCK_MAX_BLOCKS, AIRLOCK_MAX_BLOCKS, FloodFill.PassMode.DIRECTIONAL, walls);
            // If there is an unloaded chunk we don't do anything and wait for the next scan so the cleanroom dosn't reset itself on world loading
            if (!scan.isSealed() && scan.status() != RoomScan.Status.ESCAPED_UNLOADED)
                return true;
        }
        return false;
    }

    private boolean isClean() {
        return getTrait(CleanroomProviderTrait.class).isActive();
    }

    // Consumes gas each ticks after energy

    @Override
    public boolean onWorking() {
        checkTargetGas();
        if (getOffsetTimer() % DOOR_CHECK_TICKS == 0)
            checkDoors();
        missingGas = !consumeGas();
        return super.onWorking();
    }

    /** Restarts the cleaning from 0 when a door is open without an airlock behind */
    private void checkDoors() {
        openToOutside = isOpenToOutside();
        if (openToOutside)
            super.adjustCleanAmount(-100);
    }

    // Without its gas or with an open door the room gets dirty instead of clean

    @Override
    public void adjustCleanAmount(int amount) {
        super.adjustCleanAmount(missingGas || openToOutside ? -Math.abs(amount) : amount);
    }

    /** Restarts the cleaning from 0 when the player asked for another gas */
    private void checkTargetGas() {
        FluidStack target = targetGas.getFluid();
        if (target.isEmpty() ? currentGas.isEmpty() : target.isFluidEqual(currentGas))
            return;

        currentGas = target.isEmpty() ? FluidStack.EMPTY : new FluidStack(target, 1);
        gasAccumulator = 0.0;
        super.adjustCleanAmount(-100);
        updateAtmosphere();
    }

    private double getGasPerTick() {
        if (currentGas.isEmpty())
            return 0.0;
        double upkeep = GAS_UPKEEP * room.interiorSize() / EnclosedRoomEnergyCurve.BASE_VOLUME;
        return isClean() ? upkeep : upkeep * GAS_PURGE_MULTIPLIER;
    }

    /** Small rooms use less than 1 mB/t so we keep the fraction for the next ticks */
    private boolean consumeGas() {
        double needed = gasAccumulator + getGasPerTick();
        int amount = (int) needed;
        if (amount > 0 && !drainGas(new FluidStack(currentGas, amount)))
            return false;
        gasAccumulator = needed - amount;
        return true;
    }

    private boolean drainGas(FluidStack gas) {
        for (NotifiableFluidTank hatch : gasHatches) {
            if (hatch.drainInternal(gas, FluidAction.SIMULATE).getAmount() < gas.getAmount())
                continue;
            hatch.drainInternal(gas, FluidAction.EXECUTE);
            return true;
        }
        return false;
    }

    /** If we don't provide a gas in the Cleanroom, it will simply use the exterior one */
    private void updateAtmosphere() {
        if (manager == null || atmosphereProvider == null)
            return;

        RoomScan oldRoom = atmosphereProvider.getRoomScan();
        RoomScan newRoom = currentGas.isEmpty() ? RoomScan.empty() : room;
        if (oldRoom.status() == newRoom.status() && oldRoom.envelope().equals(newRoom.envelope()))
            return;
        manager.updateProvider(atmosphereProvider, oldRoom, newRoom);
    }

    private void removeAtmosphere() {
        if (manager != null)
            manager.removeProvider(getBlockPos());
        atmosphereProvider = null;
    }

    // IAtmosphereMachine

    @Override
    public BlockPos getPos() {
        return getBlockPos();
    }

    @Override
    public Level getEnvironmentLevel() {
        return getLevel();
    }

    @Override
    public boolean isWorking() {
        return isFormed() && isClean() && !currentGas.isEmpty();
    }

    @Override
    @Nullable
    public Fluid getAtmosphere() {
        return isWorking() ? currentGas.getFluid() : null;
    }

    // Always 1 atm until we have the filters that can resist the pressure

    @Override
    public float getPressure() {
        return DimensionEnvironment.EARTH_PRESSURE;
    }

    // GUI

    @Override
    public List<IWidget> getWidgetsForDisplay(PanelSyncManager syncManager) {
        List<IWidget> widgets = super.getWidgetsForDisplay(syncManager);

        GenericSyncValue<Component> gasLine = GenericSyncValue.builder(Component.class)
                .adapter(ByteBufAdapters.COMPONENT)
                .getter(this::getGasLine)
                .build();
        syncManager.syncValue("gasLine", gasLine);
        widgets.add(Text.dynamic(() -> gasLine.getValue() == null ? Component.empty() : gasLine.getValue())
                .asWidget()
                .setEnabledIf(w -> isFormed()));

        widgets.add(Flow.row()
                .coverChildren()
                .childPadding(4)
                .child(Text.lang("tfg.machine.cleanroom.target_gas").asWidget())
                .child(new FluidSlot()
                        .name("targetGas")
                        .syncHandler(new FluidSlotSyncHandler(targetGas).phantom(true))
                        .alwaysShowFull(true)
                        .tooltip(t -> t.addLine(Component.translatable("tfg.machine.cleanroom.target_gas.tooltip")))));
        return widgets;
    }

    private Component getGasLine() {
        if (openToOutside)
            return Component.translatable("tfg.machine.cleanroom.open_door").withStyle(ChatFormatting.RED);
        if (missingGas)
            return Component.translatable("tfg.machine.cleanroom.no_gas").withStyle(ChatFormatting.RED);
        if (currentGas.isEmpty())
            return Component.translatable("tfg.machine.cleanroom.ambient_air").withStyle(ChatFormatting.GRAY);
        return Component.translatable("tfg.machine.cleanroom.gas", currentGas.getDisplayName(),
                String.format("%.3f", getGasPerTick())).withStyle(ChatFormatting.AQUA);
    }

    /**
     * Pattern used by {@link Cleanroom}
     */

    public static IBlockPattern createPattern(MultiblockMachineDefinition definition) {
        MultiPredicate walls = states(getCasingState(), getGlassState()).or(blockTag(CustomTags.CLEANROOM_FLOORS));
        MultiPredicate hatches = autoAbilities(true, false, false)
                .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(3))
                .and(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(1));
        MultiPredicate edges = walls.and(hatches);
        MultiPredicate faces = walls.and(hatches)
                .and(blockTag(CustomTags.CLEANROOM_DOORS).setMaxGlobalLimited(9))
                .and(abilities(PartAbility.PASSTHROUGH_HATCH).setMaxGlobalLimited(30));

        var radius = IntIntPair.of(MIN_RADIUS, MAX_RADIUS);
        return ExpandableMultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.RIGHT, RelativeDirection.FRONT)
                .boundsProvider(boundsFunction())
                .constraintProvider(() -> List.of(
                        IntIntPair.of(0, 0), IntIntPair.of(MIN_DEPTH, MAX_DEPTH), radius, radius, radius, radius))
                .where('X', controller(definition))
                .where('E', edges)
                .where('F', blocks(GTBlocks.FILTER_CASING.get()))
                .where('W', faces)
                .where('#', builder("InnerPredicate")
                        .predicate(ctx -> !(ctx.blockEntity() instanceof MetaMachine machine) || !isBanned(machine))
                        .toMultiPredicate())
                .predicateProvider(TFGCleanroomMachine::getPredicateKey)
                .build();
    }

    private static char getPredicateKey(BlockPos pos, List<Integer> bounds) {
        if (pos.equals(BlockPos.ZERO))
            return 'X';

        boolean ceiling = pos.getX() == bounds.get(0);
        int sides = 0;
        if (ceiling || pos.getX() == -bounds.get(1))
            sides++;
        if (pos.getY() == -bounds.get(2) || pos.getY() == bounds.get(3))
            sides++;
        if (pos.getZ() == bounds.get(4) || pos.getZ() == -bounds.get(5))
            sides++;

        return switch (sides) {
            case 0 -> '#';
            case 1 -> ceiling ? 'F' : 'W';
            default -> 'E';
        };
    }

    private static boolean isBanned(MetaMachine machine) {
        return isMachineBanned(machine) ||
                machine instanceof OxygenDistributorMultiblock ||
                machine instanceof GasWellMachine ||
                (machine instanceof WorkableElectricMultiblockMachine multiblock && multiblock.isGenerator());
    }
}
