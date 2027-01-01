package adamsmods.adamsarsplus.common.entity.custom;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.util.BossCombatRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public final class BossThreat {
    private record Hit(float damage, int tick) {}
    private final Map<UUID, Hit> recent = new HashMap<>();
    private int nextSwitch;

    @SubscribeEvent public static void damage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getEntity() instanceof Mob boss
                && boss.getMoveControl() instanceof BossFlight flight
                && event.getSource().getEntity() instanceof LivingEntity source && source != boss)
            flight.hit(source, event.getNewDamage());
    }

    void hit(Mob boss, LivingEntity attacker, float damage) {
        if (recent.size() >= 64) recent.entrySet().removeIf(e -> boss.tickCount - e.getValue().tick > 120);
        if (recent.size() >= 64 && !recent.containsKey(attacker.getUUID())) return;
        float total = Math.min(100, damage + decayed(boss, attacker));
        recent.put(attacker.getUUID(), new Hit(total, boss.tickCount));
    }

    private float decayed(Mob boss, LivingEntity target) {
        Hit hit = recent.get(target.getUUID());
        return hit == null ? 0 : hit.damage * Math.max(0, 1 - (boss.tickCount - hit.tick) / 120f);
    }

    private double score(Mob boss, LivingEntity target) {
        double distance = boss.distanceTo(target);
        boolean pinning = target instanceof Mob mob && mob.getTarget() == boss && distance <= 3.5;
        return BossCombatRules.threat(target instanceof Player, pinning, decayed(boss, target),
                distance, target == boss.getTarget()) - (boss.getSensing().hasLineOfSight(target) ? 0 : 24);
    }

    void consider(Mob boss) {
        if (boss.tickCount < nextSwitch) return;
        recent.entrySet().removeIf(e -> boss.tickCount - e.getValue().tick > 120);
        var current = boss.getTarget();
        LivingEntity best = current;
        double high = score(boss, current);
        double range = Math.min(48, boss.getAttributeValue(Attributes.FOLLOW_RANGE));
        for (Player player : boss.level().players()) {
            if (player == current || player.isCreative() || player.isSpectator() || !player.isAlive()
                    || boss.distanceToSqr(player) > range * range || !boss.canAttack(player)
                    || !boss.getSensing().hasLineOfSight(player)) continue;
            double value = score(boss, player);
            if (value > high) { best = player; high = value; }
        }
        for (Mob mob : boss.level().getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(3.5),
                m -> m != current && m.getTarget() == boss && m.isAlive() && boss.canAttack(m))) {
            if (!boss.getSensing().hasLineOfSight(mob)) continue;
            double value = score(boss, mob);
            if (value > high) { best = mob; high = value; }
        }
        if (best != current) {
            boss.setTarget(best);
            nextSwitch = boss.tickCount + 40;
        }
    }
}
