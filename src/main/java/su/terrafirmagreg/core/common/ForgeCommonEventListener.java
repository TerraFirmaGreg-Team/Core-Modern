package su.terrafirmagreg.core.common;

import java.util.Objects;

import com.gregtechceu.gtceu.GTCEu;

import net.dries007.tfc.util.events.StartFireEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.MissingMappingsEvent;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.block.appliances.SkilletBlock;
import su.terrafirmagreg.core.common.blockentity.appliances.CeramicPotBlockEntity;
import su.terrafirmagreg.core.common.blockentity.appliances.FireBoxBlockEntity;
import su.terrafirmagreg.core.common.blockentity.appliances.GasBurnerBlockEntity;
import su.terrafirmagreg.core.common.capability.LargeEggCapability;
import su.terrafirmagreg.core.common.capability.LargeEggHandler;
import su.terrafirmagreg.core.common.data.TFGCommands;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;
import su.terrafirmagreg.core.common.data.items.TFGItems;
import su.terrafirmagreg.core.common.data.tfgt.TFGMultiMachines;
import su.terrafirmagreg.core.common.food.nutrient.NutrientEffectsHandler;
import su.terrafirmagreg.core.common.perf.SupportCache;
import su.terrafirmagreg.core.utils.CustomSpawnHelper;
import su.terrafirmagreg.core.utils.CustomSpawnSaveHandler;
import su.terrafirmagreg.core.world.BedrockFluidSpoutLoader;

@Mod.EventBusSubscriber(modid = TFGCore.MOD_ID)
public final class ForgeCommonEventListener {

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        TFGCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onFireStart(StartFireEvent event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();

        // Gas Burner
        if (state.is(TFGBlocks.GAS_BURNER.get())) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof GasBurnerBlockEntity burner && burner.light(state)) {
                event.setCanceled(true);
            }
        } else if (level.getBlockState(pos.below()).is(TFGBlocks.GAS_BURNER.get())) {
            BlockEntity entity = level.getBlockEntity(pos.below());
            if (entity instanceof GasBurnerBlockEntity burner && burner.light(level.getBlockState(pos.below()))) {
                event.setCanceled(true);
            }
        }

        // Fire Box
        if (state.is(TFGBlocks.FIRE_BOX.get())) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof FireBoxBlockEntity fireBox && fireBox.light(state)) {
                event.setCanceled(true);
            }
        } else if (level.getBlockState(pos.below()).is(TFGBlocks.FIRE_BOX.get())) {
            BlockEntity entity = level.getBlockEntity(pos.below());
            if (entity instanceof FireBoxBlockEntity fireBox && fireBox.light(level.getBlockState(pos.below()))) {
                event.setCanceled(true);
            }
        }

        // Ceramic Pot
        if (state.is(TFGBlocks.CERAMIC_POT.get())) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof CeramicPotBlockEntity ceramicPot && ceramicPot.light()) {
                event.setCanceled(true);
            }
        } else if (level.getBlockState(pos.below()).is(TFGBlocks.CERAMIC_POT.get())) {
            BlockEntity entity = level.getBlockEntity(pos.below());
            if (entity instanceof CeramicPotBlockEntity ceramicPot && ceramicPot.light()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void attachItemCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (!stack.isEmpty()) {
            if (stack.getItem() == TFGItems.SNIFFER_EGG.get() || stack.getItem() == TFGItems.WRAPTOR_EGG.get()) {
                event.addCapability(LargeEggCapability.KEY, new LargeEggHandler(stack));
            }
        }
    }

    /**
     * Break speed modifications.
     */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        float newSpeed = event.getNewSpeed();
        boolean changed = false;

        // Vegetable nutrition >55%: Aqua Affinity equivalent (cancel 5x underwater penalty)
        if (NutrientEffectsHandler.getAquaAffinityLevel(player.getUUID()) > 0
                && player.isEyeInFluid(FluidTags.WATER)) {
            newSpeed *= 5.0f;
            changed = true;
        }

        // Fruit nutrition >85%: +30% mining speed boost
        if (NutrientEffectsHandler.hasFruitMiningSpeedBoost(player.getUUID())) {
            newSpeed *= 1.3f;
            changed = true;
        }

        if (changed) {
            event.setNewSpeed(newSpeed);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            //Checks if the player is in a custom dimension spawn,
            // and puts them at that pos when they first join
            GlobalPos spawnPos = CustomSpawnSaveHandler.getSpawnPos(Objects.requireNonNull(player.getServer()).overworld());
            CustomSpawnHelper.tryFirstJoinTeleport(player, spawnPos);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NutrientEffectsHandler.removeFromPlayer(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) {
            CustomSpawnHelper.removeFirstJoinTeleport(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MinecraftServer server = player.getServer();
            GlobalPos worldSpawn = CustomSpawnSaveHandler.getSpawnPos(Objects.requireNonNull(server).overworld());

            if (worldSpawn.dimension().equals(ServerLevel.OVERWORLD)) {
                return;
            }
            if (CustomSpawnHelper.respawnedAtPersonalSpawn(player)) {
                return;
            }
            if (player.level().dimension().equals(worldSpawn.dimension())) {
                return;
            }
            CustomSpawnHelper.respawnTeleporter(player, server.getLevel(worldSpawn.dimension()), worldSpawn);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            SupportCache.clearLevel(level);
        }
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(BedrockFluidSpoutLoader.INSTANCE);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        Level level = player.level();

        if (!level.isClientSide() && event.getTarget() instanceof LivingEntity target) {
            ItemStack heldItem = player.getMainHandItem();
            if (heldItem.getItem() instanceof BlockItem blockItem) {
                if (blockItem.getBlock() instanceof SkilletBlock) {

                    level.playSound(null, target.getX(), target.getY(), target.getZ(),
                            SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 3.0F, 0.1F);

                    target.knockback(2.0F, player.getX() - target.getX(), player.getZ() - target.getZ());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        LevelAccessor level = event.getLevel();
        if (!(level instanceof ServerLevel serverLevel))
            return;

        MinecraftServer server = Objects.requireNonNull(serverLevel.getServer());
        if (server.overworld() != serverLevel) {
            GlobalPos spawnPos = CustomSpawnSaveHandler.getSpawnPos(server.overworld());

            var targetLevel = server.getLevel(spawnPos.dimension());
            if (targetLevel == serverLevel) {
                if (!CustomSpawnHelper.isUnresolvedPlaceholder(spawnPos)) {
                    TFGCore.LOGGER.info("Found exists spawn point: {}", spawnPos);
                    CustomSpawnHelper.processPendingFirstJoinTeleports(server, spawnPos);
                    return;
                }
                if (!spawnPos.dimension().equals(ServerLevel.NETHER)) {
                    TFGCore.LOGGER.warn(
                            "Custom spawn in {} is still unresolved; nether biome search does not apply",
                            spawnPos.dimension().location());
                    return;
                }
                RandomSource random = new XoroshiroRandomSource(targetLevel.getSeed());

                BlockPos validSpawn = null;

                int chunkSearchRadius = 32;

                int count = 0;
                while (Objects.isNull(validSpawn)) {
                    ChunkPos chunkPos = new ChunkPos(random.nextInt(chunkSearchRadius * 2) - chunkSearchRadius, random.nextInt(chunkSearchRadius * 2) - chunkSearchRadius);
                    var testPos = chunkPos.getMiddleBlockPosition(128);

                    int buildHeightLimit = Math.min(targetLevel.getMaxBuildHeight(), targetLevel.getMinBuildHeight() + targetLevel.getLogicalHeight()) - 1;
                    BlockPos.MutableBlockPos mutableTestPos = testPos.mutable();

                    //System.out.println(targetLevel.getBlockState(mutableTestPos).getBlock().toString() + targetLevel.getBlockState(mutableTestPos.above()).getBlock());

                    ChunkAccess chunk = targetLevel.getChunk(mutableTestPos.immutable());

                    for (int testY = buildHeightLimit; testY > 0; testY--) {
                        mutableTestPos.setY(testY);

                        /*System.out.println("\tBlocks");
                        System.out.println("spawn point: " + mutableTestPos);*/
                        var blockA = chunk.getBlockState(mutableTestPos.above());
                        var blockB = chunk.getBlockState(mutableTestPos);
                        var blockC = chunk.getBlockState(mutableTestPos.below());

                        /*System.out.println(blockA);
                        System.out.print(blockA.isAir());
                        System.out.println(blockB);
                        System.out.print(!blockB.isCollisionShapeFullBlock(targetLevel, mutableTestPos.immutable()));
                        System.out.println(blockC);
                        System.out.print(blockC.isCollisionShapeFullBlock(targetLevel, mutableTestPos.immutable()));
                        
                         */

                        if (blockA.isAir() && !blockB.isCollisionShapeFullBlock(targetLevel, mutableTestPos.immutable())) {
                            if (blockC.isCollisionShapeFullBlock(targetLevel, mutableTestPos.immutable())) {
                                ResourceKey<Biome> biomeKey = targetLevel.getBiome(mutableTestPos).unwrapKey().orElse(null);

                                //System.out.println(biomeKey);
                                if (Objects.nonNull(biomeKey) &&
                                        (biomeKey.location().equals(TFGCore.id("nether/salt_caves")) ||
                                                biomeKey.location().equals(TFGCore.id("nether/decaying_caverns")) ||
                                                biomeKey.location().equals(TFGCore.id("nether/muggy_bog")))) {
                                    validSpawn = mutableTestPos.immutable();
                                }
                                //If it is not in the right biome it is unlikely that going down more will be in the valid biome
                                break;
                            }
                        }

                    }

                    if (count >= 25) {
                        //validSpawn = BlockPos.ZERO;
                        chunkSearchRadius = chunkSearchRadius * 2;
                        count = -1;
                        //System.out.println("No Valid Spawn :(, trying search radius of " + chunkSearchRadius);
                    }

                    count++;
                }

                TFGCore.LOGGER.info("Found valid spawn point: {}", validSpawn);
                GlobalPos resolvedSpawn = GlobalPos.of(spawnPos.dimension(), validSpawn);
                CustomSpawnSaveHandler.setSpawnPos(server.overworld(), resolvedSpawn);
                CustomSpawnHelper.processPendingFirstJoinTeleports(server, resolvedSpawn);
            }
        }
    }

    @SubscribeEvent
    public static void remapIds(MissingMappingsEvent event) {
        event.getAllMappings(Registries.BLOCK).forEach(ForgeCommonEventListener::remapBlocks);
        event.getAllMappings(Registries.ITEM).forEach(ForgeCommonEventListener::remapItems);
        event.getAllMappings(Registries.BLOCK_ENTITY_TYPE).forEach(ForgeCommonEventListener::remapBlockEntities);
        event.getAllMappings(Registries.BIOME).forEach(ForgeCommonEventListener::remapBiomes);
    }

    private static void remapBlocks(MissingMappingsEvent.Mapping<Block> mapping) {

        if (mapping.getKey().equals(GTCEu.id("coal_liquefaction_tower")))
            mapping.remap(TFGMultiMachines.LIQUEFACTION_TOWER.getBlock());
        if (mapping.getKey().equals(GTCEu.id("ostrum_harvester")))
            mapping.remap(TFGMultiMachines.OSTRUM_HARVESTER.getBlock());
        if (mapping.getKey().equals(GTCEu.id("moon_dust_harvester")))
            mapping.remap(TFGMultiMachines.MOON_DUST_HARVESTER.getBlock());
        if (mapping.getKey().equals(GTCEu.id("nuclear_fuel_factory")))
            mapping.remap(TFGMultiMachines.NUCLEAR_FUEL_FACTORY.getBlock());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_1.getBlock());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel_tier2")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_2.getBlock());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel_tier3")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_3.getBlock());
    }

    private static void remapItems(MissingMappingsEvent.Mapping<Item> mapping) {

        if (mapping.getKey().equals(GTCEu.id("coal_liquefaction_tower")))
            mapping.remap(TFGMultiMachines.LIQUEFACTION_TOWER.getItem());
        if (mapping.getKey().equals(GTCEu.id("ostrum_harvester")))
            mapping.remap(TFGMultiMachines.OSTRUM_HARVESTER.getItem());
        if (mapping.getKey().equals(GTCEu.id("moon_dust_harvester")))
            mapping.remap(TFGMultiMachines.MOON_DUST_HARVESTER.getItem());
        if (mapping.getKey().equals(GTCEu.id("nuclear_fuel_factory")))
            mapping.remap(TFGMultiMachines.NUCLEAR_FUEL_FACTORY.getItem());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_1.getItem());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel_tier2")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_2.getItem());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel_tier3")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_3.getItem());
    }

    private static void remapBlockEntities(MissingMappingsEvent.Mapping<BlockEntityType<?>> mapping) {

        if (mapping.getKey().equals(GTCEu.id("coal_liquefaction_tower")))
            mapping.remap(TFGMultiMachines.LIQUEFACTION_TOWER.getBlockEntityType());
        if (mapping.getKey().equals(GTCEu.id("ostrum_harvester")))
            mapping.remap(TFGMultiMachines.OSTRUM_HARVESTER.getBlockEntityType());
        if (mapping.getKey().equals(GTCEu.id("moon_dust_harvester")))
            mapping.remap(TFGMultiMachines.MOON_DUST_HARVESTER.getBlockEntityType());
        if (mapping.getKey().equals(GTCEu.id("nuclear_fuel_factory")))
            mapping.remap(TFGMultiMachines.NUCLEAR_FUEL_FACTORY.getBlockEntityType());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_1.getBlockEntityType());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel_tier2")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_2.getBlockEntityType());
        if (mapping.getKey().equals(GTCEu.id("large_solar_panel_tier3")))
            mapping.remap(TFGMultiMachines.LARGE_SOLAR_ARRAY_3.getBlockEntityType());
    }

    private static void remapBiomes(MissingMappingsEvent.Mapping<Biome> mapping) {
        if (!mapping.getKey().getNamespace().equals("tfc"))
            return;

        String path = mapping.getKey().getPath();
        // This biome no longer exists
        if (path.equals("inverted_badlands"))
            path = "hoodoos";

        var found = mapping.getRegistry().getValue(TFGCore.id("earth/" + path));
        if (found != null) {
            mapping.remap(found);
        } else {
            // Fallback
            TFGCore.LOGGER.warn("Failed to remap old TFC biome: {}, using tfg:earth/ocean as a fallback", mapping.getKey());
            mapping.remap(mapping.getRegistry().getValue(TFGCore.id("earth/ocean")));
        }
    }
}
