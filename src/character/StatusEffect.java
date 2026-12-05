package character;

/** One active status effect on a combatant. */
public final class StatusEffect {

    private final StatusType type;
    private final int percent;
    private int remainingTurns;

    public StatusEffect(StatusType type, int percent, int remainingTurns) {
        this.type = type;
        this.percent = percent;
        this.remainingTurns = Math.max(1, remainingTurns);
    }

    public StatusType getType() {
        return type;
    }

    public int getPercent() {
        return percent;
    }

    public int getRemainingTurns() {
        return remainingTurns;
    }

    /** Shortens the effect by one turn and reports whether it has now expired. */
    public boolean tick() {
        remainingTurns--;
        return remainingTurns <= 0;
    }

    /** Re-applying the same effect keeps the longer duration. */
    public void extend(int turns) {
        remainingTurns = Math.max(remainingTurns, turns);
    }

    @Override
    public String toString() {
        return type.getLabel() + " (" + remainingTurns + ")";
    }
}
