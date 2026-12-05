package rpg.model;

import java.util.List;

/**
 * Decides when a monster heals one of its allies.
 *
 * <p>This is a behaviour object instead of a "healer monster" subclass: a
 * Monster simply owns an optional HealingBehaviour, and MonsterAi asks it for a
 * decision once per turn. Adding another special behaviour later means adding
 * another component, not another branch in the class tree.</p>
 *
 * <p>Priority order:</p>
 * <ol>
 *   <li>emergency self-heal below 30% HP;</li>
 *   <li>group heal, when at least two allies are wounded;</li>
 *   <li>the most wounded front-row (orc) ally below 55% HP;</li>
 *   <li>the most wounded ally below 55% HP;</li>
 *   <li>top itself up below 55% HP.</li>
 * </ol>
 */
public final class HealingBehaviour {

    /** Allies below this share of their maximum HP are considered wounded. */
    public static final int DEFAULT_ALLY_THRESHOLD = 55;

    /** The healer always saves itself below this share of its maximum HP. */
    public static final int DEFAULT_SELF_THRESHOLD = 30;

    private final Skill healSkill;
    private final Skill groupHealSkill;
    private final int allyThresholdPercent;
    private final int selfThresholdPercent;

    public HealingBehaviour(Skill healSkill) {
        this(healSkill, null, DEFAULT_ALLY_THRESHOLD, DEFAULT_SELF_THRESHOLD);
    }

    public HealingBehaviour(Skill healSkill, Skill groupHealSkill,
                            int allyThresholdPercent, int selfThresholdPercent) {
        this.healSkill = healSkill;
        this.groupHealSkill = groupHealSkill;
        this.allyThresholdPercent = allyThresholdPercent;
        this.selfThresholdPercent = selfThresholdPercent;
    }

    public Skill getHealSkill() {
        return healSkill;
    }

    public Skill getGroupHealSkill() {
        return groupHealSkill;
    }

    /**
     * Chooses the heal to cast this turn.
     *
     * @param self   the monster that owns this behaviour
     * @param allies every living monster on its side, including {@code self}
     * @return the skill and target to use, or null when no heal is needed or
     *         affordable right now
     */
    public Decision decide(Monster self, List<Monster> allies) {
        if (self == null || allies == null || !self.isAlive()) {
            return null;
        }

        // 1. A healer that is about to die saves itself first.
        if (isWounded(self, selfThresholdPercent) && canPay(self, healSkill)) {
            return new Decision(healSkill, self);
        }

        // 2. A group heal is worth it as soon as two allies are hurt.
        if (groupHealSkill != null && canPay(self, groupHealSkill) && countWounded(allies) >= 2) {
            return new Decision(groupHealSkill, null);
        }

        // 3. The front row keeps the back row alive, so orcs are treated first.
        Monster orc = mostWounded(allies, self, true);
        if (orc != null && canPay(self, healSkill)) {
            return new Decision(healSkill, orc);
        }

        // 4. Any other wounded ally.
        Monster ally = mostWounded(allies, self, false);
        if (ally != null && canPay(self, healSkill)) {
            return new Decision(healSkill, ally);
        }

        // 5. Nobody else needs help: top the healer itself up.
        if (isWounded(self, allyThresholdPercent) && canPay(self, healSkill)) {
            return new Decision(healSkill, self);
        }
        return null;
    }

    private int countWounded(List<Monster> allies) {
        int wounded = 0;
        for (Monster ally : allies) {
            if (ally.isAlive() && isWounded(ally, allyThresholdPercent)) {
                wounded++;
            }
        }
        return wounded;
    }

    /**
     * The wounded ally with the lowest HP percentage.
     *
     * @param orcsOnly when true, only the orc family is considered
     */
    private Monster mostWounded(List<Monster> allies, Monster self, boolean orcsOnly) {
        Monster best = null;
        for (Monster ally : allies) {
            if (ally == self || !ally.isAlive() || !isWounded(ally, allyThresholdPercent)) {
                continue;
            }
            if (orcsOnly && !ally.isOrc()) {
                continue;
            }
            if (best == null || hpPercent(ally) < hpPercent(best)) {
                best = ally;
            }
        }
        return best;
    }

    private static boolean isWounded(Monster monster, int percent) {
        return hpPercent(monster) < percent;
    }

    private static int hpPercent(Monster monster) {
        if (monster.getMaxHp() <= 0) {
            return 0;
        }
        return monster.getHp() * 100 / monster.getMaxHp();
    }

    private static boolean canPay(Monster self, Skill skill) {
        return skill != null && skill.getHealPercent() > 0 && self.getMp() >= skill.getMpCost();
    }

    /** The chosen heal skill and its target; the target is null for group heals. */
    public static final class Decision {

        private final Skill skill;
        private final Monster target;

        Decision(Skill skill, Monster target) {
            this.skill = skill;
            this.target = target;
        }

        public Skill getSkill() {
            return skill;
        }

        public Monster getTarget() {
            return target;
        }
    }
}
