package su.terrafirmagreg.core.common.tfgt.microbe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.recipe.lookup.ingredient.AbstractMapIngredient;
import com.gregtechceu.gtceu.api.recipe.lookup.ingredient.MapIngredientTypeManager;
import com.gregtechceu.gtceu.api.recipe.lookup.ingredient.item.ItemStackMapIngredient;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;

import su.terrafirmagreg.core.TFGCore;

/**
 * Matches microbe cultures by their effective traits (base or NBT edited), optionally restricted to one species.
 * Each requirement is met by any of its values like oxygen: obligate_aerobe or facultative.
 * EMI only shows species that meet the requirements naturally so edited strains work but stay hidden.
 * The species check use the culture item so an edited version can never give access to another species recipe.
 */

public class MicrobeIngredient extends AbstractIngredient {

    public static final ResourceLocation TYPE = TFGCore.id("microbe");

    public record Requirement(String trait, List<String> values) {

        public Requirement {
            values = List.copyOf(values);
        }

        public boolean test(MicrobeTraits traits) {
            for (String value : values) {
                if (traits.has(trait, value))
                    return true;
            }
            return false;
        }
    }

    @Nullable
    private final String species;
    private final List<Requirement> requirements = new ArrayList<>();
    @Nullable
    private ItemStack[] displayStacks;

    private MicrobeIngredient(@Nullable String species) {
        super(Stream.empty());
        this.species = species;
    }

    public static void register() {
        CraftingHelper.register(TYPE, Serializer.INSTANCE);
        MapIngredientTypeManager.registerMapIngredient(MicrobeIngredient.class,
                ingredient -> ingredient.lookupCultures()
                        .map(stack -> (AbstractMapIngredient) new ItemStackMapIngredient(stack, Ingredient.of(stack.getItem())))
                        .toList());
    }

    public static MicrobeIngredient any() {
        return new MicrobeIngredient(null);
    }

    public static MicrobeIngredient species(String id) {
        return new MicrobeIngredient(id.contains(":") ? id : TFGCore.id(id).toString());
    }

    public MicrobeIngredient requires(String trait, String value) {
        return requiresAny(trait, List.of(value));
    }

    public MicrobeIngredient requiresAny(String trait, List<String> values) {
        requirements.add(new Requirement(trait, values));
        displayStacks = null;
        return this;
    }

    public @Nullable String getSpecies() {
        return species;
    }

    public List<Requirement> getRequirements() {
        return Collections.unmodifiableList(requirements);
    }

    private boolean isSpecies(Material material) {
        return species == null || material.getResourceLocation().toString().equals(species);
    }

    @Override
    public boolean test(@Nullable ItemStack stack) {
        if (stack == null)
            return false;
        Material material = MicrobeHelper.getMaterial(stack);
        if (material == null || !isSpecies(material))
            return false;
        MicrobeTraits traits = MicrobeHelper.getTraits(stack);
        if (traits == null)
            return false;
        for (Requirement r : requirements) {
            if (!r.test(traits))
                return false;
        }
        return true;
    }

    /** Every culture this ingredient could ever accept, used by the GTm recipe lookup. */
    public Stream<ItemStack> lookupCultures() {
        return MicrobeHelper.allMicrobes().keySet().stream()
                .filter(this::isSpecies)
                .map(material -> MicrobeHelper.getCulture(material, 1))
                .filter(stack -> !stack.isEmpty());
    }

    /**
     * Only show in EMI species meeting the requirements naturally.
     * It cannot be empty or else GTm would treat the ingredient as already satisfied and run the recipe without any microbe
     * Edit only recipes fall back to any candidate culture but are registered as hidden in kubejs when writing the recipe
     * Blocks an ingredient that can't match anything
     */

    @Override
    public ItemStack @NotNull [] getItems() {
        if (displayStacks == null) {
            ItemStack[] natives = lookupCultures().filter(this::test).toArray(ItemStack[]::new);
            if (natives.length > 0) {
                displayStacks = natives;
            } else {
                ItemStack[] candidates = lookupCultures().toArray(ItemStack[]::new);
                displayStacks = candidates.length > 0 ? candidates : new ItemStack[] { new ItemStack(Items.BARRIER) };
            }
        }
        return displayStacks;
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public @NotNull IIngredientSerializer<? extends Ingredient> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public @NotNull JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", TYPE.toString());
        if (species != null)
            json.addProperty("species", species);
        JsonArray array = new JsonArray();
        for (Requirement r : requirements) {
            JsonObject o = new JsonObject();
            o.addProperty("trait", r.trait());
            JsonArray values = new JsonArray();
            r.values().forEach(values::add);
            o.add("values", values);
            array.add(o);
        }
        json.add("requirements", array);
        return json;
    }

    public static class Serializer implements IIngredientSerializer<MicrobeIngredient> {

        public static final Serializer INSTANCE = new Serializer();

        @Override
        public @NotNull MicrobeIngredient parse(FriendlyByteBuf buf) {
            MicrobeIngredient ingredient = new MicrobeIngredient(buf.readBoolean() ? buf.readUtf() : null);
            int size = buf.readVarInt();
            for (int i = 0; i < size; i++) {
                String trait = buf.readUtf();
                int count = buf.readVarInt();
                List<String> values = new ArrayList<>(count);
                for (int j = 0; j < count; j++)
                    values.add(buf.readUtf());
                ingredient.requiresAny(trait, values);
            }
            return ingredient;
        }

        @Override
        public @NotNull MicrobeIngredient parse(@NotNull JsonObject json) {
            MicrobeIngredient ingredient = new MicrobeIngredient(
                    json.has("species") ? GsonHelper.getAsString(json, "species") : null);
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "requirements", new JsonArray())) {
                JsonObject o = e.getAsJsonObject();
                String trait = GsonHelper.getAsString(o, "trait");
                List<String> values = new ArrayList<>();
                if (o.has("values")) {
                    for (JsonElement v : GsonHelper.getAsJsonArray(o, "values"))
                        values.add(v.getAsString());
                } else {
                    values.add(GsonHelper.getAsString(o, "value"));
                }
                ingredient.requiresAny(trait, values);
            }
            return ingredient;
        }

        @Override
        public void write(FriendlyByteBuf buf, MicrobeIngredient ingredient) {
            buf.writeBoolean(ingredient.species != null);
            if (ingredient.species != null)
                buf.writeUtf(ingredient.species);
            buf.writeVarInt(ingredient.requirements.size());
            for (Requirement r : ingredient.requirements) {
                buf.writeUtf(r.trait());
                buf.writeVarInt(r.values().size());
                for (String value : r.values())
                    buf.writeUtf(value);
            }
        }
    }
}
