package rpg.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Shared state and behaviour for every fighter in the game: HP/MP, the base stat
 * block, active status effects and the turn-defend flag.
 *
 * <p>Attack and defense are computed from the base stats plus the percentage
 * modifiers of the active status effects, so a buff never has to rewrite the
 * character's numbers.</p>
 */
public abstract class GameCharacter implements Combatant {

    private final String name;
    protected final StatBlock baseStats;
    protected int level;
    protected int hp;
    protected int mp;
    protected boolean defending;
    private final List<StatusEffect> statusEffects = new ArrayList<>();
    protected final List<Skill> skills = new ArrayList<>();

    /** Longest name the 64-column console layout can show without breaking its columns. */
    public static final int MAX_NAME_LENGTH = 16;

    protected GameCharacter(String name, int level, StatBlock stats) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            trimmed = "Hero";
        }
        this.name = trimmed.length() > MAX_NAME_LENGTH
                ? trimmed.substring(0, MAX_NAME_LENGTH)
                : trimmed;
        this.level = Math.max(1, level);
        this.baseStats = stats.copy();
        this.hp = baseStats.getMaxHp();
        this.mp = baseStats.getMaxMp();
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public int getLevel() {
        return level;
    }

    @Override
    public StatBlock getBaseStats() {
        return baseStats;
    }

    @Override
    public int getHp() {
        return hp;
    }

    @Override
    public int getMaxHp() {
        return baseStats.getMaxHp();
    }

    @Override
    public int getMp() {
        return mp;
    }

    @Override
    public int getMaxMp() {
        return baseStats.getMaxMp();
    }

    @Override
    public int getAttack() {
        return applyPercentage(baseStats.getAttack(), statusPercent(StatusType.ATTACK_UP, StatusType.ATTACK_DOWN));
    }

    @Override
    public int getDefense() {
        return applyPercentage(baseStats.getDefense(), statusPercent(StatusType.DEFENSE_UP, StatusType.DEFENSE_DOWN));
    }

    @Override
    public int getSpeed() {
        return baseStats.getSpeed();
    }

    @Override
    public int getCritRate() {
        return baseStats.getCritRate();
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public boolean isDefending() {
        return defending;
    }

    @Override
    public void setDefending(boolean defending) {
        this.defending = defending;
    }

    @Override
    public void takeDamage(int amount) {
        if (amount <= 0) {
            return;
        }
        hp = Math.max(0, hp - amount);
    }

    @Override
    public void heal(int amount) {
        if (amount <= 0) {
            return;
        }
        hp = Math.min(getMaxHp(), hp + amount);
    }

    @Override
    public boolean consumeMp(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (mp < amount) {
            return false;
        }
        mp -= amount;
        return true;
    }

    @Override
    public void restoreMp(int amount) {
        if (amount <= 0) {
            return;
        }
        mp = Math.min(getMaxMp(), mp + amount);
    }

    @Override
    public void addStatus(StatusEffect effect) {
        for (StatusEffect existing : statusEffects) {
            if (existing.getType() == effect.getType()) {
                existing.refresh(effect.getRemainingTurns());
                return;
            }
        }
        statusEffects.add(effect);
    }

    @Override
    public boolean hasStatus(StatusType type) {
        for (StatusEffect effect : statusEffects) {
            if (effect.getType() == type) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean removeStatus(StatusType type) {
        return statusEffects.removeIf(effect -> effect.getType() == type);
    }

    @Override
    public List<StatusEffect> getStatusEffects() {
        return Collections.unmodifiableList(statusEffects);
    }

    @Override
    public List<StatusEffect> tickStatuses() {
        List<StatusEffect> expired = new ArrayList<>();
        for (Iterator<StatusEffect> it = statusEffects.iterator(); it.hasNext(); ) {
            StatusEffect effect = it.next();
            if (effect.tick()) {
                expired.add(effect);
                it.remove();
            }
        }
        return expired;
    }

    @Override
    public void clearStatuses() {
        statusEffects.clear();
    }

    @Override
    public List<Skill> getSkills() {
        return skills;
    }

    /** Percentage total of the two opposing modifiers, e.g. +30 for a strong buff. */
    protected int statusPercent(StatusType positive, StatusType negative) {
        int percent = 0;
        for (StatusEffect effect : statusEffects) {
            if (effect.getType() == positive) {
                percent += effect.getMagnitude();
            } else if (effect.getType() == negative) {
                percent -= effect.getMagnitude();
            }
        }
        return percent;
    }

    protected static int applyPercentage(int value, int percent) {
        if (percent == 0) {
            return Math.max(1, value);
        }
        return Math.max(1, (int) Math.round(value * (100.0 + percent) / 100.0));
    }

    /** A short one-line summary used by the UI. */
    public String statusLine() {
        StringBuilder sb = new StringBuilder(getName());
        sb.append(" Lv.").append(level);
        sb.append("  HP ").append(hp).append('/').append(getMaxHp());
        sb.append("  MP ").append(mp).append('/').append(getMaxMp());
        if (!statusEffects.isEmpty()) {
            sb.append("  [");
            for (int i = 0; i < statusEffects.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(statusEffects.get(i).describe());
            }
            sb.append(']');
        }
        return sb.toString();
    }
}
