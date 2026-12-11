package su.terrafirmagreg.core.common.data;

import static java.util.Arrays.stream;

import java.util.*;
import java.util.function.Supplier;

import com.alekiponi.firmaciv.common.blockentity.CanoeComponentBlockEntity;
import com.alekiponi.firmaciv.common.blockentity.FirmacivBlockEntities;
import com.cake.struts.content.block.StrutBlockEntity;
import com.cake.struts.content.block.StrutBlockEntityRenderer;
import com.eerussianguy.firmalife.common.blocks.FLBlocks;
import com.eerussianguy.firmalife.common.blocks.greenhouse.Greenhouse;
import com.teammoeg.steampowered.content.flywheel.SteamFlywheelTileEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import net.dries007.tfc.common.blockentities.BerryBushBlockEntity;
import net.dries007.tfc.common.blockentities.TFCBlockEntities;
import net.dries007.tfc.common.blockentities.TickCounterBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import appeng.blockentity.AEBaseBlockEntity;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import electrolyte.greate.content.kinetics.base.TieredSingleAxisRotatingVisual;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.client.renderer.BakingDishBlockEntityRenderer;
import su.terrafirmagreg.core.client.renderer.CookingApplianceBlockEntityRenderer;
import su.terrafirmagreg.core.client.renderer.FireBoxTopOvenBlockEntityRenderer;
import su.terrafirmagreg.core.client.renderer.TitaniumFlywheelInstance;
import su.terrafirmagreg.core.client.renderer.TitaniumFlywheelRenderer;
import su.terrafirmagreg.core.common.block.asphalt.blockentity.AsphaltPouringSpreadBlockEntity;
import su.terrafirmagreg.core.common.block.create.CombustionEngineBlockEntity;
import su.terrafirmagreg.core.common.block.create.CombustionEngineRenderer;
import su.terrafirmagreg.core.common.blockentity.*;
import su.terrafirmagreg.core.common.blockentity.appliances.*;
import su.terrafirmagreg.core.common.data.blocks.*;
import su.terrafirmagreg.core.compat.ae2.provider.StorageProviderBlockEntity;
import su.terrafirmagreg.core.mixins.common.minecraft.BlockEntityTypeAccessor;

public class TFGBlockEntities {
    public static void init() {
    }

    public static final BlockEntityEntry<StorageProviderBlockEntity> STORAGE_PROVIDER = TFGCore.REGISTRATE.blockEntity("storage_provider", StorageProviderBlockEntity::new)
            .validBlock(TFGBlocks.STORAGE_PROVIDER)
            .onRegister(type -> {
                TFGBlocks.STORAGE_PROVIDER.get().setBlockEntity(StorageProviderBlockEntity.class, type, null, null);
                AEBaseBlockEntity.registerBlockEntityItem(type, TFGBlocks.STORAGE_PROVIDER.asItem());
            })
            .register();

    public static final BlockEntityEntry<GTGreenhousePortBlockEntity> GT_GREENHOUSE_PORT = TFGCore.REGISTRATE.blockEntity("gt_greenhouse_port", GTGreenhousePortBlockEntity::new)
            .validBlocks(FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.STAINLESS_STEEL).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.COPPER).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.IRON).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.RUSTED_IRON).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.OXIDIZED_COPPER).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.WEATHERED_COPPER).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.EXPOSED_COPPER).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.WEATHERED_TREATED_WOOD).get(Greenhouse.BlockType.PORT)::get,
                    FLBlocks.GREENHOUSE_BLOCKS.get(Greenhouse.TREATED_WOOD).get(Greenhouse.BlockType.PORT)::get)
            .register();

    public static final BlockEntityEntry<LargeNestBoxBlockEntity> LARGE_NEST_BOX = TFGCore.REGISTRATE.blockEntity("large_nest_box", LargeNestBoxBlockEntity::new)
            .validBlocks(TFGBlocks_Mars.LARGE_NEST_BOX, TFGBlocks_Mars.LARGE_NEST_BOX_WARPED)
            .register();

    public static final BlockEntityEntry<ArtisanTableBlockEntity> ARTISAN_TABLE = TFGCore.REGISTRATE.blockEntity("artisan_table", ArtisanTableBlockEntity::new)
            .validBlock(TFGBlocks.ARTISAN_TABLE)
            .register();

    public static final BlockEntityEntry<ReflectorBlockEntity> REFLECTOR_BLOCK_ENTITY = TFGCore.REGISTRATE.blockEntity("reflector", ReflectorBlockEntity::new)
            .validBlock(TFGBlocks_Casings.REFLECTOR_BLOCK)
            .register();

    public static final BlockEntityEntry<AsphaltPouringSpreadBlockEntity> ASPHALT_POURING_SPREAD = TFGCore.REGISTRATE
            .blockEntity("asphalt_pouring_spread", AsphaltPouringSpreadBlockEntity::new)
            .validBlock(TFGBlocks_Asphalt.ASPHALT_ROAD_POURING)
            .register();

    public static final BlockEntityEntry<TickerBlockEntity> TICKER_ENTITY = TFGCore.REGISTRATE.blockEntity("particle_emitter", TickerBlockEntity::new)
            .validBlocks(TFGBlocks_Casings.GROW_LIGHT, TFGBlocks_Casings.EGH_PLANTER, TFGBlocks_Casings.PISCICULTURE_CORE)
            .register();

    public static final BlockEntityEntry<TierLockedAcidBlockEntity> TIER_LOCKED_ACID_BLOCK_ENTITY = TFGCore.REGISTRATE.blockEntity("tier_locked_acid_block", TierLockedAcidBlockEntity::new)
            .validBlock(TFGBlocks_Venus.VENUS_HORNFELS)
            .register();

    @SuppressWarnings("unchecked")
    public static final BlockEntityEntry<BerryBushBlockEntity> FRUIT_TREE_BERRY_BUSH = TFGCore.REGISTRATE
            .<BerryBushBlockEntity>blockEntity("fruit_tree_berry_bush", (type, pos, state) -> new TFGBerryBushBlockEntity(pos, state))
            .validBlocks(stream(TFGFruitTree.FruitTreeType.values())
                    .map(TFGFruitTree.FRUIT_TREE_LEAVES::get)
                    .toArray(NonNullSupplier[]::new))
            .register();

    @SuppressWarnings("unchecked")
    public static final BlockEntityEntry<TickCounterBlockEntity> FRUIT_TREE_TICK_COUNTER = TFGCore.REGISTRATE
            .<TickCounterBlockEntity>blockEntity("fruit_tree_tick_counter", (type, pos, state) -> new TFGTickCounterBlockEntity(pos, state))
            .validBlocks(stream(TFGFruitTree.FruitTreeType.values())
                    .flatMap(tree -> java.util.stream.Stream.of(
                            TFGFruitTree.FRUIT_TREE_SAPLINGS.get(tree),
                            TFGFruitTree.FRUIT_TREE_GROWING_BRANCHES.get(tree)))
                    .toArray(NonNullSupplier[]::new))
            .register();

    public static final BlockEntityEntry<StrutBlockEntity> STRUT = TFGCore.REGISTRATE
            .blockEntity("strut", StrutBlockEntity::new)
            .renderer(() -> StrutBlockEntityRenderer::new)
            .register();

    public static final Map<PalmTrees, BlockEntityEntry<PalmHeadBlockEntity>> PALM_HEADS = new EnumMap<>(PalmTrees.class);
    @SuppressWarnings("unchecked")
    public static final BlockEntityEntry<PalmClusterBlockEntity> PALM_CLUSTERS = TFGCore.REGISTRATE
            .blockEntity("palm_tree/cluster", PalmClusterBlockEntity::new)
            .validBlocks(TFGBlocks_PalmTrees.PALM_CLUSTERS.values().toArray(NonNullSupplier[]::new))
            .register();

    // Create machines
    public static final BlockEntityEntry<SteamFlywheelTileEntity> TITANIUM_STEAM_FLYWHEEL = TFGCore.REGISTRATE
            .blockEntity("titanium_steam_flywheel", SteamFlywheelTileEntity::new)
            .validBlocks(TFGBlocks_Create.TITANIUM_FLYWHEEL)
            .renderer(() -> TitaniumFlywheelRenderer::new)
            .register();

    public static final BlockEntityEntry<TitaniumSteamEngineTileEntity> TITANIUM_STEAM_ENGINE = TFGCore.REGISTRATE
            .blockEntity("titanium_steam_engine", TitaniumSteamEngineTileEntity::new)
            .validBlocks(TFGBlocks_Create.TITANIUM_STEAM_ENGINE)
            .register();

    public static final BlockEntityEntry<CombustionEngineBlockEntity> COMBUSTION_ENGINE = TFGCore.REGISTRATE
            .blockEntity("generators/combustion_engine", CombustionEngineBlockEntity::new)
            .renderer(() -> CombustionEngineRenderer::new)
            .validBlocks(TFGBlocks_Create.STEEL_COMBUSTION_ENGINE,
                    TFGBlocks_Create.ALUMINIUM_COMBUSTION_ENGINE,
                    TFGBlocks_Create.STAINLESS_STEEL_COMBUSTION_ENGINE,
                    TFGBlocks_Create.TITANIUM_COMBUSTION_ENGINE)
            .register();

    public static final BlockEntityEntry<GasBurnerBlockEntity> GAS_BURNER = TFGCore.REGISTRATE
            .blockEntity("gas_burner", GasBurnerBlockEntity::new)
            .validBlock(TFGBlocks.GAS_BURNER)
            .register();

    //Unsure why i cannot make this be a CanoeComponentBlockEntity but whatever
    public static final BlockEntityEntry<BlockEntity> CANOE_COMPONENT_BLOCK_ENTITY;

    public static final BlockEntityEntry<CeramicPotBlockEntity> CERAMIC_POT = TFGCore.REGISTRATE
            .blockEntity("ceramic_pot", CeramicPotBlockEntity::new)
            .validBlock(TFGBlocks.CERAMIC_POT)
            .renderer(() -> CookingApplianceBlockEntityRenderer.CeramicPot::new)
            .register();

    public static final BlockEntityEntry<CopperPotBlockEntity> COPPER_POT = TFGCore.REGISTRATE
            .blockEntity("copper_pot", CopperPotBlockEntity::new)
            .validBlock(TFGBlocks.COPPER_POT)
            .renderer(() -> CookingApplianceBlockEntityRenderer.CopperPot::new)
            .register();

    public static final BlockEntityEntry<SkilletBlockEntity> SKILLET = TFGCore.REGISTRATE
            .blockEntity("skillet", SkilletBlockEntity::new)
            .validBlock(TFGBlocks.SKILLET)
            .renderer(() -> CookingApplianceBlockEntityRenderer.Skillet::new)
            .register();

    public static final BlockEntityEntry<CondenserBlockEntity> CONDENSER = TFGCore.REGISTRATE
            .blockEntity("condenser", CondenserBlockEntity::new)
            .validBlock(TFGBlocks.CONDENSER)
            .register();

    public static final BlockEntityEntry<MixingBowlBlockEntity> MIXING_BOWL = TFGCore.REGISTRATE
            .blockEntity("mixing_bowl", MixingBowlBlockEntity::new)
            .validBlock(TFGBlocks.MIXING_BOWL)
            .renderer(() -> CookingApplianceBlockEntityRenderer.MixingBowl::new)
            .register();

    public static final BlockEntityEntry<FireBoxBlockEntity> FIRE_BOX = TFGCore.REGISTRATE
            .blockEntity("fire_box", FireBoxBlockEntity::new)
            .validBlock(TFGBlocks.FIRE_BOX)
            .register();

    public static final BlockEntityEntry<FireBoxTopOvenBlockEntity> FIRE_BOX_TOP_OVEN = TFGCore.REGISTRATE
            .blockEntity("fire_box_top_oven", FireBoxTopOvenBlockEntity::new)
            .validBlock(TFGBlocks.FIRE_BOX_TOP_OVEN)
            .renderer(() -> FireBoxTopOvenBlockEntityRenderer::new)
            .register();

    @SuppressWarnings("unchecked")
    public static final BlockEntityEntry<BakingDishBlockEntity> BAKING_DISH = TFGCore.REGISTRATE
            .<BakingDishBlockEntity>blockEntity("baking_dish", BakingDishBlockEntity::new)
            .validBlocks((NonNullSupplier<? extends Block>[]) TFGBlocks.BAKING_DISHES.values().toArray(NonNullSupplier[]::new))
            .validBlock(TFGBlocks.BAKING_DISH_CERAMIC)
            .renderer(() -> BakingDishBlockEntityRenderer::new)
            .register();

    private static final Map<Supplier<?>, Set<Supplier<? extends Block>>> beModification = new Object2ObjectOpenHashMap<>();

    public static void addValidBEBlock(Supplier<?> type, Block block) {
        addValidBEBlock(type, () -> block);
    }

    public static void addValidBEBlock(Supplier<?> type, Supplier<? extends Block> block) {
        beModification.computeIfAbsent(type, t -> new HashSet<>());
        beModification.get(type).add(block);
    }

    static {
        for (PalmTrees tree : PalmTrees.values()) {
            PALM_HEADS.put(tree, TFGCore.REGISTRATE
                    .<PalmHeadBlockEntity>blockEntity(tree.getSerializedName() + "_palm_head", (type, pos, state) -> new PalmHeadBlockEntity(type, pos, state, tree))
                    .validBlock(() -> TFGBlocks_PalmTrees.PALM_HEADS.get(tree).get())
                    .register());

            addValidBEBlock(TFCBlockEntities.TICK_COUNTER, TFGBlocks_PalmTrees.PALM_SAPLINGS.get(tree));
            addValidBEBlock(TFCBlockEntities.TICK_COUNTER, TFGBlocks_PalmTrees.GROWING_PALM_HEADS.get(tree));

            if (tree == PalmTrees.COCONUT) {
                addValidBEBlock(TFCBlockEntities.DECAYING, TFGBlocks_PalmTrees.BROWN_COCONUT);
                addValidBEBlock(TFCBlockEntities.DECAYING, TFGBlocks_PalmTrees.GREEN_COCONUT);
            }
        }

        var canoeComponentBlockEntityBuilder = TFGCore.REGISTRATE.blockEntity("canoe_component_block_entity",
                (blockEntityType, blockPos, blockState) -> new CanoeComponentBlockEntity(blockPos, blockState));

        for (TFGWatercraftMaterial watercraftMaterial : TFGWatercraftMaterial.values()) {
            if (watercraftMaterial.tfgWood.woodKind != TFGWood.WoodKind.SOFT) {
                continue;
            }
            canoeComponentBlockEntityBuilder.validBlock(TFGBlocks_FirmaCiv.CANOE_COMPONENT_BLOCKS.get(watercraftMaterial));
        }
        CANOE_COMPONENT_BLOCK_ENTITY = canoeComponentBlockEntityBuilder.register();
    }

    public static void finaliseBEModification() {
        for (var key : beModification.keySet()) {
            var beType = (BlockEntityTypeAccessor) key.get();
            Set<Block> blocks = new HashSet<>(beType.tfg$getValidBlocks());
            for (var blockSupplier : beModification.get(key)) {
                blocks.add(blockSupplier.get());
            }
            beType.tfg$setValidBlocks(blocks);
        }

        //We need to add our own canoes to the FirmaCivBlockEntity for CanoeComponents, otherwise they wont work.
        var registry = FirmacivBlockEntities.CANOE_COMPONENT_BLOCK_ENTITY;
        var blockEntityType = registry.get();
        var hashSet = new HashSet<Block>();
        hashSet.addAll(blockEntityType.validBlocks);
        hashSet.addAll(CANOE_COMPONENT_BLOCK_ENTITY.get().validBlocks);
        blockEntityType.validBlocks = hashSet;
    }

    public static void registerAllVisuals() {
        SimpleBlockEntityVisualizer.builder(TITANIUM_STEAM_FLYWHEEL.get())
                .factory(TitaniumFlywheelInstance::new)
                .skipVanillaRender(p -> true)
                .apply();

        SimpleBlockEntityVisualizer.builder(COMBUSTION_ENGINE.get())
                .factory(TieredSingleAxisRotatingVisual::poweredShaft)
                .skipVanillaRender(CombustionEngineBlockEntity::renderNormally)
                .apply();
    }
}
