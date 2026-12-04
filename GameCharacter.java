/**
 * Base class for all characters in the game.
 *
 * <p>Every character shares the same data (name, health, strength) and the
 * same two extension points:
 * <ul>
 *   <li>{@link #takeDamage(int)} decides how incoming damage is applied;</li>
 *   <li>{@link #act(GameCharacter)} decides what the character does in one
 *       turn of a battle.</li>
 * </ul>
 *
 * <p>{@link #attack(GameCharacter)} deliberately calls
 * {@link #getAttackPower()} and {@link #takeDamage(int)} instead of editing
 * the enemy's health directly. A subclass can therefore change its damage or
 * its defense without modifying {@link Battle}.
 */
public class GameCharacter
{
    /* data: instance variables */

    /** Display name, also used in every battle log line. */
    private String name;

    /** Current health; always kept in the range 0..maxHealthPoint. */
    private int healthPoint;

    /** Health at full strength; upper bound for healing and health bars. */
    private int maxHealthPoint;

    /** Base attack power; subclasses may scale it in getAttackPower(). */
    private int strength;

    /* Constructors */

    /** Creates an unnamed character with the default 50 HP and 50 strength. */
    public GameCharacter()
    {
        this("");
    }

    /** Creates a named character with the default 50 HP and 50 strength. */
    public GameCharacter(String characterName)
    {
        this(characterName, 50, 50);
    }

    /**
     * Creates a fully specified character.
     *
     * <p>The starting HP is also stored as the maximum HP, so health bars and
     * healing have a well defined upper bound.
     *
     * @param characterName display name
     * @param initHp        starting and maximum health
     * @param initStr       base attack power
     */
    public GameCharacter(String characterName, int initHp, int initStr)
    {
        name = characterName;
        healthPoint = initHp;
        maxHealthPoint = initHp;
        strength = initStr;
    }

    /* Methods */

    /** Prints the full status sheet of this character. */
    public void printStatus()
    {
        System.out.println("Name: " + name);
        System.out.println("HP: " + healthPoint + "/" + maxHealthPoint);
        System.out.println("Strength: " + strength);
    }

    /** Returns a compact one-line status for the round-by-round battle log. */
    public String getStatusLine()
    {
        return name + " [" + getHealthBar(20) + "] "
                + healthPoint + "/" + maxHealthPoint;
    }

    /**
     * Builds a text health bar such as "####----------------".
     *
     * @param width number of characters in the bar
     * @return a bar whose filled part matches healthPoint / maxHealthPoint
     */
    public String getHealthBar(int width)
    {
        int filled = 0;
        String bar = "";

        // Round instead of truncating, so a half-full bar still looks half-full.
        if (maxHealthPoint > 0)
            filled = (int) Math.round(width * healthPoint / (double) maxHealthPoint);

        for (int i = 0; i < width; i++)
        {
            if (i < filled)
                bar = bar + "#";
            else
                bar = bar + "-";
        }

        return bar;
    }

    /*
     * attack() method
     *
     * Template method pattern in its simplest form: the algorithm (read damage,
     * print the action, apply damage) lives here once, while the two steps that
     * subclasses may change are delegated to getAttackPower() and takeDamage().
     */

    /** Performs one normal attack against the given enemy. */
    public void attack(GameCharacter enemy)
    {
        int damage = getAttackPower();

        System.out.println(name + " attacks " + enemy.getName()
                + " for " + damage + " damage.");

        enemy.takeDamage(damage);
    }

    /**
     * Returns the damage of a normal attack.
     *
     * <p>Subclasses override this to change their output; a raging boss, for
     * example, returns double strength while its HP is low.
     */
    public int getAttackPower()
    {
        return strength;
    }

    /**
     * Applies incoming damage to this character.
     *
     * <p>All attacks end up here. Because setHealthPoint() clamps the result to
     * 0..maxHealthPoint, no subclass has to repeat those checks; a subclass may
     * still override this method to reduce the damage first (for example with
     * armor).
     */
    public void takeDamage(int damage)
    {
        // Negative damage would heal the target, which is never intended.
        if (damage < 0)
            damage = 0;

        setHealthPoint(healthPoint - damage);
    }

    /**
     * Performs one turn of action; {@link Battle} calls this once per round.
     *
     * <p>The default behavior is a normal attack. Subclasses override it when
     * their turn should use a skill instead.
     */
    public void act(GameCharacter enemy)
    {
        attack(enemy);
    }

    /** Returns true when health has reached 0. */
    public boolean isDead()
    {
        return healthPoint <= 0;
    }

    /* getters and setters */

    public String getName()
    {
        return name;
    }

    public void setName(String updateName)
    {
        name = updateName;
    }

    public int getHealthPoint()
    {
        return healthPoint;
    }

    /**
     * Sets the current health, keeping it inside 0..maxHealthPoint.
     *
     * <p>This single clamping rule is what makes large hits and overhealing
     * harmless, and it is why isDead() can simply test for 0.
     */
    public void setHealthPoint(int updateHealthPoint)
    {
        if (updateHealthPoint < 0)
            updateHealthPoint = 0;
        if (updateHealthPoint > maxHealthPoint)
            updateHealthPoint = maxHealthPoint;

        healthPoint = updateHealthPoint;
    }

    public int getMaxHealthPoint()
    {
        return maxHealthPoint;
    }

    public int getStrength()
    {
        return strength;
    }

    public void setStrength(int updateStrength)
    {
        strength = updateStrength;
    }
}
