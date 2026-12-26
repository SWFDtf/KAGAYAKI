# `de.swfdtf.graphics`: TonalArtHatchPass bis VirtualTileMap2D

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `TonalArtHatchPass`

```text
final class TonalArtHatchPass implements AutoCloseable
```

Schraffur-Filter für Rückblenden: sechs ineinander geschachtelte Tonal-Art-Maps, stufenlos nach Helligkeit gemischt und nach der Flächennormale ausgerichtet (`#1738`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LEVELS` | `int` | `6` | Dichtestufen. |
| `SIZE` | `int` | `64` | Kantenlänge einer Map. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TonalArtHatchPass()` | Erzeugt und lädt die Maps. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[][] tonalArtMaps(long seed)` | Erzeugt kachelbare Maps (255 = Papier). Jede Stufe enthält alle Striche der vorigen. | `seed`: Startwert | `{@value #LEVELS}` Maps mit `SIZE*SIZE` Grauwerten | – |
| `void render(int color, int normal, int targetFbo, int width, int height)` | Wendet den Filter an. | `color`: beleuchtete Szene<br>`normal`: Normalen (RGB, -1 bis 1)<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `ToneMappingPass`

```text
final class ToneMappingPass
```

Tone-Mapping für lineare HDR-Framebuffers (`GL_RGBA16F`) mit Farbtonerhalt (`#1435`). Zwei Operatoren stehen zur Wahl: • `Operator#AGX`: AgX nach Sobotka/Blender/Filament (Rec.-2020-Inset, Log2-Kodierung über `[−12,47393; 4,026069]` EV, Sigmoid-Kontrastpolynom, Outset, Gamma 2,2). • `Operator#ACES2_APPROX`: Näherung an ACES 2.0 — dessen Tonescale-Form `(x/(x+s))^g` auf der Maximumsnorm (Verhältnisse bleiben erhalten) mit Pfad zu Weiß ab Intensität `> 1`. Die Hellwig-JMh-Farberscheinung, Chroma-Kompression und Gamut-Cusp-Tabellen des echten ACES-2.0-Output-Transforms sind nicht enthalten. Beide laufen über denselben Farbtonerhalt: Nach der Kurve wird der OKLab-Farbtonwinkel des (belichteten) Eingangs auf das Ergebnis übertragen (Helligkeit und Chroma des Ergebnisses bleiben, bei Überschreiten des sRGB-Gamuts wird die Chroma bei konstantem Farbton und konstanter Helligkeit reduziert). Eingang und Ausgang sind lineares sRGB/Rec.&nbsp;709; die Ausgabe liegt in `[0, 1]`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | – | Fragment-Shader (GLSL 3.30): liest `uHdr`, wendet Belichtung, Operator und Farbtonerhalt an. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToneMappingPass(ToneMappingPass.Operator operator, boolean hueRestore)` | Erzeugt den Pass. | `operator`: Operator<br>`hueRestore`: `true` überträgt den OKLab-Farbtonwinkel des Eingangs auf das Ergebnis | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ToneMappingPass.Operator operator()` | Liefert den Operator. | – | Operator | – |
| `double[] map(double r, double g, double b)` | Bildet einen linearen HDR-Wert ab. | `r`: Rot (linear, `≥ 0`, bereits belichtet)<br>`g`: Grün<br>`b`: Blau | lineares sRGB in `[0, 1]` | – |
| `static double[] toOklab(double[] rgb)` | Wandelt lineares sRGB in OKLab. | `rgb`: lineares sRGB | `{L, a, b}` | – |
| `static double oklabHueDegrees(double r, double g, double b)` | Liefert den OKLab-Farbtonwinkel einer linearen sRGB-Farbe. | `r`: Rot (linear)<br>`g`: Grün<br>`b`: Blau | Winkel in Grad `[0, 360)` | – |
| `static double oklabChroma(double r, double g, double b)` | Liefert die OKLab-Chroma einer linearen sRGB-Farbe. | `r`: Rot (linear)<br>`g`: Grün<br>`b`: Blau | Chroma | – |
| `static double hueDistanceDegrees(double a, double b)` | Liefert den kleinsten Winkelabstand zweier Farbtonwinkel. | `a`: Winkel in Grad<br>`b`: Winkel in Grad | Abstand `[0, 180]` | – |

## `ToneMappingPass.Operator`

```text
static final enum ToneMappingPass.Operator
```

Tone-Mapping-Operator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AGX` | AgX. |
| `ACES2_APPROX` | Näherung an ACES 2.0 (siehe Klassenbeschreibung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ToneMappingPass.Operator[] values()` | – | – | – | – |
| `static ToneMappingPass.Operator valueOf(String name)` | – | `name` | – | – |

## `ToonRampShading`

```text
final class ToonRampShading
```

Toon-Shading mit 1D-Rampe, MatCap und getönter Schattenfarbe (`#1692`). `farbe = albedo · mix(schattenton, 1, rampe(N·L)) + matcap`. Die Rampe ist eine 1D-Textur (hier als `N×1`-2D-Textur), das MatCap wird mit der View-Normale abgetastet. Ein rot-violetter Schattenton verschiebt den Hautschatten warm statt ins Grau.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FUNCTION_GLSL` | `String` | `"uniform sampler2D uRamp; uniform sampler2D uMatCap; vec3 toonShade(vec3 albedo, float nDotL, vec3 viewNormal, vec3 shadowTint, float matCapStrength) { float lit = texture(uRamp, vec2(nDotL * 0.5 + 0.5, 0.5)).r; vec3 matcap = texture(uMatCap, normalize(viewNormal).xy * 0.5 + 0.5).rgb; return albedo * mix(shadowTint, vec3(1.0), lit) + matcap * matCapStrength; } "` | GLSL-Funktion `toonShade(albedo, nDotL, viewNormal, shadowTint, matCapStrength)`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToonRampShading(float[] ramp, float[] shadowTint)` | Erzeugt das Material. | `ramp`: Helligkeitsstufen von `N·L = -1` bis `1`, mindestens zwei<br>`shadowTint`: Farbfaktor im vollen Schatten (RGB) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float ramp(float nDotL)` | Rampenwert mit linearer Interpolation zwischen Texelmitten (wie die GPU). | `nDotL`: Kosinus zwischen Normale und Licht | Lichtanteil | – |
| `float[] shade(float[] albedo, float nDotL, float[] matCap, float matCapStrength)` | CPU-Referenz zum Shader. | `albedo`: Grundfarbe<br>`nDotL`: Kosinus zwischen Normale und Licht<br>`matCap`: MatCap-Farbe an der View-Normale<br>`matCapStrength`: Stärke des MatCaps | Ausgabefarbe | – |

## `ToroidalTrailBuffer`

```text
final class ToroidalTrailBuffer
```

Kamera-zentrierter Ringpuffer für Fußabdruck-Spuren (`#1767`, CPU-Modell des `R16F`-Puffers). Das sichtbare Fenster hat die Kantenlänge `size` in Weltzellen. Eine Verschiebung des Fensters (`moveTo(int, int)`) lässt alle Spuren erhalten, die im neuen und im alten Fenster liegen; Zellen, die neu ins Fenster treten, sind leer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToroidalTrailBuffer(int size)` | Erzeugt einen leeren Ringpuffer mit dem Fenster bei `(0, 0)`. | `size`: Kantenlänge des Fensters in Zellen (`> 0`) | `IllegalArgumentException`: wenn `size <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Liefert die Kantenlänge des Fensters. | – | Kantenlänge in Zellen | – |
| `int originX()` | Liefert die X-Koordinate der linken oberen Weltzelle des Fensters. | – | Ursprung X | – |
| `int originY()` | Liefert die Y-Koordinate der linken oberen Weltzelle des Fensters. | – | Ursprung Y | – |
| `boolean contains(int worldX, int worldY)` | Prüft, ob eine Weltzelle im aktuellen Fenster liegt. | `worldX`: Weltzelle X<br>`worldY`: Weltzelle Y | `true`, wenn die Zelle im Fenster liegt | – |
| `void stamp(int worldX, int worldY, float depth)` | Drückt eine Spur in eine Weltzelle; bereits tiefere Spuren bleiben erhalten. Außerhalb des Fensters ohne Wirkung. | `worldX`: Weltzelle X<br>`worldY`: Weltzelle Y<br>`depth`: Eindrucktiefe, geklemmt auf `[0, 1]` | – | – |
| `float read(int worldX, int worldY)` | Liest die Spurtiefe einer Weltzelle. | `worldX`: Weltzelle X<br>`worldY`: Weltzelle Y | Tiefe in `[0, 1]`; `0` außerhalb des Fensters | – |
| `void moveTo(int newOriginX, int newOriginY)` | Verschiebt das Fenster toroidal zur neuen Position. Spuren in der Überlappung bleiben unverändert; Zellen, die neu ins Fenster treten, werden geleert, damit keine alten Werte wieder auftauchen. | `newOriginX`: neuer Ursprung X<br>`newOriginY`: neuer Ursprung Y | – | – |

## `TrajectoryPredictor`

```text
final class TrajectoryPredictor
```

Vorhersage von Wurf- und Dash-Bahnen mit Abprallern auf Boden und Wänden (`#1151`). Vorhersage und echtes Projektil verwenden denselben Integrator (`Projectile#step(double)`) mit fester Schrittweite. Dadurch stimmt der vorhergesagte Auftreffpunkt exakt mit dem Treffer des echten Projektils überein, wenn beide dieselben Anfangsbedingungen und dieselbe Schrittweite verwenden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrajectoryPredictor(double gravityX, double gravityY, double floorY, double minX, double maxX, double restitution)` | Erzeugt eine Welt mit Gravitation, Boden und seitlichen Wänden. | `gravityX`: Gravitation X in Einheiten pro Sekunde²<br>`gravityY`: Gravitation Y in Einheiten pro Sekunde²<br>`floorY`: Bodenhöhe, Projektile prallen unterhalb davon ab<br>`minX`: linke Wand<br>`maxX`: rechte Wand<br>`restitution`: Rückprallfaktor in `[0, 1]` für Geschwindigkeitskomponenten | `IllegalArgumentException`: bei ungültigem Rückprallfaktor oder `minX >= maxX` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TrajectoryPredictor.Projectile launch(double x, double y, double vx, double vy)` | Startet ein Projektil in dieser Welt. | `x`: Start-X<br>`y`: Start-Y<br>`vx`: Start-Geschwindigkeit X<br>`vy`: Start-Geschwindigkeit Y | neues Projektil | – |
| `Optional<TrajectoryPredictor.Impact> predictFirstFloorImpact(double x, double y, double vx, double vy, double dt, int steps)` | Simuliert `steps` Fixed-Timestep-Schritte voraus und liefert den ersten Bodentreffer. | `x`: Start-X<br>`y`: Start-Y<br>`vx`: Start-Geschwindigkeit X<br>`vy`: Start-Geschwindigkeit Y<br>`dt`: feste Schrittweite, positiv<br>`steps`: maximale Schrittanzahl, positiv | erster Bodentreffer oder leer, wenn innerhalb der Schritte keiner stattfindet | `IllegalArgumentException`: bei ungültiger Schrittweite oder Schrittanzahl |

## `TrajectoryPredictor.Impact`

```text
static final record TrajectoryPredictor.Impact
```

Ergebnis eines vorhergesagten Bodentreffers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X-Koordinate des Treffers |
| `y` | `double` | Y-Koordinate des Treffers (entspricht der Bodenhöhe) |
| `step` | `int` | Schrittindex des Treffers, beginnend bei 1 |
| `bounces` | `int` | Anzahl der Abpraller bis zum Treffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Impact(double x, double y, int step, int bounces)` | – | `x`<br>`y`<br>`step`<br>`bounces` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `int step()` | – | – | – | – |
| `int bounces()` | – | – | – | – |

## `TrajectoryPredictor.Projectile`

```text
final class TrajectoryPredictor.Projectile
```

Ein Projektil in der Welt dieses Prädiktors.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt)` | Integriert einen Schritt mit semi-impliziter Euler-Integration und prüft Boden und Wände. | `dt`: feste Schrittweite, positiv | – | – |
| `boolean lastStepHitFloor()` | Prüft, ob der letzte Schritt einen Bodenkontakt hatte. | – | `true` nach einem Bodenkontakt im letzten Schritt | – |
| `double x()` | Liefert die X-Position. | – | X-Koordinate | – |
| `double y()` | Liefert die Y-Position. | – | Y-Koordinate | – |
| `double vx()` | Liefert die Geschwindigkeit X. | – | Geschwindigkeit X | – |
| `double vy()` | Liefert die Geschwindigkeit Y. | – | Geschwindigkeit Y | – |
| `int bounces()` | Liefert die Anzahl der bisherigen Abpraller an Boden und Wänden. | – | Abpraller-Anzahl | – |

## `TransferStagingRing`

```text
final class TransferStagingRing implements AutoCloseable
```

Staging-Ring-Upload-Queue (`#4633`): persistent gemappter Ringpuffer auf der dedizierten Transfer-Queue mit Queue-Family-Ownership-Transfer und Timeline-Wert-Rückmeldung pro Upload. `upload(ByteBuffer, CopyCommand)` reserviert einen ausgerichteten Bereich im Ring, kopiert die Daten per Bulk-`memcpy` hinein (der Ring ist ein direkter, dauerhaft „gemappter“ `ByteBuffer`) und reiht den Kopierbefehl (`vkCmdCopyBufferToImage`) nur auf der Transfer-Queue ein; sie signalisiert danach ihre `TimelineSemaphore` mit einem eigenen Wert je Upload (`Upload#timelineValue()`). Die Grafik-Queue wartet GPU-seitig und nur im konsumierenden Submit (`waitFor(Upload...)`); sie wird weder vom Upload noch von der Ring-Verwaltung blockiert. Nur die CPU blockiert, wenn der Ring voll ist, bis die ältesten Uploads fertig sind. Gehören Transfer- und Grafik-Queue zu verschiedenen Queue-Families, tragen `Upload#release()` (auf der Transfer-Queue nach dem Kopieren) und `Upload#acquire()` (auf der Grafik-Queue vor der ersten Nutzung) das zusammengehörige Barrierenpaar des Ownership-Transfers (gleiches Layout-Paar `TRANSFER_DST → SHADER_READ_ONLY`). Nicht thread-sicher für mehrere Produzenten: `upload` wird von einem Thread aufgerufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransferStagingRing(int capacity, int alignment, TimelineFrameScheduler.GpuQueue transferQueue, int transferFamily, int graphicsFamily)` | Erzeugt den Ring. | `capacity`: Ringgröße in Bytes (&gt; 0)<br>`alignment`: Ausrichtung jedes Uploads in Bytes (Potenz von 2)<br>`transferQueue`: Transfer-Queue<br>`transferFamily`: Queue-Family-Index der Transfer-Queue<br>`graphicsFamily`: Queue-Family-Index der Grafik-Queue | `IllegalArgumentException`: bei ungültiger Größe oder Ausrichtung |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TransferStagingRing.Upload upload(ByteBuffer data, TransferStagingRing.CopyCommand copy)` | Kopiert Daten in den Ring und reiht den Kopierbefehl auf der Transfer-Queue ein. Blockiert die CPU nur, wenn der Ring voll ist. | `data`: Quelldaten (`remaining()` Bytes; Position bleibt unverändert)<br>`copy`: Kopierbefehl, der auf der Transfer-Queue aus dem Ring liest | Upload mit Timeline-Wert | `IllegalArgumentException`: wenn die Daten größer als der Ring sind |
| `TimelineFrameScheduler.SemaphoreSubmitInfo waitFor(TransferStagingRing.Upload... uploads)` | Wartebedingung für den Grafik-Submit, der die Uploads verbraucht (nur dieser Submit wartet). | `uploads`: Uploads, die der Submit verwendet | Wait-Info auf die Transfer-Timeline mit dem höchsten Wert | – |
| `TimelineSemaphore timeline()` | Timeline der Transfer-Queue (Wert = zuletzt abgeschlossener Upload). | – | Semaphore | – |
| `void waitIdle()` | Wartet, bis alle Uploads abgeschlossen sind. | – | – | – |
| `long totalBytes()` | Summe aller hochgeladenen Nutzdaten. | – | Bytes | – |
| `long cpuWaits()` | Wie oft die CPU auf freien Ringplatz warten musste. | – | Anzahl der Wartevorgänge | – |
| `int capacity()` | Ringkapazität. | – | Bytes | – |
| `void close()` | – | – | – | – |

## `TransferStagingRing.CopyCommand`

```text
static interface TransferStagingRing.CopyCommand
```

Kopierbefehl, der auf der Transfer-Queue läuft (`vkCmdCopyBufferToImage`/`...Buffer`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void copy(ByteBuffer ring, int offset, int size)` | Kopiert `size` Bytes ab `offset` aus dem Ring zum Ziel. | `ring`: gemappter Ring (nur Bereich `[offset, offset + size)` lesen)<br>`offset`: Start im Ring<br>`size`: Länge in Bytes | – | – |

## `TransferStagingRing.OwnershipTransfer`

```text
static final record TransferStagingRing.OwnershipTransfer
```

Eine Hälfte des Ownership-Transfers (`srcQueueFamilyIndex`/`dstQueueFamilyIndex`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `TransferStagingRing.Phase` | Freigabe oder Übernahme |
| `srcFamily` | `int` | abgebende Queue-Family |
| `dstFamily` | `int` | empfangende Queue-Family |
| `oldLayout` | `BarrierPlanner.Layout` | Layout vor dem Transfer |
| `newLayout` | `BarrierPlanner.Layout` | Layout danach |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OwnershipTransfer(TransferStagingRing.Phase phase, int srcFamily, int dstFamily, BarrierPlanner.Layout oldLayout, BarrierPlanner.Layout newLayout)` | – | `phase`<br>`srcFamily`<br>`dstFamily`<br>`oldLayout`<br>`newLayout` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TransferStagingRing.Phase phase()` | – | – | – | – |
| `int srcFamily()` | – | – | – | – |
| `int dstFamily()` | – | – | – | – |
| `BarrierPlanner.Layout oldLayout()` | – | – | – | – |
| `BarrierPlanner.Layout newLayout()` | – | – | – | – |

## `TransferStagingRing.Phase`

```text
static final enum TransferStagingRing.Phase
```

Seite eines Queue-Family-Ownership-Transfers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RELEASE` | Freigabe auf der abgebenden Queue-Family. |
| `ACQUIRE` | Übernahme auf der empfangenden Queue-Family. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TransferStagingRing.Phase[] values()` | – | – | – | – |
| `static TransferStagingRing.Phase valueOf(String name)` | – | `name` | – | – |

## `TransferStagingRing.Upload`

```text
static final record TransferStagingRing.Upload
```

Rückmeldung zu einem Upload.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timelineValue` | `long` | Wert der Transfer-Timeline, sobald der Upload fertig ist |
| `offset` | `long` | Start im Ring |
| `size` | `long` | Länge in Bytes |
| `release` | `TransferStagingRing.OwnershipTransfer` | Freigabe-Barriere (Transfer-Queue) oder `null` bei gleicher Family |
| `acquire` | `TransferStagingRing.OwnershipTransfer` | Übernahme-Barriere (Grafik-Queue) oder `null` bei gleicher Family |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Upload(long timelineValue, long offset, long size, TransferStagingRing.OwnershipTransfer release, TransferStagingRing.OwnershipTransfer acquire)` | – | `timelineValue`<br>`offset`<br>`size`<br>`release`<br>`acquire` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timelineValue()` | – | – | – | – |
| `long offset()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `TransferStagingRing.OwnershipTransfer release()` | – | – | – | – |
| `TransferStagingRing.OwnershipTransfer acquire()` | – | – | – | – |

## `Transition`

```text
final class Transition
```

Immutable descriptor for scene transitions in KAGAYAKI, supporting standard wipes, slides, pushes, irises, blinds, squares, pixellation, color fades, grayscale mask dissolves (`ImageDissolve`), and chained `MultipleTransition` sequences. Instances may be constructed via typed factory methods (`dissolve(float)`, `fade(float, String)`, `imageDissolve(String, float, float, boolean)`, `multiple(List)`, etc.) or parsed from `.vjava` script expressions via `parse(String)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DURATION_SECONDS` | `float` | `0.5` | Default transition duration in seconds when omitted from a script expression. |
| `DEFAULT_FADE_COLOR_HEX` | `String` | `"#000000"` | Default hex fade color (`#000000`). |
| `DEFAULT_RAMP_LENGTH` | `float` | `8.0` | Default edge ramp softness in 8-bit grayscale steps for `IMAGE_DISSOLVE`. |
| `DEFAULT_SLICE_COUNT` | `int` | `16` | Default slice/grid count for `BLINDS` and `SQUARES`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Transition none()` | Executes `none`. | – | the resulting value | – |
| `static Transition dissolve(float durationSeconds)` | Executes `dissolve`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition fade(float durationSeconds)` | Executes `fade`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition fade(float durationSeconds, String fadeColorHex)` | Executes `fade`. | `durationSeconds`: the durationSeconds argument<br>`fadeColorHex`: the fadeColorHex argument | the resulting value | – |
| `static Transition pixellate(float durationSeconds)` | Executes `pixellate`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition move(float durationSeconds)` | Executes `move`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition ease(float durationSeconds)` | Executes `ease`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition ease(float durationSeconds, Easing.EaseType easeType)` | Executes `ease`. | `durationSeconds`: the durationSeconds argument<br>`easeType`: the easeType argument | the resulting value | – |
| `static Transition wipeLeft(float durationSeconds)` | Executes `wipeLeft`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition wipeRight(float durationSeconds)` | Executes `wipeRight`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition wipeUp(float durationSeconds)` | Executes `wipeUp`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition wipeDown(float durationSeconds)` | Executes `wipeDown`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition slideLeft(float durationSeconds)` | Executes `slideLeft`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition slideRight(float durationSeconds)` | Executes `slideRight`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition pushLeft(float durationSeconds)` | Executes `pushLeft`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition pushRight(float durationSeconds)` | Executes `pushRight`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition irisIn(float durationSeconds)` | Executes `irisIn`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition irisIn(float durationSeconds, float focusX, float focusY)` | Creates an iris-in circular reveal closing around a normalized focal point `(focusX, focusY)`. | `durationSeconds`: duration in seconds<br>`focusX`: normalized center X in `[0, 1]`<br>`focusY`: normalized center Y in `[0, 1]` | configured `Transition` | – |
| `static Transition irisOut(float durationSeconds)` | Executes `irisOut`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition irisOut(float durationSeconds, float focusX, float focusY)` | Creates an iris-out circular reveal expanding from a normalized focal point `(focusX, focusY)`. | `durationSeconds`: duration in seconds<br>`focusX`: normalized center X in `[0, 1]`<br>`focusY`: normalized center Y in `[0, 1]` | configured `Transition` | – |
| `static Transition flashWhite(float durationSeconds)` | Two-part dissolve with a brief bright white flash peaking at `t = 0.15` (`#FFFFFF`) and smoothly resolving to the destination scene by `t = 1.0`. | `durationSeconds`: duration in seconds | configured `Transition` | – |
| `static Transition pushUp(float durationSeconds)` | Pushes the old scene upward off screen while sliding the new scene in seamlessly from below. | `durationSeconds`: duration in seconds | configured `Transition` | – |
| `static Transition shatter(float durationSeconds, int tileCols)` | Shatters the outgoing scene into `tileCols` rotating and fading mirror shards. | `durationSeconds`: duration in seconds<br>`tileCols`: horizontal shard grid density (`>= 2`) | configured `Transition` | – |
| `static Transition dissolveCurve(float durationSeconds, float curveBias)` | Creates a non-linear filmic dissolve curve whose blend weights avoid any mid-transition brightness dip. | `durationSeconds`: duration in seconds<br>`curveBias`: exposure/midtone lift bias in `[-1, 1]` (e.g. `0.25f`) | configured `Transition` | – |
| `float[] evaluateBlendWeights(float progress)` | Computes deterministic outgoing/incoming/flash weights `[fromWeight, toWeight, flashAlpha]` for normalized progress `t in [0, 1]`, supporting `Kind#FLASH_WHITE` and `Kind#DISSOLVE_CURVE` cleanly. | `progress`: normalized progress `t in [0, 1]` | 3-element array `[fromWeight, toWeight, flashWeight]` | – |
| `List<Transition.ShatterShard> computeShatterShards(float progress, int tileRows)` | Computes deterministic mirror shard transforms for `Kind#SHATTER` at normalized progress `t`. | `progress`: normalized progress `t in [0, 1]`<br>`tileRows`: number of grid rows (`>= 1`) | list of `ShatterShard` transforms | – |
| `float getFocusX()` | Returns the normalized iris focal X coordinate in `[0, 1]`. | – | iris focal X coordinate | – |
| `float getFocusY()` | Returns the normalized iris focal Y coordinate in `[0, 1]`. | – | iris focal Y coordinate | – |
| `float getCurveBias()` | Returns the parametric dissolve curve brightness bias in `[-1, 1]`. | – | curve bias | – |
| `static Transition blinds(float durationSeconds, int sliceCount)` | Executes `blinds`. | `durationSeconds`: the durationSeconds argument<br>`sliceCount`: the sliceCount argument | the resulting value | – |
| `static Transition squares(float durationSeconds, int sliceCount)` | Executes `squares`. | `durationSeconds`: the durationSeconds argument<br>`sliceCount`: the sliceCount argument | the resulting value | – |
| `static Transition imageDissolve(String maskImagePath, float durationSeconds, float rampLength, boolean reverseMask)` | Executes `imageDissolve`. | `maskImagePath`: the maskImagePath argument<br>`durationSeconds`: the durationSeconds argument<br>`rampLength`: the rampLength argument<br>`reverseMask`: the reverseMask argument | the resulting value | – |
| `static Transition multiple(Transition... subTransitions)` | Executes `multiple`. | `subTransitions`: the subTransitions argument | the resulting value | – |
| `static Transition multiple(List<Transition> subTransitions)` | Executes `multiple`. | `subTransitions`: the subTransitions argument | the resulting value | – |
| `static Transition parse(String expr)` | Parses a declarative transition expression string into a `Transition` instance. Supported forms include `"none"`, `"dissolve(0.8)"`, `"fade(0.5)"`, `"fade(0.5, #ffffff)"`, `"easein(0.4)"`, `"pixellate(0.6)"`, `"wipeleft(0.5)"`, `"wiperight(0.5)"`, `"wipeup(0.5)"`, `"wipedown(0.5)"`, `"slideleft(0.5)"`, `"slideright(0.5)"`, `"pushleft(0.5)"`, `"pushright(0.5)"`, `"irisin(0.5)"`, `"irisout(0.5)"`, `"blinds(0.6, 12)"`, `"squares(0.6, 16)"`, `"imagedissolve('mask.png', 1.0, ramplen=16)"`, and `"multiple(fade(0.3), dissolve(0.5))"`. | `expr`: transition expression (null, blank, or `"none"` returns `none()`) | parsed `Transition` | `IllegalArgumentException`: if the expression syntax or transition name is invalid |
| `Transition.Kind getKind()` | Returns transition effect kind. | – | transition effect kind | – |
| `float getDurationSeconds()` | Returns total transition duration in seconds. | – | total transition duration in seconds | – |
| `String getFadeColorHex()` | Returns fade midpoint hex color (default `"#000000"`). | – | fade midpoint hex color (default `"#000000"`) | – |
| `float[] getFadeColorRgba()` | Returns parsed 4-element straight RGBA array for `getFadeColorHex()`. | – | parsed 4-element straight RGBA array for `getFadeColorHex()` | – |
| `String getMaskImagePath()` | Returns grayscale mask image path for `Kind#IMAGE_DISSOLVE`, or `null`. | – | grayscale mask image path for `Kind#IMAGE_DISSOLVE`, or `null` | – |
| `float getRampLength()` | Returns edge ramp softness in 8-bit levels for `Kind#IMAGE_DISSOLVE` (default `8.0f`). | – | edge ramp softness in 8-bit levels for `Kind#IMAGE_DISSOLVE` (default `8.0f`) | – |
| `boolean isReverseMask()` | Returns `true` if the `Kind#IMAGE_DISSOLVE` grayscale mask threshold is inverted. | – | `true` if the `Kind#IMAGE_DISSOLVE` grayscale mask threshold is inverted | – |
| `int getSliceCount()` | Returns slice/cell count used by `Kind#BLINDS` and `Kind#SQUARES`. | – | slice/cell count used by `Kind#BLINDS` and `Kind#SQUARES` | – |
| `List<Transition> getSubTransitions()` | Returns unmodifiable list of child transitions for `Kind#MULTIPLE`. | – | unmodifiable list of child transitions for `Kind#MULTIPLE` | – |
| `Easing.EaseType getEaseType()` | Returns easing curve associated with `Kind#EASE` / `Kind#MOVE` transitions. | – | easing curve associated with `Kind#EASE` / `Kind#MOVE` transitions | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `Transition.Kind`

```text
static final enum Transition.Kind
```

Supported transition effect categories.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | None option. |
| `DISSOLVE` | Dissolve option. |
| `FADE` | Fade option. |
| `PIXELLATE` | Pixellate option. |
| `MOVE` | Move option. |
| `EASE` | Ease option. |
| `WIPE_LEFT` | Wipe Left option. |
| `WIPE_RIGHT` | Wipe Right option. |
| `WIPE_UP` | Wipe Up option. |
| `WIPE_DOWN` | Wipe Down option. |
| `SLIDE_LEFT` | Slide Left option. |
| `SLIDE_RIGHT` | Slide Right option. |
| `PUSH_LEFT` | Push Left option. |
| `PUSH_RIGHT` | Push Right option. |
| `IRIS_IN` | Iris In option. |
| `IRIS_OUT` | Iris Out option. |
| `BLINDS` | Blinds option. |
| `SQUARES` | Squares option. |
| `IMAGE_DISSOLVE` | Image Dissolve option. |
| `MULTIPLE` | Multiple option. |
| `FLASH_WHITE` | Two-part dissolve with peak white flash at `t = 0.15`. |
| `PUSH_UP` | Vertical scene push upward. |
| `SHATTER` | Shattered mirror tile dissolve effect. |
| `DISSOLVE_CURVE` | Non-linear parametric dissolve curve without mid-fade darkening dip. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Transition.Kind[] values()` | – | – | – | – |
| `static Transition.Kind valueOf(String name)` | – | `name` | – | – |

## `Transition.ShatterShard`

```text
static final record Transition.ShatterShard
```

Immutable deterministic shard state produced by `computeShatterShards(float, int)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `col` | `int` | grid column |
| `row` | `int` | grid row |
| `offsetX` | `float` | horizontal normalized displacement |
| `offsetY` | `float` | vertical normalized displacement (downward drop) |
| `rotationDegrees` | `float` | shard rotation in degrees |
| `alpha` | `float` | remaining shard opacity in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShatterShard(int col, int row, float offsetX, float offsetY, float rotationDegrees, float alpha)` | – | `col`<br>`row`<br>`offsetX`<br>`offsetY`<br>`rotationDegrees`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int col()` | – | – | – | – |
| `int row()` | – | – | – | – |
| `float offsetX()` | – | – | – | – |
| `float offsetY()` | – | – | – | – |
| `float rotationDegrees()` | – | – | – | – |
| `float alpha()` | – | – | – | – |

## `TransitionManager`

```text
final class TransitionManager
```

Runtime state machine and OpenGL 3.3 Core Dual-FBO shader compositor for `Transition` effects. Can be used purely headlessly to track active transition timelines, global progress in `[0, 1]`, and sequential sub-step indices/progress for `Transition.Kind#MULTIPLE`. When an OpenGL 3.3 Core context is active, `initGl(int, int)`, `captureFromFbo(Framebuffer)`, `renderComposite(Framebuffer, TextureManager, int, int)`, and `disposeGl()` perform hardware-accelerated compositing between the captured "from" framebuffer and the live "to" framebuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransitionManager()` | Creates a new idle `TransitionManager` instance. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startTransition(Transition transition)` | Starts a new transition timeline. If `transition` is `null`, `Transition.Kind#NONE`, or has non-positive total duration, the transition completes immediately (`isActive() == false`, `getProgress() == 1.0f`). | `transition`: transition specification (may be `null`) | – | – |
| `void update(double dt)` | Advances the active transition timeline by `dt` seconds. | `dt`: elapsed frame delta in seconds (negative values are clamped to `0`) | – | – |
| `void cancel()` | Cancels any active transition immediately, resetting progress to `0`. | – | – | – |
| `boolean isActive()` | Returns whether a transition is currently in progress. | – | `true` if a transition is currently in progress | – |
| `float getProgress()` | Returns the overall normalized transition progress in `[0, 1]`. | – | overall normalized transition progress in `[0, 1]` | – |
| `Transition getActiveTransition()` | Returns the currently active `Transition`, if any. | – | currently active `Transition`, or `null` when idle/finished | – |
| `int getActiveStepIndex()` | Returns the zero-based sub-transition index currently executing for `Transition.Kind#MULTIPLE`, or `0` for single transitions. | – | active sub-step index | – |
| `float getActiveStepProgress()` | Returns the normalized progress in `[0, 1]` of the currently executing sub-transition (equal to `getProgress()` for non-`MULTIPLE` transitions). | – | active sub-step progress in `[0, 1]` | – |
| `Transition getCurrentEffectiveTransition()` | Resolves the single leaf `Transition` currently driving visual compositing (unwrapping `Transition.Kind#MULTIPLE`). | – | current effective `Transition`, or `null` if no transition is active | – |
| `void initGl(int logicalW, int logicalH)` | Initializes the offscreen "from" `Framebuffer`, GLSL 330 core composite shader, and fullscreen quad geometry on the current OpenGL context. | `logicalW`: logical canvas width in pixels (`> 0`)<br>`logicalH`: logical canvas height in pixels (`> 0`) | – | – |
| `void captureFromFbo(Framebuffer src)` | Copies the rendered contents of `src` into the internal "from" FBO before switching scenes. | `src`: initialized source `Framebuffer` containing the outgoing scene | – | – |
| `void renderComposite(Framebuffer toFbo, TextureManager texMgr, int targetWidth, int targetHeight)` | Composites the captured "from" FBO with `toFbo` onto the default window framebuffer using aspect-preserving letterboxing over `targetWidth x targetHeight`. | `toFbo`: initialized destination scene `Framebuffer`<br>`texMgr`: optional `TextureManager` used to load `Transition.Kind#IMAGE_DISSOLVE` masks<br>`targetWidth`: window framebuffer width in pixels<br>`targetHeight`: window framebuffer height in pixels | – | – |
| `void renderStage(Framebuffer stage, TextureManager texMgr)` | Zeichnet den laufenden Übergang in die Bühne: Aufzurufen in jedem Bild nach dem Szenengraphen und vor der Oberfläche, damit Dialogfeld und HUD nicht mitblenden. Legt die GL-Objekte beim ersten Aufruf an und bindet danach wieder `stage`. | `stage`: Framebuffer, der gerade die fertige Bühne enthält<br>`texMgr`: Lader für Masken von `imagedissolve` (nullable) | – | – |
| `void disposeGl()` | Disposes all OpenGL resources owned by this `TransitionManager`. Safe to call headlessly or repeatedly. | – | – | – |
| `boolean isGlInitialized()` | Returns whether OpenGL resources have been initialized via `initGl(int, int)`. | – | `true` if OpenGL resources have been initialized via `initGl(int, int)` | – |
| `Framebuffer getFromFramebuffer()` | Returns the internal captured "from" `Framebuffer`, if initialized. | – | internal captured "from" `Framebuffer`, or `null` if GL is uninitialized | – |

## `TransmissionPass`

```text
final class TransmissionPass implements AutoCloseable
```

PBR-Transmission mit Screen-Space-Refraktion für dickes Glas, Eis und Edelsteine (`#1717`), nach dem Modell von `KHR_materials_transmission` mit `KHR_materials_volume`. Der Sehstrahl wird mit `1/IOR` gebrochen, um die Dicke verlängert und auf die halb aufgelöste Mip-Kette der opaken Szene projiziert. Die Unschärfe folgt `log2(Breite)·roughness·clamp(2·IOR−2, 0, 1)`, abzüglich einer Stufe für die Halbauflösung. Transmittiertes Licht wird mit `(1−F)·transmission·baseColor` gewichtet. Verlangt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransmissionPass(int width, int height)` | Erzeugt den Pass. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sceneFbo, int scene, int surface, float distance, float tanHalfFov, TransmissionPass.Glass glass, int targetFbo)` | Zeichnet das Glas über die opake Szene. | `sceneFbo`: FBO der opaken Szene<br>`scene`: dessen Farbtextur (linear gefiltert)<br>`surface`: je Pixel View-Normale und Dicke (`a = 0`: kein Glas)<br>`distance`: View-Abstand der Glasfläche<br>`tanHalfFov`: `tan(fov/2)` vertikal<br>`glass`: Material<br>`targetFbo`: Ziel (nicht `sceneFbo`) | – | – |
| `void close()` | – | – | – | – |

## `TransmissionPass.Glass`

```text
static final record TransmissionPass.Glass
```

Glasmaterial.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ior` | `float` | Brechungsindex |
| `roughness` | `float` | Rauheit |
| `transmission` | `float` | `transmissionFactor` |
| `r` | `float` | Grundfarbe Rot |
| `g` | `float` | Grundfarbe Grün |
| `b` | `float` | Grundfarbe Blau |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Glass(float ior, float roughness, float transmission, float r, float g, float b)` | – | `ior`<br>`roughness`<br>`transmission`<br>`r`<br>`g`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float ior()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `float transmission()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |

## `TriplanarMapping`

```text
final class TriplanarMapping
```

Triplanares Texture-Mapping aus Weltkoordinaten (`#1683`). Die drei Projektionen `zy`, `xz` und `xy` werden mit den potenzierten Beträgen der Normale gewichtet. Jede Projektion nutzt denselben Maßstab, daher ist die Texel-Dichte auf senkrechten und waagerechten Flächen gleich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FUNCTION_GLSL` | `String` | `"vec4 triplanar(sampler2D tex, vec3 p, vec3 n, float scale, float sharpness) { vec3 w = pow(abs(normalize(n)), vec3(sharpness)); w /= w.x + w.y + w.z; return texture(tex, p.zy * scale) * w.x + texture(tex, p.xz * scale) * w.y + texture(tex, p.xy * scale) * w.z; } "` | GLSL-Funktion `triplanar(tex, worldPos, normal, scale, sharpness)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] weights(double nx, double ny, double nz, double sharpness)` | Mischgewichte der Projektionen entlang X, Y und Z. | `nx`: Normale X<br>`ny`: Normale Y<br>`nz`: Normale Z<br>`sharpness`: Exponent (größer = schmalere Übergänge) | Gewichte mit Summe 1 | – |

## `TwoBoneIk2D`

```text
final class TwoBoneIk2D
```

Analytischer Two-Bone-IK-Solver (`#1043`) für Ober-/Unterarm- oder Beinpaare per Kosinussatz. Winkel sind Radiant im mathematischen Drehsinn (`atan2`). `bendSign = +1` legt das Gelenk links der Linie Wurzel→Ziel ab (Kreuzprodukt positiv), `-1` rechts davon. Alternativ bestimmt ein Pole-Target die Seite. Ziele außerhalb der Reichweite `l1 + l2` werden entlang der Sichtlinie auf gestreckte Haltung geklemmt, Ziele innerhalb von `|l1 - l2|` auf die maximal eingeklappte Haltung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TwoBoneIk2D.Solution solve(double rootX, double rootY, double upperLen, double lowerLen, double targetX, double targetY, int bendSign)` | Löst mit expliziter Beugerichtung. | `rootX`: Wurzel-X (Schulter/Hüfte)<br>`rootY`: Wurzel-Y<br>`upperLen`: Länge des Oberknochens (&gt; 0)<br>`lowerLen`: Länge des Unterknochens (&gt; 0)<br>`targetX`: Ziel-X<br>`targetY`: Ziel-Y<br>`bendSign`: `+1` oder `-1` (siehe Klassenbeschreibung) | Lösung | `IllegalArgumentException`: bei nicht positiven Längen |
| `static TwoBoneIk2D.Solution solveWithPole(double rootX, double rootY, double upperLen, double lowerLen, double targetX, double targetY, double poleX, double poleY)` | Löst mit Pole-Target: das Gelenk liegt auf der Seite der Linie Wurzel→Ziel, auf der der Pole liegt. | `rootX`: Wurzel-X<br>`rootY`: Wurzel-Y<br>`upperLen`: Länge des Oberknochens<br>`lowerLen`: Länge des Unterknochens<br>`targetX`: Ziel-X<br>`targetY`: Ziel-Y<br>`poleX`: Pole-X (Knie-/Ellbogenzielrichtung)<br>`poleY`: Pole-Y | Lösung | – |

## `TwoBoneIk2D.Solution`

```text
static final record TwoBoneIk2D.Solution
```

Lösung des Solvers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `upperAngle` | `double` | Welt-Winkel des Oberknochens |
| `lowerAngle` | `double` | Winkel des Unterknochens relativ zum Oberknochen |
| `jointX` | `double` | Welt-X des Gelenks (Knie/Ellbogen) |
| `jointY` | `double` | Welt-Y des Gelenks |
| `endX` | `double` | Welt-X des Endpunkts |
| `endY` | `double` | Welt-Y des Endpunkts |
| `reached` | `boolean` | `true`, wenn das Ziel ohne Klemmung erreicht wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Solution(double upperAngle, double lowerAngle, double jointX, double jointY, double endX, double endY, boolean reached)` | – | `upperAngle`<br>`lowerAngle`<br>`jointX`<br>`jointY`<br>`endX`<br>`endY`<br>`reached` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double upperAngle()` | – | – | – | – |
| `double lowerAngle()` | – | – | – | – |
| `double jointX()` | – | – | – | – |
| `double jointY()` | – | – | – | – |
| `double endX()` | – | – | – | – |
| `double endY()` | – | – | – | – |
| `boolean reached()` | – | – | – | – |

## `TwoHandedGripIk`

```text
final class TwoHandedGripIk
```

Hand-IK für zweihändig geführte Waffen und Requisiten (`#4836`): setzt die Nebenhand per analytischer Zwei-Gelenk-IK auf den Griff-Socket der Requisite und richtet sie wie den Socket aus. Der Ellbogen-Pole wird zwischen der animierten Ellbogenposition und einem Pole-Target überblendet. Der Griff-Socket muss an einem Bone außerhalb des Nebenarms hängen (üblicherweise an der Haupthand). Liegt er weiter weg als der Arm lang ist, bleibt ein Restabstand, den `solve` zurückgibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TwoHandedGripIk(SkeletonAsset skeleton, String upperArm, String forearm, String hand, BoneSocket grip)` | Erstellt den Constraint. | `skeleton`: Skelett<br>`upperArm`: Oberarm-Bone der Nebenhand<br>`forearm`: Unterarm-Bone der Nebenhand<br>`hand`: Nebenhand-Bone<br>`grip`: Griff-Socket der Requisite | `IllegalArgumentException`: bei unbekannten Bones |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float solve(PoseBuffer pose, int poseIndex, Vector3f poleTarget, float poleWeight)` | Löst die IK auf einer animierten Pose. | `pose`: Pose (nur Rotationen werden geändert)<br>`poseIndex`: Posenindex<br>`poleTarget`: Ellbogen-Pole im Modellraum<br>`poleWeight`: 0 = Ellbogenrichtung der Animation, 1 = Pole-Target | Abstand Nebenhand–Griff-Socket im Modellraum nach dem Lösen | – |

## `TypographyAndLayoutServices`

```text
final class TypographyAndLayoutServices
```

Chapter 9 typography, BiDi/RTL visual reordering, Furigana shorthand, per-language font mapping, auto-shrinking, soft hyphens, CJK character wrapping, WCAG contrast auditing, subpixel snapping, Tategaki column layout, typewriter span/timing preservation, and on-demand glyph atlas tracking (`#0686`, `#0687`, `#0690`–`#0695`, `#0698`, `#0699`, `#0701`, `#0705`, `#0707`, `#0709`, `#0711`, `#0714`, `#0717`, `#0718`, `#0720`, `#0723`, `#0724`, `#0726`, `#0728`–`#0730`, `#0733`, `#0735`, `#0738`–`#0740`, `#0742`, `#0744`, `#0747`, `#0749`, `#0751`, `#0754`, `#0756`, `#0759`, `#0762`, `#0764`).

## `TypographyAndLayoutServices.BidiTextReorderer`

```text
static final class TypographyAndLayoutServices.BidiTextReorderer
```

Bidirectional (BiDi / RTL) layout analyzer and UI mirroring helper for Arabic and Hebrew mixed with LTR numbers/variables (`#0686`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BidiTextReorderer()` | Creates a `BidiTextReorderer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean containsRtl(String text)` | Detects whether `text` contains strong right-to-left characters (Arabic/Hebrew). | `text`: input string | `true` if RTL characters are present | – |
| `static List<TypographyAndLayoutServices.BidiTextReorderer.VisualRun> reorderToVisualRuns(String text, boolean defaultRtl)` | Splits `text` into visually ordered runs using Java's `Bidi` engine while keeping embedded Latin words and numeric runs unreversed (`#0686`). | `text`: logical string<br>`defaultRtl`: base paragraph direction | ordered list of visual `VisualRun` chunks | – |
| `static String mirrorDirectionalGlyph(String glyph, boolean rtl)` | Mirrors directional UI glyphs/arrows cleanly when rendering in RTL locales (`#0686`). | `glyph`: arrow or bracket symbol<br>`rtl`: whether RTL locale is active | mirrored glyph for RTL, unchanged otherwise | – |

## `TypographyAndLayoutServices.BidiTextReorderer.VisualRun`

```text
static final record TypographyAndLayoutServices.BidiTextReorderer.VisualRun
```

Visual run resulting from BiDi analysis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | substring in visual order |
| `rightToLeft` | `boolean` | `true` when run direction is RTL |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VisualRun(String text, boolean rightToLeft)` | – | `text`<br>`rightToLeft` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `boolean rightToLeft()` | – | – | – | – |

## `TypographyAndLayoutServices.LanguageFontProfileRegistry`

```text
static final class TypographyAndLayoutServices.LanguageFontProfileRegistry
```

Manages per-language font selection, dyslexia font switching, Studio monospace fonts, and embedded JAR fallback resources (`#0690`, `#0711`, `#0720`, `#0740`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMBEDDED_FALLBACK_FONT` | `String` | `"fonts/kagayaki-fallback.ttf"` | Embedded engine fallback font path requiring zero OS font discovery (`#0711`). |
| `DYSLEXIA_FONT` | `String` | `"AtkinsonHyperlegible.ttf"` | Dyslexia-friendly high-legibility font identifier (`#0720`). |
| `STUDIO_MONOSPACE_FONT` | `String` | `"JetBrainsMono.ttf"` | Fixed-width monospace font for Studio code inspectors and logs (`#0740`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanguageFontProfileRegistry()` | Creates a `LanguageFontProfileRegistry` populated with sensible defaults. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerFontMapping(String language, String fontFile)` | Registers or overrides the font filename mapped to `language`. | `language`: language key (e.g. `"japanese"`, `"default"`)<br>`fontFile`: font path or filename | – | – |
| `String resolveFontForLanguage(String language, boolean highContrastDyslexiaFont)` | Resolves effective UI/dialogue font respecting dyslexia mode override and per-language mapping (`#0690`, `#0720`). | `language`: active language identifier<br>`highContrastDyslexiaFont`: whether dyslexia-friendly font mode is enabled | resolved font asset path | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers`

```text
static final class TypographyAndLayoutServices.RichTextTypographyHelpers
```

Normalization, WCAG contrast auditing, typographic quotes, auto-closing/typewriter tag splicing, dynamic glyph page tracking, variable highlighting, Wait/CPS timings, binary-search hit-testing, Tategaki layout, and sticky log header computation.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RichTextTypographyHelpers()` | Creates a `RichTextTypographyHelpers`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String normalizeNfc(String text)` | Normalizes composed/decomposed Unicode accents cleanly using `Normalizer.Form#NFC` (`#0698`). | `text`: input string | NFC-normalized string | – |
| `static String applyTypographicQuotes(String text, String language)` | Converts straight ASCII quotes into typographic quotes (`DE` vs `EN`) in prose outside `[...]` and inline `tag` braces (`#0705`). | `text`: source dialogue prose<br>`language`: active language identifier | text with localized typographic quotation marks | – |
| `static double computeWcagContrastRatio(String fgHex, String bgHex)` | Computes WCAG 2.1 contrast ratio between hex colors `fgHex` and `bgHex` (`#0695`). | `fgHex`: foreground hex string (e.g. `"#FFFFFF"`)<br>`bgHex`: background hex string (e.g. `"#0D1117"`) | contrast ratio in `[1.0, 21.0]` | – |
| `static boolean isWcagAaReadable(String fgHex, String bgHex)` | Checks whether `fgHex` on `bgHex` satisfies WCAG AA normal-text readability (&gt;= 4.5:1) (`#0695`). | `fgHex`: foreground hex color<br>`bgHex`: background hex color | `true` when contrast ratio &gt;= 4.5 | – |
| `static String autoCloseUnclosedTags(String richText)` | Automatically closes any unclosed rich-text formatting tags at sentence end so styles cannot bleed into subsequent history entries (`#0724`). | `richText`: candidate sentence | properly closed rich-text string | – |
| `static String sliceVisiblePreservingActiveTags(String richText, int visibleChars)` | Slices a rich-text string to `visibleChars` plain characters while keeping active open tags cleanly closed at the cut point so inline colors never flash/drop mid-typing (`#0717`). | `richText`: rich-text source<br>`visibleChars`: visible character count | sliced valid rich-text substring | – |
| `static int remapTypewriterOnLanguageSwitch(int oldVisible, int oldLength, int newLength)` | Proportions typewriter reveal cursor when switching language mid-dialogue (`#0709`). | `oldVisible`: previous revealed char count<br>`oldLength`: previous plain sentence length<br>`newLength`: translated plain sentence length | scaled cursor position clamped to `[0, newLength]` | – |
| `static double[] computeCharRevealTimes(String richText, double defaultCps)` | Computes cumulative reveal timestamp in seconds for each plain character respecting inline `cps=...`, `fast`, and `instant` spans (`#0723`). | `richText`: input rich text<br>`defaultCps`: base typewriter speed (chars/sec) | array of reveal timestamps (seconds) indexed by plain character position | – |
| `static float computeCharFadeAlpha(double ageMs, boolean enabled)` | Computes smooth 80 ms per-glyph fade-in alpha when enabled (`#0744`). | `ageMs`: milliseconds elapsed since character appeared<br>`enabled`: fade-in preference toggle | alpha multiplier in `[0, 1]` | – |
| `static int locateCursorBinarySearch(float[] cumulativeAdvances, float clickX)` | Locates exact character cursor index via binary search over cumulative glyph advance X offsets (`#0726`). | `cumulativeAdvances`: monotonic cumulative X positions (length N for N chars)<br>`clickX`: local mouse X relative to line start | nearest character insertion index in `[0, N]` | – |
| `static List<String> layoutVerticalTategakiColumns(String text, int charsPerColumn)` | Arranges vertical Japanese Tategaki columns top-to-bottom, right-to-left (`#0701`). | `text`: Japanese text string<br>`charsPerColumn`: max characters per vertical column | ordered list of column strings arranged visually right-to-left | – |
| `static List<String> detectUrls(String text)` | Extracts HTTP/HTTPS URLs from Help/About text for safe clipboard copy actions (`#0751`). | `text`: text block | ordered list of detected URL strings | – |
| `static List<TypographyAndLayoutServices.RichTextTypographyHelpers.MissingGlyphEntry> findMissingGlyphs(String text, Set<Integer> supportedCodepoints, String sourceRef)` | Scans text against supported font codepoints to produce a structured `MissingGlyphEntry` report (`#0718`, `#0754`). | `text`: script/UI text<br>`supportedCodepoints`: codepoints backed by active font<br>`sourceRef`: script/label identifier | immutable list of missing glyphs | – |
| `static double estimateAutoReadDurationSeconds(String plainText, String language, double wpm)` | Estimates dynamic auto-read reading duration in seconds based on language script type: CJK characters/sec vs Latin words-per-minute (`#0759`). | `plainText`: visible sentence text<br>`language`: active language<br>`wpm`: target Latin words-per-minute (e.g. `180.0`) | estimated pause duration in seconds (`>= 0.8`) | – |
| `static float snapToPixel(float value)` | Snaps floating layout coordinates to crisp integer pixel boundaries (`#0735`). | `value`: continuous pixel coordinate | pixel-snapped coordinate | – |
| `static float computeSubSupBaselineOffset(float baseFontSize, boolean superscript)` | Computes sub/superscript scale factor (`65%`) and baseline offset (`#0747`). | `baseFontSize`: base font size<br>`superscript`: `true` for sup, `false` for sub | vertical baseline delta in pixels | – |
| `static String resolveStickyChapterHeader(float scrollY, List<TypographyAndLayoutServices.RichTextTypographyHelpers.ChapterScrollAnchor> anchors)` | Resolves sticky chapter header for `HistoryLogScreen` at current scroll Y (`#0762`). | `scrollY`: current scroll position in pixels<br>`anchors`: ordered list of `ChapterScrollAnchor` | active chapter header title | – |
| `static String highlightInterpolatedPlaceholders(String template, String colorHex, boolean enabled)` | Wraps `[var]` tokens optionally in color highlight tags (`#0733`). | `template`: source string containing `[var]` placeholders<br>`colorHex`: hex color override (e.g. `"#58a6ff"`)<br>`enabled`: feature toggle | highlighted template text | – |
| `static float computeAlignedLineX(float lineWidthPx, float boxWidthPx, String alignMode)` | Checks pixel-aligned horizontal offset for LEFT, CENTER, or RIGHT paragraph alignment (`#0742`). | `lineWidthPx`: measured line width<br>`boxWidthPx`: target box width<br>`alignMode`: `"LEFT"`, `"CENTER"`, or `"RIGHT"` | X start offset within box | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.ChapterScrollAnchor`

```text
static final record TypographyAndLayoutServices.RichTextTypographyHelpers.ChapterScrollAnchor
```

Sticky chapter section marker for `HistoryLogScreen` (`#0762`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapterTitle` | `String` | localized chapter title |
| `topY` | `float` | pixel scroll offset where section begins |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterScrollAnchor(String chapterTitle, float topY)` | – | `chapterTitle`<br>`topY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String chapterTitle()` | – | – | – | – |
| `float topY()` | – | – | – | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.MissingGlyphEntry`

```text
static final record TypographyAndLayoutServices.RichTextTypographyHelpers.MissingGlyphEntry
```

Missing glyph warning entry reported for project fonts (`#0718`, `#0754`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codepoint` | `int` | missing Unicode codepoint |
| `character` | `String` | string representation of character |
| `sourceRef` | `String` | script/label source reference |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MissingGlyphEntry(int codepoint, String character, String sourceRef)` | – | `codepoint`<br>`character`<br>`sourceRef` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codepoint()` | – | – | – | – |
| `String character()` | – | – | – | – |
| `String sourceRef()` | – | – | – | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.OnDemandGlyphAtlasTracker`

```text
static final class TypographyAndLayoutServices.RichTextTypographyHelpers.OnDemandGlyphAtlasTracker
```

Tracks dynamically baked Unicode codepoints on demand and invalidates glyph pages upon monitor DPI content scale changes (`1x <-> 2x`) (`#0699`, `#0764`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnDemandGlyphAtlasTracker()` | Creates an `OnDemandGlyphAtlasTracker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int ensureCodepointsBaked(String text)` | Records codepoint usage so only actively displayed Kanji/symbols allocate atlas tiles (`#0699`). | `text`: rendered string | count of newly added codepoints | – |
| `boolean onWindowContentScaleChanged(float scaleX, float scaleY)` | Responds to `glfwSetWindowContentScaleCallback`; triggers clean atlas regeneration when DPI scale ratio changes (`#0764`). | `scaleX`: horizontal content scale factor<br>`scaleY`: vertical content scale factor | `true` if scale changed and atlas regeneration was triggered | – |
| `int getBakedGlyphCount()` | Returns count of baked codepoints currently in GPU cache. | – | baked codepoint count | – |
| `int getRebuildCount()` | Returns number of DPI-triggered atlas rebuilds executed. | – | rebuild counter | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode`

```text
static final enum TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode
```

Rendering outline technique options (`#0730`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EIGHT_TAP` | Classic 8-tap offset contour outline. |
| `SDF` | Crisp Signed-Distance-Field outline for small UI sizes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode[] values()` | – | – | – | – |
| `static TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode valueOf(String name)` | – | `name` | – | – |

## `TypographyAndLayoutServices.RubyShorthandParser`

```text
static final class TypographyAndLayoutServices.RubyShorthandParser
```

Parses concise Ruby/Furigana annotations of form `&#123;ruby=...&#125;BASE&#123;/ruby&#125;` and computes extra top line padding (`#0687`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubyShorthandParser()` | Creates a `RubyShorthandParser`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TypographyAndLayoutServices.RubyShorthandParser.RubySpan> parseRubySpans(String text, float baseFontSize)` | Extracts all Ruby annotations and computes resulting expanded line height. | `text`: input text containing optional ruby tags<br>`baseFontSize`: normal font size in pixels | list of parsed `RubySpan`s | – |
| `static float computeAdjustedLineHeight(String text, float fontSizePx, float lineSpacing)` | Computes line height expanding automatically when `text` contains ruby annotations (`#0687`). | `text`: candidate line text<br>`fontSizePx`: base font size<br>`lineSpacing`: spacing multiplier | effective line height in pixels | – |

## `TypographyAndLayoutServices.RubyShorthandParser.RubySpan`

```text
static final record TypographyAndLayoutServices.RubyShorthandParser.RubySpan
```

Parsed Ruby base+furigana span (`#0687`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseText` | `String` | kanji or base phrase |
| `rubyText` | `String` | furigana annotation above `baseText` |
| `extraTopPaddingPx` | `float` | extra vertical space added to row height |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubySpan(String baseText, String rubyText, float extraTopPaddingPx)` | – | `baseText`<br>`rubyText`<br>`extraTopPaddingPx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String baseText()` | – | – | – | – |
| `String rubyText()` | – | – | – | – |
| `float extraTopPaddingPx()` | – | – | – | – |

## `TypographyAndLayoutServices.TextFitAndBoundsService`

```text
static final class TypographyAndLayoutServices.TextFitAndBoundsService
```

Pixel-accurate wrapping, auto-shrinking, soft-hyphenation, ellipsis clipping, bounds measurement, and typewriter-stable pre-wrapping (`#0691`, `#0692`, `#0693`, `#0707`, `#0728`, `#0729`, `#0738`, `#0749`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextFitAndBoundsService()` | Creates a `TextFitAndBoundsService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float fitFontSizeToRect(String text, float baseFontSizePx, float maxWidthPx, float maxShrinkFraction)` | Shrinks font size smoothly up to `maxShrinkFraction` (e.g. `0.20` for max -20%) so translated labels fit fixed-width buttons cleanly (`#0691`). | `text`: button caption<br>`baseFontSizePx`: nominal pixel size<br>`maxWidthPx`: available button width<br>`maxShrinkFraction`: max relative shrink (e.g. `0.20f`) | fitted pixel font size | – |
| `static String truncateWithEllipsis(String text, float maxWidthPx, float charWidthPx)` | Clips `text` with `"..."` based on pixel budget rather than fixed character count (`#0728`). | `text`: source title text<br>`maxWidthPx`: available pixel width<br>`charWidthPx`: average advance per glyph in pixels | fitted text with trailing ellipsis if truncated | – |
| `static List<String> wrapWithSoftHyphens(String text, float maxWidthPx, float charWidthPx)` | Wraps words splitting cleanly at Unicode soft hyphens `­` only when needed, keeping unused soft hyphens completely invisible (`#0692`). | `text`: input string possibly containing `­`<br>`maxWidthPx`: container width in pixels<br>`charWidthPx`: average character advance | wrapped lines without stray invisible soft hyphens | – |
| `static TypographyAndLayoutServices.TextFitAndBoundsService.TextBounds measureWrappedText(String fullText, float maxWidthPx, float fontSizePx, float lineSpacing, float letterSpacing)` | Wraps `fullText` safely with word or CJK character wrapping (`#0729`), strictly clamping box widths `[0..2000]` against division-by-zero or infinite loops (`#0749`), and measuring exact pixel bounds (`#0707`, `#0693`). | `fullText`: source string<br>`maxWidthPx`: target box width (safe even at 0 or 1 px)<br>`fontSizePx`: font pixel size<br>`lineSpacing`: line spacing factor `[1.0, 2.2]`<br>`letterSpacing`: extra character advance `[0, 8]` | immutable `TextBounds` without NaNs or infinite loops | – |
| `static List<String> sliceStableTypewriterLines(String fullText, int visibleChars, float maxWidthPx, float fontSizePx)` | Pre-wraps full sentence BEFORE typewriter reveals partial characters so words never pop/jump mid-typing (`#0738`). | `fullText`: complete dialogue text<br>`visibleChars`: active revealed char count<br>`maxWidthPx`: box width<br>`fontSizePx`: font size | pre-wrapped visible lines locked to final line breaks | – |

## `TypographyAndLayoutServices.TextFitAndBoundsService.TextBounds`

```text
static final record TypographyAndLayoutServices.TextFitAndBoundsService.TextBounds
```

Measured wrapped text bounds (`#0707`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `widthPx` | `float` | maximum rendered line width in pixels |
| `heightPx` | `float` | total rendered height in pixels |
| `lines` | `List<String>` | wrapped lines in order |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextBounds(float widthPx, float heightPx, List<String> lines)` | – | `widthPx`<br>`heightPx`<br>`lines` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float widthPx()` | – | – | – | – |
| `float heightPx()` | – | – | – | – |
| `List<String> lines()` | – | – | – | – |

## `UiDrawListCompiler`

```text
final class UiDrawListCompiler
```

Retained-Mode-UI-DrawList-Compiler (`#1831`): gruppiert UI-Quads, Text-Glyphs und Vektor-Primitives nach Z-Layer, Scissor-Rechteck und Atlas-ID, damit je Gruppe ein einziger `glMultiDrawElementsIndirect` (bzw. `vkCmdDrawIndexed` je Gruppe) genügt. Die Eingabe ist eine beliebig geordnete Liste von `Item`s. Der Compiler sortiert stabil nach `(zLayer, scissor, atlasId)` – Elemente innerhalb desselben Z-Layers gelten als überlappungsfrei bzw. als unabhängig; sich überdeckende Widgets gehören auf unterschiedliche Layer. Aufeinanderfolgende Gruppen mit identischem Zustand (Scissor und Atlas) werden auch über Layergrenzen hinweg zu einem Aufruf verschmolzen, da die Reihenfolge der Teilbefehle innerhalb eines Multi-Draws erhalten bleibt. Alle Geometrie landet in einem Vertex- und einem Index-Puffer; je Element entsteht ein `DrawElementsIndirectCommand` (fünf `int`: Anzahl, Instanzen, erster Index, Basis-Vertex, Basis-Instanz).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_FLOATS` | `int` | `8` | Anzahl der `float`-Werte je Vertex: `x, y, u, v, r, g, b, a`. |
| `COMMAND_INTS` | `int` | `5` | Anzahl der `int`-Werte je Indirect-Befehl. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiDrawListCompiler()` | Erzeugt den Compiler (zustandslos). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiDrawListCompiler.DrawList compile(List<UiDrawListCompiler.Item> items)` | Übersetzt die Elemente in eine DrawList. | `items`: Elemente in beliebiger Reihenfolge | DrawList | – |
| `void submit(UiDrawListCompiler.DrawList list, UiDrawListCompiler.DrawBackend backend)` | Spielt eine DrawList in Zeichenreihenfolge auf ein Backend ab. | `list`: DrawList<br>`backend`: Backend | – | – |

## `UiDrawListCompiler.Batch`

```text
static final record UiDrawListCompiler.Batch
```

Eine Gruppe mit gemeinsamem Zustand = ein GPU-Draw-Call.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zFrom` | `int` | kleinster enthaltener Z-Layer |
| `zTo` | `int` | größter enthaltener Z-Layer |
| `scissor` | `UiDrawListCompiler.Scissor` | Scissor oder `null` |
| `atlasId` | `int` | Atlas-ID |
| `firstCommand` | `int` | Index des ersten Indirect-Befehls |
| `commandCount` | `int` | Anzahl der Indirect-Befehle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Batch(int zFrom, int zTo, UiDrawListCompiler.Scissor scissor, int atlasId, int firstCommand, int commandCount)` | – | `zFrom`<br>`zTo`<br>`scissor`<br>`atlasId`<br>`firstCommand`<br>`commandCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int zFrom()` | – | – | – | – |
| `int zTo()` | – | – | – | – |
| `UiDrawListCompiler.Scissor scissor()` | – | – | – | – |
| `int atlasId()` | – | – | – | – |
| `int firstCommand()` | – | – | – | – |
| `int commandCount()` | – | – | – | – |

## `UiDrawListCompiler.DrawBackend`

```text
static interface UiDrawListCompiler.DrawBackend
```

Abstraktion der GPU-Seite (`glMultiDrawElementsIndirect` bzw. `vkCmdDrawIndexed`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setScissor(UiDrawListCompiler.Scissor scissor)` | Setzt den Scissor. | `scissor`: Scissor oder `null` für den ganzen Bildschirm | – | – |
| `void bindAtlas(int atlasId)` | Bindet den Atlas. | `atlasId`: Atlas-ID | – | – |
| `void multiDrawElementsIndirect(int firstCommand, int commandCount)` | Führt einen Multi-Draw aus. | `firstCommand`: Index des ersten Befehls<br>`commandCount`: Anzahl der Befehle | – | – |

## `UiDrawListCompiler.DrawList`

```text
static final record UiDrawListCompiler.DrawList
```

Übersetzte DrawList.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | Vertexpuffer (`{@value #VERTEX_FLOATS}` Floats je Vertex) |
| `indices` | `int[]` | Indexpuffer |
| `commands` | `int[]` | Indirect-Befehle (`{@value #COMMAND_INTS}` Ints je Befehl) |
| `batches` | `List<UiDrawListCompiler.Batch>` | Gruppen in Zeichenreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrawList(float[] vertices, int[] indices, int[] commands, List<UiDrawListCompiler.Batch> batches)` | – | `vertices`<br>`indices`<br>`commands`<br>`batches` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int drawCalls()` | Liefert die Zahl der GPU-Draw-Calls (ein Multi-Draw je Gruppe). | – | Anzahl der Gruppen | – |
| `int commandCount()` | Liefert die Zahl der Indirect-Befehle (= UI-Elemente). | – | Anzahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int[] commands()` | – | – | – | – |
| `List<UiDrawListCompiler.Batch> batches()` | – | – | – | – |

## `UiDrawListCompiler.Item`

```text
static final record UiDrawListCompiler.Item
```

Ein UI-Element mit Geometrie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `UiDrawListCompiler.Kind` | Art |
| `zLayer` | `int` | Z-Layer (größer = später gezeichnet) |
| `scissor` | `UiDrawListCompiler.Scissor` | Scissor oder `null` ohne Beschneidung |
| `atlasId` | `int` | Atlas-ID (Textur-Bindung) |
| `vertices` | `float[]` | Vertexdaten, `{@value #VERTEX_FLOATS}` Werte je Vertex |
| `indices` | `int[]` | Indizes relativ zum ersten Vertex des Elements |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(UiDrawListCompiler.Kind kind, int zLayer, UiDrawListCompiler.Scissor scissor, int atlasId, float[] vertices, int[] indices)` | Prüft die Geometrie. | `kind`<br>`zLayer`<br>`scissor`<br>`atlasId`<br>`vertices`<br>`indices` | `IllegalArgumentException`: bei falscher Vertexgröße oder Indizes außerhalb der Vertices |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiDrawListCompiler.Item rect(UiDrawListCompiler.Kind kind, int zLayer, UiDrawListCompiler.Scissor scissor, int atlasId, float x, float y, float w, float h, float... rgba)` | Erzeugt ein achsparalleles Rechteck (zwei Dreiecke). | `kind`: Art<br>`zLayer`: Z-Layer<br>`scissor`: Scissor oder `null`<br>`atlasId`: Atlas-ID<br>`x`: linke Kante<br>`y`: untere Kante<br>`w`: Breite<br>`h`: Höhe<br>`rgba`: Farbe (vier Werte) | Element | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiDrawListCompiler.Kind kind()` | – | – | – | – |
| `int zLayer()` | – | – | – | – |
| `UiDrawListCompiler.Scissor scissor()` | – | – | – | – |
| `int atlasId()` | – | – | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `UiDrawListCompiler.Kind`

```text
static final enum UiDrawListCompiler.Kind
```

Art eines UI-Elements.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QUAD` | Gefülltes oder texturiertes Rechteck. |
| `GLYPH` | Textglyphe. |
| `VECTOR` | Vektor-Primitive (Linie, Polygon, Kreis …). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiDrawListCompiler.Kind[] values()` | – | – | – | – |
| `static UiDrawListCompiler.Kind valueOf(String name)` | – | `name` | – | – |

## `UiDrawListCompiler.Scissor`

```text
static final record UiDrawListCompiler.Scissor
```

Scissor-Rechteck in Framebuffer-Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | Spalte links |
| `y` | `int` | Zeile unten |
| `w` | `int` | Breite |
| `h` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scissor(int x, int y, int w, int h)` | – | `x`<br>`y`<br>`w`<br>`h` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |

## `UnicodeBidiAlgorithm`

```text
final class UnicodeBidiAlgorithm
```

Reine-Java-Implementierung des Unicode Bidirectional Algorithm (UAX #9, Unicode 15) für `#2624`: Absatzebene (P2/P3), explizite Einbettungen/Overrides und Isolate (X1–X8 inklusive `LRI`/`RLI`/`FSI`/`PDI` und Überlaufzählern, Tiefe 125), X9-Entfernung, isolierende Laufsequenzen (X10), schwache Typen (W1–W7), Paired-Bracket-Auflösung (BD16/N0 inklusive kanonischer Äquivalente U+2329/U+232A ↔ U+3008/U+3009), neutrale Typen (N1/N2), implizite Ebenen (I1/I2), Zeilenende-Rücksetzung (L1) und visuelle Umordnung (L2). Zusätzlich liest `runBidiTestFile(Path)` bzw. `runBidiCharacterTestFile(Path)` die offiziellen Konformitätsdateien `BidiTest.txt`/`BidiCharacterTest.txt` im Originalformat ein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DEPTH` | `int` | `125` | Maximale explizite Einbettungstiefe (`max_depth`). |
| `REMOVED` | `int` | `-1` | Ebenenwert für durch X9 entfernte Zeichen. |
| `DIRECTION_AUTO` | `int` | `-1` | Automatische Absatzrichtung (P2/P3). |
| `DIRECTION_LTR` | `int` | `0` | Absatzrichtung links-nach-rechts. |
| `DIRECTION_RTL` | `int` | `1` | Absatzrichtung rechts-nach-links. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeBidiAlgorithm.Result resolve(String text, int paragraphDirection)` | Löst einen Absatz aus Text auf (Ebenen je UTF-16-Codeeinheit; Surrogatpaare erhalten dieselbe Ebene). | `text`: Absatztext<br>`paragraphDirection`: `DIRECTION_AUTO`, `DIRECTION_LTR` oder `DIRECTION_RTL` | Ergebnis mit Ebenen je `char` | – |
| `static UnicodeBidiAlgorithm.Result resolveCodepoints(int[] codepoints, int paragraphDirection)` | Löst einen Absatz aus Codepoints auf (Bidi-Klassen und Klammerpaare aus den Unicode-Daten). | `codepoints`: Codepoints<br>`paragraphDirection`: `DIRECTION_AUTO`, `DIRECTION_LTR` oder `DIRECTION_RTL` | Ergebnis je Codepoint | – |
| `static UnicodeBidiAlgorithm.Result resolveClasses(UnicodeBidiAlgorithm.BidiClass[] classes, int paragraphDirection)` | Löst eine reine Klassenfolge auf (Format von `BidiTest.txt`; ohne Klammerpaare). | `classes`: Bidi-Klassen<br>`paragraphDirection`: `DIRECTION_AUTO`, `DIRECTION_LTR` oder `DIRECTION_RTL` | Ergebnis je Element | – |
| `static String toVisual(String text, int paragraphDirection)` | Ordnet einen einzeiligen Text visuell um (Zeichen in visueller Reihenfolge, X9-Zeichen entfernt, gespiegelte Zeichen werden nicht ersetzt). | `text`: logischer Text<br>`paragraphDirection`: Absatzrichtung | visueller Text | – |
| `static int[] reorderLine(int[] levels)` | Berechnet die L2-Umordnung für eine Zeile. | `levels`: Ebenen je Element (`REMOVED` wird übersprungen) | Indizes in visueller Reihenfolge | – |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiTestFile(Path file)` | Führt die offizielle Datei `BidiTest.txt` aus (Ebenen und Umordnung je Absatzrichtung). | `file`: Pfad zu `BidiTest.txt` | Bericht | `IOException`: bei Lesefehlern |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiTestLines(List<String> lines)` | Führt Testfälle im `BidiTest.txt`-Format aus. | `lines`: Zeilen im Originalformat (`@Levels:`, `@Reorder:`, Datenzeilen) | Bericht | – |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiCharacterTestFile(Path file)` | Führt die offizielle Datei `BidiCharacterTest.txt` aus. | `file`: Pfad zu `BidiCharacterTest.txt` | Bericht | `IOException`: bei Lesefehlern |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiCharacterTestLines(List<String> lines)` | Führt Testfälle im `BidiCharacterTest.txt`-Format aus (`Codepoints; Richtung 0/1/2; Absatzebene; Ebenen; Reihenfolge`). | `lines`: Zeilen im Originalformat | Bericht | – |

## `UnicodeBidiAlgorithm.BidiClass`

```text
static final enum UnicodeBidiAlgorithm.BidiClass
```

Bidi-Klassen (`Bidi_Class`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `L` | Left-to-Right. |
| `R` | Right-to-Left. |
| `AL` | Arabic Letter. |
| `EN` | European Number. |
| `ES` | European Separator. |
| `ET` | European Terminator. |
| `AN` | Arabic Number. |
| `CS` | Common Separator. |
| `NSM` | Nonspacing Mark. |
| `BN` | Boundary Neutral. |
| `B` | Paragraph Separator. |
| `S` | Segment Separator. |
| `WS` | Whitespace. |
| `ON` | Other Neutral. |
| `LRE` | Left-to-Right Embedding. |
| `LRO` | Left-to-Right Override. |
| `RLE` | Right-to-Left Embedding. |
| `RLO` | Right-to-Left Override. |
| `PDF` | Pop Directional Format. |
| `LRI` | Left-to-Right Isolate. |
| `RLI` | Right-to-Left Isolate. |
| `FSI` | First Strong Isolate. |
| `PDI` | Pop Directional Isolate. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeBidiAlgorithm.BidiClass[] values()` | – | – | – | – |
| `static UnicodeBidiAlgorithm.BidiClass valueOf(String name)` | – | `name` | – | – |
| `static UnicodeBidiAlgorithm.BidiClass of(int codepoint)` | Ermittelt die Bidi-Klasse eines Codepoints aus den JDK-Unicode-Daten. | `codepoint`: Codepoint | Bidi-Klasse (nicht zugeordnete Codepoints → `L`) | – |

## `UnicodeBidiAlgorithm.ConformanceReport`

```text
static final record UnicodeBidiAlgorithm.ConformanceReport
```

Ergebnis eines Konformitätslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `total` | `int` | Anzahl geprüfter Testfälle |
| `passed` | `int` | Anzahl bestandener Testfälle |
| `failures` | `List<String>` | erste fehlgeschlagene Fälle (höchstens 20) zur Diagnose |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConformanceReport(int total, int passed, List<String> failures)` | Kopiert die Fehlerliste. | `total`: Anzahl Fälle<br>`passed`: bestanden<br>`failures`: Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double passRate()` | Liefert die Bestehensquote. | – | Quote in `[0, 1]` (1 bei 0 Fällen) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int total()` | – | – | – | – |
| `int passed()` | – | – | – | – |
| `List<String> failures()` | – | – | – | – |

## `UnicodeBidiAlgorithm.Result`

```text
static final record UnicodeBidiAlgorithm.Result
```

Ergebnis der Auflösung eines Absatzes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `paragraphLevel` | `int` | aufgelöste Absatzebene |
| `levels` | `int[]` | Ebene je Eingabeelement (`REMOVED` für X9-entfernte Zeichen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int paragraphLevel, int[] levels)` | Kopiert das Ebenenfeld. | `paragraphLevel`: Absatzebene<br>`levels`: Ebenen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] levels()` | Liefert eine Kopie der Ebenen. | – | Ebenen | – |
| `int[] visualOrder()` | Liefert die visuelle Reihenfolge (L2) der nicht entfernten Elemente als Indizes der Eingabe. | – | Indizes in visueller Reihenfolge von links nach rechts | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `int paragraphLevel()` | – | – | – | – |

## `UnicodeLineBreaker`

```text
final class UnicodeLineBreaker
```

UAX-#14-Unicode-Zeilenumbruch-Engine (`#2629`). Ersetzt die einfache Leerzeichen-Trennung durch die vollständigen Break-Klassen und Regeln `LB2`–`LB31` (inklusive `LB8a` Zero-Width-Joiner, `LB9`/`LB10` kombinierende Zeichen, `LB11` Word-Joiner `U+2060`, `LB12`/`LB12a` No-Break-Space `U+00A0`, CJK-/Thai-/Emoji-/Hangul-/Aksara-Regeln). Die Eigenschaftstabelle liegt als Ressource `unicode/LineBreak.txt` vor (`LB1` ist dort bereits aufgelöst: `AI`/`SG`/`XX` → `AL`, `SA` → `CM`/`AL`, `CJ` → `NS`). Thai und andere Südostasien-Schriften (Klasse `SA`) werden ohne Wörterbuch wie `AL` behandelt (keine Wortgrenzen innerhalb eines Laufs). Alle Methoden sind zustandslos und thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeLineBreaker.LineBreakClass lineBreakClassOf(int codePoint)` | Liefert die Line\_Break-Klasse eines Code Points (nach `LB1`). | `codePoint`: Unicode-Skalarwert | Break-Klasse; `LineBreakClass#AL` für nicht tabellierte Werte | – |
| `static UnicodeLineBreaker.BreakKind[] classify(int[] codePoints)` | Berechnet für jede Grenze vor einem Code Point die UAX-#14-Entscheidung. Index `i` beschreibt die Grenze direkt vor `codePoints[i]`; Index `0` ist `BreakKind#PROHIBITED` (`LB2`), Index `length` ist `BreakKind#MANDATORY` (`LB3`). | `codePoints`: Text als Code Points | Entscheidungen, Länge `codePoints.length + 1` | – |
| `static List<Integer> breakOpportunities(String text)` | Liefert alle Umbruchmöglichkeiten als UTF-16-Offsets (ohne `0`, inklusive Textende). | `text`: Eingabetext | aufsteigende Offsets, an denen vor dem Zeichen umgebrochen werden darf (oder muss) | – |
| `static List<String> segments(String text)` | Teilt den Text an allen Umbruchmöglichkeiten in unteilbare Segmente. | `text`: Eingabetext | Segmente, deren Verkettung `text` ergibt | – |
| `static List<String> wrap(String text, double maxWidth, ToDoubleFunction<String> measure)` | Bricht Text gierig an UAX-#14-Möglichkeiten um; nachlaufende Leerzeichen zählen nicht zur Breite (Hanging Space) und zwingende Umbrüche beenden die Zeile. | `text`: Eingabetext<br>`maxWidth`: maximale Zeilenbreite (&gt; 0)<br>`measure`: Breite eines Textstücks | Zeilen (ohne die zwingenden Zeilenendezeichen am Ende jeder Zeile abzuschneiden) | – |

## `UnicodeLineBreaker.BreakKind`

```text
static final enum UnicodeLineBreaker.BreakKind
```

Entscheidung an einer Position zwischen zwei Code Points.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PROHIBITED` | Kein Umbruch erlaubt (`×`). |
| `ALLOWED` | Umbruch möglich (`÷`). |
| `MANDATORY` | Zwingender Umbruch (`!`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeLineBreaker.BreakKind[] values()` | – | – | – | – |
| `static UnicodeLineBreaker.BreakKind valueOf(String name)` | – | `name` | – | – |

## `UnicodeLineBreaker.LineBreakClass`

```text
static final enum UnicodeLineBreaker.LineBreakClass
```

Line\_Break-Klassen (nach `LB1`; `AI`, `SG`, `XX`, `SA`, `CJ` entfallen).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BK` | Mandatory Break. |
| `CR` | Carriage Return. |
| `LF` | Line Feed. |
| `CM` | Combining Mark. |
| `NL` | Next Line. |
| `WJ` | Word Joiner. |
| `ZW` | Zero Width Space. |
| `GL` | Non-breaking (Glue). |
| `SP` | Space. |
| `ZWJ` | Zero Width Joiner. |
| `B2` | Break Opportunity Before and After. |
| `BA` | Break After. |
| `BB` | Break Before. |
| `HY` | Hyphen. |
| `CB` | Contingent Break. |
| `CL` | Close Punctuation. |
| `CP` | Close Parenthesis. |
| `EX` | Exclamation/Interrogation. |
| `IN` | Inseparable. |
| `NS` | Nonstarter. |
| `OP` | Open Punctuation. |
| `QU` | Quotation. |
| `IS` | Infix Numeric Separator. |
| `NU` | Numeric. |
| `PO` | Postfix Numeric. |
| `PR` | Prefix Numeric. |
| `SY` | Symbols Allowing Break After. |
| `AL` | Alphabetic. |
| `EB` | Emoji Base. |
| `EM` | Emoji Modifier. |
| `H2` | Hangul LV Syllable. |
| `H3` | Hangul LVT Syllable. |
| `HL` | Hebrew Letter. |
| `ID` | Ideographic. |
| `JL` | Hangul L Jamo. |
| `JV` | Hangul V Jamo. |
| `JT` | Hangul T Jamo. |
| `RI` | Regional Indicator. |
| `AK` | Aksara. |
| `AP` | Aksara Pre-Base. |
| `AS` | Aksara Start. |
| `VF` | Virama Final. |
| `VI` | Virama. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeLineBreaker.LineBreakClass[] values()` | – | – | – | – |
| `static UnicodeLineBreaker.LineBreakClass valueOf(String name)` | – | `name` | – | – |

## `VariableFont`

```text
final class VariableFont
```

Reiner Java-Interpolator für OpenType-Variable-Fonts (`#2637`): liest `fvar` (Achsen), `avar` (Achsen-Segmentabbildung) und `gvar` (Glyph-Deltas) und berechnet Umrisse sowie Vorschübe für beliebige Achsenwerte (`wght`, `wdth`, `opsz`, `slnt` …). Unterstützt: Shared-/eingebettete Peak-Tupel, Intermediate-Regionen, Shared-/private Punktnummern, gepackte Deltas, IUP (Interpolation unberührter Punkte) und Phantompunkte (Vorschub, linker Ursprung). Nicht unterstützt: `HVAR`/`MVAR`, Deltas für Composite-Glyphen (deren Standardumriss wird geliefert), `CFF2`-Blend-Operatoren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isVariable(OpenTypeFontFile font)` | Prüft, ob eine Schrift eine `fvar`-Tabelle besitzt. | `font`: geparste Schrift | `true` bei Variable Font | – |
| `static VariableFont of(OpenTypeFontFile font)` | Öffnet die Variationsdaten einer Schrift. | `font`: geparste Schrift mit `fvar` | Variable-Font-Sicht | `IllegalArgumentException`: wenn die Schrift keine `fvar`-Tabelle hat |
| `OpenTypeFontFile font()` | Liefert die zugrunde liegende Schrift. | – | Schrift | – |
| `List<VariableFont.Axis> axes()` | Liefert die Achsen in `fvar`-Reihenfolge. | – | unveränderliche Achsenliste | – |
| `float[] normalize(VariationAxisSettings settings)` | Rechnet Benutzerwerte in normalisierte Koordinaten (−1..1) um, inklusive `avar`-Abbildung. Werte außerhalb von `min`/`max` werden begrenzt; fehlende Achsen stehen auf dem Standard. | `settings`: Achsenwerte im Benutzerraum | normalisierte Koordinaten je Achse | – |
| `VariableFont.GlyphInstance instance(int glyphId, VariationAxisSettings settings)` | Berechnet Umriss und Vorschub einer Glyphe für Achsenwerte. | `glyphId`: Glyph-ID<br>`settings`: Achsenwerte im Benutzerraum | interpolierte Instanz | – |
| `double advance(int glyphId, VariationAxisSettings settings)` | Berechnet nur den Vorschub einer Glyphe (Font-Einheiten, ungerundet). | `glyphId`: Glyph-ID<br>`settings`: Achsenwerte im Benutzerraum | Vorschub | – |

## `VariableFont.Axis`

```text
static final record VariableFont.Axis
```

Eine Variationsachse aus der `fvar`-Tabelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | vierstelliges Achsen-Tag (z. B. `wght`) |
| `min` | `float` | kleinster Benutzerwert |
| `defaultValue` | `float` | Standardwert (entspricht den Basis-Outlines) |
| `max` | `float` | größter Benutzerwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Axis(String tag, float min, float defaultValue, float max)` | – | `tag`<br>`min`<br>`defaultValue`<br>`max` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float min()` | – | – | – | – |
| `float defaultValue()` | – | – | – | – |
| `float max()` | – | – | – | – |

## `VariableFont.GlyphInstance`

```text
static final record VariableFont.GlyphInstance
```

Ergebnis einer Instanz-Berechnung für eine Glyphe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `outline` | `OpenTypeFontFile.GlyphOutline` | interpolierter Umriss in Font-Einheiten (auf ganze Einheiten gerundet) |
| `advance` | `double` | interpolierter Vorschub in Font-Einheiten (exakt, ungerundet) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphInstance(OpenTypeFontFile.GlyphOutline outline, double advance)` | – | `outline`<br>`advance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `OpenTypeFontFile.GlyphOutline outline()` | – | – | – | – |
| `double advance()` | – | – | – | – |

## `VariableGlyphCache`

```text
final class VariableGlyphCache
```

LRU-Cache für interpolierte Variable-Font-Glyphen (`#2637`). Achsenwerte werden auf ein Raster (`quantum`, z. B. 1,0 für `wght`) gerundet. Dadurch erzeugt eine Animation von `wght=300` nach `wght=800` je Frame höchstens eine neue Instanz pro Glyphe, und beim Wiederholen oder Rückwärtsspielen trifft jeder Frame den Cache. Die Kapazität ist hart begrenzt; Verdrängungen werden gezählt (`evictions()`), damit Cache-Thrashing messbar bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VariableGlyphCache(VariableFont font, float quantum, int capacity)` | Erzeugt einen Cache. | `font`: Variable Font<br>`quantum`: Rasterweite der Achsenwerte im Benutzerraum (&gt; 0)<br>`capacity`: maximale Anzahl gespeicherter Glyphen-Instanzen (&gt; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VariationAxisSettings snap(VariationAxisSettings settings)` | Rundet Achsenwerte auf das Cache-Raster. | `settings`: Achsenwerte | gerasterte Achsenwerte (alle Achsen der Schrift) | – |
| `VariableFont.GlyphInstance get(int glyphId, VariationAxisSettings settings)` | Liefert die Instanz einer Glyphe, berechnet sie bei Bedarf. | `glyphId`: Glyph-ID<br>`settings`: Achsenwerte (werden auf das Raster gerundet) | interpolierte Glyphe | – |
| `long hits()` | Liefert die Zahl der Cache-Treffer seit Erzeugung. | – | Treffer | – |
| `long misses()` | Liefert die Zahl der Berechnungen (Cache-Fehlgriffe) seit Erzeugung. | – | Fehlgriffe | – |
| `long evictions()` | Liefert die Zahl der verdrängten Einträge seit Erzeugung. | – | Verdrängungen | – |
| `int size()` | Liefert die aktuelle Zahl gespeicherter Instanzen. | – | Eintragszahl | – |

## `VariationAxisSettings`

```text
final class VariationAxisSettings
```

Unveränderliche Achsenwerte einer Variable-Font-Instanz (`#2637`), z. B. `wght:650,wdth:90`. Die Werte liegen im Benutzerraum der `fvar`-Achsen (bei `wght` also 1–1000). Achsen ohne Eintrag verwenden den Standardwert der Schrift. Die Syntax entspricht dem Inline-Tag `{axis=wght:650}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `VariationAxisSettings` | – | Keine Achse gesetzt: alle Achsen stehen auf ihrem Standardwert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VariationAxisSettings parse(String spec)` | Parst eine kommagetrennte Liste `tag:wert`. Ungültige Einträge (Tag nicht vierstellig, Wert keine endliche Zahl) werden ignoriert. | `spec`: Liste, z. B. `"wght:650,opsz:14"`; `null` ergibt `EMPTY` | Achsenwerte | – |
| `static VariationAxisSettings of(String tag, float value)` | Erzeugt Achsenwerte für genau eine Achse. | `tag`: Achsen-Tag (vier Zeichen)<br>`value`: Wert im Benutzerraum | Achsenwerte | – |
| `VariationAxisSettings with(String tag, float value)` | Liefert eine Kopie mit gesetzter Achse. | `tag`: Achsen-Tag (vier Zeichen)<br>`value`: Wert im Benutzerraum | neue Achsenwerte | – |
| `float get(String tag, float fallback)` | Liefert den Wert einer Achse oder einen Ersatzwert. | `tag`: Achsen-Tag<br>`fallback`: Wert, falls die Achse nicht gesetzt ist | Achsenwert | – |
| `Map<String, Float> values()` | Liefert alle gesetzten Achsen. | – | unveränderliche, nach Tag sortierte Karte | – |
| `boolean isEmpty()` | Gibt an, ob keine Achse gesetzt ist. | – | `true` bei leerer Menge | – |
| `static VariationAxisSettings lerp(VariationAxisSettings from, VariationAxisSettings to, float t)` | Interpoliert linear zwischen zwei Achsenwertmengen (für Animationen von z. B. `wght`). Achsen, die nur in einer Menge vorkommen, werden unverändert übernommen. | `from`: Startwerte<br>`to`: Zielwerte<br>`t`: Anteil 0..1 (wird begrenzt) | interpolierte Werte | – |
| `String toSpec()` | Serialisiert in die Syntax von `parse(String)`. | – | Liste, z. B. `"wght:650.0"` | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `VectorSdfLayer`

```text
final class VectorSdfLayer
```

Auflösungsunabhängiger Bezier-Pfad-Renderer (`#1464`): Kubische und quadratische Segmente werden im Fragment-Shader ohne Zerlegung in Linien ausgewertet (Abstand per Newton-Iteration, Füllung per Bisektion auf y-monotonen Teilkurven, Gerade-Ungerade-Regel). Die Segmente liegen als `RGBA32F`-Textur mit zwei Texeln je Segment vor (`toTexels()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uSegments; uniform int uCount; uniform vec2 uOrigin; uniform float uZoom; uniform float uHalfWidth; uniform vec4 uStroke; uniform vec4 uFill; out vec4 fragColor; vec2 a0, a1, a2, a3; vec2 point(float t) { float s = 1.0 - t; return s * s * s * a0 + 3.0 * s * s * t * a1 + 3.0 * s * t * t * a2 + t * t * t * a3; } float refine(vec2 p, float t) { for (int i = 0; i < 6; i++) { float s = 1.0 - t; vec2 q = point(t) - p; vec2 d1 = 3.0 * (s * s * (a1 - a0) + 2.0 * s * t * (a2 - a1) + t * t * (a3 - a2)); vec2 d2 = 6.0 * (s * (a2 - 2.0 * a1 + a0) + t * (a3 - 2.0 * a2 + a1)); float slope = dot(d1, d1) + dot(q, d2); if (slope <= 0.0) { slope = max(dot(d1, d1), 1e-12); } t = clamp(t - dot(q, d1) / slope, 0.0, 1.0); } return distance(point(t), p); } void main() { vec2 p = uOrigin + gl_FragCoord.xy / uZoom; float best = 1e30; int crossings = 0; for (int i = 0; i < uCount; i++) { vec4 x = texelFetch(uSegments, ivec2(2 * i, 0), 0); vec4 y = texelFetch(uSegments, ivec2(2 * i + 1, 0), 0); a0 = x.xy; a1 = x.zw; a2 = y.xy; a3 = y.zw; float before = 1e30; float here = distance(a0, p); for (int k = 1; k <= 24; k++) { float after = distance(point(float(k) / 24.0), p); if (here <= before && here <= after) { best = min(best, min(here, refine(p, float(k - 1) / 24.0))); } before = here; here = after; } if (here <= before) { best = min(best, min(here, refine(p, 1.0))); } if ((a0.y <= p.y) != (a3.y <= p.y)) { float low = 0.0; float high = 1.0; bool rising = a3.y > a0.y; for (int k = 0; k < 24; k++) { float mid = 0.5 * (low + high); if ((point(mid).y <= p.y) == rising) { low = mid; } else { high = mid; } } if (point(0.5 * (low + high)).x > p.x) { crossings++; } } } float signedDistance = (crossings % 2 == 1 ? -best : best) * uZoom; vec4 fill = uFill * clamp(0.5 - signedDistance, 0.0, 1.0); float stroke = uHalfWidth > 0.0 ? clamp(0.5 - (best - uHalfWidth) * uZoom, 0.0, 1.0) : 0.0; vec4 line = uStroke * stroke; fragColor = line + fill * (1.0 - line.a); } "` | Fragment-Shader. Pfadkoordinate = `uOrigin + gl_FragCoord.xy / uZoom`; `uHalfWidth` ist die halbe Strichbreite in Pfadeinheiten. Ausgabe vormultipliziert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VectorSdfLayer()` | Erzeugt eine leere Ebene. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void quadratic(double x0, double y0, double cx, double cy, double x1, double y1)` | Fügt ein quadratisches Segment an (verlustfrei als kubisches). | `x0`: Start X<br>`y0`: Start Y<br>`cx`: Kontrollpunkt X<br>`cy`: Kontrollpunkt Y<br>`x1`: Ende X<br>`y1`: Ende Y | – | – |
| `void cubic(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3)` | Fügt ein kubisches Segment an und teilt es an seinen y-Extrema. | `x0`: Start X<br>`y0`: Start Y<br>`x1`: erster Kontrollpunkt X<br>`y1`: erster Kontrollpunkt Y<br>`x2`: zweiter Kontrollpunkt X<br>`y2`: zweiter Kontrollpunkt Y<br>`x3`: Ende X<br>`y3`: Ende Y | – | – |
| `int segmentCount()` | Anzahl der (y-monotonen) Segmente für `uCount`. | – | Anzahl | – |
| `float[] toTexels()` | Texturdaten: `2 * segmentCount()` RGBA-Texel in einer Zeile. | – | Floats | – |
| `double distance(double px, double py)` | CPU-Referenz des Abstands zum Pfad. | `px`: Punkt X<br>`py`: Punkt Y | Abstand in Pfadeinheiten | – |

## `VelocityBuffer2D`

```text
final class VelocityBuffer2D
```

2D-Bewegungsvektor-Puffer (`#1514`): je Pixel `aktuelle − vorherige Position` in Pixeln. Konvention wie `TemporalAntiAliasing`: Zeile `y = 0` zuerst, RG-Werte in Pixeln. Die Rechtecke müssen aus ungejitterten Transformationen stammen, damit ruhende Objekte exakt `(0, 0)` liefern. Unbedeckte Pixel sind `(0, 0)`; später gezeichnete Objekte überschreiben frühere.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VelocityBuffer2D()` | Erzeugt einen leeren Puffer ohne bekannte Vorlagen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VelocityBuffer2D.Motion track(Object key, VelocityBuffer2D.Quad quad)` | Meldet die Lage eines Objekts im aktuellen Bild. | `key`: Objekt-Schlüssel (über Bilder hinweg stabil)<br>`quad`: aktuelle Lage | Bewegung; beim ersten Auftauchen ohne Verschiebung | – |
| `void endFrame()` | Schließt das Bild ab; nicht mehr gemeldete Objekte werden vergessen. | – | – | – |
| `static float[] rasterize(List<VelocityBuffer2D.Motion> motions, int width, int height)` | CPU-Referenz des Velocity-Passes. | `motions`: Bewegungen in Zeichenreihenfolge<br>`width`: Pufferbreite<br>`height`: Pufferhöhe | `float[width·height·2]` | – |

## `VelocityBuffer2D.GlPass`

```text
static final class VelocityBuffer2D.GlPass implements AutoCloseable
```

GPU-Velocity-Pass in eine `RG32F`-Textur (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height)` | Legt Puffer und Programm an. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(List<VelocityBuffer2D.Motion> motions)` | Schreibt die Bewegungsvektoren des Bildes (Puffer wird zuvor geleert, Blending aus). | `motions`: Bewegungen in Zeichenreihenfolge | – | – |
| `int texture()` | Liefert die Velocity-Textur. | – | Textur-ID | – |
| `int framebuffer()` | Liefert das FBO (z. B. zum Auslesen). | – | FBO-ID | – |
| `void close()` | – | – | – | – |

## `VelocityBuffer2D.Motion`

```text
static final record VelocityBuffer2D.Motion
```

Bewegung eines Objekts zwischen zwei Bildern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `previous` | `VelocityBuffer2D.Quad` | Lage im Vorbild |
| `current` | `VelocityBuffer2D.Quad` | Lage im aktuellen Bild |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Motion(VelocityBuffer2D.Quad previous, VelocityBuffer2D.Quad current)` | – | `previous`<br>`current` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VelocityBuffer2D.Quad previous()` | – | – | – | – |
| `VelocityBuffer2D.Quad current()` | – | – | – | – |

## `VelocityBuffer2D.Quad`

```text
static final record VelocityBuffer2D.Quad
```

Achsenparalleles Rechteck in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | linke Kante |
| `y` | `float` | erste Zeile |
| `width` | `float` | Breite |
| `height` | `float` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quad(float x, float y, float width, float height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `VerletRope2D`

```text
final class VerletRope2D
```

Verlet-Seil bzw. -Kette (`#1082`) mit Distanz- und Biege-Constraints, gepinnten Ankern und mehreren Gauss-Seidel-Relaxationen je Teilschritt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerletRope2D(double x0, double y0, double x1, double y1, int nodes)` | Erzeugt ein gerades, ruhendes Seil. | `x0`: Anfang X<br>`y0`: Anfang Y<br>`x1`: Ende X<br>`y1`: Ende Y<br>`nodes`: Anzahl der Knoten (mindestens 2) | `IllegalArgumentException`: bei weniger als zwei Knoten oder Länge 0 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void configure(double newGravity, double newDamping, double newBendStiffness, int newIterations)` | Setzt die Simulationsparameter. | `newGravity`: Schwerkraft in px/s² (positiv = abwärts)<br>`newDamping`: Geschwindigkeitsverlust je Teilschritt in `[0, 1]`<br>`newBendStiffness`: Biegesteifigkeit in `[0, 1]`<br>`newIterations`: Relaxationen je Teilschritt (mindestens 1) | – | – |
| `void pin(int node, double px, double py)` | Fixiert einen Knoten an einer Position (auch zum Bewegen eines Ankers). | `node`: Knotenindex<br>`px`: X<br>`py`: Y | – | – |
| `void unpin(int node)` | Löst einen Anker. | `node`: Knotenindex | – | – |
| `double x(int node)` | X eines Knotens. | `node`: Knotenindex | X | – |
| `double y(int node)` | Y eines Knotens. | `node`: Knotenindex | Y | – |
| `double restLength()` | Ruhelänge des gesamten Seils. | – | Länge | – |
| `double totalLength()` | Aktuelle Länge des gesamten Seils. | – | Summe der Segmentlängen | – |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in Sekunden | – | – |

## `VertexBaker`

```text
final class VertexBaker
```

Backt beim Mesh-Import je Vertex Ambient Occlusion (Monte-Carlo-Strahlen) und Kantenkrümmung (`#1735`). Die Strahlen werden je Vertex geseedet, das Ergebnis hängt also nicht von der Thread-Verteilung ab. Der Strahltest ist linear über alle Dreiecke und für Import-Zeit gedacht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VertexBaker.Baked bake(Mesh3D mesh, int rays, double maxDistance, long seed)` | Backt beide Attribute. | `mesh`: Mesh mit Vertex-Normalen<br>`rays`: Strahlen je Vertex<br>`maxDistance`: Reichweite der Verdeckung<br>`seed`: Zufallsstartwert | Werte je Vertex | – |

## `VertexBaker.Baked`

```text
static final record VertexBaker.Baked
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ao` | `float[]` | 0 = vollständig verdeckt, 1 = frei |
| `curvature` | `float[]` | -1 = scharfe Fuge, 0 = eben, 1 = konvexe Kante ab 90 Grad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Baked(float[] ao, float[] curvature)` | – | `ao`<br>`curvature` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] ao()` | – | – | – | – |
| `float[] curvature()` | – | – | – | – |

## `VertexPulling`

```text
final class VertexPulling
```

Vertex-Pulling-Layout und gemeinsamer Shadercode (`#4649`): Vertex-, Instanz- und Materialdaten liegen in Buffern; der Vertex-Shader liest sie über 64-Bit-Zeiger (`PointerBlock` als Push-Constants) bzw. in OpenGL über Buffer-Texturen. Die Pipeline enthält keinen Vertex-Input-Binding-Eintrag.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_FLOATS` | `int` | `8` | Floats je Vertex: Position(3), Normale(3), UV(2). |
| `INSTANCE_FLOATS` | `int` | `20` | Floats je Instanz: Modellmatrix spaltenweise(16), Material-Index(1), Padding(3). |
| `MATERIAL_FLOATS` | `int` | `4` | Floats je Material: Farbe RGBA. |
| `POINTER_BLOCK_BYTES` | `int` | `24` | Größe des `PointerBlock` in Bytes. |
| `VERTEX_INPUT_BINDING_COUNT` | `int` | `0` | Anzahl der Vertex-Input-Bindings der Pulling-Pipeline (`pVertexBindingDescriptions`). |
| `VULKAN_GLSL` | `String` | – | Vulkan-GLSL der Zeigerzugriffe (`GL_EXT_buffer_reference`); dokumentiert, wird hier nicht kompiliert. |
| `SHADE_GLSL` | `String` | – | Gemeinsame GLSL-Funktion der Beleuchtung (identisch im Attribut- und im Pulling-Pfad). |
| `GL_VERTEX_SHADER` | `String` | – | GLSL-330-Vertex-Shader des Pulling-Pfads (Buffer-Texturen, keinerlei Vertex-Attribute). |
| `GL_FRAGMENT_SHADER` | `String` | – | GLSL-330-Fragment-Shader (gemeinsam für beide Pfade). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] fetchVertex(DeviceAddressSpace space, VertexPulling.PointerBlock pointers, int vertexIndex)` | Emuliert den Shader-Zugriff: liest die Attribute eines Vertex ausschließlich über die Zeiger. | `space`: Adressraum der GPU<br>`pointers`: Zeigerblock<br>`vertexIndex`: Vertex-Index | `float[8]`: Position, Normale, UV | – |
| `static float[] fetchMaterial(DeviceAddressSpace space, VertexPulling.PointerBlock pointers, int instance)` | Emuliert den Shader-Zugriff auf die Materialfarbe einer Instanz. | `space`: Adressraum der GPU<br>`pointers`: Zeigerblock<br>`instance`: Instanz-Index | RGBA-Farbe | – |

## `VertexPulling.PointerBlock`

```text
static final record VertexPulling.PointerBlock
```

Die drei Zeiger, die als Push-Constants an den Shader gehen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `long` | Geräteadresse der Vertexdaten |
| `instances` | `long` | Geräteadresse der Instanzdaten |
| `materials` | `long` | Geräteadresse der Materialdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerBlock(long vertices, long instances, long materials)` | – | `vertices`<br>`instances`<br>`materials` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Serialisiert den Block als Push-Constant-Bytes (3 × 64 Bit, Little Endian). | – | 24 Bytes | – |
| `static VertexPulling.PointerBlock fromBytes(byte[] bytes)` | Liest einen Block aus Push-Constant-Bytes. | `bytes`: 24 Bytes | Block | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long vertices()` | – | – | – | – |
| `long instances()` | – | – | – | – |
| `long materials()` | – | – | – | – |

## `VertexQuantization`

```text
final class VertexQuantization
```

16-Bit-SNORM-Quantisierung von Vertex-Attributen relativ zur Bounding-Box (`#1761`). Ein Wert wird auf `[center - half, center + half]` abgebildet und als `short` im Bereich `-32767..32767` gespeichert. Die Normale nutzt die Oktaeder-Kodierung aus `de.swfdtf.math.OctahedralNormals`. Das ergibt pro Vertex 16 Byte (Position 4 × int16 mit Padding, Normale als int, UV 2 × int16) gegenüber 32 Byte bei Float (Position, Normale und UV je 3 bzw. 2 Floats). Der Wert wird im Shader über `x / 32767` rekonstruiert. Die Java-Funktionen sind die Referenz dafür.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SNORM16_MAX` | `int` | `32767` | Größter Betrag eines SNORM-16-Werts. |
| `FLOAT_STRIDE_BYTES` | `int` | `32` | Byte pro Vertex bei Float-Attributen (Position 3, Normale 3, UV 2). |
| `QUANTIZED_STRIDE_BYTES` | `int` | `16` | Byte pro Vertex bei quantisierten Attributen (Position 4 × int16, Normale int, UV 2 × int16). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static short quantize(double value, double min, double max)` | Quantisiert einen Wert auf eine Achse einer Bounding-Box. | `value`: Wert, wird auf `[min, max]` geklemmt<br>`min`: kleinste Koordinate der Achse<br>`max`: größte Koordinate der Achse | SNORM-16-Wert | – |
| `static double dequantize(short q, double min, double max)` | Rekonstruiert einen Wert aus einem SNORM-16-Wert. | `q`: quantisierter Wert<br>`min`: kleinste Koordinate der Achse<br>`max`: größte Koordinate der Achse | rekonstruierter Wert | – |
| `static short[] quantizePositions(float[] xyz, double[] min, double[] max)` | Quantisiert eine Position mit gegebener Bounding-Box. | `xyz`: Positionen als flaches Array `x0, y0, z0, x1, ...`<br>`min`: Bounding-Box-Minimum `{x, y, z}`<br>`max`: Bounding-Box-Maximum `{x, y, z}` | je Vertex vier Werte `x, y, z, 0` (Padding) | – |
| `static double[] dequantizePositions(short[] packed, double[] min, double[] max)` | Rekonstruiert Positionen aus quantisierten Werten (4 je Vertex). | `packed`: quantisierte Positionen aus `quantizePositions`<br>`min`: Bounding-Box-Minimum `{x, y, z}`<br>`max`: Bounding-Box-Maximum `{x, y, z}` | Positionen als flaches Array `x0, y0, z0, ...` | – |

## `VerticalOrientation`

```text
final enum VerticalOrientation
```

Unicode-Eigenschaft `Vertical_Orientation` nach UAX #50 (`#2632`). Die Tabelle liegt als Ressource `unicode/VerticalOrientation.txt` vor und enthält nur Bereiche mit einem Wert ungleich `R`; alle übrigen Code Points sind laut UAX #50 `R`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `U` | Upright: aufrecht, so wie im Zeichensatz gezeichnet. |
| `R` | Rotated: um 90 Grad im Uhrzeigersinn gedreht. |
| `Tu` | Transformed Upright: vertikale Variante, ersatzweise aufrecht. |
| `Tr` | Transformed Rotated: vertikale Variante, ersatzweise gedreht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalOrientation[] values()` | – | – | – | – |
| `static VerticalOrientation valueOf(String name)` | – | `name` | – | – |
| `static VerticalOrientation of(int codePoint)` | Liefert den `Vertical_Orientation`-Wert eines Code Points. | `codePoint`: Unicode-Skalarwert | `U`, `Tu`, `Tr` oder (Standard) `R` | – |

## `VerticalTextLayout`

```text
final class VerticalTextLayout
```

Tategaki-Layout mit UAX-#50-Orientierung und `vmtx`/`VORG`-Metriken (`#2632`) sowie Tatechuyoko-Querstellung (`#2633`). Alle Längen sind in Em (1,0 = Schriftgröße); `x` wächst nach rechts, `y` nach unten, die Spaltenmitte liegt bei `x = 0`. Pro Grapheme Cluster entsteht eine `Cell`: • `VerticalOrientation#U` und `VerticalOrientation#Tu`: aufrecht, Vorschub aus `vmtx` (`advanceHeight`), Ursprung aus `VORG`, horizontal zentriert; • `VerticalOrientation#R`: 90 Grad im Uhrzeigersinn gedreht, Vorschub ist der horizontale Vorschub, die Em-Box wird auf der Spaltenmitte zentriert; • `VerticalOrientation#Tu`/`VerticalOrientation#Tr`: bei vorhandener `vert`-Glyphe deren Form (`CellKind#VERTICAL_FORM`), sonst aufrecht bzw. gedreht; • Tatechuyoko (`{tcy}25{/tcy}` und automatisch genau zwei Ziffern): der ganze Lauf belegt exakt eine Vertikalzelle (Vorschub `1,0`), die Zeichen stehen nebeneinander im Geviert und werden bei Überbreite gestaucht. Spaltenumbrüche (`layoutColumns`) folgen UAX #14 (damit gelten die JLREQ-Kinsoku-Regeln für Klammern und schließende Satzzeichen) und trennen einen Tatechuyoko-Lauf nie.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextLayout.Metrics fromFont(OpenTypeFontFile font)` | Erzeugt Metriken aus einer OpenType-Schrift (`hmtx`, `vmtx`, `VORG`, `vert`). | `font`: geparste Schrift | Metriken in Em | – |
| `static VerticalTextLayout.Layout layout(String markup, VerticalTextLayout.Metrics metrics, VerticalTextLayout.Options options)` | Berechnet das Einspalten-Layout. | `markup`: Text, optional mit `{tcy}…{/tcy}`<br>`metrics`: Schriftmetriken<br>`options`: Optionen | Zellen mit Orientierung, Vorschüben und Ursprüngen | – |
| `static List<VerticalTextLayout.Column> layoutColumns(String markup, double maxLengthEm, VerticalTextLayout.Metrics metrics, VerticalTextLayout.Options options)` | Bricht das Layout in Spalten um: an UAX-#14-Möglichkeiten (JLREQ-Kinsoku für Klammern und schließende Zeichen), ohne einen Tatechuyoko-Lauf zu trennen. | `markup`: Text, optional mit `{tcy}…{/tcy}`<br>`maxLengthEm`: maximale Spaltenlänge in Em (`> 0`)<br>`metrics`: Schriftmetriken<br>`options`: Optionen | Spalten in Lesereihenfolge (erste Spalte steht ganz rechts) | – |

## `VerticalTextLayout.Cell`

```text
static final record VerticalTextLayout.Cell
```

Eine Layoutzelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn im Klartext (UTF-16, ohne Tags) |
| `end` | `int` | Ende im Klartext (exklusiv) |
| `codePoint` | `int` | erster Code Point |
| `orientation` | `VerticalOrientation` | `Vertical_Orientation` des ersten Code Points |
| `kind` | `VerticalTextLayout.CellKind` | Darstellungsart |
| `y` | `double` | Oberkante der Zelle entlang der Spalte |
| `advance` | `double` | Länge der Zelle entlang der Spalte |
| `originX` | `double` | x des Glyphenursprungs relativ zur Spaltenmitte |
| `originY` | `double` | y des Glyphenursprungs (Grundlinie) in Spaltenrichtung |
| `rotationDegrees` | `int` | 0 oder 90 (im Uhrzeigersinn) |
| `inkAlongTop` | `double` | Beginn der Tinte entlang der Spalte |
| `inkAlongBottom` | `double` | Ende der Tinte entlang der Spalte |
| `inkCrossLeft` | `double` | linke Tintenkante quer zur Spalte |
| `inkCrossRight` | `double` | rechte Tintenkante quer zur Spalte |
| `contentWidth` | `double` | Breite des Inhalts quer zur Spalte (bei Tatechuyoko der gestauchte Lauf) |
| `tcyGlyphs` | `List<VerticalTextLayout.TcyGlyph>` | Zeichen einer Tatechuyoko-Zelle, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cell(int start, int end, int codePoint, VerticalOrientation orientation, VerticalTextLayout.CellKind kind, double y, double advance, double originX, double originY, int rotationDegrees, double inkAlongTop, double inkAlongBottom, double inkCrossLeft, double inkCrossRight, double contentWidth, List<VerticalTextLayout.TcyGlyph> tcyGlyphs)` | – | `start`<br>`end`<br>`codePoint`<br>`orientation`<br>`kind`<br>`y`<br>`advance`<br>`originX`<br>`originY`<br>`rotationDegrees`<br>`inkAlongTop`<br>`inkAlongBottom`<br>`inkCrossLeft`<br>`inkCrossRight`<br>`contentWidth`<br>`tcyGlyphs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VerticalTextLayout.Cell shifted(double dy)` | Verschiebt die Zelle entlang der Spalte. | `dy`: Verschiebung in Em | verschobene Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `int codePoint()` | – | – | – | – |
| `VerticalOrientation orientation()` | – | – | – | – |
| `VerticalTextLayout.CellKind kind()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double advance()` | – | – | – | – |
| `double originX()` | – | – | – | – |
| `double originY()` | – | – | – | – |
| `int rotationDegrees()` | – | – | – | – |
| `double inkAlongTop()` | – | – | – | – |
| `double inkAlongBottom()` | – | – | – | – |
| `double inkCrossLeft()` | – | – | – | – |
| `double inkCrossRight()` | – | – | – | – |
| `double contentWidth()` | – | – | – | – |
| `List<VerticalTextLayout.TcyGlyph> tcyGlyphs()` | – | – | – | – |

## `VerticalTextLayout.CellKind`

```text
static final enum VerticalTextLayout.CellKind
```

Darstellungsart einer Zelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UPRIGHT` | Aufrecht. |
| `ROTATED` | Um 90 Grad im Uhrzeigersinn gedreht. |
| `VERTICAL_FORM` | Aufrecht mit der `vert`-Glyphe. |
| `TATECHUYOKO` | Tatechuyoko: mehrere Zeichen nebeneinander in einer Zelle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextLayout.CellKind[] values()` | – | – | – | – |
| `static VerticalTextLayout.CellKind valueOf(String name)` | – | `name` | – | – |

## `VerticalTextLayout.Column`

```text
static final record VerticalTextLayout.Column
```

Eine umgebrochene Spalte (Zellen relativ zur Spaltenoberkante).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cells` | `List<VerticalTextLayout.Cell>` | Zellen |
| `length` | `double` | Länge der Spalte in Em |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Column(List<VerticalTextLayout.Cell> cells, double length)` | – | `cells`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VerticalTextLayout.Cell> cells()` | – | – | – | – |
| `double length()` | – | – | – | – |

## `VerticalTextLayout.Layout`

```text
static final record VerticalTextLayout.Layout
```

Ergebnis eines Einspalten-Layouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `plainText` | `String` | Klartext ohne `{tcy}`-Tags |
| `cells` | `List<VerticalTextLayout.Cell>` | Zellen in Lesereihenfolge (von oben nach unten) |
| `length` | `double` | Gesamtlänge der Spalte in Em |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(String plainText, List<VerticalTextLayout.Cell> cells, double length)` | – | `plainText`<br>`cells`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String plainText()` | – | – | – | – |
| `List<VerticalTextLayout.Cell> cells()` | – | – | – | – |
| `double length()` | – | – | – | – |

## `VerticalTextLayout.Metrics`

```text
static interface VerticalTextLayout.Metrics
```

Schriftmetriken in Em (1,0 = Schriftgröße), je Code Point.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double horizontalAdvance(int codePoint, boolean verticalForm)` | Horizontaler Vorschub. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | Vorschub in Em | – |
| `double verticalAdvance(int codePoint, boolean verticalForm)` | Vertikaler Vorschub (`vmtx`). | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | Vorschub in Em | – |
| `double verticalOriginY(int codePoint, boolean verticalForm)` | Vertikaler Ursprung (`VORG`): Abstand Oberkante der Zelle zur Grundlinie. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | y des Ursprungs in Em (nach oben positiv) | – |
| `double[] ink(int codePoint, boolean verticalForm)` | Tinten-Box der Glyphe relativ zu ihrem Ursprung. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | `{xMin, yMin, xMax, yMax}` in Em (y nach oben) oder `null` ohne Kontur | – |
| `boolean hasVerticalForm(int codePoint)` | Gibt an, ob für den Code Point eine `vert`-Glyphe existiert. | `codePoint`: Code Point | `true`, wenn eine vertikale Form vorhanden ist | – |
| `double ascender()` | Liefert den Ascender. | – | Ascender in Em | – |
| `double descender()` | Liefert den Descender. | – | Descender in Em (negativ) | – |

## `VerticalTextLayout.Options`

```text
static final record VerticalTextLayout.Options
```

Layout-Optionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `autoTwoDigitTatechuyoko` | `boolean` | `true`: genau zweistellige Ziffernfolgen werden automatisch Tatechuyoko |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `VerticalTextLayout.Options` | – | Standard: automatische Zwei-Ziffern-Querstellung an. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(boolean autoTwoDigitTatechuyoko)` | – | `autoTwoDigitTatechuyoko` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean autoTwoDigitTatechuyoko()` | – | – | – | – |

## `VerticalTextLayout.TcyGlyph`

```text
static final record VerticalTextLayout.TcyGlyph
```

Ein Zeichen innerhalb einer Tatechuyoko-Zelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codePoint` | `int` | Code Point |
| `originX` | `double` | x des Glyphenursprungs relativ zur Spaltenmitte (Em) |
| `scaleX` | `double` | horizontale Stauchung (1,0 = unverändert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TcyGlyph(int codePoint, double originX, double scaleX)` | – | `codePoint`<br>`originX`<br>`scaleX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codePoint()` | – | – | – | – |
| `double originX()` | – | – | – | – |
| `double scaleX()` | – | – | – | – |

## `VhsGlitchPass`

```text
final class VhsGlitchPass
```

VHS-Tracking- und Datamosh-Preset als ein Composer-Pass (`#1538`): Chroma-Unterabtastung, Zeilen-Jitter, Block-Fehler, Tracking-Band und Bandrauschen, zeitgesteuert und reproduzierbar (ganzzahliger Hash, 24 Bilder/s). Bei Intensität `0` wird der Pass im `PostFxComposer` abgeschaltet; seine Leser lesen dann direkt seinen Eingang, es entsteht weder ein Ziel-Puffer noch eine Kopie.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform float uIntensity; uniform int uFrame; out vec4 fragColor; float rnd(int a, int b, int c) { uint h = uint(a) * 374761393u + uint(b) * 668265263u + uint(c) * 2246822519u; h = (h ^ (h >> 13u)) * 1274126177u; h ^= h >> 16u; return float(h >> 8u) / 16777216.0; } void main() { ivec2 size = textureSize(uSource, 0); ivec2 p = ivec2(gl_FragCoord.xy); int shift = int(floor((rnd(p.y / 2, uFrame, 1) - 0.5) * 8.0 * uIntensity + 0.5)); if (rnd(p.x / 32, p.y / 8, 1000 + uFrame / 2) < 0.06 * uIntensity) { shift += int(rnd(p.x / 32, p.y / 8, 2000 + uFrame / 2) * 48.0) - 24; } int band = (uFrame * 3) % (size.y + 16) - 16; bool tracking = p.y >= band && p.y < band + 16; if (tracking) { shift += int(floor(12.0 * uIntensity + 0.5)); } int x = clamp(p.x + shift, 0, size.x - 1); vec3 c = texelFetch(uSource, ivec2(x, p.y), 0).rgb; vec3 sum = vec3(0.0); int base = x - x % 4; for (int i = 0; i < 4; ++i) { sum += texelFetch(uSource, ivec2(min(base + i, size.x - 1), p.y), 0).rgb; } vec3 low = sum * 0.25; vec3 weights = vec3(0.299, 0.587, 0.114); vec3 chroma = mix(c - dot(c, weights), low - dot(low, weights), uIntensity); float noise = (rnd(p.x, p.y, 3000 + uFrame) - 0.5) * (tracking ? 0.5 : 0.12) * uIntensity; fragColor = vec4(clamp(dot(c, weights) + chroma + noise, 0.0, 1.0), 1.0); } "` | Fragment-Shader. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VhsGlitchPass(PostFxComposer composer, String passName)` | Hängt den Pass an das Ende der Kette, zunächst mit Intensität `0` (umgangen). | `composer`: Ziel-Composer<br>`passName`: Name des Passes und seines Ausgangs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setIntensity(float value)` | Setzt die Stärke; der Graph wird nur beim Wechsel zwischen aus und an neu gebaut. | `value`: Stärke `0..1` | – | `IllegalArgumentException`: außerhalb des Bereichs |
| `float intensity()` | Liefert die Stärke. | – | `0..1` | – |
| `static int frameAt(double seconds)` | Bildnummer zur Zeit (24 Bilder je Sekunde). | `seconds`: Zeit | Bildnummer | – |
| `static float[] apply(float[] rgb, int width, int height, float intensity, int frame)` | CPU-Referenz des Shaders. | `rgb`: Quelle, `3·w·h`<br>`width`: Breite<br>`height`: Höhe<br>`intensity`: Stärke<br>`frame`: Bildnummer | Ausgabe | – |

## `VhsGlitchPass.GlPass`

```text
static final class VhsGlitchPass.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, float intensity, int frame, int targetFbo, int width, int height)` | Rendert den Effekt. | `sourceTexture`: Quelle<br>`intensity`: Stärke<br>`frame`: Bildnummer<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `VideoPlayer`

```text
final class VideoPlayer implements AutoCloseable
```

Video playback controller supporting pluggable `FrameSource` streams, deterministic procedural test frames (`ProceduralTestFrameSource`), live FFmpeg raw RGBA process streaming on Java 21 Virtual Threads (`FfmpegProcessFrameSource`), and optional OpenGL 2D texture uploads.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VideoPlayer()` | Creates a headless-safe `VideoPlayer` with OpenGL texture uploads disabled. | – | – |
| `VideoPlayer(boolean glEnabled)` | Creates a `VideoPlayer` with explicit OpenGL upload control. | `glEnabled`: `true` to upload decoded frames to an OpenGL `Texture` | – |
| `VideoPlayer(EngineLogger logger, boolean glEnabled)` | Creates a `VideoPlayer` with explicit logger and OpenGL upload control. | `logger`: structured engine logger (non-null)<br>`glEnabled`: `true` to upload decoded frames to an OpenGL `Texture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void play(Path videoPath)` | Begins playback from a filesystem video path using `FfmpegProcessFrameSource`. Fails gracefully without crashing if `ffmpeg` or the file is absent. | `videoPath`: path to the video file (non-null) | – | – |
| `void play(VideoPlayer.FrameSource source)` | Begins playback using a caller-supplied `FrameSource`. | `source`: frame producer (non-null) | – | – |
| `void pause()` | Pauses playback if currently playing. | – | – | – |
| `void resume()` | Resumes playback if currently paused. | – | – | – |
| `void stop()` | Stops playback and resets the active `FrameSource` back to frame 0. | – | – | – |
| `void setLoop(boolean loop)` | Enables or disables automatic looping at end-of-stream. | `loop`: `true` to restart from frame 0 at EOF | – | – |
| `boolean isLoop()` | Returns `true` if looping is enabled. | – | `true` if looping is enabled | – |
| `void update(double dt)` | Advances video frame timing by `dt` seconds, pulling new frames at the source's FPS and uploading to OpenGL if enabled. | `dt`: elapsed frame delta in seconds | – | – |
| `void close()` | – | – | – | – |
| `Texture getCurrentTexture()` | Returns latest uploaded OpenGL `Texture`, or `null` when GL is disabled or no frame uploaded. | – | latest uploaded OpenGL `Texture`, or `null` when GL is disabled or no frame uploaded | – |
| `byte[] getLatestFrameRgba()` | Returns defensive copy of the most recently decoded straight RGBA8 frame, or `null`. | – | defensive copy of the most recently decoded straight RGBA8 frame, or `null` | – |
| `VideoPlayer.FrameSource getFrameSource()` | Returns active `FrameSource`, or `null`. | – | active `FrameSource`, or `null` | – |
| `void skip()` | Immediately skips/cancels active video playback, transitions to `State#ENDED`, releases any buffered pixel array and GPU texture handle, and resets the stream. | – | – | – |
| `VideoPlayer.State getState()` | Returns current playback `State`. | – | current playback `State` | – |
| `boolean isPlaying()` | Returns whether playing is active. | – | the resulting value | – |
| `boolean isPaused()` | Returns whether paused is active. | – | the resulting value | – |
| `boolean isStopped()` | Returns whether stopped is active. | – | the resulting value | – |
| `boolean isEnded()` | Returns whether ended is active. | – | the resulting value | – |
| `long getCurrentFrameIndex()` | Returns zero-based index of the currently displayed frame, or `-1` if none. | – | zero-based index of the currently displayed frame, or `-1` if none | – |
| `int getWidth()` | Returns current video width in pixels, or `0` if no source is attached. | – | current video width in pixels, or `0` if no source is attached | – |
| `int getHeight()` | Returns current video height in pixels, or `0` if no source is attached. | – | current video height in pixels, or `0` if no source is attached | – |
| `double getFps()` | Returns nominal video frame rate, or `0.0` if no source is attached. | – | nominal video frame rate, or `0.0` if no source is attached | – |
| `boolean isGlEnabled()` | Returns `true` if OpenGL texture uploading is enabled. | – | `true` if OpenGL texture uploading is enabled | – |
| `void setGlEnabled(boolean glEnabled)` | Enables or disables OpenGL texture upload on frame updates. | `glEnabled`: `true` to upload decoded frames to OpenGL | – | – |

## `VideoPlayer.FfmpegProcessFrameSource`

```text
static final class VideoPlayer.FfmpegProcessFrameSource implements VideoPlayer.FrameSource
```

Streaming `FrameSource` backed by an external `ffmpeg` process outputting raw `rgba` frames on stdout and decoded asynchronously on a Java 21 Virtual Thread into a bounded frame queue. If `ffmpeg` is unavailable on `PATH` or the video file cannot be opened, errors are logged via `EngineLogger` and `nextRgbaFrame()` gracefully returns `null` without throwing or crashing the engine.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FfmpegProcessFrameSource(Path videoPath)` | Opens a video stream probing dimensions and frame rate via `ffprobe` when available. | `videoPath`: path to the video asset | – |
| `FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps)` | Opens a video stream with explicit target dimensions and FPS. | `videoPath`: path to the video asset<br>`width`: target output width in pixels<br>`height`: target output height in pixels<br>`fps`: nominal playback FPS | – |
| `FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps, EngineLogger logger)` | Opens a video stream with explicit dimensions, FPS, and logger. | `videoPath`: path to the video asset<br>`width`: target width (`<= 0` to auto-probe via `ffprobe`)<br>`height`: target height (`<= 0` to auto-probe via `ffprobe`)<br>`fps`: nominal FPS (`<= 0` to auto-probe via `ffprobe`)<br>`logger`: structured logger (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isFfmpegAvailable()` | Checks whether `ffmpeg` is executable on the system `PATH`. | – | `true` if `ffmpeg -version` exits cleanly | – |
| `int getWidth()` | – | – | – | – |
| `int getHeight()` | – | – | – | – |
| `double getFps()` | – | – | – | – |
| `byte[] nextRgbaFrame()` | – | – | – | – |
| `void reset()` | – | – | – | – |
| `void close()` | – | – | – | – |
| `boolean isAvailable()` | Returns `true` if the FFmpeg process launched successfully. | – | `true` if the FFmpeg process launched successfully | – |
| `String getErrorMessage()` | Returns diagnostic error message if launch failed, or `null`. | – | diagnostic error message if launch failed, or `null` | – |

## `VideoPlayer.FrameSource`

```text
static interface VideoPlayer.FrameSource extends AutoCloseable
```

Pluggable decoded RGBA frame producer for video playback.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getWidth()` | Returns frame width in pixels (`> 0`). | – | frame width in pixels (`> 0`) | – |
| `int getHeight()` | Returns frame height in pixels (`> 0`). | – | frame height in pixels (`> 0`) | – |
| `double getFps()` | Returns nominal playback frame rate in frames per second (`> 0`). | – | nominal playback frame rate in frames per second (`> 0`) | – |
| `byte[] nextRgbaFrame()` | Returns the next tightly packed top-to-bottom RGBA8 frame (`4 * width * height` bytes), or `null` when end-of-stream is reached. | – | RGBA8 frame bytes, or `null` on EOF | – |
| `void reset()` | Resets the stream back to frame 0 so playback can loop or restart. | – | – | – |
| `void close()` | – | – | – | – |

## `VideoPlayer.ProceduralTestFrameSource`

```text
static final class VideoPlayer.ProceduralTestFrameSource implements VideoPlayer.FrameSource
```

Deterministic, headless-safe procedural RGBA frame generator suitable for unit tests and animated fallback backgrounds.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProceduralTestFrameSource(int width, int height, double fps)` | Creates an infinite procedural frame source. | `width`: frame width in pixels (`> 0`)<br>`height`: frame height in pixels (`> 0`)<br>`fps`: frames per second (`> 0`) | – |
| `ProceduralTestFrameSource(int width, int height, double fps, int totalFrames)` | Creates a procedural frame source with an optional finite frame limit. | `width`: frame width in pixels (`> 0`)<br>`height`: frame height in pixels (`> 0`)<br>`fps`: frames per second (`> 0`)<br>`totalFrames`: maximum frames before EOF (`<= 0` means infinite) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getWidth()` | – | – | – | – |
| `int getHeight()` | – | – | – | – |
| `double getFps()` | – | – | – | – |
| `byte[] nextRgbaFrame()` | – | – | – | – |
| `void reset()` | – | – | – | – |
| `void close()` | – | – | – | – |
| `int getFrameIndex()` | Returns zero-based index of the next frame to be emitted. | – | zero-based index of the next frame to be emitted | – |
| `int getTotalFrames()` | Returns total finite frames, or `<= 0` if infinite. | – | total finite frames, or `<= 0` if infinite | – |

## `VideoPlayer.State`

```text
static final enum VideoPlayer.State
```

Playback lifecycle state of a `VideoPlayer`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STOPPED` | Stopped option. |
| `PLAYING` | Playing option. |
| `PAUSED` | Paused option. |
| `ENDED` | Ended option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VideoPlayer.State[] values()` | – | – | – | – |
| `static VideoPlayer.State valueOf(String name)` | – | `name` | – | – |

## `VirtualCamera`

```text
final class VirtualCamera
```

Virtuelle Kamera für den `CameraBrain` (`#1627`): ein benannter Kamerazustand mit Priorität. Die Kamera rendert nicht selbst; der `CameraBrain` wählt unter allen aktivierten Kameras die mit der höchsten Priorität und überblendet bei einem Wechsel. Zustand und Priorität dürfen sich jederzeit ändern (z. B. eine Verfolgerkamera, die ihre Position jeden Tick nachführt).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualCamera(String name, int priority, VirtualCamera.State state)` | Erzeugt eine virtuelle Kamera. | `name`: eindeutiger Name<br>`priority`: Priorität (höher gewinnt)<br>`state`: Anfangszustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen. | – | Name | – |
| `int priority()` | Liefert die Priorität. | – | Priorität | – |
| `void setPriority(int newPriority)` | Setzt die Priorität; bei Gleichstand gewinnt die zuletzt angehobene bzw. aktivierte Kamera. | `newPriority`: neue Priorität | – | – |
| `boolean isEnabled()` | Gibt an, ob die Kamera am Auswahlverfahren teilnimmt. | – | `true`, wenn aktiviert | – |
| `void setEnabled(boolean value)` | Aktiviert oder deaktiviert die Kamera. | `value`: neuer Zustand | – | – |
| `VirtualCamera.State state()` | Liefert den aktuellen Zustand. | – | Zustand | – |
| `void setState(VirtualCamera.State newState)` | Setzt den Zustand. | `newState`: neuer Zustand | – | – |

## `VirtualCamera.State`

```text
static final record VirtualCamera.State
```

Kamerazustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Weltposition |
| `rotation` | `Quat` | Orientierung (Kamera blickt entlang lokal `-z`, oben = lokal `+y`) |
| `fovDegrees` | `double` | vertikales Sichtfeld in Grad |
| `focusDistance` | `double` | Fokusdistanz der Tiefenunschärfe |
| `aperture` | `double` | Blendenzahl (f-Stop) der Tiefenunschärfe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(Vec3 position, Quat rotation, double fovDegrees, double focusDistance, double aperture)` | Validiert den Zustand. | `position`: Weltposition<br>`rotation`: Orientierung<br>`fovDegrees`: Sichtfeld<br>`focusDistance`: Fokusdistanz<br>`aperture`: Blendenzahl | `IllegalArgumentException`: bei Sichtfeld außerhalb `(0, 180)` oder nicht positiver DoF |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualCamera.State blend(VirtualCamera.State target, double t)` | Interpoliert deterministisch zu einem Zielzustand: Position, Sichtfeld und DoF linear, Rotation per normalisierter Quaternion-Interpolation entlang des kürzeren Bogens. | `target`: Zielzustand<br>`t`: Gewicht `0..1` | Zwischenzustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double fovDegrees()` | – | – | – | – |
| `double focusDistance()` | – | – | – | – |
| `double aperture()` | – | – | – | – |

## `VirtualShadowMap`

```text
final class VirtualShadowMap
```

Virtual-Shadow-Map-Clipmap (`#1716`): je Stufe eine virtuelle 16k×16k-Karte aus Seiten; nur Seiten, die sichtbare Bildschirmpixel brauchen, belegen einen Platz im physischen Pool. Die Stufe wird abgerundet gewählt, der Schatten-Texel ist dadurch nie größer als der Pixel-Fußabdruck (Stufe 0 begrenzt nach unten: dort gilt `Texel = baseTexel`). Koordinaten sind Positionen in der Lichtebene relativ zum Clipmap-Zentrum (Kamera). Ein voller Pool wird gemeldet und nie durch heimliches Vergröbern kaschiert. Das Rendern der Seiten selbst ist Sache des Schatten-Passes.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VIRTUAL_SIZE` | `int` | `16384` | Virtuelle Auflösung je Stufe in Texeln. |
| `PAGE_SIZE` | `int` | `128` | Kantenlänge einer Seite in Texeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualShadowMap(double baseTexel, int levels, int poolPages)` | Erzeugt die Clipmap. | `baseTexel`: Welt-Texelgröße der feinsten Stufe<br>`levels`: Anzahl Stufen<br>`poolPages`: physische Seiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double pixelFootprint(double distance, double verticalFovRad, int screenHeight)` | Weltgröße eines Bildschirmpixels in gegebener Entfernung. | `distance`: Entfernung<br>`verticalFovRad`: vertikaler Öffnungswinkel<br>`screenHeight`: Bildschirmhöhe in Pixeln | Fußabdruck | – |
| `double texelSize(int level)` | Welt-Texelgröße einer Stufe. | `level`: Stufe | Texelgröße | – |
| `int levelFor(double footprint, double x, double y)` | Stufe für einen Fußabdruck und eine Lage; nie gröber als der Fußabdruck, außer die Lage liegt außerhalb. | `footprint`: Pixel-Fußabdruck<br>`x`: Lage X relativ zum Zentrum<br>`y`: Lage Y relativ zum Zentrum | Stufe | `IllegalStateException`: wenn keine ausreichend feine Stufe die Lage abdeckt |
| `VirtualShadowMap.Page mark(double x, double y, double footprint)` | Merkt die Seite vor, die ein sichtbarer Pixel braucht. | `x`: Lage X in der Lichtebene<br>`y`: Lage Y in der Lichtebene<br>`footprint`: Pixel-Fußabdruck | benötigte Seite | – |
| `Set<VirtualShadowMap.Page> allocate()` | Belegt die vorgemerkten Seiten im Pool und gibt nicht mehr benötigte frei. | – | Seiten, die neu belegt wurden und gerendert werden müssen | `IllegalStateException`: wenn der Pool nicht ausreicht |
| `int physicalSlot(VirtualShadowMap.Page page)` | Physischer Platz einer Seite. | `page`: Seite | Platz oder `-1` | – |
| `int residentPages()` | Anzahl belegter Seiten. | – | Anzahl | – |

## `VirtualShadowMap.Page`

```text
static final record VirtualShadowMap.Page
```

Adresse einer virtuellen Seite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `int` | Clipmap-Stufe |
| `x` | `int` | Seiten-Index X |
| `y` | `int` | Seiten-Index Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Page(int level, int x, int y)` | – | `level`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int level()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `VirtualTileMap2D`

```text
final class VirtualTileMap2D
```

Virtuelle 32K×32K-Kachelkarte (`#1512`): 256×256-Kacheln mit Mip-Stufen werden nach Bedarf in einen festen Pool geladen (LRU). Eine Indirection-Textur verweist je Kachel auf die feinste residente Stufe; die gröbste Kachel ist immer resident (Fallback während des Ladens). Den Bedarf liefert ein Feedback-Pass.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORLD_SIZE` | `int` | `32768` | Kartenkante in Texeln. |
| `TILE_SIZE` | `int` | `256` | Kachelkante in Texeln. |
| `MAX_VRAM_BYTES` | `long` | `134217728` | Obergrenze des Kachel-VRAM. |
| `LEVELS` | `int` | `8` | Mip-Stufen (0 = volle Auflösung, `LEVELS − 1` = eine Kachel). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualTileMap2D(int poolTiles)` | Erzeugt die Residenzverwaltung; die Wurzelkachel belegt Layer 0 und ist vom Aufrufer zu laden. | `poolTiles`: Kacheln im Pool | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualTileMap2D.TileId root()` | Die immer residente Kachel. | – | Wurzel | – |
| `static int level(float texelsPerPixel)` | Mip-Stufe zu einer Vergrößerung. | `texelsPerPixel`: Texel je Bildschirmpixel | Stufe | – |
| `static Set<VirtualTileMap2D.TileId> visibleTiles(float centerX, float centerY, float texelsPerPixel, int width, int height)` | Sichtbare Kacheln einer Kamera (CPU-Gegenstück des Feedback-Passes). | `centerX`: Kameramitte x in Texeln<br>`centerY`: Kameramitte y<br>`texelsPerPixel`: Zoom<br>`width`: Bildbreite<br>`height`: Bildhöhe | Kacheln | – |
| `List<VirtualTileMap2D.Upload> update(Collection<VirtualTileMap2D.TileId> requested, int maxUploads)` | Verarbeitet den Bedarf eines Bildes. | `requested`: benötigte Kacheln<br>`maxUploads`: höchstens so viele Ladeaufträge (gröbste zuerst) | auszuführende Ladeaufträge | – |
| `VirtualTileMap2D.TileId resolve(VirtualTileMap2D.TileId tile)` | Feinste residente Kachel, die eine Adresse abdeckt. | `tile`: gewünschte Kachel | residente Kachel (Vorfahre oder sie selbst) | – |
| `int residentCount()` | Anzahl residenter Kacheln. | – | Kacheln | – |
