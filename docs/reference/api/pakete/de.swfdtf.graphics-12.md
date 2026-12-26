# `de.swfdtf.graphics`: SkeletonRetargeter.Limb bis StyledTextLayout.TextLine

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SkeletonRetargeter.Limb`

```text
static final record SkeletonRetargeter.Limb
```

Eine Gliedmaße in Bone-Namen des Quellskeletts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `upper` | `String` | Oberschenkel bzw. Oberarm |
| `lower` | `String` | Unterschenkel bzw. Unterarm |
| `end` | `String` | Fuß bzw. Hand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Limb(String upper, String lower, String end)` | – | `upper`<br>`lower`<br>`end` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String upper()` | – | – | – | – |
| `String lower()` | – | – | – | – |
| `String end()` | – | – | – | – |

## `SkidDynamics2D`

```text
final class SkidDynamics2D
```

Rutsch- und Skidding-Vektorsteuerung für Eis-Rennen und Curling (`#1185`). Die Quergeschwindigkeit zur Blickrichtung klingt mit geringem Seitenhalt exponentiell ab, die Längsgeschwindigkeit bleibt erhalten. Der Driftwinkel ist der Winkel zwischen Geschwindigkeit und Blickrichtung. Stöße zwischen Scheiben übertragen die Geschwindigkeitskomponenten entlang der Stoßnormalen nach dem elastischen Stoßgesetz; bei gleichen Massen tauschen beide Partner diese Komponenten exakt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] applyLateralGrip(double vx, double vy, double headingX, double headingY, double gripPerSecond, double dt, double[] out)` | Wendet den seitlichen Halt auf eine Geschwindigkeit an. | `vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`headingX`: Blickrichtung X, Einheitsvektor<br>`headingY`: Blickrichtung Y, Einheitsvektor<br>`gripPerSecond`: Seitenhalt pro Sekunde, nicht negativ; größer bedeutet weniger Rutschen<br>`dt`: Schrittweite in Sekunden, nicht negativ<br>`out`: Ziel für `vx, vy`; wird neu angelegt, wenn null | neue Geschwindigkeit als Feld `vx, vy` | – |
| `static double driftAngle(double vx, double vy, double headingX, double headingY)` | Liefert den Driftwinkel zwischen Geschwindigkeit und Blickrichtung. | `vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`headingX`: Blickrichtung X, Einheitsvektor<br>`headingY`: Blickrichtung Y, Einheitsvektor | Winkel in Radiant aus `[0, π]`; `0` bei ruhender Geschwindigkeit | – |
| `static void elasticCollision(double[] va, double[] vb, double massA, double massB, double nx, double ny)` | Elastischer Stoß zweier Scheiben entlang einer Normalen; die Geschwindigkeiten werden in place verändert. | `va`: Geschwindigkeit der ersten Scheibe als `vx, vy`<br>`vb`: Geschwindigkeit der zweiten Scheibe als `vx, vy`<br>`massA`: Masse der ersten Scheibe, positiv<br>`massB`: Masse der zweiten Scheibe, positiv<br>`nx`: Stoßnormale X, von A nach B<br>`ny`: Stoßnormale Y, von A nach B | – | `IllegalArgumentException`: bei nicht positiven Massen oder Nullnormale |

## `SkinnedMesh2D`

```text
final class SkinnedMesh2D
```

2D-Skeletal-Mesh-Skinning (`#1437`): gewichtetes Dreiecksnetz mit bis zu `{@value #MAX_BONES_PER_VERTEX}` Knochen je Vertex, wahlweise per Linear-Blend-Skinning (LBS) oder per Dual-Quaternion-Blending (DQB). LBS mittelt die Knochenmatrizen. Bei Gelenkdrehungen um bis zu 180° schrumpft der Querschnitt dadurch bis auf 0 (Candy-Wrapper-Kollaps, gewichtete Summe von `R(0)` und `R(180°)` ist `0`). DQB blendet die starren Bewegungen als Dual-Quaternionen (`DualQuatSkinning`, Rotation um die z-Achse) und erhält die Querschnittsbreite exakt, weil jeder Vertex eine echte starre Bewegung erfährt. Skalierungen kann DQB nicht darstellen; Knochen werden deshalb als starre Transformationen `Rigid2D` (Winkel + Translation) übergeben. Die Skinning-Transformation je Knochen ist `Pose · inverse(Bind)`; in der Bindepose bleibt das Netz unverändert. Die Berechnung läuft ohne GL-Kontext (Headless).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BONES_PER_VERTEX` | `int` | `4` | Maximale Zahl gewichteter Knochen je Vertex. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkinnedMesh2D(float[] restXy, int[] boneIndices, float[] weights, int[] triangles, SkinnedMesh2D.Rigid2D[] bindPose)` | Erzeugt das Mesh. | `restXy`: Ruhepositionen, `2 · n` Werte (`x, y` je Vertex)<br>`boneIndices`: Knochenindizes, `4 · n` Werte (Gewicht `0` ignoriert den Slot)<br>`weights`: Gewichte, `4 · n` Werte (werden je Vertex auf Summe `1` normiert)<br>`triangles`: Dreiecksindizes (Vielfaches von 3)<br>`bindPose`: Knochentransformationen der Bindepose (Länge = Knochenzahl) | `IllegalArgumentException`: bei inkonsistenten Längen, ungültigen Indizes oder Vertices ohne Gewicht |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Liefert die Vertexzahl. | – | Anzahl Vertices | – |
| `int triangleCount()` | Liefert die Dreieckszahl. | – | Anzahl Dreiecke | – |
| `int boneCount()` | Liefert die Knochenzahl der Bindepose. | – | Anzahl Knochen | – |
| `int[] triangles()` | Liefert die Dreiecksindizes (Kopie). | – | Indizes | – |
| `float[] skin(SkinnedMesh2D.Rigid2D[] pose, SkinnedMesh2D.Mode mode, float[] out)` | Berechnet die Positionen der gehäuteten Vertices. | `pose`: Welttransformationen der Knochen in Bindepose-Reihenfolge<br>`mode`: Skinning-Verfahren<br>`out`: Zielarray (`2 · n` Werte) oder `null` für ein neues Array | `out` | `IllegalArgumentException`: wenn `pose` nicht zur Knochenzahl passt |
| `double area(float[] positions)` | Summe der Dreiecksflächen (Beträge) eines Positionsarrays dieses Meshes. | `positions`: `2 · n` Positionen | Fläche | – |
| `double signedArea(float[] positions)` | Summe der vorzeichenbehafteten Dreiecksflächen (kippende Dreiecke ziehen ab). | `positions`: `2 · n` Positionen | vorzeichenbehaftete Fläche | – |
| `static SkinnedMesh2D.Rigid2D[] rigidPose(Skeleton2D skeleton)` | Liest die starren Knochen-Welttransformationen eines Skeletts (Reihenfolge von `Skeleton2D#bones()`). Skalierung der Weltmatrix wird verworfen, nur Drehung und Translation bleiben. | `skeleton`: aktualisiertes Skelett (`Skeleton2D#update()`) | Transformationen je Knochen | – |

## `SkinnedMesh2D.Mode`

```text
static final enum SkinnedMesh2D.Mode
```

Skinning-Verfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR_BLEND` | Linear-Blend-Skinning (gewichtete Matrixsumme, Candy-Wrapper-anfällig). |
| `DUAL_QUATERNION` | Dual-Quaternion-Blending (volumenerhaltend bei Verdrehung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SkinnedMesh2D.Mode[] values()` | – | – | – | – |
| `static SkinnedMesh2D.Mode valueOf(String name)` | – | `name` | – | – |

## `SkinnedMesh2D.Rigid2D`

```text
static final record SkinnedMesh2D.Rigid2D
```

Starre 2D-Transformation: erst Drehung um den Ursprung, dann Verschiebung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `angle` | `double` | Drehwinkel in Radiant (gegen den Uhrzeigersinn) |
| `tx` | `double` | Verschiebung x |
| `ty` | `double` | Verschiebung y |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY` | `SkinnedMesh2D.Rigid2D` | – | Identität. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rigid2D(double angle, double tx, double ty)` | – | `angle`<br>`tx`<br>`ty` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SkinnedMesh2D.Rigid2D compose(SkinnedMesh2D.Rigid2D inner)` | Hintereinanderausführung: erst `inner`, dann `this`. | `inner`: zuerst angewandte Transformation | `this ∘ inner` | – |
| `SkinnedMesh2D.Rigid2D inverse()` | Inverse Transformation. | – | `this⁻¹` | – |
| `double[] apply(double x, double y, double[] out)` | Wendet die Transformation auf einen Punkt an. | `x`: Punkt x<br>`y`: Punkt y<br>`out`: Zielarray mit mindestens zwei Einträgen | `out` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double angle()` | – | – | – | – |
| `double tx()` | – | – | – | – |
| `double ty()` | – | – | – | – |

## `SkyCelestial`

```text
final class SkyCelestial
```

Himmelsmodell für den Nachthimmel (`#1772`, CPU): Polarstern-Höhe und -Azimut aus Breitengrad, Datum und Uhrzeit sowie die Mondphase als Beleuchtungsanteil. Die Winkel gelten im Horizontsystem (Azimut von Nord über Ost).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `POLARIS_RA_DEG` | `double` | `37.9546` | Rektaszension des Polarsterns in Grad (Epoche J2000). |
| `POLARIS_DEC_DEG` | `double` | `89.2641` | Deklination des Polarsterns in Grad (Epoche J2000). |
| `SYNODIC_MONTH_DAYS` | `double` | `29.530588853` | Mittlere synodische Monatslänge in Tagen. |
| `NEW_MOON_EPOCH_JD` | `double` | `2451550.1` | Julianisches Datum eines Neumonds (6. Januar 2000), Referenz für die Mondphase. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double julianDate(int year, int month, int day, int hour, int minute)` | Berechnet das julianische Datum (UT) eines gregorianischen Datums. | `year`: Jahr<br>`month`: Monat `1..12`<br>`day`: Tag `1..31`<br>`hour`: Stunde `0..23`<br>`minute`: Minute `0..59` | julianisches Datum | – |
| `static double localSiderealDeg(double jd, double longitudeDeg)` | Berechnet die lokale Sternzeit. | `jd`: julianisches Datum (UT)<br>`longitudeDeg`: geografische Länge in Grad, Osten positiv | lokale Sternzeit in Grad, normiert auf `[0, 360)` | – |
| `static SkyCelestial.AltAz toHorizontal(double raDeg, double decDeg, double latDeg, double lstDeg)` | Wandelt äquatoriale Koordinaten in Horizontkoordinaten um. | `raDeg`: Rektaszension in Grad<br>`decDeg`: Deklination in Grad<br>`latDeg`: Beobachterbreite in Grad<br>`lstDeg`: lokale Sternzeit in Grad | Höhe und Azimut | – |
| `static SkyCelestial.AltAz polaris(double latDeg, double lonDeg, double jd)` | Berechnet Höhe und Azimut des Polarsterns für Breite, Länge und Zeitpunkt. | `latDeg`: Beobachterbreite in Grad<br>`lonDeg`: geografische Länge in Grad, Osten positiv<br>`jd`: julianisches Datum (UT) | Horizontkoordinaten des Polarsterns | – |
| `static double moonAgeDays(double jd)` | Liefert das Mondalter seit dem Referenz-Neumond. | `jd`: julianisches Datum (UT) | Alter in Tagen, normiert auf `[0, SYNODIC_MONTH_DAYS)` | – |
| `static double moonIllumination(double jd)` | Liefert den beleuchteten Mondanteil: `0` bei Neumond, `1` bei Vollmond. | `jd`: julianisches Datum (UT) | Beleuchtungsanteil in `[0, 1]` | – |

## `SkyCelestial.AltAz`

```text
static final record SkyCelestial.AltAz
```

Horizontkoordinaten eines Himmelskörpers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `altitudeDeg` | `double` | Höhe über dem Horizont in Grad |
| `azimuthDeg` | `double` | Azimut von Nord über Ost in Grad, normiert auf `[0, 360)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AltAz(double altitudeDeg, double azimuthDeg)` | – | `altitudeDeg`<br>`azimuthDeg` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double altitudeDeg()` | – | – | – | – |
| `double azimuthDeg()` | – | – | – | – |

## `SlopeMover2D`

```text
final class SlopeMover2D
```

Kinematische Slope-Normal-Projektion und Step-Up-Treppenlogik für 2D-Läufer (`#1048`). Die gewünschte Horizontalgeschwindigkeit wird entlang der Boden-Tangente projiziert, sodass die Horizontalkomponente konstant bleibt (die Vertikalkomponente ist `vx * tan(Neigung)`). Der Läufer wird bei Bergauf- und Bergabbewegung auf die Bodenhöhe gebunden (Ground-Snapping) und hebt daher auf Schrägen bis `maxSlopeDeg` nicht ab. Höhensprünge bis `stepHeight` (Stufen) werden ohne Sprung überwunden; höhere Kanten und steilere Schrägen blockieren, ein Abbruch nach unten, der die Stufenhöhe übersteigt, geht in einen freien Fall über.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SlopeMover2D(SlopeMover2D.Ground2D ground, double maxSlopeDeg, double stepHeight, double gravity, double startX)` | Erzeugt einen Läufer. | `ground`: Gelände<br>`maxSlopeDeg`: größte begehbare Neigung in Grad (`0..89`)<br>`stepHeight`: größte überwindbare Stufenhöhe (nicht negativ)<br>`gravity`: Fallbeschleunigung (positiv, nach unten) für Abbrüche<br>`startX`: Startposition x (der Läufer wird auf den Boden gesetzt) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Liefert die aktuelle Horizontalposition. | – | x | – |
| `double y()` | Liefert die aktuelle Höhe. | – | y | – |
| `boolean isGrounded()` | Liefert, ob der Läufer auf dem Boden steht. | – | `true` bei Bodenkontakt | – |
| `SlopeMover2D.Step step(double desiredVx, double dt)` | Führt einen Bewegungsschritt aus. | `desiredVx`: gewünschte Horizontalgeschwindigkeit (vorzeichenbehaftet)<br>`dt`: Zeitschritt in Sekunden (positiv) | Ergebnis des Schritts | – |

## `SlopeMover2D.Ground2D`

```text
static interface SlopeMover2D.Ground2D
```

Bodenmodell: Höhe und Tangentensteigung (`dy/dx`) an einer x-Position.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double heightAt(double x)` | Liefert die Bodenhöhe. | `x`: Weltkoordinate | Höhe der Oberfläche bei `x` | – |
| `double slopeAt(double x)` | Liefert die Tangentensteigung `dy/dx` der Oberfläche. | `x`: Weltkoordinate | Steigung (positiv = ansteigend in +x) | – |

## `SlopeMover2D.PolylineGround2D`

```text
static final class SlopeMover2D.PolylineGround2D implements SlopeMover2D.Ground2D
```

Stückweise lineares Gelände aus aufsteigend sortierten Stützpunkten; Stufen sind Sprünge zwischen Segmenten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolylineGround2D(double... points)` | Erzeugt ein Polylinien-Gelände. Aufeinanderfolgende Punkte mit gleichem x bilden eine senkrechte Stufe. | `points`: verschränkte Punkte `x0, y0, x1, y1, …` mit nicht fallendem x (mindestens zwei) | `IllegalArgumentException`: bei ungültigen Punkten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double heightAt(double x)` | – | `x` | – | – |
| `double slopeAt(double x)` | – | `x` | – | – |

## `SlopeMover2D.Step`

```text
static final record SlopeMover2D.Step
```

Ergebnis eines Bewegungsschritts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | neue Horizontalposition |
| `y` | `double` | neue Höhe (Füße) |
| `velocityX` | `double` | tatsächliche Horizontalgeschwindigkeit dieses Schritts |
| `velocityY` | `double` | tatsächliche Vertikalgeschwindigkeit (Hangprojektion `vx * slope`, 0 bei Stufen) |
| `grounded` | `boolean` | `true`, wenn der Läufer auf dem Boden steht |
| `blocked` | `boolean` | `true`, wenn die Bewegung durch Wand/zu steile Schräge verhindert wurde |
| `stepped` | `boolean` | `true`, wenn in diesem Schritt eine Stufe überwunden wurde |
| `slopeDeg` | `double` | Neigung des Bodens unter dem Läufer in Grad (vorzeichenbehaftet) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(double x, double y, double velocityX, double velocityY, boolean grounded, boolean blocked, boolean stepped, double slopeDeg)` | – | `x`<br>`y`<br>`velocityX`<br>`velocityY`<br>`grounded`<br>`blocked`<br>`stepped`<br>`slopeDeg` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double velocityX()` | – | – | – | – |
| `double velocityY()` | – | – | – | – |
| `boolean grounded()` | – | – | – | – |
| `boolean blocked()` | – | – | – | – |
| `boolean stepped()` | – | – | – | – |
| `double slopeDeg()` | – | – | – | – |

## `SnowHeightSplat`

```text
final class SnowHeightSplat
```

4-Schicht-Terrain-Splatting mit Höhenmaske (`#1681`): Gras, Schnee, Fels und Matsch. Die RGBA-Splatmap trägt die Gewichte `R` = Gras, `G` = Schnee, `B` = Fels, `A` = Matsch. Gras, Fels und Matsch werden höhenbasiert gemischt (scharfe Steinkanten). Schnee füllt danach von unten: Sein Gewicht ist ein Füllstand, der zuerst die Stellen mit kleinem Height-Channel (Fugen) bedeckt und erst bei höherem Füllstand die Steinkuppen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SNOW_EDGE` | `float` | `0.04` | Halbe Breite der Schneekante im Height-Channel. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2DArray uAlbedoHeight; uniform sampler2D uSplat; uniform vec2 uViewport; uniform float uDepth; uniform int uMode; out vec4 fragColor; void main() { vec2 uv = gl_FragCoord.xy / uViewport; vec4 s = texture(uSplat, uv); vec4 g = texture(uAlbedoHeight, vec3(uv, 0.0)); vec4 r = texture(uAlbedoHeight, vec3(uv, 2.0)); vec4 m = texture(uAlbedoHeight, vec3(uv, 3.0)); vec3 w = vec3(s.r, s.b, s.a); w /= max(w.x + w.y + w.z, 1e-5); vec3 a = vec3(g.a, r.a, m.a) + w; float top = max(max(w.x > 0.0 ? a.x : -1.0, w.y > 0.0 ? a.y : -1.0), w.z > 0.0 ? a.z : -1.0); vec3 b = max(a - top + uDepth, 0.0) * step(vec3(1e-6), w); b /= max(b.x + b.y + b.z, 1e-5); vec3 base = g.rgb * b.x + r.rgb * b.y + m.rgb * b.z; float ground = g.a * b.x + r.a * b.y + m.a * b.z; const float E = 0.04; float level = s.g * (1.0 + 2.0 * E) - E; float snow = 1.0 - smoothstep(level - E, level + E, ground); vec3 snowAlbedo = texture(uAlbedoHeight, vec3(uv, 1.0)).rgb; fragColor = uMode == 1 ? vec4(snow, snow, snow, 1.0) : vec4(mix(base, snowAlbedo, snow), 1.0); } "` | Fragment-Shader: `uAlbedoHeight` (Array mit 4 Ebenen in der Reihenfolge Gras, Schnee, Fels, Matsch; Höhe in `a`), `uSplat`, `uDepth`. `uMode` 1 liefert die Schneedeckung statt Albedo. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float snowCoverage(float snowWeight, float ground)` | Schneedeckung an einer Stelle (CPU-Referenz zum Shader). | `snowWeight`: Schneegewicht der Splatmap in `[0, 1]`<br>`ground`: Wert des Height-Channels in `[0, 1]` | Deckung in `[0, 1]` | – |

## `SocketKinematicEmitter`

```text
final class SocketKinematicEmitter
```

Partikel-Emitter, der an einen bewegten Socket (Knochen-Endpunkt oder Bahnpunkt) gebunden ist (Ziel `#1192`). Die Weltgeschwindigkeit des Ursprungs wird aus der Verschiebung zwischen zwei Frames abgeleitet (`v = Δp / dt`, Rückwärtsdifferenz). Im ersten Frame gibt es noch keine Verschiebung, daher ist die Geschwindigkeit dort 0. Neue Partikel erben diese Geschwindigkeit und erhalten zusätzlich die Ausstoßgeschwindigkeit. Die Ausstoßrichtung kann entlang einer Bahntangente als Normale gewählt werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SocketKinematicEmitter(int capacity)` | Erzeugt einen Emitter mit fester Partikelobergrenze. | `capacity`: maximale Partikelanzahl, muss größer als 0 sein | `IllegalArgumentException`: wenn `capacity` nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt, double x, double y)` | Aktualisiert die Socket-Position für den aktuellen Frame und leitet die Weltgeschwindigkeit ab. | `dt`: Frame-Zeit in Sekunden, muss größer als 0 sein<br>`x`: Socket-Position x in Weltkoordinaten<br>`y`: Socket-Position y in Weltkoordinaten | – | `IllegalArgumentException`: wenn `dt` nicht positiv ist |
| `void emit(int count, double dirX, double dirY, double speed)` | Emittiert Partikel in eine feste Richtung; die Richtung wird normiert. | `count`: Anzahl neuer Partikel<br>`dirX`: Richtung x, nicht normiert<br>`dirY`: Richtung y<br>`speed`: Ausstoßgeschwindigkeit relativ zum Socket | – | – |
| `void emitAlongTangent(int count, double tangentX, double tangentY, double speed)` | Emittiert Partikel senkrecht zur Bahntangente (Normale nach links, also `(-ty, tx)`). | `count`: Anzahl neuer Partikel<br>`tangentX`: Tangente der Bahn, x-Komponente<br>`tangentY`: Tangente der Bahn, y-Komponente<br>`speed`: Ausstoßgeschwindigkeit relativ zum Socket | – | – |
| `List<SocketKinematicEmitter.Particle> particles()` | Liefert die emittierten Partikel als unveränderliche Sicht. | – | Partikelliste | – |
| `void clear()` | Entfernt alle Partikel, behält aber den Socket-Zustand. | – | – | – |

## `SocketKinematicEmitter.Particle`

```text
static final record SocketKinematicEmitter.Particle
```

Ein emittiertes Partikel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position x |
| `y` | `double` | Position y |
| `vx` | `double` | Geschwindigkeit x, inklusive Socket-Geschwindigkeit |
| `vy` | `double` | Geschwindigkeit y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Particle(double x, double y, double vx, double vy)` | – | `x`<br>`y`<br>`vx`<br>`vy` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double vx()` | – | – | – | – |
| `double vy()` | – | – | – | – |

## `SoftBodyBlob2D`

```text
final class SoftBodyBlob2D
```

Weicher Blob aus einem geschlossenen Ring von Massepunkten mit Kantenfedern und idealem Gasdruck (`#1180`). Der Innendruck folgt dem idealen Gasgesetz `P = P0 * (A0 / A - 1)` mit Ausgangsfläche `A0`: Ist die Fläche durch Stauchung kleiner, drückt der Ring nach außen. Kantenfedern halten den Umfang, eine Dämpfung verhindert Aufschaukeln. Der Ring ist gegen den Uhrzeigersinn angeordnet, damit die Außennormalen nach außen zeigen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoftBodyBlob2D(int count, double centerX, double centerY, double radius, double pressureGain, double edgeStiffness, double damping)` | Erzeugt einen kreisförmigen Blob im Ruhezustand. | `count`: Anzahl der Ringpunkte, mindestens drei<br>`centerX`: Mittelpunkt X<br>`centerY`: Mittelpunkt Y<br>`radius`: Radius des Ausgangskreises, positiv<br>`pressureGain`: Druckverstärkung `P0`, nicht negativ<br>`edgeStiffness`: Federsteifigkeit der Kanten, positiv<br>`damping`: Geschwindigkeitsdämpfung, nicht negativ | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void compress(double areaFactor)` | Staucht den Blob gleichmäßig um seinen Schwerpunkt, sodass die Fläche auf `areaFactor * A0` sinkt. | `areaFactor`: Zielanteil der Ausgangsfläche in `(0, 1]` | – | `IllegalArgumentException`: wenn `areaFactor` außerhalb von `(0, 1]` liegt |
| `void step(double dt)` | Berechnet einen Simulationsschritt mit semi-implizitem Euler. | `dt`: Schrittweite in Sekunden, positiv | – | `IllegalArgumentException`: wenn `dt` nicht positiv ist |
| `double area()` | Liefert die aktuelle Fläche des geschlossenen Rings nach der Gaußschen Flächenformel. | – | Fläche | – |
| `double referenceArea()` | Liefert die Ausgangsfläche des Blobs. | – | Ausgangsfläche | – |
| `double x(int index)` | Liefert die X-Position eines Ringpunkts. | `index`: Ringindex | X-Koordinate | – |
| `double y(int index)` | Liefert die Y-Position eines Ringpunkts. | `index`: Ringindex | Y-Koordinate | – |

## `SolidWorld2D`

```text
interface SolidWorld2D
```

Kollisionsabfrage der 2D-Plattformer-Bausteine (`PlatformerMotor2D`, `LedgeMantleMachine2D`). Koordinaten sind Pixel, die Y-Achse zeigt nach unten. Berührung ohne Flächenüberlappung zählt nicht als Überlappung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean overlaps(double minX, double minY, double maxX, double maxY)` | Prüft, ob ein achsenparalleles Rechteck feste Geometrie überlappt. | `minX`: linke Kante<br>`minY`: obere Kante<br>`maxX`: rechte Kante<br>`maxY`: untere Kante | `true` bei positiver Überlappung | – |

## `SpaceTimePlanner`

```text
final class SpaceTimePlanner
```

Raumzeit-Pfadplanung (A\*-artige Suche über `(x, y, t)`) mit beweglichen Gefahrenzonen (Ziel `#1214`). Jede Aktion dauert einen Tick: `Move#WAIT` bleibt stehen, `Move#WALK` geht eine Zelle weit, `Move#SPRINT` zwei Zellen weit. Jede Bewegung wird entlang ihres gesamten kontinuierlichen Weges gegen die `Hazard` geprüft (Stützproben innerhalb des Ticks), nicht nur an den Tick-Grenzen. Da alle Aktionen gleich lang dauern, liefert die Breitensuche über die Zeitschichten die früheste Ankunft.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<List<SpaceTimePlanner.Step>> plan(int width, int height, int startX, int startY, int goalX, int goalY, int horizon, SpaceTimePlanner.Hazard hazard)` | Sucht den frühesten Pfad vom Start zum Ziel innerhalb des Zeithorizonts. | `width`: Gitterbreite in Zellen<br>`height`: Gitterhöhe in Zellen<br>`startX`: Startzelle x<br>`startY`: Startzelle y<br>`goalX`: Zielzelle x<br>`goalY`: Zielzelle y<br>`horizon`: maximale Anzahl Ticks<br>`hazard`: Gefahrenzonen | Schritte bis zum Ziel oder leer, wenn kein Pfad existiert | `IllegalArgumentException`: bei ungültigen Gittergrößen oder Positionen außerhalb des Gitters |

## `SpaceTimePlanner.Hazard`

```text
static interface SpaceTimePlanner.Hazard
```

Gefahrenzone, abhängig von Weltposition und Zeit.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean blocks(double px, double py, double t)` | Liefert `true`, wenn der Agent an dieser Stelle zur Zeit `t` getroffen würde. | `px`: Weltposition x<br>`py`: Weltposition y<br>`t`: Zeit in Ticks, kontinuierlich | `true` bei Treffer | – |

## `SpaceTimePlanner.Move`

```text
static final enum SpaceTimePlanner.Move
```

Art eines Schritts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAIT` | Stehen bleiben, eine Tick-Dauer. |
| `WALK` | Eine Zelle in Richtung, eine Tick-Dauer. |
| `SPRINT` | Zwei Zellen in Richtung, eine Tick-Dauer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpaceTimePlanner.Move[] values()` | – | – | – | – |
| `static SpaceTimePlanner.Move valueOf(String name)` | – | `name` | – | – |

## `SpaceTimePlanner.Step`

```text
static final record SpaceTimePlanner.Step
```

Ein Schritt des Plans.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `move` | `SpaceTimePlanner.Move` | Art des Schritts |
| `x` | `int` | Zelle x nach dem Schritt |
| `y` | `int` | Zelle y nach dem Schritt |
| `t` | `int` | Tick, zu dem die Zelle erreicht ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(SpaceTimePlanner.Move move, int x, int y, int t)` | – | `move`<br>`x`<br>`y`<br>`t` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SpaceTimePlanner.Move move()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int t()` | – | – | – | – |

## `SpanDisplayProjector`

```text
final class SpanDisplayProjector
```

Verteilt eine Panorama-Bühne über mehrere Displays mit konfigurierbarer Rahmen-Kompensation (`#1588`). Die Panorama-Koordinate läuft über alle Displays hinweg. Zwischen zwei Displays liegt ein physischer Rahmen (Bezel) der Breite `gap`. Ohne Kompensation belegt der Rahmen Panorama-Fläche: Ein Sprite, das im Rahmen liegt, ist unsichtbar, und beim Übergang überspringt die Bewegung genau die Rahmenbreite. Mit Kompensation (`compensateBezel = true`) entfällt die Lücke, und die Panorama-Koordinate läuft ohne Sprung weiter.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpanDisplayProjector(int[] widths, int[] gaps, boolean compensateBezel)` | Erzeugt einen Projektor für nebeneinander liegende Displays. | `widths`: Breite jedes Displays in Pixeln, alle positiv<br>`gaps`: Rahmenbreite zwischen Display `i` und `i+1`, nicht negativ, Länge `widths.length - 1`<br>`compensateBezel`: `true`, wenn der Rahmen aus der Panorama-Fläche herausgerechnet wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int panoramaWidth()` | Gesamtbreite der Panorama-Bühne in Panorama-Pixeln. | – | Breite | – |
| `Optional<SpanDisplayProjector.Position> project(int panoramaX)` | Ordnet eine Panorama-Koordinate einem Display zu. | `panoramaX`: Panorama-Koordinate, im Bereich `[0, panoramaWidth)` | Display-Index und lokale X-Koordinate, leer wenn die Position im Rahmen liegt | – |

## `SpanDisplayProjector.Position`

```text
static final record SpanDisplayProjector.Position
```

Sichtbare Position auf einem Display.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `display` | `int` | Index des Displays |
| `localX` | `int` | X-Koordinate innerhalb des Displays |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Position(int display, int localX)` | – | `display`<br>`localX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int display()` | – | – | – | – |
| `int localX()` | – | – | – | – |

## `SpecConstantVariantSet`

```text
final class SpecConstantVariantSet
```

Specialization-Constant-Permutationen (`#4641`): Ersetzt Präprozessor-Varianten (`#ifdef`, ein SPIR-V-Modul je Kombination) durch genau ein Modul mit `layout(constant_id = N) const`-Konstanten für Feature-Toggles wie Normal-Map, Alpha-Test und Schattenqualität. Die Variante entsteht erst bei der Pipeline-Erzeugung über `Specialization` (`VkSpecializationInfo`). Das Kompilieren läuft über den `ModuleCompiler`; ohne `glslang`/`shaderc` im Build liefert `SimulatedSpirvCompiler` eine zählende Referenz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpecConstantVariantSet(String name, List<SpecConstantVariantSet.Toggle> toggles, String body, SpecConstantVariantSet.ModuleCompiler compiler)` | Erzeugt eine Variantenmenge. | `name`: Shader-Name<br>`toggles`: Toggles (eindeutige Namen und `constant_id`)<br>`body`: GLSL-Körper (ab `void main()`), der die Toggles als Konstanten verwendet<br>`compiler`: Modul-Compiler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpecConstantVariantSet standardMaterial(SpecConstantVariantSet.ModuleCompiler compiler)` | Erzeugt die Variantenmenge des Standard-Materials: Normal-Map, Alpha-Test, Schattenqualität (4 Stufen), Emissive und Vertex-Farbe — 2·2·4·2·2 = 64 Präprozessor-Kombinationen. | `compiler`: Modul-Compiler | Variantenmenge | – |
| `static List<SpecConstantVariantSet.Toggle> standardMaterialToggles()` | Liefert die Toggles des Standard-Materials. | – | Toggle-Liste | – |
| `String source()` | Liefert die Quelle des einen Spezialisierungs-Moduls (ohne Präprozessor-Verzweigungen). | – | GLSL-Quelle | – |
| `long module()` | Liefert das (einmalig kompilierte) SPIR-V-Modul. | – | Modul-Handle | – |
| `int variantCount()` | Liefert die Zahl möglicher Toggle-Kombinationen (= Modulzahl der Präprozessor-Variante). | – | Produkt der Wertezahlen | – |
| `int compiledModuleCount()` | Zahl der mit diesem Satz erzeugten SPIR-V-Module. | – | 0 vor dem ersten Zugriff, danach 1 | – |
| `SpecConstantVariantSet.Specialization specialize(Map<String, Integer> values)` | Erzeugt (und cached) die Spezialisierung für eine Toggle-Belegung; fehlende Toggles sind 0/`false`. | `values`: Werte je Toggle-Name (Bool: 0/1) | Spezialisierung auf das eine Modul | `IllegalArgumentException`: bei unbekanntem Toggle oder Wert außerhalb des Bereichs |
| `List<Long> compileAllPreprocessorVariants(SpecConstantVariantSet.ModuleCompiler legacyCompiler)` | Baseline der alten Präprozessor-Strategie: kompiliert für jede Toggle-Kombination ein eigenes Modul. | `legacyCompiler`: Compiler (zählt die Module) | Handles aller Varianten-Module | – |
| `List<SpecConstantVariantSet.Toggle> toggles()` | Liefert die Toggles. | – | unveränderliche Liste | – |
| `int specializationCount()` | Zahl der erzeugten Spezialisierungen (Pipeline-Schlüssel). | – | Anzahl gecachter Spezialisierungen | – |

## `SpecConstantVariantSet.MapEntry`

```text
static final record SpecConstantVariantSet.MapEntry
```

Eintrag einer `VkSpecializationMapEntry`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `constantId` | `int` | `constant_id` |
| `offset` | `int` | Byte-Offset in den Daten |
| `size` | `int` | Größe in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MapEntry(int constantId, int offset, int size)` | – | `constantId`<br>`offset`<br>`size` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int constantId()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int size()` | – | – | – | – |

## `SpecConstantVariantSet.ModuleCompiler`

```text
static interface SpecConstantVariantSet.ModuleCompiler
```

Übersetzt GLSL zu einem SPIR-V-Modul.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long compile(String shaderName, String glslSource)` | Kompiliert eine Shader-Quelle. | `shaderName`: Name (für Diagnose)<br>`glslSource`: Vulkan-GLSL-Quelle | Handle des SPIR-V-Moduls | – |

## `SpecConstantVariantSet.Specialization`

```text
static final record SpecConstantVariantSet.Specialization
```

Pipeline-Spezialisierung (`VkSpecializationInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `long` | SPIR-V-Modul (immer dasselbe) |
| `entries` | `List<SpecConstantVariantSet.MapEntry>` | Map-Einträge |
| `data` | `byte[]` | Konstantenwerte (Little Endian, je 4 Bytes) |
| `values` | `Map<String, Integer>` | lesbare Werte je Toggle-Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Specialization(long module, List<SpecConstantVariantSet.MapEntry> entries, byte[] data, Map<String, Integer> values)` | – | `module`<br>`entries`<br>`data`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long module()` | – | – | – | – |
| `List<SpecConstantVariantSet.MapEntry> entries()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |
| `Map<String, Integer> values()` | – | – | – | – |

## `SpecConstantVariantSet.Toggle`

```text
static final record SpecConstantVariantSet.Toggle
```

Ein Feature-Toggle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | GLSL-Name der Konstante (z. B. `NORMAL_MAP`) |
| `constantId` | `int` | `constant_id` |
| `type` | `SpecConstantVariantSet.Type` | Typ |
| `valueCount` | `int` | Anzahl gültiger Werte (Bool: 2; Int: `0..valueCount-1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Toggle(String name, int constantId, SpecConstantVariantSet.Type type, int valueCount)` | Prüft die Felder. | `name`<br>`constantId`<br>`type`<br>`valueCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int constantId()` | – | – | – | – |
| `SpecConstantVariantSet.Type type()` | – | – | – | – |
| `int valueCount()` | – | – | – | – |

## `SpecConstantVariantSet.Type`

```text
static final enum SpecConstantVariantSet.Type
```

Typ einer Specialization-Konstante.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | `bool` (als `VkBool32`). |
| `INT` | `int`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpecConstantVariantSet.Type[] values()` | – | – | – | – |
| `static SpecConstantVariantSet.Type valueOf(String name)` | – | `name` | – | – |

## `SpecularOcclusion`

```text
final class SpecularOcclusion
```

Bent-Normal-Bake und Specular-Occlusion (`#1719`). Der Bake schießt kosinusgewichtete Strahlen über der Normale gegen die Verdecker; die Bent Normal ist die mittlere unverdeckte Richtung, die Sichtbarkeit der unverdeckte Anteil. Die Specular-Occlusion schneidet den Sichtkegel um die Bent Normal mit dem Glanzkegel um die Reflexionsrichtung; disjunkte Kegel ergeben `0`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"float specularOcclusion(vec3 bent, float visibility, vec3 refl, float roughness) { if (visibility <= 0.0) return 0.0; float cv = sqrt(max(1.0 - visibility, 0.0)); float cs = exp2(-3.32193 * roughness * roughness); float tv = acos(cv); float ts = acos(cs); float angle = acos(clamp(dot(normalize(bent), normalize(refl)), -1.0, 1.0)); float inside = clamp((1.0 - cv) / max(1.0 - cs, 1e-4), 0.0, 1.0); return inside * (1.0 - smoothstep(abs(tv - ts), tv + ts, angle)); } "` | GLSL-Funktion `specularOcclusion(bent, visibility, reflection, roughness)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpecularOcclusion.Sample bake(float[] triangles, Vector3f point, Vector3f normal, int rays)` | Backt einen Punkt. | `triangles`: Verdecker, je Dreieck neun Werte<br>`point`: Oberflächenpunkt<br>`normal`: Oberflächennormale<br>`rays`: Strahlanzahl | Bake-Ergebnis | – |
| `static float occlusion(SpecularOcclusion.Sample sample, Vector3f reflection, float roughness)` | CPU-Referenz der Specular-Occlusion. | `sample`: Bake-Ergebnis<br>`reflection`: Reflexionsrichtung<br>`roughness`: Rauheit | Faktor `0..1` | – |

## `SpecularOcclusion.Sample`

```text
static final record SpecularOcclusion.Sample
```

Ergebnis des Bakes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bentNormal` | `Vector3f` | normierte mittlere freie Richtung (Normale, wenn nichts frei ist) |
| `visibility` | `float` | freier Anteil `0..1` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(Vector3f bentNormal, float visibility)` | – | `bentNormal`<br>`visibility` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f bentNormal()` | – | – | – | – |
| `float visibility()` | – | – | – | – |

## `SpeedEnvelope`

```text
final class SpeedEnvelope
```

Geschwindigkeitsprofil mit Ease-Zonen entlang eines normierten Kurvenparameters `s in [0, 1]` (`#1078`). Jede Zone hat eine Zielgeschwindigkeit. Übergänge sind Rampen mit konstanter Beschleunigung, die vollständig in der schnelleren Zone liegen, sodass keine Zielgeschwindigkeit überschritten wird. Damit ist `v²` stückweise linear im Weg und die Gesamtdauer exakt berechenbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeedEnvelope(double pathLength, List<SpeedEnvelope.Zone> zones, double acceleration)` | Erzeugt ein Profil. | `pathLength`: Länge der Bahn (positiv)<br>`zones`: lückenlose Zonen von 0 bis 1<br>`acceleration`: Betrag der Rampenbeschleunigung (positiv) | `IllegalArgumentException`: bei ungültigen Werten oder lückenhaften Zonen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double totalDuration()` | Berechnete Gesamtdauer. | – | Sekunden | – |
| `double speedAt(double time)` | Geschwindigkeit zu einem Zeitpunkt. | `time`: Zeit in Sekunden, wird auf die Gesamtdauer geklemmt | Weglänge je Sekunde | – |
| `double positionAt(double time)` | Kurvenparameter zu einem Zeitpunkt. | `time`: Zeit in Sekunden, wird auf die Gesamtdauer geklemmt | `s in [0, 1]` | – |

## `SpeedEnvelope.Zone`

```text
static final record SpeedEnvelope.Zone
```

Zone mit Zielgeschwindigkeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `double` | Anfang in `s` |
| `to` | `double` | Ende in `s` |
| `speed` | `double` | Zielgeschwindigkeit in Weglänge je Sekunde (positiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zone(double from, double to, double speed)` | – | `from`<br>`to`<br>`speed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double from()` | – | – | – | – |
| `double to()` | – | – | – | – |
| `double speed()` | – | – | – | – |

## `SpeedLinesOverlay`

```text
final class SpeedLinesOverlay
```

Dynamischer Manga-Speedline-Generator (#1573), CPU-Referenz. Die Linien entstehen aus Polarkoordinaten-Noise um einen Fokuspunkt. Der Winkel wird in `lineCount` Sektoren geteilt, und jeder Sektor erhält pro radialem Band einen deterministischen Hash-Wert. Linien bleiben im Zentrum frei und blenden nach außen weich ein. Der Fokuspunkt folgt einem Ziel exponentiell geglättet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeedLinesOverlay(int width, int height, int lineCount, double innerRadius, double outerRadius, long seed)` | Erzeugt den Generator. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`lineCount`: Anzahl der Winkelsektoren für Linien (mindestens 8)<br>`innerRadius`: Radius, innerhalb dessen keine Linien gezeichnet werden<br>`outerRadius`: Radius, ab dem Linien voll sichtbar sind; größer als `innerRadius`<br>`seed`: Seed für das Linienmuster | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void follow(double targetX, double targetY, double smoothing)` | Bewegt den Fokus um einen Bruchteil der Strecke zum Ziel. | `targetX`: Zielposition x in Pixeln<br>`targetY`: Zielposition y in Pixeln<br>`smoothing`: Anteil der Strecke pro Schritt im Bereich (0, 1\] | – | `IllegalArgumentException`: bei nicht-endlichen Werten oder ungültigem Glättungsfaktor |
| `double focusX()` | Aktueller Fokus in x. | – | x-Koordinate in Pixeln | – |
| `double focusY()` | Aktueller Fokus in y. | – | y-Koordinate in Pixeln | – |
| `int[] render(int frame)` | Rendert das Overlay für einen Animationsschritt. Weiße Linien mit Alpha, sonst transparent. | `frame`: Animationsschritt; verschiebt die Linien radial | ARGB-Overlay gleicher Größe | – |

## `SphericalHarmonicsL2`

```text
final class SphericalHarmonicsL2
```

Vorberechnete Himmelsbeleuchtung mit Spherical Harmonics bis Ordnung 2 (`#1809`, CPU-Modell). Eine Himmelsstrahlung `L(ω)` wird über neun reelle SH-Basisfunktionen projiziert. Die Projektion nutzt eine deterministische Fibonacci-Abtastung der Kugel mit gleichen Flächengewichten `4π / N`. Die Irradianz für eine Normale `n` folgt aus der Faltung mit der Lambert-Kosinuskeule: Band `l` wird mit `A₀ = π`, `A₁ = 2π/3`, `A₂ = π/4` multipliziert. Die Farbe ist RGB, die Werte sind lineare Strahlungseinheiten. Es gibt keine Abschattung und keine GPU-Anbindung; Echtzeit-Zeitmessung ist nicht enthalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COEFFICIENTS` | `int` | `9` | Anzahl der SH-Koeffizienten bis Ordnung 2. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SphericalHarmonicsL2 project(SphericalHarmonicsL2.SkyFunction sky, int samples)` | Projiziert eine Himmelsstrahlung in neun SH-Koeffizienten je Farbkanal. | `sky`: Himmelsfunktion<br>`samples`: Anzahl der Abtastpunkte, größer als 0 | projizierte Beleuchtung | `IllegalArgumentException`: bei nicht positiver Abtastzahl |
| `double[] irradiance(double nx, double ny, double nz)` | Irradianz für eine Oberflächennormale, RGB. | `nx`: Normale x (wird normiert)<br>`ny`: Normale y<br>`nz`: Normale z | RGB-Irradianz als neues Array der Länge 3 | `IllegalArgumentException`: bei Nullvektor |

## `SphericalHarmonicsL2.SkyFunction`

```text
static interface SphericalHarmonicsL2.SkyFunction
```

Himmelsstrahlung als Funktion der Richtung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void radiance(double x, double y, double z, double[] rgbOut)` | Schreibt die lineare RGB-Strahlung für die Richtung in `rgbOut`. | `x`: Richtungs-x-Komponente, Einheitsvektor<br>`y`: Richtungs-y-Komponente, Einheitsvektor<br>`z`: Richtungs-z-Komponente, Einheitsvektor<br>`rgbOut`: Ausgabe mit Länge 3 für Rot, Grün, Blau | – | – |

## `SpineJsonImporter`

```text
final class SpineJsonImporter
```

Importer für Spine-Atlas-Dateien und Skeleton-JSON (#1563). Liest die Regionen eines `.atlas`-Textes (Seiten und `bounds`) sowie die Knochenhierarchie einer Skeleton-JSON. Die Welttransformation jedes Knochens wird aus Eltern- und Lokalwerten zusammengesetzt und als starre `SkinnedMesh2D.Rigid2D` ausgegeben. Gewichtete Mesh-Attachments und die Übernahme in `SkinnedMesh2D` sind noch nicht umgesetzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpineJsonImporter.Atlas parseAtlas(String text)` | Wertet den Text einer `.atlas`-Datei aus. Eine Zeile ohne Doppelpunkt ist ein Seitenname, wenn die nächste nichtleere Zeile mit `size:` beginnt, sonst ein Regionsname. Eine Region liefert `xy: x, y` und `size: w, h` oder alternativ `bounds: x,y,w,h`. Alle anderen `key: value`-Zeilen werden übergangen. | `text`: Dateiinhalt | ausgewertete Regionen | `IllegalArgumentException`: bei Region ohne Position, Größe oder mit ungültigen Zahlen |
| `static SpineJsonImporter.Skeleton parseSkeleton(String json)` | Wertet eine Skeleton-JSON aus und berechnet die Welttransformation jedes Knochens. Jeder Knochen hat `name`, optional `parent`, `x`, `y` und `rotation` in Grad. Ein Kind liegt damit bei Welt-Position `parent.world + R(parent.angle) * (x, y)`; Drehungen addieren sich. Eltern müssen vor ihren Kindern stehen. | `json`: Skeleton-JSON als Text | berechnete Knochen | `IllegalArgumentException`: bei fehlenden Pflichtfeldern oder unbekannten Eltern |

## `SpineJsonImporter.Atlas`

```text
static final record SpineJsonImporter.Atlas
```

Ergebnis der Atlas-Auswertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `regions` | `List<SpineJsonImporter.Region>` | Regionen in Dateireihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Atlas(List<SpineJsonImporter.Region> regions)` | – | `regions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<SpineJsonImporter.Region> regions()` | – | – | – | – |

## `SpineJsonImporter.Bone`

```text
static final record SpineJsonImporter.Bone
```

Welttransformation eines Knochens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Knochenname |
| `world` | `SkinnedMesh2D.Rigid2D` | starre Welttransformation (Drehung um den Ursprung, dann Verschiebung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bone(String name, SkinnedMesh2D.Rigid2D world)` | – | `name`<br>`world` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `SkinnedMesh2D.Rigid2D world()` | – | – | – | – |

## `SpineJsonImporter.Region`

```text
static final record SpineJsonImporter.Region
```

Eine Atlas-Region mit Position und Größe in der Seitentextur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Regionsname |
| `page` | `String` | Name der Seite, zu der die Region gehört |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Region(String name, String page, int x, int y, int width, int height)` | – | `name`<br>`page`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String page()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `SpineJsonImporter.Skeleton`

```text
static final record SpineJsonImporter.Skeleton
```

Ergebnis der Skeleton-Auswertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bones` | `List<SpineJsonImporter.Bone>` | Knochen in Dateireihenfolge mit Welttransformation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Skeleton(List<SpineJsonImporter.Bone> bones)` | – | `bones` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SkinnedMesh2D.Rigid2D[] bindPose()` | Liefert die Bind-Pose als Feld, in Knochenreihenfolge. | – | starre Transformationen aller Knochen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<SpineJsonImporter.Bone> bones()` | – | – | – | – |

## `SpirvReflector`

```text
final class SpirvReflector
```

SPIR-V-Reflection für Descriptor-Layouts (`#4640`): liest Descriptor-Bindings, Push-Constant-Ranges und Specialization-Constants direkt aus dem SPIR-V-Binärformat — ohne externe Bibliothek. Das Ergebnis (`Reflection`) lässt sich deterministisch als JSON ausgeben (`Reflection#toJson()`), sortiert nach `(set, binding)` bzw. Spec-ID. Die Stage-Masken entsprechen `VkShaderStageFlagBits`. Unterstützt werden Uniform-/Storage-Buffer, (kombinierte) Sampler/Images, Texel-Buffer, Input-Attachments und Acceleration-Structures sowie Arrays (Länge `0` = Runtime-Array/bindless).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STAGE_VERTEX` | `int` | `1` | `VK_SHADER_STAGE_VERTEX_BIT`. |
| `STAGE_FRAGMENT` | `int` | `16` | `VK_SHADER_STAGE_FRAGMENT_BIT`. |
| `STAGE_COMPUTE` | `int` | `32` | `VK_SHADER_STAGE_COMPUTE_BIT`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpirvReflector.Reflection reflect(byte[] spirv)` | Reflektiert ein Modul aus Bytes (Little-Endian, wie von `glslc` geschrieben). | `spirv`: SPIR-V-Binärdaten | Reflection | `SpirvFormatException`: bei ungültigem Modul |
| `static SpirvReflector.Reflection reflect(int[] words)` | Reflektiert ein Modul aus 32-Bit-Wörtern. | `words`: SPIR-V-Wörter inklusive Header | Reflection | `SpirvFormatException`: bei ungültigem Modul |

## `SpirvReflector.Binding`

```text
static final record SpirvReflector.Binding
```

Descriptor-Binding.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `set` | `int` | Descriptor-Set |
| `binding` | `int` | Binding-Nummer |
| `type` | `SpirvReflector.DescriptorType` | Descriptor-Typ |
| `count` | `int` | Array-Länge (`1` = kein Array, `0` = Runtime-Array) |
| `name` | `String` | Variablenname (bei anonymen Blöcken der Blockname) |
| `stages` | `int` | `VkShaderStageFlags` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binding(int set, int binding, SpirvReflector.DescriptorType type, int count, String name, int stages)` | – | `set`<br>`binding`<br>`type`<br>`count`<br>`name`<br>`stages` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int set()` | – | – | – | – |
| `int binding()` | – | – | – | – |
| `SpirvReflector.DescriptorType type()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int stages()` | – | – | – | – |

## `SpirvReflector.DescriptorType`

```text
static final enum SpirvReflector.DescriptorType
```

Descriptor-Typ (`VkDescriptorType`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAMPLER` | `VK_DESCRIPTOR_TYPE_SAMPLER`. |
| `COMBINED_IMAGE_SAMPLER` | `VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER`. |
| `SAMPLED_IMAGE` | `VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE`. |
| `STORAGE_IMAGE` | `VK_DESCRIPTOR_TYPE_STORAGE_IMAGE`. |
| `UNIFORM_TEXEL_BUFFER` | `VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER`. |
| `STORAGE_TEXEL_BUFFER` | `VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER`. |
| `UNIFORM_BUFFER` | `VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER`. |
| `STORAGE_BUFFER` | `VK_DESCRIPTOR_TYPE_STORAGE_BUFFER`. |
| `INPUT_ATTACHMENT` | `VK_DESCRIPTOR_TYPE_INPUT_ATTACHMENT`. |
| `ACCELERATION_STRUCTURE` | `VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpirvReflector.DescriptorType[] values()` | – | – | – | – |
| `static SpirvReflector.DescriptorType valueOf(String name)` | – | `name` | – | – |

## `SpirvReflector.PushConstantRange`

```text
static final record SpirvReflector.PushConstantRange
```

Push-Constant-Range (`VkPushConstantRange`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `int` | Start in Bytes |
| `size` | `int` | Größe in Bytes (auf 4 aufgerundet) |
| `stages` | `int` | `VkShaderStageFlags` |
| `name` | `String` | Name der Variablen bzw. des Blocks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PushConstantRange(int offset, int size, int stages, String name)` | – | `offset`<br>`size`<br>`stages`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int offset()` | – | – | – | – |
| `int size()` | – | – | – | – |
| `int stages()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `SpirvReflector.Reflection`

```text
static final record SpirvReflector.Reflection
```

Ergebnis der Reflection eines Moduls.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryPoints` | `List<String>` | Namen der Entry-Points |
| `stages` | `int` | Vereinigung der Stage-Masken aller Entry-Points |
| `bindings` | `List<SpirvReflector.Binding>` | Bindings sortiert nach `(set, binding)` |
| `pushConstants` | `List<SpirvReflector.PushConstantRange>` | Push-Constant-Ranges |
| `specConstants` | `List<SpirvReflector.SpecConstant>` | Specialization-Constants sortiert nach `constantId` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Reflection(List<String> entryPoints, int stages, List<SpirvReflector.Binding> bindings, List<SpirvReflector.PushConstantRange> pushConstants, List<SpirvReflector.SpecConstant> specConstants)` | Kopiert die Listen. | `entryPoints`: Entry-Points<br>`stages`: Stage-Maske<br>`bindings`: Bindings<br>`pushConstants`: Push-Constant-Ranges<br>`specConstants`: Specialization-Constants | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toJson()` | Gibt die Reflection als deterministisches JSON aus (stabile Schlüssel- und Listenreihenfolge). | – | JSON-Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> entryPoints()` | – | – | – | – |
| `int stages()` | – | – | – | – |
| `List<SpirvReflector.Binding> bindings()` | – | – | – | – |
| `List<SpirvReflector.PushConstantRange> pushConstants()` | – | – | – | – |
| `List<SpirvReflector.SpecConstant> specConstants()` | – | – | – | – |

## `SpirvReflector.SpecConstant`

```text
static final record SpirvReflector.SpecConstant
```

Specialization-Constant.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `constantId` | `int` | `SpecId` |
| `kind` | `SpirvReflector.SpecKind` | Skalartyp |
| `bitWidth` | `int` | Breite des Typs in Bits |
| `bits` | `long` | Standardwert als rohe Bits (bei `bool`: 0/1) |
| `name` | `String` | Name oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpecConstant(int constantId, SpirvReflector.SpecKind kind, int bitWidth, long bits, String name)` | – | `constantId`<br>`kind`<br>`bitWidth`<br>`bits`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object defaultValue()` | Liefert den Standardwert als Java-Objekt. | – | `Boolean`, `Integer`, `Long`, `Float` oder `Double` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int constantId()` | – | – | – | – |
| `SpirvReflector.SpecKind kind()` | – | – | – | – |
| `int bitWidth()` | – | – | – | – |
| `long bits()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `SpirvReflector.SpecKind`

```text
static final enum SpirvReflector.SpecKind
```

Skalartyp einer Specialization-Constant.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | `bool`. |
| `INT` | Vorzeichenbehaftete Ganzzahl. |
| `UINT` | Vorzeichenlose Ganzzahl. |
| `FLOAT` | Gleitkommazahl. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpirvReflector.SpecKind[] values()` | – | – | – | – |
| `static SpirvReflector.SpecKind valueOf(String name)` | – | `name` | – | – |

## `SpirvReflector.SpirvFormatException`

```text
static final class SpirvReflector.SpirvFormatException extends RuntimeException
```

Ungültiges oder nicht unterstütztes SPIR-V-Modul.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpirvFormatException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `SplinePath2D`

```text
final class SplinePath2D
```

Pfad aus kubischen Bézier-Segmenten für Bewegungs- und Kamerabahnen (`#1178`). Quadratische Segmente werden exakt in kubische überführt, Geraden als kubische Segmente mit Kontrollpunkten auf den Dritteln. Stützpunkte am Segmentanfang und -ende werden beim Sampling exakt übernommen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplinePath2D()` | Erzeugt einen leeren Pfad ohne Segmente. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void moveTo(double x, double y)` | Setzt den Startpunkt eines neuen Teilpfads ohne Segment. | `x`: X-Koordinate<br>`y`: Y-Koordinate | – | – |
| `void lineTo(double x, double y)` | Fügt eine Gerade vom aktuellen Punkt zu `(x, y)` hinzu. | `x`: Endpunkt X<br>`y`: Endpunkt Y | – | – |
| `void quadTo(double cx, double cy, double x, double y)` | Fügt ein quadratisches Bézier-Segment hinzu. | `cx`: Kontrollpunkt X<br>`cy`: Kontrollpunkt Y<br>`x`: Endpunkt X<br>`y`: Endpunkt Y | – | – |
| `void cubicTo(double c1x, double c1y, double c2x, double c2y, double x, double y)` | Fügt ein kubisches Bézier-Segment hinzu. | `c1x`: erster Kontrollpunkt X<br>`c1y`: erster Kontrollpunkt Y<br>`c2x`: zweiter Kontrollpunkt X<br>`c2y`: zweiter Kontrollpunkt Y<br>`x`: Endpunkt X<br>`y`: Endpunkt Y | – | – |
| `void close()` | Schließt den Teilpfad mit einer Geraden zum Startpunkt. | – | – | – |
| `int segmentCount()` | Liefert die Anzahl der Segmente. | – | Segmentanzahl | – |
| `double[] sample(int perSegment)` | Liefert die Stützpunkte jedes Segments als `x0, y0, ...` mit `perSegment` Abtastwerten je Segment. Der letzte Endpunkt wird zusätzlich angehängt. | `perSegment`: Abtastwerte pro Segment, mindestens eins | Punktfolge als `x, y`-Paare | `IllegalArgumentException`: wenn `perSegment` kleiner als eins ist |

## `SplinePathStitcher`

```text
final class SplinePathStitcher
```

Verknüpft gemischte Bezier-, Hermite- und B-Spline-Segmente zu einer Bahn und prüft die Übergänge (`#1077`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplinePathStitcher(List<PathSegment2D> segments)` | Erzeugt eine Bahn. | `segments`: Segmente in Laufrichtung (mindestens eines) | `IllegalArgumentException`: bei leerer Liste |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] point(double t)` | Punkt der Gesamtbahn; jedes Segment belegt den gleichen Parameteranteil. | `t`: Parameter in `[0, 1]` | `{x, y}` | – |
| `List<SplinePathStitcher.Finding> audit()` | Prüft alle Segmentgrenzen. Ein G0-Bruch überdeckt die höheren Stufen derselben Grenze, ein G1-Bruch den C2-Befund. | – | Befunde in Bahnreihenfolge | – |

## `SplinePathStitcher.Finding`

```text
static final record SplinePathStitcher.Finding
```

Befund an einer Segmentgrenze.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `joint` | `int` | Grenze zwischen Segment `joint` und `joint + 1` |
| `kind` | `SplinePathStitcher.Kind` | Art |
| `value` | `double` | Lücke (G0), Winkel in Grad (G1) oder Betrag der Differenz (C2) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(int joint, SplinePathStitcher.Kind kind, double value)` | – | `joint`<br>`kind`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int joint()` | – | – | – | – |
| `SplinePathStitcher.Kind kind()` | – | – | – | – |
| `double value()` | – | – | – | – |

## `SplinePathStitcher.Kind`

```text
static final enum SplinePathStitcher.Kind
```

Art eines Stetigkeitsbruchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `G0_DISCONTINUITY` | Die Segmente berühren sich nicht. |
| `G1_DISCONTINUITY` | Die Tangentenrichtungen weichen um mehr als 0,5° ab. |
| `C2_DISCONTINUITY` | Die zweiten Ableitungen weichen ab. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplinePathStitcher.Kind[] values()` | – | – | – | – |
| `static SplinePathStitcher.Kind valueOf(String name)` | – | `name` | – | – |

## `SplitSumIbl`

```text
final class SplitSumIbl
```

Split-Sum-PBR-IBL (`#1636`): GGX-importance-gesampelte Specular-Mipmaps und eine `RG16F`-DFG-Tabelle. Die Specular-Beleuchtung wird nach Karis in zwei Faktoren zerlegt: die vorgefilterte Umgebung (`PrefilteredCube`, Mip `m` entspricht Rauheit `m/(Mips-1)`) und die Integrationstabelle (`buildDfgLut`) mit Skalierung `A` und Bias `B` des Fresnel-Terms je `(N·V, Rauheit)`. Beides entsteht beim Start in reinem Java (Hammersley + GGX-Importance-Sampling). Reines Single-Scattering-GGX verliert bei hoher Rauheit Energie (Mikrofacetten-Mehrfachstreuung fehlt). Für energieerhaltendes IBL ergänzt `specular` deshalb die Mehrfachstreuung nach Fdez-Agüera: aus dem Richtungs-Albedo `Ess = A + B` und dem mittleren Fresnel `Favg` folgt der Zusatzterm `Fms·Ems`; im White-Furnace-Test (`F0 = 1`) ergibt die Summe exakt `1`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_LUT_SIZE` | `int` | `64` | Standardkantenlänge der DFG-Tabelle. |
| `FACES` | `int` | `6` | Anzahl der Würfelseiten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform samplerCube uEnv; uniform sampler2D uDfg; uniform float uMipCount; vec3 splitSumSpecular(vec3 R, float NoV, float rough, vec3 f0) { vec3 prefiltered = textureLod(uEnv, R, rough * (uMipCount - 1.0)).rgb; vec2 ab = texture(uDfg, vec2(NoV, rough)).rg; float ess = ab.x + ab.y; vec3 fssEss = f0 * ab.x + ab.y; float ems = 1.0 - ess; vec3 favg = f0 + (1.0 - f0) / 21.0; vec3 fms = fssEss * favg / (1.0 - ems * favg); return prefiltered * (fssEss + fms * ems); } "` | GLSL-330-Auszug: Split-Sum-Auswertung mit Mehrfachstreuungs-Kompensation. Erwartet die vorgefilterte Cubemap (`uEnv`, Mips = Rauheit) und die `RG16F`-Tabelle (`uDfg`, x = N·V, y = Rauheit). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] cubeDirection(int face, double sc, double tc)` | Berechnet die Richtung eines Würfeltexels (OpenGL-Seitenreihenfolge +X, -X, +Y, -Y, +Z, -Z). | `face`: Seite `0..5`<br>`sc`: Seitenkoordinate `-1..1` (s-Achse)<br>`tc`: Seitenkoordinate `-1..1` (t-Achse) | normierte Richtung als `{x, y, z}` | – |
| `static int[] cubeTexel(double x, double y, double z, int size)` | Bestimmt das Würfeltexel einer Richtung (Gegenstück zu `cubeDirection`). | `x`: Richtung x<br>`y`: Richtung y<br>`z`: Richtung z<br>`size`: Kantenlänge der Seite | `{Seite, Texel-x, Texel-y}` | – |
| `static double[] hammersley(int i, int n)` | Liefert den `i`-ten Punkt der Hammersley-Folge. | `i`: Index<br>`n`: Gesamtanzahl | `{u, v}` in `[0, 1)` | – |
| `static double[] importanceSampleGgx(double u, double v, double alpha)` | GGX-Importance-Sampling der Halbvektoren im Tangentialraum (Normale = `+z`). | `u`: erste Zufallszahl<br>`v`: zweite Zufallszahl<br>`alpha`: GGX-Rauheit `α = Rauheit²` | Halbvektor `{x, y, z}` | – |
| `static double[] integrateBrdf(double nDotV, double roughness, int samples)` | Integriert das Specular-BRDF für `F0 = 1` in Skalierung und Bias (Karis). | `nDotV`: Kosinus zwischen Normale und Blickrichtung (`> 0`)<br>`roughness`: wahrgenommene Rauheit `0..1`<br>`samples`: Anzahl der Importance-Samples | `{A, B}` mit `Ess = A + B` | – |
| `static float[] buildDfgLut(int size, int samples)` | Erzeugt die DFG-Integrationstabelle (x = `N·V`, y = Rauheit; Texelzentren). | `size`: Kantenlänge<br>`samples`: Importance-Samples je Texel | `size·size·2` Floats (`A`, `B`) je Texel, auf Halbpräzision gerundet | – |
| `static short[] toHalfFloat(float[] lut)` | Wandelt die Tabelle in rohe `RG16F`-Halbfloat-Bits. | `lut`: Tabelle aus `buildDfgLut` | Halbfloat-Bits (IEEE 754 binary16) | – |
| `static double[] lookup(float[] lut, int size, double nDotV, double roughness)` | Schlägt die Tabelle bilinear nach (CPU-Gegenstück zu `GL_LINEAR`, Klemmung am Rand). | `lut`: Tabelle aus `buildDfgLut`<br>`size`: Kantenlänge<br>`nDotV`: `N·V`<br>`roughness`: Rauheit | `{A, B}` | – |
| `static double specular(double a, double b, double f0, boolean multiScatter)` | Specular-Reflektanz-Faktor mit optionaler Mehrfachstreuungs-Kompensation (gleiche Formel wie der Shader). | `a`: DFG-Skalierung<br>`b`: DFG-Bias<br>`f0`: Reflektanz bei senkrechtem Einfall<br>`multiScatter`: `true` für Energiekompensation, `false` für reines Single-Scattering | Faktor, mit dem die vorgefilterte Umgebung multipliziert wird | – |
| `static SplitSumIbl.PrefilteredCube prefilter(SplitSumIbl.EnvSampler env, int baseSize, int mipCount, int samples)` | Filtert eine Umgebung GGX-importance-gesampelt in eine Mip-Kette (Mip `m` ↔ Rauheit `m/(mipCount-1)`; Mip 0 ist die ungefilterte Umgebung). | `env`: Umgebung<br>`baseSize`: Kantenlänge von Mip 0 (Zweierpotenz)<br>`mipCount`: Anzahl der Mips (`>= 2`)<br>`samples`: Importance-Samples je Texel | vorgefilterte Cubemap | – |

## `SplitSumIbl.EnvSampler`

```text
static interface SplitSumIbl.EnvSampler
```

Strahlungsfunktion einer Umgebung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] radiance(double x, double y, double z)` | Liefert die einfallende Strahldichte aus einer Richtung. | `x`: Richtung x (normiert)<br>`y`: Richtung y<br>`z`: Richtung z | RGB-Strahldichte | – |

## `SplitSumIbl.GlUpload`

```text
static final class SplitSumIbl.GlUpload
```

GPU-Upload der Ressourcen (verlangt einen aktuellen GL-Kontext).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int uploadDfgLut(float[] lut, int size)` | Lädt die DFG-Tabelle als `GL_RG16F`-Textur (`GL_LINEAR`, Klemmung). | `lut`: Tabelle aus `buildDfgLut`<br>`size`: Kantenlänge | Textur-ID | – |
| `static int uploadCube(SplitSumIbl.PrefilteredCube cube)` | Lädt die vorgefilterte Cubemap mit allen Mips als `GL_RGB16F`-Textur. | `cube`: vorgefilterte Cubemap | Textur-ID (`GL_TEXTURE_CUBE_MAP`, trilinear) | – |

## `SplitSumIbl.PrefilteredCube`

```text
static final record SplitSumIbl.PrefilteredCube
```

Vorgefilterte Specular-Cubemap.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseSize` | `int` | Kantenlänge von Mip 0 |
| `mipCount` | `int` | Anzahl der Mips |
| `data` | `float[][][]` | RGB-Floats je `[mip][face]` (`size·size·3`, Zeilen von `t`=0 aufwärts) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrefilteredCube(int baseSize, int mipCount, float[][][] data)` | – | `baseSize`<br>`mipCount`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int sizeOf(int mip)` | Liefert die Kantenlänge eines Mips. | `mip`: Mip-Stufe | Kantenlänge (mindestens 1) | – |
| `double[] sample(double x, double y, double z, int mip)` | Tastet die Cubemap mit Nächster-Nachbar-Filter ab (CPU-Gegenstück zu `textureLod`). | `x`: Richtung x<br>`y`: Richtung y<br>`z`: Richtung z<br>`mip`: Mip-Stufe | RGB | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int baseSize()` | – | – | – | – |
| `int mipCount()` | – | – | – | – |
| `float[][][] data()` | – | – | – | – |

## `SpringBoneSystem2D`

```text
final class SpringBoneSystem2D
```

Spring-Bone-Sekundärphysik (`#1081`): gedämpfte Drehfedern an Knochen eines `Skeleton2D` (Umhänge, Haare, Accessoires), angetrieben von der Geschwindigkeitsänderung der Figur und vom Wind. Die Ruhepose ist die lokale Rotation beim Anhängen. Knochen, die näher an der Wurzel liegen, sollten zuerst angehängt werden. Die Integration läuft in festen Teilschritten von höchstens `1/240` s; unterhalb der Ruheschwelle rastet ein Knochen exakt in die Ruhepose ein.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpringBoneSystem2D(Skeleton2D skeleton)` | Erzeugt das System. | `skeleton`: Skelett, dessen Knochen bewegt werden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void attach(BoneNode2D bone, SpringBoneSystem2D.Params params)` | Hängt eine Feder an einen Knochen. | `bone`: Knochen mit positiver Länge<br>`params`: Federparameter | – | `IllegalArgumentException`: bei Länge 0 |
| `void update(double dt, double vx, double vy, double windX, double windY)` | Simuliert einen Frame und aktualisiert das Skelett. | `dt`: Frame-Dauer in Sekunden<br>`vx`: Geschwindigkeit der Figur, X<br>`vy`: Geschwindigkeit der Figur, Y<br>`windX`: Wind, X<br>`windY`: Wind, Y | – | – |
| `boolean isAtRest()` | Prüft, ob alle Federn exakt ruhen. | – | `true`, wenn keine Auslenkung und keine Drehgeschwindigkeit mehr besteht | – |

## `SpringBoneSystem2D.Params`

```text
static final record SpringBoneSystem2D.Params
```

Federparameter eines Knochens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stiffness` | `double` | Federsteifigkeit in 1/s² |
| `damping` | `double` | Dämpfung in 1/s |
| `inertia` | `double` | Anteil, mit dem Geschwindigkeitsänderungen der Figur wirken |
| `windScale` | `double` | Anteil, mit dem der Wind wirkt |
| `maxOffset` | `double` | größte Auslenkung in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Params(double stiffness, double damping, double inertia, double windScale, double maxOffset)` | – | `stiffness`<br>`damping`<br>`inertia`<br>`windScale`<br>`maxOffset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpringBoneSystem2D.Params defaults()` | Standardwerte: unterkritisch gedämpft mit deutlichem Nachschwingen. | – | Parameter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double stiffness()` | – | – | – | – |
| `double damping()` | – | – | – | – |
| `double inertia()` | – | – | – | – |
| `double windScale()` | – | – | – | – |
| `double maxOffset()` | – | – | – | – |

## `SpriteNode`

```text
class SpriteNode extends SceneNode
```

Visual Novel sprite node in the `SceneGraph` extending `SceneNode` with VN image metadata (`imageTag`, `attributes`, `assetPath`) and support for plain `Texture`s, `NineSliceDrawable` UI frames, and `CustomDisplayable` renderers. Attaching a `Texture` or `NineSliceDrawable` automatically synchronizes `getTextureId()` and natural `getWidth()`/`getHeight()`. When a `NineSliceDrawable` or `CustomDisplayable` is attached, standard single-quad drawing is suppressed in favor of `onCustomRender(RenderPipeline2D)`; when only a plain `Texture` is set, standard `RenderPipeline2D` textured quad rendering (with full crop, mirror, SDF, rotation, and color-matrix support) is used.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpriteNode()` | Creates an empty `SpriteNode`. | – | – |
| `SpriteNode(String id)` | Creates a `SpriteNode` with the given identifier. | `id`: optional node identifier | – |
| `SpriteNode(String id, String tag)` | Creates a `SpriteNode` with the given identifier and scene lookup tag. | `id`: optional node identifier<br>`tag`: optional scene lookup tag | – |
| `SpriteNode(String id, String imageTag, List<String> attributes)` | Creates a `SpriteNode` initialized with VN image tag and attribute tokens. The scene lookup `getTag()` is initialized to `imageTag`. | `id`: optional node identifier<br>`imageTag`: VN image tag (e.g. `"eileen"` or `"bg_school"`)<br>`attributes`: optional attribute list (e.g. `["happy", "school"]`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getImageTag()` | Returns the VN image tag associated with this sprite. | – | VN image tag associated with this sprite, or `null` | – |
| `SpriteNode setImageTag(String imageTag)` | Sets the VN image tag for this sprite. | `imageTag`: VN image tag (may be `null`) | `this` for fluent chaining | – |
| `List<String> getAttributes()` | Returns an unmodifiable list of VN sprite attribute tokens. | – | unmodifiable list of VN sprite attribute tokens | – |
| `SpriteNode setAttributes(List<String> attributes)` | Replaces the VN sprite attribute token list with a defensive unmodifiable copy. | `attributes`: attribute tokens (null treated as empty; null elements are ignored) | `this` for fluent chaining | – |
| `String getAssetPath()` | Returns the resolved or declared asset path string. | – | resolved or declared asset path string, or `null` | – |
| `SpriteNode setAssetPath(String assetPath)` | Sets the diagnostic/logical asset path associated with this sprite. | `assetPath`: asset path string (may be `null`) | `this` for fluent chaining | – |
| `Texture getTexture()` | Returns the attached `Texture`, if any. | – | attached `Texture`, or `null` | – |
| `SpriteNode setTexture(Texture texture)` | Attaches a `Texture` and synchronizes `setTextureId(int)` and natural `setSize(float, float)` from the texture dimensions. Passing `null` detaches the texture; if no `NineSliceDrawable` is active, `textureId` is reset to `0`. | `texture`: texture to attach (may be `null`) | `this` for fluent chaining | – |
| `NineSliceDrawable getNineSlice()` | Returns the attached `NineSliceDrawable`, if any. | – | attached `NineSliceDrawable`, or `null` | – |
| `SpriteNode setNineSlice(NineSliceDrawable nineSlice)` | Attaches a `NineSliceDrawable` and synchronizes `setTextureId(int)` and natural `setSize(float, float)` from the 9-slice source texture dimensions. Call `setSize(float, float)` after setting the nine-slice if a different target panel size is desired. | `nineSlice`: nine-slice drawable (may be `null`) | `this` for fluent chaining | – |
| `CustomDisplayable getCustomDisplayable()` | Returns the attached `CustomDisplayable`, if any. | – | attached `CustomDisplayable`, or `null` | – |
| `SpriteNode setCustomDisplayable(CustomDisplayable customDisplayable)` | Attaches a `CustomDisplayable`. If this node currently has zero dimensions and the displayable reports positive preferred dimensions, they are applied via `setSize(float, float)`. | `customDisplayable`: custom displayable renderer (may be `null`) | `this` for fluent chaining | – |
| `void update(double dt)` | Advances the attached `CustomDisplayable`, if any, by `dt` seconds. | `dt`: elapsed time in seconds | – | – |

## `SpriteNormalRimLighting`

```text
final class SpriteNormalRimLighting
```

2.5D-Sprite-Normal-Map- und Depth-Aware-Rim-Lighting-Shader (`#1646`). Ein handgezeichnetes Sprite-Billboard liegt in der Weltebene `z = 0` (Blick der Kamera entlang `−z`, Blickrichtung zum Betrachter `v = (0, 0, 1)`); die Tangentenbasis ist `T = +x`, `B = +y`, `N = +z`. Die Tangent-Space-Normal-Map ist RGB-kodiert (`n = 2c − 1`, `+y` oben). Jede Punktlichtquelle der 3D-Szene liefert je Pixel • Diffusanteil `albedo · farbe · max(n·l, 0) · atten` mit weichem Radius-Abfall `(1 − (d/r)²)²` – wandert das Licht seitlich, wandern die hellen Flanken der Normal-Map-Falten mit; • Rim-Anteil `farbe · atten · rimIntensity · kante · seitlich · (0,4 + 0,6·(1 − n·v)^p)`: `kante` ist die Tiefenprüfung – entlang der Bildschirmrichtung zum Licht wird bis `rimReach` Pixel weit abgetastet; ist der Nachbar Hintergrund (Alpha `< 0,5`) und liegt laut Szenentiefe um mehr als `rimDepthRange` hinter dem Sprite, ist es eine freiliegende Kante (`0..1`); liegt dort ein näheres Objekt, ist die Kante verdeckt und es entsteht kein Rim. `seitlich` blendet den Rim aus, wenn das Licht frontal steht (kein seitlicher Anteil). Emissive-Masken (`rgb · a`) werden unbeleuchtet addiert. `render` ist die CPU-Referenz, `FRAGMENT_SHADER_GLSL` dieselbe Mathematik als GLSL 3.30 und `GlPass` der GPU-Pass.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_LIGHTS` | `int` | `4` | Größte Zahl gleichzeitiger Lichter. |
| `FAR_DEPTH` | `float` | `1000.0` | Tiefe des Hintergrunds, wenn keine Szenentiefe vorliegt. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uAlbedo; uniform sampler2D uNormal; uniform sampler2D uEmissive; uniform sampler2D uSceneDepth; uniform vec2 uSize; uniform float uPpu; uniform float uSpriteDepth; uniform float uAmbient; uniform float uRimPower; uniform float uRimIntensity; uniform float uRimRange; uniform int uRimReach; uniform int uLightCount; uniform vec3 uLightPos[4]; uniform vec3 uLightColor[4]; uniform float uLightRadius[4]; out vec4 fragColor; float edgeAt(ivec2 q) { ivec2 sz = ivec2(uSize); if (q.x < 0 \|\| q.y < 0 \|\| q.x >= sz.x \|\| q.y >= sz.y) { return 1.0; } if (texelFetch(uAlbedo, q, 0).a > 0.5) { return 0.0; } float nd = texelFetch(uSceneDepth, q, 0).r; return clamp((nd - uSpriteDepth) / uRimRange, 0.0, 1.0); } void main() { ivec2 px = ivec2(gl_FragCoord.xy); vec4 a = texelFetch(uAlbedo, px, 0); if (a.a <= 0.0) { fragColor = vec4(0.0); return; } vec3 n = normalize(texelFetch(uNormal, px, 0).rgb * 2.0 - 1.0); vec4 e = texelFetch(uEmissive, px, 0); vec3 pos = vec3((float(px.x) + 0.5 - uSize.x * 0.5) / uPpu, (uSize.y * 0.5 - (float(px.y) + 0.5)) / uPpu, 0.0); vec3 rgb = a.rgb * uAmbient + e.rgb * e.a; float rimShape = 0.4 + 0.6 * pow(1.0 - clamp(n.z, 0.0, 1.0), uRimPower); for (int i = 0; i < uLightCount; i++) { vec3 toLight = uLightPos[i] - pos; float dist = length(toLight); vec3 l = toLight / max(dist, 1e-6); float x = dist / uLightRadius[i]; float att = clamp(1.0 - x * x, 0.0, 1.0); att *= att; rgb += a.rgb * uLightColor[i] * (max(dot(n, l), 0.0) * att); float lat = length(l.xy); float wLat = smoothstep(0.05, 0.5, lat); if (wLat > 0.0 && uRimIntensity > 0.0) { vec2 dir = vec2(l.x, -l.y) / lat; float edge = 0.0; for (int k = 1; k <= uRimReach; k++) { edge = max(edge, edgeAt(ivec2(floor(vec2(px) + dir * float(k) + 0.5)))); } rgb += uLightColor[i] * (att * uRimIntensity * edge * wLat * rimShape); } } fragColor = vec4(rgb, a.a); } "` | Fragment-Shader (Vertex-Shader: `HiZPyramid#VERTEX_SHADER_GLSL`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] render(SpriteNormalRimLighting.Sprite sprite, List<SpriteNormalRimLighting.Light> lights, float[] sceneDepth, SpriteNormalRimLighting.Params params)` | Rendert das beleuchtete Sprite (CPU-Referenz). | `sprite`: Sprite<br>`lights`: Lichter (höchstens `{@value SpriteNormalRimLighting#MAX_LIGHTS}`)<br>`sceneDepth`: Szenentiefe je Pixel (`w·h`) oder `null` (überall `FAR_DEPTH`)<br>`params`: Parameter | RGBA, `4·w·h` Floats; Alpha ist das Sprite-Alpha, RGB linear und ungeklemmt | – |

## `SpriteNormalRimLighting.GlPass`

```text
static final class SpriteNormalRimLighting.GlPass implements AutoCloseable
```

GPU-Pass: beleuchtet ein Sprite in das aktuell gebundene FBO (RGBA32F, Größe des Sprites).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int albedoTex, int normalTex, int emissiveTex, int depthTex, SpriteNormalRimLighting.Sprite sprite, List<SpriteNormalRimLighting.Light> lights, SpriteNormalRimLighting.Params params)` | Zeichnet das Sprite. | `albedoTex`: Albedo (RGBA, `NEAREST`)<br>`normalTex`: Normal-Map (RGB)<br>`emissiveTex`: Emissive (RGBA)<br>`depthTex`: Szenentiefe (`R32F`)<br>`sprite`: Sprite-Metadaten (Größe, Pixel je Meter, Tiefe)<br>`lights`: Lichter (höchstens `{@value SpriteNormalRimLighting#MAX_LIGHTS}`)<br>`params`: Parameter | – | – |
| `void close()` | – | – | – | – |

## `SpriteNormalRimLighting.Light`

```text
static final record SpriteNormalRimLighting.Light
```

Punktlicht der 3D-Szene (Weltraum, Sprite-Ebene bei `z = 0`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Weltposition |
| `r` | `float` | Rotanteil |
| `g` | `float` | Grünanteil |
| `b` | `float` | Blauanteil |
| `radius` | `double` | Einflussradius in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(Vec3 position, float r, float g, float b, double radius)` | Prüft den Radius. | `position`<br>`r`<br>`g`<br>`b`<br>`radius` | `IllegalArgumentException`: bei `radius ≤ 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `SpriteNormalRimLighting.Params`

```text
static final record SpriteNormalRimLighting.Params
```

Beleuchtungs- und Rim-Parameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ambient` | `double` | Umgebungslicht-Faktor auf das Albedo |
| `rimPower` | `double` | Exponent des Rim-Profils `(1 − n·v)^p` |
| `rimIntensity` | `double` | Rim-Stärke (`0` = aus) |
| `rimDepthRange` | `double` | Tiefendifferenz in Metern, ab der eine Kante voll als freiliegend gilt |
| `rimReach` | `int` | Abtastweite des Rims in Pixeln (= Rim-Breite) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Params(double ambient, double rimPower, double rimIntensity, double rimDepthRange, int rimReach)` | Prüft die Parameter. | `ambient`<br>`rimPower`<br>`rimIntensity`<br>`rimDepthRange`<br>`rimReach` | `IllegalArgumentException`: bei negativen Werten, `rimDepthRange ≤ 0` oder `rimReach < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpriteNormalRimLighting.Params defaults()` | Liefert Standardwerte. | – | Umgebung 0,1, Exponent 3, Stärke 1,5, Tiefenbereich 0,5 m, Reichweite 3 px | – |
| `SpriteNormalRimLighting.Params withRimIntensity(double intensity)` | Liefert eine Kopie mit anderer Rim-Stärke. | `intensity`: neue Stärke | Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double ambient()` | – | – | – | – |
| `double rimPower()` | – | – | – | – |
| `double rimIntensity()` | – | – | – | – |
| `double rimDepthRange()` | – | – | – | – |
| `int rimReach()` | – | – | – | – |

## `SpriteNormalRimLighting.Sprite`

```text
static final record SpriteNormalRimLighting.Sprite
```

Sprite mit Albedo-, Normal- und Emissive-Karte (Zeile 0 oben).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `albedo` | `float[]` | RGBA, `4·w·h` Floats (Alpha = Silhouette) |
| `normal` | `float[]` | Tangent-Space-Normalen RGB-kodiert `0..1`, `3·w·h` Floats |
| `emissive` | `float[]` | RGBA (`rgb` Farbe, `a` Maske), `4·w·h` Floats |
| `pixelsPerUnit` | `double` | Pixel je Weltmeter |
| `depth` | `double` | lineare Tiefe des Sprites zur Kamera |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sprite(int width, int height, float[] albedo, float[] normal, float[] emissive, double pixelsPerUnit, double depth)` | Prüft die Feldgrößen. | `width`<br>`height`<br>`albedo`<br>`normal`<br>`emissive`<br>`pixelsPerUnit`<br>`depth` | `IllegalArgumentException`: bei unpassenden Längen oder Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `float[] albedo()` | – | – | – | – |
| `float[] normal()` | – | – | – | – |
| `float[] emissive()` | – | – | – | – |
| `double pixelsPerUnit()` | – | – | – | – |
| `double depth()` | – | – | – | – |

## `SpritePixelDepthOffset`

```text
final class SpritePixelDepthOffset
```

2.5D-Pixel-Depth-Offset (PDO) für Sprite-Billboards in 3D-Geometrie (`#1632`). Ein Billboard besitzt eine einzige Tiefe; damit könnte eine 2D-Figur nie „in“ 3D-Gras, Wasser oder hinter Säulen versinken. PDO löst das, indem eine zweite Textur je Sprite-Fragment einen Tiefen-Offset `o ∈ [0, 1]` liefert. Die View-Tiefe des Fragments ist `z = z0 + o·maxOffset` (weg von der Kamera), und der Fragment-Shader schreibt deren Fenstertiefe `f/(f−n)·(1 − n/z)` nach `gl_FragDepth`. Der normale Tiefentest gegen die 3D-Szene (z. B. die Wasseroberfläche als Depth-Maske) schneidet die Füße dadurch pixelgenau ab. Die statischen Funktionen sind die CPU-Referenz des Shaders (`FRAGMENT_SHADER_GLSL`); `GlPass` zeichnet das Billboard auf der GPU.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core uniform mat4 uViewProj; uniform vec4 uCenter; uniform vec4 uRight; uniform vec4 uUp; out vec2 vUv; out float vViewZ; void main() { vec2 c = vec2(float(gl_VertexID & 1) * 2.0 - 1.0, float((gl_VertexID >> 1) & 1) * 2.0 - 1.0); vec3 world = uCenter.xyz + uRight.xyz * c.x + uUp.xyz * c.y; vUv = vec2(c.x * 0.5 + 0.5, 0.5 - c.y * 0.5); gl_Position = uViewProj * vec4(world, 1.0); vViewZ = gl_Position.w; } "` | GLSL-330-Vertex-Shader: Billboard-Quad aus `gl_VertexID` (Triangle-Strip), View-Tiefe als `w`. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uColor; uniform sampler2D uOffset; uniform float uMaxOffset; uniform float uNear; uniform float uFar; uniform float uAlphaCutoff; in vec2 vUv; in float vViewZ; out vec4 fragColor; void main() { vec4 color = texture(uColor, vUv); if (color.a < uAlphaCutoff) { discard; } float z = min(vViewZ + texture(uOffset, vUv).r * uMaxOffset, uFar); gl_FragDepth = (uFar / (uFar - uNear)) * (1.0 - uNear / z); fragColor = color; } "` | GLSL-330-Fragment-Shader: Alpha-Test und Tiefen-Offset nach `gl_FragDepth`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double windowDepth(double viewZ, double near, double far)` | Rechnet eine View-Tiefe in die OpenGL-Fenstertiefe (`[0, 1]`) einer Perspektivprojektion um. | `viewZ`: Abstand entlang der Blickachse (`> 0`)<br>`near`: Near-Ebene<br>`far`: Far-Ebene | Fenstertiefe | – |
| `static double viewZ(double depth, double near, double far)` | Rechnet eine Fenstertiefe zurück in die View-Tiefe. | `depth`: Fenstertiefe<br>`near`: Near-Ebene<br>`far`: Far-Ebene | View-Tiefe | – |
| `static double fragmentDepth(double spriteViewZ, double offset, double maxOffset, double near, double far)` | Berechnet die Fenstertiefe eines Sprite-Fragments mit Offset (CPU-Gegenstück des Fragment-Shaders). | `spriteViewZ`: View-Tiefe des Billboards (`z0`)<br>`offset`: Offset-Texel `0..1`<br>`maxOffset`: Offset-Skalierung in Weltmetern (weg von der Kamera)<br>`near`: Near-Ebene<br>`far`: Far-Ebene | Fenstertiefe für `gl_FragDepth` | – |
| `static boolean visible(double spriteDepth, double maskDepth)` | Entscheidet den Tiefentest `GL_LESS`: Das Sprite-Fragment ist sichtbar, wenn es vor der Maske liegt. | `spriteDepth`: Fenstertiefe des Sprite-Fragments<br>`maskDepth`: Fenstertiefe der 3D-Depth-Maske | `true`, wenn sichtbar | – |

## `SpritePixelDepthOffset.GlPass`

```text
static final class SpritePixelDepthOffset.GlPass implements AutoCloseable
```

GPU-Ausführung (verlangt einen aktuellen GL-Kontext, Tiefenpuffer am Ziel-FBO und `GL_LESS`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(int colorTex, int offsetTex, float[] viewProj, float[] center, float[] halfRight, float[] halfUp, float maxOffset, float near, float far, float alphaCutoff)` | Zeichnet ein Billboard mit Tiefen-Offset in das aktuell gebundene FBO. | `colorTex`: Sprite-Farbtextur (`NEAREST` oder `LINEAR`, Alpha = Maske)<br>`offsetTex`: Offset-Textur (Kanal `R`, `0..1`)<br>`viewProj`: View-Projektionsmatrix (16 Floats, column-major)<br>`center`: Quadmitte (Welt)<br>`halfRight`: halbe Breite als Weltvektor<br>`halfUp`: halbe Höhe als Weltvektor<br>`maxOffset`: Offset-Skalierung in Weltmetern<br>`near`: Near-Ebene der Projektion<br>`far`: Far-Ebene der Projektion<br>`alphaCutoff`: Alpha-Schwelle | – | – |
| `void close()` | – | – | – | – |

## `SpritePolygonPacker`

```text
final class SpritePolygonPacker
```

Enge Polygon-Meshes um Sprites zur Einsparung von Overdraw (`#1491`). `convex` liefert die konvexe Hülle der deckenden Pixel, `concave` ein konkaves Mesh aus waagerechten Streifen. Beide decken jedes deckende Pixel vollständig ab. Koordinaten sind Pixel, Ursprung in der Ecke der ersten Zeile.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpritePolygonPacker.Mesh convex(byte[] alpha, int width, int height, int threshold)` | Konvexe Hülle aller deckenden Pixel als Dreiecksfächer. | `alpha`: Alphawerte `0..255`, zeilenweise<br>`width`: Breite<br>`height`: Höhe<br>`threshold`: Pixel mit Alpha über diesem Wert zählen | Mesh, leer bei vollständig transparentem Bild | – |
| `static SpritePolygonPacker.Mesh concave(byte[] alpha, int width, int height, int threshold, int bandSize)` | Konkaves Mesh: je Streifen ein Rechteck pro zusammenhängendem deckendem Spaltenbereich. | `alpha`: Alphawerte `0..255`, zeilenweise<br>`width`: Breite<br>`height`: Höhe<br>`threshold`: Pixel mit Alpha über diesem Wert zählen<br>`bandSize`: Streifenhöhe in Pixeln; kleiner = enger, mehr Dreiecke | Mesh | – |

## `SpritePolygonPacker.Mesh`

```text
static final record SpritePolygonPacker.Mesh
```

Dreiecksmesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | `x, y` je Vertex |
| `indices` | `int[]` | Dreiecksindizes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] vertices, int[] indices)` | – | `vertices`<br>`indices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double area()` | Gesamtfläche der Dreiecke. | – | Fläche in Pixeln | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `SpriteShatterToVfx`

```text
final class SpriteShatterToVfx implements AutoCloseable
```

Löst ein Sprite in GPU-Partikel auf (`#1518`). Jeder undurchsichtige Pixel wird ein Partikel an seiner Pixelmitte mit seiner Farbe; die Simulation läuft per Transform-Feedback. Bis zum Freigabezeitpunkt zeichnet der Sprite-Pass den Pixel, ab dann das Partikel an exakt derselben Stelle: kein Sprung, keine Lücke. Koordinaten: Pixel, Ursprung oben links.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RELEASE` | `float` | `0.6` | Größte Freigabeverzögerung in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpriteShatterToVfx(byte[] rgba, int width, int height)` | Sampelt die Pixel eines Sprites (CPU, noch ohne GL). | `rgba`: Straight-RGBA8, Zeile 0 oben<br>`width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int particleCount()` | Zahl der Partikel (= undurchsichtige Pixel). | – | Anzahl | – |
| `float[] startState()` | Startzustand `x, y, vx, vy` je Partikel. | – | Kopie | – |
| `byte[] colors()` | Partikelfarben RGBA8. | – | Kopie | – |
| `void initGl()` | Legt Puffer, Texturen und Shader an (GL-Kontext erforderlich). | – | – | – |
| `void advanceFront(float seconds)` | Rückt nur die Auflösungsfront vor: freigegebene Pixel werden Partikel, bewegen sich aber noch nicht. | `seconds`: Sekunden | – | – |
| `void step(float dt)` | Schreitet die Auflösung und die GPU-Simulation fort. | `dt`: Sekunden | – | – |
| `void render(float originX, float originY, int viewportW, int viewportH)` | Zeichnet Restsprite und freigegebene Partikel (mit Alpha-Blending). | `originX`: linke Kante in Pixeln<br>`originY`: obere Kante in Pixeln<br>`viewportW`: Zielbreite<br>`viewportH`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `SquashStretchDeformer`

```text
final class SquashStretchDeformer
```

Prozedurales, volumenwahrendes Squash-and-Stretch aus Beschleunigung, Aufprall und Absprung (`#1095`). `xzoom * yzoom == 1.0` gilt in `double`-Arithmetik exakt. Impulse klingen exponentiell ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SquashStretchDeformer(double referenceSpeed, double maxDeform, double halfLife)` | Erzeugt einen Verformer. | `referenceSpeed`: Aufprallgeschwindigkeit für die volle Verformung<br>`maxDeform`: größte Verformung in `(0, 1)`<br>`halfLife`: Halbwertszeit des Impulses in s | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void land(double vy)` | Landung: staucht vertikal. | `vy`: Fallgeschwindigkeit beim Aufprall | – | – |
| `void takeOff(double vy)` | Absprung: streckt vertikal. | `vy`: Absprunggeschwindigkeit | – | – |
| `void update(double ax, double ay, double dt)` | Lässt den Impuls abklingen und übernimmt die aktuelle Beschleunigung als anhaltende Streckung entlang der dominanten Achse. | `ax`: Beschleunigung X<br>`ay`: Beschleunigung Y<br>`dt`: Schrittweite in s | – | – |
| `SquashStretchDeformer.Zoom zoom()` | Aktuelle Zoomfaktoren. | – | Zoom mit Produkt exakt `1.0` | – |

## `SquashStretchDeformer.Zoom`

```text
static final record SquashStretchDeformer.Zoom
```

Zoomfaktoren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `xzoom` | `double` | horizontal |
| `yzoom` | `double` | vertikal |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zoom(double xzoom, double yzoom)` | – | `xzoom`<br>`yzoom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double xzoom()` | – | – | – | – |
| `double yzoom()` | – | – | – | – |

## `SquashStretchNode`

```text
final class SquashStretchNode
```

Flächenerhaltender Squash-and-Stretch entlang eines beliebigen Bewegungsvektors (`#1488`). Die Matrix ist `R(a) * diag(s, 1/s) * R(-a)`; `a` ist die Richtung des Bewegungsvektors. Ihre Determinante ist damit `1`, die Fläche jedes Sprites bleibt erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SquashStretchNode()` | Erzeugt einen unverformten Knoten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SquashStretchNode deform(double dirX, double dirY, double factor)` | Setzt Bewegungsrichtung und Streckfaktor. | `dirX`: Bewegungsvektor X (Nullvektor behält die bisherige Richtung)<br>`dirY`: Bewegungsvektor Y<br>`factor`: Streckung entlang der Bewegung; `> 1` streckt, `< 1` staucht | dieser Knoten | `IllegalArgumentException`: bei nicht positivem oder nicht endlichem Faktor |
| `double[] matrix()` | Liefert die lineare 2x2-Matrix zeilenweise `[m00, m01, m10, m11]`. | – | Matrix mit Determinante `1` | – |
| `double[] transform(double[] xy, double pivotX, double pivotY)` | Verformt Eckpunkte um einen Drehpunkt. | `xy`: Punkte als `x0, y0, x1, y1, ...`<br>`pivotX`: Drehpunkt X<br>`pivotY`: Drehpunkt Y | neue Punktliste | – |

## `Ssao2DPass`

```text
final class Ssao2DPass
```

Screen-Space-Ambient-Occlusion für 2D-Bühnen (`#1462`) aus Tiefen- und Höhenpuffer. Gewertet wird die Konkavität gegenüberliegender Abtastpaare: ebene Verläufe heben sich auf, Kontaktstellen dunkeln weich ab. Proben, deren Tiefe um mehr als `depthRange` abweicht, zählen nicht — ferne Vordergrund-Sprites erzeugen keine Halos.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLES` | `int` | `32` | Anzahl der Abtastpaare (Größe des Uniform-Arrays `uOffsets`). |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uDepth; uniform sampler2D uHeight; uniform ivec2 uOffsets[32]; uniform float uWeights[32]; uniform float uDepthRange; uniform float uHeightScale; uniform float uStrength; out float fragColor; float heightAt(ivec2 p, float depth, float fallback) { p = clamp(p, ivec2(0), textureSize(uDepth, 0) - 1); return abs(texelFetch(uDepth, p, 0).r - depth) <= uDepthRange ? texelFetch(uHeight, p, 0).r : fallback; } void main() { ivec2 p = ivec2(gl_FragCoord.xy); float depth = texelFetch(uDepth, p, 0).r; float h = texelFetch(uHeight, p, 0).r; float occlusion = 0.0; float total = 0.0; for (int i = 0; i < 32; i++) { float c = 0.5 * (heightAt(p + uOffsets[i], depth, h) + heightAt(p - uOffsets[i], depth, h)) - h; occlusion += clamp(c / uHeightScale, 0.0, 1.0) * uWeights[i]; total += uWeights[i]; } fragColor = 1.0 - clamp(uStrength * occlusion / total, 0.0, 1.0); } "` | Fragment-Shader; Ausgabe ist der Sichtbarkeitsfaktor im Rotkanal. Zeile 0 = Zeile 0 der Puffer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ssao2DPass(double radius, double depthRange, double heightScale, double strength)` | Erzeugt den Pass. | `radius`: Abtastradius in Pixeln<br>`depthRange`: größter Tiefenunterschied, der noch als Kontakt gilt<br>`heightScale`: Höhenunterschied für volle Verdeckung<br>`strength`: Stärke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] offsets()` | Ganzzahlige Versätze für `uOffsets`. | – | Kopie, `x, y` je Probe | – |
| `float[] weights()` | Gewichte für `uWeights`. | – | Kopie | – |
| `float[] render(float[] depth, float[] height, int w, int h)` | CPU-Referenz. | `depth`: Tiefe je Pixel<br>`height`: Höhe über dem Boden je Pixel<br>`w`: Breite<br>`h`: Höhe | Sichtbarkeit in `[0, 1]` je Pixel | – |

## `StateDrivenCamera`

```text
final class StateDrivenCamera
```

Wählt anhand eines Zustandsautomaten (Charakter, Dialog) eine `VirtualCamera` und blendet mit dem hinterlegten Profil (`#1728`). Der Automat bleibt unverändert: Es genügt ein `Supplier`. Ohne Bindung für einen Zustand bleibt die bisherige Kamera aktiv.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateDrivenCamera(Supplier<?> stateSource)` | Koppelt an einen Zustandsautomaten. | `stateSource`: liefert den aktuellen Zustand (Enum oder String; verglichen wird `toString()`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StateDrivenCamera bind(String state, VirtualCamera camera, CameraBrain.BlendCurve curve, double seconds)` | Hinterlegt Kamera und Blend-Profil für einen Zustand. | `state`: Zustandsname, z. B. `Aiming`<br>`camera`: Kamera<br>`curve`: Blendkurve<br>`seconds`: Blenddauer | diese Instanz | – |
| `VirtualCamera.State update(double dt)` | Liest den Zustand und führt die Blende weiter. | `dt`: Zeitschritt in Sekunden | aktueller Kamerazustand, `null` solange kein gebundener Zustand erreicht wurde | – |
| `VirtualCamera activeCamera()` | `{@return aktive Kamera oder {@code null}}` | – | – | – |

## `StaticBatchCompiler`

```text
final class StaticBatchCompiler
```

Verschmilzt statische Meshes gleichen Materials beim Szenen-Load zu einem Vertex-/Index-Puffer und behält je Quell-Mesh einen Subchunk mit AABB für das Culling (`#1673`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_FLOATS` | `int` | `8` | Floats je Vertex: Position (3), Normale (3), UV (2). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<StaticBatchCompiler.Batch> compile(List<StaticBatchCompiler.Source> sources)` | Führt die Meshes je Material zusammen; gespiegelte Transformationen behalten die Windungsrichtung. | `sources`: Quell-Meshes | ein Batch je Material in Reihenfolge des ersten Auftretens | – |

## `StaticBatchCompiler.Batch`

```text
static final record StaticBatchCompiler.Batch
```

Zusammengeführtes Mesh eines Materials.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `material` | `String` | Materialschlüssel |
| `vertices` | `float[]` | Welt-Vertices |
| `indices` | `int[]` | Indizes |
| `subchunks` | `List<StaticBatchCompiler.Subchunk>` | Abschnitte in Index-Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Batch(String material, float[] vertices, int[] indices, List<StaticBatchCompiler.Subchunk> subchunks)` | – | `material`<br>`vertices`<br>`indices`<br>`subchunks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<StaticBatchCompiler.Subchunk> visible(Predicate<StaticBatchCompiler.Subchunk> visible)` | Wählt die sichtbaren Abschnitte als Bereiche für `glMultiDrawElements`. | `visible`: Sichtbarkeitstest | sichtbare Abschnitte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String material()` | – | – | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `List<StaticBatchCompiler.Subchunk> subchunks()` | – | – | – | – |

## `StaticBatchCompiler.Source`

```text
static final record StaticBatchCompiler.Source
```

Statisches Quell-Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `material` | `String` | Materialschlüssel |
| `vertices` | `float[]` | Vertices im Objektraum (`{@value #VERTEX_FLOATS}` Floats je Vertex) |
| `indices` | `int[]` | Dreiecksindizes |
| `transform` | `Matrix4f` | Weltmatrix |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Source(String material, float[] vertices, int[] indices, Matrix4f transform)` | – | `material`<br>`vertices`<br>`indices`<br>`transform` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String material()` | – | – | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `Matrix4f transform()` | – | – | – | – |

## `StaticBatchCompiler.Subchunk`

```text
static final record StaticBatchCompiler.Subchunk
```

Cullbarer Abschnitt eines Batches.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstIndex` | `int` | erster Index |
| `indexCount` | `int` | Indexzahl |
| `min` | `Vector3f` | AABB-Minimum (Welt) |
| `max` | `Vector3f` | AABB-Maximum (Welt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Subchunk(int firstIndex, int indexCount, Vector3f min, Vector3f max)` | – | `firstIndex`<br>`indexCount`<br>`min`<br>`max` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int firstIndex()` | – | – | – | – |
| `int indexCount()` | – | – | – | – |
| `Vector3f min()` | – | – | – | – |
| `Vector3f max()` | – | – | – | – |

## `StaticBatchGpuMesh`

```text
final class StaticBatchGpuMesh implements AutoCloseable
```

GL-Puffer eines `StaticBatchCompiler.Batch`: ein VBO, ein IBO, ein `glMultiDrawElements` für alle sichtbaren Subchunks (`#1673`). Attribute: 0 Position, 1 Normale, 2 UV.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaticBatchGpuMesh(StaticBatchCompiler.Batch batch)` | Lädt den Batch hoch. | `batch`: Batch | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int draw(List<StaticBatchCompiler.Subchunk> chunks)` | Zeichnet die Subchunks mit dem gebundenen Programm. | `chunks`: sichtbare Subchunks | Anzahl der Draw-Calls (`0` oder `1`) | – |
| `void close()` | – | – | – | – |

## `StaticShadowCache`

```text
final class StaticShadowCache implements AutoCloseable
```

Shadow-Atlas mit persistenter Ebene für statische Werfer und kachelweiser Invalidierung (`#1667`). Die statische Ebene wird nur für ungültige Kacheln neu gezeichnet; Kacheln mit bewegten Werfern werden aus ihr kopiert und mit den dynamischen Werfern überzeichnet. Eine ruhende Szene erzeugt keinen Draw-Call. Benötigt einen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaticShadowCache(int tileSize, int tiles)` | Legt die beiden Tiefenebenen an. | `tileSize`: Kachelkante in Pixeln<br>`tiles`: Kacheln je Atlaskante | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void invalidateAll()` | Markiert alle statischen Kacheln als ungültig (z. B. nach einer Lichtdrehung). | – | – | – |
| `void invalidate(int x, int y, int width, int height)` | Markiert die Kacheln eines Rechtecks als ungültig (geänderte Architektur). | `x`: linke Kante<br>`y`: untere Kante<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void update(List<StaticShadowCache.Caster> statics, Map<Object, StaticShadowCache.Caster> dynamics)` | Bringt den Atlas auf den Stand des Frames. | `statics`: statische Werfer<br>`dynamics`: dynamische Werfer je stabilem Schlüssel; Bewegung = geändertes Rechteck oder `Runnable` | – | – |
| `int staticDraws()` | Statische Draw-Calls des letzten `update`. | – | Anzahl | – |
| `int dynamicDraws()` | Dynamische Draw-Calls des letzten `update`. | – | Anzahl | – |
| `int depthTexture()` | Tiefentextur mit statischen und dynamischen Werfern. | – | Textur-ID | – |
| `void close()` | – | – | – | – |

## `StaticShadowCache.Caster`

```text
static final record StaticShadowCache.Caster
```

Schattenwerfer mit seinem Rechteck im Atlas (Pixel).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | untere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `draw` | `Runnable` | zeichnet den Werfer in das gebundene Tiefenziel (Viewport = ganzer Atlas) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Caster(int x, int y, int width, int height, Runnable draw)` | – | `x`<br>`y`<br>`width`<br>`height`<br>`draw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `Runnable draw()` | – | – | – | – |

## `SteeringBehaviors`

```text
final class SteeringBehaviors
```

Steering-Behavior-Framework nach Reynolds (`#1050`): `Seek`, `Arrive`, `Flee`, `Pursuit`, `Evade` und `Avoid` liefern je eine Steuerkraft, `Blender` akkumuliert sie gewichtet und abgeschnitten auf `Agent#maxForce()`; `Agent#integrate(Vec2f, float)` bewegt den Agenten (semi-implizites Euler). Alle Verhalten berechnen die Kraft als `(Wunschgeschwindigkeit - Geschwindigkeit) * Masse / Reaktionszeit`. `Arrive` wählt die Reaktionszeit aus dem Bremsradius so, dass die Annäherung überdämpft ist (`k * tau <= 0,2` mit `k = maxSpeed / slowingRadius`): der Agent bremst innerhalb des Radius glatt bis zum Ziel, ohne zu überschwingen oder zu oszillieren (vorausgesetzt, `maxForce` reicht für die geforderte Beschleunigung).

## `SteeringBehaviors.Agent`

```text
static final class SteeringBehaviors.Agent
```

Beweglicher Agent mit Geschwindigkeits- und Kraftlimit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Agent(Vec2f position, float maxSpeed, float maxForce, float mass, float radius)` | Erzeugt einen ruhenden Agenten. | `position`: Startposition<br>`maxSpeed`: größte Geschwindigkeit (positiv)<br>`maxForce`: größte Steuerkraft (positiv)<br>`mass`: Masse (positiv)<br>`radius`: Körperradius für `Avoid` (nicht negativ) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f position()` | Liefert die Position. | – | aktuelle Position | – |
| `Vec2f velocity()` | Liefert die Geschwindigkeit. | – | aktuelle Geschwindigkeit | – |
| `void setVelocity(Vec2f velocity)` | Setzt die Geschwindigkeit (z. B. für Ziel-Agenten, die von außen bewegt werden). | `velocity`: neue Geschwindigkeit | – | – |
| `float maxSpeed()` | Liefert die Höchstgeschwindigkeit. | – | maxSpeed | – |
| `float maxForce()` | Liefert die größte Steuerkraft. | – | maxForce | – |
| `float mass()` | Liefert die Masse. | – | Masse | – |
| `float radius()` | Liefert den Körperradius. | – | Radius | – |
| `void integrate(Vec2f force, float dt)` | Integriert eine Kraft über `dt`: `v += F/m * dt` (auf `maxSpeed` begrenzt), danach `p += v * dt`. | `force`: Steuerkraft (wird auf `maxForce` begrenzt)<br>`dt`: Zeitschritt in Sekunden | – | – |

## `SteeringBehaviors.Arrive`

```text
static final class SteeringBehaviors.Arrive implements SteeringBehaviors.Behavior
```

Läuft auf das Ziel zu und bremst innerhalb des Bremsradius glatt bis zum Stillstand.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Arrive(Supplier<Vec2f> target, float slowingRadius, float responseTime)` | Erzeugt das Verhalten. | `target`: liefert die Zielposition<br>`slowingRadius`: Bremsradius (positiv); innerhalb sinkt die Wunschgeschwindigkeit linear auf 0<br>`responseTime`: größte Zeitkonstante in Sekunden; wird für Überdämpfung zusätzlich durch den Bremsradius begrenzt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Avoid`

```text
static final class SteeringBehaviors.Avoid implements SteeringBehaviors.Behavior
```

Weicht kreisförmigen Hindernissen seitlich aus (Ahead-Vektor-Verfahren).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Avoid(List<SteeringBehaviors.Obstacle> obstacles, float lookAhead)` | Erzeugt das Verhalten. | `obstacles`: Hindernisse (wird kopiert)<br>`lookAhead`: Vorausschau-Länge bei Höchstgeschwindigkeit (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Behavior`

```text
static interface SteeringBehaviors.Behavior
```

Einzelnes Steuerverhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | Berechnet die Steuerkraft. | `self`: steuernder Agent<br>`dt`: Zeitschritt in Sekunden (positiv) | Kraft (noch nicht auf `maxForce` begrenzt) | – |

## `SteeringBehaviors.Blender`

```text
static final class SteeringBehaviors.Blender
```

Gewichtete Kraft-Akkumulation (gewichtete, abgeschnittene Summe).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blender()` | Erzeugt einen leeren Blender. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SteeringBehaviors.Blender add(SteeringBehaviors.Behavior behavior, float weight)` | Fügt ein Verhalten hinzu. | `behavior`: Verhalten<br>`weight`: Gewicht (nicht negativ) | dieses Objekt | `IllegalArgumentException`: bei negativem Gewicht |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | Summiert die gewichteten Kräfte und begrenzt sie auf `maxForce` des Agenten. | `self`: steuernder Agent<br>`dt`: Zeitschritt in Sekunden (positiv) | resultierende Kraft | – |
| `void update(SteeringBehaviors.Agent self, float dt)` | Berechnet die Kraft und bewegt den Agenten. | `self`: steuernder Agent<br>`dt`: Zeitschritt in Sekunden (positiv) | – | – |

## `SteeringBehaviors.Evade`

```text
static final class SteeringBehaviors.Evade implements SteeringBehaviors.Behavior
```

Weicht einem Verfolger durch Flee von dessen vorhergesagter Position aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Evade(SteeringBehaviors.Agent pursuer, float responseTime)` | Erzeugt das Verhalten. | `pursuer`: Verfolger<br>`responseTime`: Zeitkonstante in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Flee`

```text
static final class SteeringBehaviors.Flee implements SteeringBehaviors.Behavior
```

Läuft vom Ziel weg (optional nur innerhalb eines Panikradius).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Flee(Supplier<Vec2f> threat, float panicRadius, float responseTime)` | Erzeugt das Verhalten. | `threat`: liefert die Position der Bedrohung<br>`panicRadius`: Wirkradius (positiv; `Float#POSITIVE_INFINITY` = immer)<br>`responseTime`: Zeitkonstante in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Obstacle`

```text
static final record SteeringBehaviors.Obstacle
```

Kreisförmiges Hindernis für `Avoid`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec2f` | Mittelpunkt |
| `radius` | `float` | Radius |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Obstacle(Vec2f center, float radius)` | – | `center`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec2f center()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `SteeringBehaviors.Pursuit`

```text
static final class SteeringBehaviors.Pursuit implements SteeringBehaviors.Behavior
```

Fängt ein bewegtes Ziel durch Seek auf dessen vorhergesagte Position ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pursuit(SteeringBehaviors.Agent quarry, float responseTime)` | Erzeugt das Verhalten. | `quarry`: verfolgter Agent<br>`responseTime`: Zeitkonstante in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Seek`

```text
static final class SteeringBehaviors.Seek implements SteeringBehaviors.Behavior
```

Läuft mit voller Geschwindigkeit auf das Ziel zu.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Seek(Supplier<Vec2f> target, float responseTime)` | Erzeugt das Verhalten. | `target`: liefert die aktuelle Zielposition<br>`responseTime`: Zeitkonstante der Geschwindigkeitsangleichung in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `StencilSilhouettePass`

```text
final class StencilSilhouettePass
```

Stencil-Zustände für Röntgen-Silhouetten (`#1693`); Raumfenster übernehmen `PortalStencilPass` und `PortalRenderPass`. Ablauf: Verdecker mit `markOccluder` zeichnen (schreibt die Referenz), dann die Figur im Silhouettenzustand vor ihrem normalen Draw zeichnen. Farbe entsteht nur, wo der Tiefentest fehlschlägt (`GL_GREATER`, ohne Tiefenschreiben) und die Referenz übereinstimmt. Genutzt wird nur `MASK`, damit die Portal-Zähler in den unteren Bits unberührt bleiben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MASK` | `int` | `240` | Stencil-Bits der Silhouettenmasken (obere vier). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void markOccluder(int stencilRef)` | Zustand für Verdecker: Tiefe normal, Referenz in die Silhouettenbits. | `stencilRef`: Referenz in den Bits von `MASK` | – | – |
| `static void drawSilhouette(int stencilRef)` | Zustand für die Silhouette: nur verdeckte Fragmente über passenden Verdeckern. | `stencilRef`: gesuchte Referenz | – | – |
| `static void end()` | Stellt den Normalzustand wieder her (Stencil aus, `GL_LESS`, Tiefe schreibbar). | – | – | – |

## `StereoSbsExport`

```text
final record StereoSbsExport
```

Stereoskopischer Side-by-Side-Export (`#1774`, CPU-Modell): Konvergenz über einen asymmetrischen Frustum-Versatz, sodass Punkte in der Konvergenzebene ohne Disparität erscheinen, und das Zusammensetzen zweier Augenbilder nebeneinander.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `interpupillaryDistance` | `double` | Augenabstand in Welteinheiten (`> 0`) |
| `convergenceDistance` | `double` | Abstand der Konvergenzebene in Welteinheiten (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StereoSbsExport(double interpupillaryDistance, double convergenceDistance)` | Prüft die Konvergenzparameter. | `interpupillaryDistance`<br>`convergenceDistance` | `IllegalArgumentException`: wenn ein Wert nicht endlich oder nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double eyeOffset(boolean right)` | Liefert die Augenposition relativ zur Mitte. | `right`: `true` für das rechte Auge | `+ipd/2` für rechts, `-ipd/2` für links | – |
| `double projectX(double worldX, double worldZ, double focal, boolean right)` | Projiziert einen Weltpunkt auf die Bildebene des gewählten Auges mit asymmetrischem Frustum-Versatz. | `worldX`: Weltkoordinate X<br>`worldZ`: Tiefe des Punktes (`> 0`)<br>`focal`: Brennweite in Pixeln<br>`right`: `true` für das rechte Auge | Bildkoordinate X in Pixeln | `IllegalArgumentException`: wenn `worldZ` nicht positiv ist |
| `double disparity(double worldX, double worldZ, double focal)` | Berechnet die Disparität zwischen rechtem und linkem Bild eines Punktes in Pixeln. | `worldX`: Weltkoordinate X<br>`worldZ`: Tiefe des Punktes (`> 0`)<br>`focal`: Brennweite in Pixeln | Disparität `xRechts - xLinks`; genau `0` in der Konvergenzebene | – |
| `static int[] sideBySide(int[] left, int[] right, int width, int height)` | Setzt zwei Augenbilder nebeneinander zu einem Bild mit doppelter Breite zusammen; links steht das linke Auge. | `left`: ARGB-Pixel des linken Auges, Zeile für Zeile<br>`right`: ARGB-Pixel des rechten Auges, Zeile für Zeile<br>`width`: Breite eines Augenbildes in Pixeln (`> 0`)<br>`height`: Höhe in Pixeln (`> 0`) | ARGB-Pixel des Side-by-Side-Bildes mit der Breite `2 * width` | `IllegalArgumentException`: wenn Größen nicht passen |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double interpupillaryDistance()` | – | – | – | – |
| `double convergenceDistance()` | – | – | – | – |

## `StochasticAlphaPass`

```text
final class StochasticAlphaPass
```

Stochastische Transparenz für Schattenwerfer und Laub (`#1543`): Fragmente werden gegen eine je Bild wechselnde Schwelle verworfen, sodass der Tiefentest ohne Sortierung stimmt; `TemporalAntiAliasing` mittelt das Muster zu glatten Verläufen. Im Raum liegen neun Stufen gekachelt, sodass jedes 3×3-Fenster alle enthält (das Varianz-Clipping des TAA sieht dann beide Werte), in der Zeit läuft eine Goldene-Schnitt-Folge. Die Rechnung ist ganzzahlig und damit auf CPU und GPU bitgleich. Nahe Deckung `0` und `1` (unter `1/9`) bleibt durch das Clipping eine kleine Verschiebung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uAlpha; uniform int uFrame; out vec4 fragColor; void main() { uvec2 p = uvec2(gl_FragCoord.xy); uint h = (p.x % 3u + 3u * (p.y % 3u)) * 477218588u + uint(uFrame) * 2654435769u; if (texelFetch(uAlpha, ivec2(p), 0).r <= float(h >> 8u) / 16777216.0) { discard; } fragColor = vec4(1.0); } "` | Fragment-Shader des Werfers: Deckung aus dem Rotkanal, verworfene Fragmente schreiben keine Tiefe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float threshold(int x, int y, int frame)` | Schwelle eines Pixels. | `x`: Spalte<br>`y`: Zeile<br>`frame`: Bildnummer | Schwelle in `[0, 1)` | – |
| `static boolean covers(float alpha, int x, int y, int frame)` | Deckungstest. | `alpha`: Deckung<br>`x`: Spalte<br>`y`: Zeile<br>`frame`: Bildnummer | ob das Fragment geschrieben wird | – |

## `StochasticAlphaPass.GlPass`

```text
static final class StochasticAlphaPass.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int alphaTexture, int frame, int targetFbo, int width, int height)` | Zeichnet die geditherte Deckung weiß auf den vorhandenen Zielinhalt. | `alphaTexture`: Deckung<br>`frame`: Bildnummer<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `StyledTextLayout`

```text
final class StyledTextLayout
```

Rich text word-wrapping, layout, animation-aware OpenGL renderer, and progressive `TypewriterController` for KAGAYAKI Visual Novel text. Consumes a `TextTagParser.ParsedRichText` and lays out positioned `GlyphQuad`s, `LineDecoration`s (underlines, strikethroughs, drop-shadow/outline metadata), centered Furigana `RubyLayout`s, `InlineImageLayout`s, and clickable `HyperlinkHitbox` bounds without requiring `java.awt`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyledTextLayout(TextTagParser.ParsedRichText richText, FontManager fontManager, float maxWidth, float baseFontSize, float lineSpacing, String baseColorHex, boolean uploadGl)` | Lays out and word-wraps `richText` using `fontManager`. | `richText`: parsed rich text model<br>`fontManager`: font atlas provider and accessibility settings<br>`maxWidth`: maximum line width in pixels (`<= 0` or `Infinite` disables wrapping)<br>`baseFontSize`: base pixel font size (`> 0`)<br>`lineSpacing`: line height multiplier (`> 0`, e.g. `1.2f`)<br>`baseColorHex`: default hex color (e.g. `"#f0f6fc"`), or `null` for white<br>`uploadGl`: whether requested font atlases should be uploaded to OpenGL | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StyledTextLayout layout(TextTagParser.ParsedRichText richText, FontManager fontManager, float maxWidth, float baseFontSize, float lineSpacing, String baseColorHex, boolean uploadGl)` | Convenience factory delegating to `StyledTextLayout`. | `richText`: parsed rich text model<br>`fontManager`: font atlas provider<br>`maxWidth`: maximum line width in pixels<br>`baseFontSize`: base pixel font size<br>`lineSpacing`: line height multiplier<br>`baseColorHex`: default hex color<br>`uploadGl`: whether to upload atlases to OpenGL | computed `StyledTextLayout` | – |
| `StyledTextLayout setDropShadow(float offsetX, float offsetY, String shadowColorHex)` | Configures drop-shadow rendering offset and color (set offsets to `0` to disable). | `offsetX`: horizontal shadow offset in pixels<br>`offsetY`: vertical shadow offset in pixels<br>`shadowColorHex`: hex shadow color (e.g. `"#000000b3"`) | `this` for fluent chaining | – |
| `StyledTextLayout setOutline(float thickness, String outlineColorHex)` | Configures character outline rendering thickness and color (set `thickness <= 0` to disable). | `thickness`: outline offset radius in pixels (`>= 0`)<br>`outlineColorHex`: hex outline color (e.g. `"#0d0e15"`) | `this` for fluent chaining | – |
| `void render(RenderPipeline2D pipeline, TextureManager textureManager, float originX, float originY, double elapsedTimeSeconds)` | Renders the complete layout (all characters visible at full opacity). | `pipeline`: active 2D render pipeline<br>`textureManager`: texture manager for inline images (may be `null`)<br>`originX`: top-left canvas X coordinate<br>`originY`: top-left canvas Y coordinate<br>`elapsedTimeSeconds`: total elapsed animation clock in seconds | – | – |
| `void render(RenderPipeline2D pipeline, TextureManager textureManager, float originX, float originY, double elapsedTimeSeconds, int visibleCharLimit, float globalAlpha)` | Renders visible glyphs, drop shadows/outlines, decorations, Furigana, and inline images through `RenderPipeline2D`, applying real-time `{wave}`, `{jitter}`, and `{gradient}` effects. | `pipeline`: initialized 2D render pipeline<br>`textureManager`: texture manager for `{image=...}` inline icons (may be `null`)<br>`originX`: top-left X origin on the logical canvas<br>`originY`: top-left Y origin on the logical canvas<br>`elapsedTimeSeconds`: elapsed animation time in seconds for `{wave}` / `{jitter}`<br>`visibleCharLimit`: maximum visible character index (`< 0` reveals all characters)<br>`globalAlpha`: global opacity multiplier in `[0, 1]` | – | – |
| `Optional<String> hitTestHyperlink(float localX, float localY)` | Tests whether a point in layout-local coordinates hits any hyperlink hitbox. | `localX`: X coordinate relative to layout origin<br>`localY`: Y coordinate relative to layout origin | matching hyperlink target string, or empty if no link was hit | – |
| `Optional<String> hitTestHyperlink(float canvasX, float canvasY, float originX, float originY)` | Tests whether a canvas point hits any hyperlink hitbox given layout origin `(originX, originY)`. | `canvasX`: X coordinate in logical canvas space<br>`canvasY`: Y coordinate in logical canvas space<br>`originX`: layout top-left X in logical canvas space<br>`originY`: layout top-left Y in logical canvas space | matching hyperlink target string, or empty if no link was hit | – |
| `TextTagParser.ParsedRichText getRichText()` | Returns source `TextTagParser.ParsedRichText`. | – | source `TextTagParser.ParsedRichText` | – |
| `float getMaxWidth()` | Returns configured maximum wrapping width (`Float#POSITIVE_INFINITY` if unwrapped). | – | configured maximum wrapping width (`Float#POSITIVE_INFINITY` if unwrapped) | – |
| `float getBaseFontSize()` | Returns configured unscaled base font size. | – | configured unscaled base font size | – |
| `float getLineSpacing()` | Returns configured line spacing multiplier. | – | configured line spacing multiplier | – |
| `List<StyledTextLayout.GlyphQuad> getGlyphQuads()` | Returns immutable list of all positioned glyph quads. | – | immutable list of all positioned glyph quads | – |
| `List<StyledTextLayout.LineDecoration> getDecorations()` | Returns immutable list of all underline/strikethrough line decorations. | – | immutable list of all underline/strikethrough line decorations | – |
| `List<StyledTextLayout.RubyLayout> getRubyLayouts()` | Returns immutable list of all Furigana `RubyLayout`s. | – | immutable list of all Furigana `RubyLayout`s | – |
| `List<StyledTextLayout.InlineImageLayout> getInlineImages()` | Returns immutable list of all positioned `InlineImageLayout`s. | – | immutable list of all positioned `InlineImageLayout`s | – |
| `List<StyledTextLayout.HyperlinkHitbox> getHyperlinkHitboxes()` | Returns immutable list of clickable `HyperlinkHitbox` bounds. | – | immutable list of clickable `HyperlinkHitbox` bounds | – |
| `List<StyledTextLayout.TextLine> getLines()` | Returns immutable list of wrapped `TextLine` metrics. | – | immutable list of wrapped `TextLine` metrics | – |
| `int getLineCount()` | Returns number of wrapped lines. | – | number of wrapped lines | – |
| `float getTotalWidth()` | Returns widest wrapped line width in pixels. | – | widest wrapped line width in pixels | – |
| `float getTotalHeight()` | Returns total vertical layout height in pixels. | – | total vertical layout height in pixels | – |
| `float getShadowOffsetX()` | Returns configured drop shadow horizontal offset. | – | configured drop shadow horizontal offset | – |
| `float getShadowOffsetY()` | Returns configured drop shadow vertical offset. | – | configured drop shadow vertical offset | – |
| `float getOutlineThickness()` | Returns configured outline radius in pixels. | – | configured outline radius in pixels | – |

## `StyledTextLayout.DecorationKind`

```text
static final enum StyledTextLayout.DecorationKind
```

Decoration categories generated or applied by `StyledTextLayout`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDERLINE` | Underline option. |
| `STRIKETHROUGH` | Strikethrough option. |
| `DROP_SHADOW` | Drop Shadow option. |
| `OUTLINE` | Outline option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StyledTextLayout.DecorationKind[] values()` | – | – | – | – |
| `static StyledTextLayout.DecorationKind valueOf(String name)` | – | `name` | – | – |

## `StyledTextLayout.GlyphQuad`

```text
static final record StyledTextLayout.GlyphQuad
```

Immutable positioned glyph quad ready for rendering or hit-testing.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `atlas` | `FontAtlas` | backing `FontAtlas` |
| `codepoint` | `int` | rendered Unicode codepoint (already uppercased when `smallCapsApplied` is true) |
| `charIndex` | `int` | 0-based character index in `TextTagParser.ParsedRichText#plainText()` |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | quad left X in layout-local coordinates |
| `y` | `float` | quad top Y in layout-local coordinates |
| `width` | `float` | quad width in pixels |
| `height` | `float` | quad height in pixels |
| `advance` | `float` | horizontal pen advance consumed by this glyph |
| `baselineY` | `float` | baseline Y of the owning line in layout-local coordinates |
| `effectiveSizePx` | `float` | effective font size in pixels |
| `uvRect` | `Rect2f` | normalized atlas UV sub-rectangle |
| `colorRgba` | `float[]` | straight RGBA color `[r, g, b, a]` |
| `bold` | `boolean` | whether bold embolden pass is active |
| `italic` | `boolean` | whether italic slant is active |
| `smallCaps` | `boolean` | whether small-caps transformation was applied to a lowercase letter |
| `wave` | `boolean` | whether `{wave}` animation is active |
| `jitter` | `boolean` | whether `{jitter}`/`{shake}` animation is active |
| `hasGradient` | `boolean` | whether `{gradient=...}` was applied to this glyph |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphQuad(FontAtlas atlas, int codepoint, int charIndex, int lineIndex, float x, float y, float width, float height, float advance, float baselineY, float effectiveSizePx, Rect2f uvRect, float[] colorRgba, boolean bold, boolean italic, boolean smallCaps, boolean wave, boolean jitter, boolean hasGradient)` | Validates and clones the glyph tint array. | `atlas`<br>`codepoint`<br>`charIndex`<br>`lineIndex`<br>`x`<br>`y`<br>`width`<br>`height`<br>`advance`<br>`baselineY`<br>`effectiveSizePx`<br>`uvRect`<br>`colorRgba`<br>`bold`<br>`italic`<br>`smallCaps`<br>`wave`<br>`jitter`<br>`hasGradient` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] colorRgba()` | Returns a defensive copy of the straight RGBA color array. | – | cloned RGBA array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FontAtlas atlas()` | – | – | – | – |
| `int codepoint()` | – | – | – | – |
| `int charIndex()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float advance()` | – | – | – | – |
| `float baselineY()` | – | – | – | – |
| `float effectiveSizePx()` | – | – | – | – |
| `Rect2f uvRect()` | – | – | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean smallCaps()` | – | – | – | – |
| `boolean wave()` | – | – | – | – |
| `boolean jitter()` | – | – | – | – |
| `boolean hasGradient()` | – | – | – | – |

## `StyledTextLayout.HyperlinkHitbox`

```text
static final record StyledTextLayout.HyperlinkHitbox
```

Immutable clickable hyperlink hitbox produced from `{a=target}...{/a}`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bounds` | `Rect2f` | axis-aligned bounding rectangle in layout-local coordinates |
| `actionTarget` | `String` | action/target payload from `{a=...}` |
| `lineIndex` | `int` | 0-based wrapped line index |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HyperlinkHitbox(Rect2f bounds, String actionTarget, int lineIndex)` | Validates non-null hyperlink hitbox bounds and action target. | `bounds`<br>`actionTarget`<br>`lineIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `String actionTarget()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |

## `StyledTextLayout.InlineImageLayout`

```text
static final record StyledTextLayout.InlineImageLayout
```

Immutable positioned inline image slot generated from `{image=...}`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `imagePath` | `String` | asset path of the inline image |
| `charIndex` | `int` | character index of the `￼` placeholder in `plainText` |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | left X in layout-local coordinates |
| `y` | `float` | top Y in layout-local coordinates |
| `width` | `float` | allocated width in pixels |
| `height` | `float` | allocated height in pixels |
| `alpha` | `float` | effective straight opacity in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InlineImageLayout(String imagePath, int charIndex, int lineIndex, float x, float y, float width, float height, float alpha)` | – | `imagePath`<br>`charIndex`<br>`lineIndex`<br>`x`<br>`y`<br>`width`<br>`height`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String imagePath()` | – | – | – | – |
| `int charIndex()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float alpha()` | – | – | – | – |

## `StyledTextLayout.LineDecoration`

```text
static final record StyledTextLayout.LineDecoration
```

Immutable line decoration descriptor (underline, strikethrough, drop-shadow, or outline rule).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `StyledTextLayout.DecorationKind` | decoration type |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | left X coordinate in layout-local space |
| `y` | `float` | top Y coordinate in layout-local space |
| `width` | `float` | span width in pixels |
| `thickness` | `float` | stroke thickness in pixels |
| `colorRgba` | `float[]` | straight RGBA color `[r, g, b, a]` |
| `startCharIndex` | `int` | inclusive start character index in `plainText` |
| `endCharIndex` | `int` | exclusive end character index in `plainText` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineDecoration(StyledTextLayout.DecorationKind kind, int lineIndex, float x, float y, float width, float thickness, float[] colorRgba, int startCharIndex, int endCharIndex)` | Validates decoration kind and clones the color array. | `kind`<br>`lineIndex`<br>`x`<br>`y`<br>`width`<br>`thickness`<br>`colorRgba`<br>`startCharIndex`<br>`endCharIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] colorRgba()` | Returns a defensive copy of the decoration RGBA color array. | – | cloned RGBA array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StyledTextLayout.DecorationKind kind()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float thickness()` | – | – | – | – |
| `int startCharIndex()` | – | – | – | – |
| `int endCharIndex()` | – | – | – | – |

## `StyledTextLayout.RubyLayout`

```text
static final record StyledTextLayout.RubyLayout
```

Immutable Furigana/Ruby annotation positioned directly centered above its base text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rubyText` | `String` | phonetic reading text |
| `atlas` | `FontAtlas` | backing `FontAtlas` |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | left X of the centered ruby run in layout-local coordinates |
| `baselineY` | `float` | baseline Y of the ruby run above the base text |
| `width` | `float` | measured width of the ruby run in pixels |
| `height` | `float` | line height of the ruby run in pixels |
| `baseCenterX` | `float` | exact horizontal center X of the base text span |
| `fontSize` | `float` | ruby font size in pixels |
| `startCharIndex` | `int` | inclusive start character index of the base text in `plainText` |
| `endCharIndex` | `int` | exclusive end character index of the base text in `plainText` |
| `rubyQuads` | `List<StyledTextLayout.GlyphQuad>` | immutable list of positioned `GlyphQuad`s for the ruby characters |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubyLayout(String rubyText, FontAtlas atlas, int lineIndex, float x, float baselineY, float width, float height, float baseCenterX, float fontSize, int startCharIndex, int endCharIndex, List<StyledTextLayout.GlyphQuad> rubyQuads)` | Stores an immutable copy of the ruby glyph quads. | `rubyText`<br>`atlas`<br>`lineIndex`<br>`x`<br>`baselineY`<br>`width`<br>`height`<br>`baseCenterX`<br>`fontSize`<br>`startCharIndex`<br>`endCharIndex`<br>`rubyQuads` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String rubyText()` | – | – | – | – |
| `FontAtlas atlas()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float baselineY()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float baseCenterX()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `int startCharIndex()` | – | – | – | – |
| `int endCharIndex()` | – | – | – | – |
| `List<StyledTextLayout.GlyphQuad> rubyQuads()` | – | – | – | – |

## `StyledTextLayout.TextLine`

```text
static final record StyledTextLayout.TextLine
```

Immutable metrics for a single wrapped line in the layout.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineIndex` | `int` | 0-based line index |
| `y` | `float` | top Y of the line in layout-local coordinates |
| `baselineY` | `float` | baseline Y in layout-local coordinates |
| `width` | `float` | rendered horizontal width of the line in pixels |
| `height` | `float` | total vertical line height in pixels (including ruby headroom if present) |
| `startCharIndex` | `int` | inclusive start character index in `plainText` |
| `endCharIndex` | `int` | exclusive end character index in `plainText` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextLine(int lineIndex, float y, float baselineY, float width, float height, int startCharIndex, int endCharIndex)` | – | `lineIndex`<br>`y`<br>`baselineY`<br>`width`<br>`height`<br>`startCharIndex`<br>`endCharIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lineIndex()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float baselineY()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `int startCharIndex()` | – | – | – | – |
| `int endCharIndex()` | – | – | – | – |
