/**
 * Base class for all characters in the game.
 *
 * <p>Every character shares the same data (name, health, strength) and owns a
 * {@link MagicShield} that holds its magic points and shield. The two
 * extension points are:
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

    /** Magic point cost of one spell. */
    private static final int SPELL_COST = 10;

    /** Damage dealt by one spell. */
    private static final int SPELL_DAMAGE = 20;

    /** Display name, also used in every battle log line. */
    private String name;

    /** Current health; always kept in the range 0..maxHealthPoint. */
    private int healthPoint;

    /** Health at full strength; upper bound for healing and health bars. */
    private int maxHealthPoint;

    /** Base attack power; subclasses may scale it in getAttackPower(). */
    private int strength;

    /**
     * Magic points and shield, grouped in their own class. Composition keeps
     * the rules for those two resources out of this class.
     */
    private MagicShield magicShield;

    /* Constructors */

    /** Creates an unnamed character with 50 HP, 50 strength and 30 MP. */
    public GameCharacter()
    {
        this("");
    }

    /** Creates a named character with the default 50 HP, 50 strength, 30 MP. */
    public GameCharacter(String characterName)
    {
        this(characterName, 50, 50, 30, 0);
    }

    /**
     * Creates a named character without an initial shield.
     *
     * <p>This constructor keeps the original three-argument signature; the
     * character gets 30 magic points and no shield.
     */
    public GameCharacter(String characterName, int initHp, int initStr)
    {
        this(characterName, initHp, initStr, 30, 0);
    }

    /**
     * Creates a fully specified character.
     *
     * <p>The starting HP is also stored as the maximum HP, so health bars and
     * healing have a well defined upper bound. Magic points and shield are
     * passed straight to a new {@link MagicShield}, which clamps negative
     * values to 0.
     *
     * @param characterName display name
     * @param initHp        starting and maximum health
     * @param initStr       base attack power
     * @param initMp        starting and maximum magic points
     * @param initShield    starting shield
     */
    public GameCharacter(String characterName, int initHp, int initStr,
            int initMp, int initShield)
    {
        name = characterName;
        healthPoint = initHp;
        maxHealthPoint = initHp;
        strength = initStr;
        magicShield = new MagicShield(initMp, initShield);
    }

    /* Methods */

    /** Prints the full status sheet of this character. */
    public void printStatus()
    {
        System.out.println("Name: " + name);
        System.out.println("HP: " + healthPoint + "/" + maxHealthPoint);
        System.out.println("Strength: " + strength);
        System.out.println("Magic Point: " + getMagicPoint()
                + "/" + getMaxMagicPoint());
        System.out.println("Shield: " + getShieldPoint());
    }

    /** Returns a compact one-line status for the round-by-round battle log. */
    public String getStatusLine()
    {
        return name + " [" + getHealthBar(20) + "] "
                + healthPoint + "/" + maxHealthPoint
                + " | MP " + getMagicPoint() + "/" + getMaxMagicPoint()
                + " | Shield " + getShieldPoint();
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
     * Casts a spell: costs 10 magic points and deals 20 damage.
     *
     * <p>The cost is paid through {@link MagicShield#spendMana(int)}, and the
     * damage goes through {@link #takeDamage(int)} as usual, so an enemy shield
     * can absorb it. Without enough magic points the character falls back to a
     * normal attack, so a turn is never wasted.
     */
    public void castSpell(GameCharacter enemy)
    {
        if (!magicShield.hasMana(SPELL_COST))
        {
            System.out.println(name + " has not enough magic points and attacks instead.");
            attack(enemy);
            return;
        }

        magicShield.spendMana(SPELL_COST);

        System.out.println(name + " casts a spell on " + enemy.getName()
                + " for " + SPELL_DAMAGE + " damage.");

        enemy.takeDamage(SPELL_DAMAGE);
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
     * <p>The {@link MagicShield} is asked first: its shield soaks as much as
     * it can, and only the remaining damage reaches the health points. Because
     * setHealthPoint() clamps the result to 0..maxHealthPoint, no subclass has
     * to repeat those checks.
     */
    public void takeDamage(int damage)
    {
        // Negative damage would heal the target, which is never intended.
        if (damage < 0)
            damage = 0;

        int remaining = magicShield.absorbDamage(damage);
        int absorbed = damage - remaining;

        if (absorbed > 0)
            System.out.println(name + "'s shield absorbs " + absorbed + " damage.");

        setHealthPoint(healthPoint - remaining);
    }

    /**
     * Performs one turn of action; {@link Battle} calls this once per round.
     *
     * <p>The default behavior is a normal attack. Subclasses override it when
     * their turn should cast a spell or use another skill instead.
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

    /* the two resource accessors delegate to MagicShield */

    public int getMagicPoint()
    {
        return magicShield.getMagicPoint();
    }

    public void setMagicPoint(int updateMagicPoint)
    {
        magicShield.setMagicPoint(updateMagicPoint);
    }

    public int getMaxMagicPoint()
    {
        return magicShield.getMaxMagicPoint();
    }

    public int getShieldPoint()
    {
        return magicShield.getShieldPoint();
    }

    public void setShieldPoint(int updateShieldPoint)
    {
        magicShield.setShieldPoint(updateShieldPoint);
    }
}
