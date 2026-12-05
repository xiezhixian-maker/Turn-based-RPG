package rpg.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A monster: a {@link GameCharacter} with a reward, an AI profile and a drop table.
 * Instances are created fresh for every battle by {@code rpg.data.GameData}.
 *
 * <p>A monster can stand in the front or the back row, and can own an optional
 * {@link HealingBehaviour}. Both are plain data on this class, which keeps the
 * AI free of monster-specific subclasses.</p>
 */
public class Monster extends GameCharacter {

    private final String id;
    private final int expReward;
    private final int goldReward;
    private final AiType aiType;
    private final List<Drop> drops = new ArrayList<>();

    private MonsterRow row = MonsterRow.FRONT;
    private HealingBehaviour healing;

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

    /** Sets the battle row; null is treated as the front row. */
    public Monster withRow(MonsterRow row) {
        setRow(row);
        return this;
    }

    /** Attaches the healing behaviour used by the SUPPORT AI. */
    public Monster withHealing(HealingBehaviour healing) {
        this.healing = healing;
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

    public MonsterRow getRow() {
        return row;
    }

    /** Sets the battle row; null is treated as the front row. */
    public void setRow(MonsterRow row) {
        this.row = row == null ? MonsterRow.FRONT : row;
    }

    public HealingBehaviour getHealing() {
        return healing;
    }

    /**
     * True for the orc family. All orc ids start with {@code orc}, which is all
     * the row and healing rules need to know.
     */
    public boolean isOrc() {
        return id.startsWith("orc");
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
