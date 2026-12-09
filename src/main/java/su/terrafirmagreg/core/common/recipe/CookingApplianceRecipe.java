package su.terrafirmagreg.core.common.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.FoodHandler;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.recipes.ISimpleRecipe;
import net.dries007.tfc.common.recipes.RecipeHelpers;
import net.dries007.tfc.common.recipes.RecipeSerializerImpl;
import net.dries007.tfc.common.recipes.ingredients.FluidStackIngredient;
import net.dries007.tfc.common.recipes.ingredients.ItemStackIngredient;
import net.dries007.tfc.common.recipes.outputs.ItemStackProvider;
import net.dries007.tfc.util.JsonHelpers;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemHandlerHelper;

import lombok.Getter;

import su.terrafirmagreg.core.common.blockentity.appliances.CookingApplianceBlockEntity;
import su.terrafirmagreg.core.common.recipe.attachment.RecipeAttachment;

@SuppressWarnings({ "unused", "BooleanMethodIsAlwaysInverted" })
public abstract class CookingApplianceRecipe implements ISimpleRecipe<Container> {

    @FunctionalInterface
    public interface Factory<R extends CookingApplianceRecipe> {
        R create(
                ResourceLocation id,
                NonNullList<Ingredient> itemIngredients,
                List<FluidStackIngredient> fluidIngredients,
                ItemStackIngredient catalyst,
                float catalystChance,
                Ingredient tool,
                int toolDamage,
                List<ItemStackProvider> itemOutputs,
                List<FluidStack> fluidOutputs,
                int duration,
                float minTemp,
                List<RecipeAttachment> attachments);
    }

    public record MatchResult(boolean matches, int[] consumedPerSlot) {
    }

    @Getter
    protected final ResourceLocation id;
    @Getter
    protected final NonNullList<Ingredient> itemIngredients;
    @Getter
    protected final List<FluidStackIngredient> fluidIngredients;
    @Getter
    protected final ItemStackIngredient catalyst;
    @Getter
    protected final float catalystChance;
    @Getter
    protected final Ingredient tool;
    @Getter
    protected final int toolDamage;
    @Getter
    protected final List<ItemStackProvider> itemOutputs;
    @Getter
    protected final List<FluidStack> fluidOutputs;
    @Getter
    protected final int duration;
    @Getter
    protected final float minTemp;
    @Getter
    protected final List<RecipeAttachment> attachments;

    public CookingApplianceRecipe(
            ResourceLocation id,
            NonNullList<Ingredient> itemIngredients,
            List<FluidStackIngredient> fluidIngredients,
            Ingredient catalyst,
            Ingredient tool,
            int toolDamage,
            List<ItemStackProvider> itemOutputs,
            List<FluidStack> fluidOutputs,
            int duration,
            float minTemp) {
        this(id, itemIngredients, fluidIngredients, toCatalystIngredient(catalyst), 1.0f, tool, toolDamage, itemOutputs, fluidOutputs, duration, minTemp, List.of());
    }

    public CookingApplianceRecipe(
            ResourceLocation id,
            NonNullList<Ingredient> itemIngredients,
            List<FluidStackIngredient> fluidIngredients,
            Ingredient catalyst,
            Ingredient tool,
            int toolDamage,
            List<ItemStackProvider> itemOutputs,
            List<FluidStack> fluidOutputs,
            int duration,
            float minTemp,
            List<RecipeAttachment> attachments) {
        this(id, itemIngredients, fluidIngredients, toCatalystIngredient(catalyst), 1.0f, tool, toolDamage, itemOutputs, fluidOutputs, duration, minTemp, attachments);
    }

    public CookingApplianceRecipe(
            ResourceLocation id,
            NonNullList<Ingredient> itemIngredients,
            List<FluidStackIngredient> fluidIngredients,
            Ingredient catalyst,
            float catalystChance,
            Ingredient tool,
            int toolDamage,
            List<ItemStackProvider> itemOutputs,
            List<FluidStack> fluidOutputs,
            int duration,
            float minTemp,
            List<RecipeAttachment> attachments) {
        this(id, itemIngredients, fluidIngredients, toCatalystIngredient(catalyst), catalystChance, tool, toolDamage, itemOutputs, fluidOutputs, duration, minTemp, attachments);
    }

    public CookingApplianceRecipe(
            ResourceLocation id,
            NonNullList<Ingredient> itemIngredients,
            List<FluidStackIngredient> fluidIngredients,
            ItemStackIngredient catalyst,
            float catalystChance,
            Ingredient tool,
            int toolDamage,
            List<ItemStackProvider> itemOutputs,
            List<FluidStack> fluidOutputs,
            int duration,
            float minTemp,
            List<RecipeAttachment> attachments) {
        this.id = id;
        this.itemIngredients = itemIngredients;
        this.fluidIngredients = fluidIngredients;
        this.catalyst = catalyst != null ? catalyst : ItemStackIngredient.EMPTY;
        this.catalystChance = Math.max(0.0f, Math.min(1.0f, catalystChance));
        this.tool = tool != null ? tool : Ingredient.EMPTY;
        this.toolDamage = Math.max(0, toolDamage);
        this.itemOutputs = itemOutputs;
        this.fluidOutputs = fluidOutputs;
        this.duration = duration;
        this.minTemp = minTemp;
        this.attachments = attachments != null ? attachments : List.of();
    }

    private static ItemStackIngredient toCatalystIngredient(@Nullable Ingredient catalyst) {
        if (catalyst == null || catalyst.isEmpty()) {
            return ItemStackIngredient.EMPTY;
        }
        return new ItemStackIngredient(catalyst, 1);
    }

    public int getEffectiveDuration(CookingApplianceBlockEntity appliance) {
        float multiplier = 1.0f;
        boolean hasMultiplier = false;
        for (RecipeAttachment attachment : attachments) {
            float speedMult = attachment.getSpeedMultiplier(appliance);
            if (speedMult > 0 && Math.abs(speedMult - 1.0f) > 1e-4) {
                multiplier *= speedMult;
                hasMultiplier = true;
            }
        }
        if (!hasMultiplier || multiplier <= 0) {
            return this.duration;
        }
        return Math.max(20, Math.round(this.duration / multiplier));
    }

    /**
     * Item inputs need to be checked so that multi-stacks can be all in one slot
     * or spread across multiple slots. Helps prevent annoyances like the mixing
     * bowl only allowing stack sizes of 1 per "slot".
     */
    public MatchResult matchItemInputs(CookingApplianceBlockEntity appliance) {
        return matchItemInputs(appliance, false);
    }

    public MatchResult matchItemInputs(CookingApplianceBlockEntity appliance, boolean allowRotten) {
        if (this.itemIngredients.isEmpty()) {
            return new MatchResult(true, new int[appliance.getItemInputCount()]);
        }

        int reqCount = this.itemIngredients.size();
        int slotCount = appliance.getItemInputCount();

        int totalAvailable = 0;
        record ItemUnit(int slot) {
        }
        List<ItemUnit> units = new ArrayList<>();

        for (int s = 0; s < slotCount; s++) {
            ItemStack stack = appliance.getItemInputStack(s);
            if (stack.isEmpty()) {
                continue;
            }
            if (!allowRotten) {
                final IFood food = FoodCapability.get(stack);
                if (food != null && food.isRotten()) {
                    continue;
                }
            }
            int countInSlot = stack.getCount();
            totalAvailable += countInSlot;
            int toAdd = Math.min(countInSlot, reqCount);
            for (int u = 0; u < toAdd; u++) {
                units.add(new ItemUnit(s));
            }
        }

        if (totalAvailable < reqCount || units.size() < reqCount) {
            return new MatchResult(false, new int[slotCount]);
        }

        int unitCount = units.size();
        List<List<Integer>> adj = new ArrayList<>(reqCount);
        for (int i = 0; i < reqCount; i++) {
            Ingredient ing = this.itemIngredients.get(i);
            List<Integer> edges = new ArrayList<>();
            for (int j = 0; j < unitCount; j++) {
                int slot = units.get(j).slot;
                ItemStack stack = appliance.getItemInputStack(slot);
                if (ing.test(stack)) {
                    edges.add(j);
                }
            }
            if (edges.isEmpty()) {
                return new MatchResult(false, new int[slotCount]);
            }
            adj.add(edges);
        }

        int[] match = new int[unitCount];
        Arrays.fill(match, -1);

        int matchCount = 0;
        for (int i = 0; i < reqCount; i++) {
            boolean[] visited = new boolean[unitCount];
            if (dfsMatch(i, adj, match, visited)) {
                matchCount++;
            }
        }

        if (matchCount < reqCount) {
            return new MatchResult(false, new int[slotCount]);
        }

        int[] consumed = new int[slotCount];
        for (int j = 0; j < unitCount; j++) {
            if (match[j] != -1) {
                consumed[units.get(j).slot]++;
            }
        }

        return new MatchResult(true, consumed);
    }

    private static boolean dfsMatch(int u, List<List<Integer>> adj, int[] match, boolean[] visited) {
        for (int v : adj.get(u)) {
            if (!visited[v]) {
                visited[v] = true;
                if (match[v] < 0 || dfsMatch(match[v], adj, match, visited)) {
                    match[v] = u;
                    return true;
                }
            }
        }
        return false;
    }

    public boolean hasRottenInputs(CookingApplianceBlockEntity appliance) {
        if (!this.catalyst.ingredient().isEmpty()) {
            ItemStack catalystStack = appliance.getCatalystStack();
            if (!catalystStack.isEmpty() && this.catalyst.ingredient().test(catalystStack)) {
                final IFood food = FoodCapability.get(catalystStack);
                if (food != null && food.isRotten()) {
                    return true;
                }
            }
        }

        MatchResult allowRottenMatch = matchItemInputs(appliance, true);
        if (allowRottenMatch.matches) {
            for (int s = 0; s < appliance.getItemInputCount(); s++) {
                if (allowRottenMatch.consumedPerSlot[s] > 0) {
                    ItemStack stack = appliance.getItemInputStack(s);
                    final IFood food = FoodCapability.get(stack);
                    if (food != null && food.isRotten()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean matchesInputs(CookingApplianceBlockEntity appliance) {
        // Check catalyst.
        if (!this.catalyst.ingredient().isEmpty()) {
            ItemStack catalystStack = appliance.getCatalystStack();
            if (catalystStack.isEmpty() || !this.catalyst.test(catalystStack)) {
                return false;
            }
        }

        // Check tool.
        if (!this.tool.isEmpty()) {
            ItemStack toolStack = appliance.getToolStack();
            if (toolStack.isEmpty() || !this.tool.test(toolStack)) {
                return false;
            }
        }

        // Check item inputs.
        MatchResult itemMatch = matchItemInputs(appliance, true);
        if (!itemMatch.matches) {
            return false;
        }

        // Check fluid inputs.
        if (!this.fluidIngredients.isEmpty()) {
            List<FluidStack> availableFluids = new ArrayList<>();
            for (int i = 0; i < appliance.getFluidInputCount(); i++) {
                FluidStack fluid = appliance.getFluidInputTank(i);
                if (!fluid.isEmpty()) {
                    availableFluids.add(fluid.copy());
                }
            }
            for (FluidStackIngredient reqFluid : this.fluidIngredients) {
                boolean matched = false;
                for (FluidStack avail : availableFluids) {
                    if (reqFluid.test(avail) && avail.getAmount() >= reqFluid.amount()) {
                        avail.shrink(reqFluid.amount());
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    return false;
                }
            }
        }

        if (!this.attachments.isEmpty() && !appliance.supportsAttachments()) {
            return false;
        }

        for (RecipeAttachment attachment : this.attachments) {
            if (!appliance.supportsAttachment(attachment) || !attachment.matchesInputs(appliance)) {
                return false;
            }
        }

        return true;
    }

    public boolean matches(CookingApplianceBlockEntity appliance, Level level) {
        if (appliance.getTemperature() < this.minTemp) {
            return false;
        }

        // Check catalyst.
        if (!this.catalyst.ingredient().isEmpty()) {
            ItemStack catalystStack = appliance.getCatalystStack();
            if (catalystStack.isEmpty() || !this.catalyst.test(catalystStack)) {
                return false;
            }
            final IFood food = FoodCapability.get(catalystStack);
            if (food != null && food.isRotten()) {
                return false;
            }
        }

        // Check tool.
        if (!this.tool.isEmpty()) {
            ItemStack toolStack = appliance.getToolStack();
            if (toolStack.isEmpty() || !this.tool.test(toolStack)) {
                return false;
            }
        }

        // Check item inputs.
        MatchResult itemMatch = matchItemInputs(appliance);
        if (!itemMatch.matches) {
            return false;
        }

        // Check fluid inputs.
        if (!this.fluidIngredients.isEmpty()) {
            List<FluidStack> availableFluids = new ArrayList<>();
            for (int i = 0; i < appliance.getFluidInputCount(); i++) {
                FluidStack fluid = appliance.getFluidInputTank(i);
                if (!fluid.isEmpty()) {
                    availableFluids.add(fluid.copy());
                }
            }
            for (FluidStackIngredient reqFluid : this.fluidIngredients) {
                boolean matched = false;
                for (FluidStack avail : availableFluids) {
                    if (reqFluid.test(avail) && avail.getAmount() >= reqFluid.amount()) {
                        avail.shrink(reqFluid.amount());
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    return false;
                }
            }
        }

        if (!this.attachments.isEmpty() && !appliance.supportsAttachments()) {
            return false;
        }

        for (RecipeAttachment attachment : this.attachments) {
            if (!appliance.supportsAttachment(attachment) || !attachment.matches(appliance, level)) {
                return false;
            }
        }

        // Check if output spaces are available.
        return canFitOutputs(appliance);
    }

    public boolean canFitItemOutputs(CookingApplianceBlockEntity appliance) {
        if (this.itemOutputs.isEmpty()) {
            return true;
        }

        ItemStack catalystStack = !this.catalyst.ingredient().isEmpty() ? appliance.getCatalystStack() : ItemStack.EMPTY;
        List<ItemStack> nonNullInputs = new ArrayList<>();
        List<ItemStack> foodInputs = new ArrayList<>();
        for (int i = 0; i < appliance.getItemInputCount(); i++) {
            ItemStack stack = appliance.getItemInputStack(i);
            if (!stack.isEmpty()) {
                nonNullInputs.add(stack);
                if (FoodCapability.get(stack) != null) {
                    foodInputs.add(stack);
                }
            }
        }

        List<ItemStack> simulatedSlots = new ArrayList<>();
        for (int i = 0; i < appliance.getItemOutputCount(); i++) {
            simulatedSlots.add(appliance.getItemOutputStack(i).copy());
        }

        appliance.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> RecipeHelpers.setCraftingInput(handler, 0, appliance.getItemInputCount()));
        try {
            for (int outIdx = 0; outIdx < this.itemOutputs.size(); outIdx++) {
                ItemStackProvider provider = this.itemOutputs.get(outIdx);
                ItemStack input = ItemStack.EMPTY;
                if (!catalystStack.isEmpty()) {
                    input = catalystStack;
                } else if (!foodInputs.isEmpty()) {
                    input = foodInputs.get(Math.min(outIdx, foodInputs.size() - 1));
                } else if (!nonNullInputs.isEmpty()) {
                    input = nonNullInputs.get(Math.min(outIdx, nonNullInputs.size() - 1));
                }

                ItemStack out = provider.getStack(input);
                if (out.isEmpty()) {
                    continue;
                }
                final IFood food = FoodCapability.get(out);
                if (food != null && !food.isTransientNonDecaying() && food.getRottenDate() != FoodHandler.NEVER_DECAY_DATE && food.getCreationDate() <= 0) {
                    FoodCapability.updateFoodDecayOnCreate(out);
                }

                ItemStack toInsert = out.copy();
                // Try to merge into existing non-empty output slots.
                for (int s = 0; s < simulatedSlots.size() && !toInsert.isEmpty(); s++) {
                    ItemStack inSlot = simulatedSlots.get(s);
                    if (!inSlot.isEmpty()) {
                        if (FoodCapability.get(inSlot) != null && FoodCapability.get(toInsert) != null) {
                            if (FoodCapability.areFoodStacksStackable(inSlot, toInsert, 0.30f)) {
                                inSlot = FoodCapability.mergeItemStacks(inSlot, toInsert);
                                simulatedSlots.set(s, inSlot);
                            }
                        } else if (ItemHandlerHelper.canItemStacksStack(inSlot, toInsert)) {
                            int space = inSlot.getMaxStackSize() - inSlot.getCount();
                            if (space > 0) {
                                int countToAdd = Math.min(space, toInsert.getCount());
                                inSlot.grow(countToAdd);
                                toInsert.shrink(countToAdd);
                            }
                        }
                    }
                }

                // Insert remainder into empty slots.
                for (int s = 0; s < simulatedSlots.size() && !toInsert.isEmpty(); s++) {
                    ItemStack inSlot = simulatedSlots.get(s);
                    if (inSlot.isEmpty()) {
                        int countToPut = Math.min(toInsert.getCount(), toInsert.getMaxStackSize());
                        ItemStack putStack = toInsert.split(countToPut);
                        simulatedSlots.set(s, putStack);
                    }
                }

                if (!toInsert.isEmpty()) {
                    return false;
                }
            }
            return true;
        } finally {
            RecipeHelpers.clearCraftingInput();
        }
    }

    public boolean canFitFluidOutputs(CookingApplianceBlockEntity appliance) {
        if (!this.fluidOutputs.isEmpty()) {
            List<FluidStack> simulatedTanks = new ArrayList<>();
            for (int i = 0; i < appliance.getFluidOutputCount(); i++) {
                simulatedTanks.add(appliance.getFluidOutputTank(i).copy());
            }

            int capacity = appliance.getFluidOutputCapacity();
            for (FluidStack outputFluid : this.fluidOutputs) {
                if (outputFluid.isEmpty())
                    continue;
                int remaining = outputFluid.getAmount();

                // Try to fill into tanks with matching fluid.
                for (int i = 0; i < simulatedTanks.size() && remaining > 0; i++) {
                    FluidStack tank = simulatedTanks.get(i);
                    if (!tank.isEmpty() && tank.isFluidEqual(outputFluid)) {
                        int space = capacity - tank.getAmount();
                        if (space > 0) {
                            int toAdd = Math.min(space, remaining);
                            tank.grow(toAdd);
                            remaining -= toAdd;
                        }
                    }
                }

                // Overflow into first available empty tank
                for (int i = 0; i < simulatedTanks.size() && remaining > 0; i++) {
                    FluidStack tank = simulatedTanks.get(i);
                    if (tank.isEmpty()) {
                        int toAdd = Math.min(capacity, remaining);
                        simulatedTanks.set(i, new FluidStack(outputFluid, toAdd));
                        remaining -= toAdd;
                    }
                }

                if (remaining > 0) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean areAttachmentsPresent(CookingApplianceBlockEntity appliance) {
        if (!this.attachments.isEmpty() && !appliance.supportsAttachments()) {
            return false;
        }
        for (RecipeAttachment attachment : this.attachments) {
            if (!appliance.supportsAttachment(attachment) || !attachment.isPresent(appliance)) {
                return false;
            }
        }
        return true;
    }

    public boolean canFitOutputs(CookingApplianceBlockEntity appliance) {
        if (!canFitItemOutputs(appliance) || !canFitFluidOutputs(appliance)) {
            return false;
        }
        for (RecipeAttachment attachment : this.attachments) {
            if (!attachment.canFitOutputs(appliance)) {
                return false;
            }
        }
        return true;
    }

    public CookingApplianceBlockEntity.CookingError getError(CookingApplianceBlockEntity appliance) {
        if (hasRottenInputs(appliance)) {
            return CookingApplianceBlockEntity.CookingError.ROTTEN_INGREDIENT;
        }
        if (!canFitItemOutputs(appliance)) {
            return CookingApplianceBlockEntity.CookingError.NOT_ENOUGH_ITEM_SPACE;
        }
        if (!canFitFluidOutputs(appliance)) {
            return CookingApplianceBlockEntity.CookingError.NOT_ENOUGH_FLUID_SPACE;
        }

        for (RecipeAttachment attachment : this.attachments) {
            CookingApplianceBlockEntity.CookingError error = attachment.getError(appliance);
            if (error != CookingApplianceBlockEntity.CookingError.NONE) {
                return error;
            }
        }

        return CookingApplianceBlockEntity.CookingError.NONE;
    }

    public CookingApplianceBlockEntity.CookingError getErrorFlags(CookingApplianceBlockEntity appliance) {
        return getError(appliance);
    }

    public void tickActive(CookingApplianceBlockEntity appliance) {
        for (RecipeAttachment attachment : this.attachments) {
            attachment.tickActive(appliance);
        }
    }

    public void assembleOutputs(CookingApplianceBlockEntity appliance) {
        ItemStack catalystStack = !this.catalyst.ingredient().isEmpty() ? appliance.getCatalystStack() : ItemStack.EMPTY;
        List<ItemStack> nonNullInputs = new ArrayList<>();
        List<ItemStack> foodInputs = new ArrayList<>();
        for (int i = 0; i < appliance.getItemInputCount(); i++) {
            ItemStack stack = appliance.getItemInputStack(i);
            if (!stack.isEmpty()) {
                nonNullInputs.add(stack);
                if (FoodCapability.get(stack) != null) {
                    foodInputs.add(stack);
                }
            }
        }

        appliance.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> RecipeHelpers.setCraftingInput(handler, 0, appliance.getItemInputCount()));

        try {
            // Produce item outputs.
            for (int outIdx = 0; outIdx < this.itemOutputs.size(); outIdx++) {
                ItemStackProvider provider = this.itemOutputs.get(outIdx);
                ItemStack input = ItemStack.EMPTY;
                if (!catalystStack.isEmpty()) {
                    input = catalystStack;
                } else if (!foodInputs.isEmpty()) {
                    input = foodInputs.get(Math.min(outIdx, foodInputs.size() - 1));
                } else if (!nonNullInputs.isEmpty()) {
                    input = nonNullInputs.get(Math.min(outIdx, nonNullInputs.size() - 1));
                }

                ItemStack out = provider.getStack(input);
                if (!out.isEmpty()) {
                    final IFood food = FoodCapability.get(out);
                    if (food != null && !food.isTransientNonDecaying() && food.getRottenDate() != FoodHandler.NEVER_DECAY_DATE && food.getCreationDate() <= 0) {
                        FoodCapability.updateFoodDecayOnCreate(out);
                    }
                }

                ItemStack toInsert = out.copy();
                // Try to merge into existing non-empty output slots.
                for (int s = 0; s < appliance.getItemOutputCount() && !toInsert.isEmpty(); s++) {
                    ItemStack inSlot = appliance.getItemOutputStack(s);
                    if (!inSlot.isEmpty()) {
                        if (FoodCapability.get(inSlot) != null && FoodCapability.get(toInsert) != null) {
                            if (FoodCapability.areFoodStacksStackable(inSlot, toInsert, 0.30f)) {
                                inSlot = FoodCapability.mergeItemStacks(inSlot, toInsert);
                                appliance.setItemOutputStack(s, inSlot);
                            }
                        } else if (ItemHandlerHelper.canItemStacksStack(inSlot, toInsert)) {
                            int space = inSlot.getMaxStackSize() - inSlot.getCount();
                            if (space > 0) {
                                int countToAdd = Math.min(space, toInsert.getCount());
                                inSlot.grow(countToAdd);
                                toInsert.shrink(countToAdd);
                                appliance.setItemOutputStack(s, inSlot);
                            }
                        }
                    }
                }

                // Insert remainder into empty slots.
                for (int s = 0; s < appliance.getItemOutputCount() && !toInsert.isEmpty(); s++) {
                    ItemStack inSlot = appliance.getItemOutputStack(s);
                    if (inSlot.isEmpty()) {
                        int countToPut = Math.min(toInsert.getCount(), toInsert.getMaxStackSize());
                        ItemStack putStack = toInsert.split(countToPut);
                        appliance.setItemOutputStack(s, putStack);
                    }
                }
            }
        } finally {
            RecipeHelpers.clearCraftingInput();
        }

        // Produce fluid outputs with overflow.
        int capacity = appliance.getFluidOutputCapacity();
        for (FluidStack outputFluid : this.fluidOutputs) {
            if (outputFluid.isEmpty())
                continue;
            int remaining = outputFluid.getAmount();

            // Fill existing matching output tanks.
            for (int i = 0; i < appliance.getFluidOutputCount() && remaining > 0; i++) {
                FluidStack tank = appliance.getFluidOutputTank(i);
                if (!tank.isEmpty() && tank.isFluidEqual(outputFluid)) {
                    int space = capacity - tank.getAmount();
                    if (space > 0) {
                        int toAdd = Math.min(space, remaining);
                        tank.grow(toAdd);
                        remaining -= toAdd;
                    }
                }
            }

            // Fill empty output tanks.
            for (int i = 0; i < appliance.getFluidOutputCount() && remaining > 0; i++) {
                FluidStack tank = appliance.getFluidOutputTank(i);
                if (tank.isEmpty()) {
                    int toAdd = Math.min(capacity, remaining);
                    appliance.setFluidOutputTank(i, new FluidStack(outputFluid, toAdd));
                    remaining -= toAdd;
                }
            }
        }

        for (RecipeAttachment attachment : this.attachments) {
            attachment.assembleOutputs(appliance);
        }
    }

    @Override
    public boolean matches(@NotNull Container container, @NotNull Level level) {
        return false;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull Container container, @NotNull RegistryAccess registryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull RegistryAccess registryAccess) {
        if (!itemOutputs.isEmpty()) {
            return itemOutputs.get(0).getEmptyStack();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public abstract @NotNull RecipeSerializer<?> getSerializer();

    @Override
    public abstract @NotNull RecipeType<?> getType();

    public static class Serializer<R extends CookingApplianceRecipe> extends RecipeSerializerImpl<R> {

        protected final Factory<R> factory;

        public Serializer(Factory<R> factory) {
            this.factory = factory;
        }

        @Override
        public @NotNull R fromJson(@NotNull ResourceLocation recipeId, @NotNull JsonObject json) {
            NonNullList<Ingredient> itemIngredients = NonNullList.create();
            if (json.has("ingredients") || json.has("item_ingredients")) {
                JsonArray array = json.has("ingredients") ? JsonHelpers.getAsJsonArray(json, "ingredients") : JsonHelpers.getAsJsonArray(json, "item_ingredients");
                for (JsonElement el : array) {
                    if (el.isJsonObject()) {
                        JsonObject obj = el.getAsJsonObject();
                        int count = JsonHelpers.getAsInt(obj, "count", 1);
                        Ingredient ing = obj.has("ingredient") ? Ingredient.fromJson(obj.get("ingredient")) : Ingredient.fromJson(obj);
                        for (int i = 0; i < count; i++) {
                            itemIngredients.add(ing);
                        }
                    } else {
                        itemIngredients.add(Ingredient.fromJson(el));
                    }
                }
            }

            List<FluidStackIngredient> fluidIngredients = new ArrayList<>();
            if (json.has("fluid_ingredients")) {
                JsonElement fluidElement = json.get("fluid_ingredients");
                if (fluidElement.isJsonArray()) {
                    for (JsonElement el : fluidElement.getAsJsonArray()) {
                        fluidIngredients.add(FluidStackIngredient.fromJson(el.getAsJsonObject()));
                    }
                } else if (fluidElement.isJsonObject()) {
                    fluidIngredients.add(FluidStackIngredient.fromJson(fluidElement.getAsJsonObject()));
                }
            } else if (json.has("fluid_ingredient")) {
                fluidIngredients.add(FluidStackIngredient.fromJson(JsonHelpers.getAsJsonObject(json, "fluid_ingredient")));
            }

            ItemStackIngredient catalyst = ItemStackIngredient.EMPTY;
            if (json.has("catalyst")) {
                JsonElement catalystEl = json.get("catalyst");
                if (catalystEl.isJsonObject()) {
                    JsonObject obj = catalystEl.getAsJsonObject();
                    if (obj.has("ingredient")) {
                        catalyst = ItemStackIngredient.fromJson(obj);
                    } else {
                        int count = Math.max(1, JsonHelpers.getAsInt(obj, "count", 1));
                        catalyst = new ItemStackIngredient(Ingredient.fromJson(obj), count);
                    }
                } else {
                    catalyst = new ItemStackIngredient(Ingredient.fromJson(catalystEl), 1);
                }
            }
            float catalystChance = JsonHelpers.getAsFloat(json, "catalyst_chance", JsonHelpers.getAsFloat(json, "catalyst_consumption_chance", 1.0f));

            Ingredient tool = Ingredient.EMPTY;
            if (json.has("tool")) {
                tool = Ingredient.fromJson(json.get("tool"));
            }
            int toolDamage = JsonHelpers.getAsInt(json, "tool_damage", 1);

            List<ItemStackProvider> itemOutputs = new ArrayList<>();
            if (json.has("results") || json.has("item_outputs")) {
                JsonArray array = json.has("results") ? JsonHelpers.getAsJsonArray(json, "results") : JsonHelpers.getAsJsonArray(json, "item_outputs");
                for (JsonElement el : array) {
                    itemOutputs.add(ItemStackProvider.fromJson(el.getAsJsonObject()));
                }
            } else if (json.has("result")) {
                itemOutputs.add(ItemStackProvider.fromJson(JsonHelpers.getAsJsonObject(json, "result")));
            }

            List<FluidStack> fluidOutputs = new ArrayList<>();
            if (json.has("fluid_results") || json.has("fluid_outputs")) {
                JsonArray array = json.has("fluid_results") ? JsonHelpers.getAsJsonArray(json, "fluid_results") : JsonHelpers.getAsJsonArray(json, "fluid_outputs");
                for (JsonElement el : array) {
                    fluidOutputs.add(JsonHelpers.getFluidStack(el.getAsJsonObject()));
                }
            } else if (json.has("fluid_result") || json.has("fluid_output")) {
                JsonObject fluidObj = json.has("fluid_result") ? JsonHelpers.getAsJsonObject(json, "fluid_result") : JsonHelpers.getAsJsonObject(json, "fluid_output");
                fluidOutputs.add(JsonHelpers.getFluidStack(fluidObj));
            }

            int duration = JsonHelpers.getAsInt(json, "duration", JsonHelpers.getAsInt(json, "cooking_time", 100));
            float minTemp = JsonHelpers.getAsFloat(json, "temperature", JsonHelpers.getAsFloat(json, "min_temp", 0.0f));

            List<RecipeAttachment> attachments = new ArrayList<>();
            if (json.has("attachments")) {
                JsonElement attElement = json.get("attachments");
                if (attElement.isJsonArray()) {
                    for (JsonElement el : attElement.getAsJsonArray()) {
                        if (el.isJsonObject()) {
                            RecipeAttachment att = RecipeAttachment.fromJson(el.getAsJsonObject());
                            if (att != null) {
                                attachments.add(att);
                            }
                        }
                    }
                } else if (attElement.isJsonObject()) {
                    JsonObject attObj = attElement.getAsJsonObject();
                    for (var entry : attObj.entrySet()) {
                        if (entry.getValue().isJsonObject()) {
                            JsonObject entryObj = entry.getValue().getAsJsonObject();
                            if (!entryObj.has("type")) {
                                entryObj.addProperty("type", entry.getKey());
                            }
                            RecipeAttachment att = RecipeAttachment.fromJson(entryObj);
                            if (att != null) {
                                attachments.add(att);
                            }
                        }
                    }
                }
            }

            return factory.create(
                    recipeId,
                    itemIngredients,
                    fluidIngredients,
                    catalyst,
                    catalystChance,
                    tool,
                    toolDamage,
                    itemOutputs,
                    fluidOutputs,
                    duration,
                    minTemp,
                    attachments);
        }

        @Override
        public @Nullable R fromNetwork(@NotNull ResourceLocation recipeId, @NotNull FriendlyByteBuf buffer) {
            int inputCount = buffer.readVarInt();
            NonNullList<Ingredient> itemIngredients = NonNullList.create();
            for (int i = 0; i < inputCount; i++) {
                itemIngredients.add(Ingredient.fromNetwork(buffer));
            }

            int fluidInputCount = buffer.readVarInt();
            List<FluidStackIngredient> fluidIngredients = new ArrayList<>();
            for (int i = 0; i < fluidInputCount; i++) {
                fluidIngredients.add(FluidStackIngredient.fromNetwork(buffer));
            }

            ItemStackIngredient catalyst = ItemStackIngredient.fromNetwork(buffer);
            float catalystChance = buffer.readFloat();
            Ingredient tool = Ingredient.fromNetwork(buffer);
            int toolDamage = buffer.readVarInt();

            int outputCount = buffer.readVarInt();
            List<ItemStackProvider> itemOutputs = new ArrayList<>();
            for (int i = 0; i < outputCount; i++) {
                itemOutputs.add(ItemStackProvider.fromNetwork(buffer));
            }

            int fluidOutputCount = buffer.readVarInt();
            List<FluidStack> fluidOutputs = new ArrayList<>();
            for (int i = 0; i < fluidOutputCount; i++) {
                fluidOutputs.add(buffer.readFluidStack());
            }

            int duration = buffer.readVarInt();
            float minTemp = buffer.readFloat();

            int attachmentCount = buffer.readVarInt();
            List<RecipeAttachment> attachments = new ArrayList<>();
            for (int i = 0; i < attachmentCount; i++) {
                RecipeAttachment att = RecipeAttachment.fromNetwork(buffer);
                if (att != null) {
                    attachments.add(att);
                }
            }

            return factory.create(
                    recipeId,
                    itemIngredients,
                    fluidIngredients,
                    catalyst,
                    catalystChance,
                    tool,
                    toolDamage,
                    itemOutputs,
                    fluidOutputs,
                    duration,
                    minTemp,
                    attachments);
        }

        @Override
        public void toNetwork(@NotNull FriendlyByteBuf buffer, @NotNull R recipe) {
            buffer.writeVarInt(recipe.itemIngredients.size());
            for (Ingredient ingredient : recipe.itemIngredients) {
                ingredient.toNetwork(buffer);
            }

            buffer.writeVarInt(recipe.fluidIngredients.size());
            for (FluidStackIngredient fluid : recipe.fluidIngredients) {
                fluid.toNetwork(buffer);
            }

            recipe.catalyst.toNetwork(buffer);
            buffer.writeFloat(recipe.catalystChance);
            recipe.tool.toNetwork(buffer);
            buffer.writeVarInt(recipe.toolDamage);

            buffer.writeVarInt(recipe.itemOutputs.size());
            for (ItemStackProvider out : recipe.itemOutputs) {
                out.toNetwork(buffer);
            }

            buffer.writeVarInt(recipe.fluidOutputs.size());
            for (FluidStack fluid : recipe.fluidOutputs) {
                buffer.writeFluidStack(fluid);
            }

            buffer.writeVarInt(recipe.duration);
            buffer.writeFloat(recipe.minTemp);

            buffer.writeVarInt(recipe.attachments.size());
            for (RecipeAttachment attachment : recipe.attachments) {
                buffer.writeUtf(attachment.getType());
                attachment.toNetwork(buffer);
            }
        }
    }
}
