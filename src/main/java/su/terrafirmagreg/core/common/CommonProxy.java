package su.terrafirmagreg.core.common;

import static appeng.api.upgrades.Upgrades.add;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.data.chemical.material.event.PostMaterialEvent;
import com.gregtechceu.gtceu.api.data.medicalcondition.MedicalCondition;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.category.GTRecipeCategory;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.gregtechceu.gtceu.api.sound.SoundEntry;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DataPackRegistryEvent;

import appeng.core.definitions.AEItems;
import appeng.core.localization.GuiText;
import de.mari_023.ae2wtlib.AE2wtlib;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.*;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_FirmaCiv;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_PalmTrees;
import su.terrafirmagreg.core.common.data.fuel_type.FuelType;
import su.terrafirmagreg.core.common.data.items.TFGItems;
import su.terrafirmagreg.core.common.data.tfgt.*;
import su.terrafirmagreg.core.common.entity.ai.TFGBrain;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;
import su.terrafirmagreg.core.common.tfgt.TFGToolTypes;
import su.terrafirmagreg.core.common.tfgt.material.TFGMaterialHandler;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeIngredient;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeRecipeInfo;
import su.terrafirmagreg.core.compat.ad_astra.AdAstraCompat;
import su.terrafirmagreg.core.compat.ae2.AE2Compat;
import su.terrafirmagreg.core.compat.create.display_source.TFGDisplaySources;
import su.terrafirmagreg.core.compat.create.mechanicalArm.CustomArmInteractionPointTypes;
import su.terrafirmagreg.core.compat.grappling_hook.GrapplehookCompat;
import su.terrafirmagreg.core.config.TFGConfig;
import su.terrafirmagreg.core.network.TFGNetworkHandler;
import su.terrafirmagreg.core.utils.TFGHelpers;
import su.terrafirmagreg.core.utils.TFGModsResolver;
import su.terrafirmagreg.core.world.*;

public class CommonProxy {

    @SuppressWarnings("removal")
    public CommonProxy() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.register(this);
        bus.addListener(TFGConfig::onLoad);

        TFGCore.REGISTRATE.registerEventListeners(bus);
        bus.addListener(CustomArmInteractionPointTypes::onRegister);

        TFGNetworkHandler.init();
        TFGBlocks.init();
        TFGBlockEntities.init();
        TFGPartialModels.init();
        TFGItems.init();
        TFGCreativeTab.init();
        TFGFeatures.FEATURES.register(bus);
        TFGEntities.init();
        TFGParticles.register(bus);
        TFGPlacements.PLACEMENT_MODIFIERS.register(bus);
        TFGFluids.FLUIDS.register(bus);
        TFGSurfaceRules.SURFACE_RULES.register(bus);
        TFGSurfaceConditions.SURFACE_CONDITIONS.register(bus);
        TFGDensityFunctions.DENSITY_FUNCTIONS.register(bus);
        TFGContainers.CONTAINERS.register(bus);
        TFGEntityDataSerializers.ENTITY_DATA_SERIALIZERS.register(bus);
        TFGEffects.EFFECTS.register(bus);
        TFGRecipeTypes.RECIPE_TYPES.register(bus);
        TFGRecipeSerializers.RECIPE_SERIALIZERS.register(bus);
        TFGEvents.register();
        TFGStructureProcessors.STRUCTURE_PROCESSORS.register(bus);
        TFGLootConditions.LOOT_CONDITIONS.register(bus);

        TFGBrain.MEMORY_TYPES.register(bus);
        TFGBrain.SENSOR_TYPES.register(bus);
        TFGBrain.POI_TYPES.register(bus);

        TFGFoodTraits.init();

        bus.addGenericListener(SoundEntry.class, this::registerSounds);
        bus.addGenericListener(MachineDefinition.class, this::registerMachines);
        bus.addGenericListener(GTRecipeType.class, this::registerRecipeTypes);
        bus.addGenericListener(RecipeConditionType.class, this::registerRecipeConditions);
        bus.addGenericListener(MedicalCondition.class, this::registerMedicalConditions);
        bus.addGenericListener(GTRecipeCategory.class, this::registerRecipeCategories);

        TFGDisplaySources.init(bus);
        AdAstraCompat.RegisterEvents();
        AE2Compat.registerEvents();
        EnvironmentSystem.init();
    }

    @SubscribeEvent
    public void onPostRegisterMaterials(final PostMaterialEvent event) {
        TFGToolTypes.init();
        TFGHelpers.isMaterialRegistrationFinished = true;
        TFGMaterialHandler.postInit();
        TFGModifyMaterials.modify();
        TFGToolTypes.modify();
    }

    @SubscribeEvent
    public void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (TFGModsResolver.GRAPPLEMOD.isLoaded())
                GrapplehookCompat.init();
            addUpgrades(AEItems.WIRELESS_TERMINAL);
            addUpgrades(AEItems.WIRELESS_CRAFTING_TERMINAL);
            addUpgrades(AE2wtlib.PATTERN_ENCODING_TERMINAL);
            addUpgrades(AE2wtlib.PATTERN_ACCESS_TERMINAL);
            addUpgrades(AE2wtlib.UNIVERSAL_TERMINAL);
            addUpgrades(TFGItems.WIRELESS_ORDER_TERMINAL.get());
            add(AEItems.ENERGY_CARD, TFGItems.WIRELESS_ORDER_TERMINAL.get(), 2, GuiText.WirelessTerminals.getTranslationKey());
            add(AE2wtlib.QUANTUM_BRIDGE_CARD, TFGItems.WIRELESS_ORDER_TERMINAL.get(), 1, GuiText.WirelessTerminals.getTranslationKey());

            TFGBlockEntities.finaliseBEModification();
            TFGBlocks_FirmaCiv.registerFrames();
            TFGFluids.registerFluidInteractions();
            registerFlowerPots();
            TFGTrades.init();
            MicrobeIngredient.register();
            MicrobeRecipeInfo.register();

            for (MachineDefinition def : GTMultiMachines.LARGE_MINER) {
                if (def == null)
                    continue;
                def.setRecipeTypes(new GTRecipeType[] { TFGTRecipeTypes.TFG_ORE_MACERATOR_RECIPES });
            }
        });
    }

    @SubscribeEvent
    public void registerDataPackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(
                TFGRegistries.FUEL_TYPE,
                FuelType.CODEC,
                FuelType.NCODEC);
    }

    private void registerFlowerPots() {
        FlowerPotBlock emptyPot = (FlowerPotBlock) Blocks.FLOWER_POT;
        for (TFGFruitTree.FruitTreeType tree : TFGFruitTree.FruitTreeType.values()) {
            emptyPot.addPlant(TFGFruitTree.FRUIT_TREE_SAPLINGS.get(tree).getId(), TFGFruitTree.FRUIT_TREE_POTTED_SAPLINGS.get(tree));
        }
        for (PalmTrees tree : PalmTrees.values()) {
            emptyPot.addPlant(TFGBlocks_PalmTrees.PALM_SAPLINGS.get(tree).getId(), TFGBlocks_PalmTrees.POTTED_SAPLINGS.get(tree));
        }
    }

    private void addUpgrades(ItemLike item) {
        add(TFGItems.WIRELESS_CARD.get(), item, 1, GuiText.WirelessTerminals.getTranslationKey());
    }

    public void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        TFGMachines.init();
        TFGMultiMachines.init();
    }

    public void registerRecipeTypes(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeType> event) {
        TFGTRecipeTypes.init();
    }

    public void registerRecipeConditions(GTCEuAPI.RegisterEvent<ResourceLocation, RecipeConditionType<?>> event) {
        TFGRecipeConditions.init();
    }

    public void registerSounds(GTCEuAPI.RegisterEvent<ResourceLocation, SoundEntry> event) {
        TFGSounds.init();
    }

    public void registerMedicalConditions(GTCEuAPI.RegisterEvent<ResourceLocation, MedicalCondition> event) {
        TFGMedicalConditions.init();
    }

    public void registerRecipeCategories(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeCategory> event) {
        TFGRecipeCategories.init();
    }
}
