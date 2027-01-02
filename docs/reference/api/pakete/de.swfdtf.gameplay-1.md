# `de.swfdtf.gameplay`: AbstractGenreSubsystem bis EvidenceBoardGraph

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

## `AdaptiveCoopCamera`

```text
final class AdaptiveCoopCamera
```

Dynamische Shared-Camera mit weichem Auto-Split-Übergang im Co-op (`#3064`, `COOP_LOCAL_ONLINE`): führt nahe Koop-Spieler in einer gemeinsamen Kamera zusammen (mit dynamischem Herauszoomen bei wachsendem Abstand) und schaltet ab der Eintrittsschwelle weich in den Splitscreen über `CoopSplitScreenDirector` um. Ein explizites Hysterese-Band `[splitExitDistance, splitEnterDistance]` verhindert Flackern zwischen Einzel- und Splitscreen an der Grenzdistanz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdaptiveCoopCamera(CoopSplitScreenDirector director)` | Erzeugt eine adaptive Koop-Kamera mit Standardkonfiguration. | `director`: zugeordneter Splitscreen-Director | – |
| `AdaptiveCoopCamera(CoopSplitScreenDirector director, AdaptiveCoopCamera.Config config)` | Erzeugt eine adaptive Koop-Kamera mit eigener Konfiguration. | `director`: zugeordneter Splitscreen-Director<br>`config`: Hysterese- und Zoomkonfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AdaptiveCoopCamera.FrameState update(double x1, double y1, double x2, double y2, double dt)` | Aktualisiert gemeinsame Kamera, Hysterese-Modus, weiche Split-Überblendung und Einzelkameras. | `x1`: Spieler 1, Welt-X<br>`y1`: Spieler 1, Welt-Y<br>`x2`: Spieler 2, Welt-X<br>`y2`: Spieler 2, Welt-Y<br>`dt`: Zeitschritt in Sekunden (`>= 0`) | aktueller Frame-Zustand | – |
| `Camera2D sharedCamera()` | Liefert die gemeinsame Kamera. | – | gemeinsame Kamera | – |
| `CoopSplitScreenDirector director()` | Liefert den eingebundenen `CoopSplitScreenDirector`. | – | Splitscreen-Director | – |
| `AdaptiveCoopCamera.Config config()` | Liefert die aktive Konfiguration. | – | Konfiguration | – |
| `AdaptiveCoopCamera.Mode mode()` | Liefert den aktuellen Modus. | – | Modus | – |
| `double splitWeight()` | Liefert den aktuellen Überblendfortschritt (`0.0..1.0`). | – | Gewicht | – |
| `double lastDistance()` | Liefert den zuletzt gemessenen Spielerabstand. | – | Abstand | – |
| `int modeSwitchCount()` | Liefert die Anzahl der Moduswechsel. | – | Wechselzähler | – |
| `void reset()` | Setzt Modus, Übergangsgewicht und Wechselzähler zurück. | – | – | – |

## `AdaptiveCoopCamera.Config`

```text
static final record AdaptiveCoopCamera.Config
```

Konfiguration der Kamera-Zoomkurve und Hysterese-Schwellwerte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zoomStartDistance` | `double` | Abstand, ab dem die Shared-Camera herauszoomt (`>= 0`) |
| `splitExitDistance` | `double` | Abstand, unterhalb dessen vom Splitscreen zurückgewechselt wird (`> zoomStartDistance`) |
| `splitEnterDistance` | `double` | Abstand, ab dem in den Splitscreen gewechselt wird (`> splitExitDistance`) |
| `minZoom` | `double` | kleinster Shared-Zoom vor dem Split (`> 0`) |
| `maxZoom` | `double` | größter Zoom bei nahen Spielern (`>= minZoom`) |
| `transitionDurationSeconds` | `double` | Dauer der weichen Überblendung in Sekunden (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double zoomStartDistance, double splitExitDistance, double splitEnterDistance, double minZoom, double maxZoom, double transitionDurationSeconds)` | Prüft die Schwellwerte und Zoomgrenzen. | `zoomStartDistance`<br>`splitExitDistance`<br>`splitEnterDistance`<br>`minZoom`<br>`maxZoom`<br>`transitionDurationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveCoopCamera.Config defaults()` | Standardkonfiguration für 1920×1080-Koop-Arenen mit 120-Pixel-Hystereseband. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double zoomStartDistance()` | – | – | – | – |
| `double splitExitDistance()` | – | – | – | – |
| `double splitEnterDistance()` | – | – | – | – |
| `double minZoom()` | – | – | – | – |
| `double maxZoom()` | – | – | – | – |
| `double transitionDurationSeconds()` | – | – | – | – |

## `AdaptiveCoopCamera.FrameState`

```text
static final record AdaptiveCoopCamera.FrameState
```

Berechneter Kamerazustand eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `AdaptiveCoopCamera.Mode` | aktueller Modus (`Mode#SHARED` oder `Mode#SPLITSCREEN`) |
| `distance` | `double` | euklidischer Abstand beider Spieler in Weltkoordinaten |
| `splitWeight` | `double` | linearer Übergangsfortschritt (`0.0` = Shared, `1.0` = Splitscreen) |
| `blendFactor` | `double` | geglätteter Smoothstep-Übergangsfaktor (`0.0..1.0`) |
| `sharedX` | `double` | Mittelpunkt-X der gemeinsamen Kamera |
| `sharedY` | `double` | Mittelpunkt-Y der gemeinsamen Kamera |
| `sharedZoom` | `double` | Zoomfaktor der gemeinsamen Kamera |
| `splitOrientation` | `CoopSplitScreenDirector.Split` | aktuelle Teilungsrichtung des `CoopSplitScreenDirector` |
| `modeSwitchCount` | `int` | Gesamtzahl der Moduswechsel seit Erzeugung/Reset |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameState(AdaptiveCoopCamera.Mode mode, double distance, double splitWeight, double blendFactor, double sharedX, double sharedY, double sharedZoom, CoopSplitScreenDirector.Split splitOrientation, int modeSwitchCount)` | – | `mode`<br>`distance`<br>`splitWeight`<br>`blendFactor`<br>`sharedX`<br>`sharedY`<br>`sharedZoom`<br>`splitOrientation`<br>`modeSwitchCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AdaptiveCoopCamera.Mode mode()` | – | – | – | – |
| `double distance()` | – | – | – | – |
| `double splitWeight()` | – | – | – | – |
| `double blendFactor()` | – | – | – | – |
| `double sharedX()` | – | – | – | – |
| `double sharedY()` | – | – | – | – |
| `double sharedZoom()` | – | – | – | – |
| `CoopSplitScreenDirector.Split splitOrientation()` | – | – | – | – |
| `int modeSwitchCount()` | – | – | – | – |

## `AdaptiveCoopCamera.Mode`

```text
static final enum AdaptiveCoopCamera.Mode
```

Aktiver Darstellungsmodus der Koop-Kamera.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHARED` | Beide Spieler teilen sich eine gemeinsame Kamera. |
| `SPLITSCREEN` | Beide Spieler erhalten eigene Splitscreen-Viewports. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveCoopCamera.Mode[] values()` | – | – | – | – |
| `static AdaptiveCoopCamera.Mode valueOf(String name)` | – | `name` | – | – |

## `AlibiTimelineValidator`

```text
final class AlibiTimelineValidator
```

Alibi-Timeline-Abgleich für Detektiv-Fälle (`#3059`, `DETECTIVE_BOARD`): ordnet Zeugenaussagen und Beweis-Ortsangaben auf einer visuellen Zeitachse von `08:00` bis `24:00` Uhr an, berechnet normierte Positionsbereiche `[0..1]` und hebt zeitliche Überschneidungen sowie widersprüchliche Ortsangaben derselben Person zur selben Minute automatisch hervor.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DAY_START_MINUTE` | `int` | `480` | Beginn der visuellen Zeitachse in Minuten seit Mitternacht (`08:00`). |
| `DAY_END_MINUTE` | `int` | `1440` | Ende der visuellen Zeitachse in Minuten seit Mitternacht (`24:00`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AlibiTimelineValidator()` | Erzeugt einen leeren Alibi-Timeline-Prüfer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int parseMinute(String hhmm)` | Parst eine Uhrzeit im Format `HH:MM` im Bereich `08:00` bis `24:00`. | `hhmm`: Uhrzeitstring (z. B. `"14:30"` oder `"24:00"`) | Minuten seit Mitternacht (`480..1440`) | `IllegalArgumentException`: bei ungültigem Format oder Zeit außerhalb 08:00..24:00 |
| `static String formatMinute(int minute)` | Formatiert Minuten seit Mitternacht als `HH:MM`. | `minute`: Minuten (`480..1440`) | formatierte Uhrzeit | – |
| `static double normalizedPosition(int minute)` | Bildet eine Minute innerhalb `[08:00, 24:00]` normiert auf `[0.0, 1.0]` ab. | `minute`: Minuten seit Mitternacht (`480..1440`) | normierte Position auf der Zeitachse | – |
| `void addEntry(AlibiTimelineValidator.AlibiEntry entry)` | Fügt einen Alibi-Eintrag hinzu. | `entry`: Alibi-Eintrag | – | – |
| `void addFromHourClaim(String id, EvidenceBoardGraph.Claim claim, String sourceLabel)` | Übernimmt eine Orts-Behauptung aus `EvidenceBoardGraph.Claim` mit vollen Stundenangaben (`8..24`) auf die Zeitachse. | `id`: eindeutige Eintrags-ID<br>`claim`: Ortsbehauptung (`attribute == "location"` oder `"ort"`)<br>`sourceLabel`: Herkunftsbezeichnung | – | – |
| `void clear()` | Entfernt alle Einträge. | – | – | – |
| `List<AlibiTimelineValidator.AlibiEntry> entries()` | Liefert alle derzeit registrierten Einträge. | – | unveränderliche Liste der Einträge | – |
| `AlibiTimelineValidator.ValidationReport validate()` | Führt den vollständigen Abgleich über die 08:00–24:00-Zeitachse durch, erkennt sämtliche zeitlichen Überschneidungen und widersprüchlichen Ortsangaben derselben Person zur selben Minute und erzeugt visuelle Hervorhebungen. | – | Prüfbericht | – |

## `AlibiTimelineValidator.AlibiEntry`

```text
static final record AlibiTimelineValidator.AlibiEntry
```

Einzelne Alibi- oder Beobachtungsangabe auf der Zeitachse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `person` | `String` | betroffene Person |
| `location` | `String` | angegebener Aufenthaltsort |
| `startMinute` | `int` | Beginn in Minuten seit Mitternacht (`480..1440`) |
| `endMinute` | `int` | Ende in Minuten seit Mitternacht (inklusive, `>= startMinute`, `<= 1440`) |
| `sourceLabel` | `String` | Herkunft (z. B. Aussage- oder Indizien-ID) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AlibiEntry(String id, String person, String location, int startMinute, int endMinute, String sourceLabel)` | Prüft die Grenzen der Zeitachse und Pflichtfelder. | `id`<br>`person`<br>`location`<br>`startMinute`<br>`endMinute`<br>`sourceLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AlibiTimelineValidator.AlibiEntry of(String id, String person, String location, String startTime, String endTime, String sourceLabel)` | Erzeugt einen Eintrag aus `HH:MM`-Zeitangaben zwischen `08:00` und `24:00`. | `id`: eindeutige Kennung<br>`person`: betroffene Person<br>`location`: Aufenthaltsort<br>`startTime`: Startzeit im Format `HH:MM`<br>`endTime`: Endzeit im Format `HH:MM`<br>`sourceLabel`: Herkunftsbezeichnung | neuer Alibi-Eintrag | – |
| `double startRatio()` | Liefert die normierte Startposition auf der Zeitachse (`0.0` = 08:00, `1.0` = 24:00). | – | Startverhältnis | – |
| `double endRatio()` | Liefert die normierte Endposition auf der Zeitachse (`0.0` = 08:00, `1.0` = 24:00). | – | Endverhältnis | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String person()` | – | – | – | – |
| `String location()` | – | – | – | – |
| `int startMinute()` | – | – | – | – |
| `int endMinute()` | – | – | – | – |
| `String sourceLabel()` | – | – | – | – |

## `AlibiTimelineValidator.TimelineHighlight`

```text
static final record AlibiTimelineValidator.TimelineHighlight
```

Visuelle Hervorhebung eines Überschneidungs- oder Konfliktbereichs auf der 08:00–24:00-Zeitachse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `person` | `String` | betroffene Person |
| `startMinute` | `int` | Beginn in Minuten |
| `endMinute` | `int` | Ende in Minuten |
| `startRatio` | `double` | normierte X-Startposition (`0..1`) |
| `endRatio` | `double` | normierte X-Endposition (`0..1`) |
| `contradiction` | `boolean` | `true` bei Ortswiderspruch, `false` bei übereinstimmender Doppelangabe |
| `entryIds` | `List<String>` | beteiligte Eintrags-IDs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineHighlight(String person, int startMinute, int endMinute, double startRatio, double endRatio, boolean contradiction, List<String> entryIds)` | Kopiert die Eintrags-IDs unveränderlich. | `person`<br>`startMinute`<br>`endMinute`<br>`startRatio`<br>`endRatio`<br>`contradiction`<br>`entryIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String person()` | – | – | – | – |
| `int startMinute()` | – | – | – | – |
| `int endMinute()` | – | – | – | – |
| `double startRatio()` | – | – | – | – |
| `double endRatio()` | – | – | – | – |
| `boolean contradiction()` | – | – | – | – |
| `List<String> entryIds()` | – | – | – | – |

## `AlibiTimelineValidator.TimelineOverlap`

```text
static final record AlibiTimelineValidator.TimelineOverlap
```

Zeitliche Überschneidung zweier Aussagen derselben Person.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `first` | `AlibiTimelineValidator.AlibiEntry` | erster Eintrag |
| `second` | `AlibiTimelineValidator.AlibiEntry` | zweiter Eintrag |
| `overlapStartMinute` | `int` | Beginn der Überschneidung in Minuten (inklusive) |
| `overlapEndMinute` | `int` | Ende der Überschneidung in Minuten (inklusive) |
| `contradiction` | `boolean` | `true`, wenn sich die Ortsangaben im Überschneidungszeitraum widersprechen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineOverlap(AlibiTimelineValidator.AlibiEntry first, AlibiTimelineValidator.AlibiEntry second, int overlapStartMinute, int overlapEndMinute, boolean contradiction)` | – | `first`<br>`second`<br>`overlapStartMinute`<br>`overlapEndMinute`<br>`contradiction` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formattedInterval()` | Formatiert das Überschneidungsintervall als `HH:MM-HH:MM`. | – | formatierte Zeitspanne | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AlibiTimelineValidator.AlibiEntry first()` | – | – | – | – |
| `AlibiTimelineValidator.AlibiEntry second()` | – | – | – | – |
| `int overlapStartMinute()` | – | – | – | – |
| `int overlapEndMinute()` | – | – | – | – |
| `boolean contradiction()` | – | – | – | – |

## `AlibiTimelineValidator.ValidationReport`

```text
static final record AlibiTimelineValidator.ValidationReport
```

Gesamtergebnis des Timeline-Abgleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<AlibiTimelineValidator.AlibiEntry>` | alle geprüften Einträge sortiert nach Person und Startzeit |
| `overlaps` | `List<AlibiTimelineValidator.TimelineOverlap>` | alle zeitlichen Überschneidungen derselben Person |
| `contradictions` | `List<AlibiTimelineValidator.TimelineOverlap>` | alle widersprüchlichen Ortsangaben derselben Person zur selben Minute |
| `highlights` | `List<AlibiTimelineValidator.TimelineHighlight>` | visuelle Hervorhebungs-Spannen für die 08:00–24:00-Zeitachse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValidationReport(List<AlibiTimelineValidator.AlibiEntry> entries, List<AlibiTimelineValidator.TimelineOverlap> overlaps, List<AlibiTimelineValidator.TimelineOverlap> contradictions, List<AlibiTimelineValidator.TimelineHighlight> highlights)` | Kopiert alle Listen unveränderlich. | `entries`<br>`overlaps`<br>`contradictions`<br>`highlights` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasContradictions()` | Gibt an, ob mindestens ein Ortswiderspruch erkannt wurde. | – | `true` bei mindestens einem Widerspruch | – |
| `List<AlibiTimelineValidator.TimelineOverlap> contradictionsFor(String person)` | Liefert alle erkannten Widersprüche für eine bestimmte Person. | `person`: Personenname | Widersprüche dieser Person | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<AlibiTimelineValidator.AlibiEntry> entries()` | – | – | – | – |
| `List<AlibiTimelineValidator.TimelineOverlap> overlaps()` | – | – | – | – |
| `List<AlibiTimelineValidator.TimelineOverlap> contradictions()` | – | – | – | – |
| `List<AlibiTimelineValidator.TimelineHighlight> highlights()` | – | – | – | – |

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

## `BoardLinkController`

```text
final class BoardLinkController
```

Rote-Fäden-Verknüpfung auf dem Evidence-Board (`#3058`, `DETECTIVE_BOARD`): verwaltet Indizien-Karten mit Weltkoordinaten und normierten Ankerpunkten, interaktives Ziehen, Färben und Beschriften von Verbindungslinien sowie eine Zoom- und Pan-Kamera (`Camera2D`). Jeder verknüpfte Faden löst seine Bildschirmkoordinaten bei jedem Abruf direkt aus den aktuellen Karten-Ankerpunkten über dieselbe Welt-zu-Bildschirm-Projektion auf, sodass Links bei beliebigem Zoom, Pan und Kartenverschieben pixelgenau an den Karten-Ankerpunkten verankert bleiben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_LINK_COLOR` | `String` | `"#d93838"` | Standardfarbe für rote Verbindungsfäden auf der Pinnwand. |
| `MIN_ZOOM` | `double` | `0.25` | Kleinster zulässiger Zoomfaktor. |
| `MAX_ZOOM` | `double` | `4.0` | Größter zulässiger Zoomfaktor. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoardLinkController()` | Erzeugt einen Pinnwand-Link-Controller mit Standard-Viewport `1920×1080`. | – | – |
| `BoardLinkController(double viewportWidth, double viewportHeight)` | Erzeugt einen Pinnwand-Link-Controller für eine gegebene Bildschirmgröße. | `viewportWidth`: Viewport-Breite (`> 0`)<br>`viewportHeight`: Viewport-Höhe (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void resizeViewport(double newWidth, double newHeight)` | Ändert die Viewport-Größe. | `newWidth`: Breite (`> 0`)<br>`newHeight`: Höhe (`> 0`) | – | – |
| `Camera2D camera()` | Liefert die zugrunde liegende Kamera. | – | Pinnwand-Kamera | – |
| `void panByScreenDelta(double dxScreen, double dyScreen)` | Verschiebt die Kamera um ein Bildschirm-Delta (z. B. beim Maus-Panning). | `dxScreen`: horizontale Bildschirmverschiebung in Pixeln<br>`dyScreen`: vertikale Bildschirmverschiebung in Pixeln | – | – |
| `void panToWorld(double worldX, double worldY)` | Verschiebt die Kamera direkt auf eine Weltkoordinate. | `worldX`: Welt-X<br>`worldY`: Welt-Y | – | – |
| `void setZoom(double newZoom)` | Setzt den Zoomfaktor geklemmt auf `[MIN_ZOOM, MAX_ZOOM]` um die Viewport-Mitte. | `newZoom`: gewünschter Zoomfaktor | – | – |
| `void zoomAtScreenPoint(double newZoom, double screenX, double screenY)` | Zoomt so auf den Zielwert, dass der Weltpunkt unter `(screenX, screenY)` bildschirmfest bleibt. | `newZoom`: gewünschter Zoomfaktor<br>`screenX`: Bildschirm-X des Zoomfokus<br>`screenY`: Bildschirm-Y des Zoomfokus | – | – |
| `BoardLinkController.Point2D worldToScreen(double worldX, double worldY)` | Projiziert einen Weltpunkt in Bildschirmkoordinaten. | `worldX`: Welt-X<br>`worldY`: Welt-Y | Bildschirmkoordinaten | – |
| `BoardLinkController.Point2D screenToWorld(double screenX, double screenY)` | Projiziert einen Bildschirmpunkt in Weltkoordinaten. | `screenX`: Bildschirm-X<br>`screenY`: Bildschirm-Y | Weltkoordinaten | – |
| `void addCard(BoardLinkController.BoardCard card)` | Registriert oder ersetzt eine Indizien-Karte auf der Pinnwand. | `card`: Karten-Definition | – | – |
| `BoardLinkController.BoardCard moveCard(String cardId, double newWorldX, double newWorldY)` | Verschiebt eine vorhandene Karte an eine neue Weltposition; verknüpfte Fäden folgen automatisch. | `cardId`: Karten-ID<br>`newWorldX`: neue linke obere Welt-X<br>`newWorldY`: neue linke obere Welt-Y | aktualisierte Karte | – |
| `Map<String, BoardLinkController.BoardCard> cards()` | Liefert alle registrierten Karten. | – | unveränderliche Karten-Map | – |
| `BoardLinkController.Point2D cardScreenAnchor(String cardId)` | Berechnet den aktuellen Bildschirm-Ankerpunkt einer Karte. | `cardId`: Karten-ID | projizierter Bildschirm-Ankerpunkt | – |
| `Optional<BoardLinkController.BoardCard> hitTestCard(double screenX, double screenY)` | Sucht die oberste Karte unter einer Bildschirmkoordinate. | `screenX`: Bildschirm-X<br>`screenY`: Bildschirm-Y | getroffene Karte oder leer | – |
| `BoardLinkController.DragPreview beginDrag(String fromCardId, String colorHex, String label)` | Beginnt das Ziehen eines Fadens ab einer bekannten Ausgangskarte. | `fromCardId`: Ausgangskarte<br>`colorHex`: Farbe (optional, Standard `DEFAULT_LINK_COLOR`)<br>`label`: Beschriftung (optional) | aktive Ziehvorschau | – |
| `Optional<BoardLinkController.DragPreview> beginDragAtScreen(double screenX, double screenY, String colorHex, String label)` | Beginnt das Ziehen eines Fadens ab einer Bildschirmkoordinate (trifft die dort liegende Karte). | `screenX`: Bildschirm-X<br>`screenY`: Bildschirm-Y<br>`colorHex`: Farbe (optional)<br>`label`: Beschriftung (optional) | aktive Ziehvorschau oder leer, wenn keine Karte getroffen wurde | – |
| `Optional<BoardLinkController.DragPreview> updateDragScreen(double screenX, double screenY)` | Aktualisiert das freie Ende des aktuell gezogenen Fadens anhand von Bildschirmkoordinaten. | `screenX`: Bildschirm-X des Zeigers<br>`screenY`: Bildschirm-Y des Zeigers | aktualisierte Ziehvorschau oder leer, falls kein Ziehvorgang aktiv ist | – |
| `Optional<BoardLinkController.DragPreview> dragPreview()` | Liefert die aktuelle Ziehvorschau in Bildschirmkoordinaten. | – | Ziehvorschau oder leer | – |
| `Optional<BoardLinkController.BoardLink> completeDragToCard(String toCardId)` | Schließt den aktiven Ziehvorgang auf einer Zielkarte ab und erzeugt den Faden. | `toCardId`: Zielkarte | erzeugter Link oder leer bei ungültigem Ziel bzw. fehlendem Ziehvorgang | – |
| `Optional<BoardLinkController.BoardLink> completeDragAtScreen(double screenX, double screenY)` | Schließt den aktiven Ziehvorgang an einer Bildschirmkoordinate ab. | `screenX`: Bildschirm-X<br>`screenY`: Bildschirm-Y | erzeugter Link oder leer, falls keine gültige Zielkarte getroffen wurde | – |
| `void cancelDrag()` | Bricht einen aktiven Ziehvorgang ab. | – | – | – |
| `BoardLinkController.BoardLink addLink(String fromCardId, String toCardId, String colorHex, String label)` | Legt direkt eine Verbindungslinie zwischen zwei vorhandenen Karten an. | `fromCardId`: Quellkarte<br>`toCardId`: Zielkarte<br>`colorHex`: Farbcode (optional, Standard `DEFAULT_LINK_COLOR`)<br>`label`: Beschriftung (optional) | angelegter Link | – |
| `BoardLinkController.BoardLink recolorLink(String linkId, String colorHex)` | Ändert die Farbe einer bestehenden Verbindungslinie. | `linkId`: Link-ID<br>`colorHex`: neuer Hex-Farbcode | aktualisierter Link | – |
| `BoardLinkController.BoardLink relabelLink(String linkId, String label)` | Ändert die Beschriftung einer bestehenden Verbindungslinie. | `linkId`: Link-ID<br>`label`: neue Beschriftung | aktualisierter Link | – |
| `boolean removeLink(String linkId)` | Entfernt eine Verbindungslinie. | `linkId`: Link-ID | `true`, wenn vorhanden und entfernt | – |
| `List<BoardLinkController.BoardLink> links()` | Liefert alle bestehenden Verbindungslinien. | – | unveränderliche Liste der Links | – |
| `BoardLinkController.ResolvedLink resolveLink(String linkId)` | Berechnet die exakten Bildschirmkoordinaten einer Verbindungslinie anhand der Karten-Ankerpunkte. | `linkId`: Link-ID | projizierte Verbindungslinie | – |
| `List<BoardLinkController.ResolvedLink> resolveAllLinks()` | Berechnet die aktuellen Bildschirmkoordinaten aller Verbindungslinien. | – | projizierte Verbindungslinien in Einfügereihenfolge | – |
| `void syncToState(StateStore state, String prefix)` | Synchronisiert den aktuellen Faden- und Kamerazustand in den `StateStore`. | `state`: Spielzustand<br>`prefix`: Schlüsselpräfix (z. B. `"board_"`) | – | – |

## `BoardLinkController.BoardCard`

```text
static final record BoardLinkController.BoardCard
```

Indizien- oder Aussagenkarte auf der Pinnwand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Karten-ID |
| `title` | `String` | Anzeigetitel |
| `x` | `double` | linke obere Welt-X-Koordinate |
| `y` | `double` | linke obere Welt-Y-Koordinate |
| `width` | `double` | Kartenbreite in Weltkoordinaten (`> 0`) |
| `height` | `double` | Kartenhöhe in Weltkoordinaten (`> 0`) |
| `anchorRelX` | `double` | normierter Anker-X innerhalb der Karte (`0..1`) |
| `anchorRelY` | `double` | normierter Anker-Y innerhalb der Karte (`0..1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoardCard(String id, String title, double x, double y, double width, double height, double anchorRelX, double anchorRelY)` | Prüft die Kartenwerte. | `id`<br>`title`<br>`x`<br>`y`<br>`width`<br>`height`<br>`anchorRelX`<br>`anchorRelY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BoardLinkController.Point2D worldAnchor()` | Berechnet den Ankerpunkt der Karte in Weltkoordinaten. | – | Welt-Ankerpunkt | – |
| `boolean containsWorld(double wx, double wy)` | Prüft, ob ein Weltpunkt innerhalb der Kartenfläche liegt. | `wx`: Welt-X<br>`wy`: Welt-Y | `true` bei Treffer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `double anchorRelX()` | – | – | – | – |
| `double anchorRelY()` | – | – | – | – |

## `BoardLinkController.BoardLink`

```text
static final record BoardLinkController.BoardLink
```

Verbindungslinie (Faden) zwischen zwei Indizien-Karten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Link-ID |
| `fromCardId` | `String` | Quellkarte |
| `toCardId` | `String` | Zielkarte |
| `colorHex` | `String` | Hex-Farbcode (z. B. `"#d93838"`) |
| `label` | `String` | optionale Beschriftung des Fadens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoardLink(String id, String fromCardId, String toCardId, String colorHex, String label)` | Prüft und normiert die Felder. | `id`<br>`fromCardId`<br>`toCardId`<br>`colorHex`<br>`label` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String fromCardId()` | – | – | – | – |
| `String toCardId()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `BoardLinkController.DragPreview`

```text
static final record BoardLinkController.DragPreview
```

Aktiver Ziehvorgang eines neuen Fadens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fromCardId` | `String` | Ausgangskarte |
| `colorHex` | `String` | Farbe des gezogenen Fadens |
| `label` | `String` | Beschriftung des gezogenen Fadens |
| `cursorWorldX` | `double` | aktuelle Zeiger-Welt-X-Koordinate |
| `cursorWorldY` | `double` | aktuelle Zeiger-Welt-Y-Koordinate |
| `startScreenX` | `double` | Bildschirm-X des Quellankers |
| `startScreenY` | `double` | Bildschirm-Y des Quellankers |
| `currentScreenX` | `double` | aktuelle Bildschirm-X des Zeigers |
| `currentScreenY` | `double` | aktuelle Bildschirm-Y des Zeigers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DragPreview(String fromCardId, String colorHex, String label, double cursorWorldX, double cursorWorldY, double startScreenX, double startScreenY, double currentScreenX, double currentScreenY)` | – | `fromCardId`<br>`colorHex`<br>`label`<br>`cursorWorldX`<br>`cursorWorldY`<br>`startScreenX`<br>`startScreenY`<br>`currentScreenX`<br>`currentScreenY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String fromCardId()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `double cursorWorldX()` | – | – | – | – |
| `double cursorWorldY()` | – | – | – | – |
| `double startScreenX()` | – | – | – | – |
| `double startScreenY()` | – | – | – | – |
| `double currentScreenX()` | – | – | – | – |
| `double currentScreenY()` | – | – | – | – |

## `BoardLinkController.Point2D`

```text
static final record BoardLinkController.Point2D
```

2D-Punkt in Welt- oder Bildschirmkoordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X-Koordinate |
| `y` | `double` | Y-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point2D(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `BoardLinkController.ResolvedLink`

```text
static final record BoardLinkController.ResolvedLink
```

Projizierte Verbindungslinie in Bildschirmkoordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `link` | `BoardLinkController.BoardLink` | zugrunde liegender Link |
| `startX` | `double` | Bildschirm-X des Quellankers |
| `startY` | `double` | Bildschirm-Y des Quellankers |
| `endX` | `double` | Bildschirm-X des Zielankers |
| `endY` | `double` | Bildschirm-Y des Zielankers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResolvedLink(BoardLinkController.BoardLink link, double startX, double startY, double endX, double endY)` | – | `link`<br>`startX`<br>`startY`<br>`endX`<br>`endY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `BoardLinkController.BoardLink link()` | – | – | – | – |
| `double startX()` | – | – | – | – |
| `double startY()` | – | – | – | – |
| `double endX()` | – | – | – | – |
| `double endY()` | – | – | – | – |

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
| `void setOnShuffle(Runnable listener)` | Registriert einen Rückruf, der bei jedem Mischen des Ablagestapels in den Nachziehstapel ausgelöst wird (z. B. für `RelicEventBus.Hook#ON_SHUFFLE`). | `listener`: Rückruf (oder `null` zum Zurücksetzen) | – | – |
| `void applyStatus(CardCombatEngine.Side side, CardCombatEngine.Status status, int delta)` | Ändert einen Statuseffekt auf einer Kampfseite unmittelbar (z. B. für Relikte oder Gegner-Buffs). | `side`: Zielseite<br>`status`: Statuseffekt<br>`delta`: Stapeländerung (kann negativ sein; `<= 0` entfernt den Status) | – | – |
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
| `STRENGTH` | Erhöht ausgeteilten Angriffsschaden additiv um die Stapelanzahl. |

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

## `CombatJuiceController`

```text
final class CombatJuiceController
```

Hitstop-, Knockback- und Invincibility-Frame-Controller für `ACTION_PLATFORMER_2D` (`#3063`): fügt Treffern einen 50-ms-Hitstop (3 Frames bei 60 Hz), gerichteten Rückstoß und 1,0 s Blink-Unverwundbarkeit hinzu. Während aktiver I-Frames werden weitere Kontaktschäden zuverlässig ignoriert. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HITSTOP_MILLIS` | `int` | `50` | Standarddauer des Treffer-Hitstops in Millisekunden (3 Frames bei 60 Hz). |
| `DEFAULT_INVINCIBILITY_MILLIS` | `int` | `1000` | Standarddauer der Unverwundbarkeit (I-Frames) in Millisekunden (60 Frames bei 60 Hz). |
| `DEFAULT_BLINK_INTERVAL_MILLIS` | `int` | `80` | Standard-Blinkintervall während der Unverwundbarkeit in Millisekunden. |
| `DEFAULT_KNOCKBACK_SPEED_X` | `double` | `280.0` | Standard-Rückstoßgeschwindigkeit horizontal in Einheiten je Sekunde. |
| `DEFAULT_KNOCKBACK_SPEED_Y` | `double` | `-240.0` | Standard-Rückstoßgeschwindigkeit vertikal (negativ = aufwärts). |
| `DEFAULT_KNOCKBACK_DECAY` | `double` | `1200.0` | Standard-Abklingrate des horizontalen Rückstoßes in Einheiten je Sekunde². |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CombatJuiceController()` | Erzeugt den Controller mit Standardwerten (50 ms Hitstop, 1,0 s I-Frames). | – | – |
| `CombatJuiceController(CombatJuiceController.Config config)` | Erzeugt den Controller mit eigener Konfiguration. | `config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CombatJuiceController.HitResult onContactDamage(int damage, double sourceX, double targetX)` | Verarbeitet Kontaktschaden und richtet den Rückstoß von `sourceX` weg in Richtung `targetX`. | `damage`: Schadenspunkte (`>= 0`)<br>`sourceX`: X-Koordinate der Gefahrenquelle<br>`targetX`: X-Koordinate des Spielers | Trefferergebnis (`accepted == false` bei aktiven I-Frames) | – |
| `CombatJuiceController.HitResult onContactDamage(int damage, int knockbackDir)` | Verarbeitet Kontaktschaden mit expliziter Rückstoßrichtung (`-1` links, `+1` rechts). | `damage`: Schadenspunkte (`>= 0`)<br>`knockbackDir`: Rückstoßrichtung (`< 0` nach links, sonst nach rechts) | Trefferergebnis (`accepted == false` bei aktiven I-Frames) | – |
| `boolean stepFrame()` | Schaltet den Controller um genau einen 60-Hz-Frame weiter. | – | `false`, solange Hitstop die Spielsimulation einfriert, sonst `true` | – |
| `boolean step(double dtSeconds)` | Schaltet den Controller um `dtSeconds` Sekunden weiter. | `dtSeconds`: Zeitschritt in Sekunden (`>= 0`) | `false`, solange Hitstop aktiv ist (Simulation pausiert), sonst `true` | – |
| `boolean consumePendingKnockback()` | Prüft einmalig, ob ein neuer Rückstoßimpuls nach dem Hitstop auf einen Physikkörper übertragen werden soll. | – | `true`, wenn ein offener Rückstoßimpuls abgeholt wurde | – |
| `boolean isHitstopActive()` | Gibt an, ob der Treffer-Hitstop noch aktiv ist. | – | `true` während Hitstop | – |
| `boolean isInvincible()` | Gibt an, ob Unverwundbarkeit (I-Frames oder laufender Hitstop) aktiv ist. | – | `true` solange weitere Kontaktschäden ignoriert werden | – |
| `boolean isSpriteVisible()` | Liefert die aktuelle Blink-Sichtbarkeit des Spieler-Sprites während aktiver I-Frames. | – | `true` sichtbar, `false` in der Blink-Aus-Phase | – |
| `int hitstopRemainingMillis()` | Verbleibende Hitstop-Dauer in Millisekunden (aufgerundet). | – | Millisekunden | – |
| `int invincibilityRemainingMillis()` | Verbleibende I-Frame-Dauer in Millisekunden (aufgerundet). | – | Millisekunden | – |
| `double knockbackVx()` | Aktuelle horizontale Rückstoßgeschwindigkeit. | – | vx | – |
| `double knockbackVy()` | Ausgelöste vertikale Rückstoßgeschwindigkeit. | – | vy | – |
| `int acceptedHits()` | Anzahl wirksamer Treffer. | – | Trefferzahl | – |
| `int ignoredHits()` | Anzahl durch I-Frames ignorierter Kontaktschäden. | – | ignorierte Treffer | – |
| `int totalDamage()` | Summe des tatsächlich angewendeten Schadens. | – | Gesamtschaden | – |
| `void syncToState(StateStore state, String prefix)` | Speichert die relevanten Timer als primitive Werte in den `StateStore`. | `state`: Spielzustand<br>`prefix`: Schlüsselpräfix (z. B. `"juice_"`) | – | – |
| `static CombatJuiceController fromState(StateStore state, String prefix)` | Rekonstruiert einen `CombatJuiceController` aus zuvor mit `syncToState(StateStore, String)` gespeicherten Werten. | `state`: Spielzustand<br>`prefix`: Schlüsselpräfix | wiederhergestellter Controller | – |

## `CombatJuiceController.Config`

```text
static final record CombatJuiceController.Config
```

Parameter des Treffer-Feedbacks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hitstopMillis` | `int` | Hitstop-Dauer in Millisekunden (`>= 0`) |
| `invincibilityMillis` | `int` | Unverwundbarkeitsdauer in Millisekunden (`>= 0`) |
| `blinkIntervalMillis` | `int` | Blinkintervall in Millisekunden (`>= 1`) |
| `knockbackSpeedX` | `double` | horizontaler Rückstoßbetrag (`>= 0`) |
| `knockbackSpeedY` | `double` | vertikaler Rückstoßimpuls (negativ = nach oben) |
| `knockbackDecay` | `double` | Abklingrate des Rückstoßes (`>= 0`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `CombatJuiceController.Config` | – | Standardkonfiguration: 50 ms Hitstop, 1,0 s I-Frames, gerichteter Rückstoß. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int hitstopMillis, int invincibilityMillis, int blinkIntervalMillis, double knockbackSpeedX, double knockbackSpeedY, double knockbackDecay)` | Prüft die Parameter. | `hitstopMillis`<br>`invincibilityMillis`<br>`blinkIntervalMillis`<br>`knockbackSpeedX`<br>`knockbackSpeedY`<br>`knockbackDecay` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int hitstopMillis()` | – | – | – | – |
| `int invincibilityMillis()` | – | – | – | – |
| `int blinkIntervalMillis()` | – | – | – | – |
| `double knockbackSpeedX()` | – | – | – | – |
| `double knockbackSpeedY()` | – | – | – | – |
| `double knockbackDecay()` | – | – | – | – |

## `CombatJuiceController.HitResult`

```text
static final record CombatJuiceController.HitResult
```

Ergebnis einer Kontaktschadensprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `accepted` | `boolean` | `true`, wenn der Treffer wirksam wurde (`false` während I-Frames) |
| `damageApplied` | `int` | angewendeter Schaden (`0`, wenn ignoriert) |
| `knockbackVx` | `double` | ausgelöster horizontaler Rückstoß |
| `knockbackVy` | `double` | ausgelöster vertikaler Rückstoß |
| `hitstopMillis` | `int` | verbleibender Hitstop in Millisekunden |
| `invincibilityMillis` | `int` | verbleibende I-Frames in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HitResult(boolean accepted, int damageApplied, double knockbackVx, double knockbackVy, int hitstopMillis, int invincibilityMillis)` | – | `accepted`<br>`damageApplied`<br>`knockbackVx`<br>`knockbackVy`<br>`hitstopMillis`<br>`invincibilityMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean accepted()` | – | – | – | – |
| `int damageApplied()` | – | – | – | – |
| `double knockbackVx()` | – | – | – | – |
| `double knockbackVy()` | – | – | – | – |
| `int hitstopMillis()` | – | – | – | – |
| `int invincibilityMillis()` | – | – | – | – |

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

## `CoopLobbyScreen`

```text
final class CoopLobbyScreen
```

Koop-Lobby- und Geräte-Zuweisungs-Screen (`#3065`, `COOP_LOCAL_ONLINE`): ermöglicht Spieler 1 und Spieler 2 das Beitreten per Tastendruck („Press Start“), unabhängige Charakterwahl und Bereit-Bestätigung vor Levelstart. Unterstützt lokales Keyboard-Split (WASD vs. Pfeiltasten) sowie beliebige Gamepads mit strikter Geräte- und Zonentrennung über `CoopSplitScreenDirector` und `CoopLobbySubsystem`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_W` | `int` | `87` | GLFW-kompatible Tastencodes für Keyboard-Split Spieler 1 (WASD + Space/E/Q). |
| `KEY_A` | `int` | `65` | Taste A (Links, Keyboard-Split Zone 1). |
| `KEY_S` | `int` | `83` | Taste S (Runter, Keyboard-Split Zone 1). |
| `KEY_D` | `int` | `68` | Taste D (Rechts, Keyboard-Split Zone 1). |
| `KEY_E` | `int` | `69` | Taste E (Start/Bestätigen, Keyboard-Split Zone 1). |
| `KEY_SPACE` | `int` | `32` | Taste Space (Start/Bestätigen, Keyboard-Split Zone 1). |
| `KEY_Q` | `int` | `81` | Taste Q (Zurück/Abbrechen, Keyboard-Split Zone 1). |
| `KEY_RIGHT` | `int` | `262` | GLFW-kompatible Tastencodes für Keyboard-Split Spieler 2 (Pfeiltasten + Enter/Right-Shift/Backspace). |
| `KEY_LEFT` | `int` | `263` | Pfeiltaste Links (Keyboard-Split Zone 2). |
| `KEY_DOWN` | `int` | `264` | Pfeiltaste Runter (Keyboard-Split Zone 2). |
| `KEY_UP` | `int` | `265` | Pfeiltaste Hoch (Keyboard-Split Zone 2). |
| `KEY_ENTER` | `int` | `257` | Taste Enter (Start/Bestätigen, Keyboard-Split Zone 2). |
| `KEY_RIGHT_SHIFT` | `int` | `344` | Taste Rechte Umschalttaste (Start/Bestätigen, Keyboard-Split Zone 2). |
| `KEY_BACKSPACE` | `int` | `259` | Taste Backspace (Zurück/Abbrechen, Keyboard-Split Zone 2). |
| `PAD_A` | `int` | `0` | Gamepad-Button-Codes (GLFW-Gamepad-Layout). |
| `PAD_B` | `int` | `1` | Gamepad-Button B (Abbrechen). |
| `PAD_START` | `int` | `7` | Gamepad-Button Start (Beitreten/Bestätigen). |
| `PAD_DPAD_RIGHT` | `int` | `11` | Gamepad-Steuerkreuz Rechts. |
| `PAD_DPAD_LEFT` | `int` | `13` | Gamepad-Steuerkreuz Links. |
| `PAD_DPAD_UP` | `int` | `10` | Gamepad-Steuerkreuz Hoch. |
| `PAD_DPAD_DOWN` | `int` | `12` | Gamepad-Steuerkreuz Runter. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoopLobbyScreen(CoopLobbySubsystem lobbySubsystem, CoopSplitScreenDirector splitScreenDirector)` | Erzeugt den Lobby-Screen mit Standard-Charakterauswahl. | `lobbySubsystem`: angebundene Lobby-Zustandsmaschine<br>`splitScreenDirector`: optionaler Splitscreen-Director für automatische Profilzuweisung (oder `null`) | – |
| `CoopLobbyScreen(List<CoopLobbyScreen.CharacterOption> roster, CoopLobbySubsystem lobbySubsystem, CoopSplitScreenDirector splitScreenDirector)` | Erzeugt den Lobby-Screen mit eigener Charakterauswahl. | `roster`: verfügbare Charaktere (nicht leer)<br>`lobbySubsystem`: angebundene Lobby-Zustandsmaschine<br>`splitScreenDirector`: optionaler Splitscreen-Director (oder `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<CoopLobbyScreen.CharacterOption> defaultRoster()` | Standard-Charakterliste für das `COOP_LOCAL_ONLINE`-Template. | – | unveränderliche Charakterliste | – |
| `Optional<CoopSplitScreenDirector.Player> handleInput(CoopSplitScreenDirector.DeviceKind kind, int deviceIndex, int code)` | Verarbeitet einen Tastendruck oder Gamepad-Button-Druck in der Lobby. Erkennt automatisch Keyboard-Split (Zone 1: WASD/E/Space/Q, Zone 2: Pfeiltasten/Enter/RightShift/Backspace) sowie Gamepads nach Geräteindex. | `kind`: Geräteart<br>`deviceIndex`: Geräteindex<br>`code`: Tasten- oder Button-Code | betroffener Spieler oder leer, wenn die Eingabe ignoriert wurde | – |
| `void tick()` | Führt einen Simulationstick der angebundenen `CoopLobbySubsystem`-Zustandsmaschine aus. | – | – | – |
| `boolean allPlayersReady()` | Gibt an, ob beide Spieler beigetreten und bereit sind, sodass der Levelstart eingeleitet wird. | – | `true`, wenn beide Slots `SlotPhase#READY` sind | – |
| `boolean isLevelStarted()` | Gibt an, ob der Lobby-Countdown abgeschlossen ist und das Level gestartet wurde. | – | `true` bei `CoopLobbySubsystem.State#IN_GAME` | – |
| `CoopLobbyScreen.PlayerSlotView slotView(CoopSplitScreenDirector.Player player)` | Liefert die aktuelle Ansicht eines Spielerslots. | `player`: Spieler 1 oder 2 | Slot-Ansicht | – |
| `List<CoopLobbyScreen.CharacterOption> roster()` | Liefert die verfügbare Charakterliste. | – | Charakterliste | – |
| `CoopLobbySubsystem lobbySubsystem()` | Liefert das angebundene `CoopLobbySubsystem`. | – | Lobby-Subsystem | – |

## `CoopLobbyScreen.CharacterOption`

```text
static final record CoopLobbyScreen.CharacterOption
```

Wählbarer Koop-Charakter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Charakter-ID |
| `displayName` | `String` | Anzeigename |
| `colorHex` | `String` | Spieler-Akzentfarbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CharacterOption(String id, String displayName, String colorHex)` | Prüft Pflichtfelder. | `id`<br>`displayName`<br>`colorHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |

## `CoopLobbyScreen.InputSource`

```text
static final record CoopLobbyScreen.InputSource
```

Eindeutige Eingabequelle für einen Spieler (Keyboard-Split-Zone oder physisches Gamepad).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `CoopSplitScreenDirector.DeviceKind` | Geräteart (`KEYBOARD` oder `GAMEPAD`) |
| `deviceIndex` | `int` | Geräteindex (z. B. `0` für Tastatur oder Gamepad 0/1) |
| `zoneId` | `int` | Tastaturzone (`1` = links/WASD, `2` = rechts/Pfeile, `0` bei Gamepad) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputSource(CoopSplitScreenDirector.DeviceKind kind, int deviceIndex, int zoneId)` | Prüft Geräteart und Indizes. | `kind`<br>`deviceIndex`<br>`zoneId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CoopSplitScreenDirector.DeviceKind kind()` | – | – | – | – |
| `int deviceIndex()` | – | – | – | – |
| `int zoneId()` | – | – | – | – |

## `CoopLobbyScreen.PlayerSlotView`

```text
static final record CoopLobbyScreen.PlayerSlotView
```

Unveränderliche Ansicht eines Spielerslots für UI-Renderer und Tests.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `player` | `CoopSplitScreenDirector.Player` | Spieler 1 oder 2 |
| `phase` | `CoopLobbyScreen.SlotPhase` | aktuelle Slot-Phase |
| `inputSource` | `CoopLobbyScreen.InputSource` | zugewiesene Eingabequelle oder `null` vor Beitritt |
| `selectedCharacter` | `CoopLobbyScreen.CharacterOption` | gewählter Charakter (oder `null` vor Beitritt) |
| `characterIndex` | `int` | Index in der Charakterliste |
| `ready` | `boolean` | `true` bei Bereit-Bestätigung |
| `promptText` | `String` | kontextabhängiger Hinweistext (z. B. `"Press Start"`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayerSlotView(CoopSplitScreenDirector.Player player, CoopLobbyScreen.SlotPhase phase, CoopLobbyScreen.InputSource inputSource, CoopLobbyScreen.CharacterOption selectedCharacter, int characterIndex, boolean ready, String promptText)` | – | `player`<br>`phase`<br>`inputSource`<br>`selectedCharacter`<br>`characterIndex`<br>`ready`<br>`promptText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CoopSplitScreenDirector.Player player()` | – | – | – | – |
| `CoopLobbyScreen.SlotPhase phase()` | – | – | – | – |
| `CoopLobbyScreen.InputSource inputSource()` | – | – | – | – |
| `CoopLobbyScreen.CharacterOption selectedCharacter()` | – | – | – | – |
| `int characterIndex()` | – | – | – | – |
| `boolean ready()` | – | – | – | – |
| `String promptText()` | – | – | – | – |

## `CoopLobbyScreen.SlotPhase`

```text
static final enum CoopLobbyScreen.SlotPhase
```

Zustand eines Spielerslots in der Lobby.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAITING_FOR_JOIN` | Slot wartet auf Beitritt („Press Start“). |
| `SELECTING_CHARACTER` | Spieler ist beigetreten und wählt einen Charakter. |
| `READY` | Spieler hat die Charakterwahl bestätigt und ist bereit. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CoopLobbyScreen.SlotPhase[] values()` | – | – | – | – |
| `static CoopLobbyScreen.SlotPhase valueOf(String name)` | – | `name` | – | – |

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

## `CoopNetSync`

```text
final class CoopNetSync
```

Client-Side-Prediction und State-Snapshot-Interpolation für Online-Co-op (`#3066`, `COOP_LOCAL_ONLINE`): Clients senden Spieler-Eingaben mit fortlaufenden Sequenznummern an den autoritativen Host, prädizieren die eigene Bewegung lokal und gleichen eintreffende Host-Snapshots über Eingabe-Replay sowie gleitende Fehler-Interpolation aus. Fremde Mitspieler werden zeitverzögert zwischen empfangenen Snapshots interpoliert, sodass auch bei simuliertem Paketverzug (z. B. 80 ms) und Paketverlust (z. B. 2 %) keine unauflösbaren Positionssprünge entstehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoopNetSync(double speed, double minX, double maxX, double minY, double maxY, CoopNetSync.NetworkProfile profile)` | Erzeugt eine vollständige Online-Co-op-Synchronisationsinstanz mit autoritativem Host und simulierten Netzwerkkanälen. | `speed`: Bewegungsgeschwindigkeit in Pixel/Sekunde<br>`minX`: linke Arena-Grenze<br>`maxX`: rechte Arena-Grenze<br>`minY`: obere Arena-Grenze<br>`maxY`: untere Arena-Grenze<br>`profile`: Netzwerkprofil (Latenz, Jitter, Packet-Loss) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CoopNetSync.PredictedClient addClient(int playerId, double startX, double startY)` | Registriert einen Online-Client bei Host und Netzwerk-Simulation. | `playerId`: Spieler-ID<br>`startX`: Start-X<br>`startY`: Start-Y | angelegter Client | – |
| `void step(Map<Integer, double[]> inputsByPlayer, double dt)` | Führt einen 60-Hz- bzw. `dt`-Simulationsschritt für alle Clients, Netzwerkkanäle und den Host aus. | `inputsByPlayer`: Eingabevektoren `{moveX, moveY}` je Spieler-ID<br>`dt`: Zeitschritt in Sekunden (`> 0`) | – | – |
| `CoopNetSync.AuthoritativeHost host()` | Liefert den autoritativen Host. | – | Host | – |
| `CoopNetSync.PredictedClient client(int playerId)` | Liefert den prädiktiven Client eines Spielers. | `playerId`: Spieler-ID | Client | – |
| `double simulationTimeSec()` | Liefert die aktuelle Simulationszeit in Sekunden. | – | Zeit in Sekunden | – |
| `int totalPacketsDropped()` | Liefert die gesamte Anzahl verworfener Pakete über alle Kanäle. | – | Paketverlust-Summe | – |
| `int totalPacketsSent()` | Liefert die gesamte Anzahl gesendeter Pakete über alle Kanäle. | – | gesendete Pakete | – |

## `CoopNetSync.AuthoritativeHost`

```text
static final class CoopNetSync.AuthoritativeHost
```

Autoritativer Host, der sequenzierte Eingaben verarbeitet und Snapshots ausgibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AuthoritativeHost(double speed, double minX, double maxX, double minY, double maxY)` | Erzeugt den Host mit Bewegungsgeschwindigkeit und Arena-Grenzen. | `speed`: Geschwindigkeit in Pixel/Sekunde (`> 0`)<br>`minX`: linke Grenze<br>`maxX`: rechte Grenze<br>`minY`: obere Grenze<br>`maxY`: untere Grenze | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerPlayer(int playerId, double startX, double startY)` | Registriert einen Spieler an seiner Startposition. | `playerId`: Spieler-ID<br>`startX`: Start-X<br>`startY`: Start-Y | – | – |
| `boolean receiveInput(CoopNetSync.InputCommand command)` | Wendet einen sequenzierten Eingabebefehl an (veraltete oder doppelte Sequenzen werden verworfen). | `command`: Eingabebefehl | `true`, wenn die Eingabe angewendet wurde | – |
| `CoopNetSync.WorldSnapshot createSnapshot(double serverTimeSec)` | Erzeugt einen neuen autoritativen `WorldSnapshot`. | `serverTimeSec`: aktuelle Serverzeit in Sekunden | Welt-Snapshot | – |
| `CoopNetSync.Position position(int playerId)` | Liefert die autoritative Position eines Spielers. | `playerId`: Spieler-ID | Position | – |

## `CoopNetSync.InputCommand`

```text
static final record CoopNetSync.InputCommand
```

Sequenzierter Eingabebefehl eines Clients an den Host.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `int` | eindeutige monoton steigende Sequenznummer (`>= 1`) |
| `playerId` | `int` | Spieler-ID |
| `moveX` | `double` | Bewegung X (`-1..1`) |
| `moveY` | `double` | Bewegung Y (`-1..1`) |
| `dt` | `double` | Simulationsschritt in Sekunden (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputCommand(int sequence, int playerId, double moveX, double moveY, double dt)` | Prüft die Eingabewerte. | `sequence`<br>`playerId`<br>`moveX`<br>`moveY`<br>`dt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int sequence()` | – | – | – | – |
| `int playerId()` | – | – | – | – |
| `double moveX()` | – | – | – | – |
| `double moveY()` | – | – | – | – |
| `double dt()` | – | – | – | – |

## `CoopNetSync.NetworkProfile`

```text
static final record CoopNetSync.NetworkProfile
```

Netzwerk-Simulationsprofil für Latenz, Jitter und Paketverlust.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `oneWayLatencyMs` | `double` | Einweg-Paketverzug in Millisekunden (`>= 0`) |
| `jitterMs` | `double` | maximale symmetrische Jitter-Streuung in Millisekunden (`>= 0`) |
| `packetLossRate` | `double` | Paketverlust-Wahrscheinlichkeit in `[0.0, 1.0)` |
| `seed` | `long` | deterministischer PRNG-Seed |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetworkProfile(double oneWayLatencyMs, double jitterMs, double packetLossRate, long seed)` | Prüft das Profil. | `oneWayLatencyMs`<br>`jitterMs`<br>`packetLossRate`<br>`seed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double oneWayLatencyMs()` | – | – | – | – |
| `double jitterMs()` | – | – | – | – |
| `double packetLossRate()` | – | – | – | – |
| `long seed()` | – | – | – | – |

## `CoopNetSync.PlayerState`

```text
static final record CoopNetSync.PlayerState
```

Autoritativer Zustand eines einzelnen Spielers in einem Snapshot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playerId` | `int` | Spieler-ID |
| `x` | `double` | autoritative Welt-X-Koordinate |
| `y` | `double` | autoritative Welt-Y-Koordinate |
| `lastProcessedSeq` | `int` | letzte vom Host verarbeitete Eingabesequenz dieses Spielers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayerState(int playerId, double x, double y, int lastProcessedSeq)` | – | `playerId`<br>`x`<br>`y`<br>`lastProcessedSeq` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int playerId()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `int lastProcessedSeq()` | – | – | – | – |

## `CoopNetSync.Position`

```text
static final record CoopNetSync.Position
```

2D-Position eines Spielers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Welt-X |
| `y` | `double` | Welt-Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Position(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `CoopNetSync.PredictedClient`

```text
static final class CoopNetSync.PredictedClient
```

Prädiktiver Client mit Eingabe-Puffer, Server-Reconciliation, gleitender Fehlerkorrektur und Snapshot-Interpolation für Mitspieler.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictedClient(int localPlayerId, double startX, double startY, double speed, double minX, double maxX, double minY, double maxY, double smoothingRate, double remoteInterpolationDelaySec)` | Erzeugt einen prädiktiven Client. | `localPlayerId`: lokale Spieler-ID<br>`startX`: Start-X<br>`startY`: Start-Y<br>`speed`: Geschwindigkeit in Pixel/Sekunde<br>`minX`: linke Grenze<br>`maxX`: rechte Grenze<br>`minY`: obere Grenze<br>`maxY`: untere Grenze<br>`smoothingRate`: Korrektur-Abklingrate in `1/s` (z. B. `10.0`)<br>`remoteInterpolationDelaySec`: Interpolationsverzögerung für Mitspieler in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CoopNetSync.InputCommand sampleAndPredict(double moveX, double moveY, double dt)` | Erzeugt ein sequenziertes Eingabepaket, prädiziert den lokalen Schritt und glättet verbliebene Korrektur-Offsets ohne abrupte Sprünge. | `moveX`: Bewegung X<br>`moveY`: Bewegung Y<br>`dt`: Zeitschritt in Sekunden | zu sendendes `InputCommand` | – |
| `void onSnapshot(CoopNetSync.WorldSnapshot snapshot)` | Wendet einen empfangenen Host-Snapshot an: führt Reconciliation über nicht bestätigte Eingaben aus und überführt Abweichungen stetig in den Korrektur-Offset (kein abruptes Springen der Darstellung). | `snapshot`: empfangener Snapshot | – | – |
| `CoopNetSync.Position interpolateRemotePlayer(int otherPlayerId, double renderTimeSec)` | Interpoliert die geglättete Position eines entfernten Mitspielers aus dem Snapshot-Puffer. | `otherPlayerId`: Spieler-ID des Mitspielers<br>`renderTimeSec`: aktuelle lokale Renderzeit in Sekunden | interpolierte Position | – |
| `CoopNetSync.Position renderedPosition()` | Liefert die aktuell gerenderte (geglättete) Position des lokalen Spielers. | – | gerenderte Position | – |
| `CoopNetSync.Position predictedPosition()` | Liefert die prädizierte (reconciled) Zielposition des lokalen Spielers. | – | prädizierte Position | – |
| `double maxFrameDelta()` | Liefert den bisher größten Darstellungs-Positionsversatz zwischen zwei aufeinanderfolgenden Ticks. | – | maximaler Frame-Schritt in Pixeln | – |
| `int pendingInputCount()` | Liefert die Anzahl noch nicht vom Host bestätigter Eingaben. | – | offene Eingaben | – |
| `int snapshotsApplied()` | Liefert die Anzahl angewendeter Snapshots. | – | Snapshot-Zähler | – |

## `CoopNetSync.SimulatedNetworkLink`

```text
static final class CoopNetSync.SimulatedNetworkLink<T>
```

Deterministisch simulierter Netzwerkkanal mit Verzögerung, Jitter und Paketverlust.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedNetworkLink(CoopNetSync.NetworkProfile profile)` | Erzeugt einen Kanal mit dem angegebenen Netzwerkprofil. | `profile`: Netzwerkprofil | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(T payload, double nowSec)` | Sendet ein Paket zum aktuellen Zeitpunkt `nowSec`. | `payload`: Paketnutzlast<br>`nowSec`: aktuelle Simulationszeit in Sekunden | – | – |
| `List<T> poll(double nowSec)` | Liefert alle bis `nowSec` eingetroffenen Pakete in Ankunftsreihenfolge. | `nowSec`: aktuelle Simulationszeit in Sekunden | zugestellte Pakete | – |
| `int sentCount()` | Anzahl gesendeter Pakete. | – | gesendete Pakete | – |
| `int droppedCount()` | Anzahl verworfener Pakete (Packet-Loss). | – | verworfene Pakete | – |

## `CoopNetSync.WorldSnapshot`

```text
static final record CoopNetSync.WorldSnapshot
```

Autoritativer Welt-Snapshot des Hosts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `serverTick` | `int` | fortlaufender Server-Tick |
| `serverTimeSec` | `double` | Server-Simulationszeit in Sekunden |
| `players` | `Map<Integer, CoopNetSync.PlayerState>` | Zustände aller Spieler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldSnapshot(int serverTick, double serverTimeSec, Map<Integer, CoopNetSync.PlayerState> players)` | Kopiert die Spieler-Map unveränderlich. | `serverTick`<br>`serverTimeSec`<br>`players` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int serverTick()` | – | – | – | – |
| `double serverTimeSec()` | – | – | – | – |
| `Map<Integer, CoopNetSync.PlayerState> players()` | – | – | – | – |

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

## `DeckMapGenerator`

```text
final class DeckMapGenerator
```

Prozeduraler Node-Map-Generator für `CARD_DECKBUILDER` (`#3067`): erzeugt verzweigte, kreuzungsfreie gerichtete Pfadkarten (DAG) mit Kampf-, Elite-, Lagerfeuer-, Ereignis- und Schatzknoten sowie garantierter Erreichbarkeit des Boss-Knotens von jedem Start- und Zwischenknoten. Alle platzierten Knoten erfüllen sowohl geometrische Mindestabstände als auch Pfad-Mindestabstände für Elite- und Lagerfeuerknoten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeckMapGenerator()` | Erzeugt einen Generator mit Standardkonfiguration. | – | – |
| `DeckMapGenerator(DeckMapGenerator.Config config)` | Erzeugt einen Generator mit eigener Konfiguration. | `config`: Kartengenerierungs-Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DeckMapGenerator.Config config()` | Liefert die aktive Konfiguration. | – | Konfiguration | – |
| `DeckMapGenerator.DeckMap generate(long seed)` | Generiert eine deterministische, verzweigte Deckbuilder-Pfadkarte für den angegebenen `seed`. | `seed`: Zufalls-Seed | generierte Pfadkarte | – |
| `static DeckMapGenerator.ValidationResult validate(DeckMapGenerator.DeckMap map, DeckMapGenerator.Config config)` | Prüft eine generierte Karte vollständig auf Graph-Konnektivität, Boss-Erreichbarkeit, Knotentyp-Abdeckung, Pfad-Mindestabstände und euklidische Mindestabstände zwischen allen Knoten. | `map`: zu prüfende Karte<br>`config`: erwartete Konfigurationsregeln | Prüfergebnis | – |

## `DeckMapGenerator.Config`

```text
static final record DeckMapGenerator.Config
```

Konfigurationsparameter der Kartengenerierung und Validierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `floors` | `int` | Anzahl Stockwerke vor dem Boss (`>= 5`) |
| `columns` | `int` | Anzahl Spalten/Spuren je Stockwerk (`>= 3`) |
| `pathCount` | `int` | Anzahl generierter Startpfade (`>= 2`) |
| `minEliteFloor` | `int` | frühestes Stockwerk für `NodeType#ELITE` (`>= 1`) |
| `minEliteSpacing` | `int` | Mindestabstand in Stockwerken zwischen zwei Elites auf demselben Pfad (`>= 2`) |
| `minCampfireSpacing` | `int` | Mindestabstand in Stockwerken zwischen zwei Lagerfeuern (`>= 2`) |
| `cellWidth` | `double` | horizontaler Zellenabstand in Pixeln (`> 0`) |
| `cellHeight` | `double` | vertikaler Zellenabstand in Pixeln (`> 0`) |
| `maxJitter` | `double` | maximale zufällige Positionsabweichung je Achse (`>= 0`) |
| `minNodeDistance` | `double` | garantierter euklidischer Mindestabstand zwischen beliebigen zwei Knoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int floors, int columns, int pathCount, int minEliteFloor, int minEliteSpacing, int minCampfireSpacing, double cellWidth, double cellHeight, double maxJitter, double minNodeDistance)` | Prüft die Konfigurationsgrenzen. | `floors`<br>`columns`<br>`pathCount`<br>`minEliteFloor`<br>`minEliteSpacing`<br>`minCampfireSpacing`<br>`cellWidth`<br>`cellHeight`<br>`maxJitter`<br>`minNodeDistance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeckMapGenerator.Config defaults()` | Standardkonfiguration für 8 Stockwerke, 5 Spuren, 4 Pfade und garantierten Mindestabstand von 80 px. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int floors()` | – | – | – | – |
| `int columns()` | – | – | – | – |
| `int pathCount()` | – | – | – | – |
| `int minEliteFloor()` | – | – | – | – |
| `int minEliteSpacing()` | – | – | – | – |
| `int minCampfireSpacing()` | – | – | – | – |
| `double cellWidth()` | – | – | – | – |
| `double cellHeight()` | – | – | – | – |
| `double maxJitter()` | – | – | – | – |
| `double minNodeDistance()` | – | – | – | – |

## `DeckMapGenerator.DeckMap`

```text
static final record DeckMapGenerator.DeckMap
```

Generierte Deckbuilder-Pfadkarte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seed` | `long` | verwendeter Zufalls-Seed |
| `floors` | `int` | Anzahl regulärer Stockwerke vor dem Boss |
| `columns` | `int` | Spaltenzahl |
| `nodes` | `List<DeckMapGenerator.MapNode>` | alle Knoten in stabiler Reihenfolge |
| `startNodeIds` | `List<String>` | Startknoten auf Stockwerk 0 |
| `bossNodeId` | `String` | ID des Boss-Knotens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeckMap(long seed, int floors, int columns, List<DeckMapGenerator.MapNode> nodes, List<String> startNodeIds, String bossNodeId)` | Kopiert alle Listen unveränderlich. | `seed`<br>`floors`<br>`columns`<br>`nodes`<br>`startNodeIds`<br>`bossNodeId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DeckMapGenerator.MapNode node(String id)` | Sucht einen Knoten anhand seiner ID. | `id`: Knoten-ID | Knoten | `IllegalArgumentException`: bei unbekannter ID |
| `List<DeckMapGenerator.MapNode> nodesOnFloor(int floor)` | Liefert alle Knoten eines Stockwerks. | `floor`: Stockwerk (`0..floors`) | Knoten dieses Stockwerks | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long seed()` | – | – | – | – |
| `int floors()` | – | – | – | – |
| `int columns()` | – | – | – | – |
| `List<DeckMapGenerator.MapNode> nodes()` | – | – | – | – |
| `List<String> startNodeIds()` | – | – | – | – |
| `String bossNodeId()` | – | – | – | – |

## `DeckMapGenerator.MapNode`

```text
static final record DeckMapGenerator.MapNode
```

Einzelner Knoten der generierten Pfadkarte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Knoten-ID |
| `floor` | `int` | Stockwerk (`0..floors`; Boss liegt auf `floors`) |
| `column` | `int` | Spalte (`0..columns-1`) |
| `type` | `DeckMapGenerator.NodeType` | Knotenart |
| `x` | `double` | Welt-/Karten-X-Koordinate |
| `y` | `double` | Welt-/Karten-Y-Koordinate |
| `nextIds` | `List<String>` | ausgehende Nachfolger-IDs auf `floor + 1` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MapNode(String id, int floor, int column, DeckMapGenerator.NodeType type, double x, double y, List<String> nextIds)` | Kopiert Nachfolgerliste unveränderlich. | `id`<br>`floor`<br>`column`<br>`type`<br>`x`<br>`y`<br>`nextIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int floor()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `DeckMapGenerator.NodeType type()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `List<String> nextIds()` | – | – | – | – |

## `DeckMapGenerator.NodeType`

```text
static final enum DeckMapGenerator.NodeType
```

Knotenart auf der Deckbuilder-Pfadkarte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMBAT` | Reguläre Gegnerbegegnung. |
| `ELITE` | Starke Elite-Begegnung. |
| `CAMPFIRE` | Lagerfeuer zum Heilen oder Karten-Upgrade. |
| `EVENT` | Zufalls- oder Story-Ereignis. |
| `TREASURE` | Schatztruhe (z. B. Relikt oder Gold). |
| `BOSS` | Bosskampf am Gipfel der Karte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeckMapGenerator.NodeType[] values()` | – | – | – | – |
| `static DeckMapGenerator.NodeType valueOf(String name)` | – | `name` | – | – |

## `DeckMapGenerator.ValidationResult`

```text
static final record DeckMapGenerator.ValidationResult
```

Ergebnis der Graph-Konnektivitäts- und Mindestabstands-Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `valid` | `boolean` | `true`, wenn alle Invarianten erfüllt sind |
| `minObservedDist` | `double` | kleinster gemessener euklidischer Abstand zweier Knoten |
| `violations` | `List<String>` | Liste etwaiger Verstöße (leer bei Erfolg) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValidationResult(boolean valid, double minObservedDist, List<String> violations)` | Kopiert Verstoßliste unveränderlich. | `valid`<br>`minObservedDist`<br>`violations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean valid()` | – | – | – | – |
| `double minObservedDist()` | – | – | – | – |
| `List<String> violations()` | – | – | – | – |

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

## `EnemyIntentPredictor`

```text
final class EnemyIntentPredictor
```

Gegner-Intent-Vorschau für `CARD_DECKBUILDER` (`#3069`): berechnet für jeden registrierten Gegner den geplanten Angriffsschaden, Block oder Debuff des nächsten Zuges und reflektiert aktive `Status#WEAK`-, `Status#STRENGTH`- und `Status#VULNERABLE`-Modifikatoren aus der `CardCombatEngine` in Echtzeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EnemyIntentPredictor()` | Erzeugt einen leeren Intent-Predictor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerEnemy(String enemyId, String displayName, List<EnemyIntentPredictor.PlannedIntent> pattern)` | Registriert einen Gegner mit seinem zyklischen Zugmuster. | `enemyId`: eindeutige Gegner-ID<br>`displayName`: Anzeigename<br>`pattern`: nicht-leere Liste geplanter Züge | – | – |
| `void advanceTurn(String enemyId)` | Schaltet den Zugindex eines Gegners um einen Zug weiter. | `enemyId`: Gegner-ID | – | – |
| `void advanceAllTurns()` | Schaltet alle registrierten Gegner um einen Zug weiter. | – | – | – |
| `EnemyIntentPredictor.PredictedIntent predict(String enemyId, CardCombatEngine engine)` | Berechnet die Echtzeit-Intent-Vorschau eines Gegners direkt aus dem aktuellen Zustand einer `CardCombatEngine` (`Weak`, `Strength` und `Vulnerable`). | `enemyId`: Gegner-ID<br>`engine`: laufende Kampf-Engine | berechnete Vorschau | – |
| `List<EnemyIntentPredictor.PredictedIntent> predictAll(CardCombatEngine engine)` | Berechnet die Echtzeit-Intent-Vorschau aller registrierten Gegner aus der `CardCombatEngine`. | `engine`: laufende Kampf-Engine | Vorschau-Liste in Registrierungsreihenfolge | – |
| `EnemyIntentPredictor.PredictedIntent predict(String enemyId, int enemyWeakStacks, int enemyStrengthStacks, int playerVulnerableStacks)` | Berechnet die Echtzeit-Intent-Vorschau eines Gegners für explizit übergebene Status-Modifikatoren. | `enemyId`: Gegner-ID<br>`enemyWeakStacks`: aktive `Weak`-Stapel des Gegners (`> 0` = ×3/4)<br>`enemyStrengthStacks`: aktive `Strength`-Stapel des Gegners (additiv auf Grundschaden)<br>`playerVulnerableStacks`: aktive `Vulnerable`-Stapel des Spielers (`> 0` = ×3/2) | berechnete Vorschau | – |

## `EnemyIntentPredictor.IntentType`

```text
static final enum EnemyIntentPredictor.IntentType
```

Kategorie der geplanten Gegneraktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Reiner Angriff. |
| `BLOCK` | Reiner Verteidigungs-/Blockzug. |
| `DEBUFF` | Belegt den Spieler mit einem Debuff. |
| `ATTACK_AND_BLOCK` | Kombinierter Angriff und eigener Block. |
| `ATTACK_AND_DEBUFF` | Kombinierter Angriff und Debuff. |
| `BUFF` | Eigener Stärkungs-Buff (z. B. Strength). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EnemyIntentPredictor.IntentType[] values()` | – | – | – | – |
| `static EnemyIntentPredictor.IntentType valueOf(String name)` | – | `name` | – | – |

## `EnemyIntentPredictor.PlannedIntent`

```text
static final record EnemyIntentPredictor.PlannedIntent
```

Geplante Rohaktion eines Gegners vor Anwendung von Kampfmodifikatoren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `EnemyIntentPredictor.IntentType` | Intent-Typ |
| `baseDamage` | `int` | Grundschaden je Treffer (`>= 0`) |
| `hits` | `int` | Anzahl Treffer (`>= 1` bei Angriff, sonst `0`) |
| `blockAmount` | `int` | geplanter Block (`>= 0`) |
| `debuffStatus` | `CardCombatEngine.Status` | geplanter Status-Effekt oder `null` |
| `debuffStacks` | `int` | Stapelanzahl des Status-Effekts (`>= 0`) |
| `label` | `String` | optionale Kurzbezeichnung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlannedIntent(EnemyIntentPredictor.IntentType type, int baseDamage, int hits, int blockAmount, CardCombatEngine.Status debuffStatus, int debuffStacks, String label)` | Prüft die Rohwerte. | `type`<br>`baseDamage`<br>`hits`<br>`blockAmount`<br>`debuffStatus`<br>`debuffStacks`<br>`label` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EnemyIntentPredictor.PlannedIntent attack(int baseDamage)` | Erzeugt einen Einzelangriff. | `baseDamage`: Grundschaden (`>= 1`) | Angriffs-Intent | – |
| `static EnemyIntentPredictor.PlannedIntent multiAttack(int baseDamage, int hits)` | Erzeugt einen Mehrfachangriff. | `baseDamage`: Grundschaden je Treffer<br>`hits`: Anzahl Treffer (`>= 1`) | Mehrfachangriffs-Intent | – |
| `static EnemyIntentPredictor.PlannedIntent block(int blockAmount)` | Erzeugt einen Block-Intent. | `blockAmount`: Blockwert | Block-Intent | – |
| `static EnemyIntentPredictor.PlannedIntent debuff(CardCombatEngine.Status status, int stacks)` | Erzeugt einen Debuff-Intent. | `status`: Debuff-Status<br>`stacks`: Stapelanzahl | Debuff-Intent | – |
| `static EnemyIntentPredictor.PlannedIntent attackAndBlock(int baseDamage, int blockAmount)` | Erzeugt einen kombinierten Angriffs- und Block-Intent. | `baseDamage`: Grundschaden<br>`blockAmount`: Blockwert | kombinierter Intent | – |
| `static EnemyIntentPredictor.PlannedIntent attackAndDebuff(int baseDamage, CardCombatEngine.Status status, int stacks)` | Erzeugt einen kombinierten Angriffs- und Debuff-Intent. | `baseDamage`: Grundschaden<br>`status`: Debuff-Status<br>`stacks`: Stapelanzahl | kombinierter Intent | – |
| `boolean hasAttack()` | Gibt an, ob dieser Intent einen Angriff enthält. | – | `true` bei Angriffskomponente | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `EnemyIntentPredictor.IntentType type()` | – | – | – | – |
| `int baseDamage()` | – | – | – | – |
| `int hits()` | – | – | – | – |
| `int blockAmount()` | – | – | – | – |
| `CardCombatEngine.Status debuffStatus()` | – | – | – | – |
| `int debuffStacks()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `EnemyIntentPredictor.PredictedIntent`

```text
static final record EnemyIntentPredictor.PredictedIntent
```

Echtzeit-Vorschau des nächsten Gegnerzugs inklusive angewendeter `Weak`- und `Strength`-Modifikatoren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enemyId` | `String` | Gegner-ID |
| `enemyName` | `String` | Anzeigename |
| `type` | `EnemyIntentPredictor.IntentType` | Intent-Typ |
| `baseDamage` | `int` | Grundschaden je Treffer |
| `effectiveDamagePerHit` | `int` | berechneter Schaden je Treffer nach Modifikatoren |
| `hits` | `int` | Trefferzahl |
| `totalEffectiveDamage` | `int` | Gesamtschaden (`effectiveDamagePerHit * hits`) |
| `blockAmount` | `int` | geplanter Block |
| `debuffStatus` | `CardCombatEngine.Status` | geplanter Debuff oder `null` |
| `debuffStacks` | `int` | Debuff-Stapel |
| `weakActive` | `boolean` | `true`, wenn Gegner aktuell `Status#WEAK` ist |
| `strengthStacks` | `int` | aktuelle `Status#STRENGTH`-Stapel des Gegners |
| `playerVulnerable` | `boolean` | `true`, wenn der Spieler aktuell `Status#VULNERABLE` ist |
| `displayText` | `String` | Anzeigetext für das HUD über dem Gegner |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictedIntent(String enemyId, String enemyName, EnemyIntentPredictor.IntentType type, int baseDamage, int effectiveDamagePerHit, int hits, int totalEffectiveDamage, int blockAmount, CardCombatEngine.Status debuffStatus, int debuffStacks, boolean weakActive, int strengthStacks, boolean playerVulnerable, String displayText)` | – | `enemyId`<br>`enemyName`<br>`type`<br>`baseDamage`<br>`effectiveDamagePerHit`<br>`hits`<br>`totalEffectiveDamage`<br>`blockAmount`<br>`debuffStatus`<br>`debuffStacks`<br>`weakActive`<br>`strengthStacks`<br>`playerVulnerable`<br>`displayText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String enemyId()` | – | – | – | – |
| `String enemyName()` | – | – | – | – |
| `EnemyIntentPredictor.IntentType type()` | – | – | – | – |
| `int baseDamage()` | – | – | – | – |
| `int effectiveDamagePerHit()` | – | – | – | – |
| `int hits()` | – | – | – | – |
| `int totalEffectiveDamage()` | – | – | – | – |
| `int blockAmount()` | – | – | – | – |
| `CardCombatEngine.Status debuffStatus()` | – | – | – | – |
| `int debuffStacks()` | – | – | – | – |
| `boolean weakActive()` | – | – | – | – |
| `int strengthStacks()` | – | – | – | – |
| `boolean playerVulnerable()` | – | – | – | – |
| `String displayText()` | – | – | – | – |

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
