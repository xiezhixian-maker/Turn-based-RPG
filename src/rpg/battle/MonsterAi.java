package rpg.battle;

import java.util.ArrayList;
import java.util.List;
import rpg.model.Combatant;
import rpg.model.Monster;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.model.SkillTarget;
import rpg.util.Rng;

/**
 * Turns a monster's {@link rpg.model.AiType} into an action. Keeping this out of
 * {@code Monster} means the model stays a plain data holder and the decision logic
 * can be swapped or tested on its own.
 */
public class MonsterAi {

    public BattleAction decide(Monster self, BattleContext context) {
        Rng rng = context.getRng();
        Player player = context.getPlayer();

        switch (self.getAiType()) {
            case DEFENSIVE:
                if (rng.chance(25)) {
                    return new DefendAction();
                }
                return new AttackAction(player);

            case SUPPORT: {
                Monster wounded = mostWoundedAlly(self, context);
                Skill heal = self.findHealingSkill();
                if (heal != null && wounded != null && self.getMp() >= heal.getMpCost() && rng.chance(70)) {
                    return new SkillAction(heal, wounded);
                }
                return skillOrAttack(self, player, rng);
            }

            case RANDOM: {
                int roll = rng.nextInt(100);
                if (roll < 20) {
                    return new DefendAction();
                }
                if (roll < 55) {
                    return skillOrAttack(self, player, rng);
                }
                return new AttackAction(player);
            }

            case AGGRESSIVE:
            default:
                return skillOrAttack(self, player, rng);
        }
    }

    private BattleAction skillOrAttack(Monster self, Combatant target, Rng rng) {
        List<Skill> usable = new ArrayList<>();
        for (Skill skill : self.getSkills()) {
            if (skill.dealsDamage() && skill.getTarget() == SkillTarget.SINGLE_ENEMY
                    && self.getMp() >= skill.getMpCost()) {
                usable.add(skill);
            }
        }
        if (!usable.isEmpty() && rng.chance(40)) {
            return new SkillAction(usable.get(rng.nextInt(usable.size())), target);
        }
        return new AttackAction(target);
    }

    /** The wounded ally below 60% HP with the lowest ratio, or null. */
    private Monster mostWoundedAlly(Monster self, BattleContext context) {
        Monster best = null;
        double lowestRatio = 0.6;
        for (Monster monster : context.getLivingMonsters()) {
            if (monster == self) {
                continue;
            }
            double ratio = (double) monster.getHp() / monster.getMaxHp();
            if (ratio < lowestRatio) {
                lowestRatio = ratio;
                best = monster;
            }
        }
        return best;
    }
}
