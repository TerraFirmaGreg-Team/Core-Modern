package su.terrafirmagreg.core.common.data;

import java.util.function.Supplier;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.effect.*;

public class TFGEffects {

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,
            TFGCore.MOD_ID);

    // Beneficial
    public static final RegistryObject<MobEffect> COOLING = register("cooling",
            () -> new TemperatureChangeEffect(MobEffectCategory.BENEFICIAL, 0xAEBDD, 5f, false, 10f));

    public static final RegistryObject<MobEffect> WARMING = register("warming",
            () -> new TemperatureChangeEffect(MobEffectCategory.BENEFICIAL, 0xEDA02D, 25f, true, 10f));

    public static final RegistryObject<MobEffect> QUENCHED = register("quenched",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x3ED5E0) {
            });

    // Harmful
    public static final RegistryObject<MobEffect> FREEZING = register("freezing",
            () -> new TemperatureChangeEffect(MobEffectCategory.HARMFUL, 0xA8D9FF, -20f, false, 50f));

    public static final RegistryObject<MobEffect> BLAZING = register("blazing",
            () -> new TemperatureChangeEffect(MobEffectCategory.HARMFUL, 0xF27552, 60f, true, 50f));

    public static final RegistryObject<MobEffect> INSTANT_RADIATION = register("instant_radiation",
            () -> new InstantDamageEffect(MobEffectCategory.HARMFUL, 0x94fc03));

    public static final RegistryObject<MobEffect> FINAL_MOMENTS = register("final_moments",
            FinalMomentsEffect::new);

    public static final RegistryObject<MobEffect> CURE_PARASITES = register("cure_parasites",
            () -> new ContaminantReductionEffect(MobEffectCategory.BENEFICIAL, 0xeb9f91));
    public static final RegistryObject<MobEffect> CURE_MICROPLASTICS = register("cure_microplastics",
            () -> new ContaminantReductionEffect(MobEffectCategory.BENEFICIAL, 0x32edb5));
    public static final RegistryObject<MobEffect> CURE_TOXINS = register("cure_toxins",
            () -> new ContaminantReductionEffect(MobEffectCategory.BENEFICIAL, 0xb832ed));

    public static final RegistryObject<MobEffect> INTOXICATED = register("intoxicated",
            () -> new IntoxicatedEffect(MobEffectCategory.HARMFUL, 0xF27552, true, true));

    // Medical Conditions.
    public static final RegistryObject<MobEffect> CHEMICAL_BURNS_WARNING = register("chemical_burns_warning",
            () -> new MedicalConditionEffect(0xfa8723));
    public static final RegistryObject<MobEffect> POISON_WARNING = register("poison_warning",
            () -> new MedicalConditionEffect(0x81de35));
    public static final RegistryObject<MobEffect> WEAK_POISON_WARNING = register("weak_poison_warning",
            () -> new MedicalConditionEffect(0x88bd5c));
    public static final RegistryObject<MobEffect> IRRITANT_WARNING = register("irritant_warning",
            () -> new MedicalConditionEffect(0xe0ce3f));
    public static final RegistryObject<MobEffect> NAUSEA_WARNING = register("nausea_warning",
            () -> new MedicalConditionEffect(0xa864d9));
    public static final RegistryObject<MobEffect> CARCINOGEN_WARNING = register("carcinogen_warning",
            () -> new MedicalConditionEffect(0xffffff));
    public static final RegistryObject<MobEffect> ASBESTOSIS_WARNING = register("asbestosis_warning",
            () -> new MedicalConditionEffect(0xed5142));
    public static final RegistryObject<MobEffect> ARSENICOSIS_WARNING = register("arsenicosis_warning",
            () -> new MedicalConditionEffect(0x3f66f2));
    public static final RegistryObject<MobEffect> SILICOSIS_WARNING = register("silicosis_warning",
            () -> new MedicalConditionEffect(0x80828c));
    public static final RegistryObject<MobEffect> BERYLLIOSIS_WARNING = register("berylliosis_warning",
            () -> new MedicalConditionEffect(0x39b885));
    public static final RegistryObject<MobEffect> METHANOL_POISONING_WARNING = register("methanol_poisoning_warning",
            () -> new MedicalConditionEffect(0xde599e));
    public static final RegistryObject<MobEffect> CARBON_MONOXIDE_POISONING_WARNING = register("carbon_monoxide_poisoning_warning",
            () -> new MedicalConditionEffect(0x45bad1));
    public static final RegistryObject<MobEffect> RADIOACTIVE_WARNING = register("radioactive_warning",
            () -> new MedicalConditionEffect(0x00ff00));

    public static <T extends MobEffect> RegistryObject<T> register(String name, Supplier<T> supplier) {
        return EFFECTS.register(name, supplier);
    }

}
