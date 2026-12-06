package su.terrafirmagreg.core.compat.emi;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.eerussianguy.firmalife.common.blocks.FLBlocks;
import com.eerussianguy.firmalife.common.blocks.OvenBottomBlock;
import com.eerussianguy.firmalife.common.blocks.OvenType;

import net.dries007.tfc.config.TFCConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.*;
import lombok.Getter;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.common.block.appliances.CeramicPotBlock;
import su.terrafirmagreg.core.common.block.appliances.GasBurnerBlock;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;
import su.terrafirmagreg.core.common.recipe.CeramicPotRecipe;
import su.terrafirmagreg.core.common.recipe.attachment.*;
import su.terrafirmagreg.core.compat.emi.widgets.CyclingWidget;
import su.terrafirmagreg.core.compat.emi.widgets.EmiBlockWidget;
import su.terrafirmagreg.core.utils.TFGHelpers;

@SuppressWarnings("UnnecessaryLocalVariable")
public class CeramicPotEmiRecipe implements EmiRecipe {

    private static final ResourceLocation PB = ResourceLocation.fromNamespaceAndPath(TFGCore.MOD_ID, "textures/gui/emi/copper_pot_progress_bar.png");
    private static final ResourceLocation POT = ResourceLocation.fromNamespaceAndPath(TFGCore.MOD_ID, "textures/gui/emi/ceramic_pot_emi.png");

    private static final int WIDTH = 214;
    private static final int HEIGHT = 122;
    private static final int SLOT_SIZE = 18;

    private static final int PB_SIZE = 32;
    private static final int POT_X = 0;
    private static final int POT_Y = 0;
    private static final int ATTACHMENT_X = POT_X + 158;
    private static final int ATTACHMENT_Y = 10;

    private static final EmiTexture PB_BACKGROUND = new EmiTexture(
            PB,
            0, 0,
            PB_SIZE, PB_SIZE,
            PB_SIZE, PB_SIZE,
            PB_SIZE * 2,
            PB_SIZE);
    private static final EmiTexture PB_FOREGROUND = new EmiTexture(
            PB,
            PB_SIZE, 0,
            PB_SIZE, PB_SIZE,
            PB_SIZE, PB_SIZE,
            PB_SIZE * 2, PB_SIZE);
    private static final EmiTexture POT_UNDERLAY = new EmiTexture(
            POT,
            0, 0,
            WIDTH, HEIGHT,
            WIDTH, HEIGHT,
            WIDTH, HEIGHT);

    @Getter
    private final CeramicPotRecipe recipe;
    private final List<EmiIngredient> itemInputs;
    private final List<EmiIngredient> inputs;
    private final List<EmiIngredient> catalysts;
    private final List<EmiStack> outputs;

    public CeramicPotEmiRecipe(CeramicPotRecipe recipe) {
        this.recipe = recipe;

        this.itemInputs = new ArrayList<>();
        // Item ingredients
        for (Ingredient ing : recipe.getItemIngredients()) {
            if (ing.isEmpty()) {
                continue;
            }
            EmiIngredient emiIng = EmiIngredient.of(ing);
            if (emiIng.isEmpty()) {
                continue;
            }
            boolean merged = false;
            for (EmiIngredient existing : this.itemInputs) {
                if (EmiIngredient.areEqual(existing, emiIng)) {
                    existing.setAmount(existing.getAmount() + emiIng.getAmount());
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                this.itemInputs.add(emiIng.copy());
            }
        }

        this.inputs = new ArrayList<>(this.itemInputs);
        // Fluid ingredients
        for (var fsi : recipe.getFluidIngredients()) {
            var fluidStacks = fsi.ingredient().fluids().stream()
                    .map(fluid -> (EmiIngredient) EmiStack.of(fluid, fsi.amount()))
                    .toList();
            if (!fluidStacks.isEmpty()) {
                this.inputs.add(EmiIngredient.of(fluidStacks));
            }
        }
        // Catalyst
        if (!recipe.getCatalyst().ingredient().isEmpty()) {
            this.inputs.add(EmiIngredient.of(recipe.getCatalyst().ingredient(), recipe.getCatalyst().count()).setChance(recipe.getCatalystChance()));
        }
        // Tool
        if (!recipe.getTool().isEmpty()) {
            this.inputs.add(EmiIngredient.of(recipe.getTool()));
        }

        // Heaters
        this.catalysts = new ArrayList<>();
        if (recipe.getMinTemp() > 0) {
            this.catalysts.add(TFGEmiPlugin.heatSources());
        }

        this.outputs = new ArrayList<>();
        // Item outputs
        for (var provider : recipe.getItemOutputs()) {
            ItemStack stack = provider.getEmptyStack();
            if (!stack.isEmpty()) {
                this.outputs.add(EmiStack.of(stack));
            }
        }
        // Fluid outputs
        for (FluidStack fs : recipe.getFluidOutputs()) {
            if (!fs.isEmpty()) {
                this.outputs.add(EmiStack.of(fs.getFluid(), fs.getTag(), fs.getAmount()));
            }
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return TFGEmiPlugin.CERAMIC_POT;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return recipe.getId();
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return catalysts;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return HEIGHT;
    }

    @Override
    public void addWidgets(WidgetHolder holder) {

        holder.addTexture(POT_UNDERLAY, POT_X, POT_Y);

        // Render Item Inputs
        int inputItemX = POT_X + 15;
        int inputItemY = POT_Y + 16;
        int inputIdx = 0;
        for (EmiIngredient ing : this.itemInputs) {
            int col = inputIdx % 2;
            int row = inputIdx / 2;
            holder.addSlot(ing, inputItemX + col * SLOT_SIZE, inputItemY + row * SLOT_SIZE).drawBack(false);
            inputIdx++;
        }

        // Render Fluid Inputs
        int inputFluidX = inputItemX + (SLOT_SIZE * 2) + 2;
        int inputFluidY = inputItemY + 8;
        int fluidInIdx = 0;
        for (var fsi : recipe.getFluidIngredients()) {
            var fluidStacks = fsi.ingredient().fluids().stream()
                    .map(fluid -> (EmiIngredient) EmiStack.of(fluid, fsi.amount()))
                    .toList();
            if (!fluidStacks.isEmpty()) {
                holder.addSlot(EmiIngredient.of(fluidStacks), inputFluidX, inputFluidY + fluidInIdx * SLOT_SIZE).drawBack(false);
                fluidInIdx++;
            }
        }

        // Render Copper Pot Block
        float temp = recipe.getMinTemp();

        int renderZ = 201;
        int renderScale = 23;
        float renderRotX = -15.5F;
        float renderRotY = 22.5F + 180;
        int attachmentY = ATTACHMENT_Y;

        if (temp <= 0) {
            attachmentY += 21;
        }

        EmiBlockWidget staticPot = new EmiBlockWidget(
                TFGBlocks.CERAMIC_POT.getDefaultState(),
                ATTACHMENT_X + 7, attachmentY + SLOT_SIZE, renderZ, renderScale, renderRotX, renderRotY);
        TFGEmiPlugin.createBlankItemWidget(holder, EmiIngredient.of(Ingredient.of(TFGBlocks.CERAMIC_POT.asItem())), ATTACHMENT_X, attachmentY + SLOT_SIZE);

        // Heat Sources
        int heatSourceX = ATTACHMENT_X + 7;
        int heatSourceY = attachmentY + 41;
        int heatSourceZ = renderZ - 20;
        if (temp > 0) {
            Bounds widgetBounds = new Bounds(heatSourceX, heatSourceY, WIDTH, HEIGHT);

            EmiBlockWidget firepitPot = new EmiBlockWidget(
                    TFGBlocks.CERAMIC_POT.get().defaultBlockState().setValue(CeramicPotBlock.FIREPIT, true).setValue(CeramicPotBlock.LIT, true),
                    heatSourceX, heatSourceY, heatSourceZ, renderScale, renderRotX, renderRotY);

            CyclingWidget heatCycle = new CyclingWidget(
                    widgetBounds,
                    new EmiBlockWidget(
                            TFGBlocks.FIRE_BOX.get().defaultBlockState().setValue(GasBurnerBlock.HEAT, 3).setValue(GasBurnerBlock.LIT, true),
                            heatSourceX, heatSourceY, heatSourceZ, renderScale, renderRotX, renderRotY),
                    new EmiBlockWidget(
                            TFGBlocks.GAS_BURNER.get().defaultBlockState().setValue(GasBurnerBlock.HEAT, 3).setValue(GasBurnerBlock.LIT, true),
                            heatSourceX, heatSourceY, heatSourceZ, renderScale, renderRotX, renderRotY),
                    firepitPot,
                    new EmiBlockWidget(
                            FLBlocks.CURED_OVEN_BOTTOM.get(OvenType.BRICK).get().defaultBlockState().setValue(OvenBottomBlock.LOGS, 3).setValue(OvenBottomBlock.LIT, true),
                            heatSourceX, heatSourceY, heatSourceZ, renderScale, renderRotX, renderRotY));

            holder.add(new Widget() {
                @Override
                public Bounds getBounds() {
                    return staticPot.getBounds();
                }

                @Override
                public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
                    if (heatCycle.getActiveWidget() != firepitPot) {
                        staticPot.render(guiGraphics, mouseX, mouseY, delta);
                    }
                }
            });

            holder.add(heatCycle);

            holder.add(new SlotWidget(TFGEmiPlugin.heatSources(), heatSourceX, heatSourceY) {
                @Override
                public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
                }
            }).drawBack(false).catalyst(true);
        } else {
            holder.add(staticPot);
        }

        // Render Catalyst slot
        int catalystX = inputFluidX + SLOT_SIZE + 12;
        int catalystY = inputFluidY + SLOT_SIZE + 3;
        if (!recipe.getCatalyst().ingredient().isEmpty()) {
            holder.addSlot(EmiIngredient.of(recipe.getCatalyst().ingredient(), recipe.getCatalyst().count()).setChance(recipe.getCatalystChance()), catalystX, catalystY);
        }

        // Render Tool slot
        int toolX = catalystX;
        int toolY = catalystY + SLOT_SIZE;
        if (!recipe.getTool().isEmpty()) {
            holder.addSlot(EmiIngredient.of(recipe.getTool()), toolX, toolY);
        }

        // Progress Bar
        int pbX = catalystX - 4;
        int pbY = catalystY - 11;

        float seconds = (float) recipe.getDuration() / 20.0f;
        holder.addTexture(PB_BACKGROUND, pbX, pbY);
        if (seconds <= 0) {
            holder.addTexture(PB_FOREGROUND, pbX, pbY);
        } else {
            holder.addAnimatedTexture(PB_FOREGROUND, pbX, pbY, (int) (seconds * 1000), true, false, false);
        }

        // Output Items
        int outputItemX = catalystX + 28;
        int outputItemY = catalystY - 27;

        int outIdx = 0;
        for (var provider : recipe.getItemOutputs()) {
            ItemStack stack = provider.getEmptyStack();
            if (!stack.isEmpty()) {
                int col = outIdx % 3;
                int row = outIdx / 3;
                holder.addSlot(EmiStack.of(stack), outputItemX + col * SLOT_SIZE, outputItemY + row * SLOT_SIZE).recipeContext(this);
                outIdx++;
            }
        }

        // Output Fluids
        int outputFluidX = outputItemX;
        int outputFluidY = outputItemY + SLOT_SIZE + 4;

        int fluidOutIdx = 0;
        for (FluidStack fs : recipe.getFluidOutputs()) {
            if (!fs.isEmpty()) {
                holder.addSlot(EmiStack.of(fs.getFluid(), fs.getTag(), fs.getAmount()), outputFluidX + fluidOutIdx * SLOT_SIZE, outputFluidY).recipeContext(this);
                fluidOutIdx++;
            }
        }

        // Text
        int textY = ATTACHMENT_Y + SLOT_SIZE + 73;

        MutableComponent formattedTemp = TFCConfig.CLIENT.heatTooltipStyle.get().formatColored(temp);
        if (formattedTemp == null) {
            formattedTemp = TFCConfig.CLIENT.heatTooltipStyle.get().formatRange(temp);
        }
        Component timeText = TFGHelpers.formatTime(recipe.getDuration());
        holder.add(new TextWidget(timeText.getVisualOrderText(), inputItemX + (SLOT_SIZE * 2) - TFGEmiPlugin.centeredTextOffset(timeText), textY, 0xFFFFFF, true));
        if (temp > 0) {
            Component tempText = Component.literal("\uD83D\uDD25 ").append(formattedTemp != null ? formattedTemp : Component.empty());
            holder.add(new TextWidget(tempText.getVisualOrderText(), heatSourceX - TFGEmiPlugin.centeredTextOffset(tempText), textY, 0xFFFFFF, true));
        }
    }
}
