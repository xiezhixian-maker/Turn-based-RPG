# Turn-based RPG

A turn-based role-playing game that runs entirely in the terminal, written in plain Java with no
third-party dependencies. Pick a class, fight your way through three regions, level up, collect
loot and beat the boss waiting at the end of each region.

Software Engineering final team project (2022, team of two).

![Title menu](screenshots/01-title-menu.png)

## Features

- **Four playable classes** — Warrior, Mage, Archer and Rogue, each with its own base stats,
  stat growth per level and a private skill set.
- **Character status** — HP, MP, ATK, DEF, SPD, CRIT, gold, EXP and level, with equipment
  bonuses folded into the effective stats.
- **Turn-based combat** — turn order comes from SPD, and each turn offers Attack, Skill, Item,
  Defend or Flee. Damage has a ±10 % variance, 1.75× critical hits and halved damage while
  defending; multi-hit skills roll every strike separately.
- **Skill system** — 17 class skills plus monster skills, each with an MP cost, a level
  requirement, a cooldown and optional side effects (multi-target damage, healing, drain,
  poison, buffs and debuffs).
- **Monster system** — 14 regular monsters and 3 bosses with four AI profiles (aggressive,
  defensive, support, random), staged encounters and drop tables.
- **Items and inventory** — consumables, weapons, armor and accessories, a 20-slot inventory,
  and an equipment menu that recomputes derived stats.
- **Progression** — an EXP curve, automatic level-ups, three regions of four encounters each,
  a boss per region, and a full heal in exchange for gold at the inn.
- **Monster families** — an orc front line and a goblin retinue, with row
  protection and monsters that heal their allies.
- **Persistence and history** — save and load the whole run to `savegame.txt`, and review the
  last battles on the character sheet.

## Screenshots

| Class selection | Camp menu |
| --- | --- |
| ![Class selection](screenshots/02-class-selection.png) | ![Camp](screenshots/03-camp.png) |

| Battle | Victory and level up |
| --- | --- |
| ![Battle](screenshots/04-battle.png) | ![Victory](screenshots/05-victory.png) |

| Character sheet | Inventory |
| --- | --- |
| ![Character sheet](screenshots/06-character-sheet.png) | ![Inventory](screenshots/07-inventory.png) |

![How to play](screenshots/08-how-to-play.png)

| Orc warband with a protected back row | Goblin Priest healing the front row |
| --- | --- |
| ![Orc warband](screenshots/09-orc-warband.png) | ![Goblin Priest healing](screenshots/10-goblin-priest-heal.png) |

| Rogue's two-hit Dagger Flurry | Goblin Priest's group heal |
| --- | --- |
| ![Dagger Flurry](screenshots/11-dagger-flurry.png) | ![Field Prayer](screenshots/12-field-prayer.png) |

## Requirements

- JDK 17 or newer (`javac` and `java` on the `PATH`).

## Build and run

```bash
# macOS / Linux
./build.sh
java -cp out rpg.app.Main
```

```powershell
# Windows PowerShell
.\build.ps1
java -cp out rpg.app.Main
```

The build scripts compile every file under `src/` into `out/` and need no external libraries.

Run the headless self-tests (damage model, status effects, level-ups, 150 random battles,
save/load round trip):

```bash
java -cp out rpg.app.SelfTest
```

## How to play

The main menu offers New game, Load game, How to play and Quit. A new game asks for a class and
a name. In the camp you can explore, inspect your character, manage the inventory, rest at the
inn (10 gold × level), save, or return to the title screen.

Battle commands:

| Key | Command | Notes |
| --- | --- | --- |
| 1 | Attack | A normal physical strike. |
| 2 | Skill | Costs MP; may strike one or several times, hit all enemies, heal, drain or inflict a status. |
| 3 | Item | Use a potion, ether or antidote from the inventory. |
| 4 | Defend | Halves incoming damage until your next turn. |
| 5 | Flee | 60 % base chance, improved by your SPD, capped at 90 %. |

Orcs and goblins use battle rows: orcs stand in front and protect the goblins behind them,
so break the front row — or use a skill that hits all enemies — before going after a healer.
Some skills strike several times, and each strike rolls its own damage and critical.

Every region ends with a boss after four victories. Defeat costs half of your gold, but your
character survives and is healed — the run only ends when you clear the third boss. A battle
that somehow runs 200 rounds ends in a stalemate: you withdraw to camp with no rewards.

## Monsters

Monsters belong to two families. Orcs form the front line; goblins follow them as a retinue.

| Family | Monster | Role |
| --- | --- | --- |
| Orc | Orc Bulwark | Front-row tank: high HP and DEF, Iron Guard, Shield Slam |
| Orc | Orc Ravager | Front-row damage: Blood Frenzy, Reckless Cleave |
| Orc | Orc Warcaster | Hybrid caster: Flame Bolt, Hex of Weakness, heals allies |
| Goblin | Goblin Warrior | Fast melee, Cheap Shot stun |
| Goblin | Goblin Mage | Magic damage and poison |
| Goblin | Goblin Priest | Heals allies, Warding Chant, Field Prayer |

Goblins only appear alongside orcs in the second region, where hand-built warbands
replace part of the random encounters.

Encounters are drawn from weighted groups. The same group never appears twice in a row,
and the larger groups unlock after a few victories in the region.

### Rows and protection

Every monster stands in the front row or the back row. Orcs always stand in the front.
Goblins drop to the back row whenever an encounter contains at least one orc. While
any front-row monster is alive:

- single-target attacks and skills can only choose front-row monsters;
- skills that hit all enemies ignore rows and strike every monster;
- the back row becomes targetable as soon as the front row is empty.

This makes "kill the healer first" a real decision: a Goblin Priest hides behind orcs
and keeps them alive, so break the front row or use an area skill.

### Healing monsters

Some monsters heal their allies. A healer follows a fixed priority:

1. emergency self-heal below 30% HP;
2. group heal when at least two allies are wounded;
3. the most wounded front-row (orc) ally;
4. any other wounded ally;
5. top itself up.

Every heal costs MP, so a healer eventually runs dry. Its behaviour lives in a
`HealingBehaviour` object attached to the monster, not in a monster subclass.

## Project structure

```
Turn-based-RPG/
├── build.ps1                 Windows build script
├── build.sh                  macOS / Linux build script
├── docs/
│   ├── Balance.md            Balance sheet: classes, skills, monsters, formulas
│   ├── Project_Work_Agreement.md   How the two members split the work
│   ├── Proposal.md           Project proposal (scope, team, schedule)
│   └── SRS.md                Software requirements specification
├── screenshots/              Captured gameplay screenshots
└── src/rpg/
    ├── app/                  Entry point, game loop, self-tests
    ├── battle/               Turn scheduling, actions, damage, AI, battle engine
    ├── data/                 Static content: classes, skills, items, monsters, stages
    ├── model/                Domain model: characters, stats, skills, items, records
    ├── persistence/          Save and load
    ├── ui/                   Console rendering and input handling
    └── util/                 Random helper and text formatting
```

## Design overview

The code is split along the two developers' ownership boundaries; `docs/SRS.md` documents every
interface, use case and UML diagram in detail.

- `model` holds the pure domain objects. `Combatant` is the small interface that battle code
  needs, so `Player` and `Monster` stay independent of the UI.
- `battle` is a small framework rather than a single method: `BattleAction` implementations
  encapsulate one turn's worth of behaviour, `DamageCalculator` owns the damage formula, and
  `BattleEngine` only drives the round loop and the win condition.
- `data` is the single source of truth for balancing numbers; nothing else hard-codes stats.
- `ui` renders text and turns keystrokes into `PlayerActionProvider` decisions, which keeps the
  engine testable without a console.
- `persistence` writes a flat `key=value` file so a save can be inspected and diffed by hand.

Damage model, status effects, the full skill table and the traceability matrix between
requirements and code are in [`docs/SRS.md`](docs/SRS.md).

## Team

| Name | Student ID | GitHub | Responsibility |
| --- | --- | --- | --- |
| XIEZHIXIAN | 2022245113 | [@xiezhixian-maker](https://github.com/xiezhixian-maker) | Character and skill system: `GameCharacter`, player classes, stats, skills, EXP and level-ups |
| HUANGRUI | 2022245059 | [@gwhuangrui-cmd](https://github.com/gwhuangrui-cmd) | Monster and battle system: `Monster`, monster types, turn order, damage calculation, items and inventory |

Shared work: interfaces, integration, testing, documentation and the final presentation.

## Documentation

- [Project proposal](docs/Proposal.md) — topic, feature list, division of work and schedule.
- [Software requirements specification](docs/SRS.md) — requirements, use cases, architecture,
  data specification, core interfaces, UML diagrams, test plan and traceability matrix.
- [Balance sheet](docs/Balance.md) — class stats, the skill table, monster families, damage
  and status formulas, encounter pools and the save format.
- [Work agreement](docs/Project_Work_Agreement.md) — module ownership and the integration contract.
