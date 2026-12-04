import java.util.ArrayList;

/**
 * Runs a turn-based battle between a party of heroes and a single boss.
 *
 * <p>The class only knows {@link GameCharacter}, never a concrete subclass.
 * Any mix of characters can therefore be passed in, and the behavior of each
 * turn comes from the overridden {@code act()} methods (dynamic dispatch).
 */
public class Battle
{
    /* data */

    /** Safety limit: a battle that drags on is reported as a draw. */
    private static final int MAX_ROUNDS = 30;

    /** Living (and dead) heroes, in the order in which they act. */
    private ArrayList<GameCharacter> heroes;

    /** The single enemy both sides fight over. */
    private GameCharacter boss;

    /**
     * Creates a battle. The lists and characters are used directly, not
     * copied, so the caller can still inspect them afterwards.
     *
     * @param party the heroes, at least one
     * @param enemy the boss
     */
    public Battle(ArrayList<GameCharacter> party, GameCharacter enemy)
    {
        heroes = party;
        boss = enemy;
    }

    /* methods */

    /**
     * Plays the battle until one side is defeated or the round limit is hit.
     *
     * <p>One round consists of two phases: every living hero acts once in list
     * order, then the boss attacks the first living hero. Dead heroes are
     * skipped, which is why the party can shrink during the fight.
     */
    public void start()
    {
        System.out.println("###############");
        System.out.println("### Battle starts");
        System.out.println("###############");
        System.out.println();
        System.out.println(boss.getStatusLine());

        int round = 1;

        // Stop as soon as one side is wiped out, or the stalemate limit is hit.
        while (!boss.isDead() && hasAliveHero() && round <= MAX_ROUNDS)
        {
            System.out.println();
            System.out.println("### Round " + round);
            System.out.println();
            printBattlefield();

            // Phase 1: every hero that is still alive takes one turn.
            for (GameCharacter hero : heroes)
            {
                if (!hero.isDead())
                    hero.act(boss);
            }

            // No counterattack if the boss just died.
            if (boss.isDead())
                break;

            // Phase 2: the boss hits the first hero that is still standing.
            System.out.println();
            boss.act(firstAliveHero());

            round++;
        }

        System.out.println();
        printResult();
    }

    /** Prints the current health of every hero and of the boss. */
    public void printBattlefield()
    {
        for (GameCharacter hero : heroes)
            System.out.println(hero.getStatusLine());

        System.out.println();
        System.out.println(boss.getStatusLine());
        System.out.println();
    }

    /** Returns true while at least one hero can still fight. */
    public boolean hasAliveHero()
    {
        for (GameCharacter hero : heroes)
        {
            if (!hero.isDead())
                return true;
        }

        return false;
    }

    /**
     * Returns the first living hero, which is also the boss's target.
     *
     * <p>Only called when {@link #hasAliveHero()} is true, so the loop always
     * finds a target and the method never returns null in practice.
     */
    public GameCharacter firstAliveHero()
    {
        for (GameCharacter hero : heroes)
        {
            if (!hero.isDead())
                return hero;
        }

        return null;
    }

    /** Announces the winner after the loop has stopped. */
    public void printResult()
    {
        if (boss.isDead())
            System.out.println("### The heroes win!");
        else if (!hasAliveHero())
            System.out.println("### " + boss.getName() + " wins!");
        else
            System.out.println("### Time limit reached. It is a draw.");
    }
}
