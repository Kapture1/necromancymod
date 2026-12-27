package com.necromancy.block;

import com.necromancy.Config;
import com.necromancy.ModRegistry;
import com.necromancy.PartSlot;
import com.necromancy.entity.MinionEntity;
import com.necromancy.item.BodyPartItem;
import com.necromancy.menu.AltarMenu;
import javax.annotation.Nullable;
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
    /** Slots 0 a 5 seguem PartSlot; o slot 6 e o sangue. */
    public static final int BLOOD_SLOT = PartSlot.values().length;

    public final ItemStackHandler items = new ItemStackHandler(BLOOD_SLOT + 1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == BLOOD_SLOT) return stack.is(ModRegistry.BLOOD_FLASK.get());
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

    public void reanimate(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (int i = 0; i <= BLOOD_SLOT; i++) {
            if (items.getStackInSlot(i).isEmpty()) {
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
        minion.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, player.getYRot() + 180.0F, 0.0F);
        if (!serverLevel.noCollision(minion)) {
            player.displayClientMessage(Component.translatable("message.necromancy.blocked"), true);
            return;
        }
        for (PartSlot slot : PartSlot.values()) {
            minion.setPart(slot, BodyPartItem.mobOf(items.getStackInSlot(slot.ordinal())));
        }
        minion.applyPartStats();
        minion.setHealth(minion.getMaxHealth());
        minion.tame(player);
        minion.setPersistenceRequired();
        serverLevel.addFreshEntity(minion);

        for (int i = 0; i <= BLOOD_SLOT; i++) items.extractItem(i, 1, false);
        serverLevel.sendParticles(ParticleTypes.SOUL, minion.getX(), minion.getY() + 1, minion.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        serverLevel.playSound(null, pos, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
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
