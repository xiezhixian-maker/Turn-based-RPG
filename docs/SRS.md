# Software Requirements Specification

**Project:** Turn-based RPG (Java console application)
**Course:** Software Engineering — Final Team Project
**Team:** XIE ZHIXIAN (2022245113, `xiezhixian-maker`), HUANG RUI (2022245059, `gwhuangrui-cmd`)
**Document version:** 1.0 — 2025-11-23
**Status:** Implemented (source code in `src/`, build script in `build.ps1` / `build.sh`)

---

## 1. Introduction

### 1.1 Purpose

This document specifies *what the program has to do* and *how the two developers agreed to
split it*. It is written before and alongside the code, and it is the reference used in the
final presentation to explain the architecture, the core interfaces and the data-passing
mechanism between the two halves of the project.

### 1.2 Scope

A single-player, text-mode role-playing game written in plain Java (JDK 17+, no third-party
libraries). The player picks one of four classes, explores three regions, fights randomly
generated monster groups in turn-based battles, gains experience and items, and defeats a
boss at the end of each region. Progress can be saved to a local text file.

The program is deliberately console-only and ASCII-only: it must run identically under
Windows `cmd`, PowerShell, Linux and macOS terminals without ANSI escape sequences.

### 1.3 Definitions

| Term | Meaning |
| --- | --- |
| Combatant | Anything that can fight: the player character or a monster. |
| Turn | One combatant's single action inside a round. |
| Round | One full pass over all living combatants, ordered by SPD. |
| Stage / Region | One of the three areas; each has 4 normal victories and then a boss. |
| Action | A command object (attack, skill, item, defend, flee) executed by the engine. |
| Status effect | A timed modifier such as poison, stun or an ATK buff. |

### 1.4 References

- Course handout: *Software Engineering Final Team Project* (team rules, deliverables, weights).
- `docs/Proposal.md` — the accepted project proposal (scope and work split).
- `README.md` — how to build and play.

---

## 2. Overall Description

### 2.1 Product perspective

The game is a self-contained application. The course requires the class `GameCharacter.java`
to be used, so the design is built around a `GameCharacter` base class that both the player
and (indirectly) the monster side reuse through the `Combatant` interface.

### 2.2 User characteristics

One human player at a keyboard. No installation, no account, no network. The player is
expected to read English menu text and type menu numbers.

### 2.3 Constraints

| ID | Constraint | Reason |
| --- | --- | --- |
| C-01 | Java 17 or newer, standard library only | Course rule (Java by default); no dependency management needed for grading |
| C-02 | Console input/output, ASCII characters only | Must run in every terminal; avoids encoding problems |
| C-03 | Deterministic, headless-testable core | Allows `rpg.app.SelfTest` to verify logic without a keyboard |
| C-04 | Incremental, well-described commits by both members | Grading uses commit frequency and commit author IDs |

### 2.4 Assumptions

- The grader runs `javac`/`java` from a terminal, or opens the project in an IDE (IntelliJ / Eclipse / VS Code).
- The save file lives next to the working directory (`savegame.txt`); losing it is acceptable.

---

## 3. System Architecture

### 3.1 Layering

The code is split into seven packages with a strict one-way dependency direction:

```mermaid
flowchart LR
    app["rpg.app<br/>Main, Game, SelfTest"] --> ui["rpg.ui<br/>ConsoleView, InputHandler, BattleUi"]
    app --> battle["rpg.battle<br/>engine, actions, AI, damage"]
    app --> data["rpg.data<br/>GameData"]
    app --> persistence["rpg.persistence<br/>SaveManager"]
    ui --> battle
    ui --> model
    battle --> model
    data --> model
    persistence --> model
    model --> util["rpg.util<br/>Rng, Text"]
    ui --> util
    battle --> util
```

Rules that are enforced by the design (and by review):

1. `model` never imports `battle`, `ui`, `app` or `persistence`. It is the vocabulary of the game.
2. `battle` knows only `model` + `util`. It never prints anything and never reads input.
3. `ui` renders state and produces commands; it does not compute damage or change stats.
4. `app` wires the pieces together and owns the game loop and the campaign state.
5. `data` is the single place where numbers (stats, prices, drops, encounters) live.

This is what makes the same engine usable by an interactive session, by the automated
self-test, and by the screenshots in `screenshots/`.

### 3.2 Package responsibilities and ownership

| Package | Responsibility | Owner |
| --- | --- | --- |
| `rpg.model` | Domain entities: characters, stats, skills, items, monsters, status effects, battle records | XIE ZHIXIAN (character/class/skill side) |
| `rpg.battle` | Turn scheduling, damage calculation, monster AI, action commands, battle loop | HUANG RUI (battle/monster side) |
| `rpg.data` | Static game data: classes, skills, items, monsters, encounter templates, bosses | Both (shared tables) |
| `rpg.ui` | Console rendering and input parsing | HUANG RUI |
| `rpg.persistence` | Save/load of a session | XIE ZHIXIAN |
| `rpg.app` | Entry point, menus, campaign loop, self-test | Both (integration) |
| `rpg.util` | Seeded RNG and ASCII text helpers | Shared |

---

## 4. Functional Requirements

Priorities: **M** = must have, **S** = should have, **C** = could have.

| ID | Requirement | Priority | Implemented in |
| --- | --- | --- | --- |
| FR-01 | The game shall let the player start a new game or load a save file from a main menu. | M | `app.Game#start` |
| FR-02 | The game shall let the player choose one of four classes (Warrior, Mage, Archer, Rogue) and enter a name. | M | `app.Game#newGame`, `model.CharacterClass` |
| FR-03 | Each class shall have distinct base stats and per-level growth. | M | `model.CharacterClass#statsAtLevel` |
| FR-04 | The player shall have HP, MP, ATK, DEF, SPD, CRIT, level, EXP and gold, and be able to inspect them at any time in the camp. | M | `model.Player`, `ui.ConsoleView#detailedStatus` |
| FR-05 | Battles shall be turn-based; the order inside a round shall be decided by SPD. | M | `battle.TurnScheduler` |
| FR-06 | On the player's turn the game shall offer attack, skill, item, defend and flee. | M | `ui.BattleUi#chooseAction` |
| FR-07 | Attack and skill damage shall be computed by one shared formula with variance and critical hits. | M | `battle.DamageCalculator` |
| FR-08 | Skills shall cost MP, have an optional cooldown, and support single-target, all-enemies, self-heal, drain and status effects. | M | `model.Skill`, `battle.SkillAction` |
| FR-09 | Items shall be usable in battle and outside battle; equipment shall change the derived stats. | M | `model.Item`, `model.Player#equip` |
| FR-10 | Monsters shall have types with different AI (aggressive, defensive, support, random). | M | `battle.MonsterAi`, `model.AiType` |
| FR-11 | Winning a battle shall grant EXP, gold and a chance of item drops; enough EXP shall raise the level and refill vitals. | M | `app.Game#handleVictory`, `model.Player#gainExp` |
| FR-12 | Losing a battle shall be a setback, not a game over: half the gold is lost and the player is healed. | M | `app.Game#handleDefeat` |
| FR-13 | Each region shall require 4 victories before its boss appears; defeating the boss shall advance the region. | M | `app.Game#explore`, `app.Game#handleBossVictory` |
| FR-14 | The player shall be able to rest at an inn for gold to restore HP and MP. | S | `app.Game#restAtInn` |
| FR-15 | The game shall record every finished battle (region, monsters, rounds, EXP, gold, outcome) and show it as history. | S | `model.BattleRecord`, `ui.ConsoleView#history` |
| FR-16 | The game shall be able to save to and load from `savegame.txt`, preserving character, inventory, equipment, progress and history. | M | `persistence.SaveManager` |
| FR-17 | The game shall terminate cleanly when standard input is closed (piped input / Ctrl-D). | S | `ui.InputHandler#readLine` |
| FR-18 | The core rules shall be verifiable without keyboard input. | S | `app.SelfTest` |
| FR-19 | Monsters shall stand in a front or back row. While any front-row monster is alive, single-target actions shall not reach the back row; skills that hit all enemies shall hit every row. | M | `model.MonsterRow`, `battle.BattleContext#getTargetableMonsters` |
| FR-20 | Monsters with a healing behaviour shall heal allies by a fixed priority (emergency self-heal, group heal, front-row ally, any ally) and be limited by MP. | S | `model.HealingBehaviour`, `battle.MonsterAi` |
| FR-21 | A skill may strike its target several times in one cast; every hit rolls damage and criticals independently. | S | `model.Skill#getHits`, `battle.SkillAction` |
| FR-22 | A battle that reaches the round limit shall end in a stalemate, with no rewards and no defeat penalty. | S | `battle.BattleEngine#MAX_ROUNDS`, `app.Game` |

---

## 5. Use Cases

### 5.1 Actors

- **Player** — the human at the console.
- **Timer / system** — internal, no UI (turn scheduler, AI). Not an actor in the strict sense;
  shown for completeness as the engine that drives monster turns.

### 5.2 Use case diagram

Mermaid has no dedicated use-case notation, so the diagram is drawn as a graph with actors
on the outside and use cases in the middle; the `«include»` / `«extend»` relations are labelled
on the edges.

```mermaid
flowchart LR
    player((Player))

    subgraph Game["Turn-based RPG"]
        UC1([Start / load game])
        UC2([Choose class and name])
        UC3([Explore a region])
        UC4([Fight a battle])
        UC5([Use a skill])
        UC6([Use an item or equip])
        UC7([Defend])
        UC8([Flee])
        UC9([Gain EXP and level up])
        UC10([Rest at the inn])
        UC11([View status and history])
        UC12([Save game])
        UC13([Fight a region boss])
        UC14([Win the game])
    end

    player --> UC1
    player --> UC2
    player --> UC3
    player --> UC4
    player --> UC11
    player --> UC12
    UC3 --> UC4
    UC4 -.->|include| UC5
    UC4 -.->|include| UC6
    UC4 -.->|include| UC7
    UC4 -.->|include| UC8
    UC4 -.->|include| UC9
    UC3 -.->|extend when 4 wins| UC13
    UC13 -.->|extend| UC14
    player --> UC10
```

### 5.3 Use case descriptions

#### UC-04 Fight a battle

| Item | Description |
| --- | --- |
| Actor | Player |
| Precondition | A player exists and an encounter has been generated. |
| Trigger | The player chooses *Explore* at the camp. |
| Main flow | 1. The game prints the monsters and the player's vitals.<br/>2. The engine orders all combatants by SPD.<br/>3. On the player's turn the action menu is shown.<br/>4. The player picks attack and a target; damage is computed and logged.<br/>5. Monsters act using their AI.<br/>6. The round ends: statuses tick, cooldowns tick.<br/>7. The loop repeats until one side is gone or the player flees. |
| Alternative flows | 4a. The player picks a skill but has too little MP → the menu is shown again.<br/>4b. The player flees → the battle ends with `FLED`, no rewards. |
| Postcondition | On victory: EXP, gold and possible drops are applied and a `BattleRecord` is stored. On defeat: half the gold is lost and the player is healed. |

#### UC-09 Gain EXP and level up

| Item | Description |
| --- | --- |
| Actor | Player |
| Precondition | A battle ended in victory. |
| Main flow | 1. EXP is added to the player.<br/>2. While `exp >= expToNextLevel`, the level rises, stats are recomputed from `CharacterClass.statsAtLevel`, HP/MP are refilled and the leftover EXP is kept. |
| Postcondition | The player is stronger and the camp screen shows the new level. |

#### UC-12 Save game

| Item | Description |
| --- | --- |
| Actor | Player |
| Precondition | A game is in progress. |
| Main flow | 1. The player chooses *Save game*.<br/>2. `SaveManager.save` writes the key=value file.<br/>3. The game confirms the path. |
| Alternative flow | 1a. The file cannot be written → an error message is printed and the game continues. |

#### UC-01 Load game

| Item | Description |
| --- | --- |
| Actor | Player |
| Precondition | `savegame.txt` exists and has a supported version. |
| Main flow | 1. The player chooses *Load game*.<br/>2. The file is parsed, the `Player` is rebuilt from `CharacterClass` + saved values, items are re-created from `GameData`, equipment is re-equipped and vitals restored.<br/>3. The camp screen is shown with the saved region and win count. |
| Alternative flow | 2a. Missing/corrupt file → an error is printed and the main menu is shown again. |

---

## 6. Data Specification

### 6.1 Domain entities

| Entity | Key fields | Notes |
| --- | --- | --- |
| `CharacterClass` (enum) | `displayName`, base stats, per-level growth blocks | Drives `statsAtLevel(level)`; single source of class balance |
| `StatBlock` | `maxHp, maxMp, attack, defense, speed, critRate` | Value object; `copy()`, `add(StatBlock)` |
| `GameCharacter` (abstract) | `name, level, hp, mp, baseStats, statusEffects, defending` | Implements `Combatant`; `applyPercentage` handles buffs/debuffs |
| `Player` (extends `GameCharacter`) | `characterClass, exp, gold, inventory, weapon/armor/accessory, cooldowns` | Overrides `getAttack/getDefense/getSpeed/getCritRate/getMaxHp/getMaxMp` to add equipment |
| `Monster` (extends `GameCharacter`) | `id, expReward, goldReward, aiType, drops, row, healing` | `Drop(itemId, chancePercent, amount)`; `row` defaults to FRONT |
| `MonsterRow` (enum) | `FRONT, BACK` | A back-row monster is protected while any front-row monster lives |
| `HealingBehaviour` | `healSkill, groupHealSkill, allyThresholdPercent, selfThresholdPercent` | Returns a heal decision (skill + target) or null; attached to a monster, not a subclass |
| `Skill` | `id, name, description, owner, requiredLevel, mpCost, cooldownTurns, target, powerPercent, damageType, hits, healPercent, drainPercent, statusType/chance/turns/magnitude, selfStatusType/turns/magnitude` | Built with a fluent API (`withDamage`, `withHits`, `withHeal`, `withDrain`, `withStatus`, `withSelfStatus`) |
| `Item` | `id, name, description, type, price, healHp, healMp, curesPoison, atkBonus, defBonus, spdBonus, critBonus, maxHpBonus, maxMpBonus` | Consumable vs equipment in one type |
| `Inventory` | list of items, `CAPACITY = 20` | `add`, `remove`, `findById` |
| `StatusEffect` | `type, magnitude, remainingTurns` | `tick()` shortens and reports expiry; re-application refreshes duration |
| `BattleRecord` | `outcome, monsters, rounds, exp, gold` | `format()` for the UI, `encode()`/`decode()` for the save file |

### 6.2 Status effects

| Type | Kind | Effect in game |
| --- | --- | --- |
| `POISON` | periodic | 5% of max HP per turn at turn start |
| `REGEN` | periodic | heals a percentage of max HP per turn |
| `STUN` | control | the combatant loses its turn (once per application) |
| `ATTACK_UP` / `DEFENSE_UP` | buff | +magnitude % to ATK / DEF |
| `ATTACK_DOWN` / `DEFENSE_DOWN` | debuff | −magnitude % to ATK / DEF |

### 6.3 Balance data (current values)

| Class | HP | MP | ATK | DEF | SPD | CRIT |
| --- | --- | --- | --- | --- | --- | --- |
| Warrior | 165 | 30 | 19 | 13 | 8 | 5 % |
| Mage | 115 | 75 | 16 | 8 | 10 | 6 % |
| Archer | 135 | 40 | 17 | 9 | 13 | 15 % |
| Rogue | 125 | 35 | 16 | 8 | 15 | 22 % |

| Monster | Lv | HP | MP | ATK | DEF | SPD | CRIT | AI | EXP | Gold | Region |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Slime | 1 | 45 | 10 | 9 | 4 | 5 | 3 % | Aggressive | 25 | 10 | 1 |
| Goblin | 2 | 62 | 15 | 13 | 6 | 7 | 5 % | Aggressive | 38 | 14 | 1 |
| Wolf | 2 | 55 | 10 | 15 | 5 | 12 | 10 % | Random | 38 | 12 | 1 |
| Skeleton | 4 | 95 | 20 | 16 | 11 | 8 | 5 % | Defensive | 75 | 24 | 2, 3 |
| Cave Bat | 4 | 58 | 20 | 14 | 5 | 16 | 12 % | Random | 65 | 18 | 2 |
| Orc | 5 | 125 | 15 | 21 | 12 | 7 | 6 % | Aggressive | 95 | 30 | 2 |
| Orc Bulwark | 5 | 150 | 15 | 15 | 15 | 5 | 3 % | Defensive | 70 | 25 | 2 |
| Orc Ravager | 5 | 100 | 15 | 20 | 9 | 8 | 8 % | Aggressive | 60 | 22 | 2 |
| Orc Warcaster | 6 | 85 | 55 | 16 | 7 | 9 | 6 % | Support (healer) | 75 | 28 | 2 |
| Goblin Warrior | 3 | 70 | 10 | 12 | 6 | 11 | 8 % | Aggressive | 30 | 10 | 2 |
| Goblin Mage | 3 | 55 | 40 | 11 | 4 | 12 | 7 % | Random | 35 | 12 | 2 |
| Goblin Priest | 4 | 65 | 45 | 9 | 5 | 10 | 5 % | Support (healer) | 40 | 14 | 2 |
| Dark Mage | 7 | 105 | 60 | 14 | 10 | 11 | 8 % | Support | 150 | 45 | 3 |
| Stone Golem | 7 | 210 | 10 | 23 | 22 | 5 | 3 % | Defensive | 165 | 48 | 3 |
| Goblin Chief (boss) | 3 | 150 | 20 | 16 | 9 | 8 | 6 % | Aggressive | 120 | 50 | 1 |
| Skeleton King (boss) | 6 | 240 | 40 | 23 | 15 | 9 | 6 % | Defensive | 260 | 90 | 2 |
| Ancient Dragon (boss) | 10 | 420 | 100 | 33 | 21 | 12 | 10 % | Aggressive | 600 | 200 | 3 |

Encounter size: 1–2 monsters in region 1, 1–4 from region 2 on. Encounters are drawn from
weighted templates by `EncounterGenerator`:

- a template describes a whole group, so synergy groups such as orc + goblin stay intact;
- each template has a weight; heavier templates are more common;
- a template never appears twice in a row;
- a template can require a minimum number of victories in the region, which unlocks the
  harder groups as the player progresses.

| Region | Templates (`×N` = N copies; win count = minimum victories) |
| --- | --- |
| 1 | Slime ×2; Slime ×3 (1 win); Goblin; Goblin ×2; Wolf ×2; Slime + Wolf; Goblin + Slime |
| 2 | Skeleton ×2; Cave Bat ×2; Cave Bat ×3 (1 win); Orc; Orc Ravager + Orc Bulwark; Skeleton + Cave Bat; Goblin Warrior ×2 + Goblin Mage; Orc Ravager + Goblin Priest; Orc Bulwark + Goblin Warrior + Goblin Mage (1 win); Orc Bulwark + Orc Ravager + Orc Warcaster + Goblin Priest (2 wins) |
| 3 | Stone Golem; Stone Golem ×2 (1 win); Dark Mage; Dark Mage + Skeleton; Skeleton ×2; Skeleton ×3 (1 win); Stone Golem + Skeleton; Stone Golem + Dark Mage (2 wins) |

Monster names get an ` A` / ` B` suffix when a group contains more than one monster.

**Rows.** Orcs always stand in the front row. When an encounter contains at least one orc,
every goblin moves to the back row; in a goblin-only encounter goblins count as the front
row. While any front-row monster is alive, single-target attacks and skills can only choose
front-row monsters; `ALL_ENEMIES` skills ignore rows. The back row becomes targetable as
soon as the front row is empty.

**Healing.** Orc Warcaster and Goblin Priest own a `HealingBehaviour`. It decides, in order:
emergency self-heal below 30 % HP, group heal when at least two allies are wounded, the most
wounded front-row (orc) ally, any wounded ally, then topping itself up below 55 %. Every heal
costs MP, so a healer runs dry after a few casts.

Drops (chance, amount): Slime `potion` 40 %, Goblin `potion` 45 %, Wolf `potion` 30 %,
Skeleton `antidote` 30 %, Cave Bat `hi_potion` 25 %, Orc — , Orc Bulwark `steel_armor` 12 %
+ `potion` ×2, Orc Ravager `iron_sword` 15 % + `potion` 50 %, Orc Warcaster `mana_ring` 8 %
+ `ether` 35 %, Goblin Warrior `potion` 50 %, Goblin Mage `ether` 30 %, Goblin Priest
`antidote` 25 % + `potion` 40 %, Dark Mage —, Stone Golem `steel_armor` 15 %, Goblin Chief
`iron_sword` 40 % + `potion` ×2, Skeleton King `flame_blade` 30 % + `hi_potion` ×2,
Ancient Dragon `dragon_scale` 100 % + `hi_potion` ×2.

EXP curve: `expToNextLevel(level) = 60 + (level − 1) × 55`.

### 6.4 Items

| Item | Type | Price | Effect |
| --- | --- | --- | --- |
| Potion | Consumable | 20 | +60 HP |
| Hi-Potion | Consumable | 50 | +150 HP |
| Ether | Consumable | 30 | +40 MP |
| Antidote | Consumable | 15 | cures poison |
| Iron Sword | Weapon | 80 | ATK +6 |
| Flame Blade | Weapon | 180 | ATK +12, CRIT +5 % |
| Steel Armor | Armor | 80 | DEF +5 |
| Dragon Scale Mail | Armor | 200 | DEF +9, max HP +30 |
| Swift Boots | Accessory | 60 | SPD +3 |
| Mana Ring | Accessory | 120 | max MP +25 |

The price column is the balancing value used by the shop-less economy: the player starts with
3 Potions, 1 Ether and 1 Antidote, and every other item comes from a monster or boss drop.


### 6.5 Save file format

Plain UTF-8 text, one `key=value` per line, `version=1` on the first line:

```
version=1
name=Rin
class=WARRIOR
level=3
exp=40
hp=150
mp=20
gold=95
stage=2
victories=1
weapon=iron_sword
armor=
accessory=
item=potion
item=potion
history=VICTORY|Slime A, Goblin B|7|63|24
```

Items and history repeat their key once per entry. A history value is
`BattleRecord.encode()`: `outcome|monster names|rounds|exp|gold` (`|` separates the fields,
`, ` separates the monster names). An empty equipment key means "nothing equipped".

---

## 7. Core Interface Specification

This section is the part the grading rubric calls *API design / implementation validity*.
For every interface it states the contract, why it exists and what would break without it.

### 7.1 `rpg.model.Combatant`

```java
public interface Combatant {
    String getName();
    int getLevel();
    StatBlock getBaseStats();
    int getHp();      int getMaxHp();
    int getMp();      int getMaxMp();
    int getAttack();  int getDefense();
    int getSpeed();   int getCritRate();
    boolean isAlive();
    boolean isDefending();
    void setDefending(boolean defending);
    void takeDamage(int amount);
    void heal(int amount);
    boolean consumeMp(int amount);
    void restoreMp(int amount);
    void addStatus(StatusEffect effect);
    boolean hasStatus(StatusType type);
    boolean removeStatus(StatusType type);
    List<StatusEffect> getStatusEffects();
    List<StatusEffect> tickStatuses();
    void clearStatuses();
    List<Skill> getSkills();
}
```

**Why:** the engine, the damage calculator and the UI must treat the player and monsters the
same way. Without this interface every battle method would need `if (actor instanceof Player)`
branches, and the damage formula would have to be duplicated for monsters.

**Contract notes.** `takeDamage` clamps HP at 0 and never revives; `heal` clamps at `maxHp`;
`consumeMp` returns `false` and changes nothing when MP is insufficient (so a failed skill costs
nothing); `tickStatuses` returns *only the effects that expired* so the engine can log them.

### 7.2 `rpg.battle.BattleAction`

```java
public interface BattleAction {
    ActionType getType();                 // ATTACK, SKILL, ITEM, DEFEND, FLEE
    String getLabel();                    // human readable label for UI / log
    ActionResult execute(BattleContext context, Combatant actor);
}
```

**Why:** the Command pattern. `BattleEngine` contains no `switch` over action kinds: it obtains
an action, calls `execute`, and appends the returned messages to the battle log. Adding a new
command (for example *Guard Ally*) means adding one class; the engine, the scheduler and the
tests stay untouched. This is the Open/Closed Principle applied to the battle loop.

### 7.3 `rpg.battle.PlayerActionProvider`

```java
public interface PlayerActionProvider {
    BattleAction chooseAction(Player player, BattleContext context);
}
```

**Why:** decouples "who decides the player's move" from "how the battle runs". The interactive
game passes `BattleUi`; `SelfTest` passes an `AutoPlayer`; both drive the exact same engine.
This is the seam that makes headless testing of the full battle loop possible.

### 7.4 `rpg.battle.BattleContext`

State shared by the engine, the actions and the UI during one battle:

```java
Player getPlayer();
List<Monster> getMonsters();
List<Combatant> getAllCombatants();     // player first, then monsters
List<Monster> getLivingMonsters();
List<Combatant> getLivingCombatants();
Monster firstLivingMonster();
List<Monster> getMonstersInOrder();          // front row first, then back row
List<Monster> getLivingMonstersInOrder();
boolean hasLivingFrontRow();
boolean isProtected(Monster monster);        // back row + front row still alive
List<Monster> getTargetableMonsters();       // single-target filter for the UI
Monster firstTargetableMonster();
List<Combatant> opponentsOf(Combatant actor); // the other side, for area skills
List<Combatant> alliesOf(Combatant actor);    // the actor's own side, for group heals
Combatant firstOpponentOf(Combatant actor);
Rng getRng();
int getRound();  void setRound(int round);
boolean isFled(); void setFled(boolean fled);
void log(String line);
List<String> getLog();
boolean isOver();
```

**Why:** it is the *data-passing mechanism* between the three subsystems. UI reads from it to
render; actions mutate it through `Combatant` methods; the engine reads it to decide the next
step. It is deliberately a plain object with no behaviour of its own, so it can be constructed
directly in tests (`new BattleContext(player, monsters, new Rng(seed))`).

### 7.5 `rpg.battle.DamageCalculator`

```java
static DamageResult compute(Combatant attacker, Combatant defender,
                            int powerPercent, DamageType type, Rng rng);
static DamageResult basicAttack(Combatant attacker, Combatant defender, Rng rng);
```

Formula (all integer arithmetic after the multiplications):

```
raw   = attack × power / 100 − defense × (0.50 | 0.25 | 0.00)   // physical | magic | true
raw   = raw × (0.90 … 1.10)                                     // variance
raw   = raw × 1.75                                              // when a critical hit occurs
raw   = raw / 2                                                 // when the defender defends
damage = max(1, raw)
```

**Why one central place:** the same numbers must apply to player attacks, monster attacks,
skills and poison, otherwise balance cannot be reasoned about or tested. `DamageResult` carries
the amount and the `critical` flag so the UI can print "(critical hit!)" without recomputing.

### 7.6 Other small contracts

| Type | Contract |
| --- | --- |
| `TurnScheduler.order(List<Combatant>)` | Returns a new list sorted by SPD descending; ties keep the given order (the player list is built player-first, so ties favour the player). |
| `ActionResult` | Immutable list of log messages plus `isBattleEnding()` (set by flee). |
| `SaveManager.save/load` | Versioned key=value file; `load` throws `IOException` for missing/corrupt data so the caller can show a message instead of crashing. A hand-edited file is clamped: the stage stays inside the map, victories inside one region, and HP/MP/gold inside their legal ranges. |
| `Rng` | Single seeded random source; every randomness in the game comes from it, so a seed reproduces a battle. |
| `GameCharacter` name | Trimmed, empty becomes `Hero`, and capped at `MAX_NAME_LENGTH` (16) so a long name cannot break the 64-column status table. |
| `MonsterRow` | `FRONT` / `BACK`. A back-row monster is targetable only when the front row has no living monster. Turn order ignores rows; they only filter single-target selection. |
| `HealingBehaviour.decide(Monster, List<Monster>)` | Returns the heal skill and target (null target for group heals), or null when no heal is needed or affordable. Priority: self below 30 %, group heal with two or more wounded, most wounded orc, most wounded ally, self below 55 %. |
| `EncounterGenerator.next(int stage, int victories)` | Weighted template pick; skips the previous template while alternatives exist; templates below their victory threshold stay locked; assigns rows through `GameData.applyRows`. |
| `Skill#getHits` | Number of strikes per cast (default 1). Each hit calls `DamageCalculator` separately, so variance and criticals roll per hit; drain uses the summed damage. |
| `BattleEngine.MAX_ROUNDS` / `BattleOutcome.STALEMATE` | A battle stops after 200 rounds and returns `STALEMATE`; the game records it like a withdrawal, with no rewards and no defeat penalty. |

---

## 8. Class Design

### 8.1 Domain model

```mermaid
classDiagram
    class Combatant {
        <<interface>>
        +getName() String
        +getHp() int
        +getMaxHp() int
        +takeDamage(int) void
        +heal(int) void
        +consumeMp(int) boolean
        +addStatus(StatusEffect) void
        +tickStatuses() List~StatusEffect~
        +getSkills() List~Skill~
    }

    class GameCharacter {
        <<abstract>>
        #String name
        #int level
        #int hp
        #int mp
        #StatBlock baseStats
        +applyPercentage(StatusType,StatusType,int) int
    }

    class Player {
        -CharacterClass characterClass
        -int exp
        -int gold
        -Inventory inventory
        +gainExp(int) List~String~
        +getExpToNextLevel() int
        +equip(Item) boolean
        +useItem(Item) String
        +restoreVitals(int,int) void
        +tickCooldowns() void
    }

    class Monster {
        -String id
        -int expReward
        -int goldReward
        -AiType aiType
        -MonsterRow row
        -HealingBehaviour healing
        +addDrop(String,int,int) void
        +isOrc() boolean
    }

    class MonsterRow {
        <<enumeration>>
        FRONT
        BACK
    }

    class HealingBehaviour {
        +decide(Monster,List~Monster~) Decision
    }

    class CharacterClass {
        <<enumeration>>
        WARRIOR
        MAGE
        ARCHER
        ROGUE
        +statsAtLevel(int) StatBlock
    }

    class StatBlock {
        +int maxHp
        +int maxMp
        +int attack
        +int defense
        +int speed
        +int critRate
        +copy() StatBlock
        +add(StatBlock) StatBlock
    }

    class Skill {
        +String id
        +int mpCost
        +int cooldownTurns
        +int hits
        +SkillTarget target
        +withDamage(int,DamageType) Skill
        +withHits(int) Skill
        +withHeal(int) Skill
        +withDrain(int) Skill
        +withStatus(StatusType,int,int,int) Skill
        +withSelfStatus(StatusType,int,int) Skill
    }

    class Item {
        +String id
        +ItemType type
        +int price
        +describe() String
    }

    class Inventory {
        +int CAPACITY
        +add(Item) boolean
        +remove(Item) boolean
        +findById(String) Item
    }

    class StatusEffect {
        +StatusType type
        +int magnitude
        +int remainingTurns
        +tick() boolean
    }

    class BattleRecord {
        +String outcome
        +int rounds
        +format() String
        +encode() String
    }

    Combatant <|.. GameCharacter
    GameCharacter <|-- Player
    GameCharacter <|-- Monster
    Player --> CharacterClass
    Player --> Inventory
    Inventory o-- Item
    GameCharacter o-- StatBlock
    GameCharacter o-- StatusEffect
    Monster --> AiType
    Monster --> MonsterRow
    Monster --> HealingBehaviour
    HealingBehaviour --> Skill
```

### 8.2 Battle subsystem

```mermaid
classDiagram
    class BattleEngine {
        +int MAX_ROUNDS = 200
        -BattleContext context
        -PlayerActionProvider playerActions
        -MonsterAi monsterAi
        +run() BattleOutcome
    }

    class BattleContext {
        +getPlayer() Player
        +getLivingMonsters() List~Monster~
        +getMonstersInOrder() List~Monster~
        +getTargetableMonsters() List~Monster~
        +isProtected(Monster) boolean
        +getAllCombatants() List~Combatant~
        +log(String) void
        +isOver() boolean
    }

    class BattleAction {
        <<interface>>
        +getType() ActionType
        +getLabel() String
        +execute(BattleContext, Combatant) ActionResult
    }

    class AttackAction
    class SkillAction
    class ItemAction
    class DefendAction
    class FleeAction

    class PlayerActionProvider {
        <<interface>>
        +chooseAction(Player, BattleContext) BattleAction
    }

    class MonsterAi {
        +decide(Monster, BattleContext) BattleAction
    }

    class TurnScheduler {
        +order(List~Combatant~) List~Combatant~
    }

    class DamageCalculator {
        +compute(Combatant, Combatant, int, DamageType, Rng) DamageResult
    }

    BattleAction <|.. AttackAction
    BattleAction <|.. SkillAction
    BattleAction <|.. ItemAction
    BattleAction <|.. DefendAction
    BattleAction <|.. FleeAction
    BattleEngine --> BattleContext
    BattleEngine --> PlayerActionProvider
    BattleEngine --> MonsterAi
    BattleEngine --> TurnScheduler
    AttackAction --> DamageCalculator
    SkillAction --> DamageCalculator
    MonsterAi --> BattleAction
    PlayerActionProvider <|.. BattleUi
```

### 8.3 Application and UI

```mermaid
classDiagram
    class Main {
        +main(String[]) void
    }
    class Game {
        -Player player
        -int stage
        -int victoriesInStage
        -List~BattleRecord~ history
        +start() void
        -campLoop() void
        -explore() boolean
    }
    class ConsoleView {
        +banner() void
        +playerStatus(Player,int) void
        +battleState(BattleContext) void
        +battleLog(List~String~,int) void
    }
    class InputHandler {
        +readLine(String) String
        +readInt(String,int,int) Integer
    }
    class BattleUi {
        +chooseAction(Player, BattleContext) BattleAction
    }
    class SaveManager {
        +save(Path, Player, int, int, List~BattleRecord~) void
        +load(Path) GameState
    }
    class GameData {
        +randomEncounter(int, Rng) List~Monster~
        +boss(int) Monster
        +item(String) Item
        +skillsForClass(CharacterClass) List~Skill~
    }

    Main --> Game
    Game --> ConsoleView
    Game --> InputHandler
    Game --> BattleUi
    Game --> SaveManager
    Game --> GameData
    BattleUi --> ConsoleView
    BattleUi --> InputHandler
    BattleUi ..|> PlayerActionProvider
```

---

## 9. Interaction (Sequence) Design

### 9.1 One battle round

```mermaid
sequenceDiagram
    participant G as Game
    participant E as BattleEngine
    participant S as TurnScheduler
    participant U as BattleUi
    participant C as BattleContext
    participant A as BattleAction

    G->>E: run()
    loop until isOver()
        E->>C: setRound(round + 1)
        E->>S: order(allCombatants())
        S-->>E: ordered list
        loop each living combatant
            E->>C: applyPeriodicEffects(actor)
            alt actor is the player
                E->>U: chooseAction(player, context)
                U->>C: getMonstersInOrder / getTargetableMonsters / getLog
                U-->>E: BattleAction
            else actor is a monster
                E->>E: MonsterAi.decide(monster, context)
            end
            E->>A: execute(context, actor)
            A-->>E: ActionResult(messages)
            E->>C: log(messages)
            E->>E: checkFinished()
        end
        E->>C: tickStatuses(), tickCooldowns()
    end
    E-->>G: BattleOutcome
```

`SkillAction` resolves targets relative to the caster: `ALL_ENEMIES` hits the opposing side
and `ALL_ALLIES` the caster's own side, so a monster's area skill cannot hit its allies.
When `hits > 1`, the damage roll (variance and critical) is repeated once per hit and the
log reports the number of strikes.

### 9.2 Victory and level-up

```mermaid
sequenceDiagram
    participant E as BattleEngine
    participant G as Game
    participant P as Player
    participant V as ConsoleView

    E-->>G: VICTORY
    G->>P: gainExp(rewardExp)
    P-->>G: level-up messages
    G->>P: addGold(rewardGold)
    G->>P: addDrop(item) for each successful drop
    G->>G: victoriesInStage++
    G->>G: history.add(new BattleRecord(...))
    G->>V: playerStatus(player, stage)
```

### 9.3 Save and load

```mermaid
sequenceDiagram
    participant G as Game
    participant S as SaveManager
    participant F as savegame.txt
    participant P as Player

    G->>S: save(path, player, stage, victories, history)
    S->>F: version / name / class / stats / items / history
    Note over F: key=value, UTF-8

    G->>S: load(path)
    S->>F: read all keys
    S->>P: new Player(name, class, level, exp, gold)
    S->>P: restoreVitals(hp, mp)
    S->>P: inventory.add(GameData.item(id))
    S->>P: equip(weapon / armor / accessory)
    S-->>G: GameState(player, stage, victories, history)
```

---

## 10. Non-Functional Requirements

| ID | Requirement | How it is met |
| --- | --- | --- |
| NFR-01 | Runs on any JDK 17+ without dependencies | `build.ps1` / `build.sh` call `javac` only |
| NFR-02 | Console output is readable in an 80-column terminal | All lines are padded to 64 characters (`ConsoleView.WIDTH`) |
| NFR-03 | ASCII only, no ANSI colours | Bar charts use `#`/`-`, headings use `=` |
| NFR-04 | Rules are testable without a keyboard | `rpg.app.SelfTest`, 25 headless checks |
| NFR-05 | A battle always terminates | 150 seeded battles verified to end in < 300 rounds |
| NFR-06 | No crash on closed input | `InputHandler` returns `null` at EOF and every menu handles it |
| NFR-07 | Deterministic when seeded | All randomness goes through `Rng` |
| NFR-08 | Understandable by a new reader | One responsibility per package, javadoc on every public type |

---

## 11. Traceability

| Requirement | Primary classes | Verified by |
| --- | --- | --- |
| FR-02, FR-03 | `CharacterClass`, `Game#createPlayer` | self-test "stats grow on level up", manual play |
| FR-05 | `TurnScheduler` | 150 seeded battles |
| FR-06 | `BattleUi`, `PlayerActionProvider` | manual play, `AutoPlayer` |
| FR-07 | `DamageCalculator` | self-test "damage bounds", "defending halves damage" |
| FR-08 | `Skill`, `SkillAction` | self-test "skill command reports SKILL", manual play |
| FR-10 | `MonsterAi` | 150 seeded battles (all AI types appear) |
| FR-11 | `Player#gainExp` | self-test level-up checks |
| FR-15, FR-16 | `BattleRecord`, `SaveManager` | self-test save/load round trip |
| FR-17 | `InputHandler` | piped-input runs used for screenshots |
| FR-19 | `MonsterRow`, `BattleContext#getTargetableMonsters` | self-tests "only the front row is targetable", "area skills hit the protected back row" |
| FR-20 | `HealingBehaviour`, `MonsterAi` | self-tests "healer treats the front-row orc first", "support AI casts the heal from its behaviour" |
| FR-21 | `Skill#getHits`, `SkillAction` | self-test "multi-hit skills strike three times" |
| FR-22 | `BattleEngine#MAX_ROUNDS` | self-test "battles end in a stalemate at the round limit" |

---

## 12. Build, Run and Test

```bash
# Windows PowerShell
./build.ps1
java -cp out rpg.app.Main

# Linux / macOS
./build.sh
java -cp out rpg.app.Main

# headless verification (no keyboard needed)
java -cp out rpg.app.SelfTest
```

`SelfTest` prints one `PASS`/`FAIL` line per check and exits with code 1 when anything fails,
so it can be used in CI or by the grader.

---

## 13. Work Split

| Area | XIE ZHIXIAN | HUANG RUI |
| --- | --- | --- |
| Character / class model | ✔ `GameCharacter`, `Player`, `CharacterClass`, `StatBlock` | review |
| Skill system | ✔ `Skill`, `SkillAction`, class skills | review |
| EXP / level-up | ✔ `Player#gainExp` | review |
| Monster model | review | ✔ `Monster`, `GameData` monster table |
| Battle engine | review | ✔ `BattleEngine`, `TurnScheduler`, `DamageCalculator`, `MonsterAi` |
| Items / inventory | review | ✔ `Item`, `Inventory`, `ItemAction` |
| Console UI | — | ✔ `ConsoleView`, `InputHandler`, `BattleUi` |
| Persistence | ✔ `SaveManager` | review |
| Integration and tests | ✔ `SelfTest` | ✔ manual play-throughs |
| Documentation | ✔ SRS, README | ✔ proposal, slides |

Interface agreement: the two sides only depend on `Combatant`, `BattleAction`,
`PlayerActionProvider` and `BattleContext` (section 7). Those four types were frozen before
implementation started, which is why the model work and the battle work could proceed in
parallel without merge conflicts.
