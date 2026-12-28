package com.necromancy.entity;

import com.necromancy.Abilities;
import com.necromancy.Config;
import com.necromancy.MinionMode;
import com.necromancy.MobStats;
import com.necromancy.ModRegistry;
import com.necromancy.PartKind;
import com.necromancy.PartSlot;
import com.necromancy.menu.MinionMenu;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.NetworkHooks;

public class MinionEntity extends TamableAnimal {
    private static final EntityDataAccessor<String>[] PARTS = createPartData();
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int GUARD_RADIUS = 8;

    private int abilityCooldown;
    private int leapCooldown;
    private int potionCooldown;
    private int vexCooldown;
    private int souls;
    private boolean fireproof;
    // calculados quando as partes mudam, para nao refazer a cada tick
    private boolean witch, evoker, glider, swimmer, climber, jumper;
    @Nullable private String headAbility;
    @Nullable private SoundEvent ambientSound, hurtSound, deathSound;
    @Nullable private LivingEntity orderedTarget;
    private BlockPos guardPos = BlockPos.ZERO;
    private ItemStack saddle = ItemStack.EMPTY;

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
        setMaxUpStep(1.0F);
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
        entityData.define(MODE, 0);
        entityData.define(SADDLED, false);
    }

    public String getPart(PartSlot slot) {
        return entityData.get(PARTS[slot.ordinal()]);
    }

    public void setPart(PartSlot slot, String mobId) {
        entityData.set(PARTS[slot.ordinal()], mobId);
    }

    public int getSouls() {
        return souls;
    }

    public void setSouls(int souls) {
        this.souls = Math.max(0, souls);
    }

    /** Atributos das partes, mais o bonus das almas. */
    public void applyPartStats() {
        String torso = getPart(PartSlot.TORSO);
        set(Attributes.MAX_HEALTH, MobStats.health(torso) + souls);
        set(Attributes.ARMOR, MobStats.armor(torso) + souls);
        set(Attributes.ARMOR_TOUGHNESS, MobStats.toughness(torso) + souls);
        set(Attributes.KNOCKBACK_RESISTANCE, MobStats.knockbackResistance(torso) + souls * 0.01);

        // vale o braco mais forte; sem bracos, o dano do mob do torso
        String right = getPart(PartSlot.RIGHT_ARM);
        String left = getPart(PartSlot.LEFT_ARM);
        String first = !right.isEmpty() ? right : !left.isEmpty() ? left : torso;
        String second = !left.isEmpty() ? left : first;
        set(Attributes.ATTACK_DAMAGE, Math.max(MobStats.damage(first), MobStats.damage(second)) + souls);
        set(Attributes.ATTACK_KNOCKBACK,
                Math.max(MobStats.attackKnockback(first), MobStats.attackKnockback(second)) + souls * 0.1);

        set(Attributes.MOVEMENT_SPEED, MobStats.speed(getPart(PartSlot.LEGS)) * (1 + souls * 0.01));
        set(Attributes.FOLLOW_RANGE, Math.max(16, MobStats.followRange(getPart(PartSlot.HEAD))) + souls);
    }

    private void set(net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {
        getAttribute(attribute).setBaseValue(value);
    }

    // ---------------- donos e modos ----------------

    public static List<MinionEntity> ownedIn(ServerLevel level, Player player) {
        List<MinionEntity> result = new ArrayList<>();
        result.addAll(level.getEntities(ModRegistry.MINION.get(),
                minion -> minion.isAlive() && player.getUUID().equals(minion.getOwnerUUID())));
        return result;
    }

    /** Conta apenas lacaios em areas carregadas. */
    public static int countOwnedBy(ServerPlayer player) {
        int count = 0;
        for (ServerLevel level : player.server.getAllLevels()) count += ownedIn(level, player).size();
        return count;
    }

    public MinionMode getMode() {
        return MinionMode.byId(entityData.get(MODE));
    }

    public void setMode(MinionMode mode) {
        entityData.set(MODE, mode.ordinal());
        setOrderedToSit(mode == MinionMode.STAY);
        if (mode != MinionMode.STAY) setInSittingPose(false);
        if (mode == MinionMode.GUARD) {
            guardPos = blockPosition();
            restrictTo(guardPos, GUARD_RADIUS);
        } else {
            restrictTo(BlockPos.ZERO, -1);
        }
        orderedTarget = null;
        jumping = false;
        getNavigation().stop();
        setTarget(null);
    }

    /** Traz o lacaio para perto do dono e volta a seguir. */
    public void recall(Player owner) {
        stopRiding();
        setMode(MinionMode.FOLLOW);
        double x = owner.getX() + random.nextDouble() * 3 - 1.5;
        double z = owner.getZ() + random.nextDouble() * 3 - 1.5;
        if (!randomTeleport(x, owner.getY(), z, true)) teleportTo(owner.getX(), owner.getY(), owner.getZ());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.2, 8.0F, 2.0F, false) {
            @Override
            public boolean canUse() {
                return getMode() == MinionMode.FOLLOW && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return getMode() == MinionMode.FOLLOW && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new ReturnToPostGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                target -> getMode() == MinionMode.GUARD && target instanceof Enemy
                        && target.blockPosition().closerThan(guardPos, GUARD_RADIUS + 4)));
    }

    private class ReturnToPostGoal extends Goal {
        ReturnToPostGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getMode() == MinionMode.GUARD && getTarget() == null
                    && !blockPosition().closerThan(guardPos, GUARD_RADIUS);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(guardPos.getX() + 0.5, guardPos.getY(), guardPos.getZ() + 0.5, 1.0);
        }
    }

    private boolean isSibling(LivingEntity other) {
        return other instanceof TamableAnimal pet && getOwnerUUID() != null && getOwnerUUID().equals(pet.getOwnerUUID());
    }

    /** Pets do mesmo dono e os vex chamados por eles. */
    public boolean isAlly(LivingEntity other) {
        if (other instanceof MinionVex vex && vex.getOwner() instanceof MinionEntity master) {
            return getOwnerUUID() != null && getOwnerUUID().equals(master.getOwnerUUID());
        }
        return isSibling(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target == owner || isAlly(target)) return false;
        return !(target instanceof Player other && owner instanceof Player self && !self.canHarmPlayer(other));
    }

    // ---------------- interacao ----------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isOwnedBy(player) || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        // etiqueta e cajado tratam o clique por conta propria
        if (stack.is(Items.NAME_TAG) || stack.is(ModRegistry.STAFF.get())) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;

        if (stack.is(Items.ROTTEN_FLESH) && getHealth() < getMaxHealth()) {
            heal(4.0F);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + 1.8, getZ(), 5, 0.4, 0.3, 0.4, 0);
        } else if (stack.isEmpty() && player.isShiftKeyDown()) {
            openScreen((ServerPlayer) player);
        } else if (stack.isEmpty() && isRideable()) {
            setMode(MinionMode.FOLLOW);
            player.startRiding(this);
        } else if (!stack.isEmpty() && !stack.is(Items.ROTTEN_FLESH)) {
            give(player, stack);
        } else {
            setMode(getMode() == MinionMode.STAY ? MinionMode.FOLLOW : MinionMode.STAY);
            player.displayClientMessage(Component.translatable(getMode().key()), true);
        }
        return InteractionResult.CONSUME;
    }

    public void openScreen(ServerPlayer player) {
        NetworkHooks.openScreen(player,
                new SimpleMenuProvider((id, inventory, p) -> new MinionMenu(id, inventory, getId()), getDisplayName()),
                buffer -> buffer.writeVarInt(getId()));
    }

    /** Entrega sela, armadura ou item para a mao. O que estava no lugar volta para o jogador. */
    private void give(Player player, ItemStack stack) {
        ItemStack one = stack.copy();
        one.setCount(1);
        ItemStack previous;
        if (stack.is(Items.SADDLE) && canWearSaddle()) {
            previous = getSaddle().copy();
            setSaddle(one);
        } else {
            EquipmentSlot slot = stack.getItem() instanceof ArmorItem armor ? armor.getEquipmentSlot() : EquipmentSlot.MAINHAND;
            if (slot == EquipmentSlot.MAINHAND && !hasRightArm()) {
                player.displayClientMessage(Component.translatable("message.necromancy.no_arm"), true);
                return;
            }
            previous = getItemBySlot(slot).copy();
            equip(slot, one);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (!previous.isEmpty()) ItemHandlerHelper.giveItemToPlayer(player, previous);
    }

    /** Tudo que o jogador entrega cai de volta quando o lacaio morre. */
    public void equip(EquipmentSlot slot, ItemStack stack) {
        setItemSlot(slot, stack);
        setGuaranteedDrop(slot);
    }

    public boolean hasRightArm() {
        return !getPart(PartSlot.RIGHT_ARM).isEmpty();
    }

    public boolean canWearSaddle() {
        return Abilities.mount(getPart(PartSlot.LEGS));
    }

    public ItemStack getSaddle() {
        return saddle;
    }

    public void setSaddle(ItemStack stack) {
        saddle = stack;
        entityData.set(SADDLED, !stack.isEmpty());
    }

    public boolean isRideable() {
        return entityData.get(SADDLED) && canWearSaddle() && !isVehicle();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (!saddle.isEmpty()) spawnAtLocation(saddle);
        dropUsedPart();
    }

    // ---------------- montaria ----------------

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && isOwnedBy(player) && entityData.get(SADDLED) ? player : null;
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = player.zza > 0 ? player.zza : player.zza * 0.25F;
        return new Vec3(player.xxa * 0.5F, 0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    // ---------------- habilidades ----------------

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();

        if (glider && !onGround() && getDeltaMovement().y < 0) {
            setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
        }
        if (level().isClientSide) return;
        checkOrder();
        if (swimmer) setAirSupply(getMaxAirSupply());

        if (abilityCooldown > 0) abilityCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (potionCooldown > 0) potionCooldown--;
        if (vexCooldown > 0) vexCooldown--;
        healOwner();

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || isOrderedToSit() || isVehicle()) return;
        if (vexCooldown == 0 && evoker) summonVex(target);

        if (leapCooldown == 0 && onGround() && jumper) leap(target);
        if (abilityCooldown == 0) useHeadAbility(target);
    }

    private boolean hasPart(String mob, PartSlot... slots) {
        for (PartSlot slot : slots) {
            if (getPart(slot).equals(mob)) return true;
        }
        return false;
    }

    /** Partes de bruxa: pocao de cura no dono quando ele toma dano. So cura o dono. */
    private void healOwner() {
        if (!witch || potionCooldown > 0) return;
        LivingEntity owner = getOwner();
        if (owner == null || owner.hurtTime <= 0 || owner.getHealth() >= owner.getMaxHealth()) return;
        if (distanceToSqr(owner) > 256 || !hasLineOfSight(owner)) return;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.WITCH_THROW, 1.0F, 1.0F);
        level().levelEvent(2002, owner.blockPosition(), 0xF82423); // frasco quebrando
        owner.heal(4.0F);
        potionCooldown = 160;
    }

    /** Braco de evoker: ate 2 vex aliados por vez, que somem depois de um tempo. */
    private void summonVex(LivingEntity target) {
        if (distanceToSqr(target) > 400) return;
        ServerLevel server = (ServerLevel) level();
        if (!server.getEntitiesOfClass(MinionVex.class, getBoundingBox().inflate(24), vex -> vex.getOwner() == this)
                .isEmpty()) return;
        for (int i = 0; i < 2; i++) {
            MinionVex vex = ModRegistry.MINION_VEX.get().create(server);
            if (vex == null) return;
            BlockPos pos = blockPosition().offset(random.nextInt(3) - 1, 1, random.nextInt(3) - 1);
            vex.moveTo(pos, 0.0F, 0.0F);
            vex.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null, null);
            vex.setOwner(this);
            vex.setBoundOrigin(pos);
            vex.setLimitedLife(20 * 20);
            vex.setTarget(target);
            server.addFreshEntity(vex);
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.0F);
        vexCooldown = 20 * 30;
    }

    /** Ao morrer, chance de devolver uma das partes usadas. */
    private void dropUsedPart() {
        if (random.nextDouble() >= Config.MINION_PART_CHANCE.get()) return;
        List<PartSlot> used = new ArrayList<>();
        for (PartSlot slot : PartSlot.values()) {
            if (!getPart(slot).isEmpty()) used.add(slot);
        }
        if (used.isEmpty()) return;
        PartSlot slot = used.get(random.nextInt(used.size()));
        spawnAtLocation(ModRegistry.PARTS.get(slot.kind).get().of(MobStats.type(getPart(slot))));
    }

    private void leap(LivingEntity target) {
        double distance = distanceTo(target);
        if (distance < 3 || distance > 9) return;
        Vec3 way = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize().scale(0.8);
        setDeltaMovement(way.x, 0.65, way.z);
        leapCooldown = 60;
    }

    private void useHeadAbility(LivingEntity target) {
        String ability = headAbility;
        if (ability == null) return;
        double distance = distanceTo(target);

        if (ability.equals("explosion")) {
            if (distance < 3.5) explode(target);
            return;
        }
        if (distance < 4 || distance > 20) return;
        if (ability.equals("teleport")) {
            if (randomTeleport(target.getX() + random.nextDouble() - 0.5, target.getY(),
                    target.getZ() + random.nextDouble() - 0.5, true)) abilityCooldown = 100;
            return;
        }
        if (!hasLineOfSight(target)) return;

        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        switch (ability) {
            case "arrows", "slow_arrows" -> {
                Arrow arrow = new Arrow(level(), this);
                if (ability.equals("slow_arrows")) {
                    arrow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
                }
                arrow.shoot(dx, target.getY(0.33) - arrow.getY() + flat * 0.2, dz, 1.6F, 4.0F);
                level().addFreshEntity(arrow);
                abilityCooldown = 40;
            }
            case "fireball" -> {
                SmallFireball ball = new SmallFireball(level(), this, dx, target.getY(0.5) - getEyeY(), dz);
                ball.setPos(getX(), getEyeY(), getZ());
                level().addFreshEntity(ball);
                abilityCooldown = 60;
            }
            case "snowball" -> {
                Snowball ball = new Snowball(level(), this);
                ball.shoot(dx, target.getEyeY() - 1.1 - ball.getY() + flat * 0.2, dz, 1.6F, 8.0F);
                level().addFreshEntity(ball);
                abilityCooldown = 20;
            }
            case "sonic_boom" -> {
                if (distance <= 16) sonicBoom(target);
            }
            default -> {}
        }
    }

    /** Explosao que so fere o alvo e outros monstros: nao quebra blocos nem atinge o dono. */
    private void explode(LivingEntity target) {
        for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.0))) {
            if (other == this || (other != target && !(other instanceof Enemy)) || isAlly(other)) continue;
            other.hurt(damageSources().explosion(this, this), 12.0F);
            other.knockback(1.0, getX() - other.getX(), getZ() - other.getZ());
        }
        ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.0F);
        abilityCooldown = 200;
    }

    private void sonicBoom(LivingEntity target) {
        Vec3 from = getEyePosition();
        Vec3 way = target.getEyePosition().subtract(from);
        Vec3 step = way.normalize();
        for (int i = 1; i <= (int) way.length(); i++) {
            Vec3 point = from.add(step.scale(i));
            ((ServerLevel) level()).sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        playSound(SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 1.0F);
        target.hurt(damageSources().sonicBoom(this), 10.0F);
        target.knockback(1.2, -step.x, -step.z);
        abilityCooldown = 100;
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
            if (getPart(PartSlot.RIGHT_ARM).equals("minecraft:iron_golem")
                    || getPart(PartSlot.LEFT_ARM).equals("minecraft:iron_golem")) {
                living.setDeltaMovement(living.getDeltaMovement().add(0, 0.5, 0));
                living.hurtMarked = true;
            }
        }
        return hit;
    }

    @Override
    protected float getJumpPower() {
        return super.getJumpPower() + (jumper ? 0.22F : 0);
    }

    @Override
    public boolean onClimbable() {
        return (climber && horizontalCollision) || super.onClimbable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        String legs = getPart(PartSlot.LEGS);
        if (Abilities.glider(legs)) return false;
        return super.causeFallDamage(Abilities.jumper(legs) ? distance - 4 : distance, multiplier, source);
    }

    @Override
    public boolean fireImmune() {
        return fireproof || super.fireImmune();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        for (EntityDataAccessor<String> part : PARTS) {
            if (part.equals(key)) {
                refreshTraits();
                return;
            }
        }
    }

    private void refreshTraits() {
        String head = getPart(PartSlot.HEAD);
        String torso = getPart(PartSlot.TORSO);
        String legs = getPart(PartSlot.LEGS);
        fireproof = MobStats.type(torso).fireImmune();
        witch = hasPart("minecraft:witch", PartSlot.values());
        evoker = hasPart("minecraft:evoker", PartSlot.RIGHT_ARM, PartSlot.LEFT_ARM);
        glider = Abilities.glider(legs);
        swimmer = Abilities.swimmer(torso);
        climber = Abilities.climber(legs);
        jumper = Abilities.jumper(legs);
        headAbility = Abilities.of(PartKind.HEAD, head);
        ambientSound = HeadSounds.ambient(head);
        hurtSound = HeadSounds.find(head, "hurt");
        deathSound = HeadSounds.find(head, "death");
    }

    // ---------------- sons da cabeca ----------------

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ambientSound;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return hurtSound != null ? hurtSound : super.getHurtSound(source);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return deathSound != null ? deathSound : super.getDeathSound();
    }

    // ---------------- ordem de ataque ----------------

    /** Ordem do cajado. Devolve false se este lacaio nao pode atacar o alvo. */
    public boolean orderAttack(LivingEntity target, Player owner) {
        if (!wantsToAttack(target, owner) || !canAttack(target)) return false;
        if (getMode() == MinionMode.STAY) setMode(MinionMode.GUARD);
        // em Proteger, a area limita a perseguicao: liberar ate o alvo morrer
        restrictTo(BlockPos.ZERO, -1);
        orderedTarget = target;
        setTarget(target);
        return true;
    }

    private void checkOrder() {
        if (orderedTarget == null || (orderedTarget.isAlive() && getTarget() == orderedTarget)) return;
        orderedTarget = null;
        if (getMode() == MinionMode.GUARD) restrictTo(guardPos, GUARD_RADIUS);
    }

    /** Parado e apanhando: passa a proteger o lugar. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isInvulnerableTo(source) && getMode() == MinionMode.STAY
                && source.getEntity() instanceof LivingEntity attacker && !isOwnedBy(attacker)) {
            setMode(MinionMode.GUARD);
        }
        return super.hurt(source, amount);
    }

    // ---------------- salvar e carregar ----------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        for (PartSlot slot : PartSlot.values()) tag.putString("Part" + slot.ordinal(), getPart(slot));
        tag.putInt("Mode", getMode().ordinal());
        tag.putLong("GuardPos", guardPos.asLong());
        tag.putInt("Souls", souls);
        if (!saddle.isEmpty()) tag.put("Saddle", saddle.save(new CompoundTag()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (PartSlot slot : PartSlot.values()) {
            String key = "Part" + slot.ordinal();
            if (tag.contains(key)) setPart(slot, tag.getString(key));
        }
        MinionMode mode = tag.contains("Mode") ? MinionMode.byId(tag.getInt("Mode"))
                : isOrderedToSit() ? MinionMode.STAY : MinionMode.FOLLOW;
        entityData.set(MODE, mode.ordinal());
        guardPos = BlockPos.of(tag.getLong("GuardPos"));
        if (mode == MinionMode.GUARD) restrictTo(guardPos, GUARD_RADIUS);
        souls = tag.getInt("Souls");
        setSaddle(ItemStack.of(tag.getCompound("Saddle")));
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
