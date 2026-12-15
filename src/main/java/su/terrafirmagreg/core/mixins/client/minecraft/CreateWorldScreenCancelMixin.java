package su.terrafirmagreg.core.mixins.client.minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import su.terrafirmagreg.core.world.WorldgenData;

@Mixin(CreateWorldScreen.class)
@OnlyIn(Dist.CLIENT)
public abstract class CreateWorldScreenCancelMixin {

    // Drop button's choice when leaving without creating a world so it isn't erroneously carried onto a server
    @Inject(method = "popScreen", at = @At("HEAD"))
    private void tfg$clearMountainScaling(CallbackInfo ci) {
        WorldgenData.MOUNTAIN_SCALING = null;
    }

}
