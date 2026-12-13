package su.terrafirmagreg.core.mixins.common.aliencraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

import en.predator97427fr.aliencraft.entity.RhinobugEntity;

@Mixin(value = RhinobugEntity.class, remap = false)
public class RhinobugEntityMixin extends Monster {

    protected RhinobugEntityMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "createAttributes", at = @At("HEAD"), remap = false, cancellable = true)
    private static void tfg$createAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        cir.setReturnValue(Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.MAX_HEALTH, 250.0F)
                .add(Attributes.ARMOR, 12F)
                .add(Attributes.ATTACK_DAMAGE, 26.0F)
                .add(Attributes.FOLLOW_RANGE, 48.0F)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5F));
    }

    @Inject(method = "init", at = @At("HEAD"), remap = false, cancellable = true)
    private static void tfg$init(CallbackInfo ci) {
        //SpawnPlacements.register(AliencraftKeplerModEntities.RHINOBUG.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (entityType, level, reason, pos, random) -> level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) && level.getRawBrightness(pos, 0) > 8);
        ci.cancel();
    }

    @Override
    public boolean fireImmune() {
        return true;
    }
}
