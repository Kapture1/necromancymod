package com.necromancy;

import com.necromancy.item.BodyPartItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Registro das partes que cada jogador ja teve. Fica no jogador e sobrevive a morte. */
public final class Grimoire {
    private static final String KEY = "necromancy_parts";

    public static String key(String mob, PartKind kind) {
        return mob + "#" + kind.id();
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, kept);
        CompoundTag parts = kept.getCompound(KEY);
        kept.put(KEY, parts);
        return parts;
    }

    public static void record(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof BodyPartItem part)) return;
        CompoundTag parts = data(player);
        String key = key(BodyPartItem.mobOf(stack), part.kind());
        if (parts.contains(key)) return;
        parts.putBoolean(key, true);
        if (player.getInventory().contains(new ItemStack(ModRegistry.GRIMOIRE.get()))) {
            player.displayClientMessage(Component.translatable("message.necromancy.discovered", stack.getHoverName()), true);
        }
    }

    /** Pega partes que chegaram sem serem apanhadas do chao (baus, criativo, comandos). */
    public static void scan(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            record(player, player.getInventory().getItem(i));
        }
    }

    public static List<String> known(ServerPlayer player) {
        return new ArrayList<>(data(player).getAllKeys());
    }

    private Grimoire() {}
}
