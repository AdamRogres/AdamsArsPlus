package adamsmods.adamsarsplus.util;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ProjectionRules {
    private static final double START_RADIUS = 2.0;

    private ProjectionRules() {}

    public static boolean tooFarFromStart(Vec3 origin, Vec3 position) {
        return origin.distanceToSqr(position) > START_RADIUS * START_RADIUS;
    }

    public static Vec3 floorLift(Vec3 delta) {
        if (Math.abs(delta.y) > .125 || delta.horizontalDistanceSqr() < 1e-8) return Vec3.ZERO;
        return new Vec3(0, .125, 0);
    }

    public static Vec3 drift(Vec3 velocity, double range, int duration) {
        double speed = velocity.length();
        if (speed < .001) return Vec3.ZERO;
        return velocity.scale(Math.min(1, range / duration / speed));
    }

    // The caster can keep running or stop anywhere along the moving starting line.
    public static boolean outsideStart(Vec3 origin, Vec3 end, Vec3 player) {
        Vec3 travel = end.subtract(origin);
        if (travel.lengthSqr() < 1e-8) return tooFarFromStart(origin, player);
        double t = Math.clamp(player.subtract(origin).dot(travel) / travel.lengthSqr(), 0, 1);
        return tooFarFromStart(origin.add(travel.scale(t)), player);
    }

    public static int markers(int base, int extra, int split) {
        return Math.min(64, base + extra * Math.max(0, split));
    }

    public record Path(int markers, int ticks, double range) {}

    // The drift packet has one bit per marker. Scale all three values together at the cap.
    public static Path path(int count, int ticks, double range, double time, double acceleration) {
        int frames = (int) Math.clamp(Math.round(count * Math.max(.25, 1 + time * .25)), 1, 64);
        double scale = (double) frames / count;
        return new Path(frames, Math.max(1, (int)Math.round(duration(ticks, acceleration) * scale)), range * scale);
    }

    public static int duration(int ticks, double acceleration) {
        double speed = 1 + Math.abs(acceleration) * .5;
        return (int) Math.clamp(Math.round(acceleration >= 0 ? ticks / speed : ticks * speed), 1, 400);
    }

    public static int due(int elapsed, int duration, int count) {
        return Math.min(count, elapsed * count / duration);
    }

    public static boolean blocked(AABB box, Vec3 delta, AABB obstacle) {
        Vec3 start = box.getCenter(), end = start.add(delta);
        AABB expanded = obstacle.inflate(box.getXsize()/2, box.getYsize()/2, box.getZsize()/2);
        return expanded.contains(end) || expanded.clip(start, end).isPresent();
    }

    // Spent frames stay spent, even if the player pauses or changes direction.
    public static double step(double distance, int remaining, double range, int count, boolean crouching) {
        return crouching ? 0 : Math.min(distance / remaining, range / count);
    }
}
