package rpg.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The player's character: everything a {@link GameCharacter} has, plus class,
 * experience, gold, inventory, equipped gear and per-skill cooldowns.
 */
public class Player extends GameCharacter {

    private final CharacterClass characterClass;
    private final Inventory inventory = new Inventory();
    private final Map<String, Integer> cooldowns = new HashMap<>();

    private int exp;
    private int gold;
    private StatBlock equipmentBonus = StatBlock.zero();
    private Item weapon;
    private Item armor;
    private Item accessory;

    public Player(String name, CharacterClass characterClass) {
        super(name, 1, characterClass.getBaseStats());
        this.characterClass = characterClass;
    }

    /** Rebuilds a player from a save file; vitals are restored separately. */
    public Player(String name, CharacterClass characterClass, int level, int exp, int gold) {
        super(name, level, characterClass.statsAtLevel(level));
        this.characterClass = characterClass;
        this.exp = Math.max(0, exp);
        this.gold = Math.max(0, gold);
    }

    public CharacterClass getCharacterClass() {
        return characterClass;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public int getExp() {
        return exp;
    }

    public int getGold() {
        return gold;
    }

    public void addGold(int amount) {
        if (amount > 0) {
            gold += amount;
        }
    }

    public boolean spendGold(int amount) {
        if (amount < 0 || gold < amount) {
            return false;
        }
        gold -= amount;
        return true;
    }

    /** Experience needed to reach the next level. */
    public int getExpToNextLevel() {
        return 60 + (level - 1) * 55;
    }

    /**
     * Adds experience and applies every level-up it unlocks.
     *
     * @return human readable messages describing what happened
     */
    public List<String> gainExp(int amount) {
        List<String> messages = new ArrayList<>();
        if (amount <= 0) {
            return messages;
        }
        exp += amount;
        while (exp >= getExpToNextLevel()) {
            exp -= getExpToNextLevel();
            levelUp(messages);
        }
        return messages;
    }

    private void levelUp(List<String> messages) {
        level++;
        baseStats.add(characterClass.getGrowth());
        hp = getMaxHp();
        mp = getMaxMp();
        messages.add("Level up! " + getName() + " reached level " + level + ".");
        for (Skill skill : skills) {
            if (skill.getRequiredLevel() == level) {
                messages.add("New skill unlocked: " + skill.getName() + "!");
            }
        }
    }

    /** Skills whose level requirement is met. */
    public List<Skill> getAvailableSkills() {
        List<Skill> available = new ArrayList<>();
        for (Skill skill : skills) {
            if (skill.getRequiredLevel() <= level) {
                available.add(skill);
            }
        }
        return available;
    }

    @Override
    public int getAttack() {
        return super.getAttack() + equipmentBonus.getAttack();
    }

    @Override
    public int getDefense() {
        return super.getDefense() + equipmentBonus.getDefense();
    }

    @Override
    public int getSpeed() {
        return super.getSpeed() + equipmentBonus.getSpeed();
    }

    @Override
    public int getCritRate() {
        return Math.min(100, super.getCritRate() + equipmentBonus.getCritRate());
    }

    @Override
    public int getMaxHp() {
        return baseStats.getMaxHp() + equipmentBonus.getMaxHp();
    }

    @Override
    public int getMaxMp() {
        return baseStats.getMaxMp() + equipmentBonus.getMaxMp();
    }

    /**
     * Equips an item from the inventory. Anything already worn in that slot goes
     * back to the inventory.
     *
     * @return false when the item is not equipment or the slot is unknown
     */
    public boolean equip(Item item) {
        if (item == null || !item.isEquipment()) {
            return false;
        }
        Item previous;
        switch (item.getType()) {
            case WEAPON:
                previous = weapon;
                weapon = item;
                break;
            case ARMOR:
                previous = armor;
                armor = item;
                break;
            case ACCESSORY:
                previous = accessory;
                accessory = item;
                break;
            default:
                return false;
        }
        inventory.remove(item);
        if (previous != null) {
            inventory.add(previous);
        }
        recomputeEquipment();
        if (hp > getMaxHp()) {
            hp = getMaxHp();
        }
        if (mp > getMaxMp()) {
            mp = getMaxMp();
        }
        return true;
    }

    public Item getWeapon() {
        return weapon;
    }

    public Item getArmor() {
        return armor;
    }

    public Item getAccessory() {
        return accessory;
    }

    private void recomputeEquipment() {
        equipmentBonus = StatBlock.zero();
        StatBlock bonus = StatBlock.zero();
        if (weapon != null) {
            bonus.add(bonusOf(weapon));
        }
        if (armor != null) {
            bonus.add(bonusOf(armor));
        }
        if (accessory != null) {
            bonus.add(bonusOf(accessory));
        }
        equipmentBonus = bonus;
    }

    private static StatBlock bonusOf(Item item) {
        return new StatBlock(item.getMaxHpBonus(), item.getMaxMpBonus(), item.getAttackBonus(),
                item.getDefenseBonus(), item.getSpeedBonus(), item.getCritBonus());
    }

    /**
     * Consumes an item from the inventory and applies its effects.
     *
     * @return a message for the battle log, or null when the item is not usable
     */
    public String useItem(Item item) {
        if (item == null || item.isEquipment() || !inventory.remove(item)) {
            return null;
        }
        StringBuilder sb = new StringBuilder(getName()).append(" used ").append(item.getName()).append('.');
        if (item.getHealHp() > 0) {
            int before = hp;
            heal(item.getHealHp());
            sb.append(" Recovered ").append(hp - before).append(" HP.");
        }
        if (item.getHealMp() > 0) {
            int before = mp;
            restoreMp(item.getHealMp());
            sb.append(" Recovered ").append(mp - before).append(" MP.");
        }
        if (item.curesPoison() && removeStatus(StatusType.POISON)) {
            sb.append(" Poison cured.");
        }
        return sb.toString();
    }

    /** Puts a character restored from disk back at the saved vitals. */
    public void restoreVitals(int savedHp, int savedMp) {
        hp = Math.max(1, Math.min(getMaxHp(), savedHp));
        mp = Math.max(0, Math.min(getMaxMp(), savedMp));
    }

    public void startCooldown(Skill skill) {
        if (skill.getCooldownTurns() > 0) {
            cooldowns.put(skill.getId(), skill.getCooldownTurns());
        }
    }

    public int getCooldown(String skillId) {
        return cooldowns.getOrDefault(skillId, 0);
    }

    /** Called once per battle round. */
    public void tickCooldowns() {
        cooldowns.entrySet().removeIf(entry -> {
            int remaining = entry.getValue() - 1;
            if (remaining <= 0) {
                return true;
            }
            entry.setValue(remaining);
            return false;
        });
    }
}
