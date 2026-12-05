package character;

/**
 * Status effects a battle can place on a hero or on a monster.
 *
 * <p>{@code percent} is the strength of the effect: the damage share for the damage-over-time
 * effects and the stat change for the stat modifiers.</p>
 */
public enum StatusType {

    POISON("Poison", 5, true),
    BURN("Burn", 7, true),
    STUN("Stun", 0, true),
    ATK_DOWN("ATK Down", 25, true),
    DEF_DOWN("DEF Down", 25, true),
    SPD_DOWN("SPD Down", 30, true),
    DEF_UP("DEF Up", 40, false);

    private final String label;
    private final int percent;
    private final boolean detrimental;

    StatusType(String label, int percent, boolean detrimental) {
        this.label = label;
        this.percent = percent;
        this.detrimental = detrimental;
    }

    public String getLabel() {
        return label;
    }

    public int getPercent() {
        return percent;
    }

    public boolean isDetrimental() {
        return detrimental;
    }

    /** True for effects that hurt the owner at the start of its turn. */
    public boolean isPeriodicDamage() {
        return this == POISON || this == BURN;
    }
}
