package rpg.model;

/**
 * One line of the battle history shown in the status screen and stored in the
 * save file.
 */
public class BattleRecord {

    private final String outcome;
    private final String monsters;
    private final int rounds;
    private final int expGained;
    private final int goldGained;

    public BattleRecord(String outcome, String monsters, int rounds, int expGained, int goldGained) {
        this.outcome = outcome;
        this.monsters = monsters;
        this.rounds = rounds;
        this.expGained = expGained;
        this.goldGained = goldGained;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getMonsters() {
        return monsters;
    }

    public int getRounds() {
        return rounds;
    }

    public int getExpGained() {
        return expGained;
    }

    public int getGoldGained() {
        return goldGained;
    }

    /** One-line rendering used by the status screen. */
    public String format() {
        return String.format("%-8s %-28s %2d rounds  +%d EXP  +%d gold",
                outcome, monsters, rounds, expGained, goldGained);
    }

    /** Encoded form used by {@code SaveManager}: outcome|monsters|rounds|exp|gold */
    public String encode() {
        return outcome + "|" + monsters + "|" + rounds + "|" + expGained + "|" + goldGained;
    }

    public static BattleRecord decode(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 5) {
            return null;
        }
        try {
            return new BattleRecord(parts[0], parts[1], Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3]), Integer.parseInt(parts[4]));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
