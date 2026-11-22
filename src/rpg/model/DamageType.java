package rpg.model;

/** How a hit is mitigated by the defender's DEF stat. */
public enum DamageType {

    /** Reduced by the full defense value. */
    PHYSICAL("Physical"),

    /** Reduced by a quarter of the defense value. */
    MAGIC("Magic"),

    /** Ignores defense entirely (poison, true damage). */
    TRUE("True");

    private final String displayName;

    DamageType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
