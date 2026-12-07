package hmjn023.sgex.client.screen;

import hmjn023.sgex.block.transmuter.FluidTransmuterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidTransmuterScreen extends AbstractContainerScreen<FluidTransmuterMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "sgex",
            "textures/gui/fluid_transmuter.png"
    );

    public FluidTransmuterScreen(FluidTransmuterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = 72;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        drawTank(graphics, 56, 18, 10, 48, menu.inputAmount());
        drawTank(graphics, 116, 18, 30, 48, menu.outputAmount());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        graphics.drawString(font, clipped(fluidName(menu.inputFluidId()), 76), 8, 20, 0x303030, false);
        graphics.drawString(font, menu.inputAmount() + " mB", 8, 31, 0x303030, false);
        String energyText = formatEnergy(menu.energyStored()) + "/" + formatEnergy(menu.energyCapacity()) + " FE";
        graphics.drawString(font, clipped(Component.literal(energyText), 76), 8, 44, 0x404040, false);
        graphics.drawString(font, clipped(Component.translatable(
                menu.isRunning() ? "gui.sgex.fluid_transmuter.active" : "gui.sgex.fluid_transmuter.idle"
        ), 76), 8, 57, menu.isRunning() ? 0x287A28 : 0x555555, false);
        Component outputAmount = Component.literal(menu.outputAmount() + " mB");
        int outputAmountX = 168 - font.width(outputAmount);
        int maxOutputNameWidth = Math.max(0, outputAmountX - 94 - 4);
        graphics.drawString(font, clipped(fluidName(menu.outputFluidId()), maxOutputNameWidth), 94, 70, 0x303030, false);
        graphics.drawString(font, outputAmount, outputAmountX, 70, 0x303030, false);
    }

    private static String formatEnergy(int value) {
        if (value >= 1_000_000) {
            return String.format("%.1fM", value / 1_000_000.0);
        }
        if (value >= 1_000) {
            return (value / 1_000) + "k";
        }
        return Integer.toString(value);
    }

    private Component clipped(Component text, int maxWidth) {
        if (maxWidth <= 0) {
            return Component.empty();
        }
        String raw = text.getString();
        if (font.width(raw) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisWidth = font.width(ellipsis);
        if (maxWidth <= ellipsisWidth) {
            return Component.literal(font.plainSubstrByWidth(raw, maxWidth));
        }
        return Component.literal(font.plainSubstrByWidth(raw, maxWidth - ellipsisWidth) + ellipsis);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            int relativeX = (int) mouseX - leftPos;
            int relativeY = (int) mouseY - topPos;
            int buttonId = tankButton(relativeX, relativeY);
            if (buttonId >= 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int tankButton(int x, int y) {
        if (x >= 50 && x <= 72 && y >= 15 && y <= 68) {
            return 0;
        }
        if (x >= 112 && x <= 150 && y >= 15 && y <= 68) {
            return 1;
        }
        return -1;
    }

    private Component fluidName(int fluidId) {
        if (fluidId < 0) {
            return Component.translatable("gui.sgex.fluid_transmuter.empty");
        }
        Fluid fluid = BuiltInRegistries.FLUID.byId(fluidId);
        if (fluid == Fluids.EMPTY) {
            return Component.translatable("gui.sgex.fluid_transmuter.empty");
        }
        return new FluidStack(fluid, 1).getHoverName();
    }

    private void drawTank(GuiGraphics graphics, int x, int y, int width, int height, int amount) {
        int filledHeight = Math.min(height, Math.max(0, amount * height / 16_000));
        if (filledHeight > 0) {
            int color = 0xAA39A7D5;
            graphics.fill(
                    leftPos + x,
                    topPos + y + height - filledHeight,
                    leftPos + x + width,
                    topPos + y + height,
                    color
            );
        }
    }
}
