package rpg.model;

import java.util.List;

/**
 * Everything the battle engine needs to know about a participant: the player
 * character and every monster implement this interface. The engine never touches
 * subclass fields directly, which is what keeps {@code model} and {@code battle}
 * separately testable.
 */
public interface Combatant {

    String getName();

    int getLevel();

    StatBlock getBaseStats();

    int getHp();

    int getMaxHp();

    int getMp();

    int getMaxMp();

    /** Attack including equipment and ATTACK_UP / ATTACK_DOWN modifiers. */
    int getAttack();

    /** Defense including equipment and DEFENSE_UP / DEFENSE_DOWN modifiers. */
    int getDefense();

    int getSpeed();

    int getCritRate();

    boolean isAlive();

    boolean isDefending();

    void setDefending(boolean defending);

    void takeDamage(int amount);

    void heal(int amount);

    boolean consumeMp(int amount);

    void restoreMp(int amount);

    void addStatus(StatusEffect effect);

    boolean hasStatus(StatusType type);

    /** Removes every effect of the given type; returns true when one was removed. */
    boolean removeStatus(StatusType type);

    List<StatusEffect> getStatusEffects();

    /** Reduces every effect by one turn and returns the ones that expired. */
    List<StatusEffect> tickStatuses();

    void clearStatuses();

    List<Skill> getSkills();
}
