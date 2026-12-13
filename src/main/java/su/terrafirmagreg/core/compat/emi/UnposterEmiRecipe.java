package su.terrafirmagreg.core.compat.emi;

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
import net.dries007.tfc.util.calendar.Calendars;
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
import dev.emi.emi.api.widget.WidgetHolder;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.block.DecorativePlantBlock;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Earth;
import su.terrafirmagreg.core.common.data.items.TFGItems;
import su.terrafirmagreg.core.common.recipe.UnposterRecipe;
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
            if (stageProp != null) {
                bs = bs.setValue(stageProp, plant.getPlant().stageFor(Calendars.SERVER.getCalendarMonthOfYear()));
            }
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
        renderPlantWidgets(bs, widgets, 0);

        if (block instanceof TFCTallGrassBlock) {
            bs = bs.setValue(TFCBlockStateProperties.TALL_PLANT_PART, ITallPlant.Part.UPPER);
            renderPlantWidgets(bs, widgets, -14);
        } else if (block instanceof DoublePlantBlock) {
            bs = bs.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
            renderPlantWidgets(bs, widgets, -14);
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
}
