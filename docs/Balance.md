# Balance and Design Notes

Numbers in this sheet are the values that ship in `src/rpg/data/GameData.java`,
`src/rpg/model/CharacterClass.java` and `src/rpg/model/Player.java`. When a table
here and the code disagree, the code is the truth and this sheet is out of date.

The build is a **single-hero** role-playing game: one character of four classes
walks through three regions, fights four encounters per region, and ends each
region with a boss. There is no party, no shop and no equipment store — gear
comes from boss drops and from the starting kit.

## 1. Classes

Each class owns starting stats and per-level growth. Stats are always derived
(`base + growth × (level − 1)`), never stored, so a save file only needs the
class and the level.

| Class | HP | MP | ATK | DEF | SPD | CRIT | Growth per level (HP/MP/ATK/DEF/SPD) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Warrior | 165 | 30 | 19 | 13 | 8 | 5% | +17 / +3 / +3 / +2 / +1 |
| Mage | 115 | 75 | 16 | 8 | 10 | 6% | +8 / +8 / +3 / +1 / +1 |
| Archer | 135 | 40 | 17 | 9 | 13 | 15% | +12 / +4 / +3 / +1 / +2 |
| Rogue | 125 | 35 | 16 | 8 | 15 | 22% | +11 / +3 / +3 / +1 / +2 |

At level 10, before any equipment:

| Class | HP | MP | ATK | DEF | SPD |
| --- | --- | --- | --- | --- | --- |
| Warrior | 318 | 57 | 46 | 31 | 17 |
| Mage | 187 | 147 | 43 | 17 | 19 |
| Archer | 243 | 76 | 44 | 18 | 31 |
| Rogue | 224 | 62 | 43 | 17 | 33 |

The Warrior is the safety pick (highest HP and DEF, self-buff, stun), the Mage
trades durability for the largest MP pool and the only self-heal, the Archer
brings multi-target damage and poison, and the Rogue has the highest speed and
crit rate plus lifesteal.

## 2. Skills

Every class has four skills, unlocked at fixed levels, and the Rogue learns one
extra (Dagger Flurry at level 5), for 17 class skills in total. Power is a
percentage of the attacker's ATK. Cooldown is counted in rounds and only applies
to the player.

| Class | Skill | Lv | MP | CD | Effect |
| --- | --- | --- | --- | --- | --- |
| Warrior | Power Slash | 1 | 8 | 1 | 160% physical |
| Warrior | War Cry | 3 | 6 | 3 | own ATK +30% for 3 turns |
| Warrior | Shield Bash | 6 | 12 | 2 | 120% physical, 35% chance to stun 2 turns |
| Warrior | Berserk Strike | 9 | 18 | 3 | 240% physical |
| Mage | Fireball | 1 | 10 | 1 | 150% magic |
| Mage | Ice Lance | 3 | 12 | 2 | 130% magic, 50% chance to lower DEF by 25% for 3 turns |
| Mage | Heal | 5 | 14 | 2 | restores 35% of max HP |
| Mage | Arcane Blast | 9 | 22 | 3 | 130% magic to all enemies |
| Archer | Quick Shot | 1 | 6 | 0 | 130% physical |
| Archer | Poison Arrow | 4 | 10 | 2 | 110% physical, 60% chance to poison 3 turns |
| Archer | Multi Shot | 8 | 16 | 3 | 85% physical to all enemies |
| Archer | Eagle Eye | 11 | 8 | 3 | own ATK +30% for 3 turns |
| Rogue | Backstab | 1 | 8 | 1 | 170% physical |
| Rogue | Smoke Bomb | 3 | 7 | 3 | own DEF +40% for 3 turns |
| Rogue | Dagger Flurry | 5 | 12 | 2 | two strikes of 70% physical each |
| Rogue | Assassinate | 7 | 20 | 3 | 260% physical |
| Rogue | Drain Life | 10 | 14 | 2 | 120% magic, heals 60% of the damage dealt |

The level 1 skill is deliberately cheap and always available, so the first
fights teach the skill menu; the level 9–11 skills are the payoff for the last
region. `Eagle Eye` at level 11 is reachable because `Player` has no level cap —
only `getExpToNextLevel()` keeps growing.

## 3. Damage and status

```
physical: max(1, ATK × power/100 − DEF × 0.50) × crit × defend × variance
magic:    max(1, ATK × power/100 − DEF × 0.25) × crit × defend × variance
true:     ATK × power/100
```

- `crit` = 1.75 when a `rng` roll below CRIT% succeeds, otherwise 1.0.
- `defend` = 0.5 while the target defends, otherwise 1.0.
- `variance` is a uniform ±10% roll, so identical attacks never look identical.
- Damage never drops below 1, so a high-DEF enemy is slow to kill, not immortal.
- A multi-hit skill rolls damage, variance and criticals once per hit, so a
  `2 × 70%` skill is steadier than one `140%` hit but can also crit twice. A
  target that dies mid-sequence stops taking further hits.

Statuses last a number of turns and are refreshed, never stacked: re-applying a
status keeps its percentage and takes the longer of the two durations.

| Status | Effect | Typical source |
| --- | --- | --- |
| Poison | 5% of max HP per turn | Poison Arrow, Ember Bolt |
| Stun | skips one turn | Shield Bash, Cheap Shot, Shield Slam |
| ATK up | +30% ATK | War Cry, Eagle Eye, Blood Frenzy |
| ATK down | −25% ATK | monster debuffs |
| DEF up | +25% … +40% DEF | Smoke Bomb, Iron Guard, Warding Chant |
| DEF down | −25% DEF | Ice Lance, Hex of Weakness, Reckless Cleave |

Percentage modifiers multiply in sequence, so `+40% DEF` and `−25% DEF` give
`×1.4 × 0.75 = ×1.05`, not `+15` points. Every derived value floors at 1.

## 4. Levelling

Experience to reach the next level is `60 + 55 × (level − 1)`: 60 for level 2,
115 for level 3, and so on. A level-up raises the stats by the class growth,
refills HP and MP, and announces newly unlocked skills. There is no cap.

A full run hands out roughly 2,700–3,000 EXP against the 2,520 needed to reach
level 10, so a player who fights every encounter finishes the third region at the
cap; skipping fights leaves the final boss noticeably harder.

## 5. Gold

Gold is only spent at the inn: a full restore costs `10 × level`, and the inn is
the only way to heal outside a level-up. Monsters drop 10–48 gold and bosses
50–200, so a full run ends with roughly 1,000 gold — enough for about eleven inn
visits at level 10.

`Item.price` exists in the model but no shop uses it in this build; gear arrives
as boss drops and consumables as monster drops.

## 6. Monsters

Normal monsters are drawn from a per-region pool. HP/MP/ATK/DEF/SPD/CRIT use the
same `StatBlock` as the player.

| Monster | Lv | HP | MP | ATK | DEF | SPD | CRIT | EXP | Gold | AI | Drops |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Slime | 1 | 45 | 10 | 9 | 4 | 5 | 3% | 25 | 10 | aggressive | potion 40% |
| Goblin | 2 | 62 | 15 | 13 | 6 | 7 | 5% | 38 | 14 | aggressive | potion 45% |
| Wolf | 2 | 55 | 10 | 15 | 5 | 12 | 10% | 38 | 12 | random | potion 30% |
| Cave Bat | 4 | 58 | 20 | 14 | 5 | 16 | 12% | 65 | 18 | random | swift boots 10% |
| Skeleton | 4 | 95 | 20 | 16 | 11 | 8 | 5% | 75 | 24 | defensive | antidote 30% |
| Orc | 5 | 125 | 15 | 21 | 12 | 7 | 6% | 95 | 30 | aggressive | hi-potion 25% |
| Dark Mage | 7 | 105 | 60 | 14 | 10 | 11 | 8% | 150 | 45 | support | — |
| Stone Golem | 7 | 210 | 10 | 23 | 22 | 5 | 3% | 165 | 48 | defensive | steel armor 15% |

AI types read as: aggressive prefers its damage skill, defensive sometimes
defends instead of attacking, support heals a wounded ally before attacking, and
random rolls between attack, skill and defend.

## 7. The orc warband and the goblin retinue

Region two mixes two families. Orcs form the front line; goblins stand behind
them as a retinue.

| Monster | Lv | HP | MP | ATK | DEF | SPD | CRIT | EXP | Gold | AI | Skills |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Orc Bulwark | 5 | 150 | 15 | 15 | 15 | 5 | 3% | 70 | 25 | defensive | Iron Guard, Shield Slam |
| Orc Ravager | 5 | 100 | 15 | 20 | 9 | 8 | 8% | 60 | 22 | aggressive | Blood Frenzy, Reckless Cleave |
| Orc Warcaster | 6 | 85 | 55 | 16 | 7 | 9 | 6% | 75 | 28 | support | Flame Bolt, Hex of Weakness, Rite of Blood |
| Goblin Warrior | 3 | 70 | 10 | 12 | 6 | 11 | 8% | 30 | 10 | aggressive | Rusty Stab, Cheap Shot |
| Goblin Mage | 3 | 55 | 40 | 11 | 4 | 12 | 7% | 35 | 12 | random | Spark, Ember Bolt |
| Goblin Priest | 4 | 65 | 45 | 9 | 5 | 10 | 5% | 40 | 14 | support | Warding Chant, Mend, Field Prayer |

**Rows.** Every monster stands in the front row or the back row. Orcs always
stand in front. Goblins drop to the back row whenever at least one orc is in the
encounter; a goblin-only encounter puts them in front.

While any front-row monster is alive:

- single-target attacks and skills can only choose front-row monsters;
- skills that hit all enemies ignore rows and strike every monster;
- the back row becomes targetable as soon as the front row is empty.

The rule exists to make area skills and target priority matter: without AoE, a
warband's priest is untouchable until its bodyguards fall.

**Healing behaviour.** Support monsters carry a `HealingBehaviour` with a heal
skill, an ally threshold (60% HP) and a self threshold (40% HP). On their turn
they heal the most wounded ally below the threshold, otherwise attack. This
makes the Orc Warcaster and the Goblin Priest priority targets and gives the
player a reason to burst instead of spreading damage.

## 8. Bosses

A boss appears after four victories in a region.

| Boss | Region | Lv | HP | MP | ATK | DEF | SPD | CRIT | EXP | Gold | Skills | Drops |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Goblin Chief | 1 | 3 | 150 | 20 | 16 | 9 | 8 | 6% | 120 | 50 | Heavy Blow | iron sword 40%, potion ×2 |
| Skeleton King | 2 | 6 | 240 | 40 | 23 | 15 | 9 | 6% | 260 | 90 | Heavy Blow | flame blade 30%, hi-potion ×2 |
| Ancient Dragon | 3 | 10 | 420 | 100 | 33 | 21 | 12 | 10% | 600 | 200 | Flame Breath | dragon scale 100%, hi-potion ×2 |

Each boss is roughly 60–90% of a level's worth of EXP, so the boss fight also
sets up the next region's difficulty. The final boss is tuned for a level 10
character with a weapon and an armour piece from the earlier bosses.

## 9. Encounters

Encounters are drawn from weighted templates in
`src/rpg/data/EncounterGenerator.java`. A template is a whole group, so a
synergy group such as *Orc Ravager + Goblin Priest* stays possible instead of
being diluted by independent random picks. Three rules apply to every draw:

1. the pick is weighted, so heavier groups appear more often;
2. a group never repeats back to back — the previous template is removed from
   the pool while another candidate exists;
3. a template with a gate only unlocks after that many victories in the region,
   which is how a region gets harder without a second difficulty curve.

| Region | Group | Weight | Unlocks after |
| --- | --- | --- | --- |
| 1 | Slime ×2 | 6 | — |
| 1 | Slime ×3 | 3 | 1 victory |
| 1 | Goblin | 5 | — |
| 1 | Goblin ×2 | 4 | — |
| 1 | Wolf ×2 | 4 | — |
| 1 | Slime + Wolf | 3 | — |
| 1 | Goblin + Slime | 3 | — |
| 2 | Skeleton ×2 | 5 | — |
| 2 | Cave Bat ×2 | 4 | — |
| 2 | Cave Bat ×3 | 3 | 1 victory |
| 2 | Orc | 3 | — |
| 2 | Orc Ravager + Orc Bulwark | 4 | — |
| 2 | Skeleton + Cave Bat | 3 | — |
| 2 | Goblin Warrior ×2 + Goblin Mage | 3 | — |
| 2 | Orc Ravager + Goblin Priest | 3 | — |
| 2 | Orc Bulwark + Goblin Warrior + Goblin Mage | 2 | 1 victory |
| 2 | Full warband: Bulwark + Ravager + Warcaster + Priest | 1 | 2 victories |
| 3 | Stone Golem | 4 | — |
| 3 | Stone Golem ×2 | 2 | 1 victory |
| 3 | Dark Mage | 3 | — |
| 3 | Dark Mage + Skeleton | 3 | — |
| 3 | Skeleton ×2 | 4 | — |
| 3 | Skeleton ×3 | 2 | 1 victory |
| 3 | Stone Golem + Skeleton | 3 | — |
| 3 | Stone Golem + Dark Mage | 2 | 2 victories |

Duplicated ids get an ` A` / ` B` suffix so the battle log can name them apart.
The fourth fight of a region is the boss and never comes from the generator.

## 10. Items

| Item | Type | Effect | Source |
| --- | --- | --- | --- |
| Potion | consumable | +60 HP | starting kit ×3, monster drops |
| Hi-Potion | consumable | +150 HP | monster drops, boss drops |
| Ether | consumable | +40 MP | starting kit, Orc Warcaster, Goblin Mage |
| Antidote | consumable | cures poison | starting kit, Skeleton, Goblin Priest |
| Iron Sword | weapon | ATK +6 | Goblin Chief, Orc Ravager |
| Flame Blade | weapon | ATK +12, CRIT +5 | Skeleton King |
| Steel Armor | armor | DEF +5 | Stone Golem, Orc Bulwark |
| Dragon Scale Mail | armor | DEF +9, max HP +30 | Ancient Dragon |
| Swift Boots | accessory | SPD +3 | Cave Bat |
| Mana Ring | accessory | max MP +25 | Orc Warcaster |

One weapon, one armour and one accessory can be equipped at a time; equipping
recomputes the derived stats from the base stats, so gear never compounds. The
inventory holds 20 stacks.

## 11. Battle turn order and escape

Turn order is by SPD, descending; ties keep the player first. At the start of a
combatant's turn, poison and regeneration tick; a stunned combatant loses the
turn. Statuses tick down at the end of the round.

Fleeing starts at 60% and gains 2 points for every point of SPD the player has
over the fastest living enemy, capped at 90%. A failed escape still costs the
turn, so fleeing is a plan, not a free reset.

A battle also stops after 200 rounds (`BattleEngine.MAX_ROUNDS`). The player
withdraws to camp with no experience or gold, and the fight is recorded as
`STALEMATE`. The limit is a safety net against a broken AI or a data error, not
a tactic to aim for: with the current numbers a normal fight ends in 6–8 rounds.

## 12. Save format

`savegame.txt` is a flat `key=value` file, version 1:

```
version=1
name=Rin
class=WARRIOR
level=3
exp=40
hp=120
mp=12
gold=95
stage=2
victories=1
weapon=iron_sword
armor=
accessory=
item=potion
item=potion
item=potion
item=ether
item=antidote
history=VICTORY|Slime A, Goblin B|7|63|24
```

One `item=` line per stack, in inventory order; the key may repeat. A
`history=` line is `outcome|monster names|rounds|exp|gold`.

Loading rebuilds the character from its class and level, re-adds the inventory,
re-equips the gear and restores the vitals, so a save stays small and readable
and can be edited by hand. The whole file is rewritten on each save, and a file
whose `version` does not match is rejected instead of being half-loaded.
