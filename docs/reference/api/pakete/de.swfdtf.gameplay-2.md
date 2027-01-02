# `de.swfdtf.gameplay`: EvidenceBoardGraph.Claim bis TacticalUtilityAi.ActorState

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `OneWayTileCollider`

```text
final class OneWayTileCollider
```

Einweg-Plattformen und zerbrechliche Blöcke für `ACTION_PLATFORMER_2D` (`#3062`): lässt Körper von unten durch Einweg-Plattformen springen, landet nur bei Abwärtsbewegung (`vy > 0`) und vorheriger Fußposition oberhalb der Plattformkante (ohne Tunneling/Durchfallen) und unterstützt gezieltes Absteigen per `Down + Jump`. Zerbrechliche Blöcke blockieren allseitig bis zum Zerbrechen. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DROP_THROUGH_FRAMES` | `int` | `8` | Standarddauer des `Down + Jump`-Durchfallfensters in 60-Hz-Frames. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OneWayTileCollider()` | Erzeugt einen leeren Collider für Einweg-Plattformen und zerbrechliche Blöcke. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addOneWayPlatform(String id, Rect2f bounds)` | Fügt eine Einweg-Plattform hinzu. | `id`: eindeutige Kennung<br>`bounds`: Plattformrechteck | – | – |
| `void addBreakableBlock(String id, Rect2f bounds, int durability)` | Fügt einen zerbrechlichen Block hinzu. | `id`: eindeutige Kennung<br>`bounds`: Blockrechteck<br>`durability`: Treffer bis zum Zerbrechen (`>= 1`) | – | – |
| `boolean damageBlock(String id, int amount)` | Beschädigt einen zerbrechlichen Block um `amount` Punkte. | `id`: Block-Kennung<br>`amount`: Schadenspunkte (`>= 1`) | `true`, wenn der Block durch diesen Treffer zerbrochen ist | – |
| `boolean isBroken(String id)` | Prüft, ob ein zerbrechlicher Block bereits zerbrochen ist. | `id`: Block-Kennung | `true` wenn zerbrochen | – |
| `int remainingDurability(String id)` | Liefert die verbleibende Haltbarkeit eines zerbrechlichen Blocks. | `id`: Block-Kennung | Haltbarkeit (`0` wenn zerbrochen) | – |
| `void resetBreakables()` | Stellt alle zerbrechlichen Blöcke auf ihre volle Haltbarkeit zurück. | – | – | – |
| `List<OneWayTileCollider.OneWayPlatform> oneWayPlatforms()` | Liefert alle registrierten Einweg-Plattformen. | – | Plattformliste | – |
| `List<OneWayTileCollider.BreakableBlockState> breakableBlocks()` | Liefert den Zustand aller registrierten zerbrechlichen Blöcke. | – | Blockzustände | – |
| `OneWayTileCollider.VerticalResolution resolveVertical(double bodyX, double prevY, double nextY, double width, double height, double vy, boolean dropThrough)` | Löst vertikale Bewegung gegen Einweg-Plattformen und unzerbrochene Blöcke auf. Einweg-Plattformen blockieren ausschließlich bei `vy > 0`, horizontaler Überlappung, nicht aktivem `dropThrough` und vorheriger Fußposition `prevY + height <= platformTop + EPSILON`, sofern `nextY + height >= platformTop - EPSILON` gilt (swept ohne Durchfallen). | `bodyX`: horizontale linke Körperkante<br>`prevY`: obere Körperkante vor dem Schritt<br>`nextY`: gewünschte obere Körperkante nach dem Schritt<br>`width`: Körperbreite<br>`height`: Körperhöhe<br>`vy`: aktuelle Vertikalgeschwindigkeit (`> 0` = fallend, `< 0` = steigend)<br>`dropThrough`: `true` bei `Down + Jump` zum Durchfallen durch Einweg-Plattformen | aufgelöste Vertikalposition und Ereignisse | – |
| `double resolveHorizontalBreakables(double prevX, double nextX, double bodyY, double width, double height, boolean breakOnHit)` | Löst horizontale Bewegung gegen noch unzerbrochene Blöcke auf. Optional können Treffer bei einem Dash den berührten Block beschädigen. | `prevX`: linke Kante vor dem Schritt<br>`nextX`: gewünschte linke Kante nach dem Schritt<br>`bodyY`: obere Körperkante<br>`width`: Körperbreite<br>`height`: Körperhöhe<br>`breakOnHit`: `true` (z. B. beim Dash), um einen berührten Block zu beschädigen | aufgelöste horizontale Position | – |
| `boolean isSupportedOnOneWay(double bodyX, double bodyY, double width, double height, boolean dropThrough)` | Prüft, ob der Körper aktuell auf einer Einweg-Plattform steht. | `bodyX`: linke Körperkante<br>`bodyY`: obere Körperkante<br>`width`: Körperbreite<br>`height`: Körperhöhe<br>`dropThrough`: `true`, wenn Durchfallen aktiv ist | `true` bei Kontakt mit einer Einweg-Plattform | – |
| `boolean isSupportedOnBreakable(double bodyX, double bodyY, double width, double height)` | Prüft, ob der Körper auf einem noch unzerbrochenen Block steht. | `bodyX`: linke Körperkante<br>`bodyY`: obere Körperkante<br>`width`: Körperbreite<br>`height`: Körperhöhe | `true` bei Stand auf einem Block | – |

## `OneWayTileCollider.BreakableBlockState`

```text
static final record OneWayTileCollider.BreakableBlockState
```

Unveränderliche Sicht auf den Zustand eines zerbrechlichen Blocks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Block-Kennung |
| `bounds` | `Rect2f` | Kollisionsrechteck |
| `durability` | `int` | verbleibende Haltbarkeit (`0` = zerbrochen) |
| `maxDurability` | `int` | anfängliche Haltbarkeit |
| `broken` | `boolean` | `true`, wenn zerbrochen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BreakableBlockState(String id, Rect2f bounds, int durability, int maxDurability, boolean broken)` | – | `id`<br>`bounds`<br>`durability`<br>`maxDurability`<br>`broken` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `int durability()` | – | – | – | – |
| `int maxDurability()` | – | – | – | – |
| `boolean broken()` | – | – | – | – |

## `OneWayTileCollider.OneWayPlatform`

```text
static final record OneWayTileCollider.OneWayPlatform
```

Einweg-Plattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `bounds` | `Rect2f` | Rechteck der Plattform (Oberkante ist `bounds.y()`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OneWayPlatform(String id, Rect2f bounds)` | Prüft die Eingaben. | `id`<br>`bounds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |

## `OneWayTileCollider.VerticalResolution`

```text
static final record OneWayTileCollider.VerticalResolution
```

Ergebnis der vertikalen Kollisionsauflösung gegen Einweg-Plattformen und zerbrechliche Blöcke.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `y` | `double` | aufgelöste obere Körperkante |
| `vy` | `double` | aufgelöste Vertikalgeschwindigkeit |
| `landed` | `boolean` | `true`, wenn auf einer Plattform oder einem Block gelandet |
| `landedSurfaceId` | `String` | Kennung der getroffenen Plattform/Fläche (oder leer) |
| `brokenBlockId` | `String` | Kennung eines bei diesem Schritt zerbrochenen Blocks (oder leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerticalResolution(double y, double vy, boolean landed, String landedSurfaceId, String brokenBlockId)` | – | `y`<br>`vy`<br>`landed`<br>`landedSurfaceId`<br>`brokenBlockId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double y()` | – | – | – | – |
| `double vy()` | – | – | – | – |
| `boolean landed()` | – | – | – | – |
| `String landedSurfaceId()` | – | – | – | – |
| `String brokenBlockId()` | – | – | – | – |

## `PlatformerAbilities`

```text
final class PlatformerAbilities
```

Erweiterte Platformer-Fähigkeiten für `ACTION_PLATFORMER_2D` (`#3061`): ergänzt die 60-Hz-Basissprung-Physik (`PlatformerBody2D`) um kontrolliertes Wall-Sliding, Wall-Jump mit Abstoßimpuls und einen 8-Wege-Air-Dash mit Cooldown-Anzeige. Der Dash ignoriert während 150 ms (9 Frames bei 60 Hz) die Schwerkraft vollständig und stellt danach den Bewegungsimpuls sauber wieder her. Optional bindet er `OneWayTileCollider` (`#3062`) und `CombatJuiceController` (`#3063`) ein. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HZ` | `int` | `60` | Simulationsrate in Hz. |
| `DASH_DURATION_MILLIS` | `int` | `150` | Dash-Dauer in Millisekunden (9 Frames bei 60 Hz, schwerkraftfrei). |
| `DASH_COOLDOWN_MILLIS` | `int` | `500` | Dash-Abklingzeit in Millisekunden (30 Frames bei 60 Hz). |
| `DASH_SPEED` | `double` | `540.0` | Dash-Geschwindigkeit in Einheiten je Sekunde. |
| `WALL_SLIDE_MAX_FALL` | `double` | `120.0` | Maximale Fallgeschwindigkeit beim Wandgleiten. |
| `WALL_JUMP_SPEED_X` | `double` | `260.0` | Horizontale Abstoßgeschwindigkeit beim Wall-Jump. |
| `WALL_JUMP_SPEED_Y` | `double` | `460.0` | Vertikale Absprunggeschwindigkeit beim Wall-Jump. |
| `WALL_COYOTE_MILLIS` | `int` | `80` | Kulanzzeit nach Wandkontakt für Wall-Jumps in Millisekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformerAbilities(List<Rect2f> solids, double x, double y, double width, double height)` | Erzeugt den erweiterten Platformer-Körper ohne optionale Zusatz-Collider. | `solids`: feste Rechtecke<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite (`> 0`)<br>`height`: Höhe (`> 0`) | – |
| `PlatformerAbilities(List<Rect2f> solids, OneWayTileCollider oneWayCollider, CombatJuiceController combatJuice, double x, double y, double width, double height)` | Erzeugt den erweiterten Platformer-Körper mit optionalem `OneWayTileCollider` und `CombatJuiceController`. | `solids`: feste Rechtecke<br>`oneWayCollider`: Einweg-Plattformen und zerbrechliche Blöcke (optional `null`)<br>`combatJuice`: Hitstop-/Knockback-/I-Frame-Controller (optional `null`)<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite (`> 0`)<br>`height`: Höhe (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PlatformerAbilities.StepEvent step(PlatformerAbilities.Input input)` | Simuliert einen 60-Hz-Frame inklusive Wall-Slide, Wall-Jump, 8-Wege-Dash, Einweg-Plattformen und optionalem Hitstop/Knockback. | `input`: Frame-Eingabe | ausgelöste Ereignisse | – |
| `double x()` | Linke Körperkante. | – | x | – |
| `double y()` | Obere Körperkante. | – | y | – |
| `double vx()` | Horizontale Geschwindigkeit. | – | vx | – |
| `double vy()` | Vertikale Geschwindigkeit (negativ = steigend). | – | vy | – |
| `int facing()` | Blickrichtung (`-1` links, `+1` rechts). | – | Blickrichtung | – |
| `boolean isGrounded()` | Gibt an, ob der Körper am Boden oder auf einer Plattform steht. | – | `true` bei Bodenkontakt | – |
| `boolean isWallSliding()` | Gibt an, ob der Körper aktuell kontrolliert an einer Wand gleitet. | – | `true` beim Wall-Slide | – |
| `int wallSide()` | Liefert die aktuell berührte Wandseite (`-1` links, `0` keine, `+1` rechts). | – | Wandseite | – |
| `boolean isDashing()` | Gibt an, ob der 8-Wege-Dash gerade aktiv ist. | – | `true` während des 150-ms-Dashs | – |
| `int dashRemainingMillis()` | Verbleibende aktive Dash-Dauer in Millisekunden. | – | Restdauer in ms | – |
| `int dashCooldownRemainingMillis()` | Verbleibende Dash-Abklingzeit in Millisekunden für die Cooldown-Anzeige. | – | verbleibender Cooldown in ms (`0` = bereit) | – |
| `double dashCooldownRatio()` | Normierter Cooldown-Fortschritt (`0.0` = bereit, `1.0` = voller Cooldown). | – | Wert im Intervall `[0.0, 1.0]` | – |
| `boolean canDash()` | Prüft, ob ein neuer Dash ausgelöst werden kann. | – | `true`, wenn Cooldown abgelaufen und Boden- oder Luft-Dash verfügbar ist | – |

## `PlatformerAbilities.Input`

```text
static final record PlatformerAbilities.Input
```

Eingabe für einen 60-Hz-Simulationsschritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `moveX` | `double` | horizontale Eingabe (`-1..1`) |
| `moveY` | `double` | vertikale Eingabe (`-1..1`, negativ = oben, positiv = unten) |
| `jumpPressed` | `boolean` | Sprungtaste wurde in diesem Frame neu gedrückt |
| `jumpHeld` | `boolean` | Sprungtaste ist gehalten |
| `dashPressed` | `boolean` | Dash-Taste wurde in diesem Frame neu gedrückt |
| `downHeld` | `boolean` | Runter-Taste ist gehalten (für `Down + Jump` auf Einweg-Plattformen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Input(double moveX, double moveY, boolean jumpPressed, boolean jumpHeld, boolean dashPressed, boolean downHeld)` | – | `moveX`<br>`moveY`<br>`jumpPressed`<br>`jumpHeld`<br>`dashPressed`<br>`downHeld` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformerAbilities.Input of(double moveX, boolean jumpPressed, boolean jumpHeld)` | Kurzform für horizontales Laufen und Springen ohne Dash oder Absteigen. | `moveX`: horizontale Eingabe (`-1..1`)<br>`jumpPressed`: Sprung gedrückt<br>`jumpHeld`: Sprung gehalten | Eingabeobjekt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double moveX()` | – | – | – | – |
| `double moveY()` | – | – | – | – |
| `boolean jumpPressed()` | – | – | – | – |
| `boolean jumpHeld()` | – | – | – | – |
| `boolean dashPressed()` | – | – | – | – |
| `boolean downHeld()` | – | – | – | – |

## `PlatformerAbilities.StepEvent`

```text
static final record PlatformerAbilities.StepEvent
```

Ereignisse eines simulierten Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `jumped` | `boolean` | normaler Sprung ausgelöst |
| `wallJumped` | `boolean` | Wall-Jump ausgelöst |
| `dashed` | `boolean` | 8-Wege-Dash ausgelöst |
| `droppedThrough` | `boolean` | Abstieg durch eine Einweg-Plattform gestartet |
| `hitstopFrozen` | `boolean` | `true`, wenn Hitstop den Frame eingefroren hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StepEvent(boolean jumped, boolean wallJumped, boolean dashed, boolean droppedThrough, boolean hitstopFrozen)` | – | `jumped`<br>`wallJumped`<br>`dashed`<br>`droppedThrough`<br>`hitstopFrozen` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean jumped()` | – | – | – | – |
| `boolean wallJumped()` | – | – | – | – |
| `boolean dashed()` | – | – | – | – |
| `boolean droppedThrough()` | – | – | – | – |
| `boolean hitstopFrozen()` | – | – | – | – |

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

## `RelicEventBus`

```text
final class RelicEventBus
```

Relikt-Trigger-Bus und Karten-Upgrade-System für `CARD_DECKBUILDER` (`#3068`): führt passive Relikt-Effekte an den Haken `Hook#ON_COMBAT_START`, `Hook#ON_CARD_PLAY`, `Hook#ON_TURN_END` und `Hook#ON_SHUFFLE` in deterministischer Reihenfolge (Priorität aufsteigend, dann Registrierungsreihenfolge) aus und ermöglicht das gezielte Aufwerten von `Card`-Instanzen inklusive dynamischer Tooltip-Aktualisierung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelicEventBus()` | Erzeugt einen neuen Relikt-Bus mit den Standard-Upgrade-Spezifikationen der Starter-Karten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(RelicEventBus.Relic relic)` | Registriert ein Relikt am Bus. Bei identischer ID wird die vorherige Registrierung ersetzt. | `relic`: Relikt | – | – |
| `boolean unregister(String relicId)` | Entfernt ein Relikt anhand seiner ID. | `relicId`: Relikt-ID | `true`, wenn entfernt | – |
| `List<RelicEventBus.Relic> relics()` | Liefert alle registrierten Relikte in ihrer deterministischen Ausführungsreihenfolge. | – | sortierte Reliktliste | – |
| `List<String> fire(RelicEventBus.Hook hook, RelicEventBus.RelicContext context)` | Löst alle für `hook` registrierten Relikte in deterministischer Reihenfolge aus. | `hook`: auszulösender Haken<br>`context`: Relikt-Kontext | IDs der ausgeführten Relikte in Ausführungsreihenfolge | – |
| `RelicEventBus.RelicContext onCombatStart(CardCombatEngine engine)` | Komfortmethode für `Hook#ON_COMBAT_START`. | `engine`: optionale Kampf-Engine | Kontext mit akkumulierten Effekten | – |
| `RelicEventBus.RelicContext onCardPlay(int turn, CardCombatEngine.Card card, CardCombatEngine engine)` | Komfortmethode für `Hook#ON_CARD_PLAY`. | `turn`: aktueller Zug<br>`card`: gespielte Karte<br>`engine`: optionale Kampf-Engine | Kontext mit akkumulierten Effekten | – |
| `RelicEventBus.RelicContext onTurnEnd(int turn, CardCombatEngine engine)` | Komfortmethode für `Hook#ON_TURN_END`. | `turn`: aktueller Zug<br>`engine`: optionale Kampf-Engine | Kontext mit akkumulierten Effekten | – |
| `RelicEventBus.RelicContext onShuffle(int turn, CardCombatEngine engine)` | Komfortmethode für `Hook#ON_SHUFFLE`. | `turn`: aktueller Zug<br>`engine`: optionale Kampf-Engine | Kontext mit akkumulierten Effekten | – |
| `void registerUpgradeSpec(String cardId, RelicEventBus.CardUpgradeSpec spec)` | Registriert eine Upgrade-Spezifikation für eine Karten-ID. | `cardId`: Basis-Karten-ID (ohne `"+"`)<br>`spec`: Upgrade-Regel und Tooltip-Vorlage | – | – |
| `void registerDefaultStarterUpgrades()` | Registriert die Standard-Upgrade-Regeln für sämtliche Starter- und Shop-Karten von `CARD_DECKBUILDER`. | – | – | – |
| `RelicEventBus.UpgradedCardView inspectCard(CardCombatEngine.Card card)` | Erzeugt die aktuelle Tooltip- und Namensansicht einer Karte (unaufgewertet oder bereits aufgewertet). | `card`: Karte | Kartenansicht mit dynamisch aufgelöstem Tooltip | – |
| `RelicEventBus.UpgradedCardView upgradeCard(CardCombatEngine.Card card)` | Wertet eine Karte gemäß ihrer `CardUpgradeSpec` exakt auf und berechnet den aktualisierten Tooltip dynamisch neu. | `card`: Basis- oder bereits aufgewertete Karte | aufgewertete Kartenansicht mit erhöhten Werten und aktualisiertem Tooltip | `IllegalArgumentException`: wenn keine Upgrade-Spezifikation für die Karten-ID registriert ist |

## `RelicEventBus.CardUpgradeSpec`

```text
static final record RelicEventBus.CardUpgradeSpec
```

Upgrade-Spezifikation einer Karte inklusive dynamischer Tooltip-Vorlage mit Platzhaltern (`{damage}`, `{block}`, `{draw}`, `{stacks}`, `{cost}`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `displayName` | `String` | Basisname der Karte (aufgewertet wird `"+"` angehängt) |
| `costDelta` | `int` | Änderung der Energiekosten (z. B. `-1`) |
| `damageDelta` | `int` | Erhöhung jedes `Damage`-Effekts |
| `blockDelta` | `int` | Erhöhung jedes `Status#BLOCK`-Effekts |
| `statusStackDelta` | `int` | Erhöhung nicht-Block-`Apply`-Stapel (z. B. `WEAK`, `VULNERABLE`, `POISON`) |
| `drawDelta` | `int` | Erhöhung jedes `Draw`-Effekts |
| `upgradedExhausts` | `Boolean` | optional neuer Exhaust-Wert (`null` behält den bisherigen Wert) |
| `tooltipTemplate` | `String` | dynamische Tooltip-Vorlage |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CardUpgradeSpec(String displayName, int costDelta, int damageDelta, int blockDelta, int statusStackDelta, int drawDelta, Boolean upgradedExhausts, String tooltipTemplate)` | Prüft die Pflichtfelder. | `displayName`<br>`costDelta`<br>`damageDelta`<br>`blockDelta`<br>`statusStackDelta`<br>`drawDelta`<br>`upgradedExhausts`<br>`tooltipTemplate` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String displayName()` | – | – | – | – |
| `int costDelta()` | – | – | – | – |
| `int damageDelta()` | – | – | – | – |
| `int blockDelta()` | – | – | – | – |
| `int statusStackDelta()` | – | – | – | – |
| `int drawDelta()` | – | – | – | – |
| `Boolean upgradedExhausts()` | – | – | – | – |
| `String tooltipTemplate()` | – | – | – | – |

## `RelicEventBus.Hook`

```text
static final enum RelicEventBus.Hook
```

Lebenszyklus-Haken für passive Relikt-Effekte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ON_COMBAT_START` | Zu Beginn eines Kampfes. |
| `ON_CARD_PLAY` | Beim Ausspielen einer Karte. |
| `ON_TURN_END` | Am Ende des Spielerzugs. |
| `ON_SHUFFLE` | Beim Neumischen des Ablagestapels in den Nachziehstapel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelicEventBus.Hook[] values()` | – | – | – | – |
| `static RelicEventBus.Hook valueOf(String name)` | – | `name` | – | – |

## `RelicEventBus.Relic`

```text
static final record RelicEventBus.Relic
```

Passives Relikt mit deterministischer Auslösepriorität und registrierten Haken-Handlern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Relikt-ID |
| `name` | `String` | Anzeigename |
| `description` | `String` | Beschreibungstext |
| `priority` | `int` | Ausführungsreihenfolge (kleinere Werte werden zuerst ausgeführt) |
| `handlers` | `Map<RelicEventBus.Hook, RelicEventBus.RelicHandler>` | Zuordnung Haken → Effekt-Handler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Relic(String id, String name, String description, int priority, Map<RelicEventBus.Hook, RelicEventBus.RelicHandler> handlers)` | Prüft Pflichtfelder und kopiert die Handler-Map unveränderlich. | `id`<br>`name`<br>`description`<br>`priority`<br>`handlers` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `Map<RelicEventBus.Hook, RelicEventBus.RelicHandler> handlers()` | – | – | – | – |

## `RelicEventBus.RelicContext`

```text
static final class RelicEventBus.RelicContext
```

Veränderbarer Auslösekontext, über den Relikte Kampf-Boni und Ereignisse akkumulieren oder direkt auf eine `CardCombatEngine` anwenden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelicContext(RelicEventBus.Hook hook, int turn, CardCombatEngine.Card playedCard, CardCombatEngine combatEngine)` | Erzeugt einen Kontext für ein Relikt-Ereignis. | `hook`: ausgelöster Haken<br>`turn`: aktuelle Zugnummer<br>`playedCard`: gespielte Karte (nur bei `Hook#ON_CARD_PLAY`, sonst `null`)<br>`combatEngine`: optionale aktive `CardCombatEngine` (kann `null` sein) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addBlock(int amount)` | Gewährt dem Spieler zusätzlichen Block (wird bei vorhandener Engine sofort angewendet). | `amount`: Blockpunkte (`>= 0`) | – | – |
| `void addBonusDamage(int amount)` | Vermerkt Bonusschaden durch ein Relikt. | `amount`: Schadenspunkte (`>= 0`) | – | – |
| `void addStrength(int stacks)` | Gewährt dem Spieler zusätzliche Stärke (wird bei vorhandener Engine sofort angewendet). | `stacks`: Stärkestapel (`>= 0`) | – | – |
| `void addBonusDraw(int count)` | Vermerkt zusätzliche gezogene Karten. | `count`: Kartenanzahl (`>= 0`) | – | – |
| `void addHeal(int amount)` | Vermerkt zusätzliche Heilung. | `amount`: Lebenspunkte (`>= 0`) | – | – |
| `void log(String note)` | Protokolliert eine lesbare Relikt-Notiz. | `note`: Hinweistext | – | – |
| `RelicEventBus.Hook hook()` | Liefert den ausgelösten Haken. | – | Haken | – |
| `int turn()` | Liefert die Zugnummer. | – | Zugnummer | – |
| `CardCombatEngine.Card playedCard()` | Liefert die gespielte Karte oder `null`. | – | gespielte Karte | – |
| `CardCombatEngine combatEngine()` | Liefert die angebundene Kampf-Engine oder `null`. | – | Kampf-Engine | – |
| `List<String> triggeredRelicIds()` | Liefert die IDs der ausgelösten Relikte in exakter Ausführungsreihenfolge. | – | Relikt-IDs | – |
| `List<String> notes()` | Liefert die protokollierten Notizen. | – | Notizen | – |
| `int bonusBlock()` | Liefert den angesammelten Bonus-Block. | – | Block | – |
| `int bonusDamage()` | Liefert den angesammelten Bonusschaden. | – | Schaden | – |
| `int bonusStrength()` | Liefert die angesammelte Bonus-Stärke. | – | Stärke | – |
| `int bonusDraw()` | Liefert die angesammelte Bonus-Kartenziehung. | – | Kartenanzahl | – |
| `int bonusHeal()` | Liefert die angesammelte Heilung. | – | Heilung | – |

## `RelicEventBus.RelicHandler`

```text
static interface RelicEventBus.RelicHandler
```

Funktionaler Auslöser eines Relikts für einen Haken.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void trigger(RelicEventBus.RelicContext context)` | Führt den Relikteffekt im übergebenen Kontext aus. | `context`: aktueller Relikt-Kontext | – | – |

## `RelicEventBus.UpgradedCardView`

```text
static final record RelicEventBus.UpgradedCardView
```

Ansicht einer Karte inklusive aktuellem Upgrade-Level und dynamisch aufgelöstem Tooltip.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `card` | `CardCombatEngine.Card` | Karteninstanz mit aktuellen Werten |
| `displayName` | `String` | Anzeigename (mit `"+"` nach Upgrade) |
| `upgradeLevel` | `int` | aktuelle Ausbaustufe (`0` = Basis, `>= 1` = aufgewertet) |
| `tooltip` | `String` | dynamisch aus den aktuellen Kartenwerten berechneter Tooltip-Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UpgradedCardView(CardCombatEngine.Card card, String displayName, int upgradeLevel, String tooltip)` | – | `card`<br>`displayName`<br>`upgradeLevel`<br>`tooltip` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CardCombatEngine.Card card()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `int upgradeLevel()` | – | – | – | – |
| `String tooltip()` | – | – | – | – |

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
