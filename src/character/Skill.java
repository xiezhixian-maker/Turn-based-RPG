package character;

/**
 * A skill a hero can use in battle.
 *
 * <p>Skills are plain data: the battle code reads the numbers and decides what to do, which keeps
 * every class's skill list in one readable place.</p>
 */
public final class Skill {

    /** Who a skill may be aimed at. */
    public enum Target {
        ONE_ENEMY,
        ALL_ENEMIES,
        ONE_ALLY,
        ALL_ALLIES,
        SELF
    }

    /** How the damage of a skill is mitigated. */
    public enum Damage {
        NONE,
        PHYSICAL,
        MAGIC
    }

    private final String id;
    private final String name;
    private final String description;
    private final int mpCost;
    private final int requiredLevel;
    private final Target target;
    private final Damage damage;
    private final int power;
    private final int hits;
    private final int healPercent;
    private final int critBonus;
    private final StatusType inflicts;
    private final int inflictChance;
    private final int inflictTurns;
    private final StatusType buff;
    private final int buffPercent;
    private final int buffTurns;

    private Skill(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.mpCost = builder.mpCost;
        this.requiredLevel = builder.requiredLevel;
        this.target = builder.target;
        this.damage = builder.damage;
        this.power = builder.power;
        this.hits = builder.hits;
        this.healPercent = builder.healPercent;
        this.critBonus = builder.critBonus;
        this.inflicts = builder.inflicts;
        this.inflictChance = builder.inflictChance;
        this.inflictTurns = builder.inflictTurns;
        this.buff = builder.buff;
        this.buffPercent = builder.buffPercent;
        this.buffTurns = builder.buffTurns;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getMpCost() {
        return mpCost;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public Target getTarget() {
        return target;
    }

    public Damage getDamage() {
        return damage;
    }

    public int getPower() {
        return power;
    }

    public int getHits() {
        return hits;
    }

    public int getHealPercent() {
        return healPercent;
    }

    public int getCritBonus() {
        return critBonus;
    }

    public StatusType getInflicts() {
        return inflicts;
    }

    public int getInflictChance() {
        return inflictChance;
    }

    public int getInflictTurns() {
        return inflictTurns;
    }

    public StatusType getBuff() {
        return buff;
    }

    public int getBuffPercent() {
        return buffPercent;
    }

    public int getBuffTurns() {
        return buffTurns;
    }

    public boolean isHealing() {
        return healPercent > 0;
    }

    public boolean isBuff() {
        return buff != null;
    }

    /** One-line form used by the skill menu: {@code Power Slash      6 MP}. */
    public String menuLine() {
        String cost = mpCost + " MP";
        return String.format("%-16s %-6s %s", name, cost, description);
    }

    @Override
    public String toString() {
        return name;
    }

    /** Small builder so the class files read like a table instead of a constructor call. */
    public static final class Builder {

        private final String id;
        private final String name;
        private String description = "";
        private int mpCost = 1;
        private int requiredLevel = 1;
        private Target target = Target.ONE_ENEMY;
        private Damage damage = Damage.NONE;
        private int power = 0;
        private int hits = 1;
        private int healPercent = 0;
        private int critBonus = 0;
        private StatusType inflicts = null;
        private int inflictChance = 0;
        private int inflictTurns = 1;
        private StatusType buff = null;
        private int buffPercent = 0;
        private int buffTurns = 3;

        public Builder(String id, String name) {
            this.id = id;
            this.name = name;
        }

        public Builder description(String value) {
            this.description = value;
            return this;
        }

        public Builder mpCost(int value) {
            this.mpCost = value;
            return this;
        }

        public Builder requiredLevel(int value) {
            this.requiredLevel = value;
            return this;
        }

        public Builder target(Target value) {
            this.target = value;
            return this;
        }

        public Builder damage(Damage value, int powerPercent) {
            this.damage = value;
            this.power = powerPercent;
            return this;
        }

        public Builder hits(int value) {
            this.hits = value;
            return this;
        }

        public Builder heal(int percent) {
            this.healPercent = percent;
            return this;
        }

        public Builder critBonus(int value) {
            this.critBonus = value;
            return this;
        }

        public Builder inflicts(StatusType type, int chance, int turns) {
            this.inflicts = type;
            this.inflictChance = chance;
            this.inflictTurns = turns;
            return this;
        }

        public Builder buff(StatusType type, int percent, int turns) {
            this.buff = type;
            this.buffPercent = percent;
            this.buffTurns = turns;
            return this;
        }

        public Skill build() {
            return new Skill(this);
        }
    }
}
