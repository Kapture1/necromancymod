package com.necromancy.menu;

import com.mojang.datafixers.util.Pair;
import com.necromancy.MinionMode;
import com.necromancy.ModRegistry;
import com.necromancy.entity.MinionEntity;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class MinionMenu extends AbstractContainerMenu {
    /** null = sela; os outros sao os equipamentos do lacaio. */
    private static final EquipmentSlot[] EQUIPMENT = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, null};
    public static final int[][] SLOTS = {{8, 18}, {8, 36}, {8, 54}, {8, 72}, {28, 54}, {28, 72}};
    private static final ResourceLocation[] ICONS = {
            InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS,
            new ResourceLocation("item/empty_slot_sword"),
            new ResourceLocation("necromancy", "item/empty_slot_saddle")};
    /** vida, vida max, dano, armadura, dureza, velocidade, modo, almas. */
    private static final int DATA_SIZE = 8;

    @Nullable private final MinionEntity minion;
    private final ContainerData data;

    public MinionMenu(int id, Inventory inventory, int entityId) {
        super(ModRegistry.MINION_MENU.get(), id);
        this.minion = inventory.player.level().getEntity(entityId) instanceof MinionEntity found ? found : null;
        boolean client = inventory.player.level().isClientSide;
        Container gear = client || minion == null ? new SimpleContainer(EQUIPMENT.length) : new Gear(minion);
        this.data = client || minion == null ? new SimpleContainerData(DATA_SIZE) : serverData(minion);

        for (int i = 0; i < EQUIPMENT.length; i++) {
            final EquipmentSlot equipment = EQUIPMENT[i];
            final ResourceLocation icon = ICONS[i];
            addSlot(new Slot(gear, i, SLOTS[i][0], SLOTS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    if (minion == null) return false;
                    if (equipment == null) return stack.is(Items.SADDLE) && minion.canWearSaddle();
                    if (equipment == EquipmentSlot.MAINHAND) return minion.hasRightArm();
                    return stack.canEquip(equipment, minion);
                }

                /** Silhueta mostrada com o slot vazio. */
                @Override
                public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
                    return Pair.of(InventoryMenu.BLOCK_ATLAS, icon);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    private static ContainerData serverData(MinionEntity minion) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> (int) (minion.getHealth() * 10);
                    case 1 -> (int) (minion.getMaxHealth() * 10);
                    case 2 -> (int) (minion.getAttributeValue(Attributes.ATTACK_DAMAGE) * 10);
                    case 3 -> (int) (minion.getAttributeValue(Attributes.ARMOR) * 10);
                    case 4 -> (int) (minion.getAttributeValue(Attributes.ARMOR_TOUGHNESS) * 10);
                    case 5 -> (int) Math.round(minion.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1000);
                    case 6 -> minion.getMode().ordinal();
                    default -> minion.getSouls();
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };
    }

    public int data(int index) {
        return data.get(index);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (minion == null || !stillValid(player) || button < 0 || button >= MinionMode.values().length) return false;
        minion.setMode(MinionMode.byId(button));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < EQUIPMENT.length
                ? moveItemStackTo(stack, EQUIPMENT.length, slots.size(), true)
                : moveItemStackTo(stack, 0, EQUIPMENT.length, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return minion != null && minion.isAlive() && minion.isOwnedBy(player) && player.distanceToSqr(minion) < 100;
    }

    /** Os equipamentos do lacaio vistos como inventario. */
    private static final class Gear implements Container {
        private final MinionEntity minion;

        Gear(MinionEntity minion) {
            this.minion = minion;
        }

        @Override
        public int getContainerSize() {
            return EQUIPMENT.length;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < EQUIPMENT.length; i++) {
                if (!getItem(i).isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return EQUIPMENT[slot] == null ? minion.getSaddle() : minion.getItemBySlot(EQUIPMENT[slot]);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack rest = getItem(slot).copy();
            ItemStack taken = rest.split(amount);
            setItem(slot, rest);
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack taken = getItem(slot).copy();
            setItem(slot, ItemStack.EMPTY);
            return taken;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (EQUIPMENT[slot] == null) minion.setSaddle(stack);
            else minion.equip(EQUIPMENT[slot], stack);
        }

        @Override
        public void setChanged() {}

        @Override
        public boolean stillValid(Player player) {
            return minion.isAlive();
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < EQUIPMENT.length; i++) setItem(i, ItemStack.EMPTY);
        }
    }
}
