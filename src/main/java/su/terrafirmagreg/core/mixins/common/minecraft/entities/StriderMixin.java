package su.terrafirmagreg.core.mixins.common.minecraft.entities;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.material.FluidState;

import su.terrafirmagreg.core.common.data.TFGFluids;

@Mixin(value = Strider.class)
public abstract class StriderMixin extends Animal {

    protected StriderMixin(EntityType<? extends Animal> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    // Acid rain still counts as rain apparently

    @Inject(method = "isSensitiveToWater", at = @At("HEAD"), cancellable = true)
    public void tfg$isSensitiveToWater(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }

    // Stop zombified piglin jockeys

    @Inject(method = "finalizeSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Strider;spawnJockey(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;"), cancellable = true)
    public void tfg$finalizeSpawn(ServerLevelAccessor pLevel, DifficultyInstance pDifficulty, MobSpawnType pReason, SpawnGroupData pSpawnData, CompoundTag pDataTag,
            CallbackInfoReturnable<SpawnGroupData> cir) {
        cir.setReturnValue(super.finalizeSpawn(pLevel, pDifficulty, pReason, pSpawnData, pDataTag));
    }

    // Lets them stand on slurry

    @Inject(method = "canStandOnFluid", at = @At("HEAD"), remap = true, cancellable = true)
    private void tfg$canStandOnFluid(FluidState fluidState, CallbackInfoReturnable<Boolean> cir) {
        if (fluidState.is(TFGFluids.GEYSER_SLURRY.getSource()))
            cir.setReturnValue(true);
    }

    // Makes them always "heated"

    @Inject(method = "isSuffocating", at = @At("HEAD"), remap = true, cancellable = true)
    private void tfg$isSuffocating(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
