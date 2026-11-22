package rpg.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A monster: a {@link GameCharacter} with a reward, an AI profile and a drop table.
 * Instances are created fresh for every battle by {@code rpg.data.GameData}.
 */
public class Monster extends GameCharacter {

    private final String id;
    private final int expReward;
    private final int goldReward;
    private final AiType aiType;
    private final List<Drop> drops = new ArrayList<>();

    public Monster(String id, String name, int level, StatBlock stats,
                   int expReward, int goldReward, AiType aiType) {
        super(name, level, stats);
        this.id = id;
        this.expReward = expReward;
        this.goldReward = goldReward;
        this.aiType = aiType;
    }

    public Monster addDrop(String itemId, int chancePercent, int amount) {
        drops.add(new Drop(itemId, chancePercent, amount));
        return this;
    }

    public String getId() {
        return id;
    }

    public int getExpReward() {
        return expReward;
    }

    public int getGoldReward() {
        return goldReward;
    }

    public AiType getAiType() {
        return aiType;
    }

    public List<Drop> getDrops() {
        return drops;
    }

    /** Healing skills are used by the SUPPORT AI; null when the monster has none. */
    public Skill findHealingSkill() {
        for (Skill skill : skills) {
            if (skill.getHealPercent() > 0) {
                return skill;
            }
        }
        return null;
    }

    /** One entry of a monster's loot table. */
    public static class Drop {

        private final String itemId;
        private final int chancePercent;
        private final int amount;

        public Drop(String itemId, int chancePercent, int amount) {
            this.itemId = itemId;
            this.chancePercent = Math.max(0, Math.min(100, chancePercent));
            this.amount = Math.max(1, amount);
        }

        public String getItemId() {
            return itemId;
        }

        public int getChancePercent() {
            return chancePercent;
        }

        public int getAmount() {
            return amount;
        }
    }
}
