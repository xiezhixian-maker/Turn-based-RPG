package rpg.model;

/** Behaviour profile used by the monster AI. */
public enum AiType {

    /** Always attacks the player, occasionally with a skill. */
    AGGRESSIVE("Aggressive"),

    /** Sometimes defends, otherwise attacks. */
    DEFENSIVE("Defensive"),

    /** Heals a wounded ally when possible, otherwise attacks. */
    SUPPORT("Support"),

    /** Picks an action at random. */
    RANDOM("Random");

    private final String displayName;

    AiType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
