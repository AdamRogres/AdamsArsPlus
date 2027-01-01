package adamsmods.adamsarsplus.util;

public record GambleRules(double chance, int interval, int duration, int exhaustion, double refund) {
    public static GambleRules calculate(int mana, double scale, int period, int ticks, double amp,
                                        double acceleration, double extend, int randomize) {
        double base = scale / (scale + Math.max(0, mana));
        double odds = Math.min(1, base * Math.pow(.8, amp + randomize));
        double speed = 1 + .5 * Math.max(0, acceleration);
        int interval = Math.max(1, (int) Math.round(period / speed));
        double time = 1 + .5 * Math.max(0, extend);
        double strength = amp >= 0 ? 1 + .25 * amp : 1 / (1 - .25 * amp);
        int duration = Math.clamp(Math.round(ticks * time * strength / Math.sqrt(speed)), interval, 72000);
        return new GambleRules(odds, interval, duration, Math.clamp(Math.round(200 * time), 1, 72000),
                Math.min(1, .25 * randomize));
    }
}
