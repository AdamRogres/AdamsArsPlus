package adamsmods.adamsarsplus.util;

public final class SpiritRules {
    private SpiritRules() {}

    public static int threshold(int base, int step, int cap, int amplification) {
        return Math.min(cap, base + step * Math.max(0, amplification));
    }

    // Offset the comparison only. The captured creature retains its real health.
    public static double captureLimit(double maximum, int percent, double spellPower) {
        return Math.min(maximum, maximum * percent / 100.0 + Math.max(0, spellPower));
    }

    public static int strength(int amp) { return (amp + 3) / 4; }
    public static double armor(int amp) { return amp / 2.0; }
    public static double copyCost(double maxHealth) {
        double quarter = maxHealth / 4.0;
        return quarter * quarter;
    }
    public static boolean canPay(double mana, double cost) {
        return Double.isFinite(cost) && cost > 0 && mana >= cost;
    }

    // Search hotbar, main storage, then offhand. Never treat armor as storage.
    public static int searchSlot(int index, int storageSize, int offhand) {
        if (index >= 0 && index < storageSize) return index;
        return index == storageSize ? offhand : -1;
    }

    public static int slot(int aoe, int pierce) {
        return aoe < 0 || aoe > 8 || pierce < 0 || pierce > 2 ? -1 : pierce * 9 + aoe;
    }
}
