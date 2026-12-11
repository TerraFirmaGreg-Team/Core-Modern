package su.terrafirmagreg.core.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.TFGTags;

/**
 * Handles dynamic named item rendering based on NBT data for items in the {@code #tfg:dynamic_name} tag.
 * NBT data should look like:
 * - {"dynamic_name": "item:id"} or {"dynamic_name": "translation.string.key"}
 * - {"dynamic_name": ["translation.string.key | item:id", "base.translation.key"]}
 */
@Mod.EventBusSubscriber(modid = TFGCore.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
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

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();

        if (!stack.is(TFGTags.Items.DYNAMIC_NAME) || stack.hasCustomHoverName()) {
            return;
        }

        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("dynamic_name")) {
            return;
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
            return;
        }

        Component dynamicArg = getCachedDynamicName(nameString);

        // Format the base description ID or second NBT value with the resolved component in the first %s slot.
        MutableComponent formattedName = Component.translatable(baseKey, dynamicArg)
                .withStyle(stack.getRarity().getStyleModifier());

        if (!event.getToolTip().isEmpty()) {
            event.getToolTip().set(0, formattedName);
        }
    }
}
