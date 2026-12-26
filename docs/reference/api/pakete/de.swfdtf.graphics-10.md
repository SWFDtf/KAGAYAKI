# `de.swfdtf.graphics`: Ragdoll2D bis Scene3DWorld.Scene3DSnapshot

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Ragdoll2D`

```text
final class Ragdoll2D
```

2D-Ragdoll aus starren Gliedmaßen mit Drehgelenken, Winkelgrenzen, Motoren und Reißschwelle (`#1137`). Sequenzielle Impulse, stets paarweise an einem gemeinsamen Punkt, erhalten linearen Impuls und Drehimpuls. Ein Gelenk reißt, wenn sein Gesamtimpuls eines Schritts geteilt durch `dt` `breakForce` übersteigt. `activate` übernimmt ein `Skeleton2D` samt Geschwindigkeiten, `applyTo` blendet zurück. Koordinaten: Y nach unten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ragdoll2D()` | Erzeugt eine leere Ragdoll ohne Schwerkraft. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setGravity(double g)` | Setzt die Fallbeschleunigung. | `g`: nach unten positiv | – | – |
| `Ragdoll2D.Limb addLimb(double x, double y, double angle, double length, double mass)` | Fügt eine Gliedmaße hinzu. | `x`: Schwerpunkt X<br>`y`: Schwerpunkt Y<br>`angle`: Weltwinkel<br>`length`: Länge<br>`mass`: Masse (positiv) | Gliedmaße | – |
| `Ragdoll2D.Joint connect(Ragdoll2D.Limb parent, Ragdoll2D.Limb child, double px, double py)` | Verbindet zwei Gliedmaßen am Weltpunkt. | `parent`: Eltern<br>`child`: Kind<br>`px`: Ankerpunkt X<br>`py`: Ankerpunkt Y | Gelenk | – |
| `List<Ragdoll2D.Joint> joints()` | Gelenke in Erzeugungsreihenfolge. | – | unveränderliche Sicht | – |
| `Ragdoll2D.Limb limbOf(BoneNode2D bone)` | Gliedmaße eines übernommenen Knochens. | `bone`: Knochen | Gliedmaße oder `null` | – |
| `static Ragdoll2D activate(Skeleton2D previous, Skeleton2D current, double dt, double massPerLength)` | Übernimmt ein animiertes Skelett: Gliedmaßen je Knochen, Gelenke zum Elternknochen, Geschwindigkeiten aus der Änderung gegenüber der vorherigen Pose. | `previous`: Skelett der Vorpose (gleicher Aufbau, aktualisiert)<br>`current`: aktuelles Skelett (aktualisiert)<br>`dt`: Abstand der Posen in Sekunden<br>`massPerLength`: Masse je Längeneinheit | Ragdoll | – |
| `void applyTo(Skeleton2D skeleton, double blendTime)` | Schreibt Winkel und Wurzelposition in das übernommene Skelett zurück, über `blendTime` weich eingeblendet. | `skeleton`: das bei `activate` übergebene aktuelle Skelett<br>`blendTime`: Überblenddauer in Sekunden | – | – |
| `void step(double dt)` | Simuliert einen Schritt. | `dt`: Schrittweite | – | – |

## `Ragdoll2D.Joint`

```text
static final class Ragdoll2D.Joint
```

Drehgelenk zwischen Eltern- und Kindgliedmaße.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Ragdoll2D.Joint limits(double lower, double upper)` | Grenzen des Relativwinkels (Kind minus Eltern). | `lower`: Untergrenze in rad<br>`upper`: Obergrenze in rad | `this` | – |
| `Ragdoll2D.Joint motor(double speed, double maxTorque)` | Motor, der eine relative Drehrate anstrebt. | `speed`: Zielrate in rad/s<br>`maxTorque`: größtes Drehmoment | `this` | – |
| `Ragdoll2D.Joint breakForce(double force)` | Reißschwelle. | `force`: Kraft | `this` | – |
| `boolean isBroken()` | Gerissen? | – | `true` nach dem Reißen | – |
| `double relativeAngle()` | Relativwinkel Kind minus Eltern. | – | rad | – |

## `Ragdoll2D.Limb`

```text
static final class Ragdoll2D.Limb
```

Starre Gliedmaße (dünner Stab).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Schwerpunkt X. | – | X | – |
| `double y()` | Schwerpunkt Y. | – | Y | – |
| `double angle()` | Weltwinkel. | – | rad | – |
| `double vx()` | Geschwindigkeit X. | – | vx | – |
| `double vy()` | Geschwindigkeit Y. | – | vy | – |
| `double omega()` | Drehrate. | – | rad/s | – |
| `double mass()` | Masse. | – | Masse | – |
| `double inertia()` | Trägheitsmoment um den Schwerpunkt. | – | Trägheit | – |
| `void applyImpulse(double ix, double iy, double px, double py)` | Trifft die Gliedmaße mit einem Impuls an einem Weltpunkt. | `ix`: Impuls X<br>`iy`: Impuls Y<br>`px`: Angriffspunkt X<br>`py`: Angriffspunkt Y | – | – |

## `RailGrindController2D`

```text
final class RailGrindController2D
```

Rail-Grinding entlang gekrümmter 2D-Splines (`#1091`). Bildschirmkoordinaten (Y nach unten). Ein fallender Körper rastet ein, wenn seine Bahn eine Schiene von oben kreuzt. Die Projektion der Geschwindigkeit auf die Tangente bestimmt die Fahrtrichtung; der Betrag bleibt vollständig erhalten, der Fallimpuls geht also verlustfrei in Schienengeschwindigkeit über. Auf der Schiene gilt Energieerhaltung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RailGrindController2D(double x, double y, double vx, double vy, double gravity)` | Erzeugt einen Controller für einen fliegenden Körper. | `x`: Position X<br>`y`: Position Y<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`gravity`: Schwerkraft (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(List<RailGrindController2D.Rail> rails, double dt)` | Simuliert einen Schritt: im Flug mit Einrasten, sonst Grinden. | `rails`: verfügbare Schienen<br>`dt`: Schrittweite in s | – | – |
| `boolean switchRail(RailGrindController2D.Rail target, double maxDistance)` | Wechselt auf eine andere Schiene, wenn deren nächster Punkt nah genug ist. | `target`: Zielschiene<br>`maxDistance`: größter zulässiger Abstand | `true` bei Wechsel | – |
| `boolean isGrinding()` | Grindet der Körper? | – | `true` auf einer Schiene | – |
| `double x()` | Position X. | – | X | – |
| `double y()` | Position Y. | – | Y | – |
| `double vx()` | Geschwindigkeit X. | – | X-Anteil | – |
| `double vy()` | Geschwindigkeit Y. | – | Y-Anteil | – |

## `RailGrindController2D.Rail`

```text
static final class RailGrindController2D.Rail
```

Schiene als Bogenlängen-parametrisierter Streckenzug.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rail(double... points)` | Erzeugt eine Schiene aus Punkten. | `points`: Koordinaten `x0, y0, x1, y1, …` (mindestens zwei Punkte) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RailGrindController2D.Rail of(CentripetalSpline2D spline, int samplesPerSegment)` | Tastet einen Spline ab. | `spline`: Spline<br>`samplesPerSegment`: Stützstellen je Segment | Schiene | – |
| `double length()` | Gesamtlänge. | – | Bogenlänge | – |

## `RasterImageFile`

```text
final class RasterImageFile
```

Lesen und Schreiben von PNG-Dateien als `ARGB`-Pixelfeld über STB, ohne `java.awt`. Wird von den Bild-Werkzeugen `AutoPivotAnalyzer` und `ChannelPackerCli` verwendet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RasterImageFile.Raster read(Path file)` | Liest eine Bilddatei und wandelt sie in `ARGB` um. | `file`: Pfad zur Bilddatei | Bild mit vier Kanälen | `IOException`: wenn die Datei nicht gelesen werden kann |
| `static void writePng(Path file, int width, int height, int[] argb)` | Schreibt ein `ARGB`-Pixelfeld als PNG mit vier Kanälen. | `file`: Zieldatei<br>`width`: Breite in Pixeln, positiv<br>`height`: Höhe in Pixeln, positiv<br>`argb`: Pixel als `ARGB`, Länge `width * height` | – | `IOException`: wenn die Datei nicht geschrieben werden kann |

## `RasterImageFile.Raster`

```text
static final record RasterImageFile.Raster
```

Gelesenes Bild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `argb` | `int[]` | Pixel als `ARGB`, zeilenweise |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Raster(int width, int height, int[] argb)` | – | `width`<br>`height`<br>`argb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int[] argb()` | – | – | – | – |

## `ReflectionProbeBaker`

```text
final class ReflectionProbeBaker implements AutoCloseable
```

Aktualisiert eine Reflection-Probe-Cubemap inkrementell, eine Seite pro Frame (`#1678`). Gebacken wird in eine zweite Cubemap; jede Seite erhält sofort ihre Mip-Stufen, getauscht wird erst nach der sechsten Seite.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReflectionProbeBaker(int size)` | Legt beide Cubemaps samt Mip-Kette an. | `size`: Kantenlänge (Zweierpotenz) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void requestRebake()` | Fordert eine Neuberechnung an (Tag/Nacht-Sprung, geänderte Architektur). | – | – | – |
| `int tick(ReflectionProbeBaker.FaceRenderer renderer)` | Arbeitet höchstens eine Seite ab; einmal pro Frame aufrufen. | `renderer`: Szenen-Renderer | gerenderte Seite oder `-1` im Leerlauf | – |
| `int cubemap()` | Zuletzt vollständig gebackene Cubemap. | – | Textur-ID | – |
| `void close()` | – | – | – | – |

## `ReflectionProbeBaker.FaceRenderer`

```text
static interface ReflectionProbeBaker.FaceRenderer
```

Zeichnet eine Würfelfläche in das gebundene Ziel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int face, int size)` | Rendert eine Seite. | `face`: Index `0..5` in der Reihenfolge `+X, -X, +Y, -Y, +Z, -Z`<br>`size`: Kantenlänge | – | – |

## `RelightOptimizer`

```text
final class RelightOptimizer
```

Studio-Relighting-Optimierer (`#1815`): passt die Intensitäten von Studio-Lichtern per Gradientenabstieg so an ein Ziel-Moodboard an, dass der mittlere relative Helligkeitsfehler unter `TARGET_RELATIVE_ERROR` fällt. Das Beleuchtungsmodell ist Lambert mit quadratischem Abstandsabfall: Ein Oberflächenpunkt `x` mit Normale `n` erhält von einem Licht an Position `p` den Beitrag `max(0, n · l) / d²` mit `l = (p − x) / d` und `d = |p − x|`. Die Helligkeit ist die Summe dieser Beiträge, gewichtet mit den Lichtintensitäten. Die Klasse arbeitet auf vorberechneten Basiswerten (`basisFor`) und ist CPU-seitig, nicht an den Shader-Pfad angebunden. Lichtpositionen und Probe-Gewichte werden nicht optimiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_ITERATIONS` | `int` | `200` | Maximale Anzahl Gradientenschritte. |
| `TARGET_RELATIVE_ERROR` | `double` | `0.05` | Zielwert des mittleren absoluten Fehlers, bezogen auf die mittlere Zielhelligkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelightOptimizer(double[][] basis, double[] target, double[] initialIntensities, double learningRate)` | Erstellt den Optimierer. | `basis`: Basiswerte `[Oberflächenpunkt][Licht]` aus `basisFor`<br>`target`: Zielhelligkeit je Oberflächenpunkt, gleiche Länge wie `basis`<br>`initialIntensities`: Startintensitäten je Licht, gleiche Länge wie die Zeilen von `basis`<br>`learningRate`: Schrittweite, endlich und positiv; `safeLearningRate` liefert eine stabile Wahl | `IllegalArgumentException`: bei inkonsistenten Dimensionen, leerem Ziel mit Nullhelligkeit oder ungültiger Schrittweite |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[][] basisFor(double[][] points, double[][] normals, double[][] lights)` | Berechnet die Basiswerte `n · l / d²` je Oberflächenpunkt und Licht. | `points`: Oberflächenpunkte `[Punkt][x, y, z]`<br>`normals`: Normalen `[Punkt][x, y, z]`, Länge wie `points`, Vektoren nicht null<br>`lights`: Lichtpositionen `[Licht][x, y, z]` | Basiswerte `[Punkt][Licht]` | `IllegalArgumentException`: bei ungleichen Längen oder Punkten am Licht selbst |
| `static double safeLearningRate(double[][] basis)` | Stabile Schrittweite für den Gradientenabstieg. Der größte Eigenwert der Hesse-Matrix `(2 / N) · BᵀB` ist höchstens ihre Spur `(2 / N) · \|\|B\|\|²_F`; daher ist `0.5 · N / \|\|B\|\|²_F` stets unterhalb der Stabilitätsgrenze. Die Schrittweite wird nicht nach oben begrenzt, da flache Richtungen sonst zu langsam konvergieren. | `basis`: Basiswerte aus `basisFor` | positive Schrittweite | `IllegalArgumentException`: bei Basis ohne Beitrag |
| `double relativeError()` | Mittlerer absoluter Fehler geteilt durch die mittlere Zielhelligkeit für die aktuellen Intensitäten. | – | relativer Fehler | – |
| `RelightOptimizer.Result optimize()` | Führt den Gradientenabstieg aus, bis der relative Fehler das Ziel erreicht oder `MAX_ITERATIONS` erschöpft ist. | – | Ergebnis mit Intensitäten, Fehler und Iterationszahl | – |

## `RelightOptimizer.Result`

```text
static final record RelightOptimizer.Result
```

Ergebnis der Optimierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `intensities` | `double[]` | gefundene Lichtintensitäten, je Licht ein Eintrag |
| `relativeError` | `double` | mittlerer absoluter Fehler geteilt durch die mittlere Zielhelligkeit |
| `iterations` | `int` | benötigte Gradientenschritte |
| `converged` | `boolean` | true, wenn `relativeError < TARGET_RELATIVE_ERROR` erreicht wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(double[] intensities, double relativeError, int iterations, boolean converged)` | Erstellt das Ergebnis mit einer Kopie der Intensitäten. | `intensities`: gefundene Lichtintensitäten<br>`relativeError`: relativer Fehler nach der Optimierung<br>`iterations`: Anzahl der Schritte<br>`converged`: Konvergenzflag | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] intensities()` | Liefert eine Kopie der Lichtintensitäten. | – | Intensitäten je Licht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double relativeError()` | – | – | – | – |
| `int iterations()` | – | – | – | – |
| `boolean converged()` | – | – | – | – |

## `RenderCacheNode`

```text
class RenderCacheNode extends SceneNode
```

Dynamic static-UI subtree caching container (`RenderCacheNode`). Tracks structural and visual dirtiness of its static child tree so repeated frames can issue a single cached texture draw call instead of re-traversing complex card hierarchies until `invalidateCache()` or child mutation occurs.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderCacheNode(String id)` | Creates a `RenderCacheNode`. | `id`: optional identifier | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void invalidateCache()` | Marks the cached layer representation dirty so the next frame refreshes it. | – | – | – |
| `boolean isCacheDirty()` | Returns whether the cache needs re-baking before reuse. | – | `true` if dirty | – |
| `long markCacheBaked()` | Records a clean bake transition for headless verification or OpenGL FBO reuse. | – | updated cache version number | – |
| `int getCachedBakeCount()` | Returns total number of full subtree bakes performed so far. | – | bake count | – |
| `long getCacheVersion()` | Returns monotonic baked cache version counter. | – | cache version | – |
| `int getEffectiveDrawCallCount()` | Computes exact draw calls consumed for rendering this static cache node (1 when cleanly baked, child count + 1 when dirty and rebaking). | – | draw call count for telemetry | – |
| `SceneNode addChild(SceneNode child)` | – | `child` | – | – |
| `boolean removeChild(SceneNode child)` | – | `child` | – | – |
| `void clearChildren()` | – | – | – | – |
| `void disposeCacheFbo()` | Releases any backing offscreen FBO held by this node. | – | – | – |

## `RenderGraphProfiler`

```text
final class RenderGraphProfiler
```

GPU-Pass-Timeline (`#1508`): GPU-Zeit, Draw-Calls, Overdraw und VRAM je Render-Graph-Pass. `GL_TIME_ELAPSED` lässt sich nicht verschachteln. Deshalb wechseln sich Bilder ab: in geraden Bildern misst eine Query das ganze Bild, in ungeraden je eine Query die Pässe und die Lücken dazwischen (Overhead). Frame-Zeit und Pass-Summe stammen so aus unabhängigen Messungen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderGraphProfiler(RenderGraphProfiler.Queries queries)` | Erzeugt einen Profiler. | `queries`: Abfragen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderGraphProfiler.Queries openGl()` | GL-Abfragen (`GL_TIME_ELAPSED`, `GL_SAMPLES_PASSED`). | – | Abfragen | – |
| `void beginFrame()` | Beginnt ein Bild. | – | – | – |
| `void pass(String name, long pixels, long vramBytes, int drawCalls, Runnable work)` | Führt einen Pass aus und misst ihn. | `name`: Passname<br>`pixels`: Pixelzahl des Ziels<br>`vramBytes`: Zielspeicher, z. B. `FrameGraph2D.PhysicalTexture#bytes()`<br>`drawCalls`: Draw-Calls des Passes<br>`work`: GL-Arbeit | – | – |
| `void endFrame()` | Beendet das Bild und wertet ohne Warten aus, was vorliegt. | – | – | – |
| `void collect()` | Wertet fertige Bilder aus (nicht blockierend). | – | – | – |
| `RenderGraphProfiler.Timeline timeline()` | Liefert die neuesten Messwerte. | – | Timeline | – |
| `List<RenderGraphProfiler.HudRow> hudRows()` | Bereitet die Timeline als HUD-Zeilen auf (Balken hintereinander, relativ zur Bildzeit). | – | Zeilen je Pass | – |
| `void drawHud(RenderGraphProfiler.HudCanvas canvas, float x, float y, float width)` | Zeichnet die Timeline: abgedunkelte Tafel, je Pass Beschriftung (Zeit, Draws, Overdraw, VRAM) und Balken an seiner Position innerhalb der Bildzeit. | `canvas`: Zeichenfläche<br>`x`: links<br>`y`: oben<br>`width`: Breite | – | – |

## `RenderGraphProfiler.HudCanvas`

```text
static interface RenderGraphProfiler.HudCanvas
```

Zeichenfläche des HUD, z. B. `RenderPipeline2D::drawRect` plus Textausgabe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void rect(float x, float y, float width, float height, float[] rgba)` | Gefülltes Rechteck. | `x`: links<br>`y`: oben<br>`width`: Breite<br>`height`: Höhe<br>`rgba`: Farbe | – | – |
| `void text(float x, float y, String text)` | Beschriftung. | `x`: links<br>`y`: oben<br>`text`: Text | – | – |

## `RenderGraphProfiler.HudRow`

```text
static final record RenderGraphProfiler.HudRow
```

Zeile des HUD.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Beschriftung |
| `start` | `double` | Beginn des Balkens in `[0, 1]` der Bildzeit |
| `length` | `double` | Balkenlänge in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HudRow(String label, double start, double length)` | – | `label`<br>`start`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `double start()` | – | – | – | – |
| `double length()` | – | – | – | – |

## `RenderGraphProfiler.PassStats`

```text
static final record RenderGraphProfiler.PassStats
```

Messwerte eines Passes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Passname |
| `nanos` | `long` | GPU-Zeit |
| `drawCalls` | `int` | Draw-Calls |
| `overdraw` | `double` | geschriebene Samples je Pixel des Ziels |
| `vramBytes` | `long` | belegter Zielspeicher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PassStats(String name, long nanos, int drawCalls, double overdraw, long vramBytes)` | – | `name`<br>`nanos`<br>`drawCalls`<br>`overdraw`<br>`vramBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long nanos()` | – | – | – | – |
| `int drawCalls()` | – | – | – | – |
| `double overdraw()` | – | – | – | – |
| `long vramBytes()` | – | – | – | – |

## `RenderGraphProfiler.Queries`

```text
static interface RenderGraphProfiler.Queries
```

GPU-Abfragen; die GL-Variante liefert `openGl()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int beginTime()` | Startet eine Zeitmessung (nicht verschachtelbar). | – | Handle | – |
| `void endTime()` | Beendet die laufende Zeitmessung. | – | – | – |
| `void boundary()` | Pass-Grenze: in allen Bildern gleich, damit beide Messarten denselben Befehlsstrom sehen. Kachelbasierte GPUs (Apple) ordnen Zeiten ohne Flush dem falschen Intervall zu. | – | – | – |
| `int beginSamples()` | Startet eine Sample-Zählung. | – | Handle | – |
| `void endSamples()` | Beendet die laufende Sample-Zählung. | – | – | – |
| `boolean available(int handle)` | Ob das Ergebnis ohne Warten lesbar ist. | `handle`: Handle | Verfügbarkeit | – |
| `long result(int handle)` | Liest das Ergebnis und gibt das Handle frei. | `handle`: Handle | Nanosekunden bzw. Samples | – |

## `RenderGraphProfiler.Timeline`

```text
static final record RenderGraphProfiler.Timeline
```

Zuletzt vollständig ausgewertete Timeline.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `passes` | `List<RenderGraphProfiler.PassStats>` | Pässe in Ausführungsreihenfolge |
| `overheadNanos` | `long` | Zeit zwischen den Pässen |
| `frameNanos` | `long` | unabhängig gemessene Bildzeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Timeline(List<RenderGraphProfiler.PassStats> passes, long overheadNanos, long frameNanos)` | – | `passes`<br>`overheadNanos`<br>`frameNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long accountedNanos()` | Pass-Zeiten plus Overhead. | – | Nanosekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<RenderGraphProfiler.PassStats> passes()` | – | – | – | – |
| `long overheadNanos()` | – | – | – | – |
| `long frameNanos()` | – | – | – | – |

## `RenderMode`

```text
final enum RenderMode
```

Identifies the active rendering backend mode for KAGAYAKI.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MODE_2D` | Production LWJGL 3 / OpenGL 3.3 Core 2D layered and sprite rendering pipeline. |
| `MODE_3D` | Architectural perspective-camera stub reserved for future 3D stage extensions. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderMode[] values()` | – | – | – | – |
| `static RenderMode valueOf(String name)` | – | `name` | – | – |
| `static RenderMode fromString(String s)` | Parses a render mode from string representations such as `"2D"`, `"3D"`, `"MODE_2D"`, or `"MODE_3D"` (case-insensitive, surrounding whitespace ignored). | `s`: input mode string | matching `RenderMode` | `IllegalArgumentException`: if `s` is `null`, blank, or unrecognized |

## `RenderPipeline2D`

```text
final class RenderPipeline2D implements IRenderPipeline
```

Production LWJGL 3 / OpenGL 3.3 Core 2D rendering pipeline for KAGAYAKI. Renders all Z-ordered `SceneGraph` layers into an offscreen `RGBA8` `Framebuffer` sized to the logical resolution (default `1920x1080`) using orthographic projection `ortho(0, logicalW, logicalH, 0, -1000, 1000)`, premultiplied alpha blending (`GL_ONE, GL_ONE_MINUS_SRC_ALPHA`), 4x4 color matrices, and SDF anti-aliased rounded rectangles with optional borders. On `endFrame()`, the offscreen texture is blitted onto the window framebuffer with bilinear (`GL_LINEAR`) filtering and aspect-preserving letterboxing/pillarboxing over the blueprint canvas color `#0d0e15`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_LOGICAL_WIDTH` | `int` | `1920` | Default logical canvas width in pixels. |
| `DEFAULT_LOGICAL_HEIGHT` | `int` | `1080` | Default logical canvas height in pixels. |
| `CLEAR_R` | `float` | `0.050980393` | Blueprint background red channel (`#0d0e15`). |
| `CLEAR_G` | `float` | `0.05490196` | Blueprint background green channel (`#0d0e15`). |
| `CLEAR_B` | `float` | `0.08235294` | Blueprint background blue channel (`#0d0e15`). |
| `CLEAR_A` | `float` | `1.0` | Blueprint background alpha channel. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderPipeline2D()` | Creates an uninitialized `RenderPipeline2D`; call `init(int, int)` before rendering. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f computeLetterboxViewport(int windowW, int windowH, int logicalW, int logicalH)` | Computes the aspect-preserving letterbox/pillarbox destination rectangle inside a window framebuffer of size `windowW x windowH` for a logical canvas of `logicalW x logicalH`. Uses uniform scale `S = min(windowW / (float) logicalW, windowH / (float) logicalH)` and centers the scaled canvas within the window. | `windowW`: window framebuffer width in pixels<br>`windowH`: window framebuffer height in pixels<br>`logicalW`: logical canvas width in pixels (`> 0`)<br>`logicalH`: logical canvas height in pixels (`> 0`) | centered destination `Rect2f` in top-down window coordinates | `IllegalArgumentException`: if `logicalW <= 0` or `logicalH <= 0` |
| `void setPixelDensity(float density)` | Setzt die physischen Pixel je logischer Einheit (`#1828`): Die Offscreen-Puffer entstehen in `logisch * density` Pixeln, Zeichenkoordinaten bleiben logisch. Wirkt ab dem nächsten `init`. | `density`: Pixeldichte, Standard 1,0 | – | `IllegalArgumentException`: bei nicht positiver Dichte |
| `void init(int logicalWidth, int logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `void forgetContextResources()` | Verwirft nach einem Kontextverlust alle GL-Handles ohne GL-Aufrufe (`#5560`); danach legt `init(int, int)` Render-Targets, Shader und Geometrie neu an. Einstellungen bleiben erhalten. | – | – | – |
| `void beginFrame(int windowWidth, int windowHeight)` | – | `windowWidth`<br>`windowHeight` | – | – |
| `void renderSceneGraph(SceneGraph graph)` | – | `graph` | – | – |
| `void beginUiOverdraw(UiOverdrawHeatmapPass pass)` | Diagnose `#1887`: Bis `endUiOverdraw()` werden Quads nicht gezeichnet, sondern je Pixel gezählt. | `pass`: Heatmap-Pass | – | – |
| `void endUiOverdraw()` | Beendet das Zählen und legt die Heatmap über die Szene. | – | – | – |
| `void setBackdrop(RenderPipeline2D.Backdrop value)` | Setzt die Kulisse hinter allen Szenenebenen. Solange sie aktiv ist, entfallen die Hintergrundebenen (Z bis `SceneLayer#Z_BACKGROUND`). | `value`: Kulisse oder `null` | – | – |
| `void setStageViewport(Rect2f viewport, float designWidth, float designHeight)` | Zeichnet Szenenebenen unterhalb der Screens verkleinert in einen Teilbereich des Canvas (`#5592`). | `viewport`: Zielbereich in Canvas-Koordinaten oder `null` für den ganzen Canvas<br>`designWidth`: Breite, für die die Szene entworfen ist<br>`designHeight`: Höhe, für die die Szene entworfen ist | – | – |
| `void endFrame()` | – | – | – | – |
| `void drawRect(float x, float y, float width, float height, float r, float g, float b, float a)` | Draws a solid axis-aligned rectangle in logical canvas coordinates using straight RGBA channels. | `x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: rectangle width<br>`height`: rectangle height<br>`r`: red channel in `[0, 1]`<br>`g`: green channel in `[0, 1]`<br>`b`: blue channel in `[0, 1]`<br>`a`: alpha channel in `[0, 1]` | – | – |
| `void drawRect(float x, float y, float width, float height, float[] rgba)` | Draws a solid axis-aligned rectangle in logical canvas coordinates using a 4-float straight RGBA array. | `x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: rectangle width<br>`height`: rectangle height<br>`rgba`: 4-element straight RGBA array | – | – |
| `void drawRoundedRect(float x, float y, float width, float height, float cornerRadius, float r, float g, float b, float a)` | Draws a rounded rectangle with straight RGBA fill color and no border. | `x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: rectangle width<br>`height`: rectangle height<br>`cornerRadius`: corner radius in logical pixels<br>`r`: red channel in `[0, 1]`<br>`g`: green channel in `[0, 1]`<br>`b`: blue channel in `[0, 1]`<br>`a`: alpha channel in `[0, 1]` | – | – |
| `void drawRoundedRect(float x, float y, float width, float height, float cornerRadius, float[] fillRgba, float borderThickness, float[] borderRgba)` | Draws a rounded rectangle with optional border using straight RGBA fill and border colors. | `x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: rectangle width<br>`height`: rectangle height<br>`cornerRadius`: corner radius in logical pixels<br>`fillRgba`: 4-element straight RGBA fill color<br>`borderThickness`: border width in logical pixels (`0` for no border)<br>`borderRgba`: 4-element straight RGBA border color (may be `null` when thickness is 0) | – | – |
| `void drawTexturedQuad(int textureId, float x, float y, float width, float height)` | Draws a full-UV textured quad at full opacity. | `textureId`: OpenGL texture ID<br>`x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: quad width<br>`height`: quad height | – | – |
| `void drawTexturedQuad(int textureId, float x, float y, float width, float height, Rect2f uvRect, float alpha)` | Draws a textured quad with a custom UV sub-rectangle and scalar opacity. | `textureId`: OpenGL texture ID<br>`x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: quad width<br>`height`: quad height<br>`uvRect`: UV sub-rectangle (defaults to full `(0,0,1,1)` if `null`)<br>`alpha`: opacity in `[0, 1]` | – | – |
| `void drawTexturedQuad(int textureId, float x, float y, float width, float height, Rect2f uvRect, float[] tintRgba, ColorMatrix4f colorMatrix)` | Draws a textured quad with a custom UV sub-rectangle, straight RGBA tint, and 4x4 color matrix. | `textureId`: OpenGL texture ID<br>`x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: quad width<br>`height`: quad height<br>`uvRect`: UV sub-rectangle (defaults to `(0,0,1,1)` if `null`)<br>`tintRgba`: 4-element straight RGBA tint color<br>`colorMatrix`: 4x4 color matrix (defaults to identity if `null`) | – | – |
| `void drawTexturedQuad(int textureId, float x, float y, float width, float height, Rect2f uvRect, float[] tintRgba, ColorMatrix4f colorMatrix, float rotateDegrees, float originX, float originY)` | Draws a textured quad rotated around a normalized local origin `(originX, originY)`. | `textureId`: OpenGL texture ID<br>`x`: left X coordinate in logical pixels<br>`y`: top Y coordinate in logical pixels<br>`width`: quad width in logical pixels<br>`height`: quad height in logical pixels<br>`uvRect`: UV sub-rectangle (defaults to `(0,0,1,1)` if `null`)<br>`tintRgba`: 4-element straight RGBA tint color (defaults to opaque white if `null`)<br>`colorMatrix`: 4x4 color matrix (defaults to identity if `null`)<br>`rotateDegrees`: clockwise rotation angle in degrees<br>`originX`: normalized horizontal rotation origin (`0`=left, `0.5`=center, `1`=right)<br>`originY`: normalized vertical rotation origin (`0`=top, `0.5`=center, `1`=bottom) | – | – |
| `void drawTexturedQuadPivot(int textureId, float x, float y, float width, float height, Rect2f uvRect, float[] tintRgba, ColorMatrix4f colorMatrix, float rotateDegrees, float pivotX, float pivotY)` | Draws a textured quad rotated around an explicit pivot point `(pivotX, pivotY)` in logical canvas coordinates. | `textureId`: OpenGL texture ID<br>`x`: left X coordinate in logical pixels<br>`y`: top Y coordinate in logical pixels<br>`width`: quad width in logical pixels<br>`height`: quad height in logical pixels<br>`uvRect`: UV sub-rectangle (defaults to `(0,0,1,1)` if `null`)<br>`tintRgba`: 4-element straight RGBA tint color (defaults to opaque white if `null`)<br>`colorMatrix`: 4x4 color matrix (defaults to identity if `null`)<br>`rotateDegrees`: clockwise rotation angle in degrees<br>`pivotX`: pivot X coordinate in logical pixels<br>`pivotY`: pivot Y coordinate in logical pixels | – | – |
| `void drawMsdfTextQuad(int textureId, float x, float y, float width, float height, Rect2f uvRect, float[] tintRgba, float pxRange, boolean multiChannel)` | Draws an SDF or multi-channel MSDF text glyph quad using `RenderPipeline2D`'s smooth signed-distance-field anti-aliasing fragment path. | `textureId`: OpenGL atlas texture ID<br>`x`: left X coordinate in logical pixels<br>`y`: top Y coordinate in logical pixels<br>`width`: quad width in logical pixels<br>`height`: quad height in logical pixels<br>`uvRect`: UV sub-rectangle in the glyph atlas<br>`tintRgba`: 4-element straight RGBA text tint color<br>`pxRange`: distance field screen-pixel range (`> 0`)<br>`multiChannel`: `true` for 3-channel MSDF median decoding, `false` for single-channel SDF | – | – |
| `RenderMode getMode()` | – | – | – | – |
| `void setMode(RenderMode value)` | Setzt den gemeldeten Render-Modus. Auch `RenderMode#MODE_3D` zeichnet diese Pipeline: die 3D-Bühne liegt als `Backdrop` unter den 2D-Ebenen und der Oberfläche. | `value`: Modus (nicht `null`) | – | – |
| `void dispose()` | – | – | – | – |
| `void drawGradientQuad(float x, float y, float width, float height, float[] topLeft, float[] topRight, float[] bottomLeft, float[] bottomRight)` | Draws a dynamic 4-corner gradient quad directly without uploading an external gradient texture. | `x`: left X<br>`y`: top Y<br>`width`: width in logical pixels<br>`height`: height in logical pixels<br>`topLeft`: top-left straight RGBA color<br>`topRight`: top-right straight RGBA color<br>`bottomLeft`: bottom-left straight RGBA color<br>`bottomRight`: bottom-right straight RGBA color | – | – |
| `void setLetterboxController(CinematicLetterboxController controller)` | Connects a `CinematicLetterboxController` rendered cleanly above foreground effects and below modals. | `controller`: letterbox controller (nullable) | – | – |
| `CinematicLetterboxController getLetterboxController()` | Returns attached `CinematicLetterboxController`, if any. | – | attached controller or `null` | – |
| `void setColorBlindnessFilter(ColorBlindnessFilter filter)` | Attaches a live `ColorBlindnessFilter` applied directly in the final composite shader pass. | `filter`: accessibility filter (nullable) | – | – |
| `ColorBlindnessFilter getColorBlindnessFilter()` | Returns attached `ColorBlindnessFilter`, if any. | – | attached filter or `null` | – |
| `void setExtendedPostProcessConfig(RenderPipeline2D.ExtendedPostProcessConfig config)` | Configures extended post-processing effects (chromatic aberration, vignette, halftone, distortion, sRGB, HDR). | `config`: extended configuration (null resets to `ExtendedPostProcessConfig#NONE`) | – | – |
| `RenderPipeline2D.ExtendedPostProcessConfig getExtendedPostProcessConfig()` | Returns current extended post-processing configuration. | – | current `ExtendedPostProcessConfig` | – |
| `void setResourceAuditor(GlResourceAuditor auditor)` | Attaches a `GlResourceAuditor` to verify 0 leaked GPU resources upon `dispose()`. | `auditor`: resource auditor (nullable) | – | – |
| `float[] getClearColorRgba()` | Returns the configured scene clear color outside 16:9 letterboxes. | – | 4-element RGBA copy | – |
| `void setClearColor(float r, float g, float b, float a)` | Configures custom scene clear color outside the 16:9 canvas (preventing jarring black flashes). | `r`: red `[0, 1]`<br>`g`: green `[0, 1]`<br>`b`: blue `[0, 1]`<br>`a`: alpha `[0, 1]` | – | – |
| `void setMaxParallaxOffsetPx(float maxParallaxOffsetPx)` | Sets maximum mouse/camera parallax offset clamp in logical pixels. | `maxParallaxOffsetPx`: clamp magnitude in pixels (`>= 0`) | – | – |
| `void setDebugWireframeEnabled(boolean enabled)` | Enables or disables node bounding-box debug wireframe rendering in the live viewport. | `enabled`: `true` to draw outlines around scene nodes | – | – |
| `boolean isDebugWireframeEnabled()` | Returns whether debug wireframe outlines are enabled. | – | `true` if debug wireframe mode is enabled | – |
| `void setSafeAreaGuidesEnabled(boolean enabled)` | Controls whether Studio-only Broadcast/SteamDeck Safe-Area guides are overlaid. | `enabled`: `true` to enable guides | – | – |
| `boolean isSafeAreaGuidesEnabled()` | Returns whether Safe-Area guides are enabled. | – | `true` when active | – |
| `void setHdrFboPreferred(boolean hdrFboPreferred)` | Enables or disables HDR floating-point FBO preference for bloom pipelines. | `hdrFboPreferred`: `true` to prefer `GL_RGBA16F` | – | – |
| `boolean isHdrFboPreferred()` | Returns whether HDR FBO storage is preferred. | – | `true` when HDR FBO is preferred | – |
| `void advancePostEffectTime(double dt)` | Advances distortion/time-based shader uniform timer. | `dt`: frame delta in seconds | – | – |
| `int prepareZeroAllocationBatch(int quadCount)` | Populates preallocated scratch quad commands for up to `quadCount` quads without allocating per-quad instances on repeat frames and sorts by Z/texture ID. | `quadCount`: number of quads in this frame | prepared batch count | – |
| `byte[] captureSceneThumbnailRgba(SceneGraph graph, int thumbW, int thumbH)` | Captures a compact stage-only thumbnail (excluding UI screens `Z >= Z_SCREENS`) at `thumbW x thumbH`, using live FBO readback + bilinear resize when OpenGL is active or headless CPU rasterization otherwise. | `graph`: scene graph to snapshot<br>`thumbW`: thumbnail width (e.g. `320`)<br>`thumbH`: thumbnail height (e.g. `180`) | straight RGBA8 bytes (`thumbW * thumbH * 4`) | – |
| `static List<CustomShaderRegistry.ReloadResult> precompileValidateCoreShaders()` | Validates all built-in OpenGL 3.3 Core GLSL shader sources upfront so boot diagnostics can catch cross-driver syntax issues without first-effect compile stutter. | – | list of validation results across core shaders | – |
| `Matrix4f getLogicalProjection()` | Returns a defensive copy of the logical orthographic projection matrix. | – | defensive copy of the logical orthographic projection matrix | – |
| `Rect2f getCurrentRenderBounds()` | Returns the resolved logical bounds of the `SceneNode` currently executing `SceneNode#onCustomRender(RenderPipeline2D)`, or `null` outside scene-graph traversal. | – | active node render bounds, or `null` | – |
| `float getCurrentEffectiveAlpha()` | Returns the effective inherited alpha of the `SceneNode` currently executing `SceneNode#onCustomRender(RenderPipeline2D)`, or `1.0f` outside traversal. | – | effective alpha in `[0, 1]` | – |
| `ColorMatrix4f getCurrentEffectiveColorMatrix()` | Returns the effective combined `ColorMatrix4f` of the `SceneNode` currently executing `SceneNode#onCustomRender(RenderPipeline2D)`, or identity outside traversal. | – | effective color matrix | – |
| `float getCurrentRotationDegrees()` | Returns the rotation angle in degrees of the `SceneNode` currently executing `SceneNode#onCustomRender(RenderPipeline2D)`, or `0.0f` outside traversal. | – | rotation angle in degrees | – |
| `float getCurrentAnchorX()` | Returns the normalized X anchor of the `SceneNode` currently executing `SceneNode#onCustomRender(RenderPipeline2D)`, or `0.0f` outside traversal. | – | normalized horizontal anchor | – |
| `float getCurrentAnchorY()` | Returns the normalized Y anchor of the `SceneNode` currently executing `SceneNode#onCustomRender(RenderPipeline2D)`, or `0.0f` outside traversal. | – | normalized vertical anchor | – |
| `Rect2f getLastLetterboxViewport()` | Returns the most recently computed letterbox or pillarbox viewport rectangle. | – | most recently computed letterbox/pillarbox destination rectangle from `endFrame()` | – |
| `Framebuffer getOffscreenFramebuffer()` | Returns the offscreen logical-resolution framebuffer. | – | offscreen logical-resolution `Framebuffer`, or `null` if uninitialized | – |
| `int getLogicalWidth()` | Returns the configured logical canvas width in pixels. | – | configured logical canvas width in pixels | – |
| `int getLogicalHeight()` | Returns the configured logical canvas height in pixels. | – | configured logical canvas height in pixels | – |
| `boolean isInitialized()` | Returns whether GPU resources have been initialized. | – | `true` if GPU resources have been initialized | – |
| `void pushUiTransform(float scale, float shiftX, float shiftY)` | Zeichnet bis `popUiTransform()` mit `canvas = shift + local * scale` (`#1960`); Beschnitte werden mit umgerechnet. Nicht schachtelbar. | `scale`: Faktor größer 0<br>`shiftX`: Versatz in Canvas-Pixeln<br>`shiftY`: Versatz in Canvas-Pixeln | – | – |
| `void popUiTransform()` | Hebt `pushUiTransform(float, float, float)` auf. | – | – | – |
| `Rect2f pushScissor(Rect2f clipRect)` | Pushes a clip rectangle onto the hierarchical scissor stack, intersecting it with any active parent scissor bounds and logical canvas bounds. Safe to call headlessly to compute and verify clipped regions; when OpenGL resources are initialized, updates `GL_SCISSOR_TEST` and `glScissor` immediately. | `clipRect`: clip rectangle in top-down logical canvas coordinates (must not be `null`) | effective intersected clip rectangle pushed onto the stack | – |
| `Rect2f popScissor()` | Pops the active scissor rectangle and restores the enclosing parent clip rectangle (or disables `GL_SCISSOR_TEST` when the stack becomes empty). | – | the popped `Rect2f` clip rectangle | `IllegalStateException`: if the scissor stack is currently empty |
| `int getWindowWidth()` | Framebuffer-Breite des letzten Frames. | – | Pixel | – |
| `int getWindowHeight()` | Framebuffer-Höhe des letzten Frames. | – | Pixel | – |
| `Optional<Rect2f> getActiveScissor()` | Returns the currently active top scissor rectangle, if any. | – | top intersected scissor rectangle, or empty when scissor clipping is inactive | – |
| `int getScissorDepth()` | Returns the current nesting depth of the scissor stack. | – | scissor stack depth (`>= 0`) | – |
| `static Rect2f intersectScissorRects(Rect2f a, Rect2f b)` | Computes the axis-aligned intersection of two scissor rectangles, collapsing disjoint regions cleanly to a zero-area rectangle. | `a`: first rectangle (non-null)<br>`b`: second rectangle (non-null) | intersected rectangle with non-negative dimensions | – |
| `static int[] toGlScissorBox(Rect2f rect, int targetHeight)` | Converts a top-down logical scissor rectangle into OpenGL bottom-left integer `[x, y, width, height]` arguments for `glScissor`. | `rect`: top-down scissor rectangle<br>`targetHeight`: target framebuffer height in pixels | 4-element integer array `[x, y, width, height]` | – |
| `static float computeSoftShadowAlpha(float signedDistance, float radius)` | Computes smooth soft-shadow SDF attenuation in `[0, 1]` for a rounded-box signed distance. | `signedDistance`: signed distance in logical pixels (negative inside the box)<br>`radius`: softness blur radius in pixels | normalized shadow opacity weight in `[0, 1]` | – |
| `static float[] computeGaussianWeights(float sigma, int radius)` | Computes normalized symmetric 1D Gaussian filter weights summing to `1.0f` for separable horizontal/vertical blur passes. | `sigma`: standard deviation (`> 0`)<br>`radius`: one-sided tap radius (`>= 0`) | array of `2 * radius + 1` normalized weights | – |
| `static float computeBloomBrightness(float r, float g, float b, float threshold)` | Evaluates extracted Rec.709 bloom contribution weight above `threshold`. | `r`: red component in `[0, 1]`<br>`g`: green component in `[0, 1]`<br>`b`: blue component in `[0, 1]`<br>`threshold`: luminance extraction threshold in `[0, 1]` | extracted bloom brightness factor in `[0, 1]` | – |
| `void setPostProcessConfig(RenderPipeline2D.PostProcessConfig config)` | Configures the offscreen FBO ping-pong post-processing passes. | `config`: post-processing settings (`null` resets to `PostProcessConfig#NONE`) | – | – |
| `RenderPipeline2D.PostProcessConfig getPostProcessConfig()` | Returns the current offscreen FBO post-processing configuration. | – | current `PostProcessConfig` | – |
| `void setSceneBlurRadius(float blurRadius)` | Sets the global scene two-pass Gaussian blur radius in pixels (`0` disables blur). | `blurRadius`: blur radius in pixels | – | – |
| `float getSceneBlurRadius()` | Returns the configured global scene Gaussian blur radius in pixels. | – | global Gaussian blur radius in pixels | – |
| `void setBloomConfig(float threshold, float intensity)` | Configures the bloom/glow extraction threshold and additive intensity. | `threshold`: luminance threshold in `[0, 1]`<br>`intensity`: additive bloom intensity (`0` disables bloom) | – | – |
| `boolean isBloomEnabled()` | Returns whether bloom post-processing is currently enabled. | – | `true` if bloom intensity &gt; 0 | – |
| `float getLastFrameNodeBlurRadius()` | Returns the maximum per-node `Transform2D#getBlur()` observed during the most recent frame. | – | maximum active node blur radius observed in pixels | – |

## `RenderPipeline2D.Backdrop`

```text
static interface RenderPipeline2D.Backdrop
```

Fremd gezeichneter Hintergrund, etwa die 3D-Bühne.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean active()` | Ob in diesem Bild gezeichnet wird. | – | `true`, wenn die Kulisse den Hintergrund ersetzt | – |
| `void draw()` | Zeichnet in das gebundene Ziel und den gesetzten Ausschnitt und stellt den GL-Zustand wieder her. | – | – | – |

## `RenderPipeline2D.ExtendedPostProcessConfig`

```text
static final record RenderPipeline2D.ExtendedPostProcessConfig
```

Extended post-processing and color-output descriptor configuring chromatic aberration, focus vignette, water/heat distortion, manga halftone screentone, ACES HDR tone mapping, sRGB gamma curve, and 8-bit backbuffer triangular dithering.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chromaticAberration` | `float` | intensity in `[0, 1]` (`0.0f` = bit-identical output) |
| `vignetteIntensity` | `float` | vignette strength in `[0, 1]` |
| `vignetteFocusX` | `float` | normalized focal X in `[0, 1]` |
| `vignetteFocusY` | `float` | normalized focal Y in `[0, 1]` |
| `halftoneEnabled` | `boolean` | whether manga halftone raster is enabled |
| `halftoneDotSizePx` | `float` | halftone cell size in pixels |
| `distortionStrength` | `float` | lower-region water/heat distortion strength (`0` = disabled) |
| `distortionTopY` | `float` | normalized screen Y threshold where distortion begins |
| `ditheringEnabled` | `boolean` | whether 8-bit backbuffer triangular dithering is enabled |
| `srgbOutputEnabled` | `boolean` | whether linear-to-sRGB gamma conversion runs on composite output |
| `hdrToneMapEnabled` | `boolean` | whether ACES Filmic tone mapping runs on HDR highlights |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `RenderPipeline2D.ExtendedPostProcessConfig` | – | Disabled neutral configuration preserving exact bit-identical pass-through output. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExtendedPostProcessConfig(float chromaticAberration, float vignetteIntensity, float vignetteFocusX, float vignetteFocusY, boolean halftoneEnabled, float halftoneDotSizePx, float distortionStrength, float distortionTopY, boolean ditheringEnabled, boolean srgbOutputEnabled, boolean hdrToneMapEnabled)` | – | `chromaticAberration`<br>`vignetteIntensity`<br>`vignetteFocusX`<br>`vignetteFocusY`<br>`halftoneEnabled`<br>`halftoneDotSizePx`<br>`distortionStrength`<br>`distortionTopY`<br>`ditheringEnabled`<br>`srgbOutputEnabled`<br>`hdrToneMapEnabled` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float chromaticAberration()` | – | – | – | – |
| `float vignetteIntensity()` | – | – | – | – |
| `float vignetteFocusX()` | – | – | – | – |
| `float vignetteFocusY()` | – | – | – | – |
| `boolean halftoneEnabled()` | – | – | – | – |
| `float halftoneDotSizePx()` | – | – | – | – |
| `float distortionStrength()` | – | – | – | – |
| `float distortionTopY()` | – | – | – | – |
| `boolean ditheringEnabled()` | – | – | – | – |
| `boolean srgbOutputEnabled()` | – | – | – | – |
| `boolean hdrToneMapEnabled()` | – | – | – | – |

## `RenderPipeline2D.PostProcessConfig`

```text
static final record RenderPipeline2D.PostProcessConfig
```

Configuration parameters for the offscreen FBO ping-pong post-processing pipeline.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gaussianBlurRadius` | `float` | separable Gaussian blur radius in pixels (`0` disables full-scene blur) |
| `bloomThreshold` | `float` | luminance threshold above which bright pixels contribute to bloom |
| `bloomIntensity` | `float` | additive bloom glow multiplier (`0` disables bloom pass) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `RenderPipeline2D.PostProcessConfig` | – | Disabled post-processing configuration. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PostProcessConfig(float gaussianBlurRadius, float bloomThreshold, float bloomIntensity)` | Sanitizes non-finite or negative parameters cleanly. | `gaussianBlurRadius`<br>`bloomThreshold`<br>`bloomIntensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float gaussianBlurRadius()` | – | – | – | – |
| `float bloomThreshold()` | – | – | – | – |
| `float bloomIntensity()` | – | – | – | – |

## `RenderPipeline2D.ScratchQuadCommand`

```text
static final class RenderPipeline2D.ScratchQuadCommand
```

Reusable scratch batch item populated during zero-allocation frame queue sorting (10,000+ quads).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScratchQuadCommand()` | Creates an empty reusable quad command slot. | – | – |

## `RenderPipeline3D`

```text
final class RenderPipeline3D implements IRenderPipeline
```

Production OpenGL 3.3 Core hybrid 3D + 2D compositing render pipeline implementing `IRenderPipeline`. Combines perspective/orthographic 3D depth-buffered rendering (`GL_DEPTH_TEST`) with crisp full-resolution 2D UI overlay compositing in canonical order (`Sky2D -> World3D -> Billboards -> Foreground2D -> UI`). Separates 3D math and frustum/sort logic cleanly for 100% headless CI execution while safely gating OpenGL calls for macOS 3.3 Core, Linux Mesa, and Windows hardware.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COMPOSITE_PASS_ORDER` | `List<String>` | – | Canonical Z-order rendering stages uniting 2D sky, 3D world, billboards, 2D foreground, and crisp UI. |
| `GLOBAL_CAMERA_UBO_STD140_BYTES` | `int` | `176` | Minimum `std140` UBO byte size aligned to 16-byte vec4 boundaries (Projection + View + Camera + Fog). |
| `WORLD3D_VERTEX_SHADER` | `String` | `"#version 330 core layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNormal; layout(location = 2) in vec2 aUv; uniform mat4 uProjection; uniform mat4 uView; uniform mat4 uModel; out vec3 vWorldPos; out vec3 vNormal; out vec2 vUv; void main() { vec4 worldPos = uModel * vec4(aPos, 1.0); vWorldPos = worldPos.xyz; vNormal = mat3(transpose(inverse(uModel))) * aNormal; vUv = aUv; gl_Position = uProjection * uView * worldPos; } "` | macOS/Cross-platform OpenGL 3.3 Core PBR/Toon Vertex Shader source. |
| `WORLD3D_FRAGMENT_SHADER` | `String` | `"#version 330 core in vec3 vWorldPos; in vec3 vNormal; in vec2 vUv; uniform vec4 uAlbedoColor; uniform float uMetallic; uniform float uRoughness; uniform float uEmissive; uniform int uToonBands; uniform int uDebugMode; uniform float uExposure; uniform float uGamma; uniform float uAlphaCutoff; out vec4 fragColor; void main() { vec3 n = normalize(vNormal); if (uDebugMode == 2) { fragColor = vec4(n * 0.5 + 0.5, 1.0); return; } if (uAlbedoColor.a < uAlphaCutoff) { discard; } vec3 lDir = normalize(vec3(0.4, 0.85, 0.5)); float ndl = max(dot(n, lDir), 0.0); if (uToonBands >= 2) { float b = float(uToonBands); ndl = 0.2 + 0.8 * (floor(ndl * b) / max(1.0, b - 1.0)); } vec3 lit = uAlbedoColor.rgb * (0.25 + 0.75 * ndl + uEmissive); lit = 1.0 - exp(-lit * uExposure); lit = pow(max(lit, vec3(0.0)), vec3(1.0 / max(uGamma, 0.1))); fragColor = vec4(lit, uAlbedoColor.a); } "` | OpenGL 3.3 Core fragment shader with Toon/PBR, directional + point lights, fog, and gamma. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderPipeline3D()` | Creates a `RenderPipeline3D` with default logger. | – | – |
| `RenderPipeline3D(EngineLogger logger)` | Creates a `RenderPipeline3D` reporting diagnostics via `logger`. | `logger`: engine logger (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init(int logicalWidth, int logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `void beginFrame(int windowWidth, int windowHeight)` | – | `windowWidth`<br>`windowHeight` | – | – |
| `void renderSceneGraph(SceneGraph graph)` | – | `graph` | – | – |
| `void setDebugMarkersEnabled(boolean enabled)` | Enables or disables RenderDoc `GL_KHR_debug` marker emission (`#0339`). | `enabled`: `true` to emit GL debug group markers when supported | – | – |
| `boolean isDebugMarkersEnabled()` | Returns whether RenderDoc debug marker emission is requested. | – | `true` if enabled | – |
| `List<String> getLastRecordedDebugGroups()` | Returns the RenderDoc pass group names recorded during the latest `renderSceneGraph`. | – | immutable list of recorded pass names (`World3D`, `Billboards`, `PostFX`, `UI`) | – |
| `void endFrame()` | – | – | – | – |
| `RenderMode getMode()` | – | – | – | – |
| `void dispose()` | – | – | – | – |
| `static boolean verifyStd140UboAlignment()` | Verifies strict `std140` alignment rules for global Camera+Fog UBO layout (16-byte vec4/mat4 boundaries). | – | `true` if `GLOBAL_CAMERA_UBO_STD140_BYTES` is 16-byte aligned and valid | – |
| `static List<CustomShaderRegistry.ReloadResult> validateCore3DShaders()` | Validates core 3D GLSL 3.30 Core shaders cleanly against cross-platform OpenGL 3.3 Core rules. | – | list of validation results | – |
| `int[] computeInternalRenderSize(int displayW, int displayH)` | Computes internal scaled 3D render target dimensions while UI stays at full 100% display resolution. | `displayW`: full display width<br>`displayH`: full display height | 2-element array `[scaledW, scaledH]` | – |
| `Camera3D getCamera()` | Returns camera controller. | – | `Camera3D` | – |
| `Scene3DWorld getWorld()` | Returns 3D world graph. | – | `Scene3DWorld` | – |
| `void setFallbackTo2dBackdrop(boolean fallback)` | Enables fallback to 2D backdrops when 3D hardware acceleration is disabled. | `fallback`: true for 2D | – | – |
| `boolean isFallbackTo2dBackdrop()` | Returns whether 2D backdrop fallback is active. | – | fallback flag | – |
| `void setMsaaSamples(int samples)` | Sets MSAA sample count (`1`, `2`, or `4`). | `samples`: MSAA samples | – | – |
| `int getMsaaSamples()` | Returns configured MSAA sample count. | – | MSAA samples | – |
| `void setShadowQuality(RenderPipeline3D.ShadowQuality quality)` | Configures shadow quality preset rebuilding shadow FBO sizing. | `quality`: shadow preset | – | – |
| `RenderPipeline3D.ShadowQuality getShadowQuality()` | Returns shadow quality preset. | – | `ShadowQuality` | – |
| `void setDepthPrepassEnabled(boolean enabled)` | Toggles Z-prepass to cut interior fragment overdraw. | `enabled`: true for Z-prepass | – | – |
| `boolean isDepthPrepassEnabled()` | Returns whether depth prepass is enabled. | – | true if enabled | – |
| `void setDebugViewMode(RenderPipeline3D.DebugViewMode mode)` | Selects Studio debug view mode (`SHADED/WIREFRAME/NORMALS/OVERDRAW`). | `mode`: view mode | – | – |
| `RenderPipeline3D.DebugViewMode getDebugViewMode()` | Returns active debug view mode. | – | `DebugViewMode` | – |
| `void setRenderResolutionScale(float scale)` | Sets internal 3D resolution scale clamped to `[0.5f, 1.5f]`. | `scale`: scale factor | – | – |
| `float getRenderResolutionScale()` | Returns internal 3D resolution scale factor. | – | resolution scale | – |
| `void setExposureAndGamma(float exposure, float gamma)` | Sets exposure &amp; gamma calibration (`1.0f` = neutral standard). | `exposure`: exposure multiplier<br>`gamma`: gamma curve exponent | – | – |
| `float getExposure()` | Returns configured exposure. | – | exposure | – |
| `float getGamma()` | Returns configured gamma. | – | gamma | – |
| `int getLastSubmittedDrawCalls()` | Returns draw calls submitted in last frame. | – | draw calls | – |
| `int getLastCulledMeshCount()` | Returns frustum-culled mesh count in last frame. | – | culled mesh count | – |
| `boolean isInitialized()` | Returns whether initialized. | – | initialized flag | – |
| `boolean isKhrDebugEnabled()` | Returns whether GL\_KHR\_debug callback attached safely. | – | KHR debug flag | – |
| `Matrix4f computeMvp(float aspect, Matrix4f model)` | Helper computing a clean MVP matrix for unit testing. | `aspect`: viewport aspect<br>`model`: node model matrix | combined MVP matrix | – |

## `RenderPipeline3D.DebugViewMode`

```text
static final enum RenderPipeline3D.DebugViewMode
```

Authoring debug visualization mode for 3D scenes in Window B.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHADED` | Standard lit PBR / Toon rendering. |
| `WIREFRAME` | Geometric wireframe mesh edges. |
| `NORMALS` | RGB surface normal diagnostic visualization. |
| `OVERDRAW` | Transparent/depth overdraw heatmap visualization. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderPipeline3D.DebugViewMode[] values()` | – | – | – | – |
| `static RenderPipeline3D.DebugViewMode valueOf(String name)` | – | `name` | – | – |

## `RenderPipeline3D.ShadowQuality`

```text
static final enum RenderPipeline3D.ShadowQuality
```

Shadow map resolution presets (`LOW=512`, `MEDIUM=1024`, `HIGH=2048`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOW` | 512x512 depth shadow map. |
| `MEDIUM` | 1024x1024 PCF soft shadow map. |
| `HIGH` | 2048x2048 crisp high-resolution PCF shadow map. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderPipeline3D.ShadowQuality[] values()` | – | – | – | – |
| `static RenderPipeline3D.ShadowQuality valueOf(String name)` | – | `name` | – | – |
| `int getResolution()` | Returns shadow FBO resolution in pixels. | – | resolution | – |

## `RenderPipeline3DStub`

```text
final class RenderPipeline3DStub implements IRenderPipeline
```

Architectural 3D stage rendering pipeline stub implementing `IRenderPipeline`. Prepares perspective projection (`FOV = 75°`, `Z_NEAR = 100`, `Z_FAR = 100000`) and camera view matrices positioned at `Z_camera = (logicalWidth / 2) / tan(fov / 2)` so future 3D stage extensions plug directly into the existing pipeline contract without breaking runtime startup or tests. Emits controlled warnings via `EngineLogger` when initialized and on first scene-graph render without throwing or crashing.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FOV_DEGREES` | `float` | `75.0` | Blueprint default perspective vertical field of view in degrees. |
| `Z_NEAR` | `float` | `100.0` | Blueprint near clipping plane distance. |
| `Z_FAR` | `float` | `100000.0` | Blueprint far clipping plane distance. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderPipeline3DStub()` | Creates a `RenderPipeline3DStub` with an internal default `EngineLogger` and safe OpenGL capability auto-detection. | – | – |
| `RenderPipeline3DStub(EngineLogger logger)` | Creates a `RenderPipeline3DStub` logging to `logger` with safe OpenGL capability auto-detection. | `logger`: structured logger (must not be `null`) | – |
| `RenderPipeline3DStub(EngineLogger logger, boolean glEnabled)` | Creates a `RenderPipeline3DStub` with explicit control over whether OpenGL framebuffer clearing is attempted when an OpenGL context is active. | `logger`: structured logger (must not be `null`)<br>`glEnabled`: `true` to clear the active OpenGL framebuffer during `beginFrame` when `GLCapabilities` are present, `false` for purely headless mode | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeCameraDistanceZ(int logicalWidth, float fovDegrees)` | Computes the canonical Z camera distance at which a plane of width `logicalWidth` subtends the horizontal span for `fovDegrees`: `(logicalWidth / 2.0f) / tan(toRadians(fovDegrees) / 2.0f)`. | `logicalWidth`: logical stage width in pixels (`> 0`)<br>`fovDegrees`: field of view angle in degrees in `(0, 180)` | camera Z distance | `IllegalArgumentException`: if arguments are out of valid bounds |
| `void init(int logicalWidth, int logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `void beginFrame(int windowWidth, int windowHeight)` | – | `windowWidth`<br>`windowHeight` | – | – |
| `void renderSceneGraph(SceneGraph graph)` | – | `graph` | – | – |
| `void endFrame()` | – | – | – | – |
| `RenderMode getMode()` | – | – | – | – |
| `void dispose()` | – | – | – | – |
| `Matrix4f getProjectionMatrix()` | Returns a defensive copy of the computed 3D perspective projection matrix. | – | perspective projection `Matrix4f` | – |
| `Matrix4f getViewMatrix()` | Returns a defensive copy of the computed 3D stage camera view matrix. | – | camera view `Matrix4f` | – |
| `float getCameraDistanceZ()` | Returns the computed camera Z distance. | – | computed camera Z distance for the configured logical width and FOV | – |
| `float getFovDegrees()` | Returns the perspective field of view in degrees. | – | perspective field of view in degrees | – |
| `int getLogicalWidth()` | Returns the configured logical stage width. | – | configured logical stage width | – |
| `int getLogicalHeight()` | Returns the configured logical stage height. | – | configured logical stage height | – |
| `boolean isInitialized()` | Returns whether this 3D stub pipeline is initialized. | – | `true` after `init(int, int)` until `dispose()` | – |
| `boolean isWarningLogged()` | Returns whether the controlled stub warning has been logged. | – | `true` once the controlled stub warning has been logged | – |

## `RenderTargetPool`

```text
final class RenderTargetPool implements AutoCloseable
```

Transient-FBO-Memory-Aliasing-Allocator (`#1446`): teilt Render-Targets für Pässe mit nicht überlappender Lebensdauer denselben Speicher zu und gibt Targets, die `releaseAfterIdleFrames()` Frames lang unbenutzt blieben, vollständig frei. Ablauf je Frame: `beginFrame()`, mehrfach `acquire(Desc, int, int)` (oder `acquire(FrameGraph2D.Compiled, Collection)` für einen kompilierten Render-Graphen), `endFrame()`. Zwei Anforderungen teilen sich dasselbe Backing, wenn Größe und Format übereinstimmen und die geschlossenen Pass-Intervalle `[firstUse, lastUse]` disjunkt sind. Backings leben über Frames hinweg (kein Allokations-Churn); ein Backing, das in `releaseAfterIdleFrames` aufeinanderfolgenden Frames von keiner Anforderung belegt wurde, wird im `endFrame` des letzten dieser Frames zerstört. Speicher kann nur unter identischer Textur-Beschreibung geteilt werden (GL-Texturformate sind unveränderlich). Nicht thread-sicher; gedacht für den Render-Thread. Der Speicher liegt hinter einem `Backend`: die Headless-Variante zählt nur Handles, `GlBackend` legt echte Texturen und FBOs an.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_RELEASE_AFTER_IDLE_FRAMES` | `int` | `3` | Standardanzahl inaktiver Frames bis zur Freigabe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderTargetPool(RenderTargetPool.Backend backend)` | Erzeugt einen Pool mit `{@value #DEFAULT_RELEASE_AFTER_IDLE_FRAMES}` Frames Schonfrist. | `backend`: Speicher-Backend | – |
| `RenderTargetPool(RenderTargetPool.Backend backend, int releaseAfterIdleFrames)` | Erzeugt einen Pool. | `backend`: Speicher-Backend<br>`releaseAfterIdleFrames`: inaktive Frames bis zur Freigabe (`>= 1`) | `IllegalArgumentException`: bei `releaseAfterIdleFrames < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int releaseAfterIdleFrames()` | Liefert die Schonfrist. | – | inaktive Frames bis zur Freigabe | – |
| `void beginFrame()` | Beginnt einen Frame. | – | – | `IllegalStateException`: wenn der vorige Frame nicht beendet wurde |
| `RenderTargetPool.Target acquire(RenderTargetPool.Desc desc, int firstUse, int lastUse)` | Teilt ein Target für die Lebensdauer `[firstUse, lastUse]` zu; ein bestehendes Backing mit gleicher Beschreibung und freiem Intervall wird wiederverwendet (Aliasing bzw. Frame-übergreifende Wiederverwendung). | `desc`: Beschreibung<br>`firstUse`: erster Pass-Index der Nutzung<br>`lastUse`: letzter Pass-Index der Nutzung (`>= firstUse`) | zugeteiltes Target | `IllegalStateException`: außerhalb eines Frames<br>`IllegalArgumentException`: bei ungültigem Intervall |
| `Map<FrameGraph2D.ResourceHandle, RenderTargetPool.Target> acquire(FrameGraph2D.Compiled plan, Collection<FrameGraph2D.ResourceHandle> handles)` | Teilt für transiente Ressourcen eines kompilierten Render-Graphen zu (Beschreibung aus der physischen Textur, Lebensdauer aus `FrameGraph2D.Compiled#lifetime`). Ungenutzte und importierte Ressourcen (`physicalIndex < 0`) werden übersprungen. | `plan`: kompilierter Graph<br>`handles`: zuzuteilende virtuelle Ressourcen | Target je zugeteilter Ressource | – |
| `int endFrame()` | Beendet den Frame: Backings ohne Nutzung zählen einen inaktiven Frame mehr, ab `releaseAfterIdleFrames()` werden sie freigegeben. | – | Anzahl der in diesem Aufruf freigegebenen Backings | `IllegalStateException`: wenn kein Frame läuft |
| `long allocatedBytes()` | Liefert den derzeit gehaltenen Speicher aller Backings. | – | Bytes | – |
| `long peakBytes()` | Liefert den höchsten je gehaltenen Speicher (VRAM-Spitze). | – | Bytes | – |
| `long frameRequestedBytes()` | Liefert die Summe der im laufenden/letzten Frame angeforderten Targets ohne Aliasing. | – | Bytes | – |
| `int liveBackingCount()` | Liefert die Zahl lebender Backings. | – | Anzahl | – |
| `long createdCount()` | Liefert die Zahl insgesamt angelegter Backings. | – | Anzahl | – |
| `long releasedCount()` | Liefert die Zahl insgesamt freigegebener Backings (inkl. `close()`). | – | Anzahl | – |
| `int idleFrames(int backingId)` | Liefert, wie viele inaktive Frames ein lebendes Backing bereits zählt. | `backingId`: Kennung aus `Target#backingId()` | inaktive Frames oder `-1`, wenn das Backing nicht (mehr) lebt | – |
| `void restoreAfterContextLoss()` | Legt nach einem Kontextverlust alle lebenden Backings mit ihrer Beschreibung neu an (`#5560`), ohne die verlorenen Handles freizugeben. Zuvor ausgegebene `Target`-Werte sind ungültig. | – | – | `IllegalStateException`: während eines Frames |
| `List<Object> liveHandles()` | Liefert die Handles aller lebenden Backings. | – | Backend-Handles in Anlagereihenfolge | – |
| `void close()` | Gibt alle Backings sofort frei. | – | – | – |

## `RenderTargetPool.Backend`

```text
static interface RenderTargetPool.Backend
```

Speicher-Backend des Pools.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object create(RenderTargetPool.Desc desc)` | Legt ein Target an. | `desc`: Beschreibung | Backend-Handle (z. B. GL-Texturname) | – |
| `void destroy(Object handle)` | Gibt ein Target vollständig frei. | `handle`: Handle aus `create(Desc)` | – | – |

## `RenderTargetPool.Desc`

```text
static final record RenderTargetPool.Desc
```

Beschreibung eines Targets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln (`> 0`) |
| `height` | `int` | Höhe in Pixeln (`> 0`) |
| `format` | `GpuTextureFormat` | Textur-/Attachment-Format |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Desc(int width, int height, GpuTextureFormat format)` | Validiert die Beschreibung. | `width`: Breite<br>`height`: Höhe<br>`format`: Format | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long bytes()` | Liefert den Speicherbedarf. | – | Bytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `GpuTextureFormat format()` | – | – | – | – |

## `RenderTargetPool.GlBackend`

```text
static final class RenderTargetPool.GlBackend implements RenderTargetPool.Backend
```

Backend mit echten OpenGL-Texturen und je einem Framebuffer-Objekt (verlangt aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlBackend()` | Erzeugt ein Backend; ein aktueller GL-Kontext wird erst bei der Benutzung verlangt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object create(RenderTargetPool.Desc desc)` | – | `desc` | – | – |
| `void destroy(Object handle)` | – | `handle` | – | – |

## `RenderTargetPool.GlBackend.GlTarget`

```text
static final record RenderTargetPool.GlBackend.GlTarget
```

GL-Handle eines Targets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `texture` | `int` | Texturname |
| `fbo` | `int` | Framebuffer-Objekt mit der Textur als Attachment |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlTarget(int texture, int fbo)` | – | `texture`<br>`fbo` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int texture()` | – | – | – | – |
| `int fbo()` | – | – | – | – |

## `RenderTargetPool.Target`

```text
static final record RenderTargetPool.Target
```

Zugeteiltes Target eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `backingId` | `int` | Kennung des Backings (gleiche Kennung = aliasierter Speicher) |
| `desc` | `RenderTargetPool.Desc` | Beschreibung |
| `handle` | `Object` | Backend-Handle |
| `firstUse` | `int` | erster Pass der Lebensdauer |
| `lastUse` | `int` | letzter Pass der Lebensdauer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Target(int backingId, RenderTargetPool.Desc desc, Object handle, int firstUse, int lastUse)` | – | `backingId`<br>`desc`<br>`handle`<br>`firstUse`<br>`lastUse` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int backingId()` | – | – | – | – |
| `RenderTargetPool.Desc desc()` | – | – | – | – |
| `Object handle()` | – | – | – | – |
| `int firstUse()` | – | – | – | – |
| `int lastUse()` | – | – | – | – |

## `RetroLcdPass`

```text
final class RetroLcdPass
```

GameBoy- und E-Ink-Monochrom-Display-Emulator (#1568), CPU-Referenz. Jedes Pixel folgt einem Ziel-Luminanzwert mit einer konfigurierbaren Reaktion pro Frame. Dadurch entsteht das typische LCD-Nachleuchten und die Verzögerung bewegter Sprites. Der Zustand wird pro Pixel gehalten und auf vier Stufen einer Handheld-Palette quantisiert. Ein Subpixel-Gitter dunkelt jede dritte Spalte und Zeile ab.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PALETTE` | `int[]` | – | Vier Graustufen von dunkel nach hell, ARGB (DMG-Grün). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RetroLcdPass(int width, int height, float response)` | Erzeugt den Emulator. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`response`: Reaktion pro Frame im Bereich (0, 1\]; kleine Werte ergeben starkes Nachleuchten | `IllegalArgumentException`: bei ungültigen Maßen oder Reaktion |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] process(int[] argb)` | Verarbeitet einen Frame und liefert das Display-Bild. | `argb`: Eingabepixel als ARGB, Länge `width * height` | Ausgabepixel als ARGB aus `PALETTE` | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `ReversedZDepth`

```text
final class ReversedZDepth
```

Reversed-Z-Tiefenpuffer mit `GL_CLIP_CONTROL(GL_LOWER_LEFT, GL_ZERO_TO_ONE)` und `GL_DEPTH_COMPONENT32F` (`#1625`). Die Projektion bildet `near → 1.0` und `far → 0.0` (bzw. `∞ → 0.0`) ab; Tiefentest `GL_GREATER`, Clear-Wert `0.0`. Weil die Fließkommadichte nahe `0` am größten ist, kompensiert sie die `1/z`-Verteilung der Projektion und liefert nahezu konstante relative Präzision über die gesamte Sichtweite. GL-Zustand wird über die SPI `DepthStateBackend` gesetzt (`LwjglBackend` für einen echten Kontext mit OpenGL 4.5 oder `ARB_clip_control`, `RecordingBackend` headless). `DepthBuffer` ist eine CPU-Referenz der GPU-Tiefenpipeline (Float-Vertex-Transformation, Perspektivdivision, lineare Screen-Space-Interpolation von `z_ndc`, Float- bzw. 24-Bit-Fixkomma-Speicherung), mit der sich Z-Fighting headless zählen lässt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GL_LOWER_LEFT` | `int` | `36001` | `GL_LOWER_LEFT`. |
| `GL_ZERO_TO_ONE` | `int` | `37727` | `GL_ZERO_TO_ONE`. |
| `GL_NEGATIVE_ONE_TO_ONE` | `int` | `37726` | `GL_NEGATIVE_ONE_TO_ONE`. |
| `GL_GREATER` | `int` | `516` | `GL_GREATER`. |
| `GL_LESS` | `int` | `513` | `GL_LESS`. |
| `CLEAR_DEPTH` | `float` | `0.0` | Clear-Tiefe für Reversed-Z. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(ReversedZDepth.DepthStateBackend backend)` | Setzt den vollständigen Reversed-Z-Zustand. | `backend`: Ziel | – | – |
| `static GpuTextureFormat depthFormat()` | Liefert das Internal-Format des Tiefenpuffers. | – | `GpuTextureFormat#DEPTH32F` | – |
| `static float[] infiniteProjection(double fovYDegrees, double aspect, double near)` | Reversed-Z-Projektion mit unendlich ferner Far-Plane (`z_ndc = near / d`), Spaltenhauptordnung. | `fovYDegrees`: vertikales Sichtfeld<br>`aspect`: Seitenverhältnis<br>`near`: Near-Plane | Matrix (16 Floats) | – |
| `static float[] finiteProjection(double fovYDegrees, double aspect, double near, double far)` | Reversed-Z-Projektion mit endlicher Far-Plane (Zero-to-One: `near → 1`, `far → 0`). | `fovYDegrees`: vertikales Sichtfeld<br>`aspect`: Seitenverhältnis<br>`near`: Near-Plane<br>`far`: Far-Plane | Matrix (16 Floats, Spaltenhauptordnung) | – |
| `static float[] conventionalProjection(double fovYDegrees, double aspect, double near, double far)` | Klassische OpenGL-Projektion (`[-1, 1]`, `near → -1`) als Vergleich. | `fovYDegrees`: vertikales Sichtfeld<br>`aspect`: Seitenverhältnis<br>`near`: Near-Plane<br>`far`: Far-Plane | Matrix (16 Floats, Spaltenhauptordnung) | – |
| `static float[] multiply(float[] a, float[] b)` | Multipliziert zwei Spaltenhauptordnungs-Matrizen in `float` (`a · b`). | `a`: linke Matrix<br>`b`: rechte Matrix | Produkt | – |

## `ReversedZDepth.DepthBuffer`

```text
static final class ReversedZDepth.DepthBuffer
```

CPU-Referenz eines Tiefenpuffers mit GPU-naher Präzision: Vertex-Transformation in `float`, Viewport-Abbildung, Pixelzentren bei `+0,5`, lineare Interpolation von `z_window` in `float`, Speicherung als `float` bzw. 24-Bit-UNORM.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DepthBuffer(int width, int height, ReversedZDepth.DepthMode mode)` | Erzeugt einen geleerten Tiefenpuffer. | `width`: Breite<br>`height`: Höhe<br>`mode`: Tiefenmodus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void clear()` | Leert Tiefe (`0.0` bei Reversed-Z, sonst `1.0`) und Objekt-IDs (`0`). | – | – | – |
| `void drawTriangle(float[] viewProj, float[] a, float[] b, float[] c, int id)` | Rasterisiert ein Dreieck (Weltkoordinaten) mit Tiefentest und schreibt bei Erfolg die Objekt-ID. | `viewProj`: View-Projektionsmatrix (Spaltenhauptordnung)<br>`a`: Ecke A `{x, y, z}`<br>`b`: Ecke B<br>`c`: Ecke C<br>`id`: Objekt-ID (&gt; 0) | – | – |
| `int id(int x, int y)` | Liefert die Objekt-ID eines Pixels. | `x`: Spalte<br>`y`: Zeile | ID oder `0` | – |
| `float depth(int x, int y)` | Liefert den gespeicherten Tiefenwert eines Pixels. | `x`: Spalte<br>`y`: Zeile | Tiefe | – |
| `int width()` | Liefert die Breite. | – | Pixel | – |
| `int height()` | Liefert die Höhe. | – | Pixel | – |

## `ReversedZDepth.DepthMode`

```text
static final enum ReversedZDepth.DepthMode
```

Speicherung und Vergleich des Tiefenpuffers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REVERSED_FLOAT32` | Reversed-Z, `GL_ZERO_TO_ONE`, `DEPTH_COMPONENT32F`, `GL_GREATER`. |
| `CONVENTIONAL_FLOAT32` | Klassisch, `GL_NEGATIVE_ONE_TO_ONE`, `DEPTH_COMPONENT32F`, `GL_LESS`. |
| `CONVENTIONAL_UNORM24` | Klassisch, `GL_NEGATIVE_ONE_TO_ONE`, 24-Bit-Fixkomma, `GL_LESS`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReversedZDepth.DepthMode[] values()` | – | – | – | – |
| `static ReversedZDepth.DepthMode valueOf(String name)` | – | `name` | – | – |

## `ReversedZDepth.DepthStateBackend`

```text
static interface ReversedZDepth.DepthStateBackend
```

SPI für den GL-Tiefenzustand.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void clipControl(int origin, int depthMode)` | Setzt die Clip-Konvention (`glClipControl`). | `origin`: `GL_LOWER_LEFT`<br>`depthMode`: `GL_ZERO_TO_ONE` | – | – |
| `void depthFunc(int func)` | Setzt die Tiefenvergleichsfunktion (`glDepthFunc`). | `func`: z. B. `GL_GREATER` | – | – |
| `void clearDepth(double depth)` | Setzt den Clear-Wert (`glClearDepth`). | `depth`: Clear-Tiefe | – | – |

## `ReversedZDepth.LwjglBackend`

```text
static final class ReversedZDepth.LwjglBackend implements ReversedZDepth.DepthStateBackend
```

LWJGL-Backend für den aktuellen GL-Kontext (OpenGL 4.5 oder `ARB_clip_control`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LwjglBackend()` | Erzeugt das Backend; ein GL-Kontext muss beim Aufruf der Methoden aktuell sein. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSupported()` | Prüft, ob der aktuelle Kontext `glClipControl` unterstützt. | – | `true` bei OpenGL 4.5 oder `ARB_clip_control` | – |
| `void clipControl(int origin, int depthMode)` | – | `origin`<br>`depthMode` | – | – |
| `void depthFunc(int func)` | – | `func` | – | – |
| `void clearDepth(double depth)` | – | `depth` | – | – |

## `ReversedZDepth.RecordingBackend`

```text
static final class ReversedZDepth.RecordingBackend implements ReversedZDepth.DepthStateBackend
```

Headless-Backend, das alle Aufrufe protokolliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RecordingBackend()` | Erzeugt ein leeres Protokoll. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void clipControl(int origin, int depthMode)` | – | `origin`<br>`depthMode` | – | – |
| `void depthFunc(int func)` | – | `func` | – | – |
| `void clearDepth(double depth)` | – | `depth` | – | – |
| `List<String> calls()` | Liefert die protokollierten Aufrufe. | – | unveränderliche Liste | – |

## `RibbonTrail3D`

```text
final class RibbonTrail3D
```

3D-Ribbon-Trail entlang einer Punkt-Historie mit Catmull-Rom-Unterteilung, kamera- oder fest orientiert, mit UV-Scrolling und Taper-Kurve (`#1725`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RibbonTrail3D(int capacity, double maxBendDegrees)` | Erzeugt ein leeres Band. | `capacity`: maximale Zahl gespeicherter Punkte (mindestens 2)<br>`maxBendDegrees`: maximaler Knick zwischen zwei Bandsegmenten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(Vec3 point)` | Hängt den neuesten Punkt an; doppelte Punkte werden verworfen. | `point`: Punkt | – | – |
| `int size()` | `{@return Anzahl gespeicherter Punkte}` | – | – | – |
| `List<RibbonTrail3D.Section> buildCameraFacing(Vec3 camera, double width, DoubleUnaryOperator taper, double uvScale, double uvOffset)` | Baut ein kameraorientiertes Band. | `camera`: Kameraposition<br>`width`: volle Breite<br>`taper`: Breitenfaktor über den Fortschritt 0..1<br>`uvScale`: u je Längeneinheit<br>`uvOffset`: Scroll-Versatz | Querschnitte, leer bei weniger als 2 Punkten | – |
| `List<RibbonTrail3D.Section> buildFixedNormal(Vec3 normal, double width, DoubleUnaryOperator taper, double uvScale, double uvOffset)` | Baut ein Band mit fester Normale (z. B. Schwungebene). | `normal`: Bandnormale<br>`width`: volle Breite<br>`taper`: Breitenfaktor über den Fortschritt 0..1<br>`uvScale`: u je Längeneinheit<br>`uvOffset`: Scroll-Versatz | Querschnitte, leer bei weniger als 2 Punkten | – |

## `RibbonTrail3D.Section`

```text
static final record RibbonTrail3D.Section
```

Ein Querschnitt des Bandes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `Vec3` | linke Kante |
| `right` | `Vec3` | rechte Kante |
| `u` | `double` | Textur-u (Bogenlänge minus Scroll); v ist links 0, rechts 1 |
| `progress` | `double` | Lage im Band, 0 ältester, 1 neuester Punkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Section(Vec3 left, Vec3 right, double u, double progress)` | – | `left`<br>`right`<br>`u`<br>`progress` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 left()` | – | – | – | – |
| `Vec3 right()` | – | – | – | – |
| `double u()` | – | – | – | – |
| `double progress()` | – | – | – | – |

## `RippleRingField`

```text
final class RippleRingField
```

Interferenz-Ringe auf Wasser-Normalmaps bei Tropfeneinschlag (Kapitel 4, `#1783`). Jeder Ring wächst mit konstanter Geschwindigkeit, sein Radius ist also linear in der Zeit. Seine Normal-Stärke fällt quadratisch auf null: `(1 - age / lifetime)^2`, und genau am Ende der Lebensdauer ist sie null. Normalen entstehen aus der Summe der Höhengradienten, nicht aus der Summe der Normalen. Die Distanz wird auf einer gekachelten Fläche mit Periode `tilePeriod` umlaufend berechnet, sodass ein Ring über die Textur-Naht ohne Schnitt weiterläuft. Dies ist das CPU-Referenzmodell. Die GPU-Anbindung an Pfützen-Normalmaps ist nicht Teil dieser Klasse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RippleRingField(double speed, double lifetime, double ringWidth, double amplitude, double tilePeriod)` | Erzeugt ein Ringfeld. | `speed`: Ausbreitungsgeschwindigkeit in Einheiten pro Sekunde, positiv<br>`lifetime`: Lebensdauer in Sekunden, positiv<br>`ringWidth`: Breite des Ringwulsts, positiv<br>`amplitude`: Höhenamplitude des Wulsts<br>`tilePeriod`: Kachelperiode in beiden Achsen, positiv | `IllegalArgumentException`: wenn ein Parameter nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double radius(RippleRingField.Ring ring, double time)` | Radius des Rings zur Zeit `time`. | `ring`: Ring<br>`time`: Zeit in Sekunden | Radius, null vor dem Einschlag | – |
| `double normalStrength(RippleRingField.Ring ring, double time)` | Normal-Stärke des Rings. Sie fällt quadratisch und ist genau am Ende der Lebensdauer null. | `ring`: Ring<br>`time`: Zeit in Sekunden | Stärke zwischen 0 und 1 | – |
| `List<RippleRingField.Ring> pruned(List<RippleRingField.Ring> rings, double time)` | Entfernt Ringe, deren Lebensdauer abgelaufen ist. | `rings`: Ringe<br>`time`: Zeit in Sekunden | neue Liste der noch lebenden Ringe | – |
| `double[] gradient(double x, double y, double time, List<RippleRingField.Ring> rings)` | Summe der Höhengradienten aller Ringe an einem Punkt. | `x`: Punkt in Kachelkoordinaten<br>`y`: Punkt in Kachelkoordinaten<br>`time`: Zeit in Sekunden<br>`rings`: lebende Ringe | Gradient `{dh/dx, dh/dy}` | – |
| `double height(double x, double y, double time, List<RippleRingField.Ring> rings)` | Höhe aller Ringe an einem Punkt. | `x`: Punkt in Kachelkoordinaten<br>`y`: Punkt in Kachelkoordinaten<br>`time`: Zeit in Sekunden<br>`rings`: lebende Ringe | Höhe | – |

## `RippleRingField.Ring`

```text
static final record RippleRingField.Ring
```

Ring mit Ursprung und Einschlagzeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Ursprung in Kachelkoordinaten |
| `y` | `double` | Ursprung in Kachelkoordinaten |
| `spawnTime` | `double` | Einschlagzeit in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ring(double x, double y, double spawnTime)` | – | `x`<br>`y`<br>`spawnTime` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double spawnTime()` | – | – | – | – |

## `RoofOcclusionMap`

```text
final class RoofOcclusionMap
```

Top-Down-Dachhöhenkarte für 2.5D-Regen- und Schneeschutz (Kapitel 4, `#1794`). Jede Zelle speichert die Welt-Y-Höhe des Dachs. Die Abfrage ist NEAREST: Sie nimmt die Zelle, in der der Punkt liegt, ohne Interpolation. Lineares Sampling würde an Dachkanten Höhen erfinden. Zellen ohne Dach enthalten `-Infinity`, sodass Partikel daneben sichtbar bleiben. Partikel mit `y < roofY` liegen unter dem Dach und werden verworfen. Die Karte ist das CPU-Modell des Shader-Tests. Eine GPU-Textur mit NEAREST-Filter wird nicht erzeugt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoofOcclusionMap(int width, int height, double originX, double originZ, double cellSize)` | Erzeugt eine leere Karte ohne Dächer. | `width`: Zellen in X, positiv<br>`height`: Zellen in Z, positiv<br>`originX`: Weltkoordinate der linken Kante der Zelle (0, 0)<br>`originZ`: Weltkoordinate der oberen Kante der Zelle (0, 0)<br>`cellSize`: Kantenlänge einer Zelle in Metern, positiv | `IllegalArgumentException`: wenn Größe oder Zellkante nicht positiv sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setRoof(int cx, int cz, float yRoof)` | Setzt die Dachhöhe einer Zelle. | `cx`: Zellindex in X<br>`cz`: Zellindex in Z<br>`yRoof`: Welt-Y der Dachfläche | – | `IndexOutOfBoundsException`: wenn die Zelle außerhalb der Karte liegt |
| `float roofYAt(double x, double z)` | Dachhöhe am Weltpunkt (NEAREST, ohne Interpolation). | `x`: Weltkoordinate X<br>`z`: Weltkoordinate Z | Dach-Y, oder `-Infinity` wenn kein Dach vorhanden ist | – |
| `boolean discardParticle(double x, double y, double z)` | Ob ein Partikel unter dem Dach liegt und im Shader verworfen wird. | `x`: Weltkoordinate X<br>`y`: Welt-Y des Partikels<br>`z`: Weltkoordinate Z | `true`, wenn `y < roofY` | – |
| `boolean covered(double x, double y, double z)` | Ob ein Punkt unter einem Dach liegt, also verdeckt ist. | `x`: Weltkoordinate X<br>`y`: Welt-Y<br>`z`: Weltkoordinate Z | `true`, wenn ein Dach über dem Punkt liegt | – |

## `RootMotion2D`

```text
final class RootMotion2D
```

Root-Motion aus den Kurven eines dedizierten 2D-Root-Knochens (`#1145`) und Anwendung über einen Kollisions-Slider gegen `SolidWorld2D`. Ergänzt den 3D-`RootMotionExtractor`. Kurven sind stückweise linear; Zeiten dürfen die Clipdauer überschreiten (Schleife).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RootMotion2D(double[]... keys)` | Erstellt die Kurve. | `keys`: je Schlüssel `{t, x, y, rotation}`, t streng steigend ab 0 | `IllegalArgumentException`: bei ungültigen Schlüsseln |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double duration()` | Clipdauer. | – | Sekunden | – |
| `RootMotion2D.Delta extract(double from, double to)` | Bewegung zwischen zwei Zeiten. | `from`: Startzeit<br>`to`: Endzeit (≥ `from`) | Delta | – |
| `static RootMotion2D.Body slide(SolidWorld2D world, RootMotion2D.Body body, double dx, double dy)` | Verschiebt einen Körper und gleitet an Wänden: beide Achsen getrennt, in Teilschritten unter einem Pixel, der Restweg bis zum Kontakt per Bisektion. | `world`: Hindernisse<br>`body`: Körper<br>`dx`: Wunschweg X<br>`dy`: Wunschweg Y | neuer Körper | – |

## `RootMotion2D.Body`

```text
static final record RootMotion2D.Body
```

Körper als achsenparalleles Rechteck.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | linke Kante |
| `y` | `double` | obere Kante |
| `width` | `double` | Breite |
| `height` | `double` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Body(double x, double y, double width, double height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `RootMotion2D.Delta`

```text
static final record RootMotion2D.Delta
```

Bewegungsanteil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `dx` | `double` | Verschiebung X (relativ zur Blickrichtung 0 des Clips) |
| `dy` | `double` | Verschiebung Y |
| `rotation` | `double` | Drehung in rad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(double dx, double dy, double rotation)` | – | `dx`<br>`dy`<br>`rotation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double dx()` | – | – | – | – |
| `double dy()` | – | – | – | – |
| `double rotation()` | – | – | – | – |

## `RootMotionExtractor`

```text
final class RootMotionExtractor
```

Root-Motion-Extraktion und -Anwendung (`#4831`). Aus dem Root-Bone eines Clips werden Translation und Yaw (Twist um `+Y`) zwischen zwei Zeitpunkten gewonnen. Die Verschiebung ist relativ zur Blickrichtung des Charakters zu Beginn des Intervalls; `apply` dreht sie in den Weltraum und übergibt sie an einen `Target` (Character-Controller, Physik …). Mit `strip` wird derselbe Anteil aus der Pose entfernt, damit er nicht doppelt wirkt. Schleifen werden an den Clipgrenzen geteilt, Zeiten laufen daher unbeschränkt weiter. Der Root-Bone muss ein Wurzel-Bone sein (Elternraum = Modellraum). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RootMotionExtractor(SkeletonAsset skeleton, PoseSource clip, int rootBone, boolean vertical)` | Erzeugt einen Extraktor. | `skeleton`: Skelett des Clips<br>`clip`: Clip mit Root-Bewegung<br>`rootBone`: Index eines Wurzel-Bones<br>`vertical`: `true`, um auch die Y-Bewegung zu extrahieren | `IllegalArgumentException`: wenn Clip oder Bone nicht passen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RootMotionExtractor.Delta extract(double fromTime, double toTime)` | Extrahiert die Bewegung zwischen zwei Abspielzeiten. | `fromTime`: Startzeit in Sekunden (≥ 0, darf die Clipdauer überschreiten)<br>`toTime`: Endzeit in Sekunden (≥ `fromTime`) | Bewegung relativ zur Blickrichtung bei `fromTime` | `IllegalArgumentException`: bei negativem Intervall |
| `static void apply(RootMotionExtractor.Delta delta, double characterYaw, RootMotionExtractor.Target target)` | Dreht eine Bewegung in den Weltraum und übergibt sie dem Empfänger. | `delta`: Bewegung aus `extract`<br>`characterYaw`: aktuelle Blickrichtung des Charakters in rad<br>`target`: Empfänger | – | – |
| `void strip(PoseBuffer pose, int index)` | Entfernt den extrahierten Anteil aus einer abgetasteten Pose: Root X/Z (und Y bei `vertical`) sowie der Yaw werden auf den Stand des Clipanfangs zurückgesetzt, Neigung und Rollen bleiben erhalten. | `pose`: Pose-Puffer<br>`index`: Pose-Index | – | – |

## `RootMotionExtractor.Delta`

```text
static final record RootMotionExtractor.Delta
```

Root-Bewegung eines Intervalls.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `dx` | `double` | Verschiebung X in Metern |
| `dy` | `double` | Verschiebung Y in Metern (`0`, wenn vertikale Bewegung in der Pose bleibt) |
| `dz` | `double` | Verschiebung Z in Metern |
| `dyaw` | `double` | Drehung um `+Y` in rad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(double dx, double dy, double dz, double dyaw)` | – | `dx`<br>`dy`<br>`dz`<br>`dyaw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double dx()` | – | – | – | – |
| `double dy()` | – | – | – | – |
| `double dz()` | – | – | – | – |
| `double dyaw()` | – | – | – | – |

## `RootMotionExtractor.Target`

```text
static interface RootMotionExtractor.Target
```

Empfänger der Bewegung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void applyRootMotion(double dx, double dy, double dz, double dyaw)` | Bewegt den Charakter. | `dx`: Weltverschiebung X<br>`dy`: Weltverschiebung Y<br>`dz`: Weltverschiebung Z<br>`dyaw`: Drehung um `+Y` in rad | – | – |

## `RoundedScissorStack`

```text
final class RoundedScissorStack
```

Verschachtelter Scissor- und Rounded-Clip-Stack (`#1832`) für `overflow: hidden`-Container mit `border-radius`. Jeder `Clip` ist ein ganzzahliges Rechteck in Framebuffer-Pixeln (Ursprung unten links, wie bei `glScissor`) mit optionalem Eckenradius. Die Tiefe ist unbegrenzt. Die Maskierung besteht aus zwei Teilen: Das Hardware-Scissor ist der Schnitt aller Rechtecke (`scissor()`), die Rundungen prüft der Fragment-Shader (`FRAGMENT_GLSL`) für jeden gerundeten Eintrag per Signed-Distance-Funktion der Rounded-Box am Pixelzentrum. Die Daten dafür liefert `shaderData()` als Zeile einer `RGBA32F`-Textur (zwei Texel je Eintrag), deshalb ist die Anzahl nur durch die Texturbreite begrenzt. Gerundete Einträge, die eine innere Maske ohnehin vollständig umschließt (inneres Rechteck liegt um den Radius eingerückt im äußeren), entfallen aus den Shader-Daten; Einträge ohne Rundung deckt allein das Scissor ab.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLOATS_PER_CLIP` | `int` | `8` | Anzahl der `float`-Werte je Eintrag in `shaderData()` (zwei RGBA-Texel). |
| `FRAGMENT_GLSL` | `String` | `"float roundedClipMask(sampler2D data, int count) { for (int i = 0; i < count; i++) { vec4 rect = texelFetch(data, ivec2(2 * i, 0), 0); float r = texelFetch(data, ivec2(2 * i + 1, 0), 0).x; vec2 center = (rect.xy + rect.zw) * 0.5; vec2 q = abs(gl_FragCoord.xy - center) - ((rect.zw - rect.xy) * 0.5 - r); float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r; if (sdf > 0.0) { return 0.0; } } return 1.0; } "` | GLSL-Funktion (330 core): `float roundedClipMask(sampler2D data, int count)` liefert `1.0` für Fragmente innerhalb aller gerundeten Clips, sonst `0.0`. `data` ist die Textur aus `shaderData()` (Breite `2 · count`, Höhe 1, `RGBA32F`, nearest), ausgewertet am Pixelzentrum `gl_FragCoord.xy`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoundedScissorStack()` | Erzeugt einen leeren Stack. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void push(RoundedScissorStack.Clip clip)` | Legt einen Container-Clip auf den Stack. | `clip`: Clip | – | – |
| `RoundedScissorStack.Clip pop()` | Entfernt den obersten Clip. | – | der entfernte Clip | `IllegalStateException`: wenn der Stack leer ist |
| `int depth()` | Liefert die Tiefe des Stacks. | – | Anzahl der Einträge | – |
| `int[] scissor()` | Berechnet das Hardware-Scissor (Schnitt aller Rechtecke). | – | `{x, y, w, h}`; bei leerem Schnitt `w = h = 0`; bei leerem Stack `null` | – |
| `boolean containsPixel(int pixelX, int pixelY)` | Prüft, ob ein Pixel (am Pixelzentrum) innerhalb aller Clips liegt – die Referenz für den Shader. | `pixelX`: Spalte<br>`pixelY`: Zeile | `true`, wenn das Pixel gezeichnet wird | – |
| `List<RoundedScissorStack.Clip> shaderClips()` | Liefert die Einträge, die der Shader noch prüfen muss (gerundet und nicht von einer inneren Maske umschlossen). | – | Einträge von außen nach innen | – |
| `float[] shaderData()` | Packt `shaderClips()` für die Shader-Textur: je Eintrag `x0, y0, x1, y1` und `radius, 0, 0, 0`. | – | Floats (`{@value #FLOATS_PER_CLIP}` je Eintrag) | – |

## `RoundedScissorStack.Clip`

```text
static final record RoundedScissorStack.Clip
```

Ein Clip-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante in Pixeln |
| `y` | `int` | untere Kante in Pixeln |
| `w` | `int` | Breite in Pixeln |
| `h` | `int` | Höhe in Pixeln |
| `radius` | `float` | Eckenradius in Pixeln (wird auf `min(w, h) / 2` begrenzt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clip(int x, int y, int w, int h, float radius)` | Prüft den Eintrag. | `x`<br>`y`<br>`w`<br>`h`<br>`radius` | `IllegalArgumentException`: bei negativer Größe oder negativem Radius |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float effectiveRadius()` | Liefert den wirksamen Radius. | – | Radius begrenzt auf die halbe kürzere Kante | – |
| `boolean contains(double px, double py)` | Prüft, ob ein Punkt in der gerundeten Fläche liegt. | `px`: X in Pixelkoordinaten<br>`py`: Y in Pixelkoordinaten | `true`, wenn innerhalb (Rand eingeschlossen) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `Rt2dLightPipeline`

```text
final class Rt2dLightPipeline
```

Auswahl des 2D-Lichtpfads (`#1602`). Ist Vulkan mit `VK_KHR_ray_query` verfügbar, wird der Raytracing-Pfad gewählt. Auf allen anderen Systemen fällt die Auswahl auf den Radiance-Cascades-Pfad (`RadianceCascadesGI`) zurück. Die Klasse prüft nur die Fähigkeiten. Einen Raytracing-Shader oder eine Vulkan-Anbindung enthält sie nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rt2dLightPipeline(Rt2dLightPipeline.Capabilities capabilities)` | Erstellt die Pipeline und wählt den Lichtpfad anhand der Fähigkeiten. | `capabilities`: erkannte Fähigkeiten, darf nicht null sein | `NullPointerException`: bei null |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Rt2dLightPipeline.LightPath activePath()` | Liefert den gewählten Lichtpfad. | – | aktiver Pfad | – |
| `static Rt2dLightPipeline.LightPath select(Rt2dLightPipeline.Capabilities capabilities)` | Wählt den Lichtpfad. Raytracing nur mit Vulkan und Ray-Query-Extension, sonst Radiance Cascades. | `capabilities`: erkannte Fähigkeiten, darf nicht null sein | gewählter Pfad | `NullPointerException`: bei null |

## `Rt2dLightPipeline.Capabilities`

```text
static final record Rt2dLightPipeline.Capabilities
```

Fähigkeiten des laufenden Systems.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vulkan` | `boolean` | true, wenn ein Vulkan-Gerät verfügbar ist |
| `rayQueryExtension` | `boolean` | true, wenn `VK_KHR_ray_query` unterstützt wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Capabilities(boolean vulkan, boolean rayQueryExtension)` | – | `vulkan`<br>`rayQueryExtension` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean vulkan()` | – | – | – | – |
| `boolean rayQueryExtension()` | – | – | – | – |

## `Rt2dLightPipeline.LightPath`

```text
static final enum Rt2dLightPipeline.LightPath
```

Gewählter Lichtpfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RAY_QUERY` | Hardware-Raytracing per `VK_KHR_ray_query`. |
| `RADIANCE_CASCADES` | Fallback auf den Radiance-Cascades-Pfad. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rt2dLightPipeline.LightPath[] values()` | – | – | – | – |
| `static Rt2dLightPipeline.LightPath valueOf(String name)` | – | `name` | – | – |

## `SamplerCache`

```text
final class SamplerCache implements AutoCloseable
```

Bindless-Sampler-Deduplizierung (`#4647`): Sampler-Beschreibungen werden normalisiert und gehasht; gleiche Beschreibungen teilen sich ein Sampler-Objekt. Die Zahl lebender Objekte ist durch `min(``MAX_SAMPLERS``, maxSamplerAllocationCount)` begrenzt; ist das Limit erreicht, wird der ähnlichste vorhandene Sampler wiederverwendet statt einen neuen anzulegen. Der Cache ist threadsicher. Die Indizes sind stabil und eignen sich direkt als Index in den Sampler-Array des `BindlessDescriptorHeap`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SAMPLERS` | `int` | `4000` | Harte Obergrenze lebender Sampler (Vulkan garantiert mindestens 4000 für `maxSamplerAllocationCount`). |
| `MAX_ANISOTROPY` | `float` | `16.0` | Größte unterstützte Anisotropie. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SamplerCache(SamplerCache.Backend backend, int maxSamplerAllocationCount)` | Erzeugt den Cache. | `backend`: Sampler-Backend<br>`maxSamplerAllocationCount`: Gerätelimit `maxSamplerAllocationCount`; wirksames Limit ist `min(4000, Wert)` | `IllegalArgumentException`: wenn das Gerätelimit kleiner als 1 ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int acquire(SamplerCache.Description description)` | Liefert den Index des Samplers für die Beschreibung und legt ihn bei Bedarf an. Ist das Limit erreicht, wird der ähnlichste vorhandene Sampler zurückgegeben. | `description`: gewünschte Beschreibung | stabiler Sampler-Index (0 ≤ Index &lt; `uniqueCount()`) | – |
| `long handle(int index)` | Liefert das Backend-Handle eines Samplers. | `index`: Index aus `acquire` | Objekt-Handle | – |
| `SamplerCache.Description description(int index)` | Liefert die normalisierte Beschreibung eines Samplers. | `index`: Index aus `acquire` | Beschreibung | – |
| `int uniqueCount()` | Liefert die Zahl eindeutiger (lebender) Sampler-Objekte. | – | Anzahl | – |
| `int limit()` | Liefert das wirksame Limit lebender Sampler. | – | `min(4000, maxSamplerAllocationCount)` | – |
| `long requestCount()` | Liefert die Zahl aller `acquire`-Aufrufe. | – | Anzahl der Anfragen | – |
| `long fallbackCount()` | Liefert, wie oft wegen des Limits ein ähnlicher statt eines exakten Samplers geliefert wurde. | – | Anzahl der Rückfälle | – |
| `void close()` | Zerstört alle Sampler-Objekte. | – | – | – |

## `SamplerCache.AddressMode`

```text
static final enum SamplerCache.AddressMode
```

Adressmodus je Achse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REPEAT` | Wiederholen. |
| `MIRRORED_REPEAT` | Gespiegelt wiederholen. |
| `CLAMP_TO_EDGE` | Randpixel klemmen. |
| `CLAMP_TO_BORDER` | Randfarbe verwenden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SamplerCache.AddressMode[] values()` | – | – | – | – |
| `static SamplerCache.AddressMode valueOf(String name)` | – | `name` | – | – |

## `SamplerCache.Backend`

```text
static interface SamplerCache.Backend
```

Backend, das echte Sampler-Objekte erzeugt (z. B. `vkCreateSampler` oder `glGenSamplers`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long create(SamplerCache.Description description)` | Erzeugt ein Sampler-Objekt. | `description`: normalisierte Beschreibung | Handle des Objekts | – |
| `void destroy(long handle)` | Zerstört ein Sampler-Objekt. | `handle`: Handle aus `create` | – | – |

## `SamplerCache.CompareOp`

```text
static final enum SamplerCache.CompareOp
```

Vergleichsoperation für Shadow-Sampler.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Vergleich (normaler Sampler). |
| `NEVER` | Nie. |
| `LESS` | Kleiner. |
| `EQUAL` | Gleich. |
| `LESS_OR_EQUAL` | Kleiner oder gleich. |
| `GREATER` | Größer. |
| `NOT_EQUAL` | Ungleich. |
| `GREATER_OR_EQUAL` | Größer oder gleich. |
| `ALWAYS` | Immer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SamplerCache.CompareOp[] values()` | – | – | – | – |
| `static SamplerCache.CompareOp valueOf(String name)` | – | `name` | – | – |

## `SamplerCache.Description`

```text
static final record SamplerCache.Description
```

Sampler-Beschreibung (Filter, Adressmodus, Anisotropie, Compare-Op).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minFilter` | `SamplerCache.Filter` | Minification-Filter |
| `magFilter` | `SamplerCache.Filter` | Magnification-Filter |
| `mipmapMode` | `SamplerCache.MipmapMode` | Mipmap-Modus |
| `addressU` | `SamplerCache.AddressMode` | Adressmodus U |
| `addressV` | `SamplerCache.AddressMode` | Adressmodus V |
| `addressW` | `SamplerCache.AddressMode` | Adressmodus W |
| `maxAnisotropy` | `float` | angeforderte Anisotropie (wird beim Normalisieren auf eine Zweierpotenz in \[1, 16\] gesetzt) |
| `compareOp` | `SamplerCache.CompareOp` | Vergleichsoperation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Description(SamplerCache.Filter minFilter, SamplerCache.Filter magFilter, SamplerCache.MipmapMode mipmapMode, SamplerCache.AddressMode addressU, SamplerCache.AddressMode addressV, SamplerCache.AddressMode addressW, float maxAnisotropy, SamplerCache.CompareOp compareOp)` | Prüft Pflichtfelder. | `minFilter`<br>`magFilter`<br>`mipmapMode`<br>`addressU`<br>`addressV`<br>`addressW`<br>`maxAnisotropy`<br>`compareOp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SamplerCache.Description normalized()` | Normalisiert die Beschreibung: Anisotropie wird auf die nächstkleinere Zweierpotenz in \[1, 16\] gesetzt, und ohne lineare Minification ist sie wirkungslos (1). | – | kanonische Beschreibung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SamplerCache.Filter minFilter()` | – | – | – | – |
| `SamplerCache.Filter magFilter()` | – | – | – | – |
| `SamplerCache.MipmapMode mipmapMode()` | – | – | – | – |
| `SamplerCache.AddressMode addressU()` | – | – | – | – |
| `SamplerCache.AddressMode addressV()` | – | – | – | – |
| `SamplerCache.AddressMode addressW()` | – | – | – | – |
| `float maxAnisotropy()` | – | – | – | – |
| `SamplerCache.CompareOp compareOp()` | – | – | – | – |

## `SamplerCache.Filter`

```text
static final enum SamplerCache.Filter
```

Filtermodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEAREST` | Nächster Nachbar. |
| `LINEAR` | Lineare Interpolation. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SamplerCache.Filter[] values()` | – | – | – | – |
| `static SamplerCache.Filter valueOf(String name)` | – | `name` | – | – |

## `SamplerCache.MipmapMode`

```text
static final enum SamplerCache.MipmapMode
```

Mipmap-Modus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEAREST` | Nächste Mip-Stufe. |
| `LINEAR` | Trilineare Mischung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SamplerCache.MipmapMode[] values()` | – | – | – | – |
| `static SamplerCache.MipmapMode valueOf(String name)` | – | `name` | – | – |

## `ScaleFxPass`

```text
final class ScaleFxPass
```

Hybrid-Pixel-Art-Scaler (`#1541`): Eckenerkennung in der 3×3-Nachbarschaft, danach scharfes Jinc2-Resampling. Pass 1 vervierfacht das Bild. Die Ecke eines Pixels `E` (hier oben links, Nachbarn `B` oben, `D` links) wird schräg abgeschnitten, wenn `B` und `D` gleich sind, sich von `E` unterscheiden und mindestens ein seitlicher Diagonalnachbar (`C` oben rechts, `G` unten links) wie `E` ist. Letzteres trifft auf Treppenstufen zu, nicht auf echte 90°-Ecken; dort bleibt die Ecke erhalten. Pass 2 tastet mit einem Jinc2-Kern ab und klemmt auf die vier nächsten Werte (kein Überschwingen).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EDGE_FACTOR` | `int` | `4` | Vergrößerung des Zwischenbilds. |
| `EDGE_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; out vec4 fragColor; vec3 at(ivec2 p) { return texelFetch(uSource, clamp(p, ivec2(0), textureSize(uSource, 0) - 1), 0).rgb; } bool like(vec3 a, vec3 b) { vec3 d = abs(a - b); return max(d.r, max(d.g, d.b)) < 0.1; } void main() { ivec2 o = ivec2(gl_FragCoord.xy); ivec2 p = o / 4; vec2 f = (vec2(o - p * 4) + 0.5) / 4.0; ivec2 s = ivec2(f.x < 0.5 ? -1 : 1, f.y < 0.5 ? -1 : 1); vec3 e = at(p); vec3 b = at(p + ivec2(0, s.y)); vec3 d = at(p + ivec2(s.x, 0)); vec3 color = e; float corner = min(f.x, 1.0 - f.x) + min(f.y, 1.0 - f.y); if (corner < 0.5 && like(b, d) && !like(b, e) && (like(at(p + ivec2(-s.x, s.y)), e) \|\| like(at(p + ivec2(s.x, -s.y)), e))) { color = b; } fragColor = vec4(color, 1.0); } "` | Pass 1: Eckenerkennung. |
| `RESAMPLE_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform vec2 uOutSize; out vec4 fragColor; const float PI = 3.14159265359; vec3 at(ivec2 p) { return texelFetch(uSource, clamp(p, ivec2(0), textureSize(uSource, 0) - 1), 0).rgb; } float jinc2(float x) { if (x >= 2.0) { return 0.0; } float wa = 0.44 * PI; float wb = 0.82 * PI; return x < 1.0e-5 ? wa * wb : sin(x * wa) * sin(x * wb) / (x * x); } void main() { vec2 pos = gl_FragCoord.xy * vec2(textureSize(uSource, 0)) / uOutSize - 0.5; ivec2 base = ivec2(floor(pos)); vec3 sum = vec3(0.0); float total = 0.0; for (int j = -1; j <= 2; ++j) { for (int i = -1; i <= 2; ++i) { float w = jinc2(length(vec2(base + ivec2(i, j)) - pos)); sum += w * at(base + ivec2(i, j)); total += w; } } vec3 a = at(base); vec3 b = at(base + ivec2(1, 0)); vec3 c = at(base + ivec2(0, 1)); vec3 d = at(base + ivec2(1, 1)); fragColor = vec4(clamp(sum / total, min(min(a, b), min(c, d)), max(max(a, b), max(c, d))), 1.0); } "` | Pass 2: Jinc2-Resampling mit Anti-Ringing. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] edges(float[] rgb, int width, int height)` | CPU-Referenz von Pass 1. | `rgb`: Quelle, `3·w·h`<br>`width`: Breite<br>`height`: Höhe | Zwischenbild mit `EDGE_FACTOR`-facher Kantenlänge | – |
| `static float[] apply(float[] rgb, int width, int height, int ow, int oh)` | CPU-Referenz beider Pässe. | `rgb`: Quelle<br>`width`: Quellbreite<br>`height`: Quellhöhe<br>`ow`: Zielbreite<br>`oh`: Zielhöhe | Ausgabe, `3·ow·oh` | – |

## `ScaleFxPass.GlPass`

```text
static final class ScaleFxPass.GlPass implements AutoCloseable
```

GPU-Ausführung mit internem Zwischenziel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt die Programme an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int w, int h, int targetFbo, int ow, int oh)` | Skaliert die Quelltextur. | `sourceTexture`: Quelle<br>`w`: Quellbreite<br>`h`: Quellhöhe<br>`targetFbo`: Ziel<br>`ow`: Zielbreite<br>`oh`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `Scene3DAnimationAndPhysicsServices`

```text
final class Scene3DAnimationAndPhysicsServices
```

Bundled Wave P3-3 3D skeletal skinning, 3D particle projection, camera-audio listener sync, GPU vertex wind animation, and rigid-body prop drop physics (`#0276`, `#0281`, `#0283`, `#0299`, `#0328`).

## `Scene3DAnimationAndPhysicsServices.Camera3DAudioListenerBridge`

```text
static final class Scene3DAnimationAndPhysicsServices.Camera3DAudioListenerBridge
```

Bridges an active `Camera3D` position and look vector automatically to the OpenAL listener inside `AudioEngine` (`#0283`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera3DAudioListenerBridge(Camera3D camera, AudioEngine audioEngine)` | Binds `camera` orientation sync to `audioEngine`. | `camera`: active 3D camera<br>`audioEngine`: active audio engine | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sync()` | Pushes current `Camera3D` world position and forward vector into `AudioEngine`. | – | – | – |

## `Scene3DAnimationAndPhysicsServices.ParticleSystem3D`

```text
static final class Scene3DAnimationAndPhysicsServices.ParticleSystem3D
```

Depth-tested 3D billboard particle system (snowflakes, fireflies) with true perspective camera-distance scaling and back-to-front sorting (`#0281`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleSystem3D()` | Creates an empty `ParticleSystem3D`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void spawnPresetBurst(Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Preset3D preset, Vector3f origin, int count)` | Spawns a deterministic cloud of `count` 3D particles centered around `origin`. | `preset`: 3D particle preset<br>`origin`: volume center<br>`count`: number of particles to spawn | – | – |
| `Scene3DAnimationAndPhysicsServices.ParticleSystem3D addParticle(Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Particle3D particle)` | Adds a specific 3D particle manually. | `particle`: particle instance | `this` for fluent chaining | – |
| `void update(double dt)` | Advances active particles by `dt` seconds and prunes expired particles. | `dt`: elapsed simulation step in seconds | – | – |
| `List<Scene3DAnimationAndPhysicsServices.ParticleSystem3D.ProjectedBillboard3D> projectBillboards(Camera3D camera, int viewportW, int viewportH)` | Projects active 3D particles into camera-scaled screen billboards sorted back-to-front. | `camera`: active 3D camera<br>`viewportW`: viewport width in pixels<br>`viewportH`: viewport height in pixels | back-to-front sorted immutable list of `ProjectedBillboard3D` | – |
| `int getParticleCount()` | Returns active particle count. | – | active particle count | – |

## `Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Particle3D`

```text
static final class Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Particle3D
```

Mutable 3D particle state.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Particle3D(Vector3f position, Vector3f velocity, float worldRadius, float alpha, double lifetimeSec)` | Creates a 3D particle instance. | `position`: initial world position<br>`velocity`: velocity in world units/sec<br>`worldRadius`: billboard radius in world units<br>`alpha`: opacity in `[0, 1]`<br>`lifetimeSec`: lifetime in seconds | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vector3f getPosition()` | Returns current world position copy. | – | world position | – |

## `Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Preset3D`

```text
static final enum Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Preset3D
```

Built-in 3D atmospheric particle presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOWFLAKES` | Falling 3D winter snowflakes drifting in depth layers. |
| `FIREFLIES` | Warm glowing forest fireflies drifting slowly in 3D volume. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Preset3D[] values()` | – | – | – | – |
| `static Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Preset3D valueOf(String name)` | – | `name` | – | – |

## `Scene3DAnimationAndPhysicsServices.ParticleSystem3D.ProjectedBillboard3D`

```text
static final record Scene3DAnimationAndPhysicsServices.ParticleSystem3D.ProjectedBillboard3D
```

Projected camera-facing 3D billboard ordered back-to-front for depth-checked rendering.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `screenX` | `float` | projected screen X in pixels |
| `screenY` | `float` | projected screen Y in pixels |
| `cameraDepth` | `float` | view distance along camera forward axis |
| `projectedSizePx` | `float` | screen diameter scaled inversely by camera distance |
| `alpha` | `float` | billboard opacity |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectedBillboard3D(float screenX, float screenY, float cameraDepth, float projectedSizePx, float alpha)` | – | `screenX`<br>`screenY`<br>`cameraDepth`<br>`projectedSizePx`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float screenX()` | – | – | – | – |
| `float screenY()` | – | – | – | – |
| `float cameraDepth()` | – | – | – | – |
| `float projectedSizePx()` | – | – | – | – |
| `float alpha()` | – | – | – | – |

## `Scene3DAnimationAndPhysicsServices.RigidBody3DPropSimulator`

```text
static final class Scene3DAnimationAndPhysicsServices.RigidBody3DPropSimulator
```

Deterministic simple rigid-body gravity &amp; bounce-damping simulator for 3D props such as falling apples, shards, or goblets (`#0328`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RigidBody3DPropSimulator()` | Creates a simulator with floor plane at `y = 0.0f`. | – | – |
| `RigidBody3DPropSimulator(float floorY)` | Creates a simulator with an explicit horizontal floor plane height. | `floorY`: floor Y coordinate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Scene3DAnimationAndPhysicsServices.RigidBody3DPropSimulator addProp(Scene3DAnimationAndPhysicsServices.RigidBody3DPropSimulator.RigidBodyProp prop)` | Adds a rigid-body prop to the simulation. | `prop`: rigid-body prop | `this` for fluent chaining | – |
| `void step(double dt)` | Advances all rigid-body props deterministically by `dt` seconds. | `dt`: frame delta in seconds | – | – |

## `Scene3DAnimationAndPhysicsServices.RigidBody3DPropSimulator.RigidBodyProp`

```text
static final class Scene3DAnimationAndPhysicsServices.RigidBody3DPropSimulator.RigidBodyProp
```

Mutable rigid-body 3D prop state.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RigidBodyProp(String id, Vector3f position, Vector3f velocity, float radius, float restitution, float groundFriction)` | Creates a rigid-body 3D prop. | `id`: prop identifier<br>`position`: initial world coordinates<br>`velocity`: initial linear velocity<br>`radius`: collision sphere radius (`> 0`)<br>`restitution`: bounce coefficient in `[0, 0.95]`<br>`groundFriction`: horizontal contact damping per bounce in `[0, 1]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getId()` | Returns prop ID. | – | identifier | – |
| `Vector3f getPosition()` | Returns current position copy. | – | position copy | – |
| `Vector3f getVelocity()` | Returns current velocity copy. | – | velocity copy | – |
| `float getRadius()` | Returns collision radius. | – | radius | – |
| `int getBounceCount()` | Returns total floor impacts recorded. | – | bounce count | – |
| `boolean isAtRest()` | Returns whether the prop has dissipated energy and settled deterministically at rest. | – | `true` if at rest | – |

## `Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator`

```text
static final class Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator
```

glTF-compatible 3D skeletal skinning &amp; joint-matrix crossfade animator supporting up to `{@value #MAX_BONES}` joints per mesh (`#0276`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BONES` | `int` | `64` | Maximum bones supported per skinned 3D mesh in UBO/matrix arrays. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Skeletal3DAnimator(List<Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.Joint3D> joints)` | Constructs an animator for the given joint hierarchy (`<= 64` bones). | `joints`: ordered list of skeleton joints | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator registerClip(Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.AnimationClip3D clip)` | Registers a named glTF-style animation clip. | `clip`: clip to register | `this` for fluent chaining | – |
| `void crossfadeTo(String clipName, double fadeDurationSec)` | Crossfades smoothly from the current animation to `clipName`. | `clipName`: target clip identifier<br>`fadeDurationSec`: crossfade duration in seconds (`>= 0`) | – | – |
| `void update(double dt)` | Advances active and crossfading clips by `dt` seconds. | `dt`: elapsed frame time in seconds | – | – |
| `float getCrossfadeWeight()` | Returns normalized crossfade blend weight toward the active clip in `[0, 1]`. | – | `1.0` when no crossfade is in progress | – |
| `List<Matrix4f> computeSkinningMatrices()` | Evaluates final hierarchical skinning matrices (`global[i] * inverseBind[i]`) for upload to vertex shader joint uniforms. | – | list of `Matrix4f` skinning matrices (length == joint count) | – |

## `Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.AnimationClip3D`

```text
static final record Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.AnimationClip3D
```

Named animation clip mapping joint indices to sorted keyframe tracks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | clip name |
| `durationSec` | `double` | clip duration in seconds |
| `looping` | `boolean` | whether clip loops at end |
| `tracks` | `Map<Integer, List<Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.JointKeyframe>>` | joint index to ordered keyframes map |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimationClip3D(String name, double durationSec, boolean looping, Map<Integer, List<Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.JointKeyframe>> tracks)` | Normalizes tracks to immutable sorted lists. | `name`<br>`durationSec`<br>`looping`<br>`tracks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double durationSec()` | – | – | – | – |
| `boolean looping()` | – | – | – | – |
| `Map<Integer, List<Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.JointKeyframe>> tracks()` | – | – | – | – |

## `Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.Joint3D`

```text
static final record Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.Joint3D
```

Skeleton joint definition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | zero-based joint index |
| `name` | `String` | joint name |
| `parentIndex` | `int` | parent joint index (`-1` for root) |
| `inverseBindMatrix` | `Matrix4f` | inverse bind pose matrix |
| `restTranslation` | `Vector3f` | rest local translation |
| `restRotation` | `Quaternionf` | rest local quaternion rotation |
| `restScale` | `Vector3f` | rest local scale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Joint3D(int index, String name, int parentIndex, Matrix4f inverseBindMatrix, Vector3f restTranslation, Quaternionf restRotation, Vector3f restScale)` | Validates indices and clones vectors/matrices defensively. | `index`<br>`name`<br>`parentIndex`<br>`inverseBindMatrix`<br>`restTranslation`<br>`restRotation`<br>`restScale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int parentIndex()` | – | – | – | – |
| `Matrix4f inverseBindMatrix()` | – | – | – | – |
| `Vector3f restTranslation()` | – | – | – | – |
| `Quaternionf restRotation()` | – | – | – | – |
| `Vector3f restScale()` | – | – | – | – |

## `Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.JointKeyframe`

```text
static final record Scene3DAnimationAndPhysicsServices.Skeletal3DAnimator.JointKeyframe
```

Single joint TRS keyframe inside an animation track.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeSec` | `double` | timestamp in seconds (`>= 0`) |
| `translation` | `Vector3f` | local translation |
| `rotation` | `Quaternionf` | local quaternion rotation |
| `scale` | `Vector3f` | local scale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JointKeyframe(double timeSec, Vector3f translation, Quaternionf rotation, Vector3f scale)` | – | `timeSec`<br>`translation`<br>`rotation`<br>`scale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double timeSec()` | – | – | – | – |
| `Vector3f translation()` | – | – | – | – |
| `Quaternionf rotation()` | – | – | – | – |
| `Vector3f scale()` | – | – | – | – |

## `Scene3DAnimationAndPhysicsServices.VertexWindSystem`

```text
static final class Scene3DAnimationAndPhysicsServices.VertexWindSystem
```

Sinusoidal GPU vertex-shader wind animation pinning grounded roots where vertex weight is zero (`#0299`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WIND_VERTEX_SHADER` | `String` | `"#version 330 core layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNormal; layout(location = 2) in vec2 aUv; layout(location = 3) in float aWindWeight; uniform mat4 uProjection; uniform mat4 uView; uniform mat4 uModel; uniform float uWindTime; uniform float uWindFrequency; uniform float uWindStrength; uniform vec3 uWindDirection; out vec2 vUv; void main() { float phase = uWindTime * uWindFrequency + dot(aPos, vec3(0.7, 0.4, 0.7)); float sway = sin(phase) * uWindStrength * clamp(aWindWeight, 0.0, 1.0); vec3 displaced = aPos + normalize(uWindDirection) * sway; vUv = aUv; gl_Position = uProjection * uView * uModel * vec4(displaced, 1.0); } "` | OpenGL 3.3 Core foliage/curtain vertex shader displacing canopy vertices without CPU updates. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VertexWindSystem()` | Creates a `VertexWindSystem` with gentle breeze parameters. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void configure(Vector3f direction, float strength, float frequency)` | Configures wind vector, sway amplitude, and oscillation frequency. | `direction`: horizontal/vertical wind vector (normalized)<br>`strength`: displacement amplitude in world units (`>= 0`)<br>`frequency`: angular frequency in rad/sec (`>= 0`) | – | – |
| `Vector3f evaluateDisplacement(Vector3f restPos, float vertexWeight, double timeSec)` | Evaluates deterministic wind vertex offset (exact zero when `vertexWeight <= 0`). | `restPos`: vertex rest position<br>`vertexWeight`: painted wind weight in `[0, 1]` (`0` fixes roots to ground)<br>`timeSec`: elapsed shader time in seconds | world/local vertex displacement vector | – |

## `Scene3DWorld`

```text
final class Scene3DWorld
```

3D world graph holding `Node3D`s (meshes, 2.5D character billboards, LOD tiers with hysteresis, colliders, decals, 2D-to-3D render screens, hover highlights), `Light3D`s (directional + top-8 nearest point/spot lights), exponential height/distance `Fog3DConfig`, 0..24h `Skydome3D`, planar mirror reflection math, `InspectItemOverlay`, `Minimap3DProjector`, and value-type save/load `Scene3DSnapshot`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scene3DWorld()` | Creates an empty `Scene3DWorld`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void putNode(Scene3DWorld.Node3D node)` | Adds or replaces a `Node3D` by ID. | `node`: 3D node | – | – |
| `List<Scene3DWorld.Node3D> getNodes()` | Returns immutable list of active 3D nodes. | – | list of nodes | – |
| `Optional<Scene3DWorld.Node3D> getNode(String id)` | Finds an active 3D node by its unique identifier. | `id`: node identifier | matching `Node3D`, if present | – |
| `int getActiveMeshCount()` | Returns active 3D mesh node count. | – | node count | – |
| `void putLight(Scene3DWorld.Light3D light)` | Adds or replaces a light source. | `light`: light descriptor | – | – |
| `List<Scene3DWorld.Light3D> selectTopNearestLights(Vector3f focusPoint, int maxLocal)` | Selects up to 8 nearest point/spot lights relative to `focusPoint` (Top-N selection), preserving directional lights automatically. | `focusPoint`: world reference point<br>`maxLocal`: max local lights (up to 8) | prioritized list of active lights | – |
| `List<Scene3DWorld.Node3D> getSortedDrawNodes(Vector3f cameraPos)` | Returns nodes sorted back-to-front by camera distance when `Material3D#isTransparent()` is true, placing opaque nodes cleanly before transparent glass/water surfaces. | `cameraPos`: active camera world position | sorted node list for draw submission | – |
| `Scene3DWorld.Node3D pickNode(Camera3D.Ray3D ray)` | Executes raycast hotspot picking (`pick3d`) returning the closest clicked node if hit. | `ray`: world-space ray from `Camera3D#screenPointToRay` | hit `Node3D`, or `null` if missed | – |
| `Vector3f moveWithWallCollision(Vector3f currentPos, Vector3f deltaMove, float playerRadius)` | Resolves player 3D exploration movement with smooth AABB sliding against solid walls so players slide along walls cleanly without getting stuck or clipping through geometry. | `currentPos`: starting player position<br>`deltaMove`: desired displacement<br>`playerRadius`: player capsule horizontal half-extent | collision-resolved world position | – |
| `static Matrix4f computePlanarReflectionMatrix(Vector3f planePoint, Vector3f planeNormal)` | Computes planar mirror reflection matrix across a plane defined by point `planePoint` and unit normal `planeNormal` (for the Queen's magic mirror pass). | `planePoint`: point on mirror plane<br>`planeNormal`: unit normal of mirror plane | JOML reflection `Matrix4f` | – |
| `Scene3DWorld.Scene3DSnapshot captureSnapshot(Camera3D camera)` | Captures serializable value snapshot of camera + world objects for save slots. | `camera`: active 3D camera | immutable `Scene3DSnapshot` | – |
| `void restoreSnapshot(Scene3DWorld.Scene3DSnapshot snap, Camera3D camera)` | Restores camera pose, skydome hour, and node coordinates from a saved snapshot. | `snap`: saved snapshot<br>`camera`: camera to restore | – | – |
| `void reset()` | Clears all active 3D meshes and lights cleanly upon switching back to pure 2D scenes. | – | – | – |
| `void setFogConfig(Scene3DWorld.Fog3DConfig fogConfig)` | Configures exponential fog settings. | `fogConfig`: fog settings | – | – |
| `Scene3DWorld.Fog3DConfig getFogConfig()` | Returns active fog configuration. | – | `Fog3DConfig` | – |
| `Scene3DWorld.Skydome3D getSkydome()` | Returns skydome controller. | – | `Skydome3D` | – |
| `Scene3DWorld.InspectItemOverlay getInspectOverlay()` | Returns modal item inspection controller. | – | `InspectItemOverlay` | – |

## `Scene3DWorld.Fog3DConfig`

```text
static final record Scene3DWorld.Fog3DConfig
```

Exponential height and distance fog parameters (`fog3d`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | whether fog is active |
| `colorRgb` | `float[]` | fog RGB tint |
| `density` | `float` | exponential distance density |
| `heightFalloff` | `float` | vertical height falloff factor |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `Scene3DWorld.Fog3DConfig` | – | Disabled neutral fog config. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Fog3DConfig(boolean enabled, float[] colorRgb, float density, float heightFalloff)` | – | `enabled`<br>`colorRgb`<br>`density`<br>`heightFalloff` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Scene3DWorld.Fog3DConfig lerp(Scene3DWorld.Fog3DConfig other, float t)` | Linearly interpolates fog color and density during `scene` transitions. | `other`: target fog configuration<br>`t`: blend factor in `[0, 1]` | interpolated `Fog3DConfig` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `float[] colorRgb()` | – | – | – | – |
| `float density()` | – | – | – | – |
| `float heightFalloff()` | – | – | – | – |

## `Scene3DWorld.InspectItemOverlay`

```text
static final class Scene3DWorld.InspectItemOverlay
```

Modal 360-degree item inspection state isolating object rotation &amp; zoom from the main exploration camera.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InspectItemOverlay()` | Creates an idle `InspectItemOverlay`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(String itemId)` | Opens modal inspection for `itemId`. | `itemId`: clue/prop ID | – | – |
| `void orbit(float dYaw, float dPitch, float dZoom)` | Rotates inspected prop freely across 360° and adjusts zoom. | `dYaw`: yaw delta degrees<br>`dPitch`: pitch delta degrees<br>`dZoom`: zoom delta | – | – |
| `void close()` | Closes modal cleanly. | – | – | – |
| `boolean isOpen()` | Returns whether modal is open. | – | true if open | – |
| `String getItemId()` | Returns inspected item ID. | – | item ID | – |
| `float getYawDegrees()` | Returns current rotation yaw. | – | yaw degrees | – |
| `float getZoom()` | Returns current inspection zoom. | – | zoom multiplier | – |

## `Scene3DWorld.Light3D`

```text
static final record Scene3DWorld.Light3D
```

3D scene light source (directional sun/moon or attenuated local point/spot light).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique light ID |
| `directional` | `boolean` | `true` for infinite sun/moon light, `false` for local point/spot |
| `posOrDir` | `Vector3f` | world position (point) or direction (directional) |
| `colorRgb` | `float[]` | straight RGB color |
| `radius` | `float` | influence radius (ignored when directional) |
| `intensity` | `float` | brightness multiplier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light3D(String id, boolean directional, Vector3f posOrDir, float[] colorRgb, float radius, float intensity)` | – | `id`<br>`directional`<br>`posOrDir`<br>`colorRgb`<br>`radius`<br>`intensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `boolean directional()` | – | – | – | – |
| `Vector3f posOrDir()` | – | – | – | – |
| `float[] colorRgb()` | – | – | – | – |
| `float radius()` | – | – | – | – |
| `float intensity()` | – | – | – | – |

## `Scene3DWorld.Minimap3DProjector`

```text
static final record Scene3DWorld.Minimap3DProjector
```

Projects world XZ coordinates onto a 2D HUD minimap rectangle accurate to within 1 pixel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `worldMinX` | `float` | world X lower bound |
| `worldMaxX` | `float` | world X upper bound |
| `worldMinZ` | `float` | world Z lower bound |
| `worldMaxZ` | `float` | world Z upper bound |
| `mapX` | `float` | HUD minimap left X |
| `mapY` | `float` | HUD minimap top Y |
| `mapWidth` | `float` | HUD minimap width in px |
| `mapHeight` | `float` | HUD minimap height in px |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Minimap3DProjector(float worldMinX, float worldMaxX, float worldMinZ, float worldMaxZ, float mapX, float mapY, float mapWidth, float mapHeight)` | – | `worldMinX`<br>`worldMaxX`<br>`worldMinZ`<br>`worldMaxZ`<br>`mapX`<br>`mapY`<br>`mapWidth`<br>`mapHeight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] projectWorldXzToMap(float worldX, float worldZ)` | Maps world `(x, z)` to 2D minimap `[px, py]` coordinates. | `worldX`: world X<br>`worldZ`: world Z | 2-element `[mapPx, mapPy]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float worldMinX()` | – | – | – | – |
| `float worldMaxX()` | – | – | – | – |
| `float worldMinZ()` | – | – | – | – |
| `float worldMaxZ()` | – | – | – | – |
| `float mapX()` | – | – | – | – |
| `float mapY()` | – | – | – | – |
| `float mapWidth()` | – | – | – | – |
| `float mapHeight()` | – | – | – | – |

## `Scene3DWorld.Node3D`

```text
static final class Scene3DWorld.Node3D
```

Clickable/interactive 3D stage node wrapping a `Mesh3D`, transform, material, LOD tier, optional 2.5D character billboard mode, optional collision AABB, and polygon-offset decal metadata.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node3D(String id, Mesh3D mesh, Material3D material)` | Creates a named `Node3D`. | `id`: unique identifier<br>`mesh`: mesh geometry<br>`material`: surface material (defaults to white PBR if null) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Scene3DWorld.Node3D setPosition(float x, float y, float z)` | Sets world position. | `x`: world X position<br>`y`: world Y position<br>`z`: world Z position | this node for chaining | – |
| `Scene3DWorld.Node3D setRotationDeg(float rx, float ry, float rz)` | Sets Euler rotation in degrees. | `rx`: X rotation in degrees<br>`ry`: Y rotation in degrees<br>`rz`: Z rotation in degrees | this node for chaining | – |
| `Scene3DWorld.Node3D setScale(float sx, float sy, float sz)` | Sets scale multiplier. | `sx`: X scale factor<br>`sy`: Y scale factor<br>`sz`: Z scale factor | this node for chaining | – |
| `Matrix4f computeModelMatrix()` | Computes world transform matrix. | – | JOML model matrix | – |
| `Vector3f computeBillboardNormalTowardCamera(Vector3f cameraPos)` | Computes billboard model matrix orienting the sprite quad normal cleanly toward `cameraPos`. | `cameraPos`: active camera position | world-space billboard normal direction | – |
| `Mesh3D.BoundingBox3D computeWorldAabb()` | Evaluates world-space AABB scaled and translated from local mesh bounds. | – | world AABB | – |
| `void configureLod(Mesh3D lowMesh, float switchDist, float hysteresisBand)` | Configures lower-poly LOD mesh with anti-popping hysteresis band. | `lowMesh`: simplified mesh for distant rendering<br>`switchDist`: transition distance<br>`hysteresisBand`: hysteresis width avoiding boundary flickering | – | – |
| `int selectLod(float distanceToCamera)` | Updates active LOD tier with hysteresis buffer. | `distanceToCamera`: camera distance | active LOD tier index (`0` = high, `1` = low) | – |
| `Mesh3D getActiveMesh()` | Returns active mesh (high or low LOD). | – | selected `Mesh3D` | – |
| `String getId()` | Returns node ID. | – | id | – |
| `Mesh3D getMesh()` | Returns base mesh. | – | mesh | – |
| `Material3D getMaterial()` | Returns material. | – | material | – |
| `void setMaterial(Material3D material)` | Replaces material override. | `material`: new material | – | – |
| `Vector3f getPosition()` | Returns world position copy. | – | position | – |
| `Scene3DWorld.Node3D setBillboard2d(boolean billboard2d)` | Marks 2.5D character billboard behavior. | `billboard2d`: `true` for camera-facing billboard | this node for chaining | – |
| `boolean isBillboard2d()` | Returns whether 2.5D billboard orientation is active. | – | billboard flag | – |
| `void setHoveredHighlight(boolean hovered)` | Marks whether pick3d ray hit is highlighting this node. | `hovered`: true if aimed at | – | – |
| `boolean isHoveredHighlight()` | Returns hover highlight state. | – | true if highlighted | – |
| `Scene3DWorld.Node3D setClickLabelTarget(String labelTarget)` | Sets script label jumped to on `pick3d` click. | `labelTarget`: target label name | this node for chaining | – |
| `String getClickLabelTarget()` | Returns target click label. | – | target label or null | – |
| `Scene3DWorld.Node3D setCollisionSolid(boolean solid)` | Sets collision solidity for 3D exploration sliding. | `solid`: `true` if solid collider | this node for chaining | – |
| `boolean isCollisionSolid()` | Returns whether solid collision is active. | – | true if solid | – |
| `Scene3DWorld.Node3D setPolygonOffsetFactor(float factor)` | Configures decal polygon offset to prevent Z-fighting on floors. | `factor`: polygon offset factor | this node for chaining | – |
| `float getPolygonOffsetFactor()` | Returns polygon offset factor. | – | offset factor | – |
| `Scene3DWorld.Node3D setAttached2dSceneTag(String sceneTag)` | Binds a live 2D stage texture tag to project onto this 3D mesh surface. | `sceneTag`: 2D surface tag | this | – |
| `String getAttached2dSceneTag()` | Returns attached 2D render-to-texture surface tag. | – | tag or null | – |

## `Scene3DWorld.Scene3DPreloader`

```text
static final class Scene3DWorld.Scene3DPreloader
```

Monotonic 3D scene preloading progress tracker (`0.0f -> 1.0f`) driving loading screens.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scene3DPreloader(int totalAssets)` | Creates a preloader for `totalAssets` items. | `totalAssets`: item count | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void markAssetLoaded()` | Advances completed item count by 1. | – | – | – |
| `float getProgress()` | Returns monotonic progress in `[0.0f, 1.0f]`. | – | normalized progress | – |

## `Scene3DWorld.Scene3DSnapshot`

```text
static final record Scene3DWorld.Scene3DSnapshot
```

Value-type save/load snapshot capturing active 3D camera pose and all spawned node coordinates.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `camX` | `float` | camera position X |
| `camY` | `float` | camera position Y |
| `camZ` | `float` | camera position Z |
| `targetX` | `float` | look-at target X |
| `targetY` | `float` | look-at target Y |
| `targetZ` | `float` | look-at target Z |
| `hourOfDay` | `float` | skydome hour |
| `nodePoses` | `Map<String, float[]>` | serialized node coordinate triples keyed by node ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scene3DSnapshot(float camX, float camY, float camZ, float targetX, float targetY, float targetZ, float hourOfDay, Map<String, float[]> nodePoses)` | – | `camX`<br>`camY`<br>`camZ`<br>`targetX`<br>`targetY`<br>`targetZ`<br>`hourOfDay`<br>`nodePoses` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float camX()` | – | – | – | – |
| `float camY()` | – | – | – | – |
| `float camZ()` | – | – | – | – |
| `float targetX()` | – | – | – | – |
| `float targetY()` | – | – | – | – |
| `float targetZ()` | – | – | – | – |
| `float hourOfDay()` | – | – | – | – |
| `Map<String, float[]> nodePoses()` | – | – | – | – |
