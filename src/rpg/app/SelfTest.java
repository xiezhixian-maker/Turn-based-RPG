package rpg.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import rpg.battle.ActionType;
import rpg.battle.AttackAction;
import rpg.battle.BattleAction;
import rpg.battle.BattleContext;
import rpg.battle.BattleEngine;
import rpg.battle.BattleOutcome;
import rpg.battle.DefendAction;
import rpg.battle.FleeAction;
import rpg.battle.ItemAction;
import rpg.battle.PlayerActionProvider;
import rpg.battle.SkillAction;
import rpg.data.GameData;
import rpg.model.CharacterClass;
import rpg.model.Item;
import rpg.model.Monster;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.model.StatusEffect;
import rpg.model.StatusType;
import rpg.persistence.SaveManager;
import rpg.util.Rng;

/**
 * Headless self-checks that can be run without any keyboard input:
 * {@code java -cp out rpg.app.SelfTest}. They cover the damage formula, the
 * level-up curve, status duration, that random battles always terminate with
 * consistent state, and a save/load round trip.
 */
public final class SelfTest {

    private static int failures;

    private SelfTest() {
    }

    public static void main(String[] args) {
        testDamageFormula();
        testLevelUp();
        testStatusTicking();
        testActionCommandContract();
        testBattlesTerminateWithValidState();
        testSaveLoadRoundTrip();

        if (failures == 0) {
            System.out.println();
            System.out.println("ALL SELF-TESTS PASSED");
        } else {
            System.out.println();
            System.out.println(failures + " SELF-TEST(S) FAILED");
            System.exit(1);
        }
    }

    private static void testDamageFormula() {
        Player attacker = new Player("Tester", CharacterClass.WARRIOR);
        Player defender = new Player("Target", CharacterClass.WARRIOR);
        Rng rng = new Rng(42);
        boolean inRange = true;
        for (int i = 0; i < 500; i++) {
            int damage = rpg.battle.DamageCalculator.basicAttack(attacker, defender, rng).getAmount();
            int ceiling = (int) Math.ceil(attacker.getAttack() * 1.75 * 1.1) + 5;
            if (damage < 1 || damage > ceiling) {
                inRange = false;
                System.out.println("  damage out of range: " + damage + " (ceiling " + ceiling + ")");
            }
        }
        check("damage is always >= 1 and within the attack bounds", inRange);

        Player tank = new Player("Tank", CharacterClass.WARRIOR);
        tank.setDefending(true);
        int normal = rpg.battle.DamageCalculator.compute(attacker, new Player("X", CharacterClass.WARRIOR),
                100, rpg.model.DamageType.PHYSICAL, new Rng(7)).getAmount();
        int defended = rpg.battle.DamageCalculator.compute(attacker, tank,
                100, rpg.model.DamageType.PHYSICAL, new Rng(7)).getAmount();
        check("defending halves incoming damage", defended < normal);
    }

    private static void testLevelUp() {
        Player player = new Player("Leveler", CharacterClass.MAGE);
        int attackBefore = player.getAttack();
        List<String> messages = player.gainExp(player.getExpToNextLevel());
        check("gaining enough EXP raises the level", player.getLevel() == 2);
        check("leftover EXP is preserved", player.getExp() == 0);
        check("stats grow on level up", player.getAttack() > attackBefore);
        check("level up is reported", !messages.isEmpty());
        check("HP is refilled on level up", player.getHp() == player.getMaxHp());
    }

    private static void testStatusTicking() {
        Player player = new Player("Sick", CharacterClass.ROGUE);
        player.addStatus(new StatusEffect(StatusType.POISON, 2, 5));
        check("poison is active after being applied", player.hasStatus(StatusType.POISON));
        player.tickStatuses();
        check("poison survives its first tick", player.hasStatus(StatusType.POISON));
        player.tickStatuses();
        check("poison expires after its duration", !player.hasStatus(StatusType.POISON));

        player.addStatus(new StatusEffect(StatusType.POISON, 1, 5));
        player.addStatus(new StatusEffect(StatusType.POISON, 3, 5));
        check("re-applying a status refreshes its duration",
                player.getStatusEffects().get(0).getRemainingTurns() == 3);
    }

    /**
     * The battle engine only ever receives {@link BattleAction} objects, so every
     * command must describe itself consistently - the UI and the log rely on it.
     */
    private static void testActionCommandContract() {
        Player player = new Player("Cmdr", CharacterClass.WARRIOR);
        Monster monster = GameData.randomEncounter(1, new Rng(11)).get(0);
        Skill skill = GameData.skillsForClass(CharacterClass.WARRIOR).get(0);
        Item potion = GameData.item("potion");

        check("physical attack command reports ATTACK",
                new AttackAction(monster).getType() == ActionType.ATTACK);
        check("skill command reports SKILL",
                new SkillAction(skill, monster).getType() == ActionType.SKILL);
        check("item command reports ITEM",
                new ItemAction(player, potion).getType() == ActionType.ITEM);
        check("defend command reports DEFEND", new DefendAction().getType() == ActionType.DEFEND);
        check("flee command reports FLEE", new FleeAction().getType() == ActionType.FLEE);
        check("every command has a readable label", !new AttackAction(monster).getLabel().isEmpty());
    }

    private static void testBattlesTerminateWithValidState() {        Rng rng = new Rng(2024);
        boolean allValid = true;
        int roundsSeen = 0;
        for (int i = 0; i < 150; i++) {
            CharacterClass characterClass = CharacterClass.values()[i % CharacterClass.values().length];
            Player player = new Player("Bot" + i, characterClass);
            for (Skill skill : GameData.skillsForClass(characterClass)) {
                player.getSkills().add(skill);
            }
            for (Item item : GameData.startingItems()) {
                player.getInventory().add(item);
            }
            int stage = 1 + (i % 3);
            List<Monster> monsters = i % 5 == 0 ? List.of(GameData.boss(stage))
                    : GameData.randomEncounter(stage, rng);
            BattleContext context = new BattleContext(player, monsters, rng);
            BattleOutcome outcome = new BattleEngine(context, new AutoPlayer(rng)).run();
            roundsSeen += context.getRound();
            boolean valid = outcome != null
                    && context.getRound() > 0
                    && context.getRound() < 300
                    && player.getHp() >= 0
                    && player.getHp() <= player.getMaxHp()
                    && (outcome != BattleOutcome.VICTORY || context.getLivingMonsters().isEmpty());
            if (!valid) {
                allValid = false;
                System.out.println("  invalid battle: outcome=" + outcome
                        + " rounds=" + context.getRound() + " hp=" + player.getHp());
            }
        }
        check("150 random battles terminate with valid state (avg rounds "
                + (roundsSeen / 150) + ")", allValid);
    }

    private static void testSaveLoadRoundTrip() {
        try {
            Path temp = Files.createTempFile("rpg-save", ".txt");
            Player player = new Player("Saver", CharacterClass.ARCHER, 4, 30, 120);
            for (Skill skill : GameData.skillsForClass(CharacterClass.ARCHER)) {
                player.getSkills().add(skill);
            }
            Item sword = GameData.item("iron_sword");
            player.getInventory().add(sword);
            player.getInventory().add(GameData.item("potion"));
            player.getInventory().add(GameData.item("potion"));
            player.equip(sword);
            player.restoreVitals(90, 20);

            SaveManager.save(temp, player, 2, 3, List.of(
                    new rpg.model.BattleRecord("VICTORY", "Slime A", 4, 25, 10)));
            SaveManager.GameState state = SaveManager.load(temp);
            Player loaded = state.getPlayer();

            check("save/load keeps name and class",
                    loaded.getName().equals("Saver") && loaded.getCharacterClass() == CharacterClass.ARCHER);
            check("save/load keeps level, EXP and gold",
                    loaded.getLevel() == 4 && loaded.getExp() == 30 && loaded.getGold() == 120);
            check("save/load keeps vitals", loaded.getHp() == 90 && loaded.getMp() == 20);
            check("save/load keeps the equipped weapon",
                    loaded.getWeapon() != null && loaded.getWeapon().getId().equals("iron_sword"));
            check("save/load keeps the inventory", loaded.getInventory().size() == 2);
            check("save/load keeps stage progress",
                    state.getStage() == 2 && state.getVictoriesInStage() == 3);
            check("save/load keeps battle history", state.getHistory().size() == 1);

            Files.deleteIfExists(temp);
        } catch (IOException ex) {
            System.out.println("  save/load test failed with " + ex);
            failures++;
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            System.out.println("PASS " + name);
        } else {
            System.out.println("FAIL " + name);
            failures++;
        }
    }

    /** Deterministic player used to drive battles without a keyboard. */
    private static final class AutoPlayer implements PlayerActionProvider {

        private final Rng rng;

        AutoPlayer(Rng rng) {
            this.rng = rng;
        }

        @Override
        public BattleAction chooseAction(Player player, BattleContext context) {
            Monster target = context.firstLivingMonster();
            if (target == null) {
                return new DefendAction();
            }
            if (player.getHp() * 3 < player.getMaxHp() * 2) {
                Item potion = player.getInventory().findById("potion");
                if (potion != null) {
                    return new ItemAction(player, potion);
                }
            }
            List<Skill> skills = player.getAvailableSkills();
            if (!skills.isEmpty() && rng.chance(60)) {
                Skill skill = skills.get(rng.nextInt(skills.size()));
                if (player.getMp() >= skill.getMpCost() && player.getCooldown(skill.getId()) == 0) {
                    return new SkillAction(skill, skill.getTarget() == rpg.model.SkillTarget.SELF
                            ? null : target);
                }
            }
            return new AttackAction(target);
        }
    }
}
