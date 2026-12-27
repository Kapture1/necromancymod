package com.necromancy.client;

import com.necromancy.MinionMode;
import com.necromancy.menu.MinionMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class MinionScreen extends AbstractContainerScreen<MinionMenu> {
    private final Button[] modes = new Button[MinionMode.values().length];

    public MinionScreen(MinionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 204;
        inventoryLabelY = 111;
    }

    @Override
    protected void init() {
        super.init();
        for (MinionMode mode : MinionMode.values()) {
            modes[mode.ordinal()] = addRenderableWidget(Button.builder(Component.translatable(mode.key()),
                            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mode.ordinal()))
                    .bounds(leftPos + 8 + mode.ordinal() * 54, topPos + 92, 52, 16)
                    .build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // o botao do modo atual fica apagado
        for (int i = 0; i < modes.length; i++) modes[i].active = menu.data(6) != i;
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
            graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        line(graphics, 0, "gui.necromancy.health", number(menu.data(0) / 10.0) + " / " + number(menu.data(1) / 10.0));
        line(graphics, 1, "gui.necromancy.damage", number(menu.data(2) / 10.0));
        line(graphics, 2, "gui.necromancy.armor", number(menu.data(3) / 10.0));
        line(graphics, 3, "gui.necromancy.toughness", number(menu.data(4) / 10.0));
        line(graphics, 4, "gui.necromancy.speed", number(menu.data(5) / 1000.0));
        line(graphics, 5, "gui.necromancy.souls", String.valueOf(menu.data(7)));
    }

    private void line(GuiGraphics graphics, int row, String key, String value) {
        graphics.drawString(font, Component.translatable(key, value), 52, 20 + row * 11, 0x404040, false);
    }

    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.3f", value);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
