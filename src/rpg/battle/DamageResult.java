package rpg.battle;

/** Result of one damage calculation: the final amount and whether it was a crit. */
public class DamageResult {

    private final int amount;
    private final boolean critical;

    public DamageResult(int amount, boolean critical) {
        this.amount = Math.max(1, amount);
        this.critical = critical;
    }

    public int getAmount() {
        return amount;
    }

    public boolean isCritical() {
        return critical;
    }
}
