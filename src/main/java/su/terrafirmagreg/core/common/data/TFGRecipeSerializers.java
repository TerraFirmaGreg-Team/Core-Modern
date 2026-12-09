package su.terrafirmagreg.core.common.data;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.recipe.ArtisanRecipe;
import su.terrafirmagreg.core.common.recipe.BakingDishRecipe;
import su.terrafirmagreg.core.common.recipe.CeramicPotRecipe;
import su.terrafirmagreg.core.common.recipe.CookingApplianceRecipe;
import su.terrafirmagreg.core.common.recipe.CopperPotRecipe;
import su.terrafirmagreg.core.common.recipe.GasBurnerFuelRecipe;
import su.terrafirmagreg.core.common.recipe.MixingBowlRecipe;
import su.terrafirmagreg.core.common.recipe.SkilletRecipe;
import su.terrafirmagreg.core.common.recipe.UnposterRecipe;
import su.terrafirmagreg.core.common.recipe.repair.ItemRepairRecipeSerializer;

public class TFGRecipeSerializers {

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, TFGCore.MOD_ID);

    public static final RegistryObject<ArtisanRecipe.Serializer> ARTISAN = RECIPE_SERIALIZERS.register("artisan", ArtisanRecipe.Serializer::new);
    public static final RegistryObject<ItemRepairRecipeSerializer> ITEM_REPAIR = RECIPE_SERIALIZERS.register("item_repair", ItemRepairRecipeSerializer::new);
    public static final RegistryObject<GasBurnerFuelRecipe.Serializer> GAS_BURNER_FUEL = RECIPE_SERIALIZERS.register("gas_burner_fuel", GasBurnerFuelRecipe.Serializer::new);
    public static final RegistryObject<UnposterRecipe.Serializer> UNPOSTER = RECIPE_SERIALIZERS.register("unposter", UnposterRecipe.Serializer::new);
    public static final RegistryObject<CookingApplianceRecipe.Serializer<CopperPotRecipe>> COPPER_POT = RECIPE_SERIALIZERS.register("copper_pot",
            () -> new CookingApplianceRecipe.Serializer<>(CopperPotRecipe::new));
    public static final RegistryObject<CookingApplianceRecipe.Serializer<CeramicPotRecipe>> CERAMIC_POT = RECIPE_SERIALIZERS.register("ceramic_pot",
            () -> new CookingApplianceRecipe.Serializer<>(CeramicPotRecipe::new));
    public static final RegistryObject<CookingApplianceRecipe.Serializer<SkilletRecipe>> SKILLET = RECIPE_SERIALIZERS.register("skillet",
            () -> new CookingApplianceRecipe.Serializer<>(SkilletRecipe::new));
    public static final RegistryObject<CookingApplianceRecipe.Serializer<MixingBowlRecipe>> MIXING_BOWL = RECIPE_SERIALIZERS.register("mixing_bowl",
            () -> new CookingApplianceRecipe.Serializer<>(MixingBowlRecipe::new));
    public static final RegistryObject<CookingApplianceRecipe.Serializer<BakingDishRecipe>> BAKING_DISH = RECIPE_SERIALIZERS.register("baking_dish",
            () -> new CookingApplianceRecipe.Serializer<>(BakingDishRecipe::new));
}
