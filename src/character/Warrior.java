package character;

/**
 * Front-line melee hero: the largest HP pool, the highest defense and reliable physical damage.
 */
public final class Warrior extends GameCharacter {

    private static final Stats BASE = new Stats(180, 30, 22, 14, 8);
    private static final Stats GROWTH = new Stats(22, 3, 3, 2, 1);

    public Warrior() {
        super("Warrior", BASE, GROWTH, 5);
        addSkill(new Skill.Builder("power_slash", "Power Slash")
                .description("A heavy overhead strike. 150% physical damage.")
                .mpCost(6)
                .damage(Skill.Damage.PHYSICAL, 150)
                .build());
        addSkill(new Skill.Builder("shield_guard", "Shield Guard")
                .description("Raises own defense by 60% for 3 turns.")
                .mpCost(8)
                .target(Skill.Target.SELF)
                .buff(StatusType.DEF_UP, 60, 3)
                .build());
        addSkill(new Skill.Builder("whirlwind", "Whirlwind")
                .description("Spins through every enemy. 90% physical damage.")
                .mpCost(14)
                .requiredLevel(4)
                .target(Skill.Target.ALL_ENEMIES)
                .damage(Skill.Damage.PHYSICAL, 90)
                .build());
    }
}
