package net.dries007.tfc.util.tracker;

import net.dries007.tfc.TerraFirmaCraft;
import net.dries007.tfc.client.TFCSounds;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.entities.misc.TFCFallingBlockEntity;
import net.dries007.tfc.common.recipes.CollapseRecipe;
import net.dries007.tfc.common.recipes.inventory.BlockInventory;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.Support;
import net.dries007.tfc.util.events.CollapseEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.ListTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Class that deals with collapse logic only - so that transformation logic (check CollapseRecipe) is decoupled from
 * the actual logic that deals with collapses
 */
public class CollapseTracker implements INBTSerializable<ListTag> {

    private final Level level;
    private final List<Collapse> collapsesInProgress;

    public CollapseTracker(Level level)
    {
        this.level = level;// inherits the level from WorldTracker
        this.collapsesInProgress = new ArrayList<>();
    }

    public void tick()
    {
        if (!collapsesInProgress.isEmpty() && level.getRandom().nextInt(10) == 0)
        {
            for (Collapse collapse : collapsesInProgress)
            {
                tickCollapse(level, collapse);
            }
            collapsesInProgress.removeIf(collapse -> collapse.nextPositions.isEmpty());
        }
    }

    public static void tickCollapse(Level level, Collapse collapse)
    {
        Set<BlockPos> updatedPositions = new HashSet<>();
        for (BlockPos posAt : collapse.nextPositions)
        {
            // Check the current position for collapsing
            BlockState stateAt = level.getBlockState(posAt);
            if (
                    Helpers.isBlock(stateAt, TFCTags.Blocks.CAN_COLLAPSE) &&
                    TFCFallingBlockEntity.canFallInDirection(level, posAt, Direction.DOWN) &&
                    posAt.distSqr(collapse.centerPos) < collapse.radiusSquared &&
                    level.getRandom().nextFloat() < TFCConfig.SERVER.collapsePropagateChance.get()
            )
            {
                if (CollapseTracker.collapseBlock(level, posAt, stateAt))
                {
                    // This column has started to collapse. Mark the next block above as unstable for the "follow up"
                    updatedPositions.add(posAt.above());
                }
            }
        }
        collapse.nextPositions.clear();
        if (!updatedPositions.isEmpty())
        {
            level.playSound(null, collapse.centerPos, TFCSounds.ROCK_SLIDE_SHORT.get(), SoundSource.BLOCKS, 0.6f, 1.0f);
            collapse.nextPositions.addAll(updatedPositions);
            collapse.radiusSquared *= 0.8; // lower radius each successive time
        }
    }

    public void addCollapseData(Collapse collapse)
    {
        collapsesInProgress.add(collapse);
        MinecraftForge.EVENT_BUS.post(new CollapseEvent(level, collapse.centerPos, collapse.nextPositions, collapse.radiusSquared, false));
    }

    public void addCollapsePositions(BlockPos centerPos, Collection<BlockPos> positions)
    {
        List<BlockPos> collapsePositions = new ArrayList<>();
        double maxRadiusSquared = 0;
        for (BlockPos pos : positions)
        {
            double distSquared = pos.distSqr(centerPos);
            if (distSquared > maxRadiusSquared)
            {
                maxRadiusSquared = distSquared;
            }
            if (level.getRandom().nextFloat() < TFCConfig.SERVER.collapseExplosionPropagateChance.get())
            {
                collapsePositions.add(pos.above()); // Check the above position
            }
        }
        addCollapseData(new Collapse(centerPos, collapsePositions, maxRadiusSquared));
    }

    /**
     * Called to attempt to trigger a collapse, from when a player mines a block.
     *
     * @return true if a collapse occurred.
     */
    @SuppressWarnings("deprecation") // Level.isAreaLoaded
    public static boolean tryTriggerCollapse(Level level, BlockPos pos)
    {
        if (!TFCConfig.SERVER.enableBlockCollapsing.get())
            return false;

        final RandomSource random = level.getRandom();
        if (!(!level.isClientSide() && level.isAreaLoaded(pos, 32)))
            return false;
        final boolean realCollapse = random.nextFloat() < TFCConfig.SERVER.collapseTriggerChance.get(),
                fakeCollapse = !realCollapse && random.nextFloat() < TFCConfig.SERVER.collapseFakeTriggerChance.get();
        if (!(realCollapse || fakeCollapse))
            return false;

        // Random radius
        final int radX = (random.nextInt(5) + 4) / 2;
        final int radY = (random.nextInt(3) + 2) / 2;
        final int radZ = (random.nextInt(5) + 4) / 2;

        final List<BlockPos> fakeCollapseStarts = new ArrayList<>();
        for (BlockPos checking : Support.findUnsupportedPositions(level, pos.offset(-radX, -radY, -radZ), pos.offset(radX, radY, radZ))) // 9x5x9 max
        {
            // Exclude the position being mined, as it's done before the mining is completed, which is unintuitive
            if (checking.equals(pos) || !canStartCollapse(level, checking))
                continue;

            if (fakeCollapse)
            {
                fakeCollapseStarts.add(checking.immutable());
                continue;
            }
            if (startCollapse(level, checking))
            {
                level.playSound(null, pos, TFCSounds.ROCK_SLIDE_LONG.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return true; // Don't need to check other blocks, regardless of if we managed to collapse any blocks.
        }

        if (fakeCollapseStarts.isEmpty())
            return false;

        // Play sound
        level.playSound(null, pos, TFCSounds.ROCK_SLIDE_LONG_FAKE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);

        final List<BlockPos> startsToDisplay = fakeCollapseStarts.size() < 4 ?
                fakeCollapseStarts :
                Helpers.uniqueRandomSample(fakeCollapseStarts, Math.min(12, 3 + random.nextInt(fakeCollapseStarts.size() - 3)), random);
        // Use startsToDisplay instead of fakeCollapseStarts to match the behavior of real collapses only providing 'effected' blocks
        MinecraftForge.EVENT_BUS.post(new CollapseEvent(level, pos, startsToDisplay, 0D, true));
        for (BlockPos start : startsToDisplay)
        {
            final BlockState fakeStartState = level.getBlockState(start);
            level.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, start, Block.getId(fakeStartState));
        }

        return false; // No collapse actually occurred, just a fake one
    }

    /**
     * Checks if a single block is possible to be the locus of a collapse
     */
    public static boolean canStartCollapse(LevelAccessor level, BlockPos pos)
    {
        final BlockPos posBelow = pos.below();
        final BlockState state = level.getBlockState(pos);
        final BlockState stateBelow = level.getBlockState(posBelow);
        return Helpers.isBlock(state, TFCTags.Blocks.CAN_START_COLLAPSE)
                // If we can directly fall into this block (same as a single block collapse check), we can start a collapse
                && (TFCFallingBlockEntity.canFallThrough(level, posBelow, stateBelow, Direction.DOWN, state)
                // Or, if the block directly below isn't quite a solid block - stuff like upwards facing slabs n stairs can still cause collapses to start, since we can forcibly break them
                || !stateBelow.isCollisionShapeFullBlock(level, posBelow)
                // Finally, we want to include blocks that have a non-solid-supporting full block below them. As usually, these blocks can collapse themselves, and aren't alone enough to prevent a collapse.
                || Helpers.isBlock(stateBelow, TFCTags.Blocks.NOT_SOLID_SUPPORTING));
    }

    /**
     * Starts a collapse from a given location
     * - at this point, any supports are ignored completely.
     * - many more blocks can collapse, even if they can't trigger or start collapses.
     * - this is much more in-depth than previous implementations, and searches aggressively for next-tick collapse blocks
     *
     * @return {@code true} if any blocks started collapsing.
     */
    public static boolean startCollapse(Level level, BlockPos centerPos)
    {
        final RandomSource random = level.getRandom();
        final int radius = TFCConfig.SERVER.collapseMinRadius.get() + random.nextInt(TFCConfig.SERVER.collapseRadiusVariance.get());
        final int radiusSquared = radius * radius;
        final List<BlockPos> secondaryPositions = new ArrayList<>();

        TerraFirmaCraft.LOGGER.info("Collapse started at pos {}, with the block column {} -> (start: {}) -> {}",
                centerPos,
                level.getBlockState(centerPos.above()),
                level.getBlockState(centerPos),
                level.getBlockState(centerPos.below()));

        // Initially only scan on the bottom layer, and advance upwards
        for (BlockPos pos : BlockPos.betweenClosed(centerPos.offset(-radius, -4, -radius), centerPos.offset(radius, -4, radius)))
        {
            boolean foundEmpty = false; // If we've found a space to collapse into
            for (int y = 0; y <= 8; y++)
            {
                BlockPos posAt = pos.above(y);
                BlockState stateAt = level.getBlockState(posAt);
                final boolean condition = // due to short-circuit this works
                        foundEmpty && Helpers.isBlock(stateAt, TFCTags.Blocks.CAN_COLLAPSE) &&
                                posAt.distSqr(centerPos) < radiusSquared && random.nextFloat() < TFCConfig.SERVER.collapsePropagateChance.get() && // Check for a possible collapse
                                collapseBlock(level, posAt, stateAt, true); // Trigger destruction (!), since our previous check only was 'non-full-blocks'

                if (condition)
                {
                    // This column has started to collapse. Mark the next block above as unstable for the "follow up"
                    secondaryPositions.add(posAt.above());
                    break;
                }
                // Any non-solid block below might be a candidate for a collapse, since we just break stuff like slabs and stairs that would otherwise count as a solid surface above.
                foundEmpty = !stateAt.isCollisionShapeFullBlock(level, posAt);
            }
        }

        if (!secondaryPositions.isEmpty())
        {
            // Check tickCollapse method
            WorldTracker.get(level).addCollapseData(new Collapse(centerPos, secondaryPositions, radiusSquared));
        }

        return !secondaryPositions.isEmpty();
    }

    /**
     * Responsible for actually collapsing a singular block. Queries the collapse recipe, replaces the block, and spawns the falling block entity
     *
     * @return true if the collapse actually occurred
     */
    public static boolean collapseBlock(Level level, BlockPos pos, BlockState state)
    {
        return collapseBlock(level, pos, state, false);
    }

    public static boolean collapseBlock(Level level, BlockPos pos, BlockState state, boolean destroyBlockBelow)
    {
        final BlockInventory wrapper = new BlockInventory(pos, state);
        final CollapseRecipe recipe = CollapseRecipe.getRecipe(level, wrapper);
        if (recipe != null)
        {
            final BlockPos posBelow = pos.below();
            if (destroyBlockBelow && !TFCFallingBlockEntity.canFallThrough(level, posBelow, Direction.DOWN, Blocks.BEDROCK.defaultBlockState()))
            {
                // If we cannot fall through the pos below, yet we're trying to collapse this block, it's because we identified it as one we can bust through
                // So, once we know we are actually collapsing, now we break the block below.
                // If this check passes, it means the collapsing block will break the block below during it's collapse, so this extra destruction isn't needed.
                level.destroyBlock(posBelow, true);
            }
            final BlockState collapseState = recipe.getBlockCraftingResult(wrapper);
            level.setBlockAndUpdate(pos, collapseState); // Required as the falling block entity will replace the block in it's first tick
            level.addFreshEntity(new TFCFallingBlockEntity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, collapseState, 2.0f, 20));
            return true;
        }
        return false;
    }

    @Override
    public ListTag serializeNBT()
    {
        ListTag collapseNbt = new ListTag();
        for (Collapse collapse : collapsesInProgress)
        {
            collapseNbt.add(collapse.serializeNBT());
        }
        return collapseNbt;
    }

    @Override
    public void deserializeNBT(@Nullable ListTag collapseNbt)
    {
        if (collapseNbt != null)
        {
            collapsesInProgress.clear();
            for (int i = 0; i < collapseNbt.size(); i++)
            {
                collapsesInProgress.add(new Collapse(collapseNbt.getCompound(i)));
            }
        }
    }

}
