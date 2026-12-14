package su.terrafirmagreg.core.common.tfgt.geyser;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/**
 * Every geyser state of a dimension is indexed by the position of the geyser block.
 * Basically works like BedrockFluidVeinSavedData with one instance per level.
 */

public class GeyserSavedData extends SavedData {

    public static final String DATA_ID = "tfg_geysers";

    private final Long2ObjectMap<GeyserState> geysers = new Long2ObjectOpenHashMap<>();

    public static GeyserSavedData getOrCreate(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(GeyserSavedData::new, GeyserSavedData::new, DATA_ID);
    }

    public GeyserSavedData() {
    }

    public GeyserSavedData(CompoundTag tag) {
        ListTag list = tag.getList("geysers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            GeyserState state = GeyserState.load(entry.getCompound("state"));
            if (state != null)
                geysers.put(entry.getLong("pos"), state);
        }
    }

    @Nullable
    public GeyserState get(BlockPos geyserPos) {
        return geysers.get(geyserPos.asLong());
    }

    /**
     * Gets the state of the geyser or creates a new dormant one.
     */

    public GeyserState getOrCreate(BlockPos geyserPos, GeyserType type, RandomSource random) {
        long key = geyserPos.asLong();
        GeyserState state = geysers.get(key);
        if (state == null || state.getType() != type) {
            state = GeyserState.create(type, random);
            geysers.put(key, state);
            setDirty();
        }
        return state;
    }

    public void remove(BlockPos geyserPos) {
        if (geysers.remove(geyserPos.asLong()) != null)
            setDirty();
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        ListTag list = new ListTag();
        for (var entry : geysers.long2ObjectEntrySet()) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putLong("pos", entry.getLongKey());
            entryTag.put("state", entry.getValue().save());
            list.add(entryTag);
        }
        tag.put("geysers", list);
        return tag;
    }
}
