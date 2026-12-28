package com.necromancy.client;

import com.necromancy.Anatomy;
import com.necromancy.Grimoire;
import com.necromancy.MobStats;
import com.necromancy.ModRegistry;
import com.necromancy.PartKind;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Lista de todos os mobs: cada parte ja encontrada aparece em 3D, com atributos ao passar o mouse. */
public class GrimoireScreen extends Screen {
    private static final int WIDTH = 304;
    private static final int HEIGHT = 196;
    private static final int ROWS = 8;
    private static final int PER_PAGE = ROWS * 2;
    private static int page;

    private record Row(Component name, Map<PartKind, ItemStack> found, Set<PartKind> exists) {}

    private final List<Row> rows = new ArrayList<>();
    private int discovered;
    private int total;

    private GrimoireScreen(Set<String> known) {
        super(Component.translatable("item.necromancy.grimoire"));
        Anatomy.all().forEach((mob, kinds) -> {
            Map<PartKind, ItemStack> found = new java.util.EnumMap<>(PartKind.class);
            for (PartKind kind : kinds) {
                total++;
                if (!known.contains(Grimoire.key(mob, kind))) continue;
                discovered++;
                found.put(kind, ModRegistry.PARTS.get(kind).get().of(MobStats.type(mob)));
            }
            rows.add(new Row(MobStats.type(mob).getDescription(), found, kinds));
        });
    }

    public static void open(List<String> known) {
        Minecraft.getInstance().setScreen(new GrimoireScreen(new HashSet<>(known)));
    }

    private int pages() {
        return (rows.size() + PER_PAGE - 1) / PER_PAGE;
    }

    private void turn(int direction) {
        page = Math.max(0, Math.min(pages() - 1, page + direction));
    }

    @Override
    protected void init() {
        turn(0);
        int left = (width - WIDTH) / 2;
        int bottom = (height - HEIGHT) / 2 + HEIGHT - 22;
        addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1))
                .bounds(left + 8, bottom, 24, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1))
                .bounds(left + WIDTH - 32, bottom, 24, 16).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        turn(delta > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFF3B1F1F);
        graphics.fill(left + 4, top + 4, left + WIDTH - 4, top + HEIGHT - 4, 0xFFE8D9B0);
        graphics.fill(left + WIDTH / 2, top + 20, left + WIDTH / 2 + 1, top + HEIGHT - 26, 0xFFB7A57A);

        Component count = Component.translatable("gui.necromancy.discovered", discovered, total);
        graphics.drawString(font, title, left + 10, top + 9, 0x5A1010, false);
        graphics.drawString(font, count, left + WIDTH - 10 - font.width(count), top + 9, 0x5A1010, false);
        String number = (page + 1) + " / " + pages();
        graphics.drawString(font, number, left + (WIDTH - font.width(number)) / 2, top + HEIGHT - 17, 0x404040, false);

        ItemStack hovered = null;
        Component hint = null;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < rows.size(); i++) {
            Row row = rows.get(page * PER_PAGE + i);
            int x = left + 8 + (i / ROWS) * (WIDTH / 2 - 3);
            int y = top + 22 + (i % ROWS) * 18;
            String name = row.name().getString();
            String shown = font.width(name) <= 70 ? name : font.plainSubstrByWidth(name, 66) + "..";
            graphics.drawString(font, shown, x, y + 5, 0x202020, false);
            if (mouseX >= x && mouseX < x + 70 && mouseY >= y && mouseY < y + 17) hint = row.name();

            for (PartKind kind : PartKind.values()) {
                if (!row.exists().contains(kind)) continue;
                int slot = x + 72 + kind.ordinal() * 18;
                graphics.fill(slot, y, slot + 17, y + 17, 0xFFC9B787);
                ItemStack stack = row.found().get(kind);
                if (stack != null) graphics.renderItem(stack, slot, y);
                else graphics.drawString(font, "?", slot + 6, y + 5, 0x7A6A48, false);

                if (mouseX < slot || mouseX >= slot + 17 || mouseY < y || mouseY >= y + 17) continue;
                if (stack != null) hovered = stack;
                else hint = Component.translatable("gui.necromancy.unknown." + kind.id(), row.name());
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hovered != null) graphics.renderTooltip(font, hovered, mouseX, mouseY);
        else if (hint != null) graphics.renderTooltip(font, hint, mouseX, mouseY);
    }
}
