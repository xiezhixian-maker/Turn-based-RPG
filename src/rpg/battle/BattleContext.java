package rpg.battle;

import java.util.ArrayList;
import java.util.List;
import rpg.model.Combatant;
import rpg.model.Monster;
import rpg.model.MonsterRow;
import rpg.model.Player;
import rpg.util.Rng;

/**
 * Everything one battle needs: the player, the monsters, the RNG, the current
 * round, the event log and the "player escaped" flag.
 *
 * <p>Actions receive this object, so they can read the current state and append
 * messages without holding a reference to the engine.</p>
 *
 * <p>The context is also the only place that knows about battle rows: monsters
 * in the back row are protected while any front-row monster is alive.</p>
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

    /**
     * Monsters in the order the player sees them: front row first, then the back
     * row, keeping the original order inside each row.
     */
    public List<Monster> getMonstersInOrder() {
        List<Monster> ordered = new ArrayList<>();
        for (Monster monster : monsters) {
            if (monster.getRow() == MonsterRow.FRONT) {
                ordered.add(monster);
            }
        }
        for (Monster monster : monsters) {
            if (monster.getRow() == MonsterRow.BACK) {
                ordered.add(monster);
            }
        }
        return ordered;
    }

    public List<Monster> getLivingMonstersInOrder() {
        List<Monster> living = new ArrayList<>();
        for (Monster monster : getMonstersInOrder()) {
            if (monster.isAlive()) {
                living.add(monster);
            }
        }
        return living;
    }

    public boolean hasLivingFrontRow() {
        for (Monster monster : monsters) {
            if (monster.isAlive() && monster.getRow() == MonsterRow.FRONT) {
                return true;
            }
        }
        return false;
    }

    /** True while the monster sits in the back row and the front row still lives. */
    public boolean isProtected(Monster monster) {
        return monster.getRow() == MonsterRow.BACK && hasLivingFrontRow();
    }

    /**
     * The monsters a single-target action may hit. The back row only becomes
     * selectable once the front row is empty; area skills ignore this method.
     */
    public List<Monster> getTargetableMonsters() {
        List<Monster> targetable = new ArrayList<>();
        if (hasLivingFrontRow()) {
            for (Monster monster : monsters) {
                if (monster.isAlive() && monster.getRow() == MonsterRow.FRONT) {
                    targetable.add(monster);
                }
            }
        } else {
            targetable.addAll(getLivingMonsters());
        }
        return targetable;
    }

    /** First reachable monster, used as the default target and by scripted players. */
    public Monster firstTargetableMonster() {
        List<Monster> targetable = getTargetableMonsters();
        return targetable.isEmpty() ? null : targetable.get(0);
    }

    /**
     * Living enemies of the actor: the monsters for the player, the player for a
     * monster. Used by area skills so "all enemies" always means the other side.
     */
    public List<Combatant> opponentsOf(Combatant actor) {
        List<Combatant> opponents = new ArrayList<>();
        if (actor == player) {
            opponents.addAll(getLivingMonsters());
        } else if (player.isAlive()) {
            opponents.add(player);
        }
        return opponents;
    }

    /** Living allies of the actor, including the actor itself. */
    public List<Combatant> alliesOf(Combatant actor) {
        List<Combatant> allies = new ArrayList<>();
        if (actor == player) {
            if (player.isAlive()) {
                allies.add(player);
            }
        } else {
            allies.addAll(getLivingMonsters());
        }
        return allies;
    }

    /**
     * First enemy for a single-target action. The player still goes through the
     * row filter; a monster always faces the player.
     */
    public Combatant firstOpponentOf(Combatant actor) {
        if (actor == player) {
            return firstTargetableMonster();
        }
        return player.isAlive() ? player : null;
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

    /** First living monster, ignoring rows. */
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
