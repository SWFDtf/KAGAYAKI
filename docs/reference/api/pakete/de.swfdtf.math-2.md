# `de.swfdtf.math`: SeedNode bis XpbdSystem3D

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SeedNode`

```text
final record SeedNode
```

Knoten der hierarchischen Seed-Kaskade `world -> region -> chunk -> entity` (`#4426`). Jeder Kind-Seed hängt ausschließlich vom Eltern-Seed, der Ebene und dem Schlüssel ab (SplitMix64-Ableitung); Geschwister sind daher bitgenau voneinander unabhängig — ein geänderter Entity-Seed berührt keinen anderen Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `SeedNode.Level` | Ebene des Knotens |
| `seed` | `long` | abgeleiteter 64-Bit-Seed |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SeedNode(SeedNode.Level level, long seed)` | – | `level`<br>`seed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SeedNode world(long worldSeed)` | Erzeugt die Wurzel. | `worldSeed`: Welt-Seed | Wurzelknoten | – |
| `SeedNode region(int rx, int rz)` | Forkt eine Region (nur von `WORLD` aus). | `rx`: Regionsspalte<br>`rz`: Regionszeile | Regionsknoten | – |
| `SeedNode chunk(int cx, int cz)` | Forkt einen Chunk (nur von `REGION` aus). | `cx`: Chunkspalte<br>`cz`: Chunkzeile | Chunkknoten | – |
| `SeedNode entity(long entityId)` | Forkt eine Entity (nur von `CHUNK` aus). | `entityId`: Entity-Kennung | Entityknoten | – |
| `long fork(long streamKey)` | Forkt einen benannten Teilstrom auf derselben Ebene (z. B. `"loot"`, `"terrain"`). | `streamKey`: Stromschlüssel | Seed des Teilstroms | – |
| `SplitMix64 splitMix()` | SplitMix64-Strom dieses Knotens. | – | neuer Generator | – |
| `Pcg32 pcg32()` | PCG32-Strom dieses Knotens (Strom-Kennung aus dem Seed abgeleitet). | – | neuer Generator | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SeedNode.Level level()` | – | – | – | – |
| `long seed()` | – | – | – | – |

## `SeedNode.Level`

```text
static final enum SeedNode.Level
```

Ebenen der Kaskade.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WORLD` | Welt (Wurzel). |
| `REGION` | Region. |
| `CHUNK` | Chunk. |
| `ENTITY` | Entity. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SeedNode.Level[] values()` | – | – | – | – |
| `static SeedNode.Level valueOf(String name)` | – | `name` | – | – |

## `SignalFilters`

```text
final class SignalFilters
```

Glättungsfilter für verrauschte Eingabesignale: 1D-Kalman mit konstanter Geschwindigkeit und One-Euro-Filter mit geschwindigkeitsabhängiger Grenzfrequenz (`#1157`). Der Kalman-Filter hält Position und Geschwindigkeit; der One-Euro-Filter erhöht die Grenzfrequenz bei schnellen Bewegungen (Parameter `beta`), sodass Latenz bei raschen Gesten klein bleibt, und glättet bei Ruhe stark.

## `SignalFilters.Kalman1D`

```text
static final class SignalFilters.Kalman1D
```

Einfacher 1D-Kalman-Filter mit konstanter Geschwindigkeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Kalman1D(double processNoise, double measurementNoise)` | Erzeugt den Filter. | `processNoise`: Prozessrauschen (positiv)<br>`measurementNoise`: Messrauschen (positiv) | `IllegalArgumentException`: bei nicht positiven Rauschwerten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double update(double z, double dt)` | Verarbeitet eine Messung. | `z`: Messwert<br>`dt`: Zeitschritt (positiv) | geschätzte Position | – |

## `SignalFilters.OneEuro`

```text
static final class SignalFilters.OneEuro
```

One-Euro-Filter (Casiez u. a., 2012) mit geschwindigkeitsabhängiger Grenzfrequenz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OneEuro(double minCutoff, double beta, double dCutoff)` | Erzeugt den Filter. | `minCutoff`: Grenzfrequenz im Ruhezustand in Hz (positiv)<br>`beta`: Geschwindigkeitsgewicht (nicht negativ)<br>`dCutoff`: Grenzfrequenz der Ableitungsglättung in Hz (positiv) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double filter(double x, double dt)` | Verarbeitet eine Messung. | `x`: Messwert<br>`dt`: Zeitschritt in Sekunden (positiv) | geglättete Ausgabe | – |

## `SimdMotionBatch`

```text
final class SimdMotionBatch
```

Stapelweise Bewegungsintegration auf SoA-Arrays (`#1193`). Semi-implizites Euler über `x[i], y[i], vx[i], vy[i]`. Diese Klasse enthält nur den skalaren Pfad; ein SIMD-Pfad über `jdk.incubator.vector` ist nicht umgesetzt, weil das Modul im Build nicht freigeschaltet ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void integrate(double[] x, double[] y, double[] vx, double[] vy, double dt, int n)` | Integriert `n` Partikel um `dt`. | `x`: x-Positionen (aktualisiert)<br>`y`: y-Positionen (aktualisiert)<br>`vx`: x-Geschwindigkeiten<br>`vy`: y-Geschwindigkeiten<br>`dt`: Zeitschritt<br>`n`: Anzahl Partikel | – | `IllegalArgumentException`: bei zu kurzen Arrays |

## `SimdParallelForBatcher`

```text
final class SimdParallelForBatcher
```

SIMD-Parallel-For-Batcher (`#3435`): zerlegt einen Index-Bereich in feste Chunks, verteilt sie auf einen `ForkJoinPool` und führt darin Structure-of-Arrays-Kernel aus, deren Schleifen der HotSpot-C2-Compiler per SuperWord automatisch vektorisiert (NEON/SSE/AVX, je nach Plattform die bevorzugte Vektorbreite). Bewusst reine Java-Lösung ohne `jdk.incubator.vector`: die Kernel sind zählergesteuerte Schleifen über `float[]` ohne Verzweigungen, Aufrufe oder Aliasing-Mehrdeutigkeit (Ein-/Ausgabe pro Komponente getrennt) – genau die Form, die C2 in Vektorbefehle übersetzt. Alle Kernel sind allokationsfrei; nur `forEachChunk` erzeugt pro Aufruf einen Latch und je Chunk eine Fork-Join-Aufgabe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CHUNK` | `int` | `32768` | Standard-Chunkgröße (Elemente pro Aufgabe, passt mit mehreren SoA-Spalten in den L2-Cache). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimdParallelForBatcher()` | Erzeugt einen Batcher auf dem gemeinsamen Fork-Join-Pool mit `DEFAULT_CHUNK`. | – | – |
| `SimdParallelForBatcher(ForkJoinPool pool, int chunkSize)` | Erzeugt einen Batcher. | `pool`: Ausführungs-Pool<br>`chunkSize`: Elemente pro Chunk (&gt; 0) | `IllegalArgumentException`: bei `chunkSize <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int chunkSize()` | Chunkgröße. | – | Elemente pro Chunk | – |
| `void forEachChunk(int count, SimdParallelForBatcher.ChunkKernel kernel)` | Führt `kernel` über `[0, count)` in Chunks aus: ein Chunk läuft direkt im Aufrufer-Thread, die übrigen parallel im Pool; die Methode kehrt erst zurück, wenn alle Chunks fertig sind (Latch). | `count`: Anzahl Elemente<br>`kernel`: Chunk-Kernel | – | `IllegalArgumentException`: bei negativem `count`<br>`IllegalStateException`: wenn ein Chunk mit Ausnahme endet oder das Warten unterbrochen wird |
| `static void integrateVelocity(float[] v, float[] a, float dt, int from, int to)` | Velocity-Integration `v[i] += a[i] * dt` (vektorisierbar). | `v`: Geschwindigkeitskomponente (wird überschrieben)<br>`a`: Beschleunigungskomponente<br>`dt`: Zeitschritt<br>`from`: erster Index<br>`to`: Ende (exklusiv) | – | – |
| `static void integratePosition(float[] p, float[] v, float dt, int from, int to)` | Positions-Integration `p[i] += v[i] * dt` (vektorisierbar). | `p`: Positionskomponente (wird überschrieben)<br>`v`: Geschwindigkeitskomponente<br>`dt`: Zeitschritt<br>`from`: erster Index<br>`to`: Ende (exklusiv) | – | – |
| `static void integrateEuler(float[] p, float[] v, float[] a, float dt, int from, int to)` | Semi-impliziter Euler-Schritt einer Achse: `v += a·dt; p += v·dt` in einer fusionierten Schleife. | `p`: Positionskomponente<br>`v`: Geschwindigkeitskomponente<br>`a`: Beschleunigungskomponente<br>`dt`: Zeitschritt<br>`from`: erster Index<br>`to`: Ende (exklusiv) | – | – |
| `static void integrateTransform2D(float[] x, float[] y, float[] rot, float[] vx, float[] vy, float[] omega, float dt, int from, int to)` | 2D-Transform-Integration (Position und Rotation) für Sprites/Körper: `x += vx·dt`, `y += vy·dt`, `rot += omega·dt`. | `x`: Position X<br>`y`: Position Y<br>`rot`: Rotation (Radiant)<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`omega`: Winkelgeschwindigkeit<br>`dt`: Zeitschritt<br>`from`: erster Index<br>`to`: Ende (exklusiv) | – | – |
| `void eulerStep3D(int count, float[] px, float[] py, float[] pz, float[] vx, float[] vy, float[] vz, float[] ax, float[] ay, float[] az, float dt)` | Parallel-vektorisierter 3D-Euler-Schritt für `count` Körper in SoA-Spalten (je Achse `integrateEuler` pro Chunk). | `count`: Anzahl Körper<br>`px`: Position X<br>`py`: Position Y<br>`pz`: Position Z<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`vz`: Geschwindigkeit Z<br>`ax`: Beschleunigung X<br>`ay`: Beschleunigung Y<br>`az`: Beschleunigung Z<br>`dt`: Zeitschritt | – | – |

## `SimdParallelForBatcher.ChunkKernel`

```text
static interface SimdParallelForBatcher.ChunkKernel
```

Kernel über einen halboffenen Index-Bereich `[from, to)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void run(int from, int to)` | Verarbeitet einen Chunk. | `from`: erster Index (inklusive)<br>`to`: letzter Index (exklusiv) | – | – |

## `SimdTransform2D`

```text
final class SimdTransform2D
```

Stapelweise 2D-Transformation von Sprites mit AABB-Bounds auf SoA-Arrays (`#1511`, skalarer Pfad). Je Sprite gilt die Transformation `T(x, y) · R(rot) · S(sx, sy)` mit Ursprung `(x, y)`. Die Bounds umfassen das um `(halfW, halfH)` aufgespannte Rechteck in Sprite-Koordinaten nach der Transformation. Die Schleifen sind lineare Scans ohne Verzweigung im Inneren. Offen: Ein Vector-API-Pfad über `jdk.incubator.vector` ist nicht umgesetzt, weil das Modul im Build nicht freigeschaltet ist. Der Faktor 3,0 gegen eine skalare Schleife ist nicht per JMH gemessen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void bounds(float[] x, float[] y, float[] rot, float[] sx, float[] sy, float[] halfW, float[] halfH, float[] out, int n)` | Berechnet die AABB-Bounds für `n` Sprites. | `x`: Ursprung x je Sprite<br>`y`: Ursprung y je Sprite<br>`rot`: Rotation in Radiant je Sprite<br>`sx`: Skalierung x je Sprite<br>`sy`: Skalierung y je Sprite<br>`halfW`: halbe Breite je Sprite (nicht negativ)<br>`halfH`: halbe Höhe je Sprite (nicht negativ)<br>`out`: Ziel mit `4·n` Einträgen: `[minX, minY, maxX, maxY]` je Sprite<br>`n`: Anzahl der Sprites | – | `IllegalArgumentException`: bei zu kurzen Arrays |

## `SmoothDamp`

```text
final class SmoothDamp
```

Kritisch gedämpfter Feder-Dämpfer-Integrator (`SmoothDamp`, `#1100`) und Hermite-Polynome. Die Näherung von `exp(-ω·dt)` ist eine rationale Funktion, die für jede Schrittweite positiv und beschränkt bleibt; damit explodiert der Schritt bei niedrigen Framerates nicht. Zusätzlich wird ein Überschwingen über das Ziel hinaus abgefangen: das Ergebnis wird auf das Ziel geklemmt, sobald es den Zielwert passiert. Dämpfungsverhältnis `ζ = 1` (kritisch gedämpft) bei `ω = 2 / smoothTime`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SmoothDamp.State step(SmoothDamp.State state, double target, double smoothTime, double dt)` | Ein Integrationsschritt Richtung Ziel. | `state`: aktueller Zustand<br>`target`: Zielwert<br>`smoothTime`: Glättungszeit (Sekunden, positiv)<br>`dt`: Zeitschritt (Sekunden, positiv) | neuer Zustand | `IllegalArgumentException`: bei nicht positiver Glättungszeit oder nicht positivem Zeitschritt |
| `static double smoothstep(double t)` | Kubisches Hermite-Smoothstep `3t² − 2t³` auf `[0, 1]` (geklemmt). | `t`: Parameter | Wert in `[0, 1]`, Ableitung 0 an beiden Enden | – |
| `static double smootherstep(double t)` | Quintisches Hermite-Polynom `6t⁵ − 15t⁴ + 10t³` auf `[0, 1]` (geklemmt); Ableitung und zweite Ableitung verschwinden an beiden Enden. | `t`: Parameter | Wert in `[0, 1]` | – |

## `SmoothDamp.State`

```text
static final record SmoothDamp.State
```

Zustand eines Integrators: aktueller Wert und Geschwindigkeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | aktueller Wert |
| `velocity` | `double` | aktuelle Geschwindigkeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(double value, double velocity)` | – | `value`<br>`velocity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |
| `double velocity()` | – | – | – | – |

## `SmoothDampExact`

```text
final class SmoothDampExact
```

Exakt integrierter, kritisch gedämpfter Feder-Dämpfer für Skalare, `Vec3` und `Quat` (`#1701`). Anders als die Polynomnäherung in `SmoothDamp` verwendet diese Klasse die geschlossene Lösung der kritisch gedämpften Feder mit `ω = 2 / smoothTime`: `e = exp(−ω·dt)` wird ausgewertet, nicht angenähert. Dadurch ist der Schritt eine Halbgruppe, und die Trajektorie hängt nur von der verstrichenen Zeit ab, nicht von der Aufteilung in Frames. Ohne Anfangsgeschwindigkeit ist die Lösung ohnehin monoton. Mit Anfangsgeschwindigkeit würde die physikalische Feder über das Ziel hinausschwingen; deshalb wird der Wert auf das Ziel geklemmt, sobald er es passiert, und die Geschwindigkeit danach null gesetzt. Quaternionen werden über den Rotationsvektor des Fehlers `log(target · q*)` geglättet. Die Abweichung wird entlang des kürzesten Bogens gemessen, Winkelgeschwindigkeiten liegen im Weltraum.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SmoothDampExact.Scalar step(SmoothDampExact.Scalar state, double target, double smoothTime, double dt)` | Ein Schritt einer skalaren, kritisch gedämpften Feder zum Ziel. | `state`: aktueller Zustand<br>`target`: Zielwert<br>`smoothTime`: Zeitkonstante in Sekunden, positiv<br>`dt`: Zeitschritt in Sekunden, nicht negativ | neuer Zustand | – |
| `static SmoothDampExact.Vector step(SmoothDampExact.Vector state, Vec3 target, double smoothTime, double dt)` | Ein Schritt einer kritisch gedämpften Feder für eine 3D-Position. | `state`: aktueller Zustand<br>`target`: Zielposition<br>`smoothTime`: Zeitkonstante in Sekunden, positiv<br>`dt`: Zeitschritt in Sekunden, nicht negativ | neuer Zustand | – |
| `static SmoothDampExact.Rotation step(SmoothDampExact.Rotation state, Quat target, double smoothTime, double dt)` | Ein Schritt einer kritisch gedämpften Feder für die Orientierung. Die Abweichung `d = target · q*` wird als Rotationsvektor `r = log(d)` geglättet; die neue Orientierung ist `exp(r')* · target`. | `state`: aktueller Zustand<br>`target`: Zielorientierung (Einheitsquaternion)<br>`smoothTime`: Zeitkonstante in Sekunden, positiv<br>`dt`: Zeitschritt in Sekunden, nicht negativ | neuer Zustand | – |
| `static Vec3 log(Quat q)` | Rotationsvektor (Achse mal Winkel im Bereich `[0, π]`) eines Einheitsquaternions auf dem kürzesten Bogen. | `q`: Einheitsquaternion | Rotationsvektor | – |

## `SmoothDampExact.Rotation`

```text
static final record SmoothDampExact.Rotation
```

Zustand eines Orientierungs-Integrators.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `orientation` | `Quat` | aktuelle Orientierung (Einheitsquaternion) |
| `angularVelocity` | `Vec3` | Winkelgeschwindigkeit im Weltraum in rad/s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rotation(Quat orientation, Vec3 angularVelocity)` | – | `orientation`<br>`angularVelocity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Quat orientation()` | – | – | – | – |
| `Vec3 angularVelocity()` | – | – | – | – |

## `SmoothDampExact.Scalar`

```text
static final record SmoothDampExact.Scalar
```

Zustand eines skalaren Integrators.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | aktueller Wert |
| `velocity` | `double` | aktuelle Geschwindigkeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scalar(double value, double velocity)` | – | `value`<br>`velocity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |
| `double velocity()` | – | – | – | – |

## `SmoothDampExact.Vector`

```text
static final record SmoothDampExact.Vector
```

Zustand eines Vektor-Integrators.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `Vec3` | aktuelle Position |
| `velocity` | `Vec3` | aktuelle Geschwindigkeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vector(Vec3 value, Vec3 velocity)` | – | `value`<br>`velocity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 value()` | – | – | – | – |
| `Vec3 velocity()` | – | – | – | – |

## `SoaAabbBatch`

```text
final class SoaAabbBatch
```

SoA-Transform- und AABB-Batch (`#3649`): `n` 2D-Körper im Structure-of-Arrays-Layout (`posX[], posY[], velX[], velY[], halfX[], halfY[], minX[], minY[], maxX[], maxY[]`) für cache-lokale, vektorisierbare Transform-Updates und verzweigungsfreie Overlap-Tests. `update(float, int, int)` integriert die Position und leitet die Hülle verzweigungsfrei in kurzen, vektorisierbaren Spalten-Schleifen ab; `overlapQuery` wertet die vier Achsentests mit nicht-kurzschließendem `&` aus und schreibt eine 0/1-Maske, sodass keine datenabhängigen Sprünge entstehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoaAabbBatch(int size)` | Erzeugt einen Batch mit `size` Körpern (alle Felder 0). | `size`: Anzahl Körper (&ge; 0) | `IllegalArgumentException`: bei negativer Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Anzahl Körper. | – | Größe | – |
| `SoaAabbBatch set(int i, float x, float y, float vx, float vy, float hx, float hy)` | Setzt einen Körper. | `i`: Index<br>`x`: Mittelpunkt X<br>`y`: Mittelpunkt Y<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`hx`: halbe Breite<br>`hy`: halbe Höhe | dieser Batch | – |
| `void update(float dt, int from, int to)` | Transform- und AABB-Update `pos += vel·dt`, `min = pos − half`, `max = pos + half` für `[from, to)` (verzweigungsfrei, vektorisierbar). | `dt`: Zeitschritt<br>`from`: erster Index<br>`to`: Ende (exklusiv) | – | – |
| `int overlapQuery(float qMinX, float qMinY, float qMaxX, float qMaxY, byte[] mask)` | Verzweigungsfreier Overlap-Test aller Körper gegen eine Abfrage-Box: `mask[i] = 1`, wenn sich die geschlossenen Intervalle auf beiden Achsen schneiden, sonst `0`. | `qMinX`: Abfrage-Minimum X<br>`qMinY`: Abfrage-Minimum Y<br>`qMaxX`: Abfrage-Maximum X<br>`qMaxY`: Abfrage-Maximum Y<br>`mask`: Ausgabe der Länge &ge; `size()` | Anzahl überlappender Körper | – |
| `float minX(int i)` | Minimum X des Körpers `i`. | `i`: Index | `minX` | – |
| `float minY(int i)` | Minimum Y des Körpers `i`. | `i`: Index | `minY` | – |
| `float maxX(int i)` | Maximum X des Körpers `i`. | `i`: Index | `maxX` | – |
| `float maxY(int i)` | Maximum Y des Körpers `i`. | `i`: Index | `maxY` | – |

## `SoaMatrix4Batch`

```text
final class SoaMatrix4Batch
```

SoA-Transform-Batch (`#3448`): `n` 4×4-Matrizen als 16 getrennte `float[]`-Spalten (`m00[] … m33[]`, JOML-Benennung: erster Index = Spalte) mit einem vektorisierbaren Batch-Produkt ohne temporäre `Matrix4f`-Heap-Objekte. Der Kernel `mul(SoaMatrix4Batch, SoaMatrix4Batch, SoaMatrix4Batch, int, int)` rechnet jedes Element in exakt der Summationsreihenfolge von JOMLs allgemeinem `Matrix4f.mul()` (`m00·r00 + (m10·r01 + (m20·r02 + m30·r03))`, ohne FMA), liefert daher bitgleiche bzw. bit-nahe Ergebnisse, und besteht ausschließlich aus Lade-, Multiplikations-, Additions- und Speicheroperationen über gleich indizierte Arrays – die Form, die HotSpot-C2 per SuperWord vektorisiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoaMatrix4Batch(int size)` | Erzeugt einen Batch aus `size` Nullmatrizen. | `size`: Anzahl Matrizen (&ge; 0) | `IllegalArgumentException`: bei negativer Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Anzahl Matrizen. | – | Größe | – |
| `float[] component(int column, int row)` | Direkter Zugriff auf eine Komponentenspalte (für eigene SoA-Kernel oder Uploads). | `column`: Matrixspalte 0–3<br>`row`: Matrixzeile 0–3 | Array der Länge `size()` mit `m[column][row]` aller Matrizen | – |
| `SoaMatrix4Batch set(int i, Matrix4fc m)` | Übernimmt eine JOML-Matrix an Index `i`. | `i`: Index<br>`m`: Quellmatrix | dieser Batch | – |
| `Matrix4f get(int i, Matrix4f dest)` | Schreibt die Matrix an Index `i` in eine JOML-Zielmatrix. | `i`: Index<br>`dest`: Ziel | `dest` | – |
| `static void mul(SoaMatrix4Batch left, SoaMatrix4Batch right, SoaMatrix4Batch dest, int from, int to)` | Batch-Produkt `dest[i] = left[i] · right[i]` für `i ∈ [from, to)` (JOML-Semantik `left.mul(right, dest)`). `dest` darf nicht mit `left` oder `right` identisch sein. | `left`: linke Faktoren<br>`right`: rechte Faktoren<br>`dest`: Ergebnis<br>`from`: erster Index<br>`to`: Ende (exklusiv) | – | `IllegalArgumentException`: bei Aliasing von `dest`<br>`IndexOutOfBoundsException`: bei ungültigem Bereich |

## `SpatialHashGrid2D`

```text
final class SpatialHashGrid2D
```

Räumliches Hash-Grid für 2D-Bereichsabfragen ohne Allokation je Frame (`#1104`). Zellen werden per Hash auf einen festen Bucket-Array abgebildet; Einträge hängen als verkettete Liste in vorab reservierten Arrays. Jeder Eintrag liegt in genau einer Zelle, und eine Abfrage prüft beim Durchlaufen der Zellen die Zellenkoordinate des Eintrags, daher liefert sie keine Duplikate. Ergebnisse entsprechen exakt einer Brute-Force-Suche über alle Einträge.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpatialHashGrid2D(double cellSize, int bucketBits, int capacity)` | Erzeugt ein leeres Grid. | `cellSize`: Kantenlänge einer Zelle (positiv)<br>`bucketBits`: Zweierlogarithmus der Bucket-Anzahl (1..30)<br>`capacity`: maximale Anzahl Einträge (positiv) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void clear()` | Entfernt alle Einträge; reserviert keinen neuen Speicher. | – | – | – |
| `void insert(int id, double x, double y)` | Fügt einen Punkt ein. | `id`: Kennung des Eintrags<br>`x`: x-Koordinate<br>`y`: y-Koordinate | – | `IllegalStateException`: wenn die Kapazität erschöpft ist |
| `int query(double x0, double y0, double x1, double y1, int[] out)` | Sammelt alle Kennungen mit Koordinaten im abgeschlossenen Rechteck. | `x0`: linke Kante<br>`y0`: untere Kante<br>`x1`: rechte Kante<br>`y1`: obere Kante<br>`out`: Zielarray für Kennungen | Anzahl geschriebener Kennungen (höchstens `out.length`) | – |
| `int size()` | Anzahl gespeicherter Einträge. | – | Eintragszahl | – |

## `SphereDistribution`

```text
final class SphereDistribution
```

Gleichmäßige Abtastung der Einheitskugel: Fibonacci-Gitter und Icosphere (`#1785`). Das Fibonacci-Gitter legt `n` Punkte mit dem goldenen Winkel auf die Kugel; die z-Koordinaten sind flächengleich verteilt. Die Icosphere entsteht durch wiederholtes Unterteilen eines Ikosaeders, wobei die Mittelpunkte auf die Kugel projiziert werden. Beide liefern Samples für Probe-Rigs, Himmelsabtastungen und Partikel-Emitter.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] fibonacci(int n)` | Fibonacci-Gitter mit `n` Punkten auf der Einheitskugel. | `n`: Punktzahl, positiv | Punkte als `[x0, y0, z0, x1, …]`, Länge `3·n` | `IllegalArgumentException`: bei nicht positiver Punktzahl |
| `static double[] icosphere(int subdivisions)` | Icosphere nach `subdivisions` Verfeinerungsschritten; enthält `10·4^s + 2` Eckpunkte. | `subdivisions`: Verfeinerungsstufe `s ≥ 0` | Eckpunkte als `[x0, y0, z0, …]` auf der Einheitskugel | `IllegalArgumentException`: bei negativer Stufe |

## `SphericalHarmonicsL2`

```text
final class SphericalHarmonicsL2
```

Sphärische Harmonische bis Band 2 (9 Koeffizienten) für diffuse Umgebungsbeleuchtung (`#1698`). Die Projektion läuft über Gauß-Legendre-Quadratur in `cos θ` und gleichmäßige Abtastung in `φ`. Die Rotation wird als Matrix `D_mn = ∫ Y_m(R e) Y_n(e) dΩ` aufgebaut; das Produkt ist ein Polynom vom Grad vier in den Richtungskomponenten, daher ist diese Quadratur exakt. Ein Probe-Rig braucht so pro RGB-Kanal 9 Floats, insgesamt 27. Index-Reihenfolge der Basis: `Y00, Y1-1, Y10, Y11, Y2-2, Y2-1, Y20, Y21, Y22`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COEFFICIENTS` | `int` | `9` | Anzahl Koeffizienten bis Band 2. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void basis(Vec3 d, double[] out)` | Werte der neun Basisfunktionen an einer Richtung. | `d`: Einheitsrichtung<br>`out`: Ziel mit mindestens 9 Werten | – | – |
| `static double[] project(ToDoubleFunction<Vec3> env)` | Projiziert eine skalare Umgebungsfunktion auf die Basis. | `env`: Funktion der Richtung (für RGB dreimal aufrufen) | neun Koeffizienten | – |
| `static double[] rotate(double[] c, Quat q)` | Dreht eine Projektion: liefert die Koeffizienten der um `q` gedrehten Umgebung `env'(d) = env(q⁻¹ d)`. | `c`: Koeffizienten der ursprünglichen Umgebung<br>`q`: Drehung als Einheitsquaternion | gedrehte Koeffizienten | – |

## `SplineCameraPath`

```text
final class SplineCameraPath
```

2D-Kamerapfad entlang eines zentripetalen Catmull-Rom-Splines mit konstanter Bogenlängen-Geschwindigkeit (`#1596`). Der Fortschritt `t ∈ [0, 1]` wird linear in Bogenlänge umgerechnet und über `ArcLengthTable` auf den Spline-Parameter abgebildet. Dadurch bewegt sich die Kamera bei gleichförmigem `t` mit konstanter Pixelgeschwindigkeit, auch wenn die Stützpunkte ungleich verteilt sind. Der Zoomfaktor wird je Stützpunkt vorgegeben und zwischen den Stützpunkten linear über den Spline-Parameter interpoliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplineCameraPath(double[] points, double[] zoomPerPoint)` | Baut den Pfad. | `points`: Stützpunkte `[x0, y0, x1, y1, …]`, mindestens zwei, paarweise verschieden<br>`zoomPerPoint`: Zoomfaktor je Stützpunkt, alle positiv; Länge gleich der Punktzahl | `IllegalArgumentException`: bei ungültigen Längen oder nicht positivem Zoom |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double length()` | Gesamtlänge des Pfades in Weltkoordinaten. | – | Bogenlänge | – |
| `double[] at(double t, double[] out)` | Liefert Position und Zoom bei gleichförmigem Fortschritt. | `t`: Fortschritt in `[0, 1]`, wird geklemmt<br>`out`: Zielarray mit mindestens drei Einträgen oder `null` | Array `[x, y, zoom]` | – |

## `SplineCurvature2D`

```text
final class SplineCurvature2D
```

Kubischer 2D-Bézier-Kurvenabschnitt mit Krümmung und Newton-Projektion (`#1101`). Die nächste Kurvenstelle `t*` wird aus einem Stützpunkt-Raster gestartet und per Newton-Raphson auf `f(t) = (B(t) − P) · B'(t) = 0` verfeinert; `t` ist auf `[0, 1]` geklemmt. Die signierte Krümmung ist `κ = (x'·y'' − y'·x'') / |B'|³`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplineCurvature2D(double[] controlXY)` | Erzeugt einen kubischen Abschnitt aus vier Kontrollpunkten. | `controlXY`: Kontrollpunkte `x0, y0, x1, y1, x2, y2, x3, y3` | `IllegalArgumentException`: bei falscher Länge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] point(double t)` | Kurvenpunkt bei `t`. | `t`: Parameter | `{x, y}` | – |
| `double curvature(double t)` | Signierte Krümmung bei `t` (positiv bei Linkskurve). | `t`: Parameter | Krümmung `κ`; `0` bei verschwindender Geschwindigkeit | – |
| `SplineCurvature2D.Projection project(double px, double py)` | Nächster Kurvenpunkt zu `(px, py)`. | `px`: x-Koordinate des Punkts<br>`py`: y-Koordinate des Punkts | Parameter `t*` und Abstand | – |

## `SplineCurvature2D.Projection`

```text
static final record SplineCurvature2D.Projection
```

Ergebnis einer Projektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `t` | `double` | Kurvenparameter des nächsten Punkts in `[0, 1]` |
| `distance` | `double` | euklidischer Abstand vom Punkt zur Kurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Projection(double t, double distance)` | – | `t`<br>`distance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double t()` | – | – | – | – |
| `double distance()` | – | – | – | – |

## `SplitMix64`

```text
final class SplitMix64
```

SplitMix64-Generator (Steele/Lea/Flood, `#4426`): ein `long`-Zustand, der pro Zug um das goldene Gamma wächst und über den bijektiven Finalisierer `mix64(long)` gemischt wird. Bitgenau auf jeder Plattform, allokationsfrei und Basis aller Seed-Ableitungen der Engine.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GOLDEN_GAMMA` | `long` | `-7046029254386353131` | Goldenes Gamma `0x9E3779B97F4A7C15`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitMix64(long seed)` | Erzeugt einen Generator. | `seed`: Startzustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long mix64(long z)` | SplitMix64-Finalisierer (bijektive 64-Bit-Mischfunktion, Variante 13 nach Stafford). | `z`: Eingabe | gemischter Wert | – |
| `long nextLong()` | Liefert den nächsten 64-Bit-Wert. | – | Zufallswert | – |
| `long state()` | Aktueller Zustand (zum Speichern). | – | Zustand | – |

## `SweptAabb2D`

```text
final class SweptAabb2D
```

Kontinuierliche Kollision bewegter achsenparalleler Boxen: exakter Zeitpunkt des ersten Kontakts (`#1103`). Die bewegte Box wird um die Halbgrößen des Ziels aufgeweitet (Minkowski-Summe); der Strahl vom Mittelpunkt mit der Verschiebung `v · dt` wird per Slab-Verfahren gegen die Box geschnitten. `t ∈ [0, 1]` ist der Anteil des Schritts bis zum Kontakt, die Normale zeigt aus dem getroffenen Ziel heraus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SweptAabb2D.Hit sweep(double movingX, double movingY, double movingHalfW, double movingHalfH, double dx, double dy, double staticX, double staticY, double staticHalfW, double staticHalfH)` | Erster Kontakt einer bewegten Box mit einer ruhenden Box im Schritt `dx, dy`. | `movingX`: Mittelpunkt x der bewegten Box<br>`movingY`: Mittelpunkt y der bewegten Box<br>`movingHalfW`: halbe Breite der bewegten Box (≥ 0)<br>`movingHalfH`: halbe Höhe der bewegten Box (≥ 0)<br>`dx`: Verschiebung in x während des Schritts<br>`dy`: Verschiebung in y während des Schritts<br>`staticX`: Mittelpunkt x der ruhenden Box<br>`staticY`: Mittelpunkt y der ruhenden Box<br>`staticHalfW`: halbe Breite der ruhenden Box (≥ 0)<br>`staticHalfH`: halbe Höhe der ruhenden Box (≥ 0) | Kontakt oder `null`, wenn der Schritt die Box nicht trifft | – |

## `SweptAabb2D.Hit`

```text
static final record SweptAabb2D.Hit
```

Erster Kontakt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `t` | `double` | Anteil des Schritts in `[0, 1]` |
| `nx` | `double` | x-Komponente der Kontaktnormale |
| `ny` | `double` | y-Komponente der Kontaktnormale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(double t, double nx, double ny)` | – | `t`<br>`nx`<br>`ny` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double t()` | – | – | – | – |
| `double nx()` | – | – | – | – |
| `double ny()` | – | – | – | – |

## `SymbolicExpr`

```text
sealed interface SymbolicExpr
```

Symbolische Ausdrücke mit Differentiation und Vereinfachung (`#1217`). Der Ausdrucksbaum ist unveränderlich. Die Konstruktorhelfer `add`, `mul` und `pow` falten Konstanten, entfernen neutrale Elemente und ziehen Konstanten nach vorn (`a·(3·t²)` wird `3·(a·t²)`). `derivative` liefert damit für `a·t³ + b·t² + c·t` direkt `3*a*t^2 + 2*b*t + c` als Baum. Die Erzeugung von JVM-Instruktionen aus dem Baum ist nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SymbolicExpr constant(double v)` | Konstante. | `v`: Wert | Konstantenknoten | – |
| `static SymbolicExpr var(String name)` | Variable. | `name`: Name | Variablenknoten | – |
| `static SymbolicExpr add(SymbolicExpr a, SymbolicExpr b)` | Summe mit Vereinfachung. | `a`: erster Summand<br>`b`: zweiter Summand | vereinfachte Summe | – |
| `static SymbolicExpr mul(SymbolicExpr a, SymbolicExpr b)` | Produkt mit Vereinfachung (Konstanten nach vorn, Produktkette abflachen). | `a`: erster Faktor<br>`b`: zweiter Faktor | vereinfachtes Produkt | – |
| `static SymbolicExpr pow(SymbolicExpr base, int n)` | Potenz mit Vereinfachung. | `base`: Basis<br>`n`: Exponent (nicht negativ) | vereinfachte Potenz | `IllegalArgumentException`: bei negativem Exponenten |
| `static SymbolicExpr derivative(SymbolicExpr e, String var)` | Ableitung nach `var`. | `e`: Ausdruck<br>`var`: Variablenname | vereinfachte Ableitung | – |
| `static double eval(SymbolicExpr e, Map<String, Double> env)` | Numerische Auswertung. | `e`: Ausdruck<br>`env`: Variablenwerte | Wert | `IllegalArgumentException`: bei unbelegter Variable |
| `static String format(SymbolicExpr e)` | Infix-Darstellung mit minimalen Klammern. | `e`: Ausdruck | Text | – |
| `static String factor(SymbolicExpr e)` | – | `e` | – | – |
| `static boolean isConst(SymbolicExpr e, double v)` | – | `e`<br>`v` | – | – |

## `SymbolicExpr.Add`

```text
static final record SymbolicExpr.Add implements SymbolicExpr
```

Summe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `SymbolicExpr` | linker Summand |
| `right` | `SymbolicExpr` | rechter Summand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Add(SymbolicExpr left, SymbolicExpr right)` | – | `left`<br>`right` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SymbolicExpr left()` | – | – | – | – |
| `SymbolicExpr right()` | – | – | – | – |

## `SymbolicExpr.Const`

```text
static final record SymbolicExpr.Const implements SymbolicExpr
```

Konstante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Const(double value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |

## `SymbolicExpr.Mul`

```text
static final record SymbolicExpr.Mul implements SymbolicExpr
```

Produkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `SymbolicExpr` | linker Faktor |
| `right` | `SymbolicExpr` | rechter Faktor |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mul(SymbolicExpr left, SymbolicExpr right)` | – | `left`<br>`right` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SymbolicExpr left()` | – | – | – | – |
| `SymbolicExpr right()` | – | – | – | – |

## `SymbolicExpr.Pow`

```text
static final record SymbolicExpr.Pow implements SymbolicExpr
```

Ganzzahlige Potenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `base` | `SymbolicExpr` | Basis |
| `exp` | `int` | Exponent (nicht negativ) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pow(SymbolicExpr base, int exp)` | – | `base`<br>`exp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SymbolicExpr base()` | – | – | – | – |
| `int exp()` | – | – | – | – |

## `SymbolicExpr.Var`

```text
static final record SymbolicExpr.Var implements SymbolicExpr
```

Variable.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Var(String name)` | – | `name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |

## `SymmetricEigen`

```text
final class SymmetricEigen
```

Eigenzerlegung reeller symmetrischer Matrizen mit dem zyklischen Jacobi-Verfahren (`#1746`, `#1747`). Die Eigenwerte werden absteigend sortiert; die Eigenvektoren sind die Spalten der Ergebnismatrix und bilden eine Orthonormalbasis. Das Verfahren ist für die kleinen Matrizen der Starrkörper- und Hüllenmathematik (3×3, 4×4) gedacht und allokiert nur das Ergebnis.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SymmetricEigen.Result decompose(double[][] matrix)` | Zerlegt eine symmetrische Matrix. | `matrix`: quadratische, symmetrische Matrix (wird nicht verändert) | Eigenwerte und Eigenvektoren | `IllegalArgumentException`: bei leerer oder nicht quadratischer Matrix |

## `SymmetricEigen.Result`

```text
static final record SymmetricEigen.Result
```

Ergebnis einer Eigenzerlegung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `values` | `double[]` | Eigenwerte, absteigend sortiert |
| `vectors` | `double[][]` | Eigenvektoren als Spalten: `vectors[i][k]` ist die `i`-te Komponente des `k`-ten Eigenvektors |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(double[] values, double[][] vectors)` | – | `values`<br>`vectors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] values()` | – | – | – | – |
| `double[][] vectors()` | – | – | – | – |

## `TrajectoryDistance2D`

```text
final class TrajectoryDistance2D
```

Dynamic Time Warping und diskrete Fréchet-Distanz zwischen 2D-Polylinien (`#1197`). Beide Maße vergleichen Pfadgeometrie unabhängig von der Ausführungsgeschwindigkeit: DTW über die kostenminimale monotone Zuordnung, Fréchet über die kleinste maximale Distanz einer monotonen Kopplung. Eingabe: Punkte als `x0, y0, x1, y1, …`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double dtw(double[] a, double[] b)` | Minimale kumulierte Kosten der DTW-Zuordnung (Summe euklidischer Distanzen). | `a`: Polylinie A<br>`b`: Polylinie B | kumulierte Kosten | `IllegalArgumentException`: bei leerer oder ungerader Eingabe |
| `static double discreteFrechet(double[] a, double[] b)` | Diskrete Fréchet-Distanz (Eiter und Mannila). | `a`: Polylinie A<br>`b`: Polylinie B | kleinste maximale Kopplungsdistanz | `IllegalArgumentException`: bei leerer oder ungerader Eingabe |

## `Transform2D`

```text
final class Transform2D
```

Mutable 2D transform state for Visual Novel sprites and scene-graph nodes. Supports Ren'Py-style positioning (`xpos`, `ypos`, `xanchor`, `yanchor`, optional `xalign`/`yalign`), scaling (`zoom`, `xzoom`, `yzoom`), rotation in degrees, opacity, blur radius, premultiplied-alpha `ColorMatrix4f`, crop rectangle, and mouse-parallax weights.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transform2D()` | Creates a `Transform2D` initialized with neutral defaults (`zoom=1`, `alpha=1`, `xalign=NaN`, `yalign=NaN`, identity color matrix). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float getXpos()` | Returns the X position in logical pixels. | – | X position in logical pixels (used when `xalign` is `NaN`) | – |
| `Transform2D setXpos(float xpos)` | Sets the X position in logical pixels. | `xpos`: X position | `this` for fluent chaining | – |
| `float getYpos()` | Returns the Y position in logical pixels. | – | Y position in logical pixels (used when `yalign` is `NaN`) | – |
| `Transform2D setYpos(float ypos)` | Sets the Y position in logical pixels. | `ypos`: Y position | `this` for fluent chaining | – |
| `float getXanchor()` | Returns the normalized horizontal anchor. | – | normalized horizontal anchor (`0`=left, `0.5`=center, `1`=right) | – |
| `Transform2D setXanchor(float xanchor)` | Sets the normalized horizontal anchor. | `xanchor`: horizontal anchor | `this` for fluent chaining | – |
| `float getYanchor()` | Returns the normalized vertical anchor. | – | normalized vertical anchor (`0`=top, `0.5`=center, `1`=bottom) | – |
| `Transform2D setYanchor(float yanchor)` | Sets the normalized vertical anchor. | `yanchor`: vertical anchor | `this` for fluent chaining | – |
| `float getXalign()` | Returns the horizontal alignment. | – | horizontal alignment in `[0, 1]` or `Float#NaN` if unset | – |
| `Transform2D setXalign(float xalign)` | Sets horizontal alignment within the container (`Float#NaN` to unset). When set, overrides `xpos` and `xanchor` during bounds resolution. | `xalign`: horizontal alignment or `Float.NaN` | `this` for fluent chaining | – |
| `boolean hasXalign()` | Returns whether horizontal alignment is set. | – | `true` if `xalign` is set (not `NaN`) | – |
| `float getYalign()` | Returns the vertical alignment. | – | vertical alignment in `[0, 1]` or `Float#NaN` if unset | – |
| `Transform2D setYalign(float yalign)` | Sets vertical alignment within the container (`Float#NaN` to unset). When set, overrides `ypos` and `yanchor` during bounds resolution. | `yalign`: vertical alignment or `Float.NaN` | `this` for fluent chaining | – |
| `boolean hasYalign()` | Returns whether vertical alignment is set. | – | `true` if `yalign` is set (not `NaN`) | – |
| `float getZoom()` | Returns the uniform zoom factor. | – | uniform zoom factor | – |
| `Transform2D setZoom(float zoom)` | Sets the uniform zoom factor. | `zoom`: uniform scale multiplier | `this` for fluent chaining | – |
| `float getXzoom()` | Returns the horizontal zoom multiplier. | – | horizontal zoom multiplier (negative values mirror horizontally) | – |
| `Transform2D setXzoom(float xzoom)` | Sets the horizontal zoom multiplier. | `xzoom`: horizontal scale multiplier | `this` for fluent chaining | – |
| `float getYzoom()` | Returns the vertical zoom multiplier. | – | vertical zoom multiplier (negative values mirror vertically) | – |
| `Transform2D setYzoom(float yzoom)` | Sets the vertical zoom multiplier. | `yzoom`: vertical scale multiplier | `this` for fluent chaining | – |
| `float getRotate()` | Returns the rotation angle in degrees. | – | rotation angle in degrees | – |
| `Transform2D setRotate(float rotate)` | Sets rotation in degrees. | `rotate`: clockwise angle in degrees | `this` for fluent chaining | – |
| `float getAlpha()` | Returns the opacity alpha multiplier. | – | opacity alpha multiplier | – |
| `Transform2D setAlpha(float alpha)` | Sets the opacity alpha multiplier. | `alpha`: opacity factor | `this` for fluent chaining | – |
| `float getBlur()` | Returns the blur radius in pixels. | – | blur radius in pixels | – |
| `Transform2D setBlur(float blur)` | Sets the blur radius (negative or non-finite values are clamped to `0.0f`). | `blur`: blur radius in pixels | `this` for fluent chaining | – |
| `ColorMatrix4f getColorMatrix()` | Returns the 4x4 color transformation matrix. | – | non-null 4x4 color transformation matrix | – |
| `Transform2D setColorMatrix(ColorMatrix4f colorMatrix)` | Sets the 4x4 color transformation matrix (must be non-null). | `colorMatrix`: color matrix (non-null) | `this` for fluent chaining | – |
| `Rect2f getCrop()` | Returns the optional crop rectangle. | – | optional crop rectangle in source pixel coordinates, or `null` if uncropped | – |
| `Transform2D setCrop(Rect2f crop)` | Sets the optional crop rectangle (may be `null`). | `crop`: crop rectangle or `null` | `this` for fluent chaining | – |
| `float getParallaxX()` | Returns the horizontal mouse-parallax factor. | – | horizontal mouse-parallax factor | – |
| `Transform2D setParallaxX(float parallaxX)` | Sets the horizontal mouse-parallax factor. | `parallaxX`: horizontal parallax factor | `this` for fluent chaining | – |
| `float getParallaxY()` | Returns the vertical mouse-parallax factor. | – | vertical mouse-parallax factor | – |
| `Transform2D setParallaxY(float parallaxY)` | Sets the vertical mouse-parallax factor. | `parallaxY`: vertical parallax factor | `this` for fluent chaining | – |
| `Transform2D copy()` | Returns an independent deep copy of this `Transform2D`. | – | cloned transform state | – |
| `Transform2D lerpTo(Transform2D target, float t)` | Returns a new `Transform2D` linearly interpolated between `this` (at `t = 0`) and `target` (at `t = 1`). | `target`: target transform state (non-null)<br>`t`: interpolation progress | interpolated `Transform2D` | – |
| `Rect2f resolveBounds(float width, float height, float containerWidth, float containerHeight)` | Resolves the axis-aligned screen/container bounding box for a displayable of size `(width, height)` placed inside a container of size `(containerWidth, containerHeight)`. If `crop` is non-null, its dimensions replace `(width, height)` before scaling by `zoom * \|xzoom\|` and `zoom * \|yzoom\|`. If `xalign` (or `yalign`) is set, it positions the scaled bounds at `align * (containerDim - scaledDim)`; otherwise `pos - anchor * scaledDim` is used. | `width`: unscaled source width<br>`height`: unscaled source height<br>`containerWidth`: container width in logical pixels<br>`containerHeight`: container height in logical pixels | resolved bounding `Rect2f` | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `Vec2f`

```text
final record Vec2f
```

Immutable 2D vector with single-precision floating-point components.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | horizontal component |
| `y` | `float` | vertical component |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ZERO` | `Vec2f` | – | Zero vector `(0, 0)`. |
| `ONE` | `Vec2f` | – | Unit vector `(1, 1)`. |
| `HALF` | `Vec2f` | – | Half vector `(0.5, 0.5)`, commonly used for centered anchors. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vec2f(float x, float y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f add(Vec2f other)` | Returns the component-wise sum `this + other`. | `other`: vector to add (non-null) | resulting vector | – |
| `Vec2f sub(Vec2f other)` | Returns the component-wise difference `this - other`. | `other`: vector to subtract (non-null) | resulting vector | – |
| `Vec2f scale(float factor)` | Returns this vector scaled uniformly by `factor`. | `factor`: scalar multiplier | scaled vector | – |
| `Vec2f lerp(Vec2f target, float t)` | Linearly interpolates between `this` (at `t = 0`) and `target` (at `t = 1`). | `target`: target vector (non-null)<br>`t`: interpolation factor | interpolated vector | – |
| `float length()` | Returns the Euclidean length (magnitude) of this vector. | – | `sqrt(x^2 + y^2)` | – |
| `float distance(Vec2f other)` | Returns the Euclidean distance from this vector to `other`. | `other`: target point (non-null) | distance between `this` and `other` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |

## `Vec3`

```text
final record Vec3
```

Unveränderlicher, deterministischer 3D-Vektor mit doppelter Genauigkeit (`#3627`). Alle Operationen sind IEEE-754-konform und FMA-frei formuliert: Es werden ausschließlich einzelne Multiplikationen und Additionen in fester Auswertungsreihenfolge verwendet (kein `Math.fma`). Da Java seit Version 17 durchgängig `strictfp`-Semantik besitzt, liefern identische Eingaben auf jeder JVM und Plattform bitidentische Ergebnisse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | x-Komponente |
| `y` | `double` | y-Komponente |
| `z` | `double` | z-Komponente |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ZERO` | `Vec3` | – | Nullvektor. |
| `UNIT_X` | `Vec3` | – | Einheitsvektor entlang x. |
| `UNIT_Y` | `Vec3` | – | Einheitsvektor entlang y. |
| `UNIT_Z` | `Vec3` | – | Einheitsvektor entlang z. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vec3(double x, double y, double z)` | – | `x`<br>`y`<br>`z` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 add(Vec3 o)` | Komponentenweise Summe. | `o`: zweiter Summand | `this + o` | – |
| `Vec3 sub(Vec3 o)` | Komponentenweise Differenz. | `o`: Subtrahend | `this - o` | – |
| `Vec3 scale(double s)` | Skalierung mit einem Skalar. | `s`: Faktor | `this * s` | – |
| `Vec3 addScaled(Vec3 o, double s)` | Addiert einen skalierten Vektor (`this + o * s`), ohne FMA. | `o`: Vektor<br>`s`: Faktor | Ergebnisvektor | – |
| `Vec3 negate()` | Negation. | – | `-this` | – |
| `double dot(Vec3 o)` | Skalarprodukt. | `o`: zweiter Vektor | `this · o` | – |
| `Vec3 cross(Vec3 o)` | Kreuzprodukt. | `o`: zweiter Vektor | `this × o` | – |
| `double lengthSquared()` | Quadrierte Länge. | – | `\|this\|²` | – |
| `double length()` | Euklidische Länge. | – | `\|this\|` | – |
| `Vec3 normalize()` | Normiert den Vektor; der Nullvektor bleibt unverändert. | – | Einheitsvektor oder `ZERO` | – |
| `Vec3 lerp(Vec3 target, double t)` | Lineare Interpolation zwischen `this` (`t = 0`) und `target` (`t = 1`). | `target`: Zielvektor<br>`t`: Interpolationsfaktor | interpolierter Vektor | – |
| `double component(int axis)` | Liefert eine Komponente per Index. | `axis`: 0 = x, 1 = y, 2 = z | Komponentenwert | `IndexOutOfBoundsException`: bei ungültigem Index |
| `Vec3 anyPerpendicular()` | Liefert einen deterministisch gewählten, normierten Vektor senkrecht zu `this`. | – | Einheitsvektor orthogonal zu `this` (für den Nullvektor `UNIT_X`) | – |
| `boolean isFinite()` | Prüft, ob alle Komponenten endlich sind (kein NaN, keine Unendlichkeit). | – | `true`, wenn alle Komponenten endlich sind | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |

## `VisibilityMesh2D`

```text
final class VisibilityMesh2D
```

Sichtbarkeitspolygon (Fächer) aus einer Lichtquelle und Liniensegment-Wänden (`#1534`). Für jeden Endpunkt wird je ein Strahl knapp davor und knapp dahinter sowie der Strahl genau auf den Endpunkt geschossen. Jeder Strahl liefert den nächsten Schnitt mit den Wänden. Die Schnittpunkte liegen winkelsortiert vor und bilden den Sichtbarkeitsfächer. Spitze Mauerecken werden dadurch exakt getroffen, ohne Rasterabtastung und ohne Zittern. Hinweis zur Laufzeit: Der Strahlschuss je Winkel ist linear in der Wandzahl, daher ist die Gesamtlaufzeit `O(N²)` mit `N` Wänden, nicht `O(N log N)`. Eine balancierte Sweep-Struktur ist noch offen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] compute(double ox, double oy, double[] walls)` | Berechnet den Sichtbarkeitsfächer. | `ox`: x-Koordinate der Lichtquelle<br>`oy`: y-Koordinate der Lichtquelle<br>`walls`: Wände als `[x1, y1, x2, y2, …]`, je vier Werte pro Segment | Fächerecken als `[x, y, …]` in aufsteigender Winkelreihenfolge; leer, wenn keine Wand existiert | `IllegalArgumentException`: bei unvollständigen Segmentwerten |

## `XpbdSoftBody2D`

```text
final class XpbdSoftBody2D
```

Position-Based-Dynamics-Solver nach XPBD (Macklin et al. 2016) für ein 2D-Stoffgitter (`#1617`). Der Stoff ist ein Gitter aus Massepunkten mit Abstandsbedingungen in Horizontale, Vertikale und Diagonale. Jede Bedingung hat eine Nachgiebigkeit `compliance`; die Iteration löst die Bedingungen über Lagrange-Multiplikatoren, unabhängig vom Zeitschritt. Die Klasse ist der CPU-Pfad. Offen: Biege- und Flächenerhaltungs-Bedingungen fehlen; der Compute-Shader-Pfad ist nicht umgesetzt, weil OpenGL 4.1 (Apple M3) keine Compute-Shader besitzt. Bedingungen werden nur als Abstände modelliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XpbdSoftBody2D(int cols, int rows, double spacing, double compliance)` | Erzeugt ein ruhendes Gitter mit `cols × rows` Punkten. | `cols`: Spaltenzahl, mindestens zwei<br>`rows`: Zeilenzahl, mindestens zwei<br>`spacing`: Abstand benachbarter Punkte in Ruhelage, positiv<br>`compliance`: Nachgiebigkeit der Abstandsbedingungen, nicht negativ | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pin(int col, int row)` | Fixiert einen Punkt (unendliche Masse). | `col`: Spalte<br>`row`: Zeile | – | `IllegalArgumentException`: bei ungültigen Indizes |
| `void unpin(int col, int row)` | Macht einen fixierten Punkt wieder beweglich. | `col`: Spalte<br>`row`: Zeile | – | `IllegalArgumentException`: bei ungültigen Indizes |
| `void step(double dt, int iterations)` | Führt einen Simulationsschritt aus. | `dt`: Zeitschritt in Sekunden, positiv<br>`iterations`: Anzahl der Solver-Iterationen, mindestens eins | – | `IllegalArgumentException`: bei ungültigem Zeitschritt oder Iterationszahl |
| `double[] position(int col, int row)` | Liefert die aktuelle Position eines Punkts. | `col`: Spalte<br>`row`: Zeile | `[x, y]` | `IllegalArgumentException`: bei ungültigen Indizes |
| `double maxStretch()` | Größte relative Dehnung über alle Abstandsbedingungen. | – | `max \|len/rest − 1\|` | – |
| `int constraintCount()` | Anzahl der Abstandsbedingungen. | – | Anzahl | – |

## `XpbdSystem3D`

```text
final class XpbdSystem3D
```

Zeitschritt-unabhängiger XPBD-Löser für Abstandsbedingungen in 3D (`#1818`). Seile, Haare, Stoffgitter und Brücken sind Mengen von Massepunkten mit Abstandsbedingungen. Jede Bedingung hat eine Nachgiebigkeit `α` (Compliance, Einheit m/N); der Löser verwendet `α̃ = α / dt²` und akkumulierte Lagrange-Multiplikatoren nach Macklin et al. (2016). Dadurch hängt das Ergebnis bei gleicher Steifigkeit nur wenig von der Schrittweite ab. Eine zehnfach größere Steifigkeit entspricht einer zehnfach kleineren Compliance. Nicht enthalten: Biege- und Flächenbedingungen, Kollisionen und ein GPU-Pfad.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XpbdSystem3D(int count, int maxConstraints)` | Erzeugt ein leeres System mit `count` Punkten. | `count`: Anzahl Massepunkte, positiv<br>`maxConstraints`: maximale Anzahl Abstandsbedingungen, nicht negativ | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setParticle(int i, Vec3 p, double inverse)` | Setzt Position und inverse Masse eines Punktes; inverse Masse `0` fixiert ihn. | `i`: Index<br>`p`: Position<br>`inverse`: inverse Masse, nicht negativ | – | – |
| `void addDistance(int a, int b, double restLength, double compliance)` | Fügt eine Abstandsbedingung hinzu. | `a`: erster Punkt<br>`b`: zweiter Punkt<br>`restLength`: Ruhelänge, positiv<br>`compliance`: Nachgiebigkeit `α ≥ 0` | – | `IllegalStateException`: wenn die Kapazität erschöpft ist |
| `void step(double dt, int iterations, Vec3 gravity)` | Ein Zeitschritt mit Gravitation. | `dt`: Zeitschritt in Sekunden, positiv<br>`iterations`: Anzahl Solver-Iterationen, mindestens 1<br>`gravity`: Beschleunigung | – | – |
| `Vec3 position(int i)` | Position eines Punktes. | `i`: Index | Position | – |
| `double maxStretch()` | Größter Verhältniswert `\|Länge\| / Ruhelänge` über alle Bedingungen. | – | Dehnung als Faktor, `1` ist entspannt | – |
| `double maxSpeed()` | Größte Geschwindigkeit eines beweglichen Punktes. | – | Betrag in m/s | – |
| `boolean isFinite()` | Prüft, ob alle Positionen und Geschwindigkeiten endlich sind. | – | `true`, wenn keine NaN oder Unendlich vorkommen | – |
