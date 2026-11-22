package rpg.model;

/**
 * An item definition: either a consumable with healing / curing effects, or a
 * piece of equipment that adds a flat bonus while worn.
 */
public class Item {

    private final String id;
    private final String name;
    private final String description;
    private final ItemType type;
    private final int price;

    private final int healHp;
    private final int healMp;
    private final boolean curesPoison;

    private final int attackBonus;
    private final int defenseBonus;
    private final int speedBonus;
    private final int critBonus;
    private final int maxHpBonus;
    private final int maxMpBonus;

    public Item(String id, String name, String description, ItemType type, int price,
                int healHp, int healMp, boolean curesPoison,
                int attackBonus, int defenseBonus, int speedBonus, int critBonus,
                int maxHpBonus, int maxMpBonus) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.type = type;
        this.price = price;
        this.healHp = healHp;
        this.healMp = healMp;
        this.curesPoison = curesPoison;
        this.attackBonus = attackBonus;
        this.defenseBonus = defenseBonus;
        this.speedBonus = speedBonus;
        this.critBonus = critBonus;
        this.maxHpBonus = maxHpBonus;
        this.maxMpBonus = maxMpBonus;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public ItemType getType() {
        return type;
    }

    public int getPrice() {
        return price;
    }

    public int getHealHp() {
        return healHp;
    }

    public int getHealMp() {
        return healMp;
    }

    public boolean curesPoison() {
        return curesPoison;
    }

    public int getAttackBonus() {
        return attackBonus;
    }

    public int getDefenseBonus() {
        return defenseBonus;
    }

    public int getSpeedBonus() {
        return speedBonus;
    }

    public int getCritBonus() {
        return critBonus;
    }

    public int getMaxHpBonus() {
        return maxHpBonus;
    }

    public int getMaxMpBonus() {
        return maxMpBonus;
    }

    public boolean isEquipment() {
        return type.isEquipment();
    }

    /** One-line summary shown in the inventory list. */
    public String describe() {
        StringBuilder sb = new StringBuilder(name).append(" [").append(type.getDisplayName()).append(']');
        if (healHp > 0) {
            sb.append(" +").append(healHp).append(" HP");
        }
        if (healMp > 0) {
            sb.append(" +").append(healMp).append(" MP");
        }
        if (curesPoison) {
            sb.append(" cures poison");
        }
        if (attackBonus != 0) {
            sb.append(" ATK+").append(attackBonus);
        }
        if (defenseBonus != 0) {
            sb.append(" DEF+").append(defenseBonus);
        }
        if (speedBonus != 0) {
            sb.append(" SPD+").append(speedBonus);
        }
        if (critBonus != 0) {
            sb.append(" CRIT+").append(critBonus).append('%');
        }
        if (maxHpBonus != 0) {
            sb.append(" HP+").append(maxHpBonus);
        }
        if (maxMpBonus != 0) {
            sb.append(" MP+").append(maxMpBonus);
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return name;
    }
}
