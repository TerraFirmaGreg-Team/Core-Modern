package su.terrafirmagreg.core.common.data.blocks;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.eerussianguy.firmalife.common.FLTags;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.models.GTModels;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.loot.RegistrateBlockLootTables;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import net.dries007.tfc.TerraFirmaCraft;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.blockentities.TFCBlockEntities;
import net.dries007.tfc.common.blocks.ExtendedProperties;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.soil.SandBlockType;
import net.dries007.tfc.common.blocks.wood.Wood;
import net.dries007.tfc.common.items.Powder;
import net.dries007.tfc.common.items.TFCItems;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyNameFunction;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.block.*;
import su.terrafirmagreg.core.common.block.appliances.*;
import su.terrafirmagreg.core.common.blockentity.appliances.*;
import su.terrafirmagreg.core.common.data.TFGBlockEntities;
import su.terrafirmagreg.core.common.data.TFGFluids;
import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.item.BakingDishItem;
import su.terrafirmagreg.core.common.item.CeramicPotBlockItem;
import su.terrafirmagreg.core.common.item.CookingApplianceBlockItem;
import su.terrafirmagreg.core.common.item.GasBurnerBlockItem;
import su.terrafirmagreg.core.common.item.MixingBowlItem;
import su.terrafirmagreg.core.compat.ae2.provider.StorageProviderBlock;
import su.terrafirmagreg.core.utils.ModelUtils;

@SuppressWarnings({ "unused" })
public final class TFGBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, TFGCore.MOD_ID);

    public static void init() {
        TFGBlocks_Earth.init();
        TFGBlocks_Mars.init();
        TFGBlocks_Venus.init();
        TFGBlocks_Casings.init();
        TFGBlocks_Buds.init();
        TFGBlocks_Wood.init();
        TFGBlocks_Asphalt.init();
        TFGBlocks_Girders.init();
        TFGBlocks_Struts.init();
        TFGBlocks_PalmTrees.init();
        TFGBlocks_Create.init();
        TFGBlocks_FirmaCiv.init();
    }

    ////// Decoration blocks

    public static final BlockEntry<LunarChorusPlantBlock> LUNAR_CHORUS_PLANT = TFGCore.REGISTRATE.block("lunar_chorus_plant", LunarChorusPlantBlock::new)
            .properties(p -> p.mapColor(MapColor.TERRACOTTA_PURPLE)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()
                    .strength(0.2f)
                    .sound(SoundType.CHERRY_WOOD))
            .item(BlockItem::new).model(ModelUtils.blockItemModel(ResourceLocation.fromNamespaceAndPath("minecraft", "block/chorus_plant"))).build()
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .loot((prov, ctx) -> prov.add(ctx, new LootTable.Builder()))
            .register();

    public static final BlockEntry<LunarChorusFlowerBlock> LUNAR_CHORUS_FLOWER = TFGCore.REGISTRATE.block("lunar_chorus_flower", p -> new LunarChorusFlowerBlock(p, LUNAR_CHORUS_PLANT))
            .properties(p -> p.mapColor(MapColor.TERRACOTTA_PURPLE)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .strength(0.2f)
                    .sound(SoundType.CHERRY_WOOD))
            .item(BlockItem::new).model(ModelUtils.blockItemModel(ResourceLocation.fromNamespaceAndPath("minecraft", "block/chorus_flower"))).build()
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .register();

    public static final BlockEntry<Block> VOLCANIC_ASH = TFGCore.REGISTRATE.block("volcanic_ash", Block::new)
            .initialProperties(TFCBlocks.SAND.get(SandBlockType.RED)::get)
            .properties(p -> p.mapColor(MapColor.TERRACOTTA_LIGHT_GRAY))
            .exBlockstate(GTModels.cubeAllModel(TFGCore.id("block/volcanic_ash")))
            .loot((ctx, p) -> ctx.add(p, LootTable.lootTable()))
            .item(BlockItem::new).build()
            .register();

    public static final BlockEntry<CarpetBlock> PALE_MOSS_CARPET = TFGCore.REGISTRATE.block("pale_moss_carpet", CarpetBlock::new)
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(), prov.models().carpet(ctx.getName(), TFGCore.id("block/pale_moss_block"))))
            .initialProperties(() -> Blocks.MOSS_CARPET)
            .properties(p -> p.mapColor(MapColor.GLOW_LICHEN)
                    .strength(0.1f))
            .tag(BlockTags.MINEABLE_WITH_HOE)
            .item(BlockItem::new).model(ModelUtils.blockItemModel(TFGCore.id("block/pale_moss_carpet"))).build()
            .loot(RegistrateBlockLootTables::dropSelf)
            .register();

    ////#region Martian sand piles and layer blocks, in order of color

    // Still in the pile folder because these are for the existing pre-0.11 layer blocks in peoples' worlds

    public static final BlockEntry<SandLayerBlock> ASH_LAYER_BLOCK = TFGCore.REGISTRATE.block("ash_pile", SandLayerBlock::new)
            .initialProperties(TFCBlocks.SAND.get(SandBlockType.RED)::get)
            .properties(p -> p.noOcclusion().mapColor(MapColor.NONE))
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .loot((ctx, b) -> ctx.dropOther(b, TFCItems.POWDERS.get(Powder.WOOD_ASH).get()))
            .item(BlockItem::new).model(ModelUtils.layeredItemModel(ResourceLocation.fromNamespaceAndPath("tfc", "item/powder/wood_ash"))).build()
            .register();

    public static final BlockEntry<SandLayerBlock> VOLCANIC_ASH_LAYER_BLOCK = TFGCore.REGISTRATE.block("pile/volcanic_ash", SandLayerBlock::new)
            .initialProperties(TFCBlocks.SAND.get(SandBlockType.RED)::get)
            .properties(p -> p.noOcclusion().mapColor(MapColor.NONE))
            .blockstate(ModelUtils.generateSandLayersFromBlock(TFGCore.id("block/volcanic_ash")))
            .loot((ctx, b) -> ctx.dropOther(b, ChemicalHelper.get(TagPrefix.dustSmall, GTMaterials.DarkAsh, 1).getItem()))
            .register();

    public static final BlockEntry<SandLayerBlock> BLACK_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/black_sand",
            TFCBlocks.SAND.get(SandBlockType.BLACK)::get, ResourceLocation.fromNamespaceAndPath("tfc", "block/sand/black"));

    public static final BlockEntry<SandLayerBlock> WHITE_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/white_sand",
            TFCBlocks.SAND.get(SandBlockType.WHITE)::get, ResourceLocation.fromNamespaceAndPath("tfc", "block/sand/white"));

    public static final BlockEntry<SandLayerBlock> BROWN_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/brown_sand",
            TFCBlocks.SAND.get(SandBlockType.WHITE)::get, ResourceLocation.fromNamespaceAndPath("tfc", "block/sand/brown"));

    public static final BlockEntry<SandLayerBlock> RED_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/red_sand",
            TFCBlocks.SAND.get(SandBlockType.RED)::get, ResourceLocation.fromNamespaceAndPath("tfc", "block/sand/red"));

    public static final BlockEntry<SandLayerBlock> YELLOW_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/yellow_sand",
            TFCBlocks.SAND.get(SandBlockType.YELLOW)::get, ResourceLocation.fromNamespaceAndPath("tfc", "block/sand/yellow"));

    public static final BlockEntry<SandLayerBlock> PINK_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/pink_sand",
            TFCBlocks.SAND.get(SandBlockType.PINK)::get, ResourceLocation.fromNamespaceAndPath("tfc", "block/sand/pink"));

    public static final BlockEntry<SandLayerBlock> GREEN_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/green_sand",
            TFCBlocks.SAND.get(SandBlockType.PINK)::get, ResourceLocation.fromNamespaceAndPath("tfc", "block/sand/green"));

    public static final BlockEntry<SandLayerBlock> MOON_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/moon_sand",
            TFCBlocks.SAND.get(SandBlockType.PINK)::get, ResourceLocation.fromNamespaceAndPath("ad_astra", "block/moon_sand"));

    public static final BlockEntry<SandLayerBlock> HEMATITIC_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/hematitic_sand",
            TFCBlocks.SAND.get(SandBlockType.PINK)::get, ResourceLocation.fromNamespaceAndPath("minecraft", "block/red_sand"));

    public static final BlockEntry<SandLayerBlock> MARS_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/mars_sand",
            TFCBlocks.SAND.get(SandBlockType.PINK)::get, ResourceLocation.fromNamespaceAndPath("ad_astra", "block/mars_sand"));

    public static final BlockEntry<SandLayerBlock> VENUS_SAND_LAYER_BLOCK = registerSandLayerBlock("pile/venus_sand",
            TFCBlocks.SAND.get(SandBlockType.PINK)::get, ResourceLocation.fromNamespaceAndPath("ad_astra", "block/venus_sand"));

    // The _covering suffix is to differentiate these from the other piles
    public static final BlockEntry<SandPileBlock> HEMATITIC_SAND_PILE_BLOCK = TFGCore.REGISTRATE.block("pile/hematitic_sand_covering",
            p -> new SandPileBlock(ExtendedProperties.of(TFCBlocks.SAND.get(SandBlockType.RED).get()).noOcclusion().mapColor(MapColor.NONE).randomTicks().blockEntity(TFCBlockEntities.PILE)))
            .blockstate(ModelUtils.generateSandLayersFromBlock(ResourceLocation.fromNamespaceAndPath("minecraft", "block/red_sand")))
            .loot((ctx, p) -> ctx.add(p, LootTable.lootTable()))
            .item(BlockItem::new).model(ModelUtils.blockItemModel(ResourceLocation.fromNamespaceAndPath("minecraft", "block/red_sand"))).build()
            .register();

    public static final BlockEntry<SandPileBlock> MARS_SAND_PILE_BLOCK = TFGCore.REGISTRATE.block("pile/mars_sand_covering",
            p -> new SandPileBlock(ExtendedProperties.of(TFCBlocks.SAND.get(SandBlockType.RED).get()).noOcclusion().mapColor(MapColor.NONE).randomTicks().blockEntity(TFCBlockEntities.PILE)))
            .blockstate(ModelUtils.generateSandLayersFromBlock(ResourceLocation.fromNamespaceAndPath("ad_astra", "block/mars_sand")))
            .loot((ctx, p) -> ctx.add(p, LootTable.lootTable()))
            .item(BlockItem::new).model(ModelUtils.blockItemModel(ResourceLocation.fromNamespaceAndPath("ad_astra", "block/mars_sand"))).build()
            .register();

    public static final BlockEntry<SandPileBlock> VENUS_SAND_PILE_BLOCK = TFGCore.REGISTRATE.block("pile/venus_sand_covering",
            p -> new SandPileBlock(ExtendedProperties.of(TFCBlocks.SAND.get(SandBlockType.RED).get()).noOcclusion().mapColor(MapColor.NONE).randomTicks().blockEntity(TFCBlockEntities.PILE)))
            .blockstate(ModelUtils.generateSandLayersFromBlock(ResourceLocation.fromNamespaceAndPath("ad_astra", "block/venus_sand")))
            .loot((ctx, p) -> ctx.add(p, LootTable.lootTable()))
            .item(BlockItem::new).model(ModelUtils.blockItemModel(ResourceLocation.fromNamespaceAndPath("ad_astra", "block/venus_sand"))).build()
            .register();

    private static BlockEntry<SandLayerBlock> registerSandLayerBlock(String name, NonNullSupplier<Block> initalProperties, ResourceLocation modelPath) {
        return registerSandLayerBlock(name, initalProperties, modelPath, modelPath);
    }

    private static BlockEntry<SandLayerBlock> registerSandLayerBlock(String name, NonNullSupplier<Block> initalProperties, ResourceLocation modelPath, ResourceLocation itemModelPath) {
        return TFGCore.REGISTRATE.block(name, SandLayerBlock::new)
                .initialProperties(initalProperties)
                .blockstate(ModelUtils.generateSandLayersFromBlock(modelPath))
                .item(BlockItem::new).model(ModelUtils.blockItemModel(modelPath)).build()
                .loot((ctx, p) -> ctx.add(p, LootTable.lootTable()))
                .properties(p -> p.noOcclusion().mapColor(MapColor.NONE))
                .register();
    }

    //#endregion

    /// Fluid blocks

    public static final BlockEntry<LiquidBlock> MARS_WATER = TFGCore.REGISTRATE.block("fluid/semiheavy_ammoniacal_water", p -> new LiquidBlock(TFGFluids.MARS_WATER.source(), p))
            .initialProperties(() -> Blocks.WATER)
            .blockstate(ModelUtils.blockVariants(TFGCore.id("block/fluid/semiheavy_ammoniacal_water")))
            .properties(p -> p.mapColor(MapColor.WARPED_WART_BLOCK).noLootTable())
            .color(() -> () -> ((blockState, blockAndTintGetter, blockPos, i) -> 0x55d9b1))
            .register();

    public static final BlockEntry<LiquidBlock> MUDDY_WATER = TFGCore.REGISTRATE.block("fluid/muddy_water", p -> new LiquidBlock(TFGFluids.MUDDY_WATER.source(), p))
            .initialProperties(() -> Blocks.WATER)
            .blockstate(ModelUtils.blockVariants(TFGCore.id("block/fluid/muddy_water")))
            .properties(p -> p.mapColor(MapColor.TERRACOTTA_BROWN).noLootTable())
            .color(() -> () -> ((blockState, blockAndTintGetter, blockPos, i) -> 0x734B26))
            .register();

    public static final BlockEntry<LiquidBlock> SULFUR_FUMES = TFGCore.REGISTRATE.block("fluid/sulfur_fumes", p -> new LiquidBlock(TFGFluids.SULFUR_FUMES.source(), p))
            .initialProperties(() -> Blocks.WATER)
            .blockstate(ModelUtils.blockVariants(TFGCore.id("block/fluid/sulfur_fumes")))
            .properties(p -> p.mapColor(MapColor.TERRACOTTA_WHITE).noLootTable().noCollission())
            .color(() -> () -> ((blockState, blockAndTintGetter, blockPos, i) -> 0xe8e8d8))
            .register();

    public static final BlockEntry<LiquidBlock> GEYSER_SLURRY = TFGCore.REGISTRATE.block("fluid/geyser_slurry", p -> new LiquidBlock(TFGFluids.GEYSER_SLURRY.source(), p))
            .initialProperties(() -> Blocks.WATER)
            .blockstate(ModelUtils.blockVariants(TFGCore.id("block/fluid/geyser_slurry")))
            .properties(p -> p.mapColor(MapColor.GLOW_LICHEN).noLootTable())
            .color(() -> () -> ((blockState, blockAndTintGetter, blockPos, i) -> 0xa3c0cc))
            .register();

    ///// Misc blocks

    public static final BlockEntry<PiglinDisguiseBlock> PIGLIN_DISGUISE_BLOCK = TFGCore.REGISTRATE.block("piglin_disguise_block", PiglinDisguiseBlock::new)
            .properties(p -> p
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(0.1f)
                    .sound(SoundType.DRIPSTONE_BLOCK)
                    .pushReaction(PushReaction.DESTROY)
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false))
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .blockstate((ctx, prov) -> ModelUtils.cardinalBlock(prov.getVariantBuilder(ctx.getEntry()), prov.models().getExistingFile(TFGCore.id("block/piglin_disguise_block"))))
            .register();

    public static final BlockEntry<VolatileBlock> VOLATILE_BLOCK = TFGCore.REGISTRATE.block("volatile_block", VolatileBlock::new)
            .properties(p -> p.strength(1.5f, 10).sound(SoundType.STONE).requiresCorrectToolForDrops())
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(), prov.models().cubeAll(ctx.getName(), ResourceLocation.withDefaultNamespace("block/magma"))))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new).build()
            .register();

    public static final BlockEntry<LandmineBlock> LANDMINE = TFGCore.REGISTRATE.block("landmine", LandmineBlock::new)
            .properties(p -> p.strength(0.5f).sound(SoundType.METAL).requiresCorrectToolForDrops())
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.getEntry(), prov.models().cubeAll(ctx.getName(), ResourceLocation.withDefaultNamespace("block/target_top"))))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new).build()
            .register();

    public static final BlockEntry<DryIceBlock> DRY_ICE = TFGCore.REGISTRATE.block("dry_ice", DryIceBlock::new)
            .initialProperties(() -> Blocks.ICE)
            .properties(p -> p.sound(SoundType.BONE_BLOCK))
            .item(BlockItem::new).model(ModelUtils.layeredItemModel(TFGCore.id("item/dry_ice"))).build()
            .register();

    public static final BlockEntry<ArtisanTableBlock> ARTISAN_TABLE = TFGCore.REGISTRATE.block("artisan_table",
            (p) -> new ArtisanTableBlock(ExtendedProperties.of(TFCBlocks.WOODS.get(Wood.HICKORY).get(Wood.BlockType.SEWING_TABLE).get())))
            .blockstate((ctx, prov) -> ModelUtils.cardinalBlock(prov.getVariantBuilder(ctx.getEntry()), prov.models().getExistingFile(TFGCore.id("block/artisan_table"))))
            .item(BlockItem::new).build()
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.MINEABLE_WITH_AXE)
            .register();

    public static final BlockEntry<ActiveCardinalBlock> SAMPLE_RACK = TFGCore.REGISTRATE.block("sample_rack", ActiveCardinalBlock::new)
            .properties(p -> p.sound(SoundType.COPPER).strength(5, 6).mapColor(MapColor.COLOR_LIGHT_GRAY).noOcclusion())
            .addLayer(() -> RenderType::cutout)
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .tag(CustomTags.MINEABLE_WITH_CONFIG_VALID_PICKAXE_WRENCH)
            .item(BlockItem::new).setData(ProviderType.ITEM_MODEL, NonNullBiConsumer.noop()).build()
            .register();

    public static final BlockEntry<ActiveCardinalBlock> GROWTH_MONITOR = TFGCore.REGISTRATE.block("growth_monitor", ActiveCardinalBlock::new)
            .properties(p -> p.sound(SoundType.COPPER).strength(5, 6).mapColor(MapColor.COLOR_LIGHT_GRAY).noOcclusion().lightLevel((state) -> (int) (0.8 * 15.0F)))
            .addLayer(() -> RenderType::cutout)
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .item(BlockItem::new).setData(ProviderType.ITEM_MODEL, NonNullBiConsumer.noop()).build()
            .register();

    public static final BlockEntry<ActiveCardinalBlock> CULTIVATION_MONITOR = TFGCore.REGISTRATE.block("cultivation_monitor", ActiveCardinalBlock::new)
            .properties(p -> p.sound(SoundType.COPPER).strength(5, 6).mapColor(MapColor.COLOR_LIGHT_GRAY).noCollission().noOcclusion().lightLevel((state) -> (int) (0.8 * 15.0F)))
            .blockstate(ModelUtils.existingActiveCardinalModel(TFGCore.id("block/machines/cultivation_monitor/cultivation_monitor")))
            .addLayer(() -> RenderType::cutout)
            .item(BlockItem::new).setData(ProviderType.ITEM_MODEL, NonNullBiConsumer.noop()).build()
            .register();

    public static final BlockEntry<Block> QUARTZ_CRUCIBLE = TFGCore.REGISTRATE.block("quartz_crucible", Block::new)
            .properties(p -> p.sound(SoundType.STONE).strength(3).mapColor(MapColor.QUARTZ).noOcclusion())
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new).setData(ProviderType.ITEM_MODEL, NonNullBiConsumer.noop()).build()
            .register();

    public static final BlockEntry<GasBurnerBlock> GAS_BURNER = TFGCore.REGISTRATE.block("gas_burner",
            p -> new GasBurnerBlock(ExtendedProperties.of(p)
                    .sound(SoundType.LANTERN)
                    .strength(5, 10)
                    .mapColor(MapColor.COLOR_BLACK)
                    .noOcclusion()
                    .blockEntity(TFGBlockEntities.GAS_BURNER)
                    .lightLevel(state -> state.getValue(GasBurnerBlock.LIT) ? 12 : 0)
                    .serverTicks(GasBurnerBlockEntity::serverTick)))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());
                for (int level = 0; level <= Collections.max(GasBurnerBlock.SET_LEVEL.getPossibleValues()); level++) {

                    for (boolean lit : GasBurnerBlock.LIT.getPossibleValues()) {

                        String litString = lit ? "lit" : "unlit";
                        var model = prov.models().withExistingParent(ctx.getName() + "/gas_burner_" + level + "_" + litString, TFGCore.id("block/gas_burner_parent"))
                                .texture("flame", TFGCore.id("block/gas_burner/gas_burner_" + litString))
                                .texture("indicator", TFGCore.id("block/gas_burner/level_indicator_" + level));

                        for (Direction dir : Direction.Plane.HORIZONTAL) {
                            builder.partialState()
                                    .with(GasBurnerBlock.SET_LEVEL, level)
                                    .with(GasBurnerBlock.LIT, lit)
                                    .with(GasBurnerBlock.FACING, dir.getOpposite())
                                    .modelForState()
                                    .modelFile(model)
                                    .rotationY((int) dir.toYRot())
                                    .addModel();
                        }
                    }
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFCTags.Blocks.THERMOMETER_READABLE, FLTags.Blocks.OVEN_BLOCKS, FLTags.Blocks.OVEN_INSULATION)
            .loot((lt, block) -> lt.add(block, LootTable.lootTable()
                    .withPool(LootPool.lootPool()
                            .name("loot_pool")
                            .setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(block)
                                    .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))
                                    .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                            .copy("", "BlockEntityTag", CopyNbtFunction.MergeStrategy.REPLACE)))
                            .when(ExplosionCondition.survivesExplosion()))))
            .item(GasBurnerBlockItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/" + ctx.getName() + "/gas_burner_0_unlit")))
            .build()
            .register();

    public static final BlockEntry<StorageProviderBlock> STORAGE_PROVIDER = TFGCore.REGISTRATE.block("storage_provider", p -> new StorageProviderBlock())
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .item(BlockItem::new).setData(ProviderType.ITEM_MODEL, NonNullBiConsumer.noop()).build()
            .register();

    public static final BlockEntry<CeramicPotBlock> CERAMIC_POT = TFGCore.REGISTRATE
            .block("ceramic_pot", p -> new CeramicPotBlock(ExtendedProperties.of(TFCBlocks.POT.get())
                    .sound(SoundType.DECORATED_POT)
                    .blockEntity(TFGBlockEntities.CERAMIC_POT)
                    .strength(2.0f, 5.0f)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(CeramicPotBlock.LIT) ? 15 : 0)
                    .ticks(CeramicPotBlockEntity::serverTick, CookingApplianceBlockEntity::clientTick)))
            .addLayer(() -> RenderType::cutout)
            .blockstate((ctx, prov) -> {
                var builder = prov.getMultipartBuilder(ctx.getEntry());
                var standalonePot = prov.models().withExistingParent("block/cooking_appliances/" + ctx.getName(), TFGCore.id("block/" + ctx.getName() + "_parent"));
                var firepitPot = prov.models().withExistingParent("block/cooking_appliances/firepit_" + ctx.getName(), TFGCore.id("block/firepit_" + ctx.getName() + "_parent"));
                var firepitUnlit = prov.models().getExistingFile(ResourceLocation.fromNamespaceAndPath("tfc", "block/firepit_unlit"));
                var firepitLit = prov.models().getExistingFile(ResourceLocation.fromNamespaceAndPath("tfc", "block/firepit_lit_low"));

                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    int yRot = ((int) dir.toYRot() + 180) % 360;
                    builder.part().modelFile(standalonePot).rotationY(yRot).addModel()
                            .condition(CeramicPotBlock.FACING, dir)
                            .condition(CeramicPotBlock.FIREPIT, false)
                            .end();
                    builder.part().modelFile(firepitPot).rotationY(yRot).addModel()
                            .condition(CeramicPotBlock.FACING, dir)
                            .condition(CeramicPotBlock.FIREPIT, true)
                            .end();
                    builder.part().modelFile(firepitUnlit).rotationY(yRot).addModel()
                            .condition(CeramicPotBlock.FACING, dir)
                            .condition(CeramicPotBlock.FIREPIT, true)
                            .condition(CeramicPotBlock.LIT, false)
                            .end();
                    builder.part().modelFile(firepitLit).rotationY(yRot).addModel()
                            .condition(CeramicPotBlock.FACING, dir)
                            .condition(CeramicPotBlock.FIREPIT, true)
                            .condition(CeramicPotBlock.LIT, true)
                            .end();
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFCTags.Blocks.THERMOMETER_READABLE)
            .loot((lt, block) -> lt.add(block, LootTable.lootTable()
                    .withPool(LootPool.lootPool()
                            .name("loot_pool")
                            .setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(block)
                                    .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))
                                    .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                            .copy("inventory", "BlockEntityTag.inventory", CopyNbtFunction.MergeStrategy.REPLACE)))
                            .when(ExplosionCondition.survivesExplosion()))))
            .item(CeramicPotBlockItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName())))
            .build()
            .register();

    public static final BlockEntry<CopperPotBlock> COPPER_POT = TFGCore.REGISTRATE
            .block("copper_pot", p -> new CopperPotBlock(ExtendedProperties.of(Blocks.COPPER_BLOCK)
                    .blockEntity(TFGBlockEntities.COPPER_POT)
                    .strength(2.0f, 6.0f)
                    .mapColor(MapColor.COLOR_ORANGE)
                    .noOcclusion()
                    .ticks(CookingApplianceBlockEntity::serverTick, CookingApplianceBlockEntity::clientTick)))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());
                for (int level = 0; level <= Collections.max(CookingApplianceBlock.RECEIVED_HEAT.getPossibleValues()); level++) {

                    var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName() + "_" + level, TFGCore.id("block/" + ctx.getName() + "_parent"))
                            .texture("0", TFGCore.id("block/cooking_appliances/" + ctx.getName() + "_" + level));

                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        builder.partialState()
                                .with(CookingApplianceBlock.RECEIVED_HEAT, level)
                                .with(CopperPotBlock.FACING, dir)
                                .modelForState()
                                .modelFile(model)
                                .rotationY((int) dir.toYRot())
                                .addModel();
                    }
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFCTags.Blocks.THERMOMETER_READABLE)
            .loot((lt, block) -> lt.add(block, LootTable.lootTable()
                    .withPool(LootPool.lootPool()
                            .name("loot_pool")
                            .setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(block)
                                    .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))
                                    .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                            .copy("inventory", "BlockEntityTag.inventory", CopyNbtFunction.MergeStrategy.REPLACE)))
                            .when(ExplosionCondition.survivesExplosion()))))
            .item(CookingApplianceBlockItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName() + "_0")))
            .build()
            .register();

    public static final BlockEntry<CondenserBlock> CONDENSER = TFGCore.REGISTRATE
            .block("condenser", p -> new CondenserBlock(ExtendedProperties.of(Blocks.COPPER_BLOCK)
                    .sound(SoundType.COPPER)
                    .strength(2.0f, 6.0f)
                    .noOcclusion()
                    .blockEntity(TFGBlockEntities.CONDENSER)
                    .mapColor(MapColor.COLOR_ORANGE)
                    .serverTicks(CondenserBlockEntity::serverTick)))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());
                var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName(), TFGCore.id("block/" + ctx.getName() + "_parent"))
                        .texture("0", TFGCore.id("block/cooking_appliances/" + ctx.getName()));
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    builder.partialState()
                            .with(CondenserBlock.FACING, dir)
                            .modelForState()
                            .modelFile(model)
                            .rotationY((int) dir.toYRot())
                            .addModel();
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName())))
            .build()
            .register();

    public static final BlockEntry<SkilletBlock> SKILLET = TFGCore.REGISTRATE
            .block("skillet", p -> new SkilletBlock(ExtendedProperties.of(Blocks.IRON_BLOCK)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .blockEntity(TFGBlockEntities.SKILLET)
                    .strength(2.0f, 7.0f)
                    .mapColor(MapColor.COLOR_BLACK)
                    .noOcclusion()
                    .ticks(CookingApplianceBlockEntity::serverTick, CookingApplianceBlockEntity::clientTick)))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());
                var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName(), TFGCore.id("block/" + ctx.getName() + "_parent"))
                        .texture("0", TFGCore.id("block/cooking_appliances/" + ctx.getName()));
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    builder.partialState()
                            .with(SkilletBlock.FACING, dir)
                            .modelForState()
                            .modelFile(model)
                            .rotationY((int) dir.toYRot())
                            .addModel();
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFCTags.Blocks.THERMOMETER_READABLE)
            .loot(RegistrateBlockLootTables::dropSelf)
            .item(BlockItem::new)
            .tag(TFCTags.Items.USABLE_ON_TOOL_RACK)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName())))
            .build()
            .register();

    public static final BlockEntry<MixingBowlBlock> MIXING_BOWL = TFGCore.REGISTRATE
            .block("mixing_bowl", p -> new MixingBowlBlock(ExtendedProperties.of(Blocks.CRAFTING_TABLE)
                    .sound(SoundType.SCAFFOLDING)
                    .blockEntity(TFGBlockEntities.MIXING_BOWL)
                    .strength(1.0F, 3.0f)
                    .mapColor(MapColor.WOOD)
                    .noOcclusion()
                    .ticks(MixingBowlBlockEntity::serverTick, CookingApplianceBlockEntity::clientTick)))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());
                var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName(), TFGCore.id("block/" + ctx.getName() + "_parent"))
                        .texture("0", TFGCore.id("block/cooking_appliances/" + ctx.getName() + "_bottom"))
                        .texture("1", TFGCore.id("block/cooking_appliances/" + ctx.getName() + "_side"));
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    builder.partialState()
                            .with(MixingBowlBlock.FACING, dir)
                            .modelForState()
                            .modelFile(model)
                            .rotationY((int) dir.toYRot())
                            .addModel();
                }
            })
            .tag(BlockTags.MINEABLE_WITH_AXE)
            .loot((tables, block) -> tables.add(block, LootTable.lootTable()
                    .withPool(LootPool.lootPool()
                            .setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(block)
                                    .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))
                                    .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                            .copy("inventory", "BlockEntityTag.inventory", CopyNbtFunction.MergeStrategy.REPLACE)))
                            .when(ExplosionCondition.survivesExplosion()))))
            .item(MixingBowlItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName())))
            .build()
            .register();

    public static final BlockEntry<FireBoxBlock> FIRE_BOX = TFGCore.REGISTRATE
            .block("fire_box", p -> new FireBoxBlock(ExtendedProperties.of(Blocks.IRON_BLOCK)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .strength(2.0f, 6.0f)
                    .noOcclusion()
                    .mapColor(MapColor.COLOR_BLACK)
                    .blockEntity(TFGBlockEntities.FIRE_BOX)
                    .lightLevel(state -> state.getValue(GasBurnerBlock.LIT) ? 12 : 0)
                    .serverTicks(FireBoxBlockEntity::serverTick)))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());
                for (boolean lit : FireBoxBlock.LIT.getPossibleValues()) {
                    String litString = lit ? "_lit" : "";

                    var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName() + litString,
                            TFGCore.id("block/" + ctx.getName() + litString + "_parent"));
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        builder.partialState()
                                .with(FireBoxBlock.LIT, lit)
                                .with(FireBoxBlock.FACING, dir)
                                .modelForState()
                                .modelFile(model)
                                .rotationY((int) dir.getOpposite().toYRot())
                                .addModel();
                    }
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFCTags.Blocks.THERMOMETER_READABLE, FLTags.Blocks.OVEN_BLOCKS, FLTags.Blocks.OVEN_INSULATION)
            .item(BlockItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName())))
            .build()
            .register();

    public static final BlockEntry<FireBoxTopOvenBlock> FIRE_BOX_TOP_OVEN = TFGCore.REGISTRATE
            .block("fire_box_top_oven", p -> new FireBoxTopOvenBlock(ExtendedProperties.of(Blocks.IRON_BLOCK)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .strength(2.0f, 6.0f)
                    .noOcclusion()
                    .mapColor(MapColor.COLOR_BLACK)
                    .blockEntity(TFGBlockEntities.FIRE_BOX_TOP_OVEN)
                    .serverTicks(FireBoxTopOvenBlockEntity::serverTick)))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());
                int variantCount = 8;

                List<ModelFile> models = new ArrayList<>(variantCount);
                for (int variant = 0; variant <= variantCount - 1; variant++) {
                    var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName() + "_" + variant, TFGCore.id("block/" + ctx.getName() + "_parent"))
                            .texture("4", TFGCore.id("block/cooking_appliances/fire_box_oven_back_" + variant));
                    models.add(model);
                }

                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    var stateBuilder = builder.partialState().with(FireBoxTopOvenBlock.FACING, dir);
                    models.forEach(m -> stateBuilder.addModels(new ConfiguredModel(m, 0, (int) dir.getOpposite().toYRot(), false)));
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFCTags.Blocks.THERMOMETER_READABLE, FLTags.Blocks.OVEN_BLOCKS, FLTags.Blocks.OVEN_INSULATION)
            .item(BlockItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName() + "_0")))
            .build()
            .register();

    public static final Map<DyeColor, BlockEntry<BakingDishBlock>> BAKING_DISHES = Arrays.stream(DyeColor.values())
            .collect(Collectors.toMap(color -> color, color -> TFGCore.REGISTRATE
                    .block("baking_dish_" + color.getSerializedName(), p -> new BakingDishBlock(ExtendedProperties.of(Blocks.TERRACOTTA)
                            .sound(SoundType.DECORATED_POT)
                            .blockEntity(TFGBlockEntities.BAKING_DISH)
                            .strength(2.0f, 5.0f)
                            .mapColor(color.getMapColor())
                            .noOcclusion()))
                    .blockstate((ctx, prov) -> {
                        var builder = prov.getVariantBuilder(ctx.getEntry());

                        // Generates the unfired model for the unfired dyed baking dish items.
                        prov.models().withExistingParent("cooking_appliances/" + ctx.getName() + "_unfired", TFGCore.id("block/baking_dish_open_parent"))
                                .texture("0", TFGCore.id("block/cooking_appliances/" + ctx.getName() + "_unfired"));

                        for (boolean sealed : BakingDishBlock.SEALED.getPossibleValues()) {
                            String open = sealed ? "_closed" : "_open";

                            var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName() + open, TFGCore.id("block/baking_dish" + open + "_parent"))
                                    .texture("0", TFGCore.id("block/cooking_appliances/" + ctx.getName()));
                            for (Direction dir : Direction.Plane.HORIZONTAL) {

                                builder.partialState()
                                        .with(BakingDishBlock.SEALED, sealed)
                                        .with(BakingDishBlock.FACING, dir)
                                        .modelForState()
                                        .modelFile(model)
                                        .rotationY((int) dir.getOpposite().toYRot())
                                        .addModel();
                            }
                        }
                    })
                    .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFGTags.Blocks.BAKING_DISHES)
                    .loot((tables, block) -> tables.add(block, LootTable.lootTable()
                            .withPool(LootPool.lootPool()
                                    .setRolls(ConstantValue.exactly(1))
                                    .add(AlternativesEntry.alternatives(
                                            LootItem.lootTableItem(block)
                                                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                                            .setProperties(StatePropertiesPredicate.Builder.properties()
                                                                    .hasProperty(BakingDishBlock.SEALED, true)))
                                                    .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))
                                                    .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                                            .copy("inventory", "BlockEntityTag.inventory", CopyNbtFunction.MergeStrategy.REPLACE)),
                                            LootItem.lootTableItem(block)))
                                    .when(ExplosionCondition.survivesExplosion()))))
                    .item(BakingDishItem::new)
                    .tag(TFGTags.Items.BAKING_DISHES)
                    .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName() + "_open"))
                            .override()
                            .predicate(ResourceLocation.fromNamespaceAndPath(TerraFirmaCraft.MOD_ID, "sealed"), 1.0f)
                            .model(prov.getExistingFile(prov.modLoc("block/cooking_appliances/" + ctx.getName() + "_closed"))))
                    .build()
                    .register()));

    public static final BlockEntry<BakingDishBlock> BAKING_DISH_CERAMIC = TFGCore.REGISTRATE
            .block("baking_dish_ceramic", p -> new BakingDishBlock(ExtendedProperties.of(Blocks.TERRACOTTA)
                    .sound(SoundType.DECORATED_POT)
                    .blockEntity(TFGBlockEntities.BAKING_DISH)
                    .strength(2.0f, 5.0f)
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .noOcclusion()))
            .blockstate((ctx, prov) -> {
                var builder = prov.getVariantBuilder(ctx.getEntry());

                // Generates the unfired model for the clay baking dish item.
                prov.models().withExistingParent("cooking_appliances/baking_dish_unfired", TFGCore.id("block/baking_dish_open_parent"))
                        .texture("0", TFGCore.id("block/cooking_appliances/baking_dish_unfired"));

                for (boolean sealed : BakingDishBlock.SEALED.getPossibleValues()) {
                    String open = sealed ? "_closed" : "_open";

                    var model = prov.models().withExistingParent("cooking_appliances/" + ctx.getName() + open, TFGCore.id("block/baking_dish" + open + "_parent"))
                            .texture("0", TFGCore.id("block/cooking_appliances/" + ctx.getName()));
                    for (Direction dir : Direction.Plane.HORIZONTAL) {

                        builder.partialState()
                                .with(BakingDishBlock.SEALED, sealed)
                                .with(BakingDishBlock.FACING, dir)
                                .modelForState()
                                .modelFile(model)
                                .rotationY((int) dir.getOpposite().toYRot())
                                .addModel();
                    }
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, TFGTags.Blocks.BAKING_DISHES)
            .loot((tables, block) -> tables.add(block, LootTable.lootTable()
                    .withPool(LootPool.lootPool()
                            .setRolls(ConstantValue.exactly(1))
                            .add(AlternativesEntry.alternatives(
                                    LootItem.lootTableItem(block)
                                            .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                                    .setProperties(StatePropertiesPredicate.Builder.properties()
                                                            .hasProperty(BakingDishBlock.SEALED, true)))
                                            .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))
                                            .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                                    .copy("inventory", "BlockEntityTag.inventory", CopyNbtFunction.MergeStrategy.REPLACE)),
                                    LootItem.lootTableItem(block)))
                            .when(ExplosionCondition.survivesExplosion()))))
            .item(BakingDishItem::new)
            .tag(TFGTags.Items.BAKING_DISHES)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/cooking_appliances/" + ctx.getName() + "_open"))
                    .override()
                    .predicate(ResourceLocation.fromNamespaceAndPath(TerraFirmaCraft.MOD_ID, "sealed"), 1.0f)
                    .model(prov.getExistingFile(prov.modLoc("block/cooking_appliances/" + ctx.getName() + "_closed"))))
            .build()
            .register();

    public static <T extends Block> NonNullBiConsumer<RegistrateBlockLootTables, T> dropBetween(Supplier<Item> item, int min, int max) {
        return (ctx, b) -> ctx.add(b, LootTable.lootTable().withPool(
                LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(item.get()).apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max))))));
    }
}
