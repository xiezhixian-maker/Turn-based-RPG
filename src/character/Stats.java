package character;

/**
 * Immutable bundle of the numerical stats a character owns.
 *
 * <p>The same type is used for a level 1 stat line and for the per-level growth line, so a
 * character's stats at any level come from {@code base.plus(growth.scaled(level - 1))}.</p>
 */
public final class Stats {

    private final int hp;
    private final int mp;
    private final int attack;
    private final int defense;
    private final int speed;

    public Stats(int hp, int mp, int attack, int defense, int speed) {
        this.hp = hp;
        this.mp = mp;
        this.attack = attack;
        this.defense = defense;
        this.speed = speed;
    }

    public int getHp() {
        return hp;
    }

    public int getMp() {
        return mp;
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

    /** Adds two stat lines component by component. */
    public Stats plus(Stats other) {
        return new Stats(hp + other.hp, mp + other.mp, attack + other.attack,
                defense + other.defense, speed + other.speed);
    }

    /** Multiplies every component by the given level offset. */
    public Stats scaled(int times) {
        return new Stats(hp * times, mp * times, attack * times, defense * times, speed * times);
    }

    @Override
    public String toString() {
        return "HP " + hp + " MP " + mp + " ATK " + attack + " DEF " + defense + " SPD " + speed;
    }
}
