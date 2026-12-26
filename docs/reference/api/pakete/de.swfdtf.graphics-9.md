# `de.swfdtf.graphics`: PathTracedLightmapBaker bis ReflectionProbeBaker.FaceRenderer

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PathTracedLightmapBaker`

```text
final class PathTracedLightmapBaker
```

Progressiver Pfadtracing-Lightmapper (`#4643`) auf CPU-Basis (reines Java, parallel über Texel): Berechnet je Lightmap-Texel die einfallende, kosinusgewichtete Strahldichte `E/π` (albedo-unabhängig) über eine `LightmapBvh` mit Russian Roulette und direkter Lichtabtastung (Next Event Estimation) an Flächenlichtern. Samples werden progressiv akkumuliert (`accumulate`), bis die Ziel-Varianz erreicht ist (`bakeUntil`). Die erste Bounce-Richtung stammt aus einer je Texel Owen-skalierten, indexgemischten Sobol-(0,2)-Folge, die Lichtproben sind geschichtet, alle weiteren Zufallszahlen kommen aus einem Hash — das Ergebnis ist deterministisch und unabhängig von der Thread-Zahl. Ein Sample kann mehrere Pfade enthalten (`pathsPerSample`, Branched Path Tracing). Einschränkung: Es läuft kein Compute-Shader — OpenGL 4.1 (macOS) kennt keine Compute-Shader. Die Algorithmik (BVH-Traversierung, Russian Roulette, Akkumulation) entspricht der GPU-Variante, ist aber nur als Java-Referenz implementiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PathTracedLightmapBaker(List<PathTracedLightmapBaker.Surface> surfaces, int texelsPerSide, boolean russianRoulette, int maxDepth, int pathsPerSample, long seed)` | Erzeugt den Baker. | `surfaces`: Szene (Fläche `i` belegt die Dreiecke `2i` und `2i+1`)<br>`texelsPerSide`: Texel je Seite und gebackener Fläche<br>`russianRoulette`: Russian Roulette ab dem dritten Bounce (sonst feste Tiefe `maxDepth`)<br>`maxDepth`: maximale Zahl der Bounces<br>`pathsPerSample`: Pfade je Sample (Branched Path Tracing: gemeinsam geschichtete erste Richtungen, Mittelwert der Pfade); 1 = klassisch ein Pfad je Sample<br>`seed`: Zufallsstartwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PathTracedLightmapBaker.Surface> cornellBox()` | Erzeugt die Cornell-Box (Raum \[0,1\]³, rote linke und grüne rechte Wand, Deckenlicht, hohe und niedrige Box). | – | Flächenliste (Lichtquelle als letzte Fläche, ohne Lightmap) | – |
| `int texelCount()` | Liefert die Zahl der Texel in der Lightmap. | – | Texelzahl | – |
| `int atlasWidth()` | Liefert die Atlasbreite (gebackene Flächen nebeneinander). | – | Breite in Texeln | – |
| `int atlasHeight()` | Liefert die Atlashöhe. | – | Höhe in Texeln | – |
| `int samplesPerTexel()` | Liefert die bisher akkumulierten Samples je Texel. | – | Samples pro Pixel (jedes Sample enthält `pathsPerSample()` Pfade) | – |
| `int pathsPerSample()` | Liefert die Zahl der Pfade je Sample. | – | Pfade je Sample | – |
| `LightmapBvh bvh()` | Liefert das Dreiecks-BVH (zu Testzwecken). | – | BVH | – |
| `void accumulate(int samples)` | Akkumuliert weitere Samples für alle Texel (parallel). | `samples`: Zahl zusätzlicher Samples je Texel | – | – |
| `int bakeUntil(double targetRelativeStdError, int batch, int maxSpp)` | Backt progressiv in Blöcken, bis die mittlere relative Standardabweichung des Mittelwerts die Ziel-Varianz unterschreitet oder `maxSpp` erreicht ist. | `targetRelativeStdError`: Ziel für `meanRelativeStdError()`<br>`batch`: Samples je Durchlauf<br>`maxSpp`: harte Obergrenze der Samples je Texel | erreichte Samples je Texel | – |
| `double meanRelativeStdError()` | Liefert den Mittelwert der relativen Standardabweichung des Texel-Mittelwerts (aus der Luminanzvarianz). | – | relativer Standardfehler; `Infinity` vor dem zweiten Sample | – |
| `float[] image()` | Liefert das Lightmap-Bild (RGB je Texel, Zeile für Zeile, gebackene Flächen nebeneinander). | – | `float[atlasWidth * atlasHeight * 3]` | – |
| `static double relativeRmse(float[] image, float[] reference)` | Relativer RMSE zweier Bilder: `sqrt(mean((a-b)²)) / mean(ref)` über alle Kanalwerte. | `image`: Testbild<br>`reference`: Referenzbild | relativer RMSE (0,01 = 1 %) | – |

## `PathTracedLightmapBaker.Surface`

```text
static final record PathTracedLightmapBaker.Surface
```

Beidseitig diffuse Parallelogramm-Fläche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `origin` | `double[]` | Ursprung (3) |
| `edgeU` | `double[]` | erste Kante (3) |
| `edgeV` | `double[]` | zweite Kante (3) |
| `albedo` | `double[]` | diffuse Reflexion RGB (3) |
| `emission` | `double[]` | Strahldichte RGB (3); alles 0 = keine Lichtquelle |
| `baked` | `boolean` | `true`, wenn die Fläche Lightmap-Texel erhält |
| `normal` | `double[]` | Einheitsnormale (3) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Surface(String name, double[] origin, double[] edgeU, double[] edgeV, double[] albedo, double[] emission, boolean baked, double[] normal)` | – | `name`<br>`origin`<br>`edgeU`<br>`edgeV`<br>`albedo`<br>`emission`<br>`baked`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PathTracedLightmapBaker.Surface of(String name, double[] origin, double[] edgeU, double[] edgeV, double[] albedo, double[] emission, boolean baked, double[] reference, boolean towardReference)` | Erzeugt eine Fläche, deren Normale zur Referenzseite zeigt (bzw. von ihr weg). | `name`: Name<br>`origin`: Ursprung<br>`edgeU`: erste Kante<br>`edgeV`: zweite Kante<br>`albedo`: Albedo RGB<br>`emission`: Emission RGB<br>`baked`: mit Lightmap<br>`reference`: Referenzpunkt (3)<br>`towardReference`: `true`: Normale zeigt zum Referenzpunkt, sonst von ihm weg | Fläche | – |
| `double area()` | Liefert den Flächeninhalt. | – | Fläche | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double[] origin()` | – | – | – | – |
| `double[] edgeU()` | – | – | – | – |
| `double[] edgeV()` | – | – | – | – |
| `double[] albedo()` | – | – | – | – |
| `double[] emission()` | – | – | – | – |
| `boolean baked()` | – | – | – | – |
| `double[] normal()` | – | – | – | – |

## `PbrLighting`

```text
final class PbrLighting
```

Gemeinsame PBR-Beleuchtung (`#1631`): Cook-Torrance mit GGX-Verteilung, Smith-Schlick-Geometrie und Schlick-Fresnel für Metallic/Roughness-Materialien und Punktlichter (Radiusabfall wie bei `ClusteredForwardPlus`). Forward+ und Deferred-Hybrid benutzen dieselbe Funktion — in Java als CPU-Referenz (`shade`) und als GLSL-Baustein (`GLSL`) —, deshalb unterscheiden sich beide Pfade nur durch die Herkunft der Oberflächenwerte (Vertex-Attribute bzw. G-Buffer). Alle Positionen und Richtungen liegen im View-Space, die Kamera sitzt im Ursprung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `AMBIENT` | `float` | `0.03` | Konstante Umgebungsbeleuchtung (Anteil von `albedo · ao`). |
| `MIN_ROUGHNESS` | `float` | `0.04` | Untere Roughness-Grenze (verhindert Singularitäten der GGX-Verteilung). |
| `GLSL` | `String` | `"uniform samplerBuffer uLights; uniform usamplerBuffer uClusters; uniform usamplerBuffer uIndices; uniform vec2 uViewport; uniform float uNear; uniform float uLogFarOverNear; const float PBR_PI = 3.14159265358979; const uvec3 PBR_GRID = uvec3(16u, 9u, 24u); vec3 pbrLight(int li, vec3 p, vec3 v, vec3 n, vec3 albedo, float roughness, float metallic, vec3 f0) { vec4 positionRadius = texelFetch(uLights, li * 4); vec3 toLight = positionRadius.xyz - p; float dist = length(toLight); if (dist >= positionRadius.w \|\| dist == 0.0) { return vec3(0.0); } vec3 color = texelFetch(uLights, li * 4 + 1).rgb; vec3 l = toLight / dist; float x = dist / positionRadius.w; float att = (1.0 - x * x) * (1.0 - x * x); float nl = max(dot(n, l), 0.0); if (nl <= 0.0) { return vec3(0.0); } vec3 h = normalize(v + l); float nv = max(dot(n, v), 1.0e-4); float nh = max(dot(n, h), 0.0); float vh = max(dot(v, h), 0.0); float a = roughness * roughness; float a2 = a * a; float dd = nh * nh * (a2 - 1.0) + 1.0; float distribution = a2 / (PBR_PI * dd * dd); float k = (roughness + 1.0) * (roughness + 1.0) / 8.0; float geometry = (nv / (nv * (1.0 - k) + k)) * (nl / (nl * (1.0 - k) + k)); vec3 fresnel = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); vec3 specular = distribution * geometry * fresnel / (4.0 * nv * nl + 1.0e-4); vec3 kd = (1.0 - fresnel) * (1.0 - metallic); return (kd * albedo / PBR_PI + specular) * color * (att * nl); } vec3 shadePbr(vec3 p, vec3 n, vec3 albedo, float roughness, float metallic, float ao, vec3 emissive) { roughness = max(roughness, 0.04); vec3 v = normalize(-p); vec3 f0 = mix(vec3(0.04), albedo, metallic); float depth = -p.z; uint slice = uint(clamp(floor(log(depth / uNear) / uLogFarOverNear * float(PBR_GRID.z)), 0.0, float(PBR_GRID.z - 1u))); uvec2 tile = uvec2(clamp(gl_FragCoord.xy / uViewport * vec2(PBR_GRID.xy), vec2(0.0), vec2(PBR_GRID.xy) - 1.0)); int cluster = int(tile.x + PBR_GRID.x * (tile.y + PBR_GRID.y * slice)); uvec2 oc = texelFetch(uClusters, cluster).xy; vec3 sum = vec3(0.0); for (uint i = 0u; i < oc.y; ++i) { sum += pbrLight(int(texelFetch(uIndices, int(oc.x + i)).x), p, v, n, albedo, roughness, metallic, f0); } return sum + albedo * (0.03 * ao) + emissive; } "` | GLSL-Baustein (GLSL 4.10, ohne `#version`): deklariert die Cluster-Puffer (`uLights`, `uClusters`, `uIndices`), `uViewport`, `uNear`, `uLogFarOverNear` und liefert `vec3 shadePbr(vec3 viewPos, vec3 n, vec3 albedo, float roughness, float metallic, float ao, vec3 emissive)`; die Lichter werden über die Clustergitter-Suche von `ClusteredForwardPlus` gefunden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] shade(PbrLighting.Surface surface, float[] pos, List<PbrLighting.Light> lights)` | Beleuchtet einen Punkt (CPU-Referenz, `float`-Arithmetik wie im Shader). | `surface`: Oberfläche<br>`pos`: View-Space-Position des Punkts<br>`lights`: Lichter | Radianz `(r, g, b)` (HDR, linear) | – |

## `PbrLighting.Light`

```text
static final record PbrLighting.Light
```

Punktlicht im View-Space.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `z` | `float` | Position Z |
| `radius` | `float` | Reichweite (der Abfall endet bei `radius`) |
| `r` | `float` | Farbe rot (inklusive Intensität) |
| `g` | `float` | Farbe grün |
| `b` | `float` | Farbe blau |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(float x, float y, float z, float radius, float r, float g, float b)` | – | `x`<br>`y`<br>`z`<br>`radius`<br>`r`<br>`g`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float radius()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |

## `PbrLighting.Surface`

```text
static final record PbrLighting.Surface
```

Oberflächenwerte eines Punkts (Metallic/Roughness-Workflow).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `albedo` | `float[]` | Basisfarbe `(r, g, b)` in `0..1` |
| `normal` | `float[]` | Normale (View-Space, normalisiert) |
| `roughness` | `float` | Rauheit `0..1` |
| `metallic` | `float` | Metallizität `0..1` |
| `ao` | `float` | Umgebungsverdeckung `0..1` |
| `emissive` | `float[]` | Eigenleuchten `(r, g, b)` (HDR) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Surface(float[] albedo, float[] normal, float roughness, float metallic, float ao, float[] emissive)` | – | `albedo`<br>`normal`<br>`roughness`<br>`metallic`<br>`ao`<br>`emissive` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] albedo()` | – | – | – | – |
| `float[] normal()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `float metallic()` | – | – | – | – |
| `float ao()` | – | – | – | – |
| `float[] emissive()` | – | – | – | – |

## `PcssShadow`

```text
final class PcssShadow
```

Percentage-Closer Soft Shadows mit Blocker-Search (`#1630`, Fernando 2005): Je Pixel wird der mittlere Okkluder-Abstand zur Lichtquelle bestimmt und der Poisson-Disk-Filterradius der Schattenabfrage daraus physikalisch skaliert — die Penumbra weitet sich mit dem Abstand zwischen Okkluder und Empfänger auf, Kontaktschatten bleiben scharf. Ablauf je Empfängerpunkt `(u, v, dR)` (`dR` = lineare Tiefe zur Lichtquelle): • Blocker-Search: `Settings#blockerSamples()` Poisson-Taps im Radius `Settings#searchRadiusUv()`; Texel mit `d < dR − bias` sind Blocker, `dB` ist ihr Mittelwert. Ohne Blocker ist der Punkt beleuchtet (`1`). • Penumbra: Filterradius `r = lightSizeUv · (dR − dB)` (orthografisch/direktional) bzw. `r = lightSizeUv · (dR − dB) / dB` (perspektivisch, Punkt-/Spotlicht). • PCF: `Settings#filterSamples()` Poisson-Taps im Radius `r`; Ergebnis ist der beleuchtete Anteil. Die Klasse enthält die CPU-Referenz (`shadow`) und denselben Algorithmus als GLSL-Fragment-Baustein (`glsl(Settings)`). Die Schattenkarte enthält lineare Tiefe (kein Hardware-Vergleich), die Abfrage nutzt `NEAREST`-Zugriffe auf Texelmitten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SAMPLES` | `int` | `128` | Maximale Anzahl Poisson-Taps. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] poissonDisk()` | Liefert die Poisson-Disk-Taps (Einheitskreis, Mitchell-Best-Candidate mit festem Seed). | – | `x0, y0, x1, y1, …` (`{@value #MAX_SAMPLES}` Punkte) | – |
| `static float penumbraRadius(PcssShadow.Settings settings, float receiver, float avgBlocker)` | Berechnet die Penumbra-Breite (Radius des Filterkerns) für gegebenen Okkluder-/Empfängerabstand. | `settings`: Parameter<br>`receiver`: Tiefe des Empfängers<br>`avgBlocker`: mittlere Blocker-Tiefe | Filterradius in UV | – |
| `static float shadow(PcssShadow.ShadowMap map, PcssShadow.Settings settings, float u, float v, float receiver)` | Liefert den beleuchteten Anteil eines Empfängerpunkts (CPU-Referenz). | `map`: Schattenkarte<br>`settings`: Parameter<br>`u`: Empfänger-U<br>`v`: Empfänger-V<br>`receiver`: Empfängertiefe | `0` (voll im Schatten) bis `1` (voll beleuchtet) | – |
| `static String glsl(PcssShadow.Settings settings)` | Erzeugt den GLSL-Baustein (GLSL 3.30): `float pcssShadow(sampler2D map, int mapSize, vec2 uv, float receiverDepth)` mit denselben Poisson-Taps und derselben Rechnung wie `shadow`. | `settings`: Parameter (werden als Konstanten eingesetzt) | GLSL-Quelltext ohne `#version` | – |

## `PcssShadow.Settings`

```text
static final record PcssShadow.Settings
```

Parameter des Verfahrens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lightSizeUv` | `float` | Lichtgröße in UV je Tiefeneinheit (orthografisch: Tangens des halben Lichtwinkels) |
| `searchRadiusUv` | `float` | Suchradius der Blocker-Search in UV |
| `blockerSamples` | `int` | Anzahl Taps der Blocker-Search (`1..``{@value #MAX_SAMPLES}`) |
| `filterSamples` | `int` | Anzahl Taps des PCF (`1..``{@value #MAX_SAMPLES}`) |
| `bias` | `float` | Tiefenversatz gegen Selbstverschattung |
| `perspective` | `boolean` | `true`: Penumbra zusätzlich durch `dB` geteilt (Punkt-/Spotlicht) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(float lightSizeUv, float searchRadiusUv, int blockerSamples, int filterSamples, float bias, boolean perspective)` | Prüft die Parameter. | `lightSizeUv`: Lichtgröße<br>`searchRadiusUv`: Suchradius<br>`blockerSamples`: Blocker-Taps<br>`filterSamples`: PCF-Taps<br>`bias`: Tiefenversatz<br>`perspective`: perspektivisches Licht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float lightSizeUv()` | – | – | – | – |
| `float searchRadiusUv()` | – | – | – | – |
| `int blockerSamples()` | – | – | – | – |
| `int filterSamples()` | – | – | – | – |
| `float bias()` | – | – | – | – |
| `boolean perspective()` | – | – | – | – |

## `PcssShadow.ShadowMap`

```text
static final record PcssShadow.ShadowMap
```

Schattenkarte mit linearer Tiefe zur Lichtquelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `size` | `int` | Kantenlänge (quadratisch) |
| `depth` | `float[]` | lineare Tiefe, Zeile 0 zuerst (`size · size`); »kein Okkluder« = ein Wert größer als jeder Empfänger |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShadowMap(int size, float[] depth)` | Prüft die Größe. | `size`: Kantenlänge<br>`depth`: Tiefenwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float at(float u, float v)` | Liest die Tiefe an einer UV-Koordinate (nächster Texel, an den Rändern geklemmt). | `u`: horizontale Koordinate `0..1`<br>`v`: vertikale Koordinate `0..1` | Tiefe | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int size()` | – | – | – | – |
| `float[] depth()` | – | – | – | – |

## `PeriodicGradientNoise3D`

```text
final class PeriodicGradientNoise3D
```

Periodisches 3D-Gradientrauschen für driftende Nebeldichte im Froxel-Volumen (`#1759`). Das Gitter wird auf jeder Achse mit der Periode `P` umgebrochen. Dadurch ist `f(x + P) = f(x)` ohne Schnittkante im Volumen, und die Kurve bleibt an den Gitterrändern stetig. Ein Drift entlang der z-Achse wird über eine Phase in `[0, 1)` gesteuert: Die Phase verschiebt z um `phase · P`, bei Phase 1 ist das Ergebnis wieder das von Phase 0. Die Anbindung an die Injektion in `FroxelVolumetricFog` fehlt in diesem Paket.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PeriodicGradientNoise3D(int period, long seed)` | Erzeugt ein periodisches Rauschfeld. | `period`: Periode des Gitters auf jeder Achse, größer oder gleich 2<br>`seed`: Seed für die Gradienten | `IllegalArgumentException`: bei einer Periode kleiner 2 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double noise(double x, double y, double z)` | Rauschwert an einem Punkt, ungefähr im Bereich `[-1, 1]`. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate | periodischer Rauschwert | – |
| `double driftingNoise(double x, double y, double z, double phase)` | Rauschen mit Drift entlang z. Die Phase läuft von 0 bis 1 und schließt sich nahtlos. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate<br>`phase`: Phase in `[0, 1)`, Schleife über die Periode | periodischer Rauschwert | – |

## `PeriodicPath2D`

```text
final class PeriodicPath2D
```

Periodische Bahnkurven für Boss-Muster: Orbit, Lissajous und Epizyklus (`#1181`). Alle Auswertungen sind leichtgewichtige Formeln ohne Speicherzuweisung, wenn ein Ausgabefeld übergeben wird. Die Grundperiode einer Lissajous-Kurve mit ganzzahligen Frequenzen `fx, fy` ist `2π / ggT(fx, fy)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PeriodicPath2D orbit(double radius, double omega, double phase)` | Kreisbahn `(r cos(ωt + φ), r sin(ωt + φ))`. | `radius`: Radius, nicht negativ<br>`omega`: Winkelgeschwindigkeit, positiv<br>`phase`: Startphase | Pfad | `IllegalArgumentException`: bei ungültigem Radius oder ungültiger Winkelgeschwindigkeit |
| `static PeriodicPath2D lissajous(double ax, double ay, int fx, int fy, double phaseX, double phaseY)` | Lissajous-Kurve `(ax sin(fx t + φx), ay sin(fy t + φy))` mit ganzzahligen Frequenzen. | `ax`: Amplitude X<br>`ay`: Amplitude Y<br>`fx`: ganzzahlige Frequenz X, positiv<br>`fy`: ganzzahlige Frequenz Y, positiv<br>`phaseX`: Phase X<br>`phaseY`: Phase Y | Pfad mit Grundperiode `2π / ggT(fx, fy)` | `IllegalArgumentException`: bei nicht positiven Frequenzen |
| `static PeriodicPath2D epicycle(double bigRadius, double smallRadius, int k)` | Epizyklus `(R cos t + r cos(k t), R sin t + r sin(k t))` mit ganzzahligem Verhältnis `k`. | `bigRadius`: Radius des Grundkreises `R`<br>`smallRadius`: Radius des Epizykels `r`<br>`k`: ganzzahliges Frequenzverhältnis, positiv | Pfad mit Periode `2π` | `IllegalArgumentException`: bei ungültigem Verhältnis |
| `double[] point(double t, double[] out)` | Berechnet den Punkt zum Zeitpunkt `t`. | `t`: Zeit oder Parameter<br>`out`: Ziel für `x, y`; wird neu angelegt, wenn null | Feld mit `x, y` | – |
| `double period()` | Liefert die Grundperiode der Kurve. | – | Grundperiode | – |

## `PersonalSpaceAvoider2D`

```text
final class PersonalSpaceAvoider2D
```

Passanten-Ausweichsteuerung mit weichen tangentialen Umgehungskräften im persönlichen Raum (`#1148`). Jeder Akteur strebt mit konstanter Maximalgeschwindigkeit zu seinem Ziel. Befindet sich ein Nachbar innerhalb des persönlichen Raums, wirkt eine radiale Abstoßung und eine tangentiale Umgehungskraft. Die Umgehungsrichtung hängt nur vom Indexvergleich beider Partner ab und ist für beide Seiten identisch: Frontal begegnende Gruppen gleiten so gemeinsam aneinander vorbei, statt sich gegenseitig zu blockieren. Der Korridor ist ein horizontales Band `[minY, maxY]` mit reflektierenden Wänden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersonalSpaceAvoider2D(double[] x, double[] y, double[] goalX, double[] goalY, double radius, double personalSpace, double maxSpeed, double minY, double maxY)` | Erzeugt eine Ausweichsimulation für beliebig viele Akteure; alle Eingabefelder werden kopiert. | `x`: Startpositionen X<br>`y`: Startpositionen Y<br>`goalX`: Zielpositionen X<br>`goalY`: Zielpositionen Y<br>`radius`: Körperradius, nicht negativ<br>`personalSpace`: Radius des persönlichen Raums, größer als `2 * radius`<br>`maxSpeed`: Maximalgeschwindigkeit, positiv<br>`minY`: untere Korridorwand<br>`maxY`: obere Korridorwand, mindestens `2 * radius` über `minY` | `IllegalArgumentException`: bei ungleichen Feldlängen oder ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt)` | Berechnet einen Simulationsschritt synchron aus den Positionen zu Beginn des Schritts. | `dt`: Schrittweite in Sekunden, positiv | – | `IllegalArgumentException`: wenn `dt` nicht positiv ist |
| `double x(int index)` | Liefert die X-Position eines Akteurs. | `index`: Akteurindex | X-Koordinate | – |
| `double y(int index)` | Liefert die Y-Position eines Akteurs. | `index`: Akteurindex | Y-Koordinate | – |
| `boolean isAtGoal(int index, double tolerance)` | Prüft, ob ein Akteur innerhalb der Toleranz an seinem Ziel steht. | `index`: Akteurindex<br>`tolerance`: maximale Abweichung | `true`, wenn der Abstand zum Ziel höchstens `tolerance` beträgt | – |
| `int agentCount()` | Liefert die Anzahl der simulierten Akteure. | – | Akteuranzahl | – |

## `PerspectiveQuad2D`

```text
final class PerspectiveQuad2D
```

2.5D-Karte mit perspektivisch korrekten UVs über eine homogene `q`-Koordinate (`#1489`). Ecken stehen als `x, y` in der Reihenfolge unten links, unten rechts, oben rechts, oben links (UV `00, 10, 11, 01`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] tilt(double cx, double cy, double width, double height, double yaw, double pitch, double focal)` | Projiziert eine um die Hochachse (`yaw`) und Querachse (`pitch`) gekippte Karte. | `cx`: Mitte X<br>`cy`: Mitte Y<br>`width`: Breite<br>`height`: Höhe<br>`yaw`: Drehung um die Hochachse in Radiant<br>`pitch`: Drehung um die Querachse in Radiant<br>`focal`: Brennweite in denselben Einheiten | vier Ecken | – |
| `static float[] vertices(double[] c)` | Erzeugt je Ecke `x, y, u*q, v*q, q`. | `c`: konvexes Viereck | 20 Werte | `IllegalArgumentException`: wenn das Viereck nicht konvex ist |

## `PerspectiveQuad2D.GlRenderer`

```text
static final class PerspectiveQuad2D.GlRenderer implements AutoCloseable
```

GL-Renderer: teilt im Fragment-Shader `uq/q`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlRenderer()` | Legt Programm und Vertex-Puffer an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int texture, float[] vertices, int viewportW, int viewportH)` | Zeichnet die Karte in den gebundenen Framebuffer. | `texture`: Textur<br>`vertices`: Ergebnis von `PerspectiveQuad2D#vertices(double[])` in Viewport-Pixeln<br>`viewportW`: Viewport-Breite<br>`viewportH`: Viewport-Höhe | – | – |
| `void close()` | – | – | – | – |

## `PhotometricUnits`

```text
final class PhotometricUnits
```

Photometrische Lichtwerte (Lux, Lumen) als lineare HDR-RGB-Intensitäten (`#1739`). Die Farbe kommt aus dem Planck-Strahler `PlanckBlackbodyColor` für Temperaturen von 1.800 K bis 12.000 K. Die Helligkeit wird über die Lichtausbeute `{@value #LUMENS_PER_WATT}` lm/W in einen relativen Leuchtdichtewert umgerechnet und per Skalierung exakt auf die gewünschte Luminanz gesetzt. Die Luminanz wird mit den Gewichten von linearem sRGB (D65) gemessen. Die Ergebnisse sind nicht auf 1 normiert, damit Werte wie die Sonne mit 100.000 lx oder eine Kerze mit 12 lm im HDR-Puffer erhalten bleiben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LUMENS_PER_WATT` | `double` | `683.0` | Lichtausbeute für monochromatisches Licht bei 555 nm, in lm/W. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] rgbFromLux(double kelvin, double lux)` | Lineare RGB-Intensität einer Beleuchtungsstärke auf einer Fläche. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000`<br>`lux`: Beleuchtungsstärke in lx, größer oder gleich 0 | lineares RGB mit Luminanz `lux / 683` | – |
| `static double[] rgbFromLumen(double kelvin, double lumen)` | Lineare RGB-Intensität eines Lichtstroms. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000`<br>`lumen`: Lichtstrom in lm, größer oder gleich 0 | lineares RGB mit Luminanz `lumen / 683` | – |
| `static double luminance(double[] rgb)` | Luminanz einer linearen RGB-Farbe mit den sRGB-Gewichten. | `rgb`: lineares RGB, Länge 3 | Luminanz | – |

## `PhotoModeController`

```text
final class PhotoModeController
```

Spieler-Fotomodus: Pause, eingeschränkter Free-Orbit, Blende, Drittel-Raster und Vollauflösungs-Export (Kapitel 4, `#1781`). Die Aktivierung friert die echte Simulationsuhr (`GameClock`) ein, nicht eine Attrappe. Beim Verlassen wird der vorherige Pausenzustand wiederhergestellt. Die Orbit-Kamera umkreist den Spieler mit begrenztem Neigungswinkel und Abstand. Der Export nutzt immer die volle Renderauflösung und niemals die Viewportgröße, und das HUD ist im Export ausgeschaltet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_PITCH` | `double` | – | Minimaler Neigungswinkel in Radiant, etwa -80 Grad. |
| `MAX_PITCH` | `double` | – | Maximaler Neigungswinkel in Radiant, etwa 80 Grad. |
| `MIN_RADIUS` | `double` | `1.0` | Minimaler Orbit-Abstand in Metern. |
| `MAX_RADIUS` | `double` | `12.0` | Maximaler Orbit-Abstand in Metern. |
| `MIN_F_STOP` | `double` | `1.4` | Kleinste Blendenzahl (größte Öffnung). |
| `MAX_F_STOP` | `double` | `22.0` | Größte Blendenzahl (kleinste Öffnung). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhotoModeController(GameClock clock)` | Erzeugt einen Controller für die Simulationsuhr. | `clock`: echte Simulationsuhr des Spiels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enter()` | Aktiviert den Fotomodus und friert die Simulationszeit ein. Mehrfache Aufrufe sind folgenlos. | – | – | – |
| `void exit()` | Verlässt den Fotomodus und stellt den vorherigen Pausenzustand der Simulationsuhr wieder her. | – | – | – |
| `boolean isActive()` | Ob der Fotomodus aktiv ist. | – | `true`, wenn aktiv | – |
| `void orbit(double yawDelta, double pitchDelta)` | Dreht die Orbit-Kamera. Der Neigungswinkel wird begrenzt, der Gierwinkel umläuft frei. | `yawDelta`: Änderung des Gierwinkels in Radiant<br>`pitchDelta`: Änderung des Neigungswinkels in Radiant | – | – |
| `void zoom(double delta)` | Ändert den Orbit-Abstand, begrenzt auf `MIN_RADIUS` bis `MAX_RADIUS`. | `delta`: Änderung in Metern | – | – |
| `void setFStop(double value)` | Setzt die Blendenzahl, begrenzt auf `MIN_F_STOP` bis `MAX_F_STOP`. | `value`: Blendenzahl | – | – |
| `double fStop()` | Aktuelle Blendenzahl. | – | Blendenzahl | – |
| `double[] orbitOffset()` | Position der Kamera relativ zum Spieler (Ursprung am Spieler, Blick zum Spieler). | – | `{x, y, z}` in Metern | – |
| `static double[] thirdsGrid(int width, int height)` | Positionen der beiden vertikalen und beiden horizontalen Drittel-Linien in Pixeln. | `width`: Bildbreite in Pixeln<br>`height`: Bildhöhe in Pixeln | `{x1, x2, y1, y2}` | – |
| `static PhotoModeController.CaptureRequest captureRequest(int renderWidth, int renderHeight)` | Auftrag für den Export. Maßgeblich ist die volle Renderauflösung, die Viewportgröße ist ohne Einfluss. | `renderWidth`: volle Renderbreite in Pixeln, positiv<br>`renderHeight`: volle Renderhöhe in Pixeln, positiv | Exportauftrag ohne HUD | `IllegalArgumentException`: wenn eine Größe nicht positiv ist |

## `PhotoModeController.CaptureRequest`

```text
static final record PhotoModeController.CaptureRequest
```

Auftrag für den Foto-Export.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln, volle Renderauflösung |
| `height` | `int` | Höhe in Pixeln, volle Renderauflösung |
| `hud` | `boolean` | `true` nur, wenn das HUD im Bild liegen soll; im Fotomodus ist das immer `false` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaptureRequest(int width, int height, boolean hud)` | – | `width`<br>`height`<br>`hud` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `boolean hud()` | – | – | – | – |

## `PhysicalCameraExposure`

```text
final class PhysicalCameraExposure
```

Physikalische Kameraparameter (ISO, Verschlusszeit, Blende) als Belichtungsfaktor und Bewegungsunschärfe (`#1740`). Der Lichtwert `EV100 = log2(N² / t) - log2(ISO / 100)` bestimmt die Belichtung. Die Verschlusszeit `t` geht zweifach ein: als Lichtmenge pro Frame (Frame-Luminanz proportional zu `t`) und als Länge der Bewegungsunschärfe (proportional zu `t`). Halbiert man `t`, halbieren sich beide Werte exakt. Die Blende `N` wirkt über `N²` auf die Belichtung. Ein Unschärfekreis (CoC) für Tiefenschärfe ist hier nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicalCameraExposure(double iso, double shutterSeconds, double aperture)` | Erzeugt eine Kameraeinstellung. | `iso`: ISO-Empfindlichkeit, größer 0<br>`shutterSeconds`: Verschlusszeit in Sekunden, größer 0<br>`aperture`: Blendenzahl N, größer 0 | `IllegalArgumentException`: bei nicht positiven Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double ev100()` | Lichtwert bei ISO 100. | – | `EV100` | – |
| `double exposureMultiplier()` | Multiplikator für die Szenenluminanz. Er ist `1 / (1,2 · 2^EV100)`, umgeschrieben als `t · ISO / (120 · N²)`, damit die Verschlusszeit exakt linear eingeht. | – | Belichtungsmultiplikator | – |
| `double frameLuminance(double sceneLuminance)` | Frame-Luminanz einer Szene mit der Luminanz `sceneLuminance`. | `sceneLuminance`: Szenenluminanz vor der Belichtung, größer oder gleich 0 | belichtete Luminanz | – |
| `double motionBlurLengthPx(double velocityPxPerSecond)` | Länge der Bewegungsunschärfe in Pixeln, die ein Objekt mit der angegebenen Geschwindigkeit überstreicht. | `velocityPxPerSecond`: Geschwindigkeit im Bild in Pixeln pro Sekunde | Unschärfelänge in Pixeln | – |
| `double shutterSeconds()` | Verschlusszeit in Sekunden. | – | Verschlusszeit | – |

## `PhysicsDebugRenderer`

```text
final class PhysicsDebugRenderer implements AutoCloseable
```

Batched-Line-Renderer für das Physik-Debug-Overlay (`#3650`): zeichnet den Inhalt eines `DebugLineBuffer` (Collider-Formen, Kontaktpunkte und -normalen, AABB-Baum-Knoten, Sleep-Farbcodierung) mit einem instanzierten Draw-Call. Der GPU-Vertexpuffer wird genau einmal in der Kapazität des CPU-Puffers angelegt und danach nur noch mit `glBufferSubData` beschrieben, es gibt also keine Per-Frame-Reallokation (`bufferAllocations()` bleibt 1). Benötigt einen aktuellen OpenGL-Kontext (3.3 Core genügt).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aPos; layout(location = 1) in vec4 aColor; uniform vec4 uView; out vec4 vColor; void main() { gl_Position = vec4(aPos * uView.xy + uView.zw, 0.0, 1.0); vColor = aColor; } "` | Vertex-Shader: Position und Farbe je Linienvertex (kein Instancing). |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec4 vColor; out vec4 fragColor; void main() { fragColor = vec4(vColor.rgb * vColor.a, vColor.a); } "` | Fragment-Shader: vormultiplizierte Ausgabe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsDebugRenderer(DebugLineBuffer lines)` | Erzeugt den Renderer samt GL-Puffer in der Kapazität des CPU-Puffers. | `lines`: Linienpuffer, den dieser Renderer zeichnet (Besitz bleibt beim Aufrufer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int draw(float scaleX, float scaleY, float offX, float offY)` | Lädt die Linien hoch (ohne Reallokation) und zeichnet sie mit einem Draw-Call. | `scaleX`: Weltkoordinate → NDC: Faktor für x (z. B. `2 / sichtbareBreite`)<br>`scaleY`: Faktor für y<br>`offX`: Verschiebung in NDC für x<br>`offY`: Verschiebung in NDC für y | Zahl gezeichneter Linien | – |
| `void upload()` | Überträgt die belegten Bytes des CPU-Puffers in den vorhandenen GPU-Puffer (`glBufferSubData`). | – | – | – |
| `int drawUploaded(float scaleX, float scaleY, float offX, float offY)` | Zeichnet den zuletzt hochgeladenen Inhalt. | `scaleX`: Faktor für x (Welt → NDC)<br>`scaleY`: Faktor für y<br>`offX`: NDC-Verschiebung x<br>`offY`: NDC-Verschiebung y | Zahl gezeichneter Linien | – |
| `int bufferAllocations()` | Liefert die Zahl der GPU-Puffer-Allokationen seit Erzeugung (stets 1). | – | Allokationen | – |
| `int bufferName()` | Liefert den Namen des GPU-Vertexpuffers (bleibt über die gesamte Lebensdauer gleich). | – | GL-Puffername | – |
| `int bufferCapacityBytes()` | Liefert die Größe des GPU-Puffers in Bytes. | – | Bytes | – |
| `void close()` | – | – | – | – |

## `PidResolutionController`

```text
final class PidResolutionController
```

PID-Regler für die 3D-Render-Skalierung (65 % bis 100 %) anhand gemessener GPU-Zeiten (`#1731`). Geregelt wird der Flächenanteil (`Skala²`), dem die Füllkosten proportional sind. Die Geschwindigkeitsform mit Klemmung verhindert Integral-Windup. Die UI bleibt immer bei 100 %.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SCALE` | `double` | `0.65` | Kleinste Skalierung je Achse. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PidResolutionController(long targetNanos)` | Erzeugt den Regler. | `targetNanos`: GPU-Budget je Frame | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double update(long gpuNanos)` | Verarbeitet eine Messung (darf einige Frames alt sein). | `gpuNanos`: gemessene GPU-Zeit | neue Skalierung je Achse | – |
| `double scale()` | `{@return Skalierung je Achse}` | – | – | – |
| `int scaled(int nativeSize)` | Breite bzw. Höhe des 3D-Ziels. | `nativeSize`: native Kantenlänge | skalierte Kantenlänge | – |

## `PipelineBackend`

```text
interface PipelineBackend
```

Service-Provider-Schnittstelle für die Pipeline-Erzeugung eines Vulkan-Geräts (`#4628`). Ein natives Backend bildet `createPipeline` auf `vkCreateGraphicsPipelines` mit einem `VkPipelineCache` ab, `loadCache` auf `initialData` von `vkCreatePipelineCache` und `cacheData` auf `vkGetPipelineCacheData`. Der Build enthält keine `lwjgl-vulkan`-Abhängigkeit; mitgeliefert wird die headless Referenz `SimulatedPipelineCompiler`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String gpuUuid()` | Eindeutige Gerätekennung (`VkPhysicalDeviceIDProperties.deviceUUID` bzw. `pipelineCacheUUID`), 16 Byte als 32 Hex-Zeichen. | – | UUID-Text | – |
| `String driverVersion()` | Treiberversion (`VkPhysicalDeviceProperties.driverVersion`) als Text. | – | Version | – |
| `void loadCache(byte[] data)` | Initialisiert den Pipeline-Cache mit zuvor gespeicherten Daten. Unbrauchbare Daten ignoriert der Treiber. | `data`: Rohdaten aus `cacheData()` eines früheren Laufs | – | – |
| `byte[] cacheData()` | Liefert den aktuellen Cache-Inhalt (`vkGetPipelineCacheData`). | – | Rohdaten | – |
| `long createPipeline(String key)` | Erzeugt eine Grafik-Pipeline vollständig (monolithisch). | `key`: Schlüssel der Pipeline-Konfiguration (Shader, Vertex-Layout, Blend-/Depth-Zustand) | Pipeline-Handle | – |
| `void destroyPipeline(long handle)` | Zerstört eine Pipeline. | `handle`: Handle aus `createPipeline` | – | – |

## `PipelineCacheStore`

```text
final class PipelineCacheStore
```

Persistenter Pipeline-Cache auf Disk (`#4628`): serialisiert den `VkPipelineCache` eines `PipelineBackend` pro GPU-UUID und Treiberversion nach `.kagcache/pipelines.bin` und verwirft ihn bei Header-Mismatch (andere GPU, anderer Treiber, anderes Format, abgeschnittene oder beschädigte Datei). Dateiformat (Big-Endian): Magic `KAGP`, Format-Version (`int`), GPU-UUID (16 Byte), Länge und UTF-8-Text der Treiberversion, Länge der Nutzdaten (`int`), CRC-32 der Nutzdaten, Nutzdaten. Geschrieben wird atomar über eine temporäre Datei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIRECTORY` | `String` | `".kagcache"` | Verzeichnisname unterhalb des Projekt-Wurzelverzeichnisses. |
| `FILE` | `String` | `"pipelines.bin"` | Dateiname des Pipeline-Caches. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PipelineCacheStore(Path root)` | Erzeugt den Store. | `root`: Wurzelverzeichnis (die Datei liegt unter `root/.kagcache/pipelines.bin`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path file()` | Pfad der Cache-Datei. | – | Pfad | – |
| `PipelineCacheStore.LoadResult load(String gpuUuid, String driverVersion)` | Lädt den Cache, sofern Header zu GPU und Treiber passen; andernfalls wird die Datei gelöscht. | `gpuUuid`: UUID der aktuellen GPU (32 Hex-Zeichen)<br>`driverVersion`: aktuelle Treiberversion | Status und ggf. Nutzdaten | – |
| `void save(String gpuUuid, String driverVersion, byte[] data)` | Schreibt den Cache atomar. | `gpuUuid`: UUID der GPU (32 Hex-Zeichen)<br>`driverVersion`: Treiberversion<br>`data`: Cache-Nutzdaten | – | `IOException`: bei Schreibfehlern |
| `PipelineCacheStore.LoadResult restore(PipelineBackend backend)` | Initialisiert ein Backend mit dem passenden gespeicherten Cache (Kaltstart). | `backend`: Backend | Ladeergebnis | – |
| `void persist(PipelineBackend backend)` | Speichert den Cache eines Backends. | `backend`: Backend | – | `IOException`: bei Schreibfehlern |

## `PipelineCacheStore.LoadResult`

```text
static final record PipelineCacheStore.LoadResult
```

Ergebnis von `load`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `status` | `PipelineCacheStore.Status` | Ausgang |
| `data` | `byte[]` | Nutzdaten bei `Status#LOADED`, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoadResult(PipelineCacheStore.Status status, byte[] data)` | – | `status`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PipelineCacheStore.Status status()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `PipelineCacheStore.Status`

```text
static final enum PipelineCacheStore.Status
```

Ergebnis eines Ladeversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOADED` | Cache passt zu GPU und Treiber und wurde geladen. |
| `MISSING` | Es gibt noch keine Cache-Datei. |
| `DISCARDED_GPU_MISMATCH` | Datei gehört zu einer anderen GPU und wurde gelöscht. |
| `DISCARDED_DRIVER_MISMATCH` | Datei gehört zu einer anderen Treiberversion und wurde gelöscht. |
| `DISCARDED_CORRUPT` | Magic, Format-Version, Länge oder Prüfsumme stimmen nicht; Datei wurde gelöscht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PipelineCacheStore.Status[] values()` | – | – | – | – |
| `static PipelineCacheStore.Status valueOf(String name)` | – | `name` | – | – |

## `PipelineLibraryBackend`

```text
interface PipelineLibraryBackend extends PipelineBackend
```

Erweiterung von `PipelineBackend` um `VK_EXT_graphics_pipeline_library` (`#4629`): Teile der Grafik-Pipeline werden getrennt kompiliert (`VK_PIPELINE_CREATE_LIBRARY_BIT_KHR`) und zur Laufzeit gelinkt (`VkPipelineLibraryCreateInfoKHR`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supportsGraphicsPipelineLibrary()` | Gibt an, ob die Geräte-Extension `VK_EXT_graphics_pipeline_library` aktiviert ist. | – | `true`, wenn Teile kompiliert und gelinkt werden können | – |
| `long compilePart(PipelineLibraryBackend.Part part, String key)` | Kompiliert einen Pipeline-Teil als Library. | `part`: Teil<br>`key`: Schlüssel der Teil-Konfiguration | Handle der Library | `IllegalStateException`: wenn die Extension nicht unterstützt wird |
| `long link(long[] parts)` | Linkt vier Teile (in `Part`-Reihenfolge) zu einer ausführbaren Pipeline. | `parts`: Handles aus `compilePart`, je Teil genau eines | Pipeline-Handle | `IllegalStateException`: wenn die Extension nicht unterstützt wird |

## `PipelineLibraryBackend.Part`

```text
static final enum PipelineLibraryBackend.Part
```

Getrennt kompilierbare Pipeline-Teile (`VkGraphicsPipelineLibraryFlagBitsEXT`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX_INPUT_INTERFACE` | Vertex-Input-Interface (Attribute, Topologie). |
| `PRE_RASTERIZATION_SHADERS` | Pre-Raster-Shader (Vertex-/Geometry-Shader, Viewport, Rasterisierung). |
| `FRAGMENT_SHADER` | Fragment-Shader (inkl. Depth/Stencil). |
| `FRAGMENT_OUTPUT_INTERFACE` | Fragment-Output-Interface (Attachment-Formate, Blend). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PipelineLibraryBackend.Part[] values()` | – | – | – | – |
| `static PipelineLibraryBackend.Part valueOf(String name)` | – | `name` | – | – |

## `PipelineLibraryLinker`

```text
final class PipelineLibraryLinker implements AutoCloseable
```

Vorlinkung von Grafik-Pipelines über `VK_EXT_graphics_pipeline_library` (`#4629`). Vertex-Input, Pre-Raster, Fragment-Shader und Fragment-Output werden je nach eigenem Schlüssel einmal kompiliert und geteilt (`precompile`); eine neue Material-Permutation aus bereits vorkompilierten Teilen kostet danach nur noch den Link (`link`). Fehlt ein Teil, wird er nachkompiliert; ohne Extension (`PipelineLibraryBackend#supportsGraphicsPipelineLibrary()`) fällt der Linker auf die monolithische Erzeugung zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PipelineLibraryLinker(PipelineLibraryBackend backend)` | Erzeugt den Linker. | `backend`: Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int precompile(PipelineLibraryLinker.Material material)` | Kompiliert alle Teile eines Materials vorab (z. B. in einem Hintergrund-Thread beim Laden); bereits vorhandene Teile werden wiederverwendet. | `material`: Material | Anzahl neu kompilierter Teile | – |
| `PipelineLibraryLinker.Linked link(PipelineLibraryLinker.Material material)` | Liefert die Pipeline einer Material-Permutation; ein neues Material aus vorkompilierten Teilen kostet nur einen Link. | `material`: Material | Pipeline samt Messwerten | – |
| `int permutationCount()` | Anzahl gelinkter Permutationen. | – | Anzahl | – |
| `int partCount(PipelineLibraryBackend.Part part)` | Anzahl geteilter, kompilierter Teile eines Typs. | `part`: Teil | Anzahl | – |
| `void close()` | Zerstört alle gelinkten Pipelines und Libraries. | – | – | – |

## `PipelineLibraryLinker.Linked`

```text
static final record PipelineLibraryLinker.Linked
```

Ergebnis von `link`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pipeline` | `long` | Pipeline-Handle |
| `linkNanos` | `long` | reine Linkzeit bzw. bei Fallback die Kompilierzeit in ns |
| `partsCompiled` | `int` | dabei nachkompilierte Teile (0 = reiner Link) |
| `usedFallback` | `boolean` | `true`, wenn monolithisch erzeugt wurde |
| `cachedByLinker` | `boolean` | `true`, wenn die Permutation bereits gelinkt war |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Linked(long pipeline, long linkNanos, int partsCompiled, boolean usedFallback, boolean cachedByLinker)` | – | `pipeline`<br>`linkNanos`<br>`partsCompiled`<br>`usedFallback`<br>`cachedByLinker` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long pipeline()` | – | – | – | – |
| `long linkNanos()` | – | – | – | – |
| `int partsCompiled()` | – | – | – | – |
| `boolean usedFallback()` | – | – | – | – |
| `boolean cachedByLinker()` | – | – | – | – |

## `PipelineLibraryLinker.Material`

```text
static final record PipelineLibraryLinker.Material
```

Material-Permutation und die Schlüssel ihrer vier Teile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertexInput` | `String` | Schlüssel des Vertex-Input-Interfaces (Vertex-Layout) |
| `vertexShader` | `String` | Schlüssel der Pre-Raster-Shader |
| `fragmentShader` | `String` | Schlüssel des Fragment-Shaders |
| `outputFormat` | `String` | Schlüssel des Fragment-Output-Interfaces (Attachment-Formate, Blend) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Material(String vertexInput, String vertexShader, String fragmentShader, String outputFormat)` | Prüft, dass kein Schlüssel `null` ist. | `vertexInput`: Vertex-Layout<br>`vertexShader`: Pre-Raster-Shader<br>`fragmentShader`: Fragment-Shader<br>`outputFormat`: Output-Interface | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vertexInput()` | – | – | – | – |
| `String vertexShader()` | – | – | – | – |
| `String fragmentShader()` | – | – | – | – |
| `String outputFormat()` | – | – | – | – |

## `PixelOutlinePass`

```text
final class PixelOutlinePass
```

Pixel-Art-Outline-Auto-Generator (#1572), CPU-Referenz. Transparente Pixel, die mindestens einen sichtbaren Nachbarn haben, werden mit der Umrissfarbe gefüllt. Dazu zählen auch transparente Löcher im Sprite. Der Umriss ist genau 1 Pixel breit; sichtbare Pixel bleiben unverändert. Nachbarschaft 4 erzeugt Kanten-, Nachbarschaft 8 auch Eckumrisse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] outline(int[] argb, int width, int height, int outlineArgb, boolean eightNeighbour)` | Erzeugt einen Umriss um sichtbare Pixel. | `argb`: Eingabepixel als ARGB, Länge `width * height`<br>`width`: Bildbreite<br>`height`: Bildhöhe<br>`outlineArgb`: Umrissfarbe als ARGB<br>`eightNeighbour`: `true` für 8-Nachbarschaft, sonst 4-Nachbarschaft | neues Bild mit Umriss | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `PixelPerfectCamera`

```text
final class PixelPerfectCamera
```

Pixel-Raster-Kamera (`#1492`): Positionen bleiben subpixelgenau, gerendert wird auf ganzen Viewport-Pixeln mit ganzzahligem Zoom, sodass keine Pixelbreiten pulsieren. Ein nicht ganzzahliger Zoomwunsch wird auf die nächstkleinere ganze Zahl (mindestens `1`) gesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PixelPerfectCamera(double requestedZoom)` | Erzeugt die Kamera. | `requestedZoom`: gewünschte Viewport-Pixel je Welteinheit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPosition(double worldX, double worldY)` | Setzt die subpixelgenaue Weltposition der linken unteren Ecke. | `worldX`: X<br>`worldY`: Y | – | – |
| `int zoom()` | Ganzzahliger Zoom. | – | Viewport-Pixel je Welteinheit | – |
| `double x()` | Exakte Weltposition X. | – | X | – |
| `double y()` | Exakte Weltposition Y. | – | Y | – |
| `long pixelOffsetX()` | Auf Viewport-Pixel gerasterter Kameraversatz X. | – | Pixel | – |
| `long pixelOffsetY()` | Auf Viewport-Pixel gerasterter Kameraversatz Y. | – | Pixel | – |
| `long screenX(double worldX)` | Bildschirmposition einer Welt-X-Koordinate. | `worldX`: Welt-X | ganzzahliges Viewport-Pixel | – |
| `long screenY(double worldY)` | Bildschirmposition einer Welt-Y-Koordinate. | `worldY`: Welt-Y | ganzzahliges Viewport-Pixel | – |

## `PixelScalerPipeline`

```text
final class PixelScalerPipeline
```

Pixel-Art-Upscaling-Suite (`#1438`): vier umschaltbare Subpixel-Pässe (`Pass`) für Retro-Assets auf hochauflösenden Monitoren, jeweils als GLSL-Fragment-Shader (`FRAGMENT_SHADER_GLSL`) und als CPU-Referenz (`scaleRgb`) mit demselben Algorithmus. Algorithmen sind Eigenentwürfe im Stil der Vorbilder, keine Portierungen (xBRZ ist GPLv3 und kann in dieses MIT-Projekt nicht übernommen werden; ScaleFX und OmniScale liegen nur als Shader unter eigenen Lizenzen vor). Gemeinsam ist den drei kantengerichteten Pässen das Prinzip einer Zelle aus vier Quellpixeln `A B / C D` um den Ausgabepunkt: • Alle vier Ecken ähnlich: bilineare Interpolation (weiche Verläufe bleiben weich). • Genau eine Ecke weicht von den drei anderen ab und setzt sich nach außen fort (kein einzelner Punkt): 45°-Diagonalkante, die Ecke wird als Dreieck mit Kathetenlänge `0,5` abgeschnitten. Die Kante liegt exakt auf der idealen Diagonale durch die Mitten der Treppenstufen. • Zwei benachbarte Ecken gegen zwei andere: waagerechte bzw. senkrechte Kante an der Pixelgrenze. • Sonst (Punkte, Schachbrett, mehrere Farben): scharf gestellte Bilinear-Interpolation. Die Pässe unterscheiden sich in der Rampenbreite des Kantenübergangs und der Farbtoleranz: `Pass#XBRZ` (`1` Ausgabepixel Kantenglättung), `Pass#SCALEFX` (harte, scharfe Kanten ohne Mischfarben), `Pass#OMNISCALE` (`2` Pixel, großzügigere Toleranz für Verläufe). `Pass#SHARP_BILINEAR` ist die bekannte scharfe Bilinear-Skalierung ohne Kantenerkennung (Übergang genau ein Ausgabepixel breit). Quellpixel werden per `texelFetch` gelesen (`NEAREST`); die Skalierung muss nicht ganzzahlig sein, die Kantenglättung rechnet in Ausgabepixeln.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader: Vollbilddreieck ohne Vertexdaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform ivec2 uSrcSize; uniform float uScale; uniform int uMode; uniform float uTolerance; uniform float uAa; out vec4 fragColor; vec3 px(ivec2 p) { return texelFetch(uSource, clamp(p, ivec2(0), uSrcSize - 1), 0).rgb; } bool sim(vec3 a, vec3 b) { vec3 d = a - b; return dot(d * d, vec3(0.299, 0.587, 0.114)) <= uTolerance; } float cover(float d) { return uAa <= 0.0 ? (d >= 0.0 ? 1.0 : 0.0) : clamp(0.5 + d / uAa, 0.0, 1.0); } vec2 ramp(vec2 t) { return uAa <= 0.0 ? step(vec2(0.5), t) : clamp((t - 0.5) * (uScale / uAa) + 0.5, 0.0, 1.0); } vec3 bil(vec3 a, vec3 b, vec3 c, vec3 d, vec2 w) { return mix(mix(a, b, w.x), mix(c, d, w.x), w.y); } vec3 cut(vec3 x, vec3 m, vec2 corner, vec2 t) { float d = (0.5 - (abs(t.x - corner.x) + abs(t.y - corner.y))) * 0.70710678 * uScale; return mix(m, x, cover(d)); } vec3 edgeDirected(ivec2 i, vec2 t, vec3 a, vec3 b, vec3 c, vec3 d) { bool ab = sim(a, b); bool ac = sim(a, c); bool ad = sim(a, d); bool bc = sim(b, c); bool bd = sim(b, d); bool cd = sim(c, d); if (ab && ac && ad && bc && bd && cd) { return bil(a, b, c, d, t); } if (bc && bd && cd && !ab && !ac && !ad) { if (sim(a, px(i + ivec2(-1, 0))) \|\| sim(a, px(i + ivec2(0, -1)))) { return cut(a, d, vec2(0.0, 0.0), t); } } else if (ac && ad && cd && !ab && !bc && !bd) { if (sim(b, px(i + ivec2(2, 0))) \|\| sim(b, px(i + ivec2(1, -1)))) { return cut(b, c, vec2(1.0, 0.0), t); } } else if (ab && ad && bd && !ac && !bc && !cd) { if (sim(c, px(i + ivec2(-1, 1))) \|\| sim(c, px(i + ivec2(0, 2)))) { return cut(c, b, vec2(0.0, 1.0), t); } } else if (ab && ac && bc && !ad && !bd && !cd) { if (sim(d, px(i + ivec2(2, 1))) \|\| sim(d, px(i + ivec2(1, 2)))) { return cut(d, a, vec2(1.0, 1.0), t); } } if (ab && cd && !ac && !bd) { return mix(mix(c, d, t.x), mix(a, b, t.x), cover((0.5 - t.y) * uScale)); } if (ac && bd && !ab && !cd) { return mix(mix(b, d, t.y), mix(a, c, t.y), cover((0.5 - t.x) * uScale)); } return bil(a, b, c, d, ramp(t)); } void main() { vec2 ps = gl_FragCoord.xy / uScale - 0.5; ivec2 i = ivec2(floor(ps)); vec2 t = ps - vec2(i); vec3 a = px(i); vec3 b = px(i + ivec2(1, 0)); vec3 c = px(i + ivec2(0, 1)); vec3 d = px(i + ivec2(1, 1)); vec3 result = uMode == 3 ? bil(a, b, c, d, ramp(t)) : edgeDirected(i, t, a, b, c, d); fragColor = vec4(result, 1.0); } "` | Fragment-Shader aller vier Pässe (Umschaltung über `uMode`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] scaleRgb(float[] rgb, int width, int height, int factor, PixelScalerPipeline.Pass pass)` | Skaliert ein RGB-Bild (CPU-Referenz). | `rgb`: Quelle, `3 · width · height` Float-Werte `0..1`, Zeile für Zeile<br>`width`: Quellbreite<br>`height`: Quellhöhe<br>`factor`: Skalierungsfaktor (`>= 1`); Ausgabe ist `width·factor × height·factor`<br>`pass`: Upscaling-Pass | Ausgabe, `3 · outW · outH` Float-Werte | – |

## `PixelScalerPipeline.GlPass`

```text
static final class PixelScalerPipeline.GlPass implements AutoCloseable
```

GPU-Ausführung des Pixel-Scalers (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Übersetzt das Programm und legt das leere VAO an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int srcWidth, int srcHeight, float scale, PixelScalerPipeline.Pass pass, int targetFbo, int outWidth, int outHeight)` | Skaliert die Quelltextur in das Ziel-FBO. | `sourceTexture`: RGBA-Quelltextur (Filter `NEAREST`)<br>`srcWidth`: Quellbreite<br>`srcHeight`: Quellhöhe<br>`scale`: Ausgabepixel je Quellpixel<br>`pass`: Pass<br>`targetFbo`: Ziel-Framebuffer<br>`outWidth`: Zielbreite<br>`outHeight`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `PixelScalerPipeline.Pass`

```text
static final enum PixelScalerPipeline.Pass
```

Umschaltbare Upscaling-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `XBRZ` | Kantengerichtet, `1` Ausgabepixel Kantenglättung, Toleranz `0,0144`. |
| `SCALEFX` | Kantengerichtet, harte Kanten ohne Mischfarben, strenge Toleranz `0,0036`. |
| `OMNISCALE` | Kantengerichtet, `2` Ausgabepixel weiche Kanten, großzügige Toleranz `0,04`. |
| `SHARP_BILINEAR` | Scharfe Bilinear-Skalierung ohne Kantenerkennung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PixelScalerPipeline.Pass[] values()` | – | – | – | – |
| `static PixelScalerPipeline.Pass valueOf(String name)` | – | `name` | – | – |
| `float tolerance()` | Liefert die Farbtoleranz (quadrierte, luma-gewichtete Distanz). | – | Toleranz | – |
| `float edgeWidth()` | Liefert die Rampenbreite des Kantenübergangs. | – | Ausgabepixel (`0` = hart) | – |

## `PixelSnapCamera3D`

```text
final class PixelSnapCamera3D
```

Orthografische Pixel-Art-3D-Kamera, deren Position im View-Space auf das virtuelle Pixel-Gitter einrastet (`#1722`). Die Position entlang Rechts- und Hoch-Achse wird auf Vielfache von `worldPerPixel()` gerundet, die Tiefe bleibt unverändert. Dadurch verschiebt sich das Bild nur um ganze Pixel; die Rasterisierung aller Kanten bleibt gleich. Die Garantie gilt für orthografische Projektion (bei Perspektive verschieben sich Tiefen verschieden stark). `Snap#residualX()` erlaubt beim Hochskalieren weiche Bewegung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PixelSnapCamera3D(int virtualWidth, int virtualHeight, float worldHeight)` | Erzeugt die Kamera. | `virtualWidth`: virtuelle Breite in Pixeln<br>`virtualHeight`: virtuelle Höhe in Pixeln<br>`worldHeight`: sichtbare Welthöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float worldPerPixel()` | Weltlänge eines virtuellen Pixels. | – | Weltlänge | – |
| `PixelSnapCamera3D.Snap snap(Vector3f position, Vector3f forward, Vector3f up)` | Rastet die Kameraposition ein. | `position`: gewünschte Position<br>`forward`: Blickrichtung<br>`up`: ungefähre Hoch-Richtung | Einrast-Ergebnis | – |
| `Matrix4f viewProjection(Vector3f position, Vector3f forward, Vector3f up)` | Baut View-Projektion für eine Position (mit `snap` gerastert zu übergeben). | `position`: Kameraposition<br>`forward`: Blickrichtung<br>`up`: ungefähre Hoch-Richtung | View-Projektions-Matrix | – |

## `PixelSnapCamera3D.Snap`

```text
static final record PixelSnapCamera3D.Snap
```

Ergebnis des Einrastens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3f` | eingerastete Kameraposition |
| `pixelX` | `long` | Gitterindex entlang der Rechts-Achse |
| `pixelY` | `long` | Gitterindex entlang der Hoch-Achse |
| `residualX` | `float` | abgeschnittener Rest in virtuellen Pixeln (X) |
| `residualY` | `float` | abgeschnittener Rest in virtuellen Pixeln (Y) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snap(Vector3f position, long pixelX, long pixelY, float residualX, float residualY)` | – | `position`<br>`pixelX`<br>`pixelY`<br>`residualX`<br>`residualY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f position()` | – | – | – | – |
| `long pixelX()` | – | – | – | – |
| `long pixelY()` | – | – | – | – |
| `float residualX()` | – | – | – | – |
| `float residualY()` | – | – | – | – |

## `PixelSnapMotion`

```text
final class PixelSnapMotion
```

Subpixel-Akkumulator mit gerasterter Renderposition (`#1144`). Die Physikposition wird ganzzahlig in `1 / (tickRate · 1000)` Pixel geführt, dadurch entsteht ohne Gleitkommadrift ein fester Bresenham-Rhythmus. Gerundet wird symmetrisch zum Startpunkt, beide Achsen schalten bei gleicher Geschwindigkeit im selben Tick.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PixelSnapMotion(int tickRate)` | Erzeugt den Akkumulator am Ursprung. | `tickRate`: Ticks je Sekunde | `IllegalArgumentException`: wenn `tickRate <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset(int px, int py)` | Setzt die Position auf ganze Pixel. | `px`: Pixel X<br>`py`: Pixel Y | – | – |
| `void tick(double vx, double vy)` | Integriert einen Tick. | `vx`: Geschwindigkeit X in Pixel/s (auf 0,001 gerastert)<br>`vy`: Geschwindigkeit Y in Pixel/s (auf 0,001 gerastert) | – | – |
| `long pixelX()` | Gerasterte Renderposition X. | – | Pixel | – |
| `long pixelY()` | Gerasterte Renderposition Y. | – | Pixel | – |
| `double exactX()` | Exakte Physikposition X. | – | Pixel mit Nachkommaanteil | – |
| `double exactY()` | Exakte Physikposition Y. | – | Pixel mit Nachkommaanteil | – |

## `PlanarShadowProjector`

```text
final class PlanarShadowProjector
```

Flacht den Polygon-Schatten einer 2.5D-Figur per Scher-Projektion auf die Terrain-Ebene unter ihr ab (`#1721`). Die Ebene wird aus der Höhenfunktion unter dem Fußpunkt (zentrale Differenzen) abgeleitet. Jeder Eckpunkt wird entlang der Lichtrichtung auf diese Ebene gebracht und um `bias` entlang der Normale angehoben, liegt also nie unter der Schräge.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlanarShadowProjector(float bias)` | Erzeugt den Projektor. | `bias`: Abstand über der Ebene gegen Z-Fighting, `>= 0` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlanarShadowProjector.Plane planeUnder(PlanarShadowProjector.HeightFunction terrain, float x, float z, float step)` | Bestimmt die lokale Terrain-Ebene unter einem Fußpunkt. | `terrain`: Höhenfunktion<br>`x`: Fußpunkt X<br>`z`: Fußpunkt Z<br>`step`: Abtastweite der Ableitung | Ebene | – |
| `float[] project(float[] vertices, Vector3f lightTravel, PlanarShadowProjector.Plane plane)` | Projiziert Polygon-Eckpunkte auf die Ebene. | `vertices`: Eckpunkte `x,y,z` fortlaufend<br>`lightTravel`: Ausbreitungsrichtung des Lichts (von der Lampe zum Boden)<br>`plane`: Zielebene | projizierte Eckpunkte; leeres Feld, wenn das Licht parallel zur Ebene oder von unten kommt | – |

## `PlanarShadowProjector.HeightFunction`

```text
static interface PlanarShadowProjector.HeightFunction
```

Höhenfunktion des Terrains.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float height(float x, float z)` | Liefert die Terrainhöhe. | `x`: Welt X<br>`z`: Welt Z | Höhe Y | – |

## `PlanarShadowProjector.Plane`

```text
static final record PlanarShadowProjector.Plane
```

Terrain-Ebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `point` | `Vector3f` | Punkt auf der Ebene |
| `normal` | `Vector3f` | normierte Normale nach oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plane(Vector3f point, Vector3f normal)` | – | `point`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float distance(Vector3f p)` | Vorzeichenbehafteter Abstand eines Punkts. | `p`: Punkt | Abstand, positiv über der Ebene | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f point()` | – | – | – | – |
| `Vector3f normal()` | – | – | – | – |

## `PlanarWaterPass`

```text
final class PlanarWaterPass implements AutoCloseable
```

Planare Wasserfläche: Brechung, Beer-Lambert-Absorption nach Wassertiefe, Uferschaum und animierte Grund-Kaustiken (`#1694`). Eingaben sind die Szene ohne Wasser und je Pixel die Wassertiefe in Metern über dem Grund (`0` = trocken). Der Weg durch das Wasser ist diese Tiefe (senkrechter Blick).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlanarWaterPass()` | Übersetzt den Shader; benötigt einen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] absorb(PlanarWaterPass.Water water, float[] bed, float depthM)` | Beer-Lambert-Farbe ohne Brechung, Kaustik und Schaum. | `water`: Wasser<br>`bed`: Grundfarbe<br>`depthM`: Wassertiefe in Metern | Farbe an der Oberfläche | – |
| `void render(int sceneTexture, int depthTexture, int targetFbo, int width, int height, PlanarWaterPass.Water water, float time)` | Rendert das Wasser über die Szene. | `sceneTexture`: Szene ohne Wasser<br>`depthTexture`: Wassertiefe in Metern (R, Float)<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe<br>`water`: Wassereigenschaften<br>`time`: Zeit in Sekunden | – | – |
| `void close()` | – | – | – | – |

## `PlanarWaterPass.Water`

```text
static final record PlanarWaterPass.Water
```

Wassereigenschaften.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `absorption` | `float[]` | Absorptionskoeffizient je Meter (RGB) |
| `deepColor` | `float[]` | Farbe unendlich tiefen Wassers |
| `refraction` | `float` | Stärke der Brechung in UV-Einheiten |
| `caustics` | `float` | Helligkeit der Kaustiken |
| `foamDepth` | `float` | Wassertiefe in Metern, bis zu der Schaum liegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Water(float[] absorption, float[] deepColor, float refraction, float caustics, float foamDepth)` | – | `absorption`<br>`deepColor`<br>`refraction`<br>`caustics`<br>`foamDepth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] absorption()` | – | – | – | – |
| `float[] deepColor()` | – | – | – | – |
| `float refraction()` | – | – | – | – |
| `float caustics()` | – | – | – | – |
| `float foamDepth()` | – | – | – | – |

## `PlanckBlackbodyColor`

```text
final class PlanckBlackbodyColor
```

Planck-Schwarzkörper als lineare RGB-Farbe für Farbtemperaturen von 1.800 K bis 12.000 K (`#1595`). Das Spektrum wird über den Planck-Strahler integriert, mit der mehrlappigen Gauß-Näherung der CIE-1931- Farbabgleichfunktionen (Wyman, Sloan und Shirley 2013). Die XYZ-Werte werden nach linearem sRGB (D65) umgerechnet und so skaliert, dass die größte Komponente 1 ist. Der Planck-Strahler ist kein D65-Weißpunkt: bei 6.500 K liegt er rund `5e-3` in der Chromazität y neben D65. Das Ziel "1e-4 zu D65" ist daher mit diesem Modell nicht erreichbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] linearRgb(double kelvin)` | Lineare RGB-Farbe eines Schwarzkörpers. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000` | lineares RGB, größte Komponente gleich 1 | – |
| `static double[] chromaticity(double kelvin)` | CIE-1931-Chromazität eines Schwarzkörpers. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000` | `{x, y}` | – |

## `PlatformerMotor2D`

```text
final class PlatformerMotor2D
```

Platformer-Motor (`#1046`) mit gedämpftem Wandgleiten, gerichtetem Wand-Absprung samt Input-Lock und automatischer Corner-Correction an Deckenkanten. Der Körper ist ein AABB (`x, y` = linke obere Ecke, Y nach unten) in Pixeln. Bewegung erfolgt achsenweise in Teilschritten von höchstens einem Pixel mit Bisektion der letzten Strecke, ist also unabhängig von der Schrittweite tunnelsicher. • Wandgleiten: in der Luft, fallend und mit Eingabe gegen eine Wand wird die Schwerkraft gedämpft und die Fallgeschwindigkeit auf `wallSlideSpeed` begrenzt. • Wand-Absprung: Sprung an der Wand setzt eine Geschwindigkeit von der Wand weg; für `wallJumpLockTime` Sekunden wird die horizontale Eingabe ignoriert. • Corner-Correction: stößt der Kopf beim Aufsteigen an eine Deckenkante und genügt eine horizontale Verschiebung von höchstens `cornerCorrection` Pixeln, um frei zu kommen, wird X verschoben und die Aufwärtsbewegung ohne Geschwindigkeitsverlust fortgesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformerMotor2D(SolidWorld2D world, PlatformerMotor2D.Config config, double width, double height)` | Erzeugt einen Motor. | `world`: Kollisionswelt<br>`config`: Parameter<br>`width`: Körperbreite in px<br>`height`: Körperhöhe in px | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPosition(double px, double py)` | Setzt die Position und löscht die Geschwindigkeit. | `px`: linke Kante<br>`py`: obere Kante | – | – |
| `void setVelocity(double nvx, double nvy)` | Setzt die Geschwindigkeit. | `nvx`: X-Geschwindigkeit in px/s<br>`nvy`: Y-Geschwindigkeit in px/s | – | – |
| `double x()` | Linke Kante. | – | X | – |
| `double y()` | Obere Kante. | – | Y | – |
| `double vx()` | X-Geschwindigkeit. | – | px/s | – |
| `double vy()` | Y-Geschwindigkeit. | – | px/s (positiv = abwärts) | – |
| `double width()` | Körperbreite. | – | Breite in px | – |
| `double height()` | Körperhöhe. | – | Höhe in px | – |
| `int facing()` | Blickrichtung (Richtung der zuletzt gedrückten horizontalen Eingabe). | – | `-1` oder `1` | – |
| `boolean isGrounded()` | Steht der Körper auf festem Grund? | – | `true` am Boden | – |
| `boolean isWallSliding()` | Gleitet der Körper gerade an einer Wand? | – | `true` beim Wandgleiten | – |
| `int wallDirection()` | Wandkontakt. | – | `-1` links, `1` rechts, `0` keiner | – |
| `double inputLockRemaining()` | Verbleibende Input-Lock-Zeit nach einem Wand-Absprung. | – | Sekunden | – |
| `void setJumpGravity(JumpGravity2D curve)` | Aktiviert die phasenabhängige Sprung-Schwerkraft (`#1087`). | `curve`: Kurve oder `null` für die konstante Schwerkraft aus `Config` | – | – |
| `void step(double dt, double moveX, boolean jumpPressed)` | Simuliert einen Zeitschritt mit gehaltener Sprungtaste. | `dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe in `[-1, 1]`<br>`jumpPressed`: `true` im Frame des Tastendrucks | – | – |
| `void step(double dt, double moveX, boolean jumpPressed, boolean jumpHeld)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe in `[-1, 1]`<br>`jumpPressed`: `true` im Frame des Tastendrucks<br>`jumpHeld`: `true`, solange die Sprungtaste gehalten wird (wirkt nur mit `setJumpGravity`) | – | – |
| `void carry(double dx, double dy)` | Verschiebt den Körper mit Kollision, ohne Eingabe (Förderbänder, `#1094`). | `dx`: Versatz X<br>`dy`: Versatz Y | – | – |

## `PlatformerMotor2D.Config`

```text
static final record PlatformerMotor2D.Config
```

Bewegungsparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gravity` | `double` | Schwerkraft in px/s² |
| `maxFallSpeed` | `double` | maximale Fallgeschwindigkeit in px/s |
| `runSpeed` | `double` | Lauftempo in px/s |
| `groundAccel` | `double` | Bodenbeschleunigung in px/s² |
| `airAccel` | `double` | Luftbeschleunigung in px/s² |
| `jumpSpeed` | `double` | Absprunggeschwindigkeit nach oben in px/s |
| `wallSlideSpeed` | `double` | maximale Fallgeschwindigkeit beim Wandgleiten in px/s |
| `wallSlideGravityScale` | `double` | Schwerkraftfaktor beim Wandgleiten (Dämpfung) |
| `wallJumpSpeedX` | `double` | horizontale Absprunggeschwindigkeit von der Wand weg in px/s |
| `wallJumpSpeedY` | `double` | vertikale Absprunggeschwindigkeit in px/s |
| `wallJumpLockTime` | `double` | Dauer des Input-Locks nach dem Wand-Absprung in s |
| `cornerCorrection` | `double` | maximale automatische X-Verschiebung an Deckenkanten in px |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double gravity, double maxFallSpeed, double runSpeed, double groundAccel, double airAccel, double jumpSpeed, double wallSlideSpeed, double wallSlideGravityScale, double wallJumpSpeedX, double wallJumpSpeedY, double wallJumpLockTime, double cornerCorrection)` | – | `gravity`<br>`maxFallSpeed`<br>`runSpeed`<br>`groundAccel`<br>`airAccel`<br>`jumpSpeed`<br>`wallSlideSpeed`<br>`wallSlideGravityScale`<br>`wallJumpSpeedX`<br>`wallJumpSpeedY`<br>`wallJumpLockTime`<br>`cornerCorrection` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformerMotor2D.Config defaults()` | Standardwerte. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double gravity()` | – | – | – | – |
| `double maxFallSpeed()` | – | – | – | – |
| `double runSpeed()` | – | – | – | – |
| `double groundAccel()` | – | – | – | – |
| `double airAccel()` | – | – | – | – |
| `double jumpSpeed()` | – | – | – | – |
| `double wallSlideSpeed()` | – | – | – | – |
| `double wallSlideGravityScale()` | – | – | – | – |
| `double wallJumpSpeedX()` | – | – | – | – |
| `double wallJumpSpeedY()` | – | – | – | – |
| `double wallJumpLockTime()` | – | – | – | – |
| `double cornerCorrection()` | – | – | – | – |

## `PointLightShadowAtlas`

```text
final class PointLightShadowAtlas
```

Omnidirektionale Point-Light-Shadow-Cubemap-Atlas-Verwaltung (`#1645`). Jedes schattenwerfende Punktlicht belegt 6 quadratische Kacheln (die Würfelflächen `+X, −X, +Y, −Y, +Z, −Z`) in einem festen `{@value #ATLAS_SIZE}`×`{@value #ATLAS_SIZE}`-Atlas. Die Kachelgröße hängt von der Entfernung zur Kamera ab: `512` px nah, `256` px mittel, `128` px fern (`Settings`). Passt die Wunschbelegung nicht in den Atlas, werden zuerst die am weitesten entfernten Lichter eine Stufe herabgestuft (512 → 256 → 128); erst wenn selbst alle Lichter mit 128 px nicht passen, verlieren die entferntesten Lichter ihren Schatten (`Result#unshadowed()`). Die Platzierung arbeitet auf einem Raster aus 128-px-Zellen (`{@value #GRID}`×`{@value #GRID}`). Alle Kantenlängen sind Zweierpotenzen; werden die Kacheln absteigend nach Größe an ausgerichteten Positionen abgelegt, gelingt die Packung immer, sobald die Gesamtfläche in den Atlas passt – es gibt keinen Überlauf und keine Fragmentierung. Mit `16` Lichtern sind selbst im ungünstigsten Fall (alle nah) nach Herabstufung höchstens `16·6·128² = 1,5 Mpx` von `16,8 Mpx` belegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ATLAS_SIZE` | `int` | `4096` | Kantenlänge des Atlas in Pixeln. |
| `MIN_TILE` | `int` | `128` | Kleinste Kachelkante in Pixeln (Rasterzelle). |
| `GRID` | `int` | `32` | Zellen je Atlaskante. |
| `FACES` | `int` | `6` | Würfelflächen je Licht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PointLightShadowAtlas.Result allocate(List<PointLightShadowAtlas.Light> lights, Vec3 camera, PointLightShadowAtlas.Settings settings)` | Teilt den Atlas den Lichtern zu. | `lights`: Lichter<br>`camera`: Kameraposition<br>`settings`: Entfernungsstufen | Belegung ohne Überlauf | – |
| `static double[] atlasTexel(PointLightShadowAtlas.Entry entry, double dx, double dy, double dz)` | Bildet eine Richtung vom Licht auf Atlas-Texelkoordinaten ab (Fläche per größter Achse, Texelmitten-Klemmung, damit der Zugriff die Kachel nie verlässt). | `entry`: Belegung des Lichts<br>`dx`: Richtung X (Weltraum, relativ zum Licht)<br>`dy`: Richtung Y<br>`dz`: Richtung Z | `{x, y}` in Atlas-Pixeln, innerhalb der Kachel der getroffenen Fläche | – |

## `PointLightShadowAtlas.Entry`

```text
static final record PointLightShadowAtlas.Entry
```

Belegung eines Lichts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lightId` | `int` | Kennung des Lichts |
| `tileSize` | `int` | Kachelkante der sechs Flächen |
| `faces` | `List<PointLightShadowAtlas.Tile>` | sechs Kacheln in der Reihenfolge `+X, −X, +Y, −Y, +Z, −Z` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(int lightId, int tileSize, List<PointLightShadowAtlas.Tile> faces)` | Kopiert die Kachelliste unveränderlich. | `lightId`<br>`tileSize`<br>`faces` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lightId()` | – | – | – | – |
| `int tileSize()` | – | – | – | – |
| `List<PointLightShadowAtlas.Tile> faces()` | – | – | – | – |

## `PointLightShadowAtlas.Light`

```text
static final record PointLightShadowAtlas.Light
```

Schattenwerfendes Punktlicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | eindeutige Kennung |
| `position` | `Vec3` | Weltposition |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(int id, Vec3 position)` | – | `id`<br>`position` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |

## `PointLightShadowAtlas.Result`

```text
static final record PointLightShadowAtlas.Result
```

Ergebnis einer Belegung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<PointLightShadowAtlas.Entry>` | Belegungen der schattenwerfenden Lichter |
| `unshadowed` | `List<Integer>` | Kennungen der Lichter ohne Schatten (nur bei mehr als rund 170 Lichtern) |
| `usedPixels` | `long` | belegte Pixel im Atlas |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<PointLightShadowAtlas.Entry> entries, List<Integer> unshadowed, long usedPixels)` | Kopiert die Listen unveränderlich. | `entries`<br>`unshadowed`<br>`usedPixels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PointLightShadowAtlas.Entry> entries()` | – | – | – | – |
| `List<Integer> unshadowed()` | – | – | – | – |
| `long usedPixels()` | – | – | – | – |

## `PointLightShadowAtlas.Settings`

```text
static final record PointLightShadowAtlas.Settings
```

Entfernungsstufen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nearDistance` | `double` | Entfernung bis zu der 512 px gelten |
| `midDistance` | `double` | Entfernung bis zu der 256 px gelten (darüber 128 px) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(double nearDistance, double midDistance)` | Prüft die Parameter. | `nearDistance`<br>`midDistance` | `IllegalArgumentException`: bei `nearDistance < 0` oder `midDistance < nearDistance` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double nearDistance()` | – | – | – | – |
| `double midDistance()` | – | – | – | – |

## `PointLightShadowAtlas.Tile`

```text
static final record PointLightShadowAtlas.Tile
```

Kachel im Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante in Pixeln |
| `y` | `int` | obere Kante in Pixeln |
| `size` | `int` | Kantenlänge in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tile(int x, int y, int size)` | – | `x`<br>`y`<br>`size` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] uvRect()` | Liefert die normierten Atlas-Koordinaten der Kachel. | – | `{u0, v0, u1, v1}` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int size()` | – | – | – | – |

## `PolicyInferenceBridge`

```text
final class PolicyInferenceBridge
```

Deterministische Policy-Inferenz für 2D-Bewegungsagenten mit einem flachen Mehrschicht-Perzeptron (Ziel `#1211`). Gewichte liegen als flache Arrays vor (Zeilen = Ausgabe, Spalten = Eingabe, Schichten hintereinander). Verborgene Schichten nutzen ReLU, die Ausgabe ist linear. Die Auswertung ist sequenziell und ohne Allokation pro Tick; gleiche Eingaben liefern bitgleiche Ausgaben. Ein Import von ONNX-Dateien ist nicht Teil dieser Klasse; Gewichte werden direkt übergeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolicyInferenceBridge(int[] layerSizes, float[] weights, float[] biases)` | Erzeugt die Brücke aus Schichtgrößen und flachen Gewichten. | `layerSizes`: Größen aller Schichten inklusive Eingabe und Ausgabe, mindestens zwei Einträge<br>`weights`: Gewichte aller Schichten hintereinander, je Schicht zeilenweise<br>`biases`: Verschiebungen aller Schichten hintereinander | `IllegalArgumentException`: bei unpassenden Längen oder ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int inputSize()` | Liefert die Eingabegröße. | – | Anzahl der Eingabewerte | – |
| `int outputSize()` | Liefert die Ausgabegröße. | – | Anzahl der Ausgabewerte | – |
| `void infer(float[] observation, float[] output)` | Wertet das Netz für einen Agenten aus. | `observation`: Eingabevektor der Länge `inputSize()`<br>`output`: Ausgabevektor der Länge `outputSize()`, wird überschrieben | – | `IllegalArgumentException`: bei falschen Feldlängen |
| `void inferBatch(float[] observations, int agents, float[] outputs)` | Wertet das Netz für mehrere Agenten nacheinander aus; Eingaben und Ausgaben liegen flach hintereinander. | `observations`: Eingaben aller Agenten, je `inputSize()` Werte<br>`agents`: Anzahl der Agenten<br>`outputs`: Ausgaben aller Agenten, je `outputSize()` Werte | – | `IllegalArgumentException`: bei zu kleinen Feldern |

## `PortalFrustumClipper`

```text
final class PortalFrustumClipper
```

Rekursives Portal-Rendering durch Verengen des Sichtkegels (`#3844`). Der Clipper erzeugt aus einem `PortalSectorCuller` einen `Plan`: je durchquertem Portal einen `Pass` mit dem auf das projizierte Portal-Rechteck verengten Sichtkegel, der Stencil-Referenz (= Rekursionstiefe, siehe `PortalStencilPass`) und den darin liegenden Meshes. Meshes, die in keinem Kegel liegen — hinter Wänden, außerhalb der Portalöffnungen, hinter geschlossenen Portalen oder hinter der Kamera —, landen in `Plan#discarded()` und werden nie gezeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalFrustumClipper(PortalSectorCuller culler)` | Erzeugt den Clipper. | `culler`: Sektoren, Meshes und Portale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PortalFrustumClipper.Plan clip(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ)` | Berechnet den Render-Plan für eine Kameraposition. | `viewProjection`: View-Projektions-Matrix (OpenGL-Clip-Raum)<br>`eyeX`: Kameraposition X<br>`eyeY`: Kameraposition Y<br>`eyeZ`: Kameraposition Z | Plan; ohne Kamera-Sektor leer, alle Meshes verworfen | – |

## `PortalFrustumClipper.Pass`

```text
static final record PortalFrustumClipper.Pass
```

Ein Zeichendurchgang für einen Sektor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sector` | `int` | Sektor-Index |
| `viaPortal` | `int` | durchquertes Portal oder `-1` für den Kamera-Sektor |
| `depth` | `int` | Rekursionstiefe (Anzahl durchquerter Portale) |
| `stencilRef` | `int` | Stencil-Wert, auf den dieser Durchgang per `EQUAL` testet (`== depth`) |
| `meshes` | `List<String>` | im verengten Kegel liegende Meshes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pass(int sector, int viaPortal, int depth, int stencilRef, List<String> meshes)` | – | `sector`<br>`viaPortal`<br>`depth`<br>`stencilRef`<br>`meshes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int sector()` | – | – | – | – |
| `int viaPortal()` | – | – | – | – |
| `int depth()` | – | – | – | – |
| `int stencilRef()` | – | – | – | – |
| `List<String> meshes()` | – | – | – | – |

## `PortalFrustumClipper.Plan`

```text
static final record PortalFrustumClipper.Plan
```

Ergebnis eines Clip-Durchlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `passes` | `List<PortalFrustumClipper.Pass>` | Durchgänge in Zeichenreihenfolge (Tiefensuche) |
| `visible` | `Set<String>` | Meshes, die in mindestens einem Durchgang gezeichnet werden |
| `discarded` | `Set<String>` | Meshes, die der Clipper vollständig verwirft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plan(List<PortalFrustumClipper.Pass> passes, Set<String> visible, Set<String> discarded)` | – | `passes`<br>`visible`<br>`discarded` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int maxDepth()` | Größte Rekursionstiefe des Plans. | – | Tiefe (`0`, wenn nur der Kamera-Sektor gezeichnet wird, `-1` ohne Durchgänge) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PortalFrustumClipper.Pass> passes()` | – | – | – | – |
| `Set<String> visible()` | – | – | – | – |
| `Set<String> discarded()` | – | – | – | – |

## `PortalRenderPass`

```text
final class PortalRenderPass implements AutoCloseable
```

Rekursives Portal- und Spiegel-Rendering per Stencil (`#1530`), auf den Zuständen von `PortalStencilPass`. Ein Portal ist das Rechteck `[-halfW, halfW] x [-halfH, halfH]` in seiner lokalen xy-Ebene, Vorderseite `+z`. Zeigt ein Portal auf sich selbst, ist es ein Spiegel. Die Rekursion endet bei `maxDepth`; je Frame entstehen keine GL-Objekte. Das Ziel braucht Tiefen- und Stencilpuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalRenderPass()` | Erzeugt den Pass (GL-Kontext erforderlich). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(Matrix4f view, Matrix4f proj, List<PortalRenderPass.Portal> portals, int maxDepth, PortalRenderPass.Scene scene)` | Rendert die Szene mit Portalen; Farbe, Tiefe und Stencil müssen geleert sein. | `view`: Kamera-View<br>`proj`: Projektion<br>`portals`: Portale<br>`maxDepth`: größte Rekursionstiefe (`0..16`)<br>`scene`: Szene | – | – |
| `int sectorsDrawn()` | Zahl der im letzten Frame gezeichneten Sektoren. | – | Anzahl | – |
| `int deepestLevel()` | Größte erreichte Tiefe im letzten Frame. | – | Tiefe | – |
| `void close()` | – | – | – | – |

## `PortalRenderPass.Portal`

```text
static final record PortalRenderPass.Portal
```

Ein Portal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `transform` | `Matrix4f` | Welt aus lokal (ohne Skalierung) |
| `halfW` | `float` | halbe Breite |
| `halfH` | `float` | halbe Höhe |
| `linked` | `int` | Index des Ausgangsportals (eigener Index = Spiegel) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Portal(Matrix4f transform, float halfW, float halfH, int linked)` | – | `transform`<br>`halfW`<br>`halfH`<br>`linked` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Matrix4f transform()` | – | – | – | – |
| `float halfW()` | – | – | – | – |
| `float halfH()` | – | – | – | – |
| `int linked()` | – | – | – | – |

## `PortalRenderPass.Scene`

```text
static interface PortalRenderPass.Scene
```

Zeichnet die Szene einer Rekursionsstufe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(Matrix4f viewProjection, int depth)` | Zeichnet mit aktivem Stencil- und Tiefentest (Zustände nicht ändern). | `viewProjection`: Kameramatrix der Stufe<br>`depth`: Rekursionsstufe | – | – |

## `PortalSectorCuller`

```text
final class PortalSectorCuller
```

Portal- und Sektor-basiertes Occlusion-Culling für Innenarchitektur (`#1648`). Geschlossene Räume sind Sektoren; sie sind über rechteckige Portal-Öffnungen (Türen, Fenster) verbunden. Ausgehend vom Sektor der Kamera wird der Sichtkegel rekursiv beschnitten: Für jedes offene Portal, das im aktuellen Kegel liegt, entsteht ein engerer Kegel aus den vier Ebenen durch Kameraposition und Portalkante sowie der Portalebene selbst. Nur Meshes, deren Hüllquader alle Ebenen des jeweiligen Kegels schneidet, gelten als sichtbar. Ein geschlossenes Portal (open = false) beendet die Rekursion; Zyklen werden pro Pfad verhindert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalSectorCuller()` | Erzeugt den Culler mit einer maximalen Portal-Rekursionstiefe von 32. | – | – |
| `PortalSectorCuller(int maxDepth)` | Erzeugt den Culler. | `maxDepth`: maximale Anzahl durchquerter Portale entlang eines Sichtpfads | `IllegalArgumentException`: wenn `maxDepth < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addSector(String id, PortalSectorCuller.Aabb bounds)` | Legt einen Raum-Sektor an. | `id`: Name des Sektors<br>`bounds`: Raumvolumen (dient der Zuordnung der Kamera) | Sektor-Index | – |
| `void addMesh(int sector, String id, PortalSectorCuller.Aabb bounds)` | Ordnet einem Sektor ein Mesh zu. | `sector`: Sektor-Index<br>`id`: Mesh-Kennung<br>`bounds`: Hüllquader des Meshes | – | – |
| `int addPortal(int sectorA, int sectorB, double[][] corners)` | Verbindet zwei Sektoren über eine rechteckige Öffnung. Das Portal ist anfangs offen. | `sectorA`: Sektor-Index A<br>`sectorB`: Sektor-Index B<br>`corners`: vier Eckpunkte `[4][3]` des Rechtecks in Umlaufreihenfolge | Portal-Index | `IllegalArgumentException`: wenn nicht genau vier Ecken mit je drei Koordinaten übergeben werden |
| `void setPortalOpen(int portal, boolean open)` | Öffnet oder schließt ein Portal (z. B. eine Tür). | `portal`: Portal-Index<br>`open`: `true` = offen | – | – |
| `PortalSectorCuller.Result cull(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ)` | Ermittelt die sichtbaren Meshes. | `viewProjection`: View-Projektions-Matrix (OpenGL-Clip-Raum, `−w ≤ z ≤ w`)<br>`eyeX`: Kameraposition X<br>`eyeY`: Kameraposition Y<br>`eyeZ`: Kameraposition Z | sichtbare Meshes je Sektor | – |
| `int sectorCount()` | Liefert die Anzahl der Sektoren. | – | Anzahl | – |
| `int meshCount()` | Liefert die Anzahl aller registrierten Meshes. | – | Anzahl | – |

## `PortalSectorCuller.Aabb`

```text
static final record PortalSectorCuller.Aabb
```

Achsparalleler Hüllquader.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `double` | kleinste X-Koordinate |
| `minY` | `double` | kleinste Y-Koordinate |
| `minZ` | `double` | kleinste Z-Koordinate |
| `maxX` | `double` | größte X-Koordinate |
| `maxY` | `double` | größte Y-Koordinate |
| `maxZ` | `double` | größte Z-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contains(double x, double y, double z)` | Prüft, ob ein Punkt im Quader liegt (Ränder eingeschlossen). | `x`: X<br>`y`: Y<br>`z`: Z | `true`, wenn enthalten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double minZ()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double maxZ()` | – | – | – | – |

## `PortalSectorCuller.Result`

```text
static final record PortalSectorCuller.Result
```

Ergebnis eines Culling-Durchlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cameraSector` | `int` | Index des Kamera-Sektors oder `-1`, wenn die Kamera in keinem Sektor liegt |
| `visibleMeshes` | `List<List<String>>` | sichtbare Mesh-Kennungen je Sektor (Index = Sektor-Index, nie `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int cameraSector, List<List<String>> visibleMeshes)` | – | `cameraSector`<br>`visibleMeshes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int visibleCount(int sector)` | Zählt die sichtbaren Meshes eines Sektors. | `sector`: Sektor-Index | Anzahl | – |
| `int totalVisible()` | Zählt alle sichtbaren Meshes. | – | Anzahl über alle Sektoren | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int cameraSector()` | – | – | – | – |
| `List<List<String>> visibleMeshes()` | – | – | – | – |

## `PortalStencilPass`

```text
final class PortalStencilPass
```

Stencil- und Tiefenpuffer-Maskierung für rekursives Portal-Rendering (`#3844`). Je Rekursionsstufe `d` (Stencil-Wert des umgebenden Sektors) laufen vier Schritte mit demselben Portal-Rechteck: `Phase#MARK_PORTAL` erhöht den Stencil innerhalb des sichtbaren Portals auf `d + 1`; `Phase#CLEAR_DEPTH` setzt dort die Tiefe auf die Fernebene zurück; `Phase#DRAW_SECTOR` zeichnet den dahinterliegenden Sektor nur innerhalb der Maske; `Phase#RESTORE_DEPTH` schreibt die Portal-Tiefe zurück und senkt den Stencil wieder auf `d`, damit die Außenwelt korrekt verdeckt bleibt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PortalStencilPass.Step> steps(int depth)` | Liefert die vier Zustände einer Rekursionsstufe. | `depth`: Stencil-Wert des umgebenden Sektors (Kamera-Sektor = 0) | Schritte in Zeichenreihenfolge | `IllegalArgumentException`: wenn `depth` negativ ist oder `254` überschreitet |
| `static void apply(PortalStencilPass.Step step)` | Setzt den Zustand im aktuellen GL-Kontext (Stencil-Test wird eingeschaltet). | `step`: Zustand | – | – |
| `static void reset()` | Stellt Farb-/Tiefenmaske zurück und schaltet den Stencil-Test aus. | – | – | – |

## `PortalStencilPass.Phase`

```text
static final enum PortalStencilPass.Phase
```

Schritte einer Rekursionsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MARK_PORTAL` | Portal-Quad zeichnen: Stencil `d → d + 1`, nur wo es nicht verdeckt ist. |
| `CLEAR_DEPTH` | Portal-Quad auf Fernebene zeichnen: Tiefe in der Maske zurücksetzen. |
| `DRAW_SECTOR` | Meshes des Sektors zeichnen, Test `stencil == d + 1`. |
| `RESTORE_DEPTH` | Portal-Quad mit echter Tiefe zeichnen: Tiefe sichern, Stencil `d + 1 → d`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortalStencilPass.Phase[] values()` | – | – | – | – |
| `static PortalStencilPass.Phase valueOf(String name)` | – | `name` | – | – |

## `PortalStencilPass.Step`

```text
static final record PortalStencilPass.Step
```

Ein Render-Zustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `PortalStencilPass.Phase` | Schritt |
| `colorWrite` | `boolean` | ob Farbe geschrieben wird |
| `depthWrite` | `boolean` | ob Tiefe geschrieben wird |
| `depthFunc` | `int` | GL-Tiefenvergleich |
| `stencilRef` | `int` | Referenzwert des Stencil-Tests (`EQUAL`) |
| `stencilOpPass` | `int` | Stencil-Operation bei bestandenem Test (`GL_KEEP`, `GL_INCR`, `GL_DECR`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(PortalStencilPass.Phase phase, boolean colorWrite, boolean depthWrite, int depthFunc, int stencilRef, int stencilOpPass)` | – | `phase`<br>`colorWrite`<br>`depthWrite`<br>`depthFunc`<br>`stencilRef`<br>`stencilOpPass` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortalStencilPass.Phase phase()` | – | – | – | – |
| `boolean colorWrite()` | – | – | – | – |
| `boolean depthWrite()` | – | – | – | – |
| `int depthFunc()` | – | – | – | – |
| `int stencilRef()` | – | – | – | – |
| `int stencilOpPass()` | – | – | – | – |

## `PoseBuffer`

```text
final class PoseBuffer
```

Structure-of-Arrays-Pose-Speicher für 3D-Skelette (`#4822`). Ein Puffer enthält `poseCount()` lokale Posen eines `SkeletonAsset`s in einem Off-Heap-Segment (`ByteBuffer#allocateDirect(int)`, auf `{@value #ALIGNMENT}` Byte ausgerichtet). Jede Pose ist ein zusammenhängender SoA-Block aus `{@value #FLOATS_PER_BONE}` Kanal-Arrays (`TX TY TZ QX QY QZ QW SX SY SZ`, also Translation, Quaternion, Skalierung), jedes mit `boneStride()` Floats (Bone-Anzahl auf ein Vielfaches von 4 aufgerundet). Dadurch beginnt jedes Kanal-Array jeder Pose auf einer 16-Byte-Grenze (SIMD-tauglich), die Spaltenreihenfolge entspricht exakt der Bone-Reihenfolge des Skeletts, und eine ganze Pose lässt sich mit einer einzigen Bulk-Kopie lesen oder schreiben. Index eines Werts: `pose · poseStride + channel · boneStride + bone` mit `poseStride = 10 · boneStride`. Blend-Operationen arbeiten blockweise auf thread-lokalen Heap-Arbeitsfeldern und sind allokationsfrei. Nicht thread-sicher; disjunkte Posen dürfen aber parallel beschrieben werden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ALIGNMENT` | `int` | `16` | Byte-Ausrichtung jedes Kanal-Arrays jeder Pose. |
| `FLOATS_PER_BONE` | `int` | `10` | Anzahl Float-Kanäle je Bone. |
| `TX` | `int` | `0` | Kanal Translation X. |
| `TY` | `int` | `1` | Kanal Translation Y. |
| `TZ` | `int` | `2` | Kanal Translation Z. |
| `QX` | `int` | `3` | Kanal Quaternion X. |
| `QY` | `int` | `4` | Kanal Quaternion Y. |
| `QZ` | `int` | `5` | Kanal Quaternion Z. |
| `QW` | `int` | `6` | Kanal Quaternion W. |
| `SX` | `int` | `7` | Kanal Skalierung X. |
| `SY` | `int` | `8` | Kanal Skalierung Y. |
| `SZ` | `int` | `9` | Kanal Skalierung Z. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoseBuffer(SkeletonAsset skeleton, int poseCount)` | Erstellt einen Puffer und initialisiert alle Posen mit der Bind-Pose. | `skeleton`: Skelett (legt Bone-Anzahl und -Reihenfolge fest)<br>`poseCount`: Anzahl Posen (≥ 1) | `IllegalArgumentException`: bei ungültiger Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |
| `int boneCount()` | Liefert die Bone-Anzahl. | – | Bones je Pose | – |
| `int poseCount()` | Liefert die Posen-Anzahl. | – | Posen | – |
| `int boneStride()` | Liefert die Länge eines Kanal-Arrays in Floats (Vielfaches von 4). | – | Bone-Stride | – |
| `int poseStride()` | Liefert den Abstand zweier Posen in Floats (`10 · boneStride`). | – | Posen-Stride | – |
| `long rowByteOffset(int channel, int pose)` | Liefert den Byte-Offset des Kanal-Arrays einer Pose innerhalb des Segments. | `channel`: Kanal `0..9`<br>`pose`: Pose-Index | Byte-Offset | – |
| `int alignmentOffset(long byteOffset)` | Liefert die Fehlausrichtung einer Byte-Position bezogen auf die native Speicheradresse. | `byteOffset`: Byte-Offset im Segment | `0`, wenn die Adresse auf `{@value #ALIGNMENT}` Byte ausgerichtet ist | – |
| `boolean isOffHeap()` | Prüft, ob das Segment off-heap liegt. | – | `true` für direkten Speicher | – |
| `int byteSize()` | Liefert die Segmentgröße in Bytes. | – | Bytes | – |
| `float get(int channel, int pose, int bone)` | Liest einen Wert. | `channel`: Kanal<br>`pose`: Pose-Index<br>`bone`: Bone-Index | Wert | – |
| `void set(int channel, int pose, int bone, float value)` | Schreibt einen Wert. | `channel`: Kanal<br>`pose`: Pose-Index<br>`bone`: Bone-Index<br>`value`: Wert | – | – |
| `void setBone(int pose, int bone, float tx, float ty, float tz, float qx, float qy, float qz, float qw, float sx, float sy, float sz)` | Schreibt alle Kanäle eines Bones. | `pose`: Pose-Index<br>`bone`: Bone-Index<br>`tx`: Translation X<br>`ty`: Translation Y<br>`tz`: Translation Z<br>`qx`: Quaternion X<br>`qy`: Quaternion Y<br>`qz`: Quaternion Z<br>`qw`: Quaternion W<br>`sx`: Skalierung X<br>`sy`: Skalierung Y<br>`sz`: Skalierung Z | – | – |
| `void setBindPose(int pose)` | Setzt eine Pose auf die Bind-Pose des Skeletts. | `pose`: Pose-Index | – | – |
| `void readPose(int pose, float[] out, int offset)` | Liest eine Pose als AoS (`10` Floats je Bone). | `pose`: Pose-Index<br>`out`: Ziel<br>`offset`: Startindex | – | – |
| `void writePose(int pose, float[] in, int offset)` | Schreibt eine Pose aus AoS (`10` Floats je Bone). | `pose`: Pose-Index<br>`in`: Quelle<br>`offset`: Startindex | – | – |
| `void readBlock(int pose, float[] dst, int offset)` | Liest den SoA-Block einer Pose (`poseStride()` Floats) per Bulk-Kopie. | `pose`: Pose-Index<br>`dst`: Ziel<br>`offset`: Startindex im Ziel | – | – |
| `void writeBlock(int pose, float[] src, int offset)` | Schreibt den SoA-Block einer Pose (`poseStride()` Floats) per Bulk-Kopie. | `pose`: Pose-Index<br>`src`: Quelle<br>`offset`: Startindex in der Quelle | – | – |
| `void copyPose(PoseBuffer src, int srcPose, int dstPose)` | Kopiert eine Pose. | `src`: Quellpuffer (gleiche Bone-Anzahl)<br>`srcPose`: Quellpose<br>`dstPose`: Zielpose in diesem Puffer | – | – |
| `void blend(PoseBuffer a, int poseA, PoseBuffer b, int poseB, float weight, int dstPose)` | Mischt zwei Posen: Translation/Skalierung linear, Rotation per kürzestem nlerp. | `a`: Puffer der Pose A<br>`poseA`: Index der Pose A<br>`b`: Puffer der Pose B<br>`poseB`: Index der Pose B<br>`weight`: Gewicht von B (`0` = A, `1` = B)<br>`dstPose`: Zielpose in diesem Puffer (darf A oder B sein) | – | – |
| `static void blendAll(PoseBuffer a, PoseBuffer b, float weight, PoseBuffer dst)` | Mischt alle Posen zweier gleich großer Puffer auf dem aufrufenden Thread (blockweise Bulk-Kopien, allokationsfrei). | `a`: Puffer A<br>`b`: Puffer B<br>`weight`: Gewicht von B<br>`dst`: Zielpuffer (darf A oder B sein) | – | `IllegalArgumentException`: bei unterschiedlichen Größen |
| `static void blendAll(PoseBuffer a, PoseBuffer b, float weight, PoseBuffer dst, JobSystem jobs)` | Mischt alle Posen zweier gleich großer Puffer parallel: die Posen werden in zusammenhängende Bereiche geteilt, die als Jobs auf dem `JobSystem` laufen. | `a`: Puffer A<br>`b`: Puffer B<br>`weight`: Gewicht von B<br>`dst`: Zielpuffer (darf A oder B sein)<br>`jobs`: Job-System | – | `IllegalArgumentException`: bei unterschiedlichen Größen |

## `PoseSource`

```text
interface PoseSource
```

Abtastbare Animationsquelle für die Pose-Pipeline (`#4823`, `#4824`). Implementiert von `ClipAsset` (roh) und `CompressedClip` (komprimiert). Implementierungen müssen thread-sicher lesbar sein, da `AnimGraphRuntime` Charaktere parallel auswertet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float duration()` | Liefert die Dauer in Sekunden. | – | Dauer | – |
| `int boneCount()` | Liefert die Bone-Anzahl der Spuren. | – | Bones | – |
| `void sample(float time, PoseBuffer out, int pose)` | Tastet die Quelle zu einer Zeit ab und schreibt die lokale Pose. | `time`: Zeit in Sekunden (wird auf `[0, duration]` geklemmt)<br>`out`: Zielpuffer<br>`pose`: Zielpose | – | – |

## `PostFxComposer`

```text
final class PostFxComposer implements AutoCloseable
```

Ketten- und Verzweigungs-Engine für benutzerdefinierte Post-Processing-Effekte (`#1431`). Der Composer hält eine geordnete Liste von `PassSpec`s. Ein Pass ohne explizite Eingänge liest das Ergebnis seines Vorgängers (Kette; der erste liest `SCENE`); mit expliziten Eingängen kann er beliebige frühere Puffer lesen (Verzweigung/Zusammenführung, z. B. Bloom-Zweig). Aktivieren, Umordnen und Entfernen kompilieren einen frischen `FrameGraph2D`; die physischen Texturen werden über einen internen Pool wiederverwendet, sodass nach jedem Umbau genau die vom Plan benötigten Texturen beim `TextureAllocator` belegt sind (kein Leck). Schlägt ein Umbau fehl (Zyklus, unbekannter Eingang), bleibt der bisherige Zustand unverändert. Die Deklaration ist als `.vjava`-nahe Textform möglich (`parse`): # Kommentar pass bright in=scene out=bright format=RGBA16F pass blur in=bright pass combine in=scene,blur enabled=true present combine

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCENE` | `String` | `"scene"` | Name des importierten HDR-Szenenpuffers (Eingang der Kette). |
| `BACKBUFFER` | `String` | `"backbuffer"` | Name des importierten Ausgabepuffers. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PostFxComposer(int width, int height)` | Erzeugt einen Composer mit Zähl-Allokator und allen Farbformaten. | `width`: Breite der Puffer<br>`height`: Höhe der Puffer | – |
| `PostFxComposer(int width, int height, PostFxComposer.TextureAllocator allocator, Set<GpuTextureFormat> device)` | Erzeugt einen Composer. | `width`: Breite der Puffer<br>`height`: Höhe der Puffer<br>`allocator`: Allokator der physischen Texturen<br>`device`: vom Gerät unterstützte Render-Target-Formate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxComposer parse(String dsl, int width, int height, PostFxComposer.TextureAllocator allocator, Set<GpuTextureFormat> device)` | Liest eine Textdeklaration (siehe Klassenbeschreibung). | `dsl`: Quelltext<br>`width`: Breite der Puffer<br>`height`: Höhe der Puffer<br>`allocator`: Allokator<br>`device`: unterstützte Formate | Composer mit kompiliertem Graphen | `IllegalArgumentException`: bei Syntaxfehlern (mit Zeilennummer) oder unlösbarem Graphen |
| `String toDsl()` | Serialisiert den aktuellen Zustand als Textdeklaration (Rundreise mit `parse`). | – | Quelltext | – |
| `void bind(String passName, FrameGraph2D.PassExecutor executor)` | Ordnet die Ausführung eines Passes einem Callback zu. | `passName`: Pass-Name<br>`executor`: Callback (bleibt über Umbauten erhalten) | – | – |
| `void bypassWhenDisabled(String passName)` | Lässt Leser eines abgeschalteten Passes direkt dessen ersten Eingang lesen, statt an einem unbekannten Eingang zu scheitern (`#1538`). | `passName`: Pass-Name | – | – |
| `void addPass(PostFxComposer.PassSpec spec)` | Hängt einen Pass an. | `spec`: Deklaration | – | `IllegalArgumentException`: bei doppeltem Namen/Ausgang<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void addPass(PostFxComposer.PassSpec spec, int index)` | Fügt einen Pass an einer Position ein. | `spec`: Deklaration<br>`index`: Zielposition | – | `IllegalArgumentException`: bei doppeltem Namen/Ausgang<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void removePass(String name)` | Entfernt einen Pass. | `name`: Pass-Name | – | `IllegalArgumentException`: wenn der Pass unbekannt ist<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void movePass(String name, int newIndex)` | Verschiebt einen Pass an eine neue Position. | `name`: Pass-Name<br>`newIndex`: Zielposition in der Liste ohne den Pass | – | `IllegalArgumentException`: wenn der Pass unbekannt ist<br>`IllegalStateException`: bei Zyklus/unlösbarem Graphen (Zustand bleibt unverändert) |
| `void setEnabled(String name, boolean enabled)` | Schaltet einen Pass ein oder aus. | `name`: Pass-Name<br>`enabled`: neuer Zustand | – | `IllegalArgumentException`: wenn der Pass unbekannt ist<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void execute()` | Führt die kompilierte Kette aus. | – | – | – |
| `FrameGraph2D.Compiled compiled()` | Liefert den aktuellen kompilierten Plan. | – | Plan | – |
| `List<String> passOrder()` | Liefert die ausgeführten Passes ohne den internen Present-Pass. | – | Pass-Namen in Ausführungsreihenfolge | – |
| `List<PostFxComposer.PassSpec> passes()` | Liefert die deklarierten Passes (inklusive deaktivierter). | – | Kopie der Liste | – |
| `List<Integer> heldTextureIds()` | Liefert die Kennungen der belegten physischen Texturen. | – | Kennungen in Plan-Reihenfolge | – |
| `int recompileCount()` | Liefert die Anzahl der Neukompilierungen. | – | Zähler | – |
| `long lastRecompileNanos()` | Liefert die Dauer des letzten Umbaus. | – | Nanosekunden | – |
| `void close()` | – | – | – | – |

## `PostFxComposer.CountingAllocator`

```text
static final class PostFxComposer.CountingAllocator implements PostFxComposer.TextureAllocator
```

Zählender Headless-Allokator, der Lecks sichtbar macht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CountingAllocator()` | Erzeugt einen leeren Allokator. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int acquire(int width, int height, GpuTextureFormat format)` | – | `width`<br>`height`<br>`format` | – | – |
| `void release(int id)` | – | `id` | – | – |
| `int liveCount()` | Liefert die Anzahl derzeit belegter Texturen. | – | belegte Texturen | – |
| `int createdCount()` | Liefert die Gesamtzahl je belegter Texturen. | – | Anzahl der `acquire`-Aufrufe | – |

## `PostFxComposer.PassSpec`

```text
static final record PostFxComposer.PassSpec
```

Deklaration eines Post-FX-Passes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Pass-Name |
| `inputs` | `List<String>` | explizite Eingangspuffer; leer = Ausgang des Vorgängers |
| `output` | `String` | Name des geschriebenen Puffers |
| `format` | `GpuTextureFormat` | Format des Ausgangspuffers |
| `enabled` | `boolean` | `false` blendet den Pass aus der Kompilierung aus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PassSpec(String name, List<String> inputs, String output, GpuTextureFormat format, boolean enabled)` | Prüft die Namen und kopiert die Eingänge. | `name`: Pass-Name<br>`inputs`: explizite Eingänge<br>`output`: Ausgangspuffer<br>`format`: Format<br>`enabled`: aktiv | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxComposer.PassSpec chain(String name)` | Erzeugt eine Kettenstufe (`RGBA16F`, aktiv, Ausgang = Pass-Name). | `name`: Pass-Name | Deklaration | – |
| `static PostFxComposer.PassSpec of(String name, String... inputs)` | Erzeugt eine Stufe mit expliziten Eingängen (`RGBA16F`, aktiv, Ausgang = Pass-Name). | `name`: Pass-Name<br>`inputs`: Eingangspuffer | Deklaration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> inputs()` | – | – | – | – |
| `String output()` | – | – | – | – |
| `GpuTextureFormat format()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |

## `PostFxComposer.TextureAllocator`

```text
static interface PostFxComposer.TextureAllocator
```

Allokator physischer Texturen (GL-Anbindung oder Zähler im Headless-Betrieb).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int acquire(int width, int height, GpuTextureFormat format)` | Belegt eine physische Textur. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`format`: Format | eindeutige Kennung | – |
| `void release(int id)` | Gibt eine Textur frei. | `id`: Kennung aus `acquire` | – | – |

## `PostFxProfileBlender`

```text
final class PostFxProfileBlender
```

Blendet die Uniform-Parameter zweier Post-FX-Composer-Graphen stufenlos über eine Zielzeit (`#1498`). Uniforms heißen `pass.uniform`. Fehlt ein Uniform in einem Profil (Pass nicht vorhanden oder deaktiviert), wird von bzw. zu seinem Neutralwert geblendet (ohne Angabe `0`). LUTs werden über Gewichte gemischt, nie über Indizes. Ein Zonenwechsel während einer laufenden Blende startet beim aktuellen Zustand.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PostFxProfileBlender(PostFxProfileBlender.Profile initial, Map<String, float[]> neutral)` | Erzeugt den Blender. | `initial`: Startzone<br>`neutral`: Neutralwerte für einseitig vorhandene Uniforms | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void transitionTo(PostFxProfileBlender.Profile target, double seconds)` | Beginnt den Übergang in eine neue Zone. | `target`: Zielzone<br>`seconds`: Zielzeit; `0` schaltet beim nächsten `update(double)` um | – | – |
| `PostFxProfileBlender.Profile update(double dt)` | Schreitet die Blende fort. | `dt`: Frame-Dauer in Sekunden | Zustand dieses Frames; nach Ablauf der Zielzeit exakt das Zielprofil | – |
| `boolean isBlending()` | Prüft, ob eine Blende läuft. | – | `true` bis zum Erreichen des Ziels | – |

## `PostFxProfileBlender.Profile`

```text
static final record PostFxProfileBlender.Profile
```

Zustand einer Zone bzw. eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uniforms` | `Map<String, float[]>` | Uniform-Werte nach `pass.uniform` |
| `lutWeights` | `Map<String, Float>` | LUT-Name auf Gewicht; die Gewichte summieren sich auf `1` (leer = keine LUT) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(Map<String, float[]> uniforms, Map<String, Float> lutWeights)` | Kopiert die Karten. | `uniforms`<br>`lutWeights` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxProfileBlender.Profile of(PostFxComposer graph, Map<String, float[]> uniforms, String lut)` | Erzeugt ein Profil aus einem Composer-Graphen; Uniforms deaktivierter oder fehlender Passes entfallen. | `graph`: Graph der Zone<br>`uniforms`: Werte nach `pass.uniform`<br>`lut`: LUT der Zone oder `null` | Profil | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, float[]> uniforms()` | – | – | – | – |
| `Map<String, Float> lutWeights()` | – | – | – | – |

## `PremultipliedAlpha`

```text
final class PremultipliedAlpha
```

Kantenausblutung und Umwandlung nach vormultipliziertem Alpha (`#5650`). `bleedEdges(int, int, byte[])` füllt die Farbe voll transparenter Texel ringweise mit den Farben des Sprite-Randes; das schützt alle Verarbeitungsschritte im nicht vormultiplizierten Raum (Filterung, Mipmaps, Blockkompression, `SRC_ALPHA`-Blending) vor dunklen Säumen. `convert(int, int, byte[])` liefert das vormultiplizierte Ergebnis für `GL_ONE, GL_ONE_MINUS_SRC_ALPHA`; dort sind transparente Texel definitionsgemäß wieder `(0, 0, 0, 0)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] bleedEdges(int width, int height, byte[] rgba)` | Blutet die Randfarben in alle voll transparenten Texel aus; Alpha bleibt unverändert. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: nicht vormultipliziertes RGBA8 | neue Kopie mit ausgebluteten Farben | `IllegalArgumentException`: bei unpassender Puffergröße |
| `static byte[] convert(int width, int height, byte[] rgba)` | Wandelt eine Textur nach vormultipliziertem Alpha um (nach vorheriger Kantenausblutung). | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: nicht vormultipliziertes RGBA8 | vormultipliziertes RGBA8 | – |

## `ProceduralPatternFill`

```text
final class ProceduralPatternFill
```

Prozedurale UI-Muster ohne Assets (`#1471`): Karo, Guilloche, Marmor und Pergament. Alle Funktionen sind in der Kachel periodisch (ganzzahlige Frequenzen, Rauschgitter modulo Periode), Wiederholungen haben keine Naht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform int uPattern; uniform float uTile; uniform vec4 uColorA; uniform vec4 uColorB; uniform uint uSeed; out vec4 fragColor; const float TAU = 6.28318530718; float lattice(ivec2 c, int period) { uvec2 w = uvec2(c % period); uint h = (w.x * 1597334673u) ^ (w.y * 3812015801u) ^ (uSeed * 2654435761u); h *= 1274126177u; return float((h ^ (h >> 16u)) & 0xFFFFu) / 65535.0; } float noise(vec2 uv, int period) { vec2 p = uv * float(period); ivec2 i = ivec2(floor(p)); vec2 f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(lattice(i, period), lattice(i + ivec2(1, 0), period), f.x), mix(lattice(i + ivec2(0, 1), period), lattice(i + ivec2(1, 1), period), f.x), f.y); } float fbm(vec2 uv) { return 0.5 * noise(uv, 4) + 0.25 * noise(uv, 8) + 0.125 * noise(uv, 16) + 0.125 * noise(uv, 32); } void main() { vec2 uv = mod(gl_FragCoord.xy, uTile) / uTile; float k; if (uPattern == 0) { ivec2 c = ivec2(floor(uv * 8.0)); k = float((c.x + c.y) % 2); } else if (uPattern == 1) { float a = sin(TAU * (8.0 * uv.y + 0.5 * sin(TAU * 3.0 * uv.x))); float b = sin(TAU * (8.0 * uv.x + 0.5 * sin(TAU * 3.0 * uv.y))); k = 1.0 - smoothstep(0.0, 0.2, min(abs(a), abs(b))); } else if (uPattern == 2) { k = pow(abs(sin(TAU * (2.0 * uv.x + uv.y) + 6.0 * fbm(uv))), 0.5); } else { k = clamp(0.8 * fbm(uv) + 0.2 * noise(uv, 128), 0.0, 1.0); } fragColor = mix(uColorA, uColorB, k); } "` | Fragment-Shader; `uTile` ist die Kachelgröße in Pixeln, die Farben mischt das Muster. |

## `ProceduralPatternFill.Pattern`

```text
static final enum ProceduralPatternFill.Pattern
```

Mustertyp; `ordinal()` ist der Wert von `uPattern`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHECK` | Karo. |
| `GUILLOCHE` | Guilloche-Linien. |
| `MARBLE` | Marmor. |
| `PARCHMENT` | Pergament. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProceduralPatternFill.Pattern[] values()` | – | – | – | – |
| `static ProceduralPatternFill.Pattern valueOf(String name)` | – | `name` | – | – |

## `ProceduralWetMap`

```text
final class ProceduralWetMap
```

Prozeduraler Pfützen- und Nass-Normal-Generator (`#1574`). Erzeugt aus periodischem Wertrauschen eine Höhenkarte und leitet daraus eine Normal-Map im Format `ARGB` mit Alpha 255 ab. Die Höhenfunktion ist auf beiden Achsen periodisch, daher schließen gegenüberliegende Kanten nahtlos. Flache Pfützenbereiche erhalten die Normale `(0, 0, 1)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] normalMap(int width, int height, long seed, double strength)` | Erzeugt eine kachelbare Normal-Map. | `width`: Breite in Pixeln, positiv<br>`height`: Höhe in Pixeln, positiv<br>`seed`: Startwert des Rauschens<br>`strength`: Stärke der Höhenänderung, nicht negativ | Pixel als `ARGB`, zeilenweise von oben nach unten | – |

## `Ps1RetroMode`

```text
final class Ps1RetroMode
```

Retro-PS1-Schalter (`#1769`, CPU-Modell): Vertex-Grid-Quantisierung und affine UV-Projektion, global oder pro Material aktivierbar. Ist der Modus aus, liefern alle Funktionen die unveränderten Eingaben zurück, sodass sich das Abschalten rückstandslos auswirkt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ps1RetroMode()` | Erzeugt einen Schalter ohne aktive Übersteuerungen; der Modus ist zunächst aus. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setGlobalEnabled(boolean enabled)` | Setzt den globalen Schalter (z. B. aus einem Kamera-Post-Preset). | `enabled`: `true`, um den Retro-Modus global zu aktivieren | – | – |
| `boolean isGlobalEnabled()` | Liefert den globalen Schalter. | – | `true`, wenn der globale Retro-Modus aktiv ist | – |
| `void setMaterialOverride(String materialId, Boolean enabled)` | Setzt oder entfernt eine materialspezifische Übersteuerung. | `materialId`: Materialkennung<br>`enabled`: Übersteuerung; `null` entfernt sie | – | `NullPointerException`: wenn `materialId` `null` ist |
| `boolean isEnabledFor(String materialId)` | Prüft, ob der Retro-Modus für ein Material wirkt: Materialübersteuerung, sonst der globale Schalter. | `materialId`: Materialkennung | `true`, wenn der Retro-Modus wirkt | – |
| `double snapCoordinate(String materialId, double value, double step)` | Quantisiert eine Vertex-Position auf das Raster, sofern der Modus für das Material aktiv ist. | `materialId`: Materialkennung<br>`value`: Koordinate<br>`step`: Rasterschritt (`> 0`) | quantisierte Koordinate, oder `value` unverändert wenn der Modus aus ist | – |
| `double interpolateUv(String materialId, double uv0, double w0, double uv1, double w1, double t)` | Interpoliert eine UV-Koordinate zwischen zwei Eckpunkten. Im Retro-Modus affin (ohne Perspektivkorrektur), sonst perspektivisch korrekt mit den Gewichten `uv/w` und `1/w`. | `materialId`: Materialkennung<br>`uv0`: UV am Startpunkt<br>`w0`: Clip-W am Startpunkt (`> 0`)<br>`uv1`: UV am Endpunkt<br>`w1`: Clip-W am Endpunkt (`> 0`)<br>`t`: Interpolationsfaktor in `[0, 1]` | interpolierte UV-Koordinate | – |

## `RadianceCascadesGI`

```text
final class RadianceCascadesGI
```

2D-Global-Illumination über Radiance Cascades (`#1424`). Kaskade `i` besitzt Sonden im Abstand `2^i` Pixel mit je `4·4^i` Richtungen und tastet das Distanzintervall `[(4^i−1)/3, (4^(i+1)−1)/3)` ab: lineare Auflösung halbiert sich, Winkelauflösung vervierfacht sich, Intervalllänge vervierfacht sich (Penumbra-Bedingung). Die Zahl der Strahlen ist damit je Kaskade konstant (`raysPerCascade(int)`). Kaskaden werden von oben nach unten zusammengeführt; jeder Strahl der unteren Kaskade wird mit „Bilinear-Fix“ gegen die vier umliegenden Sonden der oberen Kaskade verfolgt: das Segment läuft vom Intervallbeginn der unteren Sonde bis zum Intervallbeginn der jeweiligen oberen Sonde. Dadurch bilden die Segmente aller Kaskaden zusammenhängende Polygonzüge, die exakt per DDA-Zellen- traversierung gegen die Occluder getestet werden — kein Licht durchdringt eine Wand (keine Light-Leaks). Mehrfachstreuung (Farbbluten) entsteht über `bounces`: deckende Zellen strahlen `Emission + Albedo · einfallende Fluenz` der Vorrunde ab. Diese Klasse ist die headless CPU-Referenz; `CASCADE_MERGE_COMPUTE_GLSL` ist der äquivalente GPU-Compute-Pass je Kaskade (Sonden-Atlas als `rgba16f`-Bild).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASE_RAYS` | `int` | `4` | Richtungen der Kaskade 0. |
| `BRANCHING` | `int` | `4` | Verzweigungsfaktor der Richtungen je Kaskade. |
| `CASCADE_MERGE_COMPUTE_GLSL` | `String` | `"#version 430 core layout(local_size_x = 8, local_size_y = 8) in; layout(rgba16f, binding = 0) uniform readonly image2D uUpper; layout(rgba16f, binding = 1) uniform writeonly image2D uCurrent; layout(binding = 2) uniform sampler2D uScene; uniform ivec2 uSceneSize; uniform int uCascade; uniform int uCascadeCount; uniform ivec2 uProbeCount; uniform ivec2 uUpperProbeCount; const float TAU = 6.283185307179586; vec4 traceSegment(vec2 a, vec2 b) { vec2 d = b - a; float len = length(d); int steps = int(ceil(len * 1.5)) + 1; for (int s = 0; s <= steps; s++) { vec2 p = a + d * (float(s) / float(max(steps, 1))); ivec2 c = ivec2(floor(p)); if (c.x < 0 \|\| c.y < 0 \|\| c.x >= uSceneSize.x \|\| c.y >= uSceneSize.y) { return vec4(0.0, 0.0, 0.0, 1.0); } vec4 cell = texelFetch(uScene, c, 0); if (cell.a > 0.5) { return vec4(cell.rgb, 0.0); } } return vec4(0.0, 0.0, 0.0, 1.0); } void main() { ivec2 texel = ivec2(gl_GlobalInvocationID.xy); int rays = 4 << (2 * uCascade); int side = 2 << uCascade; ivec2 probe = texel / side; ivec2 local = texel % side; int ray = local.y * side + local.x; if (probe.x >= uProbeCount.x \|\| probe.y >= uProbeCount.y \|\| ray >= rays) { return; } float spacing = float(1 << uCascade); vec2 p = (vec2(probe) + 0.5) * spacing; float tStart = float((1 << (2 * uCascade)) - 1) / 3.0; float tEnd = float((1 << (2 * uCascade + 2)) - 1) / 3.0; vec3 sum = vec3(0.0); if (uCascade == uCascadeCount - 1) { float ang = (float(ray) + 0.5) * TAU / float(rays); vec2 dir = vec2(cos(ang), sin(ang)); sum = traceSegment(p + dir * tStart, p + dir * tEnd).rgb; } else { vec2 g = p / (2.0 * spacing) - 0.5; ivec2 q0 = ivec2(floor(g)); vec2 f = g - vec2(q0); for (int k = 0; k < 4; k++) { int sub = ray * 4 + k; float ang = (float(sub) + 0.5) * TAU / float(rays * 4); vec2 dir = vec2(cos(ang), sin(ang)); vec3 acc = vec3(0.0); for (int n = 0; n < 4; n++) { ivec2 o = ivec2(n & 1, n >> 1); float w = (o.x == 1 ? f.x : 1.0 - f.x) * (o.y == 1 ? f.y : 1.0 - f.y); ivec2 q = clamp(q0 + o, ivec2(0), uUpperProbeCount - 1); vec2 qp = (vec2(q) + 0.5) * 2.0 * spacing; vec4 seg = traceSegment(p + dir * tStart, qp + dir * tEnd); int upperSide = side * 2; ivec2 upperTexel = q * upperSide + ivec2(sub % upperSide, sub / upperSide); vec3 upper = imageLoad(uUpper, upperTexel).rgb; acc += w * (seg.rgb + seg.a * upper); } sum += acc; } sum *= 0.25; } imageStore(uCurrent, texel, vec4(sum, 1.0)); } "` | GLSL-4.30-Compute-Shader für das Verfolgen und Zusammenführen einer Kaskade (Bilinear-Fix). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadianceCascadesGI(int width, int height, int cascadeCount)` | Erzeugt einen GI-Löser für ein festes Raster. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`cascadeCount`: Anzahl der Kaskaden (`1..8`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int cascadeCount()` | Liefert die Kaskadenzahl. | – | Anzahl | – |
| `static int probeSpacing(int cascade)` | Liefert den Sondenabstand einer Kaskade. | `cascade`: Kaskade | Abstand in Pixeln (`2^i`) | – |
| `static int rayCount(int cascade)` | Liefert die Richtungsanzahl einer Kaskade. | `cascade`: Kaskade | `4 · 4^i` | – |
| `static float intervalStart(int cascade)` | Liefert den Beginn des Distanzintervalls einer Kaskade. | `cascade`: Kaskade | Distanz in Pixeln (`(4^i − 1) / 3`) | – |
| `int probesX(int cascade)` | Liefert die Sondenanzahl in X. | `cascade`: Kaskade | Anzahl | – |
| `int probesY(int cascade)` | Liefert die Sondenanzahl in Y. | `cascade`: Kaskade | Anzahl | – |
| `long raysPerCascade(int cascade)` | Liefert die Strahlenzahl (Sonden × Richtungen) einer Kaskade dieses Lösers. | `cascade`: Kaskade | Strahlen | – |
| `static long raysPerCascade(int width, int height, int cascade)` | Liefert die Strahlenzahl (Sonden × Richtungen) einer Kaskade für eine beliebige Auflösung, ohne Puffer anzulegen (z. B. zur Budgetplanung für 1920×1080). | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`cascade`: Kaskade | Strahlen | – |
| `float[] compute(RadianceCascadesGI.Scene scene, int bounces)` | Berechnet die Fluenz (über alle Richtungen gemittelte Strahldichte) je Pixel. | `scene`: Szene gleicher Größe<br>`bounces`: zusätzliche Streurunden (`0` = nur direktes Licht) | RGB-Fluenz je Pixel (`width * height * 3`); der Puffer wird beim nächsten Aufruf überschrieben | `IllegalArgumentException`: bei abweichender Szenengröße oder negativen Runden |

## `RadianceCascadesGI.Scene`

```text
static final class RadianceCascadesGI.Scene
```

Szene als Zellraster: deckende Zellen mit Emission und Albedo.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scene(int width, int height)` | Erzeugt eine leere Szene. | `width`: Breite in Zellen/Pixeln<br>`height`: Höhe in Zellen/Pixeln | `IllegalArgumentException`: bei nicht positiven Abmessungen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Liefert die Breite. | – | Zellen | – |
| `int height()` | Liefert die Höhe. | – | Zellen | – |
| `RadianceCascadesGI.Scene emitter(int x0, int y0, int x1, int y1, float r, float g, float b)` | Füllt ein Rechteck mit einem leuchtenden, deckenden Emitter. | `x0`: linke Zelle (inklusive)<br>`y0`: obere Zelle (inklusive)<br>`x1`: rechte Zelle (exklusive)<br>`y1`: untere Zelle (exklusive)<br>`r`: Emission Rot<br>`g`: Emission Grün<br>`b`: Emission Blau | diese Szene | – |
| `RadianceCascadesGI.Scene wall(int x0, int y0, int x1, int y1, float r, float g, float b)` | Füllt ein Rechteck mit einem deckenden, diffus reflektierenden Occluder. | `x0`: linke Zelle (inklusive)<br>`y0`: obere Zelle (inklusive)<br>`x1`: rechte Zelle (exklusive)<br>`y1`: untere Zelle (exklusive)<br>`r`: Albedo Rot `0..1`<br>`g`: Albedo Grün `0..1`<br>`b`: Albedo Blau `0..1` | diese Szene | – |
| `boolean isOpaque(int x, int y)` | Prüft, ob eine Zelle deckend ist. | `x`: Zelle X<br>`y`: Zelle Y | `true` für Occluder/Emitter | – |

## `RadianceCascadesGlPass`

```text
final class RadianceCascadesGlPass implements AutoCloseable
```

Echter OpenGL-Pfad (GL 4.1 Core, Fragment-Shader statt Compute) der 2D-Radiance-Cascades-GI (`#1424`). Bildet `RadianceCascadesGI` 1:1 auf der GPU ab: gleiche Sondenraster (`2^i`), Richtungen (`4·4^i`), Intervalle und Bilinear-Fix-Merge; der Sonden-Atlas je Kaskade liegt als `RGBA16F`-Textur im Layout `texel = sonde · seite + (strahl mod seite, strahl / seite)` (Ping-Pong zwischen zwei Texturen). Die Segmentverfolgung ist dieselbe exakte DDA-Zellentraversierung wie in der CPU-Referenz, beschleunigt durch ein per Jump-Flooding (JFA + 1) erzeugtes Distanzfeld: Ist die nächste deckende Zelle mindestens `SKIP_MIN_DISTANCE` Zellen entfernt, springt der Strahl um `Distanz − (SKIP_MIN_DISTANCE − 1)` Zellen (Sicherheitsabstand für Zellausdehnung und JFA-Ungenauigkeit), sonst geht er Zelle für Zelle weiter. Mehrfachstreuung wie `RadianceCascadesGI#compute(RadianceCascadesGI.Scene, int)`. Alle Methoden verlangen einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKIP_MIN_DISTANCE` | `float` | `4.0` | Mindestdistanz (Zellen), ab der das Distanzfeld zum Überspringen genutzt wird. |
| `CASCADE_FRAGMENT_GLSL` | `String` | `"#version 410 core uniform sampler2D uScene; uniform sampler2D uSdf; uniform sampler2D uUpper; uniform ivec2 uSize; uniform int uCascade; uniform int uCascadeCount; uniform ivec2 uProbeCount; uniform ivec2 uUpperProbeCount; uniform float uSkipMin; out vec4 fragColor; const float TAU = 6.283185307179586; const float INF = 1e30; vec4 traceSeg(vec2 a, vec2 b) { vec2 d = b - a; vec2 size = vec2(uSize); float tMin = 0.0; float tMax = 1.0; if (d.x != 0.0) { float ta = -a.x / d.x; float tb = (size.x - a.x) / d.x; tMin = max(tMin, min(ta, tb)); tMax = min(tMax, max(ta, tb)); } else if (a.x < 0.0 \|\| a.x >= size.x) { return vec4(0.0); } if (d.y != 0.0) { float ta = -a.y / d.y; float tb = (size.y - a.y) / d.y; tMin = max(tMin, min(ta, tb)); tMax = min(tMax, max(ta, tb)); } else if (a.y < 0.0 \|\| a.y >= size.y) { return vec4(0.0); } if (tMin > tMax) { return vec4(0.0); } vec2 s = a + d * tMin; ivec2 c = clamp(ivec2(floor(s)), ivec2(0), uSize - 1); ivec2 st = ivec2(d.x > 0.0 ? 1 : -1, d.y > 0.0 ? 1 : -1); vec2 inv = vec2(d.x == 0.0 ? 0.0 : 1.0 / d.x, d.y == 0.0 ? 0.0 : 1.0 / d.y); float nextX = d.x == 0.0 ? INF : (float(c.x + (d.x > 0.0 ? 1 : 0)) - a.x) * inv.x; float nextY = d.y == 0.0 ? INF : (float(c.y + (d.y > 0.0 ? 1 : 0)) - a.y) * inv.y; float deltaX = d.x == 0.0 ? INF : abs(inv.x); float deltaY = d.y == 0.0 ? INF : abs(inv.y); float invLen = 1.0 / max(length(d), 1e-6); float t = tMin; for (int i = 0; i < 16384; i++) { vec4 cell = texelFetch(uScene, c, 0); if (cell.a > 0.5) { return vec4(cell.rgb, 1.0); } float dist = texelFetch(uSdf, c, 0).r; if (dist >= uSkipMin) { t += (dist - (uSkipMin - 1.0)) * invLen; if (t > tMax) { return vec4(0.0); } c = clamp(ivec2(floor(a + d * t)), ivec2(0), uSize - 1); nextX = d.x == 0.0 ? INF : (float(c.x + (d.x > 0.0 ? 1 : 0)) - a.x) * inv.x; nextY = d.y == 0.0 ? INF : (float(c.y + (d.y > 0.0 ? 1 : 0)) - a.y) * inv.y; continue; } if (nextX < nextY) { if (nextX > tMax) { return vec4(0.0); } t = nextX; c.x += st.x; if (c.x < 0 \|\| c.x >= uSize.x) { return vec4(0.0); } nextX += deltaX; } else { if (nextY > tMax) { return vec4(0.0); } t = nextY; c.y += st.y; if (c.y < 0 \|\| c.y >= uSize.y) { return vec4(0.0); } nextY += deltaY; } } return vec4(0.0); } void main() { ivec2 texel = ivec2(gl_FragCoord.xy); int side = 2 << uCascade; int rays = side * side; ivec2 probe = texel / side; ivec2 local = texel - probe * side; if (probe.x >= uProbeCount.x \|\| probe.y >= uProbeCount.y) { fragColor = vec4(0.0); return; } int ray = local.y * side + local.x; float spacing = float(1 << uCascade); vec2 p = (vec2(probe) + 0.5) * spacing; float t0 = float((1 << (2 * uCascade)) - 1) / 3.0; float t1 = float((1 << (2 * uCascade + 2)) - 1) / 3.0; if (uCascade == uCascadeCount - 1) { float ang = (float(ray) + 0.5) * TAU / float(rays); vec2 dir = vec2(cos(ang), sin(ang)); fragColor = vec4(traceSeg(p + dir * t0, p + dir * t1).rgb, 1.0); return; } vec2 g = p / (2.0 * spacing) - 0.5; ivec2 q0 = ivec2(floor(g)); vec2 f = g - vec2(q0); int upperSide = side * 2; vec3 sum = vec3(0.0); for (int k = 0; k < 4; k++) { int sub = ray * 4 + k; float ang = (float(sub) + 0.5) * TAU / float(rays * 4); vec2 dir = vec2(cos(ang), sin(ang)); vec2 a = p + dir * t0; for (int n = 0; n < 4; n++) { ivec2 o = ivec2(n & 1, n >> 1); float w = (o.x == 1 ? f.x : 1.0 - f.x) * (o.y == 1 ? f.y : 1.0 - f.y); if (w <= 0.0) { continue; } ivec2 q = clamp(q0 + o, ivec2(0), uUpperProbeCount - 1); vec2 qc = (vec2(q) + 0.5) * 2.0 * spacing; vec4 seg = traceSeg(a, qc + dir * t1); if (seg.a > 0.5) { sum += w * seg.rgb; } else { ivec2 ut = q * upperSide + ivec2(sub % upperSide, sub / upperSide); sum += w * texelFetch(uUpper, ut, 0).rgb; } } } fragColor = vec4(sum * 0.25, 1.0); } "` | GLSL-4.10-Fragment-Shader: Verfolgen und Zusammenführen einer Kaskade (Bilinear-Fix, DDA + Distanzsprung). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadianceCascadesGlPass(int width, int height, int cascadeCount)` | Erzeugt alle Texturen und Shader. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`cascadeCount`: Kaskaden (`1..8`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void uploadScene(RadianceCascadesGI.Scene scene)` | Lädt eine Szene (Emission + Deckung, Albedo) hoch und baut das Distanzfeld neu auf. | `scene`: Szene gleicher Größe | – | `IllegalArgumentException`: bei abweichender Größe |
| `void buildDistanceField()` | Baut das Distanzfeld der deckenden Zellen per Jump-Flooding (Schritte `2^k … 1`, plus ein zusätzlicher 1er-Schritt) auf. | – | – | – |
| `void compute(int bounces)` | Berechnet die Fluenz wie `RadianceCascadesGI#compute(RadianceCascadesGI.Scene, int)` für die zuletzt hochgeladene Szene (Distanzfeld muss aktuell sein). | `bounces`: zusätzliche Streurunden (`0` = nur direktes Licht) | – | `IllegalArgumentException`: bei negativen Runden |
| `void solveCascades()` | Führt den eigentlichen GI-Pass aus: alle Kaskaden von oben nach unten, dann die Fluenz-Reduktion. Verwendet die aktuelle Strahlungstextur (nach `compute(int)` bzw. `initRadiating()`). | – | – | – |
| `void initRadiating()` | Setzt die Strahlungstextur auf die reine Emission (Runde 0). | – | – | – |
| `int lastPasses()` | Liefert die Anzahl der Fullscreen-Pässe des letzten Aufrufs von `solveCascades()` bzw. `buildDistanceField()`. | – | Pässe | – |
| `float[] readFluence()` | Liest die Fluenz zurück (Zeile 0 = Pixelzeile 0). | – | RGB-Fluenz je Pixel (`width * height * 3`) | – |
| `void close()` | – | – | – | – |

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
