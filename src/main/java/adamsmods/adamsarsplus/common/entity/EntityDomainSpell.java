package adamsmods.adamsarsplus.common.entity;

import adamsmods.adamsarsplus.common.blocks.DomainShellTile;
import adamsmods.adamsarsplus.common.lib.AdamsEntityTags;
import adamsmods.adamsarsplus.registry.ModEntities;
import com.hollingsworth.arsnouveau.api.util.BlockUtil;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

import static adamsmods.adamsarsplus.ConfigHandler.Common.MAX_DOMAIN_ENTITIES;
import static adamsmods.adamsarsplus.registry.ModPotions.SIMPLE_DOMAIN_EFFECT;


public class EntityDomainSpell extends EntityProjectileSpell {

    public static final EntityDataAccessor<Integer> ACCELERATES = SynchedEntityData.defineId(EntityDomainSpell.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Float> AOE = SynchedEntityData.defineId(EntityDomainSpell.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> LANDED = SynchedEntityData.defineId(EntityDomainSpell.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(EntityDomainSpell.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DOME = SynchedEntityData.defineId(EntityDomainSpell.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> FILTER_SELF = SynchedEntityData.defineId(EntityDomainSpell.class, EntityDataSerializers.BOOLEAN);

    // Reaction window before the first attack, in game ticks (20 ticks = 1 second).
    public static final int INITIAL_CAST_DELAY_TICKS = 30;

    public static final int BASE_ACTIVE_DURATION_TICKS = 100;
    public double extendedTime;
    public int maxProcs = 100;
    public int totalProcs;
    public int shellblocks;
    public double refinement;

    public EntityDomainSpell(EntityType<? extends EntityProjectileSpell> type, Level worldIn) {
        super(type, worldIn);
    }

    public EntityDomainSpell(Level worldIn, double x, double y, double z) {
        super(ModEntities.DOMAIN_SPELL.get(), worldIn, x, y, z);
    }

    public EntityDomainSpell(Level worldIn, LivingEntity shooter) {
        super(ModEntities.DOMAIN_SPELL.get(), worldIn, shooter);
    }

    public void setAccelerates(int accelerates) {
        entityData.set(ACCELERATES, accelerates);
    }


    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || level().isClientSide) {
            return;
        }
        // Counter-domains and broken shells take effect during the reaction window.
        if (!getOpen() && calcShell() > this.shellblocks / 2) {
            discard();
            return;
        }
        castSpells();
    }

    public int getDomainRadius() { return 4 + Math.round(getAoe()); }

    public boolean containsPosition(Vec3 point) {
        double radius = getDomainRadius() + 0.5;
        return adamsmods.adamsarsplus.util.DomainRules.contains(point.distanceToSqr(position()), radius, getDome(), point.y, blockPosition().getY());
    }

    public boolean isActiveDomain() {
        return !isRemoved() && age <= getExpirationTime() && resolver() != null;
    }

    /** Prefer the oldest containing domain, with an entity ID tie-breaker. */
    public static Vec3 alignToExistingDomain(net.minecraft.server.level.ServerLevel level, Vec3 castPosition, Vec3 hitPosition) {
        EntityDomainSpell oldest = null;
        // Search only loaded domains, retaining support for arbitrarily large radii.
        for (EntityDomainSpell domain : adamsmods.adamsarsplus.util.LoadedDomains.in(level)) {
            if (domain.isAddedToLevel() && domain.isActiveDomain()
                    && (domain.containsPosition(castPosition) || domain.containsPosition(hitPosition))) {
                if (oldest == null || domain.age > oldest.age
                        || (domain.age == oldest.age && domain.getId() < oldest.getId())) {
                    oldest = domain;
                }
            }
        }
        return oldest == null ? hitPosition : oldest.position();
    }

    public boolean isClashSuppressed() {
        for (EntityDomainSpell other : level().getEntitiesOfClass(EntityDomainSpell.class,
                getBoundingBox().inflate(getDomainRadius() + 0.5))) {
            if (other != this && adamsmods.adamsarsplus.util.DomainRules.suppresses(
                    other.isActiveDomain(), containsPosition(other.position()), refinement, other.refinement)) {
                return true;
            }
        }
        return false;
    }

    public com.hollingsworth.arsnouveau.client.particle.ParticleColor getDomainColor() {
        return resolver().spell.particleTimeline().get(
                adamsmods.adamsarsplus.common.particle.ModDomainTimelines.DOMAIN.get())
                .settings.trailEffect.particleOptions().colorProp().color();
    }

    @Override
    public void buildEmitters() {
        if (resolver() == null) return;
        var style = resolver().spell.particleTimeline().get(
                adamsmods.adamsarsplus.common.particle.ModDomainTimelines.DOMAIN.get()).settings;
        tickEmitter = new com.hollingsworth.arsnouveau.api.particle.ParticleEmitter(this, style.trailEffect);
        onSpawnEmitter = new com.hollingsworth.arsnouveau.api.particle.ParticleEmitter(this, style.onResolvingEffect);
        // The Domain style's sound plays once through the projectile's spawn hook.
        castSound = style.resolveSound.sound;
    }

    @Override
    public void playParticles() {
        if (!level().isClientSide) return;
        if (tickEmitter == null) buildEmitters();
        if (tickEmitter == null) return;
        // Spawn the selected particles throughout the interior, never at an
        // uninitialized resolve emitter or at targets on the server.
        for (int i = 0; i < 6; i++) {
            Vec3 offset = new Vec3((random.nextDouble() * 2 - 1) * getDomainRadius(),
                    (random.nextDouble() * 2 - 1) * getDomainRadius(),
                    (random.nextDouble() * 2 - 1) * getDomainRadius());
            Vec3 point = position().add(offset);
            if (containsPosition(point) && level().getBlockState(BlockPos.containing(point)).isAir()) {
                level().addParticle(tickEmitter.particleOptions, point.x, point.y, point.z, 0, 0.01, 0);
                if (!playedSpawnParticle && onSpawnEmitter != null) {
                    level().addParticle(onSpawnEmitter.particleOptions, point.x, point.y, point.z, 0, 0, 0);
                }
            }
        }
        playedSpawnParticle = true;
    }

    @Override
    public void traceAnyHit(@Nullable HitResult raytraceresult, Vec3 thisPosition, Vec3 nextPosition) {
    }

    @Override
    public void tickNextPosition() {
        // Domains remain anchored at the initial hit position.
    }

    public void castSpells() {
        if (level().isClientSide || isRemoved() || resolver() == null
                || !adamsmods.adamsarsplus.util.DomainRules.isCastTick(age, INITIAL_CAST_DELAY_TICKS, getAccelerates())) {
            return;
        }
        if (isClashSuppressed()) return;
        int radius = getDomainRadius();
        if (getOpen()) {
            for (BlockPos p : BlockPos.withinManhattan(blockPosition(), radius, radius, radius)) {
                if (containsPosition(p.getCenter())) {
                    int threshold = level().getBlockState(p).isAir() ? Math.min(5 * radius, 85) : Math.min(3 * radius, 60);
                    if (random.nextInt(101) > threshold) {
                        resolveDomainHit(new BlockHitResult(p.getCenter(), Direction.UP, p, false));
                    }
                }
            }
        }
        int count = 0;
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius + 0.5))) {
            if (!target.isAlive() || !containsPosition(target.position())
                    || target.getType().is(AdamsEntityTags.DOMAIN_BLACKLIST)
                    || adamsmods.adamsarsplus.event.Restriction.wearing(target)
                    || (getFilter() && target.equals(resolver().spellContext.getUnwrappedCaster()))) continue;
            var simpleDomain = target.getEffect(SIMPLE_DOMAIN_EFFECT);
            if (simpleDomain != null) {
                int remaining = adamsmods.adamsarsplus.util.DomainRules.simpleDomainDuration(
                        simpleDomain.getDuration(), refinement);
                if (remaining != simpleDomain.getDuration()) {
                    if (remaining == 0) {
                        target.removeEffect(SIMPLE_DOMAIN_EFFECT);
                    } else {
                        // Mutate the existing instance to preserve its flags, cures and hidden effects.
                        simpleDomain.duration = remaining;
                        ((net.minecraft.server.level.ServerLevel) level()).getChunkSource().broadcastAndSend(target,
                                new net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket(
                                        target.getId(), simpleDomain, false));
                    }
                }
                // Simple Domain absorbs this cast, including the cast that exhausts it.
                continue;
            }
            // Protected targets still lose duration even when the hit limit has been reached.
            if (count >= MAX_DOMAIN_ENTITIES.get() || totalProcs >= maxProcs) continue;
            resolveDomainHit(new EntityHitResult(target));
            count++;
            totalProcs++;
        }
        if (totalProcs >= maxProcs) discard();
    }

    private void resolveDomainHit(HitResult hit) {
        var context = resolver().spellContext.clone().makeChildContext();
        // Copy before tagging because makeChildContext can share its parent's tag.
        context.tag = context.tag.copy();
        context.tag.putBoolean(adamsmods.adamsarsplus.util.DomainDamage.KEY, true);
        var child = resolver().getNewResolver(context);
        adamsmods.adamsarsplus.util.DomainDamage.resolve(() -> child.onResolveEffect(level(), hit));
    }

    public int calcShell(){
        int breaks = this.shellblocks;

        float aoe = getAoe();
        int flatAoe = Math.round(aoe);
        int radius = 4 + flatAoe;
        Predicate<Double> Sphere =  (distance) -> (distance <= radius + 0.5);

        for (BlockPos p : BlockPos.withinManhattan(blockPosition(), radius, radius, radius)) {
            if (Sphere.test(BlockUtil.distanceFromCenter(p, blockPosition()))) {
               BlockEntity var12 = level().getBlockEntity(p);

               if (var12 instanceof DomainShellTile) {
                   DomainShellTile tile = (DomainShellTile)var12;

                   if(tile.refinement == this.refinement){
                       breaks--;
                   } else if (tile.refinement < this.refinement) {
                       ((DomainShellTile) var12).age = (double)120.0F + (double)20.0F * ((DomainShellTile) var12).lengthModifier;
                   }
               }
            }
        }

        return breaks;
    }


    @Override
    public int getExpirationTime() {
        return (int) (INITIAL_CAST_DELAY_TICKS + BASE_ACTIVE_DURATION_TICKS + extendedTime * 20);
    }

    @Override
    public int getParticleDelay() {
        return 1;
    }

    @Override
    public EntityType<?> getType() {
        return ModEntities.DOMAIN_SPELL.get();
    }

    @Override
    protected void onHit(HitResult result) {
        if (!level().isClientSide && result instanceof BlockHitResult blockHitResult && !this.isRemoved()) {
            BlockState state = level().getBlockState(((BlockHitResult) result).getBlockPos());
            if (state.is(BlockTags.PORTALS)) {
                state.entityInside(level, blockHitResult.getBlockPos(), this);
                return;
            }
            this.setLanded(true);
        }
    }

    public int getAccelerates() {
        return entityData.get(ACCELERATES);
    }

    public void setAoe(float aoe) {
        entityData.set(AOE, aoe);
    }

    public float getAoe() {
        return 1 + entityData.get(AOE);
    }

    public void setLanded(boolean landed) {
        entityData.set(LANDED, landed);
    }

    public boolean getLanded() {
        return entityData.get(LANDED);
    }

    public void setOpen(boolean open) {
        entityData.set(OPEN, open);
    }

    public boolean getOpen() {
        return entityData.get(OPEN);
    }

    public boolean getDome() {
        return entityData.get(DOME);
    }

    public boolean getFilter() {
        return entityData.get(FILTER_SELF);
    }

    public void setDome(boolean dome) {
        entityData.set(DOME, dome);
    }

    public void setFilter(boolean filtered) {
        entityData.set(FILTER_SELF, filtered);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder pBuilder) {
        super.defineSynchedData(pBuilder);
        pBuilder.define(ACCELERATES, 0);
        pBuilder.define(AOE, 0f);
        pBuilder.define(LANDED, false);
        pBuilder.define(OPEN, false);
        pBuilder.define(DOME, false);
        pBuilder.define(FILTER_SELF, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("domainAoe", entityData.get(AOE));
        tag.putInt("domainAge", age);
        tag.putInt("domainMaxProcs", maxProcs);
        tag.putInt("domainAccelerates", getAccelerates());
        tag.putDouble("domainDuration", extendedTime);
        tag.putDouble("domainRefinement", refinement);
        tag.putInt("domainShellBlocks", shellblocks);
        tag.putInt("domainProcs", totalProcs);
        tag.putBoolean("open", getOpen());
        tag.putBoolean("dome", getDome());
        tag.putBoolean("selfFiltered", getFilter());
    }

    @Override
    public void load(CompoundTag compound) {
        super.load(compound);
        setAoe(compound.getFloat("domainAoe"));
        age = Math.max(0, compound.getInt("domainAge"));
        if (compound.contains("domainMaxProcs")) maxProcs = Math.max(1, compound.getInt("domainMaxProcs"));
        setAccelerates(compound.getInt("domainAccelerates"));
        extendedTime = compound.getDouble("domainDuration");
        refinement = compound.getDouble("domainRefinement");
        shellblocks = compound.getInt("domainShellBlocks");
        totalProcs = compound.getInt("domainProcs");
        setOpen(compound.getBoolean("open"));
        setDome(compound.getBoolean("dome"));
        setFilter(compound.getBoolean("selfFiltered"));
    }

}