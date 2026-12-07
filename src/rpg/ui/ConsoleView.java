package rpg.ui;

import java.util.List;
import rpg.battle.BattleContext;
import rpg.model.BattleRecord;
import rpg.model.Combatant;
import rpg.model.Item;
import rpg.model.Monster;
import rpg.model.MonsterRow;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.util.Text;

/**
 * All console rendering lives here. The view never reads input and never mutates
 * game state, so it can be reused for the interactive game, for the test self-check
 * and for screenshots.
 */
public class ConsoleView {

    private static final int WIDTH = 64;

    public void banner() {
        line(Text.repeat('+', WIDTH));
        line("|" + Text.padRight("                  TURN-BASED RPG", WIDTH - 2) + "|");
        line("|" + Text.padRight("        Software Engineering Final Team Project", WIDTH - 2) + "|");
        line("|" + Text.padRight("               Java console application", WIDTH - 2) + "|");
        line(Text.repeat('+', WIDTH));
    }

    public void blank() {
        System.out.println();
    }

    public void line(String text) {
        System.out.println(text);
    }

    public void heading(String title) {
        blank();
        line(Text.heading(title));
    }

    public void menu(String title, List<String> options) {
        heading(title);
        for (int i = 0; i < options.size(); i++) {
            line("  " + (i + 1) + ") " + options.get(i));
        }
    }

    /** Status line shown at the top of the camp screen. */
    public void playerStatus(Player player, int stage) {
        line(Text.repeat('-', WIDTH));
        line(Text.twoColumn(player.getName() + " the " + player.getCharacterClass().getDisplayName()
                + "  Lv." + player.getLevel(), "Gold " + player.getGold(), WIDTH));
        line(Text.twoColumn("HP " + bar(player.getHp(), player.getMaxHp(), 16) + " "
                        + player.getHp() + "/" + player.getMaxHp(),
                "MP " + bar(player.getMp(), player.getMaxMp(), 12) + " "
                        + player.getMp() + "/" + player.getMaxMp(), WIDTH));
        line(Text.twoColumn("EXP " + player.getExp() + "/" + player.getExpToNextLevel(),
                "Stage " + stage, WIDTH));
        line("ATK " + player.getAttack() + "   DEF " + player.getDefense()
                + "   SPD " + player.getSpeed() + "   CRIT " + player.getCritRate() + "%");
        line(Text.repeat('-', WIDTH));
    }

    /** Full character sheet: equipment, stats, skills and recent battles. */
    public void detailedStatus(Player player, List<BattleRecord> history) {
        heading("Character Sheet");
        line("Name        : " + player.getName());
        line("Class       : " + player.getCharacterClass().getDisplayName());
        line("Level / EXP : " + player.getLevel() + "  (" + player.getExp() + "/"
                + player.getExpToNextLevel() + ")");
        line("HP / MP     : " + player.getHp() + "/" + player.getMaxHp() + "   "
                + player.getMp() + "/" + player.getMaxMp());
        line("ATK / DEF   : " + player.getAttack() + " / " + player.getDefense());
        line("SPD / CRIT  : " + player.getSpeed() + " / " + player.getCritRate() + "%");
        line("Gold        : " + player.getGold());
        line("Weapon      : " + describeEquipment(player.getWeapon()));
        line("Armor       : " + describeEquipment(player.getArmor()));
        line("Accessory   : " + describeEquipment(player.getAccessory()));
        skills(player);
        history(history);
    }

    private String describeEquipment(Item item) {
        return item == null ? "(none)" : item.getName() + "  " + item.describe();
    }

    public void skills(Player player) {
        heading("Skills");
        List<Skill> available = player.getAvailableSkills();
        if (available.isEmpty()) {
            line("No skills learned yet.");
            return;
        }
        for (int i = 0; i < available.size(); i++) {
            Skill skill = available.get(i);
            String state = player.getCooldown(skill.getId()) > 0
                    ? "cooldown " + player.getCooldown(skill.getId())
                    : "ready";
            line(String.format("%2d) %-16s %3d MP  %-10s %s", i + 1, skill.getName(),
                    skill.getMpCost(), state, skill.getTarget().getDisplayName()));
            line("    " + skill.getDescription());
        }
    }

    public void inventory(Player player) {
        heading("Inventory (" + player.getInventory().size() + "/" + rpg.model.Inventory.CAPACITY + ")");
        List<Item> items = player.getInventory().getItems();
        if (items.isEmpty()) {
            line("The bag is empty.");
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            line(String.format("%2d) %s", i + 1, items.get(i).describe()));
        }
    }

    /** The battle screen: round number, monsters (front row first) and the player's vitals. */
    public void battleState(BattleContext context) {
        blank();
        line(Text.repeat('=', WIDTH));
        line("Round " + context.getRound());
        line(Text.repeat('-', WIDTH));
        List<Monster> monsters = context.getMonstersInOrder();
        for (int i = 0; i < monsters.size(); i++) {
            Monster monster = monsters.get(i);
            if (!monster.isAlive()) {
                line(String.format("%2d) %-18s DEFEATED", i + 1, monster.getName()));
                continue;
            }
            String rowTag = monster.getRow() == MonsterRow.BACK ? "  (back row)" : "";
            line(String.format("%2d) %-18s Lv.%d  HP %3d/%3d %s%s", i + 1, monster.getName(),
                    monster.getLevel(), monster.getHp(), monster.getMaxHp(),
                    bar(monster.getHp(), monster.getMaxHp(), 12), rowTag));
            String statuses = statusText(monster);
            if (!statuses.isEmpty()) {
                line("    " + statuses);
            }
        }
        if (hasProtectedBackRow(context)) {
            line("Back-row enemies are protected while the front row is alive.");
        }
        line(Text.repeat('-', WIDTH));
        Player player = context.getPlayer();
        line(Text.twoColumn("YOU  " + player.getName() + " Lv." + player.getLevel(),
                "MP " + player.getMp() + "/" + player.getMaxMp(), WIDTH));
        line("HP " + bar(player.getHp(), player.getMaxHp(), 24) + " "
                + player.getHp() + "/" + player.getMaxHp()
                + (player.isDefending() ? "  (defending)" : ""));
        String playerStatuses = statusText(player);
        if (!playerStatuses.isEmpty()) {
            line("Status: " + playerStatuses);
        }
    }

    private static boolean hasProtectedBackRow(BattleContext context) {
        for (Monster monster : context.getLivingMonsters()) {
            if (context.isProtected(monster)) {
                return true;
            }
        }
        return false;
    }

    private String statusText(Combatant combatant) {
        StringBuilder sb = new StringBuilder();
        for (rpg.model.StatusEffect effect : combatant.getStatusEffects()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(effect.describe());
        }
        return sb.toString();
    }

    /** Prints the last {@code count} log lines. */
    public void battleLog(List<String> log, int count) {
        if (log.isEmpty()) {
            return;
        }
        line(Text.repeat('-', WIDTH));
        int start = Math.max(0, log.size() - count);
        for (int i = start; i < log.size(); i++) {
            line(log.get(i));
        }
        line(Text.repeat('-', WIDTH));
    }

    public void history(List<BattleRecord> history) {
        heading("Battle History");
        if (history.isEmpty()) {
            line("No battles fought yet.");
            return;
        }
        for (BattleRecord record : history) {
            line(record.format());
        }
    }

    public void howToPlay() {
        heading("How to play");
        line("Explore the three regions and defeat each region boss to move on.");
        line("Each region needs " + rpg.data.GameData.VICTORIES_PER_STAGE
                + " victories before the boss appears.");
        line("");
        line("In battle you can attack, cast a skill, use an item, defend");
        line("(halves incoming damage this round) or try to flee.");
        line("Higher SPD acts first; a critical hit deals 1.75x damage.");
        line("Multi-hit skills roll each strike separately; each can crit.");
        line("Poison deals 5% of max HP per turn, stun skips a turn.");
        line("");
        line("Orcs stand in the front row. Goblins behind them are protected while");
        line("any front-row enemy is alive; skills that hit all enemies ignore rows.");
        line("Some monsters heal their allies, so break the front row first.");
        line("");
        line("The inn restores HP and MP for 10 gold per level.");
        line("Progress can be saved to savegame.txt from the camp menu.");
    }

    private static String bar(int current, int max, int width) {
        return Text.bar(current, max, width);
    }
}
