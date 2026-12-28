package com.necromancy.item;

import com.necromancy.MinionMode;
import com.necromancy.ModRegistry;
import com.necromancy.entity.MinionEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Cajado de comando dos lacaios. */
public class StaffItem extends Item {
    public StaffItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** No ar: chama todos. Agachado: troca o modo de todos. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            List<MinionEntity> minions = MinionEntity.ownedIn(serverLevel, player);
            if (minions.isEmpty()) {
                say(player, Component.translatable("message.necromancy.none"));
            } else if (player.isShiftKeyDown()) {
                MinionMode mode = minions.get(0).getMode().next();
                minions.forEach(minion -> minion.setMode(mode));
                say(player, Component.translatable("message.necromancy.all", Component.translatable(mode.key())));
            } else {
                minions.forEach(minion -> minion.recall(player));
                say(player, Component.translatable("message.necromancy.recall", minions.size()));
                level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 0.7F);
            }
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** No lacaio: troca o modo dele. Agachado: abre a tela. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof MinionEntity minion) || !minion.isOwnedBy(player)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                minion.openScreen(serverPlayer);
            } else {
                minion.setMode(minion.getMode().next());
                say(player, Component.translatable(minion.getMode().key()));
            }
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** Botao esquerdo mirando em um ser vivo: todos os lacaios por perto atacam. */
    public static void order(ServerPlayer player, @Nullable Entity entity) {
        if (!player.getMainHandItem().is(ModRegistry.STAFF.get())) return;
        if (!(entity instanceof LivingEntity target) || !target.isAlive() || target == player) return;
        if (player.distanceToSqr(target) > 40 * 40 || !player.hasLineOfSight(target)) return;

        int attacking = 0;
        for (MinionEntity minion : MinionEntity.ownedIn(player.serverLevel(), player)) {
            if (minion.distanceToSqr(target) < 48 * 48 && minion.orderAttack(target, player)) attacking++;
        }
        if (attacking == 0) {
            say(player, Component.translatable("message.necromancy.none"));
            return;
        }
        say(player, Component.translatable("message.necromancy.attack", target.getDisplayName()));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK,
                SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    private static void say(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 5; i++) {
            lines.add(Component.translatable("tooltip.necromancy.staff" + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
