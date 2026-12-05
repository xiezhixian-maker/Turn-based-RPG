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
        testSpell();
        testNoMana();
        testShield();
        testMagicLimits();
        testMagicShieldDirectly();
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

    /** A spell costs magic points and deals its fixed damage through takeDamage. */
    private static void testSpell()
    {
        GameCharacter caster = new GameCharacter("Caster", 100, 10, 30, 0);
        GameCharacter target = new GameCharacter("Target", 100, 10);

        caster.castSpell(target);

        check("a spell does 20 damage", target.getHealthPoint() == 80);
        check("a spell costs 10 magic points", caster.getMagicPoint() == 20);
        check("max magic points stay unchanged", caster.getMaxMagicPoint() == 30);
    }

    /** Without enough mana the caster must fall back to a normal attack. */
    private static void testNoMana()
    {
        GameCharacter caster = new GameCharacter("Caster", 100, 12, 0, 0);
        GameCharacter target = new GameCharacter("Target", 100, 10);

        caster.castSpell(target);

        check("a caster without mana uses a normal attack",
                target.getHealthPoint() == 88);
        check("magic points do not go below zero", caster.getMagicPoint() == 0);
    }

    /** A shield absorbs incoming damage before any HP is lost. */
    private static void testShield()
    {
        GameCharacter tank = new GameCharacter("Tank", 100, 10, 30, 15);

        tank.takeDamage(10);
        check("shield absorbs damage before HP",
                tank.getHealthPoint() == 100 && tank.getShieldPoint() == 5);

        tank.takeDamage(10);
        check("damage beyond the shield reaches HP",
                tank.getHealthPoint() == 95 && tank.getShieldPoint() == 0);

        tank.takeDamage(10);
        check("HP drops normally once the shield is gone",
                tank.getHealthPoint() == 85);
    }

    /** Magic points are clamped and the old constructor keeps a sane default. */
    private static void testMagicLimits()
    {
        GameCharacter character = new GameCharacter("Character", 50, 10, 30, 0);

        character.setMagicPoint(999);
        check("magic points cannot go above max",
                character.getMagicPoint() == 30);

        character.setMagicPoint(-5);
        check("magic points cannot go below zero",
                character.getMagicPoint() == 0);

        GameCharacter legacy = new GameCharacter("Legacy", 50, 10);
        check("legacy constructor gets 30 MP and no shield",
                legacy.getMagicPoint() == 30
                        && legacy.getMaxMagicPoint() == 30
                        && legacy.getShieldPoint() == 0);
    }

    /** The extracted class must also behave correctly when used on its own. */
    private static void testMagicShieldDirectly()
    {
        MagicShield resources = new MagicShield(10, 5);

        check("hasMana accepts the exact cost", resources.hasMana(10));
        check("hasMana rejects a higher cost", !resources.hasMana(11));

        resources.spendMana(10);
        check("spending mana clamps at zero",
                resources.getMagicPoint() == 0);

        check("shield absorbs up to its value and returns the rest",
                resources.absorbDamage(8) == 3
                        && resources.getShieldPoint() == 0);
    }

    /** The hero is much stronger here, so the battle must end in a victory. */
    private static void testBattleHeroesWin()
    {
        ArrayList<GameCharacter> heroes = new ArrayList<GameCharacter>();
        GameCharacter hero = new GameCharacter("Hero", 100, 50, 30, 20);

        heroes.add(hero);

        GameCharacter boss = new GameCharacter("Boss", 60, 10);
        Battle battle = new Battle(heroes, boss);
        battle.start();

        check("battle ends when the boss is dead", boss.isDead());
        check("the hero survives this battle", !hero.isDead());
        check("the hero shield absorbed the counterattack",
                hero.getHealthPoint() == 100 && hero.getShieldPoint() == 10);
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
