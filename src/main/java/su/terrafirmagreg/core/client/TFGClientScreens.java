package su.terrafirmagreg.core.client;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import appeng.init.client.InitScreens;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.client.overlay.AirLevelOverlay;
import su.terrafirmagreg.core.client.overlay.GlassblowingOverlay;
import su.terrafirmagreg.core.client.overlay.VignetteOverlay;
import su.terrafirmagreg.core.client.renderer.SprayCanHudOverlay;
import su.terrafirmagreg.core.client.screen.*;
import su.terrafirmagreg.core.client.screen.ae2.OrderAmountScreen;
import su.terrafirmagreg.core.client.screen.ae2.OrderTerminalScreen;
import su.terrafirmagreg.core.client.screen.ae2.WOTScreen;
import su.terrafirmagreg.core.common.data.TFGContainers;
import su.terrafirmagreg.core.common.entity.astikorcarts.RNRPlowScreen;
import su.terrafirmagreg.core.compat.ae2.terminal.OrderAmountMenu;
import su.terrafirmagreg.core.compat.ae2.terminal.OrderTerminalMenu;
import su.terrafirmagreg.core.compat.ae2.terminal.WOTMenu;

@Mod.EventBusSubscriber(modid = TFGCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TFGClientScreens {
    private TFGClientScreens() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(TFGContainers.RNR_PLOW_MENU.get(), RNRPlowScreen::new);
            MenuScreens.register(TFGContainers.LARGE_NEST_BOX.get(), LargeNestBoxScreen::new);
            MenuScreens.register(TFGContainers.ARTISAN_TABLE.get(), ArtisanTableScreen::new);
            MenuScreens.register(TFGContainers.GAS_BURNER.get(), GasBurnerScreen::new);
            InitScreens.register(OrderTerminalMenu.TYPE, OrderTerminalScreen::new, "/screens/tfg/order_terminal.json");
            InitScreens.register(WOTMenu.TYPE, WOTScreen::new, "/screens/tfg/wireless_order_terminal.json");
            InitScreens.register(OrderAmountMenu.TYPE, OrderAmountScreen::new, "/screens/tfg/order_amount.json");
            MenuScreens.register(TFGContainers.COPPER_POT.get(), CopperPotScreen::new);
            MenuScreens.register(TFGContainers.CERAMIC_POT.get(), CeramicPotScreen::new);
            MenuScreens.register(TFGContainers.SKILLET.get(), SkilletScreen::new);
            MenuScreens.register(TFGContainers.MIXING_BOWL.get(), MixingBowlScreen::new);
            MenuScreens.register(TFGContainers.FIRE_BOX.get(), FireBoxScreen::new);
            MenuScreens.register(TFGContainers.BAKING_DISH.get(), BakingDishScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("spray_can_info", SprayCanHudOverlay.HUD_SPRAY_CAN);
        event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "glassblowing", GlassblowingOverlay.OVERLAY);
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "air_level", AirLevelOverlay.OVERLAY);
        event.registerAbove(VanillaGuiOverlay.FROSTBITE.id(), "oxygen_vignette", VignetteOverlay.OVERLAY);
    }
}
