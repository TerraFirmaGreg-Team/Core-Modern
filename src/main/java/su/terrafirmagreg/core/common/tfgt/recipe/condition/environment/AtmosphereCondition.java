package su.terrafirmagreg.core.common.tfgt.recipe.condition.environment;

import java.util.Optional;

import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.gregtechceu.gtceu.api.recipe.gui.RecipeUIModifier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.drawable.GuiTextures;
import brachy.modularui.integration.recipeviewer.RecipeSlotRole;
import brachy.modularui.integration.recipeviewer.RecipeViewerSlotWidget;
import brachy.modularui.integration.recipeviewer.entry.fluid.FluidEntryList;
import brachy.modularui.integration.recipeviewer.entry.fluid.FluidStackList;
import brachy.modularui.integration.recipeviewer.entry.fluid.FluidTagList;
import brachy.modularui.widgets.layout.Flow;

import su.terrafirmagreg.core.common.data.TFGTags;
import su.terrafirmagreg.core.common.data.tfgt.TFGRecipeConditions;
import su.terrafirmagreg.core.common.environment.EnvironmentSystem;

/**
 * Recipe condition that requires the atmosphere to be in a fluid tag, be a specific fluid, or be vacuum.
 */
public class AtmosphereCondition extends RecipeCondition<AtmosphereCondition> {

    public static final Codec<AtmosphereCondition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TagKey.codec(ForgeRegistries.FLUIDS.getRegistryKey()).optionalFieldOf("fluid_tag")
                    .forGetter(cond -> Optional.ofNullable(cond.fluidTag)),
            ForgeRegistries.FLUIDS.getCodec().optionalFieldOf("fluid")
                    .forGetter(cond -> Optional.ofNullable(cond.fluid)))
            .apply(instance, (tag, fluid) -> new AtmosphereCondition(tag.orElse(null), fluid.orElse(null))));

    private final @Nullable TagKey<Fluid> fluidTag;
    private final @Nullable Fluid fluid;

    public AtmosphereCondition() {
        this(TFGTags.Fluids.BreathableAir);
    }

    public AtmosphereCondition(TagKey<Fluid> fluidTag) {
        this(fluidTag, null);
    }

    public AtmosphereCondition(Fluid fluid) {
        this(null, fluid);
    }

    private AtmosphereCondition(@Nullable TagKey<Fluid> fluidTag, @Nullable Fluid fluid) {
        this.fluidTag = fluidTag;
        this.fluid = fluid;
    }

    public static AtmosphereCondition breathable() {
        return new AtmosphereCondition(TFGTags.Fluids.BreathableAir);
    }

    public static AtmosphereCondition inert() {
        return new AtmosphereCondition(TFGTags.Fluids.InertAir);
    }

    public static AtmosphereCondition vacuum() {
        return new AtmosphereCondition(null, null);
    }

    public static AtmosphereCondition of(String name) {
        return name.startsWith("#") ? new AtmosphereCondition(fluidTag(name)) : new AtmosphereCondition(fluid(name));
    }

    public static AtmosphereCondition notAtmosphere(String atmosphere) {
        AtmosphereCondition condition = AtmosphereCondition.of(atmosphere);
        condition.isReverse = true;
        return condition;
    }

    public static TagKey<Fluid> fluidTag(String name) {
        String id = name.startsWith("#") ? name.substring(1) : name;
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            throw new IllegalArgumentException("Invalid fluid tag: " + name);
        }
        return TagKey.create(ForgeRegistries.FLUIDS.getRegistryKey(), location);
    }

    public static Fluid fluid(String name) {
        String id = name.startsWith("#") ? name.substring(1) : name;
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            throw new IllegalArgumentException("Invalid fluid: " + name);
        }
        Fluid fluid = ForgeRegistries.FLUIDS.getValue(location);
        if (fluid == null) {
            throw new IllegalArgumentException("Unknown fluid: " + name);
        }
        return fluid;
    }

    @Override
    public RecipeConditionType<AtmosphereCondition> getType() {
        return TFGRecipeConditions.ATMOSPHERE;
    }

    @Override
    public boolean isOr() {
        return true;
    }

    @Override
    public Component getTooltips() {
        if (fluidTag != null) {
            ResourceLocation id = fluidTag.location();
            String path = id.getPath().replace('/', '.');
            String suffix = "tfg".equals(id.getNamespace()) ? path : id.getNamespace().replace('/', '.') + "." + path;
            return Component.translatable("tfg.tooltip.recipe_condition.atmosphere." + suffix, "#" + id);
        }
        if (fluid != null) {
            return Component.translatable("tfg.tooltip.recipe_condition.atmosphere", new FluidStack(fluid, 1).getDisplayName());
        }
        return Component.translatable("tfg.tooltip.recipe_condition.atmosphere.vacuum");
    }

    @Override
    public boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        var machine = recipeLogic.getMachine();
        var level = machine.getLevel();
        if (!(level instanceof ServerLevel serverLevel))
            return false;

        BlockPos pos = machine.getBlockPos();
        // Check the machine position directly, walls are oxygenated too.
        Fluid atmosphere = EnvironmentSystem.getAtmosphere(serverLevel, pos);
        if (fluidTag != null)
            return atmosphere != null && atmosphere.is(fluidTag);
        if (fluid != null)
            return atmosphere == fluid;
        return atmosphere == null;
    }

    /**
     * like DimensionCondition. The slot is a catalyst so the gas shows these recipes as use.
     */

    @Override
    public RecipeUIModifier modifyUI() {
        FluidEntryList entries = displayEntries();
        if (entries == null)
            return super.modifyUI(); // vacuum: text only

        return (recipe, widget) -> {
            Flow row = Flow.row().coverChildrenHeight().widthRel(1f);
            row.child(Text.lang("tfg.tooltip.recipe_condition.atmosphere", "").asWidget());
            row.child(RecipeViewerSlotWidget.create(FluidStack.class)
                    .value(entries)
                    .marginLeft(2)
                    .recipeSlotRole(RecipeSlotRole.CATALYST)
                    .background(GuiTextures.SLOT_FLUID));
            widget.textComponents.child(row);
        };
    }

    private @Nullable FluidEntryList displayEntries() {
        if (fluidTag != null) {
            FluidTagList tags = new FluidTagList();
            tags.add(fluidTag, 1000, null);
            return tags;
        }
        if (fluid != null) {
            FluidStackList fluids = new FluidStackList();
            fluids.add(new FluidStack(fluid, 1000));
            return fluids;
        }
        return null;
    }

    @Override
    public AtmosphereCondition createTemplate() {
        return new AtmosphereCondition();
    }
}
