import character.Archer;
import character.GameCharacter;
import character.Party;
import character.Skill;
import character.StatusType;

/**
 * Standalone checks for the character package. Run with:
 * {@code java -cp out;out-test CharacterTest} on Windows,
 * {@code java -cp out:out-test CharacterTest} elsewhere.
 */
public final class CharacterTest {

    private static int checks = 0;
    private static int failures = 0;

    public static void main(String[] args) {
        testStartingStats();
        testGrowth();
        testLevelUps();
        testExpCap();
        testSkills();
        testStatuses();
        testParty();
        testIntegrationApi();
        testSaveRoundTrip();
        System.out.println();
        System.out.println(failures == 0
                ? "ALL CHARACTER CHECKS PASSED (" + checks + " checks)"
                : failures + " of " + checks + " CHARACTER CHECKS FAILED");
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static void testStartingStats() {
        Party party = new Party();
        check("party size", 4, party.getHeroes().size());
        GameCharacter warrior = party.getHero(0);
        check("warrior hp", 180, warrior.getMaxHp());
        check("warrior atk", 22, warrior.getAttack());
        check("warrior def", 14, warrior.getDefense());
        check("mage mp", 90, party.getHero(1).getMaxMp());
        check("archer crit", 15, party.getHero(2).getCritRate());
        check("paladin spd", 7, party.getHero(3).getSpeed());
        check("all alive", true, !party.isWiped());
        System.out.println("Level 1 party:");
        System.out.println(party.overview());
        System.out.println();
    }

    private static void testGrowth() {
        Party party = new Party();
        for (GameCharacter hero : party.getHeroes()) {
            hero.gainExp(9000);
        }
        GameCharacter warrior = party.getHero(0);
        check("warrior reaches 10", 10, warrior.getLevel());
        check("warrior hp at 10", 378, warrior.getMaxHp());
        check("warrior atk at 10", 49, warrior.getAttack());
        check("archer spd at 10", 32, party.getHero(2).getSpeed());
        check("mage mp at 10", 171, party.getHero(1).getMaxMp());
        System.out.println("Level 10 stats:");
        for (GameCharacter hero : party.getHeroes()) {
            System.out.println("  " + hero.getName() + "  HP " + hero.getMaxHp()
                    + "  MP " + hero.getMaxMp() + "  ATK " + hero.getAttack()
                    + "  DEF " + hero.getDefense() + "  SPD " + hero.getSpeed()
                    + "  CRIT " + hero.getCritRate());
        }
        System.out.println();
    }

    private static void testLevelUps() {
        Party party = new Party();
        GameCharacter mage = party.getHero(1);
        check("mage starts at 1", 1, mage.getLevel());
        check("exp needed at 1", 100, mage.getExpToNextLevel());
        int beforeHp = mage.getMaxHp();
        mage.takeDamage(mage.getMaxHp());
        check("mage is down", false, mage.isAlive());
        mage.gainExp(0);
        mage.revive(30);
        check("revive sets hp", mage.getMaxHp() * 30 / 100, mage.getHp());
        java.util.List<String> messages = mage.gainExp(100);
        check("level up happened", 2, mage.getLevel());
        check("level up message", true, messages.size() >= 2);
        check("max hp grew", true, mage.getMaxHp() > beforeHp);
        check("exp remainder", 0, mage.getExp());
        mage.gainExp(150);
        check("partial exp kept", 150, mage.getExp());
        System.out.println("Level up messages: " + messages);
        System.out.println();
    }

    private static void testExpCap() {
        Party party = new Party();
        GameCharacter archer = party.getHero(2);
        archer.gainExp(100 * 100);
        check("stops at max level", 10, archer.getLevel());
        check("next level exp is 0", 0, archer.getExpToNextLevel());
        archer.gainExp(9999);
        check("exp stays capped", 0, archer.getExp());
    }

    private static void testSkills() {
        Party party = new Party();
        GameCharacter warrior = party.getHero(0);
        check("warrior has 3 skills", 3, warrior.getSkills().size());
        check("warrior level 1 skills", 2, warrior.getAvailableSkills().size());
        Skill whirlwind = warrior.findSkill("whirlwind");
        check("whirlwind target", Skill.Target.ALL_ENEMIES, whirlwind.getTarget());
        check("whirlwind requires level 4", 4, whirlwind.getRequiredLevel());
        warrior.gainExp(650);
        check("warrior reaches level 4", 4, warrior.getLevel());
        check("warrior level 4 skills", 3, warrior.getAvailableSkills().size());
        Skill heal = party.getHero(3).findSkill("holy_heal");
        check("heal targets an ally", Skill.Target.ONE_ALLY, heal.getTarget());
        check("heal is not damage", Skill.Damage.NONE, heal.getDamage());
        System.out.println("Warrior skills: " + warrior.getSkills());
        System.out.println();
    }

    private static void testStatuses() {
        Party party = new Party();
        GameCharacter paladin = party.getHero(3);
        int baseDef = paladin.getDefense();
        paladin.addStatus(StatusType.DEF_UP, 40, 3);
        check("def up raises defense", baseDef * 140 / 100, paladin.getDefense());
        for (int i = 0; i < 3; i++) {
            paladin.tickStatuses();
        }
        check("def up expired", baseDef, paladin.getDefense());

        paladin.addStatus(StatusType.ATK_DOWN, 25, 3);
        check("atk down lowers attack", 12, paladin.getAttack());
        paladin.clearStatuses();

        int hpBefore = paladin.getHp();
        paladin.addStatus(StatusType.POISON, 5, 3);
        java.util.List<String> messages = paladin.tickStatuses();
        check("poison dealt damage", true, paladin.getHp() < hpBefore);
        check("poison message", true, messages.get(0).contains("Poison"));
        paladin.tickStatuses();
        paladin.tickStatuses();
        check("poison expired", false, paladin.hasStatus(StatusType.POISON));

        paladin.addStatus(StatusType.STUN, 0, 1);
        check("stunned", true, paladin.isStunned());
        paladin.tickStatuses();
        check("stun expired", false, paladin.isStunned());
        System.out.println("Status messages: " + messages);
        System.out.println();
    }

    private static void testParty() {
        Party party = new Party();
        check("gold starts at 0", 0, party.getGold());
        party.addGold(500);
        check("gold added", 500, party.getGold());
        check("cannot overspend", false, party.spendGold(600));
        check("can spend", true, party.spendGold(300));
        check("gold left", 200, party.getGold());

        for (GameCharacter hero : party.getHeroes()) {
            hero.takeDamage(hero.getMaxHp());
        }
        check("party wiped", true, party.isWiped());
        check("all downed", 4, party.getDownedHeroes().size());
        party.reviveDowned(30);
        check("party revived", false, party.isWiped());
        check("no downed heroes", 0, party.getDownedHeroes().size());

        for (GameCharacter hero : party.getHeroes()) {
            hero.takeDamage(1);
        }
        int[] before = new int[4];
        for (int i = 0; i < 4; i++) {
            before[i] = party.getHero(i).getHp();
        }
        party.rest(50);
        for (int i = 0; i < 4; i++) {
            GameCharacter hero = party.getHero(i);
            int expected = Math.min(hero.getMaxHp(), before[i] + hero.getMaxHp() * 50 / 100);
            check(hero.getName() + " restored 50% hp", expected, hero.getHp());
        }
        check("living heroes", 4, party.getLivingHeroes().size());
        Archer archer = (Archer) party.getHero(2);
        check("archer class id", "ARCHER", archer.getClassId());
    }

    private static void testIntegrationApi() {
        Party party = new Party();
        GameCharacter mage = party.getHero(1);
        Skill fireball = mage.findSkill("fireball");
        Skill thunder = mage.findSkill("thunder");
        check("fireball castable at 1", true, mage.canUseSkill(fireball));
        check("thunder locked at 1", false, mage.canUseSkill(thunder));
        Skill foreign = new Skill.Builder("foreign", "Foreign").mpCost(1).build();
        check("foreign skill rejected", false, mage.canUseSkill(foreign));
        mage.spendMp(mage.getMp());
        check("no mp blocks cast", false, mage.canUseSkill(fireball));

        check("status summary empty", "-", party.getHero(0).statusSummary());
        party.getHero(0).addStatus(StatusType.DEF_UP, 40, 2);
        check("status summary lists buff", true,
                party.getHero(0).statusSummary().contains("DEF"));

        java.util.List<String> sheet = party.getHero(0).describe();
        check("sheet has 6 lines", 6, sheet.size());
        check("sheet names hero", true, sheet.get(0).startsWith("Name: Warrior"));
        check("sheet shows level", true, sheet.get(2).contains("Lv") || sheet.get(2).contains("Level"));
        check("hero by name", true, party.getHeroByName("warrior") != null);
        check("unknown hero", null, party.getHeroByName("Nobody"));
        check("exp line", "0/100", party.getHero(2).expLine());
        System.out.println("Character sheet of " + party.getHero(0).getName() + ":");
        for (String line : sheet) {
            System.out.println("  " + line);
        }
        System.out.println();
    }

    private static void testSaveRoundTrip() {
        Party party = new Party();
        GameCharacter warrior = party.getHero(0);
        warrior.gainExp(2500);
        warrior.takeDamage(40);
        warrior.spendMp(7);
        GameCharacter mage = party.getHero(1);
        mage.gainExp(120);
        mage.takeDamage(mage.getMaxHp());

        java.util.List<String> lines = party.encode();
        check("encode has one line per hero", 4, lines.size());
        check("encode starts with class id", true, lines.get(0).startsWith("WARRIOR|"));

        Party loaded = Party.decode(lines);
        for (int i = 0; i < 4; i++) {
            GameCharacter before = party.getHero(i);
            GameCharacter after = loaded.getHero(i);
            check(before.getName() + " class kept", before.getClassId(), after.getClassId());
            check(before.getName() + " level kept", before.getLevel(), after.getLevel());
            check(before.getName() + " exp kept", before.getExp(), after.getExp());
            check(before.getName() + " hp kept", before.getHp(), after.getHp());
            check(before.getName() + " mp kept", before.getMp(), after.getMp());
        }
        check("downed hero stays downed", false, loaded.getHero(1).isAlive());

        Party damaged = Party.decode(java.util.Arrays.asList("MAGE|99|999999|999999|999999", "bad"));
        check("damaged save still has four heroes", 4, damaged.getHeroes().size());
        check("damaged save clamps level", character.GameCharacter.MAX_LEVEL,
                damaged.getHero(0).getLevel());
        check("damaged save clamps hp", damaged.getHero(0).getMaxHp(), damaged.getHero(0).getHp());
        check("damaged save fills defaults", "MAGE", damaged.getHero(1).getClassId());
        check("empty save builds default party", 4, Party.decode(new java.util.ArrayList<>())
                .getHeroes().size());
        System.out.println("Save lines: " + lines);
        System.out.println();
    }

    private static void check(String label, Object expected, Object actual) {
        checks++;
        boolean ok = expected == null ? actual == null : expected.equals(actual);
        if (!ok) {
            failures++;
            System.out.println("FAIL " + label + ": expected " + expected + " but was " + actual);
        }
    }

    private static void check(String label, int expected, int actual) {
        check(label, Integer.valueOf(expected), Integer.valueOf(actual));
    }

    private static void check(String label, boolean expected, boolean actual) {
        check(label, Boolean.valueOf(expected), Boolean.valueOf(actual));
    }
}
