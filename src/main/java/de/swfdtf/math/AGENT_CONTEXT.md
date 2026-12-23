# Package `de.swfdtf.math` — AGENT_CONTEXT

## Zweck des Pakets
Mathematische Kernprimitiven und Transformationsmodelle für KAGAYAKI: 2D-Vektoren, achsenparallele Rechtecke, Premultiplied-Alpha-konforme 4×4-Farbmatrizen, Easing-/Kubische-Bézier-Kurven, Ren'Py-kompatible 2D-Sprite-Transformationen (`Transform2D`), gedämpfte Screen-Shake-Oszillatoren sowie deterministische, FMA-freie `double`-Typen `Vec3`/`Quat`/`Mat3` für die Starrkörperphysik (`#3627`) sowie die allokationsfreie, plattformübergreifend bitreproduzierbare 2D-Schicht `KagayakiMath2D` (`#1027`) und die hierarchische Seed-Kaskade `SeedNode` mit `SplitMix64`/`Pcg32` (`#4426`) sowie der Jump-Flooding-SDF-Generator `JumpFloodSDF2D` (`#1427`).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine internen Paketabhängigkeiten (nutzt ausschließlich `java.util.*`).
- Extern seit P1-Welle 1: JOML (`SoaMatrix4Batch`, `NativeMatrixBuffer`), `java.nio` (Direct-Buffer),
  `java.util.concurrent` (`SimdParallelForBatcher`). LWJGL ist in `math` verboten (Fitness-Regel
  `v2-logic-without-presentation`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `Vec2f` | `record` | Unveränderlicher 2D-Gleitkomma-Vektor `(x, y)` inklusive Arithmetik, Interpolation und Distanzfunktionen. |
| `Rect2f` | `record` | Unveränderliches achsenparalleles 2D-Rechteck mit Ursprung `(x, y)` sowie Hit-Testing-, Schnitt- und Inset-Operationen. |
| `ColorMatrix4f` | `final class` | Unveränderliche 4×4-Farbtransformationsmatrix in Column-Major-Reihenfolge für OpenGL (`glUniformMatrix4fv`) und Premultiplied-Alpha-RGBA. |
| `Easing` | `final class` | Statische Standard-Easing-Kurven, Hermite-Smoothstep und CSS-konforme kubische Bézier-Evaluation für ATL-Animationen und UI-Übergänge. |
| `Easing.EaseType` | `enum` | Vordefinierte Easing-Presets (`LINEAR`, `EASE`, `EASE_IN`, `EASE_OUT`, `EASE_IN_OUT`, `SMOOTHSTEP`). |
| `Transform2D` | `final class` | Veränderbarer 2D-Transformationszustand für Sprites und Szenengraph-Knoten (Position/Anchor/Align, Zoom, Rotation, Alpha, Blur, `ColorMatrix4f`, Crop, Parallax). |
| `ScreenShake` | `final class` | Gedämpfter harmonischer Oszillator (`vpunch`, `hpunch`, `custom`) für zeitabhängige Kamera-/Bildschirm-Offsets. |
| `Vec3` | `record` | Deterministischer 3D-Vektor (`double`, FMA-frei) mit Arithmetik, Kreuzprodukt, Normierung und Interpolation (`#3627`). |
| `Quat` | `record` | Deterministisches Einheitsquaternion: Hamilton-Produkt, Rotation, normierte Exponentialabbildung, Integration, `nlerp`, Rotationsmatrix (`#3627`). |
| `Mat3` | `record` | Deterministische 3×3-Matrix: Produkt, Transponierte, Inverse, Skew-Symmetric-Matrix und Welt-Trägheitstensor `R·I·Rᵀ` (`#3627`). |
| `KagayakiMath2D` | `final class` | Deterministische, allokationsfreie 2D-Kinematik/Spline/Vektor-Mathematik mit eigenen fdlibm-Kernen `sin`/`cos`/`atan`/`atan2`, Kurvenkernen (`cubicBezier`, `quadraticBezier`, `catmullRom`, `hermite`) und FNV-1a-Bit-Hash (`#1027`). |
| `KagayakiMath2D.Vec2` | `final class` | Veränderlicher `double`-2D-Vektor (In-Place-Operationen, liefern `this`). |
| `KagayakiMath2D.Mat3x2` | `final class` | Affine 2D-Matrix (`setTrs`, `mul`, `invert`, `transformPoint`/`transformVector`). |
| `KagayakiMath2D.Rotor2D` | `final class` | Normierter 2D-Rotor (`setAngle`, `mul`, `rotate`, `nlerp`, `integrate`, `angle`). |
| `KagayakiMath2D.Kinematic2D` | `final class` | Kinematischer Körper (Position, Geschwindigkeit, Rotor, Winkelgeschwindigkeit) mit semi-implizitem Euler-`step`. |
| `SplitMix64` | `final class` | SplitMix64-PRNG und bijektiver Finalisierer `mix64` (Basis aller Seed-Ableitungen, auch `gameplay.SeededRandom`) (`#4426`). |
| `Pcg32` | `final class` | PCG-XSH-RR-64/32-PRNG mit Strom-Inkrement, unverzerrtem `nextInt(bound)` und `nextFloat` (`#4426`). |
| `FixedPoint` | `final class` | Q16.16-Festkomma-Arithmetik auf `int` (gesättigt, reine Ganzzahl-Operationen, `sqrt` per Newton) für die deterministische Simulations-Schicht (`#5023`). |
| `SeedNode` | `record` | Hierarchische Seed-Kaskade `world -> region -> chunk -> entity` mit `fork`, `splitMix`, `pcg32` (`#4426`). |
| `SeedNode.Level` | `enum` | `WORLD`, `REGION`, `CHUNK`, `ENTITY`. |
| `JumpFloodSDF2D` | `final class` | P0-Welle 16 (`#1427`): vorzeichenbehaftetes 2D-Distanzfeld aus einer Occluder-/Kollisionsmaske per Jump-Flooding („1+JFA+2“, `ceil(log2 N) + 3` Ping-Pong-Passes, innen/außen im selben Pass), allokationsfrei wiederverwendbar; exakte Referenz `exactSignedDistance` (Felzenszwalb-EDT) und GLSL-4.30-Compute-Shader `JFA_STEP_COMPUTE_GLSL`. |
| `CentripetalSpline2D` | `final class` | P1-Welle 1 (`#1041`): zentripetaler (`alpha = 0.5`) Catmull-Rom- und kubischer Hermite-Spline in 2D, Hermite-Form im globalen Knotenparameter (C1, schleifen-/spitzenfrei bei ungleichen Punktabständen); stellt die dimensionsunabhängigen Kerne für `DollySpline` bereit. |
| `ArcLengthTable` | `final class` | P1-Welle 1 (`#1040`, `#1643`): Bogenlängen-Parametrisierung per 16-Punkt-Gauss-Legendre, monotone kumulative Tabelle `s(u)` plus gleichförmig in `s` abgetastete Umkehrtabelle; `parameterAt(s)` per abgesichertem Newton (Restfehler `1e-12 · L`). |
| `DollySpline` | `final class` | P1-Welle 1 (`#1643`): bogenlängen-parametrisierte Kameraschiene (zentripetaler Catmull-Rom oder Hermite, beliebige Dimension) für ruckfreie Fahrten mit konstanter Geschwindigkeit. |
| `SdfScene2D` | `final class` | P1-Welle 1 (`#1444`): exakte 2D-SDF-Primitive (`Circle`, `Box`, `Capsule`, `Polygon`, `QuadBezier`) und CSG-Operatoren (`Union`, `SmoothUnion`, `Subtraction`, `Intersection`, `Morph`) als versiegelte `Shape`-Hierarchie; Szene = Vereinigung der Wurzelformen. |
| `DeformMath2D` | `final class` | P1-Welle 1 (`#1445`): allokationsfreie planare Dual-Quaternion-Knochenmischung (starr, Determinante 1) und Bernstein-/Catmull-Rom-Lattice-Evaluation (FFD). |
| `OctahedralNormals` | `final class` | P1-Welle 1 (`#1642`): Oktaeder-Normalenkodierung 2×16 Bit (`RG16`, in ein `int` gepackt), Roundtrip-Fehler ≈ `6.4e-5` rad. |
| `DualQuatSkinning` | `final class` | P1-Welle 1 (`#1642`): allokationsfreies 3D-Dual-Quaternion-Skinning (DLB mit Antipoden-Korrektur, Normierung, Orthogonalisierung) ohne Candy-Wrapper-Einschnürung. |
| `NativeMatrixBuffer` | `final class` | P1-Welle 1 (`#1451`): Off-Heap-Instancing-Puffer; schreibt JOML-`Matrix4fc` (Column-Major, 64 B) und Sprite-Instanzen (32 B) allokationsfrei in einen Direct-`ByteBuffer` (gemappter GL-Buffer, `memAlloc`); `rebind` nach jedem `glMapBufferRange`. `MemorySegment` ist in Java 21 Preview, daher absolute Direct-Buffer-Stores. |
| `SimdParallelForBatcher` | `final class` | P1-Welle 1 (`#3435`): Chunk-Parallel-For auf `ForkJoinPool` (Latch) mit auto-vektorisierbaren SoA-Kerneln (`integrateVelocity`, `integratePosition`, `integrateEuler`, `integrateTransform2D`, `eulerStep3D`); reine Java-Lösung ohne `jdk.incubator.vector`. |
| `SimdParallelForBatcher.ChunkKernel` | `interface` | Kernel über `[from, to)`. |
| `SoaMatrix4Batch` | `final class` | P1-Welle 1 (`#3448`): `n` 4×4-Matrizen als 16 `float[]`-Spalten; Batch-`mul` in JOML-Summationsreihenfolge (bitgleich zu `Matrix4f.mul()`), ohne temporäre `Matrix4f`. |
| `SoaAabbBatch` | `final class` | P1-Welle 1 (`#3649`): SoA-Körper (`pos`, `vel`, `half`, `min`, `max`) mit verzweigungsfreiem Transform-/AABB-`update` und Overlap-Masken-Query. |
| `PoissonDiscSampler` | `final class` | P1-Welle 1 (`#4447`): Bridson-Poisson-Disc 2D/3D mit Hash-Grid und variabler Radiusfunktion (`|a−b| ≥ max(r(a), r(b))`); 2D in Roberts-Variante mit LIFO-Front und verzweigungsfreier Grid-Prüfung. |
| `PoissonDiscSampler.RadiusField2D` / `RadiusField3D` | `interface` | Lokale Mindestdistanz am Ort. |
| `NoisePipeline` | `final class` | P1-Welle 1 (`#4448`): thread-sichere, allokationsfreie 2D-Noise (Value, Perlin, OpenSimplex2, Worley) mit FBM, Ridged-Multifractal, Domain-Warping und parallelem Raster-`fill`; Ausgabe garantiert in `[-1, 1]`. |
| `NoisePipeline.Basis` | `enum` | `VALUE`, `PERLIN`, `OPEN_SIMPLEX2`, `WORLEY`. |
| `Fixed32` | `final class` | Q16.16-Festkomma auf `int` mit Sättigung, Ganzzahl-CORDIC für `sin`/`cos`, exakte Wurzel `sqrt` (`#1098`). |
| `Fixed64` | `final class` | Q32.32-Festkomma auf `long`: 128-Bit-Multiplikation, Sättigung, exakte Wurzel über `BigInteger` (`#1098`); ohne Trigonometrie. |
| `SmoothDamp` | `final class` | Kritisch gedämpfter Feder-Dämpfer-Schritt mit Überschwing-Klemme (`record State`), Hermite-Polynome `smoothstep`/`smootherstep` (`#1100`). |
| `SplineCurvature2D` | `final class` | Kubischer Bézier-Abschnitt: Punkt, signierte Krümmung, Projektion per goldenem Schnitt plus Newton-Polierung (`record Projection`, `#1101`). |
| `ConvexCollision2D` | `final class` | Abstand und MTV konvexer 2D-Polygone per Separating-Axis-Test und Punkt-Strecke-Abstand; ersetzt GJK/EPA (`record Penetration`, `#1102`). |
| `SweptAabb2D` | `final class` | Kontinuierliche Kollision zweier achsenparalleler Boxen per Slab-Verfahren mit exaktem `t` und Normale (`record Hit`, `#1103`). |
| `SpatialHashGrid2D` | `final class` | Allokationsfreies 2D-Hash-Grid mit verketteten Listen; Bereichsabfrage ohne Duplikate (`#1104`). |
| `CurlNoise2D` | `final class` | Seeded Perlin-Gradientenrauschen und divergenzfreies Curl-Feld `(∂ψ/∂y, −∂ψ/∂x)` (`#1105`); ohne Simplex/Worley. |
| `DualNumber` | `record` | Vorwärtsmodus-AD mit Wert und Ableitung, Grundrechenarten, `sin`, `cos`, `exp`, `log`, `sqrt`, `pow` (`#1152`). |
| `MatrixDecomp2D` | `final class` | Geschlossene 2×2-SVD (`record Svd`) und Polarzerlegung (`record Polar`) (`#1153`); ohne 3×3-SVD. |
| `MeanValueCoordinates2D` | `final class` | Floater-Mean-Value-Gewichte für nicht-konvexe Käfigpolygone (`#1154`). |
| `ConvexHull2D` | `final class` | Monotone-Chain-Hülle in `O(n log n)` (`#1156`). |
| `MinEnclosingCircle2D` | `final class` | Welzl-Kreis mit seeded Mischung (`record Circle`, `#1156`). |
| `SignalFilters` | `final class` | `Kalman1D` (Konstante Geschwindigkeit) und `OneEuro` (geschwindigkeitsabhängige Grenzfrequenz) (`#1157`). |
| `SimdMotionBatch` | `final class` | SoA-Bewegungsintegration, nur skalarer Pfad (`#1193`, `jdk.incubator.vector` nicht freigeschaltet). |
| `LowDiscrepancy2D` | `final class` | Halton-Radikalinverse (Basen 2, 3) und 2D-Sobol mit Gray-Code (`#1194`). |
| `FourierContour2D` | `final class` | DFT-Epizyklen geschlossener Konturen mit `record Epicycles` (`#1195`). |
| `BallisticIntercept2D` | `final class` | Abfangschüsse auf bewegtes Ziel unter Schwerkraft; Quartik numerisch per Rasterbisektion (`record Shot`, `#1196`). |
| `TrajectoryDistance2D` | `final class` | DTW (kumuliert) und diskrete Fréchet-Distanz für 2D-Polylinien (`#1197`). |
| `SymbolicExpr` | `sealed interface` | Unveränderlicher Ausdrucksbaum mit Vereinfachung, Ableitung und Auswertung (`#1217`); ohne JVM-Bytecode-Erzeugung. |
| `Interval2D` | `final class` | Intervall-Arithmetik, konservative Bézier-Hülle über Parameterintervallen (`records Interval`, `Box`, `#1218`). |
| `FastMarchingDistance` | `final class` | Fast-Marching-Eikonal-Löser erster Ordnung auf dem 2D-Raster (`#1219`). |
| `OkLabColorSpace` | `final class` | OKLab/OKLCH-Umrechnung über linearisiertes sRGB, Mischung im OKLab-Raum (`#1584`). |
| `CubicBezierLut` | `final class` | 256-Stufen-Tabelle für kubische Bézier-Timing-Kurven mit exakter Newton-Referenz (`#1582`). |
| `ObbCuller2D` | `final class` | Separating-Axis-Culling konvexer Polygone und rotierter Sprites gegen ein Kamera-Rechteck (`#1555`). |
| `VisibilityMesh2D` | `final class` | Sichtbarkeitsfächer aus Lichtquelle und Liniensegment-Wänden per Winkelsweep (`#1534`, `O(N²)`). |
| `CurveSubdivider2D` | `final class` | Kurvenvariante der Catmull-Clark-Verfeinerung für geschlossene 2D-Polygone (`#1535`). |
| `SdfAtlasBaker` | `final class` | Backt Alpha-Masken in 8-Bit-Signed-Distance-Kacheln und Atlanten über `JumpFloodSDF2D` (`#1467`). |
| `MortonSpatialHash` | `final class` | 16-Bit-Morton-Kodierung (exakt umkehrbar) und Sortierung nach Z-Order (`#1509`). |
| `QuasiRandom2D` | `final class` | Halton-/Sobol-Serien und Stern-Diskrepanz-Schätzung über `LowDiscrepancy2D` (`#1585`). |
| `BlueNoiseScatter2D` | `final class` | Streuen mit konstantem Mindestabstand über `PoissonDiscSampler` (`#1536`). |
| `SplineCameraPath` | `final class` | Kamerapfad auf zentripetalem Spline mit konstanter Bogenlängen-Geschwindigkeit und Zoom (`#1596`). |
| `DeformedAabbSolver` | `final class` | Konservative AABB für Gitter- und Knochendeformation (`#1601`). |
| `SimdTransform2D` | `final class` | Skalare Batch-Transformation von Sprites mit AABB-Bounds; ohne Vector API (`#1511`, teilweise). |
| `CageDeformer2D` | `final class` | Käfigdeformation über Mittelwert-Koordinaten, keine harmonischen Gewichte (`#1557`, teilweise). |
| `XpbdSoftBody2D` | `final class` | CPU-XPBD für Stoffgitter mit Abstandsbedingungen; ohne Biege-/Flächen-Constraints und Compute (`#1617`, teilweise). |
| `ConstrainedDelaunay2D` | `final class` | Bowyer-Watson-Delaunay mit Ruppert-Verfeinerung für einfache Polygone; Garantie bei Eingabewinkeln ≥ 60° (`#1583`). |
| `ConstrainedDelaunay2D.Mesh` | `record` | Punkte und Dreiecksindizes des Ergebnisses. |
| `MortonCode3D` | `final class` | 3D-Morton-Codes für 10-Bit-Koordinaten, bijektiv über alle `2^30` Codes (`#1702`). |
| `SmoothDampExact` | `final class` | Exakt integrierte, kritisch gedämpfte Feder für Skalar, `Vec3` und `Quat`, framerate-unabhängig, ohne Überschwingen (`#1701`). |
| `SymmetricEigen` | `final class` | Jacobi-Eigenzerlegung symmetrischer Matrizen, absteigend sortiert (`#1746`, `#1747`). |
| `RigidFit3D` | `final class` | Horns Quaternion-Methode für Rotation und Translation zwischen gepaarten 3D-Punkten (`record Result`, `#1746`). |
| `ConvexHull3D` | `final class` | Inkrementelle 3D-Konvexhülle mit nach außen orientierten Dreiecken, `O(n²)` (`#1747`). |
| `OrientedBox3D` | `record` | PCA-OBB über exakte Flächen-Momente der Hülle; Nebenachsen bei quadratischem Querschnitt entartet (`#1747`). |
| `RayShapes3D` | `final class` | Strahl-Kapsel (analytisch), Strahl-Torus (Quartik über Kritikpunkt-Bisektion) und Abstand zum Segment (`#1786`). |
| `SphereDistribution` | `final class` | Fibonacci-Gitter und Icosphere mit `10·4^s + 2` Punkten (`#1785`). |
| `Noise3D` | `final class` | 3D-Simplex (Kernradius² 0,5, C²), FBM und Worley F1 ohne Allokation pro Aufruf (`#1787`). |
| `CurlNoise3D` | `final class` | Divergenzfreies 3D-Wirbelfeld `∇×Ψ` aus drei Simplex-Potentialen per zentraler Differenz (`#1748`). |
| `FrustumCuller3D` | `final class` | Frustum-Culling von 3D-AABBs in SoA-Arrays, Ebenen aus View-Projection (Gribb/Hartmann), ohne Allokation; Durchsatz offen (`#1697`, teilweise). |
| `Bvh3D` | `final class` | Binned-SAH-BVH über Dreiecke mit nächstem Treffer; Brute-Force mit identischer Dreiecksroutine (`record Hit`, `#1699`). |
| `SphericalHarmonicsL2` | `final class` | Band-2-SH (9 Koeffizienten) mit Gauß-Legendre-Projektion und exakter Rotationsmatrix `D` (`#1698`). |
| `JumpFloodSDF3D` | `final class` | Vorzeichenbehaftetes 3D-Distanzfeld eines Dreiecksnetzes per Jump-Flooding mit exakter Punkt-Dreieck-Distanz (`#1750`). |
| `XpbdSystem3D` | `final class` | XPBD-Löser für 3D-Abstandsbedingungen mit `α̃ = α/dt²`; Seile, Haare und Stoffgitter, ohne Biege-/Flächenbedingungen (`#1818`). |
| `ConeBox3D` | `final class` | Kegel-AABB-Schnitt über konkave Maximierung von `g(p) = (p−a)·u − |p−a|·cos α` über die Box; Treffer durch Zeugenpunkt belegt (`#1703`, teilweise: Kriterium nur bei 90° Frustum). |
| `OffAxisClusterGrid` | `final class` | Cluster-Gitter aus row-major Projektionsmatrix (auch asymmetrisch) mit Zellboxen aus NDC-Kantenschnitten; konservative Punktlicht-Abdeckung (`#1788`). |

## Öffentliche API-Signaturen

### `Vec2f`
```java
public record Vec2f(float x, float y)
public static final Vec2f ZERO
public static final Vec2f ONE
public static final Vec2f HALF

public Vec2f add(Vec2f other)
public Vec2f sub(Vec2f other)
public Vec2f scale(float factor)
public Vec2f lerp(Vec2f target, float t)
public float length()
public float distance(Vec2f other)
```

### `Rect2f`
```java
public record Rect2f(float x, float y, float width, float height)

public float right()
public float bottom()
public float centerX()
public float centerY()
public boolean contains(float px, float py)
public boolean intersects(Rect2f other)
public Rect2f translate(float dx, float dy)
public Rect2f inset(float amount)
```

### `ColorMatrix4f`
```java
public final class ColorMatrix4f
public static final float LUMA_R = 0.2126f
public static final float LUMA_G = 0.7152f
public static final float LUMA_B = 0.0722f

public static ColorMatrix4f identity()
public static ColorMatrix4f ofColumnMajor(float[] m)
public static ColorMatrix4f ofRowMajor(float[] m)
public static ColorMatrix4f brightness(float b)
public static ColorMatrix4f contrast(float c)
public static ColorMatrix4f saturation(float s)
public static ColorMatrix4f hueRotate(float degrees)
public static ColorMatrix4f tint(float r, float g, float b)
public static ColorMatrix4f opacity(float a)
public static ColorMatrix4f invert()

public ColorMatrix4f multiply(ColorMatrix4f other)
public ColorMatrix4f lerp(ColorMatrix4f target, float t)
public float[] toFloatArray()
public float[] applyPremultiplied(float rPre, float gPre, float bPre, float a)
```

### `Easing` & `Easing.EaseType`
```java
public final class Easing
public enum EaseType { LINEAR, EASE, EASE_IN, EASE_OUT, EASE_IN_OUT, SMOOTHSTEP }

public static float linear(float t)
public static float ease(float t)
public static float easeIn(float t)
public static float easeOut(float t)
public static float easeInOut(float t)
public static float smoothstep(float t)
public static float cubicBezier(float t, float p1x, float p1y, float p2x, float p2y)
public static float evaluate(EaseType type, float t)
```

### `Transform2D`
```java
public final class Transform2D
public Transform2D()

public float getXpos()
public Transform2D setXpos(float xpos)
public float getYpos()
public Transform2D setYpos(float ypos)
public float getXanchor()
public Transform2D setXanchor(float xanchor)
public float getYanchor()
public Transform2D setYanchor(float yanchor)
public float getXalign()
public Transform2D setXalign(float xalign)
public boolean hasXalign()
public float getYalign()
public Transform2D setYalign(float yalign)
public boolean hasYalign()
public float getZoom()
public Transform2D setZoom(float zoom)
public float getXzoom()
public Transform2D setXzoom(float xzoom)
public float getYzoom()
public Transform2D setYzoom(float yzoom)
public float getRotate()
public Transform2D setRotate(float rotate)
public float getAlpha()
public Transform2D setAlpha(float alpha)
public float getBlur()
public Transform2D setBlur(float blur)
public ColorMatrix4f getColorMatrix()
public Transform2D setColorMatrix(ColorMatrix4f colorMatrix)
public Rect2f getCrop()
public Transform2D setCrop(Rect2f crop)
public float getParallaxX()
public Transform2D setParallaxX(float parallaxX)
public float getParallaxY()
public Transform2D setParallaxY(float parallaxY)
public Transform2D copy()
public Transform2D lerpTo(Transform2D target, float t)
public Rect2f resolveBounds(float width, float height, float containerWidth, float containerHeight)
```

### `ScreenShake`
```java
public final class ScreenShake
public static final float DEFAULT_AMPLITUDE = 30.0f
public static final float DEFAULT_DECAY = 5.0f
public static final float DEFAULT_OMEGA = 40.0f
public static final float DEFAULT_DURATION_SECONDS = 1.0f

public static ScreenShake vpunch()
public static ScreenShake hpunch()
public static ScreenShake custom(float ampX, float ampY, float decay, float omega, float durationSeconds)

public void update(float dt)
public Vec2f getOffset()
public boolean isFinished()
public void reset()
public float getAmplitudeX()
public float getAmplitudeY()
public float getDecay()
public float getOmega()
public float getDurationSeconds()
public float getElapsed()
```

### `Vec3`
```java
public record Vec3(double x, double y, double z)
public static final Vec3 ZERO
public static final Vec3 UNIT_X
public static final Vec3 UNIT_Y
public static final Vec3 UNIT_Z

public Vec3 add(Vec3 o)
public Vec3 sub(Vec3 o)
public Vec3 scale(double s)
public Vec3 addScaled(Vec3 o, double s)
public Vec3 negate()
public double dot(Vec3 o)
public Vec3 cross(Vec3 o)
public double lengthSquared()
public double length()
public Vec3 normalize()
public Vec3 lerp(Vec3 target, double t)
public double component(int axis)
public Vec3 anyPerpendicular()
public boolean isFinite()
```

### `Quat`
```java
public record Quat(double x, double y, double z, double w)
public static final Quat IDENTITY

public static Quat fromAxisAngle(Vec3 axis, double radians)
public static Quat exp(Vec3 rotation)              // normierte Exponentialabbildung
public Quat mul(Quat o)                            // Hamilton-Produkt
public Quat conjugate()
public double dot(Quat o)
public double lengthSquared()
public Quat normalize()
public Vec3 rotate(Vec3 v)
public Vec3 inverseRotate(Vec3 v)
public Quat integrate(Vec3 angularVelocity, double dt)
public Quat nlerp(Quat target, double t)
public Mat3 toMat3()
public boolean isFinite()
```

### `Mat3`
```java
public record Mat3(double m00, double m01, double m02, double m10, double m11, double m12,
                   double m20, double m21, double m22)
public static final Mat3 IDENTITY
public static final Mat3 ZERO

public static Mat3 diagonal(double a, double b, double c)
public static Mat3 skew(Vec3 v)
public static Mat3 worldTensor(Quat orientation, Mat3 localTensor)   // R * I_local * R^T
public Mat3 mul(Mat3 o)
public Vec3 transform(Vec3 v)
public Mat3 transpose()
public Mat3 add(Mat3 o)
public Mat3 scale(double s)
public double determinant()
public Mat3 inverse()
public double trace()
public boolean isFinite()
```

### `KagayakiMath2D`
```java
public final class KagayakiMath2D {
    public static double sin(double x); public static double cos(double x)
    public static double atan(double x); public static double atan2(double y, double x)
    public static double cubicBezier(double p0, double p1, double p2, double p3, double t)
    public static Vec2 cubicBezier(Vec2 p0, Vec2 p1, Vec2 p2, Vec2 p3, double t, Vec2 out)
    public static double cubicBezierDerivative(double p0, double p1, double p2, double p3, double t)
    public static Vec2 quadraticBezier(Vec2 p0, Vec2 p1, Vec2 p2, double t, Vec2 out)
    public static double catmullRom(double p0, double p1, double p2, double p3, double t)
    public static Vec2 catmullRom(Vec2 p0, Vec2 p1, Vec2 p2, Vec2 p3, double t, Vec2 out)
    public static double hermite(double p0, double m0, double p1, double m1, double t)
    public static long hashSeed(); public static long hash(long h, double v); public static long hash(long h, Vec2 v)

    public static final class Vec2 { public double x, y; set, add, sub, scale, addScaled, dot, cross, lengthSquared, length, normalize, perp, lerp }
    public static final class Rotor2D { public double s, b; setAngle, identity, set, mul, normalize, angle, rotate, nlerp, integrate }
    public static final class Mat3x2 { public double m00, m01, m10, m11, tx, ty; identity, set, setTrs, mul, determinant, invert, transformPoint, transformVector }
    public static final class Kinematic2D { public final Vec2 position, velocity; public final Rotor2D rotation; public double angularVelocity, linearDamping; public void step(Vec2 acceleration, double angularAcceleration, double dt) }
}
```
Determinismus: nur IEEE-754-Grundoperationen, `Math.sqrt`/`Math.rint` (exakt spezifiziert), eigene fdlibm-Polynomkerne (Cody-Waite-Reduktion bis `|x| < 823549`, darüber `StrictMath`); kein FMA, keine `Math.sin`-Intrinsics.

### `SplitMix64` / `Pcg32` / `SeedNode`
```java
public final class SplitMix64 { public static final long GOLDEN_GAMMA; public SplitMix64(long seed); public static long mix64(long z); public long nextLong(); public long state() }
public final class Pcg32 { public Pcg32(long seed, long streamId); public int nextInt(); public int nextInt(int bound); public float nextFloat() }
public record SeedNode(Level level, long seed) {
    public static SeedNode world(long worldSeed)
    public SeedNode region(int rx, int rz); public SeedNode chunk(int cx, int cz); public SeedNode entity(long entityId)
    public long fork(long streamKey); public SplitMix64 splitMix(); public Pcg32 pcg32()
}
```
Kind-Seeds hängen nur von Eltern-Seed, Ebene und Schlüssel ab; Geschwister (Nachbarchunks, andere Entities) sind
bitgenau unabhängig.

### `JumpFloodSDF2D`
```java
public final class JumpFloodSDF2D {
    public static final String JFA_STEP_COMPUTE_GLSL;              // GLSL 430, rg32i-Ping-Pong
    public JumpFloodSDF2D(int width, int height)
    public int width(); public int height(); public int lastPassCount()
    public static int passCount(int width, int height)             // ceil(log2(max(w,h))) + 3
    public static int stepOfPass(int pass, int passes)             // 1, N/2, …, 1, 2, 1
    public float[] compute(byte[] mask, float[] out)               // außen +, innen −, Pixelmittelpunkte
    public static float[] exactSignedDistance(byte[] mask, int width, int height)
}
```

### `FixedPoint` (P0-Welle 20, #5023)
```java
public final class FixedPoint {
    public static final int FRACTION_BITS = 16, ONE = 1 << 16, HALF = ONE >> 1;
    public static int fromInt(int v); public static int ratio(int num, int den); public static int toIntFloor(int f)
    public static double toDouble(int f)   // nur Anzeige
    public static int add(int a, int b); sub; mul; div; sqrt(int a); clamp(int v, int min, int max)
}
```

### Splines & Bogenlänge (P1-Welle 1, #1040, #1041, #1643)
```java
public final class CentripetalSpline2D {
    public static final double CENTRIPETAL_ALPHA = 0.5;
    public static CentripetalSpline2D catmullRom(double[] xy); catmullRom(double[] xy, double alpha)
    public static CentripetalSpline2D hermite(double[] xy, double[] tangents)          // Knoten 0 … n-1
    public int pointCount(); public double knot(int i); domainStart(); domainEnd()
    public double[] point(double u, double[] out); derivative(double u, double[] out); public double speed(double u)
    public static double[] hermite(p0x, p0y, m0x, m0y, p1x, p1y, m1x, m1y, double t, double[] out)
}
public final class ArcLengthTable {
    public static final int GAUSS_POINTS = 16;
    public ArcLengthTable(DoubleUnaryOperator speed, double[] breakpoints, int subdivisions, int samples)
    public static double gaussLegendre16(DoubleUnaryOperator f, double a, double b)
    public double totalLength(); domainStart(); domainEnd(); public int sampleCount(); public double sampleParameter(int j)
    public double lengthAt(double u); public double parameterAt(double s)
}
public final class DollySpline {
    public static final int DEFAULT_SAMPLES = 256;
    public static DollySpline catmullRom(double[] points, int dimension, int samples)
    public static DollySpline hermite(double[] points, double[] tangents, int dimension, int samples)
    public int dimension(); public double length(); public ArcLengthTable arcLengthTable()
    public double parameterAtDistance(double s); positionAtDistance(double s, double[] out)
    public double[] directionAtDistance(double s, double[] out); positionAtParameter(double u, double[] out)
    public double speedAtParameter(double u)
}
```

### `SdfScene2D` (P1-Welle 1, #1444)
```java
public final class SdfScene2D {
    public SdfScene2D(Shape... shapes); public double distance(double x, double y)
    public static double smoothMin(double a, double b, double k)
    public sealed interface Shape { double distance(double x, double y); }
    record Circle(cx, cy, radius); record Box(cx, cy, halfWidth, halfHeight); record Capsule(ax, ay, bx, by, radius)
    final class Polygon(double... vertices); record QuadBezier(ax, ay, bx, by, cx, cy, thickness)
    record Union(a, b); record SmoothUnion(a, b, k); record Subtraction(a, b); record Intersection(a, b); record Morph(a, b, t)
}
```

### Deformation, Normalen & Skinning (P1-Welle 1, #1445, #1642)
```java
public final class DeformMath2D {        // DQ-Layout [c, s, dx, dy]
    public static final int DQ_STRIDE = 4;
    public static double[] fromRigid(double angle, double tx, double ty, double[] out, int offset)
    public static double[] blend(double[] dqs, double[] weights, int count, double[] out, int offset)
    public static double[] interpolate(double[] a, int aOff, double[] b, int bOff, double t, double[] out, int offset)
    public static double realNorm(double[] dq, int off); determinant(double[] dq, int off)
    public static double[] toMatrix(double[] dq, int off, double[] out6); transformPoint(dq, off, x, y, out)
    public static double[] bernsteinLattice(double[] grid, int cols, int rows, double u, double v, double[] out)
    public static double[] catmullRomLattice(double[] grid, int cols, int rows, double u, double v, double[] out)
}
public final class OctahedralNormals {
    public static final int BITS_PER_COMPONENT = 16;
    public static int encode(double x, double y, double z); public static double[] decode(int packed, double[] out, int off)
}
public final class DualQuatSkinning {     // Layout [qx, qy, qz, qw, dx, dy, dz, dw]
    public static final int STRIDE = 8;
    public static double[] fromRotationTranslation(qx, qy, qz, qw, tx, ty, tz, double[] out, int off)
    public static double[] fromAxisAngleAround(ax, ay, az, angle, px, py, pz, double[] out, int off)
    public static double[] blend(double[] dqs, double[] weights, int count, double[] out, int off)
    public static double[] transformPoint(double[] dq, int off, double x, double y, double z, double[] out)
}
```

### Batch-, Instancing-, Sampling- & Noise-Kerne (P1-Welle 1, #1451, #3435, #3448, #3649, #4447, #4448)
```java
public final class NativeMatrixBuffer {
    public static final int MATRIX_BYTES = 64, SPRITE_BYTES = 32;
    public static NativeMatrixBuffer wrap(ByteBuffer direct)        // setzt native Byte-Reihenfolge
    public NativeMatrixBuffer rebind(ByteBuffer direct); reset()
    public long capacity(); position()
    public NativeMatrixBuffer putMatrix(Matrix4fc m); public long putMatrices(Matrix4fc[] m, int offset, int count)
    public NativeMatrixBuffer putSprite(x, y, scaleX, scaleY, rotation, depth, int rgba, int layer)
    public float getFloat(long byteOffset)
}
public final class SimdParallelForBatcher {
    public static final int DEFAULT_CHUNK = 32_768;
    public SimdParallelForBatcher(); SimdParallelForBatcher(ForkJoinPool pool, int chunkSize); public int chunkSize()
    public void forEachChunk(int count, ChunkKernel kernel)
    public static void integrateVelocity(float[] v, float[] a, float dt, int from, int to)
    public static void integratePosition(float[] p, float[] v, float dt, int from, int to)
    public static void integrateEuler(float[] p, float[] v, float[] a, float dt, int from, int to)
    public static void integrateTransform2D(x, y, rot, vx, vy, omega, float dt, int from, int to)
    public void eulerStep3D(int count, px, py, pz, vx, vy, vz, ax, ay, az, float dt)
}
public final class SoaMatrix4Batch {
    public SoaMatrix4Batch(int size); public int size(); public float[] component(int column, int row)
    public SoaMatrix4Batch set(int i, Matrix4fc m); public Matrix4f get(int i, Matrix4f dest)
    public static void mul(SoaMatrix4Batch left, SoaMatrix4Batch right, SoaMatrix4Batch dest, int from, int to)
}
public final class SoaAabbBatch {
    public SoaAabbBatch(int size); public int size(); public SoaAabbBatch set(int i, x, y, vx, vy, hx, hy)
    public void update(float dt, int from, int to)
    public int overlapQuery(float qMinX, float qMinY, float qMaxX, float qMaxY, byte[] mask)
    public float minX(int i); minY(int i); maxX(int i); maxY(int i)
}
public final class PoissonDiscSampler {
    public static final int DEFAULT_CANDIDATES = 12;
    public PoissonDiscSampler(long seed, int candidates)
    public int sample2D(w, h, rMin, rMax, RadiusField2D field, int maxPoints, float[] outXy, float[] outRadius)
    public int sample3D(w, h, d, rMin, rMax, RadiusField3D field, int maxPoints, float[] outXyz, float[] outRadius)
}
public final class NoisePipeline {
    public enum Basis { VALUE, PERLIN, OPEN_SIMPLEX2, WORLEY }
    public static float evaluate(Basis b, long seed, double x, double y)
    public static float openSimplex2(long seed, double x, double y); perlin2(...); value2(...); worley2(...)
    public static float fbm(Basis b, long seed, double x, double y, int octaves, double lacunarity, float gain)
    public static float ridged(Basis b, long seed, double x, double y, int octaves, double lacunarity, float gain)
    public static float domainWarp(Basis b, long seed, double x, double y, int octaves, float strength)
    public static void fill(Basis b, long seed, float[] out, int w, int h, double x0, double y0, double step,
                            SimdParallelForBatcher batcher)
}
```
Messwerte (Apple M3, best-of-N, Harness `MathBench` in `src/test`, JMH bewusst nicht eingebunden): siehe Testausgaben
`#1451`/`#3435`/`#3649`/`#4447`/`#4448`; GPU-Pfad von `#1451` in `gpuTest/NativeMatrixBufferGpuTest`.
Zusätzlich JMH-Benchmark `src/jmh/java/de/swfdtf/math/SoaAabbBatchBenchmark` (`#3649`, `./gradlew jmhBench`).

## Architektur-Hinweise
- **Determinismus (`#3627`)**: `Vec3`/`Quat`/`Mat3` verwenden nie `Math.fma`, summieren in fester Reihenfolge und nutzen
  `StrictMath` für Trigonometrie; seit Java 17 gilt durchgängig `strictfp`-Semantik. Ergebnisse sind daher über
  Threads, JIT-Stufen und Plattformen bitidentisch.
