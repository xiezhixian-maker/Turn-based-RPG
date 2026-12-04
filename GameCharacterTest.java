import java.util.ArrayList;

/**
 * Hand-written tests for the character and battle classes.
 *
 * <p>No test framework is required: every check prints [PASS] or [FAIL], and
 * main prints a summary at the end. The battle tests run a real {@link Battle}
 * (their log lines appear in the console) and verify the final state instead
 * of mocking anything.
 */
public class GameCharacterTest
{
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args)
    {
        testNormalAttack();
        testHealthLimits();
        testDeathAndHealthBar();
        testBattleHeroesWin();
        testBattleBossWins();

        System.out.println();
        System.out.println("Test result: " + passed + " passed, "
                + failed + " failed.");
    }

    /** Records and prints the result of a single assertion. */
    private static void check(String name, boolean condition)
    {
        if (condition)
        {
            passed++;
            System.out.println("[PASS] " + name);
        }
        else
        {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    /** A normal attack should subtract exactly the attacker's strength. */
    private static void testNormalAttack()
    {
        GameCharacter attacker = new GameCharacter("Attacker", 100, 30);
        GameCharacter target = new GameCharacter("Target", 100, 10);

        attacker.attack(target);

        check("normal attack does 30 damage",
                target.getHealthPoint() == 70);
        check("max HP is kept after a hit",
                target.getMaxHealthPoint() == 100);
    }

    /** HP must always stay inside 0..maxHealthPoint, however it is changed. */
    private static void testHealthLimits()
    {
        GameCharacter character = new GameCharacter("Character", 50, 10);

        // Overhealing: the setter must cap the value at max HP.
        character.setHealthPoint(999);
        check("healing cannot go above max HP",
                character.getHealthPoint() == 50);

        // Negative HP must never be stored, otherwise isDead() still works
        // but health bars and comparisons would be wrong.
        character.setHealthPoint(-10);
        check("HP cannot go below 0", character.getHealthPoint() == 0);
        check("a character at 0 HP is dead", character.isDead());

        character.setHealthPoint(50);
        character.takeDamage(999);
        check("a huge hit stops at 0 HP", character.getHealthPoint() == 0);
    }

    /** The text health bar should reflect full and empty health. */
    private static void testDeathAndHealthBar()
    {
        GameCharacter character = new GameCharacter("Character", 50, 10);

        check("full character has a full bar",
                character.getHealthBar(10).equals("##########"));

        character.takeDamage(999);
        check("dead character has an empty bar",
                character.getHealthBar(10).equals("----------"));
    }

    /** The hero is much stronger here, so the battle must end in a victory. */
    private static void testBattleHeroesWin()
    {
        ArrayList<GameCharacter> heroes = new ArrayList<GameCharacter>();
        GameCharacter hero = new GameCharacter("Hero", 100, 50);

        heroes.add(hero);

        GameCharacter boss = new GameCharacter("Boss", 60, 10);
        Battle battle = new Battle(heroes, boss);
        battle.start();

        check("battle ends when the boss is dead", boss.isDead());
        check("the hero survives this battle", !hero.isDead());
    }

    /** The boss one-shots the hero here, so the battle must end in a defeat. */
    private static void testBattleBossWins()
    {
        ArrayList<GameCharacter> heroes = new ArrayList<GameCharacter>();
        GameCharacter hero = new GameCharacter("Hero", 20, 5);

        heroes.add(hero);

        GameCharacter boss = new GameCharacter("Boss", 100, 50);
        Battle battle = new Battle(heroes, boss);
        battle.start();

        check("battle ends when all heroes are dead", hero.isDead());
        check("the boss survives this battle", !boss.isDead());
    }
}
