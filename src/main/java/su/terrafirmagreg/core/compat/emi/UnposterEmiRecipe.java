package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.eerussianguy.beneath.Beneath;
import com.eerussianguy.beneath.common.blocks.BeneathBlockTags;
import com.eerussianguy.beneath.common.blocks.BeneathBlocks;
import com.eerussianguy.beneath.common.blocks.UnposterBlock;
import com.eerussianguy.beneath.common.items.BeneathItemTags;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import net.dries007.tfc.common.blocks.TFCBlockStateProperties;
import net.dries007.tfc.common.blocks.plant.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.registries.ForgeRegistries;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.block.DecorativePlantBlock;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Earth;
import su.terrafirmagreg.core.common.data.items.TFGItems;
import su.terrafirmagreg.core.common.recipe.UnposterRecipe;
import su.terrafirmagreg.core.compat.emi.widgets.CyclingWidget;
import su.terrafirmagreg.core.compat.emi.widgets.EmiBlockWidget;

public class UnposterEmiRecipe implements EmiRecipe {
    private final Block block;
    private final Item blockItem;

    public UnposterEmiRecipe(UnposterRecipe recipe) {
        this.block = recipe.getBlock();

        // Mushrooms blocks have separate items, so handle them specially
        if (block == TFGBlocks_Earth.FLY_AGARIC.get()) {
            blockItem = TFGItems.FLY_AGARIC.get();
        } else if (block.defaultBlockState().is(BeneathBlockTags.MUSHROOMS)) {
            blockItem = ForgeRegistries.ITEMS.getValue(Beneath.identifier(BuiltInRegistries.BLOCK.getKey(block).getPath().replace("mushroom", "food")));
        } else {
            blockItem = block.asItem();
        }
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
        return List.of(EmiStack.of(blockItem), EmiIngredient.of(BeneathItemTags.UNPOSTABLE));
    }

    // Disables the recipe tree since this isn't really a valid recipe.
    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of(EmiStack.of(blockItem));
    }

    @Override
    public int getDisplayWidth() {
        return 140;
    }

    @Override
    public int getDisplayHeight() {
        return 70;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // "Compostable" input
        widgets.addSlot(EmiIngredient.of(BeneathItemTags.UNPOSTABLE), 5, 5);
        // and the down arrow
        widgets.addDrawable(25, 12, 16, 16, (graphics, mouseX, mouseY, delta) -> AllGuiTextures.JEI_DOWN_ARROW.render(graphics, 0, 0));

        // draw the unposter block
        widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 7), 30, 40, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK));
        widgets.add(new EmiBlockWidget(BeneathBlocks.UNPOSTER.get().defaultBlockState().setValue(UnposterBlock.STAGE, 0), 100, 40, 150, 16, -25f, 15f, LightTexture.FULL_BLOCK));

        widgets.addFillingArrow(55, 30, 2000);

        // Renders item slots way off-screen so that you can use "R" on an item to view this recipe page.
        widgets.addSlot(EmiIngredient.of(this.getInputs()), 10000, 10000).recipeContext(this);
        widgets.addSlot(EmiIngredient.of(this.getOutputs()), 10000, 10000).recipeContext(this);
        widgets.addSlot(EmiStack.of(blockItem), 115, 5).catalyst(true).recipeContext(this);

        // If the block is a TFC plant block with a stage property, handle it differently
        BlockState bs = block.defaultBlockState();
        IntegerProperty stageProp = null;
        if (block instanceof PlantBlock plant) {
            stageProp = plant.getPlant().getStageProperty();
            // There's not a way to tell if a given plant actually uses the age property or not (most don't),
            // so just set it to a constant
            bs = bs.setValue(TFCBlockStateProperties.AGE_3, 3);
        }

        if (block instanceof TFCTallGrassBlock) {
            bs = bs.setValue(TFCBlockStateProperties.TALL_PLANT_PART, ITallPlant.Part.LOWER);
        } else if (block instanceof DecorativePlantBlock) {
            bs = bs.setValue(BlockStateProperties.FACING, Direction.SOUTH);
        } else if (block instanceof CreepingPlantBlock) {
            bs = bs.setValue(BlockStateProperties.DOWN, true);
        } else if (block instanceof EpiphytePlantBlock) {
            bs = bs.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        } else if (block instanceof DoublePlantBlock) {
            bs = bs.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER);
        }

        // Normal blocks
        if (stageProp == null) {
            renderPlantWidgets(bs, widgets, 0);

            if (block instanceof TFCTallGrassBlock) {
                bs = bs.setValue(TFCBlockStateProperties.TALL_PLANT_PART, ITallPlant.Part.UPPER);
                renderPlantWidgets(bs, widgets, -14);
            } else if (block instanceof DoublePlantBlock) {
                bs = bs.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
                renderPlantWidgets(bs, widgets, -14);
            }
        }
        // Plant blocks
        else {
            renderPlantWidgets(bs, widgets, stageProp, 0);

            if (block instanceof TFCTallGrassBlock) {
                bs = bs.setValue(TFCBlockStateProperties.TALL_PLANT_PART, ITallPlant.Part.UPPER);
                renderPlantWidgets(bs, widgets, stageProp, -14);
            }
        }
    }

    private void renderPlantWidgets(BlockState bs, WidgetHolder widgets, int offset) {
        // Input
        widgets.add(new EmiBlockWidget(bs, 15, 42 + offset, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));

        // Outputs
        widgets.add(new EmiBlockWidget(bs, 96, 33 + offset, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
        widgets.add(new EmiBlockWidget(bs, 114, 38 + offset, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
        widgets.add(new EmiBlockWidget(bs, 85, 42 + offset, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
        widgets.add(new EmiBlockWidget(bs, 104, 46 + offset, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
    }

    private void renderPlantWidgets(BlockState bs, WidgetHolder widgets, IntegerProperty stageProp, int offset) {
        var inputWidgets = new ArrayList<Widget>();
        var outputWidgets1 = new ArrayList<Widget>();
        var outputWidgets2 = new ArrayList<Widget>();
        var outputWidgets3 = new ArrayList<Widget>();
        var outputWidgets4 = new ArrayList<Widget>();

        for (int i : stageProp.getPossibleValues()) {
            bs = bs.setValue(stageProp, i);

            // Input
            inputWidgets.add(new EmiBlockWidget(bs, 15, 42 + offset, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));

            // Outputs
            outputWidgets1.add(new EmiBlockWidget(bs, 96, 33 + offset, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
            outputWidgets2.add(new EmiBlockWidget(bs, 114, 38 + offset, 100, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
            outputWidgets3.add(new EmiBlockWidget(bs, 85, 42 + offset, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
            outputWidgets4.add(new EmiBlockWidget(bs, 104, 46 + offset, 200, 16, -25f, 15f, LightTexture.FULL_BLOCK, true));
        }

        widgets.add(new CyclingWidget(new Bounds(15, 42 + offset, 140, 60), inputWidgets));
        widgets.add(new CyclingWidget(new Bounds(96, 33 + offset, 140, 60), outputWidgets1));
        widgets.add(new CyclingWidget(new Bounds(114, 38 + offset, 140, 60), outputWidgets2));
        widgets.add(new CyclingWidget(new Bounds(85, 42 + offset, 140, 60), outputWidgets3));
        widgets.add(new CyclingWidget(new Bounds(104, 46 + offset, 140, 60), outputWidgets4));
    }
}
