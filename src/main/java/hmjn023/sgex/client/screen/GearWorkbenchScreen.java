package hmjn023.sgex.client.screen;

import hmjn023.sgex.menu.GearWorkbenchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

public final class GearWorkbenchScreen extends AbstractContainerScreen<GearWorkbenchMenu> {
    private Button previous;
    private Button next;
    private Button extract;

    public GearWorkbenchScreen(GearWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 224;
        imageHeight = 220;
    }

    private static Component label(String key) {
        return Component.translatable("gui.sgex.workbench." + key);
    }

    private void send(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> send(GearWorkbenchMenu.PREVIOUS))
                .bounds(leftPos + 146, topPos + 3, 16, 15).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> send(GearWorkbenchMenu.NEXT))
                .bounds(leftPos + 200, topPos + 3, 16, 15).build());
        extract = addRenderableWidget(Button.builder(label("extract"), b -> send(GearWorkbenchMenu.EXTRACT))
                .bounds(leftPos + 146, topPos + 104, 70, 20).build());
    }

    private int rowAt(double x, double y) {
        if (x < 48 || x >= 216 || y < 21 || y >= 101) return -1;
        int row = ((int) y - 21) / 20;
        return menu.page() * GearWorkbenchMenu.ROWS + row < menu.entries().size() ? row : -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int row = rowAt(x - leftPos, y - topPos);
        if (button == 0 && row >= 0) {
            send(row);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public void render(GuiGraphics g, int x, int y, float partial) {
        previous.active = menu.page() > 0;
        next.active = menu.page() + 1 < menu.pages();
        extract.active = menu.canExtract();
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        int row = rowAt(x - leftPos, y - topPos);
        if (row >= 0) {
            var entry = menu.entries().get(menu.page() * GearWorkbenchMenu.ROWS + row);
            var lines = new java.util.ArrayList<>(getTooltipFromItem(minecraft, entry.icon()));
            lines.add(label(entry.kind().name().toLowerCase(Locale.ROOT)));
            if (!entry.lock().isEmpty()) lines.add(label(entry.lock()));
            g.renderComponentTooltip(font, lines, x, y);
        }
    }

    private void well(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xfff6f2e9);
        g.fill(x - 1, y - 1, x + 16, y + 16, 0xff383d42);
        g.fill(x, y, x + 16, y + 16, 0xff858789);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        g.fill(0, 0, imageWidth, imageHeight, 0xff14171b);
        g.fill(1, 1, 223, 219, 0xff787e82);
        g.fill(1, 1, 221, 217, 0xfff0ece4);
        g.fill(3, 3, 221, 217, 0xffc6c5c1);
        g.fill(8, 21, 44, 101, 0xff545b60);
        g.fill(9, 22, 43, 100, 0xff303941);
        well(g, 18, 31);
        well(g, 18, 75);
        g.fill(24, 53, 28, 63, 0xffebb267);
        for (int i = 0; i < 5; i++) g.fill(21 + i, 62 + i, 31 - i, 63 + i, 0xffebb267);
        g.fill(48, 21, 216, 101, 0xff22292e);
        for (int row = 0; row < 4; row++) {
            int index = menu.page() * GearWorkbenchMenu.ROWS + row;
            if (index >= menu.entries().size()) break;
            var e = menu.entries().get(index);
            int y = 21 + 20 * row;
            boolean hover = rowAt(mouseX - leftPos, mouseY - topPos) == row;
            boolean active = menu.selected() == index;
            g.fill(49, y + 1, 215, y + 20, active ? 0xff235d60 : hover ? 0xff495864 : 0xff353e45);
            if (active) g.fill(49, y + 1, 51, y + 20, 0xff78e2d4);
            g.renderItem(e.icon(), 53, y + 2);
            String detail = e.available() ? e.detail() : "×";
            int end = 211 - font.width(detail);
            g.drawString(font, font.plainSubstrByWidth(e.icon().getHoverName().getString(), end - 75), 73, y + 6,
                    e.available() ? 0xffffff : 0xffb6a0);
            g.drawString(font, detail, end, y + 6, 0xffcf88);
        }
        g.fill(8, 129, 216, 130, 0xff88898a);
        for (int i = 2; i < menu.slots.size(); i++) well(g, menu.slots.get(i).x, menu.slots.get(i).y);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, title, 9, 7, 0x30343a, false);
        g.drawCenteredString(font, (menu.page() + 1) + "/" + menu.pages(), 181, 7, 0xffffff);
        String key = "choose";
        if (menu.getSlot(1).hasItem()) key = "collect";
        else if (menu.failed()) key = "failed";
        else if (!menu.getSlot(0).hasItem()) key = "insert";
        else if (menu.entries().isEmpty()) key = "empty";
        else if (menu.selected() >= 0 && menu.selected() < menu.entries().size()) {
            var e = menu.entries().get(menu.selected());
            key = e.available() ? e.kind().name().toLowerCase(Locale.ROOT) : e.lock();
        }
        var lines = font.split(label(key), 134);
        for (int i = 0; i < Math.min(lines.size(), 2); i++) {
            g.drawString(font, lines.get(i), 9, (lines.size() == 1 ? 110 : 105) + 10 * i, 0x30343a, false);
        }
    }
}
