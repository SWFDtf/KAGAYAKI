# `de.swfdtf.vfx`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AcousticRippleField`

```text
final class AcousticRippleField
```

2D-Druckwellenfeld aus Schallquellen für sichtbare Schock- und Resonanzeffekte (`#1620`). Jede Quelle ist eine ebene Kreiswelle `p = a · cos(k·r − ω·t)` mit `k = 2πf / c` und `ω = 2πf`. Die Quellen addieren sich linear, synchrone Quellen gleicher Frequenz erzeugen daher die klassischen Interferenzknoten (Gangunterschied `λ/2`, dort ist der Druck null) und Bäuche (Gangunterschied null). Die Amplitude einer Quelle kommt aus `setLevel(int, float)`, dem Pegel der Schallquelle. Die Anbindung an OpenAL-Quellen ist nicht enthalten; die Klasse ist die CPU-Referenz des Feldes.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AcousticRippleField(float waveSpeed)` | Erstellt das Feld. | `waveSpeed`: Ausbreitungsgeschwindigkeit in Pixeln je Sekunde (`> 0`) | `IllegalArgumentException`: bei `waveSpeed <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addSource(float x, float y, float frequencyHz)` | Fügt eine Schallquelle hinzu; ihr Pegel beginnt bei `1`. | `x`: X-Position in Pixeln<br>`y`: Y-Position in Pixeln<br>`frequencyHz`: Frequenz in Hertz (`> 0`) | Index der Quelle | `IllegalArgumentException`: bei ungültiger Frequenz oder nicht endlicher Position |
| `void setLevel(int index, float level)` | Setzt den Pegel einer Quelle (Amplitude). | `index`: Index der Quelle<br>`level`: Pegel in `[0, 1]` | – | `IndexOutOfBoundsException`: bei ungültigem Index<br>`IllegalArgumentException`: bei Pegel außerhalb von `[0, 1]` |
| `float pressure(float x, float y, float t)` | Druck an einer Stelle zu einer Zeit. | `x`: X-Position in Pixeln<br>`y`: Y-Position in Pixeln<br>`t`: Zeit in Sekunden | Summe der Quellbeiträge | – |

## `ArcaneCircleShader`

```text
final class ArcaneCircleShader
```

Prozeduraler Magiekreis: konzentrische Ringe mit Runen aus einem Atlas, alle in einem Instanz-Batch (`#1599`). Jeder `Ring` dreht sich mit eigener Winkelgeschwindigkeit und trägt eine feste Anzahl Runen. Die Runen werden als Instanzen in einen Puffer geschrieben (Position, Drehwinkel, HDR-Emission, Atlas-Index). Der Puls der Emission ist `emission · (1 + 0,5 · sin(2π · f · t))`. Alle Ringe ergeben zusammen genau einen Instanz-Aufruf; `drawCalls()` ist dafür immer `1`. Dies ist die CPU-Referenz der Instanz-Daten; der Shader mit Atlas-Sampling ist nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLOATS_PER_INSTANCE` | `int` | `5` | Werte je Instanz: X, Y, Winkel, Emission, Atlas-Index. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArcaneCircleShader(float centerX, float centerY)` | Erstellt einen Magiekreis um einen Mittelpunkt. | `centerX`: X-Mittelpunkt<br>`centerY`: Y-Mittelpunkt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addRing(ArcaneCircleShader.Ring ring)` | Fügt einen Ring hinzu. | `ring`: Ring | – | `NullPointerException`: bei `ring == null` |
| `int instanceCount()` | Gesamtzahl der Instanzen aller Ringe. | – | Instanzanzahl | – |
| `int drawCalls()` | Anzahl der GPU-Aufrufe für den gesamten Kreis. | – | immer `1`: alle Ringe teilen einen Instanz-Batch | – |
| `int writeInstances(float time, float[] out)` | Schreibt die Instanzdaten aller Runen zu einer Zeit. | `time`: Zeit in Sekunden (`>= 0`)<br>`out`: Ziel mit mindestens `instanceCount() · FLOATS_PER_INSTANCE` Werten | Anzahl der geschriebenen Instanzen | `IllegalArgumentException`: bei negativer Zeit oder zu kleinem Ziel |

## `ArcaneCircleShader.Ring`

```text
static final record ArcaneCircleShader.Ring
```

Ein Ring mit Runen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radius` | `float` | Radius in Pixeln (`> 0`) |
| `angularSpeed` | `float` | Winkelgeschwindigkeit in Radiant je Sekunde |
| `runeCount` | `int` | Runen je Ring (`>= 1`) |
| `emission` | `float` | HDR-Grundemission (`>= 0`) |
| `atlasIndex` | `int` | Index der Rune im Atlas (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ring(float radius, float angularSpeed, int runeCount, float emission, int atlasIndex)` | Prüft die Wertebereiche. | `radius`<br>`angularSpeed`<br>`runeCount`<br>`emission`<br>`atlasIndex` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float radius()` | – | – | – | – |
| `float angularSpeed()` | – | – | – | – |
| `int runeCount()` | – | – | – | – |
| `float emission()` | – | – | – | – |
| `int atlasIndex()` | – | – | – | – |

## `BezierCurve`

```text
final record BezierCurve
```

Kubische Bezier-Kurve über die normierte Lebenszeit (`#4845`). Die Zeitkoordinaten der Kontrollpunkte liegen bei `0, 1/3, 2/3, 1`, die Kurvenzeit entspricht daher exakt der Lebenszeit; mehrere Segmente werden gleich lang aneinandergereiht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segments` | `List<BezierCurve.Segment>` | Segmente (mindestens eines) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BezierCurve(List<BezierCurve.Segment> segments)` | Prüft die Segmente. | `segments`: Segmente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BezierCurve constant(float value)` | Konstante Kurve. | `value`: Wert | Kurve | – |
| `static BezierCurve of(float p0, float p1, float p2, float p3)` | Kurve mit einem Segment. | `p0`: Startwert<br>`p1`: erster Kontrollwert<br>`p2`: zweiter Kontrollwert<br>`p3`: Endwert | Kurve | – |
| `float evaluate(float t)` | Wertet die Kurve aus. | `t`: normierte Lebenszeit (wird auf `0..1` geklemmt) | Wert | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<BezierCurve.Segment> segments()` | – | – | – | – |

## `BezierCurve.Segment`

```text
static final record BezierCurve.Segment
```

Ein Segment als vier Kontrollwerte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `p0` | `float` | Startwert |
| `p1` | `float` | erster Kontrollwert |
| `p2` | `float` | zweiter Kontrollwert |
| `p3` | `float` | Endwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(float p0, float p1, float p2, float p3)` | – | `p0`<br>`p1`<br>`p2`<br>`p3` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float p0()` | – | – | – | – |
| `float p1()` | – | – | – | – |
| `float p2()` | – | – | – | – |
| `float p3()` | – | – | – | – |

## `ColorGradient`

```text
final record ColorGradient
```

Stückweise linearer Farbverlauf über die normierte Lebenszeit (`#4845`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stops` | `List<ColorGradient.Stop>` | Stützstellen mit streng aufsteigender Zeit (mindestens eine) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorGradient(List<ColorGradient.Stop> stops)` | Prüft die Stützstellen. | `stops`: Stützstellen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void evaluate(float t, float[] out, int offset)` | Wertet den Verlauf aus (außerhalb der Stützstellen gilt die erste bzw. letzte Farbe). | `t`: normierte Lebenszeit<br>`out`: Ziel<br>`offset`: Startindex für `r g b a` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<ColorGradient.Stop> stops()` | – | – | – | – |

## `ColorGradient.Stop`

```text
static final record ColorGradient.Stop
```

Stützstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `float` | normierte Lebenszeit `0..1` |
| `r` | `float` | Rot |
| `g` | `float` | Grün |
| `b` | `float` | Blau |
| `a` | `float` | Deckkraft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stop(float time, float r, float g, float b, float a)` | – | `time`<br>`r`<br>`g`<br>`b`<br>`a` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float time()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float a()` | – | – | – | – |

## `ConfettiVfxEmitter`

```text
final class ConfettiVfxEmitter
```

Flache, drehende Konfetti-Rechtecke mit zweiseitiger Beleuchtung, Luftwiderstand und Flattern (`#1575`). Jedes Stück ist ein Rechteck, dessen Normale über den Neigungswinkel `tilt` gegen den Betrachter zeigt. Die Helligkeit folgt `max(0, cos tilt)`; zeigt die Normale vom Betrachter weg, wird die Sekundärfarbe (Grundfarbe · `{@value #SECONDARY_DARKEN}`) verwendet. Es gibt kein Backface-Culling: jedes Stück wird gezählt und gezeichnet. Der Luftwiderstand ist quadratisch (`a = −k·|v|·v`), das Flattern ist eine Sinusschwingung des Neigungswinkels. Dies ist die CPU-Referenz; der Zeichenpfad ist nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SECONDARY_DARKEN` | `float` | `0.5` | Faktor der abgedunkelten Sekundärfarbe auf der Rückseite. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConfettiVfxEmitter(int capacity, long seed)` | Erstellt den Emitter. | `capacity`: größte Stückzahl (`>= 1`)<br>`seed`: Startwert der Zufallsfolge | `IllegalArgumentException`: bei `capacity < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int emit(int n, float originX, float originY)` | Erzeugt Stücke an einer Stelle mit zufälliger Streuung. | `n`: Anzahl; wird auf die freie Kapazität begrenzt<br>`originX`: Ursprung X<br>`originY`: Ursprung Y | tatsächlich erzeugte Anzahl | – |
| `void update(float dt)` | Integriert alle Stücke um einen Zeitschritt. | `dt`: Sekunden (`> 0`) | – | `IllegalArgumentException`: bei `dt <= 0` |
| `void setTilt(int index, float angle)` | Setzt die Neigung eines Stücks direkt (für Vorschau und Tests). | `index`: Index von `0` bis `count() - 1`<br>`angle`: Neigung in Radiant | – | `IndexOutOfBoundsException`: bei ungültigem Index |
| `boolean shade(int index, float[] rgbOut)` | Berechnet die Farbe eines Stücks mit zweiseitiger Beleuchtung. | `index`: Index von `0` bis `count() - 1`<br>`rgbOut`: Ziel mit drei Werten | `true`, wenn die Rückseite sichtbar ist | `IndexOutOfBoundsException`: bei ungültigem Index |
| `int drawnCount()` | Anzahl der Stücke, die gezeichnet werden. Rückseiten werden nicht ausgeschlossen. | – | Anzahl der lebenden Stücke | – |
| `int backFaceCount()` | Anzahl der Stücke, deren Rückseite gerade sichtbar ist. | – | Anzahl der Rückseiten | – |

## `CpuEmitterExecutor`

```text
final class CpuEmitterExecutor
```

CPU-Emitter für gameplay-relevante Partikel mit Kollisionsrückmeldung und Skript-Ereignissen (`#4843`). Die Partikel liegen als Structure-of-Arrays in `float[]`; die Integrationsschleifen sind verzweigungsfrei und damit für die Auto-Vektorisierung des JIT geeignet. Es wird bewusst nicht die Vector-API verwendet (unter Java 21 ein Inkubator-Modul). Kollisionen gegen bis zu `{@value #MAX_PLANES}` Ebenen spiegeln die Normalgeschwindigkeit mit dem Rückprallfaktor. Ereignisse werden in vorab angelegten Puffern gesammelt und nach der Simulation gemeldet: je Schritt höchstens `maxParticles` Kollisionen (Überzählige zählt `droppedEvents()`), `DEATH`-Ereignisse gehen nie verloren. Ruhekontakt (Aufprall höchstens so schnell wie zwei Schwerkraft-Schritte) meldet keine Kollision. Nicht thread-sicher; `update` ist allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PLANES` | `int` | `8` | Maximale Zahl an Kollisionsebenen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CpuEmitterExecutor(EmitterAsset asset, long seed)` | Übersetzt den Emitter. | `asset`: Emitter (Kapazität = `maxParticles`)<br>`seed`: Zufalls-Seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addPlane(float nx, float ny, float nz, float d, float restitution)` | Fügt eine Kollisionsebene hinzu; erlaubt ist die Seite mit `n·p + d >= 0`. | `nx`: Normale X (Einheitsvektor)<br>`ny`: Normale Y<br>`nz`: Normale Z<br>`d`: Abstandsterm<br>`restitution`: Rückprallfaktor `0..1` | – | – |
| `void setListener(CpuParticleListener target)` | Setzt den Ereignisempfänger. | `target`: Empfänger oder `null` | – | – |
| `int emit(int n, float x, float y, float z)` | Erzeugt sofort Partikel (durch die Kapazität begrenzt). | `n`: Anzahl<br>`x`: Ursprung X<br>`y`: Ursprung Y<br>`z`: Ursprung Z | tatsächlich erzeugte Partikel | – |
| `void update(float dt)` | Rechnet einen Schritt: Spawn aus dem Modul-Stack am Ursprung, Integration, Kollision, Alterung, Ereignisse. | `dt`: Sekunden | – | – |
| `int count()` | Zahl lebender Partikel. | – | Partikel | – |
| `long droppedEvents()` | Zahl verworfener Ereignisse seit der Erzeugung. | – | verworfene Ereignisse | – |
| `int writePositions(float[] out)` | Schreibt Positionen (`x y z` je lebendem Partikel). | `out`: Ziel mit mindestens `3 · count()` Werten | geschriebene Partikel | – |

## `CpuParticleListener`

```text
interface CpuParticleListener
```

Empfänger der Gameplay-Ereignisse eines `CpuEmitterExecutor` (`#4843`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onParticle(CpuParticleListener.Kind kind, int particleId, float x, float y, float z, float impactSpeed)` | Meldet ein Ereignis; wird nach der Simulation eines Schritts auf dem aufrufenden Thread ausgeführt. | `kind`: Art<br>`particleId`: stabile Kennung des Partikels<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z<br>`impactSpeed`: Aufprallgeschwindigkeit entlang der Normalen (`0` bei `DEATH`) | – | – |

## `CpuParticleListener.Kind`

```text
static final enum CpuParticleListener.Kind
```

Art des Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COLLISION` | Aufprall auf eine Kollisionsebene. |
| `DEATH` | Ende der Lebensdauer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CpuParticleListener.Kind[] values()` | – | – | – | – |
| `static CpuParticleListener.Kind valueOf(String name)` | – | `name` | – | – |

## `CurlAdvectionModule`

```text
final class CurlAdvectionModule
```

Divergenzfreies 2D-Vektorfeld (Curl-Noise) zum Treiben von Partikeln (`#1474`). Das Feld ist die Rotation eines Strömungspotentials `psi(x, y)` aus mehreren Sinus-Moden: `v = (d psi / d y, -d psi / d x)`. Dadurch ist die Divergenz exakt null, und Partikel häufen sich nicht in Senken an. Die Advektion erfolgt mit einem Mittelpunktsverfahren (RK2), das Flächen bei kleinen Schritten nahezu erhält. Das Feld ist zustandslos bis auf die Moden, Partikelarrays sind Paare `(x, y)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MODES` | `int` | `4` | Anzahl der Sinus-Moden des Strömungspotentials. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CurlAdvectionModule(long seed, float scale, float strength)` | Erstellt ein Feld mit deterministischen, seedabhängigen Moden. | `seed`: Seed für die Modenwahl<br>`scale`: Skala der Wirbel in Welteinheiten (`> 0`; größer heißt größere Wirbel)<br>`strength`: Stärke des Feldes (`>= 0`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void velocity(float x, float y, float[] out)` | Berechnet die Geschwindigkeit an einer Stelle. | `x`: Position X<br>`y`: Position Y<br>`out`: Ziel mit zwei Elementen `(vx, vy)` | – | – |
| `void advect(float[] positions, float dt)` | Advektiert Partikel mit einem Mittelpunktsschritt (RK2). | `positions`: Paare `(x, y)`, wird in place verändert<br>`dt`: Zeitschritt (`> 0`) | – | – |

## `DeformableGroundPass`

```text
final class DeformableGroundPass
```

Persistente Fußabdrücke und Schleifspuren in einer szenenlokalen Displacement-Textur (`#1478`). Die Textur speichert je Zelle eine Eindrückung im Bereich `[0, 1]`. `stamp` setzt einen gaußförmigen Abdruck, `drag` zeichnet eine Spur entlang einer Strecke. Der Zustand wird mit `save()` als Byte-Array serialisiert und mit `load(byte[])` wiederhergestellt, sodass Spuren beim Speichern und Laden des Szenenzustands erhalten bleiben. Das Format ist big-endian: Magic, Breite, Höhe, danach die Zellen als Floats in Zeilenreihenfolge.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeformableGroundPass(int width, int height)` | Erstellt eine unverformte Bodentextur. | `width`: Zellen in X (`> 0`)<br>`height`: Zellen in Y (`> 0`) | `IllegalArgumentException`: bei ungültiger Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void stamp(float x, float y, float radius, float amount)` | Setzt einen gaußförmigen Abdruck (addiert, begrenzt auf `[0, 1]`). | `x`: Zentrum X in Zellen<br>`y`: Zentrum Y in Zellen<br>`radius`: Radius (Standardabweichung) in Zellen (`> 0`)<br>`amount`: Tiefe des Abdrucks (`0..1`) | – | – |
| `void drag(float x0, float y0, float x1, float y1, float radius, float amount)` | Zeichnet eine Schleifspur entlang einer Strecke. | `x0`: Startpunkt X in Zellen<br>`y0`: Startpunkt Y in Zellen<br>`x1`: Endpunkt X in Zellen<br>`y1`: Endpunkt Y in Zellen<br>`radius`: Radius der Spur in Zellen (`> 0`)<br>`amount`: Tiefe je Stempel (`0..1`) | – | – |
| `float at(int x, int y)` | Liefert die Eindrückung einer Zelle. | `x`: Zelle X<br>`y`: Zelle Y | Tiefe im Bereich `[0, 1]` | – |
| `byte[] save()` | Serialisiert den Zustand. | – | Byte-Array im Format der Klasse | – |
| `static DeformableGroundPass load(byte[] data)` | Stellt eine Textur aus gespeicherten Daten wieder her. | `data`: Daten aus `save()` | die wiederhergestellte Textur | `IllegalArgumentException`: bei falschem Format oder falscher Länge |

## `EmitterAsset`

```text
final record EmitterAsset
```

Partikel-Emitter als Datenmodell mit geordnetem Modul-Stack und `.kagvfx`-Serialisierung (`#4825`). Ein Emitter besteht aus Kopfdaten (Name, Simulationsziel, Priorität für die Budget-Drosselung, maximale Partikelzahl, Zyklusdauer, Schleife) und einem Stack aus `VfxModule`s. Gültig ist ein Stack nur, wenn die Stufen nicht absteigen (`SPAWN → INIT → UPDATE → RENDER`), mindestens ein Spawn- und ein Render-Modul existieren und kein Modultyp doppelt vorkommt; ungültige Stacks werden im Konstruktor und beim Laden mit `VfxFormatException` abgelehnt. `toJson()` schreibt kanonisches JSON (feste Schlüsselreihenfolge, zwei Leerzeichen Einrückung, `\n`, Gleitkommazahlen per `Float#toString(float)`, abschließender Zeilenumbruch); `fromJson` liest strikt (Gson-`JsonReader` im Modus `Strictness#STRICT`, keine unbekannten oder doppelten Schlüssel). Daher ist `toBytes(fromBytes(b))` für jede von `toBytes()` erzeugte Datei byte-identisch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `simulation` | `VfxSimTarget` | Simulationsziel |
| `priority` | `int` | Priorität `0..1000` (höher = wichtiger) |
| `maxParticles` | `int` | maximale gleichzeitig lebende Partikel |
| `duration` | `float` | Zyklusdauer in Sekunden |
| `looping` | `boolean` | Wiederholung des Zyklus |
| `modules` | `List<VfxModule>` | Modul-Stack (unveränderlich) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXTENSION` | `String` | `".kagvfx"` | Dateiendung. |
| `FORMAT` | `String` | `"kagvfx"` | Formatkennung im JSON. |
| `VERSION` | `int` | `1` | Formatversion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EmitterAsset(String name, VfxSimTarget simulation, int priority, int maxParticles, float duration, boolean looping, List<VfxModule> modules)` | Prüft Kopfdaten und Modul-Stack. | `name`: Name<br>`simulation`: Simulationsziel<br>`priority`: Priorität<br>`maxParticles`: maximale Partikel<br>`duration`: Zyklusdauer<br>`looping`: Schleife<br>`modules`: Module | `VfxFormatException`: bei ungültigen Werten oder ungültiger Modulreihenfolge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxModule module(VfxModuleType type)` | Sucht das Modul eines Typs. | `type`: Modultyp | Modul oder `null` | – |
| `String toJson()` | Serialisiert kanonisch als JSON. | – | `.kagvfx`-Text | – |
| `byte[] toBytes()` | Serialisiert als UTF-8-Bytes (`.kagvfx`). | – | Bytes | – |
| `static EmitterAsset fromBytes(byte[] data)` | Liest `.kagvfx`-Bytes (UTF-8, strikt). | `data`: Bytes | Emitter | `VfxFormatException`: bei ungültigem UTF-8, JSON oder Modul-Stack |
| `static EmitterAsset fromJson(String json)` | Liest `.kagvfx`-JSON strikt. | `json`: Text | Emitter | `VfxFormatException`: bei ungültigem JSON, unbekannten/doppelten Schlüsseln, falschen Typen oder ungültiger Modulreihenfolge |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VfxSimTarget simulation()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `int maxParticles()` | – | – | – | – |
| `float duration()` | – | – | – | – |
| `boolean looping()` | – | – | – | – |
| `List<VfxModule> modules()` | – | – | – | – |

## `EmitterShapeModule`

```text
sealed interface EmitterShapeModule
```

Emitter-Formen mit flächen- bzw. längengleichmäßiger Verteilung (`#4846`). Jede Form schreibt eine Position relativ zum Emitter-Ursprung. Flächenformen verteilen auf der Oberfläche (nicht im Volumen); `Bones` verteilt längengewichtet auf den Knochensegmenten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | Zieht einen Punkt. | `rng`: Zufallsstrom<br>`out`: Ziel für `x y z` (Länge mindestens 3) | – | – |
| `static void requirePositive(float v, String name)` | – | `v`<br>`name` | – | – |
| `static void put(float[] out, double x, double y, double z)` | – | `out`<br>`x`<br>`y`<br>`z` | – | – |
| `static int pick(double[] cumulative, float u)` | – | `cumulative`<br>`u` | – | – |

## `EmitterShapeModule.Bones`

```text
static final record EmitterShapeModule.Bones implements EmitterShapeModule
```

Knochensegmente eines Skeletts; die Segmente werden bei jedem Zug neu abgefragt und folgen so der Pose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segments` | `Supplier<float[]>` | liefert je Knochen `x0 y0 z0 x1 y1 z1` relativ zum Emitter-Ursprung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bones(Supplier<float[]> segments)` | Prüft die Quelle. | `segments`: Segmentquelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | – | `rng`<br>`out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Supplier<float[]> segments()` | – | – | – | – |

## `EmitterShapeModule.Box`

```text
static final record EmitterShapeModule.Box implements EmitterShapeModule
```

Oberfläche eines achsparallelen Quaders um den Ursprung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `halfX` | `float` | halbe Breite |
| `halfY` | `float` | halbe Höhe |
| `halfZ` | `float` | halbe Tiefe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(float halfX, float halfY, float halfZ)` | Prüft die Maße. | `halfX`: halbe Breite<br>`halfY`: halbe Höhe<br>`halfZ`: halbe Tiefe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | – | `rng`<br>`out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float halfX()` | – | – | – | – |
| `float halfY()` | – | – | – | – |
| `float halfZ()` | – | – | – | – |

## `EmitterShapeModule.Cone`

```text
static final record EmitterShapeModule.Cone implements EmitterShapeModule
```

Mantelfläche eines Kegels mit Spitze im Ursprung und Achse `+Y`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radius` | `float` | Radius der Grundfläche |
| `height` | `float` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cone(float radius, float height)` | Prüft die Maße. | `radius`: Radius<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | – | `rng`<br>`out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float radius()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `EmitterShapeModule.MeshSurface`

```text
static final class EmitterShapeModule.MeshSurface implements EmitterShapeModule
```

Oberfläche eines Dreiecksnetzes, nach Dreiecksfläche gewichtet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshSurface(float[] vertices, int[] indices)` | Erstellt die Form (Daten werden kopiert). | `vertices`: Ecken als `x y z`<br>`indices`: Dreiecke als Eckenindizes | `IllegalArgumentException`: bei leerem Netz, falschen Längen oder Gesamtfläche 0 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | – | `rng`<br>`out` | – | – |

## `EmitterShapeModule.Point`

```text
static final record EmitterShapeModule.Point implements EmitterShapeModule
```

Alle Partikel im Ursprung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point()` | – | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | – | `rng`<br>`out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |

## `EmitterShapeModule.Sphere`

```text
static final record EmitterShapeModule.Sphere implements EmitterShapeModule
```

Kugeloberfläche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radius` | `float` | Radius |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sphere(float radius)` | Prüft den Radius. | `radius`: Radius | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | – | `rng`<br>`out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float radius()` | – | – | – | – |

## `EmitterShapeModule.Torus`

```text
static final record EmitterShapeModule.Torus implements EmitterShapeModule
```

Torusoberfläche um die `Y`-Achse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `major` | `float` | Abstand Ursprung zur Röhrenmitte |
| `minor` | `float` | Röhrenradius (`<= major`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Torus(float major, float minor)` | Prüft die Radien. | `major`: Hauptradius<br>`minor`: Röhrenradius | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(VfxRandomStream rng, float[] out)` | – | `rng`<br>`out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float major()` | – | – | – | – |
| `float minor()` | – | – | – | – |

## `FluidParticleBridge`

```text
final class FluidParticleBridge
```

Lässt Partikel mit dem Geschwindigkeitsfeld eines `FluidSim2D` mitgleiten (`#1546`). Die Geschwindigkeit wird an der Partikelposition bilinear abgetastet (`FluidSim2D#velocity`) und per Euler-Schritt integriert. Positionen liegen interleaviert als `x0, y0, x1, y1 …` in Zellen. Dies ist die CPU-Referenz der Kopplung; die Abtastung im GPU-Partikel-Shader ist nicht Teil dieser Klasse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FluidParticleBridge(FluidSim2D fluid)` | Erstellt die Kopplung an ein Fluid. | `fluid`: Quelle der Geschwindigkeiten | `NullPointerException`: bei `fluid == null` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advect(float[] positions, float dt)` | Integriert alle Partikel um einen Zeitschritt. | `positions`: interleavierte Positionen in Zellen, wird in place aktualisiert<br>`dt`: Sekunden (`> 0`) | – | `IllegalArgumentException`: bei ungerader Länge oder `dt <= 0` |

## `FluidSim2D`

```text
final class FluidSim2D
```

2D-Euler-Fluid- und Rauch-Simulation auf einem geschlossenen, versetzten (MAC-)Gitter (`#1442`). Ein `step(float)` führt nacheinander aus: Wirbelverstärkung (Curl-Vorticity-Confinement), semi-Lagrange-Advektion der Geschwindigkeit, Druckprojektion mit Jacobi-Iterationen und Advektion der Dichte. Die Dichte wird in Flussform (Donor-Cell) transportiert: jeder Fluss verlässt eine Zelle und betritt genau die Nachbarzelle, Wandflächen haben Fluss 0. Damit bleibt die Gesamtdichte bis auf Rundung erhalten, ohne nachträgliches Umskalieren. Teilschritte halten die Courant-Zahl je Fläche unter `{@value #MAX_COURANT}`, dadurch wird die Dichte nie negativ. Längeneinheit ist eine Zelle. Nicht thread-sicher; `step` ist allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_COURANT` | `float` | `0.2` | Größte Courant-Zahl je Fläche im Dichtetransport. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FluidSim2D(int width, int height, int iterations, float vorticity)` | Erstellt das Gitter. | `width`: Zellen in X (`>= 4`)<br>`height`: Zellen in Y (`>= 4`)<br>`iterations`: Jacobi-Iterationen je Schritt<br>`vorticity`: Stärke der Wirbelverstärkung (`0` = aus) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addDensity(int x, int y, float amount)` | Fügt einer Zelle Dichte hinzu. | `x`: Spalte<br>`y`: Zeile<br>`amount`: Menge (`>= 0`) | – | – |
| `void addVelocity(int x, int y, float du, float dv)` | Beschleunigt die vier Flächen einer Zelle (Wandflächen bleiben 0). | `x`: Spalte<br>`y`: Zeile<br>`du`: Änderung in X (Zellen je Sekunde)<br>`dv`: Änderung in Y (Zellen je Sekunde) | – | – |
| `void step(float dt)` | Rechnet einen Zeitschritt. | `dt`: Sekunden (`> 0`) | – | – |
| `double totalDensity()` | Summe aller Zelldichten. | – | Gesamtdichte | – |
| `float density(int x, int y)` | Dichte einer Zelle. | `x`: Spalte<br>`y`: Zeile | Dichte | – |
| `void velocity(float px, float py, float[] out)` | Geschwindigkeit an beliebiger Stelle, bilinear auf dem versetzten Gitter abgetastet (`#1546`). | `px`: Position in Zellen, X (außerhalb des Gitters geklemmt)<br>`py`: Position in Zellen, Y (außerhalb des Gitters geklemmt)<br>`out`: Ziel mit mindestens zwei Werten: `[0]` = u, `[1]` = v in Zellen je Sekunde | – | – |
| `float maxDivergence()` | Größter Betrag der Divergenz über alle Zellen (Maß für die Inkompressibilität). | – | maximale Divergenz je Sekunde | – |
| `void writeTexture(FloatBuffer out)` | Schreibt die Echtzeit-Textur: je Zelle `(u, v, dichte, curl)` als RGBA32F, zeilenweise. | `out`: Ziel mit mindestens `4 · width · height` freien Werten (Position rückt weiter) | – | – |

## `FoliageBendField`

```text
final class FoliageBendField
```

Weltverfolgende Offset-Textur für Büsche und Wasserpflanzen, die beim Durchlaufen wegbiegen (`#1521`). Die Textur hat einen Ursprung in Weltkoordinaten. `setOrigin` verschiebt das Fenster; bewegt sich der Ursprung um ganze Zellen, werden die Werte um die gleiche Zahl Zellen mitverschoben, neue Zellen starten bei 0. `stamp` setzt einen gerichteten Gauß-Abdruck (Fußzone) mit Stärke und Richtung. `update` lässt jede Zelle exponentiell zurückfedern: `v(t) = v0 · exp(−t / tau)`. Das gilt auch nach dem Verlassen des Feldes, weil der Zerfall unabhängig von neuem Abdruck läuft. Die Klasse ist nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FoliageBendField(int width, int height, float cellSize, float decayTime)` | Erstellt das Feld. | `width`: Zellen in X (`> 0`)<br>`height`: Zellen in Y (`> 0`)<br>`cellSize`: Kantenlänge einer Zelle in Welteinheiten (`> 0`)<br>`decayTime`: Federzeitkonstante `tau` in Sekunden (`> 0`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOrigin(float worldX, float worldY)` | Setzt den Weltursprung des Fensters und verschiebt die Werte entsprechend. | `worldX`: Weltposition X der linken Kante<br>`worldY`: Weltposition Y der oberen Kante | – | – |
| `void stamp(float worldX, float worldY, float dirX, float dirY, float radius, float strength)` | Setzt einen gerichteten Abdruck an einer Weltposition. | `worldX`: Weltposition X der Fußzone<br>`worldY`: Weltposition Y der Fußzone<br>`dirX`: Richtung X (wird normiert)<br>`dirY`: Richtung Y (wird normiert)<br>`radius`: Radius in Welteinheiten (`> 0`)<br>`strength`: Stärke in Welteinheiten (`>= 0`) | – | – |
| `void update(float dt)` | Lässt alle Werte um `exp(−dt / tau)` zurückfedern. | `dt`: Zeitschritt in Sekunden (`>= 0`) | – | – |
| `float bendX(int x, int y)` | Liefert die X-Verschiebung einer Zelle. | `x`: Zelle X<br>`y`: Zelle Y | Verschiebung in Welteinheiten | – |
| `float bendY(int x, int y)` | Liefert die Y-Verschiebung einer Zelle. | `x`: Zelle X<br>`y`: Zelle Y | Verschiebung in Welteinheiten | – |
| `float originX()` | Liefert den Weltursprung des Fensters. | – | X-Koordinate der linken Kante | – |

## `FrostCreepPass`

```text
final class FrostCreepPass
```

Vereisungs-Vignette, die von den Bildschirmrändern zur Mitte wächst (`#1577`). Jeder Pixel erhält eine Schwelle `t = 0,8 · r + 0,2 · n`: `r` ist der normierte Abstand zum nächsten Rand (0 am Rand, 1 in der Mitte), `n` ein fraktales Rauschen als Maske. Die Eisdeckung ist `clamp((p − t + w) / w, 0, 1)` mit Fortschritt `p` in `[0, 1]` und weicher Kante `w`. Bei `p = 0` ist die Mitte frei, bei `p = 1` vollständig bedeckt; die gedeckten Mengen wachsen mit `p` monoton. Dies ist die CPU-Referenz; der Shader-Pass ist nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EDGE` | `float` | `0.05` | Weite der weichen Kante in Schwellenwerten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrostCreepPass(int width, int height, int seed)` | Erstellt den Pass und berechnet die Schwellenmaske. | `width`: Breite in Pixeln (`>= 1`)<br>`height`: Höhe in Pixeln (`>= 1`)<br>`seed`: Seed des Rauschens | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setProgress(float value)` | Setzt den Fortschritt der Vereisung. | `value`: Fortschritt in `[0, 1]` | – | `IllegalArgumentException`: außerhalb von `[0, 1]` |
| `float coverage(int x, int y)` | Eisdeckung eines Pixels. | `x`: Spalte<br>`y`: Zeile | Deckung in `[0, 1]` | `IndexOutOfBoundsException`: bei Koordinaten außerhalb des Bildes |

## `GpuBoidsPass`

```text
final class GpuBoidsPass
```

Schwarm-Simulation nach Reynolds mit Separation, Alignment und Cohesion über ein räumliches Gitter (`#1548`). Nachbarn werden über ein gleichmäßiges Gitter mit Zellgröße gleich dem Wahrnehmungsradius gesucht, daher nur die 3×3 benachbarten Zellen je Individuum. Der Bereich ist beschränkt; Individuen prallen an den Rändern ab. Die Klasse ist die CPU-Referenz des Schwarm-Schritts. Der Compute-Shader-Pfad mit Spatial-Grid auf der GPU ist nicht enthalten: der Zielwert (20.000 Individuen, unter 1,2 ms je Frame) ist auf GL 4.1 nicht belegbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuBoidsPass(int count, float size, float radius, float maxSpeed, long seed)` | Erstellt einen Schwarm mit gleichmäßig verteilten Startpositionen und Richtungen. | `count`: Individuenzahl (`>= 1`)<br>`size`: Kantenlänge des quadratischen Bereichs (`> 0`)<br>`radius`: Wahrnehmungsradius (`> 0`)<br>`maxSpeed`: Höchstgeschwindigkeit (`> 0`)<br>`seed`: Startwert der Anordnung | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(float dt)` | Rechnet einen Schritt mit Standardgewichten (Separation 1.5, Alignment 1.0, Cohesion 1.0). | `dt`: Sekunden (`> 0`) | – | `IllegalArgumentException`: bei `dt <= 0` |
| `float polarization()` | Polarisation des Schwarms: Länge des mittleren Geschwindigkeitsvektors geteilt durch die mittlere Geschwindigkeit. | – | Wert in `[0, 1]`; `1` heißt vollständig gleich ausgerichtet | – |
| `int count()` | Anzahl der Individuen. | – | Individuenzahl | – |
| `void position(int index, float[] out)` | Position eines Individuums. | `index`: Index von `0` bis `count - 1`<br>`out`: Ziel mit zwei Werten: X, Y | – | `IndexOutOfBoundsException`: bei ungültigem Index |

## `GpuEmitterExecutor`

```text
final class GpuEmitterExecutor implements AutoCloseable
```

Führt den Modul-Stack eines Emitters auf der GPU aus (`#4842`), als OpenGL-4.1-Ersatzweg. `updateShader(EmitterAsset)` übersetzt die Module in einen Transform-Feedback-Vertex-Shader (nur vorhandene Module erzeugen Code). Die Attribute liegen als getrennte Puffer vor (`posAge = xyz + Alter 0..1`, `velInvLife = xyz + 1/Lebensdauer`) und werden zwischen zwei Puffersätzen getauscht. Tote Plätze (Alter `>= 1`) werden in einem umlaufenden Spawn-Fenster neu belegt; trifft das Fenster auf lebende Plätze, entfällt dieser Spawn. Compute-Kernel und eine echte Dead-List gibt es unter OpenGL 4.1 nicht. `update(float)` ist allokationsfrei. GPU-Aufrufe gehen an das `ParticleDevice`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuEmitterExecutor(EmitterAsset asset, int capacity, ParticleDevice device)` | Übersetzt den Emitter und legt die Puffer auf dem Gerät an. | `asset`: Emitter<br>`capacity`: Partikelplätze<br>`device`: GPU-Gerät (wird mit dem Executor geschlossen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String updateShader(EmitterAsset asset)` | Übersetzt den Modul-Stack in den Update-Shader (ohne GL-Kontext nutzbar). | `asset`: Emitter | GLSL-Quelltext | – |
| `void update(float dt)` | Simuliert einen Schritt vollständig auf der GPU. | `dt`: Sekunden | – | – |
| `int capacity()` | Partikelplätze. | – | Kapazität | – |
| `void close()` | – | – | – | – |

## `GpuParticleBackend`

```text
interface GpuParticleBackend
```

Schnittstelle zur GPU-Partikelsimulation für `VfxWorld` (`#4826`). `VfxWorld` reserviert je GPU-Instanz einen Slot, übergibt je Frame die erlaubte Partikelobergrenze (Budget-Zuteilung) und die Anzahl neu zu erzeugender Partikel und reicht alle Dispatches am Frame-Ende mit `submitFrame()` ein. Eine echte Implementierung würde Compute-Shader auf einem Render-Backend aufzeichnen; `HeadlessGpuParticleBackend` ist die headless Referenz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void allocate(int slot, int capacity)` | Reserviert Speicher für einen Instanz-Slot. | `slot`: Slot<br>`capacity`: maximale Partikel | – | – |
| `void dispatch(int slot, int spawnCount, int maxAlive, float dt, float meanLifetime)` | Zeichnet die Simulation eines Slots für einen Frame auf. | `slot`: Slot<br>`spawnCount`: neu zu erzeugende Partikel<br>`maxAlive`: zugeteilte Obergrenze (überzählige Partikel werden verworfen)<br>`dt`: Zeitschritt in Sekunden<br>`meanLifetime`: mittlere Lebensdauer in Sekunden | – | – |
| `int aliveCount(int slot)` | Liefert die Partikelanzahl eines Slots nach dem letzten Dispatch. | `slot`: Slot | lebende Partikel | – |
| `void release(int slot)` | Gibt einen Slot frei. | `slot`: Slot | – | – |
| `void submitFrame()` | Reicht alle Dispatches des Frames ein. | – | – | – |

## `GpuParticleSimulator`

```text
final class GpuParticleSimulator implements AutoCloseable
```

GPU-Partikelsystem mit Ping-Pong-Simulation und indirektem Draw (`#1441`), als OpenGL-4.1-Ersatzweg. Die Simulation übernimmt `GpuEmitterExecutor` (Transform-Feedback statt SSBO/Compute), gezeichnet wird vom `ParticleDevice` (OpenGL: `glDrawArraysIndirect`). Nicht umgesetzt: SSBO/Compute, Bitonic-Sort (die Partikel werden unsortiert gezeichnet, passend für additives Blending) und Vulkan. `step(float)` und `draw()` allokieren nichts auf dem Java-Heap.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CAPACITY` | `int` | `500000` | Standard-Partikelzahl. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuParticleSimulator(EmitterAsset asset, int capacity, ParticleDevice device)` | Erstellt das System. | `asset`: Emitter; Positionen werden direkt als Clip-Koordinaten gezeichnet<br>`capacity`: Partikelplätze<br>`device`: GPU-Gerät (wird mit dem System geschlossen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(float dt)` | Simuliert einen Schritt. | `dt`: Sekunden | – | – |
| `void draw()` | Zeichnet alle lebenden Partikel als Punkte. | – | – | – |
| `void close()` | – | – | – | – |

## `GrayScottFxPass`

```text
final class GrayScottFxPass
```

Gray-Scott-Reaktions-Diffusions-Shader für Ausbreitung von Frost, Kristallen oder Gift (`#1520`). Zwei Stoffe `u` und `v` reagieren nach `u + 2v → 3v` und werden über ein 9-Punkte-Laplace diffundiert. Die Zuführungsrate `feed` und die Abbaurate `kill` steuern das Muster: Flecken, Labyrinthe oder Korallen. Die Diffusionskonstanten sind fest `Du = 0.16` und `Dv = 0.08`, der Zeitschritt ist `1`. Die Werte werden nach jedem Schritt auf `[0, 1]` begrenzt. Die Felder sind toroidal begrenzt, Ränder schließen sich also. Die Klasse ist nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GrayScottFxPass(int width, int height, float feed, float kill)` | Erstellt die Reaktion mit gleichmäßigem Anfangszustand `u = 1, v = 0`. | `width`: Zellen in X (`>= 3`)<br>`height`: Zellen in Y (`>= 3`)<br>`feed`: Zuführungsrate (`0..0.1`)<br>`kill`: Abbaurate (`0..0.1`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void seed(int cx, int cy, int radius)` | Setzt einen Keim: in einer Scheibe wird `v` aktiviert. | `cx`: Zentrum X<br>`cy`: Zentrum Y<br>`radius`: Radius in Zellen (`>= 1`) | – | – |
| `void step()` | Führt einen Simulationsschritt aus. | – | – | – |
| `float v(int x, int y)` | Liefert den Stoff `v` einer Zelle. | `x`: Zelle X<br>`y`: Zelle Y | Konzentration im Bereich `[0, 1]` | – |
| `float u(int x, int y)` | Liefert den Stoff `u` einer Zelle. | `x`: Zelle X<br>`y`: Zelle Y | Konzentration im Bereich `[0, 1]` | – |
| `double varianceOfV()` | Berechnet die Varianz von `v` als Maß für die Strukturiertheit des Musters. | – | Varianz über alle Zellen | – |

## `HeadlessGpuParticleBackend`

```text
final class HeadlessGpuParticleBackend implements GpuParticleBackend
```

Headless Referenz des `GpuParticleBackend` (`#4826`). Simuliert keine Einzelpartikel, sondern führt je Slot die Partikelanzahl analytisch fort (exponentieller Zerfall mit der mittleren Lebensdauer, plus Spawns, geklemmt auf die Zuteilung; ohne Spawns länger als die doppelte mittlere Lebensdauer gilt der Slot als leer) und zählt Dispatches und eingereichte Frames. Allokationsfrei nach dem Wachsen der Slot-Tabellen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadlessGpuParticleBackend()` | Erstellt das Backend. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void allocate(int slot, int cap)` | – | `slot`<br>`cap` | – | – |
| `void dispatch(int slot, int spawnCount, int maxAlive, float dt, float meanLifetime)` | – | `slot`<br>`spawnCount`<br>`maxAlive`<br>`dt`<br>`meanLifetime` | – | – |
| `int aliveCount(int slot)` | – | `slot` | – | – |
| `void release(int slot)` | – | `slot` | – | – |
| `void submitFrame()` | – | – | – | – |
| `long dispatchCount()` | Liefert die Anzahl aufgezeichneter Dispatches. | – | Dispatches | – |
| `long submittedFrames()` | Liefert die Anzahl eingereichter Frames. | – | Frames | – |

## `ImmersedBoundaryFluid`

```text
final class ImmersedBoundaryFluid
```

Bidirektionale Kopplung eines bewegten Rechtecks (Charakter, Requisite) an ein `FluidSim2D` (`#1612`). Zellen, deren Mittelpunkt im Rechteck liegt, werden mit einem Anteil `min(1, Kopplung · dt)` auf die Geschwindigkeit des Rechtecks gezogen. Die Änderung wird dem Fluid als Impuls zugefügt; der Gegenimpuls verändert die Geschwindigkeit des Rechtecks mit `Δv = −Σ Δu / Masse`. Strömt das Wasser schneller als das Rechteck, wird es also mitgerissen, und das Wasser in der Körperzone wird abgebremst. Die Klasse ist die CPU-Referenz über das Gitter; die Wirbelbildung an einem Sprite im GPU-Pfad ist nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImmersedBoundaryFluid(FluidSim2D fluid, int gridWidth, int gridHeight, float x, float y, float halfWidth, float halfHeight, float mass, float coupling)` | Erstellt die Kopplung. | `fluid`: das gekoppelte Fluid<br>`gridWidth`: Gitterbreite in Zellen (muss zur Fluidgröße passen)<br>`gridHeight`: Gitterhöhe in Zellen (muss zur Fluidgröße passen)<br>`x`: Mittelpunkt X des Rechtecks in Zellen<br>`y`: Mittelpunkt Y des Rechtecks in Zellen<br>`halfWidth`: halbe Breite in Zellen (`> 0`)<br>`halfHeight`: halbe Höhe in Zellen (`> 0`)<br>`mass`: Masse des Rechtecks (`> 0`)<br>`coupling`: Kopplungsrate je Sekunde (`> 0`) | `NullPointerException`: bei `fluid == null`<br>`IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(float dt)` | Rechnet einen Schritt: Kopplung in beide Richtungen, dann Fluid-Schritt, dann Bewegung des Rechtecks. | `dt`: Sekunden (`> 0`) | – | `IllegalArgumentException`: bei `dt <= 0` |
| `float x()` | Mittelpunkt des Rechtecks in X. | – | X in Zellen | – |
| `float y()` | Mittelpunkt des Rechtecks in Y. | – | Y in Zellen | – |
| `float vx()` | Geschwindigkeit des Rechtecks in X. | – | Zellen je Sekunde | – |
| `float vy()` | Geschwindigkeit des Rechtecks in Y. | – | Zellen je Sekunde | – |

## `LayeredFogVolume`

```text
final class LayeredFogVolume
```

Schichtweise geraymarchter 2D-Nebel mit Perlin-artigem Scroll und lokaler Lichtfärbung (`#1547`). Jede Schicht trägt eine Dichte aus fraktalem Wert-Rauschen (`VfxNoise#fbm`), die mit der Zeit horizontal verschoben wird. Der Nebel wird von der nächsten zur fernsten Schicht durchlaufen: je Schicht wird Streulicht `T · (1 − e^(−σ))` mit der Streufarbe dieser Schicht addiert und `T` mit `e^(−σ)` multipliziert. Die Streufarbe mischt die Grundfarbe `(0.35, 0.5, 0.9)` mit jeder Punktlichtfarbe nach `a = Σ Intensität / (1 + (Abstand / Radius)²)`, begrenzt auf `[0, 1]`. Der Abstand enthält den Schichtabstand, fernere Schichten werden also schwächer gefärbt. `render(float[])` ist die CPU-Referenz; ein GPU-Pfad ist nicht Teil dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LAYER_SPACING` | `float` | `2.0` | Schichtabstand in Pixeln für die Lichtdistanz. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LayeredFogVolume(int width, int height, int layers)` | Erstellt den Nebelkörper. | `width`: Breite in Pixeln (`>= 1`)<br>`height`: Höhe in Pixeln (`>= 1`)<br>`layers`: Anzahl der Schichten (`>= 1`) | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addLight(LayeredFogVolume.Light light)` | Fügt ein Punktlicht hinzu. | `light`: Licht | – | `NullPointerException`: bei `light == null` |
| `void setTime(float seconds)` | Setzt die Zeit für den Scroll des Rauschens. | `seconds`: Zeit in Sekunden (`>= 0`) | – | `IllegalArgumentException`: bei negativer oder nicht endlicher Zeit |
| `void render(float[] rgbOut)` | Rendert den Nebel als lineare RGB-Werte. | `rgbOut`: Ziel mit mindestens `3 · width · height` Werten, zeilenweise | – | `IllegalArgumentException`: bei zu kleinem Ziel |

## `LayeredFogVolume.Light`

```text
static final record LayeredFogVolume.Light
```

Ein Punktlicht in der Ebene der Schicht 0.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | X-Position in Pixeln |
| `y` | `float` | Y-Position in Pixeln |
| `r` | `float` | Rotanteil der Lichtfarbe |
| `g` | `float` | Grünanteil der Lichtfarbe |
| `b` | `float` | Blauanteil der Lichtfarbe |
| `radius` | `float` | Reichweite (`> 0`) |
| `intensity` | `float` | Stärke (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(float x, float y, float r, float g, float b, float radius, float intensity)` | Prüft die Wertebereiche. | `x`<br>`y`<br>`r`<br>`g`<br>`b`<br>`radius`<br>`intensity` | `IllegalArgumentException`: bei nicht endlichen Werten, `radius <= 0` oder `intensity < 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float radius()` | – | – | – | – |
| `float intensity()` | – | – | – | – |

## `LifetimeCurveModule`

```text
final record LifetimeCurveModule
```

Partikelattribute über die Lebenszeit (`#4845`): Farbe als Gradient, Größe, Rotation und Geschwindigkeit als Bezier-Kurven. Jedes Attribut hat einen Zufallsbereich aus zwei Kurven; jedes Partikel zieht beim Entstehen einen festen Mischwert `0..1` zwischen `min` und `max`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `color` | `LifetimeCurveModule.ColorRange` | Farbe (ersetzt Start-/Endfarbe des Emitters) |
| `size` | `LifetimeCurveModule.Range` | Faktor auf die Startgröße |
| `rotation` | `LifetimeCurveModule.Range` | Drehwinkel in Radiant |
| `speed` | `LifetimeCurveModule.Range` | Faktor auf die Geschwindigkeit bei der Positionsintegration |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LifetimeCurveModule(LifetimeCurveModule.ColorRange color, LifetimeCurveModule.Range size, LifetimeCurveModule.Range rotation, LifetimeCurveModule.Range speed)` | Prüft die Bestandteile. | `color`: Farbe<br>`size`: Größe<br>`rotation`: Rotation<br>`speed`: Geschwindigkeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void color(float t, float blend, float[] out, int offset, float[] scratch)` | Wertet die Farbe eines Partikels aus. | `t`: normierte Lebenszeit<br>`blend`: Mischwert des Partikels<br>`out`: Ziel für `r g b a`<br>`offset`: Startindex<br>`scratch`: Hilfspuffer der Länge 4 | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LifetimeCurveModule.ColorRange color()` | – | – | – | – |
| `LifetimeCurveModule.Range size()` | – | – | – | – |
| `LifetimeCurveModule.Range rotation()` | – | – | – | – |
| `LifetimeCurveModule.Range speed()` | – | – | – | – |

## `LifetimeCurveModule.ColorRange`

```text
static final record LifetimeCurveModule.ColorRange
```

Zufallsbereich zweier Gradienten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `min` | `ColorGradient` | Gradient bei Mischwert 0 |
| `max` | `ColorGradient` | Gradient bei Mischwert 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorRange(ColorGradient min, ColorGradient max)` | Prüft die Gradienten. | `min`: unterer Gradient<br>`max`: oberer Gradient | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LifetimeCurveModule.ColorRange of(ColorGradient gradient)` | Bereich ohne Streuung. | `gradient`: Gradient | Bereich | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ColorGradient min()` | – | – | – | – |
| `ColorGradient max()` | – | – | – | – |

## `LifetimeCurveModule.Range`

```text
static final record LifetimeCurveModule.Range
```

Zufallsbereich zweier Kurven.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `min` | `BezierCurve` | Kurve bei Mischwert 0 |
| `max` | `BezierCurve` | Kurve bei Mischwert 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Range(BezierCurve min, BezierCurve max)` | Prüft die Kurven. | `min`: untere Kurve<br>`max`: obere Kurve | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LifetimeCurveModule.Range of(BezierCurve curve)` | Bereich ohne Streuung. | `curve`: Kurve | Bereich | – |
| `float evaluate(float t, float blend)` | Wertet den Bereich aus. | `t`: normierte Lebenszeit<br>`blend`: Mischwert des Partikels | Wert | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `BezierCurve min()` | – | – | – | – |
| `BezierCurve max()` | – | – | – | – |

## `LightningArcVfx`

```text
final class LightningArcVfx
```

Prozeduraler Blitz zwischen zwei Ankerpunkten mit Midpoint-Displacement und HDR-Halo (`#1477`). Die Mittellinie entsteht rekursiv: Jeder Teilabschnitt erhält seinen Mittelpunkt, der senkrecht zur Strecke um eine Zufallsgröße verschoben wird. Die Amplitude halbiert sich je Stufe. Anfangs- und Endpunkt bleiben exakt erhalten, und alle Punkte liegen höchstens `2 · amplitude` neben der Verbindungsstrecke, sodass kein Überhang entsteht. `rasterizeHdr` zeichnet einen harten Kern (Helligkeit `1 + haloGain`) und einen weichen Halo (Gauß-Abfall, Helligkeit bis `haloGain`) als HDR-Intensität. Die Klasse ist zustandslos.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] generate(float x0, float y0, float x1, float y1, float amplitude, int depth, long seed)` | Erzeugt die Blitz-Mittellinie. | `x0`: Startpunkt X<br>`y0`: Startpunkt Y<br>`x1`: Endpunkt X<br>`y1`: Endpunkt Y<br>`amplitude`: Versatz der ersten Stufe (`>= 0`)<br>`depth`: Rekursionstiefe (`0..16`); ergibt `2^depth` Teilstrecken<br>`seed`: Seed für die Verschiebungen | Paare `(x, y)` vom Start zum Ende, Länge `2 * (2^depth + 1)` | `IllegalArgumentException`: bei ungültigen Parametern |
| `static void rasterizeHdr(float[] polyline, float coreRadius, float haloRadius, float haloGain, int width, int height, float[] out)` | Zeichnet Kern und Halo des Blitzes als HDR-Intensität in einen Puffer. | `polyline`: Mittellinie aus `generate`, mindestens zwei Punkte<br>`coreRadius`: Radius des harten Kerns in Pixeln (`>= 0`)<br>`haloRadius`: Halbwertsradius des Halos in Pixeln (`> 0`)<br>`haloGain`: Helligkeit des Halos im Zentrum (`>= 0`)<br>`width`: Breite des Puffers<br>`height`: Höhe des Puffers<br>`out`: Intensitäten, Länge `width * height`; wird vorher auf 0 gesetzt | – | `IllegalArgumentException`: bei ungültigen Parametern |

## `LitSmokeFluid2D`

```text
final class LitSmokeFluid2D
```

Richtungsabhängige Beleuchtung eines 2D-Dichtefeldes mit Selbstabschattung (`#1519`). Für jede Zelle wird die optische Tiefe `tau` entlang der Strecke zur Lichtquelle integriert: `tau = absorption · Σ dichte · Schritt`. Die direkte Helligkeit ist `exp(−tau)`, sodass der Kern einer dichten Wolke dunkel bleibt und die lichtzugewandte Außenkante hell. Zusätzlich leuchten Konturen, deren Dichtegradient zum Licht zeigt, mit `rimGain`. Die Dichte wird als Feld `width · height` übergeben, beispielsweise aus `FluidSim2D`. Das Ergebnis ist eine RGB-Helligkeit je Zelle. Die Klasse ist zustandslos.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LitSmokeFluid2D(float absorption, int lightSteps, float rimGain)` | Erstellt den Beleuchter. | `absorption`: Absorptionsdichte je Zelle (`> 0`)<br>`lightSteps`: Schritte der Lichtmarschierung (`>= 2`)<br>`rimGain`: Zusatzhelligkeit lichtzugewandter Konturen (`>= 0`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void shade(float[] density, int width, int height, float lightX, float lightY, float[] rgbOut)` | Beleuchtet das Dichtefeld. | `density`: Dichte je Zelle, Länge `width * height`, Werte `>= 0`<br>`width`: Breite des Feldes<br>`height`: Höhe des Feldes<br>`lightX`: Lichtposition X in Zellen<br>`lightY`: Lichtposition Y in Zellen<br>`rgbOut`: Ziel mit drei Floats je Zelle, Länge `width * height * 3` | – | `IllegalArgumentException`: bei falschen Längen |

## `NightSkyShader`

```text
final class NightSkyShader
```

Prozeduraler Nachthimmel mit Nebel, funkelnden Sternen und gelegentlichen Meteoren (`#1578`). Alles wird als Funktion der Weltkoordinate berechnet: Sterne liegen in Zellen mit fester Größe und einem Hash je Zelle, der Nebel ist Rauschen über die Welt, Meteore sind an die Weltkoordinate und die Periode der Zeit gebunden. Weil keine Textur gekachelt wird, entstehen beim Endlos-Scroll keine Wiederholungs- oder Nahtartefakte. Der Scroll ist ganzzahlig in Pixeln, damit Verschiebungen exakt sind. Dies ist die CPU-Referenz; der Vollbild-Shader ist nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CELL` | `int` | `16` | Kantenlänge der Sternzellen in Pixeln. |
| `NEBULA_SCALE` | `int` | `128` | Skala des Nebelrauschens in Pixeln; ein Vielfaches davon ist ein exakter Scroll-Schritt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NightSkyShader(int seed)` | Erstellt den Himmel. | `seed`: Seed für Sterne, Nebel und Meteore | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int scrollX, int scrollY, float time, int width, int height, float[] rgbOut)` | Rendert einen Ausschnitt des Himmels. | `scrollX`: horizontaler Scroll in Pixeln (ganzzahlig)<br>`scrollY`: vertikaler Scroll in Pixeln (ganzzahlig)<br>`time`: Zeit in Sekunden (`>= 0`)<br>`width`: Breite in Pixeln (`>= 1`)<br>`height`: Höhe in Pixeln (`>= 1`)<br>`rgbOut`: Ziel mit mindestens `3 · width · height` Werten, zeilenweise | – | `IllegalArgumentException`: bei ungültigen Größen oder Zeit |

## `OpticalFlowFlipbook`

```text
final class OpticalFlowFlipbook
```

Bewegungskompensierte Zwischenbilder für Flipbook-Sprite-Sheets (`#1481`). Die Bewegung zwischen zwei Bildern wird blockweise per Block-Matching (Summe absoluter Differenzen) geschätzt. Jede Blockposition erhält einen Verschiebungsvektor `v` von A nach B. Ein Zwischenbild bei `t` setzt zwei Rückwärtsprojektionen zusammen: `(1 − t) · A(x − t·v) + t · B(x + (1 − t)·v)`. Der Inhalt bewegt sich damit an der richtigen Stelle, statt sich als zwei überlagerte Geister zu zeigen wie bei einer einfachen Überblendung. Das Bild ist einkanalig (Helligkeit, Alpha oder ein beliebiger Skalar), Abtastung ist bilinear mit Randklemmung. Eine Zeitlupe mit `0.2x` entspricht Zwischenbildern bei `t = 0.2`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpticalFlowFlipbook(int width, int height, int blockSize, int searchRadius)` | Erstellt den Schätzer für eine feste Bildgröße. | `width`: Breite in Pixeln (`> 0`)<br>`height`: Höhe in Pixeln (`> 0`)<br>`blockSize`: Blockgröße in Pixeln (`>= 2`)<br>`searchRadius`: Suchradius in Pixeln (`>= 1`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void estimate(float[] a, float[] b)` | Schätzt die Bewegung von Bild A nach Bild B. | `a`: Bild A, Länge `width * height`<br>`b`: Bild B, Länge `width * height` | – | `IllegalArgumentException`: bei falschen Längen |
| `void interpolate(float[] a, float[] b, float t, float[] out)` | Berechnet ein Zwischenbild. | `a`: Bild A<br>`b`: Bild B<br>`t`: Zeitpunkt zwischen 0 (A) und 1 (B)<br>`out`: Ziel derselben Länge | – | `IllegalArgumentException`: bei falschen Längen oder `t` außerhalb von \[0, 1\] |
| `float flowX(int x, int y)` | Liefert die geschätzte X-Verschiebung einer Pixelposition. | `x`: Pixel X<br>`y`: Pixel Y | Verschiebung in Pixeln von A nach B | – |
| `float flowY(int x, int y)` | Liefert die geschätzte Y-Verschiebung einer Pixelposition. | `x`: Pixel X<br>`y`: Pixel Y | Verschiebung in Pixeln von A nach B | – |

## `ParticleDevice`

```text
interface ParticleDevice extends AutoCloseable
```

GPU-Gerät hinter `GpuEmitterExecutor` und `GpuParticleSimulator` (`#1441`, `#4842`). `vfx` ist GL-frei; die OpenGL-Fassung ist `de.swfdtf.graphics.GlParticleDevice`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void create(String updateShader, int capacity)` | Übersetzt den Update-Shader und legt die Partikelpuffer an (alle Plätze tot). | `updateShader`: Quelltext aus `GpuEmitterExecutor#updateShader(EmitterAsset)`<br>`capacity`: Partikelplätze | – | – |
| `void dispatch(float dt, int spawnStart, int spawnCount, int seed)` | Simuliert einen Schritt. | `dt`: Sekunden<br>`spawnStart`: erster Platz des Spawn-Fensters<br>`spawnCount`: Länge des Spawn-Fensters<br>`seed`: Zufalls-Seed des Schritts | – | – |
| `void draw()` | Zeichnet alle lebenden Partikel. | – | – | – |
| `void readPositionAge(float[] out)` | Liest `xyz + Alter` je Platz zurück (Diagnose und Tests; blockiert). | `out`: Ziel mit `4 · capacity` Werten | – | – |
| `void close()` | – | – | – | – |

## `PersistentDecalBuffer`

```text
final class PersistentDecalBuffer
```

Weltverankerte Treffer-, Ruß- und Farbspritzer, gespeichert je Sektor (`#1591`). Die Welt ist in quadratische Sektoren geteilt. Ein Decal gehört zu dem Sektor, der seine Position enthält, und wird mit dem Entladen dieses Sektors vollständig freigegeben. Der Speicherbedarf ist damit die Summe der geladenen Decals und nicht die Zahl der je besuchten Sektoren. Je Sektor gibt es eine Obergrenze; ist sie erreicht, wird ein neues Decal verworfen. Dies ist die CPU-Referenz des Puffers: der Kachel-Overlay-Puffer auf der GPU und die Bindung an den Sektor-Lader sind nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BYTES_PER_DECAL` | `int` | `16` | Speicher je Decal in Bytes (Position, Radius und Farbe in Standardgrößen). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentDecalBuffer(float sectorSize, int maxDecalsPerSector)` | Erstellt den Puffer. | `sectorSize`: Kantenlänge eines Sektors (`> 0`)<br>`maxDecalsPerSector`: Obergrenze je Sektor (`>= 1`) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long sectorKey(int sx, int sy)` | Schlüssel eines Sektors aus seinen Indizes. | `sx`: Sektorindex X<br>`sy`: Sektorindex Y | eindeutiger Schlüssel | – |
| `int sectorOf(float coordinate)` | Sektorindex einer Weltkoordinate. | `coordinate`: Weltkoordinate | Sektorindex | – |
| `boolean stamp(float x, float y, float radius, int argb)` | Stempelt ein Decal in den Sektor seiner Position. | `x`: X-Position in der Welt<br>`y`: Y-Position in der Welt<br>`radius`: Radius (`> 0`)<br>`argb`: Farbe als ARGB | `true`, wenn das Decal gespeichert wurde; `false` bei erreichter Obergrenze | `IllegalArgumentException`: bei `radius <= 0` |
| `int unloadSector(long key)` | Gibt einen Sektor frei und entfernt alle seine Decals. | `key`: Schlüssel aus `sectorKey(int, int)` | Anzahl der entfernten Decals | – |
| `List<PersistentDecalBuffer.Decal> decals(long key)` | Decals eines geladenen Sektors. | `key`: Schlüssel aus `sectorKey(int, int)` | unveränderliche Kopie, leer bei nicht geladenem Sektor | – |
| `int loadedSectors()` | Anzahl der geladenen Sektoren mit mindestens einem Decal. | – | Sektorzahl | – |
| `int decalCount()` | Gesamtzahl der geladenen Decals. | – | Decal-Anzahl | – |
| `long memoryBytes()` | Speicherbedarf der geladenen Decals. | – | Bytes, ohne Zusatzaufwand der Verwaltungsstruktur | – |

## `PersistentDecalBuffer.Decal`

```text
static final record PersistentDecalBuffer.Decal
```

Ein Decal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | X-Position in der Welt |
| `y` | `float` | Y-Position in der Welt |
| `radius` | `float` | Radius (`> 0`) |
| `argb` | `int` | Farbe als ARGB |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decal(float x, float y, float radius, int argb)` | – | `x`<br>`y`<br>`radius`<br>`argb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float radius()` | – | – | – | – |
| `int argb()` | – | – | – | – |

## `PhotonCaustics2D`

```text
final class PhotonCaustics2D
```

Photonenstrahlen durch eine plankonvexe Glaslinse mit exakter Brechung an der Kugelfläche (`#1615`). Die Linse hat eine ebene Fläche bei `x = 0` und eine Kugelfläche mit Radius `R`, deren Scheitel bei `x = d` liegt (Mittelpunkt `(d − R, 0)`). Parallele Strahlen laufen entlang der x-Achse ein. Jeder Strahl wird an der Kugelfläche nach der vektoriellen Form des Snellius-Gesetzes gebrochen und mit der Achse geschnitten; so entsteht der Brennpunkt je Höhe. Als analytische Referenz gilt die Paraxial-Formel `f = d + R / (n − 1)`. Dies ist die CPU-Referenz der Strahlgeometrie: das Splatten auf dem Boden und dynamische Brechungskörper sind nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhotonCaustics2D(double refractiveIndex, double radius, double thickness)` | Erstellt die Linse. | `refractiveIndex`: Brechungsindex des Glases (`> 1`)<br>`radius`: Radius der Kugelfläche (`> 0`)<br>`thickness`: Abstand von der ebenen Fläche zum Scheitel (`>= 0`) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double paraxialFocus()` | Paraxialer Brennpunkt, gemessen von der Achsenmitte des ebenen Ursprungs. | – | `d + R / (n − 1)` | – |
| `double focusX(double height)` | Schnittpunkt des gebrochenen Strahls mit der Achse für einen einfallenden Strahl in Höhe `height`. | `height`: Höhe des einfallenden Strahls (`\|height\| < R`) | X-Position des Achsenschnitts | `IllegalArgumentException`: bei Höhe außerhalb der Kugelfläche oder Totalreflexion |

## `RefractionDistortionPass`

```text
final class RefractionDistortionPass
```

Screen-Space-2D-Brechung über eine Normal-Map (`#1472`). Jeder Pixel liest den Hintergrund an einer Stelle, die aus dem Brechungsgesetz von Snell folgt: Ein Strahl senkrecht zum Bild trifft auf die Normale `n = (nx, ny, nz)` und wird mit dem Verhältnis `eta = 1 / ior` gebrochen. Die Normal-Map speichert `(nx, ny)` je Pixel, `nz` folgt daraus mit `nz = sqrt(1 - nx² - ny²)`. Die seitliche Verschiebung der gebrochenen Richtung wird mit `strength` (Pixel) skaliert. Für `ior == 1` oder `strength == 0` wird der Hintergrund unverändert kopiert, das Ergebnis ist dann bit-identisch zur Eingabe. Der Hintergrund ist RGBA mit vier Floats je Pixel. Das Abtasten erfolgt bilinear mit Randklemmung. Die Klasse ist zustandslos.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(float[] background, float[] normals, int width, int height, float ior, float strength, float[] out)` | Berechnet das gebrochene Hintergrundbild. | `background`: RGBA-Hintergrund, vier Floats je Pixel, Länge `width * height * 4`<br>`normals`: Normal-Map als `(nx, ny)` je Pixel, Länge `width * height * 2`; Werte werden auf den Einheitskreis begrenzt<br>`width`: Breite in Pixeln (`> 0`)<br>`height`: Höhe in Pixeln (`> 0`)<br>`ior`: Brechungsindex des Mediums (`> 0`); `1` bedeutet keine Brechung<br>`strength`: Skalierung des Versatzes in Pixeln (`>= 0`)<br>`out`: Zielpuffer derselben Länge wie `background` | – | `IllegalArgumentException`: bei ungültigen Längen oder Parametern |

## `RibbonTrailMesh`

```text
final class RibbonTrailMesh
```

Glatte Catmull-Rom-Dreiecksbänder für Ribbon- und Schwert-Schlitz-Spuren (`#1476`). Die Mittellinie ist eine uniforme Catmull-Rom-Kurve durch die Kontrollpunkte, je Segment mit `subdivisions` Teilstücken. Die Querschnitte stehen senkrecht zur analytischen Tangente und sind konstant breit, bevor sie mit `taper` zum Ende hin schmaler werden. Jeder Querschnitt bildet ein linkes und ein rechtes Vertex. Die Normale wird nie gemittelt oder gespiegelt, deshalb kreuzen sich die Querschnitte nicht und es entstehen keine verdrehten Bow-Tie-Dreiecke, solange die Breite kleiner als der Krümmungsradius ist. Die Texturkoordinaten sind `u` (Bogenlänge mal `uvStretch`) und `v` (0 links, 1 rechts). Das Ergebnis ist ein Vertexarray mit vier Floats je Vertex `(x, y, u, v)` und ein Indexarray mit zwei Dreiecken je Teilstück.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RibbonTrailMesh build(float[] controlPoints, float width, float taper, float uvStretch, int subdivisions)` | Baut das Band aus Kontrollpunkten. | `controlPoints`: Kontrollpunkte als Paare `(x, y)`, mindestens zwei Punkte<br>`width`: Breite am Anfang (`> 0`)<br>`taper`: Verjüngung bis zum Ende in `[0, 1)`; `0` heißt konstant breit<br>`uvStretch`: Dehnung der Textur je Längeneinheit (`> 0`)<br>`subdivisions`: Teilstücke je Kontrollsegment (`>= 1`) | das Band | `IllegalArgumentException`: bei ungültigen Parametern |
| `float[] vertices()` | Liefert die Vertexdaten. | – | Kopie des Arrays aus `(x, y, u, v)` je Vertex | – |
| `int[] indices()` | Liefert die Indexdaten. | – | Kopie des Dreiecks-Indexarrays | – |

## `SdfParticleCollider`

```text
final class SdfParticleCollider
```

Lässt Punktpartikel an einem signierten Distanzfeld (SDF) abprallen (`#1475`). Die Oberflächennormale ist der Gradient des Feldes, numerisch mit zentralen Differenzen bestimmt. Liegt ein Partikel im Inneren (`d < 0`), wird es entlang der Normale an die Oberfläche geschoben. Nähert es sich der Oberfläche (`v·n < 0`), wird die Geschwindigkeit reflektiert: Die Normalkomponente wird mit der Restitution `e` umgekehrt, die Tangentialkomponente bleibt erhalten. Das Feld liefert der Aufrufer als `Field`; eine Rasterung von Plattformen, Dächern oder Schirmen ist damit beliebig möglich. Die Klasse ist zustandslos bis auf das Feld.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SdfParticleCollider(SdfParticleCollider.Field field)` | Erstellt den Kollider. | `field`: Distanzfeld, darf nicht `null` sein | `NullPointerException`: bei `null` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void normal(float x, float y, float[] out)` | Berechnet die normierte Oberflächennormale an einer Stelle. | `x`: Position X<br>`y`: Position Y<br>`out`: Ziel mit zwei Elementen `(nx, ny)` | – | – |
| `boolean collide(float[] pos, float[] vel, int index, float restitution)` | Prüft einen Partikel gegen das Feld und löst gegebenenfalls Position und Geschwindigkeit auf. | `pos`: Positionen als Paare `(x, y)`, wird in place verändert<br>`vel`: Geschwindigkeiten als Paare `(vx, vy)`, wird in place verändert<br>`index`: Partikelindex<br>`restitution`: Restitution `0 <= e <= 1` | `true`, wenn eine Kollision aufgelöst wurde | `IllegalArgumentException`: bei ungültiger Restitution |

## `SdfParticleCollider.Field`

```text
static interface SdfParticleCollider.Field
```

Signiertes Distanzfeld: negativ im Inneren, positiv außen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float distance(float x, float y)` | Liefert die signierte Distanz zur Oberfläche. | `x`: Position X<br>`y`: Position Y | Distanz, negativ im Inneren | – |

## `SdfRayLaser`

```text
final class SdfRayLaser
```

Energiestrahl, der ein 2D-Distanzfeld per Sphere-Tracing abfährt und am Treffer Funken erzeugt (`#1561`). `fire(float, float, float, float)` wird pro Bild neu aufgerufen und liest das Feld dabei frisch aus, deshalb unterbricht ein bewegtes Hindernis den Strahl im selben Bild. Der Schritt ist stets höchstens so groß wie der Abstand zum nächsten Hindernis, der Strahl dringt also nicht ein. Am Treffer entstehen `sparkCount` Funken, die in die Richtung der Strahlspiegelung gestreut werden. `updateSparks(float)` bewegt sie mit Schwerkraft fort. Dies ist die CPU-Referenz; der Raymarch im Fragment-Shader ist nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HIT_EPSILON` | `float` | `0.001` | Abstand, ab dem ein Punkt als Treffer gilt. |
| `SPARK_LIFETIME` | `float` | `1.0` | Lebensdauer eines Funkens in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SdfRayLaser(SdfRayLaser.Sdf field, float maxLength, int sparkCount)` | Erstellt den Laser. | `field`: Distanzfeld der Hindernisse<br>`maxLength`: größte Strahllänge (`> 0`)<br>`sparkCount`: Funken je Treffer (`>= 0`) | `NullPointerException`: bei `field == null`<br>`IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SdfRayLaser.Hit fire(float originX, float originY, float dirX, float dirY)` | Schießt den Strahl von einem Ursprung in eine Richtung und erzeugt bei Treffer Funken. | `originX`: Ursprung X<br>`originY`: Ursprung Y<br>`dirX`: Richtung X (wird normiert)<br>`dirY`: Richtung Y (wird normiert) | Trefferinformation | `IllegalArgumentException`: bei Nullrichtung |
| `List<SdfRayLaser.Spark> sparks()` | Die aktuellen Funken. | – | unveränderliche Kopie der Funkenliste | – |
| `void updateSparks(float dt)` | Bewegt die Funken um einen Zeitschritt; Funken erlöschen nach `SPARK_LIFETIME` Sekunden. | `dt`: Sekunden (`> 0`) | – | `IllegalArgumentException`: bei `dt <= 0` |

## `SdfRayLaser.Hit`

```text
static final record SdfRayLaser.Hit
```

Ergebnis eines Strahlschusses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hit` | `boolean` | `true`, wenn der Strahl auf ein Hindernis trifft |
| `x` | `float` | X-Koordinate des Endpunkts |
| `y` | `float` | Y-Koordinate des Endpunkts |
| `length` | `float` | zurückgelegte Länge bis zum Endpunkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(boolean hit, float x, float y, float length)` | – | `hit`<br>`x`<br>`y`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean hit()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float length()` | – | – | – | – |

## `SdfRayLaser.Sdf`

```text
static interface SdfRayLaser.Sdf
```

Signiertes Distanzfeld: negativ im Hindernis, positiv im freien Raum.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float distance(float x, float y)` | Distanz eines Punktes zur nächsten Oberfläche. | `x`: X-Koordinate<br>`y`: Y-Koordinate | Distanz (`>= 0` außerhalb von Hindernissen) | – |

## `SdfRayLaser.Spark`

```text
static final record SdfRayLaser.Spark
```

Funke mit Position, Geschwindigkeit und Alter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | X-Position |
| `y` | `float` | Y-Position (Y wächst nach unten, Schwerkraft zeigt in +Y) |
| `vx` | `float` | Geschwindigkeit in X |
| `vy` | `float` | Geschwindigkeit in Y |
| `age` | `float` | Alter in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Spark(float x, float y, float vx, float vy, float age)` | – | `x`<br>`y`<br>`vx`<br>`vy`<br>`age` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float vx()` | – | – | – | – |
| `float vy()` | – | – | – | – |
| `float age()` | – | – | – | – |

## `ShockwaveRingPass`

```text
final class ShockwaveRingPass
```

Hit-Stop- und Radial-Schockwellen-Ring mit Brechung und chromatischer Aberration (`#1479`). Der Ring startet im Zentrum und wächst mit einer Ease-Out-Kurve bis `maxRadius` am Ende der Effektdauer. Die Intensität fällt quadratisch auf 0 ab und ist am Ende der Dauer exakt `0.0f`. Jeder Pixel im Ringband wird entlang der Radialrichtung verschoben. Die Farbkanäle R, G und B verschieben sich dabei unterschiedlich stark, das ergibt die chromatische Aberration. Der Hintergrund ist RGBA mit vier Floats je Pixel. Das Abtasten erfolgt nächstgelegen mit Randklemmung. Die Klasse ist zustandslos.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShockwaveRingPass(float duration, float maxRadius, float ringWidth, float strength)` | Erstellt den Ring. | `duration`: Effektdauer in Sekunden (`> 0`)<br>`maxRadius`: Endradius in Pixeln (`> 0`)<br>`ringWidth`: Halbe Breite des Ringbandes in Pixeln (`> 0`)<br>`strength`: Intensität im Start (`0..1`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float radiusAt(float t)` | Liefert den Ringradius zum Zeitpunkt. | `t`: Zeit seit Start in Sekunden | Radius in Pixeln; am Ende `maxRadius` | – |
| `float intensityAt(float t)` | Liefert die Intensität zum Zeitpunkt. | `t`: Zeit seit Start in Sekunden | Intensität; exakt `0.0f` ab Ende der Dauer | – |
| `void apply(float[] src, int width, int height, float cx, float cy, float t, float[] out)` | Wendet den Ring auf ein Bild an. | `src`: RGBA-Eingabe, vier Floats je Pixel, Länge `width * height * 4`<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`cx`: Zentrum X in Pixeln<br>`cy`: Zentrum Y in Pixeln<br>`t`: Zeit seit Start in Sekunden<br>`out`: Ziel derselben Länge wie `src` | – | `IllegalArgumentException`: bei falschen Längen |

## `SpectralDispersion2D`

```text
final class SpectralDispersion2D
```

Zerlegt weißes 2D-Licht beim Durchgang durch ein Keil-Prisma in sieben Wellenlängenbänder (`#1607`). Der Brechungsindex je Band folgt der Cauchy-Formel `n(λ) = A + B / λ²` mit `A = 1,5046` und `B = 4200 nm²` (Kronglas-Näherung). Die Ablenkung je Band ergibt sich aus dem Snellius-Gesetz an beiden Flächen des Prismas: `sin θ₂ = sin θ₁ / n`, `r₂ = α − θ₂`, `sin θ₃ = n · sin r₂` und `δ = θ₁ + θ₃ − α`. Die Bänder sind von Rot (`700 nm`) bis Violett (`400 nm`) geordnet; wegen des größeren Index für kurze Wellen wächst die Ablenkung in dieser Reihenfolge streng monoton. Dies ist die CPU-Referenz der Strahlgeometrie; die Farbdarstellung im Shader ist nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BANDS` | `int` | `7` | Anzahl der Wellenlängenbänder. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] wavelengthsNm()` | Wellenlängen der Bänder von Rot nach Violett. | – | Kopie der sieben Wellenlängen in Nanometern | – |
| `static double refractiveIndex(double wavelengthNm)` | Brechungsindex nach Cauchy. | `wavelengthNm`: Wellenlänge in Nanometern (`> 0`) | Brechungsindex des Glases | `IllegalArgumentException`: bei nicht positiver Wellenlänge |
| `static double[] deviations(double incidenceRad, double apexRad)` | Ablenkung je Band durch ein Prisma. | `incidenceRad`: Einfallswinkel an der ersten Fläche in Radiant (`0 <= x < pi/2`)<br>`apexRad`: brechender Winkel des Prismas in Radiant (`0 < x < pi`) | Ablenkung je Band in Radiant, Reihenfolge Rot bis Violett | `IllegalArgumentException`: bei ungültigen Winkeln oder Totalreflexion an der zweiten Fläche |

## `SubEmitterModule`

```text
final record SubEmitterModule
```

Löst einen Kind-Emitter bei Ereignissen eines Partikels aus und vererbt Position, Geschwindigkeit und Farbe (`#4847`). Je Ereignis entsteht genau eine Kind-Instanz am Ort des Partikels; sie startet im folgenden Update. Der Kind-Emitter darf nicht loopen, damit ein Ereignis genau einen Burst erzeugt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `trigger` | `SubEmitterModule.Trigger` | auslösendes Ereignis |
| `child` | `EmitterAsset` | Kind-Emitter (CPU, nicht loopend) |
| `inheritVelocity` | `float` | Faktor, mit dem die Elterngeschwindigkeit zur Startgeschwindigkeit addiert wird |
| `inheritColor` | `boolean` | ob die Elternfarbe die Kindfarbe moduliert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubEmitterModule(SubEmitterModule.Trigger trigger, EmitterAsset child, float inheritVelocity, boolean inheritColor)` | Prüft die Angaben. | `trigger`: Ereignis<br>`child`: Kind-Emitter<br>`inheritVelocity`: Geschwindigkeitsfaktor<br>`inheritColor`: Farbvererbung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SubEmitterModule.Trigger trigger()` | – | – | – | – |
| `EmitterAsset child()` | – | – | – | – |
| `float inheritVelocity()` | – | – | – | – |
| `boolean inheritColor()` | – | – | – | – |

## `SubEmitterModule.Trigger`

```text
static final enum SubEmitterModule.Trigger
```

Auslösende Ereignisse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BIRTH` | Partikel entsteht. |
| `DEATH` | Lebenszeit endet (auch durch Kollision). |
| `COLLISION` | Partikel unterschreitet die Kollisionsebene (und stirbt dabei). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SubEmitterModule.Trigger[] values()` | – | – | – | – |
| `static SubEmitterModule.Trigger valueOf(String name)` | – | `name` | – | – |

## `ThermalConvectionPass`

```text
final class ThermalConvectionPass
```

Hitzeflimmern über einer Feuerquelle: aufsteigende Konvektions-Streifen als Verschiebungsfeld (`#1592`). Der Wirkbereich ist ein Kegel über dem Emitter: Spitze am Emitter, nach oben geöffnet, Halbwinkel `halfAngle`, Höhe `height`. Innerhalb des Kegels liefert `displacement` eine Verschiebung aus aufsteigendem Rauschen, das sich mit `speed` nach oben bewegt. Außerhalb des Kegels ist die Verschiebung exakt null. Ein Kegelrand liegt scharf auf der Grenze, die Verschiebung wird also nie außerhalb des Kegels aufgetragen. Dies ist die CPU-Referenz; der Verzerrungs-Shader mit Flimmer-Unschärfe ist nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThermalConvectionPass(float emitterX, float emitterY, float halfAngle, float height, float speed)` | Erstellt den Konvektionskegel. | `emitterX`: X-Position des Emitters (Kegelspitze)<br>`emitterY`: Y-Position des Emitters (Kegelspitze, Y nach unten)<br>`halfAngle`: Halbwinkel in Radiant (`0 < x < pi/2`)<br>`height`: Höhe des Kegels in Pixeln (`> 0`)<br>`speed`: Aufstiegsgeschwindigkeit der Streifen in Pixeln je Sekunde | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean inCone(float x, float y)` | Prüft, ob ein Punkt im Konvektionskegel liegt. | `x`: X-Position<br>`y`: Y-Position | `true` im Kegel, auch auf seinem Rand | – |
| `void displacement(float x, float y, float t, float[] out)` | Verschiebung eines Punktes zur Zeit `t`. | `x`: X-Position<br>`y`: Y-Position<br>`t`: Zeit in Sekunden<br>`out`: Ziel mit zwei Werten: horizontale und vertikale Verschiebung in Pixeln | – | – |

## `ThinFilmIridescence`

```text
final class ThinFilmIridescence
```

Dünnschicht-Interferenz für Seifenblasen und Ölfilme (`#1529`). Die Schicht hat den Brechungsindex `{@value #N_FILM}` und ist beidseitig von Luft umgeben. Die Reflexion folgt der Airy-Formel mit den Fresnel-Amplitudenkoeffizienten `r1 = −r2 = r` an den Grenzflächen. Die Phase ist `δ = 4π · n · d · cos θt / λ` mit dem Brechungswinkel `θt` im Film. Die Reflexion ist `R = 2r²(1 − cos δ) / (1 + r⁴ − 2r² cos δ)`. Das Spektrum wird über die CIE-1931-Fit-Funktionen (Wyman et al. 2013) in sRGB umgerechnet; die Kanäle werden je auf den Equal-Energy-Weißwert normiert (Näherung). Maxima liegen bei `λ = 2 · n · d · cos θt / (m + ½)`, daraus ergibt sich die Newton-Farbskala. Die Klasse ist zustandslos.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `N_FILM` | `double` | `1.33` | Brechungsindex der Seifenschicht. |
| `LAMBDA_MIN` | `double` | `380.0` | Kleinste sichtbare Wellenlänge in Nanometern. |
| `LAMBDA_MAX` | `double` | `780.0` | Größte sichtbare Wellenlänge in Nanometern. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double reflectance(double thicknessNm, double lambdaNm, double incidenceRad)` | Berechnet die Reflektivität bei einer Wellenlänge. | `thicknessNm`: Filmdicke in Nanometern (`>= 0`)<br>`lambdaNm`: Wellenlänge in Nanometern (`> 0`)<br>`incidenceRad`: Einfallswinkel in Radiant, `0` ist senkrecht | Reflektivität im Bereich `[0, 1]` | `IllegalArgumentException`: bei ungültigen Werten |
| `static void color(double thicknessNm, double incidenceRad, double[] rgbOut)` | Berechnet die sRGB-Farbe einer Filmdicke. | `thicknessNm`: Filmdicke in Nanometern (`>= 0`)<br>`incidenceRad`: Einfallswinkel in Radiant<br>`rgbOut`: Ziel mit drei Werten im Bereich `[0, 1]` | – | `IllegalArgumentException`: bei ungültigen Werten |

## `VerletCloth2D`

```text
final class VerletCloth2D
```

2D-Verlet-Kette für Mäntel, Flaggen und Schleifen mit Windfeld-Kopplung (`#1480`). Jeder Knoten speichert Position und vorherige Position. Die Integration erfolgt implizit über die Differenz dieser beiden Werte. Eine Beschleunigung ergibt sich aus Schwerkraft und aus der Windkopplung `coupling · (wind − v)`. Danach korrigieren Abstandsbedingungen jede Kette, bis die Segmentlängen konvergieren. Der erste Knoten ist fixiert. Die Kettenlänge wird gegen die Ruhelänge geprüft. Die Klasse ist nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerletCloth2D(int nodes, float segmentLength, float originX, float originY)` | Erstellt eine senkrecht hängende Kette. | `nodes`: Knotenzahl (`>= 2`)<br>`segmentLength`: Ruhelänge eines Segments (`> 0`)<br>`originX`: X-Position des fixierten ersten Knotens<br>`originY`: Y-Position des fixierten ersten Knotens | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(float dt, float windX, float windY, float coupling, float gravity)` | Schreitet die Simulation um einen Frame voran. | `dt`: Frame-Zeit in Sekunden (`> 0`)<br>`windX`: Windgeschwindigkeit X<br>`windY`: Windgeschwindigkeit Y<br>`coupling`: Kopplung an den Wind (`>= 0`)<br>`gravity`: Schwerkraft in Y-Richtung (positiv nach unten) | – | – |
| `double chainLength()` | Liefert die Gesamtlänge der Kette. | – | Summe der aktuellen Segmentlängen | – |
| `double restLength()` | Liefert die Ruhelänge der Kette. | – | Anzahl der Segmente mal Segmentlänge | – |
| `float nodeX(int i)` | Liefert die X-Position eines Knotens. | `i`: Knotenindex | Position X | – |
| `float nodeY(int i)` | Liefert die Y-Position eines Knotens. | `i`: Knotenindex | Position Y | – |

## `VfxFormatException`

```text
final class VfxFormatException extends IllegalArgumentException
```

Ungültige `.kagvfx`-Daten oder ungültiger Modul-Stack (`#4825`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxFormatException(String message)` | Erstellt die Ausnahme. | `message`: Beschreibung | – |
| `VfxFormatException(String message, Throwable cause)` | Erstellt die Ausnahme mit Ursache. | `message`: Beschreibung<br>`cause`: Ursache | – |

## `VfxFrameStats`

```text
final record VfxFrameStats
```

Kennzahlen des letzten `VfxWorld#update(float)` (`#4826`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frame` | `long` | Frame-Nummer (ab 1) |
| `updateNanos` | `long` | Wanduhrzeit des Updates in Nanosekunden |
| `activeInstances` | `int` | aktive Effekt-Instanzen |
| `throttledInstances` | `int` | Instanzen, deren Bedarf nicht voll zugeteilt wurde |
| `cpuParticles` | `int` | lebende CPU-Partikel |
| `gpuParticles` | `int` | lebende GPU-Partikel |
| `grantedParticles` | `long` | zugeteilte Partikel insgesamt (≤ Budget) |
| `cpuParticleBudget` | `int` | aktuelles (adaptives) CPU-Partikelbudget |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxFrameStats(long frame, long updateNanos, int activeInstances, int throttledInstances, int cpuParticles, int gpuParticles, long grantedParticles, int cpuParticleBudget)` | – | `frame`<br>`updateNanos`<br>`activeInstances`<br>`throttledInstances`<br>`cpuParticles`<br>`gpuParticles`<br>`grantedParticles`<br>`cpuParticleBudget` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int totalParticles()` | Liefert alle lebenden Partikel. | – | CPU + GPU | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long frame()` | – | – | – | – |
| `long updateNanos()` | – | – | – | – |
| `int activeInstances()` | – | – | – | – |
| `int throttledInstances()` | – | – | – | – |
| `int cpuParticles()` | – | – | – | – |
| `int gpuParticles()` | – | – | – | – |
| `long grantedParticles()` | – | – | – | – |
| `int cpuParticleBudget()` | – | – | – | – |

## `VfxModule`

```text
final record VfxModule
```

Modul eines Emitter-Stacks: Modultyp plus vollständige, typgeprüfte Parameter (`#4825`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `VfxModuleType` | Modultyp |
| `params` | `Map<String, VfxParam>` | Parameter in Schema-Reihenfolge (unveränderlich) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxModule(VfxModuleType type, Map<String, VfxParam> params)` | Prüft, dass genau die Schema-Parameter mit passendem Typ vorhanden sind, und ordnet sie kanonisch. | `type`: Modultyp<br>`params`: Parameter | `VfxFormatException`: bei fehlenden, unbekannten oder falsch typisierten Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxModule of(VfxModuleType type, Map<String, VfxParam> overrides)` | Erstellt ein Modul; nicht angegebene Parameter erhalten ihre Standardwerte. | `type`: Modultyp<br>`overrides`: abweichende Parameter | Modul | – |
| `static VfxModule of(VfxModuleType type)` | Erstellt ein Modul mit Standardwerten. | `type`: Modultyp | Modul | – |
| `VfxStage stage()` | Liefert die Stufe des Moduls. | – | Stufe | – |
| `float floatParam(String name)` | Liest einen Gleitkomma-Parameter. | `name`: Name | Wert | – |
| `int intParam(String name)` | Liest einen Ganzzahl-Parameter. | `name`: Name | Wert | – |
| `VfxParam param(String name)` | Liest einen Parameter beliebigen Typs. | `name`: Name | Wert oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VfxModuleType type()` | – | – | – | – |
| `Map<String, VfxParam> params()` | – | – | – | – |

## `VfxModuleType`

```text
final enum VfxModuleType
```

Katalog der Partikel-Module mit Stufe und typisiertem Parameterschema (`#4825`). Das Schema legt Namen, Typ, Standardwert und Reihenfolge der Parameter fest; die Reihenfolge ist zugleich die kanonische Reihenfolge in `.kagvfx`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPAWN_RATE` | Kontinuierliche Rate in Partikeln je Sekunde. |
| `SPAWN_BURST` | Einmaliger Burst je Zyklus. |
| `INIT_LIFETIME` | Lebensdauer gleichverteilt in `[min, max]` Sekunden. |
| `INIT_POSITION_SPHERE` | Startposition gleichverteilt in einer Kugel. |
| `INIT_VELOCITY_CONE` | Startgeschwindigkeit in einem Kegel (Öffnungswinkel in Grad). |
| `INIT_SIZE` | Startgröße gleichverteilt. |
| `INIT_COLOR` | Startfarbe. |
| `UPDATE_GRAVITY` | Konstante Beschleunigung. |
| `UPDATE_DRAG` | Lineare Dämpfung je Sekunde. |
| `UPDATE_COLOR_OVER_LIFE` | Farbverlauf zur Endfarbe über die Lebensdauer. |
| `UPDATE_SIZE_OVER_LIFE` | Größenverlauf zum Endfaktor über die Lebensdauer. |
| `RENDER_SPRITE` | Kamerazugewandte Sprites. |
| `RENDER_RIBBON` | Bandspuren. |
| `RENDER_MESH` | Instanziierte Meshes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxModuleType[] values()` | – | – | – | – |
| `static VfxModuleType valueOf(String name)` | – | `name` | – | – |
| `VfxStage stage()` | Liefert die Stufe. | – | Stufe | – |
| `List<VfxModuleType.ParamSpec> params()` | Liefert das Parameterschema in kanonischer Reihenfolge. | – | Parameter | – |
| `VfxModuleType.ParamSpec param(String name)` | Sucht eine Parameterdefinition. | `name`: Name | Definition oder `null` | – |

## `VfxModuleType.ParamSpec`

```text
static final record VfxModuleType.ParamSpec
```

Parameterdefinition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `type` | `VfxParamType` | Typ |
| `defaultValue` | `VfxParam` | Standardwert (vom Typ `type`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParamSpec(String name, VfxParamType type, VfxParam defaultValue)` | – | `name`<br>`type`<br>`defaultValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VfxParamType type()` | – | – | – | – |
| `VfxParam defaultValue()` | – | – | – | – |

## `VfxParam`

```text
sealed interface VfxParam
```

Typisierter Wert eines Modulparameters (`#4825`). Gleitkommawerte müssen endlich sein (JSON kennt weder `NaN` noch Unendlich).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParamType type()` | Liefert den Parametertyp. | – | Typ | – |
| `static void requireFinite(float value)` | Prüft, dass ein Wert endlich ist. | `value`: Wert | – | `VfxFormatException`: bei `NaN` oder Unendlich |

## `VfxParam.BoolValue`

```text
static final record VfxParam.BoolValue implements VfxParam
```

Wahrheitswert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `boolean` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoolValue(boolean value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParamType type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean value()` | – | – | – | – |

## `VfxParam.ColorValue`

```text
static final record VfxParam.ColorValue implements VfxParam
```

RGBA-Farbe (linear, nicht vormultipliziert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `float` | Rot |
| `g` | `float` | Grün |
| `b` | `float` | Blau |
| `a` | `float` | Alpha |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorValue(float r, float g, float b, float a)` | Prüft die Komponenten. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParamType type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float a()` | – | – | – | – |

## `VfxParam.FloatValue`

```text
static final record VfxParam.FloatValue implements VfxParam
```

Gleitkommawert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `float` | Wert (endlich) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FloatValue(float value)` | Prüft den Wert. | `value`: Wert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParamType type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float value()` | – | – | – | – |

## `VfxParam.IntValue`

```text
static final record VfxParam.IntValue implements VfxParam
```

Ganzzahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `int` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IntValue(int value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParamType type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int value()` | – | – | – | – |

## `VfxParam.TextValue`

```text
static final record VfxParam.TextValue implements VfxParam
```

Zeichenkette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `String` | Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextValue(String value)` | Prüft den Text. | `value`: Text | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParamType type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String value()` | – | – | – | – |

## `VfxParam.Vec3Value`

```text
static final record VfxParam.Vec3Value implements VfxParam
```

Dreidimensionaler Vektor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | X |
| `y` | `float` | Y |
| `z` | `float` | Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vec3Value(float x, float y, float z)` | Prüft die Komponenten. | `x`: X<br>`y`: Y<br>`z`: Z | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParamType type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |

## `VfxParamType`

```text
final enum VfxParamType
```

Typ eines Modulparameters (`#4825`); bestimmt die JSON-Kodierung in `.kagvfx`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | 32-Bit-Gleitkommazahl (JSON-Zahl). |
| `INT` | 32-Bit-Ganzzahl (JSON-Zahl ohne Bruchteil). |
| `BOOL` | Wahrheitswert. |
| `VEC3` | Vektor `[x, y, z]`. |
| `COLOR` | Farbe `[r, g, b, a]`. |
| `STRING` | Zeichenkette (z. B. Textur-Pfad). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxParamType[] values()` | – | – | – | – |
| `static VfxParamType valueOf(String name)` | – | `name` | – | – |

## `VfxRandomStream`

```text
final class VfxRandomStream
```

Seedbarer, deterministischer Zufallsstrom nach PCG32 (XSH-RR, 64-Bit-Zustand) je Emitter-Instanz (`#4849`). Gleicher Seed und gleiche Strom-Nummer liefern auf jeder Plattform dieselbe Folge. `state()` und `restore(long)` erlauben das Zurückspulen (Replays, Rollback). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxRandomStream(long seed, long stream)` | Erstellt einen Strom. | `seed`: Startwert<br>`stream`: Strom-Nummer (unterschiedliche Nummern liefern unabhängige Folgen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reseed(long seed, long stream)` | Setzt den Strom neu auf. | `seed`: Startwert<br>`stream`: Strom-Nummer | – | – |
| `int nextInt()` | Liefert die nächsten 32 Zufallsbits. | – | Zufallszahl über den ganzen `int`-Bereich | – |
| `float nextFloat()` | Liefert eine gleichverteilte Zahl in `[0, 1)`. | – | Zufallszahl mit 24 Bit Auflösung | – |
| `long state()` | Liefert den internen Zustand. | – | Zustand für `restore(long)` | – |
| `void restore(long saved)` | Stellt einen früheren Zustand desselben Stroms wieder her. | `saved`: Wert aus `state()` | – | – |

## `VfxScriptApi`

```text
final class VfxScriptApi
```

Effekt-Steuerung aus `.vjava` (`#4848`): `vfx.play`, `vfx.stop`, `vfx.attach` und `vfx.set` mit Typprüfung und Vervollständigung. `execute` passt als Methodenreferenz auf den Host-Befehls-Empfänger der Skript-Laufzeit (`runtime.setHostCommandHandler("vfx", api::execute)`), das Paket bleibt dabei ohne interne Abhängigkeiten. vfx.play("spark", at = hero.hand\_r, id = "s1") // id optional, Standard ist der Effektname vfx.attach("s1", hero.hand\_l) vfx.set("s1", "rate", 20) // rate, sizeScale, tint = \[r, g, b, a\] vfx.stop("s1") `update(float)` setzt je Frame den Ursprung angehefteter Effekte absolut auf die Knochenposition (keine aufsummierten Differenzen, daher driftfrei) und schreitet danach die `VfxWorld` fort. Bereits erzeugte Partikel bleiben im Weltraum. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxScriptApi(VfxWorld world)` | Erstellt die Schnittstelle. | `world`: Laufzeit, in der die Effekte laufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerEffect(String name, EmitterAsset asset)` | Registriert einen Effekt unter einem Skriptnamen. | `name`: Name<br>`asset`: CPU-Emitter | – | – |
| `void bindBones(String object, VfxScriptApi.BoneSource source)` | Macht die Knochen eines Objekts als `objekt.knochen` verfügbar. | `object`: Objektname im Skript<br>`source`: Knochenquelle | – | – |
| `int handle(String id)` | Liefert das Handle eines laufenden Effekts. | `id`: Skript-ID | Handle oder `-1` | – |
| `void check(String command, List<String> arguments)` | Prüft Befehl, Argumentzahl, Namen, Literaltypen, Effektnamen und Knochen, ohne etwas auszuführen. Werte, die erst zur Laufzeit feststehen (Variablen, Ausdrücke bei `set`), prüft `execute`. | `command`: Befehlsname ohne `vfx.`<br>`arguments`: Argumenttexte | – | `IllegalArgumentException`: mit Begründung |
| `void execute(String command, List<String> arguments, Function<String, Object> evaluator)` | Führt einen Befehl aus. | `command`: Befehlsname ohne `vfx.`<br>`arguments`: Argumenttexte<br>`evaluator`: wertet Ausdrücke bei `set` aus | – | `IllegalArgumentException`: bei Typ- oder Namensfehlern |
| `void update(float dt)` | Zieht angeheftete Effekte auf ihre Knochen und aktualisiert die Welt. | `dt`: Zeitschritt in Sekunden | – | – |
| `List<String> complete(String linePrefix)` | Vervollständigt eine angefangene Skriptzeile. | `linePrefix`: Text vom Zeilenanfang bis zum Cursor | Kandidaten für das letzte angefangene Wort, sortiert | – |

## `VfxScriptApi.BoneSource`

```text
static interface VfxScriptApi.BoneSource
```

Quelle der Knochenpositionen eines Objekts (z. B. ein animiertes Skelett).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> boneNames()` | Liefert die Knochennamen (für Prüfung und Vervollständigung). | – | Namen | – |
| `boolean bonePosition(String bone, float[] out)` | Schreibt die aktuelle Weltposition eines Knochens. | `bone`: Knochenname<br>`out`: Ziel für `x y z` | `false`, wenn der Knochen unbekannt ist | – |

## `VfxSimTarget`

```text
final enum VfxSimTarget
```

Simulationsziel eines Emitters (`#4825`, `#4826`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CPU` | Simulation auf der CPU in `VfxWorld`. |
| `GPU` | Simulation über ein `GpuParticleBackend`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxSimTarget[] values()` | – | – | – | – |
| `static VfxSimTarget valueOf(String name)` | – | `name` | – | – |

## `VfxStage`

```text
final enum VfxStage
```

Stufe eines Partikel-Moduls im Modul-Stack eines `EmitterAsset` (`#4825`). Die Deklarationsreihenfolge ist die einzig gültige Reihenfolge im Stack: alle `SPAWN`-Module vor allen `INIT`-Modulen, diese vor `UPDATE` und zuletzt `RENDER`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPAWN` | Erzeugungsrate und Bursts. |
| `INIT` | Initialisierung neuer Partikel. |
| `UPDATE` | Simulation je Frame. |
| `RENDER` | Darstellung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxStage[] values()` | – | – | – | – |
| `static VfxStage valueOf(String name)` | – | `name` | – | – |

## `VfxWorld`

```text
final class VfxWorld
```

VFX-Laufzeit: verwaltet alle aktiven Effekt-Instanzen, plant CPU- und GPU-Emitter, setzt Partikelbudgets durch und recycelt Instanzen aus einem Pool (`#4826`). Je `update(float)`: • Zeit fortschreiben, Spawn-Bedarf je Instanz bestimmen (Rate, Bursts, Zyklus/Schleife). • Budget-Zuteilung: Instanzen nach Priorität (absteigend, bei Gleichstand ältere zuerst) sortieren und den Bedarf `min(maxParticles, lebend + Spawn)` zuteilen, solange das globale Budget (CPU + GPU) und für CPU-Emitter zusätzlich das CPU-Budget reichen. Instanzen ohne volle Zuteilung sind gedrosselt: sie erzeugen höchstens bis zur Zuteilung und verwerfen überzählige Partikel. • CPU-Emitter auf dem aufrufenden Thread simulieren (SoA-Arrays, allokationsfrei), GPU-Emitter über das `GpuParticleBackend` dispatchen und den Frame einreichen. • Beendete Instanzen in den Pool zurückgeben (Partikel-Arrays werden wiederverwendet). • Zeit-Governor: überschreitet ein Update das CPU-Zeitziel, wird das CPU-Partikelbudget proportional gesenkt; bei deutlicher Unterschreitung langsam wieder angehoben (bis zum konfigurierten Maximum). Der Pool wählt die kleinste passende Instanz (Best Fit nach CPU-Kapazität). Nicht thread-sicher; der Update-Pfad ist nach dem Aufwärmen allokationsfrei (ohne Sub-Emitter-Ereignisse). Optional je CPU-Instanz: Kurven über die Lebenszeit (`#4845`), Emitter-Form (`#4846`), Sub-Emitter (`#4847`) und ein eigener `VfxRandomStream` (`#4849`). Für bitidentische Wiederholungen muss der Zeit-Governor ruhen (Zeitziel `Float#POSITIVE_INFINITY`), da er sonst abhängig von der Wanduhr drosselt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PARTICLE_BUDGET` | `int` | `1000000` | Globales Standard-Partikelbudget (CPU + GPU). |
| `MAX_INSTANCES` | `int` | `65536` | Maximale Anzahl gleichzeitiger Instanzen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxWorld(int particleBudget, int cpuParticleBudget, float cpuTimeTargetMillis, GpuParticleBackend gpu, long seed)` | Erstellt eine VFX-Welt. | `particleBudget`: globales Partikelbudget (CPU + GPU)<br>`cpuParticleBudget`: maximales CPU-Partikelbudget (wird vom Governor nach unten angepasst)<br>`cpuTimeTargetMillis`: Zielzeit je Update in Millisekunden für den Governor<br>`gpu`: GPU-Backend<br>`seed`: Zufalls-Seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int spawn(EmitterAsset asset, float x, float y, float z)` | Startet eine Effekt-Instanz. | `asset`: Emitter<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z | Handle | `IllegalStateException`: wenn `MAX_INSTANCES` erreicht ist |
| `int spawn(EmitterAsset asset, float x, float y, float z, long seed)` | Startet eine Effekt-Instanz mit eigenem Zufalls-Seed, unabhängig von früheren Starts (`#4849`). | `asset`: Emitter<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z<br>`seed`: Seed des Instanz-Stroms | Handle | `IllegalStateException`: wenn `MAX_INSTANCES` erreicht ist |
| `boolean isAlive(int handle)` | Prüft, ob eine Instanz noch aktiv ist. | `handle`: Handle | `true`, solange die Instanz läuft | – |
| `void stop(int handle)` | Beendet das Erzeugen; die Instanz endet, sobald ihre Partikel gestorben sind. | `handle`: Handle | – | – |
| `int particleCount(int handle)` | Liefert die lebenden Partikel einer Instanz. | `handle`: Handle | Partikel oder `0` | – |
| `int grantedParticles(int handle)` | Liefert die im letzten Update zugeteilte Partikelobergrenze einer Instanz. | `handle`: Handle | Zuteilung oder `0` | – |
| `boolean isThrottled(int handle)` | Prüft, ob eine Instanz im letzten Update gedrosselt wurde. | `handle`: Handle | `true` bei unvollständiger Zuteilung | – |
| `int instanceCount()` | Liefert die Anzahl aktiver Instanzen. | – | Instanzen | – |
| `long poolHits()` | Liefert, wie oft eine Instanz aus dem Pool wiederverwendet wurde. | – | Pool-Treffer | – |
| `long instancesCreated()` | Liefert die Zahl neu angelegter Instanzobjekte. | – | angelegte Instanzen | – |
| `int cpuParticleBudget()` | Liefert das aktuelle CPU-Partikelbudget. | – | CPU-Budget | – |
| `int particleBudget()` | Liefert das globale Partikelbudget. | – | Budget | – |
| `VfxFrameStats lastStats()` | Liefert die Kennzahlen des letzten Updates. | – | Kennzahlen | – |
| `int writeRenderData(int handle, float[] out)` | Schreibt Render-Daten einer CPU-Instanz (`x y z size r g b a` je Partikel). | `handle`: Handle<br>`out`: Ziel (mindestens `8 · particleCount`) | geschriebene Partikel | – |
| `void setPosition(int handle, float x, float y, float z)` | Setzt den Emitter-Ursprung absolut; bereits erzeugte Partikel bleiben im Weltraum. | `handle`: Handle (unbekannte Handles werden ignoriert)<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z | – | – |
| `boolean position(int handle, float[] out)` | Liest den Emitter-Ursprung. | `handle`: Handle<br>`out`: Ziel für `x y z` | `false`, wenn die Instanz nicht mehr läuft | – |
| `void setLifetimeCurves(int handle, LifetimeCurveModule curves)` | Hängt Lebenszeit-Kurven an eine CPU-Instanz (vor dem ersten Update setzen, damit die Mischwerte streuen). | `handle`: Handle<br>`curves`: Kurven | – | – |
| `void setShape(int handle, EmitterShapeModule shape)` | Setzt die Emitter-Form einer CPU-Instanz (ersetzt `INIT_POSITION_SPHERE`). | `handle`: Handle<br>`shape`: Form | – | – |
| `void addSubEmitter(int handle, SubEmitterModule module)` | Fügt einer CPU-Instanz einen Sub-Emitter hinzu. | `handle`: Handle<br>`module`: Sub-Emitter | – | – |
| `void setCollisionPlane(int handle, float planeY)` | Setzt die Kollisionsebene `y = planeY`; Partikel darunter kollidieren und sterben. | `handle`: Handle einer CPU-Instanz<br>`planeY`: Höhe der Ebene | – | – |
| `void setSpawnRate(int handle, float rate)` | Ändert die Spawn-Rate einer Instanz. | `handle`: Handle einer CPU-Instanz<br>`rate`: Partikel je Sekunde (`>= 0`) | – | – |
| `void setSizeScale(int handle, float scale)` | Skaliert die Rendergröße einer Instanz. | `handle`: Handle einer CPU-Instanz<br>`scale`: Faktor | – | – |
| `void setTint(int handle, float r, float g, float b, float a)` | Moduliert die Renderfarbe einer Instanz. | `handle`: Handle einer CPU-Instanz<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Deckkraft | – | – |
| `int writeAges(int handle, float[] out)` | Schreibt die normierte Lebenszeit je Partikel (Reihenfolge wie `writeRenderData`). | `handle`: Handle einer CPU-Instanz<br>`out`: Ziel | geschriebene Partikel | – |
| `int writeRotations(int handle, float[] out)` | Schreibt den Drehwinkel je Partikel in Radiant (ohne Kurven `0`). | `handle`: Handle einer CPU-Instanz<br>`out`: Ziel | geschriebene Partikel | – |
| `void setSubEmitterListener(IntConsumer listener)` | Meldet jede durch einen Sub-Emitter erzeugte Kind-Instanz. | `listener`: Empfänger des Handles oder `null` | – | – |
| `long subEmitterSpawns()` | Liefert die Zahl bisher erzeugter Kind-Instanzen. | – | Kind-Instanzen | – |
| `void update(float dt)` | Schreitet alle Instanzen um `dt` fort. | `dt`: Zeitschritt in Sekunden | – | – |

## `VolumetricLight2D`

```text
final class VolumetricLight2D
```

2D-God-Rays: Raymarching vom Pixel zur Lichtquelle gegen einen RGBA-Occluder-Puffer (`#1448`). Beim Eintritt in eine Scheibe wird die Transmission je Farbkanal mit `T = (1 − a) + a · rgb` multipliziert: `a = 0` lässt das Licht unverändert, `a = 1` färbt es vollständig mit `rgb` (schwarz = Wand). Eine Scheibe ist ein zusammenhängender Lauf gleicher Texelwerte entlang des Strahls; sie filtert genau einmal, unabhängig von ihrer Dicke und der Schrittzahl. Weiche Farbverläufe im Occluder-Puffer würden daher mehrfach filtern und sind nicht vorgesehen. Pixelwert: `Lichtfarbe · max(0, 1 − Abstand/Reichweite) · Produkt der T`. `render(float[])` ist die CPU-Referenz; denselben Pass als OpenGL-3.3-Fragment-Shader zeichnet `de.swfdtf.graphics.GlVolumetricLightRenderer`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STEP` | `float` | `0.5` | Abstand der Abtastpunkte in Texeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VolumetricLight2D(int width, int height)` | Erstellt den Pass mit leerem Occluder-Puffer (ohne GL-Aufrufe). | `width`: Breite in Texeln<br>`height`: Höhe in Texeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void light(float x, float y, float r, float g, float b, float reach)` | Setzt die Lichtquelle. | `x`: Position X in Texeln (auch außerhalb des Puffers)<br>`y`: Position Y in Texeln<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`reach`: Reichweite in Texeln (`> 0`) | – | – |
| `void fill(int x, int y, int w, int h, float r, float g, float b, float a)` | Füllt ein Rechteck des Occluder-Puffers (am Rand beschnitten). | `x`: linke Spalte<br>`y`: untere Zeile<br>`w`: Breite<br>`h`: Höhe<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Deckkraft `0..1` | – | – |
| `void render(float[] out)` | Berechnet das Streulicht je Texel (CPU-Referenz). | `out`: Ziel mit `3 · width · height` Werten (RGB) | – | – |
| `int width()` | Pufferbreite. | – | Wert | – |
| `int height()` | Pufferhöhe. | – | Wert | – |
| `float lightX()` | Lichtposition X. | – | Wert | – |
| `float lightY()` | Lichtposition Y. | – | Wert | – |
| `float red()` | Rotanteil des Lichts. | – | Wert | – |
| `float green()` | Grünanteil des Lichts. | – | Wert | – |
| `float blue()` | Blauanteil des Lichts. | – | Wert | – |
| `float range()` | Reichweite des Lichts. | – | Wert | – |
| `void copyOccluder(FloatBuffer out)` | Kopiert den RGBA-Occluder-Puffer zeilenweise (für den Textur-Upload). | `out`: Ziel mit `4 · width · height` freien Werten | – | – |

## `WaterCausticsPass`

```text
final class WaterCausticsPass
```

Interaktive 2D-Wasseroberfläche mit Kaustiken auf dem Beckenboden (`#1443`). Die Höhe `h` folgt der gedämpften Wellengleichung mit isotropem 9-Punkte-Laplace-Operator und reflektierenden Rändern. Licht wird an der Oberfläche um `strength · ∇h` versetzt auf den Boden abgebildet; die Helligkeit dort ist `1 / |det J|` dieser Abbildung (`J = I + strength · Hesse(h)`), begrenzt auf `{@value #MAX_GAIN}`. Ruhiges Wasser ergibt exakt 1. Die Auswertung erfolgt je Quellzelle (Näherung für kleine Versätze). `caustics(float[])` ist die CPU-Referenz; denselben Pass als OpenGL-3.3-Fragment-Shader zeichnet `de.swfdtf.graphics.GlWaterCausticsRenderer`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_GAIN` | `float` | `8.0` | Obergrenze der Kaustik-Helligkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WaterCausticsPass(int width, int height, float waveSpeed, float damping, float strength)` | Erstellt die Wasseroberfläche (ohne GL-Aufrufe). | `width`: Zellen in X (`>= 3`)<br>`height`: Zellen in Y (`>= 3`)<br>`waveSpeed`: Wellengeschwindigkeit in Zellen je Schritt (`0 < v <= 0.7`, Stabilität)<br>`damping`: Anteil der Bewegung, der je Schritt erhalten bleibt (`0 < d <= 1`)<br>`strength`: Brechungsstärke (Tiefe mal Brechungsfaktor) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void drop(float x, float y, float radius, float depth)` | Setzt einen Tropfen als gaußförmige Delle. | `x`: Zentrum X in Zellen<br>`y`: Zentrum Y in Zellen<br>`radius`: Radius (Standardabweichung) in Zellen<br>`depth`: Tiefe der Delle | – | – |
| `void step()` | Rechnet einen Wellenschritt. | – | – | – |
| `float h(int x, int y)` | Höhe an einer Zelle (außerhalb liegende Koordinaten werden an den Rand geklemmt). | `x`: Spalte<br>`y`: Zeile | Höhe relativ zur Ruhelage | – |
| `void caustics(float[] out)` | Berechnet die Boden-Helligkeit je Zelle (CPU-Referenz). | `out`: Ziel mit `width · height` Werten | – | – |
| `int width()` | Gitterbreite. | – | Zellen in X | – |
| `int height()` | Gitterhöhe. | – | Zellen in Y | – |
| `float strength()` | Brechungsstärke. | – | Stärke | – |
| `void copyHeights(FloatBuffer out)` | Kopiert das Höhenfeld zeilenweise (für den Textur-Upload). | `out`: Ziel mit `width · height` freien Werten | – | – |

## `WaterImpulseEmitter`

```text
final class WaterImpulseEmitter
```

Speist Lauf- und Sprung-Ereignisse von Charakteren als Druckimpulse in eine 2D-Wasseroberfläche ein (`#1473`). Die Oberfläche folgt der Wellengleichung mit 5-Punkte-Laplace und einer absorbierenden Randzone (Sponge): Dort werden Höhe und Geschwindigkeit je Schritt gedämpft, sodass auslaufende Wellen den Rand verlassen und nicht reflektiert werden. Ein Impuls ist ein Dipol in Bewegungsrichtung: vorne positiv, hinten halb so stark negativ. Damit folgen Wellen der Bewegungsrichtung. Ein Sprung erzeugt einen stärkeren, ungerichteten Impuls. Längeneinheit ist eine Zelle, Zeiteinheit ein Simulationsschritt. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_WAVE_SPEED` | `float` | `0.7` | Größte zulässige Wellengeschwindigkeit in Zellen je Schritt (Stabilität des 5-Punkte-Schemas). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WaterImpulseEmitter(int width, int height, float waveSpeed, int absorbWidth)` | Erstellt die Wasseroberfläche. | `width`: Zellen in X (`>= 8`)<br>`height`: Zellen in Y (`>= 8`)<br>`waveSpeed`: Wellengeschwindigkeit in Zellen je Schritt (`0 < v <= MAX_WAVE_SPEED`)<br>`absorbWidth`: Breite der absorbierenden Randzone in Zellen (`>= 1`, kleiner als die halbe Größe) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void characterStep(float x, float y, float vx, float vy, boolean jump)` | Meldet einen Schritt eines Charakters und speist den passenden Impuls ein. | `x`: Position X in Zellen<br>`y`: Position Y in Zellen<br>`vx`: Geschwindigkeit X in Zellen je Schritt<br>`vy`: Geschwindigkeit Y in Zellen je Schritt<br>`jump`: `true` bei einem Sprung (ungerichteter, stärkerer Impuls) | – | – |
| `void step()` | Führt einen Simulationsschritt aus. | – | – | – |
| `float h(int x, int y)` | Liefert die Höhe einer Zelle. | `x`: Zelle X<br>`y`: Zelle Y | Höhe der Oberfläche | – |
| `double energy()` | Liefert die gesamte Wellenenergie (Summe der quadrierten Höhen). | – | Energie der Oberfläche | – |
| `int width()` | Liefert die Breite der Oberfläche. | – | Zellen in X | – |
| `int height()` | Liefert die Höhe der Oberfläche. | – | Zellen in Y | – |

## `WetSurfacePass`

```text
final class WetSurfacePass
```

Screen-Space-Regenwellen, Pfützen und Nass-Roughness für Böden (`#1545`). Die Nässe je Pixel ist `rain · (1 − occlusion)`. Überdachte Pixel, deren Occlusion-Maske 1 ist, bleiben vollständig trocken: Albedo und Roughness werden unverändert übernommen. Auf nassen Pixeln sinkt die Roughness zu einem glatten Wert nahe 0,05, die Albedo wird dunkler. Regentropfen erzeugen Kreiswellen: Eine Welle breitet sich mit konstanter Geschwindigkeit aus und klingt mit dem Alter ab. Die Wellenhöhe wird als Helligkeitsänderung auf nassen Pixeln addiert. Das Modell ist ein CPU-Referenzpfad.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WET_ROUGHNESS` | `float` | `0.05` | Glatte Roughness einer nassen Oberfläche. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WetSurfacePass(int width, int height, float[] occlusion)` | Erstellt den Pass. | `width`: Breite in Pixeln (`> 0`)<br>`height`: Höhe in Pixeln (`> 0`)<br>`occlusion`: Occlusion-Maske, 1 = überdacht, Länge `width * height` | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addDrop(float x, float y, float birth)` | Fügt einen Regentropfen hinzu, der zum Zeitpunkt `birth` auf `(x, y)` auftrifft. | `x`: Position X in Pixeln<br>`y`: Position Y in Pixeln<br>`birth`: Zeitpunkt des Aufschlags in Sekunden | – | – |
| `void apply(float[] albedo, float[] roughness, float rain, float time, float[] outAlbedo, float[] outRoughness)` | Berechnet die Nass-Ausgabe. | `albedo`: Albedo RGB je Pixel, Länge `width * height * 3`<br>`roughness`: Roughness je Pixel, Länge `width * height`<br>`rain`: Regenstärke im Bereich `[0, 1]`<br>`time`: Zeit in Sekunden<br>`outAlbedo`: Ziel für Albedo, gleiche Länge wie `albedo`<br>`outRoughness`: Ziel für Roughness, gleiche Länge wie `roughness` | – | `IllegalArgumentException`: bei falschen Längen oder `rain` außerhalb von \[0, 1\] |
| `float ripple(float x, float y, float time)` | Summiert die Kreiswellen aller Tropfen an einer Pixelposition. | `x`: Pixel X (Mitte)<br>`y`: Pixel Y (Mitte)<br>`time`: Zeit in Sekunden | Wellenhöhe im Bereich `[-1, 1]` | – |
