package su.terrafirmagreg.core.compat.emi;

import java.util.List;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import com.eerussianguy.beneath.common.blocks.BeneathBlocks;
import com.eerussianguy.beneath.common.blocks.UnposterBlock;
import com.eerussianguy.beneath.common.items.BeneathItemTags;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import net.dries007.tfc.common.blocks.plant.PlantBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.compat.emi.widgets.EmiBlockWidget;

public class UnposterRecipe implements EmiRecipe {
    private final Block block;

    public UnposterRecipe(Block block) {
        this.block = block;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return TFGEmiPlugin.UNPOSTABLE;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        var resLoc = BuiltInRegistries.BLOCK.getKey(block);
        return TFGCore.id("/unposter_emi/" + resLoc.getNamespace() + "/" + resLoc.getPath());
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return List.of(EmiStack.of(block), EmiIngredient.of(BeneathItemTags.UNPOSTABLE));
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of(EmiStack.of(block));
    }

    @Override
    public int getDisplayWidth() {
        return 140;
    }

    @Override
    public int getDisplayHeight() {
        return 60;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // "Compostable" input
        widgets.addSlot(EmiIngredient.of(BeneathItemTags.UNPOSTABLE), 5, 5);
        // and the down arrow
        widgets.addDrawable(25, 10, 16, 16, (graphics, mouseX, mouseY, delta) -> AllGuiTextures.JEI_DOWN_ARROW.render(graphics, 0, 0));

        // draw the unposter block
        widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 7), 30, 30));

        // Input block that will be duped
        widgets.addSlot(EmiStack.of(block), 13, 35).drawBack(false).recipeContext(this);

        widgets.addFillingArrow(55, 30, 2000);

        if (block instanceof PlantBlock plant) {
            final var stageProp = plant.getPlant().getStageProperty();
			BlockState bs = block.defaultBlockState();
			if (stageProp != null) {
				bs = bs.setValue(stageProp, 1);
			}

            widgets.add(new EmiBlockWidget(bs, 88, 25, 100, 16, -25f, 45f, LightTexture.FULL_SKY));
            widgets.add(new EmiBlockWidget(bs, 112, 25, 100, 16, -25f, 45f, LightTexture.FULL_BRIGHT));
            widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 0), 100, 30, 150));
            widgets.add(new EmiBlockWidget(bs, 88, 35, 200, 16, -25f, 45f, LightTexture.FULL_BLOCK));
            widgets.add(new EmiBlockWidget(bs, 112, 35, 200, 16, -25f, 45f, LightTexture.FULL_BRIGHT));
        } else {
            widgets.addSlot(EmiStack.of(block), 87, 25).drawBack(false).recipeContext(this);
            widgets.addSlot(EmiStack.of(block), 117, 25).drawBack(false).recipeContext(this);
            widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 0), 100, 30));
            widgets.addSlot(EmiStack.of(block), 83, 35).drawBack(false).recipeContext(this);
            widgets.addSlot(EmiStack.of(block), 113, 35).drawBack(false).recipeContext(this);
        }
    }
}
