package rpg.battle;

import rpg.model.Combatant;

/** A normal physical attack against one chosen enemy. */
public class AttackAction implements BattleAction {

    private final Combatant target;

    public AttackAction(Combatant target) {
        this.target = target;
    }

    public Combatant getTarget() {
        return target;
    }

    @Override
    public ActionType getType() {
        return ActionType.ATTACK;
    }

    @Override
    public String getLabel() {
        return "Attack";
    }

    @Override
    public ActionResult execute(BattleContext context, Combatant actor) {
        ActionResult result = new ActionResult();
        if (target == null || !target.isAlive()) {
            return result;
        }
        DamageResult damage = DamageCalculator.basicAttack(actor, target, context.getRng());
        target.takeDamage(damage.getAmount());
        result.add(actor.getName() + " attacks " + target.getName() + " for " + damage.getAmount()
                + " damage" + (damage.isCritical() ? " (critical hit!)" : "") + ".");
        if (!target.isAlive()) {
            result.add(target.getName() + " is defeated!");
        }
        return result;
    }
}
