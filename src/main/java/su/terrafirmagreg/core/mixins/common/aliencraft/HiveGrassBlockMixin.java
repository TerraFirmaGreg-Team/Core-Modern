package su.terrafirmagreg.core.mixins.common.aliencraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import en.predator97427fr.aliencraft.block.HiveGrassBlock;

@Mixin(value = HiveGrassBlock.class)
public class HiveGrassBlockMixin {

    // For some reason setting this block state in the configured feature doesn't actually work

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;setValue(Lnet/minecraft/world/level/block/state/properties/Property;Ljava/lang/Comparable;)Ljava/lang/Object;", remap = true), remap = false)
    private Object tfg$init(BlockState instance, Property<?> property, Comparable<?> comparable) {
        return instance.setValue(HiveGrassBlock.FACING, Direction.DOWN);
    }
}
