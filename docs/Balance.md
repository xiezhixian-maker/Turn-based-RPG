# Balance and Design Decisions (v2 — four-hero party)

Working design sheet for the rewritten game. Every number here is meant to be edited freely;
`docs/SRS.md` will be regenerated from this sheet in phase 8. The single-hero implementation is
the code currently on `main`; this sheet describes the planned four-hero rewrite.

## 1. Decisions taken

| Topic | Decision |
| --- | --- |
| Party | Four fixed characters: Warrior, Mage, Archer, Paladin. No class selection at start. |
| Battle commands | Attack, Skill, Item, Defend. **No Flee.** |
| Equipment | Removed. Only six consumable items. |
| Source layout | Spec layout: `src/Main.java`, `src/GameManager.java` plus `character/`, `monster/`, `battle/`, `dungeon/`, `shop/`, `item/`, `save/`. One extra package `ui/` holds console I/O only. |
| Save | Single slot, written only at a Rest Point, plain text `key=value`, atomic replace via temp file. |
| Cooldowns | None. Skills are limited by MP cost and level requirement only. |
| Death | Party wipe ends the run immediately; Continue reloads the last Rest Point save. |
| Language | All UI text is ASCII English (console encoding safety). |
| Monster rows | Orcs stand in the front row. Goblins stand behind every orc; back-row monsters cannot be chosen by single-target actions while a front-row monster lives, but all-enemy skills hit every row. |
| Caster / healer monsters | The orc warband adds a hybrid caster and two healers. Healing uses a `HealingBehaviour` component, not a monster subclass. |

## 2. Characters

Base stats at level 1, with per-level growth. CRIT is fixed per class.

| Character | HP | MP | ATK | DEF | SPD | CRIT | Growth per level (HP/MP/ATK/DEF/SPD) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Warrior | 180 | 30 | 22 | 14 | 8 | 5 % | +22 / +3 / +3 / +2 / +1 |
| Mage | 110 | 90 | 16 | 7 | 9 | 5 % | +12 / +9 / +2 / +1 / +1 |
| Archer | 130 | 40 | 19 | 9 | 14 | 15 % | +15 / +4 / +3 / +1 / +2 |
| Paladin | 160 | 60 | 17 | 12 | 7 | 5 % | +20 / +7 / +2 / +2 / +1 |

Resulting level 10 stats:

| Character | HP | MP | ATK | DEF | SPD |
| --- | --- | --- | --- | --- | --- |
| Warrior | 378 | 57 | 49 | 32 | 17 |
| Mage | 218 | 171 | 34 | 16 | 18 |
| Archer | 265 | 76 | 46 | 18 | 32 |
| Paladin | 340 | 123 | 35 | 30 | 16 |

## 3. Skills

| Class | Skill | MP | Level | Target | Effect |
| --- | --- | --- | --- | --- | --- |
| Warrior | Power Slash | 6 | 1 | one enemy | 150 % physical |
| Warrior | Shield Guard | 8 | 1 | self | DEF +60 % for 3 turns |
| Warrior | Whirlwind | 14 | 4 | all enemies | 90 % physical |
| Mage | Fireball | 8 | 1 | one enemy | 170 % magic |
| Mage | Ice Spear | 10 | 1 | one enemy | 150 % magic, SPD −30 % for 2 turns |
| Mage | Thunder | 18 | 5 | all enemies | 120 % magic |
| Archer | Double Shot | 8 | 1 | one enemy | two hits of 80 % physical |
| Archer | Precise Shot | 12 | 1 | one enemy | 130 % physical, +25 % crit for that hit |
| Archer | Arrow Rain | 16 | 5 | all enemies | 100 % physical |
| Paladin | Holy Strike | 7 | 1 | one enemy | 130 % magic |
| Paladin | Holy Heal | 12 | 1 | one ally | heals 40 % of the target's max HP |
| Paladin | Divine Shield | 16 | 4 | all allies | DEF +40 % for 3 turns |

## 4. Damage and status

- Physical: `max(1, ATK × power/100 − DEF × 0.50)`
- Magic: `max(1, ATK × power/100 − DEF × 0.25)`
- Every hit has ±10 % variance; a critical hit multiplies by 1.75; a defending target takes half.
- Multi-hit skills roll damage and criticals once per hit, so 2 × 70 % is steadier than one 140 % hit.
- Turn order: SPD descending, party wins ties, stable within equal SPD.
- One round = all four heroes act (declared up front, resolved in SPD order) and all monsters act.

| Status | Effect | Duration |
| --- | --- | --- |
| Poison | 5 % max HP at the start of the turn | 3 turns |
| Burn | 7 % max HP at the start of the turn | 2 turns |
| Stun | skips the next action | 1 turn |
| ATK Down | ATK −25 % | 3 turns |
| DEF Down | DEF −25 % | 3 turns |
| SPD Down | SPD −30 % | 2 turns |
| DEF Up | DEF +40 / +60 % (skill dependent) | 3 turns |

## 5. Levels and experience

Level 1 start, level 10 cap. `expToNextLevel(level) = 100 × level`, so the total to level 10 is
4 500 EXP. Every surviving hero receives the full battle value (downed heroes get nothing).

| Floor | Normal battle EXP | Boss EXP | Cumulative after boss |
| --- | --- | --- | --- |
| 1 | 130 | 200 | 590 (level 3) |
| 2 | 160 | 260 | 1 330 (level 5) |
| 3 | 190 | 320 | 2 410 (level 7) |
| 4 | 220 | 380 | 3 670 (level 9) |
| 5 | 250 | 450 | 4 870 (level 10, capped) |

A level-up restores 20 % of max HP and MP. Level 10 EXP is capped, extra EXP is discarded.

## 6. Gold

| Floor | Normal battle gold | Boss gold | Cumulative |
| --- | --- | --- | --- |
| 1 | 40 | 100 | 220 |
| 2 | 55 | 150 | 535 |
| 3 | 75 | 220 | 1 055 |
| 4 | 95 | 300 | 1 735 |
| 5 | 120 | 400 | 2 495 |

The whole run yields about 2 500 gold, enough for roughly 20 medium potions or 8 revives.

## 7. Monsters

| Floor | Monster | HP | ATK | DEF | SPD | Behaviour |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Slime | 45 | 9 | 4 | 5 | plain attack |
| 1 | Goblin | 60 | 12 | 6 | 8 | plain attack |
| 1 | Skeleton | 75 | 13 | 8 | 6 | 25 % Defend |
| 2 | Wolf | 85 | 17 | 7 | 15 | plain attack |
| 2 | Poison Mushroom | 70 | 11 | 9 | 5 | 40 % poison on hit |
| 2 | Orc Bulwark | 150 | 15 | 15 | 5 | front row; Iron Guard (DEF +40 %), Shield Slam (130 %, 30 % stun) |
| 2 | Orc Ravager | 100 | 20 | 9 | 8 | front row; Blood Frenzy (ATK +30 %), Reckless Cleave (160 %, own DEF −20 %) |
| 2 | Orc Warcaster | 85 | 16 | 7 | 9 | heals allies; Flame Bolt, Hex of Weakness |
| 2 | Goblin Warrior | 70 | 12 | 6 | 11 | back row behind orcs; Cheap Shot, Flurry (2 hits) |
| 2 | Goblin Mage | 55 | 11 | 4 | 12 | back row; Spark, Ember Bolt (poison) |
| 2 | Goblin Priest | 65 | 9 | 5 | 10 | back row; heals allies, Warding Chant, Field Prayer |
| 3 | Fire Elemental | 110 | 22 | 9 | 12 | magic attack, 30 % burn |
| 3 | Dark Knight | 160 | 25 | 16 | 9 | 150 % heavy strike |
| 3 | Flame Golem | 220 | 24 | 20 | 5 | 25 % Defend |
| 4 | Skeleton Knight | 180 | 26 | 18 | 8 | 150 % heavy strike |
| 4 | Dark Mage | 130 | 20 | 10 | 12 | heals the most wounded ally |
| 4 | Lich | 200 | 26 | 14 | 10 | 35 % ATK Down on hit |
| 4 | Cursed Spirit | 150 | 23 | 8 | 16 | drains 30 % of damage dealt |
| 5 | Demon Guard | 230 | 30 | 22 | 9 | 25 % Defend |
| 5 | Abyss Knight | 280 | 33 | 24 | 10 | 160 % heavy strike |
| 5 | Shadow Beast | 250 | 32 | 12 | 18 | 40 % crit |

**Rows.** Orcs always stand in the front row. Goblins drop to the back row whenever an
encounter contains an orc; in a goblin-only encounter they count as the front row. While any
front-row monster lives, single-target attacks and skills can only choose the front row;
skills that hit all enemies ignore rows. This makes "kill the healer first" a real decision:
break the front row or use an area skill.

**Healing.** Orc Warcaster and Goblin Priest own a `HealingBehaviour`: emergency self-heal
below 30 % HP, group heal when two allies are wounded, the most wounded orc, any wounded ally,
then topping itself up below 55 %. Heals cost MP, so a healer runs dry.

## 8. Bosses

| Floor | Boss | HP | ATK | DEF | SPD | Special mechanics |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Goblin Chief | 420 | 18 | 10 | 9 | Power Slash 140 %; **Summon Goblins** once at ≤70 % HP (two Goblin Warriors join) |
| 2 | Forest Guardian | 850 | 26 | 16 | 11 | **Area Attack** 110 % magic to all; **Poison Spore** 60 % poison to all |
| 3 | Inferno Golem | 1 400 | 34 | 24 | 8 | **Fire Attack** 180 % magic + 60 % burn; **Magma Wave** 120 % magic to all |
| 4 | Lich King | 1 900 | 36 | 20 | 12 | **Curse** ATK Down to all; **Soul Drain** heals 50 % of damage; **Death Grip** 30 % stun |
| 5 | Demon Lord | 2 400 | 40 | 26 | 13 | **Two phases**: at ≤50 % HP ATK and DEF +20 %, gains Annihilation (170 % magic to all) and summons one Shadow Beast |

Summoned monsters occupy normal enemy slots; the battle supports up to four enemies.
Boss battles never use the random encounter generator.

## 9. Encounters

| Floor | Normal battles | Combo pool (each battle picks one, no immediate repeat) |
| --- | --- | --- |
| 1 | 3 | Slime ×2 / Slime + Goblin / Goblin ×2 / Slime + Goblin + Skeleton |
| 2 | 3 | Goblin scouts (Warrior ×2 + Mage) / Orc patrol (Ravager + Bulwark) / Warband scouts (Ravager + Priest) / Raiding party (Bulwark + Warrior + Mage) / Full warband (Bulwark + Ravager + Warcaster + Priest) |
| 3 | 4 | Fire Elemental ×2 / Fire Elemental + Dark Knight / Dark Knight + Flame Golem / Fire Elemental + Dark Knight + Flame Golem |
| 4 | 4 | Skeleton Knight + Dark Mage / Lich + Cursed Spirit / Cursed Spirit ×2 / Skeleton Knight + Lich + Dark Mage |
| 5 | 3 | Demon Guard ×2 / Abyss Knight + Demon Guard / Shadow Beast ×2 + Demon Guard / Abyss Knight + Shadow Beast + Demon Guard |

Each combo is a weighted template: heavier groups appear more often, the same group never
repeats immediately, and larger groups unlock after the first or second victory of a floor.

Total: 17 normal battles and 5 boss battles (22), matching the specification.

## 10. Items and shops

| Item | Price | Effect | Stack cap |
| --- | --- | --- | --- |
| Small Potion | 30 | +60 HP | 9 |
| Medium Potion | 60 | +150 HP | 9 |
| Large Potion | 100 | +300 HP | 9 |
| Mana Potion | 50 | +50 MP | 9 |
| Antidote | 40 | cures poison and burn | 9 |
| Revive Potion | 120 | revives a downed hero at 30 % HP | 9 |

Gold and inventory are shared by the party. Picking an item opens a target list: healing items
and the antidote target any living hero, the revive potion targets a downed hero.

Stock per floor (entrance merchant → rest point merchant):

| Floor | Entrance | Rest Point |
| --- | --- | --- |
| 1 | Small, Mana, Antidote | + Medium |
| 2 | Small, Medium, Mana, Antidote | + Large, Revive |
| 3 | Small, Medium, Mana, Antidote | + Large, Revive |
| 4 | Small, Medium, Large, Mana, Antidote, Revive | same |
| 5 | all six | all six |

The party starts with 3 Small Potions, 1 Mana Potion and 1 Antidote.

## 11. Dungeon flow

1. Title screen: New Game / Continue / Exit. Continue is disabled when no save file exists.
2. Floor entrance: story line, entrance merchant, then normal battle 1 of N.
3. After each normal battle: rewards, then either the next battle or the Rest Point.
4. Rest Point: Rest (50 % max HP and MP to every living hero), Revive (downed heroes return at
   30 % HP), Merchant, Party Status, Inventory, Save Game, Leave.
5. Boss battle at the end of the floor. Victory grants the boss rewards, prints the floor clear
   message and moves on to the next floor entrance.
6. Beating the floor 5 boss prints Game Clear.

## 12. Save format (version 2)

```
version=2
floor=3
battles=2
gold=640
member=WARRIOR|5|1180|240|48
member=MAGE|5|1180|160|140
member=ARCHER|5|1180|150|52
member=PALADIN|5|1180|300|110
item=small_potion|4
item=revive_potion|1
```

`member` fields are class id, level, exp, hp, mp. `item` fields are item id and quantity.
The file is written to `savegame.txt.tmp` and then moved over `savegame.txt`; a corrupt file or a
missing one produces a readable message instead of a crash.

## 13. Source layout

```
src/
├── Main.java                 entry point, builds GameManager and starts the title loop
├── GameManager.java          title screen, floor progression, battle flow, shops, rest points
├── character/
│   ├── GameCharacter.java    abstract hero: stats, statuses, skills, level ups
│   ├── Warrior.java, Mage.java, Archer.java, Paladin.java
│   ├── Party.java            the four heroes, shared gold
│   └── Stats.java            base stats and growth
├── monster/
│   ├── Monster.java          normal monster
│   └── Boss.java             boss with phases and summons
├── battle/
│   ├── BattleSystem.java     round loop, command resolution, win and loss checks
│   ├── EncounterGenerator.java fixed battle counts and combo pools
│   ├── BattleAction.java + actions, DamageCalculator.java, TargetSelector.java
│   └── ...
├── dungeon/
│   ├── DungeonFloor.java     id, name, story, battle count, boss
│   ├── DungeonManager.java   floor progression and current battle index
│   └── RestPoint.java        rest, revive, shop, status, inventory, save
├── shop/
│   └── Merchant.java         stock list, purchase validation
├── item/
│   ├── Item.java, Inventory.java
├── save/
│   ├── SaveSystem.java, SaveData.java
└── ui/
    └── Console.java, Input.java, BattleView.java
```

`ui/` is the only package beyond the recommended layout; it keeps console formatting out of the
game logic so battles and shops stay testable.
