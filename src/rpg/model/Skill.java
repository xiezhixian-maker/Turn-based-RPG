package rpg.model;

/**
 * An immutable description of a skill. Instances are defined once in
 * {@code rpg.data.GameData} and shared by every character that can use them; all
 * mutable state (remaining cooldown) lives on the character.
 *
 * <p>Definition style:</p>
 * <pre>
 * new Skill("fireball", "Fireball", "Hurls a ball of fire.", CharacterClass.MAGE, 1, 10, 2, SkillTarget.SINGLE_ENEMY)
 *         .withDamage(150, DamageType.MAGIC)
 * </pre>
 */
public class Skill {

    private final String id;
    private final String name;
    private final String description;
    private final CharacterClass owner;
    private final int requiredLevel;
    private final int mpCost;
    private final int cooldownTurns;
    private final SkillTarget target;

    private int powerPercent;
    private DamageType damageType = DamageType.PHYSICAL;
    private int healPercent;
    private int drainPercent;
    private int hits = 1;
    private StatusType statusType;
    private int statusChance;
    private int statusDuration;
    private int statusMagnitude;

    private StatusType selfStatusType;
    private int selfStatusDuration;
    private int selfStatusMagnitude;

    public Skill(String id, String name, String description, CharacterClass owner,
                 int requiredLevel, int mpCost, int cooldownTurns, SkillTarget target) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.owner = owner;
        this.requiredLevel = Math.max(1, requiredLevel);
        this.mpCost = Math.max(0, mpCost);
        this.cooldownTurns = Math.max(0, cooldownTurns);
        this.target = target;
    }

    /** Makes this skill deal damage, where {@code percent} is attack-scaling. */
    public Skill withDamage(int percent, DamageType type) {
        this.powerPercent = percent;
        this.damageType = type;
        return this;
    }

    /**
     * Makes this skill strike its target several times. Every hit rolls damage
     * and criticals separately, so a 2 x 70% skill is more reliable than one
     * 140% hit but can also crit twice.
     */
    public Skill withHits(int hits) {
        this.hits = Math.max(1, hits);
        return this;
    }

    /** Makes this skill heal its target for a percentage of the target's max HP. */
    public Skill withHeal(int percent) {
        this.healPercent = percent;
        return this;
    }

    /** Heals the caster for a percentage of the damage dealt. */
    public Skill withDrain(int percent) {
        this.drainPercent = percent;
        return this;
    }

    /** Adds a chance to apply a status effect. */
    public Skill withStatus(StatusType type, int chancePercent, int durationTurns, int magnitude) {
        this.statusType = type;
        this.statusChance = chancePercent;
        this.statusDuration = durationTurns;
        this.statusMagnitude = magnitude;
        return this;
    }

    /**
     * Adds a status effect that lands on the caster after the skill resolves.
     * Used by reckless attacks such as Reckless Cleave, which lowers the
     * attacker's own defense.
     */
    public Skill withSelfStatus(StatusType type, int durationTurns, int magnitude) {
        this.selfStatusType = type;
        this.selfStatusDuration = durationTurns;
        this.selfStatusMagnitude = magnitude;
        return this;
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

    public CharacterClass getOwner() {
        return owner;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public int getMpCost() {
        return mpCost;
    }

    public int getCooldownTurns() {
        return cooldownTurns;
    }

    public SkillTarget getTarget() {
        return target;
    }

    public int getPowerPercent() {
        return powerPercent;
    }

    public DamageType getDamageType() {
        return damageType;
    }

    public int getHealPercent() {
        return healPercent;
    }

    public int getDrainPercent() {
        return drainPercent;
    }

    public int getHits() {
        return hits;
    }

    public StatusType getStatusType() {
        return statusType;
    }

    public int getStatusChance() {
        return statusChance;
    }

    public int getStatusDuration() {
        return statusDuration;
    }

    public int getStatusMagnitude() {
        return statusMagnitude;
    }

    public StatusType getSelfStatusType() {
        return selfStatusType;
    }

    public int getSelfStatusDuration() {
        return selfStatusDuration;
    }

    public int getSelfStatusMagnitude() {
        return selfStatusMagnitude;
    }

    public boolean dealsDamage() {
        return powerPercent > 0;
    }

    @Override
    public String toString() {
        return name + " (" + mpCost + " MP)";
    }
}
