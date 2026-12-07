package rpg.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import rpg.battle.ActionResult;
import rpg.battle.ActionType;
import rpg.battle.AttackAction;
import rpg.battle.BattleAction;
import rpg.battle.BattleContext;
import rpg.battle.BattleEngine;
import rpg.battle.BattleOutcome;
import rpg.battle.DefendAction;
import rpg.battle.FleeAction;
import rpg.battle.ItemAction;
import rpg.battle.MonsterAi;
import rpg.battle.PlayerActionProvider;
import rpg.battle.SkillAction;
import rpg.data.EncounterGenerator;
import rpg.data.GameData;
import rpg.model.CharacterClass;
import rpg.model.DamageType;
import rpg.model.HealingBehaviour;
import rpg.model.Item;
import rpg.model.Monster;
import rpg.model.MonsterRow;
import rpg.model.Player;
import rpg.model.Skill;
import rpg.model.SkillTarget;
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
        testSkillTargetingIsActorRelative();
        testMultiHitSkill();
        testSkillCooldownGuard();
        testRoundLimitEndsInStalemate();
        testRowProtection();
        testWarbandRows();
        testEncounterGenerator();
        testHealingPriority();
        testGroupHeal();
        testHealerAiWiring();
        testRecklessSelfStatus();
        testAreaSkillsIgnoreRows();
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

    /**
     * "All enemies" must mean the other side: a monster's area skill may not hit
     * its own allies, and a group heal may not heal the player.
     */
    private static void testSkillTargetingIsActorRelative() {
        Player player = new Player("Aim", CharacterClass.WARRIOR);
        Monster caster = GameData.monster("goblin_mage");
        Monster bystander = GameData.monster("goblin_warrior");
        BattleContext context = new BattleContext(player, List.of(caster, bystander), new Rng(2));

        Skill nova = new Skill("test_nova", "Nova", "test", null, 1, 0, 0, SkillTarget.ALL_ENEMIES)
                .withDamage(100, DamageType.MAGIC);
        int playerBefore = player.getHp();
        int bystanderBefore = bystander.getHp();
        new SkillAction(nova, null).execute(context, caster);
        check("a monster area skill hits the player, not its allies",
                player.getHp() < playerBefore && bystander.getHp() == bystanderBefore);

        Monster healer = GameData.monster("goblin_priest");
        Monster ally = GameData.monster("orc_ravager");
        ally.takeDamage(ally.getMaxHp() * 50 / 100);
        int allyBefore = ally.getHp();
        int playerHp = player.getHp();
        BattleContext healContext = new BattleContext(player, List.of(healer, ally), new Rng(3));
        Skill prayer = new Skill("test_prayer", "Prayer", "test", null, 1, 0, 0, SkillTarget.ALL_ALLIES)
                .withHeal(20);
        new SkillAction(prayer, null).execute(healContext, healer);
        check("a group heal restores allies only",
                ally.getHp() > allyBefore && player.getHp() == playerHp);
    }

    /** Multi-hit skills roll each hit and report the number of strikes. */
    private static void testMultiHitSkill() {
        Player player = new Player("Combo", CharacterClass.WARRIOR);
        Monster target = GameData.monster("orc_bulwark");
        BattleContext context = new BattleContext(player, List.of(target), new Rng(4));
        Skill triple = new Skill("test_triple", "Triple", "test", null, 1, 0, 0, SkillTarget.SINGLE_ENEMY)
                .withDamage(60, DamageType.PHYSICAL)
                .withHits(3);

        int before = target.getHp();
        ActionResult result = new SkillAction(triple, target).execute(context, player);
        boolean reported = false;
        for (String message : result.getMessages()) {
            if (message.contains("3 times")) {
                reported = true;
            }
        }
        check("multi-hit skills strike three times", reported && target.getHp() < before);
    }

    /** The domain, not only the UI, rejects a skill that is still cooling down. */
    private static void testSkillCooldownGuard() {
        Player player = new Player("Caster", CharacterClass.WARRIOR);
        Monster target = GameData.monster("orc_ravager");
        BattleContext context = new BattleContext(player, List.of(target), new Rng(6));
        Skill slash = GameData.skillsForClass(CharacterClass.WARRIOR).get(0);

        new SkillAction(slash, target).execute(context, player);
        int mpAfterFirstCast = player.getMp();
        ActionResult second = new SkillAction(slash, target).execute(context, player);
        check("a skill on cooldown is rejected without spending MP",
                player.getMp() == mpAfterFirstCast && second.getMessages().get(0).contains("cooldown"));
    }

    /** A battle that cannot end stops at the round limit instead of hanging. */
    private static void testRoundLimitEndsInStalemate() {
        Player player = new Player("Tank", CharacterClass.WARRIOR, 10, 0, 0);
        Monster dummy = GameData.monster("golem");
        BattleContext context = new BattleContext(player, List.of(dummy), new Rng(5));
        MonsterAi passive = new MonsterAi() {
            @Override
            public BattleAction decide(Monster self, BattleContext battleContext) {
                return new DefendAction();
            }
        };

        BattleOutcome outcome = new BattleEngine(context,
                (who, battleContext) -> new DefendAction(), passive).run();
        check("battles end in a stalemate at the round limit",
                outcome == BattleOutcome.STALEMATE
                        && context.getRound() == BattleEngine.MAX_ROUNDS);
    }

    /**
     * While the front row lives, single-target actions cannot reach the back row.
     */
    private static void testRowProtection() {
        Player player = new Player("Front", CharacterClass.WARRIOR);
        Monster orc = GameData.monster("orc_bulwark");
        Monster goblin = GameData.monster("goblin_priest");
        orc.setRow(MonsterRow.FRONT);
        goblin.setRow(MonsterRow.BACK);
        BattleContext context = new BattleContext(player, List.of(orc, goblin), new Rng(5));

        check("only the front row is targetable", context.getTargetableMonsters().size() == 1
                && context.getTargetableMonsters().get(0) == orc);
        check("the back row is protected", context.isProtected(goblin));
        check("display order starts with the front row", context.getMonstersInOrder().get(0) == orc);

        orc.takeDamage(orc.getMaxHp());
        check("back row unlocks when the front row dies", !context.isProtected(goblin)
                && context.getTargetableMonsters().contains(goblin));
    }

    /** Goblins spawned together with orcs must always stand behind every orc. */
    private static void testWarbandRows() {
        boolean ok = true;
        for (int seed = 0; seed < 40; seed++) {
            List<Monster> monsters = GameData.randomEncounter(2, new Rng(seed));
            boolean hasOrc = false;
            for (Monster monster : monsters) {
                if (monster.isOrc()) {
                    hasOrc = true;
                }
            }
            for (Monster monster : monsters) {
                boolean goblin = monster.getId().startsWith("goblin");
                if (hasOrc && goblin && monster.getRow() != MonsterRow.BACK) {
                    ok = false;
                }
                if (hasOrc && monster.isOrc() && monster.getRow() != MonsterRow.FRONT) {
                    ok = false;
                }
                if (!hasOrc && monster.getRow() != MonsterRow.FRONT) {
                    ok = false;
                }
            }
        }
        check("stage-two warbands put every goblin behind every orc", ok);
    }

    /** The weighted encounter generator: stage filtering, anti-repeat and ramp. */
    private static void testEncounterGenerator() {
        EncounterGenerator stageOne = new EncounterGenerator(new Rng(123));
        boolean onlyForestMonsters = true;
        for (int i = 0; i < 60; i++) {
            for (Monster monster : stageOne.next(1, i % 4)) {
                String id = monster.getId();
                if (!id.equals("slime") && !id.equals("goblin") && !id.equals("wolf")) {
                    onlyForestMonsters = false;
                }
            }
        }
        check("stage one only draws forest monsters", onlyForestMonsters);

        EncounterGenerator repeat = new EncounterGenerator(new Rng(7));
        String previous = "";
        boolean noRepeat = true;
        for (int i = 0; i < 40; i++) {
            List<Monster> group = repeat.next(2, 3);
            StringBuilder key = new StringBuilder();
            for (Monster monster : group) {
                key.append(monster.getId()).append('|');
            }
            if (key.toString().equals(previous)) {
                noRepeat = false;
            }
            previous = key.toString();
        }
        check("the same encounter never repeats twice in a row", noRepeat);

        EncounterGenerator early = new EncounterGenerator(new Rng(99));
        boolean earlyWarband = false;
        for (int i = 0; i < 200; i++) {
            if (isFullWarband(early.next(2, 0))) {
                earlyWarband = true;
            }
        }
        check("the full warband is locked before the first victory", !earlyWarband);

        EncounterGenerator late = new EncounterGenerator(new Rng(99));
        boolean lateWarband = false;
        for (int i = 0; i < 300; i++) {
            if (isFullWarband(late.next(2, 3))) {
                lateWarband = true;
            }
        }
        check("the full warband appears later in the region", lateWarband);
    }

    private static boolean isFullWarband(List<Monster> group) {
        return group.size() == 4
                && group.get(0).getId().equals("orc_bulwark")
                && group.get(1).getId().equals("orc_ravager")
                && group.get(2).getId().equals("orc_warcaster")
                && group.get(3).getId().equals("goblin_priest");
    }

    /** The healer must prioritise the frontline, then its own life. */
    private static void testHealingPriority() {
        Monster priest = GameData.monster("goblin_priest");
        Monster orc = GameData.monster("orc_ravager");
        Monster goblin = GameData.monster("goblin_warrior");
        orc.setRow(MonsterRow.FRONT);
        goblin.setRow(MonsterRow.BACK);

        orc.takeDamage(orc.getMaxHp() * 60 / 100);

        HealingBehaviour behaviour = priest.getHealing();
        HealingBehaviour.Decision decision = behaviour.decide(priest,
                List.of(priest, orc, goblin));
        check("healer treats the front-row orc first",
                decision != null && decision.getTarget() == orc);

        priest.takeDamage(priest.getMaxHp() * 80 / 100);
        decision = behaviour.decide(priest, List.of(priest, orc, goblin));
        check("healer saves itself when critically wounded",
                decision != null && decision.getTarget() == priest);

        while (priest.consumeMp(1)) {
            // Spend every last point of MP.
        }
        check("a healer without MP cannot heal", behaviour.decide(priest,
                List.of(priest, orc, goblin)) == null);
    }

    /** Two wounded allies make the group heal worth casting. */
    private static void testGroupHeal() {
        Monster priest = GameData.monster("goblin_priest");
        Monster orc = GameData.monster("orc_ravager");
        Monster goblin = GameData.monster("goblin_warrior");
        orc.setRow(MonsterRow.FRONT);
        goblin.setRow(MonsterRow.BACK);
        orc.takeDamage(orc.getMaxHp() * 60 / 100);
        goblin.takeDamage(goblin.getMaxHp() * 70 / 100);

        HealingBehaviour.Decision decision = priest.getHealing().decide(priest,
                List.of(priest, orc, goblin));
        check("two wounded allies trigger the group heal", decision != null
                && decision.getSkill().getId().equals("field_prayer")
                && decision.getTarget() == null);
    }

    /** MonsterAi must route SUPPORT monsters through their HealingBehaviour. */
    private static void testHealerAiWiring() {
        Player player = new Player("Target", CharacterClass.WARRIOR);
        Monster orc = GameData.monster("orc_ravager");
        Monster priest = GameData.monster("goblin_priest");
        orc.setRow(MonsterRow.FRONT);
        priest.setRow(MonsterRow.BACK);
        orc.takeDamage(orc.getMaxHp() * 60 / 100);
        BattleContext context = new BattleContext(player, List.of(orc, priest), new Rng(3));

        BattleAction action = new MonsterAi().decide(priest, context);
        check("support AI casts the heal from its behaviour", action instanceof SkillAction
                && ((SkillAction) action).getSkill().getId().equals("mend"));
    }

    /** Reckless Cleave is the one skill that debuffs its own caster. */
    private static void testRecklessSelfStatus() {
        Player player = new Player("Dummy", CharacterClass.WARRIOR);
        Monster orc = GameData.monster("orc_ravager");
        Skill cleave = null;
        for (Skill skill : orc.getSkills()) {
            if (skill.getId().equals("reckless_cleave")) {
                cleave = skill;
            }
        }
        check("orc knows Reckless Cleave", cleave != null);
        if (cleave == null) {
            return;
        }
        BattleContext context = new BattleContext(player, List.of(orc), new Rng(4));
        new SkillAction(cleave, player).execute(context, orc);
        check("reckless cleave lowers the attacker's own defense",
                orc.hasStatus(StatusType.DEFENSE_DOWN));
    }

    /** Area skills are the counter to the protected back row. */
    private static void testAreaSkillsIgnoreRows() {
        Player mage = new Player("Boom", CharacterClass.MAGE);
        mage.restoreMp(mage.getMaxMp());
        Skill blast = null;
        for (Skill skill : GameData.skillsForClass(CharacterClass.MAGE)) {
            if (skill.getId().equals("arcane_blast")) {
                blast = skill;
            }
        }
        check("mage knows Arcane Blast", blast != null);
        if (blast == null) {
            return;
        }
        Monster orc = GameData.monster("orc_bulwark");
        Monster goblin = GameData.monster("goblin_mage");
        orc.setRow(MonsterRow.FRONT);
        goblin.setRow(MonsterRow.BACK);
        BattleContext context = new BattleContext(mage, List.of(orc, goblin), new Rng(9));

        int before = goblin.getHp();
        new SkillAction(blast, null).execute(context, mage);
        check("area skills hit the protected back row", goblin.getHp() < before);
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

            // A hand-edited file must not produce an impossible game state.
            Path edited = Files.createTempFile("rpg-save-edited", ".txt");
            List<String> lines = new ArrayList<>();
            lines.add("version=1");
            lines.add("name=Editor");
            lines.add("class=WARRIOR");
            lines.add("level=42");
            lines.add("exp=7");
            lines.add("hp=-3");
            lines.add("mp=999999");
            lines.add("gold=-500");
            lines.add("stage=99");
            lines.add("victories=99");
            Files.write(edited, lines);
            SaveManager.GameState clamped = SaveManager.load(edited);
            Player hand = clamped.getPlayer();
            check("hand-edited save is clamped to the real map",
                    clamped.getStage() == GameData.STAGE_COUNT
                            && clamped.getVictoriesInStage() == GameData.VICTORIES_PER_STAGE);
            check("hand-edited save keeps vitals inside their bounds",
                    hand.getHp() >= 1 && hand.getHp() <= hand.getMaxHp()
                            && hand.getMp() >= 0 && hand.getMp() <= hand.getMaxMp()
                            && hand.getGold() >= 0);
            Files.deleteIfExists(edited);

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
            Monster target = context.firstTargetableMonster();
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
