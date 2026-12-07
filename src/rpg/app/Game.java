package rpg.app;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import rpg.battle.BattleContext;
import rpg.battle.BattleEngine;
import rpg.battle.BattleOutcome;
import rpg.data.EncounterGenerator;
import rpg.data.GameData;
import rpg.model.BattleRecord;
import rpg.model.Item;
import rpg.model.Monster;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.persistence.SaveManager;
import rpg.ui.BattleUi;
import rpg.ui.ConsoleView;
import rpg.ui.InputHandler;
import rpg.util.Rng;

/**
 * The game loop and flow control: main menu, camp menu, exploration, rewards,
 * inn, inventory and saving. All battle mechanics live in {@code rpg.battle}; this
 * class only connects the screens to them.
 */
public class Game {

    private static final Path SAVE_PATH = Paths.get("savegame.txt");
    private static final int MAX_HISTORY = 10;

    private final ConsoleView view;
    private final InputHandler input;
    private final Rng rng = new Rng();
    private final EncounterGenerator encounters = new EncounterGenerator(rng);
    private final List<BattleRecord> history = new ArrayList<>();

    private Player player;
    private int stage = 1;
    private int victoriesInStage;

    public Game(ConsoleView view, InputHandler input) {
        this.view = view;
        this.input = input;
    }

    public void start() {
        view.banner();
        boolean running = true;
        while (running) {
            view.menu("Main Menu", List.of("New game", "Load game", "How to play", "Quit"));
            Integer choice = input.readInt("Choice (0 to quit) > ", 0, 4);
            if (choice == null || choice == 0) {
                running = false;
                continue;
            }
            switch (choice) {
                case 1:
                    newGame();
                    break;
                case 2:
                    loadGame();
                    break;
                case 3:
                    view.howToPlay();
                    continue;
                default:
                    running = false;
                    continue;
            }
            if (player != null) {
                campLoop();
            }
        }
        view.blank();
        view.line("Thanks for playing Turn-based-RPG.");
        input.close();
    }

    private void newGame() {
        view.heading("Choose your class");
        CharacterClassPrompt prompt = new CharacterClassPrompt();
        prompt.print();
        Integer choice = input.readInt("Class > ", 1, rpg.model.CharacterClass.values().length);
        if (choice == null) {
            return;
        }
        String name = input.readLine("Name (press Enter for Hero) > ");
        if (name == null || name.isEmpty()) {
            name = "Hero";
        }
        player = new Player(name, rpg.model.CharacterClass.values()[choice - 1]);
        for (Skill skill : GameData.skillsForClass(player.getCharacterClass())) {
            player.getSkills().add(skill);
        }
        for (Item item : GameData.startingItems()) {
            player.getInventory().add(item);
        }
        stage = 1;
        victoriesInStage = 0;
        history.clear();
        encounters.reset();
        view.blank();
        view.line("Welcome, " + player.getName() + " the "
                + player.getCharacterClass().getDisplayName() + "!");
    }

    /** Tiny helper so the class list is printed in one place. */
    private final class CharacterClassPrompt {
        void print() {
            rpg.model.CharacterClass[] classes = rpg.model.CharacterClass.values();
            for (int i = 0; i < classes.length; i++) {
                view.line((i + 1) + ") " + classes[i].getDisplayName() + " - "
                        + classes[i].getDescription());
                view.line("    " + classes[i].getBaseStats());
            }
        }
    }

    private void loadGame() {
        if (!SaveManager.exists(SAVE_PATH)) {
            view.blank();
            view.line("No save file found (" + SAVE_PATH.toAbsolutePath() + ").");
            return;
        }
        try {
            SaveManager.GameState state = SaveManager.load(SAVE_PATH);
            player = state.getPlayer();
            stage = state.getStage();
            victoriesInStage = state.getVictoriesInStage();
            history.clear();
            history.addAll(state.getHistory());
            view.blank();
            view.line("Loaded " + player.getName() + " Lv." + player.getLevel()
                    + " from " + SAVE_PATH.getFileName() + ".");
        } catch (IOException ex) {
            view.line("Could not load the save file: " + ex.getMessage());
        }
    }

    private void campLoop() {
        while (player != null) {
            view.blank();
            view.playerStatus(player, stage);
            view.menu("Camp - " + GameData.stageName(stage) + " (" + victoriesInStage + "/"
                            + GameData.VICTORIES_PER_STAGE + " wins)",
                    List.of("Explore", "Character status", "Inventory", "Rest at the inn",
                            "Save game", "Back to title"));
            Integer choice = input.readInt("Choice > ", 1, 6);
            if (choice == null) {
                reset();
                return;
            }
            switch (choice) {
                case 1:
                    if (explore()) {
                        reset();
                        return;
                    }
                    break;
                case 2:
                    view.detailedStatus(player, history);
                    break;
                case 3:
                    inventoryMenu();
                    break;
                case 4:
                    restAtInn();
                    break;
                case 5:
                    saveGame();
                    break;
                default:
                    reset();
                    return;
            }
        }
    }

    /** @return true when the game was cleared and the camp should close */
    private boolean explore() {
        boolean boss = victoriesInStage >= GameData.VICTORIES_PER_STAGE;
        List<Monster> monsters = boss
                ? List.of(GameData.boss(stage))
                : encounters.next(stage, victoriesInStage);

        view.blank();
        view.heading(boss ? "Boss encounter" : "Encounter");
        for (Monster monster : monsters) {
            view.line(monster.getName() + " (Lv." + monster.getLevel() + ") appears!");
        }

        BattleContext context = new BattleContext(player, monsters, rng);
        BattleOutcome outcome = new BattleEngine(context, new BattleUi(view, input)).run();

        view.blank();
        view.heading("Battle result");
        view.line("Rounds: " + context.getRound() + "    Outcome: " + outcome);

        switch (outcome) {
            case VICTORY:
                handleVictory(monsters, context);
                return boss && handleBossVictory();
            case DEFEAT:
                handleDefeat(monsters, context);
                return false;
            case STALEMATE:
                view.blank();
                view.line("The battle drags on. You withdraw back to camp.");
                record("STALEMATE", monsters, context, 0, 0);
                return false;
            default:
                view.blank();
                view.line("You escaped back to camp.");
                record("FLED", monsters, context, 0, 0);
                return false;
        }
    }

    private void handleVictory(List<Monster> monsters, BattleContext context) {
        int exp = 0;
        int gold = 0;
        List<String> loot = new ArrayList<>();
        for (Monster monster : monsters) {
            exp += monster.getExpReward();
            gold += monster.getGoldReward();
            for (Monster.Drop drop : monster.getDrops()) {
                if (!rng.chance(drop.getChancePercent())) {
                    continue;
                }
                Item item = GameData.item(drop.getItemId());
                for (int i = 0; i < drop.getAmount(); i++) {
                    if (player.getInventory().add(item)) {
                        loot.add(item.getName());
                    } else {
                        view.line("Inventory full: " + item.getName() + " was left behind.");
                        break;
                    }
                }
            }
        }

        player.addGold(gold);
        view.blank();
        view.line("Victory! +" + exp + " EXP, +" + gold + " gold.");
        if (!loot.isEmpty()) {
            view.line("Loot: " + String.join(", ", loot));
        }
        for (String message : player.gainExp(exp)) {
            view.line(message);
        }
        victoriesInStage++;
        record("VICTORY", monsters, context, exp, gold);
    }

    private boolean handleBossVictory() {
        view.blank();
        if (stage >= GameData.STAGE_COUNT) {
            view.heading("GAME CLEAR");
            view.line("You defeated the Ancient Dragon and saved the kingdom!");
            view.line("Final level: " + player.getLevel() + "   Gold: " + player.getGold());
            return true;
        }
        stage++;
        victoriesInStage = 0;
        view.heading("New region unlocked");
        view.line("You travel on to " + GameData.stageName(stage) + ".");
        return false;
    }

    private void handleDefeat(List<Monster> monsters, BattleContext context) {
        int lost = player.getGold() / 2;
        player.spendGold(lost);
        view.blank();
        view.line("Defeat... you wake up in camp and lose " + lost + " gold.");
        player.restoreVitals(player.getMaxHp(), player.getMaxMp());
        view.line("Your wounds are treated. HP and MP are fully restored.");
        record("DEFEAT", monsters, context, 0, -lost);
    }

    private void record(String outcome, List<Monster> monsters, BattleContext context,
                        int exp, int gold) {
        history.add(new BattleRecord(outcome, names(monsters), context.getRound(), exp, gold));
        while (history.size() > MAX_HISTORY) {
            history.remove(0);
        }
    }

    private static String names(List<Monster> monsters) {
        StringBuilder sb = new StringBuilder();
        for (Monster monster : monsters) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(monster.getName());
        }
        return sb.toString();
    }

    private void inventoryMenu() {
        while (true) {
            view.blank();
            view.inventory(player);
            Integer choice = input.readInt("1) Equip  2) Use  0) Back > ", 0, 2);
            if (choice == null || choice == 0) {
                return;
            }
            if (choice == 1) {
                equipPrompt();
            } else {
                usePrompt();
            }
        }
    }

    private void equipPrompt() {
        List<Item> equipment = new ArrayList<>();
        for (Item item : player.getInventory().getItems()) {
            if (item.isEquipment()) {
                equipment.add(item);
            }
        }
        if (equipment.isEmpty()) {
            view.line("You have no equipment to wear.");
            return;
        }
        view.heading("Equip");
        for (int i = 0; i < equipment.size(); i++) {
            view.line(String.format("%2d) %s", i + 1, equipment.get(i).describe()));
        }
        Integer choice = input.readInt("Equip (0 to cancel) > ", 0, equipment.size());
        if (choice == null || choice == 0) {
            return;
        }
        Item item = equipment.get(choice - 1);
        view.line(player.equip(item)
                ? "Equipped " + item.getName() + "."
                : "That item cannot be equipped.");
    }

    private void usePrompt() {
        List<Item> consumables = new ArrayList<>();
        for (Item item : player.getInventory().getItems()) {
            if (!item.isEquipment()) {
                consumables.add(item);
            }
        }
        if (consumables.isEmpty()) {
            view.line("You have no consumables.");
            return;
        }
        view.heading("Use");
        for (int i = 0; i < consumables.size(); i++) {
            view.line(String.format("%2d) %s", i + 1, consumables.get(i).describe()));
        }
        Integer choice = input.readInt("Use (0 to cancel) > ", 0, consumables.size());
        if (choice == null || choice == 0) {
            return;
        }
        String message = player.useItem(consumables.get(choice - 1));
        view.line(message == null ? "That item had no effect." : message);
    }

    private void restAtInn() {
        int cost = 10 * player.getLevel();
        if (player.getHp() == player.getMaxHp() && player.getMp() == player.getMaxMp()) {
            view.line("You are already at full strength.");
            return;
        }
        if (!player.spendGold(cost)) {
            view.line("The inn costs " + cost + " gold; you only have " + player.getGold() + ".");
            return;
        }
        player.restoreVitals(player.getMaxHp(), player.getMaxMp());
        view.line("You rest at the inn for " + cost + " gold. HP and MP fully restored.");
    }

    private void saveGame() {
        try {
            SaveManager.save(SAVE_PATH, player, stage, victoriesInStage, history);
            view.line("Game saved to " + SAVE_PATH.toAbsolutePath() + ".");
        } catch (IOException ex) {
            view.line("Could not save the game: " + ex.getMessage());
        }
    }

    private void reset() {
        player = null;
        stage = 1;
        victoriesInStage = 0;
        history.clear();
        encounters.reset();
    }
}
