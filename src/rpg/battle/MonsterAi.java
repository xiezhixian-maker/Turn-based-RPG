package rpg.battle;

import java.util.ArrayList;
import java.util.List;
import rpg.model.Combatant;
import rpg.model.HealingBehaviour;
import rpg.model.Monster;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.model.SkillTarget;
import rpg.util.Rng;

/**
 * Turns a monster's {@link rpg.model.AiType} into an action. Keeping this out of
 * {@code Monster} means the model stays a plain data holder and the decision logic
 * can be swapped or tested on its own.
 *
 * <p>Support monsters delegate healing to their {@link HealingBehaviour}; the AI
 * only decides what to do when no heal is needed.</p>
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
                HealingBehaviour healing = self.getHealing();
                if (healing != null) {
                    HealingBehaviour.Decision decision = healing.decide(self, context.getLivingMonsters());
                    if (decision != null) {
                        return new SkillAction(decision.getSkill(), decision.getTarget());
                    }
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
}
