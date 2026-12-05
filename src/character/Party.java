package character;

import java.util.ArrayList;
import java.util.List;

/**
 * The four heroes that make up the party, plus the gold they share.
 *
 * <p>The party is created once at the start of a run and is the only thing the dungeon, shop and
 * save code need in order to talk about the player side of the game.</p>
 */
public final class Party {

    public static final int SIZE = 4;

    private final List<GameCharacter> heroes = new ArrayList<>();
    private int gold;

    /** Builds the fixed party: Warrior, Mage, Archer and Paladin. */
    public Party() {
        this(false);
    }

    public List<GameCharacter> getHeroes() {
        return heroes;
    }

    public GameCharacter getHero(int index) {
        return heroes.get(index);
    }

    public List<GameCharacter> getLivingHeroes() {
        List<GameCharacter> living = new ArrayList<>();
        for (GameCharacter hero : heroes) {
            if (hero.isAlive()) {
                living.add(hero);
            }
        }
        return living;
    }

    public List<GameCharacter> getDownedHeroes() {
        List<GameCharacter> downed = new ArrayList<>();
        for (GameCharacter hero : heroes) {
            if (!hero.isAlive()) {
                downed.add(hero);
            }
        }
        return downed;
    }

    /** True when every hero is down, which ends the run. */
    public boolean isWiped() {
        for (GameCharacter hero : heroes) {
            if (hero.isAlive()) {
                return false;
            }
        }
        return true;
    }

    public int getGold() {
        return gold;
    }

    public void addGold(int amount) {
        if (amount > 0) {
            gold += amount;
        }
    }

    public boolean spendGold(int amount) {
        if (amount < 0 || gold < amount) {
            return false;
        }
        gold -= amount;
        return true;
    }

    /** Rest point rest: every living hero recovers the given share of max HP and MP. */
    public void rest(int percent) {
        for (GameCharacter hero : heroes) {
            hero.rest(percent);
        }
    }

    /** Rest point revive: every downed hero comes back with the given share of max HP. */
    public void reviveDowned(int hpPercent) {
        for (GameCharacter hero : heroes) {
            hero.revive(hpPercent);
        }
    }

    /** One-line party overview used by the status screen. */
    public String overview() {
        StringBuilder builder = new StringBuilder();
        for (GameCharacter hero : heroes) {
            builder.append(hero.getName())
                    .append(" Lv.").append(hero.getLevel())
                    .append("  HP ").append(hero.getHp()).append('/').append(hero.getMaxHp())
                    .append("  MP ").append(hero.getMp()).append('/').append(hero.getMaxMp());
            if (!hero.isAlive()) {
                builder.append("  DOWN");
            }
            builder.append('\n');
        }
        builder.append("Gold ").append(gold);
        return builder.toString();
    }

    /**
     * Looks a hero up by name, ignoring case. Returns {@code null} when the name
     * belongs to nobody in the party.
     */
    public GameCharacter getHeroByName(String name) {
        if (name == null) {
            return null;
        }
        for (GameCharacter hero : heroes) {
            if (hero.getName().equalsIgnoreCase(name.trim())) {
                return hero;
            }
        }
        return null;
    }

    /** Full status screen: every hero's sheet, followed by the shared gold. */
    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < heroes.size(); i++) {
            if (i > 0) {
                lines.add("");
            }
            GameCharacter hero = heroes.get(i);
            lines.addAll(hero.describe());
            if (!hero.isAlive()) {
                lines.add("Status: DOWN - needs a Revive");
            }
        }
        lines.add("");
        lines.add("Gold: " + gold);
        return lines;
    }

    // ------------------------------------------------------- save / load

    /**
     * Serialises the heroes in party order as {@code CLASS|level|exp|hp|mp}.
     *
     * <p>The save file owns the keys around these lines; this method only knows
     * how a hero looks on disk, which keeps the format in one place.</p>
     */
    public List<String> encode() {
        List<String> lines = new ArrayList<>();
        for (GameCharacter hero : heroes) {
            lines.add(hero.getClassId() + "|" + hero.getLevel() + "|" + hero.getExp()
                    + "|" + hero.getHp() + "|" + hero.getMp());
        }
        return lines;
    }

    /**
     * Rebuilds a party from {@link #encode()} lines.
     *
     * <p>Unknown or malformed lines are skipped and the party is padded with
     * fresh level 1 heroes, so a damaged save file still boots instead of
     * crashing the game.</p>
     */
    public static Party decode(List<String> lines) {
        Party party = new Party(true);
        for (String line : lines) {
            String[] parts = line.split("\\|");
            if (parts.length != 5) {
                continue;
            }
            GameCharacter hero = create(parts[0]);
            if (hero == null || party.heroes.size() >= SIZE) {
                continue;
            }
            try {
                hero.restoreState(Integer.parseInt(parts[1].trim()),
                        Integer.parseInt(parts[2].trim()),
                        Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()));
            } catch (NumberFormatException exception) {
                continue;
            }
            party.heroes.add(hero);
        }
        while (party.heroes.size() < SIZE) {
            party.heroes.add(heroForIndex(party.heroes.size()));
        }
        return party;
    }

    /** Creates an empty party; used by {@link #decode(List)}. */
    private Party(boolean empty) {
        if (!empty) {
            heroes.add(new Warrior());
            heroes.add(new Mage());
            heroes.add(new Archer());
            heroes.add(new Paladin());
        }
    }

    private static GameCharacter heroForIndex(int index) {
        switch (index) {
            case 0:
                return new Warrior();
            case 1:
                return new Mage();
            case 2:
                return new Archer();
            default:
                return new Paladin();
        }
    }

    /** Builds a hero from its save-file class id, or {@code null} when unknown. */
    public static GameCharacter create(String classId) {
        if (classId == null) {
            return null;
        }
        switch (classId.trim().toUpperCase()) {
            case "WARRIOR":
                return new Warrior();
            case "MAGE":
                return new Mage();
            case "ARCHER":
                return new Archer();
            case "PALADIN":
                return new Paladin();
            default:
                return null;
        }
    }
}
