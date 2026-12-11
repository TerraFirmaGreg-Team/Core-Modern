package su.terrafirmagreg.core.common.recipe;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.google.gson.JsonObject;

import net.dries007.tfc.common.recipes.ISimpleRecipe;
import net.dries007.tfc.common.recipes.RecipeSerializerImpl;
import net.dries007.tfc.common.recipes.inventory.EmptyInventory;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import lombok.Getter;

import su.terrafirmagreg.core.common.data.TFGRecipeSerializers;
import su.terrafirmagreg.core.common.data.TFGRecipeTypes;

public class UnposterRecipe implements ISimpleRecipe<EmptyInventory> {
    private final ResourceLocation id;

    @Getter
    private final @Nullable Block block;

    public UnposterRecipe(ResourceLocation id, ResourceLocation resLoc) {
        this.id = id;
        this.block = ForgeRegistries.BLOCKS.getValue(resLoc);
    }

    @Override
    public boolean matches(EmptyInventory emptyInventory, Level level) {
        return false;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return new ItemStack(block.asItem());
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return TFGRecipeSerializers.UNPOSTER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return TFGRecipeTypes.UNPOSTER.get();
    }

    public static class Serializer extends RecipeSerializerImpl<UnposterRecipe> {

        @Override
        public @NotNull UnposterRecipe fromJson(@NotNull ResourceLocation recipeId, JsonObject jsonObject) {
            return new UnposterRecipe(recipeId, ResourceLocation.parse(jsonObject.get("plant").getAsString()));
        }

        @Override
        public @Nullable UnposterRecipe fromNetwork(@NotNull ResourceLocation recipeId, FriendlyByteBuf buffer) {
            return new UnposterRecipe(recipeId, buffer.readResourceLocation());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, UnposterRecipe recipe) {
            buffer.writeResourceLocation(BuiltInRegistries.BLOCK.getKey(recipe.block));
        }
    }
}
