package su.terrafirmagreg.core.client;

import static earth.terrarium.adastra.client.forge.AdAstraClientForge.ITEM_RENDERERS;

import java.util.function.BiConsumer;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderManager;

import net.dries007.tfc.TerraFirmaCraft;
import net.dries007.tfc.common.blocks.wood.Wood;
import net.dries007.tfc.util.Helpers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import earth.terrarium.adastra.client.models.entities.vehicles.RocketModel;
import earth.terrarium.adastra.client.renderers.entities.vehicles.RocketRenderer;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.CommonProxy;
import su.terrafirmagreg.core.common.data.*;
import su.terrafirmagreg.core.common.data.blocks.*;
import su.terrafirmagreg.core.common.data.items.TFGItems;
import su.terrafirmagreg.core.common.particle.*;
import su.terrafirmagreg.core.common.tfgt.machine.render.BouleRender;
import su.terrafirmagreg.core.common.tfgt.machine.render.DynamicTankFluidRender;
import su.terrafirmagreg.core.common.tfgt.machine.render.DynamicTankPartRender;
import su.terrafirmagreg.core.common.tfgt.machine.render.GeyserReserveFluidRender;
import su.terrafirmagreg.core.world.dimension_effects.BeneathEffects;
import su.terrafirmagreg.core.world.dimension_effects.MercuryEffects;
import su.terrafirmagreg.core.world.dimension_effects.VenusEffects;

public class ClientProxy extends CommonProxy {
    @SuppressWarnings("removal")
    public ClientProxy() {
        super();
        initializeDynamicRenders();

        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(ForgeClientEventListener::registerColorHandlerBlocks);
        bus.addListener(ForgeClientEventListener::registerColorHandlerItems);
        bus.addListener(ForgeClientEventListener::registerRenderers);
        bus.addListener(ForgeClientEventListener::registerReloadListeners);
    }

    @SubscribeEvent
    public void registerParticles(@NotNull RegisterParticleProvidersEvent event) {
        // railgun animation
        event.registerSpriteSet(TFGParticles.RAILGUN_BOOM.get(), RailgunBoomProvider::new);
        event.registerSpriteSet(TFGParticles.RAILGUN_AMMO.get(), RailgunAmmoProvider::new);
        // prospector
        event.registerSpriteSet(TFGParticles.ORE_PROSPECTOR.get(), OreProspectorProvider::new);
        event.registerSpriteSet(TFGParticles.ORE_PROSPECTOR_VEIN.get(), OreProspectorVeinProvider::new);
        // martian wind
        event.registerSpriteSet(TFGParticles.DARK_MARS_WIND.get(), (set) -> (new ColoredWindParticleProvider(set, 0xbe6621))); // avg color of red sand
        event.registerSpriteSet(TFGParticles.MEDIUM_MARS_WIND.get(), (set) -> (new ColoredWindParticleProvider(set, 0xc48456))); // avg color of ad astra mars sand
        event.registerSpriteSet(TFGParticles.LIGHT_MARS_WIND.get(), (set) -> (new ColoredWindParticleProvider(set, 0xcf9f59))); // avg color of ad astra venus sand
        // environmental
        event.registerSpriteSet(TFGParticles.VOLCANO_SMOKE.get(), VolcanoSmokeProvider::new);
        event.registerSpriteSet(TFGParticles.LARGE_SMOKE.get(), LargeSmokeProvider::new);
        // Decompression event
        event.registerSpriteSet(TFGParticles.DECOMPRESSION.get(), DecompressionParticle.Provider::new);
        // for machines
        event.registerSpriteSet(TFGParticles.COOLING_STEAM.get(), CoolingSteamProvider::new);
        event.registerSpriteSet(TFGParticles.GEOTHERMAL_STEAM.get(), GeothermalSteamProvider::new);
        event.registerSpriteSet(TFGParticles.GEYSER_POOF.get(), GeyserPoofProvider::new);
        event.registerSpriteSet(TFGParticles.NOXIOUS_GAS.get(), NoxiousGasProvider::new);
        event.registerSpriteSet(TFGParticles.FISH_SCHOOL.get(), FishSchoolProvider::new);
    }

    @SuppressWarnings("removal")
    @SubscribeEvent
    public void clientSetup(FMLClientSetupEvent evt) {
        evt.enqueueWork(() -> {
            // Fluid rendering
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.MARS_WATER.getFlowing(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.MARS_WATER.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.MUDDY_WATER.getFlowing(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.MUDDY_WATER.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.SULFUR_FUMES.getFlowing(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.SULFUR_FUMES.getSource(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.GEYSER_SLURRY.getFlowing(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGFluids.GEYSER_SLURRY.getSource(), RenderType.translucent());

            // Translucent blocks
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Mars.MARS_ICE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Mars.MARS_ICICLE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks.DRY_ICE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Casings.REFLECTOR_BLOCK.get(), RenderType.translucent());

            // TFC's special connected texture dirts
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.SANDY_LOAM_DUFF.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.SILTY_LOAM_DUFF.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.SILT_DUFF.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.LOAM_DUFF.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.ALFISOL_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.ALFISOL_CLAY_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.ALFISOL_DUFF.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.MOLLISOL_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.MOLLISOL_CLAY_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.MOLLISOL_DUFF.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.OXISOL_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.OXISOL_CLAY_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.OXISOL_DUFF.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.PODZOL_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.PODZOL_CLAY_GRASS.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_Earth.PODZOL_DUFF.get(), RenderType.cutoutMipped());

            // Plant transparency
            TFGBlocks_Earth.PLANTS.forEach((plant, block) -> ItemBlockRenderTypes.setRenderLayer(block.get(), RenderType.cutoutMipped()));

            // Fruit Trees.
            for (TFGFruitTree.FruitTreeType tree : TFGFruitTree.FruitTreeType.values()) {
                ItemBlockRenderTypes.setRenderLayer(TFGFruitTree.FRUIT_TREE_SAPLINGS.get(tree).get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(TFGFruitTree.FRUIT_TREE_POTTED_SAPLINGS.get(tree).get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(TFGFruitTree.FRUIT_TREE_LEAVES.get(tree).get(), RenderType.cutoutMipped());
                ItemBlockRenderTypes.setRenderLayer(TFGFruitTree.FRUIT_TREE_GROWING_BRANCHES.get(tree).get(), RenderType.cutout());
            }

            // Palm Trees.
            for (PalmTrees tree : PalmTrees.values()) {
                ItemBlockRenderTypes.setRenderLayer(TFGBlocks_PalmTrees.PALM_SAPLINGS.get(tree).get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(TFGBlocks_PalmTrees.PALM_CLUSTERS.get(tree).get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(TFGBlocks_PalmTrees.PALM_HEADS.get(tree).get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(TFGBlocks_PalmTrees.GROWING_PALM_HEADS.get(tree).get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(TFGBlocks_PalmTrees.POTTED_SAPLINGS.get(tree).get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(TFGBlocks_PalmTrees.PALM_LEAVES.get(tree).get(), RenderType.cutoutMipped());
            }
            ItemBlockRenderTypes.setRenderLayer(TFGBlocks_PalmTrees.PALM_HUSK.get(), RenderType.cutout());

            // Baking dishes sealed item model property
            TFGBlocks.BAKING_DISHES.values().forEach(dish -> ItemProperties.register(
                    dish.get().asItem(),
                    Helpers.identifier("sealed"),
                    (stack, level, entity, unused) -> stack.hasTag() ? 1.0f : 0f));

            ItemProperties.register(TFGBlocks.BAKING_DISH_CERAMIC.asItem(),
                    Helpers.identifier("sealed"),
                    (stack, level, entity, unused) -> stack.hasTag() ? 1.0f : 0f);

            // Wood
            TFGBlocks_Wood.WOODS.values().forEach(map -> {
                // Changes the item model when a barrel is sealed
                if (map.containsKey(Wood.BlockType.BARREL)) {
                    ItemProperties.register(
                            map.get(Wood.BlockType.BARREL).get().asItem(),
                            Helpers.identifier("sealed"),
                            (stack, level, entity, unused) -> stack.hasTag() ? 1.0f : 0f);
                }
            });
            for (TFGWood wood : TFGWood.VALUES) {
                if (wood.generateWood) {
                    Sheets.addWoodType(wood.getVanillaWoodType());
                }
            }

            // Create visuals
            TFGBlockEntities.registerAllVisuals();
        });
        onRegisterItemRenderers(ITEM_RENDERERS::put);
    }

    public void onRegisterItemRenderers(BiConsumer<Item, BlockEntityWithoutLevelRenderer> consumer) {
        consumer.accept(TFGItems.TIER_1_DOUBLE_ROCKET.get(), new RocketRenderer.ItemRenderer(RocketModel.TIER_1_LAYER, RocketRenderer.TIER_1_TEXTURE));
        consumer.accept(TFGItems.TIER_2_DOUBLE_ROCKET.get(), new RocketRenderer.ItemRenderer(RocketModel.TIER_2_LAYER, RocketRenderer.TIER_2_TEXTURE));
        consumer.accept(TFGItems.TIER_3_DOUBLE_ROCKET.get(), new RocketRenderer.ItemRenderer(RocketModel.TIER_3_LAYER, RocketRenderer.TIER_3_TEXTURE));
        consumer.accept(TFGItems.TIER_4_DOUBLE_ROCKET.get(), new RocketRenderer.ItemRenderer(RocketModel.TIER_4_LAYER, RocketRenderer.TIER_4_TEXTURE));
    }

    public void initializeDynamicRenders() {
        DynamicRenderManager.register(TFGCore.id("boule"), BouleRender.TYPE);
        DynamicRenderManager.register(TFGCore.id("dynamic_tank_fluid"), DynamicTankFluidRender.TYPE);
        DynamicRenderManager.register(TFGCore.id("dynamic_tank_parts"), DynamicTankPartRender.TYPE);
        DynamicRenderManager.register(TFGCore.id("geyser_reserve_fluid"), GeyserReserveFluidRender.TYPE);
    }

    @SubscribeEvent
    public void registerSpecialModels(ModelEvent.RegisterAdditional event) {
        TFGBlocks_Struts.STRUTS.forEach(blockEntry -> {
            ResourceLocation loc = blockEntry.getId().withPrefix("block/");
            event.register(loc);
        });

        event.register(ResourceLocation.fromNamespaceAndPath(TerraFirmaCraft.MOD_ID, "block/metal/smooth_pattern"));
    }

    @SubscribeEvent
    public void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(TFGCore.id("beneath_effects"), new BeneathEffects());
        event.register(TFGCore.id("venus_effects"), new VenusEffects());
        event.register(TFGCore.id("mercury_effects"), new MercuryEffects());
    }
}
