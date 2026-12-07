package rpg.battle;

/** How a battle finished. */
public enum BattleOutcome {

    /** Every monster was defeated. */
    VICTORY,

    /** The player ran out of HP. */
    DEFEAT,

    /** The player escaped from the battle. */
    FLED,

    /** The round limit was reached before either side won. */
    STALEMATE
}
