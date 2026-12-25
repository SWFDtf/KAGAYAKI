# `de.swfdtf.gameplay`: StatusEffectBoard.TurnStart bis Wallet

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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
