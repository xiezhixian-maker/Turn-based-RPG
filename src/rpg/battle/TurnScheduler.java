package rpg.battle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import rpg.model.Combatant;

/**
 * Decides who acts when: higher SPD first, ties broken by the order the combatants
 * were added (the player is always added first, so the player wins ties).
 */
public final class TurnScheduler {

    private TurnScheduler() {
    }

    public static List<Combatant> order(List<Combatant> combatants) {
        List<Combatant> ordered = new ArrayList<>(combatants);
        // List.sort is stable, which is what makes the tie-break deterministic.
        ordered.sort(Comparator.comparingInt(Combatant::getSpeed).reversed());
        return ordered;
    }
}
