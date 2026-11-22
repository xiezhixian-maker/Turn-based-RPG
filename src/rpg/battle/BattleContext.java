package rpg.battle;

import java.util.ArrayList;
import java.util.List;
import rpg.model.Combatant;
import rpg.model.Monster;
import rpg.model.Player;
import rpg.util.Rng;

/**
 * Everything one battle needs: the player, the monsters, the RNG, the current
 * round, the event log and the "player escaped" flag.
 *
 * <p>Actions receive this object, so they can read the current state and append
 * messages without holding a reference to the engine.</p>
 */
public class BattleContext {

    private final Player player;
    private final List<Monster> monsters;
    private final Rng rng;
    private final List<String> log = new ArrayList<>();
    private int round;
    private boolean fled;

    public BattleContext(Player player, List<Monster> monsters, Rng rng) {
        this.player = player;
        this.monsters = new ArrayList<>(monsters);
        this.rng = rng;
    }

    public Player getPlayer() {
        return player;
    }

    public List<Monster> getMonsters() {
        return monsters;
    }

    public Rng getRng() {
        return rng;
    }

    public int getRound() {
        return round;
    }

    public void setRound(int round) {
        this.round = round;
    }

    public boolean isFled() {
        return fled;
    }

    public void setFled(boolean fled) {
        this.fled = fled;
    }

    /** Player first, then the monsters, which is also the turn-order tie-break. */
    public List<Combatant> getAllCombatants() {
        List<Combatant> all = new ArrayList<>();
        all.add(player);
        all.addAll(monsters);
        return all;
    }

    public List<Monster> getLivingMonsters() {
        List<Monster> living = new ArrayList<>();
        for (Monster monster : monsters) {
            if (monster.isAlive()) {
                living.add(monster);
            }
        }
        return living;
    }

    public List<Combatant> getLivingCombatants() {
        List<Combatant> living = new ArrayList<>();
        for (Combatant combatant : getAllCombatants()) {
            if (combatant.isAlive()) {
                living.add(combatant);
            }
        }
        return living;
    }

    /** First living monster, used as a default target. */
    public Monster firstLivingMonster() {
        for (Monster monster : monsters) {
            if (monster.isAlive()) {
                return monster;
            }
        }
        return null;
    }

    public void log(String line) {
        if (line != null && !line.isEmpty()) {
            log.add(line);
        }
    }

    public List<String> getLog() {
        return log;
    }

    public boolean isOver() {
        return !player.isAlive() || getLivingMonsters().isEmpty() || fled;
    }
}
