package rpg.battle;

/** The five things a combatant can do on its turn. */
public enum ActionType {

    ATTACK("Attack"),
    SKILL("Skill"),
    ITEM("Item"),
    DEFEND("Defend"),
    FLEE("Flee");

    private final String displayName;

    ActionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
