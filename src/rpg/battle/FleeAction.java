package rpg.battle;

import rpg.model.Combatant;

/**
 * Attempts to escape. The base chance is 60% and rises by 2 points for every point
 * of SPD the actor has over the fastest living enemy, up to 90%.
 */
public class FleeAction implements BattleAction {

    private static final int BASE_CHANCE = 60;

    @Override
    public ActionType getType() {
        return ActionType.FLEE;
    }

    @Override
    public String getLabel() {
        return "Flee";
    }

    @Override
    public ActionResult execute(BattleContext context, Combatant actor) {
        ActionResult result = new ActionResult();
        int fastestEnemy = 0;
        for (Combatant enemy : context.getLivingMonsters()) {
            fastestEnemy = Math.max(fastestEnemy, enemy.getSpeed());
        }
        int chance = Math.min(90, BASE_CHANCE + (actor.getSpeed() - fastestEnemy) * 2);
        if (context.getRng().chance(chance)) {
            context.setFled(true);
            result.add(actor.getName() + " escaped from the battle.");
            result.setBattleEnding(true);
        } else {
            result.add(actor.getName() + " failed to escape!");
        }
        return result;
    }
}
