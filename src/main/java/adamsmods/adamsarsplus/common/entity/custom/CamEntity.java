package adamsmods.adamsarsplus.common.entity.custom;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.common.entity.DetonateProjectile;
import adamsmods.adamsarsplus.common.glyphs.augment_glyph.*;
import adamsmods.adamsarsplus.common.glyphs.effect_glyph.*;
import adamsmods.adamsarsplus.common.glyphs.method_glyph.PropagateDetonate;
import adamsmods.adamsarsplus.util.BossSpells;
import com.hollingsworth.arsnouveau.api.spell.EntitySpellResolver;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hollingsworth.arsnouveau.common.spell.augment.*;
import com.hollingsworth.arsnouveau.common.spell.effect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import adamsmods.adamsarsplus.util.BossCombatRules.Style;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import adamsmods.adamsarsplus.event.Projection;
import adamsmods.adamsarsplus.registry.ModPotions;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.function.Supplier;

import static adamsmods.adamsarsplus.registry.ModEntities.CAM_ENTITY;
import static adamsmods.adamsarsplus.registry.ModPotions.LEAP_FATIGUE_EFFECT;
import static adamsmods.adamsarsplus.registry.ModPotions.LIGHTNING_STEPS_EFFECT;
import static adamsmods.adamsarsplus.util.BossSpells.getSpell;
import static net.minecraft.world.effect.MobEffects.REGENERATION;

public class CamEntity extends Monster implements RangedAttackMob {

    public static final EntityDataAccessor<Boolean> ATTACKING_AA =
            SynchedEntityData.defineId(CamEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> ATTACKING_AB =
            SynchedEntityData.defineId(CamEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> ATTACKING_B =
            SynchedEntityData.defineId(CamEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> CASTING =
            SynchedEntityData.defineId(CamEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> CASTING_DOMAIN =
            SynchedEntityData.defineId(CamEntity.class, EntityDataSerializers.BOOLEAN);

    public int attackAACooldown;
    public int attackABCooldown;
    public int attackBCooldown;
    public int castingCooldown;
    public int castingBCooldown;
    public int castingCCooldown;
    public int domainCooldown;

    public int blinkCooldown;

    private final ServerBossEvent bossEvent;

    public CamEntity(EntityType<? extends Monster> pEntityType, Level pLevel){
        super(pEntityType, pLevel);

        this.bossEvent = (ServerBossEvent)(new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        this.moveControl = new BossFlight(this, Style.CAM, this::chooseSpell);
    }

    public CamEntity(Level pLevel){
        this(CAM_ENTITY.get(), pLevel);
    }

    public final AnimationState idleAnimationState = new AnimationState();
    private int idleAnimationTimeout = 0;

    public final AnimationState attackAAAnimationState = new AnimationState();
    public int attackAAAnimationTimeout = 0;

    public final AnimationState attackABAnimationState = new AnimationState();
    public int attackABAnimationTimeout = 0;

    public final AnimationState attackBAnimationState = new AnimationState();
    public int attackBAnimationTimeout = 0;

    public final AnimationState castingAnimationState = new AnimationState();
    public int castingAnimationTimeout = 0;

    public final AnimationState castDomainAnimationState = new AnimationState();
    public int castDomainAnimationTimeout = 0;

    @Override
    public void tick() {
        super.tick();
        this.setNoGravity(true);

        if(this.hasEffect(LEAP_FATIGUE_EFFECT)){
            this.addEffect(new MobEffectInstance(LIGHTNING_STEPS_EFFECT, 100, 0, false, false));
        }

        if(attackAACooldown > 0) {
            attackAACooldown--;
        }
        if(attackABCooldown > 0) {
            attackABCooldown--;
        }
        if(attackBCooldown > 0) {
            attackBCooldown--;
        }
        if(castingCooldown > 0) {
            castingCooldown--;
        }
        if(castingBCooldown > 0) {
            castingBCooldown--;
        }
        if(castingCCooldown > 0) {
            castingCCooldown--;
        }
        if(domainCooldown > 0) {
            domainCooldown--;
        }
        if(blinkCooldown > 0) {
            blinkCooldown--;
        }

        if(this.level().isClientSide()) {
            setupAnimationStates();
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if(this.hasEffect(REGENERATION)){
            this.addEffect(new MobEffectInstance(REGENERATION, 20, 0, false, false));
        }
    }

    private void setupAnimationStates() {
        if(this.idleAnimationTimeout <= 0) {
            this.idleAnimationTimeout = this.random.nextInt(40) + 80;
            this.idleAnimationState.start(this.tickCount);
        } else {
            --this.idleAnimationTimeout;
        }

        //Attack AA Animation control
        if(this.isAttackingAA() && attackAAAnimationTimeout <= 0) {
            attackAAAnimationTimeout = 20;
            attackAAAnimationState.start(this.tickCount);
        } else {
            --this.attackAAAnimationTimeout;
        }
        if(!this.isAttackingAA()) {
            attackAAAnimationState.stop();
            attackAAAnimationTimeout = 0;
        }

        //Attack AB Animation control
        if(this.isAttackingAB() && attackABAnimationTimeout <= 0) {
            attackABAnimationTimeout = 20;
            attackABAnimationState.start(this.tickCount);
        } else {
            --this.attackABAnimationTimeout;
        }
        if(!this.isAttackingAB()) {
            attackABAnimationState.stop();
            attackABAnimationTimeout = 0;
        }

        //Attack B Animation control
        if(this.isAttackingB() && attackBAnimationTimeout <= 0) {
            attackBAnimationTimeout = 15;
            attackBAnimationState.start(this.tickCount);
        } else {
            --this.attackBAnimationTimeout;
        }
        if(!this.isAttackingB()) {
            attackBAnimationState.stop();
            attackBAnimationTimeout = 0;
        }

        //Casting Animation control
        if(this.isCasting() && castingAnimationTimeout <= 0) {
            castingAnimationTimeout = 27;
            castingAnimationState.start(this.tickCount);
        } else {
            --this.castingAnimationTimeout;
        }
        if(!this.isCasting()) {
            castingAnimationState.stop();
        }

        //Domain Animation Control
        if(this.isUsingDomain() && castDomainAnimationTimeout <= 0) {
            castDomainAnimationTimeout = 20;
            castDomainAnimationState.start(this.tickCount);
        } else {
            --this.castDomainAnimationTimeout;
        }
        if(!this.isUsingDomain()) {
            castDomainAnimationState.stop();
        }

    }

    @Override
    protected void updateWalkAnimation(float pPartialTick) {
        float f;
        if(this.getPose() == Pose.STANDING) {
            f = Math.min(pPartialTick * 6F, 1F);
        } else {
            f = 0f;
        }

        this.walkAnimation.update(f, 0.2f);
    }


    public void setAttackingAA(boolean attackingAA) { this.entityData.set(ATTACKING_AA, attackingAA); }
    public boolean isAttackingAA(){ return this.entityData.get(ATTACKING_AA); }

    public void setAttackingAB(boolean attackingAB) { this.entityData.set(ATTACKING_AB, attackingAB); }
    public boolean isAttackingAB(){ return this.entityData.get(ATTACKING_AB); }

    public void setAttackingB(boolean attackingB) { this.entityData.set(ATTACKING_B, attackingB); }
    public boolean isAttackingB(){ return this.entityData.get(ATTACKING_B); }

    public void setCasting(boolean casting) { this.entityData.set(CASTING, casting); }
    public boolean isCasting(){ return this.entityData.get(CASTING); }

    public void setUsingDomain(boolean usingDomain) { this.entityData.set(CASTING_DOMAIN, usingDomain); }
    public boolean isUsingDomain(){ return this.entityData.get(CASTING_DOMAIN); }


    public void startSeenByPlayer(ServerPlayer pPlayer) {
        super.startSeenByPlayer(pPlayer);
        this.bossEvent.addPlayer(pPlayer);
    }

    public void stopSeenByPlayer(ServerPlayer pPlayer) {
        super.stopSeenByPlayer(pPlayer);
        this.bossEvent.removePlayer(pPlayer);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder pBuilder) {
        super.defineSynchedData(pBuilder);
        pBuilder.define(ATTACKING_AA, false);
        pBuilder.define(ATTACKING_AB, false);
        pBuilder.define(ATTACKING_B, false);
        pBuilder.define(CASTING, false);

        pBuilder.define(CASTING_DOMAIN, false);
    }

    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);

        tag.putInt("attackaa", attackAACooldown);
        tag.putInt("attackab", attackABCooldown);
        tag.putInt("attackb", attackBCooldown);
        tag.putInt("casting", castingCooldown);
        tag.putInt("castingb", castingBCooldown);
        tag.putInt("castingc", castingCCooldown);
        tag.putInt("domain", domainCooldown);
        tag.putInt("blink", blinkCooldown);

    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.LAVA) || source.is(DamageTypes.FALL) || source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypes.ON_FIRE))
            return false;

        if(this.blinkCooldown <= 0){
            if(source.is(DamageTypes.IN_WALL)){
                this.teleportRelative(0,8,0);
            } else if(!this.level().isClientSide()) {
                performSpellSelf(this, camBlinkSpell, camColor);
            }

            this.blinkCooldown = random.nextInt(160) + 40;

            return super.hurt(source, amount);
        }

        return super.hurt(source, amount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);

        this.attackAACooldown = tag.getInt("attackaa");
        this.attackABCooldown = tag.getInt("attackab");
        this.attackBCooldown = tag.getInt("attackb");
        this.castingCooldown = tag.getInt("casting");
        this.castingBCooldown = tag.getInt("castingb");
        this.castingCCooldown = tag.getInt("castingc");
        this.domainCooldown = tag.getInt( "domain");

        this.blinkCooldown = tag.getInt( "blink");

        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    public void setCustomName(@javax.annotation.Nullable Component pName) {
        super.setCustomName(pName);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    protected void registerGoals(){
        this.goalSelector.addGoal(0, new FloatGoal(this));

        this.goalSelector.addGoal(1, new ProjectionDash());
        this.goalSelector.addGoal(1, new CamAttackGoalAB(this, 1.5D, true, () -> attackABCooldown != 0));
        this.goalSelector.addGoal(2, new CamDomainGoal(this, 1.0D, 20f, () -> domainCooldown <= 0, 0, 13));
        this.goalSelector.addGoal(2, new CamCastingGoalB(this, 1.0D, 35f, () -> castingBCooldown <= 0, 0, 12));
        this.goalSelector.addGoal(2, new CamCastingGoalC(this, 1.0D, 35f, () -> castingCCooldown <= 0, 0, 12));

        this.goalSelector.addGoal(3, new CamCastingGoalA(this, 1.0D, 35f, () -> castingCooldown <= 0, 0, 12));
        this.goalSelector.addGoal(3, new CamAttackGoalB(this, 1.0D, true, () -> attackBCooldown <= 0));
        this.goalSelector.addGoal(4, new CamAttackGoalAA(this, 1.3D, true, () -> true));

        this.goalSelector.addGoal(7, new CamEntityRandomMoveGoal());
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, (new HurtByTargetGoal(this, new Class[0])).setAlertOthers(new Class[0]));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, false));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, RyanEntity.class, false));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, CadeEntity.class, false));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, NickEntity.class, false));
      //this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, CamEntity.class, false));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, MattEntity.class, false));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, JoshEntity.class, false));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AdamEntity.class, false));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Villager.class, false));

    }

    // Bosses survive distance despawning, including older saves without PersistenceRequired.
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 925D)
                .add(Attributes.ARMOR, 20D)
                .add(Attributes.ATTACK_DAMAGE, (double)15.0F)
                .add(Attributes.MOVEMENT_SPEED, (double)0.75F)
                .add(Attributes.FLYING_SPEED, (double)0.75F)
                .add(Attributes.FOLLOW_RANGE, (double)70.0F)
                .add(Attributes.ATTACK_KNOCKBACK, (double)1.0F)
                .add(Attributes.KNOCKBACK_RESISTANCE, (double)0.5F)
                .add(Attributes.ARMOR_TOUGHNESS, (double) 12D);
    }

    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor pLevel, DifficultyInstance pDifficulty, MobSpawnType pReason, @javax.annotation.Nullable SpawnGroupData pSpawnData, @javax.annotation.Nullable CompoundTag pDataTag) {
        this.populateDefaultEquipmentSlots(pLevel.getRandom(), pDifficulty);
        return super.finalizeSpawn(pLevel, pDifficulty, pReason, pSpawnData);
    }

    protected void populateDefaultEquipmentSlots(RandomSource pRandom, DifficultyInstance pDifficulty) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
    }

    private ParticleColor camColor = new ParticleColor(255, 255, 255);

    public Spell camBlinkSpell = getSpell("Camr", "Blink");

    @Override
    public void performRangedAttack(LivingEntity entity, float p_82196_2_) {

    }

    public void performSpellSelf(LivingEntity entity, Spell spell, ParticleColor color){
        EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell, entity, new LivingCaster(entity)).withColors(color));

        resolver.onResolveEffect(entity.level(), new EntityHitResult(entity));
    }

    // Goals and Movement
    private final class ProjectionDash extends Goal {
        private int ready;
        private Vec3 end;

        ProjectionDash() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() {
            if (tickCount < ready || !flight().freeToReact() || attackABCooldown > 0
                    || isPassenger() || Projection.active(CamEntity.this) || hasEffect(ModPotions.PROJECTION_STUN)
                    || !BossFlight.visible(CamEntity.this)) return false;
            LivingEntity enemy = getTarget();
            double range = distanceTo(enemy);
            if (range < 4 && !BossFlight.danger(CamEntity.this, 8)) return false;
            ready = tickCount + 12;
            end = flight().dashEnd(enemy);
            return end != null;
        }

        @Override public void start() {
            ready = tickCount + 100;
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            Vec3 eye = end.add(0, getEyeHeight(), 0);
            var aim = net.minecraft.world.phys.BlockHitResult.miss(eye, net.minecraft.core.Direction.UP,
                    net.minecraft.core.BlockPos.containing(eye));
            Projection.begin(CamEntity.this, aim, 6, 6, 8, 0, ignored -> false);
        }

        @Override public boolean canContinueToUse() {
            return Projection.active(CamEntity.this) || hasEffect(ModPotions.PROJECTION_STUN);
        }
    }

    private BossFlight flight() {
        return (BossFlight) getMoveControl();
    }

    private int chooseSpell() {
        return flight().choose(castingCooldown, castingBCooldown, castingCCooldown);
    }

    class CamEntityRandomMoveGoal extends Goal {
        public CamEntityRandomMoveGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        public boolean canUse() {
            return CamEntity.this.getTarget() == null && !CamEntity.this.getMoveControl().hasWanted() && CamEntity.this.random.nextInt(reducedTickDelay(7)) == 0;
        }

        public boolean canContinueToUse() {
            return false;
        }

        public void tick() {
            BlockPos $$0 = CamEntity.this.blockPosition();

            for(int $$1 = 0; $$1 < 3; ++$$1) {
                BlockPos $$2 = $$0.offset(CamEntity.this.random.nextInt(15) - 7, CamEntity.this.random.nextInt(11) - 5, CamEntity.this.random.nextInt(15) - 7);
                if (CamEntity.this.level().isEmptyBlock($$2)) {
                    CamEntity.this.moveControl.setWantedPosition((double)$$2.getX() + (double)0.5F, (double)$$2.getY() + (double)0.5F, (double)$$2.getZ() + (double)0.5F, (double)0.25F);
                    if (CamEntity.this.getTarget() == null) {
                        CamEntity.this.getLookControl().setLookAt((double)$$2.getX() + (double)0.5F, (double)$$2.getY() + (double)0.5F, (double)$$2.getZ() + (double)0.5F, 180.0F, 20.0F);
                    }
                    break;
                }
            }
        }
    }

    class CamAttackGoalAA extends MeleeAttackGoal {
        // Reach in blocks (entity-position distance). Edit independently for this goal.
        public double meleeReach = Math.sqrt((double)(this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + 0.6F + 5.0F));

        @Override
        protected boolean canPerformAttack(LivingEntity target) {
            return target.isAlive()
                    && this.mob.distanceToSqr(target) <= this.getAttackReachSqr(target)
                    && this.mob.getSensing().hasLineOfSight(target);
        }

        private final CamEntity entity;

        private int totalAnimation = 15;
        private int attackDelay = 10;
        private int ticksUntilNextAttack = 10;
        private boolean swinging;
        private int attackTicks;
        private LivingEntity attackTarget;
        private double speedModifier;

        Supplier<Boolean> canUse;
        boolean done;

        public CamAttackGoalAA(PathfinderMob pMob, double pSpeedModifier, boolean pFollowingTargetEvenIfNotSeen, Supplier<Boolean> canUse) {
            super(pMob, pSpeedModifier, pFollowingTargetEvenIfNotSeen);
            entity = ((CamEntity) pMob);
            this.canUse = canUse;
            this.setFlags(EnumSet.of(Flag.MOVE));
            this.speedModifier = pSpeedModifier;
        }

        public void start() {
            this.swinging = false;
            flight().melee(true);
            this.attackTicks = 0;
            this.attackTarget = null;
            this.done = false;
            this.mob.setAggressive(true);
            attackDelay = 10;
            ticksUntilNextAttack = 10;

            LivingEntity $$0 = CamEntity.this.getTarget();
            if ($$0 != null) {
                Vec3 $$1 = $$0.getEyePosition();
                CamEntity.this.moveControl.setWantedPosition($$1.x, $$1.y - 1, $$1.z, speedModifier);
            }
        }

        private ParticleColor CamColor = new ParticleColor(255, 255, 255);

        public Spell CamAttackSpell = getSpell("Camr", "AttackingAA");

        public boolean canUse() {
            return (Boolean)this.canUse.get() && this.mob.getTarget() != null;
        }

        public boolean canContinueToUse() {
            return !this.done && this.mob.getTarget() != null
                    && this.mob.getTarget().isAlive() && (this.swinging || this.canUse());
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity pEnemy) {
            if (this.done) {
                return;
            }
            if (!this.swinging) {
                if (!this.canPerformAttack(pEnemy)) {
                    return;
                }
                this.swinging = true;
                flight().committed(true);
                this.attackTarget = pEnemy;
                this.attackTicks = 0;
            }
            pEnemy = this.attackTarget;
            this.attackTicks++;
            this.ticksUntilNextAttack = this.attackDelay - this.attackTicks;
            // Resolve each hit once; losing reach does not cancel the swing.


                if(isTimeToStartAttackAnimation()) {
                    entity.setAttackingAA(true);
                }

                if(isTimeToAttack() && this.canPerformAttack(pEnemy)) {
                    this.mob.getLookControl().setLookAt(pEnemy.getX(), pEnemy.getY(), pEnemy.getZ());
                    if (this.canPerformAttack(pEnemy)) {
                        performAttack(pEnemy);
                        performSpellAttack(this.mob, CamAttackSpell, CamColor, pEnemy);

                        this.entity.attackABCooldown = 50;
                    } else {

                    }
                }

            if (this.attackTicks >= this.totalAnimation) {
                this.done = true;
            }
        }

        private boolean isEnemyWithinAttackDistance(LivingEntity pEnemy, double pDistToEnemySqr) {
            return pDistToEnemySqr <= this.getAttackReachSqr(pEnemy);
        }

        private boolean isEnemyWithinTrueAttackDistance(LivingEntity pEnemy, double pDistToEnemySqr) {
            return pDistToEnemySqr <= this.getAttackTrueReachSqr(pEnemy);
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(attackDelay);
        }


        protected boolean isTimeToAttack() {
            return this.attackTicks == this.attackDelay;
        }

        protected boolean isTimeToStartAttackAnimation() {
            return this.attackTicks == 1;
        }

        public int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        protected double getAttackReachSqr(LivingEntity pAttackTarget) {
            return meleeReach * meleeReach;
        }

        protected double getAttackTrueReachSqr(LivingEntity pAttackTarget) {
            return (double)(this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + pAttackTarget.getBbWidth() + 5.0F);
        }

        protected void performAttack(LivingEntity pEnemy) {
            this.mob.swing(InteractionHand.MAIN_HAND);
            this.mob.doHurtTarget(pEnemy);

        }

        void performSpellAttack(LivingEntity entity, Spell spell, ParticleColor color, LivingEntity enemy){
            EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell, entity, new LivingCaster(entity)).withColors(color));

            resolver.onResolveEffect(entity.level(), new EntityHitResult(enemy));
        }

        public void stop() {
            this.swinging = false;
            flight().melee(false);
            this.attackTicks = 0;
            this.attackTarget = null;
            entity.setAttackingAA(false);
            this.done = false;
            super.stop();
        }

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public void tick() {
            LivingEntity $$0 = CamEntity.this.getTarget();
            if ($$0 != null) {
                double $$1 = CamEntity.this.distanceToSqr($$0);
                if ($$1 < (double)9.0F) {
                    Vec3 $$2 = $$0.getEyePosition();
                    CamEntity.this.moveControl.setWantedPosition($$2.x, $$2.y - 1, $$2.z, speedModifier);
                }

                this.checkAndPerformAttack($$0);
            }
        }
            @Override
        public boolean isInterruptable() {
            return !this.swinging;
        }
    }

    class CamAttackGoalAB extends MeleeAttackGoal {
        // Reach in blocks (entity-position distance). Edit independently for this goal.
        public double meleeReach = Math.sqrt((double)(this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + 0.6F + 6.0F));

        @Override
        protected boolean canPerformAttack(LivingEntity target) {
            return target.isAlive()
                    && this.mob.distanceToSqr(target) <= this.getAttackReachSqr(target)
                    && this.mob.getSensing().hasLineOfSight(target);
        }

        private final CamEntity entity;

        private int totalAnimation = 15;
        private int attackDelay = 10;
        private int ticksUntilNextAttack = 10;
        private boolean swinging;
        private int attackTicks;
        private LivingEntity attackTarget;
        private double speedModifier;

        Supplier<Boolean> canUse;
        boolean done;

        public CamAttackGoalAB(PathfinderMob pMob, double pSpeedModifier, boolean pFollowingTargetEvenIfNotSeen, Supplier<Boolean> canUse) {
            super(pMob, pSpeedModifier, pFollowingTargetEvenIfNotSeen);
            entity = ((CamEntity) pMob);
            this.canUse = canUse;
            this.setFlags(EnumSet.of(Flag.MOVE));
            this.speedModifier = pSpeedModifier;
        }

        public void start() {
            this.swinging = false;
            flight().melee(true);
            this.attackTicks = 0;
            this.attackTarget = null;
            this.done = false;
            this.mob.setAggressive(true);
            attackDelay = 10;
            ticksUntilNextAttack = 10;

            LivingEntity $$0 = CamEntity.this.getTarget();
            if ($$0 != null) {
                Vec3 $$1 = $$0.getEyePosition();
                CamEntity.this.moveControl.setWantedPosition($$1.x, $$1.y - 1, $$1.z, speedModifier);
            }
        }

        private ParticleColor CamColor = new ParticleColor(255, 255, 255);

        public Spell camAttackABSpell = getSpell("Camr", "AttackingAB");

        public boolean canUse() {
            return (Boolean)this.canUse.get() && this.mob.getTarget() != null;
        }

        public boolean canContinueToUse() {
            return !this.done && this.mob.getTarget() != null
                    && this.mob.getTarget().isAlive() && (this.swinging || this.canUse());
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity pEnemy) {
            if (this.done) {
                return;
            }
            if (!this.swinging) {
                if (!this.canPerformAttack(pEnemy)) {
                    return;
                }
                this.swinging = true;
                flight().committed(true);
                this.attackTarget = pEnemy;
                this.attackTicks = 0;
            }
            pEnemy = this.attackTarget;
            this.attackTicks++;
            this.ticksUntilNextAttack = this.attackDelay - this.attackTicks;
            // Resolve each hit once; losing reach does not cancel the swing.


                if(isTimeToStartAttackAnimation()) {
                    entity.setAttackingAB(true);
                }

                if(isTimeToAttack() && this.canPerformAttack(pEnemy)) {
                    this.mob.getLookControl().setLookAt(pEnemy.getX(), pEnemy.getY(), pEnemy.getZ());
                    if (this.canPerformAttack(pEnemy)) {
                        performAttack(pEnemy);
                        performSpellAttack(this.mob, camAttackABSpell, CamColor, pEnemy);
                    } else {

                    }
                }

            if (this.attackTicks >= this.totalAnimation) {
                this.done = true;
            }
        }

        private boolean isEnemyWithinAttackDistance(LivingEntity pEnemy, double pDistToEnemySqr) {
            return pDistToEnemySqr <= this.getAttackReachSqr(pEnemy);
        }

        private boolean isEnemyWithinTrueAttackDistance(LivingEntity pEnemy, double pDistToEnemySqr) {
            return pDistToEnemySqr <= this.getAttackTrueReachSqr(pEnemy);
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(attackDelay);
        }


        protected boolean isTimeToAttack() {
            return this.attackTicks == this.attackDelay;
        }

        protected boolean isTimeToStartAttackAnimation() {
            return this.attackTicks == 1;
        }

        public int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        protected double getAttackReachSqr(LivingEntity pAttackTarget) {
            return meleeReach * meleeReach;
        }

        protected double getAttackTrueReachSqr(LivingEntity pAttackTarget) {
            return (double)(this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + pAttackTarget.getBbWidth() + 6.0F);
        }

        protected void performAttack(LivingEntity pEnemy) {
            this.mob.swing(InteractionHand.MAIN_HAND);
            this.mob.doHurtTarget(pEnemy);

        }

        void performSpellAttack(LivingEntity entity, Spell spell, ParticleColor color, LivingEntity enemy){
            EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell, entity, new LivingCaster(entity)).withColors(color));

            resolver.onResolveEffect(entity.level(), new EntityHitResult(enemy));
            this.entity.attackABCooldown = 0;
        }

        public void stop() {
            this.swinging = false;
            flight().melee(false);
            this.attackTicks = 0;
            this.attackTarget = null;
            entity.setAttackingAB(false);
            this.done = false;
            super.stop();
        }

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public void tick() {
            LivingEntity $$0 = CamEntity.this.getTarget();
            if ($$0 != null) {
                double $$1 = CamEntity.this.distanceToSqr($$0);
                if ($$1 < (double)9.0F) {
                    Vec3 $$2 = $$0.getEyePosition();
                    CamEntity.this.moveControl.setWantedPosition($$2.x, $$2.y - 1, $$2.z, speedModifier);
                }

                this.checkAndPerformAttack($$0);
            }
        }
            @Override
        public boolean isInterruptable() {
            return !this.swinging;
        }
    }

    class CamAttackGoalB extends MeleeAttackGoal {
        // Reach in blocks (entity-position distance). Edit independently for this goal.
        public double meleeReach = Math.sqrt((double)(this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + 0.6F + 5.0F));

        @Override
        protected boolean canPerformAttack(LivingEntity target) {
            return target.isAlive()
                    && this.mob.distanceToSqr(target) <= this.getAttackReachSqr(target)
                    && this.mob.getSensing().hasLineOfSight(target);
        }

        private final CamEntity entity;

        private int totalAnimation = 15;
        private int attackDelay = 6;
        private int ticksUntilNextAttack = 6;
        private boolean swinging;
        private int attackTicks;
        private LivingEntity attackTarget;
        private double speedModifier;

        Supplier<Boolean> canUse;
        boolean done;

        public CamAttackGoalB(PathfinderMob pMob, double pSpeedModifier, boolean pFollowingTargetEvenIfNotSeen, Supplier<Boolean> canUse) {
            super(pMob, pSpeedModifier, pFollowingTargetEvenIfNotSeen);
            entity = ((CamEntity) pMob);
            this.canUse = canUse;
            this.setFlags(EnumSet.of(Flag.MOVE));
            this.speedModifier = pSpeedModifier;
        }

        public void start() {
            this.swinging = false;
            flight().melee(true);
            this.attackTicks = 0;
            this.attackTarget = null;
            this.done = false;
            this.mob.setAggressive(true);
            attackDelay = 6;
            ticksUntilNextAttack = 6;

            LivingEntity $$0 = CamEntity.this.getTarget();
            if ($$0 != null) {
                Vec3 $$1 = $$0.getEyePosition();
                CamEntity.this.moveControl.setWantedPosition($$1.x, $$1.y - 1, $$1.z, speedModifier);
            }
        }

        private ParticleColor camColor = new ParticleColor(255, 255, 255);

        public Spell camAttackB1Spell = getSpell("Camr", "AttackingBA");
        public Spell camAttackB2Spell = getSpell("Camr", "AttackingBB");
        public Spell camAttackB3Spell = getSpell("Camr", "AttackingBC");

        public boolean canUse() {
            return (Boolean)this.canUse.get() && this.mob.getTarget() != null;
        }

        public boolean canContinueToUse() {
            return !this.done && this.mob.getTarget() != null
                    && this.mob.getTarget().isAlive() && (this.swinging || this.canUse());
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity pEnemy) {
            if (this.done) {
                return;
            }
            if (!this.swinging) {
                if (!this.canPerformAttack(pEnemy)) {
                    return;
                }
                this.swinging = true;
                flight().committed(true);
                this.attackTarget = pEnemy;
                this.attackTicks = 0;
            }
            pEnemy = this.attackTarget;
            this.attackTicks++;
            this.ticksUntilNextAttack = this.attackDelay - this.attackTicks;
            // Resolve each hit once; losing reach does not cancel the swing.


                if(isTimeToStartAttackAnimation()) {
                    entity.setAttackingB(true);
                }

                if(isTimeToAttack() && this.canPerformAttack(pEnemy)) {
                    this.mob.getLookControl().setLookAt(pEnemy.getX(), pEnemy.getY(), pEnemy.getZ());
                    if (this.canPerformAttack(pEnemy)) {
                        performAttack(pEnemy);

                    } else {

                    }
                }

            if (this.attackTicks >= this.totalAnimation) {
                this.done = true;
            }
        }

        private boolean isEnemyWithinAttackDistance(LivingEntity pEnemy, double pDistToEnemySqr) {
            return pDistToEnemySqr <= this.getAttackReachSqr(pEnemy);
        }

        private boolean isEnemyWithinTrueAttackDistance(LivingEntity pEnemy, double pDistToEnemySqr) {
            return pDistToEnemySqr <= this.getAttackTrueReachSqr(pEnemy);
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(attackDelay);
        }


        protected boolean isTimeToAttack() {
            return this.attackTicks == this.attackDelay;
        }

        protected boolean isTimeToStartAttackAnimation() {
            return this.attackTicks == 1;
        }

        public int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        protected double getAttackReachSqr(LivingEntity pAttackTarget) {
            return meleeReach * meleeReach;
        }

        protected double getAttackTrueReachSqr(LivingEntity pAttackTarget) {
            return (double)(this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + pAttackTarget.getBbWidth() + 5.0F);
        }

        protected void performAttack(LivingEntity pEnemy) {
            this.resetAttackCooldown();
            this.mob.swing(InteractionHand.MAIN_HAND);
            this.mob.doHurtTarget(pEnemy);

            if(pEnemy.isBlocking()){
                performSpellAttack(this.mob, camAttackB1Spell, camAttackB3Spell, camColor, pEnemy);
            }
            else{
                performSpellAttack(this.mob, camAttackB1Spell, camAttackB2Spell, camColor, pEnemy);
            }
        }

        void performSpellAttack(LivingEntity entity, Spell spell1, Spell spell2, ParticleColor color, LivingEntity enemy){
            EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell1, entity, new LivingCaster(entity)).withColors(color));
            resolver.onResolveEffect(entity.level(), new EntityHitResult(enemy));

            EntitySpellResolver resolver2 = new EntitySpellResolver(new SpellContext(entity.level(), spell2, entity, new LivingCaster(entity)).withColors(color));
            resolver2.onResolveEffect(entity.level(), new EntityHitResult(enemy));

            this.entity.attackBCooldown = random.nextInt(200) + 200;
        }

        public void stop() {
            this.swinging = false;
            flight().melee(false);
            this.attackTicks = 0;
            this.attackTarget = null;
            entity.setAttackingB(false);
            this.done = false;
            super.stop();
        }

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public void tick() {
            LivingEntity $$0 = CamEntity.this.getTarget();
            if ($$0 != null) {
                double $$1 = CamEntity.this.distanceToSqr($$0);
                if ($$1 < (double)9.0F) {
                    Vec3 $$2 = $$0.getEyePosition();
                    CamEntity.this.moveControl.setWantedPosition($$2.x, $$2.y - 1, $$2.z, speedModifier);
                }
                this.checkAndPerformAttack($$0);
            }
        }
            @Override
        public boolean isInterruptable() {
            return !this.swinging;
        }
    }

    public class CamCastingGoalA<T extends Mob & RangedAttackMob> extends Goal {
        CamEntity CamEntity;

        private final double speedModifier;
        boolean hasAnimated;
        int animatedTicks;
        int delayTicks;
        int animId;
        boolean done;

        Supplier<Boolean> canUse;

        private int attackDelay = 12;
        private int ticksUntilNextAttack = 12;
        private int totalAnimation = 20;
        private boolean shouldCountTillNextAttack = false;

        public CamCastingGoalA(CamEntity entity, double speed, float attackRange, Supplier<Boolean> canUse, int animId, int delayTicks) {
            this.CamEntity = entity;
            this.speedModifier = speed;
            this.canUse = canUse;
            this.animId = animId;
            this.delayTicks = delayTicks;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));

        }
        private ParticleColor camColor = new ParticleColor(255, 255, 255);

        public Spell camCastSpell = getSpell("Camr", "CastingA");

        void performCastAttack(LivingEntity entity, Spell spell, ParticleColor color){
            EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell, entity, new LivingCaster(entity)).withColors(color));
            DetonateProjectile projectileSpell = new DetonateProjectile(entity.level(), resolver);

            BossFlight.shoot(projectileSpell, CamEntity.this, 1.0f);

            if (!spell.isEmpty()) {
                BossSpells.applyStyle(projectileSpell, spell);
            }

            entity.level().addFreshEntity(projectileSpell);

            this.CamEntity.castingCooldown = random.nextInt(180) + 120;
        }

        public boolean canUse() {
            return this.canUse.get() && chooseSpell() == 0;
        }

        public boolean canContinueToUse() {
            return !this.done && this.canUse.get() && BossFlight.visible(CamEntity.this);
        }

        public void start() {
            super.start();
            this.CamEntity.setAggressive(true);
            attackDelay = 12;
            ticksUntilNextAttack = 12;

            flight().beginSpell(0, this.speedModifier);
        }

        public void stop() {
            flight().endCast(this.done);
            super.stop();
            this.CamEntity.setCasting(false);
            this.CamEntity.setAggressive(false);
            this.animatedTicks = 0;
            this.done = false;
            this.hasAnimated = false;
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(attackDelay);
        }

        protected void resetAttackLoopCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(totalAnimation);
        }

        protected boolean isTimeToAttack() {
            return this.ticksUntilNextAttack <= 0;
        }

        protected boolean isTimeToStartAttackAnimation() {
            return this.ticksUntilNextAttack <= attackDelay;
        }

        public int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        public void tick() {
            LivingEntity livingentity = this.CamEntity.getTarget();
            if (livingentity != null) {
                if (BossFlight.visible(CamEntity.this)) {
                    shouldCountTillNextAttack = true;
                    this.CamEntity.getLookControl().setLookAt(livingentity);

                    if(isTimeToStartAttackAnimation()) {
                        CamEntity.setCasting(true);
                    }

                    if(isTimeToAttack()) {
                        performCastAttack(this.CamEntity, camCastSpell, camColor);
                        this.done = true;
                        resetAttackLoopCooldown();
                    }

                } else {
                    resetAttackCooldown();
                    shouldCountTillNextAttack = false;
                    CamEntity.setCasting(false);
                    CamEntity.castingAnimationTimeout = 0;
                }

            }

            if(shouldCountTillNextAttack){
                this.ticksUntilNextAttack = Math.max(this.ticksUntilNextAttack - 1, 0);
            }

        }

    }

    public class CamCastingGoalB<T extends Mob & RangedAttackMob> extends Goal {
        CamEntity CamEntity;

        private final double speedModifier;
        boolean hasAnimated;
        int animatedTicks;
        int delayTicks;
        int animId;
        boolean done;

        Supplier<Boolean> canUse;

        private int attackDelay = 12;
        private int ticksUntilNextAttack = 12;
        private int totalAnimation = 20;
        private boolean shouldCountTillNextAttack = false;

        public CamCastingGoalB(CamEntity entity, double speed, float attackRange, Supplier<Boolean> canUse, int animId, int delayTicks) {
            this.CamEntity = entity;
            this.speedModifier = speed;
            this.canUse = canUse;
            this.animId = animId;
            this.delayTicks = delayTicks;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));

        }
        private ParticleColor camColor = new ParticleColor(255, 255, 255);

        public Spell camCastSpell = getSpell("Camr", "CastingB");

        void performCastAttack(LivingEntity entity, Spell spell, ParticleColor color){
            EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell, entity, new LivingCaster(entity)).withColors(color));
            this.CamEntity.castingBCooldown = random.nextInt(300) + 300;

            int time = 75;


            AdamsArsPlus.setInterval(() -> {
                if (!BossFlight.visible(CamEntity.this)) return;
                if(CamEntity.getTarget() != null){
                    this.CamEntity.getLookControl().setLookAt(CamEntity.getTarget());
                }

                EntityProjectileSpell projectileSpell = new EntityProjectileSpell(entity.level(), resolver);
                BossFlight.shoot(projectileSpell, CamEntity.this, 1.0f);

                if (!spell.isEmpty()) {
                    BossSpells.applyStyle(projectileSpell, spell);
                }

                entity.level().addFreshEntity(projectileSpell);

            }, 15, time, () -> !this.CamEntity.isAlive());
        }

        public boolean canUse() {
            return this.canUse.get() && chooseSpell() == 1;
        }

        public boolean canContinueToUse() {
            return !this.done && this.canUse.get() && BossFlight.visible(CamEntity.this);
        }

        public void start() {
            super.start();
            this.CamEntity.setAggressive(true);
            attackDelay = 12;
            ticksUntilNextAttack = 12;

            flight().beginSpell(1, this.speedModifier);
        }

        public void stop() {
            flight().endCast(this.done);
            super.stop();
            this.CamEntity.setCasting(false);
            this.CamEntity.setAggressive(false);
            this.animatedTicks = 0;
            this.done = false;
            this.hasAnimated = false;
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(attackDelay);
        }

        protected void resetAttackLoopCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(totalAnimation);
        }

        protected boolean isTimeToAttack() {
            return this.ticksUntilNextAttack <= 0;
        }

        protected boolean isTimeToStartAttackAnimation() {
            return this.ticksUntilNextAttack <= attackDelay;
        }

        public int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        public void tick() {
            LivingEntity livingentity = this.CamEntity.getTarget();
            if (livingentity != null) {
                if (BossFlight.visible(CamEntity.this)) {
                    shouldCountTillNextAttack = true;
                    this.CamEntity.getLookControl().setLookAt(livingentity);

                    if(isTimeToStartAttackAnimation()) {
                        CamEntity.setCasting(true);
                    }

                    if(isTimeToAttack()) {
                        performCastAttack(this.CamEntity, camCastSpell, camColor);
                        this.done = true;
                        resetAttackLoopCooldown();
                    }

                } else {
                    resetAttackCooldown();
                    shouldCountTillNextAttack = false;
                    CamEntity.setCasting(false);
                    CamEntity.castingAnimationTimeout = 0;
                }

            }

            if(shouldCountTillNextAttack){
                this.ticksUntilNextAttack = Math.max(this.ticksUntilNextAttack - 1, 0);
            }
        }
    }

    public class CamCastingGoalC<T extends Mob & RangedAttackMob> extends Goal {
        CamEntity CamEntity;

        private final double speedModifier;
        boolean hasAnimated;
        int animatedTicks;
        int delayTicks;
        int animId;
        boolean done;

        Supplier<Boolean> canUse;

        private int attackDelay = 12;
        private int ticksUntilNextAttack = 12;
        private int totalAnimation = 20;
        private boolean shouldCountTillNextAttack = false;

        public CamCastingGoalC(CamEntity entity, double speed, float attackRange, Supplier<Boolean> canUse, int animId, int delayTicks) {
            this.CamEntity = entity;
            this.speedModifier = speed;
            this.canUse = canUse;
            this.animId = animId;
            this.delayTicks = delayTicks;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));

        }
        private ParticleColor camColor = new ParticleColor(255, 255, 255);

        public Spell camCastSpell = getSpell("Camr", "CastingC");

        void performCastAttack(LivingEntity entity, Spell spell, ParticleColor color){
            EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell, entity, new LivingCaster(entity)).withColors(color));

            resolver.onResolveEffect(entity.level(), new EntityHitResult(entity));

            this.CamEntity.castingCCooldown = random.nextInt(280) + 220;
        }

        public boolean canUse() {
            return this.canUse.get() && chooseSpell() == 2;
        }

        public boolean canContinueToUse() {
            return !this.done && this.canUse.get() && BossFlight.visible(CamEntity.this);
        }

        public void start() {
            super.start();
            this.CamEntity.setAggressive(true);
            attackDelay = 12;
            ticksUntilNextAttack = 12;

            flight().beginSpell(2, this.speedModifier);
        }

        public void stop() {
            flight().endCast(this.done);
            super.stop();
            this.CamEntity.setCasting(false);
            this.CamEntity.setAggressive(false);
            this.animatedTicks = 0;
            this.done = false;
            this.hasAnimated = false;
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(attackDelay);
        }

        protected void resetAttackLoopCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(totalAnimation);
        }

        protected boolean isTimeToAttack() {
            return this.ticksUntilNextAttack <= 0;
        }

        protected boolean isTimeToStartAttackAnimation() {
            return this.ticksUntilNextAttack <= attackDelay;
        }

        public int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        public void tick() {
            LivingEntity livingentity = this.CamEntity.getTarget();
            if (livingentity != null) {
                if (BossFlight.visible(CamEntity.this)) {
                    shouldCountTillNextAttack = true;
                    this.CamEntity.getLookControl().setLookAt(livingentity);

                    if(isTimeToStartAttackAnimation()) {
                        CamEntity.setCasting(true);
                    }

                    if(isTimeToAttack()) {
                        performCastAttack(this.CamEntity, camCastSpell, camColor);
                        this.done = true;
                        resetAttackLoopCooldown();
                    }

                } else {
                    resetAttackCooldown();
                    shouldCountTillNextAttack = false;
                    CamEntity.setCasting(false);
                    CamEntity.castingAnimationTimeout = 0;
                }

            }

            if(shouldCountTillNextAttack){
                this.ticksUntilNextAttack = Math.max(this.ticksUntilNextAttack - 1, 0);
            }
        }
    }

    public class CamDomainGoal<T extends Mob & RangedAttackMob> extends Goal {
        CamEntity CamEntity;

        private final double speedModifier;
        private final float attackRadiusSqr;
        private int seeTime;
        boolean hasAnimated;
        int animatedTicks;
        int delayTicks;
        int animId;
        boolean done;

        Supplier<Boolean> canUse;

        private int attackDelay = 13;
        private int ticksUntilNextAttack = 7;
        private int totalAnimation = 20;
        private boolean shouldCountTillNextAttack = false;

        public CamDomainGoal(CamEntity entity, double speed, float attackRange, Supplier<Boolean> canUse, int animId, int delayTicks) {
            this.CamEntity = entity;
            this.speedModifier = speed;
            this.canUse = canUse;
            this.animId = animId;
            this.delayTicks = delayTicks;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            this.attackRadiusSqr = attackRange * attackRange;

        }
        private ParticleColor CamColor = new ParticleColor(255, 255, 255);

        public Spell CamDomainSpell = getSpell("Camr", "DomainA");

        void performDomainAttack(LivingEntity entity, Spell spell, ParticleColor color){
            EntitySpellResolver resolver = new EntitySpellResolver(new SpellContext(entity.level(), spell, entity, new LivingCaster(entity)).withColors(color));

            resolver.onResolveEffect(entity.level(), new EntityHitResult(entity));

            this.CamEntity.domainCooldown = random.nextInt(2000) + 1000;
        }

        public boolean canUse() {
            return this.canUse.get() && flight().domainReady(CamDomainSpell);
        }

        public boolean canContinueToUse() {
            return !this.done && this.canUse.get() && flight().domainReady(CamDomainSpell);
        }

        public void start() {
            super.start();
            this.CamEntity.setAggressive(true);
            attackDelay = 13;
            ticksUntilNextAttack = 7;

            this.seeTime = 0;
            flight().beginCast(true, this.speedModifier);
        }

        public void stop() {
            flight().endCast(this.done);
            super.stop();
            this.CamEntity.setUsingDomain(false);
            this.CamEntity.setAggressive(false);
            this.animatedTicks = 0;
            this.done = false;
            this.hasAnimated = false;
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(attackDelay);
        }

        protected void resetAttackLoopCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(totalAnimation);
        }

        protected boolean isTimeToAttack() {
            return this.ticksUntilNextAttack <= 0;
        }

        protected boolean isTimeToStartAttackAnimation() {
            return this.ticksUntilNextAttack <= attackDelay;
        }

        public int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        public void tick() {
            LivingEntity livingentity = this.CamEntity.getTarget();
            if (livingentity != null) {
                // Flight planning owns movement. Keep the original sight windup.
                this.seeTime++;
                this.hasAnimated = this.seeTime >= 20;

                if (this.hasAnimated) {
                    shouldCountTillNextAttack = true;
                    this.CamEntity.getLookControl().setLookAt(livingentity);

                    if(isTimeToStartAttackAnimation()) {
                        CamEntity.setUsingDomain(true);
                    }

                    if(isTimeToAttack()) {
                        performDomainAttack(this.CamEntity, CamDomainSpell, CamColor);
                        this.done = true;
                        resetAttackLoopCooldown();
                    }

                } else {
                    resetAttackCooldown();
                    shouldCountTillNextAttack = false;
                    CamEntity.setUsingDomain(false);
                    CamEntity.castDomainAnimationTimeout = 0;
                }

            }

            if(shouldCountTillNextAttack){
                this.ticksUntilNextAttack = Math.max(this.ticksUntilNextAttack - 1, 0);
            }
        }
    }
}
