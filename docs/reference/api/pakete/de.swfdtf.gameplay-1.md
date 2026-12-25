# `de.swfdtf.gameplay`: AbstractGenreSubsystem bis StatusEffectBoard

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AbstractGenreSubsystem`

```text
abstract class AbstractGenreSubsystem implements GenreSubsystem
```

Basisklasse der Genre-Module (`#3024`): erzwingt den Lebenszyklus, verwaltet Tick-Zähler und den modul-eigenen `SeededRandom`-Teilstrom. Unterklassen implementieren nur die Spielregeln.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String id()` | – | – | – | – |
| `final String dslModule()` | – | – | – | – |
| `final GenreLifecycle lifecycle()` | – | – | – | – |
| `final void initialize(long seed)` | – | `seed` | – | – |
| `final void tick()` | – | – | – | – |
| `final String execute(String command, List<String> args)` | – | `command`<br>`args` | – | – |
| `final List<List<String>> suggestedCommands()` | – | – | – | – |
| `final SortedMap<String, String> snapshot()` | – | – | – | – |
| `final void dispose()` | – | – | – | – |

## `ActionDispatcher`

```text
final class ActionDispatcher
```

Zentraler Action-Dispatcher der `CombatEngine` für beide Modi (`#4025`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionDispatcher()` | Erzeugt einen leeren Dispatcher. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ActionDispatcher register(String skillId, SkillAction handler)` | Registriert einen Handler. | `skillId`: Skill-ID<br>`handler`: Handler | dieser Dispatcher | – |
| `boolean has(String skillId)` | Liefert, ob ein Handler registriert ist. | `skillId`: Skill-ID | `true`, wenn vorhanden | – |
| `void dispatch(CombatContext context, CombatAction action)` | Leitet eine Aktion an ihren Handler weiter. | `context`: Kontext<br>`action`: Aktion | – | `IllegalArgumentException`: bei unbekanntem Skill |

## `AtbTimeline`

```text
final class AtbTimeline
```

Initiative- und ATB-Zeitleiste mit Vorschau der nächsten Züge (`#4039`). Jeder Teilnehmer füllt seine Leiste mit `speed × Modifikator` Einheiten je Zeiteinheit; bei `CombatEngine#ATB_THRESHOLD` ist er am Zug. Ändert ein Modifikator (z. B. `TimeModifier#HASTE`) die Rate, wird die verbleibende Zeit bis zum Zug sofort aus dem aktuellen Füllstand neu berechnet; die Vorschau spiegelt das ohne weiteren Aufruf wider.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtbTimeline()` | Erzeugt eine leere Zeitleiste bei Zeit `0`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(String id, double speed)` | Registriert einen Teilnehmer mit leerer Leiste. | `id`: eindeutige Teilnehmer-ID<br>`speed`: Geschwindigkeit (`> 0`) | – | – |
| `void setModifier(String id, AtbTimeline.TimeModifier modifier)` | Setzt den Zeitmodifikator eines Teilnehmers. Der bisherige Füllstand bleibt erhalten; die Restzeit richtet sich ab sofort nach der neuen Rate. | `id`: Teilnehmer<br>`modifier`: neuer Modifikator | – | – |
| `double time()` | Liefert die aktuelle Zeit (Zeitpunkt des letzten Zuges). | – | Zeit | – |
| `List<AtbTimeline.Turn> preview(int count)` | Liefert die Vorschau der nächsten Züge, ohne den Zustand zu verändern. | `count`: Anzahl Züge | die nächsten Züge in Reihenfolge | – |
| `AtbTimeline.Turn next()` | Führt den nächsten Zug aus und setzt den Füllstand des Teilnehmers zurück. | – | der ausgeführte Zug | `IllegalStateException`: wenn keine Teilnehmer registriert sind |

## `AtbTimeline.TimeModifier`

```text
static final enum AtbTimeline.TimeModifier
```

Zeitmodifikator eines Teilnehmers. Der Faktor multipliziert die Füllrate.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Normale Geschwindigkeit. |
| `HASTE` | Beschleunigt (`Haste`): Faktor 1,5. |
| `SLOW` | Verlangsamt (`Slow`): Faktor 0,5. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AtbTimeline.TimeModifier[] values()` | – | – | – | – |
| `static AtbTimeline.TimeModifier valueOf(String name)` | – | `name` | – | – |
| `double factor()` | Liefert den Geschwindigkeitsfaktor. | – | Faktor | – |

## `AtbTimeline.Turn`

```text
static final record AtbTimeline.Turn
```

Ein Zug in der Zeitleiste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actorId` | `String` | Teilnehmer |
| `time` | `double` | Zeitpunkt, zu dem der Teilnehmer am Zug ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Turn(String actorId, double time)` | Prüft die Komponenten. | `actorId`<br>`time` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String actorId()` | – | – | – | – |
| `double time()` | – | – | – | – |

## `AttackFrameEvaluator`

```text
final class AttackFrameEvaluator
```

Frame-Auswertung eines Angriffs (`#4038`). Treffer sind nur während `AttackFrameTimeline.Phase#ACTIVE` möglich, und jedes Ziel wird pro `hitId` höchstens einmal getroffen, auch über mehrere aktive Frames. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttackFrameEvaluator(String hitId, AttackFrameTimeline timeline)` | Erzeugt einen Auswerter für einen Angriff. | `hitId`: Kennung des Angriffs<br>`timeline`: Frame-Gliederung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<AttackHit> evaluate(int frame, CollisionShape hitbox, List<Hurtbox> targets)` | Wertet einen Frame aus und liefert neu entstandene Treffer. | `frame`: Frame-Index<br>`hitbox`: Hitbox des Angriffs in diesem Frame<br>`targets`: gegnerische Hurtboxen | neue Treffer in diesem Frame (leer außerhalb der Active-Phase) | – |

## `AttackFrameTimeline`

```text
final record AttackFrameTimeline
```

Zeitliche Gliederung eines Angriffs (`#4038`) in `Phase#STARTUP`, `Phase#ACTIVE` und `Phase#RECOVERY` Frames. Frame `0` ist der erste Frame des Angriffs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startup` | `int` | Anzahl der Startup-Frames (`>= 0`) |
| `active` | `int` | Anzahl der Active-Frames (`>= 0`) |
| `recovery` | `int` | Anzahl der Recovery-Frames (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttackFrameTimeline(int startup, int active, int recovery)` | Validiert die Frame-Anzahlen. | `startup`<br>`active`<br>`recovery` | `IllegalArgumentException`: bei negativen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int totalFrames()` | Liefert die Gesamtdauer in Frames. | – | Startup + Active + Recovery | – |
| `AttackFrameTimeline.Phase phaseAt(int frame)` | Liefert die Phase eines Frames. | `frame`: Frame-Index (`>= 0`) | Phase | `IllegalArgumentException`: bei negativem Frame |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startup()` | – | – | – | – |
| `int active()` | – | – | – | – |
| `int recovery()` | – | – | – | – |

## `AttackFrameTimeline.Phase`

```text
static final enum AttackFrameTimeline.Phase
```

Phase eines Frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STARTUP` | Vorlauf: keine Treffer möglich. |
| `ACTIVE` | Aktive Phase: Treffer möglich. |
| `RECOVERY` | Nachlauf: keine Treffer möglich. |
| `FINISHED` | Nach dem Angriff. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AttackFrameTimeline.Phase[] values()` | – | – | – | – |
| `static AttackFrameTimeline.Phase valueOf(String name)` | – | `name` | – | – |

## `AttackHit`

```text
final record AttackHit
```

Ein registrierter Treffer (`#4038`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hitId` | `String` | Kennung des Angriffs |
| `targetId` | `String` | getroffenes Ziel |
| `frame` | `int` | Frame des Treffers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttackHit(String hitId, String targetId, int frame)` | – | `hitId`<br>`targetId`<br>`frame` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String hitId()` | – | – | – | – |
| `String targetId()` | – | – | – | – |
| `int frame()` | – | – | – | – |

## `BuffManager`

```text
final class BuffManager
```

Buff- und Debuff-Manager (`#4033`) über einem `StatContainer`. Jede aktive Instanz legt genau einen `StatModifier` unter einer eigenen Quellenkennung im Container ab. Ablauf oder `dispel(DispelCategory)` entfernen diesen Modifier über `StatContainer#removeModifiersFrom` und hinterlassen keine Spuren. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BuffManager(StatContainer stats)` | Erzeugt einen Manager für den angegebenen Stat-Container. | `stats`: Stat-Container der betroffenen Entität | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String apply(StatusModifier modifier)` | Wendet einen temporären Modifier an und beachtet dabei die `StackPolicy` gegenüber gleichen Kennungen. | `modifier`: Modifier | Quellenkennung der betroffenen Instanz | – |
| `void tick(double seconds)` | Reduziert die Laufzeit aller Sekunden-Effekte und entfernt abgelaufene Instanzen. | `seconds`: vergangene Zeit (`>= 0`) | – | – |
| `void endRound()` | Beendet eine Runde: reduziert die Laufzeit aller Runden-Effekte um eins und entfernt abgelaufene Instanzen. | – | – | – |
| `int dispel(DispelCategory category)` | Entfernt alle aktiven Instanzen, deren Tags die Kategorie enthalten, rückstandslos. | `category`: Dispel-Kategorie | Anzahl entfernter Instanzen | – |
| `int count(String id)` | Liefert die Anzahl aktiver Instanzen einer Buff-Kennung. | `id`: Buff-Kennung | Anzahl | – |
| `int activeCount()` | Liefert die Gesamtzahl aktiver Instanzen. | – | Anzahl | – |

## `Camera2D`

```text
final class Camera2D
```

Unabhängige 2D-Kamera (Mittelpunkt in Weltkoordinaten und Zoom) für den Splitscreen (`#3037`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera2D()` | Erzeugt eine Kamera im Ursprung mit Zoom 1. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void lookAt(double centerX, double centerY)` | Zentriert die Kamera. | `centerX`: Welt-x<br>`centerY`: Welt-y | – | – |
| `void setZoom(double value)` | Setzt den Zoom. | `value`: Zoom (`> 0`) | – | – |
| `double x()` | Mittelpunkt x. | – | x | – |
| `double y()` | Mittelpunkt y. | – | y | – |
| `double zoom()` | Zoom. | – | Zoom | – |

## `CardCombatEngine`

```text
final class CardCombatEngine
```

Deckbuilder-Kampf mit vier Kartenzonen und geordneter Effekt-Pipeline (`#3039`). Invariante nach jedem Effekt: `draw + hand + discard + exhaust == deckSize`. Eine gespielte Karte bleibt während ihrer Effekte in der Hand (und ist von Hand-Effekten ausgenommen) und wandert danach ab. Erzeugte Karten erhöhen `deckSize` ausdrücklich. Schaden: bei `WEAK` des Angreifers × 3/4, dann bei `VULNERABLE` des Ziels × 3/2 (abgerundet), zuerst gegen `BLOCK`. `POISON` wirkt zu Zugbeginn am Block vorbei und sinkt um 1. `WEAK`/`VULNERABLE` sinken am Rundenende; vom Gegner gerade erst auf den Spieler gelegte Stapel erst eine Runde später.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ENERGY_PER_TURN` | `int` | `3` | Energie je Spielerzug. |
| `DRAW_PER_TURN` | `int` | `5` | Karten je Zugbeginn. |
| `HAND_LIMIT` | `int` | `10` | Größte Handgröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CardCombatEngine(List<CardCombatEngine.Card> deck, int playerHp, int enemyHp, long seed, Consumer<CardCombatEngine.Effect> afterEffect)` | Startet einen Kampf und den ersten Spielerzug. | `deck`: Deck (nicht leer)<br>`playerHp`: Lebenspunkte Spieler<br>`enemyHp`: Lebenspunkte Gegner<br>`seed`: Zufallsseed<br>`afterEffect`: wird nach jedem angewandten Karteneffekt aufgerufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean play(int handIndex)` | Spielt eine Handkarte. | `handIndex`: Position in der Hand | `false`, wenn Energie fehlt oder der Kampf vorbei ist | – |
| `void endTurn(int enemyAttack, CardCombatEngine.Apply enemyDebuff)` | Beendet den Spielerzug: Hand ablegen, Gegnerzug (Block verfällt, Gift, Angriff, Statuswirkung), Rundenende, neuer Spielerzug. | `enemyAttack`: Grundschaden des Gegnerangriffs (`>= 0`)<br>`enemyDebuff`: Status, den der Gegner auf den Spieler legt, oder `null` | – | – |
| `int count(CardCombatEngine.Pile pile)` | Anzahl Karten in einer Zone. | `pile`: Zone | Anzahl | – |
| `List<CardCombatEngine.Card> cards(CardCombatEngine.Pile pile)` | Karten einer Zone. | `pile`: Zone | Karten in Reihenfolge | – |
| `int deckSize()` | Gesamtzahl der Karten im Kampf. | – | Deckgröße | – |
| `int energy()` | Verfügbare Energie. | – | Energie | – |
| `int hp(CardCombatEngine.Side side)` | Lebenspunkte. | `side`: Seite | Lebenspunkte | – |
| `int stacks(CardCombatEngine.Side side, CardCombatEngine.Status status)` | Status-Stapel. | `side`: Seite<br>`status`: Status | Stapel | – |
| `CardCombatEngine.Outcome outcome()` | Ausgang des Kampfs. | – | Ausgang | – |

## `CardCombatEngine.Apply`

```text
static final record CardCombatEngine.Apply implements CardCombatEngine.Effect
```

Status auf eine Seite legen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `side` | `CardCombatEngine.Side` | Ziel |
| `status` | `CardCombatEngine.Status` | Status |
| `stacks` | `int` | Stapel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Apply(CardCombatEngine.Side side, CardCombatEngine.Status status, int stacks)` | – | `side`<br>`status`<br>`stacks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CardCombatEngine.Side side()` | – | – | – | – |
| `CardCombatEngine.Status status()` | – | – | – | – |
| `int stacks()` | – | – | – | – |

## `CardCombatEngine.Card`

```text
static final record CardCombatEngine.Card
```

Kartendefinition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `cost` | `int` | Energiekosten |
| `exhausts` | `boolean` | wird nach dem Spielen entfernt |
| `effects` | `List<CardCombatEngine.Effect>` | Effekte in Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Card(String id, int cost, boolean exhausts, List<CardCombatEngine.Effect> effects)` | Kopiert die Effekte. | `id`<br>`cost`<br>`exhausts`<br>`effects` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int cost()` | – | – | – | – |
| `boolean exhausts()` | – | – | – | – |
| `List<CardCombatEngine.Effect> effects()` | – | – | – | – |

## `CardCombatEngine.Create`

```text
static final record CardCombatEngine.Create implements CardCombatEngine.Effect
```

Neue Karte in die Ablage erzeugen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `card` | `CardCombatEngine.Card` | Karte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Create(CardCombatEngine.Card card)` | – | `card` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CardCombatEngine.Card card()` | – | – | – | – |

## `CardCombatEngine.Damage`

```text
static final record CardCombatEngine.Damage implements CardCombatEngine.Effect
```

Angriff.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `amount` | `int` | Grundschaden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Damage(int amount)` | – | `amount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int amount()` | – | – | – | – |

## `CardCombatEngine.Discard`

```text
static final record CardCombatEngine.Discard implements CardCombatEngine.Effect
```

Zufällige Handkarten ablegen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `count` | `int` | Anzahl |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Discard(int count)` | – | `count` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int count()` | – | – | – | – |

## `CardCombatEngine.Draw`

```text
static final record CardCombatEngine.Draw implements CardCombatEngine.Effect
```

Karten ziehen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `count` | `int` | Anzahl |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draw(int count)` | – | `count` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int count()` | – | – | – | – |

## `CardCombatEngine.Effect`

```text
static sealed interface CardCombatEngine.Effect
```

Karteneffekt.

## `CardCombatEngine.Exhaust`

```text
static final record CardCombatEngine.Exhaust implements CardCombatEngine.Effect
```

Zufällige Handkarten aus dem Spiel entfernen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `count` | `int` | Anzahl |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Exhaust(int count)` | – | `count` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int count()` | – | – | – | – |

## `CardCombatEngine.Outcome`

```text
static final enum CardCombatEngine.Outcome
```

Ausgang.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ONGOING` | Läuft. |
| `WON` | Gegner besiegt. |
| `LOST` | Spieler besiegt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CardCombatEngine.Outcome[] values()` | – | – | – | – |
| `static CardCombatEngine.Outcome valueOf(String name)` | – | `name` | – | – |

## `CardCombatEngine.Pile`

```text
static final enum CardCombatEngine.Pile
```

Kartenzone.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DRAW` | Nachziehstapel. |
| `HAND` | Hand. |
| `DISCARD` | Ablage. |
| `EXHAUST` | Aus dem Spiel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CardCombatEngine.Pile[] values()` | – | – | – | – |
| `static CardCombatEngine.Pile valueOf(String name)` | – | `name` | – | – |

## `CardCombatEngine.Side`

```text
static final enum CardCombatEngine.Side
```

Kampfseite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAYER` | Spieler. |
| `ENEMY` | Gegner. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CardCombatEngine.Side[] values()` | – | – | – | – |
| `static CardCombatEngine.Side valueOf(String name)` | – | `name` | – | – |

## `CardCombatEngine.Status`

```text
static final enum CardCombatEngine.Status
```

Status-Effekte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BLOCK` | Fängt Schaden ab, verfällt zum eigenen Zugbeginn. |
| `VULNERABLE` | Erlittener Schaden × 3/2. |
| `WEAK` | Ausgeteilter Schaden × 3/4. |
| `POISON` | Schaden zu Zugbeginn. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CardCombatEngine.Status[] values()` | – | – | – | – |
| `static CardCombatEngine.Status valueOf(String name)` | – | `name` | – | – |

## `CollisionShape`

```text
sealed interface CollisionShape
```

Kollisionsform für Hitboxen und Hurtboxen (`#4038`): achsenparallele Box oder Kreis. Berührung ohne gemeinsame Fläche zählt nicht als Überlappung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean overlaps(CollisionShape a, CollisionShape b)` | Prüft, ob sich zwei Formen mit gemeinsamer Fläche überlappen. | `a`: erste Form<br>`b`: zweite Form | `true`, wenn sich die Flächen überlappen | – |

## `CollisionShape.Box`

```text
static final record CollisionShape.Box implements CollisionShape
```

Achsenparallele Box (AABB).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | linke Kante |
| `y` | `double` | obere Kante |
| `width` | `double` | Breite (`> 0`) |
| `height` | `double` | Höhe (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(double x, double y, double width, double height)` | Validiert die Abmessungen. | `x`<br>`y`<br>`width`<br>`height` | `IllegalArgumentException`: wenn Breite oder Höhe nicht positiv sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |

## `CollisionShape.Circle`

```text
static final record CollisionShape.Circle implements CollisionShape
```

Kreis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cx` | `double` | Mittelpunkt x |
| `cy` | `double` | Mittelpunkt y |
| `radius` | `double` | Radius (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Circle(double cx, double cy, double radius)` | Validiert den Radius. | `cx`<br>`cy`<br>`radius` | `IllegalArgumentException`: wenn der Radius nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double cx()` | – | – | – | – |
| `double cy()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `CombatAction`

```text
final record CombatAction
```

Konkrete Kampfaktion (`#4025`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actorId` | `String` | Akteur |
| `skillId` | `String` | Skill (Schlüssel im `ActionDispatcher`) |
| `targetId` | `String` | Ziel |
| `actorActionIndex` | `int` | wievielte Aktion des Akteurs (0-basiert); bestimmt den Zufallsstrom der Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CombatAction(String actorId, String skillId, String targetId, int actorActionIndex)` | Prüft die Komponenten. | `actorId`<br>`skillId`<br>`targetId`<br>`actorActionIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String actorId()` | – | – | – | – |
| `String skillId()` | – | – | – | – |
| `String targetId()` | – | – | – | – |
| `int actorActionIndex()` | – | – | – | – |

## `Combatant`

```text
final class Combatant
```

Kampfteilnehmer (`#4025`) mit `StatContainer` (Stats `HP`, `ATTACK`, `DEFENSE`, `SPEED`), aktuellen Lebenspunkten als Ganzzahl und Statuseffekten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HP` | `String` | `"hp"` | Stat-Name der maximalen Lebenspunkte. |
| `ATTACK` | `String` | `"attack"` | Stat-Name des Angriffs. |
| `DEFENSE` | `String` | `"defense"` | Stat-Name der Verteidigung. |
| `SPEED` | `String` | `"speed"` | Stat-Name der Geschwindigkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Combatant(String id, int team, long maxHp, double attack, double defense, double speed)` | Erzeugt einen Teilnehmer mit Basis-Stats. | `id`: eindeutige ID<br>`team`: Team-Nummer<br>`maxHp`: maximale Lebenspunkte<br>`attack`: Angriff<br>`defense`: Verteidigung<br>`speed`: Geschwindigkeit (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die ID. | – | ID | – |
| `int team()` | Liefert das Team. | – | Team-Nummer | – |
| `StatContainer stats()` | Liefert die Stats. | – | Stat-Container | – |
| `long stat(String name)` | Liefert einen Stat-Endwert ganzzahlig abgerundet. | `name`: Stat-Name | Wert | – |
| `long hp()` | Liefert die aktuellen Lebenspunkte. | – | Lebenspunkte | – |
| `void setHp(long value)` | Setzt die Lebenspunkte (begrenzt auf `0..maxHp`). | `value`: neue Lebenspunkte | – | – |
| `boolean alive()` | Liefert, ob der Teilnehmer kampffähig ist. | – | `true`, wenn `hp > 0` | – |
| `SortedSet<String> statuses()` | Liefert die aktiven Statuseffekte (sortiert, unveränderlich). | – | Statuseffekte | – |
| `boolean addStatus(String status)` | Fügt einen Statuseffekt hinzu. | `status`: Name | `true`, wenn neu | – |
| `boolean removeStatus(String status)` | Entfernt einen Statuseffekt. | `status`: Name | `true`, wenn vorhanden | – |
| `int actionCount()` | Liefert die Anzahl bisher ausgeführter Aktionen. | – | Aktionen | – |

## `CombatContext`

```text
interface CombatContext
```

Sicht der Skill-Handler auf den laufenden Kampf (`#4025`). Identisch in beiden `CombatMode`s, damit derselbe `SkillAction`-Handler modusunabhängig dieselben Ergebnisse liefert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Combatant combatant(String id)` | Liefert einen Teilnehmer. | `id`: ID | Teilnehmer | – |
| `List<Combatant> combatants()` | Liefert alle Teilnehmer in ID-Reihenfolge. | – | Teilnehmer | – |
| `SeededRandom random(CombatAction action)` | Liefert den deterministischen Zufallsstrom einer Aktion; er hängt nur vom Kampf-Seed, dem Akteur und dessen Aktionsindex ab, nicht vom Modus oder der globalen Reihenfolge. | `action`: Aktion | eigener Generator | – |
| `void dealDamage(CombatAction action, Combatant target, long amount, boolean critical)` | Fügt Schaden zu und protokolliert ihn. | `action`: auslösende Aktion<br>`target`: Ziel<br>`amount`: Schaden (`>= 0`)<br>`critical`: kritischer Treffer | – | – |
| `void applyStatus(CombatAction action, Combatant target, String status)` | Setzt einen Statuseffekt und protokolliert ihn. | `action`: auslösende Aktion<br>`target`: Ziel<br>`status`: Statuseffekt | – | – |

## `CombatEngine`

```text
final class CombatEngine
```

Entkoppelte Kampf-State-Machine (`#4025`) mit den Phasen `CombatPhase#SETUP`, `CombatPhase#TURN_OR_TICK`, `CombatPhase#ACTION_RESOLVE`, `CombatPhase#CHECK_VICTORY` und `CombatPhase#CLEANUP`. Nur die Akteursauswahl in `TURN_OR_TICK` hängt vom `CombatMode` ab: rundenbasiert über eine Initiative-Queue, im ATB-Modus über feste Ticks, die je Teilnehmer eine Leiste um seine Geschwindigkeit füllen. Die Auflösung läuft in beiden Modi über denselben `ActionDispatcher` und denselben `CombatContext`. Determinismus: Gleichstände werden über die Teilnehmer-ID aufgelöst; der Zufall einer Aktion stammt aus `SeededRandom#derive(long, String)` über Seed, Akteur und Aktionsindex. Der ATB-Tick ist eine reine Ganzzahl-Zählung und kann von jedem Fixed-Step-Loop (z. B. `core.DeterministicGameLoop`) getrieben werden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ATB_THRESHOLD` | `long` | `1000` | Leistenstand, ab dem ein Teilnehmer im ATB-Modus handeln darf. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CombatEngine(CombatMode mode, long seed, ActionDispatcher dispatcher, CombatEngine.ActionSelector selector, List<Combatant> participants)` | Erzeugt eine Engine. | `mode`: Modus<br>`seed`: Kampf-Seed<br>`dispatcher`: Action-Dispatcher<br>`selector`: Aktionswahl<br>`participants`: Teilnehmer (eindeutige IDs) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CombatPhase phase()` | Liefert die aktuelle Phase. | – | Phase | – |
| `CombatMode mode()` | Liefert den Modus. | – | Modus | – |
| `CombatContext context()` | Liefert den Kontext (z. B. für Tests oder UI). | – | Kontext | – |
| `long time()` | Liefert die aktuelle Zeit (Runde bzw. ATB-Tick). | – | Zeit | – |
| `CombatPhase step()` | Führt genau einen Phasenübergang aus. | – | neue Phase | – |
| `CombatEngine.CombatResult run(int maxActions)` | Läuft bis `CombatPhase#FINISHED` oder bis zur Aktionsgrenze. | `maxActions`: maximale Anzahl Aktionen | Ergebnis | – |

## `CombatEngine.ActionSelector`

```text
static interface CombatEngine.ActionSelector
```

Entscheidet, was ein handlungsbereiter Teilnehmer tut (KI oder Spielereingabe).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CombatEngine.Intent choose(CombatContext context, Combatant actor)` | Wählt eine Aktion. | `context`: Kontext<br>`actor`: handelnder Teilnehmer | Absicht | – |

## `CombatEngine.CombatResult`

```text
static final record CombatEngine.CombatResult
```

Ergebnis eines Kampfes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `winningTeam` | `int` | siegreiches Team oder `-1` (Unentschieden/Abbruch) |
| `events` | `List<CombatEvent>` | Ereignisprotokoll |
| `finalHp` | `Map<String, Long>` | Lebenspunkte je Teilnehmer (nach ID sortiert) |
| `statuses` | `Map<String, SortedSet<String>>` | Statuseffekte je Teilnehmer (nach ID sortiert) |
| `actions` | `int` | Anzahl aufgelöster Aktionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CombatResult(int winningTeam, List<CombatEvent> events, Map<String, Long> finalHp, Map<String, SortedSet<String>> statuses, int actions)` | – | `winningTeam`<br>`events`<br>`finalHp`<br>`statuses`<br>`actions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int winningTeam()` | – | – | – | – |
| `List<CombatEvent> events()` | – | – | – | – |
| `Map<String, Long> finalHp()` | – | – | – | – |
| `Map<String, SortedSet<String>> statuses()` | – | – | – | – |
| `int actions()` | – | – | – | – |

## `CombatEngine.Intent`

```text
static final record CombatEngine.Intent
```

Wahl einer Aktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `skillId` | `String` | Skill |
| `targetId` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Intent(String skillId, String targetId)` | – | `skillId`<br>`targetId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String skillId()` | – | – | – | – |
| `String targetId()` | – | – | – | – |

## `CombatEvent`

```text
final record CombatEvent
```

Protokolleintrag einer aufgelösten Wirkung (`#4025`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `long` | Runde (rundenbasiert) bzw. Tick (ATB) — modusabhängig |
| `actorId` | `String` | Akteur |
| `skillId` | `String` | Skill |
| `targetId` | `String` | Ziel |
| `damage` | `long` | verursachter Schaden (`0` für reine Statuswirkungen) |
| `critical` | `boolean` | kritischer Treffer |
| `targetHpAfter` | `long` | Lebenspunkte des Ziels danach |
| `status` | `String` | gesetzter Statuseffekt oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CombatEvent(long time, String actorId, String skillId, String targetId, long damage, boolean critical, long targetHpAfter, String status)` | – | `time`<br>`actorId`<br>`skillId`<br>`targetId`<br>`damage`<br>`critical`<br>`targetHpAfter`<br>`status` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CombatEvent withoutTime()` | Liefert eine modusunabhängige Darstellung (ohne Zeitstempel) zum Vergleich zwischen Modi. | – | Kopie mit `time = 0` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long time()` | – | – | – | – |
| `String actorId()` | – | – | – | – |
| `String skillId()` | – | – | – | – |
| `String targetId()` | – | – | – | – |
| `long damage()` | – | – | – | – |
| `boolean critical()` | – | – | – | – |
| `long targetHpAfter()` | – | – | – | – |
| `String status()` | – | – | – | – |

## `CombatMode`

```text
final enum CombatMode
```

Ablaufmodus der `CombatEngine` (`#4025`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TURN_BASED` | Rundenbasiert: Initiative-Queue je Runde (Geschwindigkeit absteigend, ID aufsteigend). |
| `ATB` | Active-Time-Battle/Echtzeit: feste Ticks füllen Leisten um die Geschwindigkeit; voll = handlungsbereit. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CombatMode[] values()` | – | – | – | – |
| `static CombatMode valueOf(String name)` | – | `name` | – | – |

## `CombatPhase`

```text
final enum CombatPhase
```

Phasen der `CombatEngine`-State-Machine (`#4025`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SETUP` | Initialisierung (Lebenspunkte, Initiative/ATB-Leisten). |
| `TURN_OR_TICK` | Nächsten Akteur bestimmen: Initiative-Queue (rundenbasiert) oder ATB-Ticks. |
| `ACTION_RESOLVE` | Aktion wählen und über den `ActionDispatcher` auflösen. |
| `CHECK_VICTORY` | Sieg/Niederlage prüfen. |
| `CLEANUP` | Aufräumen (Statuseffekte beenden, Ergebnis einfrieren). |
| `FINISHED` | Kampf beendet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CombatPhase[] values()` | – | – | – | – |
| `static CombatPhase valueOf(String name)` | – | `name` | – | – |

## `CoopLobbySubsystem`

```text
final class CoopLobbySubsystem extends AbstractGenreSubsystem
```

Co-op-Lobby-Modul (`#3024`, DSL-Modul `netcode`): transportunabhängige Lobby-Zustandsmaschine `OPEN → COUNTDOWN → IN_GAME`. Sobald mindestens `MIN_PLAYERS` Spieler beigetreten und alle bereit sind, läuft ein Countdown über `COUNTDOWN_TICKS` Ticks; ein Austritt oder „nicht bereit“ bricht ihn ab. Befehle: `join <spieler>`, `leave <spieler>`, `ready <spieler> <true|false>`, `finish` (Partie beenden, zurück zu `OPEN`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_PLAYERS` | `int` | `2` | Mindestspielerzahl. |
| `MAX_PLAYERS` | `int` | `4` | Höchstspielerzahl. |
| `COUNTDOWN_TICKS` | `int` | `30` | Countdown-Länge in Ticks. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoopLobbySubsystem()` | Erzeugt das Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CoopLobbySubsystem.State state()` | Liefert den Lobby-Zustand. | – | Zustand | – |

## `CoopLobbySubsystem.State`

```text
static final enum CoopLobbySubsystem.State
```

Lobby-Zustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPEN` | Lobby offen. |
| `COUNTDOWN` | Countdown läuft. |
| `IN_GAME` | Partie läuft. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopLobbySubsystem.State[] values()` | – | – | – | – |
| `static CoopLobbySubsystem.State valueOf(String name)` | – | `name` | – | – |

## `CoopSplitScreenDirector`

```text
final class CoopSplitScreenDirector
```

Splitscreen-Kameras und Input-Router für zwei lokale Spieler (`#3037`). Viewports sind ganzzahlige, halboffene Rechtecke, die die Zielfläche lückenlos und überlappungsfrei kacheln. Jeder Spieler hat eine eigene `Camera2D`, ein eigenes Eingabeprofil und einen eigenen Tastenzustand; ein Gerät bzw. eine Taste kann nur einem Spieler gehören.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoopSplitScreenDirector(int width, int height)` | Erzeugt den Director. | `width`: Zielbreite (`>= 2`)<br>`height`: Zielhöhe (`>= 2`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void resize(int newWidth, int newHeight)` | Ändert die Zielfläche. | `newWidth`: Breite (`>= 2`)<br>`newHeight`: Höhe (`>= 2`) | – | – |
| `void setSplit(CoopSplitScreenDirector.Split value)` | Erzwingt eine Teilungsrichtung. | `value`: Richtung | – | – |
| `CoopSplitScreenDirector.Split split()` | Aktuelle Teilungsrichtung. | – | Richtung | – |
| `void follow(double x1, double y1, double x2, double y2)` | Führt beide Kameras nach und wählt die Teilung dynamisch: seitlich getrennte Spieler links/rechts, übereinander stehende oben/unten (mit Hysterese gegen Flackern). | `x1`: Spieler 1, x<br>`y1`: Spieler 1, y<br>`x2`: Spieler 2, x<br>`y2`: Spieler 2, y | – | – |
| `CoopSplitScreenDirector.Viewport viewport(CoopSplitScreenDirector.Player player)` | Liefert den Ausschnitt eines Spielers. | `player`: Spieler | Ausschnitt | – |
| `Camera2D camera(CoopSplitScreenDirector.Player player)` | Liefert die Kamera eines Spielers. | `player`: Spieler | Kamera | – |
| `void assign(CoopSplitScreenDirector.Player player, CoopSplitScreenDirector.Profile profile)` | Weist einem Spieler ein Profil zu; dessen gehaltene Tasten werden verworfen. | `player`: Spieler<br>`profile`: Profil | – | `IllegalStateException`: wenn Gerät oder Tasten dem anderen Spieler gehören |
| `CoopSplitScreenDirector.Player dispatch(CoopSplitScreenDirector.DeviceKind kind, int device, int code, boolean pressed)` | Leitet ein Eingabeereignis an höchstens den Besitzer weiter. | `kind`: Geräteart<br>`device`: Geräteindex<br>`code`: Taste/Button<br>`pressed`: gedrückt oder losgelassen | Empfänger oder `null`, wenn niemand zuständig ist | – |
| `Set<CoopSplitScreenDirector.Action> actions(CoopSplitScreenDirector.Player player)` | Liefert die aktiven Aktionen eines Spielers. | `player`: Spieler | Aktionen | – |

## `CoopSplitScreenDirector.Action`

```text
static final enum CoopSplitScreenDirector.Action
```

Logische Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |
| `UP` | Hoch. |
| `DOWN` | Runter. |
| `PRIMARY` | Bestätigen/Aktion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopSplitScreenDirector.Action[] values()` | – | – | – | – |
| `static CoopSplitScreenDirector.Action valueOf(String name)` | – | `name` | – | – |

## `CoopSplitScreenDirector.DeviceKind`

```text
static final enum CoopSplitScreenDirector.DeviceKind
```

Geräteart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Tastatur (Zonen dürfen sich dieselbe Tastatur teilen). |
| `GAMEPAD` | Gamepad. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopSplitScreenDirector.DeviceKind[] values()` | – | – | – | – |
| `static CoopSplitScreenDirector.DeviceKind valueOf(String name)` | – | `name` | – | – |

## `CoopSplitScreenDirector.Player`

```text
static final enum CoopSplitScreenDirector.Player
```

Spieler.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ONE` | Spieler 1 (links bzw. oben). |
| `TWO` | Spieler 2 (rechts bzw. unten). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopSplitScreenDirector.Player[] values()` | – | – | – | – |
| `static CoopSplitScreenDirector.Player valueOf(String name)` | – | `name` | – | – |

## `CoopSplitScreenDirector.Profile`

```text
static final record CoopSplitScreenDirector.Profile
```

Eingabeprofil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `CoopSplitScreenDirector.DeviceKind` | Geräteart |
| `device` | `int` | Geräteindex |
| `bindings` | `Map<Integer, CoopSplitScreenDirector.Action>` | Taste/Button-Code auf Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(CoopSplitScreenDirector.DeviceKind kind, int device, Map<Integer, CoopSplitScreenDirector.Action> bindings)` | Kopiert die Belegung. | `kind`<br>`device`<br>`bindings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CoopSplitScreenDirector.DeviceKind kind()` | – | – | – | – |
| `int device()` | – | – | – | – |
| `Map<Integer, CoopSplitScreenDirector.Action> bindings()` | – | – | – | – |

## `CoopSplitScreenDirector.Split`

```text
static final enum CoopSplitScreenDirector.Split
```

Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTICAL` | Senkrechte Trennlinie: links/rechts. |
| `HORIZONTAL` | Waagerechte Trennlinie: oben/unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopSplitScreenDirector.Split[] values()` | – | – | – | – |
| `static CoopSplitScreenDirector.Split valueOf(String name)` | – | `name` | – | – |

## `CoopSplitScreenDirector.Viewport`

```text
static final record CoopSplitScreenDirector.Viewport
```

Ausschnitt in Pixeln, halboffen `[x, x+width) × [y, y+height)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean overlaps(CoopSplitScreenDirector.Viewport o)` | Prüft, ob sich zwei Ausschnitte Pixel teilen. | `o`: anderer Ausschnitt | `true` bei Überlappung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `DamageBreakdown`

```text
final record DamageBreakdown
```

Protokoll einer `DamagePipeline`-Auswertung (`#4036`): jeder Phasenschritt mit Eingang und Ausgang.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetId` | `String` | Ziel-Kennung |
| `steps` | `List<DamageBreakdown.Step>` | Phasenschritte in Auswertungsreihenfolge (unveränderlich) |
| `finalDamage` | `long` | Endergebnis; negativ bedeutet Heilung durch Absorption |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DamageBreakdown(String targetId, List<DamageBreakdown.Step> steps, long finalDamage)` | Validiert und kopiert die Schritte. | `targetId`<br>`steps`<br>`finalDamage` | `NullPointerException`: bei fehlenden Feldern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetId()` | – | – | – | – |
| `List<DamageBreakdown.Step> steps()` | – | – | – | – |
| `long finalDamage()` | – | – | – | – |

## `DamageBreakdown.Step`

```text
static final record DamageBreakdown.Step
```

Ein Phasenschritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `DamagePipeline.Phase` | Phase |
| `before` | `double` | Wert vor der Phase |
| `after` | `double` | Wert nach der Phase |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(DamagePipeline.Phase phase, double before, double after)` | – | `phase`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DamagePipeline.Phase phase()` | – | – | – | – |
| `double before()` | – | – | – | – |
| `double after()` | – | – | – | – |

## `DamagePipeline`

```text
final class DamagePipeline
```

Erweiterbare Schadensformel (`#4036`) aus den Phasen `Phase#BASE_POWER`, `Phase#STAT_SCALING`, `Phase#CRIT_CHECK`, `Phase#ELEMENTAL_MULTIPLIER`, `Phase#ARMOR_MITIGATION` und `Phase#FINAL_CLAMP`. Jede Phase lässt sich über `replace(Phase, PhaseFunction)` austauschen. Die letzte Phase rundet auf eine Ganzzahl und setzt für nicht absorbierende Treffer (Wert `>= 0`) den `DamageRequest#minDamage()` als Untergrenze; immune Ziele (Faktor 0) erhalten dagegen 0. Absorbierende Treffer (negativer Wert) bleiben negativ und werden von `DamageTypeMatrix#applyToHp(long, long, long)` als Heilung angewendet. Der Kritische-Treffer-Wurf nutzt den übergebenen `SeededRandom`. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DamagePipeline(DamageTypeMatrix matrix, SeededRandom random)` | Erzeugt die Standard-Pipeline. | `matrix`: Elementar-Matrix<br>`random`: deterministischer Zufallsstrom für Kritische Treffer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void replace(DamagePipeline.Phase phase, DamagePipeline.PhaseFunction function)` | Ersetzt die Funktion einer Phase. | `phase`: Phase<br>`function`: neue Funktion | – | – |
| `DamageBreakdown resolve(DamageRequest request)` | Wertet die Schadensformel aus und liefert das vollständige Protokoll. | `request`: Eingabe | Protokoll mit allen Phasen und Endschaden | – |

## `DamagePipeline.Phase`

```text
static final enum DamagePipeline.Phase
```

Phasen der Schadensformel in Auswertungsreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE_POWER` | Grundstärke. |
| `STAT_SCALING` | Skalierung mit dem Angriffswert. |
| `CRIT_CHECK` | Kritischer Treffer. |
| `ELEMENTAL_MULTIPLIER` | Elementar-Multiplikator aus der Matrix. |
| `ARMOR_MITIGATION` | Verteidigungs-Minderung. |
| `FINAL_CLAMP` | Rundung und Mindestschaden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DamagePipeline.Phase[] values()` | – | – | – | – |
| `static DamagePipeline.Phase valueOf(String name)` | – | `name` | – | – |

## `DamagePipeline.PhaseFunction`

```text
static interface DamagePipeline.PhaseFunction
```

Austauschbare Phasenfunktion.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double apply(DamageRequest request, double value, SeededRandom random)` | Berechnet den Wert nach der Phase. | `request`: Eingabe<br>`value`: Wert vor der Phase<br>`random`: deterministischer Zufallsstrom | Wert nach der Phase | – |

## `DamageRequest`

```text
final record DamageRequest
```

Eingabe der `DamagePipeline` (`#4036`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetId` | `String` | Ziel-Kennung für die `DamageTypeMatrix` |
| `type` | `DamageType` | Schadenstyp |
| `basePower` | `double` | Grundstärke des Angriffs |
| `attack` | `double` | Angriffswert des Angreifers (skaliert die Grundstärke) |
| `defense` | `double` | Verteidigung des Ziels (mindert den Schaden) |
| `critChance` | `double` | Kritische Trefferchance im Bereich `[0, 1]` |
| `critMultiplier` | `double` | Multiplikator bei kritischem Treffer |
| `minDamage` | `long` | Mindestschaden für nicht absorbierende Treffer (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DamageRequest(String targetId, DamageType type, double basePower, double attack, double defense, double critChance, double critMultiplier, long minDamage)` | Validiert die Eingabe. | `targetId`<br>`type`<br>`basePower`<br>`attack`<br>`defense`<br>`critChance`<br>`critMultiplier`<br>`minDamage` | `NullPointerException`: bei fehlenden Feldern<br>`IllegalArgumentException`: bei ungültiger Chance oder negativem Mindestschaden |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetId()` | – | – | – | – |
| `DamageType type()` | – | – | – | – |
| `double basePower()` | – | – | – | – |
| `double attack()` | – | – | – | – |
| `double defense()` | – | – | – | – |
| `double critChance()` | – | – | – | – |
| `double critMultiplier()` | – | – | – | – |
| `long minDamage()` | – | – | – | – |

## `DamageType`

```text
final enum DamageType
```

Schadenstyp (`#4035`). `TRUE` umgeht die `DamageTypeMatrix` vollständig.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PHYSICAL` | Körperlicher Schaden. |
| `FIRE` | Feuerschaden. |
| `ICE` | Eisschaden. |
| `LIGHTNING` | Blitzschaden. |
| `TRUE` | Wahrer Schaden, unabhängig von Affinitäten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DamageType[] values()` | – | – | – | – |
| `static DamageType valueOf(String name)` | – | `name` | – | – |

## `DamageTypeMatrix`

```text
final class DamageTypeMatrix
```

Konfigurierbare Elementar-Matrix (`#4035`): pro Ziel und `DamageType` eine `Affinity` mit Faktor. Ohne Eintrag gilt `Affinity#NEUTRAL`. `DamageType#TRUE` ist nicht konfigurierbar. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DamageTypeMatrix()` | Erzeugt eine leere Matrix, in der alle Ziele neutral sind. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setAffinity(String targetId, DamageType type, DamageTypeMatrix.Affinity affinity)` | Setzt die Affinität eines Ziels gegenüber einem Schadenstyp. | `targetId`: Ziel-Kennung<br>`type`: Schadenstyp (nicht `DamageType#TRUE`)<br>`affinity`: Affinität | – | `IllegalArgumentException`: wenn `type` `DamageType#TRUE` ist |
| `DamageTypeMatrix.Affinity affinity(String targetId, DamageType type)` | Liefert die Affinität eines Ziels gegenüber einem Schadenstyp. | `targetId`: Ziel-Kennung<br>`type`: Schadenstyp | Affinität; `Affinity#NEUTRAL` für `DamageType#TRUE` oder unbekannte Einträge | – |
| `double factor(String targetId, DamageType type)` | Liefert den Multiplikator eines Ziels gegenüber einem Schadenstyp. | `targetId`: Ziel-Kennung<br>`type`: Schadenstyp | Faktor | – |
| `static long applyToHp(long damage, long hp, long maxHp)` | Wendet einen berechneten Schaden auf Lebenspunkte an. Positiver Schaden reduziert die Lebenspunkte (min. 0), negativer Schaden heilt bis höchstens `maxHp`. | `damage`: berechneter Schaden (negativ = Heilung)<br>`hp`: aktuelle Lebenspunkte<br>`maxHp`: maximale Lebenspunkte | neue Lebenspunkte | – |

## `DamageTypeMatrix.Affinity`

```text
static final enum DamageTypeMatrix.Affinity
```

Affinität eines Ziels gegenüber einem Schadenstyp mit Multiplikator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEUTRAL` | Normaler Schaden, Faktor 1,0. |
| `WEAKNESS` | Schwäche, Faktor 1,5. |
| `RESISTANCE` | Resistenz, Faktor 0,5. |
| `IMMUNITY` | Immunität, Faktor 0,0. |
| `ABSORPTION` | Absorption, Faktor -1,0: Schaden wird in Heilung umgewandelt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DamageTypeMatrix.Affinity[] values()` | – | – | – | – |
| `static DamageTypeMatrix.Affinity valueOf(String name)` | – | `name` | – | – |
| `double factor()` | Liefert den Multiplikator. | – | Faktor | – |

## `DeckbuildingSubsystem`

```text
final class DeckbuildingSubsystem extends AbstractGenreSubsystem
```

Deckbuilding-Modul (`#3024`, DSL-Modul `cards`): Nachziehstapel, Hand und Ablage mit deterministischem Mischen (Fisher-Yates über `SeededRandom`) und Energie pro Zug. Befehle: `play <karte>`, `end_turn`, `add <karte>` (Karte in die Ablage, z. B. als Belohnung). Karten wirken auf einen Trainingsgegner; fällt dessen HP auf 0, erscheint ein neuer mit mehr HP.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CARDS` | `Map<String, int[]>` | – | Kartenkatalog: Name → \{Kosten, Schaden, Block, Ziehen\}. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeckbuildingSubsystem()` | Erzeugt das Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> hand()` | Liefert die aktuelle Hand. | – | unveränderliche Kopie der Hand | – |
| `int deckSize()` | Liefert die Gesamtzahl der Karten (Stapel + Hand + Ablage). | – | Kartenanzahl | – |

## `DispelCategory`

```text
final enum DispelCategory
```

Dispel-Kategorie eines temporären Effekts (`#4033`). Ein `BuffManager#dispel(DispelCategory)`-Aufruf entfernt ausschließlich Effekte, die diese Kategorie als Tag tragen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MAGIC` | Magische Effekte. |
| `POISON` | Giftige Effekte. |
| `CURSE` | Flüche. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DispelCategory[] values()` | – | – | – | – |
| `static DispelCategory valueOf(String name)` | – | `name` | – | – |

## `DurationUnit`

```text
final enum DurationUnit
```

Zeiteinheit der Laufzeit eines temporären Effekts (`#4033`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SECONDS` | Laufzeit in Sekunden, reduziert durch `BuffManager#tick(double)`. |
| `ROUNDS` | Laufzeit in Runden, reduziert durch `BuffManager#endRound()`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DurationUnit[] values()` | – | – | – | – |
| `static DurationUnit valueOf(String name)` | – | `name` | – | – |

## `EncumbranceSystem`

```text
final class EncumbranceSystem
```

Gewichts- und Überladungssystem (`#4031`). Das Gesamtgewicht aus Inventar und Ausrüstung wird gegen die Tragekapazität des Stats `{@value #CARRY_CAPACITY}` geprüft. Über dem Schwellenwert `encumberedAbove` wirkt die Stufe `Load#ENCUMBERED`, strikt über `overburdenedAbove` die Stufe `Load#OVERBURDENED`. Die Stufen sind exklusiv: Ein Wechsel entfernt die Debuffs der alten Stufe, bevor die neue gebunden wird. Die Debuffs wirken multiplikativ auf `{@value #MOVE_SPEED}` und `{@value #EVASION}` und tragen die Herkunft der Stufe (`Encumbered` oder `Overburdened`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CARRY_CAPACITY` | `String` | `"CarryCapacity"` | Stat der Tragekapazität. |
| `MOVE_SPEED` | `String` | `"MoveSpeed"` | Stat der Bewegungsgeschwindigkeit. |
| `EVASION` | `String` | `"Evasion"` | Stat der Ausweichchance. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EncumbranceSystem(StatContainer stats, EncumbranceSystem.Rules rules)` | Erzeugt das System. Die Stats `{@value #CARRY_CAPACITY}`, `{@value #MOVE_SPEED}` und `{@value #EVASION}` müssen im Container definiert sein. | `stats`: Stat-Container des Trägers<br>`rules`: Schwellen und Debuffs | `IllegalArgumentException`: wenn einer der Stats fehlt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double totalWeight(InventoryContainer inventory, EquipmentLoadout loadout)` | Summiert das Gewicht von Inventar und angelegter Ausrüstung. | `inventory`: Inventar<br>`loadout`: Ausrüstung | Gesamtgewicht | – |
| `EncumbranceSystem.Load update(double totalWeight)` | Berechnet die Stufe für ein Gesamtgewicht und bindet bzw. entfernt die Debuffs bei einem Wechsel. | `totalWeight`: Gesamtgewicht (`>= 0`) | neue Stufe | – |
| `EncumbranceSystem.Load load()` | Liefert die aktuelle Stufe. | – | Stufe | – |

## `EncumbranceSystem.Load`

```text
static final enum EncumbranceSystem.Load
```

Überladungsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Unter dem Schwellenwert, ohne Debuffs. |
| `ENCUMBERED` | Über `encumberedAbove`. |
| `OVERBURDENED` | Strikt über `overburdenedAbove`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EncumbranceSystem.Load[] values()` | – | – | – | – |
| `static EncumbranceSystem.Load valueOf(String name)` | – | `name` | – | – |

## `EncumbranceSystem.Rules`

```text
static final record EncumbranceSystem.Rules
```

Schwellenwerte und Debuffs. Schwellenwerte sind Anteile der Tragekapazität, Debuffs Anteile der Basiswerte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `encumberedAbove` | `double` | Anteil, ab dem `Load#ENCUMBERED` gilt (exklusiv) |
| `overburdenedAbove` | `double` | Anteil, ab dem `Load#OVERBURDENED` gilt (exklusiv) |
| `encumberedMovePenalty` | `double` | Minderung von `{@value #MOVE_SPEED}` bei `Load#ENCUMBERED` |
| `overburdenedMovePenalty` | `double` | Minderung von `{@value #MOVE_SPEED}` bei `Load#OVERBURDENED` |
| `encumberedEvasionPenalty` | `double` | Minderung von `{@value #EVASION}` bei `Load#ENCUMBERED` |
| `overburdenedEvasionPenalty` | `double` | Minderung von `{@value #EVASION}` bei `Load#OVERBURDENED` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `EncumbranceSystem.Rules` | – | Standardwerte: 75 % / 100 %, Bewegung −10 % / −25 %, Ausweichen −5 % / −15 %. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rules(double encumberedAbove, double overburdenedAbove, double encumberedMovePenalty, double overburdenedMovePenalty, double encumberedEvasionPenalty, double overburdenedEvasionPenalty)` | Prüft Schwellen (aufsteigend, nicht negativ) und Minderungen (in `[0, 1)`). | `encumberedAbove`<br>`overburdenedAbove`<br>`encumberedMovePenalty`<br>`overburdenedMovePenalty`<br>`encumberedEvasionPenalty`<br>`overburdenedEvasionPenalty` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double encumberedAbove()` | – | – | – | – |
| `double overburdenedAbove()` | – | – | – | – |
| `double encumberedMovePenalty()` | – | – | – | – |
| `double overburdenedMovePenalty()` | – | – | – | – |
| `double encumberedEvasionPenalty()` | – | – | – | – |
| `double overburdenedEvasionPenalty()` | – | – | – | – |

## `EquipmentLoadout`

```text
final class EquipmentLoadout
```

Ausrüstungs-Slots mit Tag-Validierung und automatischer Bindung der Item-Boni an den `StatContainer` des Trägers (`#4029`). Jeder angelegte Gegenstand erzeugt seine Modifier mit einer eindeutigen Herkunft `equip:<SLOT>:<uuid>`, damit `StatContainer#removeModifiersFrom(String)` nur diesen Gegenstand entfernt. Scheitert ein Anlegen (falscher Tag, belegter Slot, unbekannter Stat), bleibt der Container unverändert. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EquipmentLoadout(StatContainer stats, Function<ItemInstance, List<EquipmentLoadout.StatBonus>> resolver)` | Erzeugt einen leeren Loadout. | `stats`: Stat-Container des Trägers<br>`resolver`: liefert die Boni eines Gegenstands | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean equip(EquipmentLoadout.Slot slot, ItemInstance item)` | Legt einen Gegenstand an und bindet seine Boni an den Container. | `slot`: Ziel-Slot<br>`item`: Gegenstand | `true`, wenn angelegt; `false` bei fehlendem Tag oder belegtem Slot | `IllegalArgumentException`: wenn ein Bonus einen unbekannten Stat betrifft (vorher geprüft, unverändert) |
| `Optional<ItemInstance> unequip(EquipmentLoadout.Slot slot)` | Legt einen Gegenstand ab und entfernt genau seine Modifier. | `slot`: Slot | abgelegter Gegenstand oder leer, wenn der Slot leer war | – |
| `Optional<ItemInstance> item(EquipmentLoadout.Slot slot)` | Liefert den Gegenstand eines Slots. | `slot`: Slot | Gegenstand oder leer | – |
| `List<ItemInstance> equippedItems()` | Liefert alle angelegten Gegenstände in Slot-Reihenfolge. | – | unveränderliche Liste | – |

## `EquipmentLoadout.Slot`

```text
static final enum EquipmentLoadout.Slot
```

Typisierter Ausrüstungs-Slot; ein Gegenstand muss den Tag `requiredTag()` tragen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MAIN_HAND` | Waffenhand. |
| `OFF_HAND` | Zweithand. |
| `ARMOR` | Rüstung. |
| `ACCESSORY` | Accessoire. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EquipmentLoadout.Slot[] values()` | – | – | – | – |
| `static EquipmentLoadout.Slot valueOf(String name)` | – | `name` | – | – |
| `String requiredTag()` | Liefert den Tag, den ein Gegenstand für diesen Slot tragen muss. | – | Tag | – |

## `EquipmentLoadout.StatBonus`

```text
static final record EquipmentLoadout.StatBonus
```

Ein Stat-Bonus eines Gegenstands; die Herkunft setzt der Loadout selbst.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stat` | `String` | Stat-Name im Container |
| `layer` | `ModifierLayer` | Schicht der Auswertung |
| `value` | `double` | Wert (Prozentschichten als Bruchteil) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatBonus(String stat, ModifierLayer layer, double value)` | – | `stat`<br>`layer`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String stat()` | – | – | – | – |
| `ModifierLayer layer()` | – | – | – | – |
| `double value()` | – | – | – | – |

## `EvidenceBoardGraph`

```text
final class EvidenceBoardGraph
```

Indizien-Graph und Widerspruchs-Engine für Verhöre (`#3033`). Beweise und Aussagen sind Knoten mit zeitgestempelten Behauptungen; gerichtete Kanten sagen „stützt“ oder „widerlegt“. Ein Beweis widerspricht einer Aussage, wenn er selbst oder ein von ihm (transitiv) gestützter Knoten eine `REFUTES`-Kante zu ihr hat oder eine Behauptung trägt, die zur selben Zeit für dasselbe Subjekt und Attribut einen anderen Wert nennt. Glaubwürdigkeit und widerlegte Aussagen stehen im `StateStore`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_CREDIBILITY` | `int` | `100` | Startwert der Glaubwürdigkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EvidenceBoardGraph(StateStore state, Consumer<String> labelHook, int penalty)` | Erzeugt einen leeren Graphen. | `state`: Spielzustand<br>`labelHook`: Empfänger der Konter-Labels<br>`penalty`: Abzug je falschem Beweisstück (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addEvidence(String id, EvidenceBoardGraph.Claim... claims)` | Fügt ein Beweisstück hinzu. | `id`: eindeutige ID<br>`claims`: Behauptungen | – | – |
| `void addStatement(String id, String counterLabel, EvidenceBoardGraph.Claim... claims)` | Fügt eine Aussage hinzu. | `id`: eindeutige ID<br>`counterLabel`: Label, das beim Widerlegen ausgelöst wird<br>`claims`: Behauptungen | – | – |
| `void link(String from, EvidenceBoardGraph.Relation relation, String to)` | Fügt eine gerichtete Kante hinzu. | `from`: Quelle<br>`relation`: Art<br>`to`: Ziel | – | – |
| `EvidenceBoardGraph.Verdict presentEvidence(String statementId, String evidenceId)` | Legt im Verhör ein Beweisstück gegen eine Aussage vor (Skriptbefehl `present_evidence`). Eine bereits widerlegte Aussage ändert nichts mehr. | `statementId`: Aussage<br>`evidenceId`: Beweisstück | Ergebnis | `IllegalArgumentException`: bei unbekannten oder falsch typisierten IDs |
| `boolean contradicts(String evidenceId, String statementId)` | Prüft ohne Nebenwirkung, ob ein Beweis eine Aussage widerlegt. | `evidenceId`: Beweisstück<br>`statementId`: Aussage | `true` bei Widerspruch | – |
| `int credibility()` | Liefert die Glaubwürdigkeit. | – | `0..100` | – |
| `boolean isRefuted(String statementId)` | Prüft, ob eine Aussage widerlegt ist. | `statementId`: Aussage | `true`, wenn widerlegt | – |

## `EvidenceBoardGraph.Claim`

```text
static final record EvidenceBoardGraph.Claim
```

Zeitgestempelte Behauptung über das Intervall `[from, to]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `subject` | `String` | Subjekt |
| `attribute` | `String` | Attribut (z. B. `ort`) |
| `value` | `String` | Wert |
| `from` | `long` | Beginn (Zeitstempel) |
| `to` | `long` | Ende (inklusive) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Claim(String subject, String attribute, String value, long from, long to)` | Prüft die Werte. | `subject`<br>`attribute`<br>`value`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contradicts(EvidenceBoardGraph.Claim other)` | Prüft den logischen Widerspruch zu einer anderen Behauptung. | `other`: andere Behauptung | `true` bei Widerspruch | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String subject()` | – | – | – | – |
| `String attribute()` | – | – | – | – |
| `String value()` | – | – | – | – |
| `long from()` | – | – | – | – |
| `long to()` | – | – | – | – |

## `EvidenceBoardGraph.Kind`

```text
static final enum EvidenceBoardGraph.Kind
```

Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVIDENCE` | Vorlegbares Beweisstück. |
| `STATEMENT` | Zeugenaussage. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EvidenceBoardGraph.Kind[] values()` | – | – | – | – |
| `static EvidenceBoardGraph.Kind valueOf(String name)` | – | `name` | – | – |

## `EvidenceBoardGraph.Relation`

```text
static final enum EvidenceBoardGraph.Relation
```

Kantenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUPPORTS` | Quelle stützt Ziel. |
| `REFUTES` | Quelle widerlegt Ziel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EvidenceBoardGraph.Relation[] values()` | – | – | – | – |
| `static EvidenceBoardGraph.Relation valueOf(String name)` | – | `name` | – | – |

## `EvidenceBoardGraph.Verdict`

```text
static final record EvidenceBoardGraph.Verdict
```

Ergebnis eines Vorlegens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `contradiction` | `boolean` | ob der Beweis die Aussage widerlegt |
| `credibility` | `int` | Glaubwürdigkeit danach |
| `counterLabel` | `String` | ausgelöstes Konter-Label oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Verdict(boolean contradiction, int credibility, String counterLabel)` | – | `contradiction`<br>`credibility`<br>`counterLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean contradiction()` | – | – | – | – |
| `int credibility()` | – | – | – | – |
| `String counterLabel()` | – | – | – | – |

## `EvidenceGraphSubsystem`

```text
final class EvidenceGraphSubsystem extends AbstractGenreSubsystem
```

Evidence-Graph-Modul (`#3024`, DSL-Modul `evidence`) für Detektiv-Vorlagen: gesammelte Hinweise werden zu einem ungerichteten Graphen verknüpft; eine Anklage ist nur korrekt, wenn der Tatort-Hinweis über gültige Verknüpfungen mit dem Motiv des Verdächtigen verbunden ist. Befehle: `collect <hinweis>`, `link <a> <b>` (nur erlaubte Kanten), `accuse <verdächtiger>`, `reset`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EvidenceGraphSubsystem()` | Erzeugt das Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EvidenceGraphSubsystem.Verdict verdict()` | Liefert den Ermittlungsstand. | – | Urteil | – |
| `boolean connected(String from, String to)` | Prüft per Breitensuche, ob zwei Hinweise über Verknüpfungen verbunden sind. | `from`: Start-Hinweis<br>`to`: Ziel-Hinweis | `true`, wenn ein Pfad existiert | – |

## `EvidenceGraphSubsystem.Verdict`

```text
static final enum EvidenceGraphSubsystem.Verdict
```

Zustand der Ermittlung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INVESTIGATING` | Ermittlung läuft. |
| `SOLVED` | Richtiger Täter überführt. |
| `WRONG_ACCUSATION` | Falsche Anklage. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EvidenceGraphSubsystem.Verdict[] values()` | – | – | – | – |
| `static EvidenceGraphSubsystem.Verdict valueOf(String name)` | – | `name` | – | – |

## `FarmingTickSubsystem`

```text
final class FarmingTickSubsystem extends AbstractGenreSubsystem
```

Farming-Tick-Modul (`#3024`, DSL-Modul `farming`): Beete mit Wachstumsstufen, Bewässerung und Tageswechsel alle `TICKS_PER_DAY` Ticks. Gegossene Pflanzen wachsen beim Tageswechsel um eine Stufe, trockene welken nach zwei Tagen. Befehle: `plant <beet> <saat>`, `water <beet>`, `harvest <beet>`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TICKS_PER_DAY` | `int` | `60` | Ticks pro Spieltag. |
| `PLOTS` | `int` | `6` | Anzahl Beete. |
| `CROPS` | `Map<String, Integer>` | – | Saatgut → Tage bis zur Reife. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FarmingTickSubsystem()` | Erzeugt das Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int day()` | Liefert den aktuellen Spieltag. | – | Tag (ab 1) | – |
| `int harvested()` | Liefert die Anzahl geernteter Pflanzen. | – | Ernten | – |

## `FarmSimClock`

```text
final class FarmSimClock
```

Zeit-, Wetter- und Pflanzenwachstums-Scheduler (`#3041`). Ein Spieltag endet mit `sleepNextDay()`: Die Ausdauer wird aufgefüllt, das Tageszeit-Segment springt auf den Morgen zurück, gegossene Felder wachsen um eine Stufe, ungegossene Felder pausieren genau diesen einen Tag, und danach verdunstet die Bodenfeuchte. Das Wetter des neuen Tages kommt aus einer injizierten `Forecast`. An Regentagen werden alle bepflanzten Felder zu Tagesbeginn automatisch bewässert. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_STAMINA` | `int` | `100` | Ausdauer nach dem Schlafen. |
| `WATER_COST` | `int` | `5` | Ausdauerkosten einer Bewässerung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FarmSimClock(int plots, FarmSimClock.Forecast forecast)` | Erzeugt den Scheduler und wendet das Wetter des ersten Tages an. | `plots`: Anzahl Felder (`>= 1`)<br>`forecast`: Wetterprognose | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean plant(int plot, int ripeAfterDays)` | Pflanzt auf einem leeren Feld. | `plot`: Feld<br>`ripeAfterDays`: benötigte Wachstumsstufen bis zur Reife (`>= 1`) | `true`, wenn gepflanzt | – |
| `boolean water(int plot)` | Bewässert ein bepflanztes Feld für den laufenden Tag. | `plot`: Feld | `true`, wenn bewässert (unzureichende Ausdauer oder leeres Feld: `false`) | – |
| `FarmSimClock.DayPart advanceSegment()` | Schaltet das Tageszeit-Segment eine Stufe weiter, höchstens bis `DayPart#NIGHT`. | – | neues Segment | – |
| `FarmSimClock.DayReport sleepNextDay()` | Beendet den Tag: Wachstum und Verdunstung, dann neuer Tag mit Ausdauer-Reset, Morgen und Wetter. | – | Bericht über den beendeten Tag und das Wetter des neuen Tages | – |
| `int day()` | Liefert den aktuellen Spieltag. | – | Tag (ab 1) | – |
| `FarmSimClock.DayPart dayPart()` | Liefert das aktuelle Tageszeit-Segment. | – | Segment | – |
| `int stamina()` | Liefert die verbleibende Ausdauer. | – | Ausdauer | – |
| `boolean rainToday()` | Liefert, ob heute geregnet hat. | – | `true` bei Regen | – |
| `int growth(int plot)` | Liefert die Wachstumsstufe eines Felds. | `plot`: Feld | Stufe | – |
| `boolean isMoist(int plot)` | Liefert, ob ein Feld heute bewässert ist. | `plot`: Feld | `true`, wenn feucht | – |
| `boolean isRipe(int plot)` | Liefert, ob ein Feld reif ist. | `plot`: Feld | `true`, wenn bepflanzt und reif | – |

## `FarmSimClock.DayPart`

```text
static final enum FarmSimClock.DayPart
```

Tageszeit-Segmente eines Spieltags in Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MORNING` | Morgen (Tagesbeginn). |
| `DAY` | Tag. |
| `EVENING` | Abend. |
| `NIGHT` | Nacht (letztes Segment vor dem Schlafen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FarmSimClock.DayPart[] values()` | – | – | – | – |
| `static FarmSimClock.DayPart valueOf(String name)` | – | `name` | – | – |

## `FarmSimClock.DayReport`

```text
static final record FarmSimClock.DayReport
```

Ergebnis eines Tageswechsels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `day` | `int` | neuer Spieltag |
| `rain` | `boolean` | Wetter des neuen Tages |
| `grown` | `List<Integer>` | Plätze, die am beendeten Tag gegossen waren und gewachsen sind |
| `paused` | `List<Integer>` | Plätze, die am beendeten Tag ungegossen waren und pausierten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DayReport(int day, boolean rain, List<Integer> grown, List<Integer> paused)` | Friert die Listen unveränderlich ein. | `day`<br>`rain`<br>`grown`<br>`paused` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int day()` | – | – | – | – |
| `boolean rain()` | – | – | – | – |
| `List<Integer> grown()` | – | – | – | – |
| `List<Integer> paused()` | – | – | – | – |

## `FarmSimClock.Forecast`

```text
static interface FarmSimClock.Forecast
```

Wetterprognose je Spieltag.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isRain(int day)` | Liefert, ob es am angegebenen Tag regnet. | `day`: Spieltag (ab 1) | `true` bei Regen | – |

## `GenreLifecycle`

```text
final enum GenreLifecycle
```

Lebenszyklus-Zustände eines `GenreSubsystem` (`#3024`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CREATED` | Instanziiert, aber noch nicht initialisiert. |
| `RUNNING` | Initialisiert und tick-/befehlsbereit. |
| `DISPOSED` | Freigegeben; keine weitere Nutzung erlaubt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GenreLifecycle[] values()` | – | – | – | – |
| `static GenreLifecycle valueOf(String name)` | – | `name` | – | – |

## `GenreSubsystem`

```text
interface GenreSubsystem
```

Wiederverwendbare, registrierbare Genre-Zustandsmaschine (`#3024`). Ein Modul kapselt die Spielregeln eines Genres (Grid-Taktik, Deckbuilding, Farming …) ohne Abhängigkeit auf Core, Grafik oder LWJGL und wird aus `@->{ ... }<<`-Java-Blöcken über `GenreSubsystemRegistry#execute(String, String, String...)` bzw. `execute(String, List)` angesprochen. Lebenszyklus: `GenreLifecycle#CREATED` → `initialize(long)` → `GenreLifecycle#RUNNING` → `dispose()` → `GenreLifecycle#DISPOSED`. `tick()` und `execute(String, List)` sind nur im Zustand `RUNNING` erlaubt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die stabile Modul-ID (z. B. `"grid_tactics"`). | – | Modul-ID | – |
| `String dslModule()` | Liefert den DSL-Modulnamen, unter dem Vorlagen das Modul in `template.vjava.json` anfordern (z. B. `"grid"`, `"cards"`). | – | DSL-Modulname | – |
| `GenreLifecycle lifecycle()` | Liefert den aktuellen Lebenszyklus-Zustand. | – | Lebenszyklus-Zustand | – |
| `void initialize(long seed)` | Initialisiert das Modul deterministisch. | `seed`: Seed für alle Zufallsentscheidungen des Moduls | – | `IllegalStateException`: wenn das Modul nicht im Zustand `CREATED` ist |
| `void tick()` | Schreitet die Simulation um einen festen Tick voran. | – | – | `IllegalStateException`: wenn das Modul nicht läuft |
| `String execute(String command, List<String> args)` | Führt einen Skriptbefehl aus (Einstiegspunkt für `@->{ ... }<<`-Blöcke). | `command`: Befehlsname<br>`args`: Befehlsargumente | Ergebnis-Text (z. B. `"ok"` oder `"rejected:<grund>"`) | `IllegalStateException`: wenn das Modul nicht läuft<br>`IllegalArgumentException`: bei unbekanntem Befehl oder fehlerhaften Argumenten |
| `List<List<String>> suggestedCommands()` | Liefert eine Liste der aktuell sinnvollen Befehle (für Bots und Autovervollständigung). Jeder Eintrag ist eine vollständige Befehlszeile, deren erstes Token der Befehl ist. | – | gültige Befehlszeilen (deterministisch sortiert, ggf. leer) | – |
| `SortedMap<String, String> snapshot()` | Liefert einen kanonischen, deterministisch sortierten Zustands-Schnappschuss. | – | Schlüssel/Wert-Schnappschuss | – |
| `void dispose()` | Gibt alle Ressourcen frei; danach ist das Modul unbenutzbar. | – | – | – |

## `GenreSubsystemRegistry`

```text
final class GenreSubsystemRegistry
```

Registry der Genre-Module (`#3024`). Fabriken werden unter ihrer Modul-ID registriert; aktivierte Instanzen stehen Skripten über `execute(String, String, String...)` zur Verfügung, z. B. in einem `@->{ genre.execute("grid_tactics", "end_turn"); }<<`-Block. Die Registry hat keine Abhängigkeit auf Core, Grafik oder LWJGL und ist damit vollständig headless nutzbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GenreSubsystemRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GenreSubsystemRegistry withDefaults()` | Erzeugt eine Registry mit allen sieben Standard-Genre-Modulen (Grid-Taktik, Deckbuilding, Farming, Evidence-Graph, Co-op-Lobby, Platformer, RPG-Party). | – | befüllte Registry | – |
| `void register(Supplier<? extends GenreSubsystem> factory)` | Registriert eine Modul-Fabrik; ID und DSL-Modul werden aus einer Probe-Instanz gelesen. | `factory`: Fabrik, die bei jedem Aufruf eine neue, unabhängige Instanz liefert | – | `IllegalArgumentException`: bei doppelter ID oder doppeltem DSL-Modul |
| `SortedSet<String> ids()` | Liefert alle registrierten Modul-IDs (sortiert). | – | Modul-IDs | – |
| `SortedMap<String, String> dslModules()` | Liefert die Zuordnung DSL-Modulname → Modul-ID (sortiert). | – | unveränderliche Zuordnung | – |
| `Optional<String> idForModule(String dslModule)` | Sucht die Modul-ID zu einem DSL-Modulnamen. | `dslModule`: DSL-Modulname (z. B. `"cards"`) | Modul-ID oder leer | – |
| `GenreSubsystem create(String id)` | Erzeugt eine neue, nicht initialisierte Instanz (isoliert von allen anderen). | `id`: Modul-ID | neue Instanz im Zustand `GenreLifecycle#CREATED` | `IllegalArgumentException`: bei unbekannter ID |
| `GenreSubsystem activate(String id, long seed)` | Erzeugt, initialisiert und aktiviert ein Modul (ersetzt eine bestehende aktive Instanz gleicher ID). | `id`: Modul-ID<br>`seed`: Seed | aktive Instanz | – |
| `Optional<GenreSubsystem> active(String id)` | Liefert eine aktive Instanz. | `id`: Modul-ID | aktive Instanz oder leer | – |
| `Collection<GenreSubsystem> activeSubsystems()` | Liefert alle aktiven Instanzen in Aktivierungsreihenfolge. | – | aktive Instanzen | – |
| `String execute(String id, String command, String... args)` | Skript-Einstiegspunkt: führt einen Befehl auf einem aktiven Modul aus. | `id`: Modul-ID<br>`command`: Befehl<br>`args`: Argumente | Ergebnis-Text des Moduls | `IllegalStateException`: wenn das Modul nicht aktiv ist |
| `void tickAll()` | Tickt alle aktiven Module in Aktivierungsreihenfolge. | – | – | – |
| `SortedMap<String, String> snapshot()` | Liefert einen kanonischen Gesamtschnappschuss aller aktiven Module (`id.schlüssel=wert`). | – | sortierter Schnappschuss | – |
| `String checksum()` | Liefert die SHA-256-Prüfsumme des Gesamtschnappschusses (hexadezimal). | – | Prüfsumme | – |
| `void disposeAll()` | Gibt alle aktiven Module frei und leert die Aktivliste. | – | – | – |

## `GridInventory`

```text
final class GridInventory
```

2D-Grid-Inventar mit Rechteck-Packing (`#4028`). Gegenstände belegen rechteckige Zellbereiche; die Abmessungen liegen beim Aufrufer und nicht in der `ItemDefinition`. Jede Zelle hält höchstens einen Gegenstand. Schlägt eine Operation fehl, bleibt der Zustand unverändert. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridInventory(int columns, int rows)` | Erzeugt ein leeres Grid. | `columns`: Spalten (`>= 1`)<br>`rows`: Zeilen (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int columns()` | Liefert die Spaltenanzahl. | – | Spalten | – |
| `int rows()` | Liefert die Zeilenanzahl. | – | Zeilen | – |
| `boolean place(UUID id, int x, int y, int width, int height)` | Platziert einen Gegenstand an einer festen Position. | `id`: Instanz-ID (darf noch nicht platziert sein)<br>`x`: linke Spalte<br>`y`: obere Zeile<br>`width`: Breite<br>`height`: Höhe | `true`, wenn platziert; `false` bei Kollision, Überlauf oder doppelter ID | – |
| `Optional<GridInventory.Cell> findFirstFit(int width, int height)` | Sucht die erste freie Position (zeilenweise von oben links) für ein Rechteck. | `width`: Breite<br>`height`: Höhe | Position oder leer, wenn kein Platz ist | – |
| `boolean tryAutoPlace(UUID id, int width, int height)` | Platziert einen Gegenstand an der ersten freien Position. | `id`: Instanz-ID<br>`width`: Breite<br>`height`: Höhe | `true`, wenn platziert | – |
| `boolean rotate(UUID id)` | Dreht einen Gegenstand um 90° (Breite und Höhe vertauschen) und behält die obere linke Ecke bei. | `id`: Instanz-ID | `true`, wenn gedreht; `false` bei unbekannter ID, Überlauf oder Kollision | – |
| `boolean move(UUID id, int x, int y)` | Verschiebt einen Gegenstand auf eine neue obere linke Ecke. | `id`: Instanz-ID<br>`x`: neue linke Spalte<br>`y`: neue obere Zeile | `true`, wenn verschoben | – |
| `boolean remove(UUID id)` | Entfernt einen Gegenstand. | `id`: Instanz-ID | `true`, wenn er vorhanden war | – |
| `Optional<GridInventory.Placement> placement(UUID id)` | Liefert die Platzierung eines Gegenstands. | `id`: Instanz-ID | Platzierung oder leer | – |
| `Optional<UUID> at(int x, int y)` | Liefert den Gegenstand in einer Zelle. | `x`: Spalte<br>`y`: Zeile | Instanz-ID oder leer | – |
| `List<GridInventory.Placement> placements()` | Liefert alle Platzierungen in Einfügereihenfolge. | – | unveränderliche Liste | – |
| `int occupiedCells()` | Zählt die belegten Zellen. | – | Anzahl belegter Zellen | – |

## `GridInventory.Cell`

```text
static final record GridInventory.Cell
```

Freie Startposition für ein Rechteck.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Spalte |
| `y` | `int` | obere Zeile |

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

## `GridInventory.Placement`

```text
static final record GridInventory.Placement
```

Ein platzierter Gegenstand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `UUID` | Instanz-ID des Gegenstands |
| `x` | `int` | linke Spalte |
| `y` | `int` | obere Zeile |
| `width` | `int` | Breite in Zellen |
| `height` | `int` | Höhe in Zellen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(UUID id, int x, int y, int width, int height)` | Prüft die Komponenten. | `id`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UUID id()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `GridTacticsSubsystem`

```text
final class GridTacticsSubsystem extends AbstractGenreSubsystem
```

Grid-Taktik-Modul (`#3024`, DSL-Modul `grid`): rundenbasierte Einheiten auf einem 8×8-Raster mit Spieler- und Gegnerzug. Befehle: `move <einheit> <x> <y>` (Manhattan-Reichweite 3, Feld frei), `attack <einheit> <ziel>` (benachbart, 3–5 Schaden), `end_turn`, `reset`. Im Gegnerzug rückt in jedem Tick eine Gegnereinheit auf die nächste Spielereinheit zu bzw. greift an; danach beginnt der nächste Spielerzug.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIZE` | `int` | `8` | Kantenlänge des Rasters. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridTacticsSubsystem()` | Erzeugt das Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GridTacticsSubsystem.Phase phase()` | Liefert die aktuelle Zugphase. | – | Phase | – |

## `GridTacticsSubsystem.Phase`

```text
static final enum GridTacticsSubsystem.Phase
```

Zugphase.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAYER_TURN` | Spieler ist am Zug. |
| `ENEMY_TURN` | Gegner ist am Zug (wird in Ticks abgearbeitet). |
| `FINISHED` | Eine Seite ist besiegt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GridTacticsSubsystem.Phase[] values()` | – | – | – | – |
| `static GridTacticsSubsystem.Phase valueOf(String name)` | – | `name` | – | – |

## `Hurtbox`

```text
final record Hurtbox
```

Verwundbare Form eines Ziels (`#4038`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetId` | `String` | Ziel-Kennung |
| `shape` | `CollisionShape` | Form der Hurtbox |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hurtbox(String targetId, CollisionShape shape)` | Validiert die Felder. | `targetId`<br>`shape` | `NullPointerException`: bei fehlenden Feldern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetId()` | – | – | – | – |
| `CollisionShape shape()` | – | – | – | – |

## `InventoryContainer`

```text
interface InventoryContainer
```

Generisches Inventar mit atomarem Commit/Rollback-Protokoll (`#4024`). Bestandsänderungen laufen ausschließlich über `InventoryTransaction`s; die Komfortmethoden `tryInsert`, `tryExtract` und `transferTo` sind alles-oder-nichts und können weder Items duplizieren noch verlieren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int slotCount()` | Liefert die Slot-Anzahl. | – | Slots | – |
| `ItemInstance slot(int index)` | Liefert den Inhalt eines Slots. | `index`: Slot | Stapel oder `null` | – |
| `long version()` | Liefert die Versionsnummer (steigt mit jedem Commit). | – | Version | – |
| `InventoryTransaction begin()` | Beginnt eine Transaktion auf einer Arbeitskopie. | – | offene Transaktion | – |
| `List<ItemInstance> contents()` | Liefert alle belegten Slots in Slot-Reihenfolge. | – | unveränderliche Liste | – |
| `int count(String definitionId)` | Zählt die Stückzahl einer Item-ID. | `definitionId`: Item-ID | Summe | – |
| `long totalQuantity()` | Zählt alle Stück im Inventar. | – | Summe | – |
| `boolean tryInsert(ItemInstance stack)` | Fügt einen Stapel atomar ein. | `stack`: Stapel | `true`, wenn vollständig eingefügt | – |
| `List<ItemInstance> tryExtract(String definitionId, int count)` | Entnimmt atomar genau `count` Stück. | `definitionId`: Item-ID<br>`count`: Anzahl | entnommene Teilstapel oder leere Liste | – |
| `boolean splitStack(int slot, int amount)` | Spaltet atomar einen Teilstapel in einen freien Slot ab. | `slot`: Slot<br>`amount`: Anzahl | `true` bei Erfolg | – |
| `boolean mergeSlots(int from, int to)` | Führt kompatible Stapel aus `from` in `to` zusammen, bis `maxStack` erreicht ist (`#4030`). | `from`: Quell-Slot<br>`to`: Ziel-Slot | `true`, wenn etwas übertragen wurde | – |
| `boolean transferTo(InventoryContainer target, String definitionId, int count)` | Überträgt atomar `count` Stück in ein anderes Inventar (Zwei-Phasen-Commit). Passt nicht alles ins Ziel, werden beide Seiten zurückgerollt. | `target`: Ziel<br>`definitionId`: Item-ID<br>`count`: Anzahl | `true`, wenn übertragen | – |

## `InventoryTransaction`

```text
interface InventoryTransaction extends AutoCloseable
```

Transaktion auf einem `InventoryContainer` (`#4024`). Alle Operationen wirken zunächst nur auf eine Arbeitskopie; erst `commit()` übernimmt sie atomar, `rollback()` verwirft sie. Jede einzelne Operation ist ihrerseits alles-oder-nichts. Für Transaktionen über mehrere Container gilt das Zwei-Phasen-Protokoll `prepare()` (alle) → `commit()` (alle).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean insert(ItemInstance stack)` | Fügt einen Stapel vollständig ein (zuerst auf passende Stapel, dann in freie Slots). | `stack`: Stapel | `true`, wenn alles Platz fand; sonst bleibt die Arbeitskopie unverändert | – |
| `List<ItemInstance> extract(String definitionId, int count)` | Entnimmt genau `count` Stück einer Item-ID. | `definitionId`: Item-ID<br>`count`: Anzahl (`> 0`) | entnommene Teilstapel oder leere Liste, wenn nicht genug vorhanden ist (dann unverändert) | – |
| `boolean split(int slot, int amount)` | Spaltet `amount` Stück eines Slots in einen freien Slot ab (neue UUID). | `slot`: Quell-Slot<br>`amount`: Anzahl (`1..count-1`) | `true` bei Erfolg; sonst unverändert | – |
| `boolean merge(int from, int to)` | Führt den Stapel aus `from` in `to` zusammen, soweit er bis `maxStack` passt (`#4030`). Nur Stapel mit gleicher Definition, Haltbarkeit und Daten (`ItemInstance#stacksWith`) werden verbunden; der Rest bleibt im Quell-Slot. Die Standardimplementierung unterstützt das nicht. | `from`: Quell-Slot<br>`to`: Ziel-Slot | `true`, wenn mindestens ein Stück übertragen wurde; sonst unverändert | `UnsupportedOperationException`: wenn die Implementierung Zusammenführen nicht unterstützt |
| `boolean prepare()` | Prüft, ob die Transaktion übernommen werden kann (keine konkurrierende Änderung seit `begin`). | – | `true`, wenn `commit()` gelingen wird | – |
| `void commit()` | Übernimmt die Arbeitskopie atomar. | – | – | `IllegalStateException`: wenn die Transaktion nicht offen ist oder der Container zwischenzeitlich geändert wurde |
| `void rollback()` | Verwirft die Arbeitskopie (idempotent). | – | – | – |
| `boolean isOpen()` | Liefert, ob die Transaktion noch offen ist. | – | `true`, wenn weder übernommen noch verworfen | – |
| `void close()` | Verwirft eine noch offene Transaktion. | – | – | – |

## `ItemCategory`

```text
final enum ItemCategory
```

Grundtyp einer `ItemDefinition` (`#4023`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WEAPON` | Waffe. |
| `ARMOR` | Rüstung oder Kleidung. |
| `CONSUMABLE` | Verbrauchsgegenstand. |
| `MATERIAL` | Crafting-Material. |
| `QUEST` | Quest-Gegenstand. |
| `MISC` | Sonstiges. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ItemCategory[] values()` | – | – | – | – |
| `static ItemCategory valueOf(String name)` | – | `name` | – | – |

## `ItemDefinition`

```text
final record ItemDefinition
```

Statische, unveränderliche Item-Definition (`#4023`); wird von beliebig vielen `ItemInstance`s geteilt und zentral in der `ItemRegistry` verwaltet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige ID (z. B. `"sword.iron"`) |
| `category` | `ItemCategory` | Grundtyp |
| `maxStack` | `int` | maximale Stapelgröße (`>= 1`) |
| `baseWeight` | `double` | Basisgewicht je Stück (`>= 0`) |
| `tags` | `Set<String>` | Tags (unveränderlich, sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemDefinition(String id, ItemCategory category, int maxStack, double baseWeight, Set<String> tags)` | Prüft die Komponenten und friert die Tags sortiert ein. | `id`<br>`category`<br>`maxStack`<br>`baseWeight`<br>`tags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasTag(String tag)` | Liefert, ob die Definition ein Tag trägt. | `tag`: Tag | `true`, wenn vorhanden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `ItemCategory category()` | – | – | – | – |
| `int maxStack()` | – | – | – | – |
| `double baseWeight()` | – | – | – | – |
| `Set<String> tags()` | – | – | – | – |

## `ItemInstance`

```text
final class ItemInstance
```

Unveränderliche Item-Instanz (`#4023`): UUID, Stapelgröße, Haltbarkeit und benutzerdefinierte Affix-/NBT-Daten. Die statischen Eigenschaften stehen ausschließlich in der referenzierten `ItemDefinition`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NO_DURABILITY` | `int` | `-1` | Haltbarkeitswert für „keine Haltbarkeit“. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemInstance(UUID uuid, ItemDefinition definition, int count, int durability, TagValue.CompoundTag data)` | Erzeugt eine Instanz. | `uuid`: eindeutige Instanz-ID<br>`definition`: Definition (Referenz aus der `ItemRegistry`)<br>`count`: Stapelgröße (`1..maxStack`)<br>`durability`: Haltbarkeit (`>= 0` oder `NO_DURABILITY`)<br>`data`: benutzerdefinierte Daten (`null` = leer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ItemInstance of(UUID uuid, ItemDefinition definition, int count)` | Erzeugt eine Instanz ohne Haltbarkeit und Zusatzdaten. | `uuid`: Instanz-ID<br>`definition`: Definition<br>`count`: Stapelgröße | Instanz | – |
| `UUID uuid()` | Liefert die Instanz-ID. | – | UUID | – |
| `ItemDefinition definition()` | Liefert die geteilte Definition. | – | Definition | – |
| `int count()` | Liefert die Stapelgröße. | – | Anzahl | – |
| `int durability()` | Liefert die Haltbarkeit. | – | Haltbarkeit oder `NO_DURABILITY` | – |
| `TagValue.CompoundTag data()` | Liefert die benutzerdefinierten Daten. | – | Verbund (nie `null`) | – |
| `double weight()` | Liefert das Gesamtgewicht des Stapels. | – | `count · baseWeight` | – |
| `ItemInstance withCount(int newCount)` | Liefert eine Kopie mit anderer Stapelgröße (gleiche UUID). | `newCount`: neue Anzahl | Instanz | – |
| `ItemInstance withDurability(int newDurability)` | Liefert eine Kopie mit anderer Haltbarkeit. | `newDurability`: neue Haltbarkeit | Instanz | – |
| `ItemInstance withData(String key, TagValue value)` | Liefert eine Kopie mit gesetztem Datenfeld. | `key`: Schlüssel<br>`value`: Wert | Instanz | – |
| `ItemInstance copyAs(UUID newUuid, int newCount)` | Liefert eine Kopie mit neuer UUID (z. B. für abgespaltene Teilstapel). | `newUuid`: neue UUID<br>`newCount`: Anzahl | Instanz | – |
| `boolean stacksWith(ItemInstance other)` | Prüft, ob zwei Instanzen zu einem Stapel zusammengeführt werden dürfen (gleiche Definition, Haltbarkeit und Daten, `maxStack > 1`). | `other`: andere Instanz | `true`, wenn stapelbar | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `ItemInstanceCodec`

```text
final class ItemInstanceCodec
```

JSON- und Binär-Serialisierung von `ItemInstance`s (`#4023`). Gespeichert wird nur die Definitions-ID; beim Laden wird sie über die `ItemRegistry` aufgelöst, sodass die Definitionsreferenz erhalten bleibt. JSON: `{"format":"kagayaki.item/1","uuid":…,"item":…,"count":…,"durability":…,"data":{…}}`, jeder `TagValue` als `{"t":<typ>,"v":<wert>}`; `long` als Dezimal-String, `double` als IEEE-754-Bitmuster (Hex-String) — dadurch bitgenau. Binär (Big Endian): Magic `KITM`, Version, UUID, ID, Anzahl, Haltbarkeit, Daten in Präfixnotation mit Typ-Byte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263096909` | Magic-Zahl `KITM`. |
| `VERSION` | `int` | `1` | Formatversion. |
| `JSON_FORMAT` | `String` | `"kagayaki.item/1"` | Format-Kennung im JSON. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String toJson(ItemInstance item)` | Serialisiert eine Instanz nach JSON. | `item`: Instanz | JSON-Text | – |
| `static JsonObject toJsonTree(ItemInstance item)` | Serialisiert eine Instanz in einen JSON-Baum. | `item`: Instanz | JSON-Objekt | – |
| `static ItemInstance fromJson(String json, ItemRegistry registry)` | Liest eine Instanz aus JSON. | `json`: JSON-Text<br>`registry`: Registry zur Auflösung der Definition | Instanz | `IllegalArgumentException`: bei unbekanntem Format oder unbekannter Item-ID |
| `static ItemInstance fromJsonTree(JsonObject root, ItemRegistry registry)` | Liest eine Instanz aus einem JSON-Baum. | `root`: JSON-Objekt<br>`registry`: Registry | Instanz | – |
| `static byte[] toBinary(ItemInstance item)` | Serialisiert eine Instanz binär. | `item`: Instanz | Bytes | – |
| `static ItemInstance fromBinary(byte[] data, ItemRegistry registry)` | Liest eine Instanz aus Binärdaten. | `data`: Bytes<br>`registry`: Registry | Instanz | `IllegalArgumentException`: bei falscher Magic/Version oder abgeschnittenen Daten |

## `ItemRegistry`

```text
final class ItemRegistry
```

Zentrale Registry der `ItemDefinition`s (`#4023`); Deserialisierung löst IDs hierüber auf, sodass Instanzen stets dieselbe Definitionsreferenz teilen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ItemDefinition register(ItemDefinition definition)` | Registriert eine Definition. Eine identische erneute Registrierung liefert die vorhandene Referenz. | `definition`: Definition | registrierte (kanonische) Referenz | `IllegalArgumentException`: wenn die ID bereits mit abweichender Definition belegt ist |
| `ItemDefinition get(String id)` | Liefert eine Definition. | `id`: Item-ID | Definition | `IllegalArgumentException`: wenn unbekannt |
| `boolean contains(String id)` | Liefert, ob eine ID registriert ist. | `id`: Item-ID | `true`, wenn registriert | – |
| `List<ItemDefinition> definitions()` | Liefert alle Definitionen sortiert nach ID. | – | unveränderliche Liste | – |
| `int size()` | Liefert die Anzahl der Definitionen. | – | Anzahl | – |

## `LedgerEntry`

```text
final record LedgerEntry
```

Unveränderlicher Eintrag im `TransactionLedger` (`#4027`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `long` | laufende Nummer (0-basiert) |
| `kind` | `LedgerEntry.Kind` | Art |
| `reference` | `String` | Referenz (Angebot, Loot-Tabelle, Rezept, Grund) |
| `accepted` | `boolean` | `true`, wenn gebucht; abgelehnte Versuche werden zur Prüfung ebenfalls protokolliert |
| `detail` | `String` | Ablehnungsgrund oder Zusatzinformation |
| `walletDelta` | `SortedMap<String, Long>` | Kontostandsänderungen je Währung |
| `itemDelta` | `SortedMap<String, Long>` | Bestandsänderungen je Item-ID |
| `chainHash` | `long` | verketteter Hash über alle Einträge bis einschließlich diesem |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LedgerEntry(long sequence, LedgerEntry.Kind kind, String reference, boolean accepted, String detail, SortedMap<String, Long> walletDelta, SortedMap<String, Long> itemDelta, long chainHash)` | – | `sequence`<br>`kind`<br>`reference`<br>`accepted`<br>`detail`<br>`walletDelta`<br>`itemDelta`<br>`chainHash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String canonical()` | Liefert die kanonische Textform (Grundlage des Hashes). | – | Textform | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequence()` | – | – | – | – |
| `LedgerEntry.Kind kind()` | – | – | – | – |
| `String reference()` | – | – | – | – |
| `boolean accepted()` | – | – | – | – |
| `String detail()` | – | – | – | – |
| `SortedMap<String, Long> walletDelta()` | – | – | – | – |
| `SortedMap<String, Long> itemDelta()` | – | – | – | – |
| `long chainHash()` | – | – | – | – |

## `LedgerEntry.Kind`

```text
static final enum LedgerEntry.Kind
```

Art eines Eintrags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GRANT` | Gutschrift (z. B. Startkapital, Quest-Belohnung). |
| `PURCHASE` | Händlerkauf. |
| `LOOT` | Loot-Wurf. |
| `CRAFT` | Crafting-Versuch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LedgerEntry.Kind[] values()` | – | – | – | – |
| `static LedgerEntry.Kind valueOf(String name)` | – | `name` | – | – |

## `LootRoller`

```text
final class LootRoller
```

Verschachtelte gewichtete Loot-Tabellen mit Garantie-, Bedingungs- und Pity-Logik (`#4046`). Ein `roll` ist eine Ziehung. Ein Eintrag mit `Kind#TABLE` zieht rekursiv aus einer Unter-Tabelle. `guaranteed`-Einträge fallen bei jeder Ziehung aus. Einträge mit `requiredFlag` erscheinen nur, wenn das Flag gesetzt ist (z. B. Quest aktiv). Ein Pity-Limit `n` garantiert den Drop spätestens bei der n-ten Ziehung ohne vorherigen Drop; danach startet der Zähler neu.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DEPTH` | `int` | `16` | Maximale Verschachtelungstiefe, schützt vor zyklischen Tabellen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LootRoller()` | Erzeugt eine leere Loot-Umgebung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String tableId, List<LootRoller.Node> nodes)` | Registriert eine Tabelle. | `tableId`: Tabellen-ID<br>`nodes`: Einträge | – | – |
| `List<String> roll(String tableId, Set<String> flags, SeededRandom random)` | Führt eine Ziehung aus. | `tableId`: Tabelle<br>`flags`: aktive Bedingungsflags<br>`random`: Zufallsquelle | gezogene Item-IDs (leer, wenn nichts fällt) | – |

## `LootRoller.Kind`

```text
static final enum LootRoller.Kind
```

Art eines Eintrags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ITEM` | Direkter Item-Drop. |
| `TABLE` | Verweis auf eine andere Tabelle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LootRoller.Kind[] values()` | – | – | – | – |
| `static LootRoller.Kind valueOf(String name)` | – | `name` | – | – |

## `LootRoller.Node`

```text
static final record LootRoller.Node
```

Gewichteter Eintrag einer Tabelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `LootRoller.Kind` | Art des Eintrags |
| `target` | `String` | Item-ID oder Tabellen-ID |
| `weight` | `int` | Gewicht (`>= 1`) |
| `guaranteed` | `boolean` | `true`: fällt bei jeder Ziehung aus, ohne Gewichtung |
| `requiredFlag` | `String` | Flag, das gesetzt sein muss; `null` für immer aktiv |
| `pityLimit` | `int` | Pity-Limit (`0` = kein Pity; nur für `Kind#ITEM`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(LootRoller.Kind kind, String target, int weight, boolean guaranteed, String requiredFlag, int pityLimit)` | Prüft die Komponenten. | `kind`<br>`target`<br>`weight`<br>`guaranteed`<br>`requiredFlag`<br>`pityLimit` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LootRoller.Kind kind()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `int weight()` | – | – | – | – |
| `boolean guaranteed()` | – | – | – | – |
| `String requiredFlag()` | – | – | – | – |
| `int pityLimit()` | – | – | – | – |

## `LootTable`

```text
final record LootTable
```

Gewichtete Loot-Tabelle (`#4027`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Tabellen-ID |
| `rolls` | `int` | Anzahl Ziehungen |
| `entries` | `List<LootTable.Entry>` | gewichtete Einträge |
| `currency` | `String` | Währung des Münzanteils |
| `minCoins` | `int` | minimale Münzen |
| `maxCoins` | `int` | maximale Münzen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LootTable(String id, int rolls, List<LootTable.Entry> entries, String currency, int minCoins, int maxCoins)` | Prüft die Komponenten. | `id`<br>`rolls`<br>`entries`<br>`currency`<br>`minCoins`<br>`maxCoins` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int totalWeight()` | Liefert die Gewichtssumme. | – | Summe | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int rolls()` | – | – | – | – |
| `List<LootTable.Entry> entries()` | – | – | – | – |
| `String currency()` | – | – | – | – |
| `int minCoins()` | – | – | – | – |
| `int maxCoins()` | – | – | – | – |

## `LootTable.Entry`

```text
static final record LootTable.Entry
```

Gewichteter Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemId` | `String` | Item-ID |
| `weight` | `int` | Gewicht (`> 0`) |
| `minCount` | `int` | minimale Anzahl |
| `maxCount` | `int` | maximale Anzahl |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String itemId, int weight, int minCount, int maxCount)` | Prüft die Komponenten. | `itemId`<br>`weight`<br>`minCount`<br>`maxCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String itemId()` | – | – | – | – |
| `int weight()` | – | – | – | – |
| `int minCount()` | – | – | – | – |
| `int maxCount()` | – | – | – | – |

## `MerchantOffer`

```text
final record MerchantOffer
```

Händlerangebot (`#4027`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `merchantId` | `String` | Händler |
| `itemId` | `String` | angebotenes Item |
| `count` | `int` | Anzahl je Kauf |
| `currency` | `String` | Währung |
| `price` | `long` | Gesamtpreis je Kauf |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MerchantOffer(String merchantId, String itemId, int count, String currency, long price)` | Prüft die Komponenten. | `merchantId`<br>`itemId`<br>`count`<br>`currency`<br>`price` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String merchantId()` | – | – | – | – |
| `String itemId()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `String currency()` | – | – | – | – |
| `long price()` | – | – | – | – |

## `MerchantSession`

```text
final class MerchantSession
```

Händler-Sitzung mit Kauf, Verkauf und Rückkauf-Ringpuffer (`#4047`). Verkaufte Stapel bleiben die letzten `BUYBACK_CAPACITY` Verkäufe im Rückkauf-Puffer, mit Originalinstanz (UUID, Anzahl, Daten/Affixe) und dem gezahlten Verkaufspreis. Jede Operation läuft in einer `InventoryTransaction`; Geldfluss und Inventar ändern sich nur gemeinsam.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUYBACK_CAPACITY` | `int` | `10` | Maximale Anzahl Einträge im Rückkauf-Puffer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MerchantSession(String merchantId, String currency, List<MerchantOffer> offers, Map<String, Long> unitSellPrices, ItemRegistry items)` | Erzeugt eine Händler-Sitzung. | `merchantId`: Händler-ID<br>`currency`: Währung der Verkaufspreise<br>`offers`: Kaufangebote<br>`unitSellPrices`: Verkaufspreis je Stück je Item-ID (in `currency`)<br>`items`: Item-Definitionen für die Angebote | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String merchantId()` | Liefert die Händler-ID. | – | ID | – |
| `List<MerchantSession.Sold> buybackEntries()` | Liefert den aktuellen Rückkauf-Puffer, neuester Eintrag zuerst. | – | unveränderliche Kopie | – |
| `MerchantSession.Outcome buy(int offerIndex, Wallet wallet, InventoryContainer inventory, Supplier<UUID> ids)` | Kauft ein Angebot. | `offerIndex`: Angebotsindex<br>`wallet`: Guthaben des Spielers<br>`inventory`: Inventar des Spielers<br>`ids`: UUID-Quelle für den neuen Stapel | Ergebnis | – |
| `MerchantSession.Outcome sell(UUID instanceId, Wallet wallet, InventoryContainer inventory)` | Verkauft einen Stapel aus dem Inventar. Der Stapel muss als Ganzes entnehmbar sein, damit die Originalinstanz exakt erhalten bleibt. | `instanceId`: UUID des Stapels<br>`wallet`: Guthaben des Spielers<br>`inventory`: Inventar des Spielers | Ergebnis | – |
| `MerchantSession.Outcome buyback(int index, Wallet wallet, InventoryContainer inventory)` | Holt einen verkauften Stapel zurück: Originalinstanz zum exakt gezahlten Verkaufspreis. | `index`: Index im Puffer (0 = zuletzt verkauft)<br>`wallet`: Guthaben des Spielers<br>`inventory`: Inventar des Spielers | Ergebnis | – |

## `MerchantSession.Outcome`

```text
static final enum MerchantSession.Outcome
```

Ergebnis einer Händler-Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Erfolgreich ausgeführt. |
| `INVALID_INDEX` | Angebots- oder Pufferindex außerhalb des gültigen Bereichs. |
| `NOT_IN_INVENTORY` | Nicht im Inventar oder nicht als Ganzes entnehmbar. |
| `NOT_SELLABLE` | Item kann nicht verkauft werden (kein Verkaufspreis). |
| `NO_FUNDS` | Nicht genug Guthaben. |
| `INVENTORY_FULL` | Kein Platz im Inventar. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MerchantSession.Outcome[] values()` | – | – | – | – |
| `static MerchantSession.Outcome valueOf(String name)` | – | `name` | – | – |

## `MerchantSession.Sold`

```text
static final record MerchantSession.Sold
```

Verkaufter Stapel im Rückkauf-Puffer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `original` | `ItemInstance` | Originalinstanz mit unveränderter UUID und Daten |
| `currency` | `String` | Währung des Verkaufspreises |
| `price` | `long` | gezahlter Verkaufspreis, der beim Rückkauf exakt berechnet wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sold(ItemInstance original, String currency, long price)` | Prüft die Komponenten. | `original`<br>`currency`<br>`price` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ItemInstance original()` | – | – | – | – |
| `String currency()` | – | – | – | – |
| `long price()` | – | – | – | – |

## `ModifierLayer`

```text
final enum ModifierLayer
```

Modifier-Schichten der Stat-Pipeline (`#4022`) in fester Auswertungsreihenfolge. Endwert = `(basis + Σ FLAT) · (1 + Σ ADDITIVE_PERCENT) · Π (1 + MULTIPLICATIVE_PERCENT)`; ein `OVERRIDE`-Modifier ersetzt das Ergebnis vollständig (der zuletzt hinzugefügte gewinnt).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLAT` | Absoluter Zuschlag auf den Basiswert. |
| `ADDITIVE_PERCENT` | Additive Prozentwerte, untereinander summiert (`0.1` = +10 %). |
| `MULTIPLICATIVE_PERCENT` | Multiplikative Prozentwerte, untereinander multipliziert (`0.1` = ×1,1). |
| `OVERRIDE` | Ersetzt den berechneten Wert vollständig. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModifierLayer[] values()` | – | – | – | – |
| `static ModifierLayer valueOf(String name)` | – | `name` | – | – |

## `PlatformerBody2D`

```text
final class PlatformerBody2D
```

Platformer-Körper mit Coyote-Time, Jump-Buffering und variabler Sprunghöhe (`#3035`). Simuliert deterministisch in festen 60-Hz-Schritten; y wächst nach unten. Zeitfenster werden in ganzen Frames ausgewertet (`frames * 1000 <= millis * 60`), ohne Gleitkomma-Summen. Feste Körper sind achsenparallele Rechtecke.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HZ` | `int` | `60` | Simulationsrate. |
| `COYOTE_MILLIS` | `int` | `100` | Coyote-Time nach Verlassen einer Kante. |
| `BUFFER_MILLIS` | `int` | `120` | Puffer für Sprungeingaben vor Bodenkontakt. |
| `RUN_SPEED` | `double` | `180.0` | Laufgeschwindigkeit in Einheiten je Sekunde. |
| `GRAVITY` | `double` | `1500.0` | Schwerkraft in Einheiten je Sekunde². |
| `JUMP_SPEED` | `double` | `480.0` | Absprunggeschwindigkeit in Einheiten je Sekunde. |
| `MAX_FALL` | `double` | `720.0` | Größte Fallgeschwindigkeit. |
| `JUMP_CUT` | `double` | `0.45` | Faktor, mit dem die Steiggeschwindigkeit beim Loslassen gekappt wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformerBody2D(List<Rect2f> solids, double x, double y, double width, double height)` | Erzeugt einen Körper. | `solids`: feste Rechtecke<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite (`> 0`)<br>`height`: Höhe (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean step(double move, boolean jumpPressed, boolean jumpHeld)` | Simuliert einen Frame. | `move`: Laufrichtung `-1..1`<br>`jumpPressed`: Sprungtaste wurde in diesem Frame gedrückt<br>`jumpHeld`: Sprungtaste ist gehalten | `true`, wenn in diesem Frame abgesprungen wurde | – |
| `double x()` | Linke Kante. | – | x | – |
| `double y()` | Obere Kante. | – | y | – |
| `double vy()` | Vertikale Geschwindigkeit (negativ = steigend). | – | vy | – |
| `boolean isGrounded()` | Bodenkontakt nach dem letzten Frame. | – | `true` am Boden | – |

## `PlatformerSubsystem`

```text
final class PlatformerSubsystem extends AbstractGenreSubsystem
```

Platformer-Modul (`#3024`, DSL-Modul `physics`): deterministische Festkomma-Bewegung (Milli-Einheiten, 60 Hz) mit Schwerkraft, Sprung, Boden bei `y = 0`, Levelgrenzen und einsammelbaren Münzen. Befehle: `move <-1|0|1>` (horizontale Eingabe), `jump` (nur am Boden).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LEVEL_WIDTH` | `int` | `64000` | Levelbreite in Milli-Einheiten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformerSubsystem()` | Erzeugt das Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int x()` | Liefert die horizontale Position. | – | x in Milli-Einheiten | – |
| `int y()` | Liefert die Höhe über dem Boden. | – | y in Milli-Einheiten | – |

## `Recipe`

```text
final record Recipe
```

Crafting-Rezept (`#4027`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Rezept-ID |
| `inputs` | `SortedMap<String, Integer>` | verbrauchte Items (ID → Anzahl), sortiert |
| `outputId` | `String` | Ergebnis-Item |
| `outputCount` | `int` | Ergebnis-Anzahl |
| `successPermille` | `int` | Erfolgschance in Promille (`0..1000`); bei Misserfolg sind die Zutaten verbraucht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Recipe(String id, SortedMap<String, Integer> inputs, String outputId, int outputCount, int successPermille)` | Prüft die Komponenten. | `id`<br>`inputs`<br>`outputId`<br>`outputCount`<br>`successPermille` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `SortedMap<String, Integer> inputs()` | – | – | – | – |
| `String outputId()` | – | – | – | – |
| `int outputCount()` | – | – | – | – |
| `int successPermille()` | – | – | – | – |

## `RecipeRegistry`

```text
final class RecipeRegistry
```

Crafting-Rezept-Registry mit atomarer Zutaten-Transaktion (`#4045`). Zutaten-Schlüssel sind Item-IDs. Ein Schlüssel mit führendem `#` ist ein Tag-Platzhalter (z. B. `#AnyWood` passt auf jedes Item mit Tag `AnyWood`). Ein Craft läuft in einer einzigen `InventoryTransaction`: Bestände werden vorab geprüft, die Zutaten atomar entnommen und das Ergebnis eingefügt. Ist kein Platz für das Ergebnis, bleibt das Inventar unverändert. Bei einem Fehlschlag der Erfolgswürfelung sind die Zutaten verbraucht (`Recipe#successPermille()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TAG_PREFIX` | `char` | `#` | Tag-Präfix für Platzhalter-Zutaten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RecipeRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(Recipe recipe, String requiredFlag)` | Registriert ein Rezept. | `recipe`: Rezept<br>`requiredFlag`: Freischaltflag, das im Craft-Aufruf gesetzt sein muss; `null` für frei verfügbar | – | – |
| `RecipeRegistry.Outcome craft(String recipeId, InventoryContainer inventory, ItemRegistry items, Set<String> flags, SeededRandom random, Supplier<UUID> ids)` | Führt ein Rezept aus. | `recipeId`: Rezept-ID<br>`inventory`: Inventar, aus dem Zutaten genommen und in das das Ergebnis gelegt wird<br>`items`: Item-Definitionen für das Ergebnis<br>`flags`: aktive Freischaltflags<br>`random`: Würfel für die Erfolgschance<br>`ids`: UUID-Quelle für das Ergebnis | Ergebnis des Versuchs | – |

## `RecipeRegistry.Outcome`

```text
static final enum RecipeRegistry.Outcome
```

Ergebnis eines Crafting-Versuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNKNOWN_RECIPE` | Rezept unbekannt. |
| `LOCKED` | Freischaltbedingung nicht erfüllt. |
| `MISSING_INGREDIENTS` | Zutaten fehlen; Inventar unverändert. |
| `FAILED_ROLL` | Erfolgswürfel verfehlt; Zutaten verbraucht, kein Ergebnis. |
| `OUTPUT_BLOCKED` | Ergebnis passt nicht ins Inventar; Inventar unverändert. |
| `CRAFTED` | Erfolgreich hergestellt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RecipeRegistry.Outcome[] values()` | – | – | – | – |
| `static RecipeRegistry.Outcome valueOf(String name)` | – | `name` | – | – |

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
