package su.terrafirmagreg.core.mixins.common.minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.loading.FMLEnvironment;

import su.terrafirmagreg.core.client.DynamicNamedItemClientHandler;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "getHoverName", at = @At("HEAD"), cancellable = true)
    private void tfg$getDynamicHoverName(CallbackInfoReturnable<Component> cir) {
        if (FMLEnvironment.dist.isClient()) {
            ItemStack stack = (ItemStack) (Object) this;
            Component dynamicName = DynamicNamedItemClientHandler.resolveDynamicName(stack);
            if (dynamicName != null) {
                cir.setReturnValue(dynamicName);
            }
        }
    }

    @Inject(method = "setHoverName", at = @At("TAIL"))
    private void tfg$playerHeadRename(Component name, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.getItem() != Items.PLAYER_HEAD) {
            return;
        }

        String username = name.getString().trim();
        if (username.isEmpty()) {
            stack.removeTagKey("SkullOwner");
            stack.resetHoverName();
            return;
        }

        stack.getOrCreateTag().putString("SkullOwner", username);
        stack.resetHoverName();
    }
}
