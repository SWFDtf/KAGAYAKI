# `de.swfdtf.gameplay`: ResourcePools bis WorldInteractableMap.TriggerResult

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ResourcePools`

```text
final class ResourcePools
```

Ressourcen-Pools (`#4034`) für Lebenspunkte, Mana, Ausdauer und temporäre Schilde. Eingehender Schaden durchläuft die konfigurierte Absorptionsreihenfolge (Standard: `SHIELD` vor `HP`); nicht absorbierter Rest geht an den letzten Pool. Überlauf bei `restore(String, long)` wird an einen konfigurierbaren Ziel-Pool umgeleitet. Regeln für die bedingte Regeneration werden je Tick ausgewertet, und eine Regeneration ist nur aktiv, solange die Regel-Bedingung erfüllt ist. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HP` | `String` | `"hp"` | Lebenspunkte. |
| `MP` | `String` | `"mp"` | Mana. |
| `STAMINA` | `String` | `"stamina"` | Ausdauer. |
| `SHIELD` | `String` | `"shield"` | Temporäre Schild- bzw. Barrier-Punkte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourcePools()` | Erzeugt Pools mit Standard-Absorptionsreihenfolge `SHIELD`, `HP`. | – | – |
| `ResourcePools(List<String> absorptionOrder)` | Erzeugt Pools mit einer eigenen Absorptionsreihenfolge; der letzte Eintrag nimmt Rest-Schaden auf. | `absorptionOrder`: Pool-Namen in Absorptionsreihenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void define(String name, long max, long initial)` | Definiert einen Pool; sein Startwert wird auf `0..max` begrenzt. | `name`: Pool-Name<br>`max`: Maximum (`>= 0`)<br>`initial`: Startwert | – | – |
| `long current(String name)` | Liefert den aktuellen Wert eines Pools. | `name`: Pool-Name | aktueller Wert | – |
| `long max(String name)` | Liefert das Maximum eines Pools. | `name`: Pool-Name | Maximum | – |
| `void setOverflowTarget(String from, String to)` | Leitet Überlauf eines Pools an einen anderen Pool weiter. | `from`: Quell-Pool<br>`to`: Ziel-Pool | – | – |
| `long damage(long amount)` | Wendet Schaden auf die Absorptionsreihenfolge an: jeder definierte Pool wird bis zu seinem aktuellen Wert abgezogen, der Rest wandert zum nächsten Pool. Nicht definierte Pools (z. B. ein fehlender Schild) werden übersprungen. | `amount`: Schaden (`>= 0`) | nach allen Pools verbleibender, nicht absorbierter Schaden | – |
| `long restore(String name, long amount)` | Stellt einen Pool wieder her; Überlauf geht an den konfigurierten Ziel-Pool (ohne Kette). | `name`: Pool-Name<br>`amount`: Menge (`>= 0`) | nicht untergebrachte Menge | – |
| `void addRegenRule(ResourcePools.RegenRule rule)` | Registriert eine bedingte Regeneration. | `rule`: Regel | – | – |
| `void tick()` | Wertet alle Regeln aus: greift eine Regel, wird ihr Pool um `perTick` bis zum Maximum erhöht. Danach wird das Schadensflag für den nächsten Tick zurückgesetzt. | – | – | – |
| `boolean damagedSinceLastTick()` | Liefert, ob seit dem letzten `tick()` Schaden angekommen ist. | – | `true`, wenn Schaden registriert wurde | – |

## `ResourcePools.RegenRule`

```text
static final record ResourcePools.RegenRule
```

Regel für die Regeneration eines Pools.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pool` | `String` | Ziel-Pool |
| `perTick` | `long` | Menge je Tick (`>= 0`) |
| `condition` | `Predicate<ResourcePools>` | Bedingung, unter der die Regeneration greift |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RegenRule(String pool, long perTick, Predicate<ResourcePools> condition)` | Validiert die Regel. | `pool`<br>`perTick`<br>`condition` | `NullPointerException`: bei fehlenden Feldern<br>`IllegalArgumentException`: bei negativer Menge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pool()` | – | – | – | – |
| `long perTick()` | – | – | – | – |
| `Predicate<ResourcePools> condition()` | – | – | – | – |

## `RpgPartySubsystem`

```text
final class RpgPartySubsystem extends AbstractGenreSubsystem
```

RPG-Party-Modul (`#3024`, DSL-Modul `party`): Gruppe mit HP, Erfahrung und Stufenaufstieg sowie Zufallsbegegnungen. Eine Begegnung (`encounter`) wird über mehrere Ticks rundenweise ausgewürfelt; Sieg bringt Erfahrung, Niederlage heilt die Gruppe auf 1 HP. Befehle: `encounter`, `rest`, `flee`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RpgPartySubsystem()` | Erzeugt das Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int victories()` | Liefert die Anzahl gewonnener Begegnungen. | – | Siege | – |

## `RpgQuestTracker`

```text
final class RpgQuestTracker
```

Quest- und Dialogzustandsautomat für Top-Down-RPGs (`#3029`). Quests bestehen aus Stufen mit Zielzählern; sind alle Ziele einer Stufe erfüllt, steigt die Quest auf und meldet das konfigurierte `.vjava`-Label an den Hook. Nach der letzten Stufe werden die Belohnungen genau einmal gutgeschrieben. Der Tracker hält selbst keinen Laufzeitzustand: Status, Stufe, Zähler und Kontostände stehen unter `rpgquest.*` im `StateStore` und werden dadurch von Save/Load (`.ksav`) und Rollback erfasst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RpgQuestTracker(StateStore state, Consumer<String> labelHook)` | Erzeugt den Tracker. | `state`: Spielzustand<br>`labelHook`: Empfänger der `.vjava`-Label-Sprünge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(RpgQuestTracker.Quest quest)` | Registriert eine Definition. | `quest`: Quest | – | `IllegalArgumentException`: bei doppelter ID |
| `boolean accept(String questId)` | Nimmt eine noch nicht begonnene Quest an. | `questId`: Quest-ID | `true`, wenn angenommen | – |
| `boolean progress(String questId, String objectiveId, int amount)` | Erhöht einen Zielzähler der aktuellen Stufe (gedeckelt auf das Ziel) und steigt ggf. auf. | `questId`: Quest-ID<br>`objectiveId`: Ziel-ID<br>`amount`: Zuwachs (`>= 1`) | `true`, wenn sich der Zähler geändert hat | – |
| `boolean fail(String questId)` | Lässt eine aktive Quest scheitern. | `questId`: Quest-ID | `true`, wenn sie aktiv war | – |
| `RpgQuestTracker.Status status(String questId)` | Liefert den Status. | `questId`: Quest-ID | Status | – |
| `int stage(String questId)` | Liefert die aktuelle Stufe. | `questId`: Quest-ID | nullbasierter Stufenindex | – |
| `int count(String questId, int stageIndex, String objectiveId)` | Liefert den Zählerstand eines Ziels. | `questId`: Quest-ID<br>`stageIndex`: Stufenindex<br>`objectiveId`: Ziel-ID | Zählerstand | – |
| `List<String> questIds(RpgQuestTracker.Status status)` | Listet die registrierten Quests mit einem Status in Registrierungsreihenfolge. | `status`: Status | Quest-IDs | – |
| `long balance(String reward)` | Liefert den gutgeschriebenen Stand einer Belohnungsart. | `reward`: Name | Betrag | – |

## `RpgQuestTracker.Objective`

```text
static final record RpgQuestTracker.Objective
```

Zählziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID (eindeutig je Stufe, ohne Punkt) |
| `target` | `int` | benötigter Zählerstand (`>= 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Objective(String id, int target)` | Prüft die Werte. | `id`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int target()` | – | – | – | – |

## `RpgQuestTracker.Quest`

```text
static final record RpgQuestTracker.Quest
```

Questdefinition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID (ohne Punkt) |
| `stages` | `List<RpgQuestTracker.Stage>` | Stufen in Reihenfolge (nicht leer) |
| `rewards` | `Map<String, Long>` | Belohnungen je Name (z. B. `gold`, `xp`) |
| `failLabel` | `String` | Label beim Scheitern (`null` = kein Hook) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quest(String id, List<RpgQuestTracker.Stage> stages, Map<String, Long> rewards, String failLabel)` | Kopiert und prüft die Werte. | `id`<br>`stages`<br>`rewards`<br>`failLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<RpgQuestTracker.Stage> stages()` | – | – | – | – |
| `Map<String, Long> rewards()` | – | – | – | – |
| `String failLabel()` | – | – | – | – |

## `RpgQuestTracker.Stage`

```text
static final record RpgQuestTracker.Stage
```

Queststufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectives` | `List<RpgQuestTracker.Objective>` | Ziele, die alle erfüllt sein müssen (nicht leer) |
| `advanceLabel` | `String` | Label beim Abschluss dieser Stufe (`null` = kein Hook) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage(List<RpgQuestTracker.Objective> objectives, String advanceLabel)` | Kopiert die Ziele. | `objectives`<br>`advanceLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<RpgQuestTracker.Objective> objectives()` | – | – | – | – |
| `String advanceLabel()` | – | – | – | – |

## `RpgQuestTracker.Status`

```text
static final enum RpgQuestTracker.Status
```

Status einer Quest.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INACTIVE` | Nicht angenommen. |
| `ACTIVE` | Angenommen und offen. |
| `COMPLETED` | Erfolgreich abgeschlossen. |
| `FAILED` | Gescheitert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RpgQuestTracker.Status[] values()` | – | – | – | – |
| `static RpgQuestTracker.Status valueOf(String name)` | – | `name` | – | – |

## `RpgTurnBattleSystem`

```text
final class RpgTurnBattleSystem
```

Rundenbasiertes Top-Down-RPG-Kampfmodul mit Elementar-Schwächen (`#3052`, `TOP_DOWN_RPG`): unterstützt physischen Angriff, Elementar-Magie, Gegenstands-Einsatz und geschwindigkeitsabhängige Fluchtchance auf Basis von `DamageType`, `DamageTypeMatrix` und `SeededRandom`. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RpgTurnBattleSystem(RpgTurnBattleSystem.Fighter hero, List<RpgTurnBattleSystem.Fighter> enemies, DamageTypeMatrix affinities, long seed)` | Erzeugt einen Rundenkampf. | `hero`: Spielerfigur<br>`enemies`: Gegnergruppe (nicht leer)<br>`affinities`: Elementar-Affinitätsmatrix<br>`seed`: deterministischer Zufalls-Seed (z. B. für Fluchtchancen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerSpell(RpgTurnBattleSystem.Spell spell)` | Registriert einen verfügbaren Zauber. | `spell`: Zauberdefinition | – | – |
| `void addItem(RpgTurnBattleSystem.Item item, int count)` | Fügt Gegenstände zum Kampfvorrat hinzu. | `item`: Gegenstandsdefinition<br>`count`: Anzahl (`>= 0`) | – | – |
| `int itemCount(String itemId)` | Liefert die verfügbare Menge eines Gegenstands. | `itemId`: Kennung | Anzahl | – |
| `RpgTurnBattleSystem.Fighter hero()` | Liefert den Helden. | – | Held | – |
| `List<RpgTurnBattleSystem.Fighter> enemies()` | Liefert die Gegnerliste in Einfügereihenfolge. | – | Gegnerliste | – |
| `RpgTurnBattleSystem.Fighter enemy(String enemyId)` | Liefert einen Gegner anhand seiner Kennung. | `enemyId`: Gegner-ID | Gegner | `IllegalArgumentException`: wenn unbekannt |
| `DamageTypeMatrix affinities()` | Liefert die hinterlegte Elementar-Matrix. | – | Matrix | – |
| `RpgTurnBattleSystem.BattleOutcome outcome()` | Liefert den aktuellen Kampfstatus. | – | Status | – |
| `int turn()` | Liefert die Anzahl abgeschlossener Spielzüge. | – | Zugzähler | – |
| `Map<String, RpgTurnBattleSystem.Spell> spells()` | Liefert alle registrierten Zauber. | – | unveränderliche Zauber-Map | – |
| `RpgTurnBattleSystem.DamagePreview previewDamage(int rawDamage, String targetId, DamageType damageType)` | Berechnet den Elementar-Schaden für beliebige `DamageType`-Arten anhand der `DamageTypeMatrix`. | `rawDamage`: Rohschaden (`>= 1`)<br>`targetId`: Ziel-Kennung<br>`damageType`: Schadenstyp | Schadensvorschau mit Multiplikator und Endschaden | – |
| `int fleeChancePercent()` | Berechnet die aktuelle Fluchtchance in Prozent (`15..95`) aus dem Geschwindigkeitsvergleich. | – | Fluchtchance in Prozent | – |
| `RpgTurnBattleSystem.TurnResult playerAttack(String targetId)` | Führt einen Standardangriff des Helden auf `targetId` aus. | `targetId`: Gegner-ID | Aktionsergebnis | – |
| `RpgTurnBattleSystem.TurnResult playerCastMagic(String spellId, String targetId)` | Wirkt einen registrierten Elementar-Zauber des Helden auf `targetId`. | `spellId`: Zauber-ID<br>`targetId`: Gegner-ID | Aktionsergebnis | – |
| `RpgTurnBattleSystem.TurnResult playerUseItem(String itemId)` | Nutzt einen Gegenstand aus dem Kampfvorrat zur Heilung von HP/MP des Helden. | `itemId`: Gegenstands-ID | Aktionsergebnis | – |
| `RpgTurnBattleSystem.TurnResult playerFlee()` | Versucht aus dem Kampf zu fliehen (deterministisch über `SeededRandom`). | – | Aktionsergebnis (`succeeded == true` bei gelungener Flucht) | – |
| `List<RpgTurnBattleSystem.TurnResult> enemyTurn()` | Führt die Gegenangriffe aller lebenden Gegner auf den Helden aus. | – | Ergebnisse der Gegnerzüge | – |
| `List<RpgTurnBattleSystem.TurnResult> executeRound(RpgTurnBattleSystem.ActionKind kind, String actionParam, String targetId)` | Führt eine Spieleraktion aus und lässt bei laufendem Kampf anschließend die Gegner handeln. | `kind`: Aktionsart<br>`actionParam`: Zauber- oder Item-ID (bei Angriff/Flucht ignoriert)<br>`targetId`: Ziel-ID (bei Item/Flucht ignoriert) | chronologische Ergebnisse der Runde | – |
| `void syncToState(StateStore state, String prefix)` | Überträgt die aktuellen Kampfwerte als primitive Schlüssel in einen `StateStore`. | `state`: Spielzustand<br>`prefix`: Schlüsselpräfix (z. B. `"battle_"`) | – | – |

## `RpgTurnBattleSystem.ActionKind`

```text
static final enum RpgTurnBattleSystem.ActionKind
```

Aktionsart einer Kampfrunde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Physischer oder waffenbasierter Angriff. |
| `MAGIC` | Elementarer Zauber gegen MP-Kosten. |
| `ITEM` | Einsatz eines Verbrauchsgegenstands. |
| `FLEE` | Fluchtversuch aus dem Kampf. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RpgTurnBattleSystem.ActionKind[] values()` | – | – | – | – |
| `static RpgTurnBattleSystem.ActionKind valueOf(String name)` | – | `name` | – | – |

## `RpgTurnBattleSystem.BattleOutcome`

```text
static final enum RpgTurnBattleSystem.BattleOutcome
```

Ausgangszustand des Kampfes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ONGOING` | Kampf läuft noch. |
| `VICTORY` | Alle Gegner wurden besiegt. |
| `DEFEAT` | Held wurde besiegt. |
| `FLED` | Held ist erfolgreich geflohen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RpgTurnBattleSystem.BattleOutcome[] values()` | – | – | – | – |
| `static RpgTurnBattleSystem.BattleOutcome valueOf(String name)` | – | `name` | – | – |

## `RpgTurnBattleSystem.DamagePreview`

```text
static final record RpgTurnBattleSystem.DamagePreview
```

Vorschau einer Elementar-Schadensberechnung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rawDamage` | `int` | Rohschaden vor Elementar-Faktor |
| `damageType` | `DamageType` | Schadenstyp |
| `affinity` | `DamageTypeMatrix.Affinity` | Affinität des Ziels |
| `multiplier` | `double` | angewendeter Multiplikator |
| `finalDamage` | `int` | berechneter Schaden (negativ bei Absorption = Heilung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DamagePreview(int rawDamage, DamageType damageType, DamageTypeMatrix.Affinity affinity, double multiplier, int finalDamage)` | – | `rawDamage`<br>`damageType`<br>`affinity`<br>`multiplier`<br>`finalDamage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int rawDamage()` | – | – | – | – |
| `DamageType damageType()` | – | – | – | – |
| `DamageTypeMatrix.Affinity affinity()` | – | – | – | – |
| `double multiplier()` | – | – | – | – |
| `int finalDamage()` | – | – | – | – |

## `RpgTurnBattleSystem.Fighter`

```text
static final class RpgTurnBattleSystem.Fighter
```

Teilnehmer eines Rundenkampfes (Held oder Gegner).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Fighter(String id, String name, int maxHp, int maxMp, int attack, int defense, int magic, int speed)` | Erzeugt einen Kämpfer mit physischem Standardangriff. | `id`: Kennung<br>`name`: Anzeigename<br>`maxHp`: maximale Lebenspunkte (`>= 1`)<br>`maxMp`: maximale Magiepunkte (`>= 0`)<br>`attack`: Angriffswert (`>= 1`)<br>`defense`: Verteidigungswert (`>= 0`)<br>`magic`: Magiewert (`>= 0`)<br>`speed`: Geschwindigkeit (`>= 1`) | – |
| `Fighter(String id, String name, int maxHp, int maxMp, int attack, int defense, int magic, int speed, DamageType weaponType)` | Erzeugt einen Kämpfer mit frei wählbarem Waffenschadenstyp. | `id`: Kennung<br>`name`: Anzeigename<br>`maxHp`: maximale Lebenspunkte (`>= 1`)<br>`maxMp`: maximale Magiepunkte (`>= 0`)<br>`attack`: Angriffswert (`>= 1`)<br>`defense`: Verteidigungswert (`>= 0`)<br>`magic`: Magiewert (`>= 0`)<br>`speed`: Geschwindigkeit (`>= 1`)<br>`weaponType`: Schadenstyp des Standardangriffs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die eindeutige Kennung. | – | ID | – |
| `String name()` | Liefert den Anzeigenamen. | – | Name | – |
| `int maxHp()` | Liefert die maximalen Lebenspunkte. | – | maximale HP | – |
| `int hp()` | Liefert die aktuellen Lebenspunkte. | – | HP | – |
| `void setHp(int hp)` | Setzt die aktuellen Lebenspunkte begrenzt auf `[0, maxHp]`. | `hp`: neue Lebenspunkte | – | – |
| `int maxMp()` | Liefert die maximalen Magiepunkte. | – | maximale MP | – |
| `int mp()` | Liefert die aktuellen Magiepunkte. | – | MP | – |
| `void setMp(int mp)` | Setzt die aktuellen Magiepunkte begrenzt auf `[0, maxMp]`. | `mp`: neue Magiepunkte | – | – |
| `int attack()` | Liefert den Angriffswert. | – | Angriff | – |
| `int defense()` | Liefert den Verteidigungswert. | – | Verteidigung | – |
| `int magic()` | Liefert den Magiewert. | – | Magie | – |
| `int speed()` | Liefert die Geschwindigkeit. | – | Geschwindigkeit | – |
| `DamageType weaponType()` | Liefert den Schadenstyp des Standardangriffs. | – | Schadenstyp | – |
| `boolean isAlive()` | Gibt an, ob der Kämpfer noch kampffähig ist. | – | `true` bei `hp > 0` | – |

## `RpgTurnBattleSystem.Item`

```text
static final record RpgTurnBattleSystem.Item
```

Verbrauchsgegenstand für den Kampf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `name` | `String` | Anzeigename |
| `healHp` | `int` | geheilte Lebenspunkte (`>= 0`) |
| `restoreMp` | `int` | wiederhergestellte Magiepunkte (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(String id, String name, int healHp, int restoreMp)` | Prüft die Eingaben. | `id`<br>`name`<br>`healHp`<br>`restoreMp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int healHp()` | – | – | – | – |
| `int restoreMp()` | – | – | – | – |

## `RpgTurnBattleSystem.Spell`

```text
static final record RpgTurnBattleSystem.Spell
```

Zauberdefinition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `name` | `String` | Anzeigename |
| `element` | `DamageType` | Schadenstyp des Zaubers |
| `mpCost` | `int` | MP-Kosten (`>= 0`) |
| `basePower` | `int` | Grundstärke (`>= 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Spell(String id, String name, DamageType element, int mpCost, int basePower)` | Prüft die Eingaben. | `id`<br>`name`<br>`element`<br>`mpCost`<br>`basePower` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `DamageType element()` | – | – | – | – |
| `int mpCost()` | – | – | – | – |
| `int basePower()` | – | – | – | – |

## `RpgTurnBattleSystem.TurnResult`

```text
static final record RpgTurnBattleSystem.TurnResult
```

Ergebnis einer einzelnen Kampfaktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actorId` | `String` | handelnde Figur |
| `kind` | `RpgTurnBattleSystem.ActionKind` | Aktionsart |
| `targetId` | `String` | Ziel-ID (bei Flucht gleich `actorId`) |
| `damageType` | `DamageType` | Schadenstyp (oder `null` bei Item/Flucht) |
| `multiplier` | `double` | Elementar-Multiplikator (`1.0` ohne Schadenswirkung) |
| `amount` | `int` | Schadens- oder Heilbetrag |
| `succeeded` | `boolean` | `true`, wenn die Aktion erfolgreich ausgeführt wurde |
| `outcome` | `RpgTurnBattleSystem.BattleOutcome` | Kampfstatus nach der Aktion |
| `message` | `String` | Kurzbeschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TurnResult(String actorId, RpgTurnBattleSystem.ActionKind kind, String targetId, DamageType damageType, double multiplier, int amount, boolean succeeded, RpgTurnBattleSystem.BattleOutcome outcome, String message)` | – | `actorId`<br>`kind`<br>`targetId`<br>`damageType`<br>`multiplier`<br>`amount`<br>`succeeded`<br>`outcome`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String actorId()` | – | – | – | – |
| `RpgTurnBattleSystem.ActionKind kind()` | – | – | – | – |
| `String targetId()` | – | – | – | – |
| `DamageType damageType()` | – | – | – | – |
| `double multiplier()` | – | – | – | – |
| `int amount()` | – | – | – | – |
| `boolean succeeded()` | – | – | – | – |
| `RpgTurnBattleSystem.BattleOutcome outcome()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `SeededRandom`

```text
final class SeededRandom
```

Gekapselter, deterministischer Zufallsgenerator auf Basis von SplitMix64 (`#4027`). Gleicher Seed ergibt auf jeder Plattform dieselbe Folge; der Zustand ist ein einzelnes `long` und damit trivial speicher- und wiederherstellbar. Unabhängige Teilströme entstehen über `derive(long, String)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SeededRandom(long seed)` | Erzeugt einen Generator. | `seed`: Seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SeededRandom derive(long seed, String label)` | Leitet einen unabhängigen, benannten Teilstrom ab (hängt nur von Seed und Name ab). | `seed`: Basis-Seed<br>`label`: Name des Teilstroms (z. B. `"loot"`) | neuer Generator | – |
| `static long mix64(long z)` | SplitMix64-Finalisierer (bijektive 64-Bit-Mischfunktion). | `z`: Eingabe | gemischter Wert | – |
| `long nextLong()` | Liefert den nächsten 64-Bit-Wert. | – | Zufallswert | – |
| `int nextInt(int bound)` | Liefert eine gleichverteilte Zahl in `[0, bound)` (ohne Modulo-Verzerrung, per Verwerfung). | `bound`: obere Grenze (`> 0`) | Zufallszahl | – |
| `int nextIntInclusive(int min, int max)` | Liefert eine gleichverteilte Zahl in `[min, max]`. | `min`: Untergrenze<br>`max`: Obergrenze (`>= min`) | Zufallszahl | – |
| `UUID nextUuid()` | Liefert eine UUID (Version 4, Variante IETF) aus zwei Zufallswerten. | – | deterministische UUID | – |
| `long state()` | Liefert den internen Zustand (zum Speichern). | – | Zustand | – |
| `long draws()` | Liefert die Anzahl bisheriger 64-Bit-Ziehungen. | – | Ziehungen | – |

## `SkillAction`

```text
interface SkillAction
```

Handler eines Skills (`#4025`); muss sich ausschließlich über den `CombatContext` auswirken.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void resolve(CombatContext context, CombatAction action)` | Löst die Aktion auf. | `context`: Kampfkontext<br>`action`: Aktion | – | – |

## `SlotInventory`

```text
final class SlotInventory implements InventoryContainer
```

Referenzimplementierung von `InventoryContainer` mit fester Slot-Anzahl, Stapelgrenzen aus der `ItemDefinition` und optionaler Gewichtsgrenze (`#4024`). Transaktionen arbeiten auf einer flachen Kopie des Slot-Arrays (Instanzen sind unveränderlich) und werden per optimistischer Versionsprüfung übernommen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SlotInventory(int slotCount, Supplier<UUID> idSource)` | Erzeugt ein Inventar ohne Gewichtsgrenze. | `slotCount`: Slot-Anzahl<br>`idSource`: Quelle für UUIDs abgespaltener Teilstapel (für Determinismus z. B. `SeededRandom#nextUuid()`) | – |
| `SlotInventory(int slotCount, double maxWeight, Supplier<UUID> idSource)` | Erzeugt ein Inventar. | `slotCount`: Slot-Anzahl (`> 0`)<br>`maxWeight`: Gewichtsgrenze (`> 0`, `Double#POSITIVE_INFINITY` = keine)<br>`idSource`: Quelle für UUIDs abgespaltener Teilstapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int slotCount()` | – | – | – | – |
| `ItemInstance slot(int index)` | – | `index` | – | – |
| `long version()` | – | – | – | – |
| `double weight()` | Liefert das aktuelle Gesamtgewicht. | – | Gewicht | – |
| `InventoryTransaction begin()` | – | – | – | – |

## `StackPolicy`

```text
final enum StackPolicy
```

Regel, wie sich eine erneute Anwendung desselben Buffs verhält (`#4033`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REFRESH` | Die bestehende Instanz wird nicht vervielfacht, ihre Laufzeit wird neu gestartet. |
| `STACK_INTENSITY` | Die bestehende Instanz erhöht ihre Intensität: Wert × Stapelanzahl, Laufzeit wird neu gestartet. |
| `INDEPENDENT` | Jede Anwendung erzeugt eine eigene, unabhängig ablaufende Instanz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StackPolicy[] values()` | – | – | – | – |
| `static StackPolicy valueOf(String name)` | – | `name` | – | – |

## `StatContainer`

```text
final class StatContainer
```

Hierarchische Attribut- und Stat-Pipeline (`#4022`). Jeder Stat besitzt einen Basiswert — konstant (`defineBase`) oder aus anderen Stats abgeleitet (`defineDerived`) — und eine Liste von `StatModifier`n in vier `ModifierLayer`n. Endwerte werden gecacht; das Hinzufügen/Entfernen eines Modifiers oder das Ändern eines Basiswerts markiert den Stat und transitiv alle von ihm abhängigen Stats als „dirty“. Zirkuläre Abhängigkeiten werden beim Definieren und spätestens bei der Auswertung erkannt und mit `IllegalStateException` abgelehnt. Die Auswertung ist deterministisch: Modifier werden je Schicht in Einfügereihenfolge summiert bzw. multipliziert. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatContainer()` | Erzeugt einen leeren Container. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void defineBase(String name, double base)` | Definiert (oder überschreibt) einen Stat mit konstantem Basiswert. | `name`: Stat-Name<br>`base`: Basiswert | – | – |
| `void setBase(String name, double base)` | Ändert den konstanten Basiswert eines Stats. | `name`: Stat-Name<br>`base`: neuer Basiswert | – | `IllegalArgumentException`: wenn der Stat unbekannt oder abgeleitet ist |
| `void defineDerived(String name, List<String> dependencies, StatContainer.DerivedFormula formula)` | Definiert (oder überschreibt) einen abgeleiteten Stat. Abhängigkeiten dürfen auf noch nicht definierte Stats zeigen (Vorwärtsreferenz); diese gelten bis zur Definition als 0. | `name`: Stat-Name<br>`dependencies`: Namen der Eingangs-Stats<br>`formula`: Formel für den Basiswert | – | `IllegalStateException`: wenn dadurch ein Abhängigkeitszyklus entstünde (der Container bleibt unverändert) |
| `void addModifier(String name, StatModifier modifier)` | Fügt einen Modifier hinzu und invalidiert den Stat samt Abhängigen. | `name`: Stat-Name<br>`modifier`: Modifier | – | – |
| `boolean removeModifier(String name, StatModifier modifier)` | Entfernt einen Modifier (erstes gleiches Vorkommen). | `name`: Stat-Name<br>`modifier`: Modifier | `true`, wenn er vorhanden war | – |
| `int removeModifiersFrom(String source)` | Entfernt alle Modifier einer Herkunft aus allen Stats. | `source`: Herkunft | Anzahl entfernter Modifier | – |
| `double get(String name)` | Liefert den (gecachten) Endwert eines Stats. | `name`: Stat-Name | Endwert | `IllegalStateException`: bei zirkulärer Abhängigkeit |
| `boolean has(String name)` | Liefert, ob der Stat definiert ist. | `name`: Stat-Name | `true`, wenn definiert | – |
| `boolean isDirty(String name)` | Liefert, ob der Cache des Stats ungültig ist. | `name`: Stat-Name | `true`, wenn eine Neuberechnung aussteht | – |
| `long evaluationCount()` | Liefert die Anzahl tatsächlich durchgeführter Stat-Neuberechnungen (für Cache-Tests). | – | Zähler | – |
| `List<StatModifier> modifiers(String name)` | Liefert die Modifier eines Stats in Einfügereihenfolge. | `name`: Stat-Name | unveränderliche Kopie | – |
| `static double applyLayers(double base, List<StatModifier> modifiers)` | Wendet die vier Schichten auf einen Basiswert an. | `base`: Basiswert<br>`modifiers`: Modifier in Einfügereihenfolge | Endwert | – |

## `StatContainer.DerivedFormula`

```text
static interface StatContainer.DerivedFormula
```

Formel eines abgeleiteten Basiswerts.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double compute(double[] inputs)` | Berechnet den Basiswert aus den Endwerten der Abhängigkeiten. | `inputs`: Endwerte in der Reihenfolge der deklarierten Abhängigkeiten | Basiswert | – |

## `StatCurve`

```text
final class StatCurve
```

Stat-Kurve für Level `{@value #MIN_LEVEL}` bis `{@value #MAX_LEVEL}` (`#4032`). Polynome und Exponentialfunktionen sowie stückweise lineare Lookup-Tabellen werden beim Erzeugen einmal in ein dichtes Array über alle Level ausgewertet. Danach ist `valueAt(int)` ein Array-Zugriff ohne Suche, also O(1) und unabhängig vom Level. Unveränderlich und thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_LEVEL` | `int` | `1` | Kleinstes unterstütztes Level. |
| `MAX_LEVEL` | `int` | `99` | Größtes unterstütztes Level. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatCurve polynomial(double... coefficients)` | Polynom `c0 + c1·L + c2·L² + …` (Horner-Schema). | `coefficients`: Koeffizienten, Index = Potenz von L (mindestens einer) | Kurve | – |
| `static StatCurve exponential(double scale, double rate, double offset)` | Exponentialfunktion `scale·e^(rate·L) + offset`. | `scale`: Skalierung<br>`rate`: Wachstumsrate je Level<br>`offset`: additiver Versatz | Kurve | – |
| `static StatCurve lookupTable(Map<Integer, Double> keyframes)` | Stückweise lineare Tabelle aus Stützpunkten; zwischen Stützpunkten linear interpoliert, außerhalb konstant. | `keyframes`: Stützpunkte `Level → Wert`, Level innerhalb `{@value #MIN_LEVEL}`..`{@value #MAX_LEVEL}` | Kurve | – |
| `double valueAt(int level)` | Liefert den Wert einer Kurve für ein Level. | `level`: Level (`{@value #MIN_LEVEL}`..`{@value #MAX_LEVEL}`) | Wert | `IllegalArgumentException`: bei Level außerhalb des Bereichs |

## `StatCurveRegistry`

```text
final class StatCurveRegistry
```

Registry benannter `StatCurve`s für Charakter- und Gegner-Basiswerte (`#4032`). Jede Kurve ist unter einer ID erreichbar, etwa `"hp.player"` oder `"attack.goblin"`. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatCurveRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String id, StatCurve curve)` | Registriert eine Kurve unter einer neuen ID. | `id`: eindeutige ID<br>`curve`: Kurve | – | `IllegalArgumentException`: wenn die ID bereits vergeben ist |
| `boolean contains(String id)` | Liefert, ob eine Kurve registriert ist. | `id`: Kurven-ID | `true`, wenn vorhanden | – |
| `double value(String id, int level)` | Wertet eine registrierte Kurve für ein Level aus. | `id`: Kurven-ID<br>`level`: Level (`{@value StatCurve#MIN_LEVEL}`..`{@value StatCurve#MAX_LEVEL}`) | Wert | `IllegalArgumentException`: bei unbekannter ID oder ungültigem Level |

## `StatModifier`

```text
final record StatModifier
```

Unveränderlicher Stat-Modifier (`#4022`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Herkunft (z. B. Item-UUID oder Buff-ID), dient zum gezielten Entfernen |
| `layer` | `ModifierLayer` | Schicht der Auswertung |
| `value` | `double` | Wert (bei Prozentschichten als Bruchteil, `0.25` = 25 %) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatModifier(String source, ModifierLayer layer, double value)` | Prüft die Komponenten. | `source`<br>`layer`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `ModifierLayer layer()` | – | – | – | – |
| `double value()` | – | – | – | – |

## `StatusEffectBoard`

```text
final class StatusEffectBoard
```

Verwaltung der Kampfzustände (`#4037`) mit Tick-Hooks. `onTurnStart(Combatant)` wendet Schaden über Zeit an, entscheidet über Aktionssperren und zählt die Dauer herunter. `onDamageTaken(Combatant, long)` beendet Schlaf sofort. Die aufrufende Kampf-Schleife muss diese Hooks an der passenden Stelle auslösen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusEffectBoard()` | Erzeugt ein leeres Board. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(Combatant target, StatusKind kind, int turns, long dotPerTurn)` | Wendet einen Zustand an. Erneute Anwendung verlängert die Dauer auf das Maximum aus alt und neu. | `target`: Ziel<br>`kind`: Zustand<br>`turns`: Dauer in Zügen (`>= 1`)<br>`dotPerTurn`: Schaden je Zugbeginn (nur für `StatusKind#BURN` und `StatusKind#BLEED`) | – | – |
| `StatusEffectBoard.TurnStart onTurnStart(Combatant target)` | Zugbeginn-Hook: wendet Schaden über Zeit an, bestimmt Aktionssperren und zählt die Dauer aller Zustände um einen Zug herunter. | `target`: Ziel | Aktionsfreigabe und zugefügter Schaden über Zeit | – |
| `boolean onDamageTaken(Combatant target, long amount)` | Schadens-Hook: beendet einen Schlaf sofort, sobald Schaden größer als null eintrifft. | `target`: Ziel<br>`amount`: eingehender Schaden | `true`, wenn ein Schlaf dadurch beendet wurde | – |
| `boolean has(Combatant target, StatusKind kind)` | Liefert, ob ein Zustand aktiv ist. | `target`: Ziel<br>`kind`: Zustand | `true`, wenn aktiv | – |
| `boolean canUseSkills(Combatant target)` | Liefert, ob das Ziel Skills einsetzen darf (kein Schweigen aktiv). | `target`: Ziel | `true`, wenn Skills erlaubt sind | – |

## `StatusEffectBoard.TurnStart`

```text
static final record StatusEffectBoard.TurnStart
```

Ergebnis des Zugbeginns.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actionAllowed` | `boolean` | `false`, wenn ein Stun oder Schlaf die Aktion sperrt |
| `dotDamage` | `long` | durch Schaden über Zeit zugefügter Schaden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TurnStart(boolean actionAllowed, long dotDamage)` | – | `actionAllowed`<br>`dotDamage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean actionAllowed()` | – | – | – | – |
| `long dotDamage()` | – | – | – | – |

## `StatusKind`

```text
final enum StatusKind
```

Konkrete Kampfzustände (`#4037`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BURN` | Brennen: Schaden über Zeit (DoT). |
| `BLEED` | Bluten: Schaden über Zeit (DoT). |
| `STUN` | Betäubung: überspringt die nächste Aktion. |
| `SLEEP` | Schlaf: überspringt Aktionen, bricht bei Schaden sofort ab. |
| `SILENCE` | Schweigen: verhindert Skills, Grundangriffe bleiben erlaubt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusKind[] values()` | – | – | – | – |
| `static StatusKind valueOf(String name)` | – | `name` | – | – |

## `StatusModifier`

```text
final record StatusModifier
```

Temporärer Stat-Modifier (`#4033`): wirkt als `StatModifier` auf einen Stat, solange seine Laufzeit läuft.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Buff-Kennung; gleiche Kennung betrifft die `StackPolicy` |
| `stat` | `String` | Name des betroffenen Stats in `StatContainer` |
| `layer` | `ModifierLayer` | Schicht des Modifiers |
| `value` | `double` | Wert des Modifiers (je Stapel) |
| `duration` | `double` | Laufzeit (`> 0`), in `unit` |
| `unit` | `DurationUnit` | Zeiteinheit der Laufzeit |
| `tags` | `Set<DispelCategory>` | Dispel-Kategorien, unveränderlich |
| `policy` | `StackPolicy` | Stapelregel bei erneuter Anwendung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusModifier(String id, String stat, ModifierLayer layer, double value, double duration, DurationUnit unit, Set<DispelCategory> tags, StackPolicy policy)` | Validiert die Parameter und kopiert die Tags. | `id`<br>`stat`<br>`layer`<br>`value`<br>`duration`<br>`unit`<br>`tags`<br>`policy` | `NullPointerException`: bei fehlenden Pflichtfeldern<br>`IllegalArgumentException`: wenn die Laufzeit nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String stat()` | – | – | – | – |
| `ModifierLayer layer()` | – | – | – | – |
| `double value()` | – | – | – | – |
| `double duration()` | – | – | – | – |
| `DurationUnit unit()` | – | – | – | – |
| `Set<DispelCategory> tags()` | – | – | – | – |
| `StackPolicy policy()` | – | – | – | – |

## `TacticalGridSolver`

```text
final class TacticalGridSolver
```

A\*-Pfadfindung und Reichweiten für rundenbasierte Raster-Taktik (`#3031`, `TURN_TACTICS`). Schritte kosten `Geländekosten(Zielfeld) * 10` gerade bzw. `* 14` diagonal. Diagonalschritte dürfen keine Hindernisecke schneiden. Gegner blockieren ihr Feld; alle acht Nachbarfelder eines Gegners sind Kontrollzone: Wer sie betritt, muss dort stehen bleiben (das Startfeld darf man verlassen). Die Heuristik ist die Oktil-Distanz mit Mindestkosten 1 und damit zulässig und konsistent. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STRAIGHT` | `int` | `10` | Kosten eines geraden Schritts auf Gelände mit Kosten 1. |
| `DIAGONAL` | `int` | `14` | Kosten eines diagonalen Schritts auf Gelände mit Kosten 1. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TacticalGridSolver(int width, int height)` | Erzeugt ein Raster mit Geländekosten 1. | `width`: Breite (`>= 1`)<br>`height`: Höhe (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTerrain(int x, int y, int value)` | Setzt die Geländekosten eines Felds. | `x`: Spalte<br>`y`: Zeile<br>`value`: Kosten `1..1000`, `0` für ein Hindernis | – | – |
| `void setEnemy(int x, int y, boolean present)` | Setzt oder entfernt einen Gegner samt Kontrollzone. | `x`: Spalte<br>`y`: Zeile<br>`present`: `true` = Gegner steht dort | – | – |
| `int width()` | Liefert die Rasterbreite. | – | Breite in Feldern | – |
| `int height()` | Liefert die Rasterhöhe. | – | Höhe in Feldern | – |
| `boolean isEnemy(int x, int y)` | Prüft, ob auf dem Feld ein Gegner steht. | `x`: Spalte<br>`y`: Zeile | `true`, wenn ein Gegner dort steht | – |
| `BitSet enemyMask()` | Liefert eine Kopie der Gegner-Bitmaske (`y * width + x`). | – | Bitmaske aller Gegnerpositionen | – |
| `BitSet zoneOfControlMask()` | Liefert eine Bitmaske aller Felder, die aktuell in einer gegnerischen Kontrollzone liegen. | – | Bitmaske der Kontrollzonen (`y * width + x`) | – |
| `void restoreEnemies(BitSet snapshot)` | Stellt die Gegnerbelegung und alle daraus abgeleiteten Kontrollzonen bitgenau aus einem Schnappschuss wieder her. | `snapshot`: zuvor mit `enemyMask()` erfasste Bitmaske | – | – |
| `boolean inZoneOfControl(int x, int y)` | Prüft, ob ein Feld in einer gegnerischen Kontrollzone liegt. | `x`: Spalte<br>`y`: Zeile | `true` in der Kontrollzone | – |
| `static int heuristic(TacticalGridSolver.Cell from, TacticalGridSolver.Cell to)` | Zulässige Diagonal-Heuristik (Oktil-Distanz bei Mindestkosten 1). | `from`: Start<br>`to`: Ziel | untere Schranke der Pfadkosten | – |
| `int stepCost(TacticalGridSolver.Cell from, TacticalGridSolver.Cell to)` | Kosten eines Einzelschritts auf ein Nachbarfeld, ohne Kontrollzonen-Regel. | `from`: Ausgangsfeld<br>`to`: Nachbarfeld | Kosten oder `-1`, wenn der Schritt nicht erlaubt ist | – |
| `TacticalGridSolver.Path findPath(TacticalGridSolver.Cell start, TacticalGridSolver.Cell goal)` | Sucht den günstigsten Pfad. | `start`: Startfeld<br>`goal`: Zielfeld | Pfad oder `null`, wenn das Ziel unerreichbar ist | – |
| `BitSet movementRange(TacticalGridSolver.Cell start, int budget)` | Berechnet alle Felder, die mit dem Bewegungsbudget erreichbar sind. | `start`: Startfeld<br>`budget`: Bewegungspunkte in Schrittkosten-Einheiten (`>= 0`) | Bitmenge über `y * width + x` | – |
| `BitSet attackRange(TacticalGridSolver.Cell start, int budget, int minRange, int maxRange)` | Berechnet alle Felder, die nach der Bewegung angegriffen werden können (Manhattan-Abstand im Intervall). Hindernisse sind keine Angriffsziele; eine Sichtlinienprüfung findet nicht statt. | `start`: Startfeld<br>`budget`: Bewegungspunkte<br>`minRange`: kleinste Angriffsreichweite (`>= 1`)<br>`maxRange`: größte Angriffsreichweite | Bitmenge über `y * width + x` | – |

## `TacticalGridSolver.Cell`

```text
static final record TacticalGridSolver.Cell
```

Rasterfeld.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | Spalte |
| `y` | `int` | Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cell(int x, int y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `TacticalGridSolver.Path`

```text
static final record TacticalGridSolver.Path
```

Gefundener Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cells` | `List<TacticalGridSolver.Cell>` | Felder von Start bis Ziel (beide inklusive) |
| `cost` | `int` | Summe der Schrittkosten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Path(List<TacticalGridSolver.Cell> cells, int cost)` | Kopiert die Felder. | `cells`<br>`cost` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TacticalGridSolver.Cell> cells()` | – | – | – | – |
| `int cost()` | – | – | – | – |

## `TacticalLineOfSight`

```text
final class TacticalLineOfSight
```

Deckungs- und Flankenbonus-Berechnung für `TURN_TACTICS` (`#3056`): nutzt symmetrisches Bresenham-Raycasting ohne Eck-Tunneling zur Bestimmung von Sichtlinie, voller/halber Deckung sowie +25&nbsp;% Flankenschaden. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLANK_MULTIPLIER` | `double` | `1.25` | Schadensmultiplikator bei Flankenangriff (+25 %). |
| `HALF_COVER_MULTIPLIER` | `double` | `0.75` | Schadensmultiplikator bei halber Deckung (-25 %). |
| `FULL_COVER_MULTIPLIER` | `double` | `0.5` | Schadensmultiplikator bei voller Deckung (-50 %). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TacticalLineOfSight(int width, int height)` | Erzeugt eine offene Deckungskarte. | `width`: Breite (`>= 1`)<br>`height`: Höhe (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Liefert die Rasterbreite. | – | Breite | – |
| `int height()` | Liefert die Rasterhöhe. | – | Höhe | – |
| `void setCover(int x, int y, TacticalLineOfSight.CoverType cover)` | Setzt den Deckungstyp einer Kachel. | `x`: Spalte<br>`y`: Zeile<br>`cover`: Deckungstyp | – | – |
| `TacticalLineOfSight.CoverType coverAt(int x, int y)` | Liefert den Deckungstyp einer Kachel. | `x`: Spalte<br>`y`: Zeile | Deckungstyp | – |
| `List<TacticalGridSolver.Cell> traceRay(TacticalGridSolver.Cell from, TacticalGridSolver.Cell to)` | Verfolgt den Bresenham-Strahl von `from` nach `to`. Durch kanonische Endpunktsortierung liefert `traceRay(a, b)` stets exakt die umgekehrte Zellenfolge von `traceRay(b, a)`. | `from`: Startfeld<br>`to`: Zielfeld | Zellen von `from` bis `to` (beide inklusive) | – |
| `boolean hasLineOfSight(TacticalGridSolver.Cell from, TacticalGridSolver.Cell to)` | Prüft, ob zwischen `from` und `to` eine freie Sichtlinie besteht. Die Prüfung ist streng symmetrisch (`hasLineOfSight(a, b) == hasLineOfSight(b, a)`) und verhindert diagonales Eck-Tunneling: Bei jedem Diagonalschritt blockieren zwei volle Deckungskacheln an den orthogonalen Ecknachbarn die Sichtlinie zuverlässig. | `from`: Ausgangsfeld<br>`to`: Zielfeld | `true` bei freier Sichtlinie | – |
| `TacticalLineOfSight.CoverType coverAgainst(TacticalGridSolver.Cell attacker, TacticalGridSolver.Cell target)` | Ermittelt die wirksame Deckung des Ziels gegen einen Angreifer anhand der Einfallsrichtung des Schussstrahls: Bei überwiegender Horizontal- oder Vertikalkomponente zählt die orthogonale Nachbarkachel des Ziels, durch deren Kante der Strahl eintritt; bei exakt diagonalem Einfall (`\|dx\| == \|dy\|`) zählt nur Deckung, die an beiden Ecknachbarn anliegt. | `attacker`: Position des Angreifers<br>`target`: Position des Ziels | wirksame Deckungsstufe (`CoverType#NONE`, `CoverType#HALF` oder `CoverType#FULL`) | – |
| `boolean isFlanking(TacticalGridSolver.Cell attacker, TacticalGridSolver.Cell target, TacticalLineOfSight.Facing targetFacing)` | Prüft, ob `attacker` das Ziel flankiert (+25 % Flankenschaden). Flankierung erfordert freie Sichtlinie und fehlende Deckung gegen den Angreifer sowie entweder einen Seiten-/Rückenangriff bezüglich `targetFacing` oder (bei `targetFacing == null`) das Umgehen einer benachbarten Deckung. | `attacker`: Position des Angreifers<br>`target`: Position des Ziels<br>`targetFacing`: Blickrichtung des Ziels (optional `null`) | `true` bei Flankenangriff | – |
| `TacticalLineOfSight.ShotEvaluation evaluateShot(TacticalGridSolver.Cell attacker, TacticalGridSolver.Cell target, TacticalLineOfSight.Facing targetFacing, int baseDamage)` | Bewertet Sichtlinie, Deckung, Flankierung und Endschaden eines Angriffs. | `attacker`: Angreiferfeld<br>`target`: Zielfeld<br>`targetFacing`: Blickrichtung des Ziels (optional `null`)<br>`baseDamage`: Basisschaden (`>= 1`) | vollständige Schussbewertung | – |

## `TacticalLineOfSight.CoverType`

```text
static final enum TacticalLineOfSight.CoverType
```

Deckungstyp einer Rasterkachel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Deckung, freie Sicht. |
| `HALF` | Halbe Deckung (niedriges Hindernis, blockiert keine Sichtlinie). |
| `FULL` | Volle Deckung (hohes Hindernis, blockiert Sichtlinien). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TacticalLineOfSight.CoverType[] values()` | – | – | – | – |
| `static TacticalLineOfSight.CoverType valueOf(String name)` | – | `name` | – | – |

## `TacticalLineOfSight.Facing`

```text
static final enum TacticalLineOfSight.Facing
```

Blickrichtung einer Einheit zur Flankenbestimmung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORTH` | Blick nach Norden (abnehmendes y). |
| `EAST` | Blick nach Osten (zunehmendes x). |
| `SOUTH` | Blick nach Süden (zunehmendes y). |
| `WEST` | Blick nach Westen (abnehmendes x). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TacticalLineOfSight.Facing[] values()` | – | – | – | – |
| `static TacticalLineOfSight.Facing valueOf(String name)` | – | `name` | – | – |
| `int dx()` | Horizontale Richtungskomponente. | – | `-1`, `0` oder `1` | – |
| `int dy()` | Vertikale Richtungskomponente. | – | `-1`, `0` oder `1` | – |

## `TacticalLineOfSight.ShotEvaluation`

```text
static final record TacticalLineOfSight.ShotEvaluation
```

Ergebnis einer Schuss- oder Angriffsbewertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineOfSight` | `boolean` | `true`, wenn freie Sichtlinie besteht |
| `cover` | `TacticalLineOfSight.CoverType` | Deckungsstufe des Ziels gegen den Angreifer |
| `flanking` | `boolean` | `true`, wenn ein Flankenangriff (+25 %) vorliegt |
| `damageMultiplier` | `double` | angewendeter Multiplikator (`0.0` ohne Sichtlinie) |
| `finalDamage` | `int` | resultierender Schaden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotEvaluation(boolean lineOfSight, TacticalLineOfSight.CoverType cover, boolean flanking, double damageMultiplier, int finalDamage)` | – | `lineOfSight`<br>`cover`<br>`flanking`<br>`damageMultiplier`<br>`finalDamage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean lineOfSight()` | – | – | – | – |
| `TacticalLineOfSight.CoverType cover()` | – | – | – | – |
| `boolean flanking()` | – | – | – | – |
| `double damageMultiplier()` | – | – | – | – |
| `int finalDamage()` | – | – | – | – |

## `TacticalMoveHistory`

```text
final class TacticalMoveHistory
```

Taktik-Kampf-Undo-System für reine Bewegungszüge in `TURN_TACTICS` (`#3055`): erlaubt das Zurücknehmen von Bewegungen, solange noch keine Angriffsaktion ausgeführt wurde. Nach dem Undo sind Aktionspunkte (AP), Einheitenposition und Kontrollzonen im `TacticalGridSolver` bitgenau im Vorzustand. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TacticalMoveHistory()` | Erzeugt eine leere Bewegungshistorie. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TacticalMoveHistory.GridSnapshot capture(TacticalGridSolver solver)` | Erfasst Gegnerbelegung und Kontrollzonen des `TacticalGridSolver` vor einem Bewegungsschritt. | `solver`: aktiver Raster-Solver | unveränderlicher Schnappschuss | – |
| `boolean recordMove(String unitId, int fromX, int fromY, int toX, int toY, int previousAp, int newAp, TacticalMoveHistory.GridSnapshot gridBefore)` | Zeichnet einen reinen Bewegungszug auf. Nach einer Angriffsaktion in demselben Zug werden keine rücknehmbaren Bewegungen mehr angenommen, bis `beginTurn()` aufgerufen wird. | `unitId`: Einheiten-ID<br>`fromX`: Ausgangsspalte<br>`fromY`: Ausgangszeile<br>`toX`: Zielspalte<br>`toY`: Zielzeile<br>`previousAp`: AP vor der Bewegung<br>`newAp`: AP nach der Bewegung<br>`gridBefore`: zuvor mit `capture(TacticalGridSolver)` erfasster Raster-Schnappschuss | `true`, wenn der Eintrag gespeichert wurde | – |
| `boolean recordMove(String unitId, int fromX, int fromY, int toX, int toY, int previousAp, int newAp, TacticalGridSolver solverBeforeMove)` | Zeichnet einen reinen Bewegungszug auf und erfasst den aktuellen Zustand des `solverBeforeMove` direkt als Vorzustand. | `unitId`: Einheiten-ID<br>`fromX`: Ausgangsspalte<br>`fromY`: Ausgangszeile<br>`toX`: Zielspalte<br>`toY`: Zielzeile<br>`previousAp`: AP vor der Bewegung<br>`newAp`: AP nach der Bewegung<br>`solverBeforeMove`: Solver im Zustand vor der Bewegung | `true`, wenn der Eintrag gespeichert wurde | – |
| `void lockOnAttack()` | Sperrt das Zurücknehmen nach Ausführung einer Angriffsaktion und leert die offene Bewegungshistorie. | – | – | – |
| `void beginTurn()` | Beginnt einen neuen Einheiten- oder Spielerzug: leert alte Einträge und hebt eine Angriffssperre auf. | – | – | – |
| `boolean canUndo()` | Gibt an, ob ein Bewegungszug zurückgenommen werden kann. | – | `true` bei vorhandenem Eintrag ohne aktive Angriffssperre | – |
| `boolean isLockedByAttack()` | Gibt an, ob das Undo im laufenden Zug durch eine Angriffsaktion gesperrt wurde. | – | `true` nach `lockOnAttack()` | – |
| `int depth()` | Liefert die Anzahl aktuell rücknehmbarer Bewegungsschritte. | – | Stapeltiefe | – |
| `Optional<TacticalMoveHistory.MoveEntry> peek()` | Liefert den zuletzt aufgezeichneten Bewegungszug ohne ihn zu entfernen. | – | oberster Eintrag oder leer | – |
| `Optional<TacticalMoveHistory.UndoResult> undo(TacticalGridSolver solver)` | Nimmt den letzten reinen Bewegungszug zurück und stellt die Kontrollzonen im `solver` bitgenau wieder her. | `solver`: Raster-Solver, dessen Belegung und Kontrollzonen wiederhergestellt werden | wiederhergestellte Werte oder `Optional#empty()`, wenn Undo nicht erlaubt/verfügbar ist | – |

## `TacticalMoveHistory.GridSnapshot`

```text
static final record TacticalMoveHistory.GridSnapshot
```

Unveränderlicher Schnappschuss des `TacticalGridSolver` vor einem Bewegungszug.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enemies` | `BitSet` | Gegner-Bitmaske vor der Bewegung |
| `zoneOfControl` | `BitSet` | Kontrollzonen-Bitmaske vor der Bewegung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridSnapshot(BitSet enemies, BitSet zoneOfControl)` | Erzeugt defensive Kopien der Bitmasken. | `enemies`<br>`zoneOfControl` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BitSet enemies()` | Liefert eine defensive Kopie der Gegner-Bitmaske. | – | Gegner-Bitmaske | – |
| `BitSet zoneOfControl()` | Liefert eine defensive Kopie der Kontrollzonen-Bitmaske. | – | Kontrollzonen-Bitmaske | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |

## `TacticalMoveHistory.MoveEntry`

```text
static final record TacticalMoveHistory.MoveEntry
```

Protokolleintrag eines einzelnen rücknehmbaren Bewegungszugs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `unitId` | `String` | Einheiten-Kennung |
| `fromX` | `int` | Ausgangsspalte |
| `fromY` | `int` | Ausgangszeile |
| `toX` | `int` | Zielspalte |
| `toY` | `int` | Zielzeile |
| `previousAp` | `int` | Aktionspunkte vor der Bewegung |
| `newAp` | `int` | Aktionspunkte nach der Bewegung |
| `gridBefore` | `TacticalMoveHistory.GridSnapshot` | Schnappschuss der Gegnerbelegung und Kontrollzonen vor der Bewegung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MoveEntry(String unitId, int fromX, int fromY, int toX, int toY, int previousAp, int newAp, TacticalMoveHistory.GridSnapshot gridBefore)` | Prüft die Angaben. | `unitId`<br>`fromX`<br>`fromY`<br>`toX`<br>`toY`<br>`previousAp`<br>`newAp`<br>`gridBefore` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String unitId()` | – | – | – | – |
| `int fromX()` | – | – | – | – |
| `int fromY()` | – | – | – | – |
| `int toX()` | – | – | – | – |
| `int toY()` | – | – | – | – |
| `int previousAp()` | – | – | – | – |
| `int newAp()` | – | – | – | – |
| `TacticalMoveHistory.GridSnapshot gridBefore()` | – | – | – | – |

## `TacticalMoveHistory.UndoResult`

```text
static final record TacticalMoveHistory.UndoResult
```

Wiederhergestellter Zustand nach einem erfolgreichen Undo.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `unitId` | `String` | zurückgesetzte Einheit |
| `restoredX` | `int` | wiederhergestellte Spalte |
| `restoredY` | `int` | wiederhergestellte Zeile |
| `restoredAp` | `int` | wiederhergestellte Aktionspunkte |
| `restoredZoneOfControl` | `BitSet` | wiederhergestellte Kontrollzonen-Bitmaske |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UndoResult(String unitId, int restoredX, int restoredY, int restoredAp, BitSet restoredZoneOfControl)` | Erzeugt eine defensive Kopie der Kontrollzonen-Bitmaske. | `unitId`<br>`restoredX`<br>`restoredY`<br>`restoredAp`<br>`restoredZoneOfControl` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BitSet restoredZoneOfControl()` | Liefert eine defensive Kopie der wiederhergestellten Kontrollzonen-Bitmaske. | – | Kontrollzonen-Bitmaske | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String unitId()` | – | – | – | – |
| `int restoredX()` | – | – | – | – |
| `int restoredY()` | – | – | – | – |
| `int restoredAp()` | – | – | – | – |

## `TacticalUtilityAi`

```text
final class TacticalUtilityAi
```

Utility-AI-Zugplaner für Taktik-Gegner in `TURN_TACTICS` (`#3057`): bewertet erreichbare Zielkacheln nach Schadenserwartung, eigener Deckung, Heilbedarf und Fokus-Feuer auf geschwächte Helden. Wählt bei gleichem Seed deterministisch denselben Zug. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TacticalUtilityAi()` | Erzeugt den Zugplaner mit Standardgewichtung. | – | – |
| `TacticalUtilityAi(TacticalUtilityAi.Weights weights)` | Erzeugt den Zugplaner mit eigener Gewichtung. | `weights`: Utility-Gewichte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<TacticalUtilityAi.MovePlan> evaluateMoves(TacticalUtilityAi.ActorState actor, List<TacticalUtilityAi.TargetState> enemies, List<TacticalUtilityAi.TargetState> allies, TacticalGridSolver solver, TacticalLineOfSight los, long seed)` | Bewertet alle erreichbaren freien Zielkacheln und liefert sie absteigend nach Nutzen sortiert zurück. | `actor`: handelnde Einheit<br>`enemies`: feindliche Ziele (aus Sicht des `actor`)<br>`allies`: verbündete Einheiten (ohne `actor` oder optional mit `actor`)<br>`solver`: Pfadfindungs- und Reichweitensolver<br>`los`: Sichtlinien- und Deckungskarte<br>`seed`: deterministischer Zufalls-Seed für Gleichstands-Auflösung | absteigend sortierte Liste aller bewerteten Züge | – |
| `TacticalUtilityAi.MovePlan chooseMove(TacticalUtilityAi.ActorState actor, List<TacticalUtilityAi.TargetState> enemies, List<TacticalUtilityAi.TargetState> allies, TacticalGridSolver solver, TacticalLineOfSight los, long seed)` | Wählt den am höchsten bewerteten deterministischen Zug. | `actor`: handelnde Einheit<br>`enemies`: feindliche Ziele<br>`allies`: verbündete Einheiten<br>`solver`: Pfadfindungs- und Reichweitensolver<br>`los`: Sichtlinien- und Deckungskarte<br>`seed`: deterministischer Zufalls-Seed | gewählter Zug | – |

## `TacticalUtilityAi.ActorState`

```text
static final record TacticalUtilityAi.ActorState
```

Zustand der planenden Einheit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Einheiten-Kennung |
| `x` | `int` | aktuelle Spalte |
| `y` | `int` | aktuelle Zeile |
| `hp` | `int` | aktuelle Lebenspunkte |
| `maxHp` | `int` | maximale Lebenspunkte (`>= 1`) |
| `attack` | `int` | Basisangriff (`>= 1`) |
| `range` | `int` | Angriffsreichweite in Manhattan-Feldern (`>= 1`) |
| `moveBudget` | `int` | Bewegungsbudget in Schrittkosten-Einheiten des `TacticalGridSolver` (`>= 0`) |
| `healPower` | `int` | Heilmenge bei Heilaktion (`>= 0`) |
| `canHeal` | `boolean` | `true`, wenn die Einheit heilen kann |
| `facing` | `TacticalLineOfSight.Facing` | aktuelle Blickrichtung (optional `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActorState(String id, int x, int y, int hp, int maxHp, int attack, int range, int moveBudget, int healPower, boolean canHeal, TacticalLineOfSight.Facing facing)` | Prüft die Pflichtangaben. | `id`<br>`x`<br>`y`<br>`hp`<br>`maxHp`<br>`attack`<br>`range`<br>`moveBudget`<br>`healPower`<br>`canHeal`<br>`facing` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int hp()` | – | – | – | – |
| `int maxHp()` | – | – | – | – |
| `int attack()` | – | – | – | – |
| `int range()` | – | – | – | – |
| `int moveBudget()` | – | – | – | – |
| `int healPower()` | – | – | – | – |
| `boolean canHeal()` | – | – | – | – |
| `TacticalLineOfSight.Facing facing()` | – | – | – | – |

## `TacticalUtilityAi.MovePlan`

```text
static final record TacticalUtilityAi.MovePlan
```

Bewerteter Zugvorschlag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `destination` | `TacticalGridSolver.Cell` | Zielkachel |
| `action` | `TacticalUtilityAi.PlanAction` | geplante Aktion |
| `targetId` | `String` | Ziel-ID bei Angriff/Heilung (sonst leer) |
| `score` | `double` | Gesamtwert |
| `damageScore` | `double` | Teilwert Schadenserwartung |
| `coverScore` | `double` | Teilwert eigene Deckung |
| `healScore` | `double` | Teilwert Heilbedarf |
| `focusScore` | `double` | Teilwert Fokus-Feuer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MovePlan(TacticalGridSolver.Cell destination, TacticalUtilityAi.PlanAction action, String targetId, double score, double damageScore, double coverScore, double healScore, double focusScore)` | – | `destination`<br>`action`<br>`targetId`<br>`score`<br>`damageScore`<br>`coverScore`<br>`healScore`<br>`focusScore` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TacticalGridSolver.Cell destination()` | – | – | – | – |
| `TacticalUtilityAi.PlanAction action()` | – | – | – | – |
| `String targetId()` | – | – | – | – |
| `double score()` | – | – | – | – |
| `double damageScore()` | – | – | – | – |
| `double coverScore()` | – | – | – | – |
| `double healScore()` | – | – | – | – |
| `double focusScore()` | – | – | – | – |

## `TacticalUtilityAi.PlanAction`

```text
static final enum TacticalUtilityAi.PlanAction
```

Gewählte Folgeaktion am Zielort.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Ziel angreifen. |
| `HEAL` | Sich selbst oder einen Verbündeten heilen. |
| `MOVE_ONLY` | Nur bewegen (z. B. Annäherung oder Deckung). |
| `WAIT` | Auf dem aktuellen Feld warten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TacticalUtilityAi.PlanAction[] values()` | – | – | – | – |
| `static TacticalUtilityAi.PlanAction valueOf(String name)` | – | `name` | – | – |

## `TacticalUtilityAi.TargetState`

```text
static final record TacticalUtilityAi.TargetState
```

Zustand einer gegnerischen oder verbündeten Zieleinheit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Einheiten-Kennung |
| `x` | `int` | Spalte |
| `y` | `int` | Zeile |
| `hp` | `int` | aktuelle Lebenspunkte |
| `maxHp` | `int` | maximale Lebenspunkte (`>= 1`) |
| `facing` | `TacticalLineOfSight.Facing` | Blickrichtung (optional `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetState(String id, int x, int y, int hp, int maxHp, TacticalLineOfSight.Facing facing)` | Prüft die Pflichtangaben. | `id`<br>`x`<br>`y`<br>`hp`<br>`maxHp`<br>`facing` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int hp()` | – | – | – | – |
| `int maxHp()` | – | – | – | – |
| `TacticalLineOfSight.Facing facing()` | – | – | – | – |

## `TacticalUtilityAi.Weights`

```text
static final record TacticalUtilityAi.Weights
```

Gewichtungsfaktoren der Utility-Bewertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `expectedDamage` | `double` | Gewicht der Schadenserwartung |
| `selfCover` | `double` | Gewicht der eigenen Deckung |
| `healNeed` | `double` | Gewicht des Heilbedarfs |
| `focusFire` | `double` | Gewicht für Fokus-Feuer auf geschwächte Ziele |
| `approach` | `double` | Gewicht der Annäherung außerhalb der Angriffsreichweite |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `TacticalUtilityAi.Weights` | – | Standardgewichtung für ausgewogene Taktik-Gegner. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Weights(double expectedDamage, double selfCover, double healNeed, double focusFire, double approach)` | – | `expectedDamage`<br>`selfCover`<br>`healNeed`<br>`focusFire`<br>`approach` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double expectedDamage()` | – | – | – | – |
| `double selfCover()` | – | – | – | – |
| `double healNeed()` | – | – | – | – |
| `double focusFire()` | – | – | – | – |
| `double approach()` | – | – | – | – |

## `TagValue`

```text
sealed interface TagValue
```

Typisierter, unveränderlicher NBT-artiger Wert für Affixe und benutzerdefinierte Instanzdaten (`#4023`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TagValue of(int value)` | Kurzform für `IntTag`. | `value`: Wert | Tag | – |
| `static TagValue of(long value)` | Kurzform für `LongTag`. | `value`: Wert | Tag | – |
| `static TagValue of(double value)` | Kurzform für `DoubleTag`. | `value`: Wert | Tag | – |
| `static TagValue of(boolean value)` | Kurzform für `BoolTag`. | `value`: Wert | Tag | – |
| `static TagValue of(String value)` | Kurzform für `StringTag`. | `value`: Wert | Tag | – |

## `TagValue.BoolTag`

```text
static final record TagValue.BoolTag implements TagValue
```

Wahrheitswert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `boolean` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoolTag(boolean value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean value()` | – | – | – | – |

## `TagValue.CompoundTag`

```text
static final record TagValue.CompoundTag implements TagValue
```

Schlüssel/Wert-Verbund mit sortierten Schlüsseln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `values` | `SortedMap<String, TagValue>` | Einträge |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `TagValue.CompoundTag` | – | Leerer Verbund. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompoundTag(SortedMap<String, TagValue> values)` | Kopiert die Einträge unveränderlich und sortiert. | `values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TagValue.CompoundTag with(String key, TagValue value)` | Liefert einen Verbund mit gesetztem Eintrag. | `key`: Schlüssel<br>`value`: Wert | neuer Verbund | – |
| `TagValue get(String key)` | Liefert einen Eintrag. | `key`: Schlüssel | Wert oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SortedMap<String, TagValue> values()` | – | – | – | – |

## `TagValue.DoubleTag`

```text
static final record TagValue.DoubleTag implements TagValue
```

Gleitkommazahl (bitgenau serialisiert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DoubleTag(double value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |

## `TagValue.IntTag`

```text
static final record TagValue.IntTag implements TagValue
```

32-Bit-Ganzzahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `int` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IntTag(int value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int value()` | – | – | – | – |

## `TagValue.ListTag`

```text
static final record TagValue.ListTag implements TagValue
```

Geordnete Liste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `values` | `List<TagValue>` | Elemente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ListTag(List<TagValue> values)` | Kopiert die Elemente unveränderlich. | `values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TagValue> values()` | – | – | – | – |

## `TagValue.LongTag`

```text
static final record TagValue.LongTag implements TagValue
```

64-Bit-Ganzzahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `long` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LongTag(long value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long value()` | – | – | – | – |

## `TagValue.StringTag`

```text
static final record TagValue.StringTag implements TagValue
```

Zeichenkette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `String` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StringTag(String value)` | Prüft den Wert. | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String value()` | – | – | – | – |

## `TalentTree`

```text
final class TalentTree
```

Talent- und Skill-Baum als DAG mit Abhängigkeiten, Rang-Limits, Punktkosten und Respec (`#4049`). Jeder Rang eines Talents addiert einen `ModifierLayer#FLAT`-Modifier auf den Stat des Talents im `StatContainer`; Quelle ist `"talent:<id>"`. Ein Knoten darf nur auf bereits registrierte Knoten verweisen, dadurch ist der Graph azyklisch. `respec()` entfernt alle Talent-Modifier und erstattet exakt die investierten Punkte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SOURCE_PREFIX` | `String` | `"talent:"` | Quelle der Stat-Modifier eines Talents beginnt mit diesem Präfix. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TalentTree(StatContainer stats, int startingPoints)` | Erzeugt einen Talentbaum. | `stats`: Stat-Container, auf den die Ränge wirken<br>`startingPoints`: verfügbare Startpunkte (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(TalentTree.Node node)` | Registriert einen Knoten. Vorgänger müssen bereits registriert sein und den geforderten Rang erreichen können. | `node`: Knoten | – | – |
| `boolean canInvest(String nodeId)` | Prüft, ob ein Rang gekauft werden kann. | `nodeId`: Knoten | `true`, wenn Vorgaben, Rang-Limit und Punkte passen | – |
| `boolean invest(String nodeId)` | Kauft einen Rang und wendet den Modifier an. | `nodeId`: Knoten | `true`, wenn der Rang gekauft wurde | – |
| `int respec()` | Setzt den Baum vollständig zurück: alle Talent-Modifier fallen weg, alle investierten Punkte werden erstattet. | – | erstattete Punkte | – |
| `int rank(String nodeId)` | Liefert den aktuellen Rang eines Knotens. | `nodeId`: Knoten | Rang (`0` = nicht gekauft) | – |
| `int availablePoints()` | Liefert die noch verfügbaren Punkte. | – | Punkte | – |
| `int spentPoints()` | Liefert die investierten Punkte. | – | Punkte | – |

## `TalentTree.Node`

```text
static final record TalentTree.Node
```

Talentknoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige ID |
| `maxRank` | `int` | Rang-Limit (`>= 1`) |
| `costPerRank` | `int` | Punktkosten je Rang (`>= 1`) |
| `requirement` | `TalentTree.Requirement` | Art der Vorgabenprüfung |
| `prerequisites` | `List<TalentTree.Prerequisite>` | Vorgaben; leer = immer verfügbar |
| `statName` | `String` | betroffener Stat im `StatContainer` |
| `valuePerRank` | `double` | FLAT-Wert je Rang |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String id, int maxRank, int costPerRank, TalentTree.Requirement requirement, List<TalentTree.Prerequisite> prerequisites, String statName, double valuePerRank)` | Prüft die Komponenten. | `id`<br>`maxRank`<br>`costPerRank`<br>`requirement`<br>`prerequisites`<br>`statName`<br>`valuePerRank` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int maxRank()` | – | – | – | – |
| `int costPerRank()` | – | – | – | – |
| `TalentTree.Requirement requirement()` | – | – | – | – |
| `List<TalentTree.Prerequisite> prerequisites()` | – | – | – | – |
| `String statName()` | – | – | – | – |
| `double valuePerRank()` | – | – | – | – |

## `TalentTree.Prerequisite`

```text
static final record TalentTree.Prerequisite
```

Vorgaben-Rang eines Vorgängerknotens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeId` | `String` | Vorgänger-ID |
| `minRank` | `int` | benötigter Rang (`>= 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Prerequisite(String nodeId, int minRank)` | Prüft die Komponenten. | `nodeId`<br>`minRank` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String nodeId()` | – | – | – | – |
| `int minRank()` | – | – | – | – |

## `TalentTree.Requirement`

```text
static final enum TalentTree.Requirement
```

Art der Abhängigkeitsprüfung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ANY` | `RequiresAny`: mindestens eine Vorgabe erfüllt. |
| `ALL` | `RequiresAll`: alle Vorgaben erfüllt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TalentTree.Requirement[] values()` | – | – | – | – |
| `static TalentTree.Requirement valueOf(String name)` | – | `name` | – | – |

## `TargetSelector`

```text
final class TargetSelector
```

Zielauswahl mit AoE-Geometrie und Freund-Feind-Filter (`#4040`). Der Ursprung ist die Position des Handelnden (Kegel, Linie, Reihe, Spalte) bzw. das Zentrum (Kreis). Der Ursprungs-Teilnehmer selbst wird nie ausgewählt. Der Freund-Feind-Filter bezieht sich auf das Team des Handelnden. Kegel (`Shape#CONE`) nutzt den vollen Öffnungswinkel in Grad; Linien (`Shape#LINE_PIERCE`) verwenden den Radius als Länge und die Breite als Gesamtbreite.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TargetSelector.Unit> select(TargetSelector.Query query, TargetSelector.Unit origin, double dirX, double dirY, List<TargetSelector.Unit> units)` | Wählt die Einheiten aus, die zu `query` passen. | `query`: Auswahlparameter<br>`origin`: Handelnder bzw. Zentrum des Effekts<br>`dirX`: X-Komponente der Blickrichtung (Kegel, Linie; wird normiert)<br>`dirY`: Y-Komponente der Blickrichtung<br>`units`: alle Teilnehmer auf dem Feld | ausgewählte Einheiten in Eingabereihenfolge | – |

## `TargetSelector.Query`

```text
static final record TargetSelector.Query
```

Auswahlparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `shape` | `TargetSelector.Shape` | Form |
| `targetId` | `String` | benanntes Ziel für `Shape#SINGLE_TARGET`, sonst `null` |
| `radius` | `double` | Radius bzw. Länge (`>= 0`) |
| `angleDegrees` | `double` | voller Öffnungswinkel für `Shape#CONE` in Grad (`0..360`) |
| `width` | `double` | Gesamtbreite für `Shape#LINE_PIERCE` (`>= 0`) |
| `relation` | `TargetSelector.Relation` | Freund-Feind-Filter |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Query(TargetSelector.Shape shape, String targetId, double radius, double angleDegrees, double width, TargetSelector.Relation relation)` | Prüft die Komponenten. | `shape`<br>`targetId`<br>`radius`<br>`angleDegrees`<br>`width`<br>`relation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TargetSelector.Shape shape()` | – | – | – | – |
| `String targetId()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `double angleDegrees()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `TargetSelector.Relation relation()` | – | – | – | – |

## `TargetSelector.Relation`

```text
static final enum TargetSelector.Relation
```

Freund-Feind-Filter relativ zum Team des Handelnden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENEMIES` | Nur Teams ungleich dem Handelnden. |
| `ALLIES` | Nur das Team des Handelnden. |
| `ANY` | Keine Einschränkung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetSelector.Relation[] values()` | – | – | – | – |
| `static TargetSelector.Relation valueOf(String name)` | – | `name` | – | – |

## `TargetSelector.Shape`

```text
static final enum TargetSelector.Shape
```

Geometrische Form der Auswahl.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINGLE_TARGET` | Genau ein benanntes Ziel. |
| `ALL_ENEMIES` | Alle Gegner ohne Geometrie. |
| `ROW` | Alle Einheiten mit gleicher Zeile (y-Koordinate). |
| `COLUMN` | Alle Einheiten mit gleicher Spalte (x-Koordinate). |
| `CIRCLE` | Alle Einheiten innerhalb des Radius um den Ursprung. |
| `CONE` | Alle Einheiten innerhalb von Radius und Öffnungswinkel. |
| `LINE_PIERCE` | Alle Einheiten entlang einer Linie der Länge `radius` und Breite `width`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetSelector.Shape[] values()` | – | – | – | – |
| `static TargetSelector.Shape valueOf(String name)` | – | `name` | – | – |

## `TargetSelector.Unit`

```text
static final record TargetSelector.Unit
```

Teilnehmer mit Position auf dem Spielfeld.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige ID |
| `team` | `int` | Team-Nummer |
| `x` | `double` | X-Koordinate |
| `y` | `double` | Y-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unit(String id, int team, double x, double y)` | Prüft die Komponenten. | `id`<br>`team`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int team()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `TransactionLedger`

```text
final class TransactionLedger
```

Deterministischer Ökonomie- und RNG-Transaktionsbus (`#4027`). Loot-Rolls, Crafting-Ergebnisse und Händlerkäufe laufen ausschließlich hierüber: Zufall stammt aus gekapselten, benannten `SeededRandom`-Strömen (`loot`, `craft`, `ids`), Bestandsänderungen aus atomaren `InventoryTransaction`s, und jeder Versuch — auch ein abgelehnter — wird als `LedgerEntry` mit verkettetem Hash protokolliert. Anti-Exploit: `verify()` prüft die Hash-Kette und gleicht Wallet und Inventar gegen die Summe aller gebuchten Deltas ab; Änderungen am Bestand vorbei am Ledger fallen dadurch auf. `snapshotBytes()` liefert den Endzustand kanonisch als `KST2`-Bytes (`KStateV2Codec`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransactionLedger(long seed, ItemRegistry registry, int slotCount)` | Erzeugt einen Ledger mit eigenem Inventar. | `seed`: Seed aller Zufallsströme<br>`registry`: Item-Registry<br>`slotCount`: Slots des Inventars | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Wallet wallet()` | Liefert die Geldbörse (nur lesend verwenden; Änderungen ausschließlich über den Ledger). | – | Geldbörse | – |
| `SlotInventory inventory()` | Liefert das Inventar (nur lesend verwenden; Änderungen ausschließlich über den Ledger). | – | Inventar | – |
| `List<LedgerEntry> entries()` | Liefert alle Einträge. | – | unveränderliche Liste | – |
| `long headHash()` | Liefert den Hash des letzten Eintrags. | – | Kettenkopf | – |
| `LedgerEntry grant(String currency, long amount, String reason)` | Schreibt Geld gut (Startkapital, Belohnungen). | `currency`: Währung<br>`amount`: Betrag<br>`reason`: Grund | Eintrag | – |
| `LedgerEntry purchase(MerchantOffer offer)` | Kauft ein Händlerangebot (atomar: Geld und Ware oder nichts). | `offer`: Angebot | Eintrag | – |
| `LedgerEntry rollLoot(LootTable table)` | Würfelt eine Loot-Tabelle aus (atomar: alles oder — bei vollem Inventar — nichts; der Zufall ist trotzdem verbraucht, damit Wiederholungsversuche keinen neuen Wurf erzwingen können). | `table`: Tabelle | Eintrag | – |
| `LedgerEntry craft(Recipe recipe)` | Führt einen Crafting-Versuch aus (atomar; bei Misserfolg sind die Zutaten verbraucht). | `recipe`: Rezept | Eintrag | – |
| `boolean verify()` | Prüft Hash-Kette und Bestandskonsistenz. | – | `true`, wenn Kette intakt und Wallet/Inventar exakt den gebuchten Deltas entsprechen | – |
| `byte[] snapshotBytes()` | Liefert den kanonischen Endzustand (Wallet, Inventar inkl. UUIDs und Instanzdaten, Ledger-Kopf, Ziehungen der Zufallsströme) als `KST2`-Bytes. | – | bitgenau vergleichbare Bytes | – |

## `Wallet`

```text
final class Wallet
```

Geldbörse mit ganzzahligen Beträgen je Währung (`#4027`); Beträge können nie negativ werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Wallet()` | Erzeugt eine leere Geldbörse. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long balance(String currency)` | Liefert den Kontostand. | `currency`: Währung | Betrag (`0`, wenn unbekannt) | – |
| `void credit(String currency, long amount)` | Schreibt einen Betrag gut. | `currency`: Währung<br>`amount`: Betrag (`>= 0`) | – | – |
| `boolean debit(String currency, long amount)` | Bucht einen Betrag ab. | `currency`: Währung<br>`amount`: Betrag (`>= 0`) | `true`, wenn gedeckt (sonst unverändert) | – |
| `Map<String, Long> balances()` | Liefert alle Kontostände sortiert nach Währung. | – | unveränderliche Kopie | – |

## `WorldInteractableMap`

```text
final class WorldInteractableMap
```

Kachel-Trigger- und Schatztruhen-Persistenz für `TOP_DOWN_RPG` (`#3053`): speichert geöffnete Truhen, umgelegte Hebel, besiegte Minibosse und Kachel-Auslöser eindeutig je Map-ID und Koordinate direkt im `StateStore`. Dadurch überleben sämtliche Zustände sowohl Map-Wechsel als auch Save/Load (`.ksav`) und Rollback dauerhaft. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldInteractableMap(StateStore state)` | Erzeugt eine Persistenzkarte auf Basis des gegebenen `StateStore`. | `state`: Spielzustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(WorldInteractableMap.Interactable interactable)` | Registriert ein interaktives Objekt an `(mapId, x, y)`. | `interactable`: Objektdefinition | – | `IllegalArgumentException`: wenn die Koordinate auf dieser Karte bereits belegt ist |
| `void registerChest(String mapId, int x, int y, String rewardId)` | Registriert eine Schatztruhe. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile<br>`rewardId`: Inhalt/Belohnung | – | – |
| `void registerLever(String mapId, int x, int y, String targetId)` | Registriert einen umschaltbaren Hebel. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile<br>`targetId`: Zielkennung (z. B. Tor) | – | – |
| `void registerMiniboss(String mapId, int x, int y, String bossId)` | Registriert einen einmalig besiegbaren Miniboss. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile<br>`bossId`: Miniboss-Kennung | – | – |
| `void registerTileTrigger(String mapId, int x, int y, String triggerId, boolean oneShot)` | Registriert einen Kachel-Trigger. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile<br>`triggerId`: Auslöser-Kennung<br>`oneShot`: `true` für einmalige Auslösung | – | – |
| `void enterMap(String mapId)` | Wechselt die aktive Karte im `StateStore`, ohne gespeicherte Objektzustände zu verändern. | `mapId`: neue Kartenkennung | – | – |
| `String activeMap()` | Liefert die zuletzt betretene Kartenkennung. | – | Kartenkennung oder leerer String | – |
| `WorldInteractableMap.TriggerResult interact(String mapId, int x, int y)` | Löst die Interaktion an `(mapId, x, y)` aus. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile | Interaktionsergebnis | – |
| `boolean markConsumed(String mapId, int x, int y)` | Markiert ein Objekt (z. B. nach einem gewonnenen Miniboss-Kampf) dauerhaft als verbraucht. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile | `true`, wenn sich der Zustand von offen auf verbraucht geändert hat | – |
| `boolean isChestOpened(String mapId, int x, int y)` | Prüft, ob eine Schatztruhe an dieser Koordinate bereits geöffnet wurde. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile | `true`, wenn die Truhe geleert ist | – |
| `boolean isLeverActive(String mapId, int x, int y)` | Prüft, ob ein Hebel an dieser Koordinate umgelegt (aktiv) ist. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile | `true`, wenn aktiv | – |
| `boolean isMinibossDefeated(String mapId, int x, int y)` | Prüft, ob ein Miniboss an dieser Koordinate bereits besiegt wurde. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile | `true`, wenn besiegt | – |
| `boolean isStateActive(String mapId, int x, int y)` | Prüft den gespeicherten booleschen Zustand einer Koordinate auf `mapId`. | `mapId`: Kartenkennung<br>`x`: Spalte<br>`y`: Zeile | `true`, wenn geöffnet/aktiv/besiegt/ausgelöst | – |
| `List<WorldInteractableMap.Interactable> interactablesOnMap(String mapId)` | Liefert alle registrierten Objekte auf einer Karte in Registrierungsreihenfolge. | `mapId`: Kartenkennung | Liste der Objekte | – |
| `List<WorldInteractableMap.Interactable> remainingOnMap(String mapId)` | Liefert alle noch nicht verbrauchten (offenen) Objekte auf einer Karte. | `mapId`: Kartenkennung | offene Objekte | – |

## `WorldInteractableMap.Interactable`

```text
static final record WorldInteractableMap.Interactable
```

Definition eines interaktiven Objekts auf einer Karte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mapId` | `String` | Kartenkennung |
| `x` | `int` | Kachel-Spalte |
| `y` | `int` | Kachel-Zeile |
| `kind` | `WorldInteractableMap.InteractableKind` | Objektart |
| `rewardId` | `String` | Belohnungs- oder Zielkennung |
| `oneShot` | `boolean` | `true` für einmalige Auslösung (bei Truhen und Minibossen stets `true`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Interactable(String mapId, int x, int y, WorldInteractableMap.InteractableKind kind, String rewardId, boolean oneShot)` | Prüft und normalisiert die Angaben. | `mapId`<br>`x`<br>`y`<br>`kind`<br>`rewardId`<br>`oneShot` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WorldInteractableMap.TileKey key()` | Liefert den eindeutigen Kachelschlüssel. | – | Schlüssel aus Map-ID und Koordinate | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String mapId()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `WorldInteractableMap.InteractableKind kind()` | – | – | – | – |
| `String rewardId()` | – | – | – | – |
| `boolean oneShot()` | – | – | – | – |

## `WorldInteractableMap.InteractableKind`

```text
static final enum WorldInteractableMap.InteractableKind
```

Art eines interaktiven Welt-Objekts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHEST` | Schatztruhe (einmalig öffnend, bleibt dauerhaft geleert). |
| `LEVER` | Hebel (schaltbar zwischen aktiv und inaktiv, Zustand bleibt erhalten). |
| `MINIBOSS` | Miniboss (einmalig besiegbar, erscheint nach Sieg nicht erneut). |
| `TILE_TRIGGER` | Kachel-Auslöser (einmalig oder wiederholbar). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldInteractableMap.InteractableKind[] values()` | – | – | – | – |
| `static WorldInteractableMap.InteractableKind valueOf(String name)` | – | `name` | – | – |

## `WorldInteractableMap.TileKey`

```text
static final record WorldInteractableMap.TileKey
```

Eindeutiger Schlüssel aus Kartenkennung und Rasterkoordinate.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mapId` | `String` | Kartenkennung (ohne Punkt) |
| `x` | `int` | Kachel-Spalte |
| `y` | `int` | Kachel-Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileKey(String mapId, int x, int y)` | Prüft die Kartenkennung. | `mapId`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String mapId()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `WorldInteractableMap.TriggerResult`

```text
static final record WorldInteractableMap.TriggerResult
```

Ergebnis einer Interaktion mit einer Kachel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `triggered` | `boolean` | `true`, wenn die Aktion ausgelöst wurde |
| `alreadyConsumed` | `boolean` | `true`, wenn ein einmaliges Objekt bereits verbraucht war |
| `kind` | `WorldInteractableMap.InteractableKind` | Objektart (oder `null`, wenn an dieser Koordinate kein Objekt registriert ist) |
| `rewardId` | `String` | Belohnungs- oder Zielkennung |
| `activeState` | `boolean` | neuer boolescher Zustand (geöffnet/besiegt/umgelegt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerResult(boolean triggered, boolean alreadyConsumed, WorldInteractableMap.InteractableKind kind, String rewardId, boolean activeState)` | – | `triggered`<br>`alreadyConsumed`<br>`kind`<br>`rewardId`<br>`activeState` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean triggered()` | – | – | – | – |
| `boolean alreadyConsumed()` | – | – | – | – |
| `WorldInteractableMap.InteractableKind kind()` | – | – | – | – |
| `String rewardId()` | – | – | – | – |
| `boolean activeState()` | – | – | – | – |
