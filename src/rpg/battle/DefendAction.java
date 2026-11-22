package rpg.battle;

import rpg.model.Combatant;

/**
 * Halves all incoming damage for the rest of the round. The defend flag is reset
 * at the start of every round by the engine.
 */
public class DefendAction implements BattleAction {

    @Override
    public ActionType getType() {
        return ActionType.DEFEND;
    }

    @Override
    public String getLabel() {
        return "Defend";
    }

    @Override
    public ActionResult execute(BattleContext context, Combatant actor) {
        actor.setDefending(true);
        ActionResult result = new ActionResult();
        result.add(actor.getName() + " takes a defensive stance. Damage taken is halved this round.");
        return result;
    }
}
