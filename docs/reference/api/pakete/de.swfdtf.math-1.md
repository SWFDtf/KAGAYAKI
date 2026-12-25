# `de.swfdtf.math`: ArcLengthTable bis SdfScene2D.Union

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ArcLengthTable`

```text
final class ArcLengthTable
```

Bogenlängen-Parametrisierung beliebiger Kurven über 16-Punkt-Gauss-Legendre-Quadratur (`#1040`, `#1643`). Eingabe ist die Bahngeschwindigkeit `|dC/du|` einer Kurve sowie Bruchstellen des Parameterbereichs (bei Splines die Knoten, damit jedes Quadraturintervall einen glatten Integranden sieht). Daraus entstehen • eine monotone kumulative Tabelle `s(u)` (je Spanne `subdivisions` Teilintervalle, jedes mit 16-Punkt-Gauss integriert) und • eine gleichförmig in der Bogenlänge abgetastete Umkehrtabelle `u(s_j)`, `s_j = j · L / samples`. `parameterAt(double)` wählt per Umkehrtabelle in `O(1)` ein einschließendes Intervall und invertiert das Bogenlängen-Integral dort mit abgesichertem Newton-Verfahren (Rückfall auf Bisektion), bis der Restfehler unter `1e-12 · L` liegt. Dadurch läuft eine Bewegung mit konstanter Sollgeschwindigkeit auch über stark gekrümmte Abschnitte mit konstanter Bahngeschwindigkeit. Abfragen sind allokationsfrei; Instanzen sind unveränderlich und threadsicher, sofern die Geschwindigkeitsfunktion es ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GAUSS_POINTS` | `int` | `16` | Anzahl der Gauss-Legendre-Stützstellen je Teilintervall. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArcLengthTable(DoubleUnaryOperator speed, double[] breakpoints, int subdivisions, int samples)` | Baut die Tabellen auf. | `speed`: Bahngeschwindigkeit `\|dC/du\| >= 0`<br>`breakpoints`: streng aufsteigende Bruchstellen (mindestens zwei; erste/letzte = Definitionsbereich)<br>`subdivisions`: Teilintervalle je Bruchstellen-Spanne (`>= 1`)<br>`samples`: Anzahl der gleichförmigen Bogenlängen-Abtastintervalle (`>= 1`) | `IllegalArgumentException`: bei ungültigen Argumenten oder Kurven ohne Länge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double gaussLegendre16(DoubleUnaryOperator f, double a, double b)` | Integriert `f` über `[a, b]` mit 16-Punkt-Gauss-Legendre-Quadratur (exakt für Polynome bis Grad 31). | `f`: Integrand<br>`a`: untere Grenze<br>`b`: obere Grenze | Näherung des Integrals | – |
| `double totalLength()` | Liefert die Gesamtlänge. | – | Bogenlänge über den ganzen Definitionsbereich | – |
| `double domainStart()` | Liefert den Anfang des Parameterbereichs. | – | erstes `u` | – |
| `double domainEnd()` | Liefert das Ende des Parameterbereichs. | – | letztes `u` | – |
| `int sampleCount()` | Liefert die Anzahl der gleichförmigen Bogenlängen-Abtastintervalle. | – | `samples` | – |
| `double sampleParameter(int j)` | Liefert den Parameter des `j`-ten gleichförmigen Bogenlängen-Abtastpunktes `s_j = j · L / samples`. | `j`: Index in `[0, samples]` | `u(s_j)` | – |
| `double lengthAt(double u)` | Liefert die Bogenlänge vom Anfang bis `u`. | `u`: Kurvenparameter (wird begrenzt) | `s(u)` | – |
| `double parameterAt(double s)` | Invertiert die Bogenlänge: liefert `u` mit `s(u) = s`. | `s`: Bogenlänge (wird auf `[0, L]` begrenzt) | Kurvenparameter | – |

## `BallisticIntercept2D`

```text
final class BallisticIntercept2D
```

Abfangschuss auf ein linear bewegtes Ziel unter Schwerkraft mit fester Abschussgeschwindigkeit (`#1196`). Für die Flugzeit `T` ist die nötige Startgeschwindigkeit `v0 = D(T)/T + (0, g·T/2)` mit `D(T) = d + u·T`. Die Bedingung `|v0| = s` wird zu einem Polynom vierten Grades in `T`: `|D|² + g·D_y·T² + g²T⁴/4 − s²T² = 0`. Die Nullstellen werden per Vorzeichenwechsel im Raster und Bisektion bestimmt; jede Nullstelle liefert einen Schuss, flache und hohe Lösung zusammen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<BallisticIntercept2D.Shot> solve(double ox, double oy, double tx, double ty, double ux, double uy, double s, double g)` | Berechnet alle Abschüsse, die das Ziel treffen. | `ox`: Abschusspunkt x<br>`oy`: Abschusspunkt y<br>`tx`: Zielposition x zum Zeitpunkt 0<br>`ty`: Zielposition y zum Zeitpunkt 0<br>`ux`: Zielgeschwindigkeit x<br>`uy`: Zielgeschwindigkeit y<br>`s`: Abschussgeschwindigkeit (positiv)<br>`g`: Erdbeschleunigung nach unten (positiv) | Abschüsse, aufsteigend nach Flugzeit | `IllegalArgumentException`: bei nicht positiver Geschwindigkeit oder Schwerkraft |

## `BallisticIntercept2D.Shot`

```text
static final record BallisticIntercept2D.Shot
```

Ein Schuss.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vx` | `double` | Startgeschwindigkeit x |
| `vy` | `double` | Startgeschwindigkeit y |
| `time` | `double` | Flugzeit bis zum Treffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shot(double vx, double vy, double time)` | – | `vx`<br>`vy`<br>`time` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double vx()` | – | – | – | – |
| `double vy()` | – | – | – | – |
| `double time()` | – | – | – | – |

## `BlueNoiseScatter2D`

```text
final class BlueNoiseScatter2D
```

Gleichmäßiges Streuen von Instanzen (Gras, Steine, Partikel-Spawns) mit Blau-Rausch-Verteilung (`#1536`). Die Punkte kommen aus dem Bridson-Verfahren von `PoissonDiscSampler` mit konstantem Radius. Zwei erzeugte Punkte haben immer einen Abstand von mindestens `radius`, Klumpen entstehen nicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] scatter(float width, float height, float radius, long seed, int maxPoints)` | Streut bis zu `maxPoints` Punkte im Rechteck `[0, width) × [0, height)`. | `width`: Gebietsbreite (positiv)<br>`height`: Gebietshöhe (positiv)<br>`radius`: konstanter Mindestabstand (positiv)<br>`seed`: Seed; gleiche Eingaben liefern dieselbe Verteilung<br>`maxPoints`: Obergrenze der Punktzahl | Punkte als `[x0, y0, x1, y1, …]`, Länge `2·n` mit `n ≤ maxPoints` | `IllegalArgumentException`: bei ungültigen Parametern |

## `Bvh3D`

```text
final class Bvh3D
```

Bounding-Volume-Hierarchie mit Surface-Area-Heuristic für Strahl-Dreieck-Abfragen (`#1699`). Der Aufbau teilt die Dreiecke entlang der längsten Schwerpunktachse in zwölf Bins und wählt die Teilung mit den niedrigsten Kosten `A_L·n_L + A_R·n_R`. Die Abfrage liefert den nächsten Treffer; bei exakt gleichem Parameter gewinnt das kleinste Dreiecksindex. Dieselbe Dreiecksroutine wird von `bruteForce` verwendet, dadurch sind Ergebnisse bitgenau identisch.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Bvh3D build(double[] triangles)` | Baut die Hierarchie. | `triangles`: Eckpunkte, je Dreieck neun Werte `x0 y0 z0 x1 y1 z1 x2 y2 z2` | Hierarchie über alle Dreiecke | `IllegalArgumentException`: bei leerer oder nicht durch neun teilbarer Eingabe |
| `Bvh3D.Hit raycast(Vec3 origin, Vec3 dir)` | Nächster Treffer des Strahls. | `origin`: Strahlursprung<br>`dir`: Strahlrichtung (nicht normiert erlaubt) | Treffer oder `null`, wenn der Strahl keine Fläche trifft | – |
| `static Bvh3D.Hit bruteForce(double[] triangles, Vec3 origin, Vec3 dir)` | Referenzabfrage ohne Hierarchie: prüft alle Dreiecke mit derselben Routine. | `triangles`: Eckpunkte wie bei `build`<br>`origin`: Strahlursprung<br>`dir`: Strahlrichtung | nächster Treffer oder `null` | – |

## `Bvh3D.Hit`

```text
static final record Bvh3D.Hit
```

Treffer einer Strahlabfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `t` | `double` | Parameter entlang des Strahls |
| `triangle` | `int` | Index des getroffenen Dreiecks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(double t, int triangle)` | – | `t`<br>`triangle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double t()` | – | – | – | – |
| `int triangle()` | – | – | – | – |

## `CageDeformer2D`

```text
final class CageDeformer2D
```

Käfig-basierte Deformation einzelner 2D-Punkte mit baryzentrischen Gewichten (`#1557`). Die Gewichte werden über `MeanValueCoordinates2D` berechnet. Ein Punkt wird als Summe der Käfigecken mit diesen Gewichten in die verformte Käfigposition übertragen. Die Gewichte summieren sich zu `1` und sind für konvexe Käfige nicht negativ. Abweichung vom Ziel: Das Ziel nennt harmonische (Laplace-)Gewichte. Diese Klasse verwendet Mittelwert-Koordinaten. Harmonische Gewichte für beliebige geschlossene Käfige sind offen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] weights(double[] cage, double px, double py)` | Gewichte eines Punktes bezüglich eines Käfigs. | `cage`: Käfigecken als `[x0, y0, …]`<br>`px`: x-Koordinate des Punkts<br>`py`: y-Koordinate des Punkts | Gewicht je Käfigecke, Summe `1` | `IllegalArgumentException`: bei ungültigem Käfig |
| `static double[] deform(double[] restCage, double[] deformedCage, double px, double py)` | Verformt einen Punkt, dessen Käfig von `restCage` nach `deformedCage` bewegt wurde. | `restCage`: Ruhe-Käfig `[x0, y0, …]`<br>`deformedCage`: verformter Käfig mit gleicher Eckenzahl<br>`px`: x-Koordinate des Punkts im Ruhe-Käfig<br>`py`: y-Koordinate des Punkts im Ruhe-Käfig | `[x, y]` der verformten Position | `IllegalArgumentException`: bei unterschiedlicher Eckenzahl oder ungültigem Käfig |

## `CentripetalSpline2D`

```text
final class CentripetalSpline2D
```

Zentripetale Catmull-Rom- und kubische Hermite-Splines in 2D (`#1041`). Die Knotenabstände folgen `t(i+1) - t(i) = |P(i+1) - P(i)|^alpha`; mit `alpha = 0.5` (zentripetal, Yuksel et al. 2011) entstehen bei ungleichen Punktabständen weder Schleifen noch Spitzen. Intern wird jede Spanne als kubisches Hermite-Segment im globalen Knotenparameter `u` ausgewertet; die Tangente eines Stützpunktes ist die Barry-Goldman-äquivalente Ableitung m(i) = (P(i) - P(i-1)) / d(i-1) - (P(i+1) - P(i-1)) / (d(i-1) + d(i)) + (P(i+1) - P(i)) / d(i) Benachbarte Segmente teilen Position und Tangente am gemeinsamen Knoten, die Kurve ist daher in `u` stetig differenzierbar (C1). An den Enden wird ein gespiegelter Phantompunkt angenommen, was die Sehnentangente `(P1 - P0) / d0` ergibt. Auswertungen sind allokationsfrei (Ergebnisse werden in übergebene Arrays geschrieben); Instanzen sind unveränderlich und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CENTRIPETAL_ALPHA` | `double` | `0.5` | Exponent der zentripetalen Parametrisierung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CentripetalSpline2D catmullRom(double[] points)` | Erzeugt einen zentripetalen Catmull-Rom-Spline (`alpha = 0.5`). | `points`: Stützpunkte verschränkt `x0, y0, x1, y1, …` (mindestens zwei, aufeinanderfolgende Punkte paarweise verschieden); wird kopiert | neuer Spline | `IllegalArgumentException`: bei zu wenigen oder zusammenfallenden Punkten |
| `static CentripetalSpline2D catmullRom(double[] points, double alpha)` | Erzeugt einen Catmull-Rom-Spline mit frei wählbarem Parametrisierungsexponenten (`0` = uniform, `0.5` = zentripetal, `1` = chordal). | `points`: Stützpunkte verschränkt `x0, y0, x1, y1, …`; wird kopiert<br>`alpha`: Exponent im Bereich `[0, 1]` | neuer Spline | `IllegalArgumentException`: bei ungültigen Punkten oder Exponenten |
| `static CentripetalSpline2D hermite(double[] points, double[] tangents)` | Erzeugt einen kubischen Hermite-Spline mit expliziten Tangenten und uniformen Knoten `0, 1, …, n-1`. | `points`: Stützpunkte verschränkt `x0, y0, …`; wird kopiert<br>`tangents`: Tangenten (Ableitung nach `u`) verschränkt, gleiche Länge wie `points` | neuer Spline | `IllegalArgumentException`: bei ungültigen Arrays |
| `int pointCount()` | Liefert die Anzahl der Stützpunkte. | – | Punktanzahl | – |
| `double knot(int index)` | Liefert den Knotenwert eines Stützpunktes. | `index`: Punktindex | Knotenparameter `u` | – |
| `double domainStart()` | Liefert den Anfang des Parameterbereichs. | – | `u` des ersten Stützpunktes (`0`) | – |
| `double domainEnd()` | Liefert das Ende des Parameterbereichs. | – | `u` des letzten Stützpunktes | – |
| `double[] point(double u, double[] out)` | Wertet die Kurvenposition aus. | `u`: globaler Parameter (wird auf den Definitionsbereich begrenzt)<br>`out`: Zielarray mit mindestens zwei Einträgen | `out` | – |
| `double[] derivative(double u, double[] out)` | Wertet die erste Ableitung nach `u` aus. | `u`: globaler Parameter<br>`out`: Zielarray mit mindestens zwei Einträgen | `out` | – |
| `double speed(double u)` | Liefert die Bahngeschwindigkeit `\|dP/du\|` (Integrand der Bogenlänge). | `u`: globaler Parameter | Betrag der Ableitung | – |
| `static double[] hermite(double p0x, double p0y, double m0x, double m0y, double p1x, double p1y, double m1x, double m1y, double t, double[] out)` | Wertet ein einzelnes kubisches Hermite-Segment in 2D aus. | `p0x`: Startpunkt x<br>`p0y`: Startpunkt y<br>`m0x`: Starttangente x<br>`m0y`: Starttangente y<br>`p1x`: Endpunkt x<br>`p1y`: Endpunkt y<br>`m1x`: Endtangente x<br>`m1y`: Endtangente y<br>`t`: lokaler Parameter in `[0, 1]`<br>`out`: Zielarray mit mindestens zwei Einträgen | `out` | – |

## `ColorMatrix4f`

```text
final class ColorMatrix4f
```

Immutable 4x4 color transformation matrix stored in column-major order for OpenGL `glUniformMatrix4fv(..., false, ...)` and designed for premultiplied-alpha RGBA vectors `(R_pre, G_pre, B_pre, A) = (R * A, G * A, B * A, A)`. Because the 4th component of a premultiplied color vector is `A`, entries in column 3 (`m[12], m[13], m[14]`) naturally scale offsets by `A`, preserving premultiplied alpha invariants across arbitrary chained color operations.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LUMA_R` | `float` | `0.2126` | Rec. 709 red luminance weight. |
| `LUMA_G` | `float` | `0.7152` | Rec. 709 green luminance weight. |
| `LUMA_B` | `float` | `0.0722` | Rec. 709 blue luminance weight. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorMatrix4f identity()` | Returns the 4x4 identity color matrix. | – | identity matrix | – |
| `static ColorMatrix4f ofColumnMajor(float[] m)` | Creates a matrix from a 16-element column-major array. | `m`: 16-element column-major float array (non-null) | new `ColorMatrix4f` | `IllegalArgumentException`: if `m.length != 16` |
| `static ColorMatrix4f ofRowMajor(float[] m)` | Creates a matrix from a 16-element row-major array, transposing into internal column-major layout. | `m`: 16-element row-major float array (non-null) | new `ColorMatrix4f` | `IllegalArgumentException`: if `m.length != 16` |
| `static ColorMatrix4f brightness(float b)` | Creates a brightness adjustment matrix adding `b * A` to R, G, and B via column 3. | `b`: brightness offset, typically in `[-1, 1]` | brightness matrix | – |
| `static ColorMatrix4f contrast(float c)` | Creates a contrast adjustment matrix scaling RGB by `c` and shifting by `((1 - c) / 2) * A` via column 3. | `c`: contrast factor (`>= 0`, `1.0f` is neutral) | contrast matrix | – |
| `static ColorMatrix4f saturation(float s)` | Creates a saturation adjustment matrix using Rec. 709 luminance weights (`Lr = 0.2126, Lg = 0.7152, Lb = 0.0722`). | `s`: saturation factor (`>= 0`, `0.0f` produces grayscale, `1.0f` is identity) | saturation matrix | – |
| `static ColorMatrix4f hueRotate(float degrees)` | Creates a hue rotation matrix using Rodrigues' rotation formula around the neutral gray axis `k = (1/sqrt(3), 1/sqrt(3), 1/sqrt(3))`. | `degrees`: rotation angle in degrees | hue rotation matrix | – |
| `static ColorMatrix4f tint(float r, float g, float b)` | Creates a multiplicative RGB tint matrix leaving alpha unchanged. | `r`: red multiplier<br>`g`: green multiplier<br>`b`: blue multiplier | tint matrix | – |
| `static ColorMatrix4f opacity(float a)` | Creates an opacity scaling matrix for premultiplied alpha, scaling `(R_pre, G_pre, B_pre, A)` by `a`. | `a`: alpha multiplier | opacity matrix | – |
| `static ColorMatrix4f sepia()` | Creates a classic warm sepia tone matrix matching standard W3C CSS sepia coefficients. | – | sepia color matrix | – |
| `static ColorMatrix4f grayscale()` | Creates a grayscale matrix using Rec. 709 luminance weights (`saturation(0.0f)`). | – | grayscale color matrix | – |
| `static ColorMatrix4f colorTemperature(float kelvin)` | Approximates white-balance color temperature tinting from warm candlelight (`2000K`) to cool sky (`12000K`), normalized around daylight `6500K`. | `kelvin`: temperature in Kelvin (clamped to `[1500, 15000]`) | color temperature tint matrix | – |
| `static ColorMatrix4f timeOfDay(ColorMatrix4f.TimeOfDayPreset preset)` | Returns a curated atmospheric `ColorMatrix4f` for a `TimeOfDayPreset`. | `preset`: time-of-day preset (must not be `null`) | atmospheric grading matrix | – |
| `static ColorMatrix4f invert()` | Creates a color inversion matrix for premultiplied alpha, transforming `C_pre` into `A - C_pre`. | – | inversion matrix | – |
| `ColorMatrix4f multiply(ColorMatrix4f other)` | Returns the matrix product `this * other`. When applied to a color vector `v`, `this.multiply(other)` applies `other` first and `this` second. | `other`: right-hand operand (non-null) | product matrix `this * other` | – |
| `ColorMatrix4f lerp(ColorMatrix4f target, float t)` | Linearly interpolates element-wise between `this` (at `t = 0`) and `target` (at `t = 1`). | `target`: target matrix (non-null)<br>`t`: interpolation factor | interpolated matrix | – |
| `float[] toFloatArray()` | Returns a defensive 16-float copy in column-major order suitable for `glUniformMatrix4fv`. | – | 16-element column-major array | – |
| `float[] applyPremultiplied(float rPre, float gPre, float bPre, float a)` | Applies this color matrix to a premultiplied RGBA color vector `[rPre, gPre, bPre, a]^T`. | `rPre`: premultiplied red (`r * a`)<br>`gPre`: premultiplied green (`g * a`)<br>`bPre`: premultiplied blue (`b * a`)<br>`a`: alpha | transformed 4-element array `[rOut, gOut, bOut, aOut]` | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `ColorMatrix4f.TimeOfDayPreset`

```text
static final enum ColorMatrix4f.TimeOfDayPreset
```

Time-of-day atmospheric color-grading presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MORNING` | Crisp warm-golden sunrise tone. |
| `NOON` | Clear neutral daylight tone. |
| `EVENING` | Rich amber-peach sunset tone. |
| `NIGHT` | Cool moonlit indigo night tone. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorMatrix4f.TimeOfDayPreset[] values()` | – | – | – | – |
| `static ColorMatrix4f.TimeOfDayPreset valueOf(String name)` | – | `name` | – | – |

## `ConeBox3D`

```text
final class ConeBox3D
```

Exakter Schnitttest zwischen einem Kegel (Spotlight) und einer AABB (`#1703`). Der Kegel mit Spitze `a`, Achse `u` und Halbwinkel `α` ist die Menge `g(p) = (p − a)·u − |p − a|·cos α ≥ 0`. Die Funktion `g` ist konkav; ein Punkt der Box mit `g ≥ 0` existiert genau dann, wenn `max_B g ≥ 0` gilt. Das Maximum wird per projiziertem Gradientenaufstieg bestimmt, der bei konkaven Funktionen zum globalen Optimum konvergiert. Ein positives Ergebnis ist durch einen Zeugenpunkt belegt, es gibt also keine falschen Treffer. Eine Verfehlung wird nur bis auf die Solver-Toleranz `1e-9` festgestellt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean intersects(Vec3 apex, Vec3 axis, double halfAngle, Vec3 lo, Vec3 hi)` | Prüft, ob der unendliche Kegel die Box schneidet. | `apex`: Kegelspitze<br>`axis`: Achse als Einheitsvektor<br>`halfAngle`: Halbwinkel in Radiant, im Bereich `(0, π/2)`<br>`lo`: minimale Ecke der Box<br>`hi`: maximale Ecke der Box | `true`, wenn ein Punkt der Box im Kegel liegt | `IllegalArgumentException`: bei ungültigem Halbwinkel |

## `ConstrainedDelaunay2D`

```text
final class ConstrainedDelaunay2D
```

Ruppert-Verfeinerung einer Delaunay-Triangulierung eines einfachen 2D-Polygons (`#1583`). Ablauf: Bowyer-Watson-Delaunay über den Polygonecken; Randsegmente, deren Durchmesserkreis einen anderen Punkt enthält, werden halbiert. Danach werden Dreiecke mit Mindestwinkel unter dem Ziel durch ihren Umkreismittelpunkt verfeinert, oder durch Halbierung eines Randsegments, falls der Mittelpunkt ein Segment umschließt. Nur Dreiecke, deren Schwerpunkt im Polygon liegt, werden ausgegeben. Garantie: Ruppert liefert den Zielwinkel nur, wenn alle Innenwinkel der Eingabe mindestens 60 Grad betragen. Spitzere Eingaben (etwa Alpha-Konturen mit scharfen Ecken) erfüllen das Ziel nicht zwingend; die Verfeinerung bricht dann nach `maxInsertions` Einfügungen ab. Konturen mit flachem Winkelverlauf funktionieren. Laufzeit: Die Einfügung prüft alle Dreiecke, daher insgesamt quadratisch in der Punktzahl.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConstrainedDelaunay2D.Mesh triangulate(double[] polygonXY, double minAngleDeg, int maxInsertions)` | Triangularisiert und verfeinert ein einfaches Polygon. | `polygonXY`: Polygonecken als `[x0, y0, …]` in geschlossener Reihenfolge, mindestens drei<br>`minAngleDeg`: Zielmindestwinkel in Grad, `0 … 34`<br>`maxInsertions`: Obergrenze für Einfügungen während der Verfeinerung | Punkte und Dreiecke innerhalb des Polygons | `IllegalArgumentException`: bei ungültigen Parametern |

## `ConstrainedDelaunay2D.Mesh`

```text
static final record ConstrainedDelaunay2D.Mesh
```

Ergebnis: Punkte und Dreiecke als Indexdreiergruppen in die Punktliste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `points` | `double[]` | Punkte als `[x0, y0, …]` |
| `triangles` | `int[]` | Dreiecke als Indextripel in `points` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(double[] points, int[] triangles)` | – | `points`<br>`triangles` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] points()` | – | – | – | – |
| `int[] triangles()` | – | – | – | – |

## `ConvexCollision2D`

```text
final class ConvexCollision2D
```

Abstand und Durchdringungsvektor zwischen konvexen 2D-Polygonen (`#1102`). Die Überlappung wird per Separating-Axis-Test über alle Kantennormalen bestimmt; die Penetrationstiefe ist das Minimum der Achsenüberlappungen, der MTV ist die kürzeste Verschiebung zur Trennung. Der Abstand getrennter Polygone ist das Minimum der Punkt-Strecke-Abstände aller Kanten. Dieses Modul ersetzt die iterativen GJK/EPA-Solver durch dieses exakte Verfahren für konvexe Polygone; eingegeben werden Koordinaten als `x0, y0, x1, y1, …`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double distance(double[] a, double[] b)` | Abstand zweier konvexer Polygone; `0` bei Überlappung oder Berührung. | `a`: Polygon A<br>`b`: Polygon B | Minimalabstand | `IllegalArgumentException`: bei ungültigen Polygonen |
| `static ConvexCollision2D.Penetration penetration(double[] a, double[] b)` | Minimaler Durchdringungsvektor (MTV) per Separating-Axis-Test. | `a`: Polygon A<br>`b`: Polygon B | Durchdringung oder `null`, wenn die Polygone getrennt sind | `IllegalArgumentException`: bei ungültigen Polygonen |

## `ConvexCollision2D.Penetration`

```text
static final record ConvexCollision2D.Penetration
```

Durchdringung: Richtung und Tiefe, um die Polygon B verschoben werden muss, um A nur noch zu berühren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nx` | `double` | Einheitsnormale x |
| `ny` | `double` | Einheitsnormale y |
| `depth` | `double` | Tiefe (positiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Penetration(double nx, double ny, double depth)` | – | `nx`<br>`ny`<br>`depth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double nx()` | – | – | – | – |
| `double ny()` | – | – | – | – |
| `double depth()` | – | – | – | – |

## `ConvexHull2D`

```text
final class ConvexHull2D
```

Konvexe Hülle nach Andrew/Monotone-Chain in `O(n log n)` (`#1156`). Kollineare Randpunkte werden ausgeschlossen. Das Ergebnis enthält Indizes der Eingabepunkte gegen den Uhrzeigersinn, beginnend beim lexikographisch kleinsten Punkt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] hull(double[] xy)` | Berechnet die Hülle. | `xy`: Punkte als `x0, y0, x1, y1, …` | Indizes der Hüllpunkte gegen den Uhrzeigersinn | `IllegalArgumentException`: bei ungerader Koordinatenlänge |

## `ConvexHull3D`

```text
final class ConvexHull3D
```

Minimale konvexe Hülle einer 3D-Punktmenge nach dem inkrementellen Verfahren (`#1747`). Ausgehend von einem Tetraeder werden Punkte außerhalb der Hülle eingefügt: Sichtbare Flächen werden entfernt und die Horizontkanten mit dem neuen Punkt verbunden. Alle Dreiecke sind nach außen orientiert (Rechte-Hand-Regel). Die Laufzeit ist quadratisch in der Punktzahl, passend für Requisitenmodelle und Testdaten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConvexHull3D of(Vec3[] input)` | Berechnet die konvexe Hülle. | `input`: Punktmenge, mindestens vier nicht komplanare Punkte | Hülle mit nach außen orientierten Dreiecken | `IllegalArgumentException`: bei weniger als vier Punkten oder wenn alle Punkte in einer Ebene liegen |
| `List<int[]> faces()` | Liefert die Dreiecke der Hülle als Indexdreiergruppen in der Eingabereihenfolge. | – | Kopie der Dreiecksliste, jedes Dreieck nach außen orientiert | – |
| `int vertexCount()` | Anzahl der Eckpunkte der Hülle (nur Punkte, die auf der Hülle liegen). | – | Eckenzahl | – |
| `int edgeCount()` | Anzahl der Kanten der Hülle; jede Kante gehört zu genau zwei Dreiecken. | – | Kantenzahl | – |
| `boolean contains(Vec3 p, double tol)` | Prüft, ob ein Punkt in der Hülle liegt (innen oder auf dem Rand, bis auf Toleranz). | `p`: Prüfpunkt<br>`tol`: nichtnegative Toleranz in Längeneinheiten | `true`, wenn der Punkt innerhalb aller Flächenebenen liegt | – |
| `double surfaceArea()` | Gesamtfläche der Hülle. | – | Summe der Dreiecksflächen | – |
| `Vec3[] triangle(int faceIndex)` | Liefert die Eckpunkte der Hülle in Eingabereihenfolge. | `faceIndex`: Index eines Dreiecks | Kopien der drei Eckpunkte des Dreiecks | – |
| `int faceCount()` | Liefert die Anzahl der Dreiecke. | – | Flächenzahl | – |

## `CubicBezierLut`

```text
final class CubicBezierLut
```

Vorberechnete Tabelle für kubische Bézier-Timing-Kurven mit fester Auflösung (`#1582`). Die Kurve `(x(t), y(t))` mit Kontrollpunkten `(0,0), (p1x,p1y), (p2x,p2y), (1,1)` wird einmalig in `SAMPLES` gleichmäßigen x-Stützstellen ausgewertet. Die Auswertung ist danach ein Tabellenzugriff mit linearer Interpolation ohne Verzweigung im Frame-Pfad. Die Stützstellen werden per Bisektion auf `t` bestimmt, daher ist die Tabelle von der Newton-Raphson-Referenz `exact(double)` unabhängig. Gültig sind Kontrollpunkte mit `p1x, p2x ∈ [0, 1]`, damit `x(t)` monoton und die Kurve ein Funktionsgraph über x ist. Die y-Werte dürfen frei liegen (Überschwingen ist erlaubt). Grenze: Hat die Kurve an einem Rand unendliche Steigung (z. B. `p1 = (0, 1)`), liegt der Fehler der x-gleichmäßigen Tabelle bei etwa `0,027` statt unter `0,0005`. Das ist offen; eine Tabelle in Kurvenparameter-Abtastung würde dies beheben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLES` | `int` | `256` | Anzahl der x-Stützstellen der Tabelle. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CubicBezierLut(double p1x, double p1y, double p2x, double p2y)` | Baut die Tabelle für die angegebenen Kontrollpunkte. | `p1x`: x-Koordinate des ersten Kontrollpunkts, in `[0, 1]`<br>`p1y`: y-Koordinate des ersten Kontrollpunkts<br>`p2x`: x-Koordinate des zweiten Kontrollpunkts, in `[0, 1]`<br>`p2y`: y-Koordinate des zweiten Kontrollpunkts | `IllegalArgumentException`: wenn eine x-Koordinate außerhalb `[0, 1]` liegt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double evaluate(double x)` | Wertet die Kurve über die Tabelle aus. | `x`: Eingabe; wird auf `[0, 1]` geklemmt | y-Wert der Kurve bei `x`, linear zwischen den Stützstellen interpoliert | – |
| `double exact(double x)` | Exakte Auswertung: sucht `t` mit `x(t) = x` (Newton-Raphson mit Bisektions-Rückfall) und liefert `y(t)`. | `x`: Eingabe; wird auf `[0, 1]` geklemmt | y-Wert der exakten Kurve | – |

## `CurlNoise2D`

```text
final class CurlNoise2D
```

Divergenzfreie 2D-Strömungsfelder aus Gradientenrauschen per Curl-Operator (`#1105`). Ein skalares Potential `ψ` aus seeded Perlin-Gradientenrauschen liefert das Feld `u = (∂ψ/∂y, −∂ψ/∂x)`. Die Ableitungen sind zentrale Differenzen; deren gemischte Ableitungen kommutieren, daher ist die Divergenz des Feldes bis auf Rundung null. Simplex- und Worley-Rauschen sind hier nicht umgesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CurlNoise2D(long seed)` | Erzeugt ein deterministisches Potential für den Seed. | `seed`: Seed; gleicher Seed liefert identisches Feld | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double noise(double x, double y)` | Gradientenrauschen `ψ(x, y)` (ungefähr in `[-1, 1]`). | `x`: x-Koordinate<br>`y`: y-Koordinate | Rauschwert | – |
| `double[] curl(double x, double y, double[] out)` | Divergenzfreies Strömungsfeld `(∂ψ/∂y, −∂ψ/∂x)`. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`out`: Ziel `{u, v}` | `out` | – |

## `CurlNoise3D`

```text
final class CurlNoise3D
```

Divergenzfreie 3D-Wirbelfelder für Partikel, Rauch und Strömungen per Curl-Operator (`#1748`). Drei unabhängige Simplex-Potentiale `(Ψx, Ψy, Ψz)` liefern das Feld `v = ∇ × Ψ`. Die Ableitungen werden per zentraler Differenz mit Schrittweite `1e-4` berechnet; für jede Komponente von `v` entsteht so eine Divergenzfreiheit bis auf den Diskretisierungsfehler.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CurlNoise3D(long seed)` | Erzeugt ein Wirbelfeld für einen Seed. | `seed`: Seed; gleicher Seed liefert identisches Feld | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 velocity(double x, double y, double z)` | Geschwindigkeit des Wirbelfeldes an einer Position. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate | Vektor `∇ × Ψ` | – |

## `CurveSubdivider2D`

```text
final class CurveSubdivider2D
```

Verfeinerung geschlossener 2D-Polygone zu glatten Kurven nach dem Catmull-Clark-Schema (`#1535`). Für Polygone entartet das Catmull-Clark-Schema zur Kurvenvariante, der uniformen kubischen B-Spline-Verfeinerung: Eckpunkte werden zu `1/8·p(i−1) + 3/4·p(i) + 1/8·p(i+1)`, neue Kantenmitten zu `1/2·(p(i) + p(i+1))`. Jeder neue Punkt ist eine Konvexkombination alter Punkte, daher bleibt die Form in der konvexen Hülle des Kontrollpolygons. Die Verfeinerung verdoppelt die Eckenzahl je Stufe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] subdivide(double[] xy, int levels)` | Verfeinert ein geschlossenes Polygon um die angegebene Zahl an Stufen. | `xy`: Kontrollpunkte als `[x0, y0, x1, y1, …]`, mindestens drei Ecken<br>`levels`: Anzahl der Stufen, `0 … 10` | verfeinerte Punkte als `[x, y, …]` mit `2^levels · n` Ecken | `IllegalArgumentException`: bei weniger als drei Ecken oder ungültiger Stufenzahl |

## `DeformedAabbSolver`

```text
final class DeformedAabbSolver
```

Konservative Bounding-Boxen für gitter- und knochendeformierte 2D-Sprites (`#1601`). Gitterdeformation: Bernstein-Gitter liegen in der konvexen Hülle ihrer Kontrollpunkte. Die AABB der Kontrollpunkte umschließt daher jede Pose. Knochendeformation (lineares Blending mit Gewichten, die sich zu eins summieren): Jeder Vertex ist eine Konvexkombination der Knochentransformationen seines Ruhepunktes. Die Vereinigung der AABBs der transformierten Ruhebox umschließt jede Kombination.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] lattice(double[] controlXY, int cols, int rows)` | Schranke für ein Bernstein-Gitter aus `cols × rows` Kontrollpunkten. | `controlXY`: Kontrollpunkte zeilenweise `[x0, y0, x1, y1, …]`, Länge `2·cols·rows`<br>`cols`: Spaltenzahl, mindestens zwei<br>`rows`: Zeilenzahl, mindestens zwei | `[minX, minY, maxX, maxY]` | `IllegalArgumentException`: bei ungültiger Gittergröße |
| `static double[] skinned(double[] restBox, double[] bones)` | Schranke für knochendeformierte Sprites: Vereinigung der AABBs der transformierten Ruhebox je Knochen. | `restBox`: Ruhebox `[minX, minY, maxX, maxY]`<br>`bones`: Knochen als `[cos, sin, tx, ty, …]` (Rotation und Translation je Knochen) | `[minX, minY, maxX, maxY]` | `IllegalArgumentException`: bei ungültigen Längen oder ohne Knochen |

## `DeformMath2D`

```text
final class DeformMath2D
```

Allokationsfreie 2D-Deformationsmathematik (`#1445`): Dual-Quaternion-Knochen-Interpolation (planare Dual-Quaternionen / „dual complex numbers“) sowie Bernstein- und Catmull-Rom-Lattice-Evaluation (Free-Form-Deformation). Dual-Quaternion-Layout (4 `double` ab `offset`): `[c, s, dx, dy]` mit dem Realteil `(c, s) = (cos θ/2, sin θ/2)` (Rotation um die z-Achse) und dem Dualteil `(dx, dy) = ½ · t ⊗ q_r`. Realteil und Dualteil sind in 2D automatisch orthogonal; nach der Normierung des Realteils beschreibt jede gewichtete Mischung daher exakt eine starre Bewegung: Rotationsmatrix mit Determinante `(c² + s²)² = 1`, also volumen- (flächen-)erhaltend und ohne Einschnürung. Lattices sind Gitter aus `cols × rows` Kontrollpunkten, zeilenweise verschränkt `x, y` gespeichert (`(row * cols + col) * 2`). Alle Methoden sind statisch, allokationsfrei und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DQ_STRIDE` | `int` | `4` | Anzahl `double` je Dual-Quaternion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] fromRigid(double angle, double tx, double ty, double[] out, int offset)` | Schreibt die Dual-Quaternion einer starren Bewegung (erst Rotation, dann Translation). | `angle`: Drehwinkel in Radiant (gegen den Uhrzeigersinn)<br>`tx`: Translation x<br>`ty`: Translation y<br>`out`: Zielarray<br>`offset`: Startindex in `out` | `out` | – |
| `static double[] blend(double[] dqs, double[] weights, int count, double[] out, int offset)` | Mischt `count` Knochen-Dual-Quaternionen gewichtet (DLB, mit Antipoden-Korrektur gegen den ersten Knochen) und normiert das Ergebnis auf Einheitslänge. | `dqs`: Dual-Quaternionen, je `DQ_STRIDE` Einträge<br>`weights`: Gewichte (beliebige Summe `!= 0`)<br>`count`: Anzahl der Knochen (`>= 1`)<br>`out`: Zielarray (mindestens 4 Einträge ab `offset`)<br>`offset`: Startindex in `out` | `out` | `IllegalArgumentException`: wenn die Mischung degeneriert (Realteil-Norm 0) |
| `static double[] interpolate(double[] a, int aOff, double[] b, int bOff, double t, double[] out, int offset)` | Interpoliert zwei Knochen-Transformationen (gewichtete Mischung `1 - t` / `t`). | `a`: erste Dual-Quaternion (4 Einträge ab `aOff`)<br>`aOff`: Startindex in `a`<br>`b`: zweite Dual-Quaternion (4 Einträge ab `bOff`)<br>`bOff`: Startindex in `b`<br>`t`: Mischfaktor in `[0, 1]`<br>`out`: Zielarray<br>`offset`: Startindex in `out` | `out` | – |
| `static double realNorm(double[] dq, int offset)` | Liefert die Norm des Realteils (für Einheits-Dual-Quaternionen `1`). | `dq`: Dual-Quaternion<br>`offset`: Startindex | `sqrt(c² + s²)` | – |
| `static double[] toMatrix(double[] dq, int offset, double[] out)` | Wandelt eine Dual-Quaternion in eine affine 2×3-Matrix `[m00, m01, m10, m11, tx, ty]`. | `dq`: Dual-Quaternion<br>`offset`: Startindex in `dq`<br>`out`: Zielarray mit mindestens 6 Einträgen | `out` | – |
| `static double determinant(double[] dq, int offset)` | Liefert die Determinante des linearen Anteils (`(c² + s²)²`). | `dq`: Dual-Quaternion<br>`offset`: Startindex | Determinante (für Einheits-Dual-Quaternionen `1`) | – |
| `static double[] transformPoint(double[] dq, int offset, double x, double y, double[] out)` | Transformiert einen Punkt mit einer Einheits-Dual-Quaternion. | `dq`: Dual-Quaternion<br>`offset`: Startindex in `dq`<br>`x`: Punkt x<br>`y`: Punkt y<br>`out`: Zielarray mit mindestens zwei Einträgen | `out` | – |
| `static double[] bernsteinLattice(double[] grid, int cols, int rows, double u, double v, double[] out)` | Wertet ein Bernstein-(Bézier-)Lattice vom Grad `(cols - 1) × (rows - 1)` aus. | `grid`: Kontrollpunkte zeilenweise verschränkt<br>`cols`: Spaltenanzahl (`>= 2`)<br>`rows`: Zeilenanzahl (`>= 2`)<br>`u`: Parameter in Spaltenrichtung, `[0, 1]`<br>`v`: Parameter in Zeilenrichtung, `[0, 1]`<br>`out`: Zielarray mit mindestens zwei Einträgen | `out` | – |
| `static double[] catmullRomLattice(double[] grid, int cols, int rows, double u, double v, double[] out)` | Wertet ein bikubisches, uniformes Catmull-Rom-Lattice aus (Ränder durch Wiederholung geklemmt); das Ergebnis interpoliert die Kontrollpunkte. | `grid`: Kontrollpunkte zeilenweise verschränkt<br>`cols`: Spaltenanzahl (`>= 2`)<br>`rows`: Zeilenanzahl (`>= 2`)<br>`u`: Parameter in Spaltenrichtung, `[0, 1]`<br>`v`: Parameter in Zeilenrichtung, `[0, 1]`<br>`out`: Zielarray mit mindestens zwei Einträgen | `out` | – |

## `DollySpline`

```text
final class DollySpline
```

Bogenlängen-parametrisierte Kamera-Dolly-Schiene aus zentripetalen Catmull-Rom- oder kubischen Hermite-Segmenten in beliebiger Dimension (typisch 2D oder 3D) (`#1643`). Die Schiene besitzt eine `ArcLengthTable` mit gleichförmig in der Bogenlänge abgetasteter Umkehrtabelle; `positionAtDistance(double, double[])` liefert daher zu einer Soll-Wegstrecke den Punkt mit exakt dieser zurückgelegten Bogenlänge — unabhängig davon, wie ungleich die Kontrollpunkte verteilt sind. Eine Kamera, deren Soll-Strecke linear in der Zeit wächst, fährt somit ruckfrei mit konstanter Geschwindigkeit. Abfragen sind allokationsfrei; Instanzen sind unveränderlich und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SAMPLES` | `int` | `256` | Standardanzahl gleichförmiger Bogenlängen-Abtastintervalle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DollySpline catmullRom(double[] points, int dimension, int samples)` | Erzeugt eine zentripetale Catmull-Rom-Schiene (`alpha = 0.5`). | `points`: Kontrollpunkte verschränkt (z. B. `x0, y0, z0, x1, …`); wird kopiert<br>`dimension`: Dimension der Punkte (`>= 1`)<br>`samples`: Anzahl gleichförmiger Bogenlängen-Abtastintervalle (`>= 1`) | neue Schiene | `IllegalArgumentException`: bei ungültigen Argumenten |
| `static DollySpline hermite(double[] points, double[] tangents, int dimension, int samples)` | Erzeugt eine kubische Hermite-Schiene mit expliziten Tangenten und uniformen Knoten `0 … n-1`. | `points`: Kontrollpunkte verschränkt; wird kopiert<br>`tangents`: Tangenten (Ableitung nach `u`) verschränkt, gleiche Länge wie `points`<br>`dimension`: Dimension der Punkte (`>= 1`)<br>`samples`: Anzahl gleichförmiger Bogenlängen-Abtastintervalle (`>= 1`) | neue Schiene | `IllegalArgumentException`: bei ungültigen Argumenten |
| `int dimension()` | Liefert die Punktdimension. | – | Dimension | – |
| `double length()` | Liefert die Gesamtlänge der Schiene. | – | Bogenlänge | – |
| `ArcLengthTable arcLengthTable()` | Liefert die zugrunde liegende Bogenlängentabelle. | – | Tabelle | – |
| `double parameterAtDistance(double distance)` | Liefert den Kurvenparameter zu einer Soll-Wegstrecke. | `distance`: Bogenlänge ab Schienenanfang (wird auf `[0, length]` begrenzt) | Parameter `u` | – |
| `double[] positionAtDistance(double distance, double[] out)` | Liefert die Position zu einer Soll-Wegstrecke. | `distance`: Bogenlänge ab Schienenanfang<br>`out`: Zielarray mit mindestens `dimension()` Einträgen | `out` | – |
| `double[] directionAtDistance(double distance, double[] out)` | Liefert die normierte Fahrtrichtung zu einer Soll-Wegstrecke. | `distance`: Bogenlänge ab Schienenanfang<br>`out`: Zielarray mit mindestens `dimension()` Einträgen | `out` (Nullvektor bei verschwindender Geschwindigkeit) | – |
| `double[] positionAtParameter(double u, double[] out)` | Wertet die Position am Kurvenparameter aus. | `u`: Kurvenparameter (wird begrenzt)<br>`out`: Zielarray mit mindestens `dimension()` Einträgen | `out` | – |
| `double speedAtParameter(double u)` | Liefert die Bahngeschwindigkeit `\|dP/du\|` am Kurvenparameter. | `u`: Kurvenparameter | Betrag der Ableitung | – |

## `DualNumber`

```text
final record DualNumber
```

Vorwärtsmodus-Automatische-Differenzierung mit dualen Zahlen `a + b·ε` (`ε² = 0`, `#1152`). Jede Operation trägt Funktionswert und Ableitung gleichzeitig mit; damit entfallen endliche Differenzen in Newton-Lösern und inverser Kinematik.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | Funktionswert |
| `deriv` | `double` | Ableitung nach der Eingangsvariablen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DualNumber(double value, double deriv)` | – | `value`<br>`deriv` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DualNumber constant(double c)` | Konstante ohne Ableitung. | `c`: Wert | duale Zahl `(c, 0)` | – |
| `static DualNumber variable(double x)` | Eingangsvariable mit Ableitung 1. | `x`: Wert | duale Zahl `(x, 1)` | – |
| `DualNumber add(DualNumber o)` | Summe. | `o`: Summand | `this + o` | – |
| `DualNumber sub(DualNumber o)` | Differenz. | `o`: Subtrahend | `this − o` | – |
| `DualNumber mul(DualNumber o)` | Produkt mit Produktregel. | `o`: Faktor | `this · o` | – |
| `DualNumber div(DualNumber o)` | Quotient mit Quotientenregel. | `o`: Nenner | `this / o` | – |
| `DualNumber sin()` | Sinus mit Kettenregel. | – | `sin(this)` | – |
| `DualNumber cos()` | Kosinus mit Kettenregel. | – | `cos(this)` | – |
| `DualNumber exp()` | Exponentialfunktion. | – | `exp(this)` | – |
| `DualNumber log()` | Natürlicher Logarithmus. | – | `ln(this)` | – |
| `DualNumber sqrt()` | Quadratwurzel. | – | `sqrt(this)` | – |
| `DualNumber pow(double n)` | Potenz mit konstantem Exponenten. | `n`: Exponent | `this^n` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |
| `double deriv()` | – | – | – | – |

## `DualQuatSkinning`

```text
final class DualQuatSkinning
```

Allokationsfreie 3D-Dual-Quaternion-Skinning-Mathematik (`#1642`). Layout (8 `double` ab `offset`): Realteil `[qx, qy, qz, qw]`, Dualteil `[dx, dy, dz, dw] = ½ · (t, 0) ⊗ q_r`. Die gewichtete Mischung (Dual Quaternion Linear Blending, Kavan et al.) mit Antipoden-Korrektur und Normierung ergibt stets eine starre Bewegung: Anders als beim Linear-Blend-Skinning entsteht bei starken Verdrillungen (z. B. 180°-Armdrehung) keine „Candy-Wrapper“-Einschnürung und kein Volumenverlust. Alle Methoden sind statisch, allokationsfrei und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STRIDE` | `int` | `8` | Anzahl `double` je Dual-Quaternion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] fromRotationTranslation(double qx, double qy, double qz, double qw, double tx, double ty, double tz, double[] out, int offset)` | Schreibt die Dual-Quaternion einer starren Bewegung (erst Rotation, dann Translation). | `qx`: Rotationsquaternion x (normiert)<br>`qy`: Rotationsquaternion y<br>`qz`: Rotationsquaternion z<br>`qw`: Rotationsquaternion w<br>`tx`: Translation x<br>`ty`: Translation y<br>`tz`: Translation z<br>`out`: Zielarray<br>`offset`: Startindex in `out` | `out` | – |
| `static double[] fromAxisAngleAround(double ax, double ay, double az, double angle, double px, double py, double pz, double[] out, int offset)` | Schreibt die Dual-Quaternion einer Rotation um eine Achse durch einen Drehpunkt. | `ax`: Achse x (wird normiert)<br>`ay`: Achse y<br>`az`: Achse z<br>`angle`: Drehwinkel in Radiant<br>`px`: Drehpunkt x<br>`py`: Drehpunkt y<br>`pz`: Drehpunkt z<br>`out`: Zielarray<br>`offset`: Startindex in `out` | `out` | – |
| `static double[] blend(double[] dqs, double[] weights, int count, double[] out, int offset)` | Mischt `count` Knochen-Dual-Quaternionen gewichtet (DLB), mit Antipoden-Korrektur gegen den ersten Knochen, Normierung und Orthogonalisierung des Dualteils. | `dqs`: Dual-Quaternionen, je `STRIDE` Einträge<br>`weights`: Gewichte<br>`count`: Anzahl der Knochen (`>= 1`)<br>`out`: Zielarray (mindestens 8 Einträge ab `offset`)<br>`offset`: Startindex in `out` | `out` | `IllegalArgumentException`: wenn die Mischung degeneriert (Realteil-Norm 0) |
| `static double[] transformPoint(double[] dq, int offset, double x, double y, double z, double[] out)` | Transformiert einen Punkt mit einer Einheits-Dual-Quaternion. | `dq`: Dual-Quaternion<br>`offset`: Startindex in `dq`<br>`x`: Punkt x<br>`y`: Punkt y<br>`z`: Punkt z<br>`out`: Zielarray mit mindestens drei Einträgen | `out` | – |

## `Easing`

```text
final class Easing
```

Standard easing curves and cubic Bezier evaluation for ATL animations and UI transitions.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float linear(float t)` | Evaluates the linear curve on `t` clamped to `[0, 1]`. | `t`: normalized progress | clamped `t` in `[0, 1]` | – |
| `static float ease(float t)` | Evaluates the standard CSS `ease` curve `cubic-bezier(0.25, 0.1, 0.25, 1.0)`. | `t`: normalized progress (clamped to `[0, 1]`) | eased progress | – |
| `static float easeIn(float t)` | Evaluates the CSS `ease-in` curve `cubic-bezier(0.42, 0.0, 1.0, 1.0)`. | `t`: normalized progress (clamped to `[0, 1]`) | eased progress | – |
| `static float easeOut(float t)` | Evaluates the CSS `ease-out` curve `cubic-bezier(0.0, 0.0, 0.58, 1.0)`. | `t`: normalized progress (clamped to `[0, 1]`) | eased progress | – |
| `static float easeInOut(float t)` | Evaluates the CSS `ease-in-out` curve `cubic-bezier(0.42, 0.0, 0.58, 1.0)`. | `t`: normalized progress (clamped to `[0, 1]`) | eased progress | – |
| `static float smoothstep(float t)` | Evaluates the Hermite smoothstep curve `t * t * (3 - 2 * t)` with `t` clamped to `[0, 1]`. | `t`: normalized progress | smoothed progress in `[0, 1]` | – |
| `static float cubicBezier(float t, float p1x, float p1y, float p2x, float p2y)` | Evaluates a CSS-style cubic Bezier easing curve with endpoints `P0=(0, 0)` and `P3=(1, 1)` and intermediate control points `P1=(p1x, p1y)` and `P2=(p2x, p2y)`. Input `t` is clamped to `[0, 1]`. Control point X coordinates must lie in `[0, 1]`. Y coordinates may lie outside `[0, 1]` to produce overshoot/bounce curves. | `t`: normalized time progress (clamped to `[0, 1]`)<br>`p1x`: first control point X in `[0, 1]`<br>`p1y`: first control point Y<br>`p2x`: second control point X in `[0, 1]`<br>`p2y`: second control point Y | evaluated Y value along the cubic Bezier curve | `IllegalArgumentException`: if `p1x` or `p2x` is outside `[0, 1]` or non-finite |
| `static float evaluate(Easing.EaseType type, float t)` | Evaluates the specified `EaseType` for `t` clamped to `[0, 1]`. | `type`: easing preset (non-null)<br>`t`: normalized progress | eased progress | – |

## `Easing.EaseType`

```text
static final enum Easing.EaseType
```

Built-in easing curve presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Constant speed: `f(t) = t`. |
| `EASE` | Standard CSS ease curve: `cubic-bezier(0.25, 0.1, 0.25, 1.0)`. |
| `EASE_IN` | Slow start, accelerating end: `cubic-bezier(0.42, 0.0, 1.0, 1.0)`. |
| `EASE_OUT` | Fast start, decelerating end: `cubic-bezier(0.0, 0.0, 0.58, 1.0)`. |
| `EASE_IN_OUT` | Smooth acceleration and deceleration: `cubic-bezier(0.42, 0.0, 0.58, 1.0)`. |
| `SMOOTHSTEP` | Hermite smoothstep polynomial: `t^2 * (3 - 2t)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Easing.EaseType[] values()` | – | – | – | – |
| `static Easing.EaseType valueOf(String name)` | – | `name` | – | – |

## `FastMarchingDistance`

```text
final class FastMarchingDistance
```

Fast-Marching-Methode (Sethian) für die Eikonal-Gleichung `|∇T| = F` auf einem 2D-Raster (`#1219`). Erster Ordnung mit Godunov-Upwind-Update auf den vier Nachbarn. Jeder Knoten wird einmal finalisiert; die Reihenfolge verwaltet eine Prioritätswarteschlange. Ergebnis ist die geodätische Distanz zu den Quellen bei konstanter Geschwindigkeit `F = 1`; ohne Sonderbehandlung der Diagonalen treten gitterbedingte Abweichungen von exakten Kreisen auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] distances(int width, int height, int[] sources)` | Berechnet die Distanz jedes Rasterknotens zur nächsten Quelle. | `width`: Breite in Knoten (positiv)<br>`height`: Höhe in Knoten (positiv)<br>`sources`: Quellindizes `x + y·width` | Distanzfeld, Zeilen-major, `INF` für unerreichbare Knoten | `IllegalArgumentException`: bei ungültigen Maßen oder Quellen |

## `Fixed32`

```text
final class Fixed32
```

Q16.16-Festkomma-Arithmetik auf `int` mit Sättigung (`#1098`). Trigonometrie `sin(int)` und `cos(int)` laufen als Ganzzahl-CORDIC in Q2.30 nach Viertelkreis-Reduktion; die Konstanten werden mit `StrictMath` berechnet, daher auf allen Plattformen bitidentisch. Genauigkeit: wenige ULP für `|x| ≲ 1000 rad`. `sqrt(int)` liefert den Ganzzahl-Floor der exakten Wurzel. Alle Werte sind Rohwerte `raw = round(x · 2^16)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAC_BITS` | `int` | `16` | Anzahl Nachkommabits. |
| `ONE` | `int` | `65536` | Rohwert der Zahl 1.0. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int fromInt(int value)` | Wandelt eine Ganzzahl in Q16.16 um (gesättigt). | `value`: Ganzzahl | Rohwert | – |
| `static int fromDouble(double value)` | Wandelt einen `double` in Q16.16 um (gerundet, gesättigt). | `value`: Wert | Rohwert | – |
| `static double toDouble(int raw)` | Wandelt einen Rohwert in `double`. | `raw`: Rohwert | Zahlenwert | – |
| `static int add(int a, int b)` | Addition mit Sättigung. | `a`: erster Rohwert<br>`b`: zweiter Rohwert | Summe als Rohwert | – |
| `static int mul(int a, int b)` | Multiplikation mit Rundung und Sättigung. | `a`: erster Rohwert<br>`b`: zweiter Rohwert | Produkt als Rohwert | – |
| `static int sqrt(int raw)` | Quadratwurzel als Ganzzahl-Floor des exakten Ergebnisses. | `raw`: Rohwert (nicht negativ) | Rohwert von `sqrt(raw / 2^16)` | `IllegalArgumentException`: bei negativem Argument |
| `static int sin(int angleRaw)` | Sinus eines Winkels in Radiant. | `angleRaw`: Winkel als Q16.16-Rohwert | Sinus als Rohwert | – |
| `static int cos(int angleRaw)` | Kosinus eines Winkels in Radiant. | `angleRaw`: Winkel als Q16.16-Rohwert | Kosinus als Rohwert | – |

## `Fixed64`

```text
final class Fixed64
```

Q32.32-Festkomma-Arithmetik auf `long` mit Sättigung (`#1098`). Die Multiplikation nutzt das volle 128-Bit-Produkt (`Math#multiplyHigh(long, long)`), die Wurzel ist der exakte Ganzzahl-Floor über `BigInteger#sqrt()`. Trigonometrie ist für Q32.32 nicht implementiert; dafür steht `Fixed32` bereit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAC_BITS` | `int` | `32` | Anzahl Nachkommabits. |
| `ONE` | `long` | `4294967296` | Rohwert der Zahl 1.0. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long fromLong(long value)` | Wandelt eine Ganzzahl in Q32.32 um (gesättigt). | `value`: Ganzzahl | Rohwert | – |
| `static long fromDouble(double value)` | Wandelt einen `double` in Q32.32 um (gerundet, gesättigt). | `value`: Wert | Rohwert | – |
| `static double toDouble(long raw)` | Wandelt einen Rohwert in `double`. | `raw`: Rohwert | Zahlenwert | – |
| `static long add(long a, long b)` | Addition mit Sättigung. | `a`: erster Rohwert<br>`b`: zweiter Rohwert | Summe als Rohwert | – |
| `static long mul(long a, long b)` | Multiplikation mit Sättigung (Abschneiden der Nachkommabits über das 128-Bit-Produkt). | `a`: erster Rohwert<br>`b`: zweiter Rohwert | Produkt als Rohwert | – |
| `static long sqrt(long raw)` | Quadratwurzel als Ganzzahl-Floor des exakten Ergebnisses. | `raw`: Rohwert (nicht negativ) | Rohwert von `sqrt(raw / 2^32)` | `IllegalArgumentException`: bei negativem Argument |

## `FixedPoint`

```text
final class FixedPoint
```

Q16.16-Festkomma-Arithmetik auf `int` (`#5023`): 16 Vorkomma- und 16 Nachkommabits. Alle Operationen sind reine Ganzzahl-Arithmetik und damit auf jeder JVM und Plattform bitidentisch; Überläufe der Zwischenwerte werden über `long` vermieden, Ergebnisse werden in den `int`-Bereich gesättigt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRACTION_BITS` | `int` | `16` | Anzahl der Nachkommabits. |
| `ONE` | `int` | `65536` | Der Wert 1,0 im Q16.16-Format. |
| `HALF` | `int` | `32768` | Der Wert 0,5 im Q16.16-Format. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int fromInt(int value)` | Wandelt eine Ganzzahl in Q16.16 um (gesättigt). | `value`: Ganzzahl | Festkommawert | – |
| `static int ratio(int numerator, int denominator)` | Wandelt einen Bruch `numerator / denominator` exakt gerundet (zur Null hin) in Q16.16 um. | `numerator`: Zähler<br>`denominator`: Nenner (ungleich 0) | Festkommawert | `ArithmeticException`: bei Nenner 0 |
| `static int toIntFloor(int fixed)` | Ganzzahliger Anteil (Abrunden Richtung minus unendlich). | `fixed`: Festkommawert | ganzzahliger Anteil | – |
| `static double toDouble(int fixed)` | Nur zur Anzeige: Umrechnung nach `double` (nicht in der Simulation verwenden). | `fixed`: Festkommawert | Näherungswert | – |
| `static int add(int a, int b)` | Gesättigte Addition. | `a`: Summand<br>`b`: Summand | `a + b` | – |
| `static int sub(int a, int b)` | Gesättigte Subtraktion. | `a`: Minuend<br>`b`: Subtrahend | `a - b` | – |
| `static int mul(int a, int b)` | Multiplikation mit Rundung zur Null hin (gesättigt). | `a`: Faktor<br>`b`: Faktor | `a * b` | – |
| `static int div(int a, int b)` | Division mit Rundung zur Null hin (gesättigt). | `a`: Dividend<br>`b`: Divisor (ungleich 0) | `a / b` | `ArithmeticException`: bei Divisor 0 |
| `static int sqrt(int a)` | Quadratwurzel per ganzzahligem Newton-Verfahren (abgerundet); negative Eingaben liefern 0. | `a`: Festkommawert | `sqrt(a)` | – |
| `static int clamp(int value, int min, int max)` | Begrenzt einen Wert auf `[min, max]`. | `value`: Wert<br>`min`: Untergrenze<br>`max`: Obergrenze | begrenzter Wert | – |

## `FourierContour2D`

```text
final class FourierContour2D
```

Fourier-Epizyklen für geschlossene 2D-Konturen (`#1195`). Die diskrete Fourier-Transformation der komplexen Punktfolge `z_k = x_k + i·y_k` liefert Koeffizienten `c_m`; die Rekonstruktion `z(t) = Σ c_m · e^{i·2π·m·t}` läuft über die `N` Frequenzen mit dem kleinsten `|m|` (Reihenfolge 0, 1, −1, 2, −2, …), also `N` rotierende Kreise.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FourierContour2D.Epicycles compute(double[] xy, int count)` | Berechnet die `count` Epizyklen mit kleinstem `\|m\|`. | `xy`: Konturpunkte `x0, y0, …` (geschlossen, gleichmäßig in der Parametrisierung)<br>`count`: Anzahl Epizyklen (positiv, höchstens Punktzahl) | Epizyklen | `IllegalArgumentException`: bei ungültigen Eingaben |
| `static double[] evaluate(FourierContour2D.Epicycles e, double t, double[] out)` | Auswertung der Epizyklen bei Parameter `t ∈ [0, 1)`. | `e`: Epizyklen<br>`t`: Parameter<br>`out`: Ziel `{x, y}` | `out` | – |

## `FourierContour2D.Epicycles`

```text
static final record FourierContour2D.Epicycles
```

Epizyklen: Frequenzen und komplexe Koeffizienten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `freq` | `int[]` | Frequenzen `m` |
| `re` | `double[]` | Realteile der Koeffizienten |
| `im` | `double[]` | Imaginärteile der Koeffizienten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Epicycles(int[] freq, double[] re, double[] im)` | – | `freq`<br>`re`<br>`im` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int[] freq()` | – | – | – | – |
| `double[] re()` | – | – | – | – |
| `double[] im()` | – | – | – | – |

## `FrustumCuller3D`

```text
final class FrustumCuller3D
```

Allokationsfreies Frustum-Culling von 3D-AABBs in SoA-Arrays (`#1697`). Die sechs Frustumebenen werden als `(nx, ny, nz, d)` mit normierter Normale in einem 24er-Array abgelegt; Boxen liegen als Mittelpunkte `(cx, cy, cz)` und halbe Ausdehnungen `(ex, ey, ez)` in getrennten Arrays. Ein Test entscheidet exakt über den positiven Eckpunkt einer Box: Liegt er auf der Außenseite einer Ebene, ist die gesamte Box außen. Die Schleife ist planweise über alle Boxen geschrieben, damit der JIT sie vektorisieren kann; sie allokiert nichts.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void planesFromViewProjection(float[] m, float[] outPlanes)` | Extrahiert die sechs Frustumebenen aus einer View-Projection-Matrix (Gribb/Hartmann). | `m`: column-major 4×4-Matrix mit 16 Werten (OpenGL-Konvention)<br>`outPlanes`: Ziel mit 24 Werten `(nx, ny, nz, d)` je Ebene: links, rechts, unten, oben, nah, fern | – | `IllegalArgumentException`: bei zu kurzen Arrays |
| `static int cull(float[] planes, float[] cx, float[] cy, float[] cz, float[] ex, float[] ey, float[] ez, int n, int[] outside)` | Culling aller Boxen gegen die Ebenen. | `planes`: sechs Ebenen, 24 Werte<br>`cx`: Mittelpunkte x<br>`cy`: Mittelpunkte y<br>`cz`: Mittelpunkte z<br>`ex`: halbe Ausdehnungen x<br>`ey`: halbe Ausdehnungen y<br>`ez`: halbe Ausdehnungen z<br>`n`: Anzahl Boxen<br>`outside`: Arbeitsfeld der Länge `≥ n`; `1` markiert eine verworfene Box | Anzahl sichtbarer Boxen | `IllegalArgumentException`: bei zu kurzen Arrays |

## `Interval2D`

```text
final class Interval2D
```

Intervall-Arithmetik für garantiert konservative 2D-Hüllen (`#1218`). Ein Kubik-Bézier-Segment wird über einem Parameterintervall `[t0, t1]` in Bernstein-Form mit Intervall-Arithmetik ausgewertet; das Ergebnis enthält alle Kurvenpunkte des Teilintervalls. Liegt die so berechnete Hülle außerhalb eines Zielrechtecks, gibt es für dieses Teilintervall garantiert keinen Schnittpunkt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Interval2D.Box cubicHull(double[] controlXY, double t0, double t1)` | Konservative Hülle eines kubischen Bézier-Segments über dem Parameterintervall `[t0, t1]`. | `controlXY`: Kontrollpunkte `x0, y0, …, x3, y3`<br>`t0`: unterer Parameter in `[0, 1]`<br>`t1`: oberer Parameter in `[0, 1]` | umschließendes Rechteck | `IllegalArgumentException`: bei falscher Länge oder ungültigem Parameterintervall |

## `Interval2D.Box`

```text
static final record Interval2D.Box
```

Achsenparalleles Rechteck aus zwei Intervallen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `Interval2D.Interval` | x-Intervall |
| `y` | `Interval2D.Interval` | y-Intervall |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(Interval2D.Interval x, Interval2D.Interval y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean overlaps(Interval2D.Box o)` | Prüft Überlappung zweier Rechtecke. | `o`: anderes Rechteck | `true`, wenn sie sich schneiden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Interval2D.Interval x()` | – | – | – | – |
| `Interval2D.Interval y()` | – | – | – | – |

## `Interval2D.Interval`

```text
static final record Interval2D.Interval
```

Abgeschlossenes Intervall `[lo, hi]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lo` | `double` | untere Grenze |
| `hi` | `double` | obere Grenze |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Interval(double lo, double hi)` | – | `lo`<br>`hi` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Interval2D.Interval of(double a, double b)` | Erzeugt ein Intervall; die Grenzen werden sortiert. | `a`: erste Grenze<br>`b`: zweite Grenze | Intervall | – |
| `Interval2D.Interval add(Interval2D.Interval o)` | Summe. | `o`: Summand | Intervall-Summe | – |
| `Interval2D.Interval mul(Interval2D.Interval o)` | Produkt. | `o`: Faktor | Intervall-Produkt (alle vier Eckprodukte) | – |
| `Interval2D.Interval scale(double k)` | Skalierung mit einer Konstanten. | `k`: Faktor | skaliertes Intervall | – |
| `boolean overlaps(Interval2D.Interval o)` | Prüft, ob sich zwei Intervalle schneiden. | `o`: anderes Intervall | `true`, wenn der Schnitt nicht leer ist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double lo()` | – | – | – | – |
| `double hi()` | – | – | – | – |

## `JumpFloodSDF2D`

```text
final class JumpFloodSDF2D
```

Jump-Flooding-Generator für vorzeichenbehaftete 2D-Distanzfelder (`#1427`). Eingabe ist eine Belegungsmaske (Licht-Occluder, Kollisions-Sprites): Wert `!= 0` bedeutet „innen“. Für jedes Pixel wird der Abstand (in Pixeln, zwischen Pixelmittelpunkten) zum nächsten Pixel der jeweils anderen Klasse bestimmt; außen positiv, innen negativ. Der Algorithmus folgt exakt dem GPU-Verfahren (Rong &amp; Tan): `ceil(log2(max(w, h)))` Ping-Pong-Durchläufe mit halbierter Sprungweite, umrahmt von einem Vorpass mit Sprungweite 1 und zwei Korrekturpasses (2, 1) — Variante „1+JFA+2“, also `O(log N)` Passes. Beide Saatklassen (innen/außen) werden im selben Durchlauf propagiert, genau wie in `JFA_STEP_COMPUTE_GLSL`, dessen Logik diese CPU-Implementierung Zeile für Zeile entspricht. Instanzen halten ihre Arbeitspuffer und sind nach der Konstruktion allokationsfrei wiederverwendbar; sie sind nicht threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `JFA_STEP_COMPUTE_GLSL` | `String` | `"#version 430 core layout(local_size_x = 8, local_size_y = 8) in; layout(rg32i, binding = 0) uniform readonly iimage2D uSeedsIn; layout(rg32i, binding = 1) uniform writeonly iimage2D uSeedsOut; uniform int uStep; uniform ivec2 uSize; float dist2(int seed, ivec2 p) { ivec2 s = ivec2(seed % uSize.x, seed / uSize.x); vec2 d = vec2(s - p); return dot(d, d); } void main() { ivec2 p = ivec2(gl_GlobalInvocationID.xy); if (p.x >= uSize.x \|\| p.y >= uSize.y) { return; } ivec2 best = ivec2(-1, -1); vec2 bestD = vec2(3.0e38, 3.0e38); for (int dy = -1; dy <= 1; dy++) { for (int dx = -1; dx <= 1; dx++) { ivec2 q = p + ivec2(dx, dy) * uStep; if (q.x < 0 \|\| q.y < 0 \|\| q.x >= uSize.x \|\| q.y >= uSize.y) { continue; } ivec2 cand = imageLoad(uSeedsIn, q).xy; if (cand.x >= 0) { float d = dist2(cand.x, p); if (d < bestD.x) { bestD.x = d; best.x = cand.x; } } if (cand.y >= 0) { float d = dist2(cand.y, p); if (d < bestD.y) { bestD.y = d; best.y = cand.y; } } } } imageStore(uSeedsOut, p, ivec4(best, 0, 0)); } "` | GLSL-4.30-Compute-Shader eines JFA-Schritts (Ping-Pong zwischen zwei `rg32i`-Bildern; je Pixel die nächste Innen- und Außen-Saat als lineare Indizes, `-1` = keine). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JumpFloodSDF2D(int width, int height)` | Erzeugt einen Generator für ein festes Raster und allokiert alle Arbeitspuffer. | `width`: Breite in Pixeln (größer 0)<br>`height`: Höhe in Pixeln (größer 0) | `IllegalArgumentException`: bei nicht positiven Abmessungen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Liefert die Rasterbreite. | – | Breite in Pixeln | – |
| `int height()` | Liefert die Rasterhöhe. | – | Höhe in Pixeln | – |
| `static int passCount(int width, int height)` | Liefert die Anzahl der Flood-Durchläufe für ein Raster: ein Vorpass mit Sprungweite 1, `ceil(log2(max(w, h)))` Sprung-Passes (`N/2 … 1`) und zwei Korrekturpasses mit Sprungweite 2 und 1 („1+JFA+2“) — insgesamt `ceil(log2 N) + 3`. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | Anzahl der Compute-Passes | – |
| `static int stepOfPass(int pass, int passes)` | Liefert die Sprungweite eines Passes der Folge `1, N/2, …, 2, 1, 2, 1`. | `pass`: Pass-Index ab `0`<br>`passes`: Gesamtzahl laut `passCount(int, int)` | Sprungweite in Pixeln | – |
| `int lastPassCount()` | Liefert die Anzahl der im letzten `compute(byte[], float[])`-Aufruf ausgeführten Passes. | – | Pass-Anzahl (`0` vor dem ersten Aufruf) | – |
| `float[] compute(byte[] mask, float[] out)` | Berechnet das vorzeichenbehaftete Distanzfeld per Jump-Flooding. | `mask`: Belegungsmaske (`width * height`, Zeilen von oben; `!= 0` = innen)<br>`out`: Zielpuffer (`width * height`) oder `null` für einen neuen Puffer | Distanzen in Pixeln, außen positiv, innen negativ; ohne Gegenklasse `+/- (width + height)` | `IllegalArgumentException`: bei falscher Puffergröße |
| `static float[] exactSignedDistance(byte[] mask, int width, int height)` | Exakte Referenz: vorzeichenbehaftete euklidische Distanztransformation nach Felzenszwalb/Huttenlocher in `O(w * h)` mit identischer Distanzdefinition wie `compute(byte[], float[])`. | `mask`: Belegungsmaske (`!= 0` = innen)<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | exakte Distanzen, außen positiv, innen negativ | `IllegalArgumentException`: bei falscher Maskengröße |

## `JumpFloodSDF3D`

```text
final class JumpFloodSDF3D
```

Vorzeichenbehaftetes 3D-Distanzfeld eines Dreiecksnetzes per Jump-Flooding (`#1750`). Jede Gitterzelle speichert das nächstgelegene Dreieck. Startwerte sind Abtastpunkte auf den Dreiecken; danach propagiert die Jump-Flooding-Schleife über Sprungweiten `N/2, N/4, …, 1` mit 26 Nachbarn je Zelle. Der Abstand wird für das gefundene Dreieck exakt berechnet (Punkt-Dreieck-Abstand). Das Vorzeichen folgt aus der Parität der Schnitte eines Strahls in +x: ungerade bedeutet innen (negativ). Gitterkoordinaten sind Voxelkoordinaten; die Zellmitte von `(i, j, k)` liegt bei `(i+½, j+½, k+½)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] build(double[] tris, int nx, int ny, int nz)` | Berechnet das vorzeichenbehaftete Distanzfeld. | `tris`: Dreiecke in Voxelkoordinaten, je Dreieck neun Werte<br>`nx`: Gitter-Auflösung x<br>`ny`: Gitter-Auflösung y<br>`nz`: Gitter-Auflösung z | Distanzen in Voxeln, Index `(k·ny + j)·nx + i`; negativ innen | `IllegalArgumentException`: bei ungültigen Dimensionen oder fehlerhaftem Dreiecksarray |

## `KagayakiMath2D`

```text
final class KagayakiMath2D
```

Deterministische, allokationsfreie 2D-Kinematik-, Spline- und Vektor-Mathematik (`#1027`). Alle Typen sind veränderliche `double`-Container (`Vec2`, `Mat3x2`, `Rotor2D`, `Kinematic2D`); Operationen schreiben in das Zielobjekt und liefern es zurück, sodass Hot-Loops ohne Heap-Allokation laufen. Reproduzierbarkeit über JVM-Plattformen: ausschließlich IEEE-754-Grundoperationen (`+ - * /`, seit Java 17 durchgehend `strictfp`), das korrekt gerundete `Math#sqrt(double)`, `Math#rint(double)` und eigene fdlibm-Polynomkerne für `sin(double)`, `cos(double)` und `atan2(double, double)`; kein FMA, keine Intrinsics wie `Math.sin`, keine Reduktionen mit plattformabhängiger Reihenfolge. Damit sind die Bitmuster unabhängig von CPU (ARM64/x64), JIT-Stufe und Betriebssystem. Die eigenen Trigonometriekerne vermeiden zudem die Hilfsarrays, die `StrictMath` in Java 21 bei der Argumentreduktion anlegt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double cubicBezier(double p0, double p1, double p2, double p3, double t)` | Kubische Bézier-Kurve (Bernstein-Form, feste Auswertungsreihenfolge). | `p0`: Start<br>`p1`: Kontrollpunkt 1<br>`p2`: Kontrollpunkt 2<br>`p3`: Ende<br>`t`: Parameter in `[0, 1]` | Kurvenwert | – |
| `static KagayakiMath2D.Vec2 cubicBezier(KagayakiMath2D.Vec2 p0, KagayakiMath2D.Vec2 p1, KagayakiMath2D.Vec2 p2, KagayakiMath2D.Vec2 p3, double t, KagayakiMath2D.Vec2 out)` | Kubische Bézier-Kurve für Vektoren. | `p0`: Start<br>`p1`: Kontrollpunkt 1<br>`p2`: Kontrollpunkt 2<br>`p3`: Ende<br>`t`: Parameter<br>`out`: Ausgabe | `out` | – |
| `static double cubicBezierDerivative(double p0, double p1, double p2, double p3, double t)` | Ableitung der kubischen Bézier-Kurve (Tangente). | `p0`: Start<br>`p1`: Kontrollpunkt 1<br>`p2`: Kontrollpunkt 2<br>`p3`: Ende<br>`t`: Parameter | Ableitung | – |
| `static KagayakiMath2D.Vec2 quadraticBezier(KagayakiMath2D.Vec2 p0, KagayakiMath2D.Vec2 p1, KagayakiMath2D.Vec2 p2, double t, KagayakiMath2D.Vec2 out)` | Quadratische Bézier-Kurve für Vektoren. | `p0`: Start<br>`p1`: Kontrollpunkt<br>`p2`: Ende<br>`t`: Parameter<br>`out`: Ausgabe | `out` | – |
| `static double catmullRom(double p0, double p1, double p2, double p3, double t)` | Uniforme Catmull-Rom-Spline zwischen `p1` und `p2`. | `p0`: vorheriger Punkt<br>`p1`: Segmentstart<br>`p2`: Segmentende<br>`p3`: nächster Punkt<br>`t`: Parameter | Kurvenwert | – |
| `static KagayakiMath2D.Vec2 catmullRom(KagayakiMath2D.Vec2 p0, KagayakiMath2D.Vec2 p1, KagayakiMath2D.Vec2 p2, KagayakiMath2D.Vec2 p3, double t, KagayakiMath2D.Vec2 out)` | Uniforme Catmull-Rom-Spline für Vektoren. | `p0`: vorheriger Punkt<br>`p1`: Segmentstart<br>`p2`: Segmentende<br>`p3`: nächster Punkt<br>`t`: Parameter<br>`out`: Ausgabe | `out` | – |
| `static double hermite(double p0, double m0, double p1, double m1, double t)` | Kubische Hermite-Interpolation. | `p0`: Start<br>`m0`: Starttangente<br>`p1`: Ende<br>`m1`: Endtangente<br>`t`: Parameter | Kurvenwert | – |
| `static double sin(double x)` | Deterministischer Sinus (fdlibm-Polynom, Cody-Waite-Reduktion für `\|x\| < 823549`; darüber `StrictMath#sin(double)`). | `x`: Winkel in Radiant | `sin(x)` (Fehler wenige ULP) | – |
| `static double cos(double x)` | Deterministischer Kosinus (siehe `sin(double)`). | `x`: Winkel in Radiant | `cos(x)` | – |
| `static double atan(double x)` | Deterministischer Arkustangens (fdlibm-Kern). | `x`: Argument | `atan(x)` in `[-π/2, π/2]` | – |
| `static double atan2(double y, double x)` | Deterministischer `atan2` mit IEEE-Sonderfällen (Nullen mit Vorzeichen, Unendlich, NaN). | `y`: Ordinate<br>`x`: Abszisse | Winkel in `[-π, π]` | – |
| `static long hashSeed()` | Startwert für `hash(long, double)`. | – | FNV-1a-Offset | – |
| `static long hash(long h, double v)` | Mischt die exakten IEEE-754-Bits eines Werts in einen 64-Bit-FNV-1a-Hash (byteweise). | `h`: bisheriger Hash<br>`v`: Wert | neuer Hash | – |
| `static long hash(long h, KagayakiMath2D.Vec2 v)` | Mischt einen Vektor in den Hash. | `h`: bisheriger Hash<br>`v`: Vektor | neuer Hash | – |

## `KagayakiMath2D.Kinematic2D`

```text
static final class KagayakiMath2D.Kinematic2D
```

Kinematischer Starrkörperzustand mit semi-implizitem Euler-Integrator.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `position` | `KagayakiMath2D.Vec2` | – | Position. |
| `velocity` | `KagayakiMath2D.Vec2` | – | Lineare Geschwindigkeit. |
| `rotation` | `KagayakiMath2D.Rotor2D` | – | Orientierung. |
| `angularVelocity` | `double` | – | Winkelgeschwindigkeit (rad/s). |
| `linearDamping` | `double` | – | Lineare Dämpfung pro Sekunde (`0` = keine). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Kinematic2D()` | Erzeugt einen ruhenden Körper im Ursprung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(KagayakiMath2D.Vec2 acceleration, double angularAcceleration, double dt)` | Integriert einen Schritt: `v += a·dt`, Dämpfung, `x += v·dt`, `ω += α·dt`, Orientierung per Rotor. | `acceleration`: Beschleunigung<br>`angularAcceleration`: Winkelbeschleunigung<br>`dt`: Zeitschritt | – | – |

## `KagayakiMath2D.Mat3x2`

```text
static final class KagayakiMath2D.Mat3x2
```

Affine 2D-Matrix `[m00 m01 tx; m10 m11 ty]` (implizite Zeile `[0 0 1]`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `m00` | `double` | – | Element (0,0). |
| `m01` | `double` | – | Element (0,1). |
| `m10` | `double` | – | Element (1,0). |
| `m11` | `double` | – | Element (1,1). |
| `tx` | `double` | – | Translation X. |
| `ty` | `double` | – | Translation Y. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mat3x2()` | Erzeugt die Identität. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiMath2D.Mat3x2 identity()` | Setzt die Identität. | – | `this` | – |
| `KagayakiMath2D.Mat3x2 set(double a00, double a01, double a10, double a11, double x, double y)` | Setzt alle Elemente. | `a00`: m00<br>`a01`: m01<br>`a10`: m10<br>`a11`: m11<br>`x`: tx<br>`y`: ty | `this` | – |
| `KagayakiMath2D.Mat3x2 setTrs(KagayakiMath2D.Vec2 translation, KagayakiMath2D.Rotor2D rotation, KagayakiMath2D.Vec2 scale)` | Setzt `T · R · S` aus Translation, Rotor und Skalierung. | `translation`: Translation<br>`rotation`: Rotation<br>`scale`: Skalierung | `this` | – |
| `KagayakiMath2D.Mat3x2 mul(KagayakiMath2D.Mat3x2 a, KagayakiMath2D.Mat3x2 b)` | Matrixprodukt `this = a · b` (aliasing-sicher). | `a`: links<br>`b`: rechts | `this` | – |
| `double determinant()` | Determinante des linearen Teils. | – | Determinante | – |
| `boolean invert(KagayakiMath2D.Mat3x2 src)` | Invertiert `src` in dieses Objekt. | `src`: Quelle (darf `this` sein) | `false`, wenn singulär (dann unverändert) | – |
| `KagayakiMath2D.Vec2 transformPoint(KagayakiMath2D.Vec2 in, KagayakiMath2D.Vec2 out)` | Transformiert einen Punkt (mit Translation). | `in`: Eingabe<br>`out`: Ausgabe (darf `in` sein) | `out` | – |
| `KagayakiMath2D.Vec2 transformVector(KagayakiMath2D.Vec2 in, KagayakiMath2D.Vec2 out)` | Transformiert einen Richtungsvektor (ohne Translation). | `in`: Eingabe<br>`out`: Ausgabe (darf `in` sein) | `out` | – |

## `KagayakiMath2D.Rotor2D`

```text
static final class KagayakiMath2D.Rotor2D
```

Normierter 2D-Rotor `s + b·e12` (Drehung um `2·atan2(b, s)`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `s` | `double` | – | Skalarteil. |
| `b` | `double` | – | Bivektorteil (e12). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rotor2D()` | Erzeugt die Identität. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiMath2D.Rotor2D setAngle(double angle)` | Setzt den Rotor auf eine Drehung um `angle` Radiant. | `angle`: Winkel | `this` | – |
| `KagayakiMath2D.Rotor2D identity()` | Setzt die Identität. | – | `this` | – |
| `KagayakiMath2D.Rotor2D set(KagayakiMath2D.Rotor2D r)` | Kopiert einen Rotor. | `r`: Quelle | `this` | – |
| `KagayakiMath2D.Rotor2D mul(KagayakiMath2D.Rotor2D p, KagayakiMath2D.Rotor2D q)` | Komposition `this = p * q` (erst `q`, dann `p`; aliasing-sicher). | `p`: linker Rotor<br>`q`: rechter Rotor | `this` | – |
| `KagayakiMath2D.Rotor2D normalize()` | Normiert den Rotor. | – | `this` | – |
| `double angle()` | Liefert den Drehwinkel in `(-2π, 2π]`. | – | Winkel in Radiant | – |
| `KagayakiMath2D.Vec2 rotate(KagayakiMath2D.Vec2 in, KagayakiMath2D.Vec2 out)` | Dreht einen Vektor: `out = R v R~`. | `in`: Eingabe<br>`out`: Ausgabe (darf `in` sein) | `out` | – |
| `KagayakiMath2D.Rotor2D nlerp(KagayakiMath2D.Rotor2D p, KagayakiMath2D.Rotor2D q, double t)` | Normierte lineare Interpolation auf dem kürzeren Weg. | `p`: Start<br>`q`: Ende<br>`t`: Parameter | `this` | – |
| `KagayakiMath2D.Rotor2D slerp(KagayakiMath2D.Rotor2D p, KagayakiMath2D.Rotor2D q, double t)` | Sphärische lineare Interpolation (SLERP) auf dem Einheitskreis, Kürzestweg (`#1099`). | `p`: Start<br>`q`: Ende<br>`t`: Parameter | `this` | – |
| `KagayakiMath2D.Rotor2D integrate(double omega, double dt)` | Integriert eine Winkelgeschwindigkeit: `this = rot(omega·dt) * this`, danach renormiert. | `omega`: Winkelgeschwindigkeit (rad/s)<br>`dt`: Zeitschritt | `this` | – |

## `KagayakiMath2D.Vec2`

```text
static final class KagayakiMath2D.Vec2
```

Veränderlicher 2D-Vektor.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `x` | `double` | – | X-Komponente. |
| `y` | `double` | – | Y-Komponente. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vec2()` | Erzeugt den Nullvektor. | – | – |
| `Vec2(double x, double y)` | Erzeugt einen Vektor. | `x`: X-Komponente<br>`y`: Y-Komponente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiMath2D.Vec2 set(double nx, double ny)` | Setzt die Komponenten. | `nx`: X<br>`ny`: Y | `this` | – |
| `KagayakiMath2D.Vec2 set(KagayakiMath2D.Vec2 v)` | Kopiert einen Vektor. | `v`: Quelle | `this` | – |
| `KagayakiMath2D.Vec2 add(KagayakiMath2D.Vec2 v)` | Addiert einen Vektor. | `v`: Summand | `this` | – |
| `KagayakiMath2D.Vec2 sub(KagayakiMath2D.Vec2 v)` | Subtrahiert einen Vektor. | `v`: Subtrahend | `this` | – |
| `KagayakiMath2D.Vec2 scale(double s)` | Skaliert den Vektor. | `s`: Faktor | `this` | – |
| `KagayakiMath2D.Vec2 addScaled(KagayakiMath2D.Vec2 v, double s)` | Addiert `v * s` (ohne FMA). | `v`: Vektor<br>`s`: Faktor | `this` | – |
| `double dot(KagayakiMath2D.Vec2 v)` | Skalarprodukt. | `v`: anderer Vektor | `x*v.x + y*v.y` | – |
| `double cross(KagayakiMath2D.Vec2 v)` | 2D-Kreuzprodukt (Z-Komponente). | `v`: anderer Vektor | `x*v.y - y*v.x` | – |
| `double lengthSquared()` | Quadrierte Länge. | – | Länge² | – |
| `double length()` | Länge (korrekt gerundetes `sqrt`). | – | Länge | – |
| `KagayakiMath2D.Vec2 normalize()` | Normiert den Vektor; der Nullvektor bleibt unverändert. | – | `this` | – |
| `KagayakiMath2D.Vec2 perp()` | Dreht um 90° gegen den Uhrzeigersinn. | – | `this` | – |
| `KagayakiMath2D.Vec2 lerp(KagayakiMath2D.Vec2 a, KagayakiMath2D.Vec2 b, double t)` | Lineare Interpolation `a + (b - a) * t` in dieses Objekt. | `a`: Start<br>`b`: Ende<br>`t`: Parameter | `this` | – |
| `String toString()` | – | – | – | – |

## `LowDiscrepancy2D`

```text
final class LowDiscrepancy2D
```

Halton- und Sobol-Quasizufallsfolgen in 2D (`#1194`). Halton: Radikalinverse zu den Basen 2 und 3. Sobol: Gray-Code-Konstruktion mit Richtungszahlen der Dimensionen 1 (Van-der-Corput) und 2 (Primitivpolynom `x + 1`, `m_k = 3·m_(k−1)` über GF(2)). Beide Folgen sind deterministisch und besitzen geringere Diskrepanz als Pseudozufallszahlen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double halton(long index, int base)` | Radikalinverse von `index` zur Basis `base`. | `index`: Index ≥ 0 (der Wert 0 ergibt 0)<br>`base`: Basis ≥ 2 | Halton-Wert in `[0, 1)` | `IllegalArgumentException`: bei Basis unter 2 oder negativem Index |
| `static double[] halton2d(long index)` | Halton-Punkt `(Basis 2, Basis 3)` zum Index. | `index`: Index ≥ 0 | `{x, y}` | – |
| `static double[] sobol2d(long index)` | Sobol-Punkt in 2D mit Gray-Code-Konstruktion. | `index`: Index ≥ 0 | `{x, y}` in `[0, 1)` | `IllegalArgumentException`: bei negativem Index |

## `Mat3`

```text
final record Mat3
```

Unveränderliche, deterministische 3×3-Matrix (Zeilen-Notation `mRC`) für Trägheitstensoren und Rotationen (`#3627`). Alle Produkte werden FMA-frei mit fester Summationsreihenfolge (Spalte 0, 1, 2) berechnet und sind damit bitidentisch reproduzierbar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `m00` | `double` | Zeile 0, Spalte 0 |
| `m01` | `double` | Zeile 0, Spalte 1 |
| `m02` | `double` | Zeile 0, Spalte 2 |
| `m10` | `double` | Zeile 1, Spalte 0 |
| `m11` | `double` | Zeile 1, Spalte 1 |
| `m12` | `double` | Zeile 1, Spalte 2 |
| `m20` | `double` | Zeile 2, Spalte 0 |
| `m21` | `double` | Zeile 2, Spalte 1 |
| `m22` | `double` | Zeile 2, Spalte 2 |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY` | `Mat3` | – | Einheitsmatrix. |
| `ZERO` | `Mat3` | – | Nullmatrix. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mat3(double m00, double m01, double m02, double m10, double m11, double m12, double m20, double m21, double m22)` | – | `m00`<br>`m01`<br>`m02`<br>`m10`<br>`m11`<br>`m12`<br>`m20`<br>`m21`<br>`m22` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Mat3 diagonal(double a, double b, double c)` | Diagonalmatrix. | `a`: Element (0,0)<br>`b`: Element (1,1)<br>`c`: Element (2,2) | `diag(a, b, c)` | – |
| `static Mat3 skew(Vec3 v)` | Schiefsymmetrische Kreuzprodukt-Matrix `[v]×`, sodass `skew(v) * u == v × u`. | `v`: Vektor | schiefsymmetrische Matrix | – |
| `static Mat3 worldTensor(Quat orientation, Mat3 localTensor)` | Welt-Trägheitstensor (bzw. dessen Inverse) `R * I_local * Rᵀ` für die Orientierung `q`. | `orientation`: Orientierung des Körpers<br>`localTensor`: Tensor im Körperraum (typisch `I_local⁻¹`) | Tensor im Weltraum | – |
| `Mat3 mul(Mat3 o)` | Matrixprodukt `this * o`. | `o`: rechter Faktor | Produkt | – |
| `Vec3 transform(Vec3 v)` | Matrix-Vektor-Produkt `this * v`. | `v`: Vektor | transformierter Vektor | – |
| `Mat3 transpose()` | Transponierte. | – | `thisᵀ` | – |
| `Mat3 add(Mat3 o)` | Komponentenweise Summe. | `o`: zweiter Summand | `this + o` | – |
| `Mat3 scale(double s)` | Skalierung aller Elemente. | `s`: Faktor | `this * s` | – |
| `double determinant()` | Determinante. | – | `det(this)` | – |
| `Mat3 inverse()` | Inverse über die Adjunkte; singuläre Matrizen liefern `ZERO`. | – | `this⁻¹` oder `ZERO` | – |
| `double trace()` | Spur der Matrix. | – | `m00 + m11 + m22` | – |
| `boolean isFinite()` | Prüft, ob alle Elemente endlich sind. | – | `true`, wenn weder NaN noch Unendlichkeit vorkommt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double m00()` | – | – | – | – |
| `double m01()` | – | – | – | – |
| `double m02()` | – | – | – | – |
| `double m10()` | – | – | – | – |
| `double m11()` | – | – | – | – |
| `double m12()` | – | – | – | – |
| `double m20()` | – | – | – | – |
| `double m21()` | – | – | – | – |
| `double m22()` | – | – | – | – |

## `MatrixDecomp2D`

```text
final class MatrixDecomp2D
```

Singulärwertzerlegung und Polarzerlegung von 2×2-Matrizen (`#1153`). Zerlegung `M = U · Σ · Vᵀ` mit Rotationen `U` (Determinante `±1`), `V` (Rotation) und `Σ = diag(σ1, σ2)` mit `σ1 ≥ σ2 ≥ 0`. Die Polarzerlegung `M = R · S` liefert die Rotation `R` und den symmetrisch positiven Streckungsanteil `S`. Sie entsteht aus der SVD als `R = U·Vᵀ`, `S = V·Σ·Vᵀ`. Ein 3×3-SVD ist hier nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MatrixDecomp2D.Svd svd(double a, double b, double c, double d)` | Singulärwertzerlegung einer 2×2-Matrix `[[a, b], [c, d]]`. | `a`: Eintrag (0,0)<br>`b`: Eintrag (0,1)<br>`c`: Eintrag (1,0)<br>`d`: Eintrag (1,1) | Zerlegung mit sortierten Singulärwerten | – |
| `static MatrixDecomp2D.Polar polar(double a, double b, double c, double d)` | Polarzerlegung `M = R · S` mit `R` orthogonal und `S` symmetrisch positiv semidefinit. | `a`: Eintrag (0,0)<br>`b`: Eintrag (0,1)<br>`c`: Eintrag (1,0)<br>`d`: Eintrag (1,1) | Polarzerlegung | – |

## `MatrixDecomp2D.Polar`

```text
static final record MatrixDecomp2D.Polar
```

Ergebnis der Polarzerlegung in Zeilenmajor-Form.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `double[]` | Rotation `R` als `{r00, r01, r10, r11}` |
| `s` | `double[]` | Symmetrischer Streckungsanteil `S` als `{s00, s01, s10, s11}` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Polar(double[] r, double[] s)` | – | `r`<br>`s` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] r()` | – | – | – | – |
| `double[] s()` | – | – | – | – |

## `MatrixDecomp2D.Svd`

```text
static final record MatrixDecomp2D.Svd
```

Ergebnis der Singulärwertzerlegung in Zeilenmajor-Form.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `u` | `double[]` | Matrix `U` als `{u00, u01, u10, u11}` |
| `s1` | `double` | größerer Singulärwert |
| `s2` | `double` | kleinerer Singulärwert |
| `v` | `double[]` | Matrix `V` als `{v00, v01, v10, v11}` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Svd(double[] u, double s1, double s2, double[] v)` | – | `u`<br>`s1`<br>`s2`<br>`v` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] u()` | – | – | – | – |
| `double s1()` | – | – | – | – |
| `double s2()` | – | – | – | – |
| `double[] v()` | – | – | – | – |

## `MeanValueCoordinates2D`

```text
final class MeanValueCoordinates2D
```

Mean-Value-Koordinaten (Floater, 2003) für Käfigpolygone beliebiger, auch nicht-konvexer Form (`#1154`). Für einen Punkt `p` im Inneren gilt `w_i = (tan(α_{i−1}/2) + tan(α_i/2)) / |v_i − p|`, normiert auf Summe 1. Die Gewichte erfüllen die Partition der Eins und lineare Reproduktion `Σ w_i v_i = p`. Punkte exakt auf einer Kante oder einem Eckpunkt werden in dieser Klasse nicht gesondert behandelt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] weights(double[] cage, double px, double py, double[] out)` | Berechnet die Gewichte je Käfigecke. | `cage`: Käfigecken als `x0, y0, x1, y1, …` (mindestens drei, geschlossen implizit)<br>`px`: x-Koordinate des Punkts<br>`py`: y-Koordinate des Punkts<br>`out`: Ziel für die Gewichte, Länge = Eckenzahl | `out` | `IllegalArgumentException`: bei ungültigem Käfig oder zu kurzem Ausgabearray |

## `MinEnclosingCircle2D`

```text
final class MinEnclosingCircle2D
```

Minimaler umschließender Kreis nach Welzl in erwartet linearer Zeit (`#1156`). Die Eingabe wird per deterministischem Fisher-Yates mit Seed gemischt; damit ist das Ergebnis reproduzierbar. Der Kreis ist durch höchstens drei Randpunkte bestimmt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MinEnclosingCircle2D.Circle of(double[] xy, long seed)` | Berechnet den minimalen umschließenden Kreis. | `xy`: Punkte als `x0, y0, …` (mindestens ein Punkt)<br>`seed`: Seed für die Mischreihenfolge | Kreis | `IllegalArgumentException`: bei leerer oder ungerader Eingabe |

## `MinEnclosingCircle2D.Circle`

```text
static final record MinEnclosingCircle2D.Circle
```

Umschließender Kreis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cx` | `double` | Mittelpunkt x |
| `cy` | `double` | Mittelpunkt y |
| `r` | `double` | Radius |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Circle(double cx, double cy, double r)` | – | `cx`<br>`cy`<br>`r` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double cx()` | – | – | – | – |
| `double cy()` | – | – | – | – |
| `double r()` | – | – | – | – |

## `MortonCode3D`

```text
final class MortonCode3D
```

Bitverschränkte 3D-Morton-Codes (Z-Order) für 10-Bit-Gitterkoordinaten (`#1702`). Die Bits von `x`, `y` und `z` werden zu einem 30-Bit-`int` verschränkt (`... z2 y2 x2 z1 y1 x1 z0 y0 x0`). Räumlich benachbarte Zellen liegen dadurch im Speicher nahe beieinander, was Clustered- und Probe-Lookups cache-freundlich macht. Koordinaten liegen im Bereich `0..1023`; die Abbildung ist für alle `2^30` Kombinationen bijektiv umkehrbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_COORD` | `int` | `1023` | Größte zulässige Koordinate je Achse (10 Bit). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int encode(int x, int y, int z)` | Verschränkt drei 10-Bit-Koordinaten zu einem 30-Bit-Code. | `x`: x-Koordinate, `0..1023`<br>`y`: y-Koordinate, `0..1023`<br>`z`: z-Koordinate, `0..1023` | Morton-Code im Bereich `0 .. 2^30 - 1` | `IllegalArgumentException`: wenn eine Koordinate außerhalb von `0..1023` liegt |
| `static int decodeX(int code)` | Liefert die x-Koordinate eines Morton-Codes. | `code`: Morton-Code, `0 .. 2^30 - 1` | x-Koordinate | – |
| `static int decodeY(int code)` | Liefert die y-Koordinate eines Morton-Codes. | `code`: Morton-Code, `0 .. 2^30 - 1` | y-Koordinate | – |
| `static int decodeZ(int code)` | Liefert die z-Koordinate eines Morton-Codes. | `code`: Morton-Code, `0 .. 2^30 - 1` | z-Koordinate | – |

## `MortonSpatialHash`

```text
final class MortonSpatialHash
```

Z-Order-Morton-Kodierung für 2D-Gitterpositionen und Sortierung statischer Instanzdaten (`#1509`). Die Bits von `x` (gerade Positionen) und `y` (ungerade Positionen) werden verschränkt. Benachbarte Sprites im Raum landen dadurch nahe beieinander im Speicher, was die Textur- und Cache-Lokalität erhöht. Koordinaten sind vorzeichenlose 16-Bit-Werte; die Kodierung ist exakt umkehrbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_COORD` | `int` | `65535` | Maximale Koordinate je Achse (16 Bit). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int encode(int x, int y)` | Verschränkt zwei 16-Bit-Koordinaten zu einem 32-Bit-Morton-Code. | `x`: Koordinate in `[0, 65535]`<br>`y`: Koordinate in `[0, 65535]` | Morton-Code als unsigned `int` | `IllegalArgumentException`: bei Koordinaten außerhalb von `[0, 65535]` |
| `static int decodeX(int code)` | Liefert die x-Koordinate eines Morton-Codes. | `code`: Morton-Code | x-Koordinate in `[0, 65535]` | – |
| `static int decodeY(int code)` | Liefert die y-Koordinate eines Morton-Codes. | `code`: Morton-Code | y-Koordinate in `[0, 65535]` | – |
| `static int[] sortOrder(int[] x, int[] y)` | Ermittelt die Sortierreihenfolge der Punkte nach Morton-Code. | `x`: Koordinaten x, je `[0, 65535]`<br>`y`: Koordinaten y, gleiche Länge wie `x` | Indizes in aufsteigender Morton-Reihenfolge; bei gleichem Code bleibt die Eingabereihenfolge erhalten | `IllegalArgumentException`: bei unterschiedlichen Längen oder ungültigen Koordinaten |

## `NativeMatrixBuffer`

```text
final class NativeMatrixBuffer
```

Off-Heap-Instancing-Puffer (`#1451`): schreibt JOML-`Matrix4fc`-Transformationen (Column-Major, 64 Byte) und kompakte Sprite-Instanzdaten (32 Byte) direkt in nativen Speicher, typischerweise einen per `glMapBufferRange` gemappten GPU-Buffer oder einen `MemoryUtil.memAlloc`-Block, jeweils als Direct-`ByteBuffer` übergeben. Schreibpfad: absolute `putFloat`/`putInt`-Stores in nativer Byte-Reihenfolge (HotSpot-intrinsisch, keine Zwischenpuffer, keine Boxen, keine Iteratoren); eine Bereichsprüfung pro Batch. Der Upload erzeugt damit 0 Byte Java-Heap-Allokation . Hinweis: `java.lang.foreign.MemorySegment` ist in Java 21 noch Preview-API (wie bei `core.FrameLinearArena`), und `math` darf LWJGL nicht referenzieren (Architektur-Fitness `v2-logic-without-presentation`); der Puffer bildet daher die Segment-Semantik (Basis + Byte-Größe + geprüfte Offsets) über Direct-Buffer nach und kann ab Java 22 ohne API-Bruch auf `MemorySegment.ofBuffer` umgestellt werden. Die Instanz ist nicht thread-sicher (ein Schreib-Thread pro gemapptem Bereich) und besitzt den Speicher nicht: Freigabe bzw. `glUnmapBuffer` bleiben beim Aufrufer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MATRIX_BYTES` | `int` | `64` | Größe einer 4×4-`float`-Matrix in Byte. |
| `SPRITE_BYTES` | `int` | `32` | Größe eines Sprite-Instanzdatensatzes in Byte: `x, y, scaleX, scaleY, rotation, depth` als `float`, danach `rgba` (gepackt) und `layer` als `int`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeMatrixBuffer wrap(ByteBuffer direct)` | Bindet den Puffer an einen Direct-`ByteBuffer` (z. B. von `glMapBufferRange` oder `memAlloc`), ab dessen Position bis zum Limit. Setzt die Byte-Reihenfolge des Buffers auf `ByteOrder#nativeOrder()`. | `direct`: Direct-Buffer | Puffer mit Schreibposition 0 | `IllegalArgumentException`: wenn der Buffer nicht direkt ist |
| `NativeMatrixBuffer rebind(ByteBuffer direct)` | Bindet den Puffer allokationsfrei an einen neuen Bereich, z. B. nach dem erneuten `glMapBufferRange` im nächsten Frame (ohne Persistent Mapping liefert der Treiber pro Map ggf. einen anderen Bereich). | `direct`: Direct-Buffer (Position bis Limit beschreibbar; Byte-Reihenfolge wird nativ gesetzt) | dieser Puffer mit Schreibposition 0 | `IllegalArgumentException`: wenn der Buffer nicht direkt ist |
| `long capacity()` | Kapazität in Byte. | – | Kapazität | – |
| `long position()` | Aktuelle Schreibposition in Byte. | – | Byte-Offset | – |
| `NativeMatrixBuffer reset()` | Setzt die Schreibposition zurück auf 0. | – | dieser Puffer | – |
| `NativeMatrixBuffer putMatrix(Matrix4fc m)` | Schreibt eine Matrix in Column-Major-Reihenfolge (`glUniformMatrix4fv`/Instanz-Attribut-Layout). | `m`: Quellmatrix | dieser Puffer | `IndexOutOfBoundsException`: bei Überlauf |
| `long putMatrices(Matrix4fc[] matrices, int offset, int count)` | Schreibt `count` Matrizen ab `offset` lückenlos hintereinander (eine Bereichsprüfung pro Batch). | `matrices`: Quellmatrizen<br>`offset`: erster Index in `matrices`<br>`count`: Anzahl | geschriebene Byte | `IndexOutOfBoundsException`: bei Überlauf oder ungültigem Quellbereich |
| `NativeMatrixBuffer putSprite(float x, float y, float scaleX, float scaleY, float rotation, float depth, int rgba, int layer)` | Schreibt einen Sprite-Instanzdatensatz (`SPRITE_BYTES` Byte). | `x`: Position X<br>`y`: Position Y<br>`scaleX`: Skalierung X<br>`scaleY`: Skalierung Y<br>`rotation`: Rotation in Radiant<br>`depth`: Tiefe/Sortierschlüssel<br>`rgba`: gepackte Farbe `0xRRGGBBAA`<br>`layer`: Textur-Array-Ebene | dieser Puffer | `IndexOutOfBoundsException`: bei Überlauf |
| `float getFloat(long byteOffset)` | Liest einen `float` an einem Byte-Offset zurück (Prüfpfad für Tests/Debugging). | `byteOffset`: Offset relativ zur Basisadresse | gelesener Wert | `IndexOutOfBoundsException`: außerhalb der Kapazität |

## `Noise3D`

```text
final class Noise3D
```

Allokationsfreie 3D-Rauschfunktionen: Simplex, Fractal-Brownian-Motion und Worley/Cellular F1 (`#1787`). Die Instanz hält nur die seeded Permutationstabelle; jede Auswertung ist eine reine Funktion ohne Objekte pro Aufruf und damit thread-sicher. Der Simplex-Kern hat den Radius `√0.5` (Falloff `(0,5 − d²)⁴`), dadurch ist die Funktion überall `C²`-stetig. Ausgaben werden auf `[-1, 1]` geklemmt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Noise3D(long seed)` | Erzeugt einen Rauschgenerator mit fester Permutation. | `seed`: Seed; gleicher Seed liefert identische Werte auf jeder JVM | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double simplex(double x, double y, double z)` | 3D-Simplex-Rauschen. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate | Wert in `[-1, 1]` | – |
| `double fbm(double x, double y, double z, int octaves, double lacunarity, double gain)` | Fractal-Brownian-Motion über dem Simplex-Rauschen, auf `[-1, 1]` normiert. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate<br>`octaves`: Oktavenzahl, mindestens 1<br>`lacunarity`: Frequenzfaktor je Oktave<br>`gain`: Amplitudenfaktor je Oktave, im Bereich `(0, 1)` | Wert in `[-1, 1]` | `IllegalArgumentException`: bei ungültigen Oktaven oder Faktoren |
| `double worleyF1(double x, double y, double z)` | Worley/Cellular F1: Abstand zum nächsten Merkmalspunkt, je Gitterzelle ein gejitterter Punkt. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate | Abstand in `[0, √3]` (für Einheitszellen) | – |

## `NoisePipeline`

```text
final class NoisePipeline
```

OpenSimplex2- &amp; FBM-Noise-Pipeline (`#4448`): thread-sichere, allokationsfreie 2D-Noise-Evaluatoren (Value, Perlin, OpenSimplex2, Worley/Cellular) mit Fractal-Brownian-Motion, Ridged-Multifractal und Domain-Warping. Alle Evaluatoren sind reine statische Funktionen von `(seed, x, y)`: kein veränderlicher Zustand, keine Objekte pro Sample, daher beliebig parallel aufrufbar und bitgenau reproduzierbar (nur IEEE-754-Grundoperationen und Ganzzahl-Hashes; kein `Math.sin`). Jede Ausgabe liegt garantiert in `[-1, 1]` (Normierung plus abschließende Klemmung gegen Rundungsausreißer). `fill` wertet ganze Raster über `SimdParallelForBatcher` chunkweise parallel aus. OpenSimplex2 folgt dem 2D-„Fast“-Verfahren von K. Spencer (OpenSimplex2, CC0/Public Domain): Skew auf das Dreiecksgitter, drei Gitterpunkte mit Falloff `(0,5 − d²)⁴`, 24 Gradienten aus einer Hash-Tabelle.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float evaluate(NoisePipeline.Basis basis, long seed, double x, double y)` | Wertet einen Basis-Typ aus. | `basis`: Noise-Typ<br>`seed`: Seed<br>`x`: Koordinate X<br>`y`: Koordinate Y | Wert in `[-1, 1]` | – |
| `static float openSimplex2(long seed, double x, double y)` | OpenSimplex2-Rauschen (2D). | `seed`: Seed<br>`x`: Koordinate X<br>`y`: Koordinate Y | Wert in `[-1, 1]` | – |
| `static float perlin2(long seed, double x, double y)` | Klassisches Perlin-Gradientenrauschen (2D, Quintic-Fade). | `seed`: Seed<br>`x`: Koordinate X<br>`y`: Koordinate Y | Wert in `[-1, 1]` | – |
| `static float value2(long seed, double x, double y)` | Werte-Rauschen (2D): pseudozufällige Gitterwerte, Quintic-interpoliert. | `seed`: Seed<br>`x`: Koordinate X<br>`y`: Koordinate Y | Wert in `[-1, 1]` | – |
| `static float worley2(long seed, double x, double y)` | Worley/Cellular-Rauschen (2D): F1-Distanz zum nächsten Feature-Punkt (ein Punkt pro Zelle, 3×3-Suche), abgebildet als `2·min(F1, 1) − 1`. | `seed`: Seed<br>`x`: Koordinate X<br>`y`: Koordinate Y | Wert in `[-1, 1]` | – |
| `static float fbm(NoisePipeline.Basis basis, long seed, double x, double y, int octaves, double lacunarity, float gain)` | Fractal-Brownian-Motion: Summe von `octaves` Oktaven, normiert auf die Amplitudensumme. | `basis`: Basis-Noise<br>`seed`: Seed (jede Oktave erhält einen abgeleiteten Seed)<br>`x`: Koordinate X<br>`y`: Koordinate Y<br>`octaves`: Oktaven (&ge; 1)<br>`lacunarity`: Frequenzfaktor je Oktave (typisch 2)<br>`gain`: Amplitudenfaktor je Oktave (typisch 0,5) | Wert in `[-1, 1]` | `IllegalArgumentException`: bei `octaves < 1` |
| `static float ridged(NoisePipeline.Basis basis, long seed, double x, double y, int octaves, double lacunarity, float gain)` | Ridged-Multifractal (Musgrave): Oktaven aus `(1 − \|n\|)²`, gewichtet mit dem vorigen Signal, normiert und auf `[-1, 1]` abgebildet. | `basis`: Basis-Noise<br>`seed`: Seed<br>`x`: Koordinate X<br>`y`: Koordinate Y<br>`octaves`: Oktaven (&ge; 1)<br>`lacunarity`: Frequenzfaktor je Oktave<br>`gain`: Amplitudenfaktor je Oktave | Wert in `[-1, 1]` | `IllegalArgumentException`: bei `octaves < 1` |
| `static float domainWarp(NoisePipeline.Basis basis, long seed, double x, double y, int octaves, float strength)` | Domain-Warping: verschiebt die Koordinate um ein FBM-Vektorfeld der Stärke `strength` und wertet dort FBM aus (`f(p + strength · (fbm₁(p), fbm₂(p)))`). | `basis`: Basis-Noise<br>`seed`: Seed<br>`x`: Koordinate X<br>`y`: Koordinate Y<br>`octaves`: Oktaven (&ge; 1)<br>`strength`: Verschiebungsstärke in Koordinateneinheiten | Wert in `[-1, 1]` | `IllegalArgumentException`: bei `octaves < 1` |
| `static void fill(NoisePipeline.Basis basis, long seed, float[] out, int width, int height, double x0, double y0, double step, SimdParallelForBatcher batcher)` | Füllt ein Raster `out[row * width + col]` mit `basis(seed, x0 + col·step, y0 + row·step)`, parallel in Chunks von `SimdParallelForBatcher#chunkSize()` Samples (ein Basisaufruf pro Sample, keine Allokation im Kern). | `basis`: Basis-Noise<br>`seed`: Seed<br>`out`: Ausgabe (Länge &ge; `width·height`)<br>`width`: Spalten<br>`height`: Zeilen<br>`x0`: Startkoordinate X<br>`y0`: Startkoordinate Y<br>`step`: Abstand zwischen Samples<br>`batcher`: Parallel-For-Batcher | – | `IllegalArgumentException`: bei negativer Größe, mehr als `Integer.MAX_VALUE` Samples oder zu kleinem Ausgabepuffer |

## `NoisePipeline.Basis`

```text
static final enum NoisePipeline.Basis
```

Basis-Noise-Typ.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VALUE` | Interpoliertes Werte-Rauschen (Quintic-Fade). |
| `PERLIN` | Klassisches Perlin-Gradientenrauschen. |
| `OPEN_SIMPLEX2` | OpenSimplex2 (Fast, 2D). |
| `WORLEY` | Worley/Cellular (F1-Distanz, auf `[-1, 1]` abgebildet). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NoisePipeline.Basis[] values()` | – | – | – | – |
| `static NoisePipeline.Basis valueOf(String name)` | – | `name` | – | – |

## `ObbCuller2D`

```text
final class ObbCuller2D
```

Culling rotierter und skalierter 2D-Sprites gegen ein achsenparalleles Kamera-Rechteck per Separating-Axis-Theorem (`#1555`). Ein Körper gilt als getrennt (und wird verworfen), wenn es eine Achse gibt, auf der die Projektionen echt disjunkt sind. Berührung zählt als Überlappung, damit das Culling nie ein sichtbares Sprite verwirft. Die Achsen sind die beiden Rechteckachsen und die Kantennormalen des Polygons. Polygone müssen konvex sein und mindestens drei Ecken haben; nicht konvexe Eingaben liefert der Aufrufer vorher über `ConvexHull2D` als konvexe Hülle.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isCulled(double[] xy, int count, double viewX0, double viewY0, double viewX1, double viewY1)` | Prüft, ob ein konvexes Polygon das Kamera-Rechteck überlappt oder berührt. | `xy`: Eckpunkte als `[x0, y0, x1, y1, …]`, konvex, mindestens drei Ecken<br>`count`: Anzahl der Ecken<br>`viewX0`: linke Kante des Kamera-Rechtecks<br>`viewY0`: untere Kante des Kamera-Rechtecks<br>`viewX1`: rechte Kante des Kamera-Rechtecks (größer als `viewX0`)<br>`viewY1`: obere Kante des Kamera-Rechtecks (größer als `viewY0`) | `true`, wenn das Polygon sicher außerhalb liegt und verworfen werden darf | `IllegalArgumentException`: bei weniger als drei Ecken oder ungültigem Rechteck |
| `static boolean isObbCulled(double cx, double cy, double halfW, double halfH, double angle, double viewX0, double viewY0, double viewX1, double viewY1)` | Prüft ein orientiertes Rechteck (Sprite) gegen das Kamera-Rechteck. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`halfW`: halbe Breite in Sprite-Achse (nicht negativ)<br>`halfH`: halbe Höhe in Sprite-Achse (nicht negativ)<br>`angle`: Rotation in Radiant<br>`viewX0`: linke Kante des Kamera-Rechtecks<br>`viewY0`: untere Kante des Kamera-Rechtecks<br>`viewX1`: rechte Kante des Kamera-Rechtecks<br>`viewY1`: obere Kante des Kamera-Rechtecks | `true`, wenn das Sprite sicher außerhalb liegt | `IllegalArgumentException`: bei negativen Halbmaßen |

## `OctahedralNormals`

```text
final class OctahedralNormals
```

Oktaeder-Kodierung von Einheitsnormalen für G-Buffer (`#1642`). Die Normale wird auf das Oktaeder `|x| + |y| + |z| = 1` projiziert, die untere Hemisphäre über die Diagonalen nach außen geklappt und die beiden Oktaeder-Koordinaten als je 16-Bit-UNORM in ein `int` gepackt (Format `RG16`: Bits 0–15 = x, Bits 16–31 = y). Die Dekodierung entspricht dem üblichen GLSL-Snippet; der maximale Winkelfehler liegt bei 16 Bit pro Kanal im Bereich von `1e-4` rad. Alle Methoden sind statisch, allokationsfrei und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BITS_PER_COMPONENT` | `int` | `16` | Bits je Oktaeder-Koordinate. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int encode(double x, double y, double z)` | Kodiert eine Normale (muss nicht normiert sein, darf aber nicht null sein). | `x`: Normale x<br>`y`: Normale y<br>`z`: Normale z | gepackte 2×16-Bit-Oktaeder-Koordinaten | `IllegalArgumentException`: für den Nullvektor oder nicht endliche Werte |
| `static double[] decode(int packed, double[] out, int offset)` | Dekodiert eine gepackte Normale zu einem Einheitsvektor. | `packed`: gepackte Oktaeder-Koordinaten aus `encode(double, double, double)`<br>`out`: Zielarray (mindestens 3 Einträge ab `offset`)<br>`offset`: Startindex in `out` | `out` | – |

## `OffAxisClusterGrid`

```text
final class OffAxisClusterGrid
```

Cluster-Gitter für Clustered-Lighting aus beliebigen, auch asymmetrischen Projektionsmatrizen (`#1788`). Jede Zelle `(i, j, k)` ist die Menge der Sichtpunkte, deren NDC-Koordinaten im Kachelbereich `(i, j)` liegen und deren Tiefe im logarithmischen Scheibenbereich `k` liegt. Die Eckpunkte entstehen aus den Schnitten der NDC-Kantenstrahlen mit den Tiefenebenen. Die Projektion selbst bestimmt diese Strahlen, deshalb funktioniert die Konstruktion für Off-Axis-Spiegel und schräge Projektionen ohne Sonderfall. Die Zellbox ist die AABB der acht Ecken und damit eine Obermenge der Zelle; Punktlichter werden nie zu eng zugewiesen. Die Matrix ist row-major `P[r·4 + c]` mit letzter Zeile `(0, 0, -1, 0)` (Perspektive).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffAxisClusterGrid(double[] projection, int tilesX, int tilesY, int slices, double zNear, double zFar)` | Baut das Gitter. | `projection`: row-major 4×4-Projektionsmatrix (16 Werte) mit letzter Zeile `(0, 0, -1, 0)`<br>`tilesX`: Kachelzahl in x, positiv<br>`tilesY`: Kachelzahl in y, positiv<br>`slices`: Tiefenscheiben, positiv<br>`zNear`: nahe Tiefe, positiv<br>`zFar`: ferne Tiefe, größer als `zNear` | `IllegalArgumentException`: bei ungültigen Größen oder falscher Matrix |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int clusterOf(double[] q)` | Zelle eines Sichtpunktes. | `q`: Punkt im View-Raum (Kamera blickt entlang `-z`) | Zellindex oder `-1`, wenn der Punkt außerhalb des Frustums liegt | – |
| `List<Integer> coveredBy(double[] center, double radius)` | Alle Zellen, deren Box eine Kugel schneidet (Punktlicht-Abdeckung, konservativ). | `center`: Lichtmittelpunkt im View-Raum<br>`radius`: Lichtradius, nicht negativ | Zellindizes in aufsteigender Reihenfolge | – |
| `double[] box(int cell)` | Liefert die Zellbox als `{minX, minY, minZ, maxX, maxY, maxZ}`. | `cell`: Zellindex | Grenzen der Box im View-Raum | – |

## `OkLabColorSpace`

```text
final class OkLabColorSpace
```

Wahrnehmungsgleichförmiger OKLab- und OKLCH-Farbraum nach Björn Ottosson (`#1584`). Die Umrechnung läuft über linearisiertes sRGB, die Verbindungsmatrix auf LMS-Kegelantworten und die Kubikwurzel-Stufe. Durch die Interpolation in OKLab entstehen beim Überblenden komplementärer Farben keine grauen Schmutzzonen. Alle Werte sind `double` im Bereich `[0, 1]` für sRGB; OKLab-Helligkeit `L` liegt in `[0, 1]`, `a` und `b` sind vorzeichenbehaftet. Die Klasse ist zustandslos. Ergebnisse werden in ein übergebenes Array geschrieben, sofern vorhanden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] srgbToOklab(double r, double g, double b, double[] out)` | Wandelt eine sRGB-Farbe (Werte in `[0, 1]`) nach OKLab um. | `r`: Rotkanal sRGB<br>`g`: Grünkanal sRGB<br>`b`: Blaukanal sRGB<br>`out`: Zielarray der Länge 3 oder `null` für ein neues Array | Array `[L, a, b]` | – |
| `static double[] oklabToSrgb(double lightness, double a, double b, double[] out)` | Wandelt eine OKLab-Farbe nach sRGB um (ohne Gamut-Clipping; Ergebnisse können außerhalb `[0, 1]` liegen). | `lightness`: OKLab-Helligkeit `L`<br>`a`: OKLab-Achse `a`<br>`b`: OKLab-Achse `b`<br>`out`: Zielarray der Länge 3 oder `null` für ein neues Array | Array `[r, g, b]` im sRGB-Bereich | – |
| `static double[] oklabToOklch(double lightness, double a, double b, double[] out)` | Wandelt OKLab in OKLCH (Helligkeit, Chroma, Farbton in Radiant im Bereich `[0, 2π)`) um. | `lightness`: OKLab-Helligkeit `L`<br>`a`: OKLab-Achse `a`<br>`b`: OKLab-Achse `b`<br>`out`: Zielarray der Länge 3 oder `null` für ein neues Array | Array `[L, C, h]` | – |
| `static double[] oklchToOklab(double lightness, double chroma, double hue, double[] out)` | Wandelt OKLCH in OKLab um. | `lightness`: OKLCH-Helligkeit `L`<br>`chroma`: Chroma `C` (nicht negativ)<br>`hue`: Farbton `h` in Radiant<br>`out`: Zielarray der Länge 3 oder `null` für ein neues Array | Array `[L, a, b]` | `IllegalArgumentException`: bei negativer Chroma |
| `static double[] mixSrgb(double r1, double g1, double b1, double r2, double g2, double b2, double t)` | Mischt zwei sRGB-Farben linear im OKLab-Raum. | `r1`: Rotkanal der ersten Farbe<br>`g1`: Grünkanal der ersten Farbe<br>`b1`: Blaukanal der ersten Farbe<br>`r2`: Rotkanal der zweiten Farbe<br>`g2`: Grünkanal der zweiten Farbe<br>`b2`: Blaukanal der zweiten Farbe<br>`t`: Mischfaktor in `[0, 1]` | Array `[r, g, b]` im sRGB-Bereich | `IllegalArgumentException`: wenn `t` außerhalb `[0, 1]` liegt |

## `OrientedBox3D`

```text
final record OrientedBox3D
```

Eng anliegende, rotierte Bounding-Box (OBB) per Hauptachsenanalyse der Hülle (`#1747`). Die Achsen sind die Eigenvektoren der flächengewichteten Kovarianz der Hüllendreiecke, also der Oberfläche und nicht nur der Eckpunkte. Dadurch ist die Ausrichtung auch bei unregelmäßig verteilten Eckpunkten stabil. Die Ausdehnung ergibt sich aus den Projektionen der Hüllenecken auf die drei Achsen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec3` | Mittelpunkt der Box im Weltraum |
| `axes` | `Vec3[]` | drei orthonormale Achsen als Einheitsvektoren |
| `halfExtents` | `double[]` | halbe Kantenlängen entlang der drei Achsen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OrientedBox3D(Vec3 center, Vec3[] axes, double[] halfExtents)` | – | `center`<br>`axes`<br>`halfExtents` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OrientedBox3D fromHull(ConvexHull3D hull)` | Berechnet die OBB einer konvexen Hülle. | `hull`: konvexe Hülle | orientierte Box | – |
| `double volume()` | Volumen der Box. | – | `8 · hx · hy · hz` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 center()` | – | – | – | – |
| `Vec3[] axes()` | – | – | – | – |
| `double[] halfExtents()` | – | – | – | – |

## `Pcg32`

```text
final class Pcg32
```

PCG32-Generator (PCG-XSH-RR 64/32 nach O'Neill, `#4426`): 64-Bit-LCG-Zustand mit ungeradem Strominkrement, Ausgabe per Xorshift-High und datenabhängiger Rotation. Unterschiedliche Inkremente liefern unabhängige Ströme.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pcg32(long seed, long streamId)` | Erzeugt einen Generator nach der Referenz-Initialisierung `pcg32_srandom_r`. | `seed`: Startwert<br>`streamId`: Strom-Kennung (wird zu einem ungeraden Inkrement) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int nextInt()` | Liefert die nächsten 32 Zufallsbits. | – | Zufallswert | – |
| `int nextInt(int bound)` | Liefert einen unverzerrten Wert in `[0, bound)` (Lemire-Verfahren mit Ablehnung). | `bound`: obere Grenze (exklusiv, &gt; 0) | Zufallswert | – |
| `float nextFloat()` | Liefert einen gleichverteilten Wert in `[0, 1)` mit 24 Bit Auflösung. | – | Zufallswert | – |

## `PoissonDiscSampler`

```text
final class PoissonDiscSampler
```

Bridson-Poisson-Disc-Sampler (`#4447`): Blau-Rausch-Punktverteilung in 2D und 3D mit räumlichem Hash-Grid und variabler Mindestdistanz-Funktion (z. B. dichter Wald im Tal, lichter Bestand am Hang). Abstandsregel (symmetrisch): zwei Punkte `a, b` erfüllen `|a − b| ≥ max(r(a), r(b))`, wobei `r` die auf `[rMin, rMax]` geklemmte Radiusfunktion ist. Das Grid hat die Zellkante `rMin/√d`; damit liegt höchstens ein Punkt pro Zelle, und eine Nachbarschaft von `ceil(rMax / Zellkante)` Zellen deckt jeden möglichen Konflikt ab. Ablauf nach Bridson (2007): `k` Kandidaten um einen aktiven Punkt, danach Deaktivierung. In 2D in der Roberts-Variante (Kandidaten auf dem Ring `r(p)·1,0001` bei gleichmäßig verteilten Winkeln ab zufälligem Start; ist der lokale Radius am Kandidaten größer, wird er auf dessen Ring geschoben), in 3D zufällig in der Kugelschale `[r, 2r]`. Der aktive Punkt wird LIFO gewählt (zuletzt eingefügt): die Front bleibt räumlich zusammenhängend und das Grid im L1-Cache – Faktor ~3 schneller als zufällige Wahl bei gleicher Abstandsgarantie. Das 2D-Grid speichert Koordinaten und Radius² direkt; leere Zellen liegen im Unendlichen, wodurch die Nachbarprüfung je Zeile verzweigungsfrei ist (Zeilen von innen nach außen, früher Abbruch). Zufall: eingebetteter SplitMix64 (deterministisch pro Seed).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CANDIDATES` | `int` | `12` | Standardanzahl Kandidaten pro aktivem Punkt (Roberts-Variante; klassisch nach Bridson: 30). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoissonDiscSampler(long seed, int candidates)` | Erzeugt einen Sampler. | `seed`: Zufalls-Seed (gleicher Seed ⇒ gleiche Punkte)<br>`candidates`: Kandidaten pro aktivem Punkt (1–4096, Standard `DEFAULT_CANDIDATES`) | `IllegalArgumentException`: bei ungültiger Kandidatenzahl |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int sample2D(float width, float height, float rMin, float rMax, PoissonDiscSampler.RadiusField2D field, int maxPoints, float[] outXy, float[] outRadius)` | Streut bis zu `maxPoints` Punkte im Rechteck `[0, width) × [0, height)`. | `width`: Gebietsbreite (&gt; 0)<br>`height`: Gebietshöhe (&gt; 0)<br>`rMin`: kleinster erlaubter Radius (&gt; 0)<br>`rMax`: größter erlaubter Radius (&ge; `rMin`)<br>`field`: Radiusfunktion<br>`maxPoints`: Obergrenze der Punktzahl<br>`outXy`: Ausgabe `x0, y0, x1, y1, …` (Länge &ge; `2·maxPoints`)<br>`outRadius`: optionale Ausgabe der geklemmten Radien (Länge &ge; `maxPoints`) oder `null` | Anzahl erzeugter Punkte | `IllegalArgumentException`: bei ungültigen Parametern |
| `int sample3D(float width, float height, float depth, float rMin, float rMax, PoissonDiscSampler.RadiusField3D field, int maxPoints, float[] outXyz, float[] outRadius)` | Streut bis zu `maxPoints` Punkte im Quader `[0, width) × [0, height) × [0, depth)`. | `width`: Ausdehnung X (&gt; 0)<br>`height`: Ausdehnung Y (&gt; 0)<br>`depth`: Ausdehnung Z (&gt; 0)<br>`rMin`: kleinster erlaubter Radius (&gt; 0)<br>`rMax`: größter erlaubter Radius (&ge; `rMin`)<br>`field`: Radiusfunktion<br>`maxPoints`: Obergrenze der Punktzahl<br>`outXyz`: Ausgabe `x0, y0, z0, …` (Länge &ge; `3·maxPoints`)<br>`outRadius`: optionale Ausgabe der geklemmten Radien (Länge &ge; `maxPoints`) oder `null` | Anzahl erzeugter Punkte | `IllegalArgumentException`: bei ungültigen Parametern |

## `PoissonDiscSampler.RadiusField2D`

```text
static interface PoissonDiscSampler.RadiusField2D
```

Radiusfunktion in 2D.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float radius(float x, float y)` | Lokale Mindestdistanz am Ort. | `x`: Position X<br>`y`: Position Y | Radius (wird auf `[rMin, rMax]` geklemmt) | – |

## `PoissonDiscSampler.RadiusField3D`

```text
static interface PoissonDiscSampler.RadiusField3D
```

Radiusfunktion in 3D.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float radius(float x, float y, float z)` | Lokale Mindestdistanz am Ort. | `x`: Position X<br>`y`: Position Y<br>`z`: Position Z | Radius (wird auf `[rMin, rMax]` geklemmt) | – |

## `QuasiRandom2D`

```text
final class QuasiRandom2D
```

Gleichmäßige 2D-Stichproben aus Halton- und Sobol-Folgen mit Diskrepanz-Metrik (`#1585`). Die Folgen selbst liegen in `LowDiscrepancy2D`. Diese Klasse bietet die Stichprobenerzeugung für ganze Serien (Raymarching, TAA-Jitter, Soft-Shadow-Kernel) und eine Schätzung der Stern-Diskrepanz über ein Ankerraster, um die Gleichmäßigkeit gegen Pseudozufall zu messen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] sample(QuasiRandom2D.Kind kind, int count, double[] out)` | Erzeugt die ersten Punkte einer Folge. | `kind`: Folgenart<br>`count`: Anzahl der Punkte (nicht negativ)<br>`out`: Zielarray der Länge `2·count` oder `null` für ein neues Array | Punkte als `[x0, y0, x1, y1, …]` in `[0, 1)²` | `IllegalArgumentException`: bei negativer Anzahl oder zu kurzem Zielarray |
| `static double starDiscrepancy(double[] xy)` | Schätzt die Stern-Diskrepanz `max \|#{p ∈ [0,a)×[0,b)}/N − a·b\|` über ein 64×64-Ankerraster. | `xy`: Punkte als `[x0, y0, …]` in `[0, 1)²` | Schätzung in `[0, 1]`; kleinere Werte bedeuten gleichmäßigere Verteilung | `IllegalArgumentException`: bei leerer Punktmenge |

## `QuasiRandom2D.Kind`

```text
static final enum QuasiRandom2D.Kind
```

Verfügbare Folgen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HALTON` | Halton-Folge zu den Basen 2 und 3. |
| `SOBOL` | Sobol-Folge mit den Dimensionen 1 und 2. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuasiRandom2D.Kind[] values()` | – | – | – | – |
| `static QuasiRandom2D.Kind valueOf(String name)` | – | `name` | – | – |

## `Quat`

```text
final record Quat
```

Unveränderliches, deterministisches Einheitsquaternion für Starrkörper-Orientierungen (`#3627`). Konvention: `q = (x, y, z, w)` mit Vektorteil `(x, y, z)` und Skalarteil `w`; die Multiplikation `a.mul(b)` entspricht der Rotation „erst `b`, dann `a`“. Trigonometrie nutzt `StrictMath`; alle Formeln sind FMA-frei mit fester Auswertungsreihenfolge geschrieben und damit bitidentisch reproduzierbar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | x-Komponente des Vektorteils |
| `y` | `double` | y-Komponente des Vektorteils |
| `z` | `double` | z-Komponente des Vektorteils |
| `w` | `double` | Skalarteil |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY` | `Quat` | – | Identitätsrotation. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quat(double x, double y, double z, double w)` | – | `x`<br>`y`<br>`z`<br>`w` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Quat fromAxisAngle(Vec3 axis, double radians)` | Erzeugt eine Rotation um eine Achse. | `axis`: Rotationsachse (wird normiert)<br>`radians`: Winkel im Bogenmaß | Einheitsquaternion | – |
| `static Quat exp(Vec3 rotation)` | Normierte Exponentialabbildung eines Rotationsvektors `v = axis * angle` auf ein Einheitsquaternion. Für sehr kleine Winkel wird die Taylor-Entwicklung `sin(θ/2)/θ ≈ 1/2 - θ²/48` verwendet, damit keine Division durch null oder Auslöschung entsteht. | `rotation`: Rotationsvektor (Achse × Winkel im Bogenmaß) | normiertes Quaternion | – |
| `Quat mul(Quat o)` | Hamilton-Produkt `this * o`. | `o`: rechter Faktor | Produkt | – |
| `Quat conjugate()` | Konjugiertes Quaternion (Inverse für Einheitsquaternionen). | – | `(-x, -y, -z, w)` | – |
| `double dot(Quat o)` | Skalarprodukt zweier Quaternionen. | `o`: zweites Quaternion | Skalarprodukt | – |
| `double lengthSquared()` | Quadrierte Norm. | – | `\|q\|²` | – |
| `Quat normalize()` | Normiert das Quaternion; das Nullquaternion wird zur Identität. | – | Einheitsquaternion | – |
| `Vec3 rotate(Vec3 v)` | Rotiert einen Vektor (`q v q*`) über die Rodrigues-Form `v + 2w(u×v) + 2u×(u×v)`. | `v`: zu rotierender Vektor | rotierter Vektor | – |
| `Vec3 inverseRotate(Vec3 v)` | Rotiert einen Vektor mit der inversen Rotation. | `v`: zu rotierender Vektor | `q* v q` | – |
| `Quat integrate(Vec3 angularVelocity, double dt)` | Integriert eine Winkelgeschwindigkeit über einen Zeitschritt: `exp(ω·dt) * q`, anschließend normiert. | `angularVelocity`: Winkelgeschwindigkeit im Weltraum (rad/s)<br>`dt`: Zeitschritt in Sekunden | neue, normierte Orientierung | – |
| `Quat nlerp(Quat target, double t)` | Normierte lineare Interpolation auf dem kürzesten Weg. | `target`: Ziel (`t = 1`)<br>`t`: Interpolationsfaktor | normiertes Zwischenquaternion | – |
| `Mat3 toMat3()` | Rotationsmatrix dieses (als normiert angenommenen) Quaternions. | – | orthonormale 3×3-Rotationsmatrix | – |
| `boolean isFinite()` | Prüft, ob alle Komponenten endlich sind. | – | `true`, wenn weder NaN noch Unendlichkeit vorkommt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double w()` | – | – | – | – |

## `RayShapes3D`

```text
final class RayShapes3D
```

Exakte Strahl-Schnitte mit Kapseln und Tori sowie Abstand zum Segment (`#1786`). Strahlen werden über `origin + t · dir` mit `t ≥ 0` beschrieben; `dir` muss normiert sein. Der Torus liegt in der xy-Ebene um den Ursprung mit Hauptradius `R` und Nebenradius `r`. Seine Schnittpunkte sind die reellen Nullstellen des Quartiks `(|p|² + R² − r²)² − 4R²(x² + y²) = 0` entlang des Strahls; dieses wird über die Extrema der Ableitung in monotone Intervalle zerlegt und dort bisektiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double rayCapsule(Vec3 origin, Vec3 dir, Vec3 a, Vec3 b, double radius)` | Kleinster Eintritts-Parameter `t ≥ 0` eines Strahls mit einer Kapsel (Segment mit Radius). | `origin`: Strahlursprung<br>`dir`: normierte Strahlrichtung<br>`a`: erster Endpunkt des Kapselsegments<br>`b`: zweiter Endpunkt des Kapselsegments<br>`radius`: Kapselradius, nicht negativ | Parameter des Eintrittspunkts, oder `NaN` bei keinem Treffer | – |
| `static double rayTorus(Vec3 origin, Vec3 dir, double majorRadius, double minorRadius)` | Kleinster Eintritts-Parameter `t ≥ 0` eines Strahls mit einem Torus in der xy-Ebene. | `origin`: Strahlursprung<br>`dir`: normierte Strahlrichtung<br>`majorRadius`: Hauptradius `R`, positiv<br>`minorRadius`: Nebenradius `r`, positiv und kleiner als `R` | Parameter des ersten Schnittpunkts, oder `NaN` bei keinem Treffer | – |
| `static Vec3 closestPointOnSegment(Vec3 p, Vec3 a, Vec3 b)` | Nächster Punkt auf einem Segment zu einem Aufpunkt. | `p`: Aufpunkt<br>`a`: erster Endpunkt<br>`b`: zweiter Endpunkt | Punkt auf `[a, b]`, der `p` am nächsten liegt | – |

## `Rect2f`

```text
final record Rect2f
```

Immutable axis-aligned 2D rectangle defined by top-left origin `(x, y)` and dimensions `(width, height)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | left X coordinate |
| `y` | `float` | top Y coordinate |
| `width` | `float` | rectangle width |
| `height` | `float` | rectangle height |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rect2f(float x, float y, float width, float height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float right()` | Returns the right edge coordinate `x + width`. | – | right X coordinate | – |
| `float bottom()` | Returns the bottom edge coordinate `y + height`. | – | bottom Y coordinate | – |
| `float centerX()` | Returns the horizontal center coordinate `x + width * 0.5f`. | – | center X coordinate | – |
| `float centerY()` | Returns the vertical center coordinate `y + height * 0.5f`. | – | center Y coordinate | – |
| `boolean contains(float px, float py)` | Tests whether the point `(px, py)` lies inside or on the boundary of this rectangle. Returns `false` if `width < 0` or `height < 0`. | `px`: point X coordinate<br>`py`: point Y coordinate | `true` if the point is within `[x, x + width] x [y, y + height]` | – |
| `boolean intersects(Rect2f other)` | Tests whether this rectangle strictly overlaps with `other` (shared edges alone do not count as intersection). Returns `false` if either rectangle has non-positive width or height. | `other`: other rectangle (non-null) | `true` if the interiors of the two rectangles intersect | – |
| `Rect2f translate(float dx, float dy)` | Returns a new rectangle translated by `(dx, dy)`. | `dx`: horizontal offset<br>`dy`: vertical offset | translated rectangle | – |
| `Rect2f inset(float amount)` | Returns a new rectangle shrunk inward on all four sides by `amount` (or expanded if `amount < 0`). Resulting width and height are clamped to `>= 0`. | `amount`: inset distance per edge | inset rectangle | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `RigidFit3D`

```text
final class RigidFit3D
```

Optimale starre Transformation (Rotation und Translation) zwischen zwei gepaarten 3D-Punktmengen (`#1746`). Verwendet Horns Quaternion-Methode: Die Kreuzkovarianz der zentrierten Punkte wird zu einer symmetrischen 4×4-Matrix umgeformt, deren größter Eigenvektor die optimale Rotation als Einheitsquaternion liefert. Reflexionen sind damit ausgeschlossen. Die Translation folgt aus den Schwerpunkten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RigidFit3D.Result fit(Vec3[] source, Vec3[] target)` | Berechnet die Transformation, die die Quellpunkte im Sinne der kleinsten Quadrate auf die Zielpunkte abbildet. | `source`: Quellpunkte<br>`target`: zugeordnete Zielpunkte, gleiche Anzahl wie `source` | Rotation und Translation | `IllegalArgumentException`: bei ungleicher Länge oder weniger als einem Punkt |

## `RigidFit3D.Result`

```text
static final record RigidFit3D.Result
```

Ergebnis der Anpassung: die Transformation `x ↦ rotation · x + translation`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rotation` | `Quat` | optimale Rotation als Einheitsquaternion |
| `translation` | `Vec3` | optimale Translation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Quat rotation, Vec3 translation)` | – | `rotation`<br>`translation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Quat rotation()` | – | – | – | – |
| `Vec3 translation()` | – | – | – | – |

## `ScreenShake`

```text
final class ScreenShake
```

Screen-shake generator implementing damped harmonic oscillation: `Delta(t) = A * exp(-lambda * t) * sin(omega * t)`. Blueprint defaults: `A = 30.0f`, `lambda = 5.0f`, `omega = 40.0f`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_AMPLITUDE` | `float` | `30.0` | Blueprint default shake amplitude in logical pixels. |
| `DEFAULT_DECAY` | `float` | `5.0` | Blueprint default exponential damping factor `lambda`. |
| `DEFAULT_OMEGA` | `float` | `40.0` | Blueprint default angular frequency `omega` in rad/s. |
| `DEFAULT_DURATION_SECONDS` | `float` | `1.0` | Default punch duration in seconds (at `t=1s`, `exp(-5) < 0.007`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScreenShake vpunch()` | Creates a vertical punch (`vpunch`) screen shake with blueprint defaults (`ampY = 30.0f, decay = 5.0f, omega = 40.0f`). | – | vertical punch `ScreenShake` | – |
| `static ScreenShake hpunch()` | Creates a horizontal punch (`hpunch`) screen shake with blueprint defaults (`ampX = 30.0f, decay = 5.0f, omega = 40.0f`). | – | horizontal punch `ScreenShake` | – |
| `static ScreenShake custom(float ampX, float ampY, float decay, float omega, float durationSeconds)` | Creates a custom screen shake with independent X and Y amplitudes. | `ampX`: horizontal amplitude in pixels<br>`ampY`: vertical amplitude in pixels<br>`decay`: exponential decay factor `lambda >= 0`<br>`omega`: angular frequency `omega` in rad/s<br>`durationSeconds`: total duration in seconds (`>= 0`) | custom `ScreenShake` | – |
| `void update(float dt)` | Advances the shake simulation by `dt` seconds. | `dt`: delta time in seconds (`>= 0`) | – | `IllegalArgumentException`: if `dt < 0` or non-finite |
| `Vec2f getOffset()` | Computes the current damped oscillation offset `(dx, dy)`. Returns `Vec2f#ZERO` once `isFinished()` is `true`. | – | current screen offset in logical pixels | – |
| `boolean isFinished()` | Returns whether the shake duration has elapsed. | – | `true` if `elapsed >= durationSeconds` | – |
| `void reset()` | Resets elapsed time to `0.0f` so the shake can be replayed. | – | – | – |
| `float getAmplitudeX()` | Returns the horizontal amplitude. | – | horizontal amplitude | – |
| `float getAmplitudeY()` | Returns the vertical amplitude. | – | vertical amplitude | – |
| `float getDecay()` | Returns the exponential decay factor `lambda`. | – | exponential decay factor `lambda` | – |
| `float getOmega()` | Returns the angular frequency `omega`. | – | angular frequency `omega` | – |
| `float getDurationSeconds()` | Returns the configured duration in seconds. | – | configured duration in seconds | – |
| `float getElapsed()` | Returns the current elapsed time in seconds. | – | current elapsed time in seconds | – |

## `SdfAtlasBaker`

```text
final class SdfAtlasBaker
```

Backt hochauflösende Alpha-Masken in kompakte 8-Bit-Signed-Distance-Kacheln (`#1467`). Die Distanz kommt aus der exakten euklidischen Distanztransformation von `JumpFloodSDF2D` (Referenz für Dead-Reckoning). Pro Kachelpixel wird das Distanzfeld bilinear an der entsprechenden Quellposition abgetastet, in Kachelpixel umgerechnet und auf einen Wert `[0, 255]` abgebildet. Wert `128` entspricht Distanz 0 (Kante). Positive Distanzen liegen außen, negative innen. Die Kodierung umfasst `±spread` Kachelpixel. Ein Atlas aus `n` Kacheln ist ein quadratisches Raster aus `ceil(sqrt(n))` Spalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] bakeTile(byte[] mask, int srcSize, int tile, double spread)` | Backt eine einzelne Kachel. | `mask`: Alpha-Maske der Quelle, `srcSize²` Werte, `!= 0` = innen<br>`srcSize`: Kantenlänge der quadratischen Quelle in Pixeln<br>`tile`: Kantenlänge der Kachel in Pixeln, `1 … srcSize`<br>`spread`: Kodierbereich in Kachelpixeln, positiv | Kachel mit `tile²` Bytes, zeilenweise von oben | `IllegalArgumentException`: bei ungültigen Größen |
| `static byte[] bakeAtlas(byte[][] masks, int srcSize, int tile, double spread)` | Backt einen Atlas aus mehreren Quellmasken in ein quadratisches Raster. | `masks`: Alpha-Masken aller Icons, je `srcSize²` Werte<br>`srcSize`: Kantenlänge jeder Quelle<br>`tile`: Kachelgröße in Pixeln<br>`spread`: Kodierbereich in Kachelpixeln | Atlas mit `cols·tile` Kantenlänge, `cols = ceil(sqrt(masks.length))` | `IllegalArgumentException`: bei ungültigen Größen oder leerer Liste |
| `static double decode(byte value, double spread)` | Dekodiert einen Kachelwert zurück in eine Distanz. | `value`: Kachelbyte (unsigned 0 … 255)<br>`spread`: Kodierbereich in Kachelpixeln, der beim Backen verwendet wurde | Distanz in Kachelpixeln, außen positiv | – |

## `SdfScene2D`

```text
final class SdfScene2D
```

2D-SDF-Primitiv-Algebra mit exakten Distanzfunktionen und Boolean-CSG (`#1444`). Primitive (`Circle`, `Box`, `Capsule`, `Polygon`, `QuadBezier`) liefern exakte euklidische Distanzen (außen positiv, innen negativ); Operatoren (`Union`, `SmoothUnion`, `Subtraction`, `Intersection`, `Morph`) setzen sie zu Bäumen zusammen. Harte Booleans (`min`/`max`) erhalten die Nullstellenmenge exakt: auf jedem Kontur-Schnittpunkt zweier Formen ist die kombinierte Distanz `0`. Die Auswertung ist rekursiv und allokationsfrei; alle Knoten sind unveränderlich und threadsicher. Eine Szene ist die Vereinigung ihrer Wurzelformen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SdfScene2D(SdfScene2D.Shape... shapes)` | Erzeugt eine Szene als Vereinigung der übergebenen Formen. | `shapes`: mindestens eine Form; das Array wird kopiert | `IllegalArgumentException`: wenn keine Form übergeben wird |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | Wertet die Szenen-Distanz (harte Vereinigung aller Wurzelformen) aus. | `x`: Punkt x<br>`y`: Punkt y | vorzeichenbehaftete Distanz | – |
| `static double smoothMin(double a, double b, double k)` | Polynomielles (quadratisches) Smooth-Minimum nach Quílez; identisch mit `min(a, b)` für `\|a - b\| >= k`. | `a`: erste Distanz<br>`b`: zweite Distanz<br>`k`: Glättungsbreite (`> 0`) | geglättetes Minimum | – |

## `SdfScene2D.Box`

```text
static final record SdfScene2D.Box implements SdfScene2D.Shape
```

Achsenparallele Box.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cx` | `double` | Mittelpunkt x |
| `cy` | `double` | Mittelpunkt y |
| `halfWidth` | `double` | halbe Breite |
| `halfHeight` | `double` | halbe Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(double cx, double cy, double halfWidth, double halfHeight)` | – | `cx`<br>`cy`<br>`halfWidth`<br>`halfHeight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double cx()` | – | – | – | – |
| `double cy()` | – | – | – | – |
| `double halfWidth()` | – | – | – | – |
| `double halfHeight()` | – | – | – | – |

## `SdfScene2D.Capsule`

```text
static final record SdfScene2D.Capsule implements SdfScene2D.Shape
```

Kapsel (Strecke mit Radius).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ax` | `double` | Startpunkt x |
| `ay` | `double` | Startpunkt y |
| `bx` | `double` | Endpunkt x |
| `by` | `double` | Endpunkt y |
| `radius` | `double` | Radius |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Capsule(double ax, double ay, double bx, double by, double radius)` | – | `ax`<br>`ay`<br>`bx`<br>`by`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double ax()` | – | – | – | – |
| `double ay()` | – | – | – | – |
| `double bx()` | – | – | – | – |
| `double by()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `SdfScene2D.Circle`

```text
static final record SdfScene2D.Circle implements SdfScene2D.Shape
```

Kreis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cx` | `double` | Mittelpunkt x |
| `cy` | `double` | Mittelpunkt y |
| `radius` | `double` | Radius |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Circle(double cx, double cy, double radius)` | – | `cx`<br>`cy`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double cx()` | – | – | – | – |
| `double cy()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `SdfScene2D.Intersection`

```text
static final record SdfScene2D.Intersection implements SdfScene2D.Shape
```

Schnitt `max(a, b)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `SdfScene2D.Shape` | erste Form |
| `b` | `SdfScene2D.Shape` | zweite Form |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Intersection(SdfScene2D.Shape a, SdfScene2D.Shape b)` | – | `a`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SdfScene2D.Shape a()` | – | – | – | – |
| `SdfScene2D.Shape b()` | – | – | – | – |

## `SdfScene2D.Morph`

```text
static final record SdfScene2D.Morph implements SdfScene2D.Shape
```

Morphing `(1 - t) · a + t · b`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `SdfScene2D.Shape` | Ausgangsform |
| `b` | `SdfScene2D.Shape` | Zielform |
| `t` | `double` | Mischfaktor in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Morph(SdfScene2D.Shape a, SdfScene2D.Shape b, double t)` | – | `a`<br>`b`<br>`t` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SdfScene2D.Shape a()` | – | – | – | – |
| `SdfScene2D.Shape b()` | – | – | – | – |
| `double t()` | – | – | – | – |

## `SdfScene2D.Polygon`

```text
static final class SdfScene2D.Polygon implements SdfScene2D.Shape
```

Einfaches (nicht selbstüberschneidendes) Polygon; Vorzeichen per Even-Odd-Regel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Polygon(double... vertices)` | Erzeugt ein Polygon. | `vertices`: Eckpunkte verschränkt `x0, y0, x1, y1, …` (mindestens drei); wird kopiert | `IllegalArgumentException`: bei weniger als drei Eckpunkten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Liefert die Anzahl der Eckpunkte. | – | Eckpunktanzahl | – |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |

## `SdfScene2D.QuadBezier`

```text
static final record SdfScene2D.QuadBezier implements SdfScene2D.Shape
```

Quadratische Bézier-Kurve als Strich mit halber Strichbreite `thickness` (exakte Distanz über die analytische Lösung der kubischen Nächster-Punkt-Gleichung, Cardano/trigonometrisch).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ax` | `double` | Startpunkt x |
| `ay` | `double` | Startpunkt y |
| `bx` | `double` | Kontrollpunkt x |
| `by` | `double` | Kontrollpunkt y |
| `cx` | `double` | Endpunkt x |
| `cy` | `double` | Endpunkt y |
| `thickness` | `double` | halbe Strichbreite (`0` = reine Kurve, Distanz ungesigned) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuadBezier(double ax, double ay, double bx, double by, double cx, double cy, double thickness)` | – | `ax`<br>`ay`<br>`bx`<br>`by`<br>`cx`<br>`cy`<br>`thickness` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double ax()` | – | – | – | – |
| `double ay()` | – | – | – | – |
| `double bx()` | – | – | – | – |
| `double by()` | – | – | – | – |
| `double cx()` | – | – | – | – |
| `double cy()` | – | – | – | – |
| `double thickness()` | – | – | – | – |

## `SdfScene2D.Shape`

```text
static sealed interface SdfScene2D.Shape
```

Knoten eines SDF-Baums.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | Wertet die vorzeichenbehaftete Distanz aus. | `x`: Punkt x<br>`y`: Punkt y | Distanz (außen positiv, innen negativ) | – |

## `SdfScene2D.SmoothUnion`

```text
static final record SdfScene2D.SmoothUnion implements SdfScene2D.Shape
```

Weiche Vereinigung über `SdfScene2D#smoothMin(double, double, double)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `SdfScene2D.Shape` | erste Form |
| `b` | `SdfScene2D.Shape` | zweite Form |
| `k` | `double` | Glättungsbreite (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmoothUnion(SdfScene2D.Shape a, SdfScene2D.Shape b, double k)` | – | `a`<br>`b`<br>`k` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SdfScene2D.Shape a()` | – | – | – | – |
| `SdfScene2D.Shape b()` | – | – | – | – |
| `double k()` | – | – | – | – |

## `SdfScene2D.Subtraction`

```text
static final record SdfScene2D.Subtraction implements SdfScene2D.Shape
```

Subtraktion `a \ b = max(a, -b)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `SdfScene2D.Shape` | Ausgangsform |
| `b` | `SdfScene2D.Shape` | abgezogene Form |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Subtraction(SdfScene2D.Shape a, SdfScene2D.Shape b)` | – | `a`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SdfScene2D.Shape a()` | – | – | – | – |
| `SdfScene2D.Shape b()` | – | – | – | – |

## `SdfScene2D.Union`

```text
static final record SdfScene2D.Union implements SdfScene2D.Shape
```

Harte Vereinigung `min(a, b)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `SdfScene2D.Shape` | erste Form |
| `b` | `SdfScene2D.Shape` | zweite Form |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Union(SdfScene2D.Shape a, SdfScene2D.Shape b)` | – | `a`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double x, double y)` | – | `x`<br>`y` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SdfScene2D.Shape a()` | – | – | – | – |
| `SdfScene2D.Shape b()` | – | – | – | – |
