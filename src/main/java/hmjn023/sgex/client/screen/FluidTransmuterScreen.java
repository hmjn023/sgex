package hmjn023.sgex.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import hmjn023.sgex.block.transmuter.FluidTransmuterMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public class FluidTransmuterScreen extends AbstractContainerScreen<FluidTransmuterMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "sgex",
            "textures/gui/fluid_transmuter.png"
    );
    private static final int TANK_CAPACITY = 16_000;

    public FluidTransmuterScreen(FluidTransmuterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = 72;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        drawTank(graphics, 56, 18, 10, 48, menu.inputFluidId(), menu.inputAmount());
        drawTank(graphics, 116, 18, 30, 48, menu.outputFluidId(), menu.outputAmount());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        int tank = tankButton(relX, relY);
        if (tank == 0) {
            renderTankTooltip(graphics, mouseX, mouseY, menu.inputFluidId(), menu.inputAmount());
        } else if (tank == 1) {
            renderTankTooltip(graphics, mouseX, mouseY, menu.outputFluidId(), menu.outputAmount());
        }
    }

    private void renderTankTooltip(GuiGraphics graphics, int mouseX, int mouseY, int fluidId, int amount) {
        List<Component> lines = List.of(
                fluidName(fluidId),
                Component.literal(amount + " / " + TANK_CAPACITY + " mB").withStyle(ChatFormatting.GRAY)
        );
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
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

    private void drawTank(GuiGraphics graphics, int x, int y, int width, int height, int fluidId, int amount) {
        int filledHeight = Math.min(height, Math.max(0, amount * height / TANK_CAPACITY));
        if (filledHeight <= 0) {
            return;
        }
        int drawX = leftPos + x;
        int drawY = topPos + y + height - filledHeight;
        Fluid fluid = fluidId >= 0 ? BuiltInRegistries.FLUID.byId(fluidId) : Fluids.EMPTY;
        if (fluid != Fluids.EMPTY) {
            IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid);
            ResourceLocation stillTex = ext.getStillTexture();
            if (stillTex != null) {
                TextureAtlasSprite sprite = Minecraft.getInstance()
                        .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                        .apply(stillTex);
                int tint = ext.getTintColor();
                float a = ((tint >>> 24) & 0xFF) / 255.0F;
                if (a <= 0.0F) {
                    a = 1.0F;
                }
                float r = ((tint >>> 16) & 0xFF) / 255.0F;
                float g = ((tint >>> 8) & 0xFF) / 255.0F;
                float b = (tint & 0xFF) / 255.0F;
                RenderSystem.setShaderColor(r, g, b, a);
                int tileSize = 16;
                for (int ty = 0; ty < filledHeight; ty += tileSize) {
                    int sliceH = Math.min(tileSize, filledHeight - ty);
                    for (int tx = 0; tx < width; tx += tileSize) {
                        int sliceW = Math.min(tileSize, width - tx);
                        graphics.blit(drawX + tx, drawY + ty, 0, sliceW, sliceH, sprite);
                    }
                }
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                return;
            }
        }
        graphics.fill(drawX, drawY, drawX + width, drawY + filledHeight, 0xAA39A7D5);
    }
}
