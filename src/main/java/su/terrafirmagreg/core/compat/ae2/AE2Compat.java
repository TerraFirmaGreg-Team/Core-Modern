package su.terrafirmagreg.core.compat.ae2;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.events.GridSpatialEvent;
import appeng.api.networking.spatial.ISpatialService;
import appeng.api.parts.PartModels;
import appeng.items.parts.PartModelsHelper;
import dev.ftb.mods.ftbchunks.api.ChunkTeamData;
import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.ClaimedChunkManager;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.api.FTBChunksProperties;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.property.PrivacyMode;

import su.terrafirmagreg.core.compat.ae2.provider.StorageProviderPart;
import su.terrafirmagreg.core.compat.ae2.terminal.OrderAmountMenu;
import su.terrafirmagreg.core.compat.ae2.terminal.OrderTerminalMenu;
import su.terrafirmagreg.core.compat.ae2.terminal.OrderTerminalPart;
import su.terrafirmagreg.core.compat.ae2.terminal.WOTMenu;

/**
 * Prevent Spatial IO events from affecting claimed chunks
 * Checks who owns the Spatial IO Port (who placed it or who owns the chunk),
 *  and checks if that person is allowed to affect the claimed chunks.
 */
public class AE2Compat {

    public static void registerEvents() {
        GridHelper.addEventHandler(GridSpatialEvent.class, AE2Compat::onGridSpatialEvent);
        MinecraftForge.EVENT_BUS.addListener(SpatialSwapHandler::onSpatialSwap);
        OrderTerminalMenu.init();
        WOTMenu.init();
        OrderAmountMenu.init();
        PartModels.registerModels(PartModelsHelper.createModels(StorageProviderPart.class));
        PartModels.registerModels(PartModelsHelper.createModels(OrderTerminalPart.class));
    }

    private static void onGridSpatialEvent(IGrid grid, GridSpatialEvent event) {
        if (!(event.spatialIoLevel instanceof ServerLevel serverLevel))
            return;

        ISpatialService spatial = grid.getSpatialService();
        if (!spatial.isValidRegion())
            return;

        // Get the node for the Spatial IO port that triggered this event
        IInWorldGridNodeHost host = GridHelper.getNodeHost(serverLevel, event.spatialIoPos);
        if (host == null)
            return;

        IGridNode node = host.getGridNode(Direction.UP); // Any direction works for Spatial IO
        if (node == null)
            return;

        UUID spatialPortOwner = node.getOwningPlayerProfileId();

        BlockPos min = spatial.getMin();
        BlockPos max = spatial.getMax();
        Level captureLevel = spatial.getLevel();

        int minChunkX = SectionPos.blockToSectionCoord(min.getX());
        int minChunkZ = SectionPos.blockToSectionCoord(min.getZ());
        int maxChunkX = SectionPos.blockToSectionCoord(max.getX());
        int maxChunkZ = SectionPos.blockToSectionCoord(max.getZ());

        ClaimedChunkManager chunkManager = FTBChunksAPI.api().getManager();
        ResourceKey<Level> dimension = captureLevel.dimension();

        UUID spatialChunkOwner = getChunkOwner(chunkManager, dimension, event.spatialIoPos);

        // Iterate over all affected chunks
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                ChunkDimPos dimPos = new ChunkDimPos(dimension, cx, cz);

                ClaimedChunk claimed = chunkManager.getChunk(dimPos);
                if (claimed != null && !canAffectClaim(claimed, spatialPortOwner) && !canAffectClaim(claimed, spatialChunkOwner)) {
                    // Player is not allowed to affect this chunk, prevent transition
                    event.preventTransition();

                    notifyBlocked(serverLevel, event.spatialIoPos, spatialPortOwner);
                    return;
                }
            }
        }
    }

    /** Checks whether this player is allowed to affect this claimed chunk */
    private static boolean canAffectClaim(ClaimedChunk claimed, @Nullable UUID playerUUID) {
        if (playerUUID == null) {
            return false;
        }
        ChunkTeamData teamData = claimed.getTeamData();
        PrivacyMode editMode = teamData.getTeam().getProperty(FTBChunksProperties.BLOCK_EDIT_MODE);
        return editMode == PrivacyMode.PUBLIC || (editMode == PrivacyMode.ALLIES && teamData.isAlly(playerUUID)) || teamData.isTeamMember(playerUUID);
    }

    private static UUID getChunkOwner(ClaimedChunkManager chunkManager, ResourceKey<Level> dimension, BlockPos pos) {
        ChunkDimPos chunkDimPos = new ChunkDimPos(dimension, SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        ClaimedChunk claimed = chunkManager.getChunk(chunkDimPos);
        Team team = claimed == null ? null : claimed.getTeamData().getTeam();
        return team == null ? null : team.isPlayerTeam() ? team.getId() : team.getOwner();
    }

    private static void notifyBlocked(ServerLevel serverLevel, BlockPos spatialIoPos, @Nullable UUID spatialPortOwner) {
        Component message = Component.translatable("tfg.clientmessage.spatialioblocked.claimedchunks").withStyle(ChatFormatting.RED);
        ServerPlayer ownerPlayer = spatialPortOwner == null ? null : serverLevel.getServer().getPlayerList().getPlayer(spatialPortOwner);
        if (ownerPlayer != null) {
            ownerPlayer.displayClientMessage(message, true);
            return;
        }

        for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
            if (player.level().dimension().equals(serverLevel.dimension()) && player.distanceToSqr(spatialIoPos.getX(), spatialIoPos.getY(), spatialIoPos.getZ()) <= 256) {
                player.displayClientMessage(message, true);
            }
        }
    }
}
