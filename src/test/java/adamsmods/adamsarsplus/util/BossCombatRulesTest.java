package adamsmods.adamsarsplus.util;

import adamsmods.adamsarsplus.common.entity.custom.BossThreat;
import net.minecraft.world.phys.Vec3;
import static adamsmods.adamsarsplus.util.BossCombatRules.*;
import static adamsmods.adamsarsplus.util.BossCombatRules.Style.*;

public final class BossCombatRulesTest {
    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }

    public static void main(String[] args) {
        net.neoforged.bus.api.BusBuilder.builder().build().register(BossThreat.class);
        check(choose(JOSH, 18,true,false,false,false,false,0,0,0) == 0, "Volley on moving target");
        check(choose(JOSH, 15,false,false,false,false,true,0,0,0) == 1, "Explosion against shield");
        check(choose(JOSH, 18,false,false,false,false,false,10,20,30) == -1, "Pursue on cooldown");
        check(choose(JOSH, 3,false,false,false,false,false,0,0,0) == -1, "No point blank explosions");
        check(choose(CADE, 12,true,false,false,true,false,0,0,0,0,0) == 3, "Ice Burst on slow");
        check(choose(CAM, 3,false,false,false,false,false,0,0,0) == 2, "Close Dismantle");
        check(choose(RYAN, 8,true,false,true,false,false,0,0,0) == 2, "Ignited target");
        check(choose(NICK, 4,false,false,false,false,false,0) == -1, "Nick melee");
        check(choose(MATT, 12,false,false,false,false,false,0,0,0) == 2, "Meteor on stationary target");
        check(choose(ADAM, 10,true,false,false,false,false,0,0,0,0) == 1, "Borrowed school");
        for (var style : Style.values()) {
            for (int mask = 0; mask < 32; mask++) {
                int[] ready = new int[style == CADE ? 5 : style == ADAM ? 4 : style == NICK ? 1 : 3];
                for (int i = 0; i < ready.length; i++) ready[i] = mask >> i & 1;
                int pick = choose(style, 12,true,false,false,false,false,ready);
                check(pick == -1 || ready[pick] == 0, "Never cast on cooldown");
            }
        }
        int history = 0;
        for (int i = 0; i < 3; i++) history = pressure(history,true);
        check(history == 3 && pressure(history,false) < 3, "Sustained pressure and decay");
        check(tactical(JOSH,2,false,false,false,12,false,false,false,false,false,0,0,0)==0,"Fireworks to arrows");
        check(tactical(JOSH,2,false,false,false,3,false,false,false,false,false,0,0,0)==-1,"Abort volley up close");
        check(tactical(ADAM,3,false,false,false,8,false,false,false,false,false,0,0,0,0)==1,"Snare to borrowed spell");
        check(tactical(MATT,1,false,false,false,9,false,false,false,false,false,0,0,0)==0,"Blade follow-up");
        check(tactical(CAM,1,false,false,false,11,true,false,false,false,false,0,0,0)==0,"Delayed lightning");
        check(tactical(RYAN,0,false,false,false,5,false,false,true,false,false,0,0,0)==2,"Burn to eruption");
        check(tactical(CADE,0,false,false,false,9,false,false,false,true,false,0,0,0,10,0)!=3,"Respect combo cooldown");
        check(tactical(NICK,0,false,false,false,3,false,false,false,false,false,0)==-1,"Return to melee");
        check(frontal(new Vec3(1,0,0),new Vec3(3,1,1)), "Nick braces forward");
        check(!frontal(new Vec3(1,0,0),new Vec3(-3,0,0)), "Nick back exposed");
        check(!frontal(new Vec3(1,0,0),new Vec3(0,0,2)), "Nick flank exposed");
        check(combatSpacing(RYAN,true,false,7)<3 && combatSpacing(RYAN,false,false,7)==7,"Ryan pursues fire");
        check(choose(RYAN,3,false,false,true,false,false,0,0,0)==-1,"Ryan melee on burning target");
        check(combatSpacing(CADE,false,true,13)>combatSpacing(CADE,false,false,13),"Cade withdraws after casting");
        Vec3 here = new Vec3(3, 0, 0), retreat = new Vec3(7, 0, 0);
        check(routeScore(retreat,Vec3.ZERO,13,true,1) > routeScore(here,Vec3.ZERO,13,true,1), "Cade retreats");
        check(routeScore(here,Vec3.ZERO,1.6,true,1) > routeScore(retreat,Vec3.ZERO,1.6,true,1), "Close for melee");
        check(routeScore(retreat,Vec3.ZERO,7,false,1) < routeScore(here,Vec3.ZERO,7,true,1), "Prefer clear shot");
        check(lead(new Vec3(5,2,1),40,.3).length() <= 3.00001, "Lead limit");
        check(lead(Vec3.ZERO,40,1).equals(Vec3.ZERO), "Stationary aim");
        check(incoming(new Vec3(4,0,0),new Vec3(1,0,0)), "Incoming arrow");
        check(!incoming(new Vec3(4,0,0),new Vec3(-1,0,0)), "Departing arrow");
        check(!incoming(new Vec3(4,0,0),new Vec3(0,0,1)), "Passing arrow");
        check(threat(true,false,40,15,false) > threat(true,false,0,4,true), "Threat over proximity");
        check(threat(false,true,10,2,false) > threat(true,false,10,10,true), "Break pin");
        check(threat(false,false,10,3,true) < threat(true,false,10,10,false), "Return to player");
        System.out.println("PASS: seven boss kits, cooldowns, projectile prediction, defensive reactions and threat.");
    }
}
