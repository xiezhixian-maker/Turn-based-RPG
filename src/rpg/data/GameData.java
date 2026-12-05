package rpg.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import rpg.model.AiType;
import rpg.model.CharacterClass;
import rpg.model.DamageType;
import rpg.model.HealingBehaviour;
import rpg.model.Item;
import rpg.model.ItemType;
import rpg.model.Monster;
import rpg.model.MonsterRow;
import rpg.model.Skill;
import rpg.model.SkillTarget;
import rpg.model.StatBlock;
import rpg.model.StatusType;
import rpg.util.Rng;

/**
 * The game's content database: every item, skill and monster is defined here once
 * and handed out by id. Keeping the numbers out of the classes means balancing the
 * game never requires touching model or battle code.
 */
public final class GameData {

    public static final int STAGE_COUNT = 3;
    public static final int VICTORIES_PER_STAGE = 4;

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final List<Skill> SKILLS = new ArrayList<>();
    private static final Map<CharacterClass, List<Skill>> CLASS_SKILLS = new LinkedHashMap<>();
    private static final String[] STAGE_NAMES = {
            "Whispering Forest", "Sunken Caverns", "Ember Peak"
    };

    static {
        defineItems();
        defineSkills();
    }

    private GameData() {
    }

    // ------------------------------------------------------------------ items

    private static void defineItems() {
        register(new Item("potion", "Potion", "Restores 60 HP.",
                ItemType.CONSUMABLE, 20, 60, 0, false, 0, 0, 0, 0, 0, 0));
        register(new Item("hi_potion", "Hi-Potion", "Restores 150 HP.",
                ItemType.CONSUMABLE, 50, 150, 0, false, 0, 0, 0, 0, 0, 0));
        register(new Item("ether", "Ether", "Restores 40 MP.",
                ItemType.CONSUMABLE, 30, 0, 40, false, 0, 0, 0, 0, 0, 0));
        register(new Item("antidote", "Antidote", "Cures poison.",
                ItemType.CONSUMABLE, 15, 0, 0, true, 0, 0, 0, 0, 0, 0));
        register(new Item("iron_sword", "Iron Sword", "A sturdy beginner's blade.",
                ItemType.WEAPON, 80, 0, 0, false, 6, 0, 0, 0, 0, 0));
        register(new Item("flame_blade", "Flame Blade", "Warm to the touch. Raises ATK and CRIT.",
                ItemType.WEAPON, 180, 0, 0, false, 12, 0, 0, 5, 0, 0));
        register(new Item("steel_armor", "Steel Armor", "Heavy but reliable.",
                ItemType.ARMOR, 80, 0, 0, false, 0, 5, 0, 0, 0, 0));
        register(new Item("dragon_scale", "Dragon Scale Mail", "Made from a dragon's scales.",
                ItemType.ARMOR, 200, 0, 0, false, 0, 9, 0, 0, 30, 0));
        register(new Item("swift_boots", "Swift Boots", "Light boots that make you faster.",
                ItemType.ACCESSORY, 60, 0, 0, false, 0, 0, 3, 0, 0, 0));
        register(new Item("mana_ring", "Mana Ring", "Stores extra magical energy.",
                ItemType.ACCESSORY, 120, 0, 0, false, 0, 0, 0, 0, 0, 25));
    }

    // ----------------------------------------------------------------- skills

    private static void defineSkills() {
        // Warrior
        add(new Skill("power_slash", "Power Slash", "A heavy overhead strike. 160% physical damage.",
                CharacterClass.WARRIOR, 1, 8, 1, SkillTarget.SINGLE_ENEMY)
                .withDamage(160, DamageType.PHYSICAL));
        add(new Skill("war_cry", "War Cry", "Raises your ATK by 30% for 3 turns.",
                CharacterClass.WARRIOR, 3, 6, 3, SkillTarget.SELF)
                .withStatus(StatusType.ATTACK_UP, 100, 3, 30));
        add(new Skill("shield_bash", "Shield Bash", "120% damage with a 35% chance to stun for 2 turns.",
                CharacterClass.WARRIOR, 6, 12, 2, SkillTarget.SINGLE_ENEMY)
                .withDamage(120, DamageType.PHYSICAL)
                .withStatus(StatusType.STUN, 35, 2, 0));
        add(new Skill("berserk", "Berserk Strike", "A reckless 240% physical strike.",
                CharacterClass.WARRIOR, 9, 18, 3, SkillTarget.SINGLE_ENEMY)
                .withDamage(240, DamageType.PHYSICAL));

        // Mage
        add(new Skill("fireball", "Fireball", "A ball of flame. 150% magic damage.",
                CharacterClass.MAGE, 1, 10, 1, SkillTarget.SINGLE_ENEMY)
                .withDamage(150, DamageType.MAGIC));
        add(new Skill("ice_lance", "Ice Lance", "130% magic damage, 50% chance to lower DEF by 25% for 3 turns.",
                CharacterClass.MAGE, 3, 12, 2, SkillTarget.SINGLE_ENEMY)
                .withDamage(130, DamageType.MAGIC)
                .withStatus(StatusType.DEFENSE_DOWN, 50, 3, 25));
        add(new Skill("heal", "Heal", "Restores 35% of your max HP.",
                CharacterClass.MAGE, 5, 14, 2, SkillTarget.SELF)
                .withHeal(35));
        add(new Skill("arcane_blast", "Arcane Blast", "130% magic damage to all enemies.",
                CharacterClass.MAGE, 9, 22, 3, SkillTarget.ALL_ENEMIES)
                .withDamage(130, DamageType.MAGIC));

        // Archer
        add(new Skill("quick_shot", "Quick Shot", "A fast 130% physical shot.",
                CharacterClass.ARCHER, 1, 6, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(130, DamageType.PHYSICAL));
        add(new Skill("poison_arrow", "Poison Arrow", "110% damage, 60% chance to poison (5% max HP for 3 turns).",
                CharacterClass.ARCHER, 4, 10, 2, SkillTarget.SINGLE_ENEMY)
                .withDamage(110, DamageType.PHYSICAL)
                .withStatus(StatusType.POISON, 60, 3, 5));
        add(new Skill("multi_shot", "Multi Shot", "85% physical damage to all enemies.",
                CharacterClass.ARCHER, 8, 16, 3, SkillTarget.ALL_ENEMIES)
                .withDamage(85, DamageType.PHYSICAL));
        add(new Skill("eagle_eye", "Eagle Eye", "Raises your ATK by 30% for 3 turns.",
                CharacterClass.ARCHER, 11, 8, 3, SkillTarget.SELF)
                .withStatus(StatusType.ATTACK_UP, 100, 3, 30));

        // Rogue
        add(new Skill("backstab", "Backstab", "A precise 170% physical strike.",
                CharacterClass.ROGUE, 1, 8, 1, SkillTarget.SINGLE_ENEMY)
                .withDamage(170, DamageType.PHYSICAL));
        add(new Skill("smoke_bomb", "Smoke Bomb", "Raises your DEF by 40% for 3 turns.",
                CharacterClass.ROGUE, 3, 7, 3, SkillTarget.SELF)
                .withStatus(StatusType.DEFENSE_UP, 100, 3, 40));
        add(new Skill("assassinate", "Assassinate", "A vicious 260% physical attack.",
                CharacterClass.ROGUE, 7, 20, 3, SkillTarget.SINGLE_ENEMY)
                .withDamage(260, DamageType.PHYSICAL));
        add(new Skill("drain_life", "Drain Life", "120% magic damage, heals you for 60% of it.",
                CharacterClass.ROGUE, 10, 14, 2, SkillTarget.SINGLE_ENEMY)
                .withDamage(120, DamageType.MAGIC)
                .withDrain(60));

        // Monster-only skills
        add(new Skill("heavy_blow", "Heavy Blow", "A crushing 150% physical attack.",
                null, 1, 8, 2, SkillTarget.SINGLE_ENEMY)
                .withDamage(150, DamageType.PHYSICAL));
        add(new Skill("flame_breath", "Flame Breath", "A breath of fire. 180% magic damage.",
                null, 1, 12, 2, SkillTarget.SINGLE_ENEMY)
                .withDamage(180, DamageType.MAGIC));
        add(new Skill("dark_heal", "Dark Heal", "Restores 30% of an ally's max HP.",
                null, 1, 10, 2, SkillTarget.SINGLE_ENEMY)
                .withHeal(30));

        // Orc warband skills (monster-only, so owner is null).
        add(new Skill("iron_guard", "Iron Guard", "Raises own DEF by 40% for 3 turns.",
                null, 1, 8, 0, SkillTarget.SELF)
                .withStatus(StatusType.DEFENSE_UP, 100, 3, 40));
        add(new Skill("shield_slam", "Shield Slam", "130% physical damage, 30% chance to stun for 1 turn.",
                null, 1, 10, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(130, DamageType.PHYSICAL)
                .withStatus(StatusType.STUN, 30, 1, 0));
        add(new Skill("blood_frenzy", "Blood Frenzy", "Raises own ATK by 30% for 3 turns.",
                null, 1, 8, 0, SkillTarget.SELF)
                .withStatus(StatusType.ATTACK_UP, 100, 3, 30));
        add(new Skill("reckless_cleave", "Reckless Cleave",
                "160% physical damage, but lowers own DEF by 20% for 2 turns.",
                null, 1, 12, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(160, DamageType.PHYSICAL)
                .withSelfStatus(StatusType.DEFENSE_DOWN, 2, 20));
        add(new Skill("flame_bolt", "Flame Bolt", "A bolt of fire. 140% magic damage.",
                null, 1, 10, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(140, DamageType.MAGIC));
        add(new Skill("hex_of_weakness", "Hex of Weakness", "Lowers a target's DEF by 25% for 3 turns.",
                null, 1, 8, 0, SkillTarget.SINGLE_ENEMY)
                .withStatus(StatusType.DEFENSE_DOWN, 100, 3, 25));
        add(new Skill("rite_of_blood", "Rite of Blood", "Restores 30% of an ally's max HP.",
                null, 1, 12, 0, SkillTarget.SINGLE_ENEMY)
                .withHeal(30));

        // Goblin skills.
        add(new Skill("rusty_stab", "Rusty Stab", "110% physical damage.",
                null, 1, 5, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(110, DamageType.PHYSICAL));
        add(new Skill("cheap_shot", "Cheap Shot", "90% physical damage, 25% chance to stun for 1 turn.",
                null, 1, 7, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(90, DamageType.PHYSICAL)
                .withStatus(StatusType.STUN, 25, 1, 0));
        add(new Skill("spark", "Spark", "120% magic damage.",
                null, 1, 6, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(120, DamageType.MAGIC));
        add(new Skill("ember_bolt", "Ember Bolt", "150% magic damage, 20% chance to poison for 2 turns.",
                null, 1, 12, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(150, DamageType.MAGIC)
                .withStatus(StatusType.POISON, 20, 2, 5));
        add(new Skill("mend", "Mend", "Restores 20% of an ally's max HP.",
                null, 1, 10, 0, SkillTarget.SINGLE_ENEMY)
                .withHeal(20));
        add(new Skill("warding_chant", "Warding Chant", "Raises an ally's DEF by 25% for 3 turns.",
                null, 1, 8, 0, SkillTarget.SINGLE_ENEMY)
                .withStatus(StatusType.DEFENSE_UP, 100, 3, 25));
        add(new Skill("field_prayer", "Field Prayer", "Restores 15% of max HP to every ally.",
                null, 1, 16, 0, SkillTarget.ALL_ENEMIES)
                .withHeal(15));
    }

    private static void register(Item item) {
        ITEMS.put(item.getId(), item);
    }

    private static void add(Skill skill) {
        SKILLS.add(skill);
        if (skill.getOwner() != null) {
            CLASS_SKILLS.computeIfAbsent(skill.getOwner(), key -> new ArrayList<>()).add(skill);
        }
    }

    // ------------------------------------------------------------------- API

    public static Item item(String id) {
        Item item = ITEMS.get(id);
        if (item == null) {
            throw new IllegalArgumentException("unknown item id: " + id);
        }
        return item;
    }

    public static boolean hasItem(String id) {
        return ITEMS.containsKey(id);
    }

    public static List<Skill> skillsForClass(CharacterClass characterClass) {
        List<Skill> skills = CLASS_SKILLS.get(characterClass);
        return skills == null ? Collections.emptyList() : new ArrayList<>(skills);
    }

    private static Skill skill(String id) {
        for (Skill skill : SKILLS) {
            if (skill.getId().equals(id)) {
                return skill;
            }
        }
        throw new IllegalArgumentException("unknown skill id: " + id);
    }

    public static List<Item> startingItems() {
        List<Item> items = new ArrayList<>();
        items.add(item("potion"));
        items.add(item("potion"));
        items.add(item("potion"));
        items.add(item("ether"));
        items.add(item("antidote"));
        return items;
    }

    public static String stageName(int stage) {
        if (stage < 1 || stage > STAGE_COUNT) {
            return "Unknown Region";
        }
        return STAGE_NAMES[stage - 1];
    }

    // --------------------------------------------------------------- monsters

    /**
     * Fixed stage-two warbands. These are the encounters where orcs and goblins
     * fight together, so they are also what exercises the row rule.
     */
    private static final String[][] STAGE_TWO_WARBANDS = {
            {"goblin_warrior", "goblin_warrior", "goblin_mage"},
            {"orc_ravager", "orc_bulwark"},
            {"orc_ravager", "goblin_priest"},
            {"orc_bulwark", "goblin_warrior", "goblin_mage"},
            {"orc_bulwark", "orc_ravager", "orc_warcaster", "goblin_priest"}
    };

    /** 1-2 monsters in the early stages, up to 3 later on. */
    public static List<Monster> randomEncounter(int stage, Rng rng) {
        // Stage two sometimes sends a hand-built warband instead of a random pool.
        if (stage == 2 && rng.chance(55)) {
            return warband(rng);
        }
        String[] pool = poolFor(stage);
        int count = 1 + rng.nextInt(stage >= 2 ? 3 : 2);
        List<Monster> monsters = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String id = pool[rng.nextInt(pool.length)];
            monsters.add(create(id, count > 1 ? " " + (char) ('A' + i) : ""));
        }
        applyRows(monsters);
        return monsters;
    }

    /** Builds one of the fixed stage-two warbands. */
    private static List<Monster> warband(Rng rng) {
        String[] ids = STAGE_TWO_WARBANDS[rng.nextInt(STAGE_TWO_WARBANDS.length)];
        List<Monster> monsters = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            monsters.add(create(ids[i], suffixFor(ids, i)));
        }
        applyRows(monsters);
        return monsters;
    }

    /** Appends A, B, C... to duplicated ids so the log can tell them apart. */
    private static String suffixFor(String[] ids, int index) {
        int total = 0;
        for (String id : ids) {
            if (id.equals(ids[index])) {
                total++;
            }
        }
        if (total <= 1) {
            return "";
        }
        int seen = 0;
        for (int i = 0; i <= index; i++) {
            if (ids[i].equals(ids[index])) {
                seen++;
            }
        }
        return " " + (char) ('A' + seen - 1);
    }

    /**
     * Puts orcs in the front row. Goblins drop to the back row whenever an orc is
     * present; in a goblin-only encounter they count as the front row.
     */
    private static void applyRows(List<Monster> monsters) {
        boolean hasOrc = false;
        for (Monster monster : monsters) {
            if (monster.isOrc()) {
                hasOrc = true;
            }
        }
        for (Monster monster : monsters) {
            if (monster.isOrc()) {
                monster.setRow(MonsterRow.FRONT);
            } else if (hasOrc && monster.getId().startsWith("goblin")) {
                monster.setRow(MonsterRow.BACK);
            } else {
                monster.setRow(MonsterRow.FRONT);
            }
        }
    }

    public static Monster boss(int stage) {
        switch (stage) {
            case 1:
                return create("goblin_chief", "");
            case 2:
                return create("skeleton_king", "");
            case 3:
            default:
                return create("dragon", "");
        }
    }

    /** Creates one monster by id; used by warbands and self-tests. */
    public static Monster monster(String id) {
        return create(id, "");
    }

    private static String[] poolFor(int stage) {
        switch (stage) {
            case 1:
                return new String[]{"slime", "goblin", "wolf"};
            case 2:
                return new String[]{"skeleton", "orc", "bat"};
            case 3:
            default:
                return new String[]{"golem", "dark_mage", "skeleton"};
        }
    }

    private static Monster create(String id, String suffix) {
        switch (id) {
            case "slime":
                return new Monster("slime", "Slime" + suffix, 1,
                        new StatBlock(45, 10, 9, 4, 5, 3), 25, 10, AiType.AGGRESSIVE)
                        .addDrop("potion", 40, 1);
            case "goblin":
                return new Monster("goblin", "Goblin" + suffix, 2,
                        new StatBlock(62, 15, 13, 6, 7, 5), 38, 14, AiType.AGGRESSIVE)
                        .addDrop("potion", 45, 1);
            case "wolf":
                return new Monster("wolf", "Wolf" + suffix, 2,
                        new StatBlock(55, 10, 15, 5, 12, 10), 38, 12, AiType.RANDOM)
                        .addDrop("potion", 30, 1);
            case "bat":
                return new Monster("bat", "Cave Bat" + suffix, 4,
                        new StatBlock(58, 20, 14, 5, 16, 12), 65, 18, AiType.RANDOM);
            case "skeleton":
                return new Monster("skeleton", "Skeleton" + suffix, 4,
                        new StatBlock(95, 20, 16, 11, 8, 5), 75, 24, AiType.DEFENSIVE)
                        .addDrop("antidote", 30, 1);
            case "orc":
                return new Monster("orc", "Orc" + suffix, 5,
                        new StatBlock(125, 15, 21, 12, 7, 6), 95, 30, AiType.AGGRESSIVE)
                        .addDrop("hi_potion", 25, 1);
            case "dark_mage":
                return withSkills(new Monster("dark_mage", "Dark Mage" + suffix, 7,
                        new StatBlock(105, 60, 14, 10, 11, 8), 150, 45, AiType.SUPPORT), "dark_heal");
            case "golem":
                return new Monster("golem", "Stone Golem" + suffix, 7,
                        new StatBlock(210, 10, 23, 22, 5, 3), 165, 48, AiType.DEFENSIVE)
                        .addDrop("steel_armor", 15, 1);
            case "goblin_chief":
                return withSkills(new Monster("goblin_chief", "Goblin Chief", 3,
                        new StatBlock(150, 20, 16, 9, 8, 6), 120, 50, AiType.AGGRESSIVE),
                        "heavy_blow")
                        .addDrop("iron_sword", 40, 1)
                        .addDrop("potion", 100, 2);
            case "skeleton_king":
                return withSkills(new Monster("skeleton_king", "Skeleton King", 6,
                        new StatBlock(240, 40, 23, 15, 9, 6), 260, 90, AiType.DEFENSIVE),
                        "heavy_blow")
                        .addDrop("flame_blade", 30, 1)
                        .addDrop("hi_potion", 100, 2);
            case "dragon":
                return withSkills(new Monster("dragon", "Ancient Dragon", 10,
                        new StatBlock(420, 100, 33, 21, 12, 10), 600, 200, AiType.AGGRESSIVE),
                        "flame_breath")
                        .addDrop("dragon_scale", 100, 1)
                        .addDrop("hi_potion", 100, 2);

            // ------------------------------------------------- orc warband
            case "orc_bulwark":
                return withSkills(new Monster("orc_bulwark", "Orc Bulwark" + suffix, 5,
                        new StatBlock(150, 15, 15, 15, 5, 3), 70, 25, AiType.DEFENSIVE),
                        "iron_guard", "shield_slam")
                        .addDrop("steel_armor", 12, 1)
                        .addDrop("potion", 60, 2);
            case "orc_ravager":
                return withSkills(new Monster("orc_ravager", "Orc Ravager" + suffix, 5,
                        new StatBlock(100, 15, 20, 9, 8, 8), 60, 22, AiType.AGGRESSIVE),
                        "blood_frenzy", "reckless_cleave")
                        .addDrop("iron_sword", 15, 1)
                        .addDrop("potion", 50, 1);
            case "orc_warcaster":
                return withSkills(new Monster("orc_warcaster", "Orc Warcaster" + suffix, 6,
                        new StatBlock(85, 55, 16, 7, 9, 6), 75, 28, AiType.SUPPORT),
                        "flame_bolt", "hex_of_weakness")
                        .withHealing(new HealingBehaviour(skill("rite_of_blood")))
                        .addDrop("mana_ring", 8, 1)
                        .addDrop("ether", 35, 1);

            // ------------------------------------------------- goblin retinue
            case "goblin_warrior":
                return withSkills(new Monster("goblin_warrior", "Goblin Warrior" + suffix, 3,
                        new StatBlock(70, 10, 12, 6, 11, 8), 30, 10, AiType.AGGRESSIVE),
                        "rusty_stab", "cheap_shot")
                        .addDrop("potion", 50, 1);
            case "goblin_mage":
                return withSkills(new Monster("goblin_mage", "Goblin Mage" + suffix, 3,
                        new StatBlock(55, 40, 11, 4, 12, 7), 35, 12, AiType.RANDOM),
                        "spark", "ember_bolt")
                        .addDrop("ether", 30, 1);
            case "goblin_priest":
                return withSkills(new Monster("goblin_priest", "Goblin Priest" + suffix, 4,
                        new StatBlock(65, 45, 9, 5, 10, 5), 40, 14, AiType.SUPPORT),
                        "warding_chant")
                        .withHealing(new HealingBehaviour(skill("mend"), skill("field_prayer"),
                                HealingBehaviour.DEFAULT_ALLY_THRESHOLD,
                                HealingBehaviour.DEFAULT_SELF_THRESHOLD))
                        .addDrop("antidote", 25, 1)
                        .addDrop("potion", 40, 1);

            default:
                throw new IllegalArgumentException("unknown monster id: " + id);
        }
    }

    private static Monster withSkills(Monster monster, String... skillIds) {
        for (String skillId : skillIds) {
            monster.getSkills().add(skill(skillId));
        }
        return monster;
    }
}

