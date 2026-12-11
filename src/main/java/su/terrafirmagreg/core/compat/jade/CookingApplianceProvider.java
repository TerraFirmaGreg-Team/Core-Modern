package su.terrafirmagreg.core.compat.jade;

import net.dries007.tfc.common.blockentities.BellowsBlockEntity;
import net.dries007.tfc.common.items.Powder;
import net.dries007.tfc.common.items.TFCItems;
import net.dries007.tfc.config.TFCConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.block.appliances.CeramicPotBlock;
import su.terrafirmagreg.core.common.blockentity.appliances.CeramicPotBlockEntity;
import su.terrafirmagreg.core.common.blockentity.appliances.CookingApplianceBlockEntity;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;
import su.terrafirmagreg.core.common.recipe.CookingApplianceRecipe;
import su.terrafirmagreg.core.utils.TFGHelpers;

public class CookingApplianceProvider implements IBlockComponentProvider {

    public static final CookingApplianceProvider INSTANCE = new CookingApplianceProvider();
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TFGCore.MOD_ID, "cooking_appliance_info");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (accessor.getBlockEntity() instanceof CookingApplianceBlockEntity appliance) {

            // Temp display.
            float temp = appliance.getTemperature();
            MutableComponent formattedTemp = TFCConfig.CLIENT.heatTooltipStyle.get().formatColored(temp);
            if (formattedTemp == null) {
                formattedTemp = TFCConfig.CLIENT.heatTooltipStyle.get().formatRange(temp);
            }
            if (formattedTemp != null) {
                Component tempText = Component.literal("\uD83D\uDD25 ").append(formattedTemp);
                tooltip.add(tempText);
            }

            // Cooking timer.
            CookingApplianceRecipe recipe = appliance.getCachedRecipe();
            if (recipe != null && appliance.getCookingTicks() > 0) {
                tooltip.add(TFGHelpers.formattedTimer(appliance.getCookingTicks(), appliance.getMaxDuration()));
                // Errors
            } else if (appliance.getRecipeError() != CookingApplianceBlockEntity.CookingError.NONE) {
                tooltip.add(appliance.getRecipeError().getTooltipComponent());
            }

            if (appliance instanceof CeramicPotBlockEntity cpbe) {
                if (cpbe.getBlockState().getOptionalValue(CeramicPotBlock.FIREPIT).orElse(false)) {
                    // Air Ticks
                    int airTicks = cpbe.getAirTicks();
                    int maxAirTicks = BellowsBlockEntity.MAX_DEVICE_AIR_TICKS;

                    tooltip.add(Component.literal("༄ ").append(TFGHelpers.formattedPipTimer(airTicks, maxAirTicks, 10, ChatFormatting.GRAY)));

                    // Ash
                    if (cpbe.getAsh() > 0) {
                        tooltip.add(Component.literal(String.valueOf(cpbe.getAsh())).append("x ").append(new ItemStack(TFCItems.POWDERS.get(Powder.WOOD_ASH).get(), cpbe.getAsh()).getHoverName()));
                    }

                    // Oxygenated Display.
                    if (!EnvironmentSystem.hasOxygen(accessor.getLevel(), accessor.getPosition())) {
                        tooltip.add(Component.translatable("tfg.tooltip.firmalife_greenhouse.oxygen_required"));
                    }
                }
            }
        }
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
