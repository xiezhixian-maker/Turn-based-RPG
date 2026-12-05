package character;

/**
 * Fast physical damage dealer: the highest speed and crit rate, at the cost of a small HP pool.
 */
public final class Archer extends GameCharacter {

    private static final Stats BASE = new Stats(130, 40, 19, 9, 14);
    private static final Stats GROWTH = new Stats(15, 4, 3, 1, 2);

    public Archer() {
        super("Archer", BASE, GROWTH, 15);
        addSkill(new Skill.Builder("double_shot", "Double Shot")
                .description("Loose two arrows. 80% physical damage each.")
                .mpCost(8)
                .damage(Skill.Damage.PHYSICAL, 80)
                .hits(2)
                .build());
        addSkill(new Skill.Builder("precise_shot", "Precise Shot")
                .description("Aim for a weak point. 130% damage, +25% crit.")
                .mpCost(12)
                .damage(Skill.Damage.PHYSICAL, 130)
                .critBonus(25)
                .build());
        addSkill(new Skill.Builder("arrow_rain", "Arrow Rain")
                .description("Arrows rain on every enemy. 100% physical damage.")
                .mpCost(16)
                .requiredLevel(5)
                .target(Skill.Target.ALL_ENEMIES)
                .damage(Skill.Damage.PHYSICAL, 100)
                .build());
    }
}
