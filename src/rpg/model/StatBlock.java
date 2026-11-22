package rpg.model;

/**
 * The six numbers that define a character's combat power. Used both for base
 * stats and for per-level growth, which is why {@link #add(StatBlock)} exists.
 */
public class StatBlock {

    private int maxHp;
    private int maxMp;
    private int attack;
    private int defense;
    private int speed;
    private int critRate;

    public StatBlock(int maxHp, int maxMp, int attack, int defense, int speed, int critRate) {
        this.maxHp = maxHp;
        this.maxMp = maxMp;
        this.attack = attack;
        this.defense = defense;
        this.speed = speed;
        this.critRate = critRate;
    }

    public static StatBlock zero() {
        return new StatBlock(0, 0, 0, 0, 0, 0);
    }

    public StatBlock copy() {
        return new StatBlock(maxHp, maxMp, attack, defense, speed, critRate);
    }

    /** Adds another block into this one (level growth, equipment bonuses). */
    public void add(StatBlock other) {
        this.maxHp += other.maxHp;
        this.maxMp += other.maxMp;
        this.attack += other.attack;
        this.defense += other.defense;
        this.speed += other.speed;
        this.critRate += other.critRate;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getMaxMp() {
        return maxMp;
    }

    public int getAttack() {
        return attack;
    }

    public int getDefense() {
        return defense;
    }

    public int getSpeed() {
        return speed;
    }

    public int getCritRate() {
        return critRate;
    }

    @Override
    public String toString() {
        return "HP " + maxHp + " MP " + maxMp + " ATK " + attack
                + " DEF " + defense + " SPD " + speed + " CRIT " + critRate + "%";
    }
}
