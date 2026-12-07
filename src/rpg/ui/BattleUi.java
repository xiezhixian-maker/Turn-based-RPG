package rpg.ui;

import java.util.ArrayList;
import java.util.List;
import rpg.battle.AttackAction;
import rpg.battle.BattleAction;
import rpg.battle.BattleContext;
import rpg.battle.DefendAction;
import rpg.battle.FleeAction;
import rpg.battle.ItemAction;
import rpg.battle.PlayerActionProvider;
import rpg.battle.SkillAction;
import rpg.model.Item;
import rpg.model.Monster;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.model.SkillTarget;

/**
 * Turns keyboard input into a {@link BattleAction}. This is the only class that
 * knows the battle menus; the engine just receives the resulting command object.
 */
public class BattleUi implements PlayerActionProvider {

    private final ConsoleView view;
    private final InputHandler input;
    /** Number of battle-log lines already shown, so each event is printed once. */
    private int printedLogLines;

    public BattleUi(ConsoleView view, InputHandler input) {
        this.view = view;
        this.input = input;
    }

    @Override
    public BattleAction chooseAction(Player player, BattleContext context) {
        while (true) {
            view.battleState(context);
            List<String> log = context.getLog();
            if (log.size() < printedLogLines) {
                printedLogLines = 0;
            }
            if (log.size() > printedLogLines) {
                view.battleLog(log.subList(printedLogLines, log.size()), 10);
                printedLogLines = log.size();
            }
            Integer choice = input.readInt(
                    "Your action: 1) Attack  2) Skill  3) Item  4) Defend  5) Flee > ", 1, 5);
            if (choice == null) {
                return new DefendAction();
            }
            switch (choice) {
                case 1: {
                    Monster target = chooseTarget(context);
                    if (target != null) {
                        return new AttackAction(target);
                    }
                    break;
                }
                case 2: {
                    BattleAction action = chooseSkill(player, context);
                    if (action != null) {
                        return action;
                    }
                    break;
                }
                case 3: {
                    BattleAction action = chooseItem(player, context);
                    if (action != null) {
                        return action;
                    }
                    break;
                }
                case 4:
                    return new DefendAction();
                default:
                    return new FleeAction();
            }
        }
    }

    private Monster chooseTarget(BattleContext context) {
        List<Monster> targets = context.getTargetableMonsters();
        if (targets.isEmpty()) {
            return null;
        }
        if (targets.size() == 1) {
            return targets.get(0);
        }
        List<Monster> ordered = context.getMonstersInOrder();
        while (true) {
            view.heading("Choose a target");
            for (int i = 0; i < ordered.size(); i++) {
                Monster monster = ordered.get(i);
                if (!monster.isAlive()) {
                    view.line(String.format("%2d) %-18s DEFEATED", i + 1, monster.getName()));
                    continue;
                }
                if (!targets.contains(monster)) {
                    view.line(String.format("%2d) %-18s (protected)", i + 1, monster.getName()));
                    continue;
                }
                view.line(String.format("%2d) %-18s HP %3d/%3d", i + 1, monster.getName(),
                        monster.getHp(), monster.getMaxHp()));
            }
            Integer choice = input.readInt("Target (0 to cancel) > ", 0, ordered.size());
            if (choice == null || choice == 0) {
                return null;
            }
            Monster chosen = ordered.get(choice - 1);
            if (!chosen.isAlive()) {
                view.line("That target is already defeated.");
                continue;
            }
            if (!targets.contains(chosen)) {
                view.line("That target is in the back row and is still protected.");
                continue;
            }
            return chosen;
        }
    }

    private BattleAction chooseSkill(Player player, BattleContext context) {
        List<Skill> skills = player.getAvailableSkills();
        if (skills.isEmpty()) {
            view.line("You have no skills yet.");
            return null;
        }
        view.skills(player);
        Integer choice = input.readInt("Skill (0 to cancel) > ", 0, skills.size());
        if (choice == null || choice == 0) {
            return null;
        }
        Skill skill = skills.get(choice - 1);
        if (player.getMp() < skill.getMpCost()) {
            view.line("Not enough MP for " + skill.getName() + ".");
            return null;
        }
        if (player.getCooldown(skill.getId()) > 0) {
            view.line(skill.getName() + " is still on cooldown.");
            return null;
        }
        if (skill.getTarget() == SkillTarget.SELF || skill.getTarget() == SkillTarget.ALL_ENEMIES
                || skill.getTarget() == SkillTarget.ALL_ALLIES) {
            return new SkillAction(skill, null);
        }
        Monster target = chooseTarget(context);
        if (target == null) {
            return null;
        }
        return new SkillAction(skill, target);
    }

    private BattleAction chooseItem(Player player, BattleContext context) {
        List<Item> consumables = new ArrayList<>();
        for (Item item : player.getInventory().getItems()) {
            if (!item.isEquipment()) {
                consumables.add(item);
            }
        }
        if (consumables.isEmpty()) {
            view.line("You have no usable items.");
            return null;
        }
        view.heading("Items");
        for (int i = 0; i < consumables.size(); i++) {
            view.line(String.format("%2d) %s", i + 1, consumables.get(i).describe()));
        }
        Integer choice = input.readInt("Item (0 to cancel) > ", 0, consumables.size());
        if (choice == null || choice == 0) {
            return null;
        }
        return new ItemAction(player, consumables.get(choice - 1));
    }
}
