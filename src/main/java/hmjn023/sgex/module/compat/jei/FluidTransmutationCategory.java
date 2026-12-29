package hmjn023.sgex.module.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.SGEXBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public final class FluidTransmutationCategory implements IRecipeCategory<JEIModule.FluidTransmutationRecipe> {
    public static final RecipeType<JEIModule.FluidTransmutationRecipe> RECIPE_TYPE = RecipeType.create(
            SGEX.MODID,
            "fluid_transmutation",
            JEIModule.FluidTransmutationRecipe.class
    );

    private static final int WIDTH = 136;
    private static final int HEIGHT = 56;
    private static final int FLUID_TANK_CAPACITY = 1000;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableAnimated arrow;

    public FluidTransmutationCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(SGEXBlocks.FLUID_TRANSMUTER.get());
        this.arrow = guiHelper.createAnimatedRecipeArrow(40);
    }

    @Override
    public RecipeType<JEIModule.FluidTransmutationRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.sgex.fluid_transmuter.title");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, JEIModule.FluidTransmutationRecipe recipe, IFocusGroup focuses) {
        Fluid input = BuiltInRegistries.FLUID.get(recipe.inputFluid());
        Fluid output = BuiltInRegistries.FLUID.get(recipe.outputFluid());
        long displayCapacity = Math.max(FLUID_TANK_CAPACITY, recipe.amount());

        if (input != Fluids.EMPTY) {
            builder.addInputSlot(16, 10)
                    .addFluidStack(input, recipe.amount())
                    .setFluidRenderer(displayCapacity, false, 16, 32)
                    .setStandardSlotBackground();
        }
        if (output != Fluids.EMPTY) {
            builder.addOutputSlot(104, 10)
                    .addFluidStack(output, recipe.amount())
                    .setFluidRenderer(displayCapacity, false, 16, 32)
                    .setOutputSlotBackground();
        }
    }

    @Override
    public void draw(
            JEIModule.FluidTransmutationRecipe recipe,
            IRecipeSlotsView recipeSlotsView,
            GuiGraphics graphics,
            double mouseX,
            double mouseY
    ) {
        arrow.draw(graphics, 57, 18);
        Font font = Minecraft.getInstance().font;
        Component energyText = Component.translatable("jei.sgex.fluid_transmuter.energy_or_fuel", recipe.energyCost());
        int textX = (WIDTH - font.width(energyText)) / 2;
        graphics.drawString(font, energyText, textX, 45, 0x404040, false);
    }
}
