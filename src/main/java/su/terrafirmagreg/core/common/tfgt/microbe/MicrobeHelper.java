package su.terrafirmagreg.core.common.tfgt.microbe;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.data.tfgt.TFGPropertyKeys;
import su.terrafirmagreg.core.common.data.tfgt.TFGTagPrefix;
import su.terrafirmagreg.core.common.tfgt.material.property.MicrobeProperty;

/**
 * This is where you can read microbes. Traits are always treated in that order:
 * NBT overrides of the stack first, then the species' base traits.
 */

public final class MicrobeHelper {

    /** ZPM edited microbes */
    public static final String NBT_OVERRIDES = "MicrobeTraits";

    /** Every microbe culture have #tfg:microbes */
    public static final TagKey<Item> ALL_MICROBES = itemTag("microbes");

    private MicrobeHelper() {
    }

    // Tags

    /** #tfg:microbes/chemolithoautotroph */
    public static TagKey<Item> categoryTag(MicrobeCategory category) {
        return itemTag("microbes/" + category.getSerializedName());
    }

    /** #tfg:microbe_traits/thermophile */
    public static TagKey<Item> traitTag(MicrobeTraits.Trait trait) {
        return itemTag("microbe_traits/" + trait.getSerializedName());
    }

    /** #tfg:microbe_traits/resistant_copper */
    public static TagKey<Item> resistanceTag(MicrobeTraits.Resistance resistance) {
        return itemTag("microbe_traits/resistant_" + resistance.getSerializedName());
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, TFGCore.id(path));
    }

    // Lookup

    public static @Nullable Material getMaterial(ItemStack stack) {
        return stack.getItem() instanceof MicrobeItem item ? item.material : null;
    }

    public static @Nullable MicrobeProperty getProperty(ItemStack stack) {
        Material material = getMaterial(stack);
        return material == null ? null : material.getProperty(TFGPropertyKeys.MICROBE);
    }

    public static boolean isMicrobe(ItemStack stack) {
        return getProperty(stack) != null;
    }

    public static @Nullable MicrobeCategory getCategory(ItemStack stack) {
        MicrobeProperty property = getProperty(stack);
        return property == null ? null : property.getCategory();
    }

    /**
     * Effective traits of this stack: NBT overrides first, then the species traits.
     * This is the only method that should be used to read the traits of a stack.
     */

    public static @Nullable MicrobeTraits getTraits(ItemStack stack) {
        MicrobeProperty property = getProperty(stack);
        return property == null ? null : property.getBaseTraits().withOverrides(getOverrides(stack));
    }

    public static boolean hasOverrides(ItemStack stack) {
        CompoundTag overrides = getOverrides(stack);
        return overrides != null && !overrides.isEmpty();
    }

    private static @Nullable CompoundTag getOverrides(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_OVERRIDES, Tag.TAG_COMPOUND))
            return null;
        return tag.getCompound(NBT_OVERRIDES);
    }

    // Registry

    /** Every registered microbe species for recipe generation. */
    public static Map<Material, MicrobeProperty> allMicrobes() {
        Map<Material, MicrobeProperty> result = new LinkedHashMap<>();
        for (Material material : GTRegistries.MATERIALS) {
            MicrobeProperty property = material.getProperty(TFGPropertyKeys.MICROBE);
            if (property != null)
                result.put(material, property);
        }
        return result;
    }

    /** Culture item of a species an empty stack if the material is not a microbe. A material microbe will always have a culture */
    public static ItemStack getCulture(Material material, int count) {
        return ChemicalHelper.get(TFGTagPrefix.microbeCulture, material, count);
    }

    // Tooltip

    public static void appendTooltip(ItemStack stack, List<Component> tooltip, boolean detailed) {
        MicrobeProperty property = getProperty(stack);
        if (property == null)
            return;
        MicrobeTraits traits = property.getBaseTraits().withOverrides(getOverrides(stack));

        tooltip.add(Component.translatable(property.getCategory().translationKey()).withStyle(ChatFormatting.GREEN));
        addLine(tooltip, MicrobeTraits.KEY_TEMPERATURE, traits.temperature(), detailed);
        addLine(tooltip, MicrobeTraits.KEY_PH, traits.ph(), detailed);
        addLine(tooltip, MicrobeTraits.KEY_OXYGEN, traits.oxygen(), detailed);
        addLine(tooltip, MicrobeTraits.KEY_CELL_SIZE, traits.cellSize(), detailed);
        addLine(tooltip, MicrobeTraits.KEY_GROWTH_FORM, traits.growthForm(), detailed);
        addLine(tooltip, MicrobeTraits.KEY_MOTILITY, traits.motility(), detailed);
        for (MicrobeTraits.Resistance resistance : MicrobeTraits.Resistance.values()) {
            if (traits.isResistantTo(resistance))
                addLine(tooltip, "resistance", resistance, detailed);
        }

        if (hasOverrides(stack))
            tooltip.add(Component.translatable("tfg.microbe.modified_strain").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (!detailed)
            tooltip.add(Component.translatable("tfg.microbe.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void addLine(List<Component> tooltip, String label, MicrobeTraits.Trait trait, boolean detailed) {
        tooltip.add(Component.literal(" ")
                .append(Component.translatable("tfg.microbe.label." + label, trait.displayName()))
                .withStyle(ChatFormatting.GRAY));
        if (detailed)
            tooltip.add(Component.literal("   ").append(trait.description()));
    }
}
