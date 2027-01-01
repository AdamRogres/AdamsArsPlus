package adamsmods.adamsarsplus.common.entity.custom;

import adamsmods.adamsarsplus.util.BossCombatRules;
import adamsmods.adamsarsplus.util.BossCombatRules.Style;
import adamsmods.adamsarsplus.util.BossDomainRange;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.function.IntSupplier;

/** Each boss owns one controller. Goals still own cooldowns, animation and hit timing. */
public final class BossFlight extends MoveControl {
    private final Style style;
    private final IntSupplier choice;
    private int nextPlan, sideUntil, side = 1, retryDomain, targetId = -1;
    private boolean casting, domain, committed, melee;
    private Vec3 destination;
    private int spell, castTarget, lastSpell = -1, comboUntil, comboTarget;
    private int rush, kite, nextDodge, dodgeUntil;
    private boolean crowded;

    int previousSpell() {
        LivingEntity target = mob.getTarget();
        return target != null && target.getId() == comboTarget && mob.tickCount < comboUntil ? lastSpell : -1;
    }

    void beginSpell(int index, double speed) {
        spell = index;
        castTarget = mob.getTarget().getId();
        beginCast(false, speed);
    }

    private void observe(LivingEntity target) {
        double distance = mob.distanceTo(target);
        rush = BossCombatRules.pressure(rush, distance < 5);
        kite = BossCombatRules.pressure(kite, distance > Math.max(10, style.spacing + 3));
        crowded = mob.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4),
                e -> e != target && e != mob && e.isAlive() && !mob.isAlliedTo(e)
                        && (e instanceof Mob m && m.getTarget() == mob
                        || e instanceof net.minecraft.world.entity.player.Player && mob.canAttack(e)))
                .stream().anyMatch(e -> mob.getSensing().hasLineOfSight(e));
    }

    private double castSpeed;
    private final BossThreat threat = new BossThreat();

    BossFlight(Mob mob, Style style, IntSupplier choice) {
        super(mob);
        this.style = style;
        this.choice = choice;
    }

    void melee(boolean active) {
        melee = active;
        committed = false;
        nextPlan = 0;
    }

    void committed(boolean swing) { committed = swing; }

    void hit(LivingEntity attacker, float damage) {
        threat.hit(mob, attacker, damage);
    }

    int choose(int... cooldowns) {
        LivingEntity target = mob.getTarget();
        if (!visible(mob)) return -1;
        boolean tracked = targetId == target.getId();
        return BossCombatRules.tactical(style, previousSpell(), tracked && rush >= 3,
                tracked && kite >= 3, tracked && crowded, mob.distanceTo(target),
                target.getKnownMovement().horizontalDistanceSqr() > .025,
                !target.onGround() && !target.isInWater() && target.getY() > mob.getY() + 1,
                target.isOnFire(), target.getTicksFrozen() > 0 || target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                target.isBlocking(), cooldowns);
    }

    static boolean visible(Mob boss) {
        LivingEntity target = boss.getTarget();
        return target != null && target.isAlive() && boss.getSensing().hasLineOfSight(target);
    }

    boolean domainReady(Spell spell) {
        if (mob.tickCount < retryDomain || !visible(mob)) return false;
        if (style == Style.JOSH && mob.getHealth() > mob.getMaxHealth() * .8f) return false;
        return BossDomainRange.containsTarget(mob, mob.getTarget(), spell);
    }

    void beginCast(boolean expanding, double speed) {
        casting = true;
        domain = expanding;
        castSpeed = speed;
        nextPlan = 0;
    }

    void endCast(boolean completed) {
        if (domain && !completed) retryDomain = mob.tickCount + 40;
        if (completed && !domain) {
            lastSpell = spell;
            comboTarget = castTarget;
            if (style == Style.CADE) sideUntil = 0;
            comboUntil = mob.tickCount + 80;
        }
        casting = domain = false;
        nextPlan = 0;
    }

    boolean casting() { return casting; }
    boolean freeToReact() { return !casting && !committed; }

    Vec3 dashEnd(LivingEntity enemy) {
        Vec3 forward = enemy.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < .01) return null;
        Vec3 across = new Vec3(-forward.z, 0, forward.x);
        double distance = mob.distanceTo(enemy);
        for (int sign : new int[]{side, -side}) {
            Vec3 step = forward.scale(Mth.clamp(distance - 3, -2, 7))
                    .add(across.scale(sign * (distance > 7 ? 2 : 4)))
                    .add(0, Mth.clamp(enemy.getY() - mob.getY(), -1, 1), 0);
            if (clear(step) && lane(mob, mob.getEyePosition().add(step), enemy.getEyePosition()))
                return mob.position().add(step);
        }
        return null;
    }

    @Override public void tick() {
        if (mob instanceof CamEntity && (adamsmods.adamsarsplus.event.Projection.active(mob)
                || mob.hasEffect(adamsmods.adamsarsplus.registry.ModPotions.PROJECTION_STUN))
                || mob instanceof NickEntity nick && nick.guarding()) {
            nextPlan = 0;
            operation = Operation.WAIT;
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive()) {
            if (!casting && mob.tickCount % 10 == 0 && !committed) threat.consider(mob);
            target = mob.getTarget();
            if (target == null) return;
            boolean changed = targetId != target.getId();
            if (changed) {
                rush = kite = dodgeUntil = 0;
                crowded = false;
                lastSpell = -1;
            }
            if (mob.tickCount % 10 == 0) {
                if (visible(mob)) observe(target);
                else {
                    rush = kite = 0;
                    crowded = false;
                }
            }
            // Use normal flight only. No invulnerability, velocity boost or cancelled animation.
            if (!casting && !committed && !melee && mob.tickCount >= nextDodge
                    && mob.tickCount % 4 == 0 && danger(mob, 12)) {
                dodgeUntil = mob.tickCount + 8;
                nextDodge = mob.tickCount + (style == Style.CADE ? 30 : 60);
                nextPlan = 0;
            }
            if (mob.tickCount >= nextPlan || changed) {
                targetId = target.getId();
                nextPlan = mob.tickCount + (style == Style.CADE ? 4 : 7);
                if (dodgeUntil > mob.tickCount) nextPlan = Math.min(nextPlan, dodgeUntil);
                if (mob.tickCount >= sideUntil || mob.horizontalCollision) {
                    side = -side;
                    sideUntil = mob.tickCount + (style == Style.CADE ? 15 : 35) + mob.getRandom().nextInt(25);
                }
                boolean volley = mob instanceof JoshEntity j && j.shooting > 0 && mob.distanceToSqr(target) >= 16;
                boolean close = !casting && (!visible(mob) && (style != Style.CADE || mob.distanceTo(target) > 14)
                        || !volley && (melee
                        || style != Style.CADE && choice.getAsInt() < 0));
                double spacing = close || committed ? 1.6 : domain ? 2.5 : style.spacing;
                if (!domain && style == Style.CAM && casting && mob.distanceTo(target) < 5) spacing = 2.5;
                if (!close && !committed && !domain) {
                    if (kite >= 3) spacing = Math.max(3, spacing - 4);
                    if (rush >= 3 && style != Style.NICK && style != Style.CAM) spacing += 3;
                }
                if (!domain && !close && !committed && visible(mob)) {
                    spacing = BossCombatRules.combatSpacing(style, target.isOnFire(),
                            previousSpell() >= 0 && comboUntil - mob.tickCount > 48, spacing);
                }
                destination = plan(target, spacing);
            }
            if (destination == null) {
                mob.setDeltaMovement(mob.getDeltaMovement().scale(.65));
                return;
            }
            setWantedPosition(destination.x, destination.y, destination.z,
                    casting ? castSpeed : Math.min(1.0, speedModifier > 0 ? speedModifier : .25));
        } else if (targetId != -1) {
            targetId = -1;
            operation = Operation.WAIT;
        }
        if (operation != Operation.MOVE_TO) return;
        Vec3 delta = new Vec3(wantedX, wantedY, wantedZ).subtract(mob.position());
        if (delta.length() < mob.getBoundingBox().getSize()) {
            operation = Operation.WAIT;
            mob.setDeltaMovement(mob.getDeltaMovement().scale(.5));
        } else {
            // Scale acceleration here, never compound the stored movement speed across ticks.
            boolean hunting = style == Style.RYAN && target != null && target.isOnFire() && visible(mob)
                    && !domain && !committed && mob.distanceToSqr(target) > 9;
            mob.setDeltaMovement(mob.getDeltaMovement().add(delta.normalize().scale(speedModifier * .05
                    * (hunting ? 1.3 : 1))));
        }
        Vec3 facing = target == null ? mob.getDeltaMovement() : target.position().subtract(mob.position());
        mob.setYRot((float) -Math.toDegrees(Mth.atan2(facing.x, facing.z)));
        mob.yBodyRot = mob.getYRot();
    }

    // Sample short, swept flight segments. A clear firing lane outranks circling into cover.
    private Vec3 plan(LivingEntity target, double spacing) {
        Vec3 start = mob.position();
        Vec3 aim = target.position();
        Vec3 forward = aim.subtract(start).multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < .001) forward = new Vec3(1, 0, 0);
        Vec3 lateral = new Vec3(-forward.z, 0, forward.x).scale(side);
        double distance = start.subtract(aim).horizontalDistance();
        double advance = Mth.clamp(distance - spacing, -4, 5);
        double height = Mth.clamp(aim.y + (spacing > 4 ? 1.8 : .2) - start.y, -3, 3);
        boolean pursuing = spacing <= 3 && distance > 3;
        double orbit = pursuing ? .65 : spacing <= 3 ? 1.1 : style == Style.CADE ? 5 : 3.4;
        if (!casting && !committed && !melee && mob.tickCount < dodgeUntil) {
            for (int direction : new int[]{1, -1}) {
                Vec3 step = lateral.scale(3 * direction);
                if (clear(step)) return start.add(step);
            }
        }
        Vec3 direct = forward.scale(advance).add(0, height, 0);
        Vec3[] routes = {
                direct.add(lateral.scale(orbit)), direct, direct.subtract(lateral.scale(orbit)),
                lateral.scale(3), lateral.scale(-3), forward.scale(1.5).add(0, 3, 0),
                new Vec3(0, -2, 0), Vec3.ZERO
        };
        Vec3 best = null;
        double high = -Double.MAX_VALUE;
        for (int i = 0; i < routes.length; i++) {
            Vec3 step = routes[i];
            Vec3 point = start.add(step);
            if (!clear(step)) continue;
            boolean sight = lane(mob, point.add(0, mob.getEyeHeight(), 0), target.getEyePosition());
            double score = BossCombatRules.routeScore(point, aim, spacing, sight, i);
            if (score > high) {
                high = score;
                best = point;
            }
        }
        return best;
    }

    // Adam's existing teleport: prefer a flank with headroom and a clear shot.
    void flank() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        for (int turn : new int[]{side, -side, 2}) {
            double angle = Math.toRadians(target.getYRot() + turn * 90);
            Vec3 point = target.position().add(-8 * Math.sin(angle), 4, 8 * Math.cos(angle));
            BlockPos pos = BlockPos.containing(point);
            if (mob.level().isOutsideBuildHeight(pos) || !mob.level().hasChunkAt(pos)
                    || !mob.level().getWorldBorder().isWithinBounds(pos)
                    || !mob.level().noCollision(mob, mob.getBoundingBox().move(point.subtract(mob.position())))
                    || !lane(mob, point.add(0, mob.getEyeHeight(), 0), target.getEyePosition())) continue;
            mob.teleportTo(point.x, point.y, point.z);
            break;
        }
    }

    private boolean clear(Vec3 step) {
        AABB box = mob.getBoundingBox().deflate(.001);
        AABB swept = box.expandTowards(step);
        var level = mob.level();
        if (swept.minY < level.getMinBuildHeight() || swept.maxY > level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(BlockPos.containing(mob.position().add(step)))
                || !level.hasChunksAt(BlockPos.containing(swept.minX,swept.minY,swept.minZ),
                        BlockPos.containing(swept.maxX,swept.maxY,swept.maxZ))) return false;
        for (var shape : level.getBlockCollisions(mob, swept))
            for (var obstacle : shape.toAabbs())
                if (adamsmods.adamsarsplus.util.ProjectionRules.blocked(box, step, obstacle)) return false;
        return true;
    }

    private static boolean lane(Mob boss, Vec3 from, Vec3 to) {
        return boss.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, boss)).getType() == HitResult.Type.MISS;
    }

    public static Vec3 aim(Mob boss, float speed) {
        var target = boss.getTarget();
        Vec3 center = target.getBoundingBox().getCenter();
        Vec3 predicted = center.add(BossCombatRules.lead(target.getKnownMovement(), boss.distanceTo(target), speed));
        return lane(boss, boss.getEyePosition(), predicted) ? predicted : target.getEyePosition();
    }

    static void shoot(EntityProjectileSpell shot, Mob boss, float speed) {
        Vec3 d = aim(boss, speed).subtract(boss.getEyePosition());
        shot.shoot(d.x, d.y, d.z, speed, .8f);
    }

    static boolean danger(Mob boss, int radius) {
        Vec3 center = boss.getBoundingBox().getCenter();
        for (Projectile shot : boss.level().getEntitiesOfClass(Projectile.class, boss.getBoundingBox().inflate(radius))) {
            var owner = shot.getOwner();
            if (owner == boss || owner != null && boss.isAlliedTo(owner)) continue;
            if (BossCombatRules.incoming(center.subtract(shot.position()), shot.getDeltaMovement())) return true;
        }
        return false;
    }
}
