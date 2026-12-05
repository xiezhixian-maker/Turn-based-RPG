package character;

/**
 * Support hero: balanced HP and MP, the party's only healer and its defensive buffer.
 */
public final class Paladin extends GameCharacter {

    private static final Stats BASE = new Stats(160, 60, 17, 12, 7);
    private static final Stats GROWTH = new Stats(20, 7, 2, 2, 1);

    public Paladin() {
        super("Paladin", BASE, GROWTH, 5);
        addSkill(new Skill.Builder("holy_strike", "Holy Strike")
                .description("A blessed blow. 130% magic damage.")
                .mpCost(7)
                .damage(Skill.Damage.MAGIC, 130)
                .build());
        addSkill(new Skill.Builder("holy_heal", "Holy Heal")
                .description("Heals one ally for 40% of their max HP.")
                .mpCost(12)
                .target(Skill.Target.ONE_ALLY)
                .heal(40)
                .build());
        addSkill(new Skill.Builder("divine_shield", "Divine Shield")
                .description("Raises the defense of the whole party by 40% for 3 turns.")
                .mpCost(16)
                .requiredLevel(4)
                .target(Skill.Target.ALL_ALLIES)
                .buff(StatusType.DEF_UP, 40, 3)
                .build());
    }
}
