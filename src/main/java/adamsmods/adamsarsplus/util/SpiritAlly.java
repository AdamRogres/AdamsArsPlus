package adamsmods.adamsarsplus.util;

import adamsmods.adamsarsplus.AdamsArsPlus;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.*;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public final class SpiritAlly {
    private static final Map<Mob, UUID> OWNERS = Collections.synchronizedMap(new WeakHashMap<>());

    static void bind(Mob mob, UUID owner) {
        OWNERS.put(mob, owner);
        mob.setLastHurtByMob(null);
        mob.setTarget(null);
        if (mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        mob.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
        mob.targetSelector.removeAllGoals(g -> true);
        mob.targetSelector.addGoal(0, new Assist(mob, owner));
        mob.goalSelector.removeAllGoals(g -> g instanceof Follow);
        mob.goalSelector.addGoal(1, new Follow(mob, owner));
    }

    private static boolean friendly(UUID id, Entity victim) {
        if (id.equals(victim.getUUID()) || victim instanceof Mob other && id.equals(OWNERS.get(other))) return true;
        if (victim instanceof OwnableEntity pet && id.equals(pet.getOwnerUUID())) return true;
        if (victim instanceof com.hollingsworth.arsnouveau.api.entity.ISummon summon && id.equals(summon.getOwnerUUID())) return true;
        Player owner = victim.level().getPlayerByUUID(id);
        return owner != null && (owner.isAlliedTo(victim) || victim instanceof Player p && !owner.canHarmPlayer(p));
    }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        UUID id = OWNERS.get(mob);
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (id != null && target != null && (friendly(id, target)
                || target instanceof Player && !inCombat(mob.level().getPlayerByUUID(id), target))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Mob mob) {
            UUID id = OWNERS.get(mob);
            if (id != null && friendly(id, event.getEntity())) event.setCanceled(true);
        }
    }

    private static boolean inCombat(Player owner, LivingEntity target) {
        return owner != null && ((owner.getLastHurtMob() == target && owner.tickCount - owner.getLastHurtMobTimestamp() <= 100)
                || (owner.getLastHurtByMob() == target && owner.tickCount - owner.getLastHurtByMobTimestamp() <= 100));
    }

    private static final class Assist extends Goal {
        private final Mob mob;
        private final UUID id;
        Assist(Mob mob, UUID id) {
            this.mob = mob;
            this.id = id;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public boolean canUse() { return true; }

        private boolean valid(LivingEntity target) {
            return target != null && target.isAlive() && mob != target && target.level() == mob.level()
                    && !friendly(id, target) && mob.canAttack(target) && mob.distanceToSqr(target) < 48 * 48;
        }

        private static final int GUARD_RANGE = 16;

        private boolean attackingOwner(Mob candidate, Player owner) {
            return candidate.getTarget() == owner
                    || candidate.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT)
                    && candidate.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == owner;
        }

        private boolean hostile(Mob candidate, Player owner) {
            if (!candidate.canAttack(owner) || candidate.isAlliedTo(owner)) return false;
            if (candidate instanceof NeutralMob neutral) return neutral.isAngryAt(owner);
            // Wait for actual aggression from conditional hostiles, pets and other summons.
            if (candidate instanceof Piglin || candidate instanceof OwnableEntity
                    || candidate instanceof com.hollingsworth.arsnouveau.api.entity.ISummon
                    || OWNERS.containsKey(candidate)) return false;
            if (candidate instanceof Spider && candidate.getLightLevelDependentMagicValue() >= 0.5F) return false;
            return candidate instanceof Enemy;
        }

        private LivingEntity guard(Player owner, LivingEntity current) {
            Mob direct = null, nearby = null;
            double directDist = Double.MAX_VALUE, nearbyDist = Double.MAX_VALUE;
            for (Mob candidate : mob.level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(GUARD_RANGE))) {
                double distance = owner.distanceToSqr(candidate);
                if (distance > GUARD_RANGE * GUARD_RANGE || !valid(candidate)) continue;
                if (attackingOwner(candidate, owner)) {
                    if (distance < directDist) {
                        direct = candidate;
                        directDist = distance;
                    }
                } else if (current == null && distance < nearbyDist && hostile(candidate, owner)
                        && mob.getSensing().hasLineOfSight(candidate)) {
                    nearby = candidate;
                    nearbyDist = distance;
                }
            }
            if (direct != null) return direct;
            return current != null ? current : nearby;
        }

        @Override public void tick() {
            if (mob.tickCount % 4 != 0) return;
            Player owner = mob.level().getPlayerByUUID(id);
            LivingEntity next = null;
            if (owner != null && owner.isAlive()) {
                LivingEntity attack = owner.getLastHurtMob(), defend = owner.getLastHurtByMob();
                if (valid(attack) && inCombat(owner, attack)) next = attack;
                if (valid(defend) && inCombat(owner, defend) && (next == null
                        || owner.getLastHurtByMobTimestamp() > owner.getLastHurtMobTimestamp())) next = defend;
                if (next == null) {
                    if (valid(mob.getTarget()) && !(mob.getTarget() instanceof Player)) next = mob.getTarget();
                    if (next == null && valid(mob.getLastHurtByMob()) && !(mob.getLastHurtByMob() instanceof Player))
                        next = mob.getLastHurtByMob();
                    // Spread group scans across ticks. Recent owner combat always takes priority.
                    if ((mob.tickCount / 4 + mob.getId()) % 5 == 0) next = guard(owner, next);
                }
            }
            if (mob.getTarget() != next) mob.setTarget(next);
            var brain = mob.getBrain();
            if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
                if (next == null) brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
                else brain.setMemory(MemoryModuleType.ATTACK_TARGET, next);
            }
        }
    }

    private static final class Follow extends Goal {
        private final Mob mob;
        private final UUID id;
        Follow(Mob mob, UUID id) {
            this.mob = mob;
            this.id = id;
            setFlags(EnumSet.of(Flag.MOVE));
        }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public boolean canUse() {
            Player owner = mob.level().getPlayerByUUID(id);
            return owner != null && owner.isAlive() && mob.getTarget() == null && mob.distanceToSqr(owner) > 36;
        }
        @Override public void tick() {
            Player owner = mob.level().getPlayerByUUID(id);
            if (owner != null && mob.tickCount % 10 == 0) mob.getNavigation().moveTo(owner, 1.15);
        }
        @Override public void stop() { mob.getNavigation().stop(); }
    }
}
