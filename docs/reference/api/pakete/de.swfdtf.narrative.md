# `de.swfdtf.narrative`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AlibiTag`

```text
final record AlibiTag
```

Behaupteter Aufenthalt einer Person in einem Zeitfenster (`#4230`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `suspectId` | `String` | Person |
| `locationId` | `String` | Ort |
| `fromMinute` | `int` | Beginn in Spielminuten (inklusive) |
| `toMinute` | `int` | Ende in Spielminuten (exklusive) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AlibiTag(String suspectId, String locationId, int fromMinute, int toMinute)` | Prüft die Komponenten. | `suspectId`<br>`locationId`<br>`fromMinute`<br>`toMinute` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean conflictsWith(AlibiTag other)` | Prüft, ob sich zwei Alibis ausschließen (selbe Person, anderer Ort, überlappende Zeit). | `other`: anderes Alibi | `true` bei Widerspruch | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String suspectId()` | – | – | – | – |
| `String locationId()` | – | – | – | – |
| `int fromMinute()` | – | – | – | – |
| `int toMinute()` | – | – | – | – |

## `BarkContext`

```text
final record BarkContext
```

Abfragekontext der Bark-Engine (`#4224`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `location` | `String` | aktueller Ort |
| `weather` | `String` | aktuelles Wetter |
| `minuteOfDay` | `int` | Tageszeit in Minuten `[0, 1440)` |
| `party` | `Set<String>` | anwesende Gruppenmitglieder |
| `flags` | `Set<String>` | gesetzte Story-Flags |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BarkContext(String location, String weather, int minuteOfDay, Set<String> party, Set<String> flags)` | Prüft und kopiert die Komponenten. | `location`<br>`weather`<br>`minuteOfDay`<br>`party`<br>`flags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String location()` | – | – | – | – |
| `String weather()` | – | – | – | – |
| `int minuteOfDay()` | – | – | – | – |
| `Set<String> party()` | – | – | – | – |
| `Set<String> flags()` | – | – | – | – |

## `BarkCooldownFilter`

```text
final class BarkCooldownFilter
```

Cooldown- und Anti-Repetition-LRU für die Bark-Datenbank (`#4240`): sperrt kürzlich gespielte Zeilen je Sprecher und Kategorie zeit- und szenenbasiert. Eine Bark-ID bleibt gesperrt, solange seit dem Abspielen weniger als `cooldownMillis` vergangen oder weniger als `cooldownScenes` Szenenwechsel erfolgt sind. Sind alle passenden Zeilen gesperrt, wird keine gewählt. Je Sprecher und Kategorie werden höchstens `capacity` IDs gemerkt; bei Überlauf fällt die am längsten nicht gespielte heraus (die zuletzt gespielte bleibt immer gesperrt). Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BarkCooldownFilter(long cooldownMillis, int cooldownScenes, int capacity)` | Erzeugt einen Filter. | `cooldownMillis`: Sperrzeit in Millisekunden (`≥ 0`)<br>`cooldownScenes`: Sperre in Szenenwechseln (`≥ 0`)<br>`capacity`: gemerkte IDs je Sprecher und Kategorie (`≥ 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advanceScene()` | Meldet einen Szenenwechsel. | – | – | – |
| `boolean isLocked(CharacterId speaker, String category, String barkId, long nowMillis)` | Prüft, ob eine Bark-ID für Sprecher und Kategorie gesperrt ist. | `speaker`: Sprecher<br>`category`: Kategorie<br>`barkId`: Regel-ID<br>`nowMillis`: aktuelle Spielzeit | `true`, falls gesperrt | – |
| `Optional<BarkQueryEngine.BarkMatch> select(BarkQueryEngine engine, BarkContext context, CharacterId speaker, String category, long nowMillis)` | Wählt die beste nicht gesperrte Zeile aus der Datenbank und merkt sie als gespielt. | `engine`: Bark-Datenbank<br>`context`: Abfragekontext<br>`speaker`: Sprecher<br>`category`: Kategorie<br>`nowMillis`: aktuelle Spielzeit | Treffer oder leer, falls keine Regel passt oder alle gesperrt sind | – |

## `BarkQueryEngine`

```text
final class BarkQueryEngine
```

Kontextsensitive Bark-Query-Engine (`#4224`): priorisierte Regel-Datenbank für Ambient- und Bark-Zeilen mit Best-Match-Scoring über Ort, Wetter, Tageszeit, Gruppenkonstellation und Story-Flags. Da der Score einer Regel nur von ihren eigenen Kriterien abhängt (`BarkRule#score()`), werden Regeln je Ort (plus ein Bucket für ortsunabhängige Regeln) absteigend nach Score vorsortiert. Eine Abfrage läuft beide Buckets im Reißverschlussverfahren ab und liefert die erste passende Regel — das ist garantiert der beste Treffer (Gleichstand: frühere Registrierung gewinnt). Gruppen- und Flag-Bedingungen sind interne Bitmasken (`long[]`), Wetter ist eine interne Ganzzahl; die Prüfung je Regel ist damit eine Handvoll Wortvergleiche.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BarkQueryEngine()` | Erzeugt eine leere Engine. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(BarkRule rule)` | Registriert eine Regel. | `rule`: Regel mit eindeutiger ID | – | `IllegalArgumentException`: bei doppelter ID |
| `int size()` | Liefert die Anzahl registrierter Regeln. | – | Regelanzahl | – |
| `Optional<BarkQueryEngine.BarkMatch> query(BarkContext ctx)` | Sucht die beste passende Regel. | `ctx`: Abfragekontext | bester Treffer oder leer | – |
| `Optional<BarkQueryEngine.BarkMatch> query(BarkContext ctx, Predicate<BarkRule> accept)` | Sucht die beste passende Regel, die zusätzlich `accept` erfüllt (z. B. Cooldown-Filter). | `ctx`: Abfragekontext<br>`accept`: zusätzliche Bedingung | bester Treffer oder leer | – |
| `Optional<BarkQueryEngine.BarkMatch> queryLinear(BarkContext ctx)` | Referenz-Abfrage per linearem Durchlauf aller Regeln (für Tests und Validierung). | `ctx`: Abfragekontext | bester Treffer oder leer | – |

## `BarkQueryEngine.BarkMatch`

```text
static final record BarkQueryEngine.BarkMatch
```

Treffer einer Abfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rule` | `BarkRule` | beste passende Regel |
| `score` | `long` | deren Score |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BarkMatch(BarkRule rule, long score)` | – | `rule`<br>`score` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `BarkRule rule()` | – | – | – | – |
| `long score()` | – | – | – | – |

## `BarkRule`

```text
final record BarkRule
```

Regel der kontextsensitiven Bark-Datenbank (`#4224`). `null` bzw. `-1` bedeutet „beliebig“.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Regel-ID |
| `line` | `String` | Bark-/Ambient-Zeile |
| `priority` | `int` | Priorität (höher gewinnt) |
| `location` | `String` | geforderter Ort oder `null` |
| `weather` | `String` | gefordertes Wetter oder `null` |
| `fromMinute` | `int` | Beginn des Tageszeitfensters in Minuten `[0, 1440)` oder `-1` |
| `toMinute` | `int` | Ende (exklusiv) des Tageszeitfensters; über Mitternacht erlaubt (`from > to`) |
| `requiredParty` | `Set<String>` | Charaktere, die in der Gruppe sein müssen |
| `requiredFlags` | `Set<String>` | Story-Flags, die gesetzt sein müssen |
| `forbiddenFlags` | `Set<String>` | Story-Flags, die nicht gesetzt sein dürfen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MINUTES_PER_DAY` | `int` | `1440` | Minuten pro Tag. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BarkRule(String id, String line, int priority, String location, String weather, int fromMinute, int toMinute, Set<String> requiredParty, Set<String> requiredFlags, Set<String> forbiddenFlags)` | Prüft und kopiert die Komponenten. | `id`<br>`line`<br>`priority`<br>`location`<br>`weather`<br>`fromMinute`<br>`toMinute`<br>`requiredParty`<br>`requiredFlags`<br>`forbiddenFlags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BarkRule any(String id, String line, int priority)` | Erzeugt eine Regel ohne Kriterien (nur Priorität). | `id`: Regel-ID<br>`line`: Zeile<br>`priority`: Priorität | Regel, die in jedem Kontext passt | – |
| `boolean hasTimeWindow()` | Prüft, ob die Regel ein Tageszeitfenster hat. | – | `true`, falls ein Fenster gesetzt ist | – |
| `boolean timeMatches(int minute)` | Prüft, ob eine Minute im Tageszeitfenster liegt. | `minute`: Minute des Tages | `true`, falls ohne Fenster oder innerhalb | – |
| `int specificity()` | Spezifität = Anzahl der gesetzten Kriterien (Ort, Wetter, Zeit, je Gruppenmitglied, je Flag). | – | Spezifität | – |
| `long score()` | Best-Match-Score: Priorität dominiert, Spezifität entscheidet bei gleicher Priorität. | – | Score | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String line()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `String location()` | – | – | – | – |
| `String weather()` | – | – | – | – |
| `int fromMinute()` | – | – | – | – |
| `int toMinute()` | – | – | – | – |
| `Set<String> requiredParty()` | – | – | – | – |
| `Set<String> requiredFlags()` | – | – | – | – |
| `Set<String> forbiddenFlags()` | – | – | – | – |

## `BlockingSolver`

```text
final class BlockingSolver
```

Posen- und Blocking-Solver des Stage-Directors (`#4239`): stellt bis zu sechs Charaktere auf benannte Slots, leitet Z-Order und Blickrichtungs-Spiegelung ab und hält die Figuren überlappungsfrei. Koordinaten sind normiert: `x ∈ [0, 1]` über die Bühnenbreite. Jeder Slot trägt höchstens eine Figur; ein Wechsel auf einen belegten Slot tauscht beide. Näher an der Mitte liegt weiter vorn. Figuren blicken zur Mitte; in der Mitte zur Seite mit mehr Figuren, bei Gleichstand in ihre Originalrichtung. Reichen die Slot-Abstände für die Breiten nicht, werden Figuren seitlich verschoben und nötigenfalls gemeinsam verkleinert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_CHARACTERS` | `int` | `6` | Höchstzahl gleichzeitiger Figuren. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlockingSolver()` | Erzeugt eine leere Bühne. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void place(CharacterId id, BlockingSolver.Slot slot, BlockingSolver.Facing artFacing, float width)` | Stellt eine neue Figur auf einen freien Slot. | `id`: Charakter<br>`slot`: freier Slot<br>`artFacing`: Blickrichtung des unveränderten Sprites<br>`width`: Breite als Anteil der Bühne `(0, 1]` | – | `IllegalArgumentException`: falls Figur vorhanden, Slot belegt, Bühne voll oder Breite ungültig |
| `void move(CharacterId id, BlockingSolver.Slot target)` | Bewegt eine Figur; ist der Zielslot belegt, tauschen beide die Plätze. | `id`: Charakter auf der Bühne<br>`target`: Zielslot | – | – |
| `void remove(CharacterId id)` | Entfernt eine Figur. | `id`: Charakter auf der Bühne | – | – |
| `List<BlockingSolver.Placement> solve()` | Löst die aktuelle Aufstellung. | – | Platzierungen in Zeichenreihenfolge (hinten zuerst) | – |

## `BlockingSolver.Facing`

```text
static final enum BlockingSolver.Facing
```

Blickrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Nach links. |
| `RIGHT` | Nach rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BlockingSolver.Facing[] values()` | – | – | – | – |
| `static BlockingSolver.Facing valueOf(String name)` | – | `name` | – | – |

## `BlockingSolver.Placement`

```text
static final record BlockingSolver.Placement
```

Gelöste Aufstellung einer Figur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `CharacterId` | Charakter |
| `slot` | `BlockingSolver.Slot` | belegter Slot |
| `x` | `float` | Mittelpunkt `[0, 1]` |
| `width` | `float` | Breite nach Skalierung |
| `scale` | `float` | gemeinsamer Verkleinerungsfaktor `(0, 1]` |
| `zOrder` | `int` | Zeichenreihenfolge (größer = weiter vorn) |
| `mirrored` | `boolean` | `true`, falls das Sprite horizontal gespiegelt werden muss |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(CharacterId id, BlockingSolver.Slot slot, float x, float width, float scale, int zOrder, boolean mirrored)` | – | `id`<br>`slot`<br>`x`<br>`width`<br>`scale`<br>`zOrder`<br>`mirrored` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CharacterId id()` | – | – | – | – |
| `BlockingSolver.Slot slot()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `int zOrder()` | – | – | – | – |
| `boolean mirrored()` | – | – | – | – |

## `BlockingSolver.Slot`

```text
static final enum BlockingSolver.Slot
```

Benannter Bühnenplatz (Deklaration von links nach rechts).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_FAR` | Ganz links. |
| `LEFT` | Links. |
| `LEFT_NEAR` | Links nahe der Mitte. |
| `CENTER` | Mitte. |
| `RIGHT_NEAR` | Rechts nahe der Mitte. |
| `RIGHT` | Rechts. |
| `RIGHT_FAR` | Ganz rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BlockingSolver.Slot[] values()` | – | – | – | – |
| `static BlockingSolver.Slot valueOf(String name)` | – | `name` | – | – |
| `String scriptName()` | Liefert den Skriptnamen, z. B. `left_far`. | – | Name in Kleinbuchstaben | – |
| `static BlockingSolver.Slot of(String name)` | Sucht einen Slot per Skriptname. | `name`: Name wie `right_near` | Slot | `IllegalArgumentException`: bei unbekanntem Namen |

## `CameraRigController`

```text
final class CameraRigController
```

Kamera-Rig des Stage-Directors (`#4238`): `dolly`, `pan`, `zoom`, `shake`, `focusTarget` und `letterbox` mit Easing-Kurven auf JOML-Matrizen. Die Zeit zählt in Frames. Jede Fahrt ist ein additiver Versatz auf dem Ausgangszustand, sodass parallele Fahrten sich überlagern; nach ihrem letzten Frame wird der volle Versatz exakt übernommen. Relative Befehle beziehen sich auf den Zielzustand aller bereits gestarteten Fahrten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraRigController(Vector3f position, Vector3f target, float fovDeg)` | Erzeugt ein ruhendes Rig ohne Letterbox. | `position`: Kameraposition<br>`target`: Blickziel<br>`fovDeg`: vertikaler Öffnungswinkel in Grad `(0, 180)` | `IllegalArgumentException`: falls Blickrichtung (Null oder senkrecht) oder FOV ungültig sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void dolly(float distance, int frames, Easing.EaseType ease)` | Fährt entlang der Blickrichtung auf das Ziel zu. | `distance`: Strecke (negativ = weg vom Ziel)<br>`frames`: Dauer in Frames (`≥ 1`)<br>`ease`: Easing-Kurve | – | `IllegalArgumentException`: falls die Kamera das Ziel erreichen oder passieren würde |
| `void pan(float right, float up, int frames, Easing.EaseType ease)` | Verschiebt Kamera und Blickziel parallel zur Bildebene. | `right`: Strecke nach rechts<br>`up`: Strecke nach oben<br>`frames`: Dauer in Frames (`≥ 1`)<br>`ease`: Easing-Kurve | – | – |
| `void zoom(float fovDeg, int frames, Easing.EaseType ease)` | Ändert den Öffnungswinkel. | `fovDeg`: Ziel-FOV in Grad `(0, 180)`<br>`frames`: Dauer in Frames (`≥ 1`)<br>`ease`: Easing-Kurve | – | – |
| `void focusTarget(Vector3f point, int frames, Easing.EaseType ease)` | Schwenkt das Blickziel auf einen Punkt. | `point`: neues Blickziel<br>`frames`: Dauer in Frames (`≥ 1`)<br>`ease`: Easing-Kurve | – | – |
| `void letterbox(float fraction, int frames, Easing.EaseType ease)` | Fährt die Kinobalken. | `fraction`: Höhe je Balken als Anteil der Bildhöhe `[0, 0.5]`<br>`frames`: Dauer in Frames (`≥ 1`)<br>`ease`: Easing-Kurve | – | – |
| `void shake(float amplitude, int frames)` | Startet ein deterministisches, linear ausklingendes Wackeln; ersetzt ein laufendes. | `amplitude`: maximale Auslenkung in Welteinheiten (`≥ 0`)<br>`frames`: Dauer in Frames (`≥ 1`) | – | – |
| `void advance()` | Rückt das Rig um einen Frame vor. | – | – | – |
| `boolean idle()` | Prüft, ob keine Fahrt und kein Wackeln mehr läuft. | – | `true` in Ruhe | – |
| `Matrix4f viewMatrix(Matrix4f dest)` | Schreibt die View-Matrix (`lookAt`, Up = +Y) inklusive Wackeln. | `dest`: Zielmatrix | `dest` | – |
| `Matrix4f projectionMatrix(float aspect, Matrix4f dest)` | Schreibt die Perspektivprojektion (Near 0,1, Far 1000). | `aspect`: Seitenverhältnis<br>`dest`: Zielmatrix | `dest` | – |
| `Vector3f position()` | Liefert die aktuelle Kameraposition ohne Wackeln. | – | neue Kopie | – |
| `Vector3f target()` | Liefert das aktuelle Blickziel ohne Wackeln. | – | neue Kopie | – |
| `float fovDegrees()` | Liefert den aktuellen Öffnungswinkel. | – | FOV in Grad | – |
| `float letterboxFraction()` | Liefert den aktuellen Letterbox-Anteil je Balken. | – | Anteil der Bildhöhe | – |

## `CharacterId`

```text
final record CharacterId implements Comparable<CharacterId>
```

Typsichere Charakterkennung für den Beziehungsgraphen (`#4223`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `String` | Kennung (nicht leer, ohne Leerraum am Rand) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CharacterId(String value)` | Prüft die Kennung. | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CharacterId of(String value)` | Erzeugt eine Kennung. | `value`: Kennung | `CharacterId` | – |
| `int compareTo(CharacterId other)` | – | `other` | – | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String value()` | – | – | – | – |

## `ChoiceEdge`

```text
final record ChoiceEdge
```

Gerichtete Kante des Story-Flowchart-IR (`#4222`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | deterministische Topologie-ID (Index in `StoryGraph#edges()`) |
| `from` | `int` | ID des Quellknotens |
| `to` | `int` | ID des Zielknotens |
| `kind` | `ChoiceEdge.Kind` | Kantenart |
| `text` | `String` | Anzeigetext (Menüoption, `timeout(ms)`, `else` …) oder `null` |
| `guard` | `ConditionGuard` | Bedingung oder `null` (unbedingt) |
| `lineNumber` | `int` | 1-basierte Quellzeile oder `0` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChoiceEdge(int id, int from, int to, ChoiceEdge.Kind kind, String text, ConditionGuard guard, int lineNumber)` | Prüft die Komponenten. | `id`<br>`from`<br>`to`<br>`kind`<br>`text`<br>`guard`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long timeoutMillis()` | Liefert die Zeitüberschreitung einer `Kind#TIMEOUT`-Kante aus dem Text `timeout(ms)`. | – | Millisekunden | `IllegalStateException`: wenn die Kante keine Timeout-Kante ist |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `int from()` | – | – | – | – |
| `int to()` | – | – | – | – |
| `ChoiceEdge.Kind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `ConditionGuard guard()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `ChoiceEdge.Kind`

```text
static final enum ChoiceEdge.Kind
```

Kantenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | `jump <label>`. |
| `CALL` | `call <label>` (Rückkehr an die Aufrufstelle). |
| `CHOICE` | Menüoption. |
| `BRANCH` | Zweig eines `if`/`elif`/`else` oder `match`. |
| `TIMEOUT` | Zeitüberschreitung eines Menüs (`timeout(ms)`). |
| `EVENT` | Ereignis-Auslöser (`after`, `on_interact`, `on_collide` …). |
| `MERGE` | Rückführung eines Zweigs in den `MergeJoinNode`. |
| `FALLTHROUGH` | Durchfallen ans Folgelabel derselben Datei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ChoiceEdge.Kind[] values()` | – | – | – | – |
| `static ChoiceEdge.Kind valueOf(String name)` | – | `name` | – | – |

## `ClueNode`

```text
final record ClueNode
```

Knoten des Ermittlungsbretts (`#4230`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige ID |
| `title` | `String` | Anzeigetitel |
| `type` | `ClueType` | Art |
| `alibis` | `List<AlibiTag>` | mit dem Hinweis verknüpfte Alibis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClueNode(String id, String title, ClueType type, List<AlibiTag> alibis)` | Prüft die Komponenten. | `id`<br>`title`<br>`type`<br>`alibis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `ClueType type()` | – | – | – | – |
| `List<AlibiTag> alibis()` | – | – | – | – |

## `ClueType`

```text
final enum ClueType
```

Art eines Hinweises auf dem Ermittlungsbrett (`#4230`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVIDENCE` | Sachbeweis. |
| `TESTIMONY` | Zeugenaussage. |
| `DEDUCTION` | Aus anderen Hinweisen geschlossene Erkenntnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ClueType[] values()` | – | – | – | – |
| `static ClueType valueOf(String name)` | – | `name` | – | – |

## `CodexUnlockStateMachine`

```text
final class CodexUnlockStateMachine
```

Progressive Wissensverwaltung je Enzyklopädie-Eintrag und Save-Slot (`#4233`). Die Stufen sind geordnet (`LOCKED < STUB < FULL < TWIST_REVEALED`); ein Unlock-Event hebt einen Eintrag höchstens an. Wiederholtes oder verspätetes Auslösen eines niedrigeren Events ist damit wirkungslos. Ein Slot wird über `snapshot(int)` gespeichert und über `restore(int, Map)` geladen. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexUnlockStateMachine()` | Erzeugt eine Zustandsmaschine ohne freigeschaltete Einträge. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean unlock(int slot, String entryId, CodexUnlockStateMachine.Stage target)` | Verarbeitet ein Unlock-Event: hebt den Eintrag auf `target`, falls er darunter liegt. | `slot`: Save-Slot (`≥ 0`)<br>`entryId`: Eintrags-ID (nicht leer)<br>`target`: Stufe des Events | `true`, falls sich der Zustand geändert hat | `IllegalArgumentException`: bei negativem Slot oder leerer ID |
| `CodexUnlockStateMachine.Stage stage(int slot, String entryId)` | Liefert die Stufe eines Eintrags. | `slot`: Save-Slot (`≥ 0`)<br>`entryId`: Eintrags-ID | Stufe, `Stage#LOCKED` für unbekannte Einträge | – |
| `Map<String, String> snapshot(int slot)` | Liefert den speicherbaren Zustand eines Slots. | `slot`: Save-Slot (`≥ 0`) | unveränderliche, nach ID sortierte Abbildung Eintrags-ID → Stufenname | – |
| `void restore(int slot, Map<String, String> saved)` | Ersetzt den Zustand eines Slots durch einen gespeicherten Stand (Laden). | `slot`: Save-Slot (`≥ 0`)<br>`saved`: Ergebnis von `snapshot(int)` | – | `IllegalArgumentException`: bei unbekanntem Stufennamen oder leerer ID (Slot bleibt unverändert) |

## `CodexUnlockStateMachine.Stage`

```text
static final enum CodexUnlockStateMachine.Stage
```

Wissensstufe eines Eintrags in aufsteigender Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCKED` | Unbekannt. |
| `STUB` | Nur angerissen. |
| `FULL` | Vollständiger Artikel. |
| `TWIST_REVEALED` | Inklusive Wendung der Geschichte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CodexUnlockStateMachine.Stage[] values()` | – | – | – | – |
| `static CodexUnlockStateMachine.Stage valueOf(String name)` | – | `name` | – | – |

## `ConditionGuard`

```text
final record ConditionGuard
```

Bedingung einer `ChoiceEdge` im Story-Flowchart-IR (`#4222`): Originaltext plus Ausdrucksbaum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Bedingungstext wie im Skript (getrimmt) |
| `ast` | `GuardExpr` | zerlegter Ausdrucksbaum |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConditionGuard(String source, GuardExpr ast)` | Prüft die Komponenten. | `source`<br>`ast` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConditionGuard parse(String source)` | Zerlegt einen vJava-Bedingungstext. Nicht unterstützte Syntax wird verlustfrei als `GuardExpr.Raw` erhalten. | `source`: Bedingungstext (nicht `null`) | Bedingung mit Ausdrucksbaum | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `GuardExpr ast()` | – | – | – | – |

## `ContradictionEdge`

```text
final record ContradictionEdge
```

Ungerichteter Widerspruch zwischen zwei Hinweisen (`#4230`). Die Enden werden sortiert abgelegt, damit `a-b` und `b-a` gleich sind.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `first` | `String` | lexikografisch kleinere Hinweis-ID |
| `second` | `String` | größere Hinweis-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContradictionEdge(String first, String second)` | Prüft und sortiert die Enden. | `first`<br>`second` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String first()` | – | – | – | – |
| `String second()` | – | – | – | – |

## `CountdownBinding`

```text
final class CountdownBinding
```

Entkoppeltes State-Binding zwischen `TimedChoiceScheduler` und UI-Renderer (`#4242`). Der Renderer registriert einen `Renderer`; nach jedem Scheduler-Tick ruft der Host `publish()` auf. Phasen: `CALM` über `WARNING_RATIO`, `WARNING` über `CRITICAL_RATIO`, darunter `CRITICAL`; `EXPIRED` genau dann, wenn der Scheduler per Timeout aufgelöst hat.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WARNING_RATIO` | `double` | `0.5` | Ab diesem Restanteil gilt `WARNING`. |
| `CRITICAL_RATIO` | `double` | `0.25` | Ab diesem Restanteil gilt `CRITICAL` (wie die Warnfarbe in `ChoiceMenuScreen`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CountdownBinding(TimedChoiceScheduler scheduler)` | Erzeugt das Binding. | `scheduler`: Timer-Scheduler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bind(CountdownBinding.Renderer renderer)` | Registriert einen Renderer. | `renderer`: Renderer | – | – |
| `void open(TimedChoice choice, String defaultId)` | Öffnet die Auswahl im Scheduler und veröffentlicht den Anfangszustand. | `choice`: zeitbegrenzte Auswahl<br>`defaultId`: Standardauswahl bei Ablauf | – | – |
| `Optional<CountdownState> publish()` | Veröffentlicht den aktuellen Zustand, falls er sich geändert hat. | – | aktueller Zustand; leer ohne laufenden oder abgelaufenen Countdown | – |

## `CountdownBinding.Renderer`

```text
static interface CountdownBinding.Renderer
```

Empfängerseite des Protokolls.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(CountdownState state)` | Neuer Countdown-Zustand. | `state`: Zustand | – | – |
| `void dismiss()` | Countdown ohne Ablauf beendet (Spielerauswahl oder Abbruch). | – | – | – |

## `CountdownState`

```text
final record CountdownState
```

Zustand des Zeitdruck-Countdowns, wie ihn der UI-Renderer erhält (`#4242`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `remainingRatio` | `double` | verbleibender Zeitanteil in `[0, 1]` |
| `urgencyPhase` | `CountdownState.UrgencyPhase` | Dringlichkeitsphase |
| `defaultChoiceId` | `String` | Auswahl, die beim Ablauf gilt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CountdownState(double remainingRatio, CountdownState.UrgencyPhase urgencyPhase, String defaultChoiceId)` | Prüft die Komponenten. | `remainingRatio`<br>`urgencyPhase`<br>`defaultChoiceId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double remainingRatio()` | – | – | – | – |
| `CountdownState.UrgencyPhase urgencyPhase()` | – | – | – | – |
| `String defaultChoiceId()` | – | – | – | – |

## `CountdownState.UrgencyPhase`

```text
static final enum CountdownState.UrgencyPhase
```

Dringlichkeitsphase.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CALM` | Viel Zeit. |
| `WARNING` | Zeit wird knapp. |
| `CRITICAL` | Letzter Augenblick. |
| `EXPIRED` | Abgelaufen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CountdownState.UrgencyPhase[] values()` | – | – | – | – |
| `static CountdownState.UrgencyPhase valueOf(String name)` | – | `name` | – | – |

## `CrossExaminationController`

```text
final class CrossExaminationController
```

Kreuzverhör-Zustandsmaschine (`#4245`) über eine Aussagenfolge mit Loop-Wrap. Ein Widerspruch gilt, wenn `EvidenceBoard#contradicts(String, String)` für den Hinweis der aktuellen Aussage und den vorgelegten Beweis `true` liefert. Nach dem Nachhaken führt `Action#NEXT_STATEMENT` zur folgenden Aussage.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrossExaminationController(EvidenceBoard board, List<CrossExaminationController.Statement> statements)` | Erzeugt ein Verhör. | `board`: Ermittlungsbrett; alle Aussage-Hinweise müssen existieren<br>`statements`: nicht leere Aussagenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CrossExaminationController.Statement next()` | Geht zur nächsten Aussage; hinter der letzten beginnt die Schleife von vorn. | – | neue Aussage | – |
| `String press()` | Hakt bei der aktuellen Aussage nach. | – | Antwort | – |
| `boolean present(String evidenceId)` | Legt einen Beweis zur aktuellen Aussage vor. | `evidenceId`: Hinweis-ID des Beweises | `true`, wenn er der Aussage widerspricht | – |
| `CrossExaminationController.State apply(CrossExaminationController.Action action, String evidenceId)` | Führt eine Aktion aus. | `action`: Aktion<br>`evidenceId`: Beweis, nur für `Action#PRESENT_EVIDENCE` | Zustand danach | – |
| `CrossExaminationController.Statement current()` | Liefert die aktuelle Aussage. | – | Aussage | – |
| `CrossExaminationController.State state()` | Liefert den Zustand. | – | Zustand | – |
| `int index()` | Liefert den Index der aktuellen Aussage. | – | Index ab 0 | – |
| `int loops()` | Liefert die Anzahl vollständiger Durchläufe. | – | Schleifenzähler | – |
| `int failedAttempts()` | Liefert die Zahl falscher Beweise. | – | Fehlversuche | – |

## `CrossExaminationController.Action`

```text
static final enum CrossExaminationController.Action
```

Spieleraktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEXT_STATEMENT` | Nächste Aussage. |
| `PRESS_STATEMENT` | Zur Aussage nachhaken. |
| `PRESENT_EVIDENCE` | Beweis vorlegen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CrossExaminationController.Action[] values()` | – | – | – | – |
| `static CrossExaminationController.Action valueOf(String name)` | – | `name` | – | – |

## `CrossExaminationController.State`

```text
static final enum CrossExaminationController.State
```

Zustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TESTIMONY` | Aussage wird vorgetragen. |
| `PRESSING` | Nachfrage läuft. |
| `SOLVED` | Widerspruch aufgedeckt (Endzustand). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CrossExaminationController.State[] values()` | – | – | – | – |
| `static CrossExaminationController.State valueOf(String name)` | – | `name` | – | – |

## `CrossExaminationController.Statement`

```text
static final record CrossExaminationController.Statement
```

Aussage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clueId` | `String` | Hinweis der Aussage auf dem Ermittlungsbrett |
| `text` | `String` | Aussagetext |
| `pressResponse` | `String` | Antwort beim Nachhaken |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Statement(String clueId, String text, String pressResponse)` | Prüft die Komponenten. | `clueId`<br>`text`<br>`pressResponse` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String clueId()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String pressResponse()` | – | – | – | – |

## `DeductionRule`

```text
final record DeductionRule
```

N-zu-1-Schlussregel (`#4230`, `#4231`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige ID |
| `inputs` | `Set<String>` | benötigte Hinweis-IDs (mindestens zwei) |
| `output` | `String` | ID der erschlossenen Erkenntnis |
| `storyFlag` | `String` | beim Erfolg gesetztes Story-Flag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeductionRule(String id, Set<String> inputs, String output, String storyFlag)` | Prüft die Komponenten. | `id`<br>`inputs`<br>`output`<br>`storyFlag` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Set<String> inputs()` | – | – | – | – |
| `String output()` | – | – | – | – |
| `String storyFlag()` | – | – | – | – |

## `DeductionSynthesizer`

```text
final class DeductionSynthesizer
```

Typisierter N-zu-1-Beweis-Synthesizer (`#4231`): prüft Kombinationen gegen die Regeln eines `EvidenceBoard`. Nur ein Erfolg schaltet eine Erkenntnis frei und setzt ein Story-Flag; jeder Fehlversuch wird lediglich protokolliert. Das Flag wird über einen Callback gesetzt, da `narrative` nicht von `state` abhängt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeductionSynthesizer(EvidenceBoard board, Consumer<String> storyFlagSetter)` | Erzeugt den Synthesizer. | `board`: Ermittlungsbrett<br>`storyFlagSetter`: setzt ein Story-Flag auf wahr | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void discover(String clueId)` | Markiert einen Hinweis als gefunden. | `clueId`: Hinweis-ID | – | `IllegalArgumentException`: bei unbekannter ID |
| `Set<String> discovered()` | Liefert die gefundenen und erschlossenen Hinweise. | – | Kopie der IDs | – |
| `List<DeductionSynthesizer.FailedAttempt> failedAttempts()` | Liefert das Protokoll der Fehlversuche. | – | Kopie, ältester zuerst | – |
| `DeductionSynthesizer.Result combine(Collection<String> clueIds)` | Versucht, aus den gewählten Hinweisen eine Erkenntnis zu gewinnen. | `clueIds`: gewählte Hinweis-IDs (Reihenfolge und Duplikate sind unerheblich) | Ergebnis | – |

## `DeductionSynthesizer.FailedAttempt`

```text
static final record DeductionSynthesizer.FailedAttempt
```

Protokollierter Fehlversuch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clueIds` | `List<String>` | gewählte Hinweise |
| `code` | `HintCode` | Hint-Code |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FailedAttempt(List<String> clueIds, HintCode code)` | – | `clueIds`<br>`code` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> clueIds()` | – | – | – | – |
| `HintCode code()` | – | – | – | – |

## `DeductionSynthesizer.Result`

```text
static final record DeductionSynthesizer.Result
```

Ergebnis eines Versuchs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `HintCode` | Hint-Code |
| `conclusion` | `Optional<ClueNode>` | Erkenntnis, nur bei `HintCode#SUCCESS` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(HintCode code, Optional<ClueNode> conclusion)` | – | `code`<br>`conclusion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `HintCode code()` | – | – | – | – |
| `Optional<ClueNode> conclusion()` | – | – | – | – |

## `EvidenceBoard`

```text
final class EvidenceBoard
```

Graphmodell der Ermittlung (`#4230`): Hinweise, Widersprüche und Schlussregeln. Die Regeln bilden stets einen DAG; eine Regel, die einen Zyklus schlösse, wird abgewiesen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EvidenceBoard()` | Erzeugt ein leeres Brett. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addClue(ClueNode clue)` | Fügt einen Hinweis hinzu. | `clue`: Hinweis | – | `IllegalArgumentException`: bei doppelter ID |
| `boolean addContradiction(String first, String second)` | Fügt einen Widerspruch zwischen zwei vorhandenen Hinweisen hinzu. | `first`: Hinweis-ID<br>`second`: Hinweis-ID | `false`, wenn der Widerspruch schon bestand | – |
| `void addRule(DeductionRule rule)` | Fügt eine Schlussregel hinzu. | `rule`: Regel; alle Hinweise müssen existieren, die Ausgabe vom Typ `ClueType#DEDUCTION` sein | – | `IllegalArgumentException`: bei unbekannten Hinweisen, doppelter ID oder Eingabemenge<br>`IllegalStateException`: wenn die Regel einen Zyklus schlösse |
| `List<String> deductionOrder()` | Liefert alle Hinweise so sortiert, dass jede Eingabe vor ihrer Erkenntnis steht (Kahn-Algorithmus). | – | topologische Ordnung der Hinweis-IDs | `IllegalStateException`: bei einem Zyklus |
| `ClueNode clue(String id)` | Liefert einen Hinweis. | `id`: Hinweis-ID | Hinweis | `IllegalArgumentException`: bei unbekannter ID |
| `boolean hasClue(String id)` | Prüft, ob ein Hinweis existiert. | `id`: Hinweis-ID | `true`, wenn vorhanden | – |
| `Collection<ClueNode> clues()` | Liefert alle Hinweise in Einfügereihenfolge. | – | Kopie der Hinweise | – |
| `List<ContradictionEdge> contradictions()` | Liefert alle Widersprüche. | – | Kopie der Widersprüche | – |
| `boolean contradicts(String first, String second)` | Prüft, ob zwei Hinweise sich widersprechen: per Kante oder über unvereinbare Alibis. | `first`: Hinweis-ID<br>`second`: Hinweis-ID | `true` bei Widerspruch | – |
| `List<DeductionRule> rules()` | Liefert alle Regeln in Einfügereihenfolge. | – | Kopie der Regeln | – |

## `FactionReputationGraph`

```text
final class FactionReputationGraph implements RelationshipGraph.ChangeListener
```

Fraktions-Reputations-Graph (`#4248`): überträgt die tatsächlich angewandten Beziehungsdeltas einzelner Charaktere gewichtet auf Fraktionswerte. Ein Delta `from → to` eines Mitglieds ändert die Haltung seiner Fraktion gegenüber `to` um `delta · Mitgliedsfaktor`. Von dort läuft es in Breitensuche über Fraktionskanten weiter; je Sprung gilt `Wert · Kantengewicht · Dämpfung`. Jede Fraktion wird je Delta höchstens einmal erreicht (kürzester Weg, bei Gleichstand die alphabetisch erste Vorgängerfraktion), Zyklen sind daher unkritisch. Alle Faktoren sind Millionstel (`PPM` = 1,0) und werden in Ganzzahlarithmetik mit Abschneiden Richtung 0 je Multiplikation angewandt. Fraktionswerte sind Festkomma-Einheiten wie im `RelationshipGraph` und unbegrenzt. Rollbacks des Graphen werden bitgenau nachvollzogen. Nicht threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PPM` | `long` | `1000000` | Faktor 1,0 in Millionsteln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FactionReputationGraph(RelationshipGraph graph, long dampingPpm)` | Erzeugt den Graphen und meldet ihn am Beziehungsgraphen an. | `graph`: Quelle der Deltas<br>`dampingPpm`: Dämpfung je Fraktionssprung in Millionsteln (`0..PPM`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addMember(String faction, CharacterId character, long factorPpm)` | Ordnet einen Charakter einer Fraktion zu (Fraktionsführer erhalten einen höheren Faktor). | `faction`: Fraktion<br>`character`: Mitglied<br>`factorPpm`: Übertragungsfaktor in Millionsteln | – | – |
| `void link(String from, String to, long weightPpm)` | Verknüpft zwei Fraktionen gerichtet; negative Gewichte modellieren Rivalen. | `from`: Quellfraktion<br>`to`: Zielfraktion<br>`weightPpm`: Gewicht in Millionsteln | – | – |
| `long value(String faction, CharacterId toward, RelationAxis axis)` | Liefert die Reputation in Festkomma-Einheiten. | `faction`: Fraktion<br>`toward`: Charakter, dem die Haltung gilt<br>`axis`: Achse | Wert (0, wenn unbekannt) | – |
| `void onApplied(RelationshipGraph.Batch batch)` | – | `batch` | – | – |
| `void onRolledBack(long tick)` | – | `tick` | – | – |

## `GuardExpr`

```text
sealed interface GuardExpr
```

Unveränderlicher Ausdrucksbaum einer Kantenbedingung im Story-Flowchart-IR (`#4222`). Der Baum wird aus dem vJava-Bedingungstext (`if`, `menu`-Optionen mit `if`, `match`) erzeugt. Literale behalten ihren Quelltext, damit die Serialisierung bitgenau bleibt (keine Gleitkomma-Umwandlung). Nicht unterstützte Syntax (z. B. Ternär-Operator) wird verlustfrei als `Raw` erhalten; der Parser ist `ConditionGuard#parse(String)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String print(GuardExpr expr)` | Gibt den Ausdruck kanonisch (voll geklammert) aus. | `expr`: Ausdruck | kanonischer Text | – |

## `GuardExpr.Binary`

```text
static final record GuardExpr.Binary implements GuardExpr
```

Zweistelliger Operator; `and`/`or` werden auf `&&`/`||` normalisiert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `op` | `String` | Operator |
| `left` | `GuardExpr` | linker Operand |
| `right` | `GuardExpr` | rechter Operand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binary(String op, GuardExpr left, GuardExpr right)` | Prüft die Komponenten. | `op`<br>`left`<br>`right` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String op()` | – | – | – | – |
| `GuardExpr left()` | – | – | – | – |
| `GuardExpr right()` | – | – | – | – |

## `GuardExpr.Call`

```text
static final record GuardExpr.Call implements GuardExpr
```

Funktionsaufruf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `callee` | `GuardExpr` | aufgerufener Ausdruck |
| `args` | `List<GuardExpr>` | Argumente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Call(GuardExpr callee, List<GuardExpr> args)` | Prüft die Komponenten und kopiert die Argumentliste. | `callee`<br>`args` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GuardExpr callee()` | – | – | – | – |
| `List<GuardExpr> args()` | – | – | – | – |

## `GuardExpr.Index`

```text
static final record GuardExpr.Index implements GuardExpr
```

Indexzugriff `target[index]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `GuardExpr` | Zielausdruck |
| `index` | `GuardExpr` | Indexausdruck |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Index(GuardExpr target, GuardExpr index)` | Prüft die Komponenten. | `target`<br>`index` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GuardExpr target()` | – | – | – | – |
| `GuardExpr index()` | – | – | – | – |

## `GuardExpr.Literal`

```text
static final record GuardExpr.Literal implements GuardExpr
```

Literal mit unverändertem Quelltext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GuardExpr.LiteralKind` | Literal-Art |
| `text` | `String` | Quelltext (bei Zeichenketten ohne Anführungszeichen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Literal(GuardExpr.LiteralKind kind, String text)` | Prüft die Komponenten. | `kind`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GuardExpr.LiteralKind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `GuardExpr.LiteralKind`

```text
static final enum GuardExpr.LiteralKind
```

Art eines Literals.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NUMBER` | Ganz- oder Gleitkommazahl im Quelltext. |
| `STRING` | Zeichenkette (Inhalt ohne Anführungszeichen, Escapes unverändert). |
| `BOOLEAN` | `true`/`false` bzw. `True`/`False`. |
| `NULL` | `null`/`None`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GuardExpr.LiteralKind[] values()` | – | – | – | – |
| `static GuardExpr.LiteralKind valueOf(String name)` | – | `name` | – | – |

## `GuardExpr.Member`

```text
static final record GuardExpr.Member implements GuardExpr
```

Feldzugriff `target.name`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `GuardExpr` | Zielausdruck |
| `name` | `String` | Feldname |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Member(GuardExpr target, String name)` | Prüft die Komponenten. | `target`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GuardExpr target()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `GuardExpr.Raw`

```text
static final record GuardExpr.Raw implements GuardExpr
```

Nicht strukturiert zerlegbarer Ausdruck, verlustfrei als Quelltext erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Raw(String source)` | Prüft die Komponenten. | `source` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |

## `GuardExpr.Ref`

```text
static final record GuardExpr.Ref implements GuardExpr
```

Referenz auf eine Story-Variable bzw. ein Flag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Bezeichner |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ref(String name)` | Prüft die Komponenten. | `name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |

## `GuardExpr.Unary`

```text
static final record GuardExpr.Unary implements GuardExpr
```

Einstelliger Operator (`not`, `!`, `-`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `op` | `String` | normalisierter Operator (`!` oder `-`) |
| `operand` | `GuardExpr` | Operand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unary(String op, GuardExpr operand)` | Prüft die Komponenten. | `op`<br>`operand` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String op()` | – | – | – | – |
| `GuardExpr operand()` | – | – | – | – |

## `HintCode`

```text
final enum HintCode
```

Definiertes Ergebnis eines Kombinationsversuchs (`#4231`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | Neue Erkenntnis gewonnen. |
| `TOO_FEW` | Weniger als zwei verschiedene Hinweise. |
| `UNKNOWN_CLUE` | Mindestens eine ID ist unbekannt. |
| `NOT_DISCOVERED` | Mindestens ein Hinweis wurde noch nicht gefunden. |
| `INCOMPLETE` | Richtige Richtung, aber es fehlt noch mindestens ein Hinweis. |
| `SURPLUS` | Die Auswahl enthält eine gültige Kombination plus Überflüssiges. |
| `NO_MATCH` | Keine Regel passt. |
| `ALREADY_DEDUCED` | Die Erkenntnis ist bereits bekannt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HintCode[] values()` | – | – | – | – |
| `static HintCode valueOf(String name)` | – | `name` | – | – |

## `InterruptPriorityArbiter`

```text
final class InterruptPriorityArbiter
```

Konfliktlöser für überlappende Dialog-Streams (`#4243`): `CRITICAL_STORY > TIMED_INTERRUPT > AMBIENT_BARK`. Höchstens ein Stream ist `ACTIVE`. Kommt ein höher priorisierter, wird je nach `Strategy` der Priorität des Verdrängten dieser abgebrochen, pausiert oder geduckt (spielt leiser weiter). Gleich oder niedriger priorisierte Anfragen werden eingereiht; Ambient-Barks verfallen stattdessen. Endet der aktive Stream, übernimmt der höchstpriorisierte wartende, bei Gleichstand der älteste. Alle Entscheidungen hängen nur von der Aufruffolge ab (deterministisch). Nicht threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DUCK_GAIN` | `float` | `0.25` | Lautstärkefaktor geduckter Streams. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InterruptPriorityArbiter()` | Erzeugt den Arbiter: Barks werden abgebrochen, Einwürfe pausiert. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setStrategy(InterruptPriorityArbiter.Priority preempted, InterruptPriorityArbiter.Strategy strategy)` | Legt fest, wie verdrängte Streams einer Priorität behandelt werden. | `preempted`: Priorität des verdrängten Streams<br>`strategy`: Behandlung | – | – |
| `List<InterruptPriorityArbiter.Transition> request(String streamId, InterruptPriorityArbiter.Priority priority)` | Meldet einen neuen Stream an. | `streamId`: eindeutige Kennung<br>`priority`: Priorität | Zustandswechsel in Ausführungsreihenfolge | `IllegalArgumentException`: wenn die Kennung bereits läuft |
| `List<InterruptPriorityArbiter.Transition> finish(String streamId)` | Beendet einen Stream und befördert gegebenenfalls den nächsten. | `streamId`: Kennung | Zustandswechsel; leer bei unbekannter Kennung | – |
| `Optional<String> active()` | Liefert den Vordergrund-Stream. | – | Kennung oder leer | – |
| `Optional<InterruptPriorityArbiter.State> state(String streamId)` | Liefert den Zustand eines laufenden oder wartenden Streams. | `streamId`: Kennung | Zustand oder leer, wenn beendet bzw. unbekannt | – |

## `InterruptPriorityArbiter.Priority`

```text
static final enum InterruptPriorityArbiter.Priority
```

Priorität, aufsteigend deklariert.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMBIENT_BARK` | Beiläufiges Gerede. |
| `TIMED_INTERRUPT` | Zeitgebundener Einwurf. |
| `CRITICAL_STORY` | Handlungskritischer Dialog. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InterruptPriorityArbiter.Priority[] values()` | – | – | – | – |
| `static InterruptPriorityArbiter.Priority valueOf(String name)` | – | `name` | – | – |

## `InterruptPriorityArbiter.State`

```text
static final enum InterruptPriorityArbiter.State
```

Zustand eines Streams.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Spielt im Vordergrund. |
| `DUCKED` | Spielt leiser. |
| `PAUSED` | Angehalten. |
| `QUEUED` | Wartet auf den ersten Start. |
| `ABORTED` | Abgebrochen. |
| `DROPPED` | Verworfen, ohne je zu starten. |
| `FINISHED` | Regulär beendet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InterruptPriorityArbiter.State[] values()` | – | – | – | – |
| `static InterruptPriorityArbiter.State valueOf(String name)` | – | `name` | – | – |

## `InterruptPriorityArbiter.Strategy`

```text
static final enum InterruptPriorityArbiter.Strategy
```

Behandlung eines verdrängten Streams.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ABORT` | Abbrechen. |
| `PAUSE` | Anhalten und später fortsetzen. |
| `DUCK` | Mit `InterruptPriorityArbiter#DUCK_GAIN` weiterspielen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InterruptPriorityArbiter.Strategy[] values()` | – | – | – | – |
| `static InterruptPriorityArbiter.Strategy valueOf(String name)` | – | `name` | – | – |

## `InterruptPriorityArbiter.Transition`

```text
static final record InterruptPriorityArbiter.Transition
```

Zustandswechsel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `streamId` | `String` | Stream |
| `state` | `InterruptPriorityArbiter.State` | neuer Zustand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transition(String streamId, InterruptPriorityArbiter.State state)` | – | `streamId`<br>`state` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String streamId()` | – | – | – | – |
| `InterruptPriorityArbiter.State state()` | – | – | – | – |

## `MergeJoinNode`

```text
final record MergeJoinNode implements StoryNode
```

Zusammenführungsknoten des Story-Flowchart-IR (`#4222`): Punkt hinter einem `menu`, `if` oder `match`, an dem die durchfallenden Zweige wieder zusammenlaufen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | deterministische Topologie-ID |
| `key` | `String` | stabiler Schlüssel |
| `ownerLabel` | `String` | Label, in dem die Verzweigung steht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MergeJoinNode(int id, String key, String ownerLabel)` | Prüft die Komponenten. | `id`<br>`key`<br>`ownerLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String key()` | – | – | – | – |
| `String ownerLabel()` | – | – | – | – |

## `NarrativeHotReloadReconciler`

```text
final class NarrativeHotReloadReconciler
```

Diff-basierter State-Reconciler für Live-Änderungen an `.vjava`-Skripten (`#4246`). Ergänzt `ScriptSession#hotSwapProject`: Die Anweisungen des aktuellen Knotens (Label) werden per längster gemeinsamer Teilfolge (ohne Zeilennummern) zugeordnet, geänderte Zeilen über ihre Lage zwischen den Treffern. So werden Aufrufstapel, verschachtelte Menü-/`if`-Rümpfe und der Anweisungsindex auf den neuen Stand umgeschrieben. Der `RelationshipGraph` wird nicht aus Skripten abgeleitet und bleibt daher unangetastet. Wird der umschließende Block selbst gelöscht, fällt die Position auf den Elternblock zurück.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeHotReloadReconciler.Result reconcile(ScriptSession session, VJavaAst.ProjectAst updated)` | Spielt ein neues Projekt in die laufende Sitzung ein und erhält die Position. | `session`: laufende Sitzung<br>`updated`: neues Projekt | Ergebnis | – |

## `NarrativeHotReloadReconciler.Result`

```text
static final record NarrativeHotReloadReconciler.Result
```

Ergebnis eines Reloads.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeKey` | `String` | Knoten-ID (`StoryFlowchartExtractor#labelKey`) danach, `null` ohne Label |
| `statementIndex` | `int` | Anweisungsindex im innersten Block danach |
| `swap` | `ScriptRuntime.HotSwapResult` | Zusammenfassung des Hot-Swaps |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String nodeKey, int statementIndex, ScriptRuntime.HotSwapResult swap)` | – | `nodeKey`<br>`statementIndex`<br>`swap` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String nodeKey()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |
| `ScriptRuntime.HotSwapResult swap()` | – | – | – | – |

## `RelationAxis`

```text
final enum RelationAxis
```

Getrennte Achsen einer gerichteten Beziehung im `RelationshipGraph` (`#4223`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AFFECTION` | Zuneigung. |
| `TRUST` | Vertrauen. |
| `RIVALRY` | Rivalität. |
| `FEAR` | Furcht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelationAxis[] values()` | – | – | – | – |
| `static RelationAxis valueOf(String name)` | – | `name` | – | – |

## `RelationDelta`

```text
final record RelationDelta
```

Änderung einer Beziehungsachse in Festkomma-Einheiten (`#4223`). Ein Punkt entspricht `RelationshipGraph#UNITS_PER_POINT` Einheiten; Werte werden als `long` addiert, daher entsteht beim Vor- und Zurückspulen kein Rundungs- oder Drift-Fehler.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `CharacterId` | Quellcharakter (wer empfindet) |
| `to` | `CharacterId` | Zielcharakter (für wen) |
| `axis` | `RelationAxis` | Achse |
| `amount` | `long` | Änderung in Festkomma-Einheiten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelationDelta(CharacterId from, CharacterId to, RelationAxis axis, long amount)` | Prüft die Komponenten. | `from`<br>`to`<br>`axis`<br>`amount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelationDelta ofPoints(CharacterId from, CharacterId to, RelationAxis axis, double points)` | Erzeugt eine Änderung aus Punkten; die Quantisierung auf Festkomma-Einheiten erfolgt einmalig und deterministisch (`Math#round(double)`). | `from`: Quellcharakter<br>`to`: Zielcharakter<br>`axis`: Achse<br>`points`: Änderung in Punkten | Änderung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CharacterId from()` | – | – | – | – |
| `CharacterId to()` | – | – | – | – |
| `RelationAxis axis()` | – | – | – | – |
| `long amount()` | – | – | – | – |

## `RelationshipGraph`

```text
final class RelationshipGraph
```

Gewichteter, gerichteter Property-Graph über `CharacterId`-Paare mit getrennten Achsen (`RelationAxis`) und atomarem Delta-Log (`#4223`). Werte sind Festkomma-`long`s (`UNITS_PER_POINT` Einheiten pro Punkt) und werden auf `[minUnits, maxUnits]` begrenzt. Jede `apply(long, List)`-Transaktion wird vollständig validiert, bevor sie wirkt, und mit den tatsächlich angewandten (ggf. begrenzten) Deltas protokolliert. Ein Rollback subtrahiert genau diese ganzzahligen Deltas in umgekehrter Reihenfolge und stellt damit jeden früheren Zustand bitgenau wieder her — ohne Rundung und ohne Drift.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `UNITS_PER_POINT` | `long` | `1000000` | Festkomma-Einheiten pro Beziehungspunkt. |
| `DEFAULT_MIN_UNITS` | `long` | `-100000000` | Standard-Untergrenze (`-100` Punkte). |
| `DEFAULT_MAX_UNITS` | `long` | `100000000` | Standard-Obergrenze (`+100` Punkte). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelationshipGraph()` | Erzeugt einen leeren Graphen mit den Standardgrenzen ±100 Punkte. | – | – |
| `RelationshipGraph(long minUnits, long maxUnits)` | Erzeugt einen leeren Graphen mit eigenen Grenzen. | `minUnits`: Untergrenze in Festkomma-Einheiten (≤ 0)<br>`maxUnits`: Obergrenze in Festkomma-Einheiten (≥ 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addChangeListener(RelationshipGraph.ChangeListener listener)` | Registriert einen Beobachter. | `listener`: Beobachter | – | – |
| `RelationshipGraph.Batch apply(long tick, List<RelationDelta> deltas)` | Wendet eine Transaktion atomar an: entweder alle Deltas oder keines. | `tick`: Simulations-Tick (monoton nicht fallend)<br>`deltas`: Deltas in Anwendungsreihenfolge | protokollierter Batch mit den tatsächlich angewandten Deltas | `IllegalArgumentException`: bei rückläufigem Tick oder ungültigen Deltas (Zustand unverändert) |
| `void markSaveTick(long tick)` | Markiert den aktuellen Zustand als Spielstand-Tick. | `tick`: Save-Tick (≥ Tick des letzten Batches) | – | – |
| `int rollbackTo(long tick)` | Setzt den Graphen auf den Zustand am Ende von `tick` zurück (alle Batches mit größerem Tick werden exakt invertiert und aus dem Log entfernt; spätere Save-Ticks verfallen). | `tick`: Ziel-Tick | Anzahl rückgängig gemachter Batches | – |
| `int rollbackToSave(long saveTick)` | Setzt auf einen markierten Spielstand-Tick zurück. | `saveTick`: zuvor mit `markSaveTick(long)` markierter Tick | Anzahl rückgängig gemachter Batches | `IllegalArgumentException`: wenn der Tick kein Save-Tick ist |
| `long value(CharacterId from, CharacterId to, RelationAxis axis)` | Liefert einen Achsenwert in Festkomma-Einheiten (0 für unbekannte Kanten). | `from`: Quellcharakter<br>`to`: Zielcharakter<br>`axis`: Achse | Wert | – |
| `double points(CharacterId from, CharacterId to, RelationAxis axis)` | Liefert einen Achsenwert in Punkten. | `from`: Quellcharakter<br>`to`: Zielcharakter<br>`axis`: Achse | Wert in Punkten | – |
| `Map<CharacterId, RelationshipGraph.Weights> outgoing(CharacterId from)` | Liefert alle ausgehenden Kanten eines Charakters. | `from`: Quellcharakter | Zielcharakter → Gewichte (sortiert) | – |
| `RelationshipGraph.Snapshot snapshot()` | Liefert den aktuellen Zustand. | – | Schnappschuss | – |
| `List<RelationshipGraph.Batch> log()` | Liefert das Delta-Log. | – | unveränderliche Batch-Liste | – |
| `List<Long> saveTicks()` | Liefert die markierten Save-Ticks. | – | aufsteigend sortierte Save-Ticks | – |
| `long currentTick()` | Liefert den aktuellen Tick. | – | Tick oder `Long#MIN_VALUE` vor der ersten Transaktion | – |

## `RelationshipGraph.Batch`

```text
static final record RelationshipGraph.Batch
```

Protokollierte, atomar angewandte Transaktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Simulations-Tick |
| `applied` | `List<RelationDelta>` | tatsächlich angewandte Deltas (nach Begrenzung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Batch(long tick, List<RelationDelta> applied)` | Kopiert die Deltaliste. | `tick`<br>`applied` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `List<RelationDelta> applied()` | – | – | – | – |

## `RelationshipGraph.ChangeListener`

```text
static interface RelationshipGraph.ChangeListener
```

Beobachter von Zustandsänderungen (`#4241`, `#4248`); Aufruf nach der Änderung in Registrierungsreihenfolge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onApplied(RelationshipGraph.Batch batch)` | Eine Transaktion wurde angewandt. | `batch`: protokollierter Batch | – | – |
| `void onRolledBack(long tick)` | Mindestens ein Batch wurde zurückgenommen. | `tick`: Ziel-Tick des Rollbacks | – | – |

## `RelationshipGraph.Edge`

```text
static final record RelationshipGraph.Edge implements Comparable<RelationshipGraph.Edge>
```

Gerichtetes Charakterpaar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `CharacterId` | Quellcharakter |
| `to` | `CharacterId` | Zielcharakter |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(CharacterId from, CharacterId to)` | Prüft die Komponenten. | `from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(RelationshipGraph.Edge o)` | – | `o` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CharacterId from()` | – | – | – | – |
| `CharacterId to()` | – | – | – | – |

## `RelationshipGraph.Snapshot`

```text
static final record RelationshipGraph.Snapshot
```

Unveränderlicher Zustand (nur Kanten mit mindestens einem Wert ungleich 0, sortiert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Tick des letzten angewandten Batches bzw. Save-Ticks |
| `weights` | `Map<RelationshipGraph.Edge, RelationshipGraph.Weights>` | Kantengewichte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(long tick, Map<RelationshipGraph.Edge, RelationshipGraph.Weights> weights)` | Kopiert die Gewichte. | `tick`<br>`weights` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `Map<RelationshipGraph.Edge, RelationshipGraph.Weights> weights()` | – | – | – | – |

## `RelationshipGraph.Weights`

```text
static final record RelationshipGraph.Weights
```

Unveränderliche Achsenwerte einer Kante in Festkomma-Einheiten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `affection` | `long` | Zuneigung |
| `trust` | `long` | Vertrauen |
| `rivalry` | `long` | Rivalität |
| `fear` | `long` | Furcht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Weights(long affection, long trust, long rivalry, long fear)` | – | `affection`<br>`trust`<br>`rivalry`<br>`fear` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long get(RelationAxis axis)` | Liefert den Wert einer Achse. | `axis`: Achse | Wert in Festkomma-Einheiten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long affection()` | – | – | – | – |
| `long trust()` | – | – | – | – |
| `long rivalry()` | – | – | – | – |
| `long fear()` | – | – | – | – |

## `RelationshipThresholdBus`

```text
final class RelationshipThresholdBus implements RelationshipGraph.ChangeListener
```

Schwellenwert-Trigger-Bus über dem `RelationshipGraph` (`#4241`). Ein mit `onThresholdCrossed` registrierter Rückruf feuert beim Überschreiten genau einmal und wird erst wieder scharf, wenn der Wert die Rückfallschwelle (`value` ∓ `hysteresis`) echt verlassen hat. Ist die Bedingung schon bei der Registrierung erfüllt, gilt das nicht als Überschreiten. Ein Rollback des Graphen stellt den Scharf-Zustand des Ziel-Ticks wieder her, ohne zu feuern. Bewertet wird der Stand nach jeder Transaktion. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelationshipThresholdBus(RelationshipGraph graph)` | Erzeugt den Bus und meldet ihn am Graphen an. | `graph`: beobachteter Graph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onThresholdCrossed(CharacterId charA, CharacterId charB, RelationAxis axis, RelationshipThresholdBus.Op op, double value, double hysteresis, Consumer<RelationshipThresholdBus.Crossing> action)` | Registriert eine Schwelle. | `charA`: Quellcharakter<br>`charB`: Zielcharakter<br>`axis`: Achse<br>`op`: Operator<br>`value`: Schwelle in Punkten<br>`hysteresis`: Abstand der Rückfallschwelle in Punkten (`≥ 0`)<br>`action`: Rückruf beim Überschreiten | – | – |
| `void onApplied(RelationshipGraph.Batch batch)` | – | `batch` | – | – |
| `void onRolledBack(long tick)` | – | `tick` | – | – |

## `RelationshipThresholdBus.Crossing`

```text
static final record RelationshipThresholdBus.Crossing
```

Ausgelöstes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `charA` | `CharacterId` | Quellcharakter |
| `charB` | `CharacterId` | Zielcharakter |
| `axis` | `RelationAxis` | Achse |
| `op` | `RelationshipThresholdBus.Op` | Operator |
| `value` | `double` | Schwelle in Punkten |
| `now` | `double` | aktueller Wert in Punkten |
| `tick` | `long` | Tick der auslösenden Transaktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Crossing(CharacterId charA, CharacterId charB, RelationAxis axis, RelationshipThresholdBus.Op op, double value, double now, long tick)` | – | `charA`<br>`charB`<br>`axis`<br>`op`<br>`value`<br>`now`<br>`tick` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CharacterId charA()` | – | – | – | – |
| `CharacterId charB()` | – | – | – | – |
| `RelationAxis axis()` | – | – | – | – |
| `RelationshipThresholdBus.Op op()` | – | – | – | – |
| `double value()` | – | – | – | – |
| `double now()` | – | – | – | – |
| `long tick()` | – | – | – | – |

## `RelationshipThresholdBus.Op`

```text
static final enum RelationshipThresholdBus.Op
```

Vergleichsoperator der Schwelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GREATER_OR_EQUAL` | Wert ≥ Schwelle; scharf wieder bei Wert &lt; Schwelle − Hysterese. |
| `GREATER` | Wert &gt; Schwelle; scharf wieder bei Wert ≤ Schwelle − Hysterese. |
| `LESS_OR_EQUAL` | Wert ≤ Schwelle; scharf wieder bei Wert &gt; Schwelle + Hysterese. |
| `LESS` | Wert &lt; Schwelle; scharf wieder bei Wert ≥ Schwelle + Hysterese. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelationshipThresholdBus.Op[] values()` | – | – | – | – |
| `static RelationshipThresholdBus.Op valueOf(String name)` | – | `name` | – | – |

## `SceneNode`

```text
final record SceneNode implements StoryNode
```

Szenenknoten des Story-Flowchart-IR (`#4222`): ein `label` oder ein Unterabschnitt eines Labels (Rumpf einer Menüoption bzw. eines Bedingungszweigs).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | deterministische Topologie-ID |
| `key` | `String` | stabiler Schlüssel (z. B. `label:kapitel_1`) |
| `label` | `String` | zugehöriges Skript-Label |
| `sourceFile` | `String` | Quelldatei oder `null` für extern/nicht definierte Ziele |
| `lineNumber` | `int` | 1-basierte Zeile oder `0` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneNode(int id, String key, String label, String sourceFile, int lineNumber)` | Prüft die Komponenten. | `id`<br>`key`<br>`label`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String key()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `StageDirector`

```text
final class StageDirector
```

Deterministischer Stage-Director-Sequencer (`#4225`): spielt eine `StageTimeline` mit festem Zeitschritt ab und liefert Kamera-, Posen- und Lichtwerte frame-exakt. Die Zeit wird als ganzzahlige Nanosekundensumme geführt; der aktuelle Frame ist `floor(nanos * fps / 1e9)`. Bei gleichen Delta-Time-Folgen sind Frame-Folge und alle Ausgaben damit bitidentisch, und ein Keyframe wird genau in seinem Ziel-Frame erreicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StageDirector(StageTimeline timeline)` | Erzeugt einen Director für eine Timeline (Frame 0). | `timeline`: kompilierte Timeline | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int advance(double dtSeconds)` | Rückt die Zeit um `dtSeconds` vor (auf Nanosekunden gerundet). | `dtSeconds`: Zeitschritt in Sekunden (`≥ 0`) | Anzahl der dabei überschrittenen Frames | – |
| `void seek(int target)` | Springt auf einen Frame. | `target`: Ziel-Frame (wird auf `[0, totalFrames]` begrenzt) | – | – |
| `int frame()` | Liefert den aktuellen Frame. | – | Frame | – |
| `boolean finished()` | Prüft, ob das Ende der Timeline erreicht ist. | – | `true` am Ende | – |
| `StageTimeline timeline()` | Liefert die Timeline. | – | Timeline | – |
| `Matrix4f cameraView(Matrix4f dest)` | Schreibt die View-Matrix der Kamera (`lookAt`, Up = +Y). | `dest`: Zielmatrix | `dest` | – |
| `Matrix4f cameraProjection(float aspect, Matrix4f dest)` | Schreibt die Projektionsmatrix der Kamera (Perspektive mit dem Spur-FOV in Grad). | `aspect`: Seitenverhältnis<br>`dest`: Zielmatrix | `dest` | – |
| `Matrix4f poseMatrix(String actor, Matrix4f dest)` | Schreibt die Modellmatrix einer Pose (Translation · Rotation XYZ in Grad · Skalierung). | `actor`: Akteurname<br>`dest`: Zielmatrix | `dest` | – |
| `float[] light(String light)` | Liefert den Lichtzustand `[r, g, b, intensity]`. | `light`: Lichtname | neue Werte | – |
| `List<String> actors()` | Liefert die Namen aller Akteure mit Posen-Spur. | – | Akteure in Deklarationsreihenfolge | – |

## `StageScriptParser`

```text
final class StageScriptParser
```

Parser und Compiler deklarativer `@stage`-Regieblöcke für Cutscenes (`#4225`). `@stage intro { cam pos 0 1.6 8 target 0 1 0 fov 50 pose snow pos -1 0 0 rot 0 0 0 scale 1 light key color 1 0.9 0.8 intensity 1.2 wait 0.5 cam pos 2 1.6 6 fov 40 over 2.0 ease ease_in_out pose snow rot 0 45 0 over 1.5 ease ease_out wait 2.0 }` Befehle werden durch Zeilenumbruch oder `;` getrennt, `#`/`//` leiten Kommentare ein. Befehle ohne `wait` dazwischen starten im selben Frame (parallel); `wait <s>` rückt den Zeitcursor vor. `over <s>` legt die Tween-Dauer fest (Standard 0 = Sprung), `ease <name>` die Kurve (`linear`, `ease`, `ease_in`, `ease_out`, `ease_in_out`, `smoothstep`). Sekunden werden einmalig per `Math#round(double)` auf ganze Frames der festen Bildrate abgebildet; nicht angegebene Kanäle behalten ihren Wert. Ein neuer Befehl auf einer laufenden Spur startet vom aktuell interpolierten Wert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StageTimeline parse(String source, int fps)` | Parst und kompiliert einen `@stage`-Block. | `source`: Quelltext ab `@stage`<br>`fps`: feste Bildrate (`> 0`) | kompilierte Timeline | `IllegalArgumentException`: bei Syntaxfehlern (mit 1-basierter Befehlszeile) |

## `StageTimeline`

```text
final class StageTimeline
```

Kompilierte, frame-diskrete Timeline eines `@stage`-Regieblocks (`#4225`). Spuren: `cam` (`[px, py, pz, tx, ty, tz, fov]`), `pose:<akteur>` (`[px, py, pz, rx, ry, rz, sx, sy, sz]`, Rotation in Grad) und `light:<name>` (`[r, g, b, intensity]`). Jede Spur besteht aus `Segment`s mit ganzzahligen Start-/End-Frames. Beim Abtasten gewinnt das zuletzt begonnene Segment; innerhalb wird mit `Easing` interpoliert, ab dem End-Frame gilt der Zielwert exakt (Keyframes treffen frame-genau und bitgenau).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CAMERA` | `String` | `"cam"` | Spurname der Kamera. |
| `POSE_PREFIX` | `String` | `"pose:"` | Präfix der Posen-Spuren. |
| `LIGHT_PREFIX` | `String` | `"light:"` | Präfix der Licht-Spuren. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen des Regieblocks. | – | Name | – |
| `int fps()` | Liefert die feste Bildrate. | – | Frames pro Sekunde | – |
| `int totalFrames()` | Liefert die Länge der Timeline (letzter Keyframe bzw. letztes `wait`). | – | Anzahl Frames | – |
| `Map<String, List<StageTimeline.Segment>> tracks()` | Liefert alle Spuren. | – | Spurname → Segmente in Startreihenfolge | – |
| `static int channels(String track)` | Liefert die Kanalanzahl einer Spur. | `track`: Spurname | Kanalanzahl | – |
| `static float[] defaultValues(String track)` | Liefert die Ausgangswerte einer Spur vor ihrem ersten Segment. | `track`: Spurname | neue Kopie der Standardwerte | – |
| `float[] sample(String track, int frame, float[] out)` | Tastet eine Spur an einem ganzzahligen Frame ab. | `track`: Spurname<br>`frame`: Frame (`≥ 0`)<br>`out`: Zielpuffer mit `channels(String)` Einträgen | `out` | – |

## `StageTimeline.Segment`

```text
static final record StageTimeline.Segment
```

Interpolationssegment einer Spur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startFrame` | `int` | erster Frame (inklusive) |
| `endFrame` | `int` | Frame, ab dem `to` exakt gilt (`== startFrame` für Sprünge) |
| `from` | `float[]` | Startwerte |
| `to` | `float[]` | Zielwerte |
| `ease` | `Easing.EaseType` | Easing-Kurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(int startFrame, int endFrame, float[] from, float[] to, Easing.EaseType ease)` | Prüft und kopiert die Komponenten. | `startFrame`<br>`endFrame`<br>`from`<br>`to`<br>`ease` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] from()` | Liefert eine Kopie der Startwerte. | – | Startwerte | – |
| `float[] to()` | Liefert eine Kopie der Zielwerte. | – | Zielwerte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startFrame()` | – | – | – | – |
| `int endFrame()` | – | – | – | – |
| `Easing.EaseType ease()` | – | – | – | – |

## `StoryFlowchartExtractor`

```text
final class StoryFlowchartExtractor
```

Leitet den `StoryGraph` (`#4222`) aus geparsten `.vjava`-Skripten ab. Abbildung: jedes `label` wird ein `SceneNode` (`label:<name>`); `jump`/`call` werden `ChoiceEdge.Kind#JUMP`/`ChoiceEdge.Kind#CALL`-Kanten; jede Menüoption wird eine `ChoiceEdge.Kind#CHOICE`-Kante mit ihrer Bedingung; `if`/`elif`/`else` und `match`-Fälle werden `ChoiceEdge.Kind#BRANCH`-Kanten mit `ConditionGuard`; ein Menü-Timeout wird eine `ChoiceEdge.Kind#TIMEOUT`-Kante mit Text `timeout(ms)`. Rümpfe von Optionen/Zweigen sind eigene Unter-Szenen (`choice:…`, `branch:…`), deren durchfallende Enden per `ChoiceEdge.Kind#MERGE` in einen `MergeJoinNode` laufen. Endet ein Label ohne `jump`/`return`, fällt es per `ChoiceEdge.Kind#FALLTHROUGH` ins nächste Label derselben Datei. Ziele ohne Label-Definition werden als `SceneNode` ohne Quelldatei aufgenommen; dynamische Sprünge (`jump expression`) werden ausgelassen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoryGraph fromDirectory(Path projectRoot)` | Parst alle `.vjava`-Dateien unterhalb eines Projektverzeichnisses (ohne die von `ProjectScanner` übersprungenen Ordner) und leitet den Graphen ab. | `projectRoot`: Projektwurzel | Story-Graph | `UncheckedIOException`: bei Lesefehlern |
| `static StoryGraph fromScripts(List<VJavaAst.ScriptFileAst> scripts)` | Leitet den Graphen aus bereits geparsten Skripten ab. | `scripts`: geparste Skriptdateien | Story-Graph | – |
| `static String labelKey(String label)` | Bildet den Schlüssel eines Label-Knotens. | `label`: Labelname | Schlüssel `label:<name>` | – |

## `StoryGraph`

```text
final class StoryGraph
```

Kanonischer, unveränderlicher Story-Flowchart-IR (`#4222`): gerichteter Graph aus `SceneNode`s und `MergeJoinNode`s, verbunden durch `ChoiceEdge`s mit optionalen `ConditionGuard`s. Deterministische Topologie-IDs: `Builder#build()` nummeriert Knoten per Breitensuche ab den Wurzeln (Knoten ohne eingehende Kanten, nach Schlüssel sortiert); ausgehende Kanten werden dabei in einer festen Reihenfolge (Art, Text, Bedingung, Zeile, Zielschlüssel) besucht, nicht erreichte Knoten folgen nach Schlüssel. Kanten-IDs folgen der Quellknoten-ID und derselben Kantenordnung. Gleicher Inhalt ergibt damit unabhängig von der Einfügereihenfolge identische IDs und identische Bytes in `StoryGraphCodec`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoryGraph.Builder builder()` | Erzeugt einen leeren Builder. | – | neuer Builder | – |
| `List<StoryNode> nodes()` | Liefert alle Knoten, Index = Topologie-ID. | – | unveränderliche Knotenliste | – |
| `List<ChoiceEdge> edges()` | Liefert alle Kanten, Index = Topologie-ID. | – | unveränderliche Kantenliste | – |
| `StoryNode node(int id)` | Liefert einen Knoten per ID. | `id`: Topologie-ID | Knoten | – |
| `Optional<StoryNode> nodeByKey(String key)` | Sucht einen Knoten per Schlüssel. | `key`: Knotenschlüssel | Knoten oder leer | – |
| `List<ChoiceEdge> outgoing(int nodeId)` | Liefert die ausgehenden Kanten eines Knotens in kanonischer Reihenfolge. | `nodeId`: Topologie-ID | ausgehende Kanten | – |
| `List<ChoiceEdge> incoming(int nodeId)` | Liefert die eingehenden Kanten eines Knotens. | `nodeId`: Topologie-ID | eingehende Kanten | – |
| `byte[] toBytes()` | Serialisiert den Graphen kanonisch (siehe `StoryGraphCodec#encode(StoryGraph)`). | – | Bytes | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `StoryGraph.Builder`

```text
static final class StoryGraph.Builder
```

Veränderlicher Builder mit kanonischer ID-Vergabe beim `build()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StoryGraph.Builder scene(String key, String label, String sourceFile, int lineNumber)` | Fügt einen Szenenknoten hinzu. | `key`: eindeutiger Schlüssel<br>`label`: Skript-Label<br>`sourceFile`: Quelldatei oder `null`<br>`lineNumber`: Zeile oder `0` | dieser Builder | `IllegalArgumentException`: bei doppeltem Schlüssel |
| `StoryGraph.Builder merge(String key, String ownerLabel)` | Fügt einen Zusammenführungsknoten hinzu. | `key`: eindeutiger Schlüssel<br>`ownerLabel`: Label der Verzweigung | dieser Builder | `IllegalArgumentException`: bei doppeltem Schlüssel |
| `StoryGraph.Builder edge(String fromKey, String toKey, ChoiceEdge.Kind kind, String text, ConditionGuard guard, int lineNumber)` | Fügt eine Kante hinzu; die Knoten müssen beim `build()` existieren. | `fromKey`: Quellschlüssel<br>`toKey`: Zielschlüssel<br>`kind`: Kantenart<br>`text`: Anzeigetext oder `null`<br>`guard`: Bedingung oder `null`<br>`lineNumber`: Quellzeile oder `0` | dieser Builder | – |
| `boolean hasNode(String key)` | Prüft, ob ein Knotenschlüssel bereits existiert. | `key`: Schlüssel | `true`, falls vorhanden | – |
| `StoryGraph build()` | Baut den Graphen und vergibt die deterministischen Topologie-IDs. | – | unveränderlicher Graph | `IllegalArgumentException`: bei Kanten auf unbekannte Knoten |

## `StoryGraphCodec`

```text
final class StoryGraphCodec
```

Kanonische Binärserialisierung des `StoryGraph` (`#4222`). Format (Big Endian): Magic `KSTG`, Version, Knotenzahl, Knoten (Tag, Schlüssel, Label, Datei, Zeile), Kantenzahl, Kanten (Quelle, Ziel, Art, Text, Zeile, Bedingung mit vollständigem `GuardExpr`-Baum in Präfixnotation). Zeichenketten werden als Länge + UTF-8 geschrieben, `null` als Länge `-1`. Literale bleiben Quelltext; es gibt keine Gleitkommawerte, daher ist ein Round-Trip bitgenau.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263752263` | Magic-Zahl `KSTG`. |
| `VERSION` | `int` | `1` | Aktuelle Formatversion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(StoryGraph graph)` | Serialisiert einen Graphen. | `graph`: Graph | kanonische Bytes | – |
| `static StoryGraph decode(byte[] data)` | Liest einen Graphen. | `data`: Bytes aus `encode(StoryGraph)` | Graph | `IllegalArgumentException`: bei ungültigem Format |

## `StoryNode`

```text
sealed interface StoryNode
```

Knoten des Story-Flowchart-IR (`#4222`). Die `id()` ist die deterministische Topologie-ID, die `StoryGraph.Builder#build()` unabhängig von der Einfügereihenfolge vergibt; `key()` ist der stabile, eindeutige Schlüssel aus der Extraktion.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Liefert die deterministische Topologie-ID (Index in `StoryGraph#nodes()`). | – | Knoten-ID ab 0 | – |
| `String key()` | Liefert den stabilen Knotenschlüssel. | – | eindeutiger Schlüssel | – |

## `TimedChoice`

```text
final record TimedChoice
```

Zeitbegrenzte Auswahl (`#4226`): Menü mit Antworttimer `timeout(ms)` und Fallback-Kante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `choiceId` | `String` | Kennung der Auswahl |
| `timeoutMillis` | `long` | Antwortzeit in Millisekunden Spielzeit (`> 0`) |
| `fallback` | `ChoiceEdge` | Kante, die bei Ablauf gewählt wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimedChoice(String choiceId, long timeoutMillis, ChoiceEdge fallback)` | Prüft die Komponenten. | `choiceId`<br>`timeoutMillis`<br>`fallback` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimedChoice fromTimeoutEdge(String choiceId, ChoiceEdge timeoutEdge)` | Erzeugt die Auswahl aus einer `ChoiceEdge.Kind#TIMEOUT`-Kante des Story-Graphen. | `choiceId`: Kennung der Auswahl<br>`timeoutEdge`: Timeout-Kante mit Text `timeout(ms)` | zeitbegrenzte Auswahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String choiceId()` | – | – | – | – |
| `long timeoutMillis()` | – | – | – | – |
| `ChoiceEdge fallback()` | – | – | – | – |

## `TimedChoiceScheduler`

```text
final class TimedChoiceScheduler
```

Deterministischer Timed-Choice- und Interrupt-Scheduler (`#4226`). Die Zeit läuft in festen Ticks (`ticksPerSecond`). Jeder Tick trägt den aktuellen Zeitfaktor in Promille (`1000` = Echtzeit, `500` = Slow-Mo halbe Geschwindigkeit, `0` bzw. `pause()` = Stillstand) zur Timer-Summe bei. Der Timer einer `TimedChoice` läuft ab, sobald `Σ promille ≥ timeoutMillis · ticksPerSecond` — reine Ganzzahlarithmetik, daher feuert die Fallback-Kante reproduzierbar in exakt demselben Tick. Zeitfaktor-, Pause- und Interrupt-Ereignisse lassen sich für einen Tick vorplanen; sie wirken am Anfang des Ticks, vor der Timer-Fortschreibung. Interrupts (`@onInterrupt`): Für einfallende NPC-Repliken (`Interjection`) werden alle registrierten `InterruptHook`s in Registrierungsreihenfolge befragt; die stärkste Entscheidung gilt (`InterruptDecision#CANCEL_CHOICE` vor `InterruptDecision#SUSPEND_TIMER` vor `InterruptDecision#IGNORE`). `SUSPEND_TIMER` hält den Timer für die Dauer der Replik an.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REAL_TIME_PERMILLE` | `int` | `1000` | Zeitfaktor für Echtzeit in Promille. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimedChoiceScheduler(int ticksPerSecond)` | Erzeugt einen Scheduler. | `ticksPerSecond`: feste Tickrate (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onInterrupt(TimedChoiceScheduler.InterruptHook hook)` | Registriert einen `@onInterrupt`-Hook. | `hook`: Hook | – | – |
| `void open(TimedChoice choice)` | Öffnet eine zeitbegrenzte Auswahl; der Timer beginnt mit dem nächsten Tick. | `choice`: Auswahl | – | `IllegalStateException`: wenn bereits eine Auswahl aktiv ist |
| `TimedChoiceScheduler.Resolution select(ChoiceEdge edge)` | Löst die aktive Auswahl durch den Spieler auf. | `edge`: gewählte Kante | Auflösung | `IllegalStateException`: ohne aktive Auswahl |
| `void pause()` | Pausiert den Timer ab dem nächsten Tick. | – | – | – |
| `void resume()` | Setzt den Timer ab dem nächsten Tick fort. | – | – | – |
| `void setTimeScalePermille(int newPermille)` | Setzt den Zeitfaktor ab dem nächsten Tick. | `newPermille`: Zeitfaktor in Promille (`≥ 0`) | – | – |
| `void scheduleTimeScale(long atTick, int newPermille)` | Plant eine Zeitfaktor-Änderung, die am Anfang von `atTick` wirkt. | `atTick`: Ziel-Tick (`> currentTick`)<br>`newPermille`: Zeitfaktor in Promille | – | – |
| `void schedulePause(long atTick, boolean pauseFlag)` | Plant Pause/Fortsetzen am Anfang von `atTick`. | `atTick`: Ziel-Tick (`> currentTick`)<br>`pauseFlag`: `true` = pausieren | – | – |
| `void scheduleInterrupt(long atTick, TimedChoiceScheduler.Interjection interjection)` | Plant eine einfallende NPC-Replik am Anfang von `atTick`. | `atTick`: Ziel-Tick (`> currentTick`)<br>`interjection`: Replik | – | – |
| `Optional<TimedChoiceScheduler.Resolution> tick()` | Führt einen Tick aus: geplante Ereignisse, dann Timer-Fortschreibung. | – | Auflösung in diesem Tick oder leer | – |
| `long predictTimeoutTick()` | Sagt den Ablauf-Tick unter den aktuellen Einstellungen voraus (ohne künftige geplante Ereignisse). | – | Ablauf-Tick oder `-1`, falls der Timer steht bzw. keine Auswahl aktiv ist | – |
| `long remainingMillis()` | Liefert die verbleibende Antwortzeit in Millisekunden Spielzeit. | – | verbleibende Zeit oder 0 ohne aktive Auswahl | – |
| `double remainingRatio()` | Liefert den verbleibenden Anteil der Antwortzeit (`#4242`). | – | Anteil in `[0, 1]`; 0 ohne aktive Auswahl | – |
| `Optional<TimedChoiceScheduler.Resolution> lastResolution()` | Liefert die jüngste Auflösung. | – | Auflösung oder leer | – |
| `long currentTick()` | Liefert den aktuellen Tick. | – | Tick (0 vor dem ersten `tick()`) | – |
| `Optional<TimedChoice> active()` | Liefert die aktive Auswahl. | – | aktive Auswahl oder leer | – |
| `List<TimedChoiceScheduler.Resolution> resolutions()` | Liefert alle bisherigen Auflösungen. | – | unveränderliche Liste | – |
| `int pendingEvents()` | Liefert die Anzahl noch geplanter Ereignisse. | – | Anzahl | – |

## `TimedChoiceScheduler.Cause`

```text
static final enum TimedChoiceScheduler.Cause
```

Grund einer Auflösung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAYER` | Spielerauswahl. |
| `TIMEOUT` | Timer abgelaufen, Fallback-Kante gewählt. |
| `INTERRUPTED` | Durch Interrupt abgebrochen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimedChoiceScheduler.Cause[] values()` | – | – | – | – |
| `static TimedChoiceScheduler.Cause valueOf(String name)` | – | `name` | – | – |

## `TimedChoiceScheduler.Interjection`

```text
static final record TimedChoiceScheduler.Interjection
```

Einfallende NPC-Replik.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speaker` | `String` | Sprecher |
| `line` | `String` | Text |
| `durationTicks` | `int` | Dauer der Replik in Ticks (`≥ 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Interjection(String speaker, String line, int durationTicks)` | Prüft die Komponenten. | `speaker`<br>`line`<br>`durationTicks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speaker()` | – | – | – | – |
| `String line()` | – | – | – | – |
| `int durationTicks()` | – | – | – | – |

## `TimedChoiceScheduler.InterruptDecision`

```text
static final enum TimedChoiceScheduler.InterruptDecision
```

Entscheidung eines Interrupt-Hooks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IGNORE` | Timer läuft unverändert weiter. |
| `SUSPEND_TIMER` | Timer ruht für die Dauer der Replik. |
| `CANCEL_CHOICE` | Auswahl wird abgebrochen (`Cause#INTERRUPTED`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimedChoiceScheduler.InterruptDecision[] values()` | – | – | – | – |
| `static TimedChoiceScheduler.InterruptDecision valueOf(String name)` | – | `name` | – | – |

## `TimedChoiceScheduler.InterruptHook`

```text
static interface TimedChoiceScheduler.InterruptHook
```

Rückruf für `@onInterrupt`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimedChoiceScheduler.InterruptDecision onInterrupt(long tick, TimedChoiceScheduler.Interjection interjection, TimedChoice active)` | Reagiert auf eine einfallende Replik. | `tick`: aktueller Tick<br>`interjection`: Replik<br>`active`: aktive Auswahl oder `null` | Entscheidung | – |

## `TimedChoiceScheduler.Resolution`

```text
static final record TimedChoiceScheduler.Resolution
```

Auflösung einer Auswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `choiceId` | `String` | Kennung der Auswahl |
| `cause` | `TimedChoiceScheduler.Cause` | Grund |
| `edge` | `ChoiceEdge` | gewählte Kante (`null` bei Abbruch) |
| `tick` | `long` | Tick der Auflösung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resolution(String choiceId, TimedChoiceScheduler.Cause cause, ChoiceEdge edge, long tick)` | – | `choiceId`<br>`cause`<br>`edge`<br>`tick` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String choiceId()` | – | – | – | – |
| `TimedChoiceScheduler.Cause cause()` | – | – | – | – |
| `ChoiceEdge edge()` | – | – | – | – |
| `long tick()` | – | – | – | – |
