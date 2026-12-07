package rpg.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import rpg.data.GameData;
import rpg.model.BattleRecord;
import rpg.model.CharacterClass;
import rpg.model.Item;
import rpg.model.Player;
import rpg.model.Skill;

/**
 * Saves and loads the game as a small {@code key=value} text file.
 *
 * <p>The format is intentionally line based and human readable, which makes it
 * easy to inspect during the demo. Only the differences from the class base stats
 * are stored (level, experience), so a saved character is rebuilt with
 * {@link CharacterClass#statsAtLevel(int)} instead of duplicating stat tables.</p>
 */
public final class SaveManager {

    private static final String VERSION = "1";

    private SaveManager() {
    }

    /** Everything a save file restores. */
    public static class GameState {

        private final Player player;
        private final int stage;
        private final int victoriesInStage;
        private final List<BattleRecord> history;

        public GameState(Player player, int stage, int victoriesInStage, List<BattleRecord> history) {
            this.player = player;
            this.stage = stage;
            this.victoriesInStage = victoriesInStage;
            this.history = history;
        }

        public Player getPlayer() {
            return player;
        }

        public int getStage() {
            return stage;
        }

        public int getVictoriesInStage() {
            return victoriesInStage;
        }

        public List<BattleRecord> getHistory() {
            return history;
        }
    }

    public static boolean exists(Path path) {
        return Files.exists(path);
    }

    public static void save(Path path, Player player, int stage, int victoriesInStage,
                            List<BattleRecord> history) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("version=" + VERSION);
        lines.add("name=" + player.getName());
        lines.add("class=" + player.getCharacterClass().name());
        lines.add("level=" + player.getLevel());
        lines.add("exp=" + player.getExp());
        lines.add("hp=" + player.getHp());
        lines.add("mp=" + player.getMp());
        lines.add("gold=" + player.getGold());
        lines.add("stage=" + stage);
        lines.add("victories=" + victoriesInStage);
        lines.add("weapon=" + idOf(player.getWeapon()));
        lines.add("armor=" + idOf(player.getArmor()));
        lines.add("accessory=" + idOf(player.getAccessory()));
        for (Item item : player.getInventory().getItems()) {
            lines.add("item=" + item.getId());
        }
        for (BattleRecord record : history) {
            lines.add("history=" + record.encode());
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    public static GameState load(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        Map<String, String> single = new LinkedHashMap<>();
        List<String> itemIds = new ArrayList<>();
        List<BattleRecord> history = new ArrayList<>();

        for (String line : lines) {
            int split = line.indexOf('=');
            if (split <= 0) {
                continue;
            }
            String key = line.substring(0, split).trim();
            String value = line.substring(split + 1).trim();
            if ("item".equals(key)) {
                itemIds.add(value);
            } else if ("history".equals(key)) {
                BattleRecord record = BattleRecord.decode(value);
                if (record != null) {
                    history.add(record);
                }
            } else {
                single.put(key, value);
            }
        }

        if (!VERSION.equals(single.get("version"))) {
            throw new IOException("unsupported save file version: " + single.get("version"));
        }

        CharacterClass characterClass;
        try {
            characterClass = CharacterClass.valueOf(single.getOrDefault("class", "WARRIOR"));
        } catch (IllegalArgumentException ex) {
            throw new IOException("unknown character class in save file");
        }

        String name = single.getOrDefault("name", "Hero");
        int level = parseInt(single.get("level"), 1);
        int exp = parseInt(single.get("exp"), 0);
        int gold = parseInt(single.get("gold"), 0);

        Player player = new Player(name, characterClass, level, exp, gold);
        for (Skill skill : GameData.skillsForClass(characterClass)) {
            player.getSkills().add(skill);
        }
        for (String itemId : itemIds) {
            if (GameData.hasItem(itemId)) {
                player.getInventory().add(GameData.item(itemId));
            }
        }
        equip(player, single.get("weapon"));
        equip(player, single.get("armor"));
        equip(player, single.get("accessory"));

        player.restoreVitals(parseInt(single.get("hp"), player.getMaxHp()),
                parseInt(single.get("mp"), player.getMaxMp()));

        return new GameState(player, clamp(parseInt(single.get("stage"), 1), 1, GameData.STAGE_COUNT),
                clamp(parseInt(single.get("victories"), 0), 0, GameData.VICTORIES_PER_STAGE), history);
    }

    private static void equip(Player player, String itemId) {
        if (itemId == null || itemId.isEmpty() || !GameData.hasItem(itemId)) {
            return;
        }
        Item item = GameData.item(itemId);
        player.getInventory().add(item);
        player.equip(item);
    }

    private static String idOf(Item item) {
        return item == null ? "" : item.getId();
    }

    /** Keeps a hand-edited save inside the range the game can represent. */
    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
