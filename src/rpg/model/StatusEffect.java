package rpg.model;

/**
 * One active status effect on a character: a type, a remaining duration in turns
 * and a magnitude whose meaning depends on the type (percent for stat modifiers,
 * percent of max HP for poison / regen).
 */
public class StatusEffect {

    private final StatusType type;
    private final int magnitude;
    private int remainingTurns;

    public StatusEffect(StatusType type, int remainingTurns, int magnitude) {
        this.type = type;
        this.remainingTurns = Math.max(1, remainingTurns);
        this.magnitude = magnitude;
    }

    public StatusType getType() {
        return type;
    }

    public int getMagnitude() {
        return magnitude;
    }

    public int getRemainingTurns() {
        return remainingTurns;
    }

    /** Extends the effect to at least {@code turns} remaining. */
    public void refresh(int turns) {
        if (turns > remainingTurns) {
            remainingTurns = turns;
        }
    }

    /** @return true when the effect has run out and should be removed */
    public boolean tick() {
        remainingTurns--;
        return remainingTurns <= 0;
    }

    public String describe() {
        return type.getDisplayName() + "(" + remainingTurns + ")";
    }

    @Override
    public String toString() {
        return describe();
    }
}
