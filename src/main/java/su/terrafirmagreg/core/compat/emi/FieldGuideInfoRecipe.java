package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import vazkii.patchouli.api.PatchouliAPI;

import su.terrafirmagreg.core.TFGCore;

public class FieldGuideInfoRecipe implements EmiRecipe {
    private final String recipeId;
    private final String entryLangKey;
    private final String titleLangKey;
    private final String entryAddress;
    private final int pageNumber;
    private final String icon;
    private final List<Item> items;
    private final List<TagKey<Item>> tags;

    public FieldGuideInfoRecipe(String recipeId, String entryLangKey, String titleLangKey, String entryAddress, int pageNumber, String icon, String[] items, String[] tags) {
        this.recipeId = recipeId;
        this.entryLangKey = entryLangKey;
        this.titleLangKey = titleLangKey;
        this.entryAddress = entryAddress;
        this.pageNumber = pageNumber;
        this.icon = icon;

        this.items = Arrays.stream(items).map(i -> ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(i))).toList();
        this.tags = Arrays.stream(tags).map(t -> TagKey.create(Registries.ITEM, ResourceLocation.parse(t))).toList();
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return TFGEmiPlugin.FIELD_GUIDE;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return TFGCore.id("/" + recipeId + "_emi");
    }

    @Override
    public List<EmiIngredient> getInputs() {
        var list = new ArrayList<EmiIngredient>();

        for (Item item : items) {
            list.add(EmiStack.of(item));
        }

        for (TagKey<Item> tag : tags) {
            list.add(EmiIngredient.of(tag));
        }

        return list;
    }

    @Override
    public List<EmiStack> getOutputs() {
        var list = new ArrayList<EmiStack>();

        for (Item item : items) {
            list.add(EmiStack.of(item));
        }

        for (TagKey<Item> tag : tags) {
            for (Item item : ForgeRegistries.ITEMS.tags().getTag(tag)) {
                list.add(EmiStack.of(item));
            }
        }

        return list;
    }

    @Override
    public int getDisplayWidth() {
        return Math.max(200, pageNumberAndTitleWidth());
    }

    @Override
    public int getDisplayHeight() {
        return 48;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    private int pageNumberAndTitleWidth() {
        Font font = Minecraft.getInstance().font;
        int textWidth = font.width(Component.translatable("tfg.emi.field_guide.page_number", pageNumber));

        if (!Objects.equals(titleLangKey, "")) {
            textWidth += font.width(", ");
            textWidth += font.width(Component.translatable(titleLangKey));
        }

        textWidth += font.width(Component.translatable("tfg.emi.field_guide.open"));
        textWidth += 10; // padding between the title and Open text

        return textWidth + 23; // Left indent
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        // Entry image
        if (icon.endsWith(".png")) {
            widgets.addTexture(ResourceLocation.parse(icon), 5, 6, 16, 16, 0, 0, 16, 16, 16, 16);
        } else {
            var found = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(icon));
            if (found != null) {
                widgets.addSlot(EmiStack.of(found), 3, 3).drawBack(false);
            }
        }

        widgets.addText(Component.translatable(entryLangKey), 23, 3, 16777215, true);

        var pageNum = Component.translatable("tfg.emi.field_guide.page_number", pageNumber);
        if (!Objects.equals(titleLangKey, "")) {
            pageNum.append(Component.literal(", ")).append(Component.translatable(titleLangKey));
        }
        widgets.addText(pageNum, 23, 15, 16777215, true);

        // Open button
        var bookTexture = ResourceLocation.fromNamespaceAndPath("patchouli", "textures/item/book_brown.png");

        int displayWidth = getDisplayWidth();
        widgets.addTexture(bookTexture, displayWidth - 22, 0, 16, 16, 0, 0, 16, 16, 16, 16);
        widgets.addButton(displayWidth - 27, 0, 30, 25, 0, 0, bookTexture,
                () -> true,
                (double mouseX, double mouseY, int button) -> {
                    try {
                        PatchouliAPI.get().openBookEntry(TFGCore.id("field_guide"), ResourceLocation.parse(entryAddress), pageNumber);
                    } catch (Exception ex) {
                        TFGCore.LOGGER.error("Failed to open field guid entry {}: {}", entryAddress, ex.getMessage());
                    }
                });

        widgets.addTooltip(List.of(ClientTooltipComponent.create(Component.translatable("tfg.emi.field_guide.click_me").getVisualOrderText())),
                displayWidth - 27, 0, 30, 25);
        widgets.addText(Component.translatable("tfg.emi.field_guide.open"), displayWidth - 2, 16, 16777215, true).horizontalAlign(TextWidget.Alignment.END);

        // Items mentioned
        int offset = 3;
        int addedSlots = 0;
        List<EmiIngredient> excess = new ArrayList<>();

        for (Item item : items) {
            if (addedSlots < 9) {
                widgets.addSlot(EmiStack.of(item), offset, 27);
                offset += 18;
                addedSlots++;
            } else {
                excess.add(EmiStack.of(item));
            }
        }

        for (TagKey<Item> tag : tags) {
            if (addedSlots < 9) {
                widgets.addSlot(EmiIngredient.of(tag), offset, 27);
                offset += 18;
                addedSlots++;
            } else {
                excess.add(EmiIngredient.of(tag));
            }
        }

        if (!excess.isEmpty()) {
            widgets.addSlot(EmiIngredient.of(excess), offset, 27);
        }
    }
}
