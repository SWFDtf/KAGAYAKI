# `de.swfdtf.ai`: SquadKnowledge.Sighting bis WallSegment

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SquadKnowledge.Sighting`

```text
static final record SquadKnowledge.Sighting
```

Was ein Mitglied weiß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Ort |
| `z` | `double` | Ort |
| `seenAt` | `double` | Zeitpunkt der Beobachtung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sighting(double x, double z, double seenAt)` | – | `x`<br>`z`<br>`seenAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double seenAt()` | – | – | – | – |

## `StealthProfile`

```text
final record StealthProfile
```

Tarnung eines Ziels (`#4471`): Haltung, Bewuchs und Kleidung verkürzen die Entdeckungsdistanz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `crouching` | `boolean` | geduckt |
| `inVegetation` | `boolean` | von hohem Bewuchs verdeckt |
| `clothing` | `double` | Faktor der Tarnkleidung `(0, 1]`, `1` = keine |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CROUCH` | `double` | `0.8` | Faktor beim Ducken. |
| `VEGETATION` | `double` | `0.5` | Faktor im hohen Gras. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StealthProfile(boolean crouching, boolean inVegetation, double clothing)` | Prüft den Kleidungsfaktor. | `crouching`<br>`inVegetation`<br>`clothing` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double visibility()` | Anteil der normalen Entdeckungsdistanz. | – | Faktor | – |
| `double accumulate(double suspicion, double distance, double sightRange, double lux, double perSecond, double dt)` | Füllt den Verdachtsbalken, wenn das Ziel nah genug ist. | `suspicion`: bisheriger Stand `0..1`<br>`distance`: Abstand zum Ziel<br>`sightRange`: normale Sichtweite<br>`lux`: Licht am Ziel<br>`perSecond`: Zuwachs je Sekunde bei vollem Licht und Abstand null<br>`dt`: Schrittweite | neuer Stand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean crouching()` | – | – | – | – |
| `boolean inVegetation()` | – | – | – | – |
| `double clothing()` | – | – | – | – |

## `SteeringController`

```text
final class SteeringController
```

Kombinierter Bewegungsregler für einen Agenten (`#4449`). Pro Schritt: • Pfadfolge: Richtung zum nächsten Wegpunkt einer vom Aufrufer gelieferten Polylinie (z. B. NavMesh); • Ankunftsbremse: Geschwindigkeit fällt linear mit der Reststrecke im Bremsradius, mindestens `MIN_SPEED`; • RVO2-Ausweichung über `OrcaSimulator`, nur wenn Nachbarn übergeben werden; • Wand-Gleitprojektion: Die Position wird auf den Abstand `agentRadius` zu jedem Wandsegment gesetzt, und nur die Geschwindigkeit in Richtung der Wand wird entfernt. Der Agent stoppt, sobald er höchstens `stopTolerance` vom Endpunkt entfernt ist. Wegpunkte gelten ab `waypointRadius` als erreicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SPEED` | `double` | `0.1` | Mindestgeschwindigkeit der Ankunftsbremse in m/s, damit der Agent das Ziel erreicht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SteeringController(double startX, double startY, double[][] waypoints, List<WallSegment> walls, double maxSpeed, double agentRadius, double slowRadius)` | Legt Start, Pfad, Wände und Bewegungsparameter fest. | `startX`: Startposition x<br>`startY`: Startposition y<br>`waypoints`: Pfad als `{x, y}`-Liste, mindestens zwei Punkte<br>`walls`: Wandsegmente<br>`maxSpeed`: Höchstgeschwindigkeit in m/s<br>`agentRadius`: Agentenradius in Metern<br>`slowRadius`: Radius der Ankunftsbremse in Metern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Gibt die aktuelle x-Position zurück. | – | x | – |
| `double y()` | Gibt die aktuelle y-Position zurück. | – | y | – |
| `double vx()` | Gibt die aktuelle Geschwindigkeit in x zurück. | – | vx | – |
| `double vy()` | Gibt die aktuelle Geschwindigkeit in y zurück. | – | vy | – |
| `boolean arrived()` | Gibt an, ob der Endpunkt erreicht ist. | – | `true` nach Ankunft | – |
| `double remainingPathLength()` | Berechnet die Reststrecke entlang der Polylinie ab der aktuellen Position. | – | Länge in Metern | – |
| `void step(double dt, double[][] neighbours)` | Führt einen Steuerschritt aus. | `dt`: Schrittweite in Sekunden<br>`neighbours`: Nachbarn als `{x, y, vx, vy, radius}`; leer ohne RVO2-Ausweichung | – | – |

## `StorySummarizer`

```text
final class StorySummarizer
```

Regelbasierte, extraktive Zusammenfassungen von Kapiteln und Zweigen (`#6045`). Eine Figur tritt in einer Szene auf, wenn sie spricht oder mit `show` eingeblendet wird. Figuren müssen per `define id = Character("Anzeigename")` deklariert sein; Erzähler (`Character(None)`) und nicht deklarierte Requisiten zählen nicht. Die Ausgabe nutzt Anzeigenamen. Eine Prosa-Zusammenfassung über ein Sprachmodell ist nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StorySummarizer(Map<String, String> displayNames)` | Erstellt einen Zusammenfasser. | `displayNames`: Kennung zu Anzeigename; `null` als Wert markiert einen Erzähler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> characterDefinitions(List<String> scriptSources)` | Liest die Figurendefinitionen aus allen Skriptquellen eines Projekts. | `scriptSources`: Skripttexte (z. B. je `.vjava`-Datei) | Kennung zu Anzeigename; `null` für Erzähler | – |
| `StorySummarizer.Summary summarize(String title, String script)` | Fasst ein Kapitel oder einen Zweig zusammen. Eine Szene beginnt bei jeder `label`-Zeile. | `title`: Titel des Kapitels oder Zweigs<br>`script`: Skripttext des Kapitels oder Zweigs | Zusammenfassung mit Figurenliste je Szene | – |

## `StorySummarizer.SceneSummary`

```text
static final record StorySummarizer.SceneSummary
```

Zusammenfassung einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Name der Szene (Marke) oder `(Anfang)` für Zeilen vor der ersten Marke |
| `characters` | `List<String>` | Anzeigenamen der auftretenden Figuren, sortiert |
| `lineCount` | `int` | Anzahl der Dialogzeilen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneSummary(String label, List<String> characters, int lineCount)` | Erstellt die Szenenzusammenfassung und kopiert die Figurenliste. | `label`<br>`characters`<br>`lineCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `List<String> characters()` | – | – | – | – |
| `int lineCount()` | – | – | – | – |

## `StorySummarizer.Summary`

```text
static final record StorySummarizer.Summary
```

Zusammenfassung eines Kapitels oder Zweigs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Titel |
| `characters` | `List<String>` | Anzeigenamen aller auftretenden Figuren, sortiert |
| `scenes` | `List<StorySummarizer.SceneSummary>` | Szenen in Quellreihenfolge |
| `text` | `String` | lesbare Kurzfassung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Summary(String title, List<String> characters, List<StorySummarizer.SceneSummary> scenes, String text)` | Erstellt die Zusammenfassung und kopiert die Listen. | `title`<br>`characters`<br>`scenes`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `List<String> characters()` | – | – | – | – |
| `List<StorySummarizer.SceneSummary> scenes()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `TranslationDraft`

```text
final record TranslationDraft
```

Unbestätigter Übersetzungsentwurf (`#6039`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext |
| `translation` | `String` | Entwurfstext |
| `language` | `String` | Zielsprache |
| `providerId` | `String` | Anbieter |
| `model` | `String` | Modell |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MARKER` | `String` | `"[ENTWURF]"` | Kennzeichnung jedes Entwurfs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationDraft(String source, String translation, String language, String providerId, String model)` | – | `source`<br>`translation`<br>`language`<br>`providerId`<br>`model` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String marked()` | Darstellung mit Entwurfskennzeichnung. | – | markierter Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `String translation()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `String providerId()` | – | – | – | – |
| `String model()` | – | – | – | – |

## `TranslationDraftAssistant`

```text
final class TranslationDraftAssistant
```

Glossargestützte Übersetzungsentwürfe (`#6039`). Glossarbegriffe und Figurennamen werden vor der Anfrage durch Platzhalter ersetzt und danach durch die vorgegebene Übersetzung. Geht ein Platzhalter im Modell verloren, wird einmal neu angefragt und sonst kein Entwurf geliefert. Die Übersetzungsgüte selbst hängt vom angeschlossenen `AiProvider` ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationDraftAssistant(AiProviderRegistry registry)` | Erzeugt den Assistenten. | `registry`: Zugang zu den Anbietern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TranslationDraft draft(String source, String language, TranslationGlossary glossary)` | Erzeugt einen Entwurf. | `source`: Quelltext<br>`language`: Zielsprache<br>`glossary`: Projektglossar | Entwurf | `IOException`: bei Anbieterfehlern oder wenn das Modell Glossarbegriffe verliert |

## `TranslationGlossary`

```text
final record TranslationGlossary
```

Projektglossar: Quellbegriff → vorgegebene Übersetzung (`#6039`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `Map<String, String>` | Begriffe; gebeugte Formen mit Umlautwechsel als eigene Einträge führen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationGlossary(Map<String, String> terms)` | Kopiert die Begriffe. | `terms`: Begriffe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TranslationGlossary withCharacterNames(String script)` | Ergänzt die Figurennamen aus `Character("…")`-Definitionen; vorhandene Einträge haben Vorrang, neue Namen bleiben unübersetzt. | `script`: Skripttext mit Definitionen | erweitertes Glossar | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, String> terms()` | – | – | – | – |

## `TransmissionLog`

```text
final class TransmissionLog
```

Protokoll jeder Anfrage an einen Cloud-Anbieter mit Anbieter und Datenumfang (`#6044`). Erfasst werden gesendete, fehlgeschlagene und blockierte Anfragen, damit auch abgelehnte Versuche nachvollziehbar bleiben. Lokale Anbieter erzeugen keinen Eintrag, da ihre Verarbeitung keine Übertragung ist. Die Klasse ist thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransmissionLog()` | Legt ein Protokoll mit der Systemuhr in UTC an. | – | – |
| `TransmissionLog(Clock clock)` | Legt ein Protokoll mit einer bestimmten Uhr an. | `clock`: Uhr für die Zeitstempel, darf nicht `null` sein | `NullPointerException`: wenn `clock` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TransmissionLog.Entry record(String projectId, String providerId, String capability, String dataScope, TransmissionLog.Outcome outcome)` | Hängt einen Eintrag an das Protokoll an. | `projectId`: Projektkennung<br>`providerId`: Anbieterkennung<br>`capability`: angefragte Fähigkeit<br>`dataScope`: Datenumfang der Anfrage<br>`outcome`: Ergebnis der Anfrage | der angehängte Eintrag | `NullPointerException`: wenn ein Argument `null` ist |
| `List<TransmissionLog.Entry> entries()` | Liefert alle Einträge in Reihenfolge der Entstehung. | – | unveränderliche Kopie des Protokolls | – |

## `TransmissionLog.Entry`

```text
static final record TransmissionLog.Entry
```

Ein Protokolleintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `long` | laufende Nummer ab 1 |
| `at` | `Instant` | Zeitpunkt laut Uhr des Protokolls |
| `projectId` | `String` | Projekt, dessen Daten betroffen sind |
| `providerId` | `String` | Anbieter der Anfrage |
| `capability` | `String` | angefragte Fähigkeit |
| `dataScope` | `String` | Beschreibung des Datenumfangs (Zeichenzahl der Eingabe, Parameternamen) |
| `outcome` | `TransmissionLog.Outcome` | Ergebnis der Anfrage |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(long sequence, Instant at, String projectId, String providerId, String capability, String dataScope, TransmissionLog.Outcome outcome)` | – | `sequence`<br>`at`<br>`projectId`<br>`providerId`<br>`capability`<br>`dataScope`<br>`outcome` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequence()` | – | – | – | – |
| `Instant at()` | – | – | – | – |
| `String projectId()` | – | – | – | – |
| `String providerId()` | – | – | – | – |
| `String capability()` | – | – | – | – |
| `String dataScope()` | – | – | – | – |
| `TransmissionLog.Outcome outcome()` | – | – | – | – |

## `TransmissionLog.Outcome`

```text
static final enum TransmissionLog.Outcome
```

Ergebnis einer protokollierten Anfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SENT` | Anfrage gesendet und beantwortet. |
| `FAILED` | Anfrage gesendet, Anbieter lieferte keine Antwort. |
| `BLOCKED_NOT_APPROVED` | Nicht gesendet: Anbieter nicht freigegeben oder Trainingsnutzung nicht deaktiviert. |
| `BLOCKED_BUDGET` | Nicht gesendet: Monatsbudget erschöpft. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TransmissionLog.Outcome[] values()` | – | – | – | – |
| `static TransmissionLog.Outcome valueOf(String name)` | – | `name` | – | – |

## `UtilityAction`

```text
final record UtilityAction
```

Kandidaten-Aktion der Utility-AI (`#4432`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `rank` | `int` | Prioritätsklasse (erste Bewertungsstufe: höherer Rang mit Score `> 0` gewinnt) |
| `weight` | `double` | Gewicht des Scores (`> 0`) |
| `considerations` | `List<UtilityAction.Consideration>` | Considerations |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UtilityAction(String name, int rank, double weight, List<UtilityAction.Consideration> considerations)` | Prüft die Parameter. | `name`: Name<br>`rank`: Rang<br>`weight`: Gewicht<br>`considerations`: Considerations | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int rank()` | – | – | – | – |
| `double weight()` | – | – | – | – |
| `List<UtilityAction.Consideration> considerations()` | – | – | – | – |

## `UtilityAction.Consideration`

```text
static final record UtilityAction.Consideration
```

Eine Consideration: Eingabewert, Normierungsbereich und Antwortkurve.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `input` | `int` | Index im Eingabevektor |
| `min` | `double` | Wert, der auf `0` abgebildet wird |
| `max` | `double` | Wert, der auf `1` abgebildet wird |
| `curve` | `UtilityCurve` | Antwortkurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Consideration(int input, double min, double max, UtilityCurve curve)` | Prüft die Parameter. | `input`: Eingabeindex<br>`min`: Untergrenze<br>`max`: Obergrenze<br>`curve`: Kurve | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int input()` | – | – | – | – |
| `double min()` | – | – | – | – |
| `double max()` | – | – | – | – |
| `UtilityCurve curve()` | – | – | – | – |

## `UtilityCurve`

```text
final record UtilityCurve
```

Normierte Antwortkurve einer Consideration (`#4432`): Eingabe und Ausgabe liegen in `[0, 1]`. • `LINEAR`: `m·(x−c)+b` • `QUADRATIC`: `m·(x−c)²+b` • `LOGISTIC`: `1/(1+e^(−m·(x−c)))+b` • `SINE`: `m·sin((x−c)·π/2)+b`

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `UtilityCurve.Type` | Kurvenform |
| `slope` | `double` | Steigung `m` |
| `shift` | `double` | Verschiebung in x (`c`) |
| `bias` | `double` | Verschiebung in y (`b`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UtilityCurve(UtilityCurve.Type type, double slope, double shift, double bias)` | Prüft die Parameter. | `type`: Kurvenform<br>`slope`: Steigung<br>`shift`: x-Verschiebung<br>`bias`: y-Verschiebung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double apply(double x)` | Wertet die Kurve aus. | `x`: Eingabe (wird auf `[0, 1]` begrenzt) | Antwort in `[0, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UtilityCurve.Type type()` | – | – | – | – |
| `double slope()` | – | – | – | – |
| `double shift()` | – | – | – | – |
| `double bias()` | – | – | – | – |

## `UtilityCurve.Type`

```text
static final enum UtilityCurve.Type
```

Kurvenform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Gerade. |
| `QUADRATIC` | Parabel. |
| `LOGISTIC` | S-Kurve. |
| `SINE` | Sinusbogen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UtilityCurve.Type[] values()` | – | – | – | – |
| `static UtilityCurve.Type valueOf(String name)` | – | `name` | – | – |

## `UtilityNormalizer`

```text
final record UtilityNormalizer
```

Vordefinierte Eingangs-Normalisierer der Utility-AI (`#4457`). Das Ergebnis liegt immer in `[0, 1]`; `NaN` wird zu `0`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maximum` | `double` | Wert, ab dem der Normalisierer gesättigt ist (`> 0`, endlich) |
| `decreasing` | `boolean` | `true`, wenn größere Eingaben kleinere Werte liefern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UtilityNormalizer(double maximum, boolean decreasing)` | Prüft das Maximum. | `maximum`<br>`decreasing` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UtilityNormalizer distanceDecay(double maxDistance)` | `DistanceDecay`: `1` bei Abstand null, `0` ab der Höchstentfernung. | `maxDistance`: Höchstentfernung | Normalisierer | – |
| `static UtilityNormalizer healthRatio(double maxHealth)` | `HealthRatio`: Lebenspunkte als Anteil am Maximum. | `maxHealth`: volle Lebenspunkte | Normalisierer | – |
| `static UtilityNormalizer ammoCount(double magazine)` | `AmmoCount`: Munition als Anteil am Magazin. | `magazine`: Magazingröße | Normalisierer | – |
| `static UtilityNormalizer threatLevel(double maxThreat)` | `ThreatLevel`: Bedrohung als Anteil an der höchsten Stufe. | `maxThreat`: höchste Stufe | Normalisierer | – |
| `double apply(double value)` | Normalisiert einen Messwert. | `value`: Messwert, beliebig | Wert in `[0, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double maximum()` | – | – | – | – |
| `boolean decreasing()` | – | – | – | – |

## `UtilityScorer`

```text
final class UtilityScorer
```

Zweistufige Utility-Bewertung (`#4432`). Der Score einer Aktion ist das Gewicht mal dem geometrischen Mittel ihrer Consideration-Antworten; das Mittel kompensiert die Abwertung von Aktionen mit vielen Considerations, die ein reines Produkt hätte. Eine Antwort `0` schließt die Aktion aus. Gewählt wird die Aktion mit dem höchsten Rang, darin mit dem höchsten Score; bei Gleichstand die zuerst definierte. `select` allokiert nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UtilityScorer(List<UtilityAction> actions)` | Baut die flache Auswertungstabelle auf. | `actions`: Kandidaten in Definitionsreihenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double score(int action, double[] inputs)` | Bewertet eine Aktion. | `action`: Aktionsindex<br>`inputs`: Eingabevektor | Score (`0` = ausgeschlossen) | – |
| `int select(double[] inputs, int current, double runningSeconds)` | Wählt wie `select(double[])`, gibt aber der laufenden Aktion in den ersten zwei Sekunden einen Trägheitsbonus (`#4456`): Ein anderer Kandidat gleichen Rangs muss ihren Score um mehr als 12 % übertreffen. | `inputs`: Eingangswerte<br>`current`: laufende Aktion oder `-1`<br>`runningSeconds`: wie lange sie schon läuft | Index der gewählten Aktion oder `-1` | – |
| `int select(double[] inputs)` | Wählt die beste Aktion. | `inputs`: Eingabevektor | Aktionsindex oder `-1`, wenn alle ausgeschlossen sind | – |
| `double lastScore()` | Score der zuletzt gewählten Aktion. | – | Score | – |
| `List<UtilityAction> actions()` | Die Kandidaten. | – | Aktionen | – |

## `WallSegment`

```text
final record WallSegment
```

Wandsegment in der Ebene für die Navigationssteuerung (`#4449`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ax` | `double` | Startpunkt x |
| `ay` | `double` | Startpunkt y |
| `bx` | `double` | Endpunkt x |
| `by` | `double` | Endpunkt y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WallSegment(double ax, double ay, double bx, double by)` | – | `ax`<br>`ay`<br>`bx`<br>`by` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double ax()` | – | – | – | – |
| `double ay()` | – | – | – | – |
| `double bx()` | – | – | – | – |
| `double by()` | – | – | – | – |
