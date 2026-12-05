# Character Module (Member 1)

This document is the hand-over note for the `character` package: what it
provides, the rules it guarantees, and the exact points where the battle,
monster, item and UI modules are expected to plug in.

Owner: **Member 1 (Character and Skill System)** per *Project Work Agreement* §3.
Status: implemented and covered by `test/CharacterTest.java` (96 checks).

## 1. What the package owns

| Class | Responsibility |
|---|---|
| `Stats` | Immutable quadruple `hp, mp, attack, defense, speed`. Used twice per hero: base values at level 1 and per-level growth. |
| `StatusType` | The seven effects: `POISON`, `BURN`, `STUN`, `ATK_DOWN`, `DEF_DOWN`, `SPD_DOWN`, `DEF_UP`, each with a default percentage. |
| `StatusEffect` | One active effect: type, percentage, remaining turns. |
| `Skill` | Immutable skill definition plus a `Builder`; nested enums `Target` and `Damage`. |
| `GameCharacter` | Abstract hero: level, EXP, HP/MP, damage/heal/revive, status handling, skill availability, presentation strings. |
| `Warrior`, `Mage`, `Archer`, `Paladin` | The four hero classes. Each file is only data: base stats, growth, crit rate, three skills. |
| `Party` | The fixed four-hero party, shared gold, wipe/rest/revive helpers. |

Deliberately **not** in this package: damage formulas, turn order, monster
stats, items, shops, save/load, rendering. Those are Member 2 / integration.

## 2. Public API

### 2.1 `Stats`

```java
new Stats(int hp, int mp, int attack, int defense, int speed)
Stats plus(Stats other)      // component-wise addition
Stats scaled(int factor)     // every component * factor
int getHp(), getMp(), getAttack(), getDefense(), getSpeed()
```

### 2.2 `Skill`

```java
// definition side
String getId(), getName(), getDescription()
int getMpCost(), getRequiredLevel(), getPower(), getHits(), getHealPercent(), getCritBonus()
Skill.Target getTarget()     // ONE_ENEMY, ALL_ENEMIES, ONE_ALLY, ALL_ALLIES, SELF
Skill.Damage getDamage()     // NONE, PHYSICAL, MAGIC
StatusType getInflicts(); int getInflictChance(), getInflictTurns()
StatusType getBuff();     int getBuffPercent(), getBuffTurns()
boolean isHealing(), isBuff()
String menuLine()            // "Power Slash      6 MP   A heavy overhead strike. 150% physical damage."

// construction
new Skill.Builder("power_slash", "Power Slash")
        .description("A heavy overhead strike. 150% physical damage.")
        .mpCost(6)
        .requiredLevel(1)                 // optional, default 1
        .target(Skill.Target.ONE_ENEMY)   // optional, default ONE_ENEMY
        .damage(Skill.Damage.PHYSICAL, 150)
        .hits(1)                          // optional, default 1
        .heal(40)                         // percent of the target's max HP
        .critBonus(25)                    // added to the attacker's crit rate
        .inflicts(StatusType.SPD_DOWN, 100, 2)
        .buff(StatusType.DEF_UP, 60, 3)
        .build();
```

`getPower()` is a **percentage of the attacker's attack**, not a flat number:
`power = 150` means "150% attack". Multi-hit skills keep the same `power` on
every hit (`hits`).

### 2.3 `GameCharacter`

```java
// identity
String getName(); String getClassId();     // "WARRIOR", "MAGE", ...

// stats
Stats getStats();                          // base + growth * (level - 1)
int getMaxHp(), getMaxMp();
int getAttack(), getDefense(), getSpeed();  // already include status effects
int getCritRate();

// vitals
int getHp(), getMp(); boolean isAlive();
boolean isDefending(); void setDefending(boolean value);
int takeDamage(int amount);                 // returns HP actually removed
int heal(int amount);                       // returns HP actually restored
int restoreMp(int amount);
boolean spendMp(int amount);                // false when not enough MP
void revive(int hpPercent);
void rest(int percent);

// level and exp
int getLevel(), getExp(), getExpToNextLevel();
boolean isMaxLevel();                       // level 10
List<String> gainExp(int amount);           // one or two messages per level gained
void restoreState(int level, int exp, int hp, int mp);  // save loader only, clamped

// skills
List<Skill> getSkills();                    // every skill the class owns
List<Skill> getAvailableSkills();           // requiredLevel <= level
Skill findSkill(String id);                 // null when unknown
boolean canUseSkill(Skill skill);           // own skill + level + MP + alive

// statuses
List<StatusEffect> getStatuses();
boolean hasStatus(StatusType type);
void addStatus(StatusType type, int percent, int turns);
void removeStatus(StatusType type);
void clearStatuses();
List<String> tickStatuses();                // end-of-round tick, returns messages
boolean isStunned();

// presentation
String statusLine();                        // "Warrior  HP 180/180  MP 30/30  Lv.1"
String statusSummary();                     // "Poison (2), DEF Up (3)" or "-"
String expLine();                           // "40/300" or "MAX"
List<String> describe();                    // six-line character sheet
```

### 2.4 `Party`

```java
Party()                                     // Warrior, Mage, Archer, Paladin
static final int SIZE = 4;
List<GameCharacter> getHeroes(); GameCharacter getHero(int index);
List<GameCharacter> getLivingHeroes(); List<GameCharacter> getDownedHeroes();
boolean isWiped();
int getGold(); void addGold(int amount); boolean spendGold(int amount);
void rest(int percent); void reviveDowned(int hpPercent);
String overview();                          // one line per hero + gold
GameCharacter getHeroByName(String name);   // case-insensitive, null when unknown
List<String> describe();                    // full status screen

// save / load of the hero side
List<String> encode();                      // "WARRIOR|3|120|180|30" per hero, party order
static Party decode(List<String> lines);    // tolerant: skips bad lines, pads to 4
static GameCharacter create(String id);     // "MAGE" -> Mage, null when unknown
```

## 3. Rules the module guarantees

1. **HP and MP are always clamped** to `[0, max]`; `takeDamage` returns the
   amount actually removed so the battle log never lies.
2. **A downed hero keeps its statuses cleared** and `isDefending() == false`;
   `revive` restores HP but not MP.
3. **Level cap is 10.** EXP needed for the next level is `100 * level`, so the
   run needs 4500 EXP in total. Each level up also heals 20% of the new max HP
   and MP, so a level up in the middle of a fight is a small reward, not a full
   heal.
4. **Stats are derived, never stored.** `getAttack()` = `base + growth *
   (level - 1)`, then the active status percentages are applied. Nothing in the
   game may write a stat directly.
5. **Statuses stack by type, not by count.** Re-applying a type that is already
   active keeps the percentage of the existing effect and takes the longer of
   the two durations, so a weak refresh never downgrades a strong buff.
6. **Percentage modifiers are applied in sequence, as multipliers.**
   `DEF_UP +40%` and `DEF_DOWN -25%` give `×1.4 ×0.75 = ×1.05`, not +15 points.
   `getAttack()`, `getDefense()` and `getSpeed()` already contain the result;
   every value is floored at 1.
7. **`tickStatuses()` is called exactly once per round, at the end**, by the
   battle loop. It deals periodic damage first, then counts the turn down, and
   returns the messages in order.
8. **`getCritRate()` is the class base rate only.** A skill's `critBonus` is
   added by the battle code when that skill is used; it is not stored.
9. **`canUseSkill` is the only allowed gate**: a skill that is not in
   `getSkills()` is never castable, even if the caller built an identical
   `Skill` object.

## 4. Contract with Member 2 (battle / monster / item)

The battle module works with **two concrete sides**, not a shared interface:

* heroes are `GameCharacter` (this package),
* enemies are `Monster` (Member 2, `monster` package).

Hero skills only ever target the monster side; monster skills only ever target
the hero side. That keeps both class hierarchies independent and avoids a
`Combatant` interface that would have to be implemented by both owners.

The battle code is expected to call exactly these entry points:

| Situation | Call |
|---|---|
| Read current numbers | `getAttack()`, `getDefense()`, `getSpeed()`, `getCritRate()`, `getMaxHp()` |
| Apply damage | `takeDamage(int)` — the return value is what the log prints |
| Apply healing | `heal(int)` (HP) / `restoreMp(int)` (MP) |
| Spend MP for a skill | `if (canUseSkill(skill)) spendMp(skill.getMpCost())` |
| Apply a status from a skill | `addStatus(skill.getInflicts(), 0, skill.getInflictTurns())` |
| Buff from a skill | `addStatus(skill.getBuff(), skill.getBuffPercent(), skill.getBuffTurns())` |
| End of round | `tickStatuses()` on every living hero, in party order |
| Stun check | `isStunned()` → skip that hero's action for the round |
| Defend | `setDefending(true)` before the round, reset after it |
| Victory / defeat | `isWiped()` and `getLivingHeroes().isEmpty()` |

Damage math stays in Member 2's `DamageCalculator` (see `docs/Balance.md` §4):

```
physical: max(1, ATTACK * power / 100 - DEFENSE * 0.50)
magic:    max(1, ATTACK * power / 100 - DEFENSE * 0.25)
variance: +-10%, crit: x1.75, defending target: x0.5
```

`DEF_UP` (percent 40 or 60) already raised `getDefense()` here, so the battle
code must **not** apply buff percentages a second time.

### 4.1 Save file

The save format keeps the hero side in four `member=` lines:

```
member=WARRIOR|3|120|180|30
```

produced by `Party.encode()` and read back by `Party.decode(...)`. The save
module only has to write those lines under the `member=` key and pass the values
back; `restoreState` clamps level, EXP, HP and MP to legal values, so a
hand-edited file cannot produce an impossible hero. Gold and floor progress
stay in the save module, not here.

Rules Member 2 must respect:

* never modify `hp`, `mp`, `level` or `exp` directly — use the methods above;
* call `tickStatuses()` once per round, never per action;
* read `getAttack()`/`getDefense()` after statuses are applied, not before;
* do not add fields or setters to `GameCharacter` without discussing it first
  (this file is the interface the course grades).

## 5. Extending the module

**New hero class**: extend `GameCharacter`, pass `baseStats`, `growth` and
`critRate` to `super`, register three skills with `addSkill(...)`, add the class
to `Party` and bump `Party.SIZE` if the party grows.

**New skill**: one `Skill.Builder` chain in the owning hero class. No battle
code changes are needed as long as the skill only uses `damage`, `heal`,
`hits`, `critBonus`, `inflicts` and `buff`; a brand-new effect (for example a
revive or a dispel) is a shared change and goes into the battle module.

**New status type**: add it to `StatusType` (`label`, `percent`,
`detrimental`, `periodicDamage`), then handle it in the battle tick if it is
periodic.

## 6. Build and verify

```powershell
.\build.ps1                                    # compiles src/ -> out/
javac -encoding UTF-8 -cp out -d out-test test\CharacterTest.java test\CharacterDemo.java
java -cp "out;out-test" CharacterTest          # 96 checks
java -cp "out;out-test" CharacterDemo          # printable review of this module
```

`CharacterDemo` is a review aid only; it is not part of the game and nothing in
`src/` depends on it.

## 7. Demo output

The demo prints the four-hero party at level 1, every class's skill list, the
level curve, status ticking and skill gating. These two captures come from the
same run of `CharacterDemo`:

![Character demo: party sheet and skill list](../screenshots/11-character-demo-party.png)

![Character demo: level curve, status effects and skill gating](../screenshots/12-character-demo-curve.png)

### Test run

`CharacterTest` prints the level-1 party, the level-10 stats, a level-up, a
status tick, the save round trip and finally the check count:

![CharacterTest: 96 checks pass](../screenshots/13-character-test.png)

