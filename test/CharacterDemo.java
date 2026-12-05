import character.GameCharacter;
import character.Party;
import character.Skill;
import character.StatusType;

/**
 * Console demo for the character module (Member 1).
 *
 * <p>This is a review aid, not part of the game: it prints the character sheet,
 * the level curve, the skill list and the status effect handling so the module
 * can be checked without the battle system.</p>
 *
 * <p>Run with: {@code java -cp "out;out-test" CharacterDemo}</p>
 */
public final class CharacterDemo {

    public static void main(String[] args) {
        Party party = new Party();

        System.out.println("=== PARTY AT LEVEL 1 ===");
        for (String line : party.describe()) {
            System.out.println(line);
        }

        System.out.println();
        System.out.println("=== SKILLS ===");
        for (GameCharacter hero : party.getHeroes()) {
            System.out.println(hero.getName() + " (" + hero.getClassId() + ")");
            for (Skill skill : hero.getSkills()) {
                String lock = skill.getRequiredLevel() > hero.getLevel()
                        ? "  [unlocks at Lv." + skill.getRequiredLevel() + "]"
                        : "";
                System.out.println("  " + skill.menuLine() + lock);
            }
        }

        System.out.println();
        System.out.println("=== LEVEL CURVE (no battle, straight to level 10) ===");
        System.out.println("Lv   Warrior HP/MP/ATK/DEF/SPD   Mage HP/MP   Archer HP/MP/ATK/SPD   Paladin HP/MP/DEF");
        for (int target = 1; target <= 10; target++) {
            Party run = new Party();
            for (GameCharacter hero : run.getHeroes()) {
                hero.gainExp(totalExpFor(target));
            }
            GameCharacter warrior = run.getHero(0);
            GameCharacter mage = run.getHero(1);
            GameCharacter archer = run.getHero(2);
            GameCharacter paladin = run.getHero(3);
            System.out.printf("%2d   %3d/%3d/%2d/%2d/%2d          %3d/%3d      %3d/%2d/%2d/%2d           %3d/%3d/%2d%n",
                    warrior.getLevel(),
                    warrior.getMaxHp(), warrior.getMaxMp(), warrior.getAttack(),
                    warrior.getDefense(), warrior.getSpeed(),
                    mage.getMaxHp(), mage.getMaxMp(),
                    archer.getMaxHp(), archer.getMaxMp(), archer.getAttack(), archer.getSpeed(),
                    paladin.getMaxHp(), paladin.getMaxMp(), paladin.getDefense());
        }

        System.out.println();
        System.out.println("=== STATUS EFFECTS ===");
        GameCharacter warrior = party.getHero(0);
        GameCharacter paladin = party.getHero(3);
        warrior.addStatus(StatusType.POISON, StatusType.POISON.getPercent(), 3);
        System.out.println("Warrior poisoned: " + warrior.statusSummary());
        for (int turn = 1; turn <= 3; turn++) {
            for (String message : warrior.tickStatuses()) {
                System.out.println("  turn " + turn + ": " + message);
            }
        }
        System.out.println("Warrior after 3 turns: " + warrior.statusSummary());

        int defenseBefore = paladin.getDefense();
        paladin.addStatus(StatusType.DEF_UP, 40, 3);
        System.out.println("Paladin DEF " + defenseBefore + " -> " + paladin.getDefense()
                + "  (" + paladin.statusSummary() + ")");

        System.out.println();
        System.out.println("=== SKILL GATING ===");
        GameCharacter mage = party.getHero(1);
        Skill thunder = mage.findSkill("thunder");
        Skill fireball = mage.findSkill("fireball");
        System.out.println("Mage Lv.1 fireball castable: " + mage.canUseSkill(fireball));
        System.out.println("Mage Lv.1 thunder castable: " + mage.canUseSkill(thunder)
                + "  (needs Lv." + thunder.getRequiredLevel() + ")");
        mage.spendMp(mage.getMp());
        System.out.println("Mage with 0 MP fireball castable: " + mage.canUseSkill(fireball));
    }

    /** Total EXP a hero needs to stand at the given level. */
    private static int totalExpFor(int level) {
        int total = 0;
        for (int i = 1; i < level; i++) {
            total += 100 * i;
        }
        return total;
    }

    private CharacterDemo() {
    }
}
