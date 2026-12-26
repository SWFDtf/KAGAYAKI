# `de.swfdtf.graphics`: FreeLookRig bis GraphicsRuntimeServices.ColorMatrixKeyframeTimeline

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `FreeLookRig`

```text
final class FreeLookRig
```

FreeLook-Orbitkamera mit drei Ringen (`#1660`): Radius, Höhe und Sichtfeld laufen als kubischer Hermite-Spline (C1-stetig) exakt durch den unteren, mittleren und oberen Ring.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FreeLookRig(FreeLookRig.Ring bottom, FreeLookRig.Ring middle, FreeLookRig.Ring top, double minPitch, double maxPitch)` | Erzeugt das Rig. | `bottom`: unterer Ring<br>`middle`: mittlerer Ring<br>`top`: oberer Ring<br>`minPitch`: Eingabe-Pitch des unteren Rings in Grad<br>`maxPitch`: Eingabe-Pitch des oberen Rings in Grad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FreeLookRig.Ring ringAt(double pitchDegrees)` | Interpoliert den Ring zu einem Pitch. | `pitchDegrees`: Eingabe-Pitch (wird geklemmt) | interpolierter Ring | – |
| `VirtualCamera.State state(Vec3 target, double yawDegrees, double pitchDegrees)` | Berechnet den Kamerazustand: Blick auf das Ziel. | `target`: Zielpunkt<br>`yawDegrees`: Umlaufwinkel<br>`pitchDegrees`: Eingabe-Pitch | Zustand | – |

## `FreeLookRig.Ring`

```text
static final record FreeLookRig.Ring
```

Ein Orbitalring.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radius` | `double` | waagrechter Abstand zum Ziel |
| `height` | `double` | Höhe über dem Ziel |
| `fovDegrees` | `double` | vertikales Sichtfeld |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ring(double radius, double height, double fovDegrees)` | Validiert den Ring. | `radius`: Radius<br>`height`: Höhe<br>`fovDegrees`: Sichtfeld | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double radius()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `double fovDegrees()` | – | – | – | – |

## `FrontToBackSorter`

```text
final class FrontToBackSorter
```

Sortierung für den Depth-Prepass (`#1507`): opake Meshes von vorn nach hinten (Early-Z verwirft die verdeckten Fragmente), danach transparente von hinten nach vorn. Größere Tiefe liegt weiter hinten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> List<T> sort(List<T> items, ToDoubleFunction<? super T> depth, Predicate<? super T> opaque)` | Sortiert stabil in Zeichenreihenfolge. | `items`: Meshes<br>`depth`: Tiefe je Mesh<br>`opaque`: ob das Mesh vollständig deckt | neue Liste | – |

## `FrostedGlassPass`

```text
final class FrostedGlassPass implements AutoCloseable
```

Milchglas hinter Modals und HUD-Karten (`#1912`): vier Dual-Kawase-Pässe (zweimal hinab, zweimal hinauf), der letzte zeichnet nur das abgerundete, getönte Rechteck in das Ziel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrostedGlassPass(int width, int height)` | Legt die halbe und viertel Stufe an. | `width`: Breite von Bühnentextur und Ziel<br>`height`: Höhe von Bühnentextur und Ziel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int stageTexture, int targetFbo, float x, float y, float w, float h, float radius, float[] tint)` | Zeichnet eine Glasfläche über die Bühne. Blending ist danach aus. | `stageTexture`: Bühne mit `LINEAR`-Filter<br>`targetFbo`: Ziel in voller Größe (nicht die Bühnentextur selbst)<br>`x`: linke Kante in Pixeln<br>`y`: obere Kante in Pixeln (von oben gezählt)<br>`w`: Breite der Fläche<br>`h`: Höhe der Fläche<br>`radius`: Eckenradius<br>`tint`: Tönung `r,g,b,a`; `a` ist ihr Anteil | – | – |
| `void close()` | – | – | – | – |

## `FroxelVolumetricFog`

```text
final class FroxelVolumetricFog
```

Froxel-basiertes Volumetric-Fog-Raymarching mit temporaler Reprojektion (`#1634`). Das Sichtvolumen wird in ein `{@value #GRID_X}`×`{@value #GRID_Y}`×`{@value #GRID_Z}`-Froxel-Gitter zerlegt (Bildschirm-x/y, exponentiell verteilte Tiefenscheiben zwischen `near` und `far`). Je Frame laufen drei Schritte: • Inject: je Froxel wird die gestreute Strahldichte `σs·Σ Lᵢ·HG(cosθ, g)` aus Direkt-, Punkt- und Spotlichtern berechnet (Henyey-Greenstein-Phasenfunktion, `henyeyGreenstein`). Die Abtastposition wird pro Frame per Halton-Jitter verschoben; das Ergebnis wird mit dem per Kamerabewegung reprojizierten Vorframe exponentiell gemittelt (Temporal-EMA). • Integrate: je Bildschirmspalte wird von vorn nach hinten integriert (`S·(1−e^{−σt·dl})/σt`, Transmission `T`); Ergebnis je Scheibe = Streuung und Transmission bis zur Scheibenmitte. • Composite: trilineares Auslesen bei der Szenentiefe: `Farbe·T + Streuung`. Die statischen Methoden sind die CPU-Referenz; `GlPass` führt dieselben Schritte in OpenGL 4.1 aus (geschichtetes Rendern in 3D-Texturen per Geometry-Shader, `RGBA16F`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GRID_X` | `int` | `160` | Froxel in Bildschirm-x-Richtung. |
| `GRID_Y` | `int` | `90` | Froxel in Bildschirm-y-Richtung. |
| `GRID_Z` | `int` | `64` | Tiefenscheiben. |
| `MAX_POINT_LIGHTS` | `int` | `4` | Maximale Anzahl Punktlichter. |
| `MAX_SPOT_LIGHTS` | `int` | `4` | Maximale Anzahl Spotlichter. |
| `SLICES_PER_PASS` | `int` | `7` | Scheiben, die ein Integrations-Durchlauf berechnet (Ausgabepuffer 0..6, Puffer 7 trägt den Carry). |
| `INJECT_FRAGMENT_GLSL` | `String` | `"#version 330 core const vec3 GRID = vec3(160.0, 90.0, 64.0); const float PI = 3.14159265358979; uniform sampler3D uHistory; uniform vec3 uCamPos; uniform vec3 uCamFwd; uniform vec3 uCamRight; uniform vec3 uCamUp; uniform vec2 uTanHalf; uniform vec3 uPrevPos; uniform vec3 uPrevFwd; uniform vec3 uPrevRight; uniform vec3 uPrevUp; uniform vec2 uPrevTanHalf; uniform float uNear; uniform float uFar; uniform float uAlpha; uniform vec3 uJitter; uniform int uNoise; uniform float uSigmaT; uniform float uAlbedo; uniform float uG; uniform vec4 uDirToLight; uniform vec4 uDirColor; uniform int uPointCount; uniform vec4 uPointPos[4]; uniform vec4 uPointColor[4]; uniform int uSpotCount; uniform vec4 uSpotPos[4]; uniform vec4 uSpotDir[4]; uniform vec4 uSpotColor[4]; uniform int uShadowSpot; uniform sampler2DShadow uSpotShadow; uniform mat4 uSpotShadowMatrix; uniform int uFogCount; uniform mat4 uFogWorldToLocal[4]; uniform vec4 uFogHalf[4]; uniform float uFogDensity[4]; flat in int gSlice; out vec4 fragColor; float hg(float c, float g) { float d = 1.0 + g * g - 2.0 * g * c; return (1.0 - g * g) / (4.0 * PI * d * sqrt(d) ); } float window(float d, float r) { float q = clamp(1.0 - pow(d / r, 4.0), 0.0, 1.0); return q * q / (1.0 + d * d); } float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); } void main() { vec3 base = vec3(floor(gl_FragCoord.xy), float(gSlice)); vec3 f = base + 0.5 + uJitter; if (uNoise != 0) { f.z += hash(gl_FragCoord.xy + vec2(float(gSlice) * 0.37, uJitter.z * 91.0)) - 0.5; } vec2 ndc = f.xy / GRID.xy * 2.0 - 1.0; float z = uNear * pow(uFar / uNear, f.z / GRID.z); vec3 dirRaw = uCamFwd + uCamRight * (ndc.x * uTanHalf.x) + uCamUp * (ndc.y * uTanHalf.y); vec3 p = uCamPos + dirRaw * z; vec3 v = normalize(dirRaw); vec3 radiance = vec3(0.0); radiance += uDirColor.rgb * hg(dot(uDirToLight.xyz, v), uG); for (int i = 0; i < uPointCount; ++i) { vec3 l = uPointPos[i].xyz - p; float d = length(l); radiance += uPointColor[i].rgb * window(d, uPointPos[i].w) * hg(dot(l / d, v), uG); } for (int i = 0; i < uSpotCount; ++i) { vec3 l = uSpotPos[i].xyz - p; float d = length(l); vec3 ln = l / d; float cone = smoothstep(uSpotDir[i].w, uSpotColor[i].w, dot(-ln, uSpotDir[i].xyz)); if (uShadowSpot == i + 1) { vec4 sc = uSpotShadowMatrix * vec4(p, 1.0); if (sc.w > 0.0) { cone *= textureLod(uSpotShadow, sc.xyz / sc.w * 0.5 + 0.5, 0.0); } } radiance += uSpotColor[i].rgb * window(d, uSpotPos[i].w) * cone * hg(dot(ln, v), uG); } float sigma = uSigmaT; for (int i = 0; i < uFogCount; ++i) { vec3 q = uFogHalf[i].xyz - abs((uFogWorldToLocal[i] * vec4(p, 1.0)).xyz); float inside = min(q.x, min(q.y, q.z)); if (inside > 0.0) { sigma += uFogDensity[i] * smoothstep(0.0, uFogHalf[i].w, inside); } } vec4 cur = vec4(radiance * sigma * uAlbedo, sigma); float valid = 0.0; vec3 uvw = vec3(0.0); if (uAlpha > 0.0) { vec3 c = base + 0.5; vec2 cn = c.xy / GRID.xy * 2.0 - 1.0; float cz = uNear * pow(uFar / uNear, c.z / GRID.z); vec3 center = uCamPos + (uCamFwd + uCamRight * (cn.x * uTanHalf.x) + uCamUp * (cn.y * uTanHalf.y)) * cz; vec3 rel = center - uPrevPos; float pz = dot(rel, uPrevFwd); if (pz > uNear * 0.5) { vec2 pn = vec2(dot(rel, uPrevRight) / (pz * uPrevTanHalf.x), dot(rel, uPrevUp) / (pz * uPrevTanHalf.y)); uvw = vec3(pn * 0.5 + 0.5, log(pz / uNear) / log(uFar / uNear)); if (all(greaterThanEqual(uvw, vec3(0.0))) && all(lessThanEqual(uvw, vec3(1.0)))) { valid = 1.0; } } } vec4 hist = valid > 0.0 ? textureLod(uHistory, uvw, 0.0) : cur; fragColor = mix(cur, hist, uAlpha * valid); } "` | GLSL-330-Fragment-Shader des Inject-Schritts (Licht, HG-Phase, Jitter, Temporal-EMA). |
| `INTEGRATE_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler3D uInject; uniform sampler2D uCarry; uniform vec2 uTanHalf; uniform float uNear; uniform float uFar; uniform int uStart; layout(location = 0) out vec4 outSlice[7]; layout(location = 7) out vec4 outCarry; void main() { ivec2 xy = ivec2(gl_FragCoord.xy); vec2 ndc = (vec2(xy) + 0.5) / vec2(160.0, 90.0) * 2.0 - 1.0; float rs = length(vec3(ndc * uTanHalf, 1.0)); float stepLog = log(uFar / uNear) / 64.0; vec4 state = uStart == 0 ? vec4(0.0, 0.0, 0.0, 1.0) : texelFetch(uCarry, xy, 0); for (int i = 0; i < 7; ++i) { int k = uStart + i; if (k >= 64) { outSlice[i] = vec4(0.0); continue; } float z0 = uNear * exp(stepLog * float(k)); float zc = uNear * exp(stepLog * (float(k) + 0.5)); float z1 = uNear * exp(stepLog * float(k + 1)); vec4 s = texelFetch(uInject, ivec3(xy, k), 0); float trHalf = exp(-s.a * (zc - z0) * rs); float trFull = exp(-s.a * (z1 - z0) * rs); float inv = s.a > 1e-6 ? 1.0 / s.a : 0.0; vec3 half3 = s.a > 1e-6 ? s.rgb * (1.0 - trHalf) * inv : s.rgb * (zc - z0) * rs; vec3 full3 = s.a > 1e-6 ? s.rgb * (1.0 - trFull) * inv : s.rgb * (z1 - z0) * rs; outSlice[i] = vec4(state.rgb + state.a * half3, state.a * trHalf); state = vec4(state.rgb + state.a * full3, state.a * trFull); } outCarry = state; } "` | GLSL-330-Fragment-Shader des Integrations-Schritts (Front-to-back je Bildschirmspalte). Ein Durchlauf bearbeitet `{@value #SLICES_PER_PASS}` Scheiben (ein Ausgabepuffer je Scheibe) und reicht Streuung und Transmission am Ende der letzten Scheibe als „Carry“ an den nächsten Durchlauf weiter. |
| `COMPOSITE_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler3D uAccum; uniform vec2 uViewport; uniform float uNear; uniform float uFar; uniform float uSceneDepth; uniform vec3 uSceneColor; uniform float uDither; out vec4 fragColor; float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); } void main() { vec2 uv = gl_FragCoord.xy / uViewport; float w = clamp(log(uSceneDepth / uNear) / log(uFar / uNear), 0.0, 1.0); w += (hash(gl_FragCoord.xy) - 0.5) / 64.0 * uDither; vec4 a = texture(uAccum, vec3(uv, clamp(w, 0.0, 1.0))); fragColor = vec4(uSceneColor * a.a + a.rgb, 1.0); } "` | GLSL-330-Fragment-Shader des Composite-Schritts (trilineares Auslesen bei der Szenentiefe). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double henyeyGreenstein(double cosTheta, double g)` | Henyey-Greenstein-Phasenfunktion (über die Kugel auf 1 normiert). | `cosTheta`: Kosinus des Streuwinkels zwischen Lichtrichtung zum Licht und Blickrichtung<br>`g`: Anisotropie | Phasenwert je Steradiant | – |
| `static double sliceDepth(FroxelVolumetricFog.Camera cam, double slice)` | Berechnet die View-Tiefe einer (gebrochenen) Scheibenkante: `near·(far/near)^(k/Z)`. | `cam`: Kamera<br>`slice`: gebrochener Scheibenindex (Zentrum der Scheibe `i` ist `i + 0.5`) | View-Tiefe | – |
| `static double sliceOf(FroxelVolumetricFog.Camera cam, double depth)` | Rechnet eine View-Tiefe in den gebrochenen Scheibenindex um. | `cam`: Kamera<br>`depth`: View-Tiefe | gebrochener Scheibenindex | – |
| `static Vec3 froxelWorld(FroxelVolumetricFog.Camera cam, double fx, double fy, double fz)` | Berechnet die Weltposition eines (gebrochenen) Froxel-Koordinatentripels. | `cam`: Kamera<br>`fx`: Froxel-x (Zentrum von Froxel `i` ist `i + 0.5`)<br>`fy`: Froxel-y<br>`fz`: Froxel-z | Weltposition | – |
| `static double[] project(FroxelVolumetricFog.Camera cam, Vec3 p)` | Projiziert eine Weltposition auf gebrochene Froxel-Koordinaten. | `cam`: Kamera<br>`p`: Weltposition | `{fx, fy, fz}` oder `null`, wenn der Punkt hinter der halben Near-Ebene liegt | – |
| `static double[] jitter(int frame)` | Berechnet die Jitter-Verschiebung eines Frames in Froxel-Einheiten (Halton 2, 3, 5). | `frame`: Bildzähler | `{jx, jy, jz}` jeweils in `(-0.5, 0.5)` | – |
| `static double[] inscatter(FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, Vec3 p, Vec3 view)` | Berechnet die gestreute Strahldichte `σs·Σ Lᵢ·Phase` an einem Punkt. | `medium`: Medium<br>`lights`: Lichter<br>`p`: Weltposition<br>`view`: normierte Blickrichtung (von der Kamera zum Punkt) | RGB-Strahldichte je Meter | – |
| `static float[] inject(FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, double[] jitter)` | Inject-Schritt auf der CPU (ohne Temporal-EMA). | `cam`: Kamera<br>`medium`: Medium<br>`lights`: Lichter<br>`jitter`: Jitter in Froxel-Einheiten (`{jx, jy, jz}`) | `GRID_Z·GRID_Y·GRID_X·4` Floats (`σs·L` als RGB, `σt` als Alpha), Scheibe-major | – |
| `static float[] temporal(float[] current, float[] history, FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Camera prevCam, double alpha)` | Temporal-EMA auf der CPU: mischt `current` mit dem auf die aktuelle Kamera reprojizierten Vorframe. Punkte, die im Vorframe außerhalb des Gitters lagen, behalten den aktuellen Wert. | `current`: Inject-Ergebnis dieses Frames<br>`history`: EMA-Ergebnis des Vorframes<br>`cam`: aktuelle Kamera<br>`prevCam`: Kamera des Vorframes<br>`alpha`: Historiengewicht `0..1` | gemischtes Volumen | – |
| `static double[] trilinear(float[] volume, double fx, double fy, double fz)` | Trilineare Abtastung wie `GL_LINEAR` mit Klemmung am Rand. | `volume`: Volumen (RGBA, Scheibe-major)<br>`fx`: Froxel-x (gebrochen, Zentrum = `i + 0.5`)<br>`fy`: Froxel-y<br>`fz`: Froxel-z | RGBA | – |
| `static float[] integrate(float[] injected, FroxelVolumetricFog.Camera cam)` | Integrations-Schritt auf der CPU (gleiche Formel wie der Shader). | `injected`: Inject-Volumen<br>`cam`: Kamera | `RGBA`-Volumen: Streuung bis zur Scheibenmitte (RGB) und Transmission (A) | – |
| `static double[] referenceRay(FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, double ndcX, double ndcY, double depth, int steps)` | Referenz-Raymarching ohne Gitter: integriert Streuung und Transmission entlang eines Bildschirmstrahls bis zu einer Szenentiefe mit sehr feiner Schrittweite. | `cam`: Kamera<br>`medium`: Medium<br>`lights`: Lichter<br>`ndcX`: Bildschirm-x in `[-1, 1]`<br>`ndcY`: Bildschirm-y in `[-1, 1]`<br>`depth`: Szenentiefe (View-Z)<br>`steps`: Anzahl der Schritte | `{r, g, b, Transmission}` | – |

## `FroxelVolumetricFog.Camera`

```text
static final record FroxelVolumetricFog.Camera
```

Kamera des Froxel-Gitters (perspektivisch).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Kameraposition |
| `forward` | `Vec3` | Blickrichtung (normiert) |
| `right` | `Vec3` | Rechtsachse (normiert) |
| `up` | `Vec3` | Hochachse (normiert) |
| `tanHalfX` | `double` | Tangens des halben horizontalen Sichtfelds |
| `tanHalfY` | `double` | Tangens des halben vertikalen Sichtfelds |
| `near` | `double` | Near-Tiefe (erste Scheibenkante) |
| `far` | `double` | Far-Tiefe (letzte Scheibenkante) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera(Vec3 position, Vec3 forward, Vec3 right, Vec3 up, double tanHalfX, double tanHalfY, double near, double far)` | – | `position`<br>`forward`<br>`right`<br>`up`<br>`tanHalfX`<br>`tanHalfY`<br>`near`<br>`far` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FroxelVolumetricFog.Camera lookAt(Vec3 eye, Vec3 target, double fovYDeg, double aspect, double near, double far)` | Erzeugt eine Kamera mit Blick von `eye` auf `target`. | `eye`: Position<br>`target`: Blickziel<br>`fovYDeg`: vertikales Sichtfeld in Grad<br>`aspect`: Seitenverhältnis<br>`near`: Near-Tiefe<br>`far`: Far-Tiefe | Kamera | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 forward()` | – | – | – | – |
| `Vec3 right()` | – | – | – | – |
| `Vec3 up()` | – | – | – | – |
| `double tanHalfX()` | – | – | – | – |
| `double tanHalfY()` | – | – | – | – |
| `double near()` | – | – | – | – |
| `double far()` | – | – | – | – |

## `FroxelVolumetricFog.DirectionalLight`

```text
static final record FroxelVolumetricFog.DirectionalLight
```

Richtungslicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `toLight` | `Vec3` | Richtung zum Licht (normiert) |
| `color` | `Vec3` | Strahldichte (RGB) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DirectionalLight(Vec3 toLight, Vec3 color)` | – | `toLight`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 toLight()` | – | – | – | – |
| `Vec3 color()` | – | – | – | – |

## `FroxelVolumetricFog.GlPass`

```text
static final class FroxelVolumetricFog.GlPass implements AutoCloseable
```

GPU-Ausführung (verlangt einen aktuellen OpenGL-4.1-Kontext): drei Pässe in `RGBA16F`-3D-Texturen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader, 3D-Texturen und geschichtete Framebuffer an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSpotShadow(int spotIndex, int depthTexture, float[] worldToShadow)` | Verbindet ein Spotlicht mit seiner Shadow-Map (`#1674`). | `spotIndex`: Index in `Lights#spots()` oder `-1` zum Abschalten<br>`depthTexture`: Tiefentextur aus Sicht des Spots<br>`worldToShadow`: spaltenweise View-Projection-Matrix des Spots | – | – |
| `void setLocalVolumes(List<LocalFogVolume> localVolumes)` | Setzt lokale Bodennebel-Volumen (`#1675`, höchstens 4). | `localVolumes`: Volumen | – | – |
| `void inject(FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, double[] jitter, boolean noise, double alpha)` | Inject-Pass mit Temporal-EMA. Das Historiengewicht wird nur genutzt, wenn bereits ein Vorframe existiert. | `cam`: aktuelle Kamera<br>`medium`: Medium<br>`lights`: Lichter<br>`jitter`: Jitter in Froxel-Einheiten<br>`noise`: `true` für zusätzliches Rauschen je Froxel (verteilt Bandenbildung, per EMA geglättet)<br>`alpha`: Historiengewicht `0..1` (0 = keine temporale Glättung) | – | – |
| `void integrate(FroxelVolumetricFog.Camera cam)` | Integrations-Pass über das zuletzt injizierte Volumen. | `cam`: Kamera | – | – |
| `void composite(FroxelVolumetricFog.Camera cam, int targetFbo, int width, int height, double sceneDepth, float[] sceneColor, double dither)` | Composite-Pass: liest das integrierte Volumen bei einer konstanten Szenentiefe aus. | `cam`: Kamera<br>`targetFbo`: Ziel-FBO (Gleitkomma-Farbe)<br>`width`: Breite des Ziels<br>`height`: Höhe des Ziels<br>`sceneDepth`: Szenentiefe (View-Z), z. B. Abstand einer Rückwand<br>`sceneColor`: RGB-Farbe der Szene hinter dem Nebel<br>`dither`: Stärke des Tiefen-Ditherings (`0` = aus, `1` = ±½ Scheibe) | – | – |
| `float[] readInject()` | Liest das injizierte Volumen (nach dem letzten `inject`) in den Host-Speicher. | – | RGBA-Floats, Scheibe-major | – |
| `float[] readAccum()` | Liest das integrierte Volumen in den Host-Speicher. | – | RGBA-Floats, Scheibe-major | – |
| `void resetHistory()` | Verwirft die Historie (z. B. nach Kameraschnitt). | – | – | – |
| `void close()` | – | – | – | – |

## `FroxelVolumetricFog.Lights`

```text
static final record FroxelVolumetricFog.Lights
```

Alle Lichter einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `directional` | `FroxelVolumetricFog.DirectionalLight` | Richtungslicht oder `null` |
| `points` | `List<FroxelVolumetricFog.PointLight>` | Punktlichter (höchstens `{@value #MAX_POINT_LIGHTS}`) |
| `spots` | `List<FroxelVolumetricFog.SpotLight>` | Spotlichter (höchstens `{@value #MAX_SPOT_LIGHTS}`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lights(FroxelVolumetricFog.DirectionalLight directional, List<FroxelVolumetricFog.PointLight> points, List<FroxelVolumetricFog.SpotLight> spots)` | – | `directional`<br>`points`<br>`spots` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FroxelVolumetricFog.DirectionalLight directional()` | – | – | – | – |
| `List<FroxelVolumetricFog.PointLight> points()` | – | – | – | – |
| `List<FroxelVolumetricFog.SpotLight> spots()` | – | – | – | – |

## `FroxelVolumetricFog.Medium`

```text
static final record FroxelVolumetricFog.Medium
```

Streuendes Medium.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sigmaT` | `double` | Extinktionskoeffizient je Meter |
| `albedo` | `double` | Anteil der Extinktion, der gestreut wird (`0..1`) |
| `g` | `double` | Henyey-Greenstein-Anisotropie (`-1..1`, positiv = vorwärts) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Medium(double sigmaT, double albedo, double g)` | – | `sigmaT`<br>`albedo`<br>`g` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double sigmaT()` | – | – | – | – |
| `double albedo()` | – | – | – | – |
| `double g()` | – | – | – | – |

## `FroxelVolumetricFog.PointLight`

```text
static final record FroxelVolumetricFog.PointLight
```

Punktlicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Position |
| `color` | `Vec3` | Intensität (RGB) |
| `range` | `double` | Reichweite (Fensterfunktion) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointLight(Vec3 position, Vec3 color, double range)` | – | `position`<br>`color`<br>`range` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 color()` | – | – | – | – |
| `double range()` | – | – | – | – |

## `FroxelVolumetricFog.SpotLight`

```text
static final record FroxelVolumetricFog.SpotLight
```

Spotlicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Position |
| `direction` | `Vec3` | Zielrichtung des Kegels (normiert) |
| `color` | `Vec3` | Intensität (RGB) |
| `range` | `double` | Reichweite |
| `cosInner` | `double` | Kosinus des inneren Kegelwinkels (volle Helligkeit) |
| `cosOuter` | `double` | Kosinus des äußeren Kegelwinkels (Helligkeit 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpotLight(Vec3 position, Vec3 direction, Vec3 color, double range, double cosInner, double cosOuter)` | – | `position`<br>`direction`<br>`color`<br>`range`<br>`cosInner`<br>`cosOuter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 direction()` | – | – | – | – |
| `Vec3 color()` | – | – | – | – |
| `double range()` | – | – | – | – |
| `double cosInner()` | – | – | – | – |
| `double cosOuter()` | – | – | – | – |

## `FullBodyIkSolver`

```text
final class FullBodyIkSolver
```

Iterativer Ganzkörper-IK-Solver (`#4834`) mit Effektoren für Hände, Füße, Kopf und Becken. Je Iteration: (1) Jacobian-Transpose über Arm-, Wirbelsäulen- und Beckenrotationen für Hand- und Kopfziele, (2) Verschieben des Beckens, sodass die horizontale Schwerpunktlage erhalten bleibt (oder zum Beckenziel), (3) analytische Zwei-Gelenk-IK der Beine, damit die Füße stehen bleiben. Geändert werden nur Rotationen und die Beckentranslation, Bone-Längen bleiben dadurch erhalten. Liegt ein Handziel in Armreichweite, bleibt der Rumpf in Ruhe; erst darüber hinaus beugt er sich mit, begrenzt je Gelenk (Standard: Wirbelsäule 35°, Becken 45°).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FullBodyIkSolver(SkeletonAsset skeleton, Map<FullBodyIkSolver.Effector, String> effectorBones)` | Erstellt den Solver. | `skeleton`: Skelett; unter Händen und Füßen werden je zwei Vorfahren als Gliedmaße verwendet<br>`effectorBones`: Bone-Name je Effektor (alle sechs) | `IllegalArgumentException`: bei fehlenden oder unbekannten Bones |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTarget(FullBodyIkSolver.Effector effector, Vector3f target)` | Setzt ein Ziel im Modellraum. Füße ohne Ziel bleiben an ihrer Ausgangsposition. | `effector`: Effektor<br>`target`: Zielposition | – | – |
| `void clearTarget(FullBodyIkSolver.Effector effector)` | Entfernt ein Ziel. | `effector`: Effektor | – | – |
| `void setJointLimit(String bone, float maxAngle)` | Setzt die Grenze eines Gelenks gegenüber der Eingangspose. | `bone`: Bone-Name<br>`maxAngle`: Winkel in Radiant | – | – |
| `void setMass(String bone, float mass)` | Setzt die Masse eines Bones für die Schwerpunktberechnung (Standard 1). | `bone`: Bone-Name<br>`mass`: Masse | – | – |
| `void setCenterOfMassWeight(float weight)` | Setzt die Stärke der Schwerpunkt-Erhaltung. | `weight`: 0 = aus, 1 = voll | – | – |
| `Vector3f centerOfMass(PoseBuffer pose, int poseIndex)` | Berechnet den Massenschwerpunkt einer Pose. | `pose`: Pose<br>`poseIndex`: Posenindex | Schwerpunkt im Modellraum | – |
| `float solve(PoseBuffer pose, int poseIndex)` | Löst die IK ausgehend von der übergebenen Pose. | `pose`: Pose (Rotationen und Beckentranslation werden geändert)<br>`poseIndex`: Posenindex | größter Restabstand der Hand-, Kopf- und Fußziele | – |

## `FullBodyIkSolver.Effector`

```text
static final enum FullBodyIkSolver.Effector
```

Effektoren des Solvers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_HAND` | Linke Hand. |
| `RIGHT_HAND` | Rechte Hand. |
| `LEFT_FOOT` | Linker Fuß. |
| `RIGHT_FOOT` | Rechter Fuß. |
| `HEAD` | Kopf. |
| `PELVIS` | Becken. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FullBodyIkSolver.Effector[] values()` | – | – | – | – |
| `static FullBodyIkSolver.Effector valueOf(String name)` | – | `name` | – | – |

## `FxBundleArchive`

```text
final class FxBundleArchive
```

Portables Post-FX-Paket im Format `.kfx` (#1566): ZIP-Container mit GLSL-Shadern, LUTs, Noise-Texturen und RenderGraph-Metadaten. Jedes Paket enthält eine Manifest-Datei `{@value #MANIFEST}` mit SHA-256-Prüfsummen aller übrigen Einträge. Beim Laden wird jeder Eintrag gegen das Manifest geprüft. Fehlt ein Eintrag, ist er verändert oder kommt ein unbekannter Eintrag hinzu, wird das Paket mit dem Diagnosecode `{@value #DIAGNOSTIC_CODE}` abgelehnt. Die Prüfsummen erkennen Manipulation, sind aber keine kryptografische Signatur mit Schlüssel.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIAGNOSTIC_CODE` | `String` | `"KGY-FX-403"` | Diagnosecode für ein manipuliertes oder unvollständiges Paket. |
| `MANIFEST` | `String` | `"MANIFEST.SHA256"` | Name der Manifest-Datei innerhalb des Pakets. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void write(Path target, Map<String, byte[]> entries)` | Schreibt ein Paket mit den übergebenen Einträgen und einem Manifest mit deren SHA-256-Prüfsummen. | `target`: Zieldatei, wird überschrieben<br>`entries`: Einträge als Pfad im Paket und Inhalt; Pfade ohne `..` und ohne führenden Schrägstrich | – | `IOException`: bei Schreibfehlern<br>`IllegalArgumentException`: bei ungültigen Eintragsnamen oder zu vielen Einträgen |
| `static Map<String, byte[]> read(Path source)` | Liest ein Paket und prüft jeden Eintrag gegen das Manifest. | `source`: Paketdatei | Einträge ohne Manifest | `IOException`: bei Lesefehlern<br>`IllegalStateException`: mit Diagnosecode `{@value #DIAGNOSTIC_CODE}`, wenn die Prüfung fehlschlägt |

## `GaussianSplat2D`

```text
final class GaussianSplat2D
```

Anisotroper 2D-Gauß-Splat-Datensatz (`#1609`). Jeder Splat ist eine gedrehte Gauß-Ellipse mit Mittelpunkt, Halbachsen, Drehwinkel, Tiefe und Deckkraft. Die Klasse bietet Gewichtsauswertung, Tiefensortierung nach hinten vorne und eine Rückwärts-Komposition an einem Pixel. Ein GPU-Renderer ist nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GaussianSplat2D(int count)` | Erstellt einen leeren Datensatz mit fester Splat-Anzahl. | `count`: Anzahl Splats (&gt; 0) | `IllegalArgumentException`: bei einer Anzahl &lt;= 0 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(int index, double cx, double cy, double sMajor, double sMinor, double rotation, double z, double alpha)` | Setzt die Eigenschaften eines Splats. | `index`: Index des Splats<br>`cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`sMajor`: Standardabweichung entlang der Hauptachse (&gt; 0)<br>`sMinor`: Standardabweichung entlang der Nebenachse (&gt; 0)<br>`rotation`: Drehwinkel der Hauptachse in Radiant<br>`z`: Tiefe, größere Werte liegen weiter hinten<br>`alpha`: Deckkraft in \[0, 1\] | – | `IllegalArgumentException`: bei ungültigen Achsen oder Deckkraft<br>`IndexOutOfBoundsException`: bei ungültigem Index |
| `int count()` | Anzahl Splats. | – | Anzahl | – |
| `double weightAt(int index, double px, double py)` | Gauß-Gewicht eines Splats an einem Punkt, im Bereich (0, 1\], 1 im Mittelpunkt. | `index`: Index des Splats<br>`px`: Punkt x<br>`py`: Punkt y | Gewicht des Splats am Punkt | – |
| `int[] sortedBackToFront()` | Indizes aller Splats, sortiert von hinten nach vorne (größte Tiefe zuerst). | – | sortierte Indizes, neues Array | – |
| `double compositeAt(double px, double py)` | Komponiert alle Splats an einem Pixel nach dem Over-Operator, von hinten nach vorne. | `px`: Pixel x<br>`py`: Pixel y | akkumulierte Deckkraft in \[0, 1\] | – |

## `GBufferPacking`

```text
final class GBufferPacking
```

G-Buffer-Layout des Deferred-Hybrid-Pfads (`#1631`): Albedo, Oktaeder-Normale, Roughness/Metallic/AO und Emissive in drei Renderzielen. Renderziele Ziel Format Inhalt `RT0` `RGB10_A2` `albedo.rgb` (10 Bit), Alpha = Shading-Modell `RT1` `RGBA16F` Oktaeder-Normale `xy`, Roughness, Metallic `RT2` `RGBA16F` `emissive.rgb` (HDR), AO Die Position wird nicht gespeichert, sondern aus der Tiefe rekonstruiert. `pack`/`unpack` bilden die Quantisierung der Ziele nach (10-Bit-UNORM bzw. Halbfloat) und sind die CPU-Referenz des Shader-Layouts (`GLSL`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGET_FORMATS` | `GpuTextureFormat[]` | – | Formate der drei Renderziele. |
| `SHADING_MODEL_LIT` | `int` | `3` | Shading-Modell im 2-Bit-Alpha von `RT0`: Standard-PBR. |
| `PACKED_FLOATS` | `int` | `12` | Anzahl der Floats von `pack`: 3 Ziele × 4 Kanäle. |
| `GLSL` | `String` | `"vec2 octSignNotZero(vec2 v) { return vec2(v.x >= 0.0 ? 1.0 : -1.0, v.y >= 0.0 ? 1.0 : -1.0); } vec2 octEncode(vec3 n) { vec2 p = n.xy / (abs(n.x) + abs(n.y) + abs(n.z)); return n.z <= 0.0 ? (1.0 - abs(p.yx)) * octSignNotZero(p) : p; } vec3 octDecode(vec2 e) { vec3 n = vec3(e.xy, 1.0 - abs(e.x) - abs(e.y)); if (n.z < 0.0) { n.xy = (1.0 - abs(n.yx)) * octSignNotZero(n.xy); } return normalize(n); } "` | GLSL-Baustein: `vec2 octEncode(vec3)` und `vec3 octDecode(vec2)` (Oktaeder-Abbildung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int bytesPerPixel()` | Liefert die Bytes je Pixel der drei Ziele (ohne Tiefe). | – | Bytes je Pixel | – |
| `static float[] encodeOctahedral(float[] n)` | Kodiert eine Einheitsnormale als Oktaeder-Koordinate in `[-1, 1]²`. | `n`: Einheitsnormale `(x, y, z)` | Oktaeder-Koordinate `(u, v)` | – |
| `static float[] decodeOctahedral(float[] e)` | Dekodiert eine Oktaeder-Koordinate zur Einheitsnormale. | `e`: Oktaeder-Koordinate `(u, v)` | Einheitsnormale `(x, y, z)` | – |
| `static float[] pack(PbrLighting.Surface surface)` | Packt eine Oberfläche in die drei Ziele und liefert die quantisierten Kanalwerte (`RT0`: 10-Bit/2-Bit-UNORM, `RT1`/`RT2`: Halbfloat) in der Reihenfolge `RT0.rgba, RT1.rgba, RT2.rgba`. | `surface`: Oberfläche | `{@value #PACKED_FLOATS}` Werte | – |
| `static PbrLighting.Surface unpack(float[] packed)` | Entpackt die Kanalwerte der drei Ziele zur Oberfläche. | `packed`: `{@value #PACKED_FLOATS}` Werte wie von `pack` | Oberfläche | – |

## `GeometryClipmap`

```text
final class GeometryClipmap
```

Geometry-Clipmap-Ring-Buffer für Großwelt-Terrain (`#3836`). Verschachtelte quadratische Clipmap-Ebenen um die Kameraposition: Ebene `l` hat den Rasterabstand `baseSpacing · 2^l` und hält ein Fenster von `size × size` Samples (Höhe und Normale). Das Fenster einer Ebene ist auf Vielfache des doppelten Rasterabstands gerastet; dadurch liegt es konzentrisch in der nächstgröberen Ebene, und die Ringe (`ringInnerMin`/`ringInnerMax`) schließen lückenlos aneinander. Toroidales Update: Die Textur jeder Ebene ist ein Ring-Puffer: Sample `(ix, iz)` liegt im Texel `(ix mod size, iz mod size)`. Bewegt sich die Kamera, werden ausschließlich die neu eintretenden Streifen (L-Form, an den Texturkanten in bis zu vier Rechtecke zerlegt) berechnet und über `UploadSink` hochgeladen; alle übrigen Texel bleiben unangetastet an Ort und Stelle. Nur beim ersten Aufruf oder bei einem Sprung um mehr als ein Fenster wird eine Ebene vollständig neu gefüllt. Die Normale wird aus zentralen Differenzen der Quelle bestimmt (gespeichert als `(nx, nz)`, `ny = sqrt(1 − nx² − nz²)`). Der Shader greift mit `TOROIDAL_FETCH_GLSL` auf die Textur zu.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOROIDAL_FETCH_GLSL` | `String` | `"float clipmapHeight(sampler2D heights, ivec2 gridIndex, int size) { ivec2 t = ivec2(((gridIndex.x % size) + size) % size, ((gridIndex.y % size) + size) % size); return texelFetch(heights, t, 0).r; } "` | GLSL-Funktion für den toroidalen Zugriff auf eine Ebene: `gridIndex` ist der globale Sample-Index. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GeometryClipmap(int levels, int size, double baseSpacing, GeometryClipmap.HeightSource source)` | Erzeugt einen Clipmap-Satz (noch ohne Inhalt; der erste `update` füllt alle Ebenen). | `levels`: Anzahl der Ebenen (`1..24`)<br>`size`: Fenstergröße in Samples je Seite (ungerade, `>= 7`)<br>`baseSpacing`: Rasterabstand der feinsten Ebene in Metern (`> 0`)<br>`source`: Höhenquelle | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int levels()` | Anzahl der Ebenen. | – | Ebenen | – |
| `int size()` | Fenstergröße (Texturkante) je Ebene. | – | Samples je Seite | – |
| `double spacing(int level)` | Rasterabstand einer Ebene. | `level`: Ebene | Meter je Sample | – |
| `long windowMinX(int level)` | Kleinster globaler Sample-Index X des Fensters einer Ebene. | `level`: Ebene | Index | – |
| `long windowMinZ(int level)` | Kleinster globaler Sample-Index Z des Fensters einer Ebene. | `level`: Ebene | Index | – |
| `double[] ringInnerMin(int level)` | Linke Weltkante des Rings einer Ebene (Innenrand: das Fenster der nächstfeineren Ebene). | `level`: Ebene (`>= 1`) | `{x, z}` der inneren Ecke min in Metern | – |
| `double[] ringInnerMax(int level)` | Rechte Weltkante des Innenrands (Ecke max, Sample-Mitte des letzten Samples der feineren Ebene). | `level`: Ebene (`>= 1`) | `{x, z}` in Metern | – |
| `int texel(long index)` | Texel-Koordinate eines globalen Sample-Index (toroidale Adressierung). | `index`: globaler Index | `index mod size` | – |
| `int lastUploadedTexels()` | Anzahl der Texel, die der letzte `update`-Aufruf hochgeladen hat. | – | Texel (je Ebene einmal gezählt) | – |
| `int lastUploadedRects()` | Anzahl der Rechtecke des letzten `update`-Aufrufs. | – | Rechtecke | – |
| `int update(double camX, double camZ, GeometryClipmap.UploadSink sink)` | Zieht alle Fenster auf die Kameraposition nach und lädt nur die neu eintretenden Streifen hoch. | `camX`: Kamera X in Metern<br>`camZ`: Kamera Z in Metern<br>`sink`: Ziel der Streifen | Zahl der hochgeladenen Texel (alle Ebenen) | – |

## `GeometryClipmap.HeightSource`

```text
static interface GeometryClipmap.HeightSource
```

Quelle der Höhenwerte (z. B. Streaming-Heightmap oder prozedural).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float height(int level, long ix, long iz)` | Höhe eines Samples. | `level`: Ebene (`0` = feinste)<br>`ix`: globaler Sample-Index X auf dieser Ebene (Weltposition `ix · spacing(level)`)<br>`iz`: globaler Sample-Index Z | Höhe in Metern | – |

## `GeometryClipmap.UploadSink`

```text
static interface GeometryClipmap.UploadSink
```

Ziel der neu eintretenden Streifen (z. B. `GlGeometryClipmap`); wird synchron aufgerufen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(int level, int texX, int texZ, int width, int height, float[] heights, float[] normals)` | Nimmt ein Rechteck von Texeln einer Ebene entgegen. Das Rechteck umschließt nie die Texturkante. | `level`: Ebene<br>`texX`: Texel-X der linken Kante<br>`texZ`: Texel-Z der oberen Kante<br>`width`: Breite in Texeln<br>`height`: Höhe in Texeln<br>`heights`: Höhen, zeilenweise, mindestens `width · height` Werte (Array wird wiederverwendet)<br>`normals`: `(nx, nz)`-Paare, zeilenweise, mindestens `2 · width · height` Werte | – | – |

## `GerstnerOcean`

```text
final class GerstnerOcean
```

Überlagerte Gerstner-Wellen mit identischer Formel auf CPU und im Vertex-Shader sowie Schaummaske über die Jacobi-Determinante der Horizontalverschiebung (`#1727`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_WAVES` | `int` | `8` | Höchstzahl Wellen. |
| `VERTEX_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aGrid; uniform vec4 uWaveA[8]; uniform vec2 uWaveB[8]; uniform int uCount; uniform mat4 uViewProjection; out vec3 vWorld; out float vFoam; void main() { vec3 p = vec3(aGrid.x, 0.0, aGrid.y); float jxx = 1.0, jzz = 1.0, jxz = 0.0; for (int i = 0; i < uCount; ++i) { vec2 d = uWaveA[i].xy; float a = uWaveA[i].z; float k = uWaveA[i].w; float q = uWaveB[i].x; float theta = k * dot(d, aGrid) + uWaveB[i].y; float s = sin(theta), c = cos(theta); p += vec3(q * a * d.x * c, a * s, q * a * d.y * c); float w = q * a * k * s; jxx -= w * d.x * d.x; jzz -= w * d.y * d.y; jxz -= w * d.x * d.y; } vWorld = p; vFoam = clamp(-(jxx * jzz - jxz * jxz) * 4.0, 0.0, 1.0); gl_Position = uViewProjection * vec4(p, 1.0); } "` | Vertex-Shader: Eingang Gitterpunkt (x, z), Ausgänge `vWorld` und `vFoam`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GerstnerOcean(List<GerstnerOcean.Wave> waves)` | Erzeugt das Wellenfeld. | `waves`: 1 bis 8 Wellen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double sampleWaveHeight(double x, double z, double time)` | Wasserhöhe an einem Weltpunkt: kehrt die Horizontalverschiebung per Newton-Verfahren um. Eindeutig, solange die Wellen nicht überschlagen (Summe aus `Q·A·k` kleiner 1). | `x`: Weltposition x<br>`z`: Weltposition z<br>`time`: Zeit | Höhe | – |
| `double jacobian(double x0, double z0, double time)` | Jacobi-Determinante am Gitterpunkt; negativ = Wellenkamm überschlägt (Schaum). | `x0`: Gitterpunkt x<br>`z0`: Gitterpunkt z<br>`time`: Zeit | Determinante | – |
| `void apply(int program, double time)` | Setzt die Wellen-Uniforms des gebundenen Programms aus `VERTEX_GLSL`. | `program`: Programm<br>`time`: Zeit | – | – |

## `GerstnerOcean.Wave`

```text
static final record GerstnerOcean.Wave
```

Eine gerichtete Welle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `dirX` | `double` | Richtung x |
| `dirZ` | `double` | Richtung z |
| `amplitude` | `double` | Amplitude |
| `wavelength` | `double` | Wellenlänge |
| `steepness` | `double` | Anteil Q der Horizontalverschiebung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Wave(double dirX, double dirZ, double amplitude, double wavelength, double steepness)` | – | `dirX`<br>`dirZ`<br>`amplitude`<br>`wavelength`<br>`steepness` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double dirX()` | – | – | – | – |
| `double dirZ()` | – | – | – | – |
| `double amplitude()` | – | – | – | – |
| `double wavelength()` | – | – | – | – |
| `double steepness()` | – | – | – | – |

## `GlfwCursorAnimator`

```text
final class GlfwCursorAnimator
```

Taktgeber für einen animierten Hardware-Mauszeiger (`#1594`). Die Frame-Auswahl hängt nur von der Zeit ab und nicht von der Spiel-Framerate. Der Mauszeiger wird im Takt des Monitors aktualisiert, auch wenn die Spiel-Schleife im Idle-Modus gedrosselt ist. Das eigentliche GLFW-Hochladen des Cursor-Bildes (glfwCreateCursor und glfwSetCursor auf dem Hauptthread) ist noch nicht gebaut.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwCursorAnimator(int frameCount, double framesPerSecond)` | Erzeugt einen Taktgeber für ein Sprite-Sheet. | `frameCount`: Anzahl der Frames, positiv<br>`framesPerSecond`: Abspielrate in Frames pro Sekunde, positiv | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int frameAt(long nanos)` | Frame-Index zu einem Zeitpunkt. | `nanos`: Zeitpunkt in Nanosekunden, nicht negativ | Frame-Index im Bereich `[0, frameCount)` | – |
| `static boolean shouldUpdate(long nowNanos, long lastUpdateNanos, long monitorPeriodNanos)` | Gibt an, ob der Mauszeiger im Monitortakt neu gesetzt werden soll. | `nowNanos`: aktueller Zeitpunkt in Nanosekunden<br>`lastUpdateNanos`: Zeitpunkt des letzten Setzens in Nanosekunden<br>`monitorPeriodNanos`: Dauer eines Monitor-Refresh in Nanosekunden, positiv | `true`, wenn seit dem letzten Setzen mindestens ein Monitor-Refresh vergangen ist | – |

## `GlfwWindow`

```text
final class GlfwWindow
```

Object-oriented wrapper around a native GLFW window handle and its OpenGL 3.3 Core context. Tracks both logical window coordinates and physical framebuffer pixel dimensions (important on Retina/HiDPI displays) and preserves per-window `GLCapabilities` across dual-window context switches.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwWindow(long handle, String title, int windowWidth, int windowHeight)` | Wraps an already created native GLFW window handle. | `handle`: native GLFW window pointer (must not be `0L`)<br>`title`: initial window title (non-null)<br>`windowWidth`: requested initial window width in screen coordinates<br>`windowHeight`: requested initial window height in screen coordinates | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void makeCurrent()` | Makes this window's OpenGL context current on the calling thread and binds or initializes its `GLCapabilities`. | – | – | – |
| `void swapBuffers()` | Swaps the front and back buffers for this window. | – | – | – |
| `boolean shouldClose()` | Returns whether the user or OS has requested closing this window. | – | `true` if the window close flag is set | – |
| `void setShouldClose(boolean close)` | Sets or clears the GLFW window close flag. | `close`: `true` to request close | – | – |
| `void setTitle(String title)` | Updates the native window title bar text. | `title`: new title string (must not be `null`) | – | – |
| `void setTitleFilter(UnaryOperator<String> filter)` | Setzt einen Filter, der den Titel vor der Übergabe an die Titelleiste umschreibt (`#1385`). Der gespeicherte Titel bleibt unverändert. | `filter`: Filter, nicht `null`; `UnaryOperator#identity()` schaltet ihn aus | – | – |
| `void setVsync(boolean vsync)` | Enables or disables vertical synchronization (swap interval `1` or `0`) on this window's OpenGL context, making the context current first if necessary. | `vsync`: `true` to synchronize buffer swaps with display refresh | – | – |
| `void pollFramebufferSize()` | Queries GLFW directly for the current window size (screen coordinates) and framebuffer size (physical drawable pixels). | – | – | – |
| `void show()` | Shows the window if currently hidden. | – | – | – |
| `void hide()` | Hides the window without destroying its OpenGL context. | – | – | – |
| `void focus()` | Requests OS input focus for this window. | – | – | – |
| `void destroy()` | Releases GLFW size callbacks and destroys the native window handle. Safe to invoke multiple times. | – | – | – |
| `long getHandle()` | Returns the native GLFW window handle. | – | native GLFW window handle, or `0L` after `destroy()` | – |
| `String getTitle()` | Returns the current window title. | – | current window title | – |
| `int getWindowWidth()` | Returns the window width in screen coordinates. | – | window width in screen coordinates | – |
| `int getWindowHeight()` | Returns the window height in screen coordinates. | – | window height in screen coordinates | – |
| `int getFramebufferWidth()` | Returns the physical drawable framebuffer width in pixels. | – | physical drawable framebuffer width in pixels | – |
| `int getFramebufferHeight()` | Returns the physical drawable framebuffer height in pixels. | – | physical drawable framebuffer height in pixels | – |
| `GLCapabilities getGlCapabilities()` | Returns the cached LWJGL `GLCapabilities` for this window. | – | cached LWJGL `GLCapabilities` for this window's context, or `null` | – |
| `boolean isVsync()` | Returns whether VSync is enabled. | – | `true` if VSync was enabled via `setVsync(boolean)` | – |
| `void setWindowMode(GlfwWindow.WindowMode mode, int monitorIndex, int windowedW, int windowedH)` | Switches this window between `WindowMode#WINDOWED`, `WindowMode#BORDERLESS_FULLSCREEN`, and `WindowMode#EXCLUSIVE_FULLSCREEN` on the selected monitor index. | `mode`: target `WindowMode` (must not be `null`)<br>`monitorIndex`: zero-based monitor index (clamped safely to connected monitors)<br>`windowedW`: fallback width when restoring `WindowMode#WINDOWED`<br>`windowedH`: fallback height when restoring `WindowMode#WINDOWED` | – | – |
| `GlfwWindow.WindowMode getWindowMode()` | Returns the current `WindowMode`. | – | current `WindowMode` | – |
| `int getMonitorIndex()` | Returns the target monitor index configured for fullscreen modes. | – | zero-based monitor index | – |
| `boolean isDestroyed()` | Returns whether this window has already been destroyed. | – | `true` if this window has already been destroyed | – |

## `GlfwWindow.WindowMode`

```text
static final enum GlfwWindow.WindowMode
```

Display presentation mode for a native GLFW window.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWED` | Standard decorated resizable desktop window. |
| `BORDERLESS_FULLSCREEN` | Borderless full-screen window matching the monitor's video mode resolution for fast task switching. |
| `EXCLUSIVE_FULLSCREEN` | Exclusive full-screen mode bound to a specific GLFW monitor handle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlfwWindow.WindowMode[] values()` | – | – | – | – |
| `static GlfwWindow.WindowMode valueOf(String name)` | – | `name` | – | – |

## `GlGeometryClipmap`

```text
final class GlGeometryClipmap implements GeometryClipmap.UploadSink, AutoCloseable
```

OpenGL-Texturen einer `GeometryClipmap` (`#3836`): je Ebene eine `R32F`-Höhentextur und eine `RG32F`-Normalentextur (nx, nz) der Kantenlänge `GeometryClipmap#size()`, die als toroidale Ring-Puffer per `glTexSubImage2D` nur an den neu eintretenden Streifen beschrieben werden. Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlGeometryClipmap(int levels, int size)` | Legt die Texturen für alle Ebenen an. | `levels`: Anzahl der Ebenen<br>`size`: Texturkante je Ebene | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int heightTexture(int level)` | Höhentextur einer Ebene. | `level`: Ebene | GL-Textur-ID (`R32F`) | – |
| `int normalTexture(int level)` | Normalentextur einer Ebene. | `level`: Ebene | GL-Textur-ID (`RG32F`, nx und nz) | – |
| `void upload(int level, int texX, int texZ, int width, int height, float[] heights, float[] normals)` | – | `level`<br>`texX`<br>`texZ`<br>`width`<br>`height`<br>`heights`<br>`normals` | – | – |
| `void close()` | – | – | – | – |

## `GlHeightmapNormalBaker`

```text
final class GlHeightmapNormalBaker implements AutoCloseable
```

GPU-Normal- und Tangent-Map-Generator für Terrain-Kacheln (`#3834`). Die R16-Höhenkarte wird als `GL_R16`-Textur (vom GL auf `[0, 1]` normalisiert) hochgeladen; ein Vollbild-Fragment-Pass mit Sobel-Filter (`HeightmapNormals`) schreibt Normalen `(nx, nz)` und Tangenten `(tx, ty)` in zwei `RG16F`-Ziele. Weil die 16-Bit-Höhen ohne Zwischenquantisierung (kein 8-Bit-Schritt) in 32-Bit-Gleitkomma gefiltert werden, zeigen die Normalen keine Treppen. Auf OpenGL 4.1 (macOS) gibt es keine Compute-Shader; der Fragment-Pass ist deshalb die äquivalente GPGPU-Umsetzung, ein echter Compute-Pfad (GL ≥ 4.3) ist nicht implementiert. Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlHeightmapNormalBaker()` | Kompiliert den Bake-Shader. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int uploadR16(ByteBuffer raw, int width, int height)` | Lädt rohe R16-Daten als `GL_R16`-Textur hoch (das GL normalisiert auf `[0, 1]`). | `raw`: `width · height · 2` Bytes ab `position()`, Byte-Reihenfolge der Plattform (little-endian)<br>`width`: Breite<br>`height`: Höhe | Textur-ID | – |
| `int uploadFloat(FloatBuffer heights, int width, int height)` | Lädt Gleitkomma-Höhen (z. B. aus EXR) als `R32F`-Textur hoch. | `heights`: `width · height` Werte<br>`width`: Breite<br>`height`: Höhe | Textur-ID | – |
| `GlHeightmapNormalBaker.Result bake(int heightTexture, int width, int height, double spacing, double heightScale)` | Backt Normal- und Tangent-Map einer Höhentextur. Der Aufruf ändert Framebuffer-Bindung und Viewport; die Bindungen werden nicht wiederhergestellt. | `heightTexture`: `GL_R16`- oder `R32F`-Textur aus `uploadR16`/`uploadFloat`<br>`width`: Breite<br>`height`: Höhe<br>`spacing`: Sample-Abstand in Metern<br>`heightScale`: Höhe in Metern, die dem Texturwert `1.0` entspricht | die beiden neu angelegten Zieltexturen (Besitz beim Aufrufer) | – |
| `void close()` | – | – | – | – |

## `GlHeightmapNormalBaker.Result`

```text
static final record GlHeightmapNormalBaker.Result
```

Ergebnis eines Bake-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `normalTexture` | `int` | `RG16F`-Textur mit `(nx, nz)` |
| `tangentTexture` | `int` | `RG16F`-Textur mit `(tx, ty)` |
| `width` | `int` | Breite in Texeln |
| `height` | `int` | Höhe in Texeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int normalTexture, int tangentTexture, int width, int height)` | – | `normalTexture`<br>`tangentTexture`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int normalTexture()` | – | – | – | – |
| `int tangentTexture()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `GlInstancedBucketBackend`

```text
final class GlInstancedBucketBackend implements IndirectCountSubmitter.Backend, AutoCloseable
```

OpenGL-4.1-Ersatz für `IndirectCountSubmitter.Backend` (`#4651`). OpenGL 4.1 kennt weder Compute-Shader noch Indirect-Count. Deshalb zeichnet jeder Bucket mit einem `glDrawElementsInstanced` alle seine Objekte; das Frustum-Culling läuft im Vertex-Shader auf der GPU (verworfene Instanzen degenerieren). Command- und Zähler-Puffer werden nicht benutzt, es gibt kein Readback. Die Objekte liegen in Slot-Reihenfolge des Submitters im Instanzpuffer. Jede Instanz ist ein Quad mit halber Kantenlänge `radius`. Alle Methoden verlangen einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlInstancedBucketBackend(float[][] colors)` | Erzeugt Shader, Quad-Geometrie und Instanzpuffer. | `colors`: RGBA je Material-Bucket | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(float[] spheres)` | Lädt die Objekt-Kugeln in Slot-Reihenfolge (`IndirectCountSubmitter#firstSlot`). | `spheres`: `x, y, z, radius` je Slot | – | – |
| `void setCamera(float[] viewProjection, float[] planes)` | Setzt Kamera und Frustum. | `viewProjection`: Matrix, spaltenweise<br>`planes`: sechs Ebenen `nx, ny, nz, d` | – | – |
| `void bindMaterial(int bucket)` | – | `bucket` | – | – |
| `void drawIndexedIndirectCount(long commandByteOffset, long countByteOffset, int maxDrawCount, int stride)` | – | `commandByteOffset`<br>`countByteOffset`<br>`maxDrawCount`<br>`stride` | – | – |
| `int drawCalls()` | Anzahl ausgeführter GL-Draw-Aufrufe seit Erzeugung. | – | Draw-Aufrufe | – |
| `void close()` | – | – | – | – |

## `GlParticleDevice`

```text
final class GlParticleDevice implements ParticleDevice
```

OpenGL-4.1-Gerät für die GPU-Partikel aus `vfx` (`#1441`, `#4842`): Transform-Feedback mit zwei getauschten Puffersätzen (`posAge`, `velInvLife`) und `glDrawArraysIndirect`; tote Plätze verwirft der Vertex-Shader durch Clipping. `dispatch` und `draw` sind allokationsfrei. Alle Methoden brauchen einen aktuellen GL-Kontext; Blending und Ziel-Framebuffer wählt der Aufrufer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlParticleDevice()` | Erstellt das Gerät (GL-Objekte entstehen in `create`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void create(String updateShader, int slots)` | – | `updateShader`<br>`slots` | – | – |
| `void dispatch(float dt, int spawnStart, int spawnCount, int seed)` | – | `dt`<br>`spawnStart`<br>`spawnCount`<br>`seed` | – | – |
| `void draw()` | – | – | – | – |
| `void readPositionAge(float[] out)` | – | `out` | – | – |
| `void close()` | – | – | – | – |

## `GlResourceAuditor`

```text
final class GlResourceAuditor
```

Debug OpenGL resource lifecycle tracker and GPU pass timer auditor. Records allocated VAO, VBO, FBO, Texture, and Shader handles to guarantee zero leaks after shutdown, and stores per-pass timing measurements with safe `0.0 ms` headless fallback.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlResourceAuditor()` | Creates a new `GlResourceAuditor`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordCreate(GlResourceAuditor.ResourceKind kind)` | Records creation of a GPU resource. | `kind`: resource category | – | – |
| `void recordDispose(GlResourceAuditor.ResourceKind kind)` | Records disposal of a GPU resource. | `kind`: resource category | – | – |
| `int getTotalActiveResources()` | Returns total un-disposed GPU handles across all categories. | – | total live resource count | – |
| `int getActiveCount(GlResourceAuditor.ResourceKind kind)` | Returns active resource count for a specific category. | `kind`: resource category | active resource count | – |
| `void recordPassTimingMs(String passName, double millis)` | Records GPU/CPU timing duration in milliseconds for a named render pass (defaults safely to 0.0 ms). | `passName`: render pass identifier<br>`millis`: duration in milliseconds | – | – |
| `double getPassTimingMs(String passName)` | Returns recorded render pass duration in milliseconds (`0.0` fallback if unavailable). | `passName`: pass name | duration in milliseconds | – |
| `Map<String, Double> getAllPassTimingsMs()` | Returns unmodifiable snapshot of all pass timings. | – | pass timing map in milliseconds | – |
| `void reset()` | Resets all resource counters and pass timings. | – | – | – |
| `boolean isEnabled()` | Returns whether auditing is enabled. | – | `true` if enabled | – |
| `void setEnabled(boolean enabled)` | Enables or disables tracking. | `enabled`: `true` to enable tracking | – | – |

## `GlResourceAuditor.ResourceKind`

```text
static final enum GlResourceAuditor.ResourceKind
```

OpenGL resource categories tracked by `GlResourceAuditor`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VAO` | Vertex array object. |
| `VBO` | Vertex buffer object. |
| `FBO` | Offscreen framebuffer object. |
| `TEXTURE` | 2D texture handle. |
| `SHADER` | Linked shader program. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlResourceAuditor.ResourceKind[] values()` | – | – | – | – |
| `static GlResourceAuditor.ResourceKind valueOf(String name)` | – | `name` | – | – |

## `GlSpriteIndirectBackend`

```text
final class GlSpriteIndirectBackend implements MultiDrawIndirectBatcher.IndirectDrawBackend, AutoCloseable
```

Echtes OpenGL-4.1-Backend des `MultiDrawIndirectBatcher` (`#1425`) für Treiber ohne GL 4.3+ (macOS: OpenGL 4.1 Core). Abbildung der GL-4.6-Bausteine auf GL 4.1: • Persistent gemappter Triple-Buffer: die Batcher-Ringpuffer liegen im CPU-Speicher; pro Bucket wird der geschriebene Instanzbereich per `glMapBufferRange(GL_MAP_UNSYNCHRONIZED_BIT | GL_MAP_INVALIDATE_RANGE_BIT)` in denselben Offset des GL-Ringpuffers kopiert. Die Synchronisation übernehmen wie bei persistenter Abbildung die Fences (`glFenceSync`/`glClientWaitSync`) je Ringsegment. • SSBO + `gl_BaseInstance`: Instanzattribute mit `glVertexAttribDivisor(…, 1)`, deren Zeiger je Bucket auf `baseInstance` gesetzt wird. • `glMultiDrawArraysIndirect`: genau ein `glDrawArraysIndirect` (GL 4.0) je Bucket aus dem `GL_DRAW_INDIRECT_BUFFER` (Command mit `baseInstance = 0`, wie GL 4.1 verlangt). • `GL_TEXTURE_2D_ARRAY`-Indirektion: unverändert, die Ebene steht in den Instanzdaten. Alle Methoden verlangen einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 410 core layout(location = 0) in vec4 aRect; layout(location = 1) in vec4 aParams; uniform mat4 uProjection; out vec2 vUv; flat out float vLayer; out vec4 vColor; void main() { vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)); vec2 local = (corner - 0.5) * aRect.zw; float c = cos(aParams.x); float sn = sin(aParams.x); vec2 rotated = vec2(c * local.x - sn * local.y, sn * local.x + c * local.y); vec2 world = aRect.xy + aRect.zw * 0.5 + rotated; vUv = corner; vLayer = aParams.y; vColor = unpackUnorm4x8(floatBitsToUint(aParams.z)); gl_Position = uProjection * vec4(world, aParams.w, 1.0); } "` | GLSL-4.10-Vertex-Shader: Instanzdaten als Attribute mit Divisor 1, Ecke aus `gl_VertexID`. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 410 core uniform sampler2DArray uTextures; in vec2 vUv; flat in float vLayer; in vec4 vColor; out vec4 fragColor; void main() { fragColor = texture(uTextures, vec3(vUv, vLayer)) * vColor; } "` | GLSL-4.10-Fragment-Shader mit `sampler2DArray`-Indirektion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlSpriteIndirectBackend(int maxMaterials)` | Erzeugt das Backend mit Shader und VAO. | `maxMaterials`: maximale Material-Buckets (wie beim Batcher) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMaterialTextureArray(int material, int textureArray)` | Ordnet einem Material-Bucket sein `GL_TEXTURE_2D_ARRAY` zu. | `material`: Bucket-ID des Batchers<br>`textureArray`: GL-Name des Textur-Arrays | – | – |
| `void setProjection(float[] columnMajor)` | Setzt die Projektionsmatrix (spaltenweise). | `columnMajor`: 16 Werte | – | – |
| `ByteBuffer mapPersistentBuffer(int bytes, String kind)` | – | `bytes`<br>`kind` | – | – |
| `void waitForSlot(int slot)` | – | `slot` | – | – |
| `void bindMaterial(int material)` | – | `material` | – | – |
| `void multiDrawArraysIndirect(int material, long commandByteOffset, int drawCount)` | – | `material`<br>`commandByteOffset`<br>`drawCount` | – | – |
| `void fenceSlot(int slot)` | – | `slot` | – | – |
| `int drawCalls()` | Liefert die GL-Draw-Calls des laufenden/letzten Frames. | – | Anzahl | – |
| `int totalDrawCalls()` | Liefert alle bisher abgesetzten GL-Draw-Calls. | – | Anzahl | – |
| `int fenceWaits()` | Liefert, wie oft auf die Fence eines Ringsegments gewartet wurde. | – | Anzahl | – |
| `void close()` | – | – | – | – |

## `GlStateTracker`

```text
final class GlStateTracker
```

State-Cache (`#1505`): gibt `glUseProgram`-, `glBindFramebuffer`- und Blend-Aufrufe nur bei tatsächlicher Änderung weiter. Wer am Tracker vorbei GL aufruft, muss `invalidate()` aufrufen; beim Löschen von Objekten `programDeleted`/`framebufferDeleted` melden (IDs werden wiederverwendet).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlStateTracker(GlStateTracker.Calls calls)` | Erzeugt einen Tracker. | `calls`: Ziel der Aufrufe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlStateTracker.Calls openGl()` | Liefert die echten GL-Aufrufe. | – | GL-Backend | – |
| `void useProgram(int id)` | Wählt ein Programm. | `id`: Programm | – | – |
| `void bindFramebuffer(int fbo)` | Bindet ein Framebuffer-Objekt. | `fbo`: FBO | – | – |
| `void blend(boolean enabled)` | Schaltet Blending. | `enabled`: an/aus | – | – |
| `void blendFunc(int src, int dst)` | Setzt die Blend-Faktoren. | `src`: Quellfaktor<br>`dst`: Zielfaktor | – | – |
| `void invalidate()` | Vergisst den gesamten Zustand. | – | – | – |
| `void programDeleted(int id)` | Meldet ein gelöschtes Programm. | `id`: Programm | – | – |
| `void framebufferDeleted(int fbo)` | Meldet ein gelöschtes FBO. | `fbo`: FBO | – | – |
| `long requestedCalls()` | Angeforderte Aufrufe. | – | Anzahl | – |
| `long issuedCalls()` | Ausgeführte Aufrufe. | – | Anzahl | – |

## `GlStateTracker.Calls`

```text
static interface GlStateTracker.Calls
```

Die tatsächlich ausgeführten GL-Aufrufe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void useProgram(int program)` | `glUseProgram`. | `program`: Programm | – | – |
| `void bindFramebuffer(int fbo)` | `glBindFramebuffer(GL_FRAMEBUFFER, …)`. | `fbo`: FBO | – | – |
| `void blend(boolean enabled)` | `glEnable/glDisable(GL_BLEND)`. | `enabled`: an/aus | – | – |
| `void blendFunc(int source, int destination)` | `glBlendFunc`. | `source`: Quellfaktor<br>`destination`: Zielfaktor | – | – |

## `GlTerrainSplatMaterial`

```text
final class GlTerrainSplatMaterial implements AutoCloseable
```

OpenGL-Material für das 8-Layer-Splatmap-Height-Blending (`#3835`): kompiliert `TerrainSplatBlender#VERTEX_SHADER_GLSL`/`TerrainSplatBlender#FRAGMENT_SHADER_GLSL` und bindet die Texturen (`GL_TEXTURE_2D_ARRAY` für Albedo+Höhe und Normal/Roughness/AO, zwei Splat-Texturen) samt Uniforms. Die Geometrie liefert der Aufrufer mit `vec3`-Position (Attribut 0) und `vec3`-Normale (Attribut 1). Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlTerrainSplatMaterial()` | Kompiliert und linkt das Material. | – | `IllegalStateException`: bei Shader-Fehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bind(int albedoHeightArray, int normalArray, int splat0, int splat1, float[] layerScales, float depth, float terrainWidth, float terrainDepth, float[] viewProj, float[] camPos, float[] light, int outputMode)` | Aktiviert das Programm, bindet die Texturen auf die Einheiten 0–3 und setzt alle Uniforms. | `albedoHeightArray`: `GL_TEXTURE_2D_ARRAY` (RGBA8: Albedo + Höhe)<br>`normalArray`: `GL_TEXTURE_2D_ARRAY` (RGBA8: Normal xy, Roughness, AO)<br>`splat0`: `RGBA8`-Textur der Schichten 0–3<br>`splat1`: `RGBA8`-Textur der Schichten 4–7<br>`layerScales`: acht Kachelfaktoren (Wiederholungen je Meter)<br>`depth`: Übergangstiefe des Height-Blendings<br>`terrainWidth`: Terrain-Ausdehnung X in Metern (Splat-UV)<br>`terrainDepth`: Terrain-Ausdehnung Z in Metern<br>`viewProj`: View-Projection-Matrix (16 Floats, spaltenweise)<br>`camPos`: Kameraposition (3 Floats)<br>`light`: Richtung zum Licht (3 Floats)<br>`outputMode`: `0` PBR-beleuchtet, `1` Albedo, `2`/`3` Mischgewichte | – | – |
| `void close()` | – | – | – | – |

## `GltfAccessor`

```text
final class GltfAccessor
```

Typisierte Sicht auf einen glTF-Accessor (`#5633`, `#5634`). Die Daten bleiben in einem direkten (bei Dateien gemappten) `ByteBuffer`; Elemente werden erst beim Zugriff gelesen. Nur Sparse-Accessoren und Accessoren ohne BufferView besitzen einen eigenen, dicht gepackten Off-Heap-Puffer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BYTE` | `int` | `5120` | glTF-componentType `BYTE`. |
| `UNSIGNED_BYTE` | `int` | `5121` | glTF-componentType `UNSIGNED_BYTE`. |
| `SHORT` | `int` | `5122` | glTF-componentType `SHORT`. |
| `UNSIGNED_SHORT` | `int` | `5123` | glTF-componentType `UNSIGNED_SHORT`. |
| `UNSIGNED_INT` | `int` | `5125` | glTF-componentType `UNSIGNED_INT`. |
| `FLOAT` | `int` | `5126` | glTF-componentType `FLOAT`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer view()` | Liefert den Puffer des BufferViews (Little Endian). Accessoren desselben Views teilen sich dieses Objekt. | – | direkter Puffer | – |
| `ByteBuffer slice()` | Liefert nur den von diesem Accessor belegten Ausschnitt (ohne Kopie). | – | direkter Ausschnitt | – |
| `int offset()` | Liefert den Byte-Offset des ersten Elements in `view()`. | – | Offset | – |
| `int stride()` | Liefert den Byte-Abstand zweier Elemente. | – | Stride | – |
| `int componentType()` | Liefert den componentType (identisch zur GL-Typkonstante). | – | componentType | – |
| `int components()` | Liefert die Komponenten je Element. | – | Komponenten | – |
| `int count()` | Liefert die Elementanzahl. | – | Anzahl | – |
| `boolean normalized()` | Gibt an, ob Ganzzahlen normalisiert zu lesen sind. | – | `normalized` | – |
| `float getFloat(int element, int component)` | Liest eine Komponente als Float (inklusive Normalisierung). | `element`: Elementindex<br>`component`: Komponentenindex | Wert | – |
| `int getInt(int element, int component)` | Liest eine Ganzzahl-Komponente (Indizes, Gelenke). | `element`: Elementindex<br>`component`: Komponentenindex | Wert | – |
| `float[] toFloats()` | Kopiert alle Werte in ein Float-Array (Heap-Kopie). | – | `count * components` Werte | – |

## `GltfGpuMesh`

```text
final class GltfGpuMesh implements AutoCloseable
```

GPU-Puffer eines glTF-Meshes (`#5634`): Jeder BufferView wird ohne Zwischenkopie direkt aus dem gemappten Speicher per `glBufferData` hochgeladen; die Accessoren werden zu Attributzeigern (inklusive Stride). Braucht einen aktuellen OpenGL-3.3-Kontext. Attribut-Locations: 0 `POSITION`, 1 `NORMAL`, 2 `TEXCOORD_0`, 3 `COLOR_0`, 4 `JOINTS_0` (ganzzahlig), 5 `WEIGHTS_0`, 6 `TANGENT`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GltfGpuMesh(GltfModel model, int mesh)` | Lädt ein Mesh hoch. | `model`: Modell<br>`mesh`: Mesh-Index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int primitiveCount()` | Liefert die Anzahl der Primitive. | – | Primitive | – |
| `int material(int primitive)` | Liefert den Materialindex eines Primitivs. | `primitive`: Primitiv | Materialindex oder -1 | – |
| `void draw(int primitive)` | Zeichnet ein Primitiv mit dem aktuell gebundenen Programm. | `primitive`: Primitiv | – | – |
| `long uploadedBytes()` | Liefert die hochgeladene Datenmenge. | – | Bytes | – |
| `List<Integer> bufferIds()` | Liefert die GL-Puffer in Erzeugungsreihenfolge (für Readback-Prüfungen). | – | Puffernamen | – |
| `void close()` | – | – | – | – |

## `GltfImporter`

```text
final class GltfImporter
```

glTF-2.0-Importer (`#5633`) für `.gltf` (externe oder `data:`-Puffer) und `.glb`. Dateien werden gemappt; BIN-Chunk und externe Puffer bleiben Off-Heap, Accessoren sind Sichten darauf (`#5634`). Auf den Heap gelangen nur JSON, Struktur und Animationsschlüssel. Das Mapping wird vom Garbage Collector freigegeben (Java 21 bietet ohne Preview kein deterministisches Unmapping).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GltfModel load(Path file)` | Importiert eine Datei. | `file`: `.gltf` oder `.glb` | Modell | `IOException`: wenn die Datei nicht lesbar ist<br>`IllegalArgumentException`: bei ungültigem Inhalt oder nicht unterstützten Pflicht-Erweiterungen |
| `static GltfModel load(byte[] content, GltfImporter.Resolver external)` | Importiert ein Modell aus dem Speicher, etwa aus einem Archiv oder auf Plattformen ohne Dateisystem. | `content`: Inhalt einer `.gltf`- oder `.glb`-Datei<br>`external`: Zugriff auf externe Puffer und Bilder | Modell | `IOException`: wenn eine verwiesene Datei nicht lesbar ist<br>`IllegalArgumentException`: bei ungültigem Inhalt oder nicht unterstützten Pflicht-Erweiterungen |

## `GltfImporter.Resolver`

```text
static interface GltfImporter.Resolver
```

Liefert Dateien, auf die ein Modell verweist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(String relativePath)` | Liest eine Datei neben dem Modell. | `relativePath`: geprüfter Pfad relativ zum Modellordner, ohne `..` | Inhalt | `IOException`: wenn die Datei nicht lesbar ist |

## `GltfMaterialExtensions`

```text
final record GltfMaterialExtensions
```

Daten der glTF-Erweiterungen `KHR_materials_clearcoat`, `KHR_materials_sheen` und `KHR_materials_iridescence` (`#1654`). Fehlende Werte tragen die Standardwerte der Spezifikation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clearcoat` | `GltfMaterialExtensions.Clearcoat` | Lackschicht oder `null` |
| `sheen` | `GltfMaterialExtensions.Sheen` | Samtglanz oder `null` |
| `iridescence` | `GltfMaterialExtensions.Iridescence` | Dünnschicht oder `null` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUPPORTED` | `Set<String>` | – | Unterstützte Erweiterungsnamen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GltfMaterialExtensions(GltfMaterialExtensions.Clearcoat clearcoat, GltfMaterialExtensions.Sheen sheen, GltfMaterialExtensions.Iridescence iridescence)` | – | `clearcoat`<br>`sheen`<br>`iridescence` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GltfMaterialExtensions.Clearcoat clearcoat()` | – | – | – | – |
| `GltfMaterialExtensions.Sheen sheen()` | – | – | – | – |
| `GltfMaterialExtensions.Iridescence iridescence()` | – | – | – | – |

## `GltfMaterialExtensions.Clearcoat`

```text
static final record GltfMaterialExtensions.Clearcoat
```

Lackschicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `factor` | `float` | Intensität |
| `texture` | `GltfMaterialExtensions.TextureRef` | Intensitätstextur (R) oder `null` |
| `roughness` | `float` | Rauheit |
| `roughnessTexture` | `GltfMaterialExtensions.TextureRef` | Rauheitstextur (G) oder `null` |
| `normalTexture` | `GltfMaterialExtensions.TextureRef` | Normal-Map oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clearcoat(float factor, GltfMaterialExtensions.TextureRef texture, float roughness, GltfMaterialExtensions.TextureRef roughnessTexture, GltfMaterialExtensions.TextureRef normalTexture)` | – | `factor`<br>`texture`<br>`roughness`<br>`roughnessTexture`<br>`normalTexture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float factor()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef texture()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef roughnessTexture()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef normalTexture()` | – | – | – | – |

## `GltfMaterialExtensions.Iridescence`

```text
static final record GltfMaterialExtensions.Iridescence
```

Dünnschicht-Interferenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `factor` | `float` | Intensität |
| `texture` | `GltfMaterialExtensions.TextureRef` | Intensitätstextur (R) oder `null` |
| `ior` | `float` | Brechungsindex des Films |
| `thicknessMinimum` | `float` | Mindestdicke in Nanometern |
| `thicknessMaximum` | `float` | Höchstdicke in Nanometern |
| `thicknessTexture` | `GltfMaterialExtensions.TextureRef` | Dickentextur (G) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Iridescence(float factor, GltfMaterialExtensions.TextureRef texture, float ior, float thicknessMinimum, float thicknessMaximum, GltfMaterialExtensions.TextureRef thicknessTexture)` | – | `factor`<br>`texture`<br>`ior`<br>`thicknessMinimum`<br>`thicknessMaximum`<br>`thicknessTexture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float factor()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef texture()` | – | – | – | – |
| `float ior()` | – | – | – | – |
| `float thicknessMinimum()` | – | – | – | – |
| `float thicknessMaximum()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef thicknessTexture()` | – | – | – | – |

## `GltfMaterialExtensions.Sheen`

```text
static final record GltfMaterialExtensions.Sheen
```

Samtglanz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `colorR` | `float` | Farbe rot |
| `colorG` | `float` | Farbe grün |
| `colorB` | `float` | Farbe blau |
| `colorTexture` | `GltfMaterialExtensions.TextureRef` | Farbtextur oder `null` |
| `roughness` | `float` | Rauheit |
| `roughnessTexture` | `GltfMaterialExtensions.TextureRef` | Rauheitstextur (A) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sheen(float colorR, float colorG, float colorB, GltfMaterialExtensions.TextureRef colorTexture, float roughness, GltfMaterialExtensions.TextureRef roughnessTexture)` | – | `colorR`<br>`colorG`<br>`colorB`<br>`colorTexture`<br>`roughness`<br>`roughnessTexture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float colorR()` | – | – | – | – |
| `float colorG()` | – | – | – | – |
| `float colorB()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef colorTexture()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef roughnessTexture()` | – | – | – | – |

## `GltfMaterialExtensions.TextureRef`

```text
static final record GltfMaterialExtensions.TextureRef
```

Texturverweis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `texture` | `int` | glTF-Texturindex |
| `image` | `int` | Bildindex (`-1`, wenn ohne Quelle) |
| `texCoord` | `int` | UV-Satz |
| `scale` | `float` | Normalenskalierung (`1`, wenn nicht gesetzt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureRef(int texture, int image, int texCoord, float scale)` | – | `texture`<br>`image`<br>`texCoord`<br>`scale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int texture()` | – | – | – | – |
| `int image()` | – | – | – | – |
| `int texCoord()` | – | – | – | – |
| `float scale()` | – | – | – | – |

## `GltfModel`

```text
final class GltfModel
```

Importiertes glTF-2.0-Modell (`#5633`). Geometrie liegt als `GltfAccessor`-Sicht vor; die Methoden `to…` wandeln auf Wunsch in die Engine-Formate `Mesh3D`, `Material3D`, `Camera3D`, `SkeletonAsset` und `ClipAsset` um (dabei wird auf den Heap kopiert).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GltfMaterialExtensions materialExtensions(int index)` | Liefert Clearcoat-, Sheen- und Iridescence-Daten eines Materials (`#1654`). | `index`: Materialindex | Erweiterungsdaten (Spec-Standardwerte, wenn die Erweiterung fehlt) | – |
| `List<GltfModel.Mesh> meshes()` | Liefert die Meshes. | – | Meshes | – |
| `List<GltfModel.Material> materials()` | Liefert die Materialien. | – | Materialien | – |
| `List<GltfModel.Image> images()` | Liefert die Bilder. | – | Bilder | – |
| `List<GltfModel.Node> nodes()` | Liefert die Knoten. | – | Knoten | – |
| `List<GltfModel.Camera> cameras()` | Liefert die Kameras. | – | Kameras | – |
| `List<GltfModel.Skin> skins()` | Liefert die Skins. | – | Skins | – |
| `List<GltfModel.Animation> animations()` | Liefert die Animationen. | – | Animationen | – |
| `Material3D toMaterial3D(int index)` | Wandelt ein Material in das Engine-Format um. | `index`: Materialindex | `Material3D`; Texturpfade nur für externe Bilder | – |
| `Mesh3D toMesh3D(int index, float[] morphWeights)` | Wandelt ein Mesh in das Engine-Format um; jedes Dreiecks-Primitiv wird zum SubMesh. Punkt- und Linien-Primitive kennt `Mesh3D` nicht, sie werden ausgelassen. | `index`: Mesh-Index<br>`morphWeights`: Gewichte der Morph-Targets oder `null` für die Standardgewichte | `Mesh3D` mit Materialtabelle | `IllegalArgumentException`: wenn das Mesh keine Dreiecke enthält |
| `Matrix4f[] worldMatrices(int animation, float time)` | Berechnet die Weltmatrizen aller Knoten. | `animation`: Animationsindex oder -1 für die Ruhelage<br>`time`: Zeit in Sekunden | Matrix je Knoten | – |
| `int[] rootNodes()` | Liefert die Wurzelknoten der Standardszene. | – | Knotenindizes | – |
| `Camera3D toCamera3D(int node)` | Baut aus der Kamera eines Knotens eine Engine-Kamera. `Camera3D` hat feste Clip-Ebenen und begrenzt den Öffnungswinkel auf 50–110 Grad sowie die orthografische Halbhöhe auf mindestens 0,5; die Originalwerte bleiben in `Camera` verfügbar. | `node`: Knoten mit Kamera | `Camera3D` | – |
| `GltfModel.Rig toRig(int skin)` | Baut aus einem Skin ein `SkeletonAsset`; nötige Nicht-Gelenk-Vorfahren werden mit aufgenommen. | `skin`: Skin-Index | Rig | – |
| `ClipAsset toClip(int animation, GltfModel.Rig rig, float frameRate)` | Tastet eine Animation für ein Rig in festem Raster zu einem `ClipAsset` ab. | `animation`: Animationsindex<br>`rig`: Ziel-Rig<br>`frameRate`: Abtastrate in Hz | Clip | – |

## `GltfModel.Animation`

```text
static final record GltfModel.Animation
```

Animation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `channels` | `List<GltfModel.Channel>` | Kanäle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Animation(String name, List<GltfModel.Channel> channels)` | – | `name`<br>`channels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float duration()` | Liefert die Dauer. | – | letzte Schlüsselzeit in Sekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<GltfModel.Channel> channels()` | – | – | – | – |

## `GltfModel.Camera`

```text
static final record GltfModel.Camera
```

Kamera.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `perspective` | `boolean` | perspektivisch oder orthografisch |
| `yfov` | `float` | vertikaler Öffnungswinkel in Radiant |
| `aspectRatio` | `float` | Seitenverhältnis (0 = nicht angegeben) |
| `xmag` | `float` | halbe Breite (orthografisch) |
| `ymag` | `float` | halbe Höhe (orthografisch) |
| `znear` | `float` | nahe Ebene |
| `zfar` | `float` | ferne Ebene (0 = unendlich) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera(String name, boolean perspective, float yfov, float aspectRatio, float xmag, float ymag, float znear, float zfar)` | – | `name`<br>`perspective`<br>`yfov`<br>`aspectRatio`<br>`xmag`<br>`ymag`<br>`znear`<br>`zfar` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean perspective()` | – | – | – | – |
| `float yfov()` | – | – | – | – |
| `float aspectRatio()` | – | – | – | – |
| `float xmag()` | – | – | – | – |
| `float ymag()` | – | – | – | – |
| `float znear()` | – | – | – | – |
| `float zfar()` | – | – | – | – |

## `GltfModel.Channel`

```text
static final record GltfModel.Channel
```

Animationskanal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `node` | `int` | Zielknoten |
| `path` | `String` | `translation`, `rotation`, `scale` oder `weights` |
| `interpolation` | `String` | `LINEAR`, `STEP` oder `CUBICSPLINE` |
| `times` | `float[]` | Schlüsselzeiten in Sekunden |
| `values` | `float[]` | Schlüsselwerte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Channel(int node, String path, String interpolation, float[] times, float[] values)` | – | `node`<br>`path`<br>`interpolation`<br>`times`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] sample(float time)` | Wertet den Kanal aus. | `time`: Zeit in Sekunden (wird auf den Schlüsselbereich begrenzt) | Werte (3, 4 oder Anzahl der Morph-Targets) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int node()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `String interpolation()` | – | – | – | – |
| `float[] times()` | – | – | – | – |
| `float[] values()` | – | – | – | – |

## `GltfModel.Image`

```text
static final record GltfModel.Image
```

Bild in kodierter Form (PNG/JPEG).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uri` | `String` | relative Quelle oder `null` bei eingebetteten Bildern |
| `data` | `ByteBuffer` | kodierte Bytes (Off-Heap, für STB direkt nutzbar) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Image(String uri, ByteBuffer data)` | – | `uri`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String uri()` | – | – | – | – |
| `ByteBuffer data()` | – | – | – | – |

## `GltfModel.Material`

```text
static final record GltfModel.Material
```

PBR-Metallic-Roughness-Material; Bildindizes sind -1, wenn keine Textur gesetzt ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `baseColor` | `float[]` | RGBA-Faktor |
| `metallic` | `float` | Metallizität |
| `roughness` | `float` | Rauheit |
| `emissive` | `float[]` | RGB-Emission |
| `baseColorImage` | `int` | Bild der Grundfarbe |
| `metallicRoughnessImage` | `int` | Bild für Metallizität/Rauheit |
| `normalImage` | `int` | Normal-Map |
| `occlusionImage` | `int` | Occlusion-Map |
| `emissiveImage` | `int` | Emissions-Map |
| `alphaMode` | `String` | `OPAQUE`, `MASK` oder `BLEND` |
| `alphaCutoff` | `float` | Schwellwert bei `MASK` |
| `doubleSided` | `boolean` | beidseitig |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Material(String name, float[] baseColor, float metallic, float roughness, float[] emissive, int baseColorImage, int metallicRoughnessImage, int normalImage, int occlusionImage, int emissiveImage, String alphaMode, float alphaCutoff, boolean doubleSided)` | – | `name`<br>`baseColor`<br>`metallic`<br>`roughness`<br>`emissive`<br>`baseColorImage`<br>`metallicRoughnessImage`<br>`normalImage`<br>`occlusionImage`<br>`emissiveImage`<br>`alphaMode`<br>`alphaCutoff`<br>`doubleSided` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `float[] baseColor()` | – | – | – | – |
| `float metallic()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `float[] emissive()` | – | – | – | – |
| `int baseColorImage()` | – | – | – | – |
| `int metallicRoughnessImage()` | – | – | – | – |
| `int normalImage()` | – | – | – | – |
| `int occlusionImage()` | – | – | – | – |
| `int emissiveImage()` | – | – | – | – |
| `String alphaMode()` | – | – | – | – |
| `float alphaCutoff()` | – | – | – | – |
| `boolean doubleSided()` | – | – | – | – |

## `GltfModel.Mesh`

```text
static final record GltfModel.Mesh
```

Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `primitives` | `List<GltfModel.Primitive>` | Teilnetze |
| `weights` | `float[]` | Standardgewichte der Morph-Targets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(String name, List<GltfModel.Primitive> primitives, float[] weights)` | – | `name`<br>`primitives`<br>`weights` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<GltfModel.Primitive> primitives()` | – | – | – | – |
| `float[] weights()` | – | – | – | – |

## `GltfModel.Node`

```text
static final record GltfModel.Node
```

Szenenknoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name (eindeutig nicht garantiert) |
| `parent` | `int` | Elternknoten oder -1 |
| `children` | `int[]` | Kinder |
| `trs` | `float[]` | Translation, Rotation (xyzw), Skalierung (10 Werte) |
| `mesh` | `int` | Mesh-Index oder -1 |
| `skin` | `int` | Skin-Index oder -1 |
| `camera` | `int` | Kamera-Index oder -1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String name, int parent, int[] children, float[] trs, int mesh, int skin, int camera)` | – | `name`<br>`parent`<br>`children`<br>`trs`<br>`mesh`<br>`skin`<br>`camera` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int parent()` | – | – | – | – |
| `int[] children()` | – | – | – | – |
| `float[] trs()` | – | – | – | – |
| `int mesh()` | – | – | – | – |
| `int skin()` | – | – | – | – |
| `int camera()` | – | – | – | – |

## `GltfModel.Primitive`

```text
static final record GltfModel.Primitive
```

Teilnetz eines Meshes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `attributes` | `Map<String, GltfAccessor>` | Attribute nach glTF-Name (`POSITION`, `NORMAL`, …) |
| `indices` | `GltfAccessor` | Indizes oder `null` |
| `material` | `int` | Materialindex oder -1 |
| `mode` | `int` | glTF-Primitivmodus (identisch zur GL-Konstante) |
| `targets` | `List<Map<String, GltfAccessor>>` | Morph-Targets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Primitive(Map<String, GltfAccessor> attributes, GltfAccessor indices, int material, int mode, List<Map<String, GltfAccessor>> targets)` | – | `attributes`<br>`indices`<br>`material`<br>`mode`<br>`targets` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, GltfAccessor> attributes()` | – | – | – | – |
| `GltfAccessor indices()` | – | – | – | – |
| `int material()` | – | – | – | – |
| `int mode()` | – | – | – | – |
| `List<Map<String, GltfAccessor>> targets()` | – | – | – | – |

## `GltfModel.Rig`

```text
static final record GltfModel.Rig
```

Aus einem Skin gebautes Engine-Skelett.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `skeleton` | `SkeletonAsset` | Skelett (Gelenke samt Vorfahren, Eltern vor Kindern) |
| `jointToBone` | `int[]` | Knochenindex je Skin-Gelenk (Werte aus `JOINTS_0`) |
| `boneToNode` | `int[]` | Knoten je Knochen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rig(SkeletonAsset skeleton, int[] jointToBone, int[] boneToNode)` | – | `skeleton`<br>`jointToBone`<br>`boneToNode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SkeletonAsset skeleton()` | – | – | – | – |
| `int[] jointToBone()` | – | – | – | – |
| `int[] boneToNode()` | – | – | – | – |

## `GltfModel.Skin`

```text
static final record GltfModel.Skin
```

Skin.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `joints` | `int[]` | Gelenk-Knoten |
| `inverseBindMatrices` | `GltfAccessor` | MAT4-Accessor oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Skin(String name, int[] joints, GltfAccessor inverseBindMatrices)` | – | `name`<br>`joints`<br>`inverseBindMatrices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int[] joints()` | – | – | – | – |
| `GltfAccessor inverseBindMatrices()` | – | – | – | – |

## `GlUiDrawBackend`

```text
final class GlUiDrawBackend implements UiDrawListCompiler.DrawBackend, AutoCloseable
```

GL-3.3-Seite des `UiDrawListCompiler` (`#1831`): je Gruppe genau ein `glMultiDrawElementsBaseVertex` (`glMultiDrawElementsIndirect` gibt es erst ab GL 4.3). Vertexpositionen sind Framebuffer-Pixel mit Ursprung unten links.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlUiDrawBackend(IntUnaryOperator textureOfAtlas)` | Legt Shader und Puffer an (GL-Kontext erforderlich). | `textureOfAtlas`: liefert zur Atlas-ID das GL-Texturhandle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(UiDrawListCompiler.DrawList list, int viewportWidth, int viewportHeight)` | Lädt die Geometrie hoch und bindet Shader und Puffer; danach `UiDrawListCompiler#submit` aufrufen. | `list`: DrawList<br>`viewportWidth`: Zielbreite in Pixeln<br>`viewportHeight`: Zielhöhe in Pixeln | – | – |
| `void setScissor(UiDrawListCompiler.Scissor scissor)` | – | `scissor` | – | – |
| `void bindAtlas(int atlasId)` | – | `atlasId` | – | – |
| `void multiDrawElementsIndirect(int firstCommand, int commandCount)` | – | `firstCommand`<br>`commandCount` | – | – |
| `void close()` | – | – | – | – |

## `GlVertexPullingRenderer`

```text
final class GlVertexPullingRenderer implements AutoCloseable
```

OpenGL-Umsetzung des Vertex-Pullings (`#4649`) für OpenGL 3.3/4.1 (kein SSBO, keine Geräteadressen): Vertex-, Instanz- und Materialdaten liegen in Buffer-Texturen (`samplerBuffer`); der Draw-Aufruf nutzt ein VAO ganz ohne aktivierte Vertex-Attribute. Das Ergebnis entspricht dem klassischen Attributpfad (`VertexPulling#SHADE_GLSL`). Muss auf dem Thread mit aktuellem OpenGL-Kontext benutzt werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlVertexPullingRenderer()` | Kompiliert die Shader und legt das (attributlose) VAO an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int link(String vertexSource, String fragmentSource)` | Kompiliert und linkt ein Shader-Paar; auch vom Referenzpfad der Tests genutzt. | `vertexSource`: Vertex-Shader<br>`fragmentSource`: Fragment-Shader | Programm-Objekt | – |
| `void upload(float[] vertices, int[] indices, float[] instances, float[] materials)` | Lädt die Szene hoch. | `vertices`: Vertexdaten (`VertexPulling#VERTEX_FLOATS` Floats je Vertex)<br>`indices`: Indexdaten<br>`instances`: Instanzdaten (`VertexPulling#INSTANCE_FLOATS` Floats je Instanz)<br>`materials`: Materialdaten (`VertexPulling#MATERIAL_FLOATS` Floats je Material) | – | – |
| `void draw(float[] viewProj, float[] light)` | Zeichnet alle Instanzen mit einem einzigen Instanced-Draw ohne Vertex-Attribute. | `viewProj`: Matrix spaltenweise (16 Floats)<br>`light`: Lichtrichtung (3 Floats) | – | – |
| `int enabledVertexAttributeCount()` | Zählt die aktivierten Vertex-Attribut-Arrays des Pulling-VAOs (muss 0 sein). | – | Anzahl aktivierter Attribute | – |
| `void close()` | Gibt alle GL-Objekte frei. | – | – | – |

## `GlVolumetricLightRenderer`

```text
final class GlVolumetricLightRenderer implements AutoCloseable
```

OpenGL-3.3-Fassung der God-Rays von `VolumetricLight2D` (`#1448`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlVolumetricLightRenderer(VolumetricLight2D light)` | Erstellt den Renderer (GL-Objekte entstehen beim ersten Zeichnen). | `light`: Simulationsdaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int framebuffer)` | Zeichnet in das Ziel-Framebuffer (GL-Kontext nötig). | `framebuffer`: Ziel in Gittergröße | – | – |
| `void close()` | – | – | – | – |

## `GlWaterCausticsRenderer`

```text
final class GlWaterCausticsRenderer implements AutoCloseable
```

OpenGL-3.3-Fassung der Kaustik-Berechnung von `WaterCausticsPass` (`#1443`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlWaterCausticsRenderer(WaterCausticsPass water)` | Erstellt den Renderer (GL-Objekte entstehen beim ersten Zeichnen). | `water`: Simulationsdaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int framebuffer)` | Zeichnet in das Ziel-Framebuffer (GL-Kontext nötig). | `framebuffer`: Ziel in Gittergröße | – | – |
| `void close()` | – | – | – | – |

## `GlyphAtlas`

```text
final class GlyphAtlas implements AutoCloseable
```

LRU-Glyphenatlas mit festem Speicherbudget und Seiten-Defragmentierung (`#2647`). Verwaltet quadratische Atlas-Seiten (Standard 2048×2048) im Format `Format#R8` (Raster-Coverage) oder `Format#RGBA8` (MSDF/Farbe). Die Gesamtgröße aller allokierten Seiten bleibt strikt unter dem Budget (`seiten × seitenbytes < budget`); ist das Budget erschöpft, werden die am längsten ungenutzten Glyphen verdrängt (Least Recently Used). Platz wird per Shelf-Packing in Bändern vergeben; leere Bänder verschmelzen vertikal. `compact()` packt alle lebenden Glyphen höhensortiert neu und gibt leere Seiten an den `PageStorage` zurück (Aufruf bei Szenenwechseln). Die Pixel liegen zusätzlich in einem CPU-Schatten (`byte[]` je Seite), damit die Kompaktierung ohne zusätzlichen GPU-Speicher und ohne `glCopyImageSubData` (GL 4.3) auskommt. Die Klasse ist nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphAtlas(GlyphAtlas.PageStorage storage, GlyphAtlas.Format format, int pageSize, long budgetBytes)` | Erzeugt einen Atlas. | `storage`: Seitenspeicher<br>`format`: Pixelformat aller Seiten<br>`pageSize`: Kantenlänge einer Seite (z. B. 2048)<br>`budgetBytes`: Budget für alle Seiten zusammen; die Summe bleibt strikt darunter | `IllegalArgumentException`: wenn nicht einmal eine Seite strikt unter das Budget passt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GlyphAtlas.Format format()` | Liefert das Pixelformat der Seiten. | – | Format | – |
| `void setEvictionListener(LongConsumer listener)` | Registriert einen Beobachter, der bei jeder Verdrängung den Schlüssel erhält. | `listener`: Beobachter | – | – |
| `GlyphAtlas.GlyphRegion put(long key, int width, int height, byte[] pixels)` | Fügt eine Glyphe ein oder ersetzt sie; verdrängt bei Bedarf die am längsten ungenutzten Glyphen. | `key`: Glyphen-Schlüssel (frei wählbar, z. B. Font/Codepoint/Größe)<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`pixels`: zeilenweise Pixel (`width*height*bytesPerPixel` Bytes) | Atlas-Position | `IllegalArgumentException`: wenn die Glyphe größer als eine Seite ist oder die Pixelmenge nicht passt |
| `GlyphAtlas.GlyphRegion get(long key)` | Sucht eine Glyphe und markiert sie als zuletzt benutzt. | `key`: Glyphen-Schlüssel | Position oder `null`, wenn nicht (mehr) vorhanden | – |
| `boolean contains(long key)` | Prüft die Existenz einer Glyphe, ohne die LRU-Reihenfolge zu ändern. | `key`: Glyphen-Schlüssel | `true`, wenn vorhanden | – |
| `byte[] readPixels(long key)` | Liest die gespeicherten Pixel einer Glyphe (aus dem CPU-Schatten); ändert die LRU-Reihenfolge nicht. | `key`: Glyphen-Schlüssel | Pixelkopie oder `null` | – |
| `boolean remove(long key)` | Entfernt eine Glyphe und gibt ihren Platz frei. | `key`: Glyphen-Schlüssel | `true`, wenn sie vorhanden war | – |
| `GlyphAtlas.CompactionResult compact()` | Packt alle lebenden Glyphen neu (höhensortiert, ohne Lücken) und gibt leere Seiten frei. Gedacht für Szenenwechsel; die LRU-Reihenfolge bleibt erhalten. Nach dem Aufruf können sich `GlyphRegion`s geändert haben (`generation()` steigt). | – | Kennzahlen der Kompaktierung | – |
| `long allocatedBytes()` | Liefert die aktuell allokierten Seitenbytes (Summe aller Seiten). | – | Bytes | – |
| `long peakAllocatedBytes()` | Liefert den Höchststand der allokierten Seitenbytes seit Erzeugung. | – | Bytes | – |
| `int pageSize()` | Liefert die Kantenlänge einer Seite in Pixeln. | – | Pixel | – |
| `long budgetBytes()` | Liefert das konfigurierte Budget. | – | Bytes | – |
| `int pageCount()` | Liefert die aktuelle Seitenzahl. | – | Seiten | – |
| `int maxPages()` | Liefert die maximal erlaubte Seitenzahl (strikt unter dem Budget). | – | Seiten | – |
| `int glyphCount()` | Liefert die Zahl gespeicherter Glyphen. | – | Glyphen | – |
| `long hits()` | Liefert die Zahl der Treffer von `get(long)`. | – | Treffer | – |
| `long misses()` | Liefert die Zahl der Einfügungen (`put`). | – | Einfügungen | – |
| `long evictions()` | Liefert die Zahl verdrängter Glyphen. | – | Verdrängungen | – |
| `long compactions()` | Liefert die Zahl der Kompaktierungen. | – | Kompaktierungen | – |
| `int generation()` | Liefert den Layout-Zähler; er steigt, wenn `compact()` Regionen verschoben hat. | – | Generation | – |
| `double occupancy()` | Liefert den Anteil belegter Fläche an der Gesamtfläche der Seiten (0..1). | – | Belegungsgrad | – |
| `void close()` | – | – | – | – |

## `GlyphAtlas.CompactionResult`

```text
static final record GlyphAtlas.CompactionResult
```

Ergebnis einer Kompaktierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pagesBefore` | `int` | Seitenzahl vor der Kompaktierung |
| `pagesAfter` | `int` | Seitenzahl danach |
| `glyphsMoved` | `int` | neu platzierte Glyphen |
| `glyphsLost` | `int` | Glyphen, die nicht mehr passten und verdrängt wurden |
| `bytesFreed` | `long` | an den Speicher zurückgegebene Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompactionResult(int pagesBefore, int pagesAfter, int glyphsMoved, int glyphsLost, long bytesFreed)` | – | `pagesBefore`<br>`pagesAfter`<br>`glyphsMoved`<br>`glyphsLost`<br>`bytesFreed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int pagesBefore()` | – | – | – | – |
| `int pagesAfter()` | – | – | – | – |
| `int glyphsMoved()` | – | – | – | – |
| `int glyphsLost()` | – | – | – | – |
| `long bytesFreed()` | – | – | – | – |

## `GlyphAtlas.Format`

```text
static final enum GlyphAtlas.Format
```

Pixelformat einer Atlas-Seite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `R8` | Ein Byte je Pixel (Coverage / SDF). |
| `RGBA8` | Vier Bytes je Pixel (MSDF, Farbglyphen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlyphAtlas.Format[] values()` | – | – | – | – |
| `static GlyphAtlas.Format valueOf(String name)` | – | `name` | – | – |
| `int bytesPerPixel()` | Liefert die Bytes je Pixel. | – | 1 oder 4 | – |

## `GlyphAtlas.GlyphRegion`

```text
static final record GlyphAtlas.GlyphRegion
```

Position einer Glyphe im Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `page` | `int` | Index der Seite (Handle des `PageStorage`) |
| `x` | `int` | linke Kante in Pixeln |
| `y` | `int` | obere Kante in Pixeln |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphRegion(int page, int x, int y, int width, int height)` | – | `page`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int page()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `GlyphAtlas.PageStorage`

```text
static interface GlyphAtlas.PageStorage
```

Austauschbarer Speicher der Atlas-Seiten (GPU-Texturen oder Zähler für Headless-Läufe).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int allocatePage(int size, GlyphAtlas.Format format)` | Legt eine neue, leere Seite an. | `size`: Kantenlänge in Pixeln<br>`format`: Pixelformat | Seiten-Handle (z. B. GL-Textur-Name) | – |
| `void upload(int page, int x, int y, int width, int height, byte[] pixels)` | Schreibt einen Pixelblock in eine Seite. | `page`: Seiten-Handle<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`pixels`: Zeilenweise Pixeldaten (`width*height*bytesPerPixel` Bytes) | – | – |
| `void freePage(int page)` | Gibt eine Seite frei. | `page`: Seiten-Handle | – | – |

## `GlyphAtlasGlStorage`

```text
final class GlyphAtlasGlStorage implements GlyphAtlas.PageStorage
```

OpenGL-Seitenspeicher für `GlyphAtlas` (`#2647`): jede Seite ist eine `GL_TEXTURE_2D` im Format `R8` oder `RGBA8`. Benötigt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphAtlasGlStorage()` | Erzeugt einen leeren Speicher; Texturen entstehen erst durch `allocatePage(int, GlyphAtlas.Format)`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int allocatePage(int size, GlyphAtlas.Format format)` | – | `size`<br>`format` | – | – |
| `void upload(int page, int x, int y, int width, int height, byte[] pixels)` | – | `page`<br>`x`<br>`y`<br>`width`<br>`height`<br>`pixels` | – | – |
| `void freePage(int page)` | – | `page` | – | – |
| `int livePages()` | Liefert die Anzahl derzeit allokierter Seiten dieses Speichers. | – | Seitenzahl | – |

## `GoboProjector2D`

```text
final class GoboProjector2D
```

Gobo-Projektion durch 2D-Punkt- und Spotlichter (`#1461`). Die Maske wird auf die komponierte Bühne (Hintergrund und Figuren) multipliziert und gefiltert addiert. Außerhalb des Kegels und der Reichweite ist der Beitrag exakt 0; die Textur-UV wird auf die Texelmitten geklemmt, sodass auch `GL_REPEAT` nicht wiederholt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_HALF_ANGLE` | `double` | – | Größter halber Öffnungswinkel eines Spots in Radiant. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uScene; uniform sampler2D uGobo; uniform vec2 uSize; uniform vec2 uLightPos; uniform vec2 uLightDir; uniform float uTanHalf; uniform float uRange; uniform vec3 uColor; out vec4 fragColor; void main() { vec4 scene = texture(uScene, vUv); vec2 rel = vUv * uSize - uLightPos; vec2 uv; float fall; if (uTanHalf > 0.0) { float forward = dot(rel, uLightDir); float lateral = dot(rel, vec2(-uLightDir.y, uLightDir.x)); if (forward <= 0.0 \|\| forward >= uRange \|\| abs(lateral) > forward * uTanHalf) { fragColor = scene; return; } uv = vec2(0.5 + 0.5 * lateral / (forward * uTanHalf), forward / uRange); fall = 1.0 - forward / uRange; } else { float d = length(rel); if (d >= uRange) { fragColor = scene; return; } uv = rel / (2.0 * uRange) + 0.5; fall = 1.0 - d / uRange; } vec2 halfTexel = 0.5 / vec2(textureSize(uGobo, 0)); vec3 gobo = textureLod(uGobo, clamp(uv, halfTexel, 1.0 - halfTexel), 0.0).rgb; fragColor = vec4(scene.rgb + scene.rgb * gobo * uColor * fall, scene.a); } "` | Fragment-Shader; `uSize` ist die Bühnengröße in Weltpixeln, `vUv` läuft über die Bühne. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] project(GoboProjector2D.Light light, double px, double py)` | CPU-Referenz der Projektion. | `light`: Licht<br>`px`: Punkt X<br>`py`: Punkt Y | `{u, v, abfall}` oder `null` außerhalb des Lichts | – |

## `GoboProjector2D.Light`

```text
static final record GoboProjector2D.Light
```

Licht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position X |
| `y` | `double` | Position Y |
| `dirX` | `double` | Richtung X (normiert), bei Punktlicht ohne Bedeutung |
| `dirY` | `double` | Richtung Y |
| `halfAngle` | `double` | halber Öffnungswinkel in Radiant, `0` = Punktlicht |
| `range` | `double` | Reichweite in Weltpixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(double x, double y, double dirX, double dirY, double halfAngle, double range)` | Prüft und normiert. | `x`<br>`y`<br>`dirX`<br>`dirY`<br>`halfAngle`<br>`range` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double tanHalf()` | Wert des Uniforms `uTanHalf`. | – | Tangens des halben Winkels, 0 beim Punktlicht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double dirX()` | – | – | – | – |
| `double dirY()` | – | – | – | – |
| `double halfAngle()` | – | – | – | – |
| `double range()` | – | – | – | – |

## `GpuDebugMarker`

```text
final class GpuDebugMarker
```

Debug-Marker für Render-Graph-Pässe (`#1510`): hierarchische Klartext-Gruppen über `DebugUtilsBackend` – für OpenGL per `glPushDebugGroup` (`KHR_debug`), für Vulkan per `vkCmdBeginDebugUtilsLabelEXT` eines entsprechenden Backends. Ohne Unterstützung (macOS-OpenGL) wirkungslos.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuDebugMarker(DebugUtilsBackend backend)` | Erzeugt einen Marker. | `backend`: Ziel oder `null` für wirkungslose Marker | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuDebugMarker openGl()` | Marker für den aktuellen GL-Kontext; wirkungslos ohne `KHR_debug`/GL 4.3. | – | Marker | – |
| `boolean isActive()` | Ob Marker wirklich ankommen. | – | `true` mit Backend | – |
| `GpuDebugMarker.Group group(String name)` | Öffnet eine (verschachtelbare) Gruppe. | `name`: Klartextname | Gruppe | – |
| `FrameGraph2D.PassExecutor labeled(FrameGraph2D.PassExecutor inner)` | Umhüllt einen Render-Graph-Pass mit einer Gruppe seines Namens. | `inner`: Pass | annotierter Pass | – |

## `GpuDebugMarker.Group`

```text
static interface GpuDebugMarker.Group extends AutoCloseable
```

Offene Gruppe; `close()` beendet sie.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | – | – | – | – |

## `GpuFoliageInstancer`

```text
final class GpuFoliageInstancer implements AutoCloseable
```

GPU-Foliage-Instancing mit GPU-Culling (Entfernung, Frustum, Hierarchical-Z) und LOD-Auswahl für hunderttausende Gras- und Strauch-Instanzen (`#3837`). Ablauf je Frame: `beginFrame` lädt die Per-Frame-Daten (View-Projection, Frustum-Ebenen, Kamera, LOD-/Hi-Z-Parameter) in einen Uniform-Buffer; `draw` setzt dann genau einen `glDrawArraysInstanced`-Aufruf über die gesamte statische Instanzliste ab. Das Culling findet vollständig im Vertex-Shader statt: Je Instanz werden Sichtweite, LOD-Klasse, Hüllkugel gegen die sechs Frustum-Ebenen und die projizierte Hüllbox gegen die Hi-Z-Pyramide (Mip passend zur Bildschirmgröße, vier Abtastungen) geprüft; verworfene Instanzen und die von der LOD-Klasse nicht benötigten Quads (LOD 0: 3, LOD 1: 2, LOD 2: 1 gekreuzte Quads) erzeugen entartete Dreiecke, die vor der Rasterisierung entfallen. Die CPU kennt die sichtbare Menge nie, liest nichts zurück und löst keine Synchronisation aus. Abweichung von der Beschreibung: Compute-Shader und `glMultiDrawElementsIndirect` benötigen OpenGL ≥ 4.3 und fehlen auf OpenGL 4.1 (macOS). Ein Geometry-Shader-/Transform-Feedback-Pfad mit `glDrawTransformFeedback` wurde gemessen und verworfen, weil der Treiber dabei auf die GPU wartet (mehrere Millisekunden CPU-Zeit). Ein 4.3-Pfad mit Compute-Culling, Kompaktierung und MDI ist nicht implementiert. `countVisible` bestimmt zu Diagnosezwecken per Geometry-Shader und `GL_PRIMITIVES_GENERATED`-Query dieselbe Sichtbarkeitsentscheidung (gemeinsamer GLSL-Code) je LOD-Klasse; das ist kein Teil des Frame-Pfads. Instanzdaten: `INSTANCE_FLOATS` Floats (`x, y, z, scale, yaw, variation, 0, 0`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INSTANCE_FLOATS` | `int` | `8` | Floats je Instanz: `(x, y, z, scale)` und `(yaw, variation, reserviert, reserviert)`. |
| `LODS` | `int` | `3` | Anzahl der LOD-Klassen. |
| `HALF_WIDTH` | `float` | `0.35` | Halbe Büschelbreite relativ zur Skalierung. |
| `HEIGHT` | `float` | `0.8` | Büschelhöhe relativ zur Skalierung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuFoliageInstancer(int capacity)` | Legt Shader und Puffer an (aktueller GL-Kontext 3.3 Core oder neuer). | `capacity`: maximale Instanzzahl | `IllegalArgumentException`: bei `capacity < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setRanges(float lod0, float lod1, float max, float bias)` | Setzt die LOD- und Sichtweiten. | `lod0`: Entfernung, bis zu der LOD 0 (3 Quads) gilt<br>`lod1`: Entfernung, bis zu der LOD 1 (2 Quads) gilt; darüber LOD 2 (1 Quad)<br>`max`: Sichtweite; weiter entfernte Instanzen werden verworfen<br>`bias`: Tiefen-Toleranz des Hi-Z-Tests (in Tiefenpuffereinheiten) | – | `IllegalArgumentException`: wenn `0 < lod0 < lod1 < max` nicht gilt |
| `void setInstances(float[] data, int count)` | Lädt die (statischen) Instanzen hoch. | `data`: `INSTANCE_FLOATS` Floats je Instanz<br>`count`: Instanzzahl (`<= capacity`) | – | `IllegalArgumentException`: bei zu kleinem Array oder zu vielen Instanzen |
| `int count()` | Anzahl der geladenen Instanzen. | – | Instanzen | – |
| `static float[] frustumPlanes(float[] m)` | Sechs normierte Frustum-Ebenen `(nx, ny, nz, d)` (innen: `n·p + d >= 0`) aus einer View-Projection-Matrix (spaltenweise, OpenGL-Clip-Raum `-w <= z <= w`). | `m`: View-Projection-Matrix, 16 Floats | 24 Floats (links, rechts, unten, oben, nah, fern) | – |
| `void beginFrame(float[] viewProjection, double camX, double camY, double camZ, int hizTexture, int hizWidth, int hizHeight, int hizLevels)` | Lädt die Per-Frame-Daten (ein Buffer-Upload, keine weiteren Uniforms). | `viewProjection`: View-Projection-Matrix (spaltenweise)<br>`camX`: Kamera X<br>`camY`: Kamera Y<br>`camZ`: Kamera Z<br>`hizTexture`: `R32F`-Hi-Z-Pyramide mit Mips (`HiZPyramid.GlBuilder#texture()`) oder `0` ohne Verdeckungstest<br>`hizWidth`: Breite von Mip 0<br>`hizHeight`: Höhe von Mip 0<br>`hizLevels`: Anzahl der Mips | – | – |
| `void draw()` | Zeichnet alle Instanzen mit einem einzigen instanziierten Draw-Call; das Culling (Entfernung, Frustum, Hi-Z) und die LOD-Auswahl passieren im Vertex-Shader. Nutzt die Daten des letzten `beginFrame`. Verändert Programm-, VAO- und Texturbindung (Einheit 0); Tiefentest und Culling steuert der Aufrufer. | – | – | – |
| `int[] countVisible()` | Zählt die nach Culling sichtbaren Instanzen je LOD-Klasse mit derselben Entscheidungslogik wie `draw` (Diagnose, wartet auf die GPU, nicht für den Frame-Pfad). Nutzt die Daten des letzten `beginFrame`. | – | Zähler für LOD 0, 1 und 2 | – |
| `void close()` | – | – | – | – |

## `GpuImageDiff`

```text
final class GpuImageDiff
```

Bildvergleich für Render-Tests in CI (`#1554`): SSIM, PSNR und Pixel-Delta-Heatmap, gerechnet in Fragment-Shadern (OpenGL 4.1 auf macOS kennt keine Compute-Shader). SSIM wird in Differenzform über 8×8-Blöcke der Luminanz bestimmt (`(1 − Δμ²/D1)·(1 − Var(Δ)/D2)`), damit identische Bilder exakt `1.0` ergeben. Bestanden oder nicht entscheidet allein das Pixel-Delta: Schon ein um 1/255 geändertes Pixel schlägt fehl.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BLOCK` | `int` | `8` | Kantenlänge eines SSIM-Blocks. |
| `MAX_REPORTED` | `int` | `16` | Höchstzahl gemeldeter Koordinaten. |
| `DELTA_GLSL` | `String` | `"#version 330 core uniform sampler2D uExpected; uniform sampler2D uActual; out vec4 fragColor; void main() { ivec2 p = ivec2(gl_FragCoord.xy); vec4 d = abs(texelFetch(uExpected, p, 0) - texelFetch(uActual, p, 0)); fragColor = vec4(max(max(d.r, d.g), max(d.b, d.a)), 0.0, 0.0, 1.0); } "` | Heatmap: größte Kanalabweichung je Pixel. |
| `BLOCK_GLSL` | `String` | `"#version 330 core uniform sampler2D uExpected; uniform sampler2D uActual; out vec4 fragColor; void main() { ivec2 size = textureSize(uExpected, 0); ivec2 origin = ivec2(gl_FragCoord.xy) * 8; float sa = 0.0; float sb = 0.0; float sd = 0.0; float sse = 0.0; float n = 0.0; vec3 w = vec3(0.2126, 0.7152, 0.0722); for (int j = 0; j < 8; ++j) { for (int i = 0; i < 8; ++i) { ivec2 p = origin + ivec2(i, j); if (p.x >= size.x \|\| p.y >= size.y) { continue; } vec3 a = texelFetch(uExpected, p, 0).rgb; vec3 b = texelFetch(uActual, p, 0).rgb; sa += dot(a, w); sb += dot(b, w); sd += dot(a - b, w); sse += dot(a - b, a - b); n += 1.0; } } float ma = sa / n; float mb = sb / n; float md = sd / n; float va = 0.0; float vb = 0.0; float vd = 0.0; for (int j = 0; j < 8; ++j) { for (int i = 0; i < 8; ++i) { ivec2 p = origin + ivec2(i, j); if (p.x >= size.x \|\| p.y >= size.y) { continue; } vec3 a = texelFetch(uExpected, p, 0).rgb; vec3 b = texelFetch(uActual, p, 0).rgb; va += (dot(a, w) - ma) * (dot(a, w) - ma); vb += (dot(b, w) - mb) * (dot(b, w) - mb); vd += (dot(a - b, w) - md) * (dot(a - b, w) - md); } } float t1 = md * md / (ma * ma + mb * mb + 0.0001); float t2 = vd / n / ((va + vb) / n + 0.0009); fragColor = vec4(t1 + t2 - t1 * t2, sse, n, 1.0); } "` | Blockstatistik: `1 − SSIM` (R), Summe der Fehlerquadrate (G), Pixelzahl (B). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuImageDiff.Result compare(float[] expected, float[] actual, int width, int height)` | CPU-Referenz. | `expected`: Soll, `3·w·h` in `0..1`<br>`actual`: Ist, gleiche Größe<br>`width`: Breite<br>`height`: Höhe | Ergebnis | – |

## `GpuImageDiff.GlPass`

```text
static final class GpuImageDiff.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt die Programme an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GpuImageDiff.Result compare(int expected, int actual, int width, int height)` | Vergleicht zwei Texturen gleicher Größe. | `expected`: Soll-Textur<br>`actual`: Ist-Textur<br>`width`: Breite<br>`height`: Höhe | Ergebnis | – |
| `void close()` | – | – | – | – |

## `GpuImageDiff.Result`

```text
static final record GpuImageDiff.Result
```

Vergleichsergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ssim` | `double` | mittlere strukturelle Ähnlichkeit |
| `psnr` | `double` | Signal-Rausch-Abstand in dB (`+∞` bei identischen Bildern) |
| `changedPixels` | `int` | Zahl abweichender Pixel |
| `coordinates` | `List<int[]>` | erste abweichende Koordinaten `{x, y}` (Zeile 0 = erste Datenzeile) |
| `heatmap` | `float[]` | größte Kanalabweichung je Pixel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(double ssim, double psnr, int changedPixels, List<int[]> coordinates, float[] heatmap)` | – | `ssim`<br>`psnr`<br>`changedPixels`<br>`coordinates`<br>`heatmap` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int exitCode()` | Exit-Code für CI. | – | `0` bei identischen Bildern, sonst `1` | – |
| `String report()` | Fehlermeldung mit Koordinaten. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double ssim()` | – | – | – | – |
| `double psnr()` | – | – | – | – |
| `int changedPixels()` | – | – | – | – |
| `List<int[]> coordinates()` | – | – | – | – |
| `float[] heatmap()` | – | – | – | – |

## `GpuTextureFormat`

```text
final enum GpuTextureFormat
```

Texturformate für Render-Graph-Ressourcen und G-Buffer-Attachments (`#1422`, `#1423`) mit zugehörigem OpenGL-Internal-Format und Speicherbedarf pro Pixel. Seit `#1622` auch Tiefenformate für den 3D-Render-Graphen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit UNORM je Kanal, vier Kanäle (`GL_RGBA8`). |
| `RGBA16` | 16 Bit UNORM je Kanal, vier Kanäle (`GL_RGBA16`) — bandingfreie Normalen. |
| `RGB10_A2` | 10 Bit UNORM je Farbkanal, 2 Bit Alpha (`GL_RGB10_A2`) — Albedo im Deferred-G-Buffer. |
| `RGBA16F` | 16-Bit-Halbfloat je Kanal, vier Kanäle (`GL_RGBA16F`) — HDR-Farbe. |
| `RG16F` | 16-Bit-Halbfloat, zwei Kanäle (`GL_RG16F`). |
| `R16F` | 16-Bit-Halbfloat, ein Kanal (`GL_R16F`) — z. B. Distanzfelder. |
| `R32F` | 32-Bit-Float, ein Kanal (`GL_R32F`). |
| `DEPTH32F` | 32-Bit-Float-Tiefe (`GL_DEPTH_COMPONENT32F`) — Reversed-Z-Tiefenpuffer und Shadow-Maps. |
| `DEPTH24_STENCIL8` | 24-Bit-Tiefe mit 8-Bit-Stencil (`GL_DEPTH24_STENCIL8`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuTextureFormat[] values()` | – | – | – | – |
| `static GpuTextureFormat valueOf(String name)` | – | `name` | – | – |
| `boolean isDepth()` | Gibt an, ob es sich um ein Tiefen-(Stencil-)Format handelt (Depth-Attachment statt Color-Attachment). | – | `true` für Tiefenformate | – |
| `int bytesPerPixel()` | Liefert den Speicherbedarf eines Pixels. | – | Bytes pro Pixel | – |
| `int glInternalFormat()` | Liefert die OpenGL-Konstante des Internal-Formats (für `glTexImage2D`/`glTexStorage2D`). | – | GL-Internal-Format | – |

## `GpuUploadQueue`

```text
final class GpuUploadQueue
```

Zeitbudgetierte GPU-Upload-Warteschlange (`#5645`). Beliebige Threads reihen Uploads ein; nur `processFrame()` führt GL-Aufrufe aus und muss daher auf dem Render-Thread laufen. Große Uploads werden in Scheiben zu höchstens `{@value #SLICE_BYTES}` Bytes zerlegt. Ein Frame führt mindestens einen Schritt aus (Fortschritt auch bei sehr kleinem Budget) und beginnt weitere nur, solange das Budget nicht verbraucht ist; das Budget kann also um einen Schritt überschritten werden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SLICE_BYTES` | `int` | `262144` | Maximale Bytes je Upload-Scheibe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuUploadQueue(long budgetNanos)` | Erzeugt eine Warteschlange mit `System#nanoTime()` als Uhr. | `budgetNanos`: Zeitbudget je Frame in Nanosekunden | – |
| `GpuUploadQueue(long budgetNanos, LongSupplier clock)` | Erzeugt eine Warteschlange mit eigener Uhr. | `budgetNanos`: Zeitbudget je Frame in Nanosekunden (`> 0`)<br>`clock`: monotone Uhr in Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enqueue(Runnable step)` | Reiht einen einzelnen Upload-Schritt ein. | `step`: auf dem Render-Thread auszuführende Arbeit | – | – |
| `int processFrame()` | Führt Schritte aus, bis das Zeitbudget verbraucht oder die Warteschlange leer ist. | – | Anzahl ausgeführter Schritte | – |
| `int pendingSteps()` | Anzahl noch ausstehender Schritte. | – | Warteschlangenlänge | – |
| `CompletableFuture<Texture> uploadTexture(String name, int width, int height, byte[] straightRgba)` | Reiht einen RGBA8-Textur-Upload ein. Die Premultiplication läuft im aufrufenden Thread. | `name`: Diagnosename<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`straightRgba`: nicht vormultipliziertes RGBA8 | wird auf dem Render-Thread mit der fertigen Textur abgeschlossen | `IllegalArgumentException`: bei unpassender Puffergröße |
| `CompletableFuture<Integer> uploadBuffer(byte[] data)` | Reiht einen Puffer-Upload ein (`GL_STATIC_DRAW`; die ID kann an jedes Ziel gebunden werden). | `data`: Pufferinhalt (wird kopiert, nicht leer) | wird auf dem Render-Thread mit der Puffer-ID abgeschlossen | – |

## `GraphemeClusterCursor`

```text
final class GraphemeClusterCursor
```

UAX-#29-Grapheme-Cluster-Cursor und -Typewriter (`#2630`). Segmentiert Text strikt nach Extended Grapheme Clusters statt nach UTF-16-Codeunits, damit Typewriter-Fortschritt, Textselektion, Cursorbewegung und Löschvorgänge Emoji-ZWJ-Sequenzen (`👨‍👩‍👧‍👦`), Flaggen, Hautton-Modifier, Hangul-Silben und Devanagari-Konjunkte (`क्ष`) niemals zerschneiden. Basis ist die JDK-21-UAX-#29-Segmentierung (`BreakIterator#getCharacterInstance`, Unicode 15.0); die Indic-Konjunkt-Regel `GB9c` (Unicode 15.1) wird hier ergänzt: ein Konsonant, gefolgt von Extend/Linker-Zeichen mit mindestens einem Linker (Virama), bindet den folgenden Konsonanten an. Eine Instanz ist unveränderlich und thread-sicher; die Grenzen werden einmal beim Erzeugen berechnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GraphemeClusterCursor(String text)` | Erzeugt einen Cursor über dem Text. | `text`: Text (nicht `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> clusters(String text)` | Segmentiert den Text in Grapheme Cluster. | `text`: Text | Cluster in Textreihenfolge; ihre Verkettung ergibt `text` | – |
| `List<String> clusters()` | Liefert alle Cluster dieser Instanz. | – | Cluster in Textreihenfolge | – |
| `int clusterCount()` | Liefert die Anzahl der Grapheme Cluster. | – | Anzahl (0 bei leerem Text) | – |
| `int boundaryAt(int clusterIndex)` | Liefert den UTF-16-Offset der Clustergrenze mit dem gegebenen Index. | `clusterIndex`: Index `0..clusterCount()` | UTF-16-Offset der Grenze | `IndexOutOfBoundsException`: bei ungültigem Index |
| `boolean isBoundary(int offset)` | Prüft, ob ein UTF-16-Offset eine Clustergrenze ist. | `offset`: Offset `0..text.length()` | `true`, wenn dort kein Cluster beginnt oder endet, ist `false` | – |
| `int snapDown(int offset)` | Liefert die größte Clustergrenze kleiner oder gleich `offset`. | `offset`: beliebiger Offset (wird auf `0..text.length()` begrenzt) | Clustergrenze | – |
| `int snapUp(int offset)` | Liefert die kleinste Clustergrenze größer oder gleich `offset`. | `offset`: beliebiger Offset (wird auf `0..text.length()` begrenzt) | Clustergrenze | – |
| `int next(int offset)` | Cursor einen Cluster nach rechts (logisch vorwärts). | `offset`: aktuelle Position | nächste Clustergrenze oder `text.length()` | – |
| `int previous(int offset)` | Cursor einen Cluster nach links (logisch rückwärts). | `offset`: aktuelle Position | vorherige Clustergrenze oder `0` | – |
| `String typewriterPrefix(int revealedClusters)` | Typewriter-Präfix nach vollständig aufgedeckten Clustern. | `revealedClusters`: Anzahl aufgedeckter Cluster (wird auf `0..clusterCount()` begrenzt) | Teilstring, der nie mitten in einem Cluster endet | – |
| `String typewriterPrefixForCodeUnits(int revealedCodeUnits)` | Typewriter-Präfix für einen in UTF-16-Codeunits zählenden Fortschritt: ein Cluster wird erst sichtbar, wenn alle seine Codeunits aufgedeckt sind. | `revealedCodeUnits`: aufgedeckte Codeunits | Teilstring, der nie mitten in einem Cluster endet | – |
| `int[] expandSelection(int start, int end)` | Normalisiert eine Selektion auf Clustergrenzen (Anfang abrunden, Ende aufrunden). | `start`: Selektionsanfang<br>`end`: Selektionsende | Feld `{start, end}` mit `start <= end`, beide auf Clustergrenzen | – |
| `GraphemeClusterCursor.EditResult deleteBackward(int caret)` | Löscht rückwärts (Backspace) genau einen Cluster vor dem Cursor. | `caret`: Cursorposition | neuer Text und Cursor | – |
| `GraphemeClusterCursor.EditResult deleteForward(int caret)` | Löscht vorwärts (Entf) genau einen Cluster hinter dem Cursor. | `caret`: Cursorposition | neuer Text und Cursor | – |
| `GraphemeClusterCursor.EditResult deleteSelection(int start, int end)` | Löscht die auf Clustergrenzen erweiterte Selektion. | `start`: Selektionsanfang<br>`end`: Selektionsende | neuer Text und Cursor am Selektionsanfang | – |

## `GraphemeClusterCursor.EditResult`

```text
static final record GraphemeClusterCursor.EditResult
```

Ergebnis einer Bearbeitung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | neuer Text |
| `caret` | `int` | neue Cursorposition (UTF-16-Offset) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EditResult(String text, int caret)` | – | `text`<br>`caret` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int caret()` | – | – | – | – |

## `GraphicsQualityAndFramingServices`

```text
final class GraphicsQualityAndFramingServices
```

Graphics sanitization, premultiplied alpha color blending math, multi-monitor dual-window layout planning, transition refresh-rate convergence verification, rule-of-thirds dialog camera framing, gamma calibration assistant, and smooth HUD dissolve fading (`#0955`, `#0976`, `#0985`, `#0993`, `#0998`, `#1001`, `#1007`, `#1015`).

## `GraphicsQualityAndFramingServices.ColorBlendMath`

```text
static final class GraphicsQualityAndFramingServices.ColorBlendMath
```

Premultiplied-alpha Porter-Duff color math aligning CPU calculations with the fragment shader (`#0976`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorBlendMath()` | Creates a `ColorBlendMath` utility. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] premultiply(float r, float g, float b, float a)` | Converts straight RGBA in `[0, 1]` (clamping out-of-range alpha &gt; 1 or &lt; 0) to premultiplied RGBA (`#0976`). | `r`: red channel<br>`g`: green channel<br>`b`: blue channel<br>`a`: alpha channel | premultiplied `[r*a, g*a, b*a, a]` | – |
| `static float[] blendOver(float[] srcPremul, float[] dstPremul)` | Performs Porter-Duff `SRC_OVER` compositing on two premultiplied RGBA pixels. | `srcPremul`: foreground premultiplied RGBA<br>`dstPremul`: background premultiplied RGBA | composited premultiplied RGBA | – |

## `GraphicsQualityAndFramingServices.DialogCameraFramingPresets`

```text
static final class GraphicsQualityAndFramingServices.DialogCameraFramingPresets
```

Rule-of-thirds dialog composition presets automating `two_shot` and `establishing_shot` sprite framing (`#1001`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THIRD_LEFT` | `float` | `0.33333334` | Horizontal left third factor (1/3). |
| `THIRD_RIGHT` | `float` | `0.6666667` | Horizontal right third factor (2/3). |
| `PORTRAIT_VERTICAL_RATIO` | `float` | `0.85` | Standard baseline vertical anchor ratio for standing dialogue portraits. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogCameraFramingPresets()` | Creates a `DialogCameraFramingPresets` helper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void frameTwoShot(SpriteNode left, SpriteNode right, float logicalWidth, float logicalHeight)` | Frames two dialog partners symmetrically along vertical thirds (`#1001`). | `left`: left-side speaker sprite (must not be `null`)<br>`right`: right-side speaker sprite (must not be `null`)<br>`logicalWidth`: canvas logical width<br>`logicalHeight`: canvas logical height | – | – |
| `static void frameEstablishingShot(SpriteNode subject, float logicalWidth, float logicalHeight)` | Frames a wide establishing shot centering the focal sprite cleanly (`#1001`). | `subject`: focal sprite node (must not be `null`)<br>`logicalWidth`: canvas logical width<br>`logicalHeight`: canvas logical height | – | – |

## `GraphicsQualityAndFramingServices.DisplayCalibrationAssistant`

```text
static final class GraphicsQualityAndFramingServices.DisplayCalibrationAssistant
```

Brightness &amp; contrast calibration assistant storing user-selected gamma into `PreferencesState` (`#1007`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_GAMMA` | `float` | `0.5` | Minimum supported display gamma. |
| `MAX_GAMMA` | `float` | `2.2` | Maximum supported display gamma. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DisplayCalibrationAssistant()` | Creates a `DisplayCalibrationAssistant`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float applyGamma(PreferencesState prefs, float gamma)` | Applies clamped display gamma to `prefs` (`#1007`). | `prefs`: target preferences instance (must not be `null`)<br>`gamma`: requested display gamma | effective clamped gamma saved to preferences | – |
| `static float computeCalibrationStarLuminance(float gamma)` | Computes perceived star pattern luminance on dark background for calibration feedback. | `gamma`: display gamma | perceived contrast score in `[0, 1]` | – |

## `GraphicsQualityAndFramingServices.DualWindowLayoutPlanner`

```text
static final class GraphicsQualityAndFramingServices.DualWindowLayoutPlanner
```

Computes clean side-by-side Dual-Window coordinates for Studio Window A (left) and Game Window B (right) inside `glfwGetMonitorWorkarea` without edge overflow (`#0993`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WINDOW_GAP_PX` | `float` | `16.0` | Standard gap between Window A and Window B in workarea pixels. |
| `OUTER_MARGIN_PX` | `float` | `24.0` | Outer workarea padding keeping window decorations clear of taskbars/docks. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DualWindowLayoutPlanner()` | Creates a `DualWindowLayoutPlanner`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f[] computeSideBySideLayout(Rect2f workarea)` | Places Window A on the left half and Window B on the right half inside `workarea` (`#0993`). | `workarea`: usable monitor workarea rect | 2-element array `[windowARect, windowBRect]` | – |

## `GraphicsQualityAndFramingServices.HudFadeController`

```text
static final class GraphicsQualityAndFramingServices.HudFadeController
```

Smooth HUD alpha fade controller for `window hide` / `window show` cutscene transitions (`0.2 s` default dissolve) (`#1015`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DISSOLVE_SECONDS` | `double` | `0.2` | Default smooth dissolve fade duration in seconds for `window hide/show`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HudFadeController()` | Creates a `HudFadeController` initially visible at full opacity `1.0f`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void hideWithDissolve(double fadeSeconds)` | Starts smoothly fading the HUD dialogue window out to `0.0f` (`#1015`). | `fadeSeconds`: duration in seconds (`<= 0` uses `DEFAULT_DISSOLVE_SECONDS`) | – | – |
| `void showWithDissolve(double fadeSeconds)` | Starts smoothly fading the HUD dialogue window back in to `1.0f` (`#1015`). | `fadeSeconds`: duration in seconds (`<= 0` uses `DEFAULT_DISSOLVE_SECONDS`) | – | – |
| `void update(double dt)` | Advances active HUD opacity interpolation by `dt` seconds. | `dt`: frame delta time in seconds | – | – |
| `float getAlpha()` | Returns current HUD textbox opacity in `[0, 1]`. | – | current HUD alpha | – |

## `GraphicsQualityAndFramingServices.TransformSanitizer`

```text
static final class GraphicsQualityAndFramingServices.TransformSanitizer
```

Sanitizes `Transform2D` fields against `NaN`, `Infinity`, negative zoom, and out-of-range opacity so corrupted calculations never poison a render frame (`#0955`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SAFE_ZOOM` | `float` | `0.01` | Minimum non-degenerate zoom floor applied during sanitization. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransformSanitizer()` | Creates a `TransformSanitizer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Transform2D sanitize(Transform2D transform)` | Repairs any non-finite or unsafe negative transform properties in place (`#0955`). | `transform`: mutable `Transform2D` (must not be `null`) | the sanitized `transform` instance | – |

## `GraphicsQualityAndFramingServices.TransitionConvergenceVerifier`

```text
static final class GraphicsQualityAndFramingServices.TransitionConvergenceVerifier
```

Simulates `Transition` duration convergence independently of display refresh rate (e.g. 60 Hz vs 144 Hz) (`#0998`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransitionConvergenceVerifier()` | Creates a `TransitionConvergenceVerifier`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double simulateAtRate(Transition transition, int hz)` | Steps `transition` using fixed steps of `1.0 / hz` until completion (`#0998`). | `transition`: descriptor under test (must not be `null`)<br>`hz`: simulated refresh rate in Hz (`> 0`) | measured elapsed seconds until `!isActive()` | – |

## `GraphicsQualityAndFramingServices.ViewportSanitizer`

```text
static final class GraphicsQualityAndFramingServices.ViewportSanitizer
```

Guards scissor/viewport rectangles against negative dimensions and non-finite coordinates to prevent OpenGL `GL_INVALID_VALUE` errors (`#0985`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ViewportSanitizer()` | Creates a `ViewportSanitizer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f safeRect(float x, float y, float width, float height)` | Clamps negative dimensions to `0.0f` and normalizes non-finite values (`#0985`). | `x`: viewport X<br>`y`: viewport Y<br>`width`: candidate width<br>`height`: candidate height | safe non-negative `Rect2f` | – |
| `static Rect2f requireNonNegativeRect(float x, float y, float width, float height)` | Strictly rejects negative dimensions or non-finite bounds with `IllegalArgumentException`. | `x`: viewport X<br>`y`: viewport Y<br>`width`: required non-negative width<br>`height`: required non-negative height | validated `Rect2f` | – |

## `GraphicsRuntimeServices`

```text
final class GraphicsRuntimeServices
```

Cohesive suite of headless-capable 2D graphics utilities and post-processing/UI runtime helpers for KAGAYAKI: • `FramePacer` — configurable FPS cap (`30/60/120/unlimited`) and `15 FPS` idle throttle • `SoftwareRasterizer` — CPU RGBA8 rasterizer for headless screenshot &amp; UI overlap tests • `AnimatedImageDecoder` — multi-frame GIF decoder via `stbi_load_gif_from_memory` • `VectorDebugRenderer` &amp; `SpeechBubblePointer` — anti-aliased line/Bezier/bubble strips • `ColorMatrixKeyframeTimeline` — keyframed color grading transitions returning to identity • `ColorLut`, `HdrToneMapper`, `SplitViewConfig`, `SafeAreaGuides`, `AdaptiveContrastAdvisor`, `FocusVignetteController`, `ReflectionZone`, `MotionTrailTracker`, `GradientSpec`, `SoftwareCursorRenderer`, and `MaskConfig`

## `GraphicsRuntimeServices.AdaptiveContrastAdvisor`

```text
static final class GraphicsRuntimeServices.AdaptiveContrastAdvisor
```

Adaptive UI contrast advisor computing average scene luminance and suggesting higher textbox backdrop opacity in bright daylight scenes so dialogue text always remains crisp and legible.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeMeanLuminance(byte[] rgbaBytes)` | Computes average Rec. 709 relative luminance in `[0, 1]` from an RGBA8 framebuffer snapshot. | `rgbaBytes`: tightly packed RGBA8 pixel array | mean luminance in `[0, 1]` | – |
| `static float recommendBackdropAlpha(float sceneLuminance, float baseAlpha, float maxAlpha)` | Suggests elevated dark-panel opacity in `[baseAlpha, maxAlpha]` when scene luminance is bright. | `sceneLuminance`: mean scene luminance in `[0, 1]`<br>`baseAlpha`: default dark-mode backdrop opacity (e.g. `0.72f`)<br>`maxAlpha`: maximum boosted opacity (e.g. `0.94f`) | recommended textbox opacity | – |

## `GraphicsRuntimeServices.AnimatedImageDecoder`

```text
static final class GraphicsRuntimeServices.AnimatedImageDecoder
```

Multi-frame animated sticker / GIF image sequence holding straight RGBA8 frames and per-frame millisecond delays. Decodes GIF bytes natively via `STBImage#stbi_load_gif_from_memory`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame> decodeGif(byte[] gifBytes)` | Decodes an animated GIF byte buffer using `STBImage.stbi_load_gif_from_memory`. | `gifBytes`: raw animated GIF file bytes | list of `AnimatedFrame`s preserving per-frame millisecond delays | – |
| `static int resolveFrameIndexAtMs(List<GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame> frames, long elapsedMs)` | Resolves which frame index should be displayed at elapsed playback time `elapsedMs`. | `frames`: non-empty frame sequence<br>`elapsedMs`: elapsed milliseconds (`>= 0`) | zero-based active frame index | – |

## `GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame`

```text
static final record GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame
```

Immutable single decoded animation frame with exact millisecond delay.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | frame width in pixels |
| `height` | `int` | frame height in pixels |
| `delayMs` | `int` | frame display duration in milliseconds |
| `straightRgba` | `byte[]` | tightly packed RGBA8 pixels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimatedFrame(int width, int height, int delayMs, byte[] straightRgba)` | – | `width`<br>`height`<br>`delayMs`<br>`straightRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int delayMs()` | – | – | – | – |
| `byte[] straightRgba()` | – | – | – | – |

## `GraphicsRuntimeServices.ColorLut`

```text
static final class GraphicsRuntimeServices.ColorLut
```

3D strip PNG Color Lookup Table (`NxN x N` flattened horizontal strip) for filmic grading, preserving identity mapping within `<= 1` 8-bit quantization step.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GraphicsRuntimeServices.ColorLut createIdentity(int size)` | Builds an exact neutral identity strip LUT of dimension `size^3` (e.g. `16`). | `size`: cube dimension (`>= 2 && <= 64`) | identity `ColorLut` | – |
| `int[] mapRgb(int r, int g, int b)` | Looks up transformed straight RGB `[0..255]` for an input RGB triple via nearest LUT cell. | `r`: red `[0..255]`<br>`g`: green `[0..255]`<br>`b`: blue `[0..255]` | 3-element array `[rOut, gOut, bOut]` in `[0..255]` | – |
| `int getSize()` | Returns cube dimension `N` (`width = N*N, height = N`). | – | LUT cube dimension | – |

## `GraphicsRuntimeServices.ColorMatrixKeyframeTimeline`

```text
static final class GraphicsRuntimeServices.ColorMatrixKeyframeTimeline
```

Keyframed `ColorMatrix4f` timeline (`animate color`) returning cleanly to `ColorMatrix4f#identity()` once the timed flash/desaturation effect ends.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorMatrixKeyframeTimeline()` | Creates an idle timeline initialized to `ColorMatrix4f#identity()`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startFlashToIdentity(ColorMatrix4f targetMatrix, double durationSeconds)` | Starts a flash/grade timeline surging immediately toward `targetMatrix` and returning cleanly to `ColorMatrix4f#identity()` after `durationSeconds`. | `targetMatrix`: target color matrix at effect onset/peak<br>`durationSeconds`: total effect duration in seconds | – | – |
| `void update(double dt)` | Advances the timeline by `dt` seconds. | `dt`: delta time in seconds | – | – |
| `ColorMatrix4f getCurrentMatrix()` | Returns current interpolated `ColorMatrix4f`. | – | current matrix | – |
| `boolean isActive()` | Returns whether timeline playback is still running. | – | `true` if active | – |
