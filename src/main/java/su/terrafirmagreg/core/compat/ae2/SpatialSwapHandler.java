package su.terrafirmagreg.core.compat.ae2;

import java.util.Arrays;
import java.util.HashSet;

import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.multiblock.MultiblockWorldSavedData;
import com.gregtechceu.gtceu.api.multiblock.pattern.PatternState;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

import appeng.api.movable.SpatialSwapEvent;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

import su.terrafirmagreg.core.common.environment.EnvironmentSystem;
import su.terrafirmagreg.core.common.perf.SupportCache;

public final class SpatialSwapHandler {

    public static void onSpatialSwap(SpatialSwapEvent event) {
        var level = event.getLevel();
        var changed = new LongOpenHashSet();
        var chunks = new HashSet<ChunkPos>();
        for (var pos : event.getChangedPositions()) {
            if (changed.add(pos.asLong())) {
                chunks.add(new ChunkPos(pos));
            }
        }

        var supportCache = SupportCache.forLevel(level);
        var environment = EnvironmentSystem.getManager(level);
        var savedData = MultiblockWorldSavedData.getOrCreate(level);
        var patterns = new HashSet<PatternState>();
        for (var chunk : chunks) {
            supportCache.evictChunk(chunk.x, chunk.z);
            environment.onChunkLoad(chunk);
            patterns.addAll(Arrays.asList(savedData.getPatternsInChunk(chunk)));
        }

        var checked = new HashSet<MultiblockControllerMachine>();
        for (var pattern : patterns) {
            var controller = pattern.getController();
            if (controller == null || controller.isRemoved() || checked.contains(controller)) {
                continue;
            }
            var pos = findChangedPos(pattern, changed);
            if (pos != null) {
                checked.add(controller);
                pattern.onBlockStateChanged(pos, Blocks.AIR.defaultBlockState(), level.getBlockState(pos));
            }
        }
    }

    private static BlockPos findChangedPos(PatternState pattern, LongSet changed) {
        var controllerPos = pattern.getControllerPos();
        for (long pos : pattern.getCache().keySet()) {
            if (changed.contains(pos) && (controllerPos == null || pos != controllerPos.asLong())) {
                return BlockPos.of(pos);
            }
        }
        return null;
    }
}
