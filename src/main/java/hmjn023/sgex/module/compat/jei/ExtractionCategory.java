package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.util.GearExtraction;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

final class ExtractionCategory implements IRecipeCategory<ExtractionCategory.Example> {
    record Example(ResourceLocation id, GearExtraction.Kind kind, ItemStack input, ItemStack kept,
                   ItemStack recovered) {}

    static final RecipeType<Example> TYPE = RecipeType.create("sgex", "gear_workbench", Example.class);
    private final IDrawable icon;
    private final IDrawable arrow;

    ExtractionCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemLike(SGEXBlocks.GEAR_WORKBENCH.get());
        arrow = gui.createAnimatedRecipeArrow(40);
    }

    @Override
    public RecipeType<Example> getRecipeType() {
        return TYPE;
    }

    @Override
    public ResourceLocation getRegistryName(Example example) {
        return example.id();
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.sgex.extraction.title");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 158;
    }

    @Override
    public int getHeight() {
        return 72;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Example example, IFocusGroup focuses) {
        builder.addInputSlot(14, 27).addItemStack(example.input()).setStandardSlotBackground();
        builder.addOutputSlot(72, 27).addItemStack(example.kept()).setStandardSlotBackground();
        builder.addOutputSlot(128, 27).addItemStack(example.recovered()).setOutputSlotBackground();
    }

    @Override
    public void draw(Example example, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        var kind = Component.translatable("gui.sgex.workbench." + example.kind().name().toLowerCase(Locale.ROOT));
        graphics.drawString(font, kind, 2, 2, 0x343434, false);
        var name = example.recovered().getHoverName().getString();
        if (font.width(name) > getWidth() - 4) name = font.plainSubstrByWidth(name, getWidth() - 12) + "…";
        graphics.drawString(font, name, 2, 12, 0x24534f, false);
        arrow.draw(graphics, 39, 26);
        graphics.drawString(font, "+", 105, 31, 0x343434, false);
        label(graphics, "input", 22);
        label(graphics, "kept", 80);
        label(graphics, "recovered", 136);
        var hint = Component.translatable("jei.sgex.extraction.hint");
        graphics.drawString(font, hint, (getWidth() - font.width(hint)) / 2, 61, 0x24534f, false);
    }

    private static void label(GuiGraphics graphics, String key, int center) {
        var font = Minecraft.getInstance().font;
        var text = Component.translatable("jei.sgex.extraction." + key);
        graphics.drawString(font, text, center - font.width(text) / 2, 48, 0x343434, false);
    }
}
