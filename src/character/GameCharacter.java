package character;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for the four playable heroes.
 *
 * <p>A character owns its stat line, its level and experience, its skill list and the status
 * effects currently on it. Subclasses only describe themselves: base stats, growth, crit rate and
 * skills. Everything else lives here so the battle code has one type to work with.</p>
 */
public abstract class GameCharacter {

    public static final int MAX_LEVEL = 10;

    private final String name;
    private final Stats baseStats;
    private final Stats growth;
    private final int baseCritRate;
    private final List<Skill> skills = new ArrayList<>();
    private final List<StatusEffect> statuses = new ArrayList<>();

    private int level = 1;
    private int exp = 0;
    private int hp;
    private int mp;
    private boolean defending;

    protected GameCharacter(String name, Stats baseStats, Stats growth, int baseCritRate) {
        this.name = name;
        this.baseStats = baseStats;
        this.growth = growth;
        this.baseCritRate = baseCritRate;
        this.hp = getMaxHp();
        this.mp = getMaxMp();
    }

    // ---------------------------------------------------------------- identity

    public String getName() {
        return name;
    }

    /** Short class id used by the save file, for example {@code WARRIOR}. */
    public String getClassId() {
        return getClass().getSimpleName().toUpperCase(java.util.Locale.ROOT);
    }

    // ------------------------------------------------------------ stat access

    /** Stats at the current level, ignoring status effects. */
    public Stats getStats() {
        return baseStats.plus(growth.scaled(level - 1));
    }

    public int getMaxHp() {
        return getStats().getHp();
    }

    public int getMaxMp() {
        return getStats().getMp();
    }

    public int getAttack() {
        int value = getStats().getAttack();
        if (hasStatus(StatusType.ATK_DOWN)) {
            value = value * (100 - percentOf(StatusType.ATK_DOWN)) / 100;
        }
        return Math.max(1, value);
    }

    public int getDefense() {
        int value = getStats().getDefense();
        if (hasStatus(StatusType.DEF_UP)) {
            value = value * (100 + percentOf(StatusType.DEF_UP)) / 100;
        }
        if (hasStatus(StatusType.DEF_DOWN)) {
            value = value * (100 - percentOf(StatusType.DEF_DOWN)) / 100;
        }
        return Math.max(1, value);
    }

    public int getSpeed() {
        int value = getStats().getSpeed();
        if (hasStatus(StatusType.SPD_DOWN)) {
            value = value * (100 - percentOf(StatusType.SPD_DOWN)) / 100;
        }
        return Math.max(1, value);
    }

    public int getCritRate() {
        return baseCritRate;
    }

    // --------------------------------------------------------------- vitals

    public int getHp() {
        return hp;
    }

    public int getMp() {
        return mp;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    public boolean isDefending() {
        return defending;
    }

    public void setDefending(boolean value) {
        this.defending = value;
    }

    /** Raw HP loss; the caller has already applied the damage formula. Returns the HP removed. */
    public int takeDamage(int amount) {
        int applied = Math.max(0, Math.min(amount, hp));
        hp -= applied;
        if (hp == 0) {
            clearStatuses();
            defending = false;
        }
        return applied;
    }

    /** Restores HP without exceeding the maximum. Returns the HP actually restored. */
    public int heal(int amount) {
        if (!isAlive() || amount <= 0) {
            return 0;
        }
        int before = hp;
        hp = Math.min(getMaxHp(), hp + amount);
        return hp - before;
    }

    public int restoreMp(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int before = mp;
        mp = Math.min(getMaxMp(), mp + amount);
        return mp - before;
    }

    public boolean spendMp(int amount) {
        if (mp < amount) {
            return false;
        }
        mp -= amount;
        return true;
    }

    /** Brings a downed hero back with the given share of max HP. */
    public void revive(int hpPercent) {
        if (isAlive()) {
            return;
        }
        hp = Math.max(1, getMaxHp() * hpPercent / 100);
        clearStatuses();
    }

    /** Rest at a rest point: heals a share of max HP and MP on a living hero. */
    public void rest(int percent) {
        if (!isAlive()) {
            return;
        }
        hp = Math.min(getMaxHp(), hp + getMaxHp() * percent / 100);
        mp = Math.min(getMaxMp(), mp + getMaxMp() * percent / 100);
    }

    // ------------------------------------------------------- level and exp

    public int getLevel() {
        return level;
    }

    public int getExp() {
        return exp;
    }

    public int getExpToNextLevel() {
        return level >= MAX_LEVEL ? 0 : 100 * level;
    }

    /**
     * Restores a saved hero: level, EXP, HP and MP.
     *
     * <p>Only the save loader should call this. Values are clamped to the legal
     * range for the given level, so a hand-edited save file cannot create a
     * level 99 hero with 9999 HP.</p>
     */
    public void restoreState(int level, int exp, int hp, int mp) {
        this.level = Math.max(1, Math.min(MAX_LEVEL, level));
        int needed = getExpToNextLevel();
        this.exp = needed == 0 ? 0 : Math.max(0, Math.min(needed - 1, exp));
        this.hp = Math.max(0, Math.min(getMaxHp(), hp));
        this.mp = Math.max(0, Math.min(getMaxMp(), mp));
        this.defending = false;
        clearStatuses();
    }

    public boolean isMaxLevel() {
        return level >= MAX_LEVEL;
    }

    /**
     * Adds experience and applies every level up that it triggers.
     *
     * @return human-readable messages, one per level gained
     */
    public List<String> gainExp(int amount) {
        List<String> messages = new ArrayList<>();
        if (amount <= 0 || isMaxLevel()) {
            return messages;
        }
        exp += amount;
        while (!isMaxLevel() && exp >= getExpToNextLevel()) {
            exp -= getExpToNextLevel();
            int previousMaxHp = getMaxHp();
            int previousMaxMp = getMaxMp();
            level++;
            hp = Math.min(getMaxHp(), hp + Math.max(1, getMaxHp() * 20 / 100));
            mp = Math.min(getMaxMp(), mp + Math.max(1, getMaxMp() * 20 / 100));
            messages.add(name + " reached level " + level + "!");
            messages.add("  max HP " + previousMaxHp + " -> " + getMaxHp()
                    + ", max MP " + previousMaxMp + " -> " + getMaxMp());
        }
        if (isMaxLevel()) {
            exp = 0;
        }
        return messages;
    }

    // ---------------------------------------------------------------- skills

    protected void addSkill(Skill skill) {
        skills.add(skill);
    }

    public List<Skill> getSkills() {
        return skills;
    }

    /** Skills unlocked at the current level. */
    public List<Skill> getAvailableSkills() {
        List<Skill> available = new ArrayList<>();
        for (Skill skill : skills) {
            if (skill.getRequiredLevel() <= level) {
                available.add(skill);
            }
        }
        return available;
    }

    public Skill findSkill(String id) {
        for (Skill skill : skills) {
            if (skill.getId().equals(id)) {
                return skill;
            }
        }
        return null;
    }

    /**
     * True when the character may cast the skill right now: it is one of the
     * character's own skills, the level is high enough, the character is alive
     * and there is enough MP.
     *
     * <p>The battle system calls this before offering a skill in the menu, and
     * again right before spending the MP, so a stale menu cannot cause an
     * invalid cast.</p>
     */
    public boolean canUseSkill(Skill skill) {
        return skill != null
                && skills.contains(skill)
                && skill.getRequiredLevel() <= level
                && skill.getMpCost() <= mp
                && isAlive();
    }

    // ------------------------------------------------------------- statuses

    public List<StatusEffect> getStatuses() {
        return statuses;
    }

    public boolean hasStatus(StatusType type) {
        return percentOf(type) >= 0 && indexOf(type) >= 0;
    }

    /**
     * Applies a status effect, refreshing the duration when the same effect is already present.
     */
    public void addStatus(StatusType type, int percent, int turns) {
        int index = indexOf(type);
        if (index >= 0) {
            statuses.get(index).extend(turns);
        } else {
            statuses.add(new StatusEffect(type, percent, turns));
        }
    }

    public void removeStatus(StatusType type) {
        int index = indexOf(type);
        if (index >= 0) {
            statuses.remove(index);
        }
    }

    public void clearStatuses() {
        statuses.clear();
    }

    /**
     * Applies damage over time at the start of the character's turn, then shortens every effect.
     *
     * @return messages describing the damage and the expired effects
     */
    public List<String> tickStatuses() {
        List<String> messages = new ArrayList<>();
        for (StatusEffect effect : new ArrayList<>(statuses)) {
            if (effect.getType().isPeriodicDamage() && isAlive()) {
                int damage = Math.max(1, getMaxHp() * effect.getPercent() / 100);
                takeDamage(damage);
                messages.add(name + " suffers " + damage + " " + effect.getType().getLabel()
                        + " damage.");
            }
        }
        for (StatusEffect effect : new ArrayList<>(statuses)) {
            if (effect.tick()) {
                statuses.remove(effect);
                messages.add(name + " recovers from " + effect.getType().getLabel() + ".");
            }
        }
        return messages;
    }

    /** True when the character loses its next action. */
    public boolean isStunned() {
        return hasStatus(StatusType.STUN);
    }

    private int indexOf(StatusType type) {
        for (int i = 0; i < statuses.size(); i++) {
            if (statuses.get(i).getType() == type) {
                return i;
            }
        }
        return -1;
    }

    private int percentOf(StatusType type) {
        int index = indexOf(type);
        return index >= 0 ? statuses.get(index).getPercent() : -1;
    }

    /** {@code HP 180/180  MP 30/30  Lv.1}. */
    public String statusLine() {
        return name + "  HP " + hp + "/" + getMaxHp() + "  MP " + mp + "/" + getMaxMp()
                + "  Lv." + level;
    }

    /** One-line status effect summary, or {@code "-"} when nothing is active. */
    public String statusSummary() {
        if (statuses.isEmpty()) {
            return "-";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < statuses.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(statuses.get(i).toString());
        }
        return builder.toString();
    }

    /** {@code 340/450} or {@code MAX} at level 10. */
    public String expLine() {
        return isMaxLevel() ? "MAX" : exp + "/" + getExpToNextLevel();
    }

    /**
     * Character sheet as plain lines, ready for a console view.
     *
     * <p>Kept here rather than in the UI so that every screen reports the same
     * numbers and the format only has to change in one place.</p>
     */
    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        lines.add(pad("Name", name));
        lines.add(pad("Class", getClassId().substring(0, 1)
                + getClassId().substring(1).toLowerCase()));
        lines.add(pad("Level", String.valueOf(level)) + "   " + pad("EXP", expLine()));
        lines.add(pad("HP", hp + "/" + getMaxHp()) + "   " + pad("MP", mp + "/" + getMaxMp()));
        lines.add(pad("ATK", String.valueOf(getAttack()))
                + "   " + pad("DEF", String.valueOf(getDefense()))
                + "   " + pad("SPD", String.valueOf(getSpeed()))
                + "   " + pad("CRIT", getCritRate() + "%"));
        lines.add(pad("Status", statusSummary()));
        return lines;
    }

    private static String pad(String label, String value) {
        return label + ": " + value;
    }

    @Override
    public String toString() {
        return statusLine();
    }
}
