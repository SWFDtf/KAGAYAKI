# Package `de.swfdtf.math` — AGENT_CONTEXT

## Zweck des Pakets
Mathematische Kernprimitiven und Transformationsmodelle für KAGAYAKI: 2D-Vektoren, achsenparallele Rechtecke, Premultiplied-Alpha-konforme 4×4-Farbmatrizen, Easing-/Kubische-Bézier-Kurven, Ren'Py-kompatible 2D-Sprite-Transformationen (`Transform2D`), gedämpfte Screen-Shake-Oszillatoren sowie deterministische, FMA-freie `double`-Typen `Vec3`/`Quat`/`Mat3` für die Starrkörperphysik (`#3627`) sowie die allokationsfreie, plattformübergreifend bitreproduzierbare 2D-Schicht `KagayakiMath2D` (`#1027`) und die hierarchische Seed-Kaskade `SeedNode` mit `SplitMix64`/`Pcg32` (`#4426`) sowie der Jump-Flooding-SDF-Generator `JumpFloodSDF2D` (`#1427`).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine internen Paketabhängigkeiten (nutzt ausschließlich `java.util.*`).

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

## Architektur-Hinweise
- **Determinismus (`#3627`)**: `Vec3`/`Quat`/`Mat3` verwenden nie `Math.fma`, summieren in fester Reihenfolge und nutzen
  `StrictMath` für Trigonometrie; seit Java 17 gilt durchgängig `strictfp`-Semantik. Ergebnisse sind daher über
  Threads, JIT-Stufen und Plattformen bitidentisch.
