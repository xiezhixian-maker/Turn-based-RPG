package rpg.battle;

import rpg.model.Combatant;
import rpg.model.DamageType;
import rpg.util.Rng;

/**
 * The single place where damage is computed.
 *
 * <pre>
 * damage = (ATK * power% ) - defenseFactor
 * crit   = CRIT% chance, x1.75
 * defend = halved
 * spread = +/- 10%
 * minimum = 1
 * </pre>
 *
 * PHYSICAL uses 50% of the defender's DEF, MAGIC uses 25%, TRUE ignores DEF.
 */
public final class DamageCalculator {

    private DamageCalculator() {
    }

    public static DamageResult compute(Combatant attacker, Combatant defender,
                                       int powerPercent, DamageType type, Rng rng) {
        double raw = attacker.getAttack() * powerPercent / 100.0;

        double mitigation;
        switch (type) {
            case PHYSICAL:
                mitigation = defender.getDefense() * 0.5;
                break;
            case MAGIC:
                mitigation = defender.getDefense() * 0.25;
                break;
            case TRUE:
            default:
                mitigation = 0;
                break;
        }

        double damage = Math.max(1.0, raw - mitigation);
        boolean critical = rng.chance(attacker.getCritRate());
        if (critical) {
            damage *= 1.75;
        }
        if (defender.isDefending()) {
            damage *= 0.5;
        }
        damage *= 0.9 + rng.nextDouble() * 0.2;

        int amount = Math.max(1, (int) Math.round(damage));
        return new DamageResult(amount, critical);
    }

    public static DamageResult basicAttack(Combatant attacker, Combatant defender, Rng rng) {
        return compute(attacker, defender, 100, DamageType.PHYSICAL, rng);
    }
}
