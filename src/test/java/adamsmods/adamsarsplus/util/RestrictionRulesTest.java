package adamsmods.adamsarsplus.util;

import adamsmods.adamsarsplus.network.RestrictionMove.Action;
import net.minecraft.world.phys.Vec3;

public class RestrictionRulesTest {
    public static void main(String[] args) {
        net.neoforged.bus.api.BusBuilder.builder().build().register(adamsmods.adamsarsplus.event.Restriction.class);
        if (RestrictionRules.fallMultiplier(0) != 1 || RestrictionRules.fallMultiplier(250) != .75f
                || RestrictionRules.fallMultiplier(625) != .375f || RestrictionRules.fallMultiplier(1000) != 0
                || RestrictionRules.fallMultiplier(1500) != 0) throw new AssertionError("Fall scaling");
        if (RestrictionRules.canCast(1199,1,1,0) || !RestrictionRules.canCast(1200,600,1,1)
                || RestrictionRules.canCast(1201,601,1,0) || RestrictionRules.canCast(1600,50,19,20)
                || RestrictionRules.cooldown(50) != 20 || RestrictionRules.cooldown(75) != 30
                || RestrictionRules.cooldown(600) != 240 || RestrictionRules.cooldown(1) != 1)
            throw new AssertionError("Tool threshold, cap or cooldown");
        int normal = RestrictionRules.sacrificed(2000, false);
        int earth = RestrictionRules.sacrificed(1000, true);
        if (normal != 2000 || earth != normal || RestrictionRules.bonus(earth, 250) != 8
                || RestrictionRules.bonus(1999, 250) != 7 || RestrictionRules.bonus(249,250) != 0)
            throw new AssertionError("Earth and focus sacrifice");
        if (RestrictionRules.gravityModifier(0) != -.5 || RestrictionRules.gravityModifier(19) != -.5
                || RestrictionRules.gravityModifier(20) != 0 || RestrictionRules.gravityModifier(-1) != 0)
            throw new AssertionError("Double jump gravity window");
        Vec3 forward = RestrictionRules.dash(Action.FORWARD, 0, -.4);
        if (forward.y != -.4 || forward.z <= 0 || RestrictionRules.dash(Action.LEFT,0,0).x <= 0
                || RestrictionRules.dash(Action.RIGHT,0,0).x >= 0 || RestrictionRules.dash(Action.BACK,0,0).z >= 0
                || RestrictionRules.dash(Action.FORWARD,90,0).x >= 0) throw new AssertionError("Dash");
        System.out.println("PASS: Heavenly Restriction event registration, Earth synergy, scaling and dash directions.");
    }
}
