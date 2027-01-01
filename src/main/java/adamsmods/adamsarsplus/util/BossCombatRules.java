package adamsmods.adamsarsplus.util;

import net.minecraft.world.phys.Vec3;

public final class BossCombatRules {
    public enum Style {
        CADE(13), RYAN(7), NICK(3), CAM(5), MATT(9), ADAM(8), JOSH(15);
        public final double spacing;
        Style(double spacing) { this.spacing = spacing; }
    }

    public static boolean frontal(Vec3 facing, Vec3 source) {
        return facing.dot(source.multiply(1,0,1).normalize()) >= .5;
    }

    public static double combatSpacing(Style style, boolean burning, boolean withdrawing, double normal) {
        if (style == Style.RYAN && burning) return 2.8;
        if (style == Style.CADE) return withdrawing ? 19 : Math.max(14, normal);
        return normal;
    }

    public static Vec3 lead(Vec3 motion, double distance, double speed) {
        Vec3 offset = motion.scale(.55 * distance / Math.max(.1, speed));
        return offset.lengthSqr() > 9 ? offset.normalize().scale(3) : offset;
    }

    public static boolean incoming(Vec3 toward, Vec3 velocity) {
        double speed = velocity.lengthSqr();
        if (speed < .0001) return false;
        double ticks = toward.dot(velocity) / speed;
        return ticks > 0 && ticks <= 20 && toward.subtract(velocity.scale(ticks)).lengthSqr() < 4;
    }

    public static double routeScore(Vec3 point, Vec3 aim, double spacing, boolean sight, int route) {
        double score = (sight ? 16 : 0) - Math.abs(point.distanceTo(aim) - spacing)
                - Math.abs(point.y - aim.y) * .25 + (route == 0 ? 1.5 : 0);
        if (!sight && route >= 3 && route <= 5) score += 5;
        return score;
    }

    public static double threat(boolean player, boolean pinning, double damage, double distance, boolean current) {
        return (player ? 18 : 0) + (pinning ? 45 : 0) + Math.min(35, damage * .6)
                - Math.min(40, distance * .65) + (current ? 6 : 0);
    }

    // Bias only available spells. A follow-up never bypasses range or cooldown checks.
    public static int tactical(Style style, int previous, boolean rushed, boolean kited,
                               boolean crowded, double distance, boolean mobile, boolean airborne,
                               boolean burning, boolean frozen, boolean blocking, int... cooldowns) {
        int preferred = switch (style) {
            case CADE -> frozen && (previous == 0 || previous == 2) ? 3
                    : crowded || rushed ? 2 : previous == 2 ? 0 : -1;
            case RYAN -> burning && distance < 4 ? -1 : rushed || crowded && distance < 6 ? 1
                    : (previous == 0 || previous == 1) && burning ? 2 : -1;
            case NICK -> -1; // His follow-up is a melee goal.
            case CAM -> distance < 5 ? 2 : previous == 1 ? 0 : kited || previous == 0 ? 1 : -1;
            case MATT -> rushed ? 1 : crowded || previous == 0 && !mobile ? 2 : previous == 1 ? 0 : -1;
            case ADAM -> previous == 3 ? 1 : rushed ? 2 : kited || crowded ? 3 : -1;
            case JOSH -> previous == 2 ? 0 : crowded && distance >= 7 ? 1
                    : previous == 0 && !mobile && distance >= 7 ? 1 : kited ? 2 : -1;
        };
        if (preferred >= 0 && preferred < cooldowns.length && cooldowns[preferred] <= 0) {
            int[] isolated = cooldowns.clone();
            for (int i = 0; i < isolated.length; i++) if (i != preferred) isolated[i] = 1;
            if (choose(style,distance,mobile,airborne,burning,frozen,blocking,isolated) == preferred)
                return preferred;
        }
        return choose(style,distance,mobile,airborne,burning,frozen,blocking,cooldowns);
    }

    public static int pressure(int history, boolean sustained) {
        return Math.clamp(history + (sustained ? 1 : -2), 0, 6);
    }

    // A zero score excludes an attack. Always leave a close-range option for the melee goals.
    public static int choose(Style style, double distance, boolean mobile, boolean airborne,
                             boolean burning, boolean frozen, boolean blocking, int... cooldowns) {
        int best = -1, score = 0;
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) continue;
            int value = switch (style) {
                case CADE -> switch (i) {
                    case 0 -> mobile && !frozen ? 9 : 4;
                    case 1 -> frozen ? 11 : 6;
                    case 2 -> !frozen && distance < 10 ? 8 : 3;
                    case 3 -> frozen ? 12 : 2;
                    default -> !mobile ? 8 : 3;
                };
                case RYAN -> switch (i) {
                    case 0 -> distance < 4 ? 0 : burning ? 4 : 8;
                    case 1 -> burning && distance < 4 ? 0 : distance < 6 ? 9 : 3;
                    default -> distance < 4 ? 0 : burning || !mobile ? 10 : 5;
                };
                case NICK -> distance > 6 || airborne ? 8 : 0;
                case CAM -> switch (i) {
                    case 0 -> distance > 4 ? 6 : 0;
                    case 1 -> airborne || distance > 8 ? 9 : 3;
                    default -> distance < 5 ? 10 : 0;
                };
                case MATT -> i == 1 ? (distance < 6 ? 9 : 5)
                        : i == 2 ? (mobile ? 3 : 8) : (distance > 4 ? 6 : 0);
                case ADAM -> i == 1 ? (mobile || airborne || blocking ? 10 : 6)
                        : i == 2 ? (distance < 7 ? 9 : 2)
                        : i == 3 ? (mobile ? 8 : 4) : (distance > 4 ? 7 : 0);
                case JOSH -> distance < 4 ? 0 : switch (i) {
                    case 0 -> mobile || airborne ? 10 : 5;
                    case 1 -> distance >= 7 ? (blocking || !mobile ? 9 : 6) : 0;
                    default -> distance > 5 ? 7 : 0;
                };
            };
            if (value > score) {
                best = i;
                score = value;
            }
        }
        return best;
    }
}
