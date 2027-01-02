package adamsmods.adamsarsplus.util;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ProjectionRulesTest {
    public static void main(String[] args) {
        // Exercise the same subscriber validation NeoForge performs at startup.
        net.neoforged.bus.api.BusBuilder.builder().build()
                .register(adamsmods.adamsarsplus.event.Projection.class);

        var longer = ProjectionRules.path(12,40,24,1,0);
        var shorter = ProjectionRules.path(12,40,24,-1,0);
        var split = ProjectionRules.path(16,40,24,1,2);
        if (!longer.equals(new ProjectionRules.Path(15,50,30))
                || !shorter.equals(new ProjectionRules.Path(9,30,18))
                || !split.equals(new ProjectionRules.Path(20,25,30))
                || ProjectionRules.path(12,40,24,-20,0).markers() != 3
                || ProjectionRules.path(64,40,24,2,0).ticks() != 40)
            throw new AssertionError("Projection duration scaling and drift bit limit");
        Vec3 origin = new Vec3(20, 64, -30);
        if (ProjectionRules.tooFarFromStart(origin, origin.add(2, 0, 0))
                || !ProjectionRules.tooFarFromStart(origin, origin.add(2.01, 0, 0))
                || !ProjectionRules.tooFarFromStart(origin, origin.add(0, -3, 0))
                || !ProjectionRules.tooFarFromStart(origin, origin.add(1.5, 0, 1.5)))
            throw new AssertionError("Projection start radius");

        Vec3 velocity = ProjectionRules.drift(new Vec3(.25, 0, 0), 24, 40);
        Vec3 end = origin.add(velocity.scale(40));
        if (!end.equals(origin.add(10, 0, 0))
                || ProjectionRules.outsideStart(origin, end, origin.add(7, 0, 0))
                || !ProjectionRules.outsideStart(origin, end, origin.add(7, 0, 3))
                || !ProjectionRules.outsideStart(origin, end, origin.add(13, 0, 0))
                || !ProjectionRules.outsideStart(origin, origin, origin.add(3, 0, 0)))
            throw new AssertionError("Moving start");
        int count = ProjectionRules.markers(12, 4, 0);
        if (count != 12 || ProjectionRules.markers(12, 4, 2) != 20) throw new AssertionError("Split");
        if (ProjectionRules.duration(40, 0) != 40 || ProjectionRules.duration(40, 1) >= 40
                || ProjectionRules.duration(40, -.5) <= 40) throw new AssertionError("Timing");
        for (int duration : new int[]{1, 12, 40, 50, 400}) {
            int placed = 0;
            for (int tick=1; tick<=duration; tick++) {
                int due = ProjectionRules.due(tick, duration, count);
                if (due < placed || due > count || tick < duration && due == count) throw new AssertionError("Schedule");
                placed = due;
            }
            if (placed != count) throw new AssertionError("Missing frames");
        }
        double position = 0;
        for (int i=0; i<count; i++) {
            double step = ProjectionRules.step(24-position, count-i, 24, count, i>=4 && i<7);
            if (step != (i>=4 && i<7 ? 0 : 2)) throw new AssertionError("Crouch or momentum");
            position += step;
        }
        if (position != 18 || ProjectionRules.step(90,1,24,count,false) != 2
                || ProjectionRules.step(6,12,24,count,false) != .5) throw new AssertionError("Range");
        AABB player = new AABB(-.3,0,-.3,.3,1.8,.3).deflate(.00001);
        AABB wall = new AABB(.95,0,-1,1,2,1);
        AABB floor = new AABB(-2,-1,-2,4,0,4);
        Vec3 run = new Vec3(2,0,0);
        AABB lip = new AABB(.8, 0, -1, 2, .125, 1);
        Vec3 lift = ProjectionRules.floorLift(run);
        if (!ProjectionRules.blocked(player, run, lip)
                || ProjectionRules.blocked(player.move(lift), run, lip)
                || !ProjectionRules.blocked(player.move(lift), run, wall)
                || ProjectionRules.floorLift(new Vec3(1,-1,0)).lengthSqr() != 0)
            throw new AssertionError("Floor clearance");
        if (!ProjectionRules.blocked(player,run,wall)
                || !ProjectionRules.blocked(player,new Vec3(2,0,2),wall)
                || ProjectionRules.blocked(player,run,floor)
                || ProjectionRules.blocked(player,Vec3.ZERO,floor)
                || ProjectionRules.blocked(player,new Vec3(0,2,0),wall))
            throw new AssertionError("Swept collision");
        System.out.println("PASS: thin wall, diagonal crossing, stacked, flat and vertical movement.");
        System.out.println("PASS: projection timing, frame count, crouch stacking and maximum step.");
    }
}
