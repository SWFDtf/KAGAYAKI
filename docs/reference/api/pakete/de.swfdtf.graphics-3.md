# `de.swfdtf.graphics`: ClipAsset bis DiffShaderOptimizer.Result

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ClipAsset`

```text
final class ClipAsset implements PoseSource
```

Unkomprimierter, gleichmäßig abgetasteter Animations-Clip (`#4824`, `#4827`). Speichert je Frame und Bone die lokale Transformation (`tx ty tz qx qy qz qw sx sy sz`) in der Bone-Reihenfolge des zugehörigen `SkeletonAsset`s (`samples[(frame · boneCount + bone) · 10 + ch]`). Abtastung zwischen Frames: Translation/Skalierung linear, Rotation per kürzestem nlerp; das Ergebnis wird als SoA-Block mit einer Bulk-Kopie in den `PoseBuffer` geschrieben. Serialisierung über `toBytes()`/`fromBytes(byte[])` (Magic `KCLP`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClipAsset(String name, int boneCount, int frameCount, float frameRate, float[] samples)` | Erstellt einen Clip. | `name`: Name<br>`boneCount`: Bones je Frame<br>`frameCount`: Frames (≥ 1)<br>`frameRate`: Abtastrate in Hz (&gt; 0)<br>`samples`: `frameCount · boneCount · 10` Floats (wird kopiert) | `IllegalArgumentException`: bei inkonsistenten Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen. | – | Name | – |
| `int boneCount()` | – | – | – | – |
| `int frameCount()` | Liefert die Frame-Anzahl. | – | Frames | – |
| `float frameRate()` | Liefert die Abtastrate. | – | Frames pro Sekunde | – |
| `float duration()` | – | – | – | – |
| `float value(int frame, int bone, int channel)` | Liefert einen Abtastwert. | `frame`: Frame<br>`bone`: Bone<br>`channel`: Kanal `0..9` | Wert | – |
| `long rawByteSize()` | Liefert die Größe der Rohdaten (32-Bit-Floats) in Bytes. | – | `frameCount · boneCount · 10 · 4` | – |
| `void readFrame(int frame, float[] out, int offset)` | Kopiert einen Frame als AoS-Pose (`10` Floats je Bone). | `frame`: Frame<br>`out`: Ziel<br>`offset`: Startindex | – | – |
| `void sample(float time, PoseBuffer out, int pose)` | – | `time`<br>`out`<br>`pose` | – | – |
| `byte[] toBytes()` | Serialisiert den Clip (Big Endian, Magic `KCLP`). | – | Bytes | – |
| `static ClipAsset fromBytes(byte[] data)` | Liest einen mit `toBytes()` serialisierten Clip. | `data`: Bytes | Clip | `IllegalArgumentException`: bei ungültigen Daten |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `ClothCape3D`

```text
final class ClothCape3D
```

Verlet-Stoffbahn (Umhang, Banner) als Partikel-Feder-Netz mit Distanz-Constraints, Windfeld und Kapsel-Kollision (`#1724`). Die Kollision ist der letzte Schritt jedes Teilschritts. Damit auch Dreiecksflächen (nicht nur Vertices) außerhalb bleiben, werden Vertices auf den Radius `sqrt(r² + L²/3)` projiziert, wobei `L` die aktuell längste Dreieckskante ist: Für jeden Dreieckspunkt gilt dann ein Abstand von mindestens `r` zur Kapselachse. Nicht threadsicher; `stepAsync` darf erst nach Abschluss erneut gerufen werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClothCape3D(int columns, int rows, double width, double height, Vec3 topCenter)` | Legt eine senkrecht hängende Stoffbahn an; die oberste Reihe ist fixiert. | `columns`: Spalten (mindestens 2)<br>`rows`: Reihen (mindestens 2)<br>`width`: Breite<br>`height`: Höhe<br>`topCenter`: Mitte der Oberkante | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | `{@return Anzahl der Vertices}` | – | – | – |
| `Vec3 vertex(int column, int row)` | Liefert die Position eines Vertex. | `column`: Spalte<br>`row`: Reihe | Position | – |
| `void setAnchorOffset(Vec3 offset)` | Verschiebt die fixierte Oberkante relativ zur Ausgangslage (Schulterbewegung). | `offset`: Versatz | – | – |
| `CompletableFuture<Void> stepAsync(double dt, ClothCape3D.Capsule capsule, ClothCape3D.WindField wind, Executor worker)` | Simuliert einen Schritt auf einem Worker-Thread. | `dt`: Zeitschritt<br>`capsule`: Kapsel<br>`wind`: Windfeld<br>`worker`: Ausführer, z. B. `JobSystem` | Abschluss | – |
| `void step(double dt, ClothCape3D.Capsule capsule, ClothCape3D.WindField wind)` | Simuliert einen Schritt. Schnelle Kapselbewegungen werden unterteilt, damit kein Stoff durchtunnelt. | `dt`: Zeitschritt<br>`capsule`: Kapsel am Ende des Schritts<br>`wind`: Windfeld | – | – |

## `ClothCape3D.Capsule`

```text
static final record ClothCape3D.Capsule
```

Kollisionskapsel (Charakter-Rücken).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `Vec3` | erstes Achsenende |
| `b` | `Vec3` | zweites Achsenende |
| `radius` | `double` | Radius |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Capsule(Vec3 a, Vec3 b, double radius)` | – | `a`<br>`b`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 a()` | – | – | – | – |
| `Vec3 b()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `ClothCape3D.WindField`

```text
static interface ClothCape3D.WindField
```

Windfeld: Windgeschwindigkeit an einem Ort zu einer Zeit.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 sample(double x, double y, double z, double time)` | Tastet den Wind ab. | `x`: Ort x<br>`y`: Ort y<br>`z`: Ort z<br>`time`: Zeit in Sekunden | Wind als Beschleunigung | – |

## `ClothGrid2D`

```text
final class ClothGrid2D
```

Stoffgitter als Gitter-Verlet mit Struktur-, Scher- und Biegefedern unter Windkräften (`#1179`). Jeder Punkt speichert Position und vorherige Position; die Geschwindigkeit ist implizit. Die Federn werden als Abstandsbedingungen (Position Based Dynamics) gelöst, daher bleiben sie auch bei starken Böen stabil. Angeheftete Punkte bewegen sich nicht. Die Gitterpunkte sind zeilenweise abgelegt, Index `row * cols + col`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClothGrid2D(int cols, int rows, double spacing, double originX, double originY, double damping)` | Erzeugt ein Stoffgitter im Ruhezustand. | `cols`: Spaltenanzahl, mindestens 2<br>`rows`: Zeilenanzahl, mindestens 2<br>`spacing`: Abstand benachbarter Punkte, positiv<br>`originX`: linke obere Ecke X<br>`originY`: linke obere Ecke Y<br>`damping`: Dämpfung der Geschwindigkeit je Schritt in `[0, 1]` | `IllegalArgumentException`: bei zu kleinem Gitter oder ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pin(int row, int col)` | Heftet einen Punkt fest. | `row`: Zeile<br>`col`: Spalte | – | `IndexOutOfBoundsException`: bei ungültigen Koordinaten |
| `void step(double dt, double windX, double windY)` | Berechnet einen Schritt mit konstanter Windbeschleunigung auf alle beweglichen Punkte. | `dt`: Schrittweite in Sekunden, positiv<br>`windX`: Windbeschleunigung X<br>`windY`: Windbeschleunigung Y | – | `IllegalArgumentException`: wenn `dt` nicht positiv ist |
| `double x(int row, int col)` | Liefert die X-Position eines Punkts. | `row`: Zeile<br>`col`: Spalte | X-Koordinate | – |
| `double y(int row, int col)` | Liefert die Y-Position eines Punkts. | `row`: Zeile<br>`col`: Spalte | Y-Koordinate | – |
| `int springCount()` | Liefert die Anzahl der Federn (Struktur, Scher und Biegung). | – | Federanzahl | – |
| `double maxStretch()` | Liefert die größte Abweichung eines Federabstands von seiner Ruhelänge. | – | maximale absolute Dehnung | – |

## `ClothoidTransition2D`

```text
final class ClothoidTransition2D
```

Gerade – Klothoide – Kreisbogen – Klothoide – Gerade mit stetiger Krümmung (`#1133`). Die Krümmung `kappa(s)` ist über die Bogenlänge stückweise linear und an allen Übergängen exakt stetig. Start ist der Ursprung mit Richtung `+x`; positive Krümmung dreht zu `+y`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClothoidTransition2D(double entryLine, double transition, double radius, double arcLength, double exitLine)` | Erzeugt den Verlauf. | `entryLine`: Länge der Einlaufgeraden<br>`transition`: Länge jeder Klothoide (positiv)<br>`radius`: Kreisradius (vorzeichenbehaftet, nicht `0`)<br>`arcLength`: Länge des Kreisbogens<br>`exitLine`: Länge der Auslaufgeraden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double length()` | Gesamtlänge. | – | Bogenlänge | – |
| `double curvature(double s)` | Krümmung an der Bogenlänge `s`. | `s`: Bogenlänge (wird geklemmt) | Krümmung | – |
| `double jumpAt(int joint)` | Krümmungssprung an einem der vier Übergänge: Anfangswert des folgenden minus Endwert des vorigen Abschnitts. | `joint`: Übergang `0..3` | Sprunghöhe | – |
| `double heading(double s)` | Richtung an der Bogenlänge `s`. | `s`: Bogenlänge | Winkel in rad | – |
| `double[] point(double s)` | Punkt an der Bogenlänge `s`. | `s`: Bogenlänge | `{x, y}` | – |

## `ClusteredForwardPlus`

```text
final class ClusteredForwardPlus
```

Clustered-Forward+-Lichtgitter (`#1624`). Das Kamera-Frustum wird in `{@value #CLUSTERS_X}`×`{@value #CLUSTERS_Y}`×`{@value #CLUSTERS_Z}` View-Space-Cluster (Froxel) unterteilt: gleichmäßige Kacheln in x/y (NDC) und exponentielle Tiefenscheiben `d_k = near · (far/near)^(k/24)`. Jeder Cluster bekommt eine konservative View-Space-AABB. `build()` weist bis zu `{@value #MAX_LIGHTS}` Punkt- und Spotlichter (Spot über die Hüllkugel) per Kugel-AABB-Test zu und erzeugt eine kompakte Light-Index-List: je Cluster `(offset, count)` in eine globale, nach Lichtindex aufsteigende Indexliste — exakt das Layout der SSBOs, die der Fragment-Shader `FRAGMENT_SHADER_GLSL` liest. Die Zuweisung läuft zweiphasig (zählen, Präfixsumme, füllen) und ist im eingeschwungenen Zustand allokationsfrei. Da Lichter außerhalb ihres Radius exakt `0` beitragen und die Zuweisung konservativ ist, liefert `shadeClustered` bitgenau dieselbe Ausleuchtung wie die Brute-Force-Referenz `shadeReference`. Konventionen: View-Space mit Blick entlang `-z`; Positionen und Richtungen im View-Space.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CLUSTERS_X` | `int` | `16` | Cluster in x. |
| `CLUSTERS_Y` | `int` | `9` | Cluster in y. |
| `CLUSTERS_Z` | `int` | `24` | Tiefenscheiben. |
| `CLUSTER_COUNT` | `int` | `3456` | Gesamtzahl der Cluster. |
| `MAX_LIGHTS` | `int` | `1024` | Maximale Lichtanzahl je Frame. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 430 core struct Light { vec4 positionRadius; vec4 colorType; vec4 directionCosOuter; vec4 cosInnerPad; }; layout(std430, binding = 0) readonly buffer Lights { Light lights[]; }; layout(std430, binding = 1) readonly buffer ClusterGrid { uvec2 offsetCount[]; }; layout(std430, binding = 2) readonly buffer LightIndices { uint lightIndex[]; }; uniform vec2 uViewport; uniform float uNear; uniform float uLogFarOverNear; in vec3 vViewPos; in vec3 vViewNormal; in vec3 vAlbedo; out vec4 fragColor; const uvec3 GRID = uvec3(16u, 9u, 24u); void main() { float depth = -vViewPos.z; uint slice = uint(clamp(floor(log(depth / uNear) / uLogFarOverNear * float(GRID.z)), 0.0, float(GRID.z - 1u))); uvec2 tile = uvec2(clamp(gl_FragCoord.xy / uViewport * vec2(GRID.xy), vec2(0.0), vec2(GRID.xy) - 1.0)); uint cluster = tile.x + GRID.x * (tile.y + GRID.y * slice); uvec2 oc = offsetCount[cluster]; vec3 n = normalize(vViewNormal); vec3 sum = vec3(0.0); for (uint i = 0u; i < oc.y; ++i) { Light l = lights[lightIndex[oc.x + i]]; vec3 toLight = l.positionRadius.xyz - vViewPos; float dist = length(toLight); if (dist >= l.positionRadius.w) { continue; } vec3 ldir = toLight / dist; float x = dist / l.positionRadius.w; float att = (1.0 - x * x) * (1.0 - x * x); if (l.colorType.w > 0.5) { float cd = dot(-ldir, l.directionCosOuter.xyz); att *= smoothstep(l.directionCosOuter.w, l.cosInnerPad.x, cd); } sum += l.colorType.rgb * (att * max(dot(n, ldir), 0.0)); } fragColor = vec4(vAlbedo * sum, 1.0); } "` | GLSL-4.30-Fragment-Shader: Cluster-Lookup und Akkumulation über die Light-Index-List. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClusteredForwardPlus(double fovYDegrees, double aspect, double near, double far)` | Erzeugt das Lichtgitter für eine perspektivische Kamera. | `fovYDegrees`: vertikales Sichtfeld in Grad<br>`aspect`: Seitenverhältnis Breite/Höhe<br>`near`: Near-Plane (&gt; 0)<br>`far`: Far-Plane (&gt; near) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double near()` | Liefert die Near-Plane. | – | Near-Plane | – |
| `double far()` | Liefert die Far-Plane. | – | Far-Plane | – |
| `double sliceDepth(int k)` | Liefert die Tiefe (positiv) der Scheibengrenze `k`. | `k`: Scheibengrenze `0..24` | Tiefe in View-Space-Einheiten | – |
| `static int clusterIndex(int x, int y, int z)` | Liefert den linearen Clusterindex. | `x`: Kachel x<br>`y`: Kachel y<br>`z`: Tiefenscheibe | Index `x + 16·(y + 9·z)` | – |
| `int clusterOf(double vx, double vy, double vz)` | Bestimmt den Cluster eines View-Space-Punkts im Frustum (wie der Shader, aber über die exakten Scheibengrenzen). | `vx`: View-Space x<br>`vy`: View-Space y<br>`vz`: View-Space z (negativ vor der Kamera) | Clusterindex oder `-1` außerhalb von `[near, far]` | – |
| `double[] clusterAabb(int cluster, double[] out)` | Liefert die View-Space-AABB eines Clusters. | `cluster`: Clusterindex<br>`out`: Ziel `{minX, minY, minZ, maxX, maxY, maxZ}` | `out` | – |
| `void clearLights()` | Entfernt alle Lichter. | – | – | – |
| `int addPointLight(double x, double y, double z, double range, double r, double g, double b)` | Fügt ein Punktlicht hinzu. | `x`: View-Space x<br>`y`: View-Space y<br>`z`: View-Space z<br>`range`: Reichweite (&gt; 0)<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau | Lichtindex | `IllegalStateException`: bei mehr als `{@value #MAX_LIGHTS}` Lichtern |
| `int addSpotLight(double x, double y, double z, double dx, double dy, double dz, double range, double innerCos, double outerCos, double r, double g, double b)` | Fügt ein Spotlicht hinzu (Zuweisung über die Hüllkugel). | `x`: View-Space x<br>`y`: View-Space y<br>`z`: View-Space z<br>`dx`: Richtung x<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`range`: Reichweite (&gt; 0)<br>`innerCos`: Kosinus des inneren Kegelwinkels<br>`outerCos`: Kosinus des äußeren Kegelwinkels (`< innerCos`)<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau | Lichtindex | `IllegalStateException`: bei mehr als `{@value #MAX_LIGHTS}` Lichtern |
| `int lightCount()` | Liefert die Lichtanzahl. | – | Anzahl | – |
| `void build()` | Weist alle Lichter den Clustern zu und baut die kompakte Light-Index-List. | – | – | – |
| `int lightOffset(int cluster)` | Liefert den Offset eines Clusters in der Light-Index-List. | `cluster`: Clusterindex | Offset | – |
| `int lightCount(int cluster)` | Liefert die Lichtanzahl eines Clusters. | `cluster`: Clusterindex | Anzahl | – |
| `int indexListSize()` | Liefert die Länge der kompakten Light-Index-List. | – | Einträge | – |
| `int lightIndex(int i)` | Liefert einen Eintrag der Light-Index-List. | `i`: Position | Lichtindex | – |
| `void packLights(float[] out)` | Schreibt die Lichtdaten im GPU-Layout (je Licht 16 Floats: `positionRadius`, `colorType`, `directionCosOuter`, `cosInnerPad`) — passend zu `FRAGMENT_SHADER_GLSL` und `ClusteredForwardPlusRenderer`. | `out`: Ziel mit mindestens `16 · lightCount()` Einträgen | – | – |
| `void packClusterGrid(int[] out)` | Schreibt das Clustergitter als `(offset, count)`-Paare je Cluster. | `out`: Ziel mit mindestens `2 · CLUSTER_COUNT` Einträgen | – | – |
| `void packLightIndices(int[] out)` | Schreibt die kompakte Light-Index-List. | `out`: Ziel mit mindestens `indexListSize()` Einträgen | – | – |
| `long lastAabbTests()` | Liefert die Anzahl der Kugel-AABB-Tests des letzten `build()` (beide Phasen). | – | Tests | – |
| `double[] shadeClustered(double x, double y, double z, double nx, double ny, double nz, double[] out)` | Schattiert einen View-Space-Punkt über die Lichtliste seines Clusters (CPU-Referenz des Shaders). | `x`: Position x<br>`y`: Position y<br>`z`: Position z<br>`nx`: Normale x (normiert)<br>`ny`: Normale y<br>`nz`: Normale z<br>`out`: Ziel RGB (wird überschrieben) | `out` | – |
| `double[] shadeReference(double x, double y, double z, double nx, double ny, double nz, double[] out)` | Schattiert einen View-Space-Punkt per Brute-Force über alle Lichter (Referenz). | `x`: Position x<br>`y`: Position y<br>`z`: Position z<br>`nx`: Normale x (normiert)<br>`ny`: Normale y<br>`nz`: Normale z<br>`out`: Ziel RGB (wird überschrieben) | `out` | – |

## `ClusteredForwardPlusRenderer`

```text
final class ClusteredForwardPlusRenderer
```

OpenGL-Pfad des Clustered-Forward+-Lichtgitters (`#1624`) für OpenGL 3.3/4.1 Core. Da Shader-Storage-Buffer erst ab OpenGL 4.3 existieren (macOS endet bei 4.1), liegen Lichtdaten, Clustergitter und Light-Index-List in Texture-Buffern (`samplerBuffer`/`usamplerBuffer`) im selben Layout wie die SSBOs von `ClusteredForwardPlus#FRAGMENT_SHADER_GLSL`. Neben dem Cluster-Shader wird ein Brute-Force-Referenzshader gebaut, der alle Lichter mit identischer Beleuchtungsfunktion aufsummiert. Geometrie: View-Space-Positionen und -Normalen (`6` Floats je Vertex), Dreiecksindizes. Benötigt einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL_410` | `String` | `"#version 410 core layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNormal; uniform mat4 uProjection; out vec3 vViewPos; out vec3 vViewNormal; void main() { vViewPos = aPos; vViewNormal = aNormal; gl_Position = uProjection * vec4(aPos, 1.0); } "` | Vertex-Shader (GLSL 4.10): View-Space-Position und -Normale. |
| `FRAGMENT_SHADER_GLSL_410` | `String` | – | Fragment-Shader (GLSL 4.10) mit Cluster-Lookup über die Light-Index-List. |
| `REFERENCE_FRAGMENT_SHADER_GLSL_410` | `String` | `"#version 410 core uniform samplerBuffer uLights; uniform usamplerBuffer uClusters; uniform usamplerBuffer uIndices; uniform vec2 uViewport; uniform float uNear; uniform float uLogFarOverNear; uniform int uLightCount; uniform vec3 uAlbedo; in vec3 vViewPos; in vec3 vViewNormal; out vec4 fragColor; const uvec3 GRID = uvec3(16u, 9u, 24u); vec3 contribution(int li, vec3 n) { vec4 positionRadius = texelFetch(uLights, li * 4); vec3 toLight = positionRadius.xyz - vViewPos; if (dot(toLight, toLight) > positionRadius.w * positionRadius.w * 1.0001) { return vec3(0.0); } float dist = length(toLight); if (dist >= positionRadius.w \|\| dist == 0.0) { return vec3(0.0); } vec4 colorType = texelFetch(uLights, li * 4 + 1); vec3 ldir = toLight / dist; float x = dist / positionRadius.w; float att = (1.0 - x * x) * (1.0 - x * x); if (colorType.w > 0.5) { vec4 dirCosOuter = texelFetch(uLights, li * 4 + 2); float cosInner = texelFetch(uLights, li * 4 + 3).x; att *= smoothstep(dirCosOuter.w, cosInner, dot(-ldir, dirCosOuter.xyz)); } return colorType.rgb * (att * max(dot(n, ldir), 0.0)); } void main() { vec3 n = normalize(vViewNormal); vec3 sum = vec3(0.0); #ifdef CLUSTERED float depth = -vViewPos.z; uint slice = uint(clamp(floor(log(depth / uNear) / uLogFarOverNear * float(GRID.z)), 0.0, float(GRID.z - 1u))); uvec2 tile = uvec2(clamp(gl_FragCoord.xy / uViewport * vec2(GRID.xy), vec2(0.0), vec2(GRID.xy) - 1.0)); int cluster = int(tile.x + GRID.x * (tile.y + GRID.y * slice)); uvec2 oc = texelFetch(uClusters, cluster).xy; for (uint i = 0u; i < oc.y; ++i) { sum += contribution(int(texelFetch(uIndices, int(oc.x + i)).x), n); } #else for (int i = 0; i < uLightCount; ++i) { sum += contribution(i, n); } #endif fragColor = vec4(uAlbedo * sum, 1.0); } "` | Brute-Force-Referenz (GLSL 4.10): summiert alle Lichter mit derselben Beleuchtungsfunktion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClusteredForwardPlusRenderer()` | Kompiliert beide Programme und legt Puffer an (aktueller GL-Kontext erforderlich). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void uploadMesh(float[] positionsNormals, int[] triangleIndices)` | Lädt die Geometrie hoch. | `positionsNormals`: je Vertex `(x, y, z, nx, ny, nz)` im View-Space<br>`triangleIndices`: Dreiecksindizes | – | – |
| `void uploadLights(ClusteredForwardPlus grid)` | Lädt Lichter, Clustergitter und Light-Index-List eines gebauten Gitters (`ClusteredForwardPlus#build()`) in die Texture-Buffer. | `grid`: gebautes Lichtgitter | – | – |
| `void draw(float[] projection, int viewportWidth, int viewportHeight, float[] albedo, boolean bruteForce)` | Zeichnet die Geometrie in den aktuell gebundenen Framebuffer. | `projection`: Projektionsmatrix (16 Floats, spaltenweise)<br>`viewportWidth`: Viewport-Breite in Pixeln (muss dem gesetzten `glViewport` entsprechen)<br>`viewportHeight`: Viewport-Höhe in Pixeln<br>`albedo`: Albedo `(r, g, b)`<br>`bruteForce`: `true`: Referenzshader über alle Lichter statt Cluster-Lookup | – | – |
| `void dispose()` | Gibt alle GL-Ressourcen frei. | – | – | – |

## `CollisionParticleSimulator`

```text
final class CollisionParticleSimulator implements AutoCloseable
```

GPU-Partikel mit Tiefenpuffer-Kollision per Ping-Pong-Transform-Feedback unter GL 3.3 Core (`#1695`). Je Partikel `vec4(position.xyz, leben)` und `vec4(tempo.xyz, 0)`. Koordinaten sind der Clip-Raum der Tiefenkarte: `xy` in `[-1, 1]`, `z` als Tiefenwert `[0, 1]` mit wachsender Entfernung. Taucht ein Partikel hinter die Oberfläche, wird es an der Normale der Tiefenkarte gespiegelt. Nach der Initialisierung lädt die CPU keine Vertices mehr hoch.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CollisionParticleSimulator(float[] initial)` | Lädt die Startpartikel einmalig hoch. | `initial`: je Partikel 8 Floats: Position, Leben, Tempo, 0 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(int depthTexture, float dt, float[] gravity, float bounce)` | Rechnet einen Zeitschritt vollständig auf der GPU. | `depthTexture`: Tiefenkarte der Szene<br>`dt`: Zeitschritt<br>`gravity`: Beschleunigung (xyz)<br>`bounce`: Restgeschwindigkeit nach dem Abprall | – | – |
| `int vertexArray()` | Liefert: Vertex-Array mit dem aktuellen Zustand (Attribut 0 = Position) zum Zeichnen als Punkte. | – | Vertex-Array mit dem aktuellen Zustand (Attribut 0 = Position) zum Zeichnen als Punkte | – |
| `float[] readBack()` | Liest den Zustand zurück (nur für Werkzeuge und Tests). | – | 8 Floats je Partikel | – |
| `long uploadedBytes()` | Liefert: insgesamt von der CPU hochgeladene Vertex-Bytes. | – | insgesamt von der CPU hochgeladene Vertex-Bytes | – |
| `void close()` | – | – | – | – |

## `ColorBlindnessFilter`

```text
final class ColorBlindnessFilter
```

Color-vision deficiency simulation and visual accessibility filter generating premultiplied-alpha `ColorMatrix4f` transforms. Blends smoothly between `ColorMatrix4f#identity()` (at `intensity = 0.0f`) and the full mode-specific matrix (at `intensity = 1.0f`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorBlindnessFilter()` | Creates a `ColorBlindnessFilter` initialized to `AccessibilityMode#NONE` with `intensity = 1.0f`. | – | – |
| `ColorBlindnessFilter(ColorBlindnessFilter.AccessibilityMode mode, float intensity)` | Creates a `ColorBlindnessFilter` initialized with an explicit mode and intensity. | `mode`: accessibility filter mode (must not be `null`)<br>`intensity`: blend intensity in `[0.0f, 1.0f]` | `NullPointerException`: if `mode` is `null`<br>`IllegalArgumentException`: if `intensity` is outside `[0.0f, 1.0f]` or non-finite |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ColorBlindnessFilter.AccessibilityMode getMode()` | Returns the currently selected `AccessibilityMode`. | – | active accessibility mode | – |
| `void setMode(ColorBlindnessFilter.AccessibilityMode mode)` | Updates the active `AccessibilityMode`. | `mode`: accessibility mode (must not be `null`) | – | `NullPointerException`: if `mode` is `null` |
| `float getIntensity()` | Returns the current blend intensity in `[0.0f, 1.0f]`. | – | filter blend intensity | – |
| `void setIntensity(float intensity)` | Sets the filter blend intensity in `[0.0f, 1.0f]`. | `intensity`: blend factor (`0.0f` = identity, `1.0f` = full filter) | – | `IllegalArgumentException`: if `intensity` is outside `[0.0f, 1.0f]` or non-finite |
| `ColorMatrix4f buildMatrix()` | Builds the `ColorMatrix4f` corresponding to the current `getMode()` and `getIntensity()`. | – | blended 4x4 color transformation matrix | – |
| `void setCorrection(boolean correction)` | Schaltet bei den Dichromasien von Simulation auf Korrektur (Daltonisierung, `#1834`). | `correction`: `true`, damit `buildMatrix()` die Korrekturmatrix liefert | – | – |
| `static ColorMatrix4f daltonizationMatrix(ColorBlindnessFilter.AccessibilityMode mode, float intensity)` | Daltonisierungs-Matrix `I + E·(I − S)`: Der für den Dichromaten unsichtbare Farbanteil wird auf die sichtbaren Kanäle verschoben. Andere Modi liefern `forMode`. | `mode`: Modus<br>`intensity`: Mischfaktor in `[0, 1]` | Matrix für den Farb-Uniform des Ausgabe-Shaders | – |
| `static ColorMatrix4f forMode(ColorBlindnessFilter.AccessibilityMode mode, float intensity)` | Computes a `ColorMatrix4f` blended between `ColorMatrix4f#identity()` and the full matrix for `mode` using `intensity` in `[0.0f, 1.0f]`. | `mode`: accessibility filter mode (must not be `null`)<br>`intensity`: blend factor in `[0.0f, 1.0f]` | blended 4x4 color transformation matrix | `NullPointerException`: if `mode` is `null`<br>`IllegalArgumentException`: if `intensity` is outside `[0.0f, 1.0f]` or non-finite |

## `ColorBlindnessFilter.AccessibilityMode`

```text
static final enum ColorBlindnessFilter.AccessibilityMode
```

Supported color-vision and visual accessibility filter modes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | No color transformation (identity matrix). |
| `PROTANOPIA` | Red-weak/red-blind simulation (protanopia). |
| `DEUTERANOPIA` | Green-weak/green-blind simulation (deuteranopia). |
| `TRITANOPIA` | Blue-yellow color blindness simulation (tritanopia). |
| `HIGH_CONTRAST` | High-contrast boost for improved figure-ground separation. |
| `GRAYSCALE` | Rec. 709 luminance grayscale transform. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorBlindnessFilter.AccessibilityMode[] values()` | – | – | – | – |
| `static ColorBlindnessFilter.AccessibilityMode valueOf(String name)` | – | `name` | – | – |

## `ColorGlyphDecoder`

```text
final class ColorGlyphDecoder
```

Dekodiert Farbglyphen einer OpenType-Schrift (`#2651`) zu vormultiplizierten RGBA8-Bitmaps: • `COLR` v0 (Schichtliste) und `CPAL` (Paletten), • `COLR` v1 (Paint-Graph): `PaintColrLayers`, `PaintSolid`, `PaintLinearGradient`, `PaintGlyph`, `PaintColrGlyph`; weitere Paint-Formate (Radial-/Sweep-Verlauf, Transformationen, Composite) werden übersprungen und in `unsupportedPaintCount()` gezählt, • `CBLC`/`CBDT` (eingebettete PNG-Bitmaps, Index-Formate 1 und 3, Bildformate 17/18), • `sbix` (PNG-Strikes). PNG-Daten werden per STB dekodiert und beim Dekodieren vormultipliziert, damit bilineare Filterung am Rand keine dunklen Säume ("Alpha-Halos") erzeugt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorGlyphDecoder of(OpenTypeFontFile font)` | Öffnet die Farbtabellen einer Schrift. | `font`: geparste Schrift | Dekodierer (auch für Schriften ohne Farbtabellen; dann liefert `kind(int)` stets `null`) | – |
| `int unsupportedPaintCount()` | Liefert die Zahl der bisher übersprungenen, nicht unterstützten `COLRv1`-Paint-Knoten. | – | Anzahl | – |
| `ColorGlyphDecoder.Kind kind(int glyphId)` | Ermittelt, wie die Glyphe als Farbglyphe vorliegt (Priorität: COLRv1, COLRv0, CBDT, sbix). | `glyphId`: Glyph-ID | Quelle oder `null`, wenn die Glyphe keine Farbdaten besitzt | – |
| `ColorGlyphDecoder.ColorBitmap render(int glyphId, float pixelSize)` | Rendert eine Farbglyphe. | `glyphId`: Glyph-ID<br>`pixelSize`: Zielgröße (Em in Pixeln) | Bitmap oder `null`, wenn die Glyphe keine Farbdaten besitzt oder nicht dekodierbar ist | – |

## `ColorGlyphDecoder.ColorBitmap`

```text
static final record ColorGlyphDecoder.ColorBitmap
```

Gerenderte Farbglyphe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Bitmap-Breite in Pixeln |
| `height` | `int` | Bitmap-Höhe in Pixeln |
| `rgba` | `byte[]` | vormultiplizierte RGBA8-Pixel, zeilenweise von oben |
| `left` | `float` | linke Kante relativ zum Pen-Ursprung in Zielpixeln |
| `top` | `float` | obere Kante über der Grundlinie in Zielpixeln (nach oben positiv) |
| `drawWidth` | `float` | Breite auf dem Bildschirm in Zielpixeln |
| `drawHeight` | `float` | Höhe auf dem Bildschirm in Zielpixeln |
| `kind` | `ColorGlyphDecoder.Kind` | Quelle der Glyphe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorBitmap(int width, int height, byte[] rgba, float left, float top, float drawWidth, float drawHeight, ColorGlyphDecoder.Kind kind)` | – | `width`<br>`height`<br>`rgba`<br>`left`<br>`top`<br>`drawWidth`<br>`drawHeight`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] rgba()` | – | – | – | – |
| `float left()` | – | – | – | – |
| `float top()` | – | – | – | – |
| `float drawWidth()` | – | – | – | – |
| `float drawHeight()` | – | – | – | – |
| `ColorGlyphDecoder.Kind kind()` | – | – | – | – |

## `ColorGlyphDecoder.Kind`

```text
static final enum ColorGlyphDecoder.Kind
```

Art der Farbglyphen-Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COLR_V0` | `COLR` Version 0. |
| `COLR_V1` | `COLR` Version 1. |
| `CBDT` | `CBDT`/`CBLC`-PNG. |
| `SBIX` | `sbix`-PNG. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorGlyphDecoder.Kind[] values()` | – | – | – | – |
| `static ColorGlyphDecoder.Kind valueOf(String name)` | – | `name` | – | – |

## `ColorScopeOverlay`

```text
final class ColorScopeOverlay
```

Vektorskop- und Parade-Auswertung für Color-Grading (#1571), CPU-Referenz. Erzeugt aus einem Bild die RGB-Parade als Histogramm je Kanal (256 Stufen) und das Vektorskop als Dichte-Matrix über (Cb, Cr) nach ITU-R BT.601. Die Matrix kann später als Overlay im Studio gezeichnet werden. Das Zeichnen selbst ist noch nicht umgesetzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorScopeOverlay.Scopes analyze(int[] argb)` | Wertet ein Bild für Parade und Vektorskop aus. | `argb`: Pixel als ARGB | Histogramme und Vektorskop | – |

## `ColorScopeOverlay.Scopes`

```text
static final record ColorScopeOverlay.Scopes
```

Ergebnis einer Auswertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `parade` | `int[][]` | je Kanal (R, G, B) die Anzahl Pixel pro Wert 0 bis 255 |
| `vectorscope` | `int[][]` | Anzahl Pixel je Chroma-Zelle, indiziert als `[cb][cr]` mit Werten 0 bis 255 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scopes(int[][] parade, int[][] vectorscope)` | – | `parade`<br>`vectorscope` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int[][] parade()` | – | – | – | – |
| `int[][] vectorscope()` | – | – | – | – |

## `ColorTextBatch`

```text
final class ColorTextBatch implements AutoCloseable
```

Text-Batch, der Normaltext und Farb-Emoji im selben Draw-Call zeichnet (`#2651`). Alle Glyphen liegen in `RGBA8`-Seiten eines `GlyphAtlas`: Maskenglyphen (Outline-Text) als Abdeckung im Alpha-Kanal, Farbglyphen (`ColorGlyphDecoder`) als vormultiplizierte Pixel – das ist die „eigene Textur-Slice“ der Farbglyphen. Ein Fragment-Shader unterscheidet per Instanzflag zwischen Tönung (Maske) und Direktfarbe. Geblendet wird vormultipliziert (`ONE, ONE_MINUS_SRC_ALPHA`); weil die Atlas-Pixel vormultipliziert und die Glyphen mit transparentem Rand gepackt sind, entstehen auch bei bilinearer Filterung keine Alpha-Halos. Je Atlas-Seite wird genau ein instanzierter Draw-Call abgesetzt, ein Dialogfeld braucht also bei einer Seite nur einen. Benötigt einen aktuellen OpenGL-Kontext und einen `GlyphAtlas` im Format `GlyphAtlas.Format#RGBA8` mit `GlyphAtlasGlStorage`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INSTANCE_FLOATS` | `int` | `16` | Floats je Instanz: Rechteck, UV, Tönung, Parameter. |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec4 aRect; layout(location = 1) in vec4 aUv; layout(location = 2) in vec4 aTint; layout(location = 3) in vec4 aParam; uniform vec2 uViewport; out vec2 vUv; out vec4 vTint; out float vColor; void main() { vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)); vec2 p = aRect.xy + corner * aRect.zw; vUv = mix(aUv.xy, aUv.zw, corner); vTint = aTint; vColor = aParam.x; gl_Position = vec4(p.x / uViewport.x * 2.0 - 1.0, 1.0 - p.y / uViewport.y * 2.0, 0.0, 1.0); } "` | Vertex-Shader (Instanz-Quads aus `gl_VertexID`). |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 vUv; in vec4 vTint; in float vColor; uniform sampler2D uAtlas; out vec4 fragColor; void main() { vec4 t = texture(uAtlas, vUv); if (vColor > 0.5) { fragColor = t * vTint.a; } else { fragColor = vec4(vTint.rgb * t.a * vTint.a, t.a * vTint.a); } } "` | Fragment-Shader: Maske wird getönt, Farbglyphen werden direkt (vormultipliziert) ausgegeben. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorTextBatch(GlyphAtlas atlas, int maxGlyphs)` | Erzeugt den Batch samt GL-Objekten. | `atlas`: RGBA8-Atlas (GL-Seiten)<br>`maxGlyphs`: maximale Glyphenzahl je `flush(int, int)`; der Instanzpuffer wird einmalig in dieser Größe angelegt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin()` | Verwirft alle vorgemerkten Glyphen (Beginn eines Frames/Textfelds). | – | – | – |
| `void addMask(GlyphAtlas.GlyphRegion region, float x, float y, float width, float height, float[] rgba)` | Merkt eine Maskenglyphe (Abdeckung im Alpha-Kanal) mit Tönung vor. | `region`: Atlas-Region<br>`x`: linke Kante in Pixeln (von links)<br>`y`: obere Kante in Pixeln (von oben)<br>`width`: Zielbreite in Pixeln<br>`height`: Zielhöhe in Pixeln<br>`rgba`: Tönung (nicht vormultipliziert) | – | – |
| `void addColor(GlyphAtlas.GlyphRegion region, float x, float y, float width, float height, float opacity)` | Merkt eine Farbglyphe (vormultiplizierte Pixel) vor. | `region`: Atlas-Region<br>`x`: linke Kante in Pixeln<br>`y`: obere Kante in Pixeln<br>`width`: Zielbreite in Pixeln<br>`height`: Zielhöhe in Pixeln<br>`opacity`: Gesamtdeckkraft 0..1 | – | – |
| `void addLayout(FontCascadeResolver.Layout layout, FontCascadeResolver resolver, float originX, float baselineY, float pixelSize, float[] rgba)` | Setzt ein Layout aus `FontCascadeResolver` in den Batch: Outline-Glyphen als Maske, Farbglyphen (COLR/CBDT/sbix) als Farbbitmap. Fehlende Glyphen werden gerastert und im Atlas abgelegt. | `layout`: Layout (Grundlinie `y = 0`)<br>`resolver`: Kaskade, aus der das Layout stammt<br>`originX`: x der Zeilen-Startposition in Pixeln<br>`baselineY`: y der Grundlinie in Pixeln (von oben)<br>`pixelSize`: Schriftgröße, mit der das Layout erzeugt wurde<br>`rgba`: Tönung für Maskenglyphen (nicht vormultipliziert) | – | – |
| `int flush(int viewportW, int viewportH)` | Zeichnet alle vorgemerkten Glyphen: ein instanzierter Draw-Call je benutzter Atlas-Seite. | `viewportW`: Breite des Renderziels in Pixeln<br>`viewportH`: Höhe des Renderziels in Pixeln | Zahl der abgesetzten Draw-Calls | – |
| `int pendingGlyphs()` | Liefert die Zahl der seit `begin()` vorgemerkten Glyphen. | – | vorgemerkte Glyphen | – |
| `int lastDrawCalls()` | Liefert die Draw-Calls des letzten `flush(int, int)`. | – | Draw-Calls | – |
| `int bufferAllocations()` | Liefert die Zahl der Instanzpuffer-Allokationen seit Erzeugung (bleibt 1: keine Reallokation je Frame). | – | Allokationen | – |
| `void close()` | – | – | – | – |

## `ComboInputBuffer`

```text
final class ComboInputBuffer
```

Priorisierter, zeitgestempelter Eingabepuffer für Combo-Moves und Dash-Canceling (`#1088`). Gepufferte Eingaben bleiben `bufferWindow` Sekunden gültig. Pro Tick feuert höchstens die Aktion mit der höchsten Priorität (bei Gleichstand die ältere), deren Bedingungen erfüllt sind. Während eines laufenden Moves feuert eine Aktion nur, wenn der Move gerade ein passendes Cancel-Fenster offen hat; dabei werden die restlichen Recovery-Frames abgebrochen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ComboInputBuffer(double bufferWindow)` | Erzeugt einen Puffer. | `bufferWindow`: Gültigkeitsdauer einer Eingabe in s (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void press(String action, int priority, double time, boolean needsGround)` | Puffert eine Eingabe. | `action`: Aktionsname<br>`priority`: Priorität (größer gewinnt)<br>`time`: Zeitstempel in s<br>`needsGround`: `true`, wenn die Aktion nur am Boden ausgeführt werden darf | – | – |
| `void startMove(String name, double time, double duration, List<ComboInputBuffer.CancelWindow> cancels)` | Startet einen Move mit Recovery-Dauer und Cancel-Fenstern. | `name`: Name des Moves<br>`time`: Startzeit in s<br>`duration`: Gesamtdauer inklusive Recovery in s<br>`cancels`: Cancel-Fenster | – | – |
| `Optional<String> activeMove()` | Laufender Move. | – | Name oder leer | – |
| `int size()` | Anzahl noch gepufferter Eingaben. | – | Anzahl | – |
| `Optional<String> tick(double now, boolean grounded)` | Verarbeitet einen Tick. | `now`: aktuelle Zeit in s<br>`grounded`: steht der Charakter in diesem Tick am Boden | die in diesem Tick ausgelöste Aktion | – |

## `ComboInputBuffer.CancelWindow`

```text
static final record ComboInputBuffer.CancelWindow
```

Cancel-Fenster eines Moves.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `double` | Beginn in Sekunden seit Move-Start (inklusiv) |
| `to` | `double` | Ende in Sekunden seit Move-Start (inklusiv) |
| `actions` | `Set<String>` | Aktionen, die den Move in diesem Fenster abbrechen dürfen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CancelWindow(double from, double to, Set<String> actions)` | Kopiert die Aktionsmenge. | `from`<br>`to`<br>`actions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double from()` | – | – | – | – |
| `double to()` | – | – | – | – |
| `Set<String> actions()` | – | – | – | – |

## `CompositionGuides`

```text
final class CompositionGuides
```

Kompositionsraster für Screenshots: Drittelregel und Seitenverhältnis-Maske (`#1397`). Die Funktion arbeitet nicht-destruktiv: sie liefert immer eine Kopie des Quellpuffers und verändert das Original nicht. Goldene Spirale und Pixelraster sind bewusst nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] overlay(byte[] rgba, int width, int height, CompositionGuides.Options options)` | Liefert eine Kopie des Puffers mit eingeblendeten Rastern. | `rgba`: top-down RGBA8-Bytes, Länge `width * height * 4`<br>`width`: Bildbreite in Pixeln<br>`height`: Bildhöhe in Pixeln<br>`options`: auszugebende Raster | neue Byte-Kopie mit Rastern | `IllegalArgumentException`: wenn die Puffergröße nicht passt |

## `CompositionGuides.Options`

```text
static final record CompositionGuides.Options
```

Auswahl der einzublendenden Raster.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `thirds` | `boolean` | `true` für die Drittelregel |
| `aspectRatio` | `float` | Seitenverhältnis (Breite/Höhe) der Maske, `0` für keine Maske |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `CompositionGuides.Options` | – | Keine Raster. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(boolean thirds, float aspectRatio)` | Prüft die Argumente. | `thirds`<br>`aspectRatio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean thirds()` | – | – | – | – |
| `float aspectRatio()` | – | – | – | – |

## `CompressedClip`

```text
final class CompressedClip implements PoseSource
```

Mit `CompressedClipCodec` komprimierter Animations-Clip mit Random-Access-Abtastung (`#4824`). Jede Spur (`bone · 10 + kanal`) ist entweder konstant (ein Float), animiert (Clip-Bereich `min/extent` als Float, je Segment ein 16-Bit-quantisierter Teilbereich, eine Bitbreite `0..16` oder `32` für rohe Floats sowie die bitgepackten Werte) oder – für `QW` – aus `x y z` rekonstruiert (`w = √(1 − x² − y² − z²)`, Hemisphäre `w ≥ 0`). Segmente umfassen `segmentFrames()` Frames und beginnen im Bitstrom an Byte-Grenzen; ein Frame wird über `frame / segmentFrames` ohne Dekodieren anderer Segmente gelesen. Die Abtastung ist allokationsfrei und thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int boneCount()` | – | – | – | – |
| `int frameCount()` | Liefert die Frame-Anzahl. | – | Frames | – |
| `float frameRate()` | Liefert die Abtastrate. | – | Hz | – |
| `int segmentFrames()` | Liefert die Segmentlänge. | – | Frames je Segment | – |
| `int segmentCount()` | Liefert die Segmentanzahl. | – | Segmente | – |
| `int constantTrackCount()` | Liefert die Anzahl entfernter (konstanter) Spuren. | – | konstante Spuren | – |
| `int animatedTrackCount()` | Liefert die Anzahl quantisierter Spuren. | – | animierte Spuren | – |
| `double averageBitsPerValue()` | Liefert die mittlere Bitbreite der animierten Spuren über alle Segmente. | – | Bits je Wert | – |
| `float duration()` | – | – | – | – |
| `int byteSize()` | Liefert die serialisierte Größe in Bytes. | – | Länge von `toBytes()` | – |
| `float value(int frame, int bone, int channel)` | Dekodiert einen einzelnen Wert per Random Access. | `frame`: Frame<br>`bone`: Bone<br>`channel`: Kanal `0..9` | Wert (für `QW` rekonstruiert) | – |
| `void sample(float time, PoseBuffer out, int pose)` | – | `time`<br>`out`<br>`pose` | – | – |
| `byte[] toBytes()` | Serialisiert den Clip (Big Endian, Magic `KCCL`). | – | Bytes | – |
| `static CompressedClip fromBytes(byte[] bytes)` | Liest einen mit `toBytes()` serialisierten Clip. | `bytes`: Bytes | Clip | `IllegalArgumentException`: bei ungültigen Daten |

## `CompressedClipCodec`

```text
final class CompressedClipCodec
```

Komprimiert Animations-Clips mit fehlergesteuerter Varianz-Quantisierung (`#4824`). Ablauf: Quaternionen werden in die Hemisphäre `w ≥ 0` gebracht (`QW` wird beim Dekodieren rekonstruiert). Für jeden Bone bestimmt der Codec den Hebelarm zum entferntesten Endeffektor seines Teilbaums (mindestens `Settings#minLeverArm()`); daraus folgt je Kanal eine Toleranz im Objektraum (Translation: `tol/√3`, Rotation: `tol/(4·Hebel)`, Skalierung: `tol/(√3·Hebel)`). Spuren, deren Wertebereich innerhalb der Toleranz liegt, werden als Konstante gespeichert (entfernt). Animierte Spuren werden in Segmente zu `Settings#segmentFrames()` Frames geteilt; je Segment wird der Teilbereich konservativ auf 16 Bit relativ zum Clip-Bereich quantisiert und die kleinste Bitbreite `0..16` gewählt, deren halber Quantisierungsschritt die Toleranz einhält (sonst rohe 32-Bit-Floats). Anschließend misst der Codec den tatsächlichen maximalen Positionsfehler aller Endeffektoren über alle Frames und verschärft die Toleranzen schrittweise, bis `Settings#maxEndEffectorError()` eingehalten ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompressedClip compress(ClipAsset clip, SkeletonAsset skeleton, CompressedClipCodec.Settings settings)` | Komprimiert einen Clip. | `clip`: Rohclip<br>`skeleton`: Skelett des Clips<br>`settings`: Einstellungen | komprimierter Clip, dessen Endeffektor-Fehler die Schwelle einhält | `IllegalArgumentException`: wenn Clip und Skelett nicht zusammenpassen |
| `static double maxEndEffectorError(SkeletonAsset skeleton, ClipAsset reference, PoseSource candidate)` | Misst den maximalen Modellraum-Positionsfehler aller Endeffektoren (Blatt-Bones) über alle Frames. | `skeleton`: Skelett<br>`reference`: Rohclip<br>`candidate`: zu prüfende Quelle (abgetastet an den Frame-Zeitpunkten) | maximaler euklidischer Fehler | – |
| `static double maxPositionError(SkeletonAsset skeleton, ClipAsset reference, PoseSource candidate, boolean leavesOnly)` | Misst den maximalen Modellraum-Positionsfehler über alle Bones und Frames. | `skeleton`: Skelett<br>`reference`: Rohclip<br>`candidate`: zu prüfende Quelle<br>`leavesOnly`: nur Endeffektoren berücksichtigen | maximaler euklidischer Fehler | – |

## `CompressedClipCodec.Settings`

```text
static final record CompressedClipCodec.Settings
```

Codec-Einstellungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxEndEffectorError` | `float` | maximaler Positionsfehler an Endeffektoren im Objektraum (Clip-Einheiten, z. B. m) |
| `segmentFrames` | `int` | Frames je Segment (1..65535) |
| `minLeverArm` | `float` | minimaler Hebelarm je Bone (schützt Blatt-Bones vor beliebig grober Rotation) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(float maxEndEffectorError, int segmentFrames, float minLeverArm)` | Prüft die Einstellungen. | `maxEndEffectorError`: maximaler Fehler<br>`segmentFrames`: Frames je Segment<br>`minLeverArm`: minimaler Hebelarm | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompressedClipCodec.Settings defaults()` | Standard für Meter-Einheiten: 0,45 mm, 32 Frames je Segment, Hebel mindestens 10 cm. | – | Einstellungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float maxEndEffectorError()` | – | – | – | – |
| `int segmentFrames()` | – | – | – | – |
| `float minLeverArm()` | – | – | – | – |

## `CompressedTextureLoader`

```text
final class CompressedTextureLoader
```

KTX2-Container und BC7/BPTC-Blockkompression in reinem Java (`#1429`, Teilumsetzung). Umfang: ein BC7-Encoder (Modus 6: ein Subset, 7-Bit-RGBA-Endpunkte mit P-Bit, 4-Bit-Indizes; Endpunkte per Hauptachse und anschließender Kleinste-Quadrate-Verfeinerung), der passende Modus-6-Decoder, ein KTX2-Schreiber (Mip-Kette, beliebiges `VkFormat`) und -Leser (erstes Level) ohne Supercompression sowie die Metriken `psnr(byte[], byte[])` und `bc7Bytes(int, int)`. Nicht enthalten: Basis-Universal-Transcodierung (ETC1S/UASTC), ASTC (siehe `AstcEncoder`), ETC2, Zstd-Supercompression sowie die Decodierung fremder BC7-Modi 0–5 und 7. Alle Methoden sind zustandslos und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VK_FORMAT_BC7_UNORM_BLOCK` | `int` | `145` | `VK_FORMAT_BC7_UNORM_BLOCK`. |
| `GL_COMPRESSED_RGBA_BPTC_UNORM` | `int` | `36492` | `GL_COMPRESSED_RGBA_BPTC_UNORM_ARB`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long bc7Bytes(int width, int height)` | Liefert die Größe einer BC7-Textur ohne Mip-Kette. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | Bytes (`ceil(w/4) * ceil(h/4) * 16`) | – |
| `static byte[] encodeBc7(int width, int height, byte[] rgba)` | Komprimiert RGBA8 zu BC7 (Modus 6). | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: `width * height * 4` Bytes (R, G, B, A, Zeile 0 oben) | BC7-Blöcke, zeilenweise (Randblöcke werden durch Randpixel-Wiederholung aufgefüllt) | `IllegalArgumentException`: bei unpassender Puffergröße |
| `static byte[] decodeBc7(int width, int height, byte[] blocks)` | Decodiert BC7-Blöcke im Modus 6 zu RGBA8. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`blocks`: BC7-Daten | `width * height * 4` Bytes | `IllegalArgumentException`: bei zu wenigen Daten oder einem anderen BC7-Modus als 6 |
| `static double psnr(byte[] reference, byte[] test)` | Berechnet das PSNR über alle Kanäle zweier gleich großer 8-Bit-Puffer. | `reference`: Referenzdaten<br>`test`: Vergleichsdaten | PSNR in dB (`Double#POSITIVE_INFINITY` bei Gleichheit) | `IllegalArgumentException`: bei unterschiedlicher Länge |
| `static byte[] writeKtx2(int width, int height, byte[] blocks)` | Schreibt eine KTX2-Datei mit einem BC7-Mip-Level (ohne Supercompression, ohne DFD/KVD). | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`blocks`: BC7-Daten | KTX2-Bytes | – |
| `static byte[] writeKtx2(int vkFormat, int width, int height, List<byte[]> levels)` | Schreibt eine KTX2-Datei mit Mip-Kette (ohne Supercompression, ohne DFD/KVD); wie in KTX2 üblich liegt die kleinste Stufe zuerst in der Datei. | `vkFormat`: Vulkan-Format der Nutzdaten<br>`width`: Breite der Stufe 0<br>`height`: Höhe der Stufe 0<br>`levels`: Nutzdaten je Stufe, Stufe 0 zuerst | KTX2-Bytes | – |
| `static CompressedTextureLoader.Ktx2Image readKtx2(byte[] data)` | Liest eine KTX2-Datei mit unkomprimierten (supercompression = 0) Nutzdaten. | `data`: KTX2-Bytes | erstes Mip-Level | `IllegalArgumentException`: bei ungültigem Container oder Supercompression |

## `CompressedTextureLoader.Ktx2Image`

```text
static final record CompressedTextureLoader.Ktx2Image
```

Ergebnis des Lesens einer KTX2-Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vkFormat` | `int` | Vulkan-Format der Nutzdaten |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `levelData` | `byte[]` | Nutzdaten des ersten Mip-Levels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ktx2Image(int vkFormat, int width, int height, byte[] levelData)` | – | `vkFormat`<br>`width`<br>`height`<br>`levelData` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int vkFormat()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] levelData()` | – | – | – | – |

## `ComputeSkinningPass`

```text
final class ComputeSkinningPass implements AutoCloseable
```

GPU-Skinning in einen gemeinsamen Ausgabe-Buffer (`#4833`), den nachfolgende Pässe (Raster, Schatten) als Vertex-Buffer lesen. Alle Charaktere teilen sich ein Mesh und haben je eine eigene Bone-Palette. Ab OpenGL 4.3 läuft ein Compute-Shader (`Backend#COMPUTE`). Darunter (z. B. macOS, 4.1) dient ein Vertex-Shader mit Transform Feedback als Ersatz (`Backend#TRANSFORM_FEEDBACK`). Der Compute-Pfad ist mangels Hardware nicht getestet. Ohne GPU liefert `skinCpu` dieselben Werte. Eingabe je Vertex: `{@value #INPUT_FLOATS}` Floats (Position 3, Normale 3, Bone-Indizes 4, Gewichte 4). Ausgabe je Vertex: `{@value #OUTPUT_FLOATS}` Floats (Position 3, Normale 3, nicht normalisiert); Vertex `v` des Charakters `c` liegt an Index `c · vertexCount + v`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INPUT_FLOATS` | `int` | `14` | Floats je Eingabe-Vertex. |
| `OUTPUT_FLOATS` | `int` | `6` | Floats je Ausgabe-Vertex. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ComputeSkinningPass(float[] mesh, int boneCount, int characterCount)` | Legt die GPU-Ressourcen an (aktueller GL-Kontext erforderlich). | `mesh`: gemeinsames Mesh (`{@value #INPUT_FLOATS}` Floats je Vertex)<br>`boneCount`: Bones je Palette<br>`characterCount`: Anzahl Charaktere | `IllegalArgumentException`: bei inkonsistenten Größen<br>`IllegalStateException`: bei Shader-Fehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void uploadPalettes(float[] palettes)` | Lädt die Skinning-Matrizen aller Charaktere. | `palettes`: `characterCount · boneCount · 16` Floats, spaltenweise | – | `IllegalArgumentException`: bei falscher Länge |
| `void execute()` | Skinnt alle Charaktere in den Ausgabe-Buffer. | – | – | – |
| `ComputeSkinningPass.Backend backend()` | Liefert den verwendeten Pfad. | – | Backend | – |
| `int outputBuffer()` | Liefert den Ausgabe-Buffer (Stride `OUTPUT_FLOATS · 4` Bytes) für nachfolgende Pässe. | – | GL-Buffer-Name | – |
| `static void skinCpu(float[] mesh, float[] palette, int paletteOffset, float[] out, int outOffset)` | CPU-Referenz und Headless-Ersatz: skinnt ein Mesh mit einer Palette. | `mesh`: Mesh (`{@value #INPUT_FLOATS}` Floats je Vertex)<br>`palette`: Skinning-Matrizen<br>`paletteOffset`: Startindex der Palette dieses Charakters<br>`out`: Ziel (`{@value #OUTPUT_FLOATS}` Floats je Vertex)<br>`outOffset`: Startindex im Ziel | – | – |
| `void close()` | – | – | – | – |

## `ComputeSkinningPass.Backend`

```text
static final enum ComputeSkinningPass.Backend
```

Verwendeter GPU-Pfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMPUTE` | Compute-Shader (OpenGL 4.3). |
| `TRANSFORM_FEEDBACK` | Vertex-Shader mit Transform Feedback (OpenGL 3.3). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ComputeSkinningPass.Backend[] values()` | – | – | – | – |
| `static ComputeSkinningPass.Backend valueOf(String name)` | – | `name` | – | – |

## `ConflictBasedSearch`

```text
final class ConflictBasedSearch
```

Conflict-Based Search (CBS) für kollisionsfreie Multi-Agent-Pfade auf einem Zellengitter (Ziel `#1216`). Die Niedrigebenen-Suche ist eine zeitexpandierte Breitensuche über `(Zelle, Tick)` mit Vertex- und Kanten-Constraints. Ein Agent bleibt nach Ankunft am Ziel stehen; ein Ziel ist nur gültig, wenn danach keine Constraint mehr auf dieses Ziel wirkt. Die Hochebene verzweigt am ersten Konflikt (gleiche Zelle oder Tausch über eine Kante) und minimiert die Summe der Ankunftszeiten. Dadurch ist die Lösung optimal unter diesem Modell.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<int[][]> solve(int width, int height, boolean[] walkable, int[] starts, int[] goals, int maxNodes)` | Sucht optimale konfliktfreie Pfade für alle Agenten. | `width`: Gitterbreite in Zellen<br>`height`: Gitterhöhe in Zellen<br>`walkable`: Begehbarkeit je Zelle, Index `y * width + x`<br>`starts`: Startzellen der Agenten<br>`goals`: Zielzellen der Agenten<br>`maxNodes`: Obergrenze für expandierte Hochebenen-Knoten | Pfade je Agent als Zellindizes pro Tick, ab Ankunft mit dem Ziel aufgefüllt; leer bei Abbruch | `IllegalArgumentException`: bei inkonsistenten Eingaben |
| `static int sumOfCosts(int[][] paths, int[] goals)` | Berechnet die Summe der Ankunftszeiten aller Agenten. | `paths`: Pfade je Agent<br>`goals`: Zielzellen | Summe der ersten Ticks, an denen ein Agent sein Ziel erreicht | – |
| `static int jointOptimalSumOfCosts(int width, int height, boolean[] walkable, int[] starts, int[] goals)` | Berechnet die optimale Summe der Ankunftszeiten per Dijkstra über gemeinsame Zustände (Referenz für Tests). Ein Agent am Ziel bleibt dort stehen. Konflikte sind gleiche Zelle und Kantentausch. Die Kosten je Schritt zählen die Agenten, die vor dem Schritt noch nicht am Ziel sind. | `width`: Gitterbreite<br>`height`: Gitterhöhe<br>`walkable`: Begehbarkeit<br>`starts`: Startzellen (zwei Agenten)<br>`goals`: Zielzellen (zwei Agenten) | minimale Summe der Ankunftszeiten, oder `-1` wenn unlösbar | – |
| `static boolean isConflictFree(int[][] paths)` | Prüft, ob zwei Pfade keinen Konflikt haben (Vertex- oder Kantentausch). | `paths`: aufgefüllte Pfade | `true`, wenn kein Konflikt existiert | – |

## `ConstrainedDelaunay2D`

```text
final class ConstrainedDelaunay2D
```

Constrained-Delaunay-Triangulierung begehbarer Polygone mit Löchern (`#1045`). Vorgehen: Löcher werden über sichtbare Brücken mit dem Außenpolygon verbunden, der entstehende Ring wird per Ear-Clipping trianguliert, anschließend werden alle nicht erzwungenen Kanten per Lawson-Flip lokal Delaunay- konform gemacht. Die Polygon- und Lochkanten bleiben als Constraints unverändert Dreieckskanten. Das Ergebnis enthält ausschließlich Dreiecke innerhalb der begehbaren Fläche; Eckpunkte sind ausschließlich die Eingabepunkte. Voraussetzungen: einfache Polygone ohne Überschneidung und ohne drei aufeinanderfolgende kollineare Punkte; Löcher liegen vollständig im Außenpolygon und berühren weder es noch einander.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConstrainedDelaunay2D.Triangulation triangulate(double[] outer, List<double[]> holes)` | Trianguliert eine begehbare Fläche. | `outer`: Außenpolygon als `x0, y0, x1, y1, ...` (beliebige Orientierung)<br>`holes`: Löcher im gleichen Format (beliebige Orientierung) | Triangulierung | `IllegalArgumentException`: bei weniger als drei Punkten je Polygon<br>`IllegalStateException`: bei degenerierter Eingabe, die sich nicht triangulieren lässt |

## `ConstrainedDelaunay2D.Triangulation`

```text
static final record ConstrainedDelaunay2D.Triangulation
```

Ergebnis der Triangulierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `double[]` | Punkte als `x0, y0, x1, y1, ...` (zuerst Außenpolygon, dann die Löcher der Reihe nach) |
| `triangles` | `int[]` | Dreiecke als Indextripel gegen den Uhrzeigersinn (mathematisch positiv) |
| `constrained` | `Set<Long>` | Constraint-Kanten als Schlüssel `min * vertexCount + max` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Triangulation(double[] vertices, int[] triangles, Set<Long> constrained)` | – | `vertices`<br>`triangles`<br>`constrained` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Anzahl der Punkte. | – | Punktanzahl | – |
| `int triangleCount()` | Anzahl der Dreiecke. | – | Dreiecksanzahl | – |
| `boolean isConstrained(int a, int b)` | Prüft, ob eine Kante erzwungen (Polygon- oder Lochkante) ist. | `a`: erster Punktindex<br>`b`: zweiter Punktindex | `true` bei Constraint-Kante | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] vertices()` | – | – | – | – |
| `int[] triangles()` | – | – | – | – |
| `Set<Long> constrained()` | – | – | – | – |

## `ContactShadowPass`

```text
final class ContactShadowPass
```

Screen-Space Contact Shadows per Micro-Raymarch (`#1651`) für 2.5D-Figuren und Requisiten. Je Pixel verfolgt der Pass `{@value #STEPS}` kurze Schritte im linearen Tiefenpuffer in Richtung des Hauptlichts. Ein Schritt zählt als verdeckt, wenn der Puffer an der Schrittposition nähere Geometrie enthält als der Strahl (Differenz größer als `bias` und kleiner als `thickness`, damit weit entfernte Vordergründe nicht den Hintergrund verdunkeln). Die Sichtbarkeit ist `1 − strength · Treffer / 8`. Weil die Strahlen nur wenige Zentimeter lang sind, werden Details unterhalb der Texelgröße einer Shadow-Map am Bodenkontakt sichtbar verdunkelt. Konvention: Der Puffer ist ein `float`-Array mit linearer, positiver Betrachtertiefe (je Zeile von links nach rechts). Die Lichtrichtung `(dirX, dirY, dirDepth)` ist ein Einheitsvektor in Weltmaßstab: `dirX` und `dirY` zeigen entlang wachsender Spalten- bzw. Zeilenindizes, `dirDepth` ist die Tiefenänderung (negativ = zur Kamera hin). Weltlängen werden mit `pixelsPerUnit` in Pixel umgerechnet (orthografische beziehungsweise Nahbereichs-Näherung, passend für 2.5D-Szenen).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STEPS` | `int` | `8` | Anzahl der Raymarch-Schritte je Pixel. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uDepth; uniform vec3 uDir; uniform float uRayLength; uniform float uPixelsPerUnit; uniform float uBias; uniform float uThickness; uniform float uStrength; out vec4 fragColor; void main() { ivec2 size = textureSize(uDepth, 0); ivec2 p0 = ivec2(gl_FragCoord.xy); float d0 = texelFetch(uDepth, p0, 0).r; float hits = 0.0; for (int i = 1; i <= 8; i++) { float t = uRayLength * float(i) / 8.0; ivec2 p = p0 + ivec2(floor(uDir.xy * (t * uPixelsPerUnit) + 0.5)); if (p.x < 0 \|\| p.y < 0 \|\| p.x >= size.x \|\| p.y >= size.y) { break; } float diff = (d0 + uDir.z * t) - texelFetch(uDepth, p, 0).r; if (diff > uBias && diff < uThickness) { hits += 1.0; } } fragColor = vec4(1.0 - uStrength * hits / 8.0, 0.0, 0.0, 1.0); } "` | GLSL-Fragment-Shader (330 core): liest `uDepth` (linear, `R32F`) per `texelFetch` und schreibt die Sichtbarkeit nach `.r`. Entspricht `visibility` bis auf die Float-Genauigkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContactShadowPass(double rayLength, double pixelsPerUnit, double bias, double thickness, double strength)` | Erzeugt den Pass. | `rayLength`: Gesamtlänge des Strahls in Welteinheiten (Meter)<br>`pixelsPerUnit`: Pixel je Welteinheit<br>`bias`: Mindesttiefendifferenz gegen Selbstverschattung<br>`thickness`: maximale Tiefendifferenz, bis zu der ein Treffer zählt<br>`strength`: Stärke `0..1` der Verdunklung | `IllegalArgumentException`: bei nicht positiven Längen, `thickness ≤ bias` oder Stärke außerhalb von `0..1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double visibility(float[] depth, int width, int height, int x, int y, double dirX, double dirY, double dirDepth)` | Berechnet die Sichtbarkeit eines Pixels. | `depth`: lineare Tiefe, `width · height` Werte<br>`width`: Breite<br>`height`: Höhe<br>`x`: Spalte<br>`y`: Zeile<br>`dirX`: Lichtrichtung entlang der Spalten<br>`dirY`: Lichtrichtung entlang der Zeilen<br>`dirDepth`: Tiefenanteil der Lichtrichtung | Sichtbarkeit `1 − strength..1` (`1` = unverdeckt) | – |
| `float[] render(float[] depth, int width, int height, double dirX, double dirY, double dirDepth)` | Berechnet die Sichtbarkeit für den gesamten Puffer. | `depth`: lineare Tiefe<br>`width`: Breite<br>`height`: Höhe<br>`dirX`: Lichtrichtung entlang der Spalten<br>`dirY`: Lichtrichtung entlang der Zeilen<br>`dirDepth`: Tiefenanteil der Lichtrichtung | Sichtbarkeit je Pixel | – |
| `double rayLength()` | Liefert die Strahllänge. | – | Länge in Welteinheiten | – |
| `double pixelsPerUnit()` | Liefert die Pixeldichte. | – | Pixel je Welteinheit | – |
| `double bias()` | Liefert den Bias. | – | Mindesttiefendifferenz | – |
| `double thickness()` | Liefert die maximale Trefferdicke. | – | Tiefendifferenz | – |
| `double strength()` | Liefert die Stärke. | – | Stärke `0..1` | – |

## `CrtFilterPass`

```text
final class CrtFilterPass
```

CRT-Phosphor- und Scanline-Display-Pipeline (`#1439`): simuliert Aperture-Grille und Shadow-Mask, Strahl-Konvergenz, Halation und eine subtile Glaswölbung auflösungsunabhängig. Moiré-Freiheit durch analytische Integration. Maske und Scanlines sind Kosinusfunktionen der Bildschirmposition. Statt sie am Pixelmittelpunkt abzutasten, wird ihr Mittelwert über die Pixelfläche (`Boxfilter`) exakt berechnet: Der Mittelwert von `cos(2π(a·x + c))` über ein Intervall der Breite `w` ist `sinc(a·w) · cos(2π(a·xc + c))` mit der Intervallmitte `xc`. Die abgetastete Maske enthält damit nur die Grundfrequenz der Maske (und bei der Shadow-Mask deren Summen-/Differenzfrequenz) und keine Oberwellen, die an der Pixelgrenze auf niedrige Frequenzen falten würden (Interferenzstreifen). Das gilt für beliebige, auch nicht ganzzahlige Verhältnisse von Maskenabstand zu Pixelraster. Alle Größen sind relativ angegeben: der Triadenabstand ist `Ausgabebreite / triadsAcross`, der Scanline-Abstand eine Quellzeile. Je Pixel: Glaswölbung (Rückwärts-Verzerrung der Quellkoordinate) → Konvergenz (R/B horizontal um `±convergence` Quellpixel versetzt) → Halation (16 Abtastungen auf zwei Ringen, additiv) → Scanline- und Maskenmodulation (mittelwert-erhaltend, `1 + s·cos(…)`). Es wird nicht geklemmt; ein `RGBA8`-Ziel klemmt selbst. Der GLSL-Shader (`FRAGMENT_SHADER_GLSL`) und die CPU-Referenz (`apply`) rechnen identisch.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader: Vollbilddreieck ohne Vertexdaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform vec2 uSrcSize; uniform vec2 uOutSize; uniform int uMask; uniform float uMaskStrength; uniform float uTriadsAcross; uniform float uScan; uniform float uConvergence; uniform float uHalation; uniform float uHalationRadius; uniform float uCurvature; out vec4 fragColor; const float TAU = 6.28318530718; const vec2 DIRS[8] = vec2[8](vec2(1.0, 0.0), vec2(0.70710678, 0.70710678), vec2(0.0, 1.0), vec2(-0.70710678, 0.70710678), vec2(-1.0, 0.0), vec2(-0.70710678, -0.70710678), vec2(0.0, -1.0), vec2(0.70710678, -0.70710678)); float sinc(float z) { return abs(z) < 1.0e-6 ? 1.0 : sin(3.14159265359 * z) / (3.14159265359 * z); } float wave(float x, float period, float offset) { return cos(TAU * fract(x / period - offset)); } void main() { vec2 outPx = gl_FragCoord.xy; vec2 c = outPx / uOutSize * 2.0 - 1.0; vec2 d = c * c; c = c * vec2(1.0 + uCurvature * d.y, 1.0 + uCurvature * d.x); vec2 suv = c * 0.5 + 0.5; float inside = (suv.x >= 0.0 && suv.x <= 1.0 && suv.y >= 0.0 && suv.y <= 1.0) ? 1.0 : 0.0; vec2 texel = 1.0 / uSrcSize; vec3 col = vec3(texture(uSource, suv + vec2(uConvergence * texel.x, 0.0)).r, texture(uSource, suv).g, texture(uSource, suv - vec2(uConvergence * texel.x, 0.0)).b); if (uHalation > 0.0) { vec3 halo = vec3(0.0); for (int k = 0; k < 8; k++) { vec2 o = DIRS[k] * texel * uHalationRadius; halo += texture(uSource, suv + o).rgb + 0.5 * texture(uSource, suv + 2.0 * o).rgb; } col += uHalation * halo / 12.0; } float lineH = uOutSize.y / uSrcSize.y; float scan = 1.0 + uScan * sinc(1.0 / lineH) * wave(outPx.y, lineH, 0.5); vec3 mask = vec3(1.0); float pitch = uOutSize.x / uTriadsAcross; if (uMask == 1) { float att = sinc(1.0 / pitch); mask = vec3(1.0 + uMaskStrength * att * wave(outPx.x, pitch, 0.0), 1.0 + uMaskStrength * att * wave(outPx.x, pitch, 1.0 / 3.0), 1.0 + uMaskStrength * att * wave(outPx.x, pitch, 2.0 / 3.0)); } else if (uMask == 2) { float att = sinc(1.0 / pitch) * sinc(1.0 / pitch) * wave(outPx.y, pitch, 0.0); mask = vec3(1.0 + uMaskStrength * att * wave(outPx.x, pitch, 0.0), 1.0 + uMaskStrength * att * wave(outPx.x, pitch, 1.0 / 3.0), 1.0 + uMaskStrength * att * wave(outPx.x, pitch, 2.0 / 3.0)); } fragColor = vec4(col * scan * mask * inside, 1.0); } "` | Fragment-Shader der CRT-Pipeline (Quelle mit `GL_LINEAR` und `CLAMP_TO_EDGE`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double triadPitch(int outWidth, CrtFilterPass.Settings s)` | Liefert den Triadenabstand in Ausgabepixeln. | `outWidth`: Ausgabebreite<br>`s`: Einstellungen | Pixel je Triade | – |
| `static double scanlinePitch(int outHeight, int srcHeight)` | Liefert den Scanline-Abstand in Ausgabepixeln (eine Quellzeile). | `outHeight`: Ausgabehöhe<br>`srcHeight`: Quellhöhe | Pixel je Scanline | – |
| `static float[] apply(float[] srcRgb, int sw, int sh, int ow, int oh, CrtFilterPass.Settings s)` | Wendet den Filter an (CPU-Referenz, zeilenparallel). | `srcRgb`: Quellbild, `3 · sw · sh` Werte<br>`sw`: Quellbreite<br>`sh`: Quellhöhe<br>`ow`: Ausgabebreite<br>`oh`: Ausgabehöhe<br>`s`: Einstellungen | Ausgabe, `3 · ow · oh` Werte (ungeklemmt) | – |

## `CrtFilterPass.GlPass`

```text
static final class CrtFilterPass.GlPass implements AutoCloseable
```

GPU-Ausführung des CRT-Filters (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Übersetzt das Programm und legt das leere VAO an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int srcWidth, int srcHeight, CrtFilterPass.Settings s, int targetFbo, int outWidth, int outHeight)` | Rendert die Quelltextur durch den CRT-Filter. | `sourceTexture`: Quelltextur (`GL_LINEAR`, `CLAMP_TO_EDGE`)<br>`srcWidth`: Quellbreite<br>`srcHeight`: Quellhöhe<br>`s`: Einstellungen<br>`targetFbo`: Ziel-Framebuffer<br>`outWidth`: Zielbreite<br>`outHeight`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `CrtFilterPass.Mask`

```text
static final enum CrtFilterPass.Mask
```

Phosphor-Maskentyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Maske. |
| `APERTURE_GRILLE` | Aperture-Grille: senkrechte RGB-Streifen (Trinitron-artig). |
| `SHADOW_MASK` | Shadow-Mask: versetztes Punktgitter. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CrtFilterPass.Mask[] values()` | – | – | – | – |
| `static CrtFilterPass.Mask valueOf(String name)` | – | `name` | – | – |

## `CrtFilterPass.Settings`

```text
static final record CrtFilterPass.Settings
```

Einstellungen des Filters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mask` | `CrtFilterPass.Mask` | Maskentyp |
| `maskStrength` | `float` | Maskenstärke `0..1` (Modulationstiefe um den Mittelwert 1) |
| `triadsAcross` | `float` | Zahl der RGB-Triaden über die Bildschirmbreite (`> 0`); Triadenabstand = Ausgabebreite / `triadsAcross` |
| `scanlineStrength` | `float` | Scanline-Stärke `0..1` |
| `convergence` | `float` | Versatz von Rot/Blau in Quellpixeln (Rot nach links, Blau nach rechts) |
| `halation` | `float` | Stärke des Halation-Glühens `>= 0` |
| `halationRadius` | `float` | Radius des inneren Rings in Quellpixeln |
| `curvature` | `float` | Wölbung `>= 0` (`0` = flach) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(CrtFilterPass.Mask mask, float maskStrength, float triadsAcross, float scanlineStrength, float convergence, float halation, float halationRadius, float curvature)` | Validiert die Einstellungen. | `mask`: Maskentyp<br>`maskStrength`: Maskenstärke<br>`triadsAcross`: Triaden über die Breite<br>`scanlineStrength`: Scanline-Stärke<br>`convergence`: Konvergenzversatz<br>`halation`: Halation<br>`halationRadius`: Halation-Radius<br>`curvature`: Wölbung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CrtFilterPass.Settings defaults()` | Liefert die Standardeinstellungen (Aperture-Grille, 640 Triaden, moderate Effekte). | – | Einstellungen | – |
| `static CrtFilterPass.Settings maskOnly(CrtFilterPass.Mask mask, float maskStrength, float scanline)` | Liefert Einstellungen nur mit Maske und Scanlines (keine Konvergenz, Halation, Wölbung). | `mask`: Maskentyp<br>`maskStrength`: Maskenstärke<br>`scanline`: Scanline-Stärke | Einstellungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CrtFilterPass.Mask mask()` | – | – | – | – |
| `float maskStrength()` | – | – | – | – |
| `float triadsAcross()` | – | – | – | – |
| `float scanlineStrength()` | – | – | – | – |
| `float convergence()` | – | – | – | – |
| `float halation()` | – | – | – | – |
| `float halationRadius()` | – | – | – | – |
| `float curvature()` | – | – | – | – |

## `CubeLut3DPass`

```text
final class CubeLut3DPass
```

3D-Cube-LUT-Color-Grading (`#1449`): lädt `.cube`-Dateien (Adobe/Resolve-Format, `LUT_3D_SIZE`) und wendet sie per Tetrahedral-Interpolation an. Der Würfel liegt auf der GPU als `GL_TEXTURE_3D`. Die Interpolation arbeitet auf dem Residuum `LUT(g) − g` an den Gitterpunkten `g`; das Ergebnis ist `v + Interpolation(Residuum)`. Für eine Identitäts-LUT ist das Residuum überall exakt `0`, der Pixelwert bleibt damit auf RGB8- wie HDR-Puffern bitgleich (0 Bit Abweichung); bei beliebigen LUTs ist das Ergebnis mathematisch identisch zur klassischen Tetrahedral-Interpolation. Werte außerhalb der Domain werden für die Suche geklammert und mit Steigung 1 fortgesetzt, damit HDR-Highlights oberhalb der Domain erhalten bleiben. Die Klasse enthält die CPU-Referenz (`Lut#apply`, `applyHdr`, `applyRgb8`) und denselben Algorithmus als GLSL-Shader (`FRAGMENT_SHADER_GLSL`); `GlPass` führt ihn auf der GPU aus.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SIZE` | `int` | `2` | Kleinste zulässige Kantenlänge (`LUT_3D_SIZE`). |
| `MAX_SIZE` | `int` | `129` | Größte zulässige Kantenlänge (`LUT_3D_SIZE`). |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader: Vollbilddreieck ohne Vertexdaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform sampler3D uLut; uniform int uSize; uniform vec3 uDomainMin; uniform vec3 uDomainMax; out vec4 fragColor; vec3 corner(ivec3 base, int dx, int dy, int dz) { return texelFetch(uLut, base + ivec3(dx, dy, dz), 0).rgb; } void main() { vec4 src = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0); vec3 v = src.rgb; vec3 t = clamp((v - uDomainMin) / (uDomainMax - uDomainMin), 0.0, 1.0) * float(uSize - 1); vec3 fl = min(floor(t), vec3(float(uSize - 2))); vec3 f = t - fl; ivec3 b = ivec3(fl); vec3 c000 = corner(b, 0, 0, 0); vec3 c111 = corner(b, 1, 1, 1); vec3 d; if (f.x >= f.y) { if (f.y >= f.z) { vec3 c100 = corner(b, 1, 0, 0); vec3 c110 = corner(b, 1, 1, 0); d = c000 + f.x * (c100 - c000) + f.y * (c110 - c100) + f.z * (c111 - c110); } else if (f.x >= f.z) { vec3 c100 = corner(b, 1, 0, 0); vec3 c101 = corner(b, 1, 0, 1); d = c000 + f.x * (c100 - c000) + f.z * (c101 - c100) + f.y * (c111 - c101); } else { vec3 c001 = corner(b, 0, 0, 1); vec3 c101 = corner(b, 1, 0, 1); d = c000 + f.z * (c001 - c000) + f.x * (c101 - c001) + f.y * (c111 - c101); } } else { if (f.z >= f.y) { vec3 c001 = corner(b, 0, 0, 1); vec3 c011 = corner(b, 0, 1, 1); d = c000 + f.z * (c001 - c000) + f.y * (c011 - c001) + f.x * (c111 - c011); } else if (f.z >= f.x) { vec3 c010 = corner(b, 0, 1, 0); vec3 c011 = corner(b, 0, 1, 1); d = c000 + f.y * (c010 - c000) + f.z * (c011 - c010) + f.x * (c111 - c011); } else { vec3 c010 = corner(b, 0, 1, 0); vec3 c110 = corner(b, 1, 1, 0); d = c000 + f.y * (c010 - c000) + f.x * (c110 - c010) + f.z * (c111 - c110); } } vec3 graded = vec3(d.x == 0.0 ? v.x : v.x + d.x, d.y == 0.0 ? v.y : v.y + d.y, d.z == 0.0 ? v.z : v.z + d.z); fragColor = vec4(graded, src.a); } "` | Fragment-Shader: Tetrahedral-Interpolation des Residuums per `texelFetch` (kein Filter). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CubeLut3DPass.Lut identity(int size)` | Erzeugt die Identitäts-LUT mit Domain `0..1`. | `size`: Kantenlänge `2..129` | Identitäts-LUT | `IllegalArgumentException`: bei ungültiger Kantenlänge |
| `static String toCube(CubeLut3DPass.Lut lut)` | Serialisiert eine LUT im `.cube`-Format (sechs Nachkommastellen). | `lut`: LUT | Dateiinhalt | – |
| `static CubeLut3DPass.Lut parse(String text)` | Liest eine `.cube`-Datei. Unterstützt `TITLE`, `LUT_3D_SIZE`, `DOMAIN_MIN`, `DOMAIN_MAX`, Kommentare (`#`) und Leerzeilen; Datenzeilen sind `r g b` mit rot am schnellsten laufend. | `text`: Dateiinhalt | LUT | `IllegalArgumentException`: bei 1D-LUTs, fehlender/ungültiger Größe, falscher Datenzeilenzahl oder unlesbaren Zahlen (mit Zeilennummer) |
| `static float[] applyHdr(CubeLut3DPass.Lut lut, float[] rgba)` | Wendet die LUT auf einen HDR-Puffer (`RGBA` als Float, Alpha bleibt) an. | `lut`: LUT<br>`rgba`: Pixel `r, g, b, a` je Pixel (wird nicht verändert) | neuer Puffer gleicher Länge | – |
| `static byte[] applyRgb8(CubeLut3DPass.Lut lut, byte[] rgba)` | Wendet die LUT auf einen RGB8-Puffer (`RGBA`, 8 Bit UNORM, Alpha bleibt) an. | `lut`: LUT<br>`rgba`: Pixel `r, g, b, a` je Pixel (wird nicht verändert) | neuer Puffer gleicher Länge | – |

## `CubeLut3DPass.GlPass`

```text
static final class CubeLut3DPass.GlPass implements AutoCloseable
```

GPU-Ausführung des Passes (verlangt einen aktuellen GL-Kontext): Residuum als `GL_TEXTURE_3D` (`GL_RGB32F`, `NEAREST`); Quelle und Ziel dürfen beliebige Farbformate haben (RGBA8, RGBA16F, RGBA32F).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(CubeLut3DPass.Lut lut)` | Lädt die LUT als 3D-Textur und kompiliert den Shader. | `lut`: LUT | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int lutTexture()` | Liefert die GL-Textur-ID des 3D-Würfels. | – | Textur-ID | – |
| `void render(int sourceTexture, int width, int height, int targetFbo)` | Rendert die Quelltextur graduiert in das Ziel-FBO. | `sourceTexture`: 2D-Quelltextur (Filter `NEAREST`, gleiche Größe wie das Ziel)<br>`width`: Breite<br>`height`: Höhe<br>`targetFbo`: Ziel-Framebuffer | – | – |
| `void close()` | – | – | – | – |

## `CubeLut3DPass.Lut`

```text
static final class CubeLut3DPass.Lut
```

Geladener 3D-Würfel samt Domain. Das Gitter ist rot-schnellst-laufend abgelegt (wie im `.cube`-Format).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String title()` | Liefert den Titel (`TITLE`) oder einen leeren String. | – | Titel | – |
| `int size()` | Liefert die Kantenlänge. | – | `LUT_3D_SIZE` | – |
| `float domainMin(int channel)` | Liefert die Domain-Untergrenze. | `channel`: Kanal `0..2` | `DOMAIN_MIN` | – |
| `float domainMax(int channel)` | Liefert die Domain-Obergrenze. | `channel`: Kanal `0..2` | `DOMAIN_MAX` | – |
| `float value(int r, int g, int b, int channel)` | Liefert einen Gitterwert der Datei. | `r`: Index rot<br>`g`: Index grün<br>`b`: Index blau<br>`channel`: Ausgabekanal `0..2` | LUT-Wert | – |
| `float[] residual()` | Liefert eine Kopie des Residuums `LUT − Gitterkoordinate` (Texelreihenfolge wie das Gitter, `size³ · 3` Floats) — der Inhalt der GPU-Textur. | – | Residuum | – |
| `float[] apply(float r, float g, float b, float[] out)` | Wendet die LUT per Tetrahedral-Interpolation auf einen Pixel an. | `r`: rot<br>`g`: grün<br>`b`: blau<br>`out`: Ausgabe `(r, g, b)`, mindestens 3 Elemente | `out` | – |

## `CustomDisplayable`

```text
interface CustomDisplayable
```

Extensible custom displayable contract for procedural graphics, particle emitters, live gauges, and custom shaders authored either in pure Java or inside vJava `@->{ ... }<<` blocks. Instances can be attached to a `SpriteNode` via `SpriteNode#setCustomDisplayable(CustomDisplayable)` and rendered seamlessly within the Z-ordered `SceneGraph` with inherited bounds, opacity, and `ColorMatrix4f`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | Advances any time-dependent simulation state of this displayable. | `dt`: elapsed simulation step in seconds | – | – |
| `void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)` | Renders this displayable into the active `RenderPipeline2D`. | `pipeline`: active 2D rendering pipeline<br>`bounds`: resolved destination bounds in logical canvas coordinates<br>`alpha`: effective inherited opacity in `[0, 1]`<br>`colorMatrix`: effective inherited 4x4 premultiplied-alpha color transformation matrix | – | – |
| `float getPreferredWidth()` | Returns the natural preferred width in logical pixels, or `0` if unconstrained. | – | preferred width in logical pixels | – |
| `float getPreferredHeight()` | Returns the natural preferred height in logical pixels, or `0` if unconstrained. | – | preferred height in logical pixels | – |

## `CustomShaderRegistry`

```text
final class CustomShaderRegistry
```

Safe loader, static GLSL validator, hot-reload registry, and boot precompilation manifest for custom `define shader` fragment shaders stored inside a project's `assets/shaders/` directory. On invalid shader reloads, reports diagnostic line numbers and preserves the previously known valid shader source or compiled handle cleanly without interrupting the preview window.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CustomShaderRegistry()` | Creates an empty `CustomShaderRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<String> parseDefineShaderName(String declaration)` | Extracts shader name from a \`.vjava\` `define shader <name>` line. | `declaration`: declaration line | optional parsed shader name | – |
| `static CustomShaderRegistry.ReloadResult validateFragmentSource(String shaderName, String source)` | Validates core GLSL 3.30 Core fragment shader syntax (version directive, `main()`, balanced braces) before hitting the driver compiler or during headless studio linting. | `shaderName`: logical shader name<br>`source`: GLSL fragment source | `ReloadResult` describing validity and exact offending line number on error | – |
| `CustomShaderRegistry.ReloadResult registerOrReload(String name, String source, Path path)` | Registers or hot-reloads a fragment shader cleanly. If validation fails while a valid prior version exists, retains the previous entry and flags `ReloadResult#retainedPrev()`. | `name`: shader identifier<br>`source`: GLSL source<br>`path`: optional disk path | reload result | – |
| `CustomShaderRegistry.ReloadResult loadFromShaderDirectory(Path shaderDir, String relPath)` | Loads or reloads a shader safely from a path constrained inside `projectAssetsShadersDir`. | `shaderDir`: project `assets/shaders` root directory<br>`relPath`: relative shader filename | reload result | `IOException`: if file reading fails |
| `Optional<CustomShaderRegistry.ShaderEntry> getShader(String name)` | Returns an active shader entry by name, if registered. | `name`: shader identifier | optional `ShaderEntry` | – |
| `Map<String, CustomShaderRegistry.ShaderEntry> getShaders()` | Returns immutable map of all registered valid shaders. | – | immutable map keyed by shader name | – |
| `static List<CustomShaderRegistry.ReloadResult> precompileValidateManifest(Map<String, String> coreSources)` | Validates a core list of named GLSL 3.30 shaders at engine boot so runtime stutter or driver errors are detected upfront. | `coreSources`: map of shader names to GLSL sources | list of validation results | – |

## `CustomShaderRegistry.ReloadResult`

```text
static final record CustomShaderRegistry.ReloadResult
```

Validation/reload diagnostic reporting line-accurate error messages when a shader fails checks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `valid` | `boolean` | `true` if accepted |
| `shaderName` | `String` | target shader name |
| `lineNumber` | `int` | 1-based line number of error (`0` if valid) |
| `message` | `String` | human-readable diagnostic |
| `retainedPrev` | `boolean` | `true` if an earlier valid shader remained active |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReloadResult(boolean valid, String shaderName, int lineNumber, String message, boolean retainedPrev)` | – | `valid`<br>`shaderName`<br>`lineNumber`<br>`message`<br>`retainedPrev` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean valid()` | – | – | – | – |
| `String shaderName()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `boolean retainedPrev()` | – | – | – | – |

## `CustomShaderRegistry.ShaderEntry`

```text
static final record CustomShaderRegistry.ShaderEntry
```

Parsed or registered shader entry tracking active source, version revision, and fallback state.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | shader identifier |
| `source` | `String` | validated GLSL source |
| `sourcePath` | `Path` | optional disk source path (nullable) |
| `revision` | `int` | monotonically incremented revision number on valid reload |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderEntry(String name, String source, Path sourcePath, int revision)` | – | `name`<br>`source`<br>`sourcePath`<br>`revision` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `Path sourcePath()` | – | – | – | – |
| `int revision()` | – | – | – | – |

## `DaltonizePass`

```text
final class DaltonizePass
```

Daltonisierung mit Helligkeitstrennung (`#1558`): verschiebt verwechselbare Kontraste auf die Helligkeit, die auch Dichromaten sehen. Die Farbtondifferenz (Rot gegen Grün bzw. Blau gegen Gelb) wird in linearem RGB bestimmt. Die eine Seite wird abgedunkelt, bis ihre simulierte Leuchtdichte höchstens `DARK_LUMINANCE` beträgt, die andere mit Weiß aufgehellt, bis sie mindestens `LIGHT_LUMINANCE` erreicht. Daraus folgt ein WCAG-Kontrast von rund 5:1 zwischen den beiden Seiten. Unbunte Farben bleiben unverändert. Grenze: Paarweise 4,5:1 ist wegen `4,5² ≤ 21 < 4,5³` für höchstens drei Helligkeitsstufen möglich; Farben derselben Seite werden nicht voneinander getrennt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DARK_LUMINANCE` | `double` | `0.055` | Höchste simulierte Leuchtdichte der abgedunkelten Seite. |
| `LIGHT_LUMINANCE` | `double` | `0.52` | Niedrigste simulierte Leuchtdichte der aufgehellten Seite. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform mat3 uSimulation; uniform int uBlueYellow; uniform float uIntensity; out vec4 fragColor; vec3 toLinear(vec3 c) { return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(vec3(0.04045), c)); } vec3 toSrgb(vec3 c) { return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c)); } void main() { vec4 src = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0); vec3 c = toLinear(clamp(src.rgb, 0.0, 1.0)); float peak = max(c.r, max(c.g, c.b)); float k = 0.0; if (peak > 1.0e-4) { k = (uBlueYellow == 1 ? c.b - 0.5 * (c.r + c.g) : c.r - c.g) / peak; } float t = clamp((abs(k) - 0.15) / 0.35, 0.0, 1.0); float s = uIntensity * t * t * (3.0 - 2.0 * t); float lum = dot(clamp(uSimulation * c, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722)); vec3 target = c; if (k > 0.0 && lum > 0.055) { target = c * (0.055 / lum); } else if (k < 0.0 && lum < 0.52) { target = c + (0.52 - lum) / (1.0 - lum) * (1.0 - c); } fragColor = vec4(toSrgb(mix(c, target, s)), src.a); } "` | Fragment-Shader (Quelle und Ziel in sRGB). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] simulateLinear(ColorBlindnessFilter.AccessibilityMode mode, float[] srgb)` | Simuliert die Wahrnehmung eines Dichromaten. | `mode`: `PROTANOPIA`, `DEUTERANOPIA` oder `TRITANOPIA`<br>`srgb`: Farbe `r,g,b` in sRGB `0..1` | wahrgenommene Farbe in linearem RGB | – |
| `static double contrastRatio(double[] a, double[] b)` | WCAG-Kontrastverhältnis zweier linearer Farben. | `a`: erste Farbe<br>`b`: zweite Farbe | Verhältnis `1..21` | – |
| `static float[] correct(ColorBlindnessFilter.AccessibilityMode mode, float intensity, float[] srgb)` | Korrigiert eine Farbe (CPU-Referenz des Shaders). | `mode`: Sehschwäche<br>`intensity`: Stärke `0..1`<br>`srgb`: Farbe in sRGB | korrigierte Farbe in sRGB | – |

## `DaltonizePass.GlPass`

```text
static final class DaltonizePass.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, ColorBlindnessFilter.AccessibilityMode mode, float intensity, int targetFbo, int width, int height)` | Rendert die Korrektur. | `sourceTexture`: Quelltextur<br>`mode`: Sehschwäche<br>`intensity`: Stärke<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `DampedLeastSquaresIk2D`

```text
final class DampedLeastSquaresIk2D
```

Damped-Least-Squares-IK für verzweigte `Skeleton2D`-Rigs mit mehreren Zielen (`#1135`). Je Iteration wird `(J·Jᵀ + λ²I)·y = e` über alle Effektoren gemeinsam gelöst und `Δθ = Jᵀ·y` angewandt; Fehler und Winkelschritt sind begrenzt. Effektor ist die Knochenspitze, bewegt werden alle Vorfahren samt Knochen selbst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DampedLeastSquaresIk2D(Skeleton2D skeleton, double damping, double maxError, double maxStep)` | Erzeugt den Solver. | `skeleton`: Rig<br>`damping`: Dämpfung λ in Längeneinheiten (größer = ruhiger)<br>`maxError`: größter je Iteration verarbeiteter Zielabstand<br>`maxStep`: größte Winkeländerung je Gelenk und Iteration in rad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTarget(BoneNode2D effector, double x, double y)` | Setzt das Ziel eines Effektors. | `effector`: Knochen, dessen Spitze das Ziel anfährt<br>`x`: Ziel X<br>`y`: Ziel Y | – | – |
| `double solve(int iterations)` | Führt Iterationen ausgehend von der aktuellen Pose aus. | `iterations`: Anzahl | größter Restabstand | – |

## `DdgiProbeGrid`

```text
final class DdgiProbeGrid
```

DDGI-Probe-Gitter (`#1714`): je Probe indirekte Irradianz (8×8 oktaedrisch) und radiale Distanzmomente (32×32) gegen Light-Leaking. Gewichtet wird trilinear, nach Normalenlage und mit Chebyshev-Sichtbarkeit; unterhalb eines Schwellwerts wird das Gewicht hart auf `0` gesetzt. Probes innerhalb von Geometrie sind abgeschaltet; sind alle Gewichte `0`, ist das Ergebnis schwarz. Die Probes werden auf der CPU gegen Quader verfolgt; das Abtasten läuft wahlweise auf der CPU (`sample`) oder mit `GLSL` auf der GPU.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"uniform sampler2D uIrr; uniform sampler2D uDist; uniform vec3 uOrigin; uniform float uSpacing; uniform ivec3 uCount; vec2 oct(vec3 d) { d /= abs(d.x) + abs(d.y) + abs(d.z); vec2 e = d.z >= 0.0 ? d.xy : (1.0 - abs(d.yx)) * vec2(d.x >= 0.0 ? 1.0 : -1.0, d.y >= 0.0 ? 1.0 : -1.0); return e * 0.5 + 0.5; } ivec2 texel(int probe, vec3 d, int size) { ivec2 t = min(ivec2(oct(d) * float(size)), ivec2(size - 1)); return ivec2(probe % (uCount.x * uCount.y), probe / (uCount.x * uCount.y)) * size + t; } vec4 moments(int probe, vec3 d) { ivec2 tile = texel(probe, d, 32) / 32 * 32; ivec2 first = ivec2(floor(oct(d) * 32.0 - 0.5)); vec4 best = vec4(1e9, 0.0, 0.0, 0.0); for (int k = 0; k < 4; k++) { ivec2 t = clamp(first + ivec2(k & 1, k >> 1), ivec2(0), ivec2(31)); vec4 m = texelFetch(uDist, tile + t, 0); if (m.r < best.r) best = m; } return best; } vec3 ddgi(vec3 p, vec3 n) { vec3 g = (p - uOrigin) / uSpacing; ivec3 base = clamp(ivec3(floor(g)), ivec3(0), uCount - 2); vec3 f = clamp(g - vec3(base), 0.0, 1.0); vec3 sum = vec3(0.0); float total = 0.0; for (int c = 0; c < 8; c++) { ivec3 o = ivec3(c & 1, (c >> 1) & 1, c >> 2); ivec3 i = base + o; int probe = i.x + uCount.x * (i.y + uCount.y * i.z); vec3 pp = uOrigin + vec3(i) * uSpacing; vec3 d = p + n * 0.02 - pp; float r = length(d); vec3 w3 = mix(1.0 - f, f, vec3(o)); float wrap = dot(-d / r, n) * 0.5 + 0.5; float w = w3.x * w3.y * w3.z * (wrap * wrap + 0.05); vec4 m = moments(probe, d / r); if (m.a < 0.5) continue; if (r > m.r + 0.1) { float var = max(m.g - m.r * m.r, 0.0); float ch = var / (var + (r - m.r) * (r - m.r)); w *= max(ch * ch * ch - 0.2, 0.0) / 0.8; } sum += w * texelFetch(uIrr, texel(probe, n, 8), 0).rgb; total += w; } return total > 0.0 ? sum / total : vec3(0.0); } "` | GLSL-Funktion `vec3 ddgi(vec3 p, vec3 n)`; Uniforms siehe `bind`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DdgiProbeGrid(Vector3f origin, float spacing, int nx, int ny, int nz)` | Erzeugt das Gitter. | `origin`: Position der ersten Probe<br>`spacing`: Probe-Abstand<br>`nx`: Probes X<br>`ny`: Probes Y<br>`nz`: Probes Z | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(List<DdgiProbeGrid.Box> boxes, Vector3f sunDir, Vector3f sun, Vector3f sky, int rays)` | Verfolgt alle Probes neu. | `boxes`: Geometrie<br>`sunDir`: Richtung zur Sonne<br>`sun`: Sonnenfarbe<br>`sky`: Himmelsfarbe<br>`rays`: Strahlen je Probe | – | – |
| `Vector3f sample(Vector3f p, Vector3f n)` | Indirekte Irradianz an einem Oberflächenpunkt (CPU-Referenz zu `GLSL`). | `p`: Punkt<br>`n`: Normale | Irradianz RGB | – |
| `int[] bind(ShaderProgram program)` | Lädt die beiden Atlanten hoch und setzt die Uniforms von `GLSL`. | `program`: aktives Programm | die beiden Textur-IDs (Aufrufer gibt sie frei) | – |

## `DdgiProbeGrid.Box`

```text
static final record DdgiProbeGrid.Box
```

Achsparalleler Quader der Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `min` | `Vector3f` | kleinste Ecke |
| `max` | `Vector3f` | größte Ecke |
| `albedo` | `Vector3f` | Albedo RGB |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(Vector3f min, Vector3f max, Vector3f albedo)` | – | `min`<br>`max`<br>`albedo` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f min()` | – | – | – | – |
| `Vector3f max()` | – | – | – | – |
| `Vector3f albedo()` | – | – | – | – |

## `DebugLineBuffer`

```text
final class DebugLineBuffer implements AutoCloseable
```

Fest dimensionierter CPU-Linienpuffer für Physik-Debug-Overlays (`#3650`). Jede Linie belegt 24 Byte als zwei Vertices `(x, y, RGBA8)` (je zwei `float` und eine RGBA8-Farbe mit Rot im niedrigsten Byte), damit sie ohne Instanzierung als `GL_LINES` gezeichnet werden kann. Der native Speicher wird genau einmal im Konstruktor angelegt; `clear()` setzt nur den Zähler zurück, es gibt also keine Per-Frame-Allokation. Überzählige Linien werden verworfen und in `droppedLines()` gezählt. Die Geometrie-Helfer erzeugen Collider-Umrisse, AABB-Baum-Knoten und Kontaktpunkte/-normalen in Weltkoordinaten (2D, y beliebig).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LINE_BYTES` | `int` | `24` | Bytes je Linie. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DebugLineBuffer(int maxLines)` | Erzeugt den Puffer. | `maxLines`: maximale Linienzahl je Frame | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void clear()` | Verwirft alle Linien des aktuellen Frames (ohne Speicherfreigabe/-allokation). | – | – | – |
| `int lineCount()` | Liefert die Zahl der gespeicherten Linien. | – | Linien | – |
| `int droppedLines()` | Liefert die Zahl der seit `clear()` verworfenen Linien (Kapazität überschritten). | – | verworfene Linien | – |
| `int capacity()` | Liefert die Kapazität in Linien. | – | Kapazität | – |
| `ByteBuffer data()` | Liefert eine Ansicht auf die belegten Bytes (`position 0`, `limit = lineCount * 24`). | – | Ansicht auf den nativen Puffer (nicht freigeben) | – |
| `void line(float x0, float y0, float x1, float y1, int rgba)` | Fügt eine Linie hinzu. | `x0`: Start x<br>`y0`: Start y<br>`x1`: Ende x<br>`y1`: Ende y<br>`rgba`: Farbe als RGBA8 (Rot im niedrigsten Byte) | – | – |
| `void circle(float cx, float cy, float radius, float angle, int rgba, int segments)` | Zeichnet einen Kreis-Collider als Vieleck samt Radiuslinie, die die Drehung zeigt. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`radius`: Radius<br>`angle`: Drehung in Radiant<br>`rgba`: Farbe<br>`segments`: Segmentzahl (mindestens 3) | – | – |
| `void box(float cx, float cy, float halfW, float halfH, float angle, int rgba)` | Zeichnet einen gedrehten Box-Collider. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`halfW`: halbe Breite<br>`halfH`: halbe Höhe<br>`angle`: Drehung in Radiant<br>`rgba`: Farbe | – | – |
| `void polygon(float[] xy, int count, int rgba)` | Zeichnet ein geschlossenes Vieleck. | `xy`: Eckpunkte als `x0, y0, x1, y1, …`<br>`count`: Zahl der Ecken (mindestens 2)<br>`rgba`: Farbe | – | – |
| `void aabb(float minX, float minY, float maxX, float maxY, int rgba)` | Zeichnet eine achsenparallele Box (AABB oder AABB-Baum-Knoten). | `minX`: linke Kante<br>`minY`: untere Kante<br>`maxX`: rechte Kante<br>`maxY`: obere Kante<br>`rgba`: Farbe | – | – |
| `void contact(float px, float py, float nx, float ny, float normalLen, int pointRgba, int normalRgba)` | Zeichnet einen Kontaktpunkt (Kreuz) und seine Normale. | `px`: Kontaktpunkt x<br>`py`: Kontaktpunkt y<br>`nx`: Normale x (Einheitsvektor)<br>`ny`: Normale y (Einheitsvektor)<br>`normalLen`: Länge der gezeichneten Normale<br>`pointRgba`: Farbe des Kreuzes<br>`normalRgba`: Farbe der Normale | – | – |
| `static int stateColor(DebugLineBuffer.BodyState state)` | Liefert die Farbe eines Körperzustands (Sleep-Statuscodierung). | `state`: Zustand | RGBA8-Farbe | – |
| `static int depthColor(int depth)` | Liefert eine Farbe für die Tiefe eines AABB-Baum-Knotens (je Ebene ein anderer Farbton). | `depth`: Baumtiefe (0 = Wurzel) | RGBA8-Farbe mit Teiltransparenz | – |
| `static int rgba(int r, int g, int b, int a)` | Packt Farbkanäle in das Linienformat. | `r`: Rot 0..255<br>`g`: Grün 0..255<br>`b`: Blau 0..255<br>`a`: Alpha 0..255 | RGBA8 (Rot im niedrigsten Byte) | – |
| `void close()` | – | – | – | – |

## `DebugLineBuffer.BodyState`

```text
static final enum DebugLineBuffer.BodyState
```

Sleep-/Aktivitätszustand eines Körpers für die Farbcodierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Aktiv simuliert. |
| `SLEEPY` | Ruhetimer läuft, Körper steht kurz vor dem Schlafen. |
| `ASLEEP` | Schlafend. |
| `STATIC` | Statisch (unbewegliche Geometrie). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DebugLineBuffer.BodyState[] values()` | – | – | – | – |
| `static DebugLineBuffer.BodyState valueOf(String name)` | – | `name` | – | – |

## `DebugUtilsBackend`

```text
interface DebugUtilsBackend
```

Schnittstelle zu `VK_EXT_debug_utils` (`#4646`): Objektnamen und verschachtelte Command-Buffer-Labels. Die Referenzimplementierung `SimulatedDebugUtils` arbeitet headless; ein echtes Backend ruft `vkSetDebugUtilsObjectNameEXT` und `vkCmdBegin/EndDebugUtilsLabelEXT` auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setObjectName(VulkanObjectType type, long handle, String name)` | `vkSetDebugUtilsObjectNameEXT`. | `type`: Objekttyp<br>`handle`: Objekt-Handle<br>`name`: Anzeigename | – | – |
| `void beginLabel(String name)` | `vkCmdBeginDebugUtilsLabelEXT`. | `name`: Label-Name | – | – |
| `void endLabel()` | `vkCmdEndDebugUtilsLabelEXT`. | – | – | – |

## `DebugVisualizerPass`

```text
final class DebugVisualizerPass implements AutoCloseable
```

Zuschaltbare Diagnose-Overlays im RenderGraph (`#1711`): Cluster-Lichtdichte, Cascade-Farbbänder und Hi-Z-Stufen. Alle Modi stecken in einem Programm und werden per Uniform gewählt. Ohne `-Dkagayaki.debug=true` (Release) wird über `register` kein Pass in den Graphen aufgenommen und die Fabrik nie aufgerufen, also auch kein Shader kompiliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DebugVisualizerPass()` | Kompiliert das Overlay-Programm (verlangt einen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isDebugBuild()` | Ob dieser Lauf ein Debug-Build ist. | – | Wert der Property `kagayaki.debug` | – |
| `static boolean register(FrameGraph3D graph, boolean debug, FrameGraph2D.ResourceHandle target, Supplier<FrameGraph2D.PassExecutor> executor)` | Nimmt den Diagnose-Pass nur im Debug-Build in den Graphen auf. | `graph`: RenderGraph<br>`debug`: Debug-Build, üblicherweise `isDebugBuild()`<br>`target`: Ziel-Ressource<br>`executor`: liefert die Ausführung; im Release nie aufgerufen | `true`, wenn der Pass registriert wurde | – |
| `void setMode(DebugVisualizerPass.Mode newMode)` | Wählt den Modus. | `newMode`: Modus | – | – |
| `int programId()` | GL-Programm der letzten Ausführung. | – | Programm-ID | – |
| `void render(DebugVisualizerPass.Inputs in, int width, int height, int targetFbo)` | Zeichnet das Overlay. | `in`: Eingaben<br>`width`: Breite<br>`height`: Höhe<br>`targetFbo`: Ziel | – | – |
| `void close()` | – | – | – | – |

## `DebugVisualizerPass.Inputs`

```text
static final record DebugVisualizerPass.Inputs
```

Eingaben eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scene` | `int` | Szenenfarbe |
| `viewDepth` | `int` | lineare View-Tiefe im Rotkanal |
| `lightCounts` | `int` | Lichtzahl je Froxel, Breite `tilesX`, Höhe `tilesY·slices` |
| `hiZ` | `int` | Hi-Z-Textur mit Mips |
| `tilesX` | `int` | Kacheln X |
| `tilesY` | `int` | Kacheln Y |
| `slices` | `int` | Tiefenscheiben |
| `near` | `float` | Near-Ebene |
| `far` | `float` | Far-Ebene |
| `splits` | `float[]` | vier Cascade-Grenzen |
| `mip` | `int` | Hi-Z-Stufe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Inputs(int scene, int viewDepth, int lightCounts, int hiZ, int tilesX, int tilesY, int slices, float near, float far, float[] splits, int mip)` | – | `scene`<br>`viewDepth`<br>`lightCounts`<br>`hiZ`<br>`tilesX`<br>`tilesY`<br>`slices`<br>`near`<br>`far`<br>`splits`<br>`mip` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int scene()` | – | – | – | – |
| `int viewDepth()` | – | – | – | – |
| `int lightCounts()` | – | – | – | – |
| `int hiZ()` | – | – | – | – |
| `int tilesX()` | – | – | – | – |
| `int tilesY()` | – | – | – | – |
| `int slices()` | – | – | – | – |
| `float near()` | – | – | – | – |
| `float far()` | – | – | – | – |
| `float[] splits()` | – | – | – | – |
| `int mip()` | – | – | – | – |

## `DebugVisualizerPass.Mode`

```text
static final enum DebugVisualizerPass.Mode
```

Overlay-Modus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Nur das Szenenbild. |
| `CLUSTER_HEATMAP` | Lichtanzahl je Froxel als Heatmap. |
| `CASCADE_BANDS` | Cascade-Farbbänder. |
| `HIZ_MIP` | Hi-Z-Mip-Stufe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DebugVisualizerPass.Mode[] values()` | – | – | – | – |
| `static DebugVisualizerPass.Mode valueOf(String name)` | – | `name` | – | – |

## `DeepParallaxCard`

```text
final class DeepParallaxCard
```

Tiefenparallaxe innerhalb eines Portraits per Steep-Parallax-Raymarching (`#1551`). Die Höhenkarte (`1` = vorne) beschreibt ein Höhenfeld. Der Sichtstrahl eines Pixels läuft mit wachsender Tiefe `d` durch die Textur (`uv(d) = uv + shift·d`); die erste Stelle, an der er unter die Oberfläche taucht, bestimmt die Farbe und wird per Intervallhalbierung verfeinert. Die Schrittzahl ist so gewählt, dass ein Schritt höchstens einen halben Texel weit wandert, damit auch dünne Strähnen nicht übersprungen werden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uColor; uniform sampler2D uHeight; uniform vec2 uShift; uniform int uSteps; out vec4 fragColor; ivec2 texel(vec2 p) { return clamp(ivec2(floor(p)), ivec2(0), textureSize(uColor, 0) - 1); } float depthAt(vec2 p) { return 1.0 - texelFetch(uHeight, texel(p), 0).r; } void main() { vec2 p = gl_FragCoord.xy; float lo = 0.0; float hi = 1.0; for (int i = 0; i <= uSteps; ++i) { float d = float(i) / float(uSteps); if (d >= depthAt(p + uShift * d) - 1.0e-4) { hi = d; break; } lo = d; } for (int i = 0; i < 6; ++i) { float mid = 0.5 * (lo + hi); if (mid >= depthAt(p + uShift * mid) - 1.0e-4) { hi = mid; } else { lo = mid; } } fragColor = texelFetch(uColor, texel(p + uShift * hi), 0); } "` | Fragment-Shader. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] shiftFor(float pointerX, float pointerY, float maxTexels)` | Versatz in Texeln aus der Zeigerposition über der Karte. | `pointerX`: Zeiger X relativ zur Kartenmitte, `-1..1`<br>`pointerY`: Zeiger Y relativ zur Kartenmitte, `-1..1`<br>`maxTexels`: größter Versatz zwischen vorderster und hinterster Tiefe | Versatz `x,y` | – |
| `static int steps(float shiftX, float shiftY)` | Schrittzahl zum Versatz. | `shiftX`: Versatz X in Texeln<br>`shiftY`: Versatz Y in Texeln | Schritte | – |
| `static float[] render(float[] rgb, float[] heights, int width, int height, float shiftX, float shiftY)` | CPU-Referenz. | `rgb`: Farbe, `3·w·h`<br>`heights`: Höhe, `w·h` in `0..1`<br>`width`: Breite<br>`height`: Höhe<br>`shiftX`: Versatz X in Texeln<br>`shiftY`: Versatz Y in Texeln | Ausgabe | – |

## `DeepParallaxCard.GlPass`

```text
static final class DeepParallaxCard.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int colorTexture, int heightTexture, float shiftX, float shiftY, int targetFbo, int width, int height)` | Rendert die Karte. | `colorTexture`: Farbe<br>`heightTexture`: Höhe (Rotkanal)<br>`shiftX`: Versatz X in Texeln<br>`shiftY`: Versatz Y in Texeln<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `Deferred2DGlRenderer`

```text
final class Deferred2DGlRenderer implements AutoCloseable
```

Echter OpenGL-Pfad (GL 3.3 Core, läuft auch auf macOS 4.1) des 2D-Deferred-G-Buffers (`#1423`). Legt ein Framebuffer-Objekt mit den vier Color-Attachments aus `Deferred2DRenderer#ATTACHMENT_FORMATS` an (`RGBA8`, `RGBA16`, `RGBA8`, `RGBA16F`) und führt den Geometrie-Pass mit `Deferred2DRenderer#GEOMETRY_VERTEX_SHADER_GLSL` und `Deferred2DRenderer#GEOMETRY_FRAGMENT_SHADER_GLSL` aus: `glDrawBuffers` aktiviert alle vier Attachments, jedes Fragment schreibt sie gleichzeitig (MRT). Materialien werden aus einem `Deferred2DRenderer.SurfaceSampler` in GPU-Texturen gebacken; die Normal-/Höhen-Textur ist ebenfalls `RGBA16`, damit flache Normalengradienten nicht schon in der Quelle quantisiert werden. Ohne Tiefentest (Zeichenreihenfolge = Sichtbarkeit). Pixelzeile `y` liegt in Framebuffer-Zeile `y` (Projektion `y = 0` unten), damit Rücklesungen direkt mit der CPU-Referenz vergleichbar sind. Alle Methoden verlangen einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Deferred2DGlRenderer(int width, int height)` | Erzeugt FBO, Attachments, Shader und Quad-Geometrie. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | `IllegalArgumentException`: bei nicht positiven Abmessungen<br>`IllegalStateException`: wenn das FBO unvollständig ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int attachmentTexture(int attachment)` | Liefert die GL-Textur eines Attachments. | `attachment`: `0..3` | Texturname | – |
| `static Deferred2DGlRenderer.GlMaterial bakeMaterial(int texWidth, int texHeight, Deferred2DRenderer.SurfaceSampler surface)` | Backt ein Material aus einem Oberflächen-Sampler (Abtastung in Texelmitten). | `texWidth`: Texturbreite<br>`texHeight`: Texturhöhe<br>`surface`: Sampler (Layout `Deferred2DRenderer#SAMPLE_FLOATS`) | gebackenes Material | – |
| `static void deleteMaterial(Deferred2DGlRenderer.GlMaterial material)` | Gibt die Texturen eines Materials frei. | `material`: Material | – | – |
| `int geometryPass(List<Deferred2DGlRenderer.GlSprite> sprites)` | Geometrie-Pass: bindet das G-Buffer-FBO einmal, aktiviert alle vier Draw-Buffer, leert sie und zeichnet je Sprite ein Quad. | `sprites`: Sprites in Zeichenreihenfolge | Anzahl der Draw-Calls (ein Quad pro Sprite) | – |
| `int lastDrawCalls()` | Liefert die Draw-Calls des letzten Geometrie-Passes. | – | Anzahl | – |
| `int lastPasses()` | Liefert die Anzahl der FBO-Pässe des letzten Geometrie-Aufrufs (immer `1`). | – | Pässe | – |
| `float[] readAttachment(int attachment)` | Liest ein Attachment als Gleitkommawerte zurück (`glReadPixels`, Zeile 0 = Pixelzeile 0). | `attachment`: `0..3` | `width * height * 4` Werte | – |
| `int[] readAttachmentUnorm16(int attachment)` | Liest ein Attachment als rohe 16-Bit-Werte zurück (für das `RGBA16`-Normalen-Attachment exakt). | `attachment`: `0..3` | `width * height * 4` Werte `0..65535` | – |
| `void close()` | – | – | – | – |

## `Deferred2DGlRenderer.GlMaterial`

```text
static final record Deferred2DGlRenderer.GlMaterial
```

In GPU-Texturen gebackenes Material (je eine Textur pro G-Buffer-Kanalgruppe).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `albedo` | `int` | `RGBA8`-Albedo-Textur |
| `normalHeight` | `int` | `RGBA16`-Normalen-/Höhen-Textur |
| `material` | `int` | `RGBA8`-Roughness/Metallic/Specular-Textur |
| `emission` | `int` | `RGBA16F`-Emissions-Textur |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlMaterial(int albedo, int normalHeight, int material, int emission)` | – | `albedo`<br>`normalHeight`<br>`material`<br>`emission` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int albedo()` | – | – | – | – |
| `int normalHeight()` | – | – | – | – |
| `int material()` | – | – | – | – |
| `int emission()` | – | – | – | – |

## `Deferred2DGlRenderer.GlSprite`

```text
static final record Deferred2DGlRenderer.GlSprite
```

Sprite für den GPU-Geometrie-Pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | linke Kante in Pixeln |
| `y` | `float` | obere Kante in Pixeln |
| `width` | `float` | Breite in Pixeln |
| `height` | `float` | Höhe in Pixeln |
| `depth` | `float` | Ebene/Tiefe (landet in Attachment 3, Kanal A) |
| `material` | `Deferred2DGlRenderer.GlMaterial` | gebackenes Material |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlSprite(float x, float y, float width, float height, float depth, Deferred2DGlRenderer.GlMaterial material)` | Validiert das Sprite. | `x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`depth`: Tiefe<br>`material`: Material | – |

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
| `float depth()` | – | – | – | – |
| `Deferred2DGlRenderer.GlMaterial material()` | – | – | – | – |

## `Deferred2DRenderer`

```text
final class Deferred2DRenderer
```

2D-Deferred-Renderer mit Multi-Render-Target-G-Buffer (`#1423`). Ein einziger Geometrie-Pass schreibt pro Fragment alle vier Color-Attachments (MRT): • Attachment 0, `RGBA8`: Albedo RGB, Alpha/Abdeckung • Attachment 1, `RGBA16`: Normale `n·0,5+0,5` (16 Bit UNORM), Höhe • Attachment 2, `RGBA8`: Roughness, Metallic, Specular, reserviert • Attachment 3, `RGBA16F`: Emission RGB (HDR), Tiefe/Ebene Die GPU-Variante besteht aus `GEOMETRY_VERTEX_SHADER_GLSL`, `GEOMETRY_FRAGMENT_SHADER_GLSL` (vier `layout(location = n) out`) und `LIGHTING_FRAGMENT_SHADER_GLSL`. Diese Klasse ist die headless CPU-Referenz, die dieselben Kanäle in denselben Quantisierungen ablegt (UNORM8, UNORM16, IEEE-Halbfloat) und den Lichtpass identisch zum Shader auswertet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ATTACHMENT_COUNT` | `int` | `4` | Anzahl der Color-Attachments des G-Buffers. |
| `ATTACHMENT_FORMATS` | `List<GpuTextureFormat>` | – | Formate der Attachments 0..3. |
| `S_ALBEDO_R` | `int` | `0` | Index Albedo Rot im Oberflächen-Sample. |
| `S_ALBEDO_G` | `int` | `1` | Index Albedo Grün. |
| `S_ALBEDO_B` | `int` | `2` | Index Albedo Blau. |
| `S_ALPHA` | `int` | `3` | Index Alpha (unter `0,5/255` wird das Fragment verworfen). |
| `S_NORMAL_X` | `int` | `4` | Index Normale X (Tangentenraum, `-1..1`). |
| `S_NORMAL_Y` | `int` | `5` | Index Normale Y. |
| `S_NORMAL_Z` | `int` | `6` | Index Normale Z. |
| `S_HEIGHT` | `int` | `7` | Index Höhe `0..1`. |
| `S_ROUGHNESS` | `int` | `8` | Index Roughness `0..1`. |
| `S_METALLIC` | `int` | `9` | Index Metallic `0..1`. |
| `S_SPECULAR` | `int` | `10` | Index Specular `0..1`. |
| `S_EMISSION_R` | `int` | `11` | Index Emission Rot (HDR). |
| `S_EMISSION_G` | `int` | `12` | Index Emission Grün (HDR). |
| `S_EMISSION_B` | `int` | `13` | Index Emission Blau (HDR). |
| `SAMPLE_FLOATS` | `int` | `14` | Länge eines Oberflächen-Samples. |
| `HEIGHT_SCALE_PX` | `float` | `32.0` | Skalierung der G-Buffer-Höhe in Pixel für die Lichtberechnung. |
| `GEOMETRY_VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aCorner; uniform mat4 uProjection; uniform vec4 uRect; uniform float uDepth; out vec2 vUv; out float vDepth; void main() { vUv = aCorner; vDepth = uDepth; gl_Position = uProjection * vec4(uRect.xy + aCorner * uRect.zw, 0.0, 1.0); } "` | Vertex-Shader des Geometrie-Passes (ein Quad pro Sprite). |
| `GEOMETRY_FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 vUv; in float vDepth; uniform sampler2D uAlbedoMap; uniform sampler2D uNormalHeightMap; uniform sampler2D uMaterialMap; uniform sampler2D uEmissionMap; layout(location = 0) out vec4 outAlbedo; layout(location = 1) out vec4 outNormalHeight; layout(location = 2) out vec4 outMaterial; layout(location = 3) out vec4 outEmissionDepth; void main() { vec4 albedo = texture(uAlbedoMap, vUv); if (albedo.a < 0.5 / 255.0) { discard; } vec4 nh = texture(uNormalHeightMap, vUv); vec3 n = normalize(nh.xyz * 2.0 - 1.0); outAlbedo = albedo; outNormalHeight = vec4(n * 0.5 + 0.5, nh.a); outMaterial = vec4(texture(uMaterialMap, vUv).rgb, 0.0); outEmissionDepth = vec4(texture(uEmissionMap, vUv).rgb, vDepth); } "` | Fragment-Shader des Geometrie-Passes: schreibt alle vier MRT-Attachments. |
| `LIGHTING_FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 vTexCoord; uniform sampler2D uGAlbedo; uniform sampler2D uGNormalHeight; uniform sampler2D uGMaterial; uniform sampler2D uGEmissionDepth; uniform vec2 uViewportPx; uniform vec3 uAmbient; uniform float uHeightScale; uniform int uLightCount; uniform vec4 uLightPosRadius[16]; uniform vec4 uLightColorIntensity[16]; out vec4 fragColor; void main() { vec4 albedo = texture(uGAlbedo, vTexCoord); if (albedo.a <= 0.0) { fragColor = vec4(0.0); return; } vec4 nh = texture(uGNormalHeight, vTexCoord); vec3 n = normalize(nh.xyz * 2.0 - 1.0); vec3 mat = texture(uGMaterial, vTexCoord).rgb; vec3 emission = texture(uGEmissionDepth, vTexCoord).rgb; vec3 p = vec3(vTexCoord * uViewportPx, nh.a * uHeightScale); float rough = max(mat.r, 0.02); float shininess = clamp(2.0 / (rough * rough * rough * rough) - 2.0, 1.0, 4096.0); vec3 diffuseColor = albedo.rgb * (1.0 - mat.g); vec3 specColor = mix(vec3(0.08 * mat.b), albedo.rgb, mat.g); vec3 color = emission + uAmbient * albedo.rgb; for (int i = 0; i < min(uLightCount, 16); i++) { vec3 toLight = vec3(uLightPosRadius[i].xy, uLightPosRadius[i].z) - p; float dist = length(toLight); float att = max(1.0 - dist / uLightPosRadius[i].w, 0.0); att *= att; vec3 l = toLight / max(dist, 1e-4); float ndl = max(dot(n, l), 0.0); vec3 h = normalize(l + vec3(0.0, 0.0, 1.0)); float spec = pow(max(dot(n, h), 0.0), shininess); vec3 radiance = uLightColorIntensity[i].rgb * uLightColorIntensity[i].w * att; color += (diffuseColor * ndl + specColor * spec * ndl) * radiance; } fragColor = vec4(color, albedo.a); } "` | Fragment-Shader des Lichtpasses (Vollbild-Quad über dem G-Buffer, bis zu 16 Punktlichter). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Deferred2DRenderer(int width, int height)` | Erzeugt einen Renderer mit G-Buffer fester Größe. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | `IllegalArgumentException`: bei nicht positiven Abmessungen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Deferred2DRenderer.GBuffer gBuffer()` | Liefert den G-Buffer. | – | G-Buffer | – |
| `static char encodeUnorm16(float v)` | Kodiert `0..1` als UNORM16 (gerundet, geklemmt). | `v`: Wert | `0..65535` | – |
| `static float decodeUnorm16(int raw)` | Dekodiert UNORM16. | `raw`: Rohwert | `0..1` | – |
| `static int encodeUnorm8(float v)` | Kodiert `0..1` als UNORM8 (gerundet, geklemmt). | `v`: Wert | `0..255` | – |
| `Deferred2DRenderer.GeometryPassStats geometryPass(List<Deferred2DRenderer.MaterialSprite> sprites)` | Geometrie-Pass: leert den G-Buffer und rastert alle Sprites (Pixelmittelpunkt-Regel, Tiefentest `depth >= gespeichert`, Alpha-Discard) — jedes Fragment schreibt alle vier Attachments. | `sprites`: Sprites in Zeichenreihenfolge | Statistik | – |
| `float[] lightingPass(List<Deferred2DRenderer.Light2D> lights, float ambientR, float ambientG, float ambientB)` | Lichtpass über dem G-Buffer, identisch zu `LIGHTING_FRAGMENT_SHADER_GLSL`. | `lights`: Punktlichter<br>`ambientR`: Umgebungslicht Rot<br>`ambientG`: Umgebungslicht Grün<br>`ambientB`: Umgebungslicht Blau | lineares HDR-RGB je Pixel (`width * height * 3`), unbedeckte Pixel `0` | – |

## `Deferred2DRenderer.GBuffer`

```text
static final class Deferred2DRenderer.GBuffer
```

CPU-Abbild der vier G-Buffer-Attachments in GPU-identischer Quantisierung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Liefert die Breite. | – | Pixel | – |
| `int height()` | Liefert die Höhe. | – | Pixel | – |
| `float value(int attachment, int x, int y, int channel)` | Liest einen Kanal eines Attachments als Gleitkommawert (dekodiert). | `attachment`: Attachment `0..3`<br>`x`: Pixel X<br>`y`: Pixel Y<br>`channel`: Kanal `0..3` | dekodierter Wert | `IllegalArgumentException`: bei ungültigem Attachment |
| `int rawNormal16(int x, int y, int channel)` | Liefert den rohen 16-Bit-Wert eines Normalen-/Höhenkanals (Attachment 1). | `x`: Pixel X<br>`y`: Pixel Y<br>`channel`: Kanal `0..3` | UNORM16-Rohwert `0..65535` | – |
| `float[] normal(int x, int y, float[] out)` | Liefert die dekodierte, normierte Normale eines Pixels. | `x`: Pixel X<br>`y`: Pixel Y<br>`out`: Zielpuffer der Länge 3 | `out` | – |

## `Deferred2DRenderer.GeometryPassStats`

```text
static final record Deferred2DRenderer.GeometryPassStats
```

Statistik eines Geometrie-Passes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `passes` | `int` | Anzahl der Geometrie-Pässe (immer `1`) |
| `sprites` | `int` | gezeichnete Sprites |
| `fragments` | `long` | geschriebene Fragmente (Tiefentest bestanden) |
| `attachmentWrites` | `long[]` | Schreibzugriffe je Attachment |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GeometryPassStats(int passes, int sprites, long fragments, long[] attachmentWrites)` | Kopiert das Array defensiv. | `passes`: Anzahl der Geometrie-Pässe<br>`sprites`: gezeichnete Sprites<br>`fragments`: geschriebene Fragmente<br>`attachmentWrites`: Schreibzugriffe je Attachment | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long[] attachmentWrites()` | Liefert eine Kopie der Schreibzugriffe je Attachment. | – | Array der Länge `ATTACHMENT_COUNT` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int passes()` | – | – | – | – |
| `int sprites()` | – | – | – | – |
| `long fragments()` | – | – | – | – |

## `Deferred2DRenderer.Light2D`

```text
static final record Deferred2DRenderer.Light2D
```

Punktlicht für den Lichtpass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Position X in Pixeln |
| `y` | `float` | Position Y in Pixeln |
| `z` | `float` | Höhe über der Ebene in Pixeln |
| `radius` | `float` | Reichweite in Pixeln |
| `r` | `float` | Farbe Rot |
| `g` | `float` | Farbe Grün |
| `b` | `float` | Farbe Blau |
| `intensity` | `float` | Intensität |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light2D(float x, float y, float z, float radius, float r, float g, float b, float intensity)` | – | `x`<br>`y`<br>`z`<br>`radius`<br>`r`<br>`g`<br>`b`<br>`intensity` | – |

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
| `float intensity()` | – | – | – | – |

## `Deferred2DRenderer.MaterialSprite`

```text
static final record Deferred2DRenderer.MaterialSprite
```

Achsenparalleles Material-Sprite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | linke Kante in Pixeln |
| `y` | `float` | obere Kante in Pixeln |
| `width` | `float` | Breite in Pixeln |
| `height` | `float` | Höhe in Pixeln |
| `depth` | `float` | Ebene/Tiefe (größer = weiter vorn) |
| `surface` | `Deferred2DRenderer.SurfaceSampler` | Oberflächen-Sampler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialSprite(float x, float y, float width, float height, float depth, Deferred2DRenderer.SurfaceSampler surface)` | Validiert das Sprite. | `x`: linke Kante in Pixeln<br>`y`: obere Kante in Pixeln<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`depth`: Ebene/Tiefe<br>`surface`: Oberflächen-Sampler | – |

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
| `float depth()` | – | – | – | – |
| `Deferred2DRenderer.SurfaceSampler surface()` | – | – | – | – |

## `Deferred2DRenderer.SurfaceSampler`

```text
static interface Deferred2DRenderer.SurfaceSampler
```

Liefert ein Oberflächen-Sample für Sprite-UVs.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(float u, float v, float[] out)` | Schreibt das Sample an `(u, v)` in `out` (Layout siehe `S_*`-Konstanten). | `u`: horizontale Texturkoordinate `0..1`<br>`v`: vertikale Texturkoordinate `0..1`<br>`out`: Zielpuffer der Länge `SAMPLE_FLOATS` | – | – |

## `DeferredHybridPath`

```text
final class DeferredHybridPath
```

Render-Graph-Planung des Deferred-Hybrid-Pfads für lichtintensive Innenräume (`#1631`). Beide Pfade teilen sich Lichtgitter, Transparenz-Pass und Nachbearbeitung und unterscheiden sich nur im Erzeuger des opaken HDR-Bildes: • `RenderPath#FORWARD_PLUS`: `lightCulling` → `forwardPlusOpaque` (Clustered Forward+, schreibt HDR und Tiefe); • `RenderPath#DEFERRED_HYBRID`: `lightCulling` → `gbuffer` (drei Ziele, `GBufferPacking`, plus Tiefe) → `deferredLighting` (liest G-Buffer und Tiefe, rekonstruiert die Position, beleuchtet mit `PbrLighting`); • gemeinsam: `forwardTransparent` (separater Forward-Pass für Transparenzen über dem opaken Bild, mit Tiefentest gegen dieselbe Tiefe) → `tonemap` (schreibt den importierten Backbuffer). Ein Wechsel des Pfads erzeugt einen neuen Plan über denselben Graphen-Baukasten — Ziele, Backbuffer und alle Pässe ab dem opaken HDR-Bild bleiben identisch. Die Planung ist headless; die GL-Ausführung übernimmt `DeferredHybridRenderer` über die Pass-Callbacks.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PASS_LIGHT_CULLING` | `String` | `"lightCulling"` | Pass-Name: Clustered-Light-Culling. |
| `PASS_FORWARD_OPAQUE` | `String` | `"forwardPlusOpaque"` | Pass-Name: opaker Forward+-Pass. |
| `PASS_GBUFFER` | `String` | `"gbuffer"` | Pass-Name: G-Buffer-Pass. |
| `PASS_DEFERRED_LIGHTING` | `String` | `"deferredLighting"` | Pass-Name: Deferred-Beleuchtung. |
| `PASS_TRANSPARENT` | `String` | `"forwardTransparent"` | Pass-Name: Forward-Pass für Transparenzen. |
| `PASS_TONEMAP` | `String` | `"tonemap"` | Pass-Name: Tonemapping in den Backbuffer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameGraph3D.Compiled plan(DeferredHybridPath.RenderPath path, int width, int height, Function<String, FrameGraph2D.PassExecutor> executors, Set<GpuTextureFormat> device)` | Plant und kompiliert den Render-Graphen eines Pfads. | `path`: Beleuchtungspfad<br>`width`: Breite der Ziele<br>`height`: Höhe der Ziele<br>`executors`: liefert je Pass-Name den Callback<br>`device`: vom Gerät unterstützte Formate | kompilierter Plan | `IllegalStateException`: wenn das Gerät kein passendes Format anbietet |

## `DeferredHybridPath.RenderPath`

```text
static final enum DeferredHybridPath.RenderPath
```

Auswahl des Beleuchtungspfads.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FORWARD_PLUS` | Clustered Forward+ für alles. |
| `DEFERRED_HYBRID` | G-Buffer + Deferred-Beleuchtung für Opakes, Forward für Transparenzen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeferredHybridPath.RenderPath[] values()` | – | – | – | – |
| `static DeferredHybridPath.RenderPath valueOf(String name)` | – | `name` | – | – |

## `DeferredHybridRenderer`

```text
final class DeferredHybridRenderer implements AutoCloseable
```

GL-4.1-Ausführung der beiden Beleuchtungspfade von `DeferredHybridPath` (`#1631`): Clustered Forward+ und Deferred-Hybrid (drei G-Buffer-Ziele `RGB10_A2`/`RGBA16F`/`RGBA16F` plus Tiefe, separater Forward-Pass für Transparenzen). Beide Pfade nutzen `PbrLighting#GLSL`, dieselben Lichter (`ClusteredForwardPlus`-Cluster, Texture-Buffer wie in `ClusteredForwardPlusRenderer`) und denselben Transparenz- und Tonemapping-Pass; die Pass-Callbacks (`executors`) werden vom Render-Graph aufgerufen. Geometrie: View-Space-Vertices mit `{@value #FLOATS_PER_VERTEX}` Floats (`pos(3), normal(3), albedo(3), roughness/metallic/ao(3), emissive(3)`), Dreiecksindizes. Projektion: perspektivisch mit klassischer Tiefe (`[-1, 1]`, symmetrisches Frustum). Benötigt einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLOATS_PER_VERTEX` | `int` | `15` | Floats je Vertex. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeferredHybridRenderer(int width, int height)` | Legt Ziele, Shader und Puffer an. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOpaqueMesh(float[] vertices, int[] indices)` | Setzt die opake Geometrie. | `vertices`: View-Space-Vertices (`{@value #FLOATS_PER_VERTEX}` Floats je Vertex)<br>`indices`: Dreiecksindizes | – | – |
| `void setTransparentMesh(float[] vertices, int[] indices, float alpha)` | Setzt die transparente Geometrie (wird im Forward-Pass über das opake Bild geblendet; Rückseiten werden verworfen, die Vorderseiten haben Gegenuhrzeigersinn-Windung). | `vertices`: View-Space-Vertices (`{@value #FLOATS_PER_VERTEX}` Floats je Vertex)<br>`indices`: Dreiecksindizes<br>`alpha`: Deckkraft `0..1` | – | – |
| `void setLights(ClusteredForwardPlus lights)` | Setzt das Lichtgitter; `lightCulling` baut es und lädt es in die Texture-Buffer. | `lights`: Lichtgitter mit eingetragenen Lichtern | – | – |
| `int hdrTexture()` | Liefert die HDR-Textur (nach `forwardTransparent` das fertige HDR-Bild). | – | GL-Textur-ID (`RGBA16F`) | – |
| `int[] gbufferTextures()` | Liefert die Texturen des G-Buffers. | – | `RT0, RT1, RT2` | – |
| `int depthTexture()` | Liefert die Tiefentextur. | – | GL-Textur-ID (`DEPTH_COMPONENT32F`) | – |
| `Function<String, FrameGraph2D.PassExecutor> executors(float[] projectionMatrix, int target)` | Erzeugt die Pass-Callbacks für `DeferredHybridPath#plan`; sie rendern mit der angegebenen Projektion und schreiben das tonemappte Bild in das Ziel-FBO. | `projectionMatrix`: Projektionsmatrix (16 Floats, spaltenweise, symmetrisches Frustum)<br>`target`: Ziel-FBO (`RGBA8`, gleiche Größe) | Callback-Zuordnung nach Pass-Name | – |
| `void close()` | – | – | – | – |

## `DepthNormalOutlinePass`

```text
final class DepthNormalOutlinePass implements AutoCloseable
```

Tuschelinien konstanter Pixelbreite per Sobel-Kantenerkennung auf linearer Tiefe und Normalen (`#1737`). Eingabe ist eine Textur mit Normale in RGB und linearer Tiefe in A.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DepthNormalOutlinePass()` | Übersetzt den Shader; braucht einen aktiven GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int normalDepth, int color, int lineWidth, int targetFbo, int width, int height)` | Zeichnet die Linien über das Farbbild. | `normalDepth`: Normale und lineare Tiefe<br>`color`: Farbbild<br>`lineWidth`: Breite in Pixeln, 1 bis 3<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `DepthPeelingPass`

```text
final class DepthPeelingPass implements AutoCloseable
```

Depth-Peeling für halbtransparente 2D-Layer zwischen 3D-Geometrie (`#1671`): Jede Runde hält die vorderste noch nicht verarbeitete Schicht vor der opaken Tiefe fest; die Schichten werden von vorn nach hinten über das opake Bild komponiert, unabhängig von der Zeichenreihenfolge. Der Fragment-Shader der transparenten Geometrie bindet `GLSL` ein, ruft zuerst `peel()` auf und gibt premultiplied Alpha aus.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PEEL_UNIT` | `int` | `6` | Textureinheit der vorherigen Peel-Tiefe (`uPeelDepth`). |
| `OPAQUE_UNIT` | `int` | `7` | Textureinheit der opaken Tiefe (`uOpaqueDepth`). |
| `GLSL` | `String` | `"uniform sampler2D uPeelDepth; uniform sampler2D uOpaqueDepth; void peel() { ivec2 px = ivec2(gl_FragCoord.xy); if (gl_FragCoord.z <= texelFetch(uPeelDepth, px, 0).r + 1e-6 \|\| gl_FragCoord.z >= texelFetch(uOpaqueDepth, px, 0).r) { discard; } } "` | GLSL-Baustein `void peel()`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DepthPeelingPass(int width, int height, int layers)` | Legt die Ziele an. | `width`: Breite<br>`height`: Höhe<br>`layers`: Anzahl der Peel-Runden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int targetFbo, int opaqueDepth, Runnable transparent)` | Komponiert die transparente Geometrie in das Ziel, das bereits die opake Farbe enthält. | `targetFbo`: Ziel<br>`opaqueDepth`: Tiefentextur der opaken Geometrie<br>`transparent`: zeichnet alle transparenten Objekte mit ihrem eigenen Programm | – | – |
| `void close()` | – | – | – | – |

## `DeviceAddressBuffer`

```text
final class DeviceAddressBuffer
```

Buffer mit 64-Bit-Geräteadresse (`#4649`, `VK_KHR_buffer_device_address`): Shader lesen Vertex-, Instanz- und Materialdaten über Zeiger (Vertex-Pulling) statt über Vertex-Input-Bindings. Die Adresse wird von `DeviceAddressSpace` vergeben; ohne echtes Vulkan liegt der Inhalt in einem Java-`ByteBuffer`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long address()` | Liefert die 64-Bit-Geräteadresse (`vkGetBufferDeviceAddress`). | – | Adresse des ersten Bytes | – |
| `int size()` | Liefert die Größe in Bytes. | – | Größe | – |
| `ByteBuffer data()` | Liefert den Inhalt (Little Endian, absolute Zugriffe verwenden). | – | Puffer | – |
| `void putFloats(int byteOffset, float... values)` | Schreibt Floats ab einem Byte-Offset. | `byteOffset`: Offset<br>`values`: Werte | – | – |
| `void putInts(int byteOffset, int... values)` | Schreibt Ints ab einem Byte-Offset. | `byteOffset`: Offset<br>`values`: Werte | – | – |

## `DeviceAddressSpace`

```text
final class DeviceAddressSpace
```

Simulierter GPU-Adressraum (`#4649`): vergibt 64-Bit-Adressen für `DeviceAddressBuffer` und löst Zeigerzugriffe auf, wie es die GPU bei `buffer_reference`-Zugriffen täte. Erfordert das aktivierte Merkmal `VulkanFeature#BUFFER_DEVICE_ADDRESS`. Es ist kein echtes Vulkan beteiligt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASE_ADDRESS` | `long` | `4294967296` | Erste vergebene Adresse; bewusst oberhalb von 32 Bit, damit Zeiger wirklich 64 Bit breit sein müssen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceAddressSpace(VulkanDevice device)` | Erzeugt den Adressraum für ein Gerät. | `device`: Gerät | `IllegalStateException`: wenn `bufferDeviceAddress` nicht aktiviert ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DeviceAddressBuffer allocate(int size)` | Legt einen Buffer mit eigener Adresse an. | `size`: Größe in Bytes (&gt; 0) | Buffer | – |
| `void free(DeviceAddressBuffer buffer)` | Gibt einen Buffer frei; seine Adresse wird danach ungültig. | `buffer`: Buffer | – | – |
| `float loadFloat(long address)` | Liest einen Float über eine Geräteadresse. | `address`: 64-Bit-Adresse | Wert | `IllegalArgumentException`: bei ungültiger Adresse |
| `int loadInt(long address)` | Liest einen Int über eine Geräteadresse. | `address`: 64-Bit-Adresse | Wert | `IllegalArgumentException`: bei ungültiger Adresse |
| `int liveBufferCount()` | Zahl lebender Buffer. | – | Anzahl | – |

## `DeviceLostHandler`

```text
final class DeviceLostHandler
```

Device-Lost-Erkennung und Recovery (`#4648`): Fängt `VK_ERROR_DEVICE_LOST` während eines Frames, schreibt einen `DeviceLostReport` mit dem letzten Pass-Namen (aus dem `BreadcrumbTrail`) in das Crash-Verzeichnis und versucht erst eine Neuinitialisierung des Renderers, danach den OpenGL-Rückfall.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceLostHandler(Path crashDirectory, BreadcrumbTrail trail, DeviceLostHandler.RendererControl control, int maxRestartAttempts)` | Erzeugt den Handler. | `crashDirectory`: Verzeichnis für Reports<br>`trail`: Breadcrumb-Marker der Pässe<br>`control`: Renderer-Steuerung<br>`maxRestartAttempts`: Zahl der Neuinitialisierungsversuche vor dem GL-Fallback (mindestens 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isDeviceLost(Throwable error)` | Prüft, ob eine Ausnahme einem `VK_ERROR_DEVICE_LOST` entspricht. | `error`: Ausnahme | `true` bei Geräteverlust (auch als Ursache verschachtelt) | – |
| `DeviceLostHandler.Outcome runFrame(Runnable frame)` | Führt einen Frame aus und behandelt einen Geräteverlust. | `frame`: Frame-Arbeit (die Pässe schreiben Marker in den Trail) | Ergebnis; andere Ausnahmen als Geräteverlust werden weitergereicht | – |

## `DeviceLostHandler.Outcome`

```text
static final record DeviceLostHandler.Outcome
```

Ergebnis eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `status` | `DeviceLostHandler.Status` | Status |
| `report` | `DeviceLostReport` | Report oder `null` bei `Status#OK` |
| `reportFile` | `Path` | geschriebene Report-Datei oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Outcome(DeviceLostHandler.Status status, DeviceLostReport report, Path reportFile)` | – | `status`<br>`report`<br>`reportFile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DeviceLostHandler.Status status()` | – | – | – | – |
| `DeviceLostReport report()` | – | – | – | – |
| `Path reportFile()` | – | – | – | – |

## `DeviceLostHandler.RendererControl`

```text
static interface DeviceLostHandler.RendererControl
```

Steuerung des Renderers für die Wiederherstellung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reinitialize()` | Zerstört das verlorene Gerät und baut Instanz, Gerät und Ressourcen neu auf. | – | – | `VulkanDriver.VulkanException`: wenn das Gerät weiterhin nicht nutzbar ist |
| `boolean activateGlFallback()` | Schaltet auf den OpenGL-Renderer um. | – | `true`, wenn ein Fallback verfügbar ist und aktiviert wurde | – |

## `DeviceLostHandler.Status`

```text
static final enum DeviceLostHandler.Status
```

Ergebnisstatus eines Frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Frame lief fehlerfrei. |
| `RESTARTED` | Gerät verloren, Renderer wurde neu initialisiert. |
| `GL_FALLBACK` | Gerät verloren, Neuinitialisierung scheiterte, OpenGL-Rückfall aktiv. |
| `FAILED` | Gerät verloren und keine Wiederherstellung möglich. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceLostHandler.Status[] values()` | – | – | – | – |
| `static DeviceLostHandler.Status valueOf(String name)` | – | `name` | – | – |

## `DeviceLostReport`

```text
final record DeviceLostReport
```

Crash-Report nach `VK_ERROR_DEVICE_LOST` (`#4648`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `Instant` | Zeitpunkt der Erkennung |
| `message` | `String` | Fehlermeldung des Treibers |
| `lastPass` | `String` | Pass, der beim Verlust lief (letzter Start-Marker ohne End-Marker), sonst der zuletzt beendete |
| `lastCompletedPass` | `String` | zuletzt abgeschlossener Pass oder `null` |
| `markerBackend` | `BreadcrumbTrail.Backend` | verwendete Marker-Quelle |
| `recentMarkers` | `List<String>` | letzte Marker, älteste zuerst |
| `recovery` | `String` | gewählte Wiederherstellung (`RESTART`, `GL_FALLBACK`, `NONE`) |
| `restartAttempts` | `int` | Zahl der Neuinitialisierungsversuche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceLostReport(Instant time, String message, String lastPass, String lastCompletedPass, BreadcrumbTrail.Backend markerBackend, List<String> recentMarkers, String recovery, int restartAttempts)` | – | `time`<br>`message`<br>`lastPass`<br>`lastCompletedPass`<br>`markerBackend`<br>`recentMarkers`<br>`recovery`<br>`restartAttempts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toText()` | Rendert den Report als Text. | – | mehrzeiliger Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant time()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String lastPass()` | – | – | – | – |
| `String lastCompletedPass()` | – | – | – | – |
| `BreadcrumbTrail.Backend markerBackend()` | – | – | – | – |
| `List<String> recentMarkers()` | – | – | – | – |
| `String recovery()` | – | – | – | – |
| `int restartAttempts()` | – | – | – | – |

## `DichromacySimulation`

```text
final class DichromacySimulation
```

Simulation von Protanopie, Deuteranopie und Tritanopie als Viewport-Referenz (Kapitel 4, `#1796`). Die Rechnung läuft im linearen RGB-Raum. Sie verwendet die 3x3-Matrizen von Machado, Oliveira und Fernandes (2009) mit Schweregrad 1.0. Jede Zeile summiert sich zu 1, daher bleiben Weiß und Grau erhalten. Die Matrizen sind eine Abweichung von der Vorgabe Brettel/Viénot: Die Brettel-Halbebenen für Tritanopie und die Viénot-LMS-Koeffizienten sind nicht offline gegen eine Referenz geprüft worden. Die Simulation dient nur der Anzeige im Viewport. Export-Pfade rufen sie nicht auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int simulate(int argb, DichromacySimulation.Type type)` | Simuliert eine ARGB-Farbe; Alpha bleibt erhalten. | `argb`: ARGB-Farbe mit geradem (nicht vormultipliziertem) Alpha<br>`type`: Simulationsmodus | simulierte ARGB-Farbe | – |
| `static double[] simulateLinear(double r, double g, double b, DichromacySimulation.Type type)` | Simuliert eine lineare RGB-Farbe mit Werten im Bereich 0 bis 1. | `r`: Rot, linear<br>`g`: Grün, linear<br>`b`: Blau, linear<br>`type`: Simulationsmodus | simulierte Farbe als `{r, g, b}`, auf 0 bis 1 begrenzt | – |

## `DichromacySimulation.Type`

```text
static final enum DichromacySimulation.Type
```

Simulationsmodus. `NONE` lässt Farben unverändert.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Simulation. |
| `PROTANOPIA` | Rotblindheit (L-Zapfen fehlen). |
| `DEUTERANOPIA` | Grünblindheit (M-Zapfen fehlen). |
| `TRITANOPIA` | Blaublindheit (S-Zapfen fehlen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DichromacySimulation.Type[] values()` | – | – | – | – |
| `static DichromacySimulation.Type valueOf(String name)` | – | `name` | – | – |

## `DiffShaderOptimizer`

```text
final class DiffShaderOptimizer
```

Differenzierbarer Post-FX-Optimierer (`#1608`): passt Verstärkung (Gain) und Helligkeits-Offset (Bias) eines Post-FX-Schritts per Gradientenabstieg so an ein Zielbild an, dass der mittlere quadratische Fehler (L2) unter `TARGET_LOSS` fällt. Das Modell ist `gain * source + bias`. Die Klasse ist CPU-seitig und nicht an den Shader-Pfad angebunden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_ITERATIONS` | `int` | `200` | Maximale Anzahl Gradientenschritte. |
| `TARGET_LOSS` | `double` | `0.01` | Zielwert des mittleren quadratischen Fehlers. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiffShaderOptimizer(double[] source, double[] target, double learningRate)` | Erstellt den Optimierer. | `source`: Eingangsbild (Pixelwerte), Länge &gt; 0<br>`target`: Zielbild gleicher Länge<br>`learningRate`: Schrittweite in (0, 0.8) | `IllegalArgumentException`: bei ungleichen oder leeren Bildern oder ungültiger Schrittweite |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double loss()` | Mittlerer quadratischer Fehler des aktuellen Modells gegen das Zielbild. | – | L2-Fehler je Pixel | – |
| `DiffShaderOptimizer.Result optimize()` | Führt den Gradientenabstieg aus, bis das Ziel erreicht oder `MAX_ITERATIONS` erschöpft ist. | – | Ergebnis mit Parametern, Fehler und Iterationszahl | – |

## `DiffShaderOptimizer.Result`

```text
static final record DiffShaderOptimizer.Result
```

Ergebnis der Optimierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gain` | `double` | gefundene Verstärkung |
| `bias` | `double` | gefundener Helligkeits-Offset |
| `loss` | `double` | mittlerer quadratischer Fehler nach der Optimierung |
| `iterations` | `int` | benötigte Gradientenschritte |
| `converged` | `boolean` | true, wenn `loss < TARGET_LOSS` erreicht wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(double gain, double bias, double loss, int iterations, boolean converged)` | – | `gain`<br>`bias`<br>`loss`<br>`iterations`<br>`converged` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double gain()` | – | – | – | – |
| `double bias()` | – | – | – | – |
| `double loss()` | – | – | – | – |
| `int iterations()` | – | – | – | – |
| `boolean converged()` | – | – | – | – |
