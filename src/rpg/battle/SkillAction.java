package rpg.battle;

import rpg.model.Combatant;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.model.SkillTarget;
import rpg.model.StatusEffect;

/**
 * Casts a skill. One class handles damage, healing, draining and status effects
 * because {@link Skill} is data-driven: the numbers come from the definition in
 * {@code GameData}, not from a subclass per skill.
 */
public class SkillAction implements BattleAction {

    private final Skill skill;
    private final Combatant target;

    public SkillAction(Skill skill, Combatant target) {
        this.skill = skill;
        this.target = target;
    }

    public Skill getSkill() {
        return skill;
    }

    @Override
    public ActionType getType() {
        return ActionType.SKILL;
    }

    @Override
    public String getLabel() {
        return skill.getName();
    }

    @Override
    public ActionResult execute(BattleContext context, Combatant actor) {
        ActionResult result = new ActionResult();
        if (!actor.consumeMp(skill.getMpCost())) {
            result.add(actor.getName() + " lacks the MP for " + skill.getName() + ".");
            return result;
        }
        if (actor instanceof Player) {
            ((Player) actor).startCooldown(skill);
        }
        result.add(actor.getName() + " uses " + skill.getName() + "!");

        switch (skill.getTarget()) {
            case SELF:
                apply(context, actor, actor, result);
                break;
            case ALL_ENEMIES:
                for (Combatant enemy : context.getLivingMonsters()) {
                    apply(context, actor, enemy, result);
                }
                break;
            case SINGLE_ENEMY:
            default:
                Combatant actualTarget = target != null && target.isAlive()
                        ? target
                        : context.firstTargetableMonster();
                if (actualTarget == null && skill.getHealPercent() > 0) {
                    actualTarget = actor;
                }
                if (actualTarget != null) {
                    apply(context, actor, actualTarget, result);
                }
                break;
        }
        applySelfStatus(actor, result);
        return result;
    }

    private void apply(BattleContext context, Combatant actor, Combatant target, ActionResult result) {
        if (skill.getHealPercent() > 0 && target.getHp() < target.getMaxHp()) {
            int amount = Math.max(1, target.getMaxHp() * skill.getHealPercent() / 100);
            int before = target.getHp();
            target.heal(amount);
            result.add(target.getName() + " recovers " + (target.getHp() - before) + " HP.");
        }

        if (skill.dealsDamage()) {
            DamageResult damage = DamageCalculator.compute(actor, target, skill.getPowerPercent(),
                    skill.getDamageType(), context.getRng());
            target.takeDamage(damage.getAmount());
            result.add(target.getName() + " takes " + damage.getAmount() + " damage"
                    + (damage.isCritical() ? " (critical hit!)" : "") + ".");
            if (skill.getDrainPercent() > 0) {
                int drain = Math.max(1, damage.getAmount() * skill.getDrainPercent() / 100);
                int before = actor.getHp();
                actor.heal(drain);
                result.add(actor.getName() + " drains " + (actor.getHp() - before) + " HP.");
            }
            if (!target.isAlive()) {
                result.add(target.getName() + " is defeated!");
                return;
            }
        }

        if (skill.getStatusType() != null && target.isAlive()
                && context.getRng().chance(skill.getStatusChance())) {
            target.addStatus(new StatusEffect(skill.getStatusType(), skill.getStatusDuration(),
                    skill.getStatusMagnitude()));
            result.add(target.getName() + " is affected by " + skill.getStatusType().getDisplayName() + ".");
        }
    }

    /** Reckless skills put a status on the caster itself after they resolve. */
    private void applySelfStatus(Combatant actor, ActionResult result) {
        if (skill.getSelfStatusType() == null || !actor.isAlive()) {
            return;
        }
        actor.addStatus(new StatusEffect(skill.getSelfStatusType(), skill.getSelfStatusDuration(),
                skill.getSelfStatusMagnitude()));
        result.add(actor.getName() + " is affected by "
                + skill.getSelfStatusType().getDisplayName() + ".");
    }
}
