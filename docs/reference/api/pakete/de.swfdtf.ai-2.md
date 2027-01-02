# `de.swfdtf.ai`: TransmissionLog.Entry bis WallSegment

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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
