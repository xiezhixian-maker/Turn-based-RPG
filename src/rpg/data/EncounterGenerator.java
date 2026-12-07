package rpg.data;

import java.util.ArrayList;
import java.util.List;
import rpg.model.Monster;
import rpg.util.Rng;

/**
 * Builds random encounters from weighted templates.
 *
 * <p>Compared with the old "pick a random id N times" approach this generator
 * adds three things:</p>
 * <ul>
 *   <li>templates describe a whole group (for example {@code Orc Ravager +
 *       Goblin Priest}), so synergy encounters stay possible instead of being
 *       diluted by random picks;</li>
 *   <li>templates carry a weight and a minimum number of victories, which makes
 *       later fights in a region harder without a separate difficulty curve;</li>
 *   <li>the same template never appears twice in a row, so the player does not
 *       see the same group again immediately.</li>
 * </ul>
 *
 * <p>The generator owns the "last template" memory, so one instance should live
 * for the whole run (Game does this). A throw-away instance still works and is
 * what {@link GameData#randomEncounter(int, Rng)} uses for tests.</p>
 */
public final class EncounterGenerator {

    private final Rng rng;
    private String lastTemplateId;

    public EncounterGenerator(Rng rng) {
        this.rng = rng;
    }

    /** Forgets the previous encounter, for a new run. */
    public void reset() {
        lastTemplateId = null;
    }

    /**
     * Returns the monsters for one encounter.
     *
     * @param stage           region number, 1 to {@link GameData#STAGE_COUNT}
     * @param victoriesInStage victories already earned in this region
     */
    public List<Monster> next(int stage, int victoriesInStage) {
        List<Template> candidates = new ArrayList<>();
        for (Template template : TEMPLATES) {
            if (template.stage == stage && victoriesInStage >= template.minVictories) {
                candidates.add(template);
            }
        }
        if (candidates.isEmpty()) {
            return List.of(GameData.monster("slime"));
        }

        Template chosen = choose(candidates);
        lastTemplateId = chosen.id;
        return build(chosen);
    }

    /** Weighted pick that skips the previous template while alternatives exist. */
    private Template choose(List<Template> candidates) {
        List<Template> pool = new ArrayList<>(candidates);
        if (pool.size() > 1 && lastTemplateId != null) {
            pool.removeIf(template -> template.id.equals(lastTemplateId));
        }
        int total = 0;
        for (Template template : pool) {
            total += template.weight;
        }
        int roll = rng.nextInt(total);
        for (Template template : pool) {
            roll -= template.weight;
            if (roll < 0) {
                return template;
            }
        }
        return pool.get(pool.size() - 1);
    }

    private List<Monster> build(Template template) {
        List<Monster> monsters = new ArrayList<>();
        for (int i = 0; i < template.ids.length; i++) {
            monsters.add(GameData.monster(template.ids[i], suffixFor(template.ids, i)));
        }
        GameData.applyRows(monsters);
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

    /** One weighted encounter template. */
    private static final class Template {

        private final String id;
        private final int stage;
        private final int weight;
        private final int minVictories;
        private final String[] ids;

        private Template(String id, int stage, int weight, int minVictories, String... ids) {
            this.id = id;
            this.stage = stage;
            this.weight = weight;
            this.minVictories = minVictories;
            this.ids = ids;
        }
    }

    private static final Template[] TEMPLATES = {
            // Region 1: Whispering Forest.
            new Template("slime_pair", 1, 6, 0, "slime", "slime"),
            new Template("slime_trio", 1, 3, 1, "slime", "slime", "slime"),
            new Template("goblin_single", 1, 5, 0, "goblin"),
            new Template("goblin_pair", 1, 4, 0, "goblin", "goblin"),
            new Template("wolf_pair", 1, 4, 0, "wolf", "wolf"),
            new Template("slime_wolf", 1, 3, 0, "slime", "wolf"),
            new Template("goblin_slime", 1, 3, 0, "goblin", "slime"),

            // Region 2: Sunken Caverns. The orc warband starts appearing after
            // the first victory, and the full four-monster warband is rare.
            new Template("skeleton_pair", 2, 5, 0, "skeleton", "skeleton"),
            new Template("bat_pair", 2, 4, 0, "bat", "bat"),
            new Template("bat_trio", 2, 3, 1, "bat", "bat", "bat"),
            new Template("orc_scout", 2, 3, 0, "orc"),
            new Template("orc_patrol", 2, 4, 0, "orc_ravager", "orc_bulwark"),
            new Template("skeleton_bat", 2, 3, 0, "skeleton", "bat"),
            new Template("goblin_scouts", 2, 3, 0, "goblin_warrior", "goblin_warrior", "goblin_mage"),
            new Template("warband_scouts", 2, 3, 0, "orc_ravager", "goblin_priest"),
            new Template("raiding_party", 2, 2, 1, "orc_bulwark", "goblin_warrior", "goblin_mage"),
            new Template("full_warband", 2, 1, 2,
                    "orc_bulwark", "orc_ravager", "orc_warcaster", "goblin_priest"),

            // Region 3: Ember Peak.
            new Template("golem_single", 3, 4, 0, "golem"),
            new Template("golem_pair", 3, 2, 1, "golem", "golem"),
            new Template("dark_mage_single", 3, 3, 0, "dark_mage"),
            new Template("dark_mage_skeleton", 3, 3, 0, "dark_mage", "skeleton"),
            new Template("skeleton_pair_3", 3, 4, 0, "skeleton", "skeleton"),
            new Template("skeleton_trio", 3, 2, 1, "skeleton", "skeleton", "skeleton"),
            new Template("golem_skeleton", 3, 3, 0, "golem", "skeleton"),
            new Template("golem_mage", 3, 2, 2, "golem", "dark_mage")
    };
}
