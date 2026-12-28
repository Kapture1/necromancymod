package com.necromancy;

import com.necromancy.entity.MinionEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.ItemHandlerHelper;

public class CommonEvents {

    /** Golpe corpo a corpo com frasco vazio na segunda mao enche um frasco de sangue. */
    @SubscribeEvent
    public void onDamage(LivingDamageEvent event) {
        if (event.getAmount() <= 0 || !(event.getSource().getDirectEntity() instanceof Player player)) return;
        if (player.level().isClientSide || event.getEntity() == player) return;
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.is(Items.GLASS_BOTTLE)) return;
        offhand.shrink(1);
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModRegistry.BLOOD_FLASK.get()));
    }

    /** Cada parte que o mob possui tem sua propria chance de cair. */
    @SubscribeEvent
    public void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        Entity killer = event.getSource().getEntity();
        boolean byOwner = killer instanceof Player
                || (killer instanceof MinionEntity minion && minion.getOwnerUUID() != null);
        if (!byOwner) return;

        if (killer instanceof LivingEntity hunter && hunter.getMainHandItem().is(ModRegistry.SCYTHE.get())
                && event.getSource().getDirectEntity() == hunter && victim instanceof Mob
                && !(victim instanceof MinionEntity)
                && victim.getRandom().nextDouble() < Config.SOUL_CHANCE.get()) {
            event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(),
                    new ItemStack(ModRegistry.SOUL.get())));
        }

        double chance = Config.DROP_CHANCE.get() + Config.LOOTING_BONUS.get() * event.getLootingLevel();
        for (PartKind kind : Anatomy.partsOf(victim.getType())) {
            if (victim.getRandom().nextDouble() >= chance) continue;
            ItemStack stack = ModRegistry.PARTS.get(kind).get().of(victim.getType());
            event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), stack));
        }
    }

    // registro do grimorio: so quando algo muda, nada por tick

    @SubscribeEvent
    public void onPickup(PlayerEvent.ItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Grimoire.record(player, event.getStack());
    }

    @SubscribeEvent
    public void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) Grimoire.scan(player);
    }
}
