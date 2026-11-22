package rpg.model;

/**
 * The four playable classes. A class owns its starting stats and the growth that
 * is added to those stats on every level-up, so both a new character and a
 * character restored from a save file can be rebuilt from level alone.
 */
public enum CharacterClass {

    WARRIOR("Warrior",
            "High HP and defense. Reliable physical damage and self-buffs.",
            new StatBlock(165, 30, 19, 13, 8, 5),
            new StatBlock(17, 3, 3, 2, 1, 0)),

    MAGE("Mage",
            "Large MP pool and strong magic. Fragile, but heals and debuffs.",
            new StatBlock(115, 75, 16, 8, 10, 6),
            new StatBlock(8, 8, 3, 1, 1, 1)),

    ARCHER("Archer",
            "Fast and accurate. Multi-target shots and poison arrows.",
            new StatBlock(135, 40, 17, 9, 13, 15),
            new StatBlock(12, 4, 3, 1, 2, 1)),

    ROGUE("Rogue",
            "Fastest class with the highest crit rate. Burst damage and drain.",
            new StatBlock(125, 35, 16, 8, 15, 22),
            new StatBlock(11, 3, 3, 1, 2, 1));

    private final String displayName;
    private final String description;
    private final StatBlock baseStats;
    private final StatBlock growth;

    CharacterClass(String displayName, String description, StatBlock baseStats, StatBlock growth) {
        this.displayName = displayName;
        this.description = description;
        this.baseStats = baseStats;
        this.growth = growth;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public StatBlock getBaseStats() {
        return baseStats.copy();
    }

    public StatBlock getGrowth() {
        return growth.copy();
    }

    /** Stats of this class at an arbitrary level, used when loading a save. */
    public StatBlock statsAtLevel(int level) {
        StatBlock stats = baseStats.copy();
        for (int i = 1; i < level; i++) {
            stats.add(growth);
        }
        return stats;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
