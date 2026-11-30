package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.eerussianguy.beneath.common.blocks.BeneathBlocks;
import com.eerussianguy.beneath.common.blocks.UnposterBlock;
import com.eerussianguy.beneath.common.items.BeneathItemTags;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import net.dries007.tfc.common.blocks.plant.PlantBlock;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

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

    // Disables the recipe tree since this isn't really a valid recipe.
    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public List<EmiStack> getOutputs() {
        // Add the tag as outputs too so "R" works.
        EmiIngredient outputTag = EmiIngredient.of(BeneathItemTags.UNPOSTABLE);
        List<EmiStack> outputs = new ArrayList<>();
        outputs.add(EmiStack.of(block));
        outputs.addAll(outputTag.getEmiStacks());
        return outputs;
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
        widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 7), 30, 30, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK));

        // Input block that will be duped
        widgets.addSlot(EmiStack.of(block), 13, 35).drawBack(false);

        // Renders the output way off-screen so that you can use "R" on an item to view this recipe page.
        widgets.addSlot(EmiIngredient.of(this.getOutputs()), 10000, 10000).recipeContext(this);

        widgets.addFillingArrow(55, 30, 2000);

        if (block instanceof PlantBlock plant) {
            final var stageProp = plant.getPlant().getStageProperty();
            BlockState bs = block.defaultBlockState();
            if (stageProp != null) {
                bs = bs.setValue(stageProp, 1);
            }

            widgets.add(new EmiBlockWidget(bs, 96, 23, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
            widgets.add(new EmiBlockWidget(bs, 114, 28, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
            widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 0), 100, 30, 150, 16, -25f, 15f, LightTexture.FULL_BLOCK));
            widgets.add(new EmiBlockWidget(bs, 85, 31, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
            widgets.add(new EmiBlockWidget(bs, 104, 36, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
        } else {
            widgets.addSlot(EmiStack.of(block), 87, 25).drawBack(false).recipeContext(this);
            widgets.addSlot(EmiStack.of(block), 117, 25).drawBack(false).recipeContext(this);
            widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 0), 100, 30));
            widgets.addSlot(EmiStack.of(block), 83, 35).drawBack(false).recipeContext(this);
            widgets.addSlot(EmiStack.of(block), 113, 35).drawBack(false).recipeContext(this);
        }
    }
}
