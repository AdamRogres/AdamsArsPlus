package adamsmods.adamsarsplus.util;

public final class SpiritRulesTest {
    public static void main(String[] args) {
        for (int i=0; i<27; i++) {
            if (SpiritRules.slot(i%9, i/9) != i) throw new AssertionError(i);
        }
        if (SpiritRules.slot(9,0)!=-1 || SpiritRules.slot(0,3)!=-1 || SpiritRules.slot(-1,1)!=-1)
            throw new AssertionError("Slot wrapped");
        for (int amp=0; amp<20; amp++) {
            if (SpiritRules.threshold(10,2,30,amp) != Math.min(30,10+amp*2)) throw new AssertionError(amp);
        }
        if (SpiritRules.threshold(5,4,15,2)!=13 || SpiritRules.threshold(5,4,15,3)!=15)
            throw new AssertionError("Config");
        for (int amp = 0; amp <= 32; amp++) {
            if (SpiritRules.strength(amp) != Math.ceil(amp / 4.0) || SpiritRules.armor(amp) != amp * .5)
                throw new AssertionError("Deployment buff " + amp);
        }
        double cost = SpiritRules.copyCost(21);
        if (cost != 27.5625 || SpiritRules.canPay(cost - .01, cost) || !SpiritRules.canPay(cost, cost)
                || SpiritRules.copyCost(100) != 625 || SpiritRules.canPay(10, Double.NaN))
            throw new AssertionError("Copy cost");
        System.out.println("PASS: deployment scaling, fractional copy cost and mana boundary.");
        System.out.println("PASS: 27 Ender Chest slots, invalid addresses, capture scaling and cap.");
    }
}
