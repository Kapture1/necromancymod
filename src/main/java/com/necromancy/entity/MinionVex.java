package com.necromancy.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.Level;

/** Vex aliado chamado por um braco de evoker: so ataca o que o lacaio atacaria. */
public class MinionVex extends Vex {
    public MinionVex(EntityType<? extends MinionVex> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // o vex comum procura jogadores; este recebe o alvo do lacaio
        targetSelector.removeAllGoals(goal -> true);
    }

    private MinionEntity master() {
        return getOwner() instanceof MinionEntity minion && minion.isAlive() ? minion : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        MinionEntity master = master();
        if (master == null) {
            discard();
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) setTarget(master.getTarget());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        MinionEntity master = master();
        if (master == null || target == master || master.isOwnedBy(target) || master.isAlly(target)) return false;
        return super.canAttack(target);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}
