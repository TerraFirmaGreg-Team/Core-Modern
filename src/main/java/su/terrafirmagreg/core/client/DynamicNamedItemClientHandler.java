package su.terrafirmagreg.core.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import su.terrafirmagreg.core.common.data.TFGTags;

/**
 * Handles dynamic named item rendering based on NBT data for items in the {@code #tfg:dynamic_name} tag.
 * NBT data should look like:
 * - {"dynamic_name": "item:id"} or {"dynamic_name": "translation.string.key"}
 * - {"dynamic_name": ["translation.string.key | item:id", "base.translation.key"]}
 */
public class DynamicNamedItemClientHandler {

    private static final Map<String, Component> NAME_CACHE = new ConcurrentHashMap<>();

    /**
     * Retrieves the Component from cache, or decodes it from an item ID or translation key.
     */
    private static Component getCachedDynamicName(String rawValue) {
        return NAME_CACHE.computeIfAbsent(rawValue, key -> {
            // Check if the string is a valid item registry ID.
            if (key.contains(":")) {
                ResourceLocation itemId = ResourceLocation.tryParse(key);
                if (itemId != null) {
                    Item item = ForgeRegistries.ITEMS.getValue(itemId);
                    if (item != null && item != Items.AIR) {
                        return item.getDescription();
                    }
                }
            }
            // Raw translation key.
            return Component.translatable(key);
        });
    }

    /**
     * Resolves the dynamic hover name for an ItemStack, or returns null if not applicable.
     */
    @Nullable
    public static Component resolveDynamicName(ItemStack stack) {
        if (!stack.is(TFGTags.Items.DYNAMIC_NAME) || stack.hasCustomHoverName()) {
            return null;
        }

        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("dynamic_name")) {
            return null;
        }

        String nameString = "";
        String baseKey = stack.getDescriptionId();

        if (tag.contains("dynamic_name", Tag.TAG_STRING)) {
            nameString = tag.getString("dynamic_name");
        } else if (tag.contains("dynamic_name", Tag.TAG_LIST)) {
            ListTag list = tag.getList("dynamic_name", Tag.TAG_STRING);
            if (!list.isEmpty()) {
                nameString = list.getString(0);
            }
            if (list.size() >= 2 && !list.getString(1).isEmpty()) {
                baseKey = list.getString(1);
            }
        }

        if (nameString.isEmpty()) {
            return null;
        }

        Component dynamicArg = getCachedDynamicName(nameString);

        // Format the base description ID or second NBT value with the resolved component in the first %s slot.
        return Component.translatable(baseKey, dynamicArg);
    }
}
