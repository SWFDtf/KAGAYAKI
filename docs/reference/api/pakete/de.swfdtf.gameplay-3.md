# `de.swfdtf.gameplay`: TacticalUtilityAi.MovePlan bis WorldInteractableMap.TriggerResult

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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
