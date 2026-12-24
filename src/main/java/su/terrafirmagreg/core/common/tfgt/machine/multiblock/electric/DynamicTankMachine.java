package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.IPropertyFluidFilter;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.fluids.PropertyFluidFilter;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.IMuiMachine;
import com.gregtechceu.gtceu.api.machine.mui.MachineUIPanel;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.multiblock.error.PatternStringError;
import com.gregtechceu.gtceu.api.multiblock.pattern.ExpandableMultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.api.transfer.fluid.IFluidHandlerModifiable;
import com.gregtechceu.gtceu.client.model.machine.MachineRenderState;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.mui.GTGuiTextures;
import com.gregtechceu.gtceu.common.mui.GTMuiWidgets;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTMath;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.common.Tags;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.factory.PosGuiData;
import brachy.modularui.screen.UISettings;
import brachy.modularui.utils.Alignment;
import brachy.modularui.value.sync.FluidSlotSyncHandler;
import brachy.modularui.value.sync.PanelSyncManager;
import brachy.modularui.widget.ParentWidget;
import brachy.modularui.widgets.TextWidget;
import brachy.modularui.widgets.layout.Flow;
import brachy.modularui.widgets.slot.FluidSlot;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIntPair;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import lombok.Getter;
import lombok.Setter;

import su.terrafirmagreg.core.api.pattern.TFGPredicates;
import su.terrafirmagreg.core.common.block.DynamicTankWallBlock;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Casings;
import su.terrafirmagreg.core.common.data.tfgt.multiblock.DynamicTank;

/**
 * The controller goes anywhere on the front face (except the edges) while the size is found by scanning the interior.
 * The casing tier only changes the capacity per block and the fluids the tank can hold.
 */

public class DynamicTankMachine extends MultiblockControllerMachine implements IMuiMachine {

    public static final int MAX_INTERIOR = 9;

    private static final int UP = RelativeDirection.UP.ordinal();
    private static final int DOWN = RelativeDirection.DOWN.ordinal();
    private static final int LEFT = RelativeDirection.LEFT.ordinal();
    private static final int RIGHT = RelativeDirection.RIGHT.ordinal();
    private static final int BACK = RelativeDirection.BACK.ordinal();

    public record Tier(Supplier<? extends Block> casing, ResourceLocation casingTexture, boolean sidedTexture,
            int capacityPerBlock, @Nullable IPropertyFluidFilter filter) {
    }

    // Kept here and not in DynamicTank so the wall block can read it without registering the machine too early

    // spotless:off

    public static final List<Tier> TIERS = List.of(
            new Tier(GTBlocks.CASING_WOOD_WALL, GTCEu.id("block/casings/wood_wall"), true,
                    35 * 1000, new PropertyFluidFilter(340, false, false, false, false)),
            new Tier(GTBlocks.CASING_BRONZE_BRICKS, GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"), false,
                    75 * 1000, new PropertyFluidFilter(1696, true, false, false, false)),
            new Tier(GTBlocks.CASING_STEEL_SOLID, GTCEu.id("block/casings/solid/machine_casing_solid_steel"), false,
                    150 * 1000, null),
            new Tier(GTBlocks.CASING_ALUMINIUM_FROSTPROOF, GTCEu.id("block/casings/solid/machine_casing_frost_proof"), false,
                    300 * 1000, null),
            new Tier(GTBlocks.CASING_STAINLESS_CLEAN, GTCEu.id("block/casings/solid/machine_casing_clean_stainless_steel"), false,
                    600 * 1000, null),
            new Tier(GTBlocks.CASING_TITANIUM_STABLE, GTCEu.id("block/casings/solid/machine_casing_stable_titanium"), false,
                    1200 * 1000, null),
            new Tier(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST, GTCEu.id("block/casings/solid/machine_casing_robust_tungstensteel"), false,
                    2400 * 1000, null)
    );

    // spotless:on

    private final List<Tier> tiers;
    private final Map<Integer, Supplier<? extends Block>> casings = new HashMap<>();
    // Model property of the controller we need one variant per tier so the controller has a texture for all of them
    private final IntegerProperty tierProperty;

    public IFluidHandlerModifiable getTank() {
        return cache;
    }

    @SaveField
    @Getter
    @Setter
    private boolean isVoiding;

    @Getter
    @SyncToClient
    private long maxAmount = 0;
    protected final FluidCache cache;
    @SyncToClient
    @SaveField
    private final CustomFluidTank lockedFluid;

    @Getter
    @SyncToClient
    @SaveField
    protected FluidStack stored = FluidStack.EMPTY;
    @Getter
    @SyncToClient
    @SaveField
    protected long storedAmount = 0;

    @Nullable
    private IPropertyFluidFilter propertyFilter = null;

    @SyncToClient
    @Getter
    private int tier = -1;

    @SyncToClient
    @Getter
    private int[] interior = new int[6];

    private final List<NotifiableFluidTank> inputHatches = new ArrayList<>();
    private final List<NotifiableFluidTank> outputHatches = new ArrayList<>();
    @Nullable
    private TickableSubscription hatchSubscription = null;
    private final LongSet walls = new LongOpenHashSet();

    public DynamicTankMachine(BlockEntityCreationInfo info, List<Tier> tiers, IntegerProperty tierProperty) {
        super(info);
        this.tiers = tiers;
        this.tierProperty = tierProperty;
        for (int i = 0; i < tiers.size(); i++)
            casings.put(i, tiers.get(i).casing());

        this.cache = attachTrait(new FluidCache());
        this.lockedFluid = new CustomFluidTank(1000);
    }

    @Override
    public void formStructure(String substructureName) {
        super.formStructure(substructureName);

        // Every casing has to be the same tier but we don't check the faces
        int newTier = -1;
        walls.clear();
        for (var entry : patternStates.get(substructureName).getCache().long2ObjectEntrySet()) {
            Block block = entry.getValue().getBlockState().getBlock();
            if (block instanceof DynamicTankWallBlock) {
                walls.add(entry.getLongKey());
                continue;
            }
            int blockTier = TFGPredicates.getCasingTier(casings, block);
            if (blockTier == -1)
                continue;
            if (newTier == -1) {
                newTier = blockTier;
            } else if (blockTier != newTier) {
                failFormation(substructureName, Component.translatable("tfg.multiblock.pattern.error.dynamic_tank.mixed_casing_tiers"));
                return;
            }
        }

        var bounds = scanBounds(getLevel(), getBlockPos().mutable(), getFrontFacing(), getUpwardsFacing());
        int height = bounds.getInt(UP) + bounds.getInt(DOWN) - 1;
        int width = bounds.getInt(LEFT) + bounds.getInt(RIGHT) - 1;
        int depth = bounds.getInt(BACK) - 1;

        // The scan is capped per direction but the controller doesn't have to be centered
        if (height > MAX_INTERIOR || width > MAX_INTERIOR || depth > MAX_INTERIOR) {
            failFormation(substructureName, Component.translatable("tfg.predicate_error.dynamic_tank.too_large", MAX_INTERIOR));
            return;
        }

        tier = newTier;
        getSyncDataHolder().markClientSyncFieldDirty("tier");
        updateTierRenderState();
        updateWalls(tier + 1);

        propertyFilter = tiers.get(tier).filter();
        maxAmount = (long) height * width * depth * tiers.get(tier).capacityPerBlock();
        getSyncDataHolder().markClientSyncFieldDirty("maxAmount");
        storedAmount = Math.min(storedAmount, maxAmount);
        onFluidChanged();

        Direction up = RelativeDirection.UP.getRelativeFacing(getFrontFacing(), getUpwardsFacing(), false);
        Direction right = RelativeDirection.RIGHT.getRelativeFacing(getFrontFacing(), getUpwardsFacing(), false);
        Direction back = RelativeDirection.BACK.getRelativeFacing(getFrontFacing(), getUpwardsFacing(), false);
        BlockPos a = BlockPos.ZERO
                .relative(up, 1 - bounds.getInt(DOWN))
                .relative(right, 1 - bounds.getInt(LEFT))
                .relative(back, 1);
        BlockPos b = BlockPos.ZERO
                .relative(up, bounds.getInt(UP) - 1)
                .relative(right, bounds.getInt(RIGHT) - 1)
                .relative(back, bounds.getInt(BACK) - 1);
        interior = new int[] {
                Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ())
        };
        getSyncDataHolder().markClientSyncFieldDirty("interior");

        stopHatches();
        for (MultiblockPartMachine part : getParts()) {
            for (var handlerList : part.getRecipeHandlers()) {
                var fluidCap = handlerList.getCapability(FluidRecipeCapability.CAP);
                if (fluidCap.isEmpty() || !(fluidCap.get(0) instanceof NotifiableFluidTank hatchTank))
                    continue;

                if (handlerList.getHandlerIO().support(IO.IN)) {
                    inputHatches.add(hatchTank);
                } else if (handlerList.getHandlerIO().support(IO.OUT)) {
                    outputHatches.add(hatchTank);
                }
            }
        }
        if (!inputHatches.isEmpty() || !outputHatches.isEmpty())
            hatchSubscription = subscribeServerTick(this::transferHatches);
    }

    @Override
    public void invalidateStructure(String substructureName) {
        super.invalidateStructure(substructureName);
        stopHatches();
        updateWalls(0);
        walls.clear();
        tier = -1;
        updateTierRenderState();
        getSyncDataHolder().markClientSyncFieldDirty("tier");
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        stopHatches();
    }

    private void failFormation(String substructureName, Component error) {
        patternStates.get(substructureName).setError(new PatternStringError(error));
        invalidateStructure(substructureName);
    }

    private void updateTierRenderState() {
        MachineRenderState renderState = getRenderState();
        if (renderState == null)
            return;
        if (renderState.hasProperty(tierProperty))
            setRenderState(renderState.setValue(tierProperty, tier + 1));
    }

    private void updateWalls(int wallTier) {
        if (isRemote())
            return;
        for (long pos : walls) {
            BlockPos blockPos = BlockPos.of(pos);
            BlockState state = getLevel().getBlockState(blockPos);
            if (state.hasProperty(DynamicTankWallBlock.TANK_TIER) && state.getValue(DynamicTankWallBlock.TANK_TIER) != wallTier) {
                getLevel().setBlock(blockPos, state.setValue(DynamicTankWallBlock.TANK_TIER, wallTier),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    // Same as MetaMachine but the CTM compares appearances so the controller has to look like the casing of its tier

    @Override
    public BlockState getBlockAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side,
            @Nullable BlockState sourceState, @Nullable BlockPos sourcePos) {
        var appearance = getCoverContainer().getBlockAppearance(state, level, pos, side, sourceState, sourcePos);
        if (appearance != null)
            return appearance;
        return getCasingState();
    }

    // Allow to do partAppearance so the hatches look like the casing tier

    public BlockState getCasingState() {
        if (tier < 0)
            return TFGBlocks_Casings.DYNAMIC_TANK_WALL.get().defaultBlockState();
        return tiers.get(tier).casing().get().defaultBlockState();
    }

    private void stopHatches() {
        unsubscribe(hatchSubscription);
        hatchSubscription = null;
        inputHatches.clear();
        outputHatches.clear();
    }

    private void transferHatches() {
        for (var hatch : inputHatches) {
            for (int i = 0; i < hatch.getTanks(); i++) {
                FluidStack fluid = hatch.getFluidInTank(i);
                if (fluid.isEmpty())
                    continue;
                int accepted = cache.fill(fluid.copy(), IFluidHandler.FluidAction.SIMULATE);
                if (accepted <= 0)
                    continue;
                cache.fill(hatch.drainInternal(new FluidStack(fluid, accepted), IFluidHandler.FluidAction.EXECUTE),
                        IFluidHandler.FluidAction.EXECUTE);
            }
        }

        for (var hatch : outputHatches) {
            FluidStack fluid = cache.getFluidInTank(0);
            if (fluid.isEmpty())
                return;
            int accepted = hatch.fillInternal(fluid.copy(), IFluidHandler.FluidAction.SIMULATE);
            if (accepted <= 0)
                continue;
            hatch.fillInternal(cache.drain(accepted, IFluidHandler.FluidAction.EXECUTE),
                    IFluidHandler.FluidAction.EXECUTE);
        }
    }

    // Copied from QuantumTankMachine
    protected void onFluidChanged() {
        if (!isRemote()) {
            getSyncDataHolder().markClientSyncFieldDirty("storedAmount");
            getSyncDataHolder().markClientSyncFieldDirty("stored");
        }
    }

    public boolean isLocked() {
        return !lockedFluid.isEmpty();
    }

    protected void setLocked(boolean locked) {
        if (!stored.isEmpty() && locked) {
            var copied = new FluidStack(stored, 1000);
            lockedFluid.setFluid(copied);
        } else if (!locked) {
            lockedFluid.setFluid(FluidStack.EMPTY);
        }
        getSyncDataHolder().markClientSyncFieldDirty("lockedFluid");
    }

    public FluidStack getLockedFluid() {
        return lockedFluid.getFluid();
    }

    @Override
    @Nullable
    public IFluidHandlerModifiable getFluidHandlerCap(@Nullable Direction side, boolean useCoverCapability) {
        if (isFormed())
            return super.getFluidHandlerCap(side, useCoverCapability);
        return null;
    }

    // GUI

    @Override
    public void buildMainUI(ParentWidget<?> mainWidget, PosGuiData guiData, PanelSyncManager syncManager,
            UISettings settings) {
        if (!isFormed()) {
            mainWidget.child(getMainTextPanel(syncManager).margin(4, 2));
            return;
        }

        mainWidget.child(Flow.col()
                .width(MachineUIPanel.DEFAULT_CONTENT_WIDTH)
                .height(MachineUIPanel.DEFAULT_CONTENT_HEIGHT)
                .mainAxisAlignment(Alignment.MainAxis.CENTER)
                .childPadding(4)
                .child(new TextWidget<>(Text.dynamic(this::getFluidNameText))
                        .horizontalCenter())
                .child(new TextWidget<>(Text.dynamic(this::getFluidAmountText))
                        .horizontalCenter())
                .child(Flow.row()
                        .childPadding(2)
                        .coverChildren()
                        .child(new FluidSlot()
                                .name("lockedFluid")
                                .syncHandler(new FluidSlotSyncHandler(lockedFluid).phantom(true))
                                .alwaysShowFull(true)
                                .tooltip(t -> t.addLine("Locked Fluid")))
                        .child(GTMuiWidgets.createToggleButton(this::isLocked, this::setLocked,
                                GTGuiTextures.BUTTON_LOCK, "gtceu.gui.fluid_lock.tooltip"))
                        .child(GTMuiWidgets.createToggleButton(this::isVoiding, this::setVoiding,
                                GTGuiTextures.BUTTON_VOID, "gtceu.gui.fluid_voiding_partial.tooltip"))
                        .child(new FluidSlot()
                                .name("regularFluid")
                                .syncHandler(new FluidSlotSyncHandler(new FluidCacheTankWrapper(cache))
                                        .canFillSlot(true)))));
    }

    private Component getFluidNameText() {
        return stored.isEmpty() ? Component.translatable("gtceu.fluid.empty") : stored.getDisplayName();
    }

    private Component getFluidAmountText() {
        return Component.literal(FormattingUtil.formatBuckets(storedAmount) + " / " +
                FormattingUtil.formatBuckets(maxAmount));
    }

    public static IBlockPattern createPattern(MultiblockMachineDefinition definition, List<Tier> tiers) {
        Block[] casingBlocks = tiers.stream().map(t -> t.casing().get()).toArray(Block[]::new);
        int small = MAX_INTERIOR / 2;
        int large = MAX_INTERIOR - small + 1;
        return ExpandableMultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.RIGHT, RelativeDirection.BACK)
                .boundsProvider(DynamicTankMachine::scanBounds)
                .constraintProvider(() -> List.of(
                        IntIntPair.of(1, small), IntIntPair.of(1, large),
                        IntIntPair.of(1, small), IntIntPair.of(1, large),
                        IntIntPair.of(0, 0), IntIntPair.of(2, MAX_INTERIOR + 1)))
                .where('X', controller(definition))
                .where('E', blocks(casingBlocks))
                .where('W', blocks(TFGBlocks_Casings.DYNAMIC_TANK_WALL.get())
                        .or(blockTag(Tags.Blocks.GLASS))
                        .or(blocks(DynamicTank.DYNAMIC_TANK_VALVE.getBlock()))
                        .or(abilities(PartAbility.IMPORT_FLUIDS, PartAbility.EXPORT_FLUIDS)))
                .where('#', air())
                .predicateProvider(DynamicTankMachine::getPredicateKey)
                .build();
    }

    // Scans from the block behind the controller so the controller can't be on an edge

    public static IntList scanBounds(Level level, BlockPos.MutableBlockPos pos, Direction front, Direction upwards) {
        Direction up = RelativeDirection.UP.getRelativeFacing(front, upwards, false);
        Direction right = RelativeDirection.RIGHT.getRelativeFacing(front, upwards, false);
        Direction back = RelativeDirection.BACK.getRelativeFacing(front, upwards, false);

        BlockPos start = pos.move(back).immutable();
        if (!level.isEmptyBlock(start))
            return new IntArrayList(new int[] { 1, 1, 1, 1, 0, 2 });

        return new IntArrayList(new int[] {
                countAir(level, start, up) + 1,
                countAir(level, start, up.getOpposite()) + 1,
                countAir(level, start, right.getOpposite()) + 1,
                countAir(level, start, right) + 1,
                0,
                countAir(level, start, back) + 2
        });
    }

    private static int countAir(Level level, BlockPos start, Direction dir) {
        var pos = start.mutable();
        int count = 0;
        while (count < MAX_INTERIOR - 1 && level.isEmptyBlock(pos.move(dir)))
            count++;
        return count;
    }

    private static char getPredicateKey(BlockPos pos, List<Integer> bounds) {
        if (pos.equals(BlockPos.ZERO))
            return 'X';

        int faces = 0;
        if (pos.getX() == bounds.get(UP) || pos.getX() == -bounds.get(DOWN))
            faces++;
        if (pos.getY() == bounds.get(RIGHT) || pos.getY() == -bounds.get(LEFT))
            faces++;
        if (pos.getZ() == 0 || pos.getZ() == bounds.get(BACK))
            faces++;

        return switch (faces) {
            case 0 -> '#';
            case 1 -> 'W';
            default -> 'E';
        };
    }

    protected class FluidCache extends MachineTrait implements IFluidHandlerModifiable {

        private final Predicate<FluidStack> filter = f -> (!isLocked() || getLockedFluid().isFluidEqual(f)) &&
                (propertyFilter == null || propertyFilter.test(f));

        public FluidCache() {
            super();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return new FluidStack(stored, GTMath.saturatedCast(storedAmount));
        }

        @Override
        public void setFluidInTank(int tank, FluidStack stack) {
            stored = stack.isEmpty() ? FluidStack.EMPTY : new FluidStack(stack, 1000);
            storedAmount = stack.isEmpty() ? 0 : Math.min(maxAmount, stack.getAmount());
            onFluidChanged();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            long free = isVoiding ? Long.MAX_VALUE : maxAmount - storedAmount;
            long canFill = 0;
            if ((stored.isEmpty() || stored.isFluidEqual(resource)) && filter.test(resource)) {
                canFill = Math.min(resource.getAmount(), free);
            }
            if (action.execute() && canFill > 0) {
                if (stored.isEmpty())
                    stored = new FluidStack(resource, 1000);
                storedAmount = Math.min(maxAmount, storedAmount + canFill);
                onFluidChanged();
            }
            return (int) canFill;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (stored.isEmpty())
                return FluidStack.EMPTY;
            long toDrain = Math.min(storedAmount, maxDrain);
            var copy = new FluidStack(stored, (int) toDrain);
            if (action.execute() && toDrain > 0) {
                storedAmount -= toDrain;
                if (storedAmount == 0)
                    stored = FluidStack.EMPTY;
                onFluidChanged();
            }
            return copy.isEmpty() ? FluidStack.EMPTY : copy;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!resource.isFluidEqual(stored))
                return FluidStack.EMPTY;
            return drain(resource.getAmount(), action);
        }

        @Override
        public int getTankCapacity(int tank) {
            return GTMath.saturatedCast(maxAmount);
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return filter.test(stack);
        }
    }

    protected class FluidCacheTankWrapper implements IFluidTank {

        private final FluidCache cache;

        public FluidCacheTankWrapper(FluidCache cache) {
            this.cache = cache;
        }

        @Override
        public FluidStack getFluid() {
            return cache.getFluidInTank(0);
        }

        @Override
        public int getFluidAmount() {
            return cache.getFluidInTank(0).getAmount();
        }

        @Override
        public int getCapacity() {
            return cache.getTankCapacity(0);
        }

        @Override
        public boolean isFluidValid(FluidStack fluidStack) {
            return cache.isFluidValid(0, fluidStack);
        }

        @Override
        public int fill(FluidStack fluidStack, IFluidHandler.FluidAction fluidAction) {
            return cache.fill(fluidStack, fluidAction);
        }

        @Override
        public FluidStack drain(int i, IFluidHandler.FluidAction fluidAction) {
            return cache.drain(i, fluidAction);
        }

        @Override
        public FluidStack drain(FluidStack fluidStack, IFluidHandler.FluidAction fluidAction) {
            return cache.drain(fluidStack, fluidAction);
        }
    }
}
