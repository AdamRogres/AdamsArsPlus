package adamsmods.adamsarsplus.event;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.network.ProjectionPacket;
import adamsmods.adamsarsplus.network.ProjectionPacket.Action;
import adamsmods.adamsarsplus.util.ProjectionRules;
import adamsmods.adamsarsplus.util.SpiritAlly;
import com.hollingsworth.arsnouveau.api.event.SpellCastEvent;
import com.hollingsworth.arsnouveau.api.entity.ISummon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;
import java.util.function.Predicate;

import static adamsmods.adamsarsplus.registry.ModPotions.PROJECTION_STUN;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public final class Projection {
    private static final Map<ServerPlayer, Projection> ACTIVE = new HashMap<>();
    private record Frame(Vec3 pos, boolean attack, boolean stopped) {}
    private final Vec3 drift;
    private Vec3 movingStart;
    private boolean startStopped;
    private final Deque<Frame> frames = new ArrayDeque<>();
    private final ServerPlayer player;
    private final ServerLevel level;
    private final int count, duration;
    private final double range, radius;
    private final Predicate<LivingEntity> strike;
    private final Vec3 fixed, origin;
    private Vec3 cursor, last;
    private int elapsed;
    private boolean attacking, disrupted;

    private Projection(ServerPlayer player, BlockHitResult block, int count, int duration, double range,
                       double radius, Predicate<LivingEntity> strike) {
        this.player = player;
        this.level = player.serverLevel();
        this.count = count;
        this.duration = duration;
        this.range = range;
        this.radius = radius;
        this.strike = strike;
        origin = player.position();
        cursor = movingStart = origin;
        drift = block == null ? ProjectionRules.drift(player.getKnownMovement(), range, duration) : Vec3.ZERO;
        fixed = block == null ? null : destination(block);
    }

    public static void begin(ServerPlayer player, BlockHitResult block, int count, int duration, double range,
                             double radius, Predicate<LivingEntity> strike) {
        if (ACTIVE.containsKey(player) || player.isPassenger() || player.isSpectator() || player.hasEffect(PROJECTION_STUN)) return;
        Projection path = new Projection(player, block, count, duration, range, radius, strike);
        ACTIVE.put(player, path);
        path.send(Action.START, player.position());
    }

    public static void attackInput(ServerPlayer player, boolean down) {
        Projection path = ACTIVE.get(player);
        if (path != null && path.elapsed < path.duration) path.attacking = down;
    }

    private void send(Action action, Vec3 pos) {
        send(action, pos, attacking);
    }

    private void send(Action action, Vec3 pos, boolean attack) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new ProjectionPacket(player.getId(), action,
                pos, player.getYRot(), player.getXRot(), attack, 0));
    }

    public static boolean ally(LivingEntity caster, LivingEntity other) {
        return caster == other || caster.isAlliedTo(other) || other.isAlliedTo(caster)
                || other instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID())
                || other instanceof ISummon summon && caster.getUUID().equals(summon.getOwnerUUID())
                || caster instanceof Player p && SpiritAlly.friendly(p.getUUID(), other);
    }

    public static void stun(LivingEntity target) {
        if (!target.isAlive()) return;
        target.addEffect(new MobEffectInstance(PROJECTION_STUN, 20, 0));
        if (target instanceof Mob mob) mob.getNavigation().stop();
        target.stopUsingItem();
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        if (target.level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getEyeY(), target.getZ(), 16, .35, .2, .35, .01);
    }

    @SubscribeEvent public static void cast(SpellCastEvent event) {
        if (event.getEntity() != null && event.getEntity().hasEffect(PROJECTION_STUN)) event.setCanceled(true);
    }

    @SubscribeEvent public static void attack(AttackEntityEvent event) {
        if (event.getEntity().hasEffect(PROJECTION_STUN) || event.getEntity() instanceof ServerPlayer p && ACTIVE.containsKey(p)) event.setCanceled(true);
    }

    @SubscribeEvent public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        interact(event);
    }

    @SubscribeEvent public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        interact(event);
    }

    @SubscribeEvent public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        interact(event);
    }

    @SubscribeEvent public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        interact(event);
    }

    @SubscribeEvent public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        interact(event);
    }

    private static void interact(PlayerInteractEvent event) {
        if (event instanceof ICancellableEvent action && event.getEntity().hasEffect(PROJECTION_STUN)) action.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void knockback(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Projection path = ACTIVE.get(p);
        if (path != null && path.elapsed >= path.duration && event.getStrength() > 0
                && p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) path.disrupted = true;
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent event) { ACTIVE.clear(); }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        for (Projection path : List.copyOf(ACTIVE.values())) {
            ServerPlayer p = path.player;
            if (!p.isAlive() || p.hasDisconnected() || p.level() != path.level || p.isPassenger()
                    || p.isSpectator() || p.hasEffect(PROJECTION_STUN) || !path.advance()) {
                ACTIVE.remove(p);
                if (!p.hasDisconnected()) path.send(Action.CLEAR, p.position());
            }
        }
    }

    // A block hit is on the surface. Leave room for the caster's width or head.
    private Vec3 destination(BlockHitResult hit) {
        if (hit.getType() == HitResult.Type.MISS) return hit.getLocation().add(0, -player.getEyeHeight(), 0);
        Direction face = hit.getDirection();
        double offset = face == Direction.UP ? 0 : face == Direction.DOWN ? player.getBbHeight() + .01
                : player.getBbWidth() / 2 + .01;
        Vec3 pos = hit.getLocation().relative(face, offset);
        return face.getAxis().isHorizontal() ? pos.add(0, -Math.min(player.getEyeHeight(), Math.max(0, pos.y - cursor.y)), 0) : pos;
    }

    private void plot() {
        Vec3 aim = fixed;
        if (aim == null) {
            HitResult look = player.pick(range, 1, false);
            aim = look instanceof BlockHitResult block ? destination(block) : look.getLocation();
        }
        Vec3 offset = aim.subtract(cursor);
        double step = ProjectionRules.step(offset.length(), count - frames.size(), range, count, player.isShiftKeyDown());
        cursor = cursor.add(offset.normalize().scale(step));
        frames.addLast(new Frame(cursor, attacking, false));
        send(Action.ADD, cursor);
    }

    private void driftFrames() {
        if (drift.lengthSqr() == 0) return;
        if (!startStopped) {
            if (clear(movingStart, drift)) movingStart = movingStart.add(drift);
            else startStopped = true;
        }
        int size = frames.size();
        long moving = 0;
        for (int i = 0; i < size; i++) {
            Frame frame = frames.removeFirst();
            if (!frame.stopped) {
                if (clear(frame.pos, drift)) {
                    frame = new Frame(frame.pos.add(drift), frame.attack, false);
                    moving |= 1L << i;
                } else frame = new Frame(frame.pos, frame.attack, true);
            }
            frames.addLast(frame);
        }
        cursor = frames.isEmpty() ? movingStart : frames.getLast().pos;
        // One shared offset and one bit per marker, up to the 64-frame limit.
        if (moving != 0) PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new ProjectionPacket(player.getId(), Action.DRIFT, drift, 0, 0, false, moving));
    }

    private boolean clear(Vec3 from, Vec3 delta) {
        AABB box = player.getBoundingBox().move(from.subtract(player.position())).deflate(.0001);
        AABB swept = box.expandTowards(delta);
        if (delta.length() > range + 1 || swept.minY < level.getMinBuildHeight() || swept.maxY > level.getMaxBuildHeight()
                || !level.hasChunksAt(BlockPos.containing(swept.minX, swept.minY, swept.minZ),
                BlockPos.containing(swept.maxX, swept.maxY, swept.maxZ))) return false;
        if (!level.getWorldBorder().isWithinBounds(BlockPos.containing(from.add(delta)))) return false;
        // Sweep the entire player box along the diagonal, including slabs, fences and thin walls.
        for (var shape : level.getBlockCollisions(player, swept)) {
            for (AABB obstacle : shape.toAabbs()) {
                if (ProjectionRules.blocked(box, delta, obstacle)) return false;
            }
        }
        return true;
    }

    private boolean advance() {
        if (elapsed < duration) driftFrames();
        // Check through the first dash tick, before any teleport or recorded attack.
        if (last == null && ProjectionRules.outsideStart(origin, movingStart, player.position())) {
            stun(player);
            return false;
        }
        if (elapsed < duration) {
            int due = ProjectionRules.due(++elapsed, duration, count);
            while (frames.size() < due) plot();
            return true;
        }
        Frame frame = frames.removeFirst();
        Vec3 delta = frame.pos.subtract(player.position());
        if (disrupted || last != null && last.distanceToSqr(player.position()) > .25) {
            stun(player);
            return false;
        }
        Vec3 destination = frame.pos;
        if (!clear(player.position(), delta)) {
            // Step over shallow floor seams only if both the lift and raised sweep are clear.
            Vec3 lift = ProjectionRules.floorLift(delta);
            if (lift == Vec3.ZERO || !clear(player.position(), lift)
                    || !clear(player.position().add(lift), delta)) {
                stun(player);
                return false;
            }
            destination = destination.add(lift);
            delta = delta.add(lift);
        }
        Vec3 momentum = last == null ? delta : destination.subtract(last);
        last = destination;
        player.teleportTo(last.x, last.y, last.z);
        player.fallDistance = 0;
        player.setDeltaMovement(frames.isEmpty() ? momentum : Vec3.ZERO);
        // The position packet clears local velocity. Send the launch immediately after it.
        if (frames.isEmpty()) {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        }
        send(Action.STEP, last, frame.attack);
        if (frame.attack) {
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, last.x, last.y + .9, last.z, 1, 0, 0, 0, 0);
            Vec3 center = player.getBoundingBox().getCenter();
            boolean landed = false;
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius))) {
                if (!target.isAlive() || target.isSpectator() || ally(player, target)
                        || target.getBoundingBox().distanceToSqr(center) > radius * radius) continue;
                // Always try every target, even after the first hit.
                landed |= strike.test(target);
            }
            level.playSound(null, center.x, center.y, center.z,
                    landed ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, landed ? .7f : .45f, 1.05f + level.random.nextFloat() * .15f);
        }
        return !frames.isEmpty();
    }
}
