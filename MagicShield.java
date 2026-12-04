/**
 * Holds the two secondary resources of a character: magic points and shield.
 *
 * <p>Keeping them in their own class means {@link GameCharacter} does not have
 * to own the rules for both resources, and those rules can be tested or reused
 * on their own. Magic points are always inside 0..maxMagicPoint; the shield is
 * a temporary buffer that is spent before any damage reaches health points.
 *
 * <p>This class never prints anything: it only changes numbers and returns
 * results, so GameCharacter stays in charge of the battle log.
 */
public class MagicShield
{
    /* data */

    /** Current magic points; always kept in 0..maxMagicPoint. */
    private int magicPoint;

    /** Magic points at full strength; upper bound for mana recovery. */
    private int maxMagicPoint;

    /** Temporary damage buffer; spent before health points are touched. */
    private int shieldPoint;

    /* Constructors */

    /**
     * Creates the two resources.
     *
     * <p>Negative values are treated as 0. The starting magic points are also
     * stored as the maximum, so mana can never be restored above its initial
     * value.
     *
     * @param initMp     starting and maximum magic points
     * @param initShield starting shield
     */
    public MagicShield(int initMp, int initShield)
    {
        if (initMp < 0)
            initMp = 0;
        if (initShield < 0)
            initShield = 0;

        magicPoint = initMp;
        maxMagicPoint = initMp;
        shieldPoint = initShield;
    }

    /* methods */

    /** Returns true when at least {@code cost} magic points are available. */
    public boolean hasMana(int cost)
    {
        return magicPoint >= cost;
    }

    /**
     * Spends magic points, never letting the value go below 0.
     *
     * <p>Callers are expected to check {@link #hasMana(int)} first; the clamp
     * here only keeps the value valid if they forget.
     */
    public void spendMana(int cost)
    {
        if (cost < 0)
            cost = 0;

        magicPoint = magicPoint - cost;

        if (magicPoint < 0)
            magicPoint = 0;
    }

    /**
     * Lets the shield soak part of an incoming hit.
     *
     * @param damage incoming damage; values below 0 are treated as 0
     * @return the damage left after the shield has absorbed its part
     */
    public int absorbDamage(int damage)
    {
        if (damage <= 0)
            return 0;

        if (shieldPoint <= 0)
            return damage;

        int absorbed = Math.min(shieldPoint, damage);

        shieldPoint = shieldPoint - absorbed;

        return damage - absorbed;
    }

    /* getters and setters */

    public int getMagicPoint()
    {
        return magicPoint;
    }

    /** Sets magic points, keeping them inside 0..maxMagicPoint. */
    public void setMagicPoint(int updateMagicPoint)
    {
        if (updateMagicPoint < 0)
            updateMagicPoint = 0;
        if (updateMagicPoint > maxMagicPoint)
            updateMagicPoint = maxMagicPoint;

        magicPoint = updateMagicPoint;
    }

    public int getMaxMagicPoint()
    {
        return maxMagicPoint;
    }

    public int getShieldPoint()
    {
        return shieldPoint;
    }

    /** Sets the shield; a negative value is treated as 0. */
    public void setShieldPoint(int updateShieldPoint)
    {
        if (updateShieldPoint < 0)
            updateShieldPoint = 0;

        shieldPoint = updateShieldPoint;
    }
}
