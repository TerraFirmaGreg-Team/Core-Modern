package su.terrafirmagreg.core.client;

import java.util.List;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.eerussianguy.firmalife.common.blocks.CompostTumblerBlock;
import com.gregtechceu.gtceu.common.item.TurbineRotorBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import net.createmod.catnip.lang.Lang;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.blocks.devices.BellowsBlock;
import net.dries007.tfc.common.blocks.devices.QuernBlock;
import net.dries007.tfc.common.blocks.plant.fruit.FruitTreeSaplingBlock;
import net.dries007.tfc.common.blocks.wood.TFCSaplingBlock;
import net.dries007.tfc.common.capabilities.VesselLike;
import net.dries007.tfc.common.capabilities.food.*;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.dries007.tfc.common.recipes.inventory.ItemStackInventory;
import net.dries007.tfc.common.recipes.outputs.ItemStackModifier;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.Drinkable;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.client.util.SaplingGrowthCache;
import su.terrafirmagreg.core.common.block.appliances.*;
import su.terrafirmagreg.core.common.block.asphalt.AsphaltRoadHelper;
import su.terrafirmagreg.core.common.block.palmtree.PalmTreeSaplingBlock;
import su.terrafirmagreg.core.common.capability.ILargeEgg;
import su.terrafirmagreg.core.common.capability.LargeEggCapability;
import su.terrafirmagreg.core.common.data.TFGFluids;
import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.event.AdvancedOreProspectorEventHelper;
import su.terrafirmagreg.core.common.event.NormalOreProspectorEventHelper;
import su.terrafirmagreg.core.common.event.OreProspectorEvent;
import su.terrafirmagreg.core.common.event.WeakOreProspectorEventHelper;
import su.terrafirmagreg.core.common.tfgt.machine.multiblock.part.RotorVentPartMachine;
import su.terrafirmagreg.core.compat.emi.IItemStackModifierEmiHolder;
import su.terrafirmagreg.core.compat.emi.TFGEmiPlugin;
import su.terrafirmagreg.core.config.TFGConfig;

@SuppressWarnings("NoTranslation")
@Mod.EventBusSubscriber(modid = TFGCore.MOD_ID, value = Dist.CLIENT)
@OnlyIn(Dist.CLIENT)
public class TFGItemTooltipHelpers {
    private static final TagKey<Fluid> TFC_AGED_ALCOHOLS = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("tfcagedalcohol", "aged_alcohols"));

    @SubscribeEvent
    public static void onTooltip(@NotNull ItemTooltipEvent event) {
        var tooltip = event.getToolTip();
        var stack = event.getItemStack();

        Block block = Block.byItem(stack.getItem());
        if (block instanceof QuernBlock) {
            addMachineTooltip(tooltip, TFGConfig.SERVER.QUERN_STRESS_LIMIT.get(), TFGConfig.SERVER.QUERN_RPM_LIMIT.get());
        } else if (block instanceof BellowsBlock) {
            addMachineTooltip(tooltip, TFGConfig.SERVER.BELLOWS_STRESS_LIMIT.get(), TFGConfig.SERVER.BELLOWS_RPM_LIMIT.get());
        } else if (block instanceof CompostTumblerBlock) {
            addMachineTooltip(tooltip, TFGConfig.SERVER.COMPOSTER_STRESS_LIMIT.get(), TFGConfig.SERVER.COMPOSTER_RPM_LIMIT.get());
        }

        // Check Weak helpers
        for (WeakOreProspectorEventHelper helper : OreProspectorEvent.getWeakOreProspectorListHelper()) {
            if (stack.is(helper.getItemTag())) {
                tooltip.add(Component.translatable(
                        "tfg.tooltip.ore_prospector_stats",
                        helper.getLength(),
                        (int) (helper.getHalfWidth() * 2),
                        (int) (helper.getHalfHeight() * 2)).withStyle(ChatFormatting.YELLOW));
                return;
            }
        }

        // Check Normal helpers
        for (NormalOreProspectorEventHelper helper : OreProspectorEvent.getNormalOreProspectorListHelper()) {
            if (stack.is(helper.getItemTag())) {
                tooltip.add(Component.translatable(
                        "tfg.tooltip.ore_prospector_stats",
                        helper.getLength(),
                        (int) (helper.getHalfWidth() * 2),
                        (int) (helper.getHalfHeight() * 2)).withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.translatable("tfg.tooltip.ore_prospector_count")
                        .withStyle(ChatFormatting.YELLOW));
                return;
            }
        }

        // Check Advanced helpers
        for (AdvancedOreProspectorEventHelper helper : OreProspectorEvent.getAdvancedOreProspectorListHelper()) {
            if (stack.is(helper.getItemTag())) {
                // Determine the mode key based on centersOnly
                String modeKey = helper.isCentersOnly()
                        ? "tfg.tooltip.ore_prospector_mode_vein"
                        : "tfg.tooltip.ore_prospector_mode_block";

                tooltip.add(Component.translatable(
                        "tfg.tooltip.ore_prospector_stats",
                        helper.getLength(),
                        (int) (helper.getHalfWidth() * 2),
                        (int) (helper.getHalfHeight() * 2)).withStyle(ChatFormatting.YELLOW));

                tooltip.add(Component.translatable("tfg.tooltip.ore_prospector_count")
                        .withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.translatable("tfg.tooltip.ore_prospector_xray",
                        Component.translatable(modeKey) // pass the localized "vein" or "per block"
                ).withStyle(ChatFormatting.YELLOW));
                return;
            }
        }

        // Add Growth Time tooltip to saplings.
        int daysToGrow = -1;

        if (block instanceof TFCSaplingBlock b) {
            daysToGrow = b.getDaysToGrow();
        } else if (block instanceof FruitTreeSaplingBlock b) {
            daysToGrow = b.getTreeGrowthDays();
        } else if (block instanceof PalmTreeSaplingBlock b) {
            daysToGrow = b.getTreeGrowthDays();
        }

        if (daysToGrow >= 0) {
            ChatFormatting dynamicColor = SaplingGrowthCache.getGrowthColor(block);

            tooltip.add(Component.translatable("tfg.tooltip.growth_time").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(": ")
                            .append(Component.translatable("tfc.tooltip.time_delta_days", daysToGrow)
                                    .withStyle(ChatFormatting.ITALIC, dynamicColor))));
        }

        // Copper Pot
        if (block instanceof CopperPotBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.copper_pot.flavor_text")));
        }

        // Condenser
        if (block instanceof CondenserBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.condenser.flavor_text")));
        }

        // Skillet
        if (block instanceof SkilletBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.skillet.flavor_text")));
        }

        // Mixing Bowl
        if (block instanceof MixingBowlBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.mixing_bowl.flavor_text")));
        }

        // Fire Box
        if (block instanceof FireBoxBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.fire_box.flavor_text")));
        }

        // Fire Box Top Oven
        if (block instanceof FireBoxTopOvenBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.fire_box_top_oven.flavor_text")));
        }

        // Baking Dish
        if (block instanceof BakingDishBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.baking_dish.flavor_text")));
        }

        // Ceramic Pot
        if (block instanceof CeramicPotBlock) {
            tooltip.add(shiftHintTooltip(Component.translatable("tfg.tooltip.ceramic_pot.flavor_text")));
        }
    }

    @SuppressWarnings({ "deprecation", "ConstantConditions" })
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        final ItemStack stack = event.getItemStack();
        final List<Component> text = event.getToolTip();
        if (!stack.isEmpty()) {
            final @Nullable ILargeEgg egg = LargeEggCapability.get(stack);
            if (egg != null) {
                egg.addTooltipInfo(text);
                return;
            }

            var foodProperties = stack.getFoodProperties(event.getEntity());
            if (foodProperties != null) {
                foodProperties.getEffects().forEach(effect -> event.getToolTip().add(getTooltip(effect.getFirst())));
            }

            stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).ifPresent(capability -> {
                FluidStack fluidStack = capability.getFluidInTank(0);
                if (fluidStack.isEmpty())
                    return;

                Fluid fluid = fluidStack.getFluid();
                if (fluid == TFGFluids.ASPHALT_MIX.getSource() || fluid == TFGFluids.ASPHALT_MIX.getFlowing()) {
                    text.add(1, Component.translatable("tfg.tooltip.asphalt_mix.pouring",
                            AsphaltRoadHelper.FIELD_POUR_MB));
                    text.add(2, Component.translatable("tfg.tooltip.asphalt_mix.patch",
                            AsphaltRoadHelper.PATCH_POUR_MB));
                    return;
                }

                if (fluid.is(TFCTags.Fluids.DRINKABLES) && !fluid.is(TFC_AGED_ALCOHOLS)) {
                    Drinkable drink = Drinkable.get(fluid);
                    if (drink == null)
                        return;

                    drink.getEffects().forEach(effect -> {
                        Component base = getTooltip(new MobEffectInstance(effect.type(), effect.duration(), effect.amplifier()));
                        if (base == null)
                            return;
                        MutableComponent tooltip = base.copy();
                        if (effect.chance() < 1.0F) {
                            int percent = Math.round(effect.chance() * 100.0F);
                            tooltip.append(Component.literal(" (" + percent + "%)").withStyle(ChatFormatting.GRAY));
                        }
                        event.getToolTip().add(1, tooltip);
                    });
                    if (fluid.is(TFGTags.Fluids.CoolingDrinks))
                        event.getToolTip().add(1, Component.translatable("tfg.tooltip.cooling_foods"));
                    else if (fluid.is(TFGTags.Fluids.WarmingDrinks))
                        event.getToolTip().add(1, Component.translatable("tfg.tooltip.warming_foods"));
                }
            });

            // add overflow warning to vessels if needed
            if (stack.is(TFCTags.Items.FIRED_VESSELS)) {
                VesselLike vessel = VesselLike.get(stack);
                if (vessel != null && vessel.mode() == VesselLike.Mode.INVENTORY) {
                    int totalVolume = 0;
                    for (int i = 0; i < 4; i++) {
                        ItemStack vesselStack = vessel.getStackInSlot(i);
                        if (!vesselStack.isEmpty()) {
                            HeatingRecipe recipe = HeatingRecipe.getRecipe(vesselStack);
                            if (recipe != null) {
                                FluidStack fluidOutput = recipe.assembleFluid(new ItemStackInventory(vesselStack));
                                if (!fluidOutput.isEmpty()) {
                                    totalVolume += fluidOutput.getAmount() * vesselStack.getCount();
                                }
                            }
                        }
                    }
                    if (totalVolume > 3024) {
                        text.add(1, Component.translatable("tfg.tooltip.vessel_warning"));
                    }
                }
            }

            boolean isStackInEMI = false;
            if (ModList.get().isLoaded("emi")) {
                isStackInEMI = TFGEmiPlugin.isHoveringEmi(stack);
            }
            // Apply tooltips only to stacks in EMI.
            if (isStackInEMI) {

                // Dynamic Meal Tooltip
                IFood food = FoodCapability.get(stack);
                if (food instanceof FoodHandler.Dynamic) {
                    event.getToolTip().add(Component.translatable("tfg.tooltip.isp.dynamic_meal"));
                }

                // Expiration Tooltip
                FoodDefinition foodDefinition = FoodCapability.getDefinition(stack);
                float baseDecay = foodDefinition != null
                        ? foodDefinition.getData().decayModifier()
                        : (food != null ? food.getData().decayModifier() : 0.0f);

                if (baseDecay > 0.0f) {
                    float effectiveDecay = baseDecay * Helpers.getValueOrDefault(TFCConfig.SERVER.foodDecayModifier).floatValue();
                    if (food != null) {
                        for (FoodTrait trait : food.getTraits()) {
                            effectiveDecay *= trait.getDecayModifier();
                        }
                    }

                    if (effectiveDecay > 0.0f) {
                        long freshnessTicks = (long) ((1.0f / effectiveDecay) * FoodHandler.DEFAULT_DECAY_TICKS);
                        Component deltaText = Calendars.CLIENT.getTimeDelta(freshnessTicks);
                        event.getToolTip().add(Component.translatable("tfg.tooltip.isp.freshness", deltaText).withStyle(ChatFormatting.WHITE));
                    }
                }
            }

            // EMI Item Stack Modifier Info
            List<ItemStackModifier> modifiers = IItemStackModifierEmiHolder.EMI_STACK_MODIFIERS.get(stack);
            if (modifiers != null) {
                for (ItemStackModifier modifier : modifiers) {
                    modifier.addTooltipInfo(text);
                }
            }
        }
    }

    // These are taken from TFC Aged Alcohol
    private static Component getTooltip(MobEffectInstance effectInstance) {
        return Component.literal(effectInstance.getEffect().getDisplayName().getString()
                + displayedPotency(effectInstance.getAmplifier()) + "(" + formatDuration(effectInstance) + ")").withStyle(effectInstance.getEffect().getCategory().getTooltipFormatting());
    }

    private static String displayedPotency(int amplifier) {
        return switch (amplifier + 1) {
            case 2 -> " II ";
            case 3 -> " III ";
            default -> " ";
        };
    }

    private static String formatDuration(MobEffectInstance effect) {
        return StringUtil.formatTickDuration(Mth.floor(effect.getDuration()));
    }

    private static void addMachineTooltip(List<Component> tooltip, int stressLimit, int rpmLimit) {
        Lang.builder("greate").translate("tooltip.max_capacity")
                .style(ChatFormatting.GRAY)
                .space()
                .add(CreateLang.number(stressLimit)
                        .style(ChatFormatting.RED))
                .add(CreateLang.text("SU")
                        .style(ChatFormatting.RED))
                .forGoggles(tooltip);

        CreateLang.translate("schedule.instruction.throttle")
                .style(ChatFormatting.GRAY)
                .text(":")
                .space()
                .add(CreateLang.text("<")
                        .style(ChatFormatting.RED))
                .space()
                .add(CreateLang.number(rpmLimit)
                        .style(ChatFormatting.RED))
                .add(CreateLang.translate("generic.unit.rpm")
                        .style(ChatFormatting.RED))
                .forGoggles(tooltip);
    }
    // Trying to have the vent lines appear before TFC size/weight

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRotorVentTooltip(ItemTooltipEvent event) {
        addRotorVentTooltip(event.getToolTip(), event.getItemStack());
    }

    private static void addRotorVentTooltip(List<Component> tooltip, ItemStack stack) {

        TurbineRotorBehaviour behaviour = TurbineRotorBehaviour.getBehaviour(stack);
        if (behaviour == null)
            return;

        double energy = RotorVentPartMachine.energyMultiplier(behaviour.getRotorPower(stack));
        double consumption = RotorVentPartMachine.consumptionMultiplier(behaviour.getRotorEfficiency(stack));
        if (energy >= 1.0 && consumption >= 1.0)
            return;

        tooltip.add(Component.translatable("tfg.tooltip.rotor_vent.header").withStyle(ChatFormatting.WHITE));
        if (energy < 1.0) {
            tooltip.add(Component.translatable("tfg.tooltip.rotor_vent.energy", formatReduction(energy))
                    .withStyle(ChatFormatting.WHITE));
        }
        if (consumption < 1.0) {
            tooltip.add(Component.translatable("tfg.tooltip.rotor_vent.consumption", formatReduction(consumption))
                    .withStyle(ChatFormatting.WHITE));
        }
    }

    private static String formatReduction(double multiplier) {
        return String.format("%.0f%%", (1.0 - multiplier) * 100);
    }

    /**
     * Component helper for "press-shift" tooltips.
     * @param component Component to display.
     * @return Component to display or shift display.
     */
    public static Component shiftHintTooltip(Component component) {
        if (Screen.hasShiftDown()) {
            return component;
        } else {
            return Component.translatable("tfg.tooltip.shift_hint").withStyle(ChatFormatting.GOLD);
        }
    }
}
