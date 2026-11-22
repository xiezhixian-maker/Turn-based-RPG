package rpg.battle;

import rpg.model.Player;

/**
 * Supplies the player's action for the current turn. The console UI implements
 * this interactively; {@code SelfTest} implements it with a script, which is how
 * whole battles can be tested without any keyboard input.
 */
public interface PlayerActionProvider {

    BattleAction chooseAction(Player player, BattleContext context);
}
