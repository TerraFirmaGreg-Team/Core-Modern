package su.terrafirmagreg.core.mixins.common.additional_placements;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import com.firemerald.additionalplacements.block.interfaces.forge.IForgeAdditionalPlacementBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(value = IForgeAdditionalPlacementBlock.class, remap = false)
public interface IForgeAdditionalPlacementBlockMixin {

    @Shadow
    BlockState getModelState(BlockState blockState);

    /**
     * @author ashlen
     * @reason https://github.com/FirEmerald/Additional-Placements/issues/7
     * Overwrite because inject doesn't work with interfaces
     */
    @Overwrite
    default boolean makesOpenTrapdoorAboveClimbable(BlockState state, LevelReader level, BlockPos pos, BlockState trapdoorState) {
        BlockState modelState = getModelState(state);
        return modelState.getBlock().makesOpenTrapdoorAboveClimbable(modelState, level, pos, trapdoorState);
    }
}
