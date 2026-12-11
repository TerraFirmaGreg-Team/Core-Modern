package su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.fluids.PropertyFluidFilter;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.error.PatternStringError;
import com.gregtechceu.gtceu.api.multiblock.pattern.ExpandableMultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.MultiblockTankMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIntPair;
import it.unimi.dsi.fastutil.ints.IntList;
import lombok.Getter;

/**
 * Multiblock tank with a variable size
 * The controller goes anywhere on the front face (except the edges) and the size is found by scanning the interior.
 * Extends {@link MultiblockTankMachine}
 */

public class DynamicTankMachine extends MultiblockTankMachine {

    public static final int MAX_INTERIOR = 13;
    public static final int MAX_VALVES = 8;
    public static final int FILL_STEPS = 100;

    // RelativeDirection order
    private static final int UP = RelativeDirection.UP.ordinal();
    private static final int DOWN = RelativeDirection.DOWN.ordinal();
    private static final int LEFT = RelativeDirection.LEFT.ordinal();
    private static final int RIGHT = RelativeDirection.RIGHT.ordinal();
    private static final int BACK = RelativeDirection.BACK.ordinal();

    private final int capacityPerBlock;

    // Interior relative to the controller {minX, minY, minZ, maxX, maxY, maxZ} inclusive
    @SyncToClient
    @Getter
    private int[] interior = new int[6];

    @SyncToClient
    @Getter
    private FluidStack renderFluid = FluidStack.EMPTY;

    @SyncToClient
    @Getter
    private int fillLevel = 0;

    public DynamicTankMachine(BlockEntityCreationInfo info, int capacityPerBlock, @Nullable PropertyFluidFilter filter) {
        super(info, capacityPerBlock, filter);
        this.capacityPerBlock = capacityPerBlock;
        getTank().addChangedListener(this::updateRenderFluid);
    }

    @Override
    public void formStructure(String substructureName) {
        super.formStructure(substructureName);

        var bounds = scanBounds(getLevel(), getBlockPos().mutable(), getFrontFacing(), getUpwardsFacing());
        int height = bounds.getInt(UP) + bounds.getInt(DOWN) - 1;
        int width = bounds.getInt(LEFT) + bounds.getInt(RIGHT) - 1;
        int depth = bounds.getInt(BACK) - 1;

        // The scan is capped per direction but the controller doesn't have to be centered
        if (height > MAX_INTERIOR || width > MAX_INTERIOR || depth > MAX_INTERIOR) {
            patternStates.get(substructureName).setError(new PatternStringError(
                    Component.translatable("tfg.predicate_error.dynamic_tank.too_large", MAX_INTERIOR)));
            invalidateStructure(substructureName);
            return;
        }

        var storage = getTank().getStorages()[0];
        int capacity = height * width * depth * capacityPerBlock;
        storage.setCapacity(capacity);
        // If the size of the tank is shrink we just void it
        if (storage.getFluidAmount() > capacity)
            storage.drain(storage.getFluidAmount() - capacity, IFluidHandler.FluidAction.EXECUTE);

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
        updateRenderFluid();
    }

    // Only the fluid type and a rounded fill level are synced so filling the tank doesn't send a packet every tick
    private void updateRenderFluid() {
        if (isRemote())
            return;

        var storage = getTank().getStorages()[0];
        FluidStack fluid = storage.getFluid();

        int level = storage.getCapacity() <= 0 ? 0 : (int) ((long) fluid.getAmount() * FILL_STEPS / storage.getCapacity());
        if (level == 0 && !fluid.isEmpty())
            level = 1;
        if (level != fillLevel) {
            fillLevel = level;
            getSyncDataHolder().markClientSyncFieldDirty("fillLevel");
        }

        if (!fluid.isFluidEqual(renderFluid)) {
            renderFluid = fluid.isEmpty() ? FluidStack.EMPTY : new FluidStack(fluid, 1);
            getSyncDataHolder().markClientSyncFieldDirty("renderFluid");
        }
    }

    /**
     * Pattern
     */

    public static IBlockPattern createPattern(MultiblockMachineDefinition definition, Block casing, Block glass, Block valve) {
        // Only used by the preview sliders the real limit is checked in formStructure working exactly like the Cleanroom
        int half = (MAX_INTERIOR + 1) / 2;
        return ExpandableMultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.RIGHT, RelativeDirection.BACK)
                .boundsProvider(DynamicTankMachine::scanBounds)
                .constraintProvider(() -> List.of(
                        IntIntPair.of(1, half), IntIntPair.of(1, half),
                        IntIntPair.of(1, half), IntIntPair.of(1, half),
                        IntIntPair.of(0, 0), IntIntPair.of(2, MAX_INTERIOR + 1)))
                .where('X', controller(definition))
                .where('E', blocks(casing))
                .where('W', blocks(casing, glass)
                        .and(blocks(valve).setMaxGlobalLimited(MAX_VALVES)))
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
        // Same as the cleanroom return the smallest size so the preview and auto build still work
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
}
