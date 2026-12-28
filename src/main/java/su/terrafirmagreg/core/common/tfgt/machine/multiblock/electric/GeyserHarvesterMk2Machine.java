package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import static com.gregtechceu.gtceu.api.GTValues.UV;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.recipe.IRecipeHandlerTrait;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeHandlerList;
import com.gregtechceu.gtceu.api.multiblock.error.PatternStringError;
import com.gregtechceu.gtceu.api.multiblock.pattern.ExpandableMultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.utils.GTMath;
import com.gregtechceu.gtceu.utils.ISubscription;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.Tags;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.api.widget.IWidget;
import brachy.modularui.value.sync.IntSyncValue;
import brachy.modularui.value.sync.PanelSyncManager;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIntPair;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import lombok.Getter;

import su.terrafirmagreg.core.common.block.DynamicTankWallBlock;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Casings;
import su.terrafirmagreg.core.common.tfgt.geyser.IGeyserReserve;

/**
 * Geyser Harvester Mk2 is built the same as the Mk1 but the reserve is a tank in the middle of the structure
 * (substructure {@link #RESERVE_STRUCTURE}) owned by the controller.
 * The Geyser Intake Hatch only takes the fluid in as a balance for flow rate but doesn't have internal storage.
 * <p>
 * Without the tank the multiblock can form but there is no storage fluid at all.
 * While the Dynamic Tank in the middle can be really low the balance is made for max size.
 */

public class GeyserHarvesterMk2Machine extends GeyserHarvesterMachine {

    public static final String RESERVE_STRUCTURE = "reserve";

    // Center of the tank interior from the controller, useful if the structure is modified to replace the tank
    private static final int CENTER_BACK = 2;
    private static final int CENTER_UP = 6;
    private static final int MAX_RADIUS = 2;

    private static final int UP = RelativeDirection.UP.ordinal();
    private static final int DOWN = RelativeDirection.DOWN.ordinal();
    private static final int LEFT = RelativeDirection.LEFT.ordinal();
    private static final int RIGHT = RelativeDirection.RIGHT.ordinal();
    private static final int FRONT = RelativeDirection.FRONT.ordinal();
    private static final int BACK = RelativeDirection.BACK.ordinal();

    public record ReserveTier(DynamicTankMachine.Tier tankTier, int capacityPerBlock) {

        public int getWallTier() {
            return DynamicTankMachine.TIERS.indexOf(tankTier) + 1;
        }
    }

    public static final List<ReserveTier> RESERVE_TIERS = List.of(
            new ReserveTier(tankTier(GTBlocks.CASING_TITANIUM_STABLE), 12_800),
            new ReserveTier(tankTier(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST), 25_600));

    // Compared by supplier so the blocks don't have to be registered yet
    private static DynamicTankMachine.Tier tankTier(Supplier<? extends Block> casing) {
        return DynamicTankMachine.TIERS.stream()
                .filter(tier -> tier.casing() == casing)
                .findFirst()
                .orElseThrow();
    }

    @SaveField
    private final NotifiableFluidTank reserveTank;
    private final IGeyserReserve reserve = new ControllerReserve();

    @Getter
    @SyncToClient
    private int reserveTier = -1;
    private int reserveCapacity = 0;

    @Getter
    @SyncToClient
    private int[] reserveInterior = new int[6];
    private final LongSet walls = new LongOpenHashSet();

    @Getter
    @SyncToClient
    private FluidStack renderGeyserFluid = FluidStack.EMPTY;
    @Getter
    @SyncToClient
    private int renderGeyserFill = 0;
    @Getter
    @SyncToClient
    private FluidStack renderDegradedFluid = FluidStack.EMPTY;
    @Getter
    @SyncToClient
    private int renderDegradedFill = 0;

    public GeyserHarvesterMk2Machine(BlockEntityCreationInfo info) {
        super(info);
        this.reserveTank = attachTrait(new NotifiableFluidTank(2, 0, IO.IN, IO.NONE));
        reserveTank.addChangedListener(this::updateReserveRender);
    }

    /*
     * Hooks
     */

    @Override
    public int getMaxGeyserHatchTier() {
        return UV;
    }

    @Override
    public long getReserveCapacity() {
        return reserveTier < 0 ? 0 : reserveCapacity;
    }

    @Override
    @Nullable
    public IGeyserReserve getReserve() {
        return reserveTier < 0 ? null : reserve;
    }

    public boolean isReserveFormed() {
        return reserveTier >= 0;
    }

    /*
     * Substructure
     *
     * TEMPORARY until GTm8 handles substructures property, same issue as with the Boiler when you break a substructure
     * or build it, every Parts will start belonging to one Structure, so the Dynamic Tank could have ownership on
     * every hatches and break everything.
     * Because the tank has no part we can handle it fully here.
     * But once fixed we should move towards the intended method that is
     * call super for RESERVE_STRUCTURE too and remove refreshRecipeHandlers().
     */

    @Override
    public void formStructure(@NotNull String substructureName) {
        if (RESERVE_STRUCTURE.equals(substructureName)) {
            getPatternState(RESERVE_STRUCTURE).setFormed(true);
            onReserveFormed();
            refreshRecipeHandlers();
            return;
        }
        super.formStructure(substructureName);
        refreshRecipeHandlers();
    }

    @Override
    public void invalidateStructure(@NotNull String substructureName) {
        if (RESERVE_STRUCTURE.equals(substructureName)) {
            getPatternState(RESERVE_STRUCTURE).setFormed(false);
            clearReserve();
            refreshRecipeHandlers();
            return;
        }
        super.invalidateStructure(substructureName);
    }

    // Same as WorkableMultiblockMachine#formStructure but the reserve tank is only added while the tank is formed
    private void refreshRecipeHandlers() {
        capabilitiesProxy.clear();
        capabilitiesFlat.clear();
        traitSubscriptions.forEach(ISubscription::unsubscribe);
        traitSubscriptions.clear();
        if (!isFormed())
            return;

        for (MultiblockPartMachine part : getParts()) {
            for (RecipeHandlerList handlerList : part.getRecipeHandlers())
                addRecipeHandler(handlerList);
        }

        Map<IO, List<IRecipeHandler<?>>> ownHandlers = new EnumMap<>(IO.class);
        for (IRecipeHandlerTrait<?> trait : getTraitHolder().getTraitsByInterface(IRecipeHandlerTrait.class)) {
            if (trait == reserveTank && !isReserveFormed())
                continue;
            ownHandlers.computeIfAbsent(trait.getHandlerIO(), io -> new ArrayList<>()).add(trait);
        }
        for (var entry : ownHandlers.entrySet())
            addRecipeHandler(RecipeHandlerList.of(entry.getKey(), entry.getValue()));

        recipeLogic.updateTickSubscription();
    }

    private void addRecipeHandler(RecipeHandlerList handlerList) {
        addHandlerList(handlerList);
        traitSubscriptions.add(handlerList.subscribe(recipeLogic::updateTickSubscription));
    }

    // Same as the Dynamic Tank we make sure that every edge has the same tier and the faces are not checked
    private void onReserveFormed() {
        var state = getPatternState(RESERVE_STRUCTURE);
        int newTier = -1;
        walls.clear();
        for (var entry : state.getCache().long2ObjectEntrySet()) {
            Block block = entry.getValue().getBlockState().getBlock();
            if (block instanceof DynamicTankWallBlock) {
                walls.add(entry.getLongKey());
                continue;
            }
            int blockTier = getReserveTierIndex(block);
            if (blockTier < 0)
                continue;
            if (newTier < 0) {
                newTier = blockTier;
            } else if (blockTier != newTier) {
                failReserve(Component.translatable("tfg.multiblock.pattern.error.geyser_harvester.mixed_reserve_tiers"));
                return;
            }
        }

        int[] extents = scanInterior(getLevel(), getBlockPos(), getFrontFacing(), getUpwardsFacing());
        if (newTier < 0 || extents == null) {
            clearReserve();
            return;
        }

        ReserveTier tier = RESERVE_TIERS.get(newTier);
        long volume = (long) (extents[UP] + extents[DOWN] + 1) * (extents[LEFT] + extents[RIGHT] + 1) *
                (extents[FRONT] + extents[BACK] + 1);
        reserveTier = newTier;
        reserveCapacity = (int) Math.min(Integer.MAX_VALUE, volume * tier.capacityPerBlock());
        reserveInterior = interiorCorners(extents);
        getSyncDataHolder().markClientSyncFieldDirty("reserveTier");
        getSyncDataHolder().markClientSyncFieldDirty("reserveInterior");
        updateWalls(tier.getWallTier());
        setReserveTankCapacity(reserveCapacity);
        trimReserve();
        updateReserveRender();
    }

    /**
     * Both slots show the capacity of the tank since they share it.
     * Kept while the tank is broken so the stored fluids still show against the last capacity.
     * Used so Jade shows the right storage
     */

    private void setReserveTankCapacity(int capacity) {
        for (CustomFluidTank storage : reserveTank.getStorages())
            storage.setCapacity(capacity);
    }

    /*
     * Render
     */

    private void updateReserveRender() {
        if (isRemote())
            return;

        CustomFluidTank geyserStorage = reserveTank.getStorages()[0];
        CustomFluidTank degradedStorage = reserveTank.getStorages()[1];

        FluidStack geyserFluid = renderTemplate(geyserStorage.getFluid());
        if (!geyserFluid.isFluidEqual(renderGeyserFluid)) {
            renderGeyserFluid = geyserFluid;
            getSyncDataHolder().markClientSyncFieldDirty("renderGeyserFluid");
        }
        int geyserFill = renderFill(geyserStorage.getFluidAmount());
        if (geyserFill != renderGeyserFill) {
            renderGeyserFill = geyserFill;
            getSyncDataHolder().markClientSyncFieldDirty("renderGeyserFill");
        }

        FluidStack degradedFluid = renderTemplate(degradedStorage.getFluid());
        if (!degradedFluid.isFluidEqual(renderDegradedFluid)) {
            renderDegradedFluid = degradedFluid;
            getSyncDataHolder().markClientSyncFieldDirty("renderDegradedFluid");
        }
        int degradedFill = renderFill(degradedStorage.getFluidAmount());
        if (degradedFill != renderDegradedFill) {
            renderDegradedFill = degradedFill;
            getSyncDataHolder().markClientSyncFieldDirty("renderDegradedFill");
        }
    }

    private static FluidStack renderTemplate(FluidStack fluid) {
        return fluid.isEmpty() ? FluidStack.EMPTY : new FluidStack(fluid, 1000);
    }

    private int renderFill(int amount) {
        if (reserveCapacity <= 0 || amount <= 0)
            return 0;
        return (int) Math.min(1000, ((long) amount * 1000 + reserveCapacity - 1) / reserveCapacity);
    }

    private void failReserve(Component error) {
        getPatternState(RESERVE_STRUCTURE).setError(new PatternStringError(error));
        getPatternState(RESERVE_STRUCTURE).setFormed(false);
        clearReserve();
    }

    // The fluids stays saved in the controller and they come back with the tank
    private void clearReserve() {
        updateWalls(0);
        walls.clear();
        reserveTier = -1;
        reserveCapacity = 0;
        getSyncDataHolder().markClientSyncFieldDirty("reserveTier");
    }

    /**
     * A smaller tank loses what doesn't fit. The geyser fluid goes first so shrinking the tank can't be used to get rid
     * of the degraded fluid for free.
     * The player can still reset its tank by destroying the Controller
     */

    private void trimReserve() {
        CustomFluidTank geyserStorage = reserveTank.getStorages()[0];
        CustomFluidTank degradedStorage = reserveTank.getStorages()[1];
        long excess = reserve.getStoredAmount() - reserveCapacity;
        if (excess <= 0)
            return;

        int fromGeyser = (int) Math.min(excess, geyserStorage.getFluidAmount());
        geyserStorage.drain(fromGeyser, FluidAction.EXECUTE);
        excess -= fromGeyser;
        if (excess > 0)
            degradedStorage.drain((int) Math.min(excess, degradedStorage.getFluidAmount()), FluidAction.EXECUTE);
    }

    private static int getReserveTierIndex(Block block) {
        for (int i = 0; i < RESERVE_TIERS.size(); i++) {
            if (RESERVE_TIERS.get(i).tankTier().casing().get() == block)
                return i;
        }
        return -1;
    }

    private void updateWalls(int wallTier) {
        if (isRemote())
            return;
        for (long pos : walls) {
            BlockPos blockPos = BlockPos.of(pos);
            BlockState state = getLevel().getBlockState(blockPos);
            if (state.hasProperty(DynamicTankWallBlock.TANK_TIER) &&
                    state.getValue(DynamicTankWallBlock.TANK_TIER) != wallTier) {
                getLevel().setBlock(blockPos, state.setValue(DynamicTankWallBlock.TANK_TIER, wallTier),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /*
     * Reserve pattern
     */

    public static IBlockPattern createReservePattern(MultiblockMachineDefinition definition) {
        Block[] casings = RESERVE_TIERS.stream().map(tier -> tier.tankTier().casing().get()).toArray(Block[]::new);
        return ExpandableMultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.RIGHT, RelativeDirection.BACK)
                .boundsProvider(GeyserHarvesterMk2Machine::scanReserveBounds)
                .constraintProvider(() -> List.of(
                        IntIntPair.of(CENTER_UP + 1, CENTER_UP + MAX_RADIUS + 1),
                        IntIntPair.of(-(CENTER_UP - 1), -(CENTER_UP - MAX_RADIUS - 1)),
                        IntIntPair.of(1, MAX_RADIUS + 1),
                        IntIntPair.of(1, MAX_RADIUS + 1),
                        IntIntPair.of(-(CENTER_BACK - 1), -(CENTER_BACK - MAX_RADIUS - 1)),
                        IntIntPair.of(CENTER_BACK + 1, CENTER_BACK + MAX_RADIUS + 1)))
                .where('E', blocks(casings))
                .where('W', blocks(TFGBlocks_Casings.DYNAMIC_TANK_WALL.get())
                        .or(blockTag(Tags.Blocks.GLASS)))
                .where('#', air())
                .predicateProvider(GeyserHarvesterMk2Machine::getReservePredicateKey)
                .build();
    }

    /**
     * The box in the pattern is exactly the shell of the tank.
     * The bounds are the faces from the controller.
     */

    public static IntList scanReserveBounds(Level level, BlockPos.MutableBlockPos pos, Direction front,
            Direction upwards) {
        int[] extents = scanInterior(level, pos.immutable(), front, upwards);
        if (extents == null)
            extents = new int[6];

        int[] bounds = new int[6];
        bounds[UP] = CENTER_UP + extents[UP] + 1;
        bounds[DOWN] = -(CENTER_UP - extents[DOWN] - 1);
        bounds[LEFT] = extents[LEFT] + 1;
        bounds[RIGHT] = extents[RIGHT] + 1;
        bounds[FRONT] = -(CENTER_BACK - extents[FRONT] - 1);
        bounds[BACK] = CENTER_BACK + extents[BACK] + 1;
        return new IntArrayList(bounds);
    }

    /**
     * @return air blocks from the center in each direction (indexed by RelativeDirection) and null if the center isn't air
     */

    @Nullable
    private static int[] scanInterior(Level level, BlockPos controllerPos, Direction front, Direction upwards) {
        Direction up = RelativeDirection.UP.getRelativeFacing(front, upwards, false);
        Direction right = RelativeDirection.RIGHT.getRelativeFacing(front, upwards, false);
        Direction back = RelativeDirection.BACK.getRelativeFacing(front, upwards, false);

        BlockPos center = controllerPos.relative(back, CENTER_BACK).relative(up, CENTER_UP);
        if (!level.isEmptyBlock(center))
            return null;

        int[] extents = new int[6];
        extents[UP] = countAir(level, center, up);
        extents[DOWN] = countAir(level, center, up.getOpposite());
        extents[LEFT] = countAir(level, center, right.getOpposite());
        extents[RIGHT] = countAir(level, center, right);
        extents[FRONT] = countAir(level, center, back.getOpposite());
        extents[BACK] = countAir(level, center, back);
        return extents;
    }

    private static int countAir(Level level, BlockPos start, Direction dir) {
        var pos = start.mutable();
        int count = 0;
        while (count < MAX_RADIUS && level.isEmptyBlock(pos.move(dir)))
            count++;
        return count;
    }

    private static char getReservePredicateKey(BlockPos pos, List<Integer> bounds) {
        int faces = 0;
        if (pos.getX() == bounds.get(UP) || pos.getX() == -bounds.get(DOWN))
            faces++;
        if (pos.getY() == bounds.get(RIGHT) || pos.getY() == -bounds.get(LEFT))
            faces++;
        if (pos.getZ() == bounds.get(BACK) || pos.getZ() == -bounds.get(FRONT))
            faces++;

        return switch (faces) {
            case 0 -> '#';
            case 1 -> 'W';
            default -> 'E';
        };
    }

    // Same layout as DynamicTankMachine#interior
    private int[] interiorCorners(int[] extents) {
        Direction up = RelativeDirection.UP.getRelativeFacing(getFrontFacing(), getUpwardsFacing(), false);
        Direction right = RelativeDirection.RIGHT.getRelativeFacing(getFrontFacing(), getUpwardsFacing(), false);
        Direction back = RelativeDirection.BACK.getRelativeFacing(getFrontFacing(), getUpwardsFacing(), false);
        BlockPos center = BlockPos.ZERO.relative(back, CENTER_BACK).relative(up, CENTER_UP);
        BlockPos a = center.relative(up, -extents[DOWN]).relative(right, -extents[LEFT]).relative(back, -extents[FRONT]);
        BlockPos b = center.relative(up, extents[UP]).relative(right, extents[RIGHT]).relative(back, extents[BACK]);
        return new int[] {
                Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ())
        };
    }

    /*
     * GUI
     */

    @Override
    public List<IWidget> getWidgetsForDisplay(PanelSyncManager syncManager) {
        List<IWidget> widgets = super.getWidgetsForDisplay(syncManager);

        IntSyncValue reserveTierSync = new IntSyncValue(this::getReserveTier);
        syncManager.syncValue("geyserReserveTier", reserveTierSync);

        if (!isFormed())
            return widgets;

        widgets.add(Text.lang("tfg.machine.geyser_harvester.reserve_not_formed").withStyle(ChatFormatting.RED).asWidget()
                .tooltip(t -> t.addLine(Text.lang("tfg.machine.geyser_harvester.reserve_not_formed.tooltip")
                        .withStyle(ChatFormatting.GRAY)))
                .setEnabledIf(w -> reserveTierSync.getIntValue() < 0));

        widgets.add(Text.dynamic(() -> {
            int tier = reserveTierSync.getIntValue();
            Component name = tier < 0 || tier >= RESERVE_TIERS.size() ? Component.empty()
                    : RESERVE_TIERS.get(tier).tankTier().casing().get().getName().copy()
                            .withStyle(ChatFormatting.AQUA);
            return Component.translatable("tfg.machine.geyser_harvester.reserve_tank", name)
                    .withStyle(ChatFormatting.GRAY);
        }).asWidget()
                .setEnabledIf(w -> reserveTierSync.getIntValue() >= 0));

        return widgets;
    }

    /*
     * Reserve
     */

    private class ControllerReserve implements IGeyserReserve {

        private CustomFluidTank geyserStorage() {
            return reserveTank.getStorages()[0];
        }

        private CustomFluidTank degradedStorage() {
            return reserveTank.getStorages()[1];
        }

        @Override
        public long getGeyserFluidAmount() {
            return geyserStorage().getFluidAmount();
        }

        @Override
        public long getDegradedFluidAmount() {
            return degradedStorage().getFluidAmount();
        }

        @Override
        public long fillGeyserFluid(Fluid fluid, long amount, FluidAction action) {
            return geyserStorage().fill(new FluidStack(fluid, GTMath.saturatedCast(amount)), action);
        }

        @Override
        public long degrade(Fluid degradedFluid, long amount) {
            var geyser = geyserStorage();
            var degraded = degradedStorage();
            int moved = (int) Math.min(amount, geyser.getFluidAmount());
            moved = degraded.fill(new FluidStack(degradedFluid, moved), FluidAction.SIMULATE);
            if (moved <= 0)
                return 0;

            geyser.drain(moved, FluidAction.EXECUTE);
            degraded.fill(new FluidStack(degradedFluid, moved), FluidAction.EXECUTE);
            return moved;
        }
    }
}
