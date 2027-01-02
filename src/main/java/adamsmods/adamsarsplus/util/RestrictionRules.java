package adamsmods.adamsarsplus.util;

import adamsmods.adamsarsplus.network.RestrictionMove.Action;
import net.minecraft.world.phys.Vec3;

public final class RestrictionRules {
    public static float fallMultiplier(int sacrificed) {
        return (1000 - Math.clamp(sacrificed, 0, 1000)) / 1000f;
    }

    public static boolean canCast(int sacrificed, int cost, long now, long ready) {
        return sacrificed >= 1200 && cost <= sacrificed / 2 && now >= ready;
    }

    public static long cooldown(int cost) {
        return (Math.max(0, cost) * 20L + 49) / 50;
    }

    public static double gravityModifier(long elapsedTicks) {
        return elapsedTicks >= 0 && elapsedTicks < 20 ? -.5 : 0;
    }

    public static int sacrificed(int remaining, boolean earth) {
        return earth ? (int) Math.min(Integer.MAX_VALUE, 2L * remaining) : remaining;
    }

    public static int bonus(int sacrificed, int step) {
        return sacrificed / step;
    }

    public static Vec3 dash(Action action, float yaw, double vertical) {
        int angle = switch (action) {
            case FORWARD -> 0;
            case BACK -> 180;
            case LEFT -> -90;
            case RIGHT -> 90;
            case JUMP -> throw new IllegalArgumentException("Jump is not a dash");
        };
        double radians = Math.toRadians(yaw + angle);
        return new Vec3(-Math.sin(radians) * 1.45, vertical, Math.cos(radians) * 1.45);
    }
}
