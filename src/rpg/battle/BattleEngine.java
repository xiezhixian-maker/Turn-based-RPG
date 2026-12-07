package rpg.battle;

import java.util.ArrayList;
import java.util.List;
import rpg.model.Combatant;
import rpg.model.Monster;
import rpg.model.Player;
import rpg.model.StatusEffect;
import rpg.model.StatusType;

/**
 * Runs a whole battle: round loop, turn order, periodic status damage, action
 * execution and end conditions.
 *
 * <p>The engine only depends on {@link BattleAction} and {@link PlayerActionProvider},
 * so it works the same with a human at the keyboard and with a scripted test.</p>
 */
public class BattleEngine {

    /** Safety limit: a battle never runs forever, even with a broken AI or data. */
    public static final int MAX_ROUNDS = 200;

    private final BattleContext context;
    private final PlayerActionProvider playerActions;
    private final MonsterAi monsterAi;

    public BattleEngine(BattleContext context, PlayerActionProvider playerActions) {
        this(context, playerActions, new MonsterAi());
    }

    public BattleEngine(BattleContext context, PlayerActionProvider playerActions, MonsterAi monsterAi) {
        this.context = context;
        this.playerActions = playerActions;
        this.monsterAi = monsterAi;
    }

    public BattleContext getContext() {
        return context;
    }

    public BattleOutcome run() {
        while (true) {
            BattleOutcome finished = checkFinished();
            if (finished != null) {
                return finished;
            }

            context.setRound(context.getRound() + 1);
            for (Combatant combatant : context.getAllCombatants()) {
                combatant.setDefending(false);
            }

            for (Combatant actor : TurnScheduler.order(context.getLivingCombatants())) {
                if (!actor.isAlive()) {
                    continue;
                }
                applyPeriodicEffects(actor);
                if (!actor.isAlive()) {
                    continue;
                }
                if (actor.hasStatus(StatusType.STUN)) {
                    context.log(actor.getName() + " is stunned and loses the turn.");
                    continue;
                }

                BattleAction action = actor instanceof Player
                        ? playerActions.chooseAction((Player) actor, context)
                        : monsterAi.decide((Monster) actor, context);

                ActionResult result = action.execute(context, actor);
                for (String message : result.getMessages()) {
                    context.log(message);
                }

                finished = checkFinished();
                if (finished != null) {
                    return finished;
                }
            }

            endOfRound();

            if (context.getRound() >= MAX_ROUNDS) {
                context.log("The battle reaches its round limit; both sides withdraw.");
                return BattleOutcome.STALEMATE;
            }
        }
    }

    private BattleOutcome checkFinished() {
        if (!context.getPlayer().isAlive()) {
            return BattleOutcome.DEFEAT;
        }
        if (context.getLivingMonsters().isEmpty()) {
            return BattleOutcome.VICTORY;
        }
        if (context.isFled()) {
            return BattleOutcome.FLED;
        }
        return null;
    }

    /** Poison and regen trigger at the start of the owner's turn. */
    private void applyPeriodicEffects(Combatant actor) {
        for (StatusEffect effect : new ArrayList<>(actor.getStatusEffects())) {
            if (effect.getType() == StatusType.POISON) {
                int damage = Math.max(1, actor.getMaxHp() * effect.getMagnitude() / 100);
                actor.takeDamage(damage);
                context.log(actor.getName() + " suffers " + damage + " poison damage.");
            } else if (effect.getType() == StatusType.REGEN) {
                int healing = Math.max(1, actor.getMaxHp() * effect.getMagnitude() / 100);
                int before = actor.getHp();
                actor.heal(healing);
                context.log(actor.getName() + " regenerates " + (actor.getHp() - before) + " HP.");
            }
        }
    }

    private void endOfRound() {
        for (Combatant combatant : context.getAllCombatants()) {
            for (StatusEffect expired : combatant.tickStatuses()) {
                context.log(expired.getType().getDisplayName() + " wore off on " + combatant.getName() + ".");
            }
        }
        context.getPlayer().tickCooldowns();
    }
}
