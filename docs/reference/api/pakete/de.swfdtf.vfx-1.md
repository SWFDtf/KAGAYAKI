# `de.swfdtf.vfx`: AcousticRippleField bis VfxParameterBinding.Target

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

## `AudioReactiveModule`

```text
final class AudioReactiveModule
```

Audio-reaktives VFX-Modul zur Modulation von Partikelgröße und Spawn-Rate nach FFT-Bändern (`#4950`). Analysiert kurze Hann-gefensterte PCM-Blöcke (z. B. 512 Samples bei 48 kHz &asymp; 10,7 ms Latenz) über eine exakte reale DFT in die drei Energiebänder Bass (20–250 Hz), Mitten (250–2000 Hz) und Höhen (2000–8000 Hz) und überträgt die Bass-Modulation direkt auf eine laufende CPU-Instanz in `VfxWorld`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioReactiveModule(float sampleRate, int windowSize)` | Erzeugt ein Modul mit Standard-Modulation (`baseSize = 1.0`, `bassGain = 2.0`). | `sampleRate`: Abtastrate in Hz (&gt; 0)<br>`windowSize`: Fensterlänge in Samples (z. B. 512) | – |
| `AudioReactiveModule(float sampleRate, int windowSize, float baseSizeScale, float bassSizeGain, float baseSpawnRate, float bassRateGain)` | Erzeugt ein konfigurierbares audio-reaktives Modul. | `sampleRate`: Abtastrate in Hz (&gt; 0)<br>`windowSize`: Fensterlänge in Samples (&ge; 16)<br>`baseSizeScale`: Basis-Größenskalierung<br>`bassSizeGain`: zusätzliche Größenskalierung je Bass-Einheit<br>`baseSpawnRate`: Basis-Spawn-Rate<br>`bassRateGain`: zusätzliche Spawn-Rate je Bass-Einheit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AudioReactiveModule.BandEnergies analyzeAndApply(float[] samples, VfxWorld world, int handle)` | Analysiert ein PCM-Fenster und wendet die Band-Modulation sofort auf die angegebene CPU-Effekt-Instanz an. | `samples`: Monosignal in `[-1, 1]` (mindestens `windowSize` oder kürzer)<br>`world`: VFX-Welt<br>`handle`: Handle einer aktiven CPU-Instanz | berechnete Bandenergien | – |
| `static AudioReactiveModule.BandEnergies analyze(float[] samples, float sampleRate)` | Berechnet die Bandenergien (Bass, Mitten, Höhen) eines Hann-gefensterten PCM-Signals. | `samples`: Monosamples<br>`sampleRate`: Abtastrate in Hz | Bandenergien | – |
| `float currentSizeScale()` | Liefert die zuletzt berechnete Größenskalierung. | – | Größenskalierung | – |
| `float currentSpawnRate()` | Liefert die zuletzt berechnete Spawn-Rate. | – | Spawn-Rate | – |
| `float latencyMillis()` | Liefert die analytische Fenster-Latenz in Millisekunden. | – | Latenz in ms | – |
| `AudioReactiveModule.BandEnergies lastBands()` | Liefert die zuletzt gemessenen Bandenergien. | – | Bandenergien | – |

## `AudioReactiveModule.BandEnergies`

```text
static final record AudioReactiveModule.BandEnergies
```

Berechnete Energieanteile je Frequenzband (normiert auf `>= 0`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bass` | `float` | Energie im Bass-Band (20–250 Hz) |
| `mid` | `float` | Energie im Mitten-Band (250–2000 Hz) |
| `high` | `float` | Energie im Höhen-Band (2000–8000 Hz) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BandEnergies(float bass, float mid, float high)` | – | `bass`<br>`mid`<br>`high` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float bass()` | – | – | – | – |
| `float mid()` | – | – | – | – |
| `float high()` | – | – | – | – |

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

## `BlackbodyFireShading`

```text
final class BlackbodyFireShading
```

Physikalische Schwarzkörper-Emission nach Planck für volumetrisches Feuer und Rauch (`#4946`). Integriert das Planck-Strahlungsgesetz über 380–780 nm gegen die CIE-1931-2°-Normspektralwertkurven (analytischer Fit nach Wyman, Sloan &amp; Shirley 2013), wandelt nach linearem sRGB bzw. sRGB (IEC 61966-2-1) und mischt optional mit Rauchdichte per Beer-Lambert-Transmission.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlackbodyFireShading()` | Erzeugt ein Schwarzkörper-Shading-Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] temperatureToXyzChromaticity(double kelvin)` | Berechnet die normierte CIE-1931-Chromazität `[x, y, z]` für eine Temperatur in Kelvin. | `kelvin`: Farbtemperatur in Kelvin (&gt; 0) | `[x, y, z]` mit `x + y + z = 1` | – |
| `static float[] temperatureToLinearRgb(double kelvin)` | Berechnet die auf Maximum `1.0` normierte lineare sRGB-Farbe (D65) eines Schwarzkörpers. | `kelvin`: Temperatur in Kelvin (&gt; 0) | lineares `[r, g, b]` in `[0, 1]` | – |
| `static float[] temperatureToSrgb(double kelvin)` | Berechnet die gammakodierte sRGB-Farbe eines Schwarzkörpers (normiert auf Maximalwert `1.0`). | `kelvin`: Temperatur in Kelvin (&gt; 0) | `[r, g, b]` im sRGB-Raum `[0, 1]` | – |
| `static float[] shadeFireAndSmoke(double kelvin, float emissionIntensity, float smokeDensity, float smokeAlbedo, float ambientLight)` | Kombiniert Schwarzkörper-Emission mit Rauchdichte (Beer-Lambert-Dämpfung und Rauch-Streuanteil). | `kelvin`: Flammentemperatur in Kelvin<br>`emissionIntensity`: Emissionsstärke (&ge; 0)<br>`smokeDensity`: Rauchdichte (&ge; 0)<br>`smokeAlbedo`: Graustufen-Albedo des Rauchs in `[0, 1]`<br>`ambientLight`: Umgebungslichtstärke (&ge; 0) | lineares `[r, g, b]` | – |
| `static float linearToSrgb(float c)` | Konvertiert einen einzelnen linearen Kanal nach sRGB (IEC 61966-2-1). | `c`: linearer Wert in `[0, 1]` | sRGB-Wert in `[0, 1]` | – |

## `BoneTrailRenderer`

```text
final class BoneTrailRenderer
```

Erzeugt glatte Schwert- und Waffen-Trails zwischen zwei Bone-Sockets per Catmull-Rom-Unterteilung (`#4952`). Bei schnellen Bewegungen (z. B. 1 Schlag pro 100 ms) werden die Basis- und Spitzen-Spuren zwischen den aufgezeichneten Key-Samples kubisch interpoliert, sodass keine eckigen Segmente entstehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoneTrailRenderer()` | Erzeugt einen Trail-Renderer mit 8 Unterteilungen je Segment. | – | – |
| `BoneTrailRenderer(int subdivisionsPerSegment)` | Erzeugt einen Trail-Renderer mit wählbarer Catmull-Rom-Unterteilung. | `subdivisionsPerSegment`: Teilsegmente zwischen zwei Key-Samples (&ge; 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addSample(float timeSeconds, float bx, float by, float bz, float tx, float ty, float tz)` | Zeichnet ein neues Socket-Paar auf. | `timeSeconds`: Zeitstempel in Sekunden<br>`bx`: Basis X<br>`by`: Basis Y<br>`bz`: Basis Z<br>`tx`: Spitze X<br>`ty`: Spitze Y<br>`tz`: Spitze Z | – | – |
| `void clear()` | Entfernt alle aufgezeichneten Samples. | – | – | – |
| `List<BoneTrailRenderer.RibbonSlice> buildRibbon()` | Erzeugt den unterteilten Catmull-Rom-Ribbon-Streifen über alle aufgezeichneten Samples. | – | geordnete Liste von `RibbonSlice`-Querschnitten | – |
| `static float maxTipTurnAngleDegrees(List<BoneTrailRenderer.RibbonSlice> ribbon)` | Misst den größten Knickwinkel in Grad zwischen aufeinanderfolgenden Segmenten der Spitzen-Spur. | `ribbon`: erzeugter Ribbon-Streifen | maximaler Winkel in Grad | – |

## `BoneTrailRenderer.RibbonSlice`

```text
static final record BoneTrailRenderer.RibbonSlice
```

Erzeugter Ribbon-Punkt mit Basis-, Spitzen-Position und normierter U-Koordinate.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bx` | `float` | Basis X |
| `by` | `float` | Basis Y |
| `bz` | `float` | Basis Z |
| `tx` | `float` | Spitze X |
| `ty` | `float` | Spitze Y |
| `tz` | `float` | Spitze Z |
| `u` | `float` | Laufkoordinate in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RibbonSlice(float bx, float by, float bz, float tx, float ty, float tz, float u)` | – | `bx`<br>`by`<br>`bz`<br>`tx`<br>`ty`<br>`tz`<br>`u` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float bx()` | – | – | – | – |
| `float by()` | – | – | – | – |
| `float bz()` | – | – | – | – |
| `float tx()` | – | – | – | – |
| `float ty()` | – | – | – | – |
| `float tz()` | – | – | – | – |
| `float u()` | – | – | – | – |

## `BoneTrailRenderer.SocketSample`

```text
static final record BoneTrailRenderer.SocketSample
```

Zeitgestempeltes Socket-Paar an Basis und Spitze einer Waffe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeSeconds` | `float` | Zeitstempel in Sekunden |
| `bx` | `float` | Basis X |
| `by` | `float` | Basis Y |
| `bz` | `float` | Basis Z |
| `tx` | `float` | Spitze X |
| `ty` | `float` | Spitze Y |
| `tz` | `float` | Spitze Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SocketSample(float timeSeconds, float bx, float by, float bz, float tx, float ty, float tz)` | – | `timeSeconds`<br>`bx`<br>`by`<br>`bz`<br>`tx`<br>`ty`<br>`tz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float timeSeconds()` | – | – | – | – |
| `float bx()` | – | – | – | – |
| `float by()` | – | – | – | – |
| `float bz()` | – | – | – | – |
| `float tx()` | – | – | – | – |
| `float ty()` | – | – | – | – |
| `float tz()` | – | – | – | – |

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

## `DecalSpawnModule`

```text
final class DecalSpawnModule
```

Ringpuffer-Spawner für Kollisions-Decals (Einschusslöcher, Spritzer) mit fester Kapazität (`#4897`). Überschreitet die Anzahl aktiver Decals `capacity()` (Standard `500`), werden die ältesten Einträge automatisch ausgeblendet und als Slot recycelt. Reines Java ohne GPU-Abhängigkeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecalSpawnModule()` | Erzeugt einen Decal-Ringpuffer mit Standardkapazität (`500`) und `30 s` Lebensdauer. | – | – |
| `DecalSpawnModule(int capacity, float lifetimeSeconds, float fadeOutSeconds)` | Erzeugt einen konfigurierbaren Decal-Ringpuffer. | `capacity`: maximale gleichzeitige Decals (&ge; 1)<br>`lifetimeSeconds`: Lebensdauer je Decal in Sekunden (&gt; 0)<br>`fadeOutSeconds`: Ausblendzeit am Ende der Lebensdauer in Sekunden (&ge; 0) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long spawn(float x, float y, float z, float nx, float ny, float nz, float size)` | Erzeugt ein neues Decal bei einer Kollision; ist der Puffer voll, wird der älteste Slot recycelt. | `x`: Treffer-X<br>`y`: Treffer-Y<br>`z`: Treffer-Z<br>`nx`: Normale X<br>`ny`: Normale Y<br>`nz`: Normale Z<br>`size`: Decal-Größe in Metern | vergebene Decal-ID | – |
| `void update(float dt)` | Aktualisiert Alter und Ausblend-Alpha aller aktiven Decals und entfernt abgelaufene Einträge. | `dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `List<DecalSpawnModule.Decal> activeDecals()` | Liefert alle derzeit aktiven Decals in beliebiger Slot-Reihenfolge. | – | unveränderliche Liste | – |
| `DecalSpawnModule.Decal findById(long id)` | Sucht ein aktives Decal anhand seiner ID. | `id`: Decal-ID | Decal oder `null`, falls bereits verdrängt oder abgelaufen | – |
| `int capacity()` | Liefert die Kapazität des Ringpuffers. | – | maximale Decal-Anzahl | – |
| `int activeCount()` | Liefert die Anzahl der aktuell aktiven Decals. | – | aktive Decals | – |
| `long recycledCount()` | Liefert die Gesamtzahl der bisher überschriebenen (recycelten) Decals. | – | recycelte Decals | – |
| `void clear()` | Leert alle aktiven Decals (behalte aber die Kapazität). | – | – | – |

## `DecalSpawnModule.Decal`

```text
static final record DecalSpawnModule.Decal
```

Zustand eines einzelnen Projektions-Decals.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | monotone Decal-ID |
| `x` | `float` | Welt-X |
| `y` | `float` | Welt-Y |
| `z` | `float` | Welt-Z |
| `nx` | `float` | Oberflächennormale X |
| `ny` | `float` | Oberflächennormale Y |
| `nz` | `float` | Oberflächennormale Z |
| `size` | `float` | Größe in Metern |
| `alpha` | `float` | aktuelle Deckkraft in `[0, 1]` |
| `age` | `float` | Alter in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decal(long id, float x, float y, float z, float nx, float ny, float nz, float size, float alpha, float age)` | – | `id`<br>`x`<br>`y`<br>`z`<br>`nx`<br>`ny`<br>`nz`<br>`size`<br>`alpha`<br>`age` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float nx()` | – | – | – | – |
| `float ny()` | – | – | – | – |
| `float nz()` | – | – | – | – |
| `float size()` | – | – | – | – |
| `float alpha()` | – | – | – | – |
| `float age()` | – | – | – | – |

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

## `ParticleAttributeLayout`

```text
final class ParticleAttributeLayout
```

Kompiliertes SoA-Partikel-Attribut-Schema mit automatischer Eliminierung ungenutzter Attribute (`#4940`). Emitter deklarieren benutzerdefinierte Attribute mit Typ und Größe. Beim Kompilieren werden alle ungenutzten Attribute vollständig entfernt (belegen exakt `0` Bytes), aktive Attribute werden kompakt nach absteigender Feldgröße in SoA-Arrays gepackt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int bytesPerParticle()` | Liefert die Anzahl der Bytes je Partikel über alle aktiven Attribute. | – | Bytes je Partikel | – |
| `long totalBufferBytes(int particleCount)` | Berechnet die benötigte Gesamtgröße der SoA-Puffer für `particleCount` Partikel. | `particleCount`: Partikelanzahl (&ge; 0) | Gesamtgröße in Bytes | – |
| `long allocatedBytesFor(String name, int particleCount)` | Liefert die tatsächlich belegten Bytes eines Attributs (exakt `0` bei eliminierten Attributen). | `name`: Attributname<br>`particleCount`: Partikelanzahl | belegte Bytes | – |
| `ParticleAttributeLayout.AttributeSlot slot(String name)` | Liefert den Slot zu einem Attributnamen. | `name`: Attributname | Slot oder `null` | – |
| `List<ParticleAttributeLayout.AttributeSlot> activeAttributes()` | Liefert alle aktiven (nicht eliminierten) Attribute in Pack-Reihenfolge. | – | unveränderliche Liste | – |
| `List<String> eliminatedAttributes()` | Liefert die Namen aller eliminierten (ungenutzten) Attribute. | – | unveränderliche Liste | – |

## `ParticleAttributeLayout.AttributeSlot`

```text
static final record ParticleAttributeLayout.AttributeSlot
```

Kompiliertes Attribut im SoA-Layout.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Attributname |
| `type` | `ParticleAttributeLayout.AttributeType` | Datentyp |
| `byteSize` | `int` | Bytes je Partikel (0 bei eliminierten Attributen) |
| `arrayIndex` | `int` | Index des SoA-Arrays (`-1` bei eliminierten Attributen) |
| `active` | `boolean` | `true`, wenn genutzt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttributeSlot(String name, ParticleAttributeLayout.AttributeType type, int byteSize, int arrayIndex, boolean active)` | – | `name`<br>`type`<br>`byteSize`<br>`arrayIndex`<br>`active` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ParticleAttributeLayout.AttributeType type()` | – | – | – | – |
| `int byteSize()` | – | – | – | – |
| `int arrayIndex()` | – | – | – | – |
| `boolean active()` | – | – | – | – |

## `ParticleAttributeLayout.AttributeType`

```text
static final enum ParticleAttributeLayout.AttributeType
```

Typ eines benutzerdefinierten Partikel-Attributs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | Einzelner 32-Bit-Float (4 Bytes). |
| `VEC2` | 2D-Float-Vektor (8 Bytes). |
| `VEC3` | 3D-Float-Vektor (12 Bytes). |
| `VEC4` | 4D-Float-Vektor bzw. RGBA-Farbe (16 Bytes). |
| `INT` | Einzelner 32-Bit-Integer (4 Bytes). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ParticleAttributeLayout.AttributeType[] values()` | – | – | – | – |
| `static ParticleAttributeLayout.AttributeType valueOf(String name)` | – | `name` | – | – |
| `int byteSize()` | Liefert die Größe des Attributs je Partikel in Bytes. | – | Byte-Größe | – |

## `ParticleAttributeLayout.Builder`

```text
static final class ParticleAttributeLayout.Builder
```

Builder zum Deklarieren und Kompilieren eines Attribut-Schemas.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Builder()` | Erzeugt einen leeren Schema-Builder. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ParticleAttributeLayout.Builder declare(String name, ParticleAttributeLayout.AttributeType type, boolean isUsed)` | Deklariert ein benutzerdefiniertes Attribut (initial ungenutzt, sofern `used == false`). | `name`: Attributname<br>`type`: Attributtyp<br>`isUsed`: ob das Attribut vom Emitter gelesen/geschrieben wird | `this` | – |
| `ParticleAttributeLayout.Builder markUsed(String name)` | Markiert ein bereits deklariertes Attribut als genutzt. | `name`: Attributname | `this` | – |
| `ParticleAttributeLayout build()` | Kompiliert das minimale SoA-Layout und eliminiert alle ungenutzten Attribute. | – | kompiliertes Schema | – |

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

## `ParticleLightModule`

```text
final class ParticleLightModule
```

Budgetbegrenzte Auswahl der hellsten Partikel-Punktlichter für den Renderer (`#4890`). Aus beliebig vielen eingereichten Lichtpartikeln eines Frames werden deterministisch höchstens `maxLights()` Einträge mit der höchsten wahrgenommenen Helligkeit (`intensity * (0.2126*r + 0.7152*g + 0.0722*b)`) behalten. Reines Java ohne GPU-Abhängigkeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleLightModule()` | Erzeugt ein Lichtbudget-Modul mit Standardlimit (`64` Lichter). | – | – |
| `ParticleLightModule(int maxLights)` | Erzeugt ein Lichtbudget-Modul mit konfigurierbarer Obergrenze. | `maxLights`: maximale gleichzeitige Lichter (&ge; 1) | `IllegalArgumentException`: bei `maxLights < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginFrame()` | Leert die Auswahl für einen neuen Frame. | – | – | – |
| `boolean submit(ParticleLightModule.ParticleLight light)` | Reicht ein Lichtpartikel ein. Ist das Budget voll, verdrängt ein helleres Licht das dunkelste. | `light`: Lichtpartikel | `true`, wenn das Licht aktuell in der Auswahl enthalten ist | – |
| `List<ParticleLightModule.ParticleLight> selectedLights()` | Liefert die ausgewählten Lichter absteigend nach Helligkeit sortiert. | – | unveränderliche Liste mit höchstens `maxLights()` Einträgen | – |
| `int maxLights()` | Liefert das konfigurierte Lichtlimit. | – | maximale Lichteranzahl | – |
| `int selectedCount()` | Liefert die Anzahl der im aktuellen Frame ausgewählten Lichter. | – | ausgewählte Lichter | – |
| `int submittedCount()` | Liefert die Gesamtzahl der im aktuellen Frame eingereichten Lichter. | – | eingereichte Lichter | – |

## `ParticleLightModule.ParticleLight`

```text
static final record ParticleLightModule.ParticleLight
```

Registriertes Partikel-Punktlicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Welt-X |
| `y` | `float` | Welt-Y |
| `z` | `float` | Welt-Z |
| `r` | `float` | Rotanteil (&ge; 0) |
| `g` | `float` | Grünanteil (&ge; 0) |
| `b` | `float` | Blauanteil (&ge; 0) |
| `intensity` | `float` | Lichtstärke (&ge; 0) |
| `radius` | `float` | Wirkungsradius (&gt; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleLight(float x, float y, float z, float r, float g, float b, float intensity, float radius)` | – | `x`<br>`y`<br>`z`<br>`r`<br>`g`<br>`b`<br>`intensity`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float brightness()` | Berechnet die wahrgenommene Helligkeit (Rec.709-Luminanz mal Intensität). | – | Helligkeitswert (&ge; 0) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float intensity()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `ParticleMorphTargets`

```text
final class ParticleMorphTargets
```

Steuert den Morph-Übergang von Partikeln zu Oberflächenpunkten eines Ziel-Meshes (`#4948`). Ordnet jedem Partikel deterministisch einen Zielpunkt auf der Oberfläche zu und interpoliert die Positionen über eine stetige Smoothstep-Kurve. Nach Ablauf der Morph-Dauer befinden sich 100 % der Partikel exakt auf ihren Zielpunkten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleMorphTargets(float[] startPositions, float[] surfacePoints, float morphDurationSeconds)` | Erzeugt einen Morph-Controller für `startPositions` hin zu `surfacePoints`. | `startPositions`: Startpositionen (`3 * particleCount` Floats)<br>`surfacePoints`: Zielpunkte auf der Zieloberfläche (`3 * surfaceCount` Floats, mind. 1 Punkt)<br>`morphDurationSeconds`: Dauer des Morph-Übergangs in Sekunden (&gt; 0) | `IllegalArgumentException`: bei ungültigen Arraylängen oder Dauer |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset()` | Setzt die Morph-Animation auf den Ausgangszustand zurück. | – | – | – |
| `void update(float dt)` | Schreitet die Morph-Animation um `dt` Sekunden fort. | `dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `float onSurfaceFraction(float tolerance)` | Berechnet den Anteil der Partikel, deren Abstand zum Zielpunkt höchstens `tolerance` beträgt. | `tolerance`: maximaler Abstand in Metern (&ge; 0) | Anteil in `[0, 1]` | – |
| `float[] positions()` | Liefert eine Kopie der aktuellen Partikelpositionen (`3 * particleCount` Floats). | – | Positionen | – |
| `int particleCount()` | Liefert die Anzahl der Partikel. | – | Partikelanzahl | – |
| `boolean isComplete()` | Liefert `true`, sobald die Morph-Dauer vollständig abgeschlossen ist. | – | `true` bei Abschluss | – |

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

## `PersistentVfxHandle`

```text
final class PersistentVfxHandle
```

Verwaltet persistente VFX-Handles (z. B. Spieler-Aura), die Szenenwechsel ohne Neustart oder Sprung überleben (`#4960`). Bei `onSceneChange()` werden ausschließlich transiente Szeneneffekte gestoppt; als persistent markierte Effekte laufen mit unverändertem `VfxWorld`-Handle und kontinuierlicher Partikelanzahl weiter.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentVfxHandle(VfxWorld world)` | Erzeugt eine Handle-Verwaltung für die angegebene `VfxWorld`. | `world`: VFX-Welt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int spawn(String id, EmitterAsset asset, float x, float y, float z, long seed, boolean persistent)` | Registriert und startet einen neuen Effekt. | `id`: eindeutige Effekt-ID<br>`asset`: Emitter-Asset<br>`x`: Start-X<br>`y`: Start-Y<br>`z`: Start-Z<br>`seed`: Zufalls-Seed<br>`persistent`: `true`, um Szenenwechsel zu überleben | Handle in `VfxWorld` | – |
| `int onSceneChange()` | Führt einen Szenenwechsel aus: stoppt alle transienten Effekte und erhält alle persistenten Effekte ohne Neustart. | – | Anzahl der gestoppten transienten Effekte | – |
| `PersistentVfxHandle.Entry entry(String id)` | Liefert den Eintrag zu einer Effekt-ID. | `id`: Effekt-ID | Eintrag oder `null` | – |
| `Map<String, PersistentVfxHandle.Entry> entries()` | Liefert alle aktuell verwalteten Einträge unveränderlich. | – | Map von ID zu Eintrag | – |

## `PersistentVfxHandle.Entry`

```text
static final record PersistentVfxHandle.Entry
```

Metadaten eines verwalteten Effekts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | logische Effekt-ID |
| `handle` | `int` | aktives `VfxWorld`-Handle |
| `persistent` | `boolean` | `true`, falls der Effekt Szenenwechsel überleben soll |
| `spawnCount` | `int` | Anzahl der Initialisierungen (bleibt bei persistenten Effekten konstant `1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, int handle, boolean persistent, int spawnCount)` | – | `id`<br>`handle`<br>`persistent`<br>`spawnCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int handle()` | – | – | – | – |
| `boolean persistent()` | – | – | – | – |
| `int spawnCount()` | – | – | – | – |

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

## `PrewarmModule`

```text
final class PrewarmModule
```

Vorsimulation (Warm-Up) für Partikel-Effekte, damit Rauch und Feuer beim Start sofort vollständig erscheinen (`#4900`). Simuliert eine `VfxWorld` beim Start deterministisch in festen Zeitschritten um die konfigurierte Vorwärmzeit vor, sodass die Partikelzahl und Altersverteilung exakt einem entsprechend lange gelaufenen Effekt entsprechen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrewarmModule(float prewarmSeconds)` | Erzeugt ein Warm-Up-Modul mit fester Schrittweite `1/60 s`. | `prewarmSeconds`: Vorwärmdauer in Sekunden (&ge; 0) | – |
| `PrewarmModule(float prewarmSeconds, float stepDt)` | Erzeugt ein Warm-Up-Modul mit wählbarer Simulationsschrittweite. | `prewarmSeconds`: Vorwärmdauer in Sekunden (&ge; 0)<br>`stepDt`: feste Schrittweite in Sekunden (&gt; 0) | `IllegalArgumentException`: bei ungültigen Zeitwerten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int prewarm(VfxWorld world)` | Simuliert alle aktiven Effekte der übergebenen `VfxWorld` um die Vorwärmdauer vor. | `world`: VFX-Welt | Anzahl der ausgeführten Simulationsschritte | – |
| `float prewarmSeconds()` | Liefert die konfigurierte Vorwärmzeit in Sekunden. | – | Sekunden | – |
| `float stepDt()` | Liefert die feste Simulationsschrittweite in Sekunden. | – | Sekunden | – |

## `RefractionDistortionPass`

```text
final class RefractionDistortionPass
```

Screen-Space-2D-Brechung über eine Normal-Map (`#1472`). Jeder Pixel liest den Hintergrund an einer Stelle, die aus dem Brechungsgesetz von Snell folgt: Ein Strahl senkrecht zum Bild trifft auf die Normale `n = (nx, ny, nz)` und wird mit dem Verhältnis `eta = 1 / ior` gebrochen. Die Normal-Map speichert `(nx, ny)` je Pixel, `nz` folgt daraus mit `nz = sqrt(1 - nx² - ny²)`. Die seitliche Verschiebung der gebrochenen Richtung wird mit `strength` (Pixel) skaliert. Für `ior == 1` oder `strength == 0` wird der Hintergrund unverändert kopiert, das Ergebnis ist dann bit-identisch zur Eingabe. Der Hintergrund ist RGBA mit vier Floats je Pixel. Das Abtasten erfolgt bilinear mit Randklemmung. Die Klasse ist zustandslos.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(float[] background, float[] normals, int width, int height, float ior, float strength, float[] out)` | Berechnet das gebrochene Hintergrundbild. | `background`: RGBA-Hintergrund, vier Floats je Pixel, Länge `width * height * 4`<br>`normals`: Normal-Map als `(nx, ny)` je Pixel, Länge `width * height * 2`; Werte werden auf den Einheitskreis begrenzt<br>`width`: Breite in Pixeln (`> 0`)<br>`height`: Höhe in Pixeln (`> 0`)<br>`ior`: Brechungsindex des Mediums (`> 0`); `1` bedeutet keine Brechung<br>`strength`: Skalierung des Versatzes in Pixeln (`>= 0`)<br>`out`: Zielpuffer derselben Länge wie `background` | – | `IllegalArgumentException`: bei ungültigen Längen oder Parametern |

## `RibbonOutputModule`

```text
final class RibbonOutputModule
```

Verbindet geordnete Partikelpositionen zu einem verdrehungsfreien Ribbon-Band mit Breiten-, UV- und Twist-Korrektur (`#4959`). Nutzt Parallel-Transport (Bishop-Frame) entlang der Tangente statt Frenet-Normalen, sodass auch bei 180°-Richtungswechseln kein Umklappen und keine Selbstüberschneidung des Bandes auftritt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RibbonOutputModule()` | Erzeugt ein Ribbon-Output-Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<RibbonOutputModule.RibbonVertexPair> buildRibbon(float[] points, BezierCurve widthCurve, BezierCurve twistRadAtCurve)` | Erzeugt ein verdrehungsfreies Band entlang der übergebenen Partikelkette. | `points`: Partikelpositionen (`3 * count` Floats, mindestens 2 Punkte)<br>`widthCurve`: Breitenkurve über `u ∈ [0, 1]`<br>`twistRadAtCurve`: optionaler Zusatz-Twist in Radiant (kann `null` sein) | geordnete Querschnitte des Bandes | – |
| `static boolean isTwistFree(List<RibbonOutputModule.RibbonVertexPair> ribbon)` | Prüft, ob benachbarte Band-Querschnitte konsistent orientiert sind (keine Twist-Umklappung / Selbstüberschneidung). | `ribbon`: erzeugtes Band | `true`, wenn alle aufeinanderfolgenden Seitenvektoren ein positives Skalarprodukt haben | – |

## `RibbonOutputModule.RibbonVertexPair`

```text
static final record RibbonOutputModule.RibbonVertexPair
```

Ein Querschnitt des erzeugten Bandes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lx` | `float` | linker Rand X |
| `ly` | `float` | linker Rand Y |
| `lz` | `float` | linker Rand Z |
| `rx` | `float` | rechter Rand X |
| `ry` | `float` | rechter Rand Y |
| `rz` | `float` | rechter Rand Z |
| `u` | `float` | Laufkoordinate entlang des Bandes in `[0, 1]` |
| `width` | `float` | verwendete Breite |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RibbonVertexPair(float lx, float ly, float lz, float rx, float ry, float rz, float u, float width)` | – | `lx`<br>`ly`<br>`lz`<br>`rx`<br>`ry`<br>`rz`<br>`u`<br>`width` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float lx()` | – | – | – | – |
| `float ly()` | – | – | – | – |
| `float lz()` | – | – | – | – |
| `float rx()` | – | – | – | – |
| `float ry()` | – | – | – | – |
| `float rz()` | – | – | – | – |
| `float u()` | – | – | – | – |
| `float width()` | – | – | – | – |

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

## `TextGlyphEmitter`

```text
final class TextGlyphEmitter
```

Erzeugt Partikel-Positionen entlang der Konturen von Text-Glyphenmasken (`#4949`). Extrahiert sämtliche Randpixel einer binären Glyphenmaske (Vordergrundpixel mit mindestens einem Hintergrund- oder Randnachbarn) und verteilt Partikel deterministisch über diese Kontur. Bietet zusätzlich eine Rück-Rasterung zur automatisierten Überprüfung der Lesbarkeit gegen die Originalmaske.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextGlyphEmitter(int width, int height, boolean[] mask)` | Erzeugt einen Glyphen-Emitter aus einer binären Maske (`width * height`). | `width`: Maskenbreite in Pixeln (&gt; 0)<br>`height`: Maskenhöhe in Pixeln (&gt; 0)<br>`mask`: Foreground-Maske (zeilenweise) | `IllegalArgumentException`: bei ungültigen Abmessungen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] emitContourParticles(int count, float scale)` | Verteilt `count` Partikel deterministisch auf den extrahierten Konturpunkten. | `count`: Anzahl der zu erzeugenden Partikel (&ge; 0)<br>`scale`: Pixel-zu-Welt-Skalierungsfaktor (&gt; 0) | gepackte Positionen (`[x, y, z]` je Partikel) | – |
| `boolean[] rasterize(float[] positions, float scale)` | Rastert Partikelpositionen zurück in eine binäre Maske gleicher Größe wie die Glyphenmaske. | `positions`: gepackte Partikelpositionen (`3 * count` Floats)<br>`scale`: verwendeter Pixel-zu-Welt-Skalierungsfaktor | gerasterte Maske (`width * height`) | – |
| `float contourCoverage(boolean[] rasterized)` | Berechnet den Anteil der Konturpixel, die durch die gerasterte Partikelmaske abgedeckt werden. | `rasterized`: gerasterte Partikelmaske | Abdeckung in `[0, 1]` | – |
| `List<TextGlyphEmitter.ContourPoint> contourPoints()` | Liefert die extrahierten Konturpunkte. | – | unveränderliche Punktliste | – |

## `TextGlyphEmitter.ContourPoint`

```text
static final record TextGlyphEmitter.ContourPoint
```

2D-Konturpunkt in Pixelkoordinaten der Glyphenmaske.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | Spalte |
| `y` | `int` | Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContourPoint(int x, int y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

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

## `VectorFieldModule`

```text
final class VectorFieldModule
```

Kraft- und Vektorfeld-Modul für Partikel (Wirbel, Attraktor, Drag sowie 3D-Gitterfeld) (`#4889`). Bietet analytische Felder und trilinear interpolierte 3D-Vektorfeld-Abtastung. Für Wirbelfelder steht ein RK4-Integrator (`advectVortexRk4`) bereit, der Partikel präzise auf der analytischen Kreisbahn führt. Reines Java ohne interne oder GPU-Abhängigkeiten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VectorFieldModule()` | Erzeugt ein Vektorfeld-Modul. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sampleVortex(float px, float py, float pz, float cx, float cy, float cz, float axisX, float axisY, float axisZ, float angularSpeed, float[] out)` | Berechnet die Geschwindigkeit eines analytischen Wirbelfelds um die Achse `(axisX, axisY, axisZ)`. | `px`: Partikel-X<br>`py`: Partikel-Y<br>`pz`: Partikel-Z<br>`cx`: Wirbelzentrum X<br>`cy`: Wirbelzentrum Y<br>`cz`: Wirbelzentrum Z<br>`axisX`: normierte Wirbelachse X<br>`axisY`: normierte Wirbelachse Y<br>`axisZ`: normierte Wirbelachse Z<br>`angularSpeed`: Winkelgeschwindigkeit in rad/s<br>`out`: Zielarray (mindestens 3 Floats) | – | – |
| `void advectVortexRk4(float[] pos, float cx, float cy, float cz, float axisX, float axisY, float axisZ, float angularSpeed, float dt)` | Integriert einen Partikel im Wirbelfeld mit klassischer Runge-Kutta-4-Ordnung (kreisstabil). | `pos`: Position `[x, y, z]` (wird in-place aktualisiert)<br>`cx`: Wirbelzentrum X<br>`cy`: Wirbelzentrum Y<br>`cz`: Wirbelzentrum Z<br>`axisX`: normierte Achse X<br>`axisY`: normierte Achse Y<br>`axisZ`: normierte Achse Z<br>`angularSpeed`: Winkelgeschwindigkeit in rad/s<br>`dt`: Zeitschritt in Sekunden | – | – |
| `void sampleAttractor(float px, float py, float pz, float tx, float ty, float tz, float strength, float[] out)` | Berechnet eine radiale Attraktor-Beschleunigung hin zum Zielpunkt. | `px`: Partikel-X<br>`py`: Partikel-Y<br>`pz`: Partikel-Z<br>`tx`: Ziel-X<br>`ty`: Ziel-Y<br>`tz`: Ziel-Z<br>`strength`: Beschleunigungsstärke<br>`out`: Zielarray (mindestens 3 Floats) | – | – |
| `void applyDrag(float[] vel, float drag, float dt)` | Wendet exponentielle Drag-Dämpfung auf einen Geschwindigkeitsvektor an. | `vel`: Geschwindigkeit `[vx, vy, vz]` (in-place)<br>`drag`: Drag-Koeffizient (&ge; 0)<br>`dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `static void sampleGridTrilinear(float[] grid, int sizeX, int sizeY, int sizeZ, float u, float v, float w, float[] out)` | Tastet ein regelmäßiges 3D-Vektorfeld (z. B. aus `.fga`) trilinear an normierten Koordinaten `u, v, w ∈ [0, 1]` ab. | `grid`: Vektorfeld (`sizeX * sizeY * sizeZ * 3` Floats)<br>`sizeX`: Gitterbreite<br>`sizeY`: Gitterhöhe<br>`sizeZ`: Gittertiefe<br>`u`: Koordinate X in `[0, 1]`<br>`v`: Koordinate Y in `[0, 1]`<br>`w`: Koordinate Z in `[0, 1]`<br>`out`: Zielarray (mindestens 3 Floats) | – | – |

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

## `VfxCameraImpulse`

```text
final class VfxCameraImpulse
```

Kopplung von VFX-Ereignissen an Kamera-Impulse und Post-Effekte (Chromatik, Vignette) mit Distanzabfall (`#4958`). Im Modus `Falloff#INVERSE_DISTANCE` halbiert sich die Impulsstärke exakt bei Verdopplung der Distanz zur Effektquelle.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxCameraImpulse(float baseImpulse, float baseChromatic, float baseVignette, float referenceDistance)` | Erzeugt eine Impuls-Definition mit reziprokem Distanzabfall (`1/d`). | `baseImpulse`: Impulsstärke bei `referenceDistance` (&ge; 0)<br>`baseChromatic`: chromatische Aberration bei `referenceDistance` (&ge; 0)<br>`baseVignette`: Vignette bei `referenceDistance` (&ge; 0)<br>`referenceDistance`: Referenzdistanz (&gt; 0) | – |
| `VfxCameraImpulse(float baseImpulse, float baseChromatic, float baseVignette, float referenceDistance, float maxDistance, VfxCameraImpulse.Falloff falloff)` | Erzeugt eine vollständig konfigurierbare Impuls-Definition. | `baseImpulse`: Impulsstärke (&ge; 0)<br>`baseChromatic`: chromatische Aberration (&ge; 0)<br>`baseVignette`: Vignetten-Stärke (&ge; 0)<br>`referenceDistance`: Referenzdistanz (&gt; 0)<br>`maxDistance`: Maximalradius (&gt; `referenceDistance` oder unendlich)<br>`falloff`: Abfallfunktion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float attenuation(float distance)` | Berechnet den Dämpfungsfaktor in `[0, 1]` für eine gegebene Distanz. | `distance`: Distanz in Metern (&ge; 0) | Dämpfungsfaktor | – |
| `VfxCameraImpulse.Sample evaluate(float srcX, float srcY, float srcZ, float camX, float camY, float camZ)` | Wertet Impuls und Post-Effekte zwischen Quelle und Kamera aus. | `srcX`: Quellen-X<br>`srcY`: Quellen-Y<br>`srcZ`: Quellen-Z<br>`camX`: Kamera-X<br>`camY`: Kamera-Y<br>`camZ`: Kamera-Z | gedämpfte Effektstärke | – |

## `VfxCameraImpulse.Falloff`

```text
static final enum VfxCameraImpulse.Falloff
```

Distanzabfall-Gesetz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INVERSE_DISTANCE` | Reziprok zur Distanz (`ref / d`): doppelte Distanz = halbe Stärke. |
| `INVERSE_SQUARE` | Quadratisch reziprok (`(ref / d)²`): doppelte Distanz = Viertelstärke. |
| `LINEAR` | Linear zwischen Referenzdistanz und Maximalradius. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxCameraImpulse.Falloff[] values()` | – | – | – | – |
| `static VfxCameraImpulse.Falloff valueOf(String name)` | – | `name` | – | – |

## `VfxCameraImpulse.Sample`

```text
static final record VfxCameraImpulse.Sample
```

Berechnete Kamera- und Post-Effekt-Antwort an einer Listener-Position.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `impulseStrength` | `float` | gedämpfte Kamera-Impulsstärke |
| `chromaticAberration` | `float` | gedämpfte chromatische Aberration |
| `vignetteIntensity` | `float` | gedämpfte Vignetten-Stärke |
| `distance` | `float` | gemessene Distanz zur Quelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(float impulseStrength, float chromaticAberration, float vignetteIntensity, float distance)` | – | `impulseStrength`<br>`chromaticAberration`<br>`vignetteIntensity`<br>`distance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float impulseStrength()` | – | – | – | – |
| `float chromaticAberration()` | – | – | – | – |
| `float vignetteIntensity()` | – | – | – | – |
| `float distance()` | – | – | – | – |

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

## `VfxParameterBinding`

```text
final class VfxParameterBinding
```

Bindet exponierte VFX-Effektparameter (Rate, Größe, Farbe) an Gameplay-Zustände bzw. State-Keys (`#4904`). Änderungen an einem gebundenen State-Key werden über `apply` sofort und ohne Verzögerung im selben Frame auf die laufende CPU-Instanz in `VfxWorld` übertragen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxParameterBinding()` | Erzeugt eine leere Parameter-Bindungstabelle. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxParameterBinding bindFloat(String paramName, String stateKey, VfxParameterBinding.Target target)` | Bindet einen skalaren Effektparameter (`Target#SPAWN_RATE` oder `Target#SIZE_SCALE`) an einen State-Key. | `paramName`: exponierter Parametername<br>`stateKey`: State-Key<br>`target`: skalares Ziel | `this` | `IllegalArgumentException`: wenn `target == Target.COLOR` |
| `VfxParameterBinding bindColor(String paramName, String stateKey)` | Bindet die Effektfarbe (`Target#COLOR`) an einen State-Key. | `paramName`: exponierter Parametername<br>`stateKey`: State-Key | `this` | – |
| `List<VfxParameterBinding.Binding> bindings()` | Liefert alle konfigurierten Bindungen unveränderlich. | – | Bindungsliste | – |
| `int apply(VfxWorld world, int handle, Function<String, Object> stateLookup)` | Überträgt alle vorhandenen State-Werte unmittelbar auf die angegebene CPU-Effekt-Instanz. Unterstützte Farbwerte sind `ColorRgba`, `VfxParam.ColorValue`, `float[3..4]`, Listen aus Zahlen (Länge 3–4) sowie Hex-Strings (`#RRGGBB` oder `#RRGGBBAA`). Fehlende State-Keys (`null`) werden übersprungen. | `world`: VFX-Welt<br>`handle`: Handle der aktiven CPU-Instanz<br>`stateLookup`: Lookup-Funktion vom State-Key zum aktuellen Wert | Anzahl der aktualisierten Parameter | – |

## `VfxParameterBinding.Binding`

```text
static final record VfxParameterBinding.Binding
```

Einzelne Bindungsregel zwischen State-Key und Effektparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `paramName` | `String` | exponierter Name im Effekt |
| `stateKey` | `String` | Schlüssel im Gameplay-Zustand |
| `target` | `VfxParameterBinding.Target` | Zielparameter in `VfxWorld` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binding(String paramName, String stateKey, VfxParameterBinding.Target target)` | Validiert Parametername, State-Key und Ziel. | `paramName`: Parametername<br>`stateKey`: State-Key<br>`target`: Zielparameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String paramName()` | – | – | – | – |
| `String stateKey()` | – | – | – | – |
| `VfxParameterBinding.Target target()` | – | – | – | – |

## `VfxParameterBinding.ColorRgba`

```text
static final record VfxParameterBinding.ColorRgba
```

Lineare RGBA-Farbe für Bindungs-Werte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `float` | Rot |
| `g` | `float` | Grün |
| `b` | `float` | Blau |
| `a` | `float` | Deckkraft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorRgba(float r, float g, float b, float a)` | Validiert, dass alle Kanäle endlich sind. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Deckkraft | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float a()` | – | – | – | – |

## `VfxParameterBinding.Target`

```text
static final enum VfxParameterBinding.Target
```

Zielparameter einer laufenden CPU-Effekt-Instanz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPAWN_RATE` | Spawn-Rate in Partikeln pro Sekunde. |
| `SIZE_SCALE` | Multiplikative Größenskalierung. |
| `COLOR` | Multiplikative RGBA-Tönung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxParameterBinding.Target[] values()` | – | – | – | – |
| `static VfxParameterBinding.Target valueOf(String name)` | – | `name` | – | – |
