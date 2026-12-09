package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.integration.modules.emi.EmiStackHelper;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.menu.me.common.IClientRepo;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import su.terrafirmagreg.core.compat.ae2.terminal.OrderTerminalMenu;

public class OrderTerminalRecipeHandler implements EmiRecipeHandler<OrderTerminalMenu> {
    @Nullable
    private IClientRepo indexedRepo;
    private long indexedTick = Long.MIN_VALUE;
    private Index index = new Index(null);

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<OrderTerminalMenu> screen) {
        return new EmiPlayerInventory(List.of());
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return !recipe.getInputs().isEmpty();
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<OrderTerminalMenu> context) {
        var menu = context.getScreenHandler();
        if (context.getType() == EmiCraftContext.Type.CRAFTABLE || !menu.hasSelectedDestination()) {
            return false;
        }
        var current = indexOf(menu);
        boolean craftMissing = Screen.hasControlDown();
        for (var ingredient : recipe.getInputs()) {
            if (!isOrderable(ingredient)) {
                continue;
            }
            for (var alternative : ingredient.getEmiStacks()) {
                var entry = current.find(alternative);
                if (entry != null && (craftMissing || entry.getStoredAmount() > 0)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<OrderTerminalMenu> context) {
        var menu = context.getScreenHandler();
        boolean craftMissing = Screen.hasControlDown();
        var requests = resolve(recipe, new Index(menu.getClientRepo()), context.getAmount(), craftMissing);
        if (requests.isEmpty()) {
            return false;
        }
        menu.orderBatch(new OrderTerminalMenu.OrderBatch(requests));
        Minecraft.getInstance().setScreen(context.getScreen());
        return true;
    }

    private Index indexOf(OrderTerminalMenu menu) {
        var repo = menu.getClientRepo();
        var level = Minecraft.getInstance().level;
        long tick = level != null ? level.getGameTime() : 0;
        if (repo != indexedRepo || tick != indexedTick) {
            index = new Index(repo);
            indexedRepo = repo;
            indexedTick = tick;
        }
        return index;
    }

    // gtm marks NC stacks with chance 0
    private static boolean isOrderable(EmiIngredient ingredient) {
        return !ingredient.isEmpty() && ingredient.getChance() > 0 && ingredient.getEmiStacks().get(0).getChance() > 0;
    }

    private static List<OrderTerminalMenu.OrderRequest> resolve(EmiRecipe recipe, Index index, int multiplier, boolean craftMissing) {
        var amounts = new LinkedHashMap<Long, Long>();
        for (var ingredient : recipe.getInputs()) {
            if (!isOrderable(ingredient)) {
                continue;
            }
            var match = findMatch(ingredient, index);
            if (match != null && (match.entry.getStoredAmount() > 0 || craftMissing)) {
                amounts.merge(match.entry.getSerial(), match.amount * multiplier, Long::sum);
            }
        }
        var requests = new ArrayList<OrderTerminalMenu.OrderRequest>();
        for (var amount : amounts.entrySet()) {
            requests.add(new OrderTerminalMenu.OrderRequest(amount.getKey(), amount.getValue(), craftMissing));
        }
        return requests;
    }

    private record Match(GridInventoryEntry entry, long amount) {
    }

    @Nullable
    private static Match findMatch(EmiIngredient ingredient, Index index) {
        long needed = Math.max(1, ingredient.getAmount());
        Match best = null;
        for (var alternative : ingredient.getEmiStacks()) {
            var entry = index.find(alternative);
            if (entry == null) {
                continue;
            }
            if (entry.getStoredAmount() >= needed) {
                return new Match(entry, needed);
            }
            if (best == null || (best.entry.getStoredAmount() == 0 && entry.getStoredAmount() > 0)) {
                best = new Match(entry, needed);
            }
        }
        return best;
    }

    private record StackKey(Object key, @Nullable CompoundTag tag) {
    }

    private static final class Index {
        private final Map<StackKey, GridInventoryEntry> stacks = new HashMap<>();
        private final Map<AEKey, GridInventoryEntry> others = new HashMap<>();

        private Index(@Nullable IClientRepo repo) {
            if (repo == null) {
                return;
            }
            for (var entry : repo.getAllEntries()) {
                var what = entry.getWhat();
                if (what instanceof AEItemKey item) {
                    add(new StackKey(item.getItem(), item.getTag()), entry);
                } else if (what instanceof AEFluidKey fluid) {
                    add(new StackKey(fluid.getFluid(), fluid.getTag()), entry);
                } else {
                    others.put(what, entry);
                }
            }
        }

        private void add(StackKey key, GridInventoryEntry entry) {
            stacks.merge(key, entry, (old, next) -> next.getStoredAmount() > old.getStoredAmount() ? next : old);
        }

        @Nullable
        private GridInventoryEntry find(EmiStack stack) {
            var key = stack.getKey();
            if (key instanceof Item || key instanceof Fluid) {
                return stacks.get(new StackKey(key, stack.getNbt()));
            }
            if (others.isEmpty()) {
                return null;
            }
            var generic = EmiStackHelper.toGenericStack(stack);
            return generic != null ? others.get(generic.what()) : null;
        }
    }
}
