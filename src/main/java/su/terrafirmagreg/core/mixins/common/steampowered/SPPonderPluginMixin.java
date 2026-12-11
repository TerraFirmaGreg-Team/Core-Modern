package su.terrafirmagreg.core.mixins.common.steampowered;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.teammoeg.steampowered.network.ponder.SPPonderPlugin;

import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

@Mixin(value = SPPonderPlugin.class, remap = false)
public class SPPonderPluginMixin {

    // Removes all ponders from Steam Powered

    @Inject(method = "registerScenes", at = @At("HEAD"), cancellable = true, remap = false)
    private void tfg$registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper, CallbackInfo ci) {
        ci.cancel();
    }
}
