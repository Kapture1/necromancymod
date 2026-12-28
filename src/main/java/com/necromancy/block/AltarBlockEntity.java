package com.necromancy.block;

import com.necromancy.Config;
import com.necromancy.ModRegistry;
import com.necromancy.PartKind;
import com.necromancy.PartSlot;
import com.necromancy.entity.MinionEntity;
import com.necromancy.item.BodyPartItem;
import com.necromancy.menu.AltarMenu;
import javax.annotation.Nullable;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

public class AltarBlockEntity extends BlockEntity implements MenuProvider {
    /** Slots 0 a 4 seguem PartSlot; o 5 e o sangue e o 6 as almas. Bracos e almas sao opcionais. */
    public static final int BLOOD_SLOT = PartSlot.values().length;

    public static final int SOUL_SLOT = BLOOD_SLOT + 1;

    public final ItemStackHandler items = new ItemStackHandler(BLOOD_SLOT + 2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == BLOOD_SLOT) return stack.is(ModRegistry.BLOOD_FLASK.get());
            if (slot == SOUL_SLOT) return stack.is(ModRegistry.SOUL.get());
            return stack.getItem() instanceof BodyPartItem part && part.kind() == PartSlot.values()[slot].kind;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.ALTAR_ENTITY.get(), pos, state);
    }

    public void reanimate(ServerPlayer player, String name) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (int i = 0; i <= BLOOD_SLOT; i++) {
            boolean arm = i < BLOOD_SLOT && PartSlot.values()[i].kind == PartKind.ARM;
            if (!arm && items.getStackInSlot(i).isEmpty()) {
                player.displayClientMessage(Component.translatable("message.necromancy.missing"), true);
                return;
            }
        }
        if (MinionEntity.countOwnedBy(player) >= Config.MAX_MINIONS.get()) {
            player.displayClientMessage(Component.translatable("message.necromancy.limit"), true);
            return;
        }

        MinionEntity minion = ModRegistry.MINION.get().create(serverLevel);
        if (minion == null) return;
        BlockPos pos = getBlockPos();
        minion.moveTo(pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, player.getYRot() + 180.0F, 0.0F);
        if (!serverLevel.noCollision(minion)) {
            player.displayClientMessage(Component.translatable("message.necromancy.blocked"), true);
            return;
        }
        for (PartSlot slot : PartSlot.values()) {
            ItemStack part = items.getStackInSlot(slot.ordinal());
            minion.setPart(slot, part.isEmpty() ? "" : BodyPartItem.mobOf(part));
        }
        minion.setSouls(items.getStackInSlot(SOUL_SLOT).getCount());
        minion.applyPartStats();
        minion.setHealth(minion.getMaxHealth());
        minion.tame(player);
        minion.setPersistenceRequired();
        String clean = SharedConstants.filterText(name).trim();
        if (!clean.isEmpty()) {
            minion.setCustomName(Component.literal(clean.substring(0, Math.min(clean.length(), 32))));
            minion.setCustomNameVisible(true);
        }
        serverLevel.addFreshEntity(minion);

        for (int i = 0; i <= BLOOD_SLOT; i++) items.extractItem(i, 1, false);
        items.setStackInSlot(SOUL_SLOT, ItemStack.EMPTY); // todas as almas do slot sao usadas
        serverLevel.sendParticles(ParticleTypes.SOUL, minion.getX(), minion.getY() + 1, minion.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        serverLevel.playSound(null, pos, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("Format", 4);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ItemStackHandler saved = new ItemStackHandler();
        saved.deserializeNBT(tag.getCompound("Items"));
        // 0.1.0 tinha duas pernas (7 slots) e nao gravava o formato
        boolean old = !tag.contains("Format") && saved.getSlots() == 7;
        for (int i = 0; i <= SOUL_SLOT; i++) {
            int from = old && i == BLOOD_SLOT ? 6 : old && i == SOUL_SLOT ? -1 : i;
            items.setStackInSlot(i, from >= 0 && from < saved.getSlots() ? saved.getStackInSlot(from) : ItemStack.EMPTY);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.necromancy.altar");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AltarMenu(id, inventory, getBlockPos());
    }
}
