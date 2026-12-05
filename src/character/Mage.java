package character;

/**
 * Spell caster: the largest MP pool, magic damage that ignores half of the target's defense and
 * multi-target spells.
 */
public final class Mage extends GameCharacter {

    private static final Stats BASE = new Stats(110, 90, 16, 7, 9);
    private static final Stats GROWTH = new Stats(12, 9, 2, 1, 1);

    public Mage() {
        super("Mage", BASE, GROWTH, 5);
        addSkill(new Skill.Builder("fireball", "Fireball")
                .description("A ball of flame. 170% magic damage.")
                .mpCost(8)
                .damage(Skill.Damage.MAGIC, 170)
                .build());
        addSkill(new Skill.Builder("ice_spear", "Ice Spear")
                .description("Pierces one enemy. 150% magic damage, slows it.")
                .mpCost(10)
                .damage(Skill.Damage.MAGIC, 150)
                .inflicts(StatusType.SPD_DOWN, 100, 2)
                .build());
        addSkill(new Skill.Builder("thunder", "Thunder")
                .description("Lightning over the field. 120% magic damage to all.")
                .mpCost(18)
                .requiredLevel(5)
                .target(Skill.Target.ALL_ENEMIES)
                .damage(Skill.Damage.MAGIC, 120)
                .build());
    }
}
