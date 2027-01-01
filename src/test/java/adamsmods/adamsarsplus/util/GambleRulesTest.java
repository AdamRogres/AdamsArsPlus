package adamsmods.adamsarsplus.util;

public final class GambleRulesTest {
    private static GambleRules roll(int cost, int amp, int speed, int time, int random) {
        return GambleRules.calculate(cost, 120, 20, 200, amp, speed, time, random);
    }

    public static void main(String[] args) {
        net.neoforged.bus.api.BusBuilder.builder().build().register(adamsmods.adamsarsplus.event.Gamble.class);
        var base = roll(120, 0, 0, 0, 0);
        if (base.chance() != .5 || base.interval() != 20 || base.duration() != 200
                || base.exhaustion() != 200 || base.refund() != 0) throw new AssertionError("Base");
        var costly = roll(1000, 0, 0, 0, 0);
        if (costly.chance() < .10 || costly.chance() > .11) throw new AssertionError("Odds");
        var fast = roll(120, 0, 1, 0, 0);
        if (fast.interval() >= 20 || fast.duration() >= 200) throw new AssertionError("Accelerate");
        var longer = roll(120, 0, 0, 1, 0);
        if (longer.exhaustion() != 300 || longer.duration() != 300) throw new AssertionError("Extend");
        var amp = roll(120, 1, 0, 0, 0);
        var damp = roll(120, -1, 0, 0, 0);
        if (amp.chance() >= .5 || amp.duration() <= 200 || damp.chance() <= .5 || damp.duration() >= 200)
            throw new AssertionError("Power");
        if (roll(120,0,0,0,1).chance() >= .5 || roll(120,0,0,0,1).refund() != .25
                || roll(120,0,0,0,6).refund() != 1) throw new AssertionError("Randomize");
        System.out.println("PASS: Idle Death Gamble odds, timing, exhaustion and refund cap.");
    }
}
