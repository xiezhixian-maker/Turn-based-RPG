package rpg.battle;

import rpg.model.Combatant;

/**
 * Command pattern: every menu entry produces one of these, and the engine simply
 * calls {@link #execute(BattleContext, Combatant)} without knowing which concrete
 * action it is holding. Adding a new action therefore touches no engine code.
 */
public interface BattleAction {

    ActionType getType();

    /** Short label used by the UI and by the battle log. */
    String getLabel();

    ActionResult execute(BattleContext context, Combatant actor);
}
