package com.necromancy.menu;

import com.necromancy.ModRegistry;
import com.necromancy.block.AltarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class AltarMenu extends AbstractContainerMenu {
    /** Posicoes na tela: cabeca, torso, braco dir., braco esq., perna dir., perna esq., sangue. */
    public static final int[][] ALTAR_SLOTS = {
            {62, 18}, {62, 40}, {40, 40}, {84, 40}, {51, 62}, {73, 62}, {128, 26}
    };

    private final ContainerLevelAccess access;
    private final AltarBlockEntity altar;

    public AltarMenu(int id, Inventory inventory, BlockPos pos) {
        super(ModRegistry.ALTAR_MENU.get(), id);
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.altar = inventory.player.level().getBlockEntity(pos) instanceof AltarBlockEntity be ? be : null;
        IItemHandler items = altar != null ? altar.items : new ItemStackHandler(ALTAR_SLOTS.length);

        for (int i = 0; i < ALTAR_SLOTS.length; i++) {
            addSlot(new SlotItemHandler(items, i, ALTAR_SLOTS[i][0], ALTAR_SLOTS[i][1]));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 150));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button == 0 && altar != null && player instanceof ServerPlayer serverPlayer) {
            altar.reanimate(serverPlayer);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int altarSize = ALTAR_SLOTS.length;
        boolean moved = index < altarSize
                ? moveItemStackTo(stack, altarSize, slots.size(), true)
                : moveItemStackTo(stack, 0, altarSize, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModRegistry.ALTAR.get());
    }
}
