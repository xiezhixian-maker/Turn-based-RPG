package rpg.model;

/**
 * Every temporary effect a character can carry. {@code periodic} effects deal
 * damage or healing at the start of the owner's turn; the rest modify stats or
 * block the turn.
 */
public enum StatusType {

    POISON("Poison", true, false),
    REGEN("Regen", true, true),
    STUN("Stun", false, false),
    ATTACK_UP("Attack Up", false, true),
    DEFENSE_UP("Defense Up", false, true),
    ATTACK_DOWN("Attack Down", false, false),
    DEFENSE_DOWN("Defense Down", false, false);

    private final String displayName;
    private final boolean periodic;
    private final boolean beneficial;

    StatusType(String displayName, boolean periodic, boolean beneficial) {
        this.displayName = displayName;
        this.periodic = periodic;
        this.beneficial = beneficial;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** True when the effect triggers at the start of the owner's turn. */
    public boolean isPeriodic() {
        return periodic;
    }

    public boolean isBeneficial() {
        return beneficial;
    }
}
