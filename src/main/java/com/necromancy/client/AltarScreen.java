package com.necromancy.client;

import com.necromancy.Network;
import com.necromancy.menu.AltarMenu;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
    public AltarScreen(AltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 174;
        inventoryLabelY = 81;
    }

    private EditBox nameBox;

    @Override
    protected void init() {
        super.init();
        String typed = nameBox == null ? "" : nameBox.getValue();
        nameBox = new EditBox(font, leftPos + 98, topPos + 18, 70, 16, Component.translatable("gui.necromancy.name"));
        nameBox.setMaxLength(32);
        nameBox.setValue(typed);
        nameBox.setHint(Component.translatable("gui.necromancy.name"));
        addRenderableWidget(nameBox);
        addRenderableWidget(Button.builder(Component.translatable("button.necromancy.reanimate"),
                        button -> Network.CHANNEL.sendToServer(new Network.Reanimate(menu.containerId, nameBox.getValue())))
                .bounds(leftPos + 110, topPos + 58, 60, 20)
                .build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        nameBox.tick();
    }

    /** Enquanto digita o nome, a tecla de inventario nao fecha a tela. */
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key != 256 && nameBox.isFocused()) {
            nameBox.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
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
        // moldura vermelha no slot de sangue
        int[] blood = AltarMenu.ALTAR_SLOTS[5];
        graphics.renderOutline(leftPos + blood[0] - 2, topPos + blood[1] - 2, 20, 20, 0xFFA30000);
        int[] soul = AltarMenu.ALTAR_SLOTS[6];
        graphics.renderOutline(leftPos + soul[0] - 2, topPos + soul[1] - 2, 20, 20, 0xFF3AB7C9);
    }
}
