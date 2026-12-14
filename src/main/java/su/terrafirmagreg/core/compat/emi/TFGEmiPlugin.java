package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.eerussianguy.beneath.common.blocks.BeneathBlocks;
import com.eerussianguy.firmalife.common.blocks.FLBlocks;
import com.eerussianguy.firmalife.common.blocks.OvenType;
import com.eerussianguy.firmalife.common.util.Plantable;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTItems;

import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.items.TFCItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.crafting.StrictNBTIngredient;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.api.widget.*;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.TextureWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.screen.RecipeScreen;
import electrolyte.greate.compat.jei.category.animations.TieredAnimatedMechanicalPress;
import electrolyte.greate.registry.MechanicalMixers;
import electrolyte.greate.registry.MechanicalPresses;
import vazkii.patchouli.common.item.PatchouliItems;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.TFGRecipeTypes;
import su.terrafirmagreg.core.common.data.TFGRegistries;
import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Create;
import su.terrafirmagreg.core.common.data.items.TFGItems;
import su.terrafirmagreg.core.common.data.tfgt.TFGMultiMachines;
import su.terrafirmagreg.core.common.item.wearable.LiquidFuelJetpack;
import su.terrafirmagreg.core.common.recipe.*;
import su.terrafirmagreg.core.common.recipe.UnposterRecipe;
import su.terrafirmagreg.core.common.recipe.repair.ItemRepairRecipe;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.steam.TFGLargeBoilerMachine;
import su.terrafirmagreg.core.compat.ae2.terminal.OrderTerminalMenu;
import su.terrafirmagreg.core.compat.ae2.terminal.WOTMenu;
import su.terrafirmagreg.core.compat.emi.widgets.BasinlessTieredMixer;
import su.terrafirmagreg.core.compat.emi.widgets.BasinlessVacuumChamber;

@EmiEntrypoint
public class TFGEmiPlugin implements EmiPlugin {

    public static final Map<ResourceLocation, EmiRecipeCategory> ORE_VEIN_CATEGORIES = new HashMap<>();

    public static final EmiRecipeCategory COMBUSTION_ENGINE = new EmiRecipeCategory(TFGCore.id("combustion_engine"),
            EmiStack.of(TFGBlocks_Create.STEEL_COMBUSTION_ENGINE.asItem()));

    public static final EmiRecipeCategory BLOCK_INTERACTION = new EmiRecipeCategory(TFGCore.id("block_interaction"),
            EmiStack.of(TFCItems.MORTAR.get()));

    public static final EmiRecipeCategory ARTISAN_TABLE = new EmiRecipeCategory(TFGCore.id("artisan_table"),
            EmiStack.of(TFGBlocks.ARTISAN_TABLE.get()));

    public static final EmiRecipeCategory GAS_BURNER = new EmiRecipeCategory(TFGCore.id("gas_burner_fuel"),
            EmiStack.of(TFGBlocks.GAS_BURNER.get()));

    public static final EmiRecipeCategory LARGE_BOILER_BOOSTER = new EmiRecipeCategory(TFGCore.id("large_boiler_booster"),
            EmiStack.of(GTBlocks.FIREBOX_STEEL.asItem()));

    public static final EmiRecipeCategory ITEM_REPAIR = new EmiRecipeCategory(TFGCore.id("item_repair"),
            EmiStack.of(Items.ANVIL));

    public static final EmiRecipeCategory FLUID_VEIN_INFO = new EmiRecipeCategory(TFGCore.id("fluid_vein_info"),
            EmiStack.of(GTItems.PROSPECTOR_HV));

    public static final EmiRecipeCategory GREENHOUSE_PLANTABLE = new EmiRecipeCategory(TFGCore.id("greenhouse_plantable"),
            EmiStack.of(FLBlocks.LARGE_PLANTER.get()));

    public static final EmiRecipeCategory UNPOSTABLE = new EmiRecipeCategory(TFGCore.id("unpostable"),
            EmiStack.of(BeneathBlocks.UNPOSTER.get()));

    public static final EmiRecipeCategory FIELD_GUIDE = new EmiRecipeCategory(TFGCore.id("field_guide"),
            EmiStack.of(PatchouliItems.BOOK));

    public static final EmiRecipeCategory COPPER_POT = new EmiRecipeCategory(TFGCore.id("copper_pot"),
            EmiStack.of(TFGBlocks.COPPER_POT.get()));

    public static final EmiRecipeCategory CERAMIC_POT = new EmiRecipeCategory(TFGCore.id("ceramic_pot"),
            EmiStack.of(TFGBlocks.CERAMIC_POT.get()));

    public static final EmiRecipeCategory SKILLET = new EmiRecipeCategory(TFGCore.id("skillet"),
            EmiStack.of(TFGBlocks.SKILLET.get()));

    public static final EmiRecipeCategory MIXING_BOWL = new EmiRecipeCategory(TFGCore.id("mixing_bowl"),
            EmiStack.of(TFGBlocks.MIXING_BOWL.get()));

    public static final EmiRecipeCategory BAKING_DISH = new EmiRecipeCategory(TFGCore.id("baking_dish"),
            EmiStack.of(TFGBlocks.BAKING_DISHES.get(DyeColor.RED).get()));

    private static final List<ResourceLocation> DIMENSION_TAB_ORDER = List.of(
            ResourceLocation.withDefaultNamespace("overworld"),
            ResourceLocation.withDefaultNamespace("the_nether"),
            ResourceLocation.fromNamespaceAndPath("ad_astra", "moon"),
            ResourceLocation.fromNamespaceAndPath("ad_astra", "mars"),
            ResourceLocation.fromNamespaceAndPath("ad_astra", "venus"),
            ResourceLocation.fromNamespaceAndPath("ad_astra", "mercury"),
            ResourceLocation.fromNamespaceAndPath("ad_astra", "glacio"));

    public static EmiRecipeCategory getOreVeinCategory(ResourceLocation dimension) {
        return ORE_VEIN_CATEGORIES.computeIfAbsent(dimension, dim -> {
            ResourceLocation categoryId = TFGCore.id("ore_vein_info/" + dim.getNamespace() + "/" + dim.getPath());
            EmiRenderable icon = createDimensionCategoryIcon(EmiStack.of(GTItems.PROSPECTOR_LV), dim);
            return new EmiRecipeCategory(categoryId, icon) {
                @Override
                public Component getName() {
                    return Component.translatable("tfg.emi.ore_veins.category." + dim.getNamespace() + "." + dim.getPath());
                }
            };
        });
    }

    private static EmiRenderable createDimensionCategoryIcon(EmiStack baseIcon, ResourceLocation dimension) {
        var marker = GTRegistries.DIMENSION_MARKERS.get(dimension);
        if (marker == null || marker.getIcon().isEmpty()) {
            return baseIcon;
        }
        EmiStack dimensionStack = EmiStack.of(marker.getIcon());
        return (raw, x, y, delta) -> {
            baseIcon.render(raw, x, y, delta);
            raw.pose().pushPose();
            try {
                raw.pose().translate(x + 3, y + 6, 100);
                raw.pose().scale(0.9f, 0.9f, 1.0f);
                dimensionStack.render(raw, 0, 0, delta);
            } finally {
                raw.pose().popPose();
            }
        };
    }

    @Override
    public void register(EmiRegistry emiRegistry) {

        //Ore Veins
        List<OreVeinInfoRecipe> oreVeinRecipes = new ArrayList<>(Arrays.asList(ExportedOreVeinInfo.RECIPES));

        // These aren't normal ores so add them separately
        oreVeinRecipes.add(new OreVeinInfoRecipe("rose_quartz", "minecraft:overworld",
                80, 1, 60, 80, 10, 0, 0, false, false, false, 1,
                new String[] { "minecraft:blue_ice", "minecraft:snow_block" },
                new OreVeinInfoRecipe.WeightedBlock[] { new OreVeinInfoRecipe.WeightedBlock("rose_quartz", 60), new OreVeinInfoRecipe.WeightedBlock("quartzite", 40) },
                "tfg:earth/is_ice_sheet",
                new String[] { "biome.tfg.earth/ice_sheet", "biome.tfg.earth/ice_sheet_mountains", "biome.tfg.earth/ice_sheet_oceanic_mountains", "biome.tfg.earth/ice_sheet_shield_volcano",
                        "biome.tfg.earth/ice_sheet_tuyas", "biome.tfg.earth/subglacial_lake", "biome.tfg.earth/ice_sheet_tuyas_edge", "biome.tfg.earth/ice_sheet_oceanic",
                        "biome.tfg.earth/ice_sheet_shore", "biome.tfg.earth/glaciated_mountains", "biome.tfg.earth/glaciated_oceanic_mountains", "biome.tfg.earth/glaciated_shield_volcano" },
                null, null, null, -10,
                null));
        oreVeinRecipes.add(new OreVeinInfoRecipe("oilsands", "minecraft:overworld",
                80, 1, 60, 80, 0, 3, 5, false, true, false, 0,
                new String[] { "tfc:sand/white", "tfc:sand/yellow", "tfc:sand/red", "tfc:sand/brown", "tfc:sand/pink", "tfc:sand/green", "tfc:sand/black" },
                new OreVeinInfoRecipe.WeightedBlock[] { new OreVeinInfoRecipe.WeightedBlock("oilsands", 100) },
                null, null,
                null, null, null, null,
                new String[] { "tfg.ore_vein.oilsands.emi.0", "tfg.ore_vein.oilsands.emi.1" }));
        oreVeinRecipes.add(new OreVeinInfoRecipe("nether_oilsands", "minecraft:the_nether",
                1, 0.6, 50, 180, 0, 2, 3, false, true, false, 0,
                new String[] { "tfc:sand/white", "tfc:sand/yellow", "tfc:sand/red", "tfc:sand/brown", "tfc:sand/pink", "tfc:sand/green", "tfc:sand/black" },
                new OreVeinInfoRecipe.WeightedBlock[] { new OreVeinInfoRecipe.WeightedBlock("oilsands", 100) },
                "tfg:nether/has_oilsands", new String[] { "biome.tfg.nether/tar_pools" },
                null, null, null, null,
                null));
        oreVeinRecipes.add(new OreVeinInfoRecipe("nether_garnet_sands", "minecraft:the_nether",
                2, 0.75, 32, 60, 0, 3, 3, false, false, false, 0,
                new String[] { "minecraft:blackstone", "minecraft:deepslate", "tfc:rock/raw/basalt", "beneath:crackrack" },
                new OreVeinInfoRecipe.WeightedBlock[] { new OreVeinInfoRecipe.WeightedBlock("garnet_sand", 100) },
                "tfg:nether/is_ash_forest", new String[] { "biome.tfg.nether/ash_forest" },
                null, null, 50, null,
                null));

        List<ResourceLocation> orderedDimensions = oreVeinRecipes.stream()
                .map(OreVeinInfoRecipe::getDimension)
                .distinct()
                .sorted(Comparator.comparingInt((ResourceLocation dim) -> {
                    int idx = DIMENSION_TAB_ORDER.indexOf(dim);
                    return idx >= 0 ? idx : Integer.MAX_VALUE;
                }).thenComparing(ResourceLocation::toString))
                .toList();

        for (ResourceLocation dim : orderedDimensions) {
            EmiRecipeCategory category = getOreVeinCategory(dim);
            emiRegistry.addCategory(category);
            emiRegistry.addWorkstation(category, EmiStack.of(GTItems.PROSPECTOR_LV));
            emiRegistry.addWorkstation(category, EmiStack.of(GTItems.PROSPECTOR_HV));
            emiRegistry.addWorkstation(category, EmiStack.of(GTItems.PROSPECTOR_LuV));
            emiRegistry.addWorkstation(category, EmiIngredient.of(ItemTags.create(ResourceLocation.fromNamespaceAndPath("tfc", "propicks"))));
        }

        for (OreVeinInfoRecipe recipe : oreVeinRecipes) {
            emiRegistry.addRecipe(recipe);
        }

        // Combustion Engine
        emiRegistry.addCategory(COMBUSTION_ENGINE);
        emiRegistry.addWorkstation(COMBUSTION_ENGINE, EmiStack.of(TFGBlocks_Create.STEEL_COMBUSTION_ENGINE.asItem()));
        emiRegistry.addWorkstation(COMBUSTION_ENGINE, EmiStack.of(TFGBlocks_Create.ALUMINIUM_COMBUSTION_ENGINE.asItem()));
        emiRegistry.addWorkstation(COMBUSTION_ENGINE, EmiStack.of(TFGBlocks_Create.STAINLESS_STEEL_COMBUSTION_ENGINE.asItem()));
        emiRegistry.addWorkstation(COMBUSTION_ENGINE, EmiStack.of(TFGBlocks_Create.TITANIUM_COMBUSTION_ENGINE.asItem()));
        emiRegistry.addWorkstation(COMBUSTION_ENGINE, EmiStack.of(TFGItems.LIQUID_FUEL_JETPACK));

        for (var fuel : Minecraft.getInstance().level.registryAccess().registryOrThrow(TFGRegistries.FUEL_TYPE)) {
            emiRegistry.addRecipe(new CombustionEngineRecipe(fuel));
            LiquidFuelJetpack.registerFuel(fuel);
        }

        //Block Interactions
        emiRegistry.addCategory(BLOCK_INTERACTION);
        Arrays.stream(BlockInteractionInfo.RECIPES).forEach(emiRegistry::addRecipe);

        // Large Boiler Extras
        emiRegistry.addCategory(LARGE_BOILER_BOOSTER);
        emiRegistry.addWorkstation(LARGE_BOILER_BOOSTER,
                EmiStack.of(TFGMultiMachines.LARGE_BOILER_BRONZE.getBlock().asItem()));
        emiRegistry.addWorkstation(LARGE_BOILER_BOOSTER,
                EmiStack.of(TFGMultiMachines.LARGE_STEEL_BOILER.getBlock().asItem()));
        TFGLargeBoilerMachine.getBoosters().forEach(booster -> emiRegistry.addRecipe(new LargeBoilerBoosterRecipe(booster)));

        //Artisan Table
        emiRegistry.addCategory(ARTISAN_TABLE);
        emiRegistry.addWorkstation(ARTISAN_TABLE, EmiStack.of(TFGBlocks.ARTISAN_TABLE.get().asItem()));
        for (ArtisanRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.ARTISAN.get()).stream().toList()) {
            emiRegistry.addRecipe(new ArtisanTableEmiRecipe(recipe));
        }

        //Gas Burner
        emiRegistry.addCategory(GAS_BURNER);
        emiRegistry.addWorkstation(GAS_BURNER, EmiStack.of(TFGBlocks.GAS_BURNER.get().asItem()));
        for (GasBurnerFuelRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.GAS_BURNER_FUEL.get()).stream().toList()) {
            emiRegistry.addRecipe(new GasBurnerFuelEmiRecipe(recipe));
        }

        // Item Repair
        emiRegistry.addCategory(ITEM_REPAIR);
        emiRegistry.addWorkstation(ITEM_REPAIR, EmiStack.of(net.minecraft.world.item.Items.CRAFTING_TABLE));
        emiRegistry.addRecipeHandler(MenuType.CRAFTING, new ItemRepairCraftingRecipeHandler());
        emiRegistry.addRecipeHandler(OrderTerminalMenu.TYPE, new OrderTerminalRecipeHandler());
        emiRegistry.addRecipeHandler(WOTMenu.TYPE, new OrderTerminalRecipeHandler());
        for (ItemRepairRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(r -> r instanceof ItemRepairRecipe)
                .map(r -> (ItemRepairRecipe) r)
                .toList()) {
            emiRegistry.addRecipe(new ItemRepairEmiRecipe(recipe));
        }

        //Fluid Veins
        emiRegistry.addCategory(FLUID_VEIN_INFO);
        emiRegistry.addWorkstation(FLUID_VEIN_INFO, EmiStack.of(GTItems.PROSPECTOR_HV));
        emiRegistry.addWorkstation(FLUID_VEIN_INFO, EmiStack.of(GTItems.PROSPECTOR_LuV));
        GTRegistries.BEDROCK_FLUID_DEFINITIONS.entries().forEach(fluidDef -> emiRegistry.addRecipe(new FluidVeinRecipe(fluidDef)));

        //Greenhouse Plantable
        emiRegistry.addCategory(GREENHOUSE_PLANTABLE);
        for (Plantable plantable : Plantable.MANAGER.getValues()) {
            emiRegistry.addWorkstation(GREENHOUSE_PLANTABLE, EmiStack.of(GreenhousePlantableEmiRecipe.resolvePlanterBlock(plantable.getPlanterType())));
            emiRegistry.addRecipe(new GreenhousePlantableEmiRecipe(plantable));
        }

        emiRegistry.addCategory(UNPOSTABLE);
        emiRegistry.addWorkstation(UNPOSTABLE, EmiStack.of(BeneathBlocks.UNPOSTER.get()));
        for (UnposterRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.UNPOSTER.get()).stream().toList()) {
            emiRegistry.addRecipe(new UnposterEmiRecipe(recipe));
        }

        emiRegistry.addCategory(FIELD_GUIDE);
        emiRegistry.addWorkstation(FIELD_GUIDE, EmiStack.of(PatchouliItems.BOOK));
        emiRegistry.addWorkstation(FIELD_GUIDE, EmiIngredient.of(TFCTags.Items.LECTERNS));
        FieldGuideInfoLoader.load().forEach(emiRegistry::addRecipe);

        //Cooking Appliances
        emiRegistry.addCategory(COPPER_POT);
        emiRegistry.addWorkstation(COPPER_POT, EmiStack.of(TFGBlocks.COPPER_POT.get().asItem()));
        for (CopperPotRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.COPPER_POT.get())) {
            emiRegistry.addRecipe(new CopperPotEmiRecipe(recipe));
        }

        emiRegistry.addCategory(CERAMIC_POT);
        emiRegistry.addWorkstation(CERAMIC_POT, EmiStack.of(TFGBlocks.CERAMIC_POT.get().asItem()));
        for (CeramicPotRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.CERAMIC_POT.get())) {
            emiRegistry.addRecipe(new CeramicPotEmiRecipe(recipe));
        }

        emiRegistry.addCategory(SKILLET);
        emiRegistry.addWorkstation(SKILLET, EmiStack.of(TFGBlocks.SKILLET.get().asItem()));
        for (SkilletRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.SKILLET.get())) {
            emiRegistry.addRecipe(new SkilletEmiRecipe(recipe));
        }

        emiRegistry.addCategory(MIXING_BOWL);
        emiRegistry.addWorkstation(MIXING_BOWL, EmiStack.of(TFGBlocks.MIXING_BOWL.get().asItem()));
        for (MixingBowlRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.MIXING_BOWL.get())) {
            emiRegistry.addRecipe(new MixingBowlEmiRecipe(recipe));
        }

        // Baking Dish
        emiRegistry.addCategory(BAKING_DISH);
        emiRegistry.addWorkstation(BAKING_DISH, EmiIngredient.of(TFGTags.Items.BAKING_DISHES));
        emiRegistry.addWorkstation(BAKING_DISH, EmiStack.of(TFGBlocks.FIRE_BOX_TOP_OVEN.get().asItem()));
        for (BakingDishRecipe recipe : emiRegistry.getRecipeManager().getAllRecipesFor(TFGRecipeTypes.BAKING_DISH.get())) {
            emiRegistry.addRecipe(new BakingDishEmiRecipe(recipe));
        }
    }

    private static final ResourceLocation ARROW = ResourceLocation.fromNamespaceAndPath(TFGCore.MOD_ID,
            "textures/gui/emi/arrow.png");

    public static int createArrowWidget(WidgetHolder holder, int offsetY, int offsetX, int length) {
        int image_height = 18;
        int image_width = 40;
        int u_start = image_width - length;

        TextureWidget widget = new TextureWidget(ARROW, offsetX, offsetY, length, image_height, u_start, 0, length, image_height - 1, image_width, image_height);
        holder.add(widget);
        return offsetX + 2 + length;
    }

    public static void createItemWidget(WidgetHolder holder, int offsetY, int offsetX, EmiIngredient stack) {
        SlotWidget widget = new SlotWidget(stack, offsetX, offsetY);
        holder.add(widget);
    }

    /**
     * Creates a blank item widget that does not render anything.
     * Useful when you want to be able to hover over another element to view an item tooltip.
     * @param holder WidgetHolder.
     * @param stack Item stack.
     * @param offsetX X-position on screen.
     * @param offsetY Y-position on screen.
     */
    public static void createBlankItemWidget(WidgetHolder holder, EmiIngredient stack, int offsetX, int offsetY) {
        SlotWidget widget = new SlotWidget(stack, offsetX, offsetY) {
            @Override
            public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
            }
        };
        widget.drawBack(false);
        holder.add(widget);
    }

    /**
     * Creates a GT circuit number widget.
     * I'm sure GT has a public method for this. But it was faster to make one than to look.
     * @param holder WidgetHolder.
     * @param circuit Circuit number.
     * @param offsetX X-position on screen.
     * @param offsetY Y-position on screen.
     */
    public static void createCircuitNumberWidget(WidgetHolder holder, int circuit, int offsetX, int offsetY) {
        if (circuit < 0 || circuit > 32) {
            return;
        }

        ItemStack circuitStack = new ItemStack(GTItems.PROGRAMMED_CIRCUIT.get());
        circuitStack.getOrCreateTag().putInt("Configuration", circuit);
        Ingredient configuredCircuit = StrictNBTIngredient.of(circuitStack);

        holder.add(new SlotWidget(EmiIngredient.of(configuredCircuit), offsetX, offsetY));
    }

    /**
     * Creates a {@link BasinlessTieredMixer} widget.
     * @param holder WidgetHolder.
     * @param stack Item stack.
     * @param offsetX X-position on screen.
     * @param offsetY Y-position on screen.
     * @param tier Mixer tier. [0-9]
     * @param renderSlot Whether to render the blank slot for viewing the stack tooltip.
     */
    public static void createBasinlessMixerWidget(WidgetHolder holder, EmiIngredient stack, int offsetX, int offsetY, int tier, boolean renderSlot) {
        Widget widget = new Widget() {
            @Override
            public Bounds getBounds() {
                return new Bounds(offsetX, offsetY, 48, 48);
            }

            @Override
            public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                new BasinlessTieredMixer(MechanicalMixers.MECHANICAL_MIXERS[tier].get())
                        .draw(graphics, offsetX, offsetY);
            }
        };
        holder.add(widget);
        if (renderSlot) {
            TFGEmiPlugin.createBlankItemWidget(holder, stack, offsetX, offsetY - 18);
        }
    }

    /**
     * Creates a {@link TieredAnimatedMechanicalPress} widget without a basin.
     * @param holder WidgetHolder.
     * @param stack Item stack.
     * @param offsetX X-position on screen.
     * @param offsetY Y-position on screen.
     * @param tier Press tier. [0-9]
     * @param renderSlot Whether to render the blank slot for viewing the stack tooltip.
     */
    public static void createBasinlessPressWidget(WidgetHolder holder, EmiIngredient stack, int offsetX, int offsetY, int tier, boolean renderSlot) {
        Widget widget = new Widget() {
            @Override
            public Bounds getBounds() {
                return new Bounds(offsetX, offsetY, 48, 48);
            }

            @Override
            public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                new TieredAnimatedMechanicalPress(MechanicalPresses.MECHANICAL_PRESSES[tier].get(), false)
                        .draw(graphics, offsetX, offsetY);
            }
        };
        holder.add(widget);
        if (renderSlot) {
            TFGEmiPlugin.createBlankItemWidget(holder, stack, offsetX, offsetY - 18);
        }
    }

    /**
     * Creates a {@link BasinlessVacuumChamber} widget.
     * @param holder WidgetHolder.
     * @param stack Item stack.
     * @param offsetX X-position on screen.
     * @param offsetY Y-position on screen.
     * @param mode `false` for vacuum, `true` for pressure.
     * @param renderSlot Whether to render the blank slot for viewing the stack tooltip.
     */
    public static void createBasinlessVacuumChamberWidget(WidgetHolder holder, EmiIngredient stack, int offsetX, int offsetY, boolean mode, boolean renderSlot) {
        Widget widget = new Widget() {
            @Override
            public Bounds getBounds() {
                return new Bounds(offsetX, offsetY, 48, 48);
            }

            @Override
            public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                new BasinlessVacuumChamber()
                        .draw(graphics, offsetX, offsetY, mode);
            }
        };
        holder.add(widget);
        if (renderSlot) {
            TFGEmiPlugin.createBlankItemWidget(holder, stack, offsetX, offsetY - 18);
        }
    }

    /**
     * Gets heat sources as an EmiIngredient.
     * @return EmiIngredient list of heat sources.
     */
    public static EmiIngredient heatSources() {
        List<EmiStack> heatersList = new ArrayList<>();
        heatersList.add(EmiStack.of(TFGBlocks.GAS_BURNER.get().asItem()));
        heatersList.add(EmiStack.of(TFGBlocks.FIRE_BOX.get().asItem()));
        for (OvenType type : OvenType.values()) {
            heatersList.add(EmiStack.of(FLBlocks.CURED_OVEN_BOTTOM.get(type).get().asItem()));
            heatersList.add(EmiStack.of(FLBlocks.INSULATED_OVEN_BOTTOM.get(type).get().asItem()));
        }
        return EmiIngredient.of(heatersList);
    }

    /**
     * Gets the negative x-offset of a component to center the text.
     * @return Text length divided by 2.
     */
    public static int centeredTextOffset(Component component) {
        int tempTextLength = Minecraft.getInstance().font.width(component.getVisualOrderText());
        return tempTextLength / 2;
    }

    /**
     * Checks if the mouse is hovering over a stack in EMI or an EMI recipe screen.
     * @param stack The stack to check.
     * @return True if the mouse is hovering over the stack.
     */
    public static boolean isHoveringEmi(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            return false;
        }
        if (mc.screen instanceof RecipeScreen) {
            return true;
        }

        int mouseX = (int) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth());
        int mouseY = (int) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight());

        EmiStackInteraction hovered = EmiApi.getHoveredStack(mouseX, mouseY, false);
        if (hovered.isEmpty()) {
            return false;
        }

        for (EmiStack emiStack : hovered.getStack().getEmiStacks()) {
            if (ItemStack.isSameItemSameTags(emiStack.getItemStack(), stack)) {
                return true;
            }
        }
        return false;
    }
}
