package com.necromancy.client;

import com.necromancy.ModRegistry;
import com.necromancy.Necromancy;
import com.necromancy.Network;
import com.necromancy.entity.MinionEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Necromancy.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final double RANGE = 32;
    private static long lastOrder;

    /** Botao esquerdo com o cajado: se houver alguem na mira, vira ordem de ataque em vez de golpe. */
    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !player.getMainHandItem().is(ModRegistry.STAFF.get())) return;
        LivingEntity target = lookedAt(player);
        if (target == null) return;
        event.setCanceled(true);
        long now = player.level().getGameTime();
        if (now - lastOrder < 10 && now >= lastOrder) {
            event.setSwingHand(false);
            return;
        }
        lastOrder = now;
        Network.CHANNEL.sendToServer(new Network.Order(target.getId()));
    }

    private static LivingEntity lookedAt(LocalPlayer player) {
        Vec3 from = player.getEyePosition();
        Vec3 end = from.add(player.getViewVector(1.0F).scale(RANGE));
        // parede na frente encurta a mira
        HitResult wall = player.level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        AABB area = new AABB(from, end).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, from, end, area,
                entity -> entity instanceof LivingEntity && entity.isPickable() && !entity.isSpectator()
                        && !(entity instanceof MinionEntity minion && minion.isOwnedBy(player)),
                from.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    /** Solta os modelos guardados ao sair do mundo. */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PartLibrary.clear();
    }

    private ClientEvents() {}
}
