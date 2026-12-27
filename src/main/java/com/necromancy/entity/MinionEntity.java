package com.necromancy.entity;

import com.necromancy.MobStats;
import com.necromancy.PartSlot;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class MinionEntity extends TamableAnimal {
    private static final EntityDataAccessor<String>[] PARTS = createPartData();

    private static final Set<String> ARCHERS = Set.of("minecraft:skeleton", "minecraft:stray", "minecraft:pillager",
            "minecraft:illusioner");
    private static final Set<String> CLIMBERS = Set.of("minecraft:spider", "minecraft:cave_spider");
    private static final Set<String> GLIDERS = Set.of("minecraft:chicken", "minecraft:parrot");
    private static final Set<String> SWIMMERS = Set.of("minecraft:drowned", "minecraft:turtle", "minecraft:squid",
            "minecraft:glow_squid", "minecraft:axolotl", "minecraft:frog", "minecraft:dolphin",
            "minecraft:guardian", "minecraft:elder_guardian");

    private int abilityCooldown;
    private boolean fireproof;

    @SuppressWarnings("unchecked")
    private static EntityDataAccessor<String>[] createPartData() {
        EntityDataAccessor<String>[] data = new EntityDataAccessor[PartSlot.values().length];
        for (int i = 0; i < data.length; i++) {
            data[i] = SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.STRING);
        }
        return data;
    }

    public MinionEntity(EntityType<? extends MinionEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        for (EntityDataAccessor<String> part : PARTS) entityData.define(part, "minecraft:zombie");
    }

    public String getPart(PartSlot slot) {
        return entityData.get(PARTS[slot.ordinal()]);
    }

    public void setPart(PartSlot slot, String mobId) {
        entityData.set(PARTS[slot.ordinal()], mobId);
    }

    public void applyPartStats() {
        String torso = getPart(PartSlot.TORSO);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(MobStats.health(torso));
        getAttribute(Attributes.ARMOR).setBaseValue(MobStats.armor(torso));
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(MobStats.toughness(torso));
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(MobStats.knockbackResistance(torso));

        // vale o braco mais forte; sem bracos, o dano do mob do torso
        String right = getPart(PartSlot.RIGHT_ARM);
        String left = getPart(PartSlot.LEFT_ARM);
        String first = !right.isEmpty() ? right : !left.isEmpty() ? left : torso;
        String second = !left.isEmpty() ? left : first;
        getAttribute(Attributes.ATTACK_DAMAGE)
                .setBaseValue(Math.max(MobStats.damage(first), MobStats.damage(second)));
        getAttribute(Attributes.ATTACK_KNOCKBACK)
                .setBaseValue(Math.max(MobStats.attackKnockback(first), MobStats.attackKnockback(second)));

        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(MobStats.speed(getPart(PartSlot.LEGS)));
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(Math.max(16, MobStats.followRange(getPart(PartSlot.HEAD))));
    }

    /** Conta apenas lacaios em areas carregadas. */
    public static int countOwnedBy(ServerPlayer player) {
        int count = 0;
        for (ServerLevel level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof MinionEntity minion && minion.isAlive()
                        && player.getUUID().equals(minion.getOwnerUUID())) count++;
            }
        }
        return count;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.2, 8.0F, 2.0F, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    private boolean isSibling(LivingEntity other) {
        return other instanceof TamableAnimal pet && getOwnerUUID() != null && getOwnerUUID().equals(pet.getOwnerUUID());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isSibling(target) && super.canAttack(target);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target == owner || isSibling(target)) return false;
        return !(target instanceof Player other && owner instanceof Player self && !self.canHarmPlayer(other));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isOwnedBy(player) || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.NAME_TAG)) return InteractionResult.PASS; // deixa a etiqueta renomear
        if (stack.is(Items.ROTTEN_FLESH) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                heal(4.0F);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
        } else if (!stack.isEmpty() && !stack.is(Items.ROTTEN_FLESH)) {
            if (!level().isClientSide) equip(player, stack);
        } else if (stack.isEmpty() && player.isShiftKeyDown() && !getMainHandItem().isEmpty()) {
            if (!level().isClientSide) {
                ItemHandlerHelper.giveItemToPlayer(player, getMainHandItem().copy());
                setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
        } else if (!level().isClientSide) {
            setOrderedToSit(!isOrderedToSit());
            jumping = false;
            getNavigation().stop();
            setTarget(null);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** O jogo soma sozinho os atributos da arma ao dano do lacaio. */
    private void equip(Player player, ItemStack stack) {
        if (getPart(PartSlot.RIGHT_ARM).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.necromancy.no_arm"), true);
            return;
        }
        ItemStack previous = getMainHandItem().copy();
        ItemStack held = stack.copy();
        held.setCount(1);
        setItemSlot(EquipmentSlot.MAINHAND, held);
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (!previous.isEmpty()) ItemHandlerHelper.giveItemToPlayer(player, previous);
    }

    // ---------------- habilidades ----------------

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();

        if (GLIDERS.contains(getPart(PartSlot.LEGS))) {
            if (!onGround() && getDeltaMovement().y < 0) setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
        }
        if (level().isClientSide) return;
        if (SWIMMERS.contains(getPart(PartSlot.TORSO))) setAirSupply(getMaxAirSupply());

        if (abilityCooldown > 0) abilityCooldown--;
        LivingEntity target = getTarget();
        if (abilityCooldown == 0 && target != null && target.isAlive() && !isOrderedToSit()) {
            useHeadAbility(target);
        }
    }

    private void useHeadAbility(LivingEntity target) {
        String head = getPart(PartSlot.HEAD);
        double distance = distanceTo(target);
        if (distance < 4 || distance > 20) return;

        if (head.equals("minecraft:enderman")) {
            if (randomTeleport(target.getX() + random.nextDouble() - 0.5, target.getY(),
                    target.getZ() + random.nextDouble() - 0.5, true)) abilityCooldown = 100;
            return;
        }
        if (!hasLineOfSight(target)) return;

        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);

        if (ARCHERS.contains(head)) {
            Arrow arrow = new Arrow(level(), this);
            if (head.equals("minecraft:stray")) {
                arrow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
            }
            arrow.shoot(dx, target.getY(0.33) - arrow.getY() + flat * 0.2, dz, 1.6F, 4.0F);
            level().addFreshEntity(arrow);
            abilityCooldown = 40;
        } else if (head.equals("minecraft:blaze") || head.equals("minecraft:ghast")) {
            SmallFireball ball = new SmallFireball(level(), this, dx, target.getY(0.5) - getEyeY(), dz);
            ball.setPos(getX(), getEyeY(), getZ());
            level().addFreshEntity(ball);
            abilityCooldown = 60;
        } else if (head.equals("minecraft:snow_golem")) {
            Snowball ball = new Snowball(level(), this);
            ball.shoot(dx, target.getEyeY() - 1.1 - ball.getY() + flat * 0.2, dz, 1.6F, 8.0F);
            level().addFreshEntity(ball);
            abilityCooldown = 20;
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            MobEffect effect = switch (getPart(PartSlot.HEAD)) {
                case "minecraft:cave_spider", "minecraft:bee" -> MobEffects.POISON;
                case "minecraft:wither_skeleton" -> MobEffects.WITHER;
                case "minecraft:husk" -> MobEffects.HUNGER;
                default -> null;
            };
            if (effect != null) living.addEffect(new MobEffectInstance(effect, 100), this);
        }
        return hit;
    }

    @Override
    public boolean onClimbable() {
        boolean spiderLegs = CLIMBERS.contains(getPart(PartSlot.LEGS));
        return (spiderLegs && horizontalCollision) || super.onClimbable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        if (GLIDERS.contains(getPart(PartSlot.LEGS))) return false;
        return super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public boolean fireImmune() {
        return fireproof || super.fireImmune();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PARTS[PartSlot.TORSO.ordinal()].equals(key)) {
            fireproof = MobStats.type(getPart(PartSlot.TORSO)).fireImmune();
        }
    }

    /** Como o lobo: apanhar faz o lacaio levantar. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isInvulnerableTo(source)) setOrderedToSit(false);
        return super.hurt(source, amount);
    }

    // ---------------- salvar e carregar ----------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        for (PartSlot slot : PartSlot.values()) tag.putString("Part" + slot.ordinal(), getPart(slot));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (PartSlot slot : PartSlot.values()) {
            String key = "Part" + slot.ordinal();
            if (tag.contains(key)) setPart(slot, tag.getString(key));
        }
        applyPartStats();
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }
}
