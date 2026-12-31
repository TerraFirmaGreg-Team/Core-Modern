package su.terrafirmagreg.core.common.environment;

import static su.terrafirmagreg.core.common.environment.FloodFillHelpers.*;
import static su.terrafirmagreg.core.common.environment.PassabilityChecker.PassableResult;

import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;

import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.data.tfgt.multiblock.Cleanroom;

/**
 * Flood fill algorithm for environment room detection.
 * Uses DFS with UP-first direction order for fast escape detection.
 */
public class FloodFill {

    /** How block passability is determined during a fill. */
    public enum PassMode {
        /** Doors, window panes and pipes can be passable. */
        DIRECTIONAL,

        /**
         * Only air, fluids and tfg:atmosphere_heat_passable count as passable.
         */
        PERMISSIVE
    }

    private FloodFill() {
    }

    /**
     * Performs a DFS flood fill starting from the given position.
     * Convenience overload for main-thread callers (commands, etc.)
     */
    public static RoomScan fill(Level level, BlockPos start, int maxBlocks, int maxHorizontalDimension) {
        return fill(new AsyncBlockReader((ServerLevel) level), start, maxBlocks, maxHorizontalDimension, PassMode.DIRECTIONAL);
    }

    /**
     * Performs a DFS flood fill starting from the given position.
     * Convenience overload for main-thread callers (commands, etc.)
     */
    public static RoomScan fill(Level level, BlockPos start, int maxBlocks, int maxHorizontalDimension, PassMode passMode) {
        return fill(new AsyncBlockReader((ServerLevel) level), start, maxBlocks, maxHorizontalDimension, passMode);
    }

    /**
     * Performs a DFS flood fill starting from the given position.
     *
     * @param reader                 Block reader (thread-safe for async use)
     * @param start                  Starting position (typically one block from machine)
     * @param maxBlocks              Maximum number of interior blocks we should find
     * @param maxHorizontalDimension Maximum horizontal distance this room can span, including walls (make sure it's in render distance)
     * @return RoomScan containing the room data
     */
    public static RoomScan fill(AsyncBlockReader reader, BlockPos start, int maxBlocks, int maxHorizontalDimension) {
        return fill(reader, start, maxBlocks, maxHorizontalDimension, PassMode.DIRECTIONAL);
    }

    /**
     * Performs a DFS flood fill starting from the given position.
     *
     * @param reader                 Block reader (thread-safe for async use)
     * @param start                  Starting position (typically one block from machine)
     * @param maxBlocks              Maximum number of interior blocks we should find
     * @param maxHorizontalDimension Maximum horizontal distance this room can span, including walls (make sure it's in render distance)
     * @param passMode               How block passability is determined ({@link PassMode#DIRECTIONAL} or {@link PassMode#PERMISSIVE})
     * @return RoomScan containing the room data
     */
    public static RoomScan fill(AsyncBlockReader reader, BlockPos start, int maxBlocks, int maxHorizontalDimension, PassMode passMode) {
        return fill(reader, start, maxBlocks, maxHorizontalDimension, passMode, LongSets.EMPTY_SET);
    }

    /**
     * Performs a DFS flood fill that never enters some positions.
     * It's called by the {@link Cleanroom} so only the doors can let atmosphere go through
     * @param walls Positions considered as solid
     */
    public static RoomScan fill(AsyncBlockReader reader, BlockPos start, int maxBlocks, int maxHorizontalDimension, PassMode passMode, LongSet walls) {
        State state = new State();

        // Init
        long startLong = start.asLong();
        state.addInteriorBlock(startLong);
        state.addEnvelopeBlock(startLong);
        queueNeighbors(state, start, startLong, ALL_DIRECTIONS);

        BlockPos.MutableBlockPos pos = start.mutable();

        // Main DFS loop
        while (!state.frontier.isEmpty()) {
            long posLong = state.frontier.popLong();

            // Skip if already processed
            if (state.envelope.contains(posLong) || walls.contains(posLong)) {
                continue;
            }

            pos.set(posLong);

            if (!state.updateAndCheckBounds(reader, pos, maxHorizontalDimension)) {
                return buildResult(state);
            }

            @Nullable
            BlockState blockState = reader.getBlockState(pos);
            if (blockState == null) {
                // Chunk not loaded
                state.hitUnloadedChunk = true;
                state.escapePoint = pos.immutable();
                return buildResult(state);
            }

            if (passMode == PassMode.PERMISSIVE) {
                if (blockState.isAir() || !blockState.getFluidState().isEmpty() || blockState.is(TFGTags.Blocks.AtmosphereHeatPassable)) {
                    state.addInteriorBlock(posLong);
                    if (state.interior.size() > maxBlocks) {
                        state.hitBlockLimit = true;
                        return buildResult(state);
                    }
                    queueNeighbors(state, pos, posLong, ALL_DIRECTIONS);
                } else {
                    state.addEnvelopeBlock(posLong);
                }
                continue;
            }

            PassableResult result = PassabilityChecker.isPassable(reader, pos, posLong, blockState, state.visitDirections);
            // Read PassableResult javadocs for more info
            switch (result) {
                case EMPTY:
                    state.addInteriorBlock(posLong);
                    if (state.interior.size() > maxBlocks) {
                        state.hitBlockLimit = true;
                        return buildResult(state);
                    }
                    queueNeighbors(state, pos, posLong, ALL_DIRECTIONS);
                    break;

                case FULL:
                    state.addEnvelopeBlock(posLong);
                    break;

                case NO_OPEN_FACES:
                case BLOCKED_WINDOW_PANE:
                    state.addPendingShellBlock(posLong);
                    state.removeQueuedDirections(posLong);
                    break;

                case OPEN_SILHOUETTE:
                case PASSABLE_WINDOW_PANE:
                    state.addInteriorBlock(posLong);
                    if (state.interior.size() > maxBlocks) {
                        state.hitBlockLimit = true;
                        return buildResult(state);
                    }
                    state.removePendingShellBlock(posLong);
                    queueAccessibleNeighbors(reader, state, pos, posLong, blockState);
                    break;

                case ALREADY_CHECKED:
                default:
            }
        }
        // Fill complete without escape
        return buildResult(state);
    }

    /** Add only the neighbors to the stack in directions where the outgoing face is not completely closed. */
    private static void queueAccessibleNeighbors(AsyncBlockReader reader, State state, BlockPos currentPos, long currentPosLong, BlockState blockState) {
        byte openFacesInward = PassabilityChecker.getPassInfo(reader, currentPos, blockState).openFaces();
        byte openFacesOutward = mirrorDirs(openFacesInward);
        queueNeighbors(state, currentPos, currentPosLong, openFacesOutward);
    }

    /** Add neighbors of the current block to the stack. */
    private static void queueNeighbors(State state, BlockPos currentPos, long currentPosLong, byte neighbors) {
        // Filter out the directions we came from to get to the current block
        byte visitDirections = state.visitDirections.get(currentPosLong);
        byte toQueue = subtractDirs(neighbors, mirrorDirs(visitDirections));

        for (int dirInt : mask2DFSDirections(toQueue)) {
            long neighborPosLong = relativeLong(currentPosLong, dirInt);
            if (state.envelope.contains(neighborPosLong))
                continue;
            state.markVisitDirection(neighborPosLong, dirInt);
            state.frontier.push(neighborPosLong);
        }
    }

    /** Build the final result from the current state. */
    private static RoomScan buildResult(State state) {
        state.envelope.addAll(state.pendingShell);
        state.pendingShell.clear();

        RoomScan.Status status;
        if (state.hitBlockLimit) {
            status = RoomScan.Status.BLOCK_LIMIT;
        } else if (state.hitBuildHeight) {
            status = RoomScan.Status.ESCAPED_BUILD_HEIGHT;
        } else if (state.hitDimensionLimit) {
            status = RoomScan.Status.ESCAPED_DIMENSION;
        } else if (state.hitUnloadedChunk) {
            status = RoomScan.Status.ESCAPED_UNLOADED;
        } else {
            status = RoomScan.Status.SEALED;
        }

        return new RoomScan(
                state.interior,
                state.envelope,
                status,
                state.escapePoint,
                null,
                state.getBounds(),
                state.touchedChunks);
    }

    /** Mutable state during a flood fill operation. */
    static class State {
        /** Interior blocks (passable blocks that are part of the room) */
        final LongOpenHashSet interior = new LongOpenHashSet();

        /** Union of walls and interior blocks, represents the entire room */
        final LongOpenHashSet envelope = new LongOpenHashSet();

        /** DFS frontier stack, aka blocks waiting to be processed */
        final LongArrayList frontier = new LongArrayList();

        /**
         * Direction-aware visited tracking for partial blocks.
         * Maps position to a bitmask of checked directions.
         */
        final Long2ByteOpenHashMap visitDirections = new Long2ByteOpenHashMap();

        /**
         * Partially passable blocks that have been visited from a closed direction, so they might be wall.
         * But they might still be visited from a different, open direction, and be interior instead.
         * Any blocks still here at the end of the flood fill become part of the wall.
         */
        final LongOpenHashSet pendingShell = new LongOpenHashSet();

        /** Chunks that we've reached during the fill. */
        Set<ChunkPos> touchedChunks = new HashSet<>();

        /** Position where the DFS reaches a termination condition */
        @Nullable
        BlockPos escapePoint = null;

        // Bounds tracking
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        // Termination flags
        boolean hitBlockLimit = false;
        boolean hitDimensionLimit = false;
        boolean hitBuildHeight = false;
        boolean hitUnloadedChunk = false;

        State() {
            visitDirections.defaultReturnValue((byte) 0);
        }

        /**
         * Add another direction from which we're visiting this block.
         * Note that this is not guaranteed to contain all visit directions,
         *  as this can get wiped when a block gets processed to prevent redundant checking.
         */
        void markVisitDirection(long posLong, int dirInt) {
            visitDirections.merge(posLong, int2byte(dirInt), FloodFillHelpers::unionDirs);
        }

        AABB getBounds() {
            if (envelope.isEmpty()) {
                return new AABB(0, 0, 0, 0, 0, 0);
            }
            return new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        }

        /**
         * Updates bounds to include the given position.
         * @return whether the position got processed without crossing any limits.
         */
        boolean updateAndCheckBounds(AsyncBlockReader reader, BlockPos pos, int maxHorizontalDimension) {
            touchedChunks.add(new ChunkPos(pos));

            if (pos.getX() < minX || pos.getX() > maxX || pos.getZ() < minZ || pos.getZ() > maxZ) {
                // Horizontal bounds expanded
                minX = Math.min(minX, pos.getX());
                maxX = Math.max(maxX, pos.getX());
                minZ = Math.min(minZ, pos.getZ());
                maxZ = Math.max(maxZ, pos.getZ());

                if (maxX - minX > maxHorizontalDimension
                        || maxZ - minZ > maxHorizontalDimension) {
                    hitDimensionLimit = true;
                    escapePoint = pos.immutable();
                    return false;
                }

                if (!reader.hasChunkAt(pos)) {
                    hitUnloadedChunk = true;
                    escapePoint = pos.immutable();
                    return false;
                }

            } else if (pos.getY() < minY || pos.getY() > maxY) {
                // Vertical bounds expanded
                minY = Math.min(minY, pos.getY());
                maxY = Math.max(maxY, pos.getY());

                if (reader.isOutsideBuildHeight(pos.getY())) {
                    hitBuildHeight = true;
                    escapePoint = pos.immutable();
                    return false;
                }
            }

            return true;
        }

        /** Interior blocks are also inside the envelope (full room) */
        void addInteriorBlock(long posLong) {
            interior.add(posLong);
            envelope.add(posLong);
        }

        void addEnvelopeBlock(long posLong) {
            envelope.add(posLong);
        }

        void addPendingShellBlock(long posLong) {
            pendingShell.add(posLong);
        }

        void removePendingShellBlock(long posLong) {
            pendingShell.remove(posLong);
        }

        void removeQueuedDirections(long posLong) {
            visitDirections.remove(posLong);
        }
    }
}
