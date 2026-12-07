package rpg.model;

/** Who a skill can be aimed at. */
public enum SkillTarget {

    /** One chosen enemy. */
    SINGLE_ENEMY("one enemy"),

    /** Every living enemy in the battle. */
    ALL_ENEMIES("all enemies"),

    /** Every living ally of the caster. */
    ALL_ALLIES("all allies"),

    /** The caster only. */
    SELF("self");

    private final String displayName;

    SkillTarget(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
