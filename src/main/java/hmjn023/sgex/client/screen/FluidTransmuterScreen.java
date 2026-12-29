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
    private static final ResourceLocation ALLOYER =
            ResourceLocation.fromNamespaceAndPath("tconstruct", "textures/gui/alloyer.png");
    private static final ResourceLocation CHEST =
            ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int TANK_CAPACITY = 16_000;
    public static final int INPUT_TANK_X = 56;
    public static final int INPUT_TANK_Y = 18;
    public static final int INPUT_TANK_WIDTH = 10;
    public static final int INPUT_TANK_HEIGHT = 48;
    public static final int OUTPUT_TANK_X = 116;
    public static final int OUTPUT_TANK_Y = 18;
    public static final int OUTPUT_TANK_WIDTH = 30;
    public static final int OUTPUT_TANK_HEIGHT = 48;
    private static final String[] NEIGHBOR_LABELS = {"F", "U", "N", "S", "W", "E"};
    private static final String[] NEIGHBOR_TOOLTIPS = {
            "Fuel tank below", "Tank above", "North tank", "South tank", "West tank", "East tank"
    };

    public FluidTransmuterScreen(FluidTransmuterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = 72;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        var resources = Minecraft.getInstance().getResourceManager();
        boolean hasBackground = resources.getResource(BACKGROUND).isPresent();
        if (hasBackground || resources.getResource(ALLOYER).isPresent()) {
            ResourceLocation texture = hasBackground ? BACKGROUND : ALLOYER;
            graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        } else {
            // The bottom 96 pixels of the vanilla chest contain the inventory and hotbar.
            graphics.blit(CHEST, leftPos, topPos, 0, 0, imageWidth, 17);
            graphics.blit(CHEST, leftPos, topPos + 70, 0, 126, imageWidth, 96);
            for (int y = 17; y < 70; y += 8) {
                graphics.blit(CHEST, leftPos, topPos + y, 0, 6, imageWidth, Math.min(8, 70 - y));
            }
            graphics.fill(leftPos + 55, topPos + 17, leftPos + 67, topPos + 67, 0xFF555555);
            graphics.fill(leftPos + 115, topPos + 17, leftPos + 147, topPos + 67, 0xFF555555);
        }
        drawTank(graphics, INPUT_TANK_X, INPUT_TANK_Y, INPUT_TANK_WIDTH, INPUT_TANK_HEIGHT,
                menu.inputFluidId(), menu.inputAmount(), TANK_CAPACITY);
        drawTank(graphics, OUTPUT_TANK_X, OUTPUT_TANK_Y, OUTPUT_TANK_WIDTH, OUTPUT_TANK_HEIGHT,
                menu.outputFluidId(), menu.outputAmount(), TANK_CAPACITY);
        for (int i = 0; i < NEIGHBOR_LABELS.length; i++) {
            int x = leftPos + 75 + (i % 2) * 17;
            int y = topPos + 18 + (i / 2) * 16;
            graphics.fill(x, y, x + 15, y + 14, 0xFF555555);
            graphics.fill(x + 1, y + 1, x + 14, y + 13, 0xFFBEBEBE);
            drawTank(graphics, 76 + (i % 2) * 17, 19 + (i / 2) * 16, 13, 12,
                    menu.neighborFluidId(i), menu.neighborAmount(i), menu.neighborCapacity(i));
            graphics.drawString(font, NEIGHBOR_LABELS[i], x + 4, y + 3, 0xFFFFFF, true);
        }
        // The slot exposes a solid-fuel inventory on the block below, when present.
        graphics.fill(leftPos + 151, topPos + 47, leftPos + 169, topPos + 65, 0xFF555555);
        graphics.fill(leftPos + 152, topPos + 48, leftPos + 168, topPos + 64, 0xFF8B8B8B);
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
        } else if (tank >= 2) {
            int index = tank - 2;
            List<Component> lines = new java.util.ArrayList<>();
            lines.add(Component.literal(NEIGHBOR_TOOLTIPS[index]));
            if (menu.neighborCapacity(index) > 0) {
                lines.add(fluidName(menu.neighborFluidId(index)));
                lines.add(Component.literal(menu.neighborAmount(index) + " / " + menu.neighborCapacity(index) + " mB")
                        .withStyle(ChatFormatting.GRAY));
            }
            if (index == 0 && menu.fuelCycles() > 0) {
                lines.add(Component.literal(menu.fuelCycles() + " cycles, " + menu.fuelTemperature() + " °C, "
                        + menu.fuelRate() + " rate").withStyle(ChatFormatting.GRAY));
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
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
        graphics.drawString(font, clipped(fluidName(menu.inputFluidId()), 46), 8, 20, 0x303030, false);
        graphics.drawString(font, clipped(Component.literal(menu.inputAmount() + " mB"), 46), 8, 31, 0x303030, false);
        String energyText = formatEnergy(menu.energyStored()) + "/" + formatEnergy(menu.energyCapacity()) + " FE";
        graphics.drawString(font, clipped(Component.literal(energyText), 80), 8, 70, 0x404040, false);
        graphics.drawString(font, clipped(Component.translatable(
                menu.isRunning() ? "gui.sgex.fluid_transmuter.running_short" : "gui.sgex.fluid_transmuter.idle_short"
        ), 46), 8, 49, menu.isRunning() ? 0x287A28 : 0x555555, false);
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
        for (int i = 0; i < NEIGHBOR_LABELS.length; i++) {
            int left = 75 + (i % 2) * 17;
            int top = 18 + (i / 2) * 16;
            if (x >= left && x < left + 15 && y >= top && y < top + 14) {
                return i + 2;
            }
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

    private void drawTank(GuiGraphics graphics, int x, int y, int width, int height,
            int fluidId, int amount, int capacity) {
        int filledHeight = capacity <= 0 ? 0
                : (int) Math.min(height, Math.max(0L, (long) amount * height / capacity));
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
