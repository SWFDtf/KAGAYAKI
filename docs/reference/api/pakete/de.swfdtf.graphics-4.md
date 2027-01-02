# `de.swfdtf.graphics`: DeferredHybridPath bis FootPlanting2D.Pose

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `DioramaTurntable`

```text
final class DioramaTurntable
```

Framing, Turntable-Position und Drei-Punkt-Licht für eine Diorama-Ansicht (`#1763`). Das Framing nutzt die Bounding-Sphere des Props. Der Abstand ist `r / sin(θ)`, mit `θ` als halbem kleineren Blickwinkel. Damit füllt die Sphere die Bildbreite oder -höhe unabhängig von ihrer Größe. Der Turntable dreht die Kamera um den Mittelpunkt der Sphere, nicht um den Ursprung des Meshes. Das Drei-Punkt-Licht besteht aus Key, Fill und Rim. Der Renderer-Anschluss fehlt in diesem Paket.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILL_RATIO` | `double` | `0.5` | Verhältnis Fill zu Key. |
| `RIM_RATIO` | `double` | `0.8` | Intensität des Rimlichts relativ zum Key. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double framingDistance(double radius, double fovYRadians, double aspect, double margin)` | Kameraabstand, bei dem die Bounding-Sphere den kleineren Blickwinkel genau ausfüllt. | `radius`: Radius der Bounding-Sphere in Metern, größer 0<br>`fovYRadians`: vertikaler Blickwinkel in Radiant, zwischen 0 und π<br>`aspect`: Breite zu Höhe, größer 0<br>`margin`: Randfaktor: 1 füllt den Rahmen genau aus, größer als 1 lässt Rand | Abstand in Metern | – |
| `static Vec3 cameraOnTurntable(Vec3 center, double distance, double yaw, double pitch)` | Kameraposition auf der Turntable-Bahn um den Mittelpunkt der Sphere. | `center`: Mittelpunkt der Sphere<br>`distance`: Abstand zum Mittelpunkt<br>`yaw`: Drehung um die Hochachse in Radiant<br>`pitch`: Neigung in Radiant, zwischen `-π/2` und `π/2` | Kameraposition | – |
| `static DioramaTurntable.Light[] threePointRig()` | Drei-Punkt-Licht: Key vorne oben links, Fill vorne rechts, Rim hinten oben. | – | Lichter in der Reihenfolge Key, Fill, Rim | – |

## `DioramaTurntable.Light`

```text
static final record DioramaTurntable.Light
```

Richtung und relative Intensität eines Lichts im Drei-Punkt-Rig.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `direction` | `Vec3` | Richtung vom Objekt zur Lichtquelle, normiert |
| `intensity` | `double` | relative Intensität, Key ist 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(Vec3 direction, double intensity)` | – | `direction`<br>`intensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 direction()` | – | – | – | – |
| `double intensity()` | – | – | – | – |

## `DirectionalSpriteSelector`

```text
final class DirectionalSpriteSelector
```

Wählt für 2.5D-Figuren die passende Zeichnungsrichtung eines 8er- oder 16er-Sheets (`#1720`). Index `0` ist die Frontansicht; die Indizes zählen mit wachsendem Winkel `Azimut(Kamera) − Blickrichtung(Figur)`. Gewechselt wird exakt an der Sektorgrenze (bei 8 Richtungen ±22,5°). Nur die Rückkehr in den gerade verlassenen Sektor verlangt zusätzlich den Hysterese-Puffer, damit Zittern an der Grenze nicht flackert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DirectionalSpriteSelector(int directions, double hysteresisDegrees)` | Erzeugt eine Auswahl für eine Figur. | `directions`: Anzahl Richtungen, 8 oder 16<br>`hysteresisDegrees`: Puffer in Grad, kleiner als die halbe Sektorbreite | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int select(double facingDegrees, double figureX, double figureZ, double cameraX, double cameraZ)` | Wählt den Sektor aus Figuren- und Kameraposition in der XZ-Ebene. | `facingDegrees`: Blickrichtung der Figur als Azimut `atan2(x, z)` in Grad<br>`figureX`: Figur X<br>`figureZ`: Figur Z<br>`cameraX`: Kamera X<br>`cameraZ`: Kamera Z | Sprite-Richtung `0 .. directions−1` | – |
| `int selectAngle(double relativeDegrees)` | Wählt den Sektor aus dem relativen Winkel. | `relativeDegrees`: Kamerawinkel relativ zur Blickrichtung | Sprite-Richtung `0 .. directions−1` | – |

## `DistanceMatcher`

```text
final class DistanceMatcher
```

Distance-Matching für Start- und Stopp-Clips (`#4856`). Extrahiert aus dem Root-Bone eines `ClipAsset`s die kumulative horizontale zurückgelegte Strecke je Frame und ordnet einer Restdistanz (Stopp-Clip) bzw. einer bereits zurückgelegten Distanz (Start-Clip) per binärer Suche und linearer Interpolation exakt die passende Clip-Zeit zu.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DistanceMatcher(SkeletonAsset skeleton, ClipAsset clip, String rootBone)` | Erzeugt einen Distance-Matcher für den angegebenen Clip und Root-Bone. | `skeleton`: zugehöriges Skelett<br>`clip`: Start- oder Stopp-Clip<br>`rootBone`: Name des Root-Bones | `IllegalArgumentException`: bei unbekanntem Bone oder nicht passender Bone-Anzahl |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float totalDistance()` | Liefert die gesamte horizontale Distanz des Clips in Metern. | – | Gesamtdistanz | – |
| `float duration()` | Liefert die Clip-Dauer in Sekunden. | – | Dauer | – |
| `ClipAsset clip()` | Liefert den zugehörigen Clip. | – | Clip | – |
| `float travelledDistanceAt(float time)` | Liefert die bis zur gegebenen Clip-Zeit zurückgelegte horizontale Distanz. | `time`: Clip-Zeit in Sekunden | zurückgelegte Distanz in `[0, totalDistance]` | – |
| `float remainingDistanceAt(float time)` | Liefert die Restdistanz bis zum Clip-Ende zur gegebenen Clip-Zeit. | `time`: Clip-Zeit in Sekunden | Restdistanz in `[0, totalDistance]` | – |
| `float sampleTimeForRemainingDistance(float remainingDistance)` | Bestimmt die Clip-Zeit eines Stopp-Clips anhand der verbleibenden Distanz zum Haltepunkt. | `remainingDistance`: Restdistanz zum Zielpunkt in Metern | passende Clip-Zeit in `[0, duration]` | – |
| `float sampleTimeForTravelledDistance(float travelledDistance)` | Bestimmt die Clip-Zeit eines Start-Clips anhand der bereits zurückgelegten Distanz. | `travelledDistance`: zurückgelegte Distanz in Metern | passende Clip-Zeit in `[0, duration]` | – |
| `boolean hasReachedStop(float remainingDistance, float tolerance)` | Prüft, ob der Zielpunkt innerhalb der angegebenen Toleranz erreicht ist. | `remainingDistance`: Restdistanz in Metern<br>`tolerance`: Toleranz in Metern | `true`, falls `remainingDistance <= tolerance` | – |

## `DitheredLodCrossfade`

```text
final class DitheredLodCrossfade
```

Dithered Screen-Door LOD-Crossfade mit stochastischem Bayer-Discard (`#1641`). Im Übergangsband um eine LOD-Grenze werden beide benachbarten LOD-Stufen gezeichnet; jedes Fragment gehört genau einer Stufe: Die Stufe A (nah, wird ausgeblendet) behält ein Fragment, wenn der 4×4-Bayer-Schwellwert des Pixels `≥ t` ist, die Stufe B (fern, wird eingeblendet), wenn er `< t` ist. Die beiden Masken sind komplementär, es entsteht weder Doppel- noch Lochabdeckung, und weil nichts alpha-geblendet wird, gibt es keine Sortierfehler. Mit wachsendem `t` kippen die Pixel einzeln (nie alle gleichzeitig) von A auf B; die Silhouette wandert damit in bis zu 16 Stufen fließend statt in einem Sprung. Der Übergangsparameter `t` folgt der Kameradistanz: `select` bestimmt zu einer Distanz und den LOD-Grenzen die beteiligten Stufen und `t` (lineare Rampe über das Band `± bandHalfFraction` der Grenze). `FRAGMENT_GLSL` enthält denselben Test für den Fragment-Shader.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"const float BAYER4[16] = float[16](0.0, 8.0, 2.0, 10.0, 12.0, 4.0, 14.0, 6.0, 3.0, 11.0, 1.0, 9.0, 15.0, 7.0, 13.0, 5.0); bool ditherKeep(vec2 fragCoord, float t, bool isNear) { ivec2 p = ivec2(fragCoord) & 3; float thr = (BAYER4[p.y * 4 + p.x] + 0.5) / 16.0; return isNear ? thr >= t : thr < t; } "` | GLSL-Funktion `ditherKeep(fragCoord, t, isNear)`: `true`, wenn das Fragment bleiben soll. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double threshold(int x, int y)` | Liefert den Bayer-Schwellwert eines Pixels. | `x`: Pixel-X<br>`y`: Pixel-Y | Schwellwert in `(0, 1)`, gleichverteilt über die 16 Pixel einer 4×4-Kachel | – |
| `static boolean keepNear(int x, int y, double t)` | Entscheidet, ob ein Fragment der nahen Stufe bleibt. | `x`: Pixel-X<br>`y`: Pixel-Y<br>`t`: Übergang `0..1` | `true`, wenn behalten | – |
| `static boolean keepFar(int x, int y, double t)` | Entscheidet, ob ein Fragment der fernen Stufe bleibt (komplementär zu `keepNear`). | `x`: Pixel-X<br>`y`: Pixel-Y<br>`t`: Übergang `0..1` | `true`, wenn behalten | – |
| `static DitheredLodCrossfade.Selection select(double distance, double[] boundaries, double bandHalfFraction)` | Wählt zur Distanz die beteiligten LOD-Stufen. Stufe `i` gilt zwischen `boundaries[i−1]` und `boundaries[i]`; um jede Grenze `b` läuft das Band `[b·(1−f), b·(1+f)]` mit `f = bandHalfFraction`. | `distance`: Kameradistanz<br>`boundaries`: aufsteigende LOD-Grenzen (`n` Grenzen ergeben `n+1` Stufen)<br>`bandHalfFraction`: halbe Bandbreite relativ zur Grenze (`0 < f < 1`; Bänder dürfen sich nicht überlappen) | Auswahl | – |

## `DitheredLodCrossfade.Selection`

```text
static final record DitheredLodCrossfade.Selection
```

Auswahl der zu zeichnenden Stufen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lodA` | `int` | nähere (höher aufgelöste) Stufe |
| `lodB` | `int` | fernere Stufe (`= lodA`, wenn kein Übergang läuft) |
| `t` | `double` | Übergang `0` (nur A) bis `1` (nur B) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Selection(int lodA, int lodB, double t)` | – | `lodA`<br>`lodB`<br>`t` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean blending()` | Gibt an, ob gerade zwei Stufen überblendet werden. | – | `true` im Übergangsband | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lodA()` | – | – | – | – |
| `int lodB()` | – | – | – | – |
| `double t()` | – | – | – | – |

## `DollyCameraTracker`

```text
final class DollyCameraTracker
```

Auto-Dolly (`#1659`): projiziert eine Zielposition auf den nächstgelegenen Punkt eines 3D-Dolly-Splines. Nach der ersten (globalen) Suche wird nur in einem Fenster um die letzte Position gesucht, damit die Kamera in Kurven nicht auf einen anderen Ast springt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DollyCameraTracker(DollySpline spline, double pathOffset, Vec3 cameraOffset, double window)` | Erzeugt den Tracker. | `spline`: 3D-Schiene<br>`pathOffset`: Versatz entlang der Schiene (Bogenlänge; negativ = hinter dem Ziel)<br>`cameraOffset`: Weltversatz vom Schienenpunkt zur Kamera<br>`window`: halbes Suchfenster in Bogenlänge je Aktualisierung | `IllegalArgumentException`: bei nicht-3D-Spline oder nicht positivem Fenster |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance()` | Liefert die Bogenlänge des zuletzt projizierten Zielpunkts. | – | Bogenlänge; `NaN` vor der ersten Aktualisierung | – |
| `Vec3 update(Vec3 target)` | Projiziert das Ziel und liefert die Kameraposition. | `target`: Zielposition | Kameraposition auf der Schiene plus Versatz | – |

## `DollyTrack`

```text
final class DollyTrack
```

Kameraschiene mit Geschwindigkeitskurve und Roll-Winkel je Wegpunkt sowie gewichteten Blickziel-Keyframes (`#1729`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DollyTrack(List<DollyTrack.Waypoint> waypoints, List<DollyTrack.LookKey> keys)` | Baut die Schiene. | `waypoints`: mindestens 2 Wegpunkte<br>`keys`: Blickziele (leer = Fahrtrichtung) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double length()` | `{@return Gesamtlänge}` | – | – | – |
| `double distanceOfWaypoint(int index)` | Bogenlänge bis zu einem Wegpunkt. | `index`: Wegpunkt | Strecke | – |
| `double speedAt(double s)` | Tempo an einer Strecke. | `s`: Bogenlänge | Einheiten je Sekunde | – |
| `double advance(double s, double dt)` | Fährt die Schiene weiter. | `s`: bisherige Bogenlänge<br>`dt`: Zeitschritt | neue Bogenlänge, höchstens `length()` | – |
| `VirtualCamera.State stateAt(double s, double fovDegrees)` | Kamerazustand an einer Strecke. | `s`: Bogenlänge<br>`fovDegrees`: Öffnungswinkel | Zustand | – |
| `Vec3 lookDirection(double s)` | Blickrichtung an einer Strecke. | `s`: Bogenlänge | normierter Vektor | – |

## `DollyTrack.LookKey`

```text
static final record DollyTrack.LookKey
```

Blickziel-Keyframe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `waypoint` | `int` | Wegpunktindex |
| `target` | `Vec3` | Blickziel |
| `weight` | `double` | 0 = Blick in Fahrtrichtung, 1 = voll auf das Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LookKey(int waypoint, Vec3 target, double weight)` | – | `waypoint`<br>`target`<br>`weight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int waypoint()` | – | – | – | – |
| `Vec3 target()` | – | – | – | – |
| `double weight()` | – | – | – | – |

## `DollyTrack.Waypoint`

```text
static final record DollyTrack.Waypoint
```

Wegpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Position |
| `speed` | `double` | Tempo am Wegpunkt (Einheiten je Sekunde, größer 0) |
| `rollDegrees` | `double` | Dutch Angle |
| `speedCurve` | `DoubleUnaryOperator` | Verlauf 0..1 des Tempowechsels zum nächsten Wegpunkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Waypoint(Vec3 position, double speed, double rollDegrees, DoubleUnaryOperator speedCurve)` | – | `position`<br>`speed`<br>`rollDegrees`<br>`speedCurve` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `double speed()` | – | – | – | – |
| `double rollDegrees()` | – | – | – | – |
| `DoubleUnaryOperator speedCurve()` | – | – | – | – |

## `DqsSkinner`

```text
final class DqsSkinner
```

Dual-Quaternion-Skinning mit automatischem Fallback auf Linear-Blend-Skinning bei Skalierung (`#4866`). Nutzt `DualQuatSkinning` für volumenerhaltende Verformungen starrer Knochentransformationen. Sobald mindestens ein einflussgebender Bone eines Vertex eine nicht-uniforme oder von `1` abweichende Skalierung trägt, schaltet der Skinner für diesen Vertex automatisch auf Linear-Blend-Skinning (LBS) um.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DqsSkinner(SkeletonAsset skeleton, int vertexCount, int maxInfluences, float[] restPositions, int[] boneIndices, float[] boneWeights)` | Erzeugt einen Skinner für ein geskinntes Mesh. | `skeleton`: zugehöriges Skelett<br>`vertexCount`: Anzahl der Vertices (&ge; 1)<br>`maxInfluences`: maximale Bone-Einflüsse je Vertex (&ge; 1)<br>`restPositions`: Ruhepositionen (`vertexCount * 3`)<br>`boneIndices`: Bone-Indizes je Einfluss (`vertexCount * maxInfluences`)<br>`boneWeights`: Gewichte je Einfluss (`vertexCount * maxInfluences`) | `IllegalArgumentException`: bei inkonsistenten Array-Längen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int skin(PoseBuffer pose, int poseIndex, float[] outPositions)` | Skinnt alle Vertices in `outPositions` (Länge mindestens `vertexCount * 3`). | `pose`: aktuelle Pose<br>`poseIndex`: Pose-Index<br>`outPositions`: Ausgabepuffer für die deformierten Positionen | Anzahl der Vertices, die über den LBS-Fallback berechnet wurden | – |
| `int lastLbsFallbackCount()` | Liefert die Anzahl der Vertices im LBS-Fallback beim letzten `skin`-Aufruf. | – | Fallback-Anzahl | – |
| `int vertexCount()` | Liefert die Vertex-Anzahl. | – | Vertices | – |

## `DrsRenderTarget`

```text
final class DrsRenderTarget implements AutoCloseable
```

Natives Szenenziel für Dynamic Resolution (`#1731`): die Szene nutzt nur den skalierten Ausschnitt (keine Neuallokation), die UI wird danach unskaliert in das Ausgabeziel gezeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrsRenderTarget(int width, int height)` | Legt das Ziel in nativer Größe an. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginScene(PidResolutionController controller)` | Bindet das Szenenziel mit der Skalierung des Reglers. | `controller`: Regler | – | – |
| `void present(int targetFbo)` | Skaliert die Szene in das Ziel und lässt es für die UI mit nativem Viewport gebunden. | `targetFbo`: Ausgabeziel | – | – |
| `void close()` | – | – | – | – |

## `DualKawaseBlurPass`

```text
final class DualKawaseBlurPass implements AutoCloseable
```

Dual-Filter-Kawase-Weichzeichner für Bloom und Tiefenunschärfe (`#1494`): Downsample auf 1/4, 1/8 und 1/16, Upsample zurück auf 1/4 und bilineare Ausgabe in voller Auflösung. Die Reichweite beträgt rund 32 px.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DualKawaseBlurPass(int width, int height)` | Legt die Stufen an. | `width`: Breite der Quelle (mindestens 16)<br>`height`: Höhe der Quelle (mindestens 16) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int targetFbo)` | Weichzeichnet die ganze Quelle. | `sourceTexture`: Quelle mit `LINEAR`-Filter<br>`targetFbo`: Ziel in voller Größe | – | – |
| `void render(int sourceTexture, int targetFbo, int depthTexture, float focusDepth, float focusRange)` | Tiefenunschärfe: mischt je Pixel nach Abstand der Tiefe zur Fokusebene. | `sourceTexture`: Quelle mit `LINEAR`-Filter<br>`targetFbo`: Ziel in voller Größe<br>`depthTexture`: Tiefe im Rotkanal; `0` = alles weichzeichnen<br>`focusDepth`: Fokustiefe<br>`focusRange`: Tiefenabstand bis zur vollen Unschärfe | – | – |
| `void close()` | – | – | – | – |

## `DynamicRenderingEncoder`

```text
final class DynamicRenderingEncoder
```

Command-Encoder für Vulkan-1.3-Dynamic-Rendering ohne `VkRenderPass`/`VkFramebuffer` (`#4627`). Ein Pass eines kompilierten `FrameGraph3D` wird direkt in `vkCmdBeginRendering` übersetzt: die Color-/Depth-Attachments kommen aus den Pass-Deklarationen, die physischen Images aus dem Aliasing des Graphen, Load-/Store-Ops aus den Lebensdauern (`CLEAR` bei Clear-Wert, `DONT_CARE` beim ersten Schreiben eines transienten Targets, sonst `LOAD`; `STORE` nur, wenn ein späterer Pass liest oder das Target importiert ist). Die Barrieren des Graphen werden zu Sync2-Image-Barrieren (`vkCmdPipelineBarrier2`). Es gibt weder Render-Pass- noch Framebuffer-Objekte noch Caches dafür; Pipelines werden mit `VkPipelineRenderingCreateInfo` (nur Attachment-Formate) erzeugt. Die aufgezeichneten `Command`s sind backend-neutral; `replay` führt sie headless auf dem `SoftwareRasterizer` aus (Viewport-Y-Flip nach `VK_KHR_maintenance1`, Load/Store-Semantik). Ein natives Backend bildet jeden Befehl auf den gleichnamigen `vkCmd*`-Aufruf ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DynamicRenderingEncoder(FrameGraph3D.Compiled plan)` | Erzeugt einen Encoder für einen kompilierten Render-Graphen. | `plan`: kompilierter Graph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DynamicRenderingEncoder.RenderingInfo describe(String passName, int width, int height, Map<FrameGraph2D.ResourceHandle, DynamicRenderingEncoder.ClearValue> clears)` | Leitet die Rendering-Beschreibung eines Passes aus dem Graphen ab. | `passName`: Pass<br>`width`: Breite der Render-Area<br>`height`: Höhe der Render-Area<br>`clears`: Clear-Werte je Attachment (fehlend = kein Clear) | Beschreibung | `IllegalArgumentException`: bei unbekanntem/entferntem Pass oder Pass ohne Attachments |
| `DynamicRenderingEncoder beginRendering(String passName, int width, int height, Map<FrameGraph2D.ResourceHandle, DynamicRenderingEncoder.ClearValue> clears)` | Zeichnet die Barrieren des Passes und `vkCmdBeginRendering` auf. | `passName`: Pass<br>`width`: Breite der Render-Area<br>`height`: Höhe der Render-Area<br>`clears`: Clear-Werte je Attachment | dieser Encoder | `IllegalStateException`: wenn bereits ein Rendering läuft |
| `DynamicRenderingEncoder bindPipeline(long pipeline, RenderBlendMode blend)` | Bindet eine Pipeline (erzeugt mit `VkPipelineRenderingCreateInfo`, ohne Render-Pass). | `pipeline`: Pipeline-Handle<br>`blend`: Blend-Modus der Pipeline | dieser Encoder | – |
| `DynamicRenderingEncoder bindDescriptorHeap(BindlessDescriptorHeap heap, long set)` | Bindet das globale Bindless-Set — höchstens einmal je Command-Buffer; weitere Aufrufe sind No-ops. | `heap`: Heap<br>`set`: Set-Handle | dieser Encoder | – |
| `DynamicRenderingEncoder pushConstants(int... values)` | Schreibt Push-Constants. | `values`: 32-Bit-Werte | dieser Encoder | – |
| `DynamicRenderingEncoder setViewport(float x, float y, float width, float height)` | Setzt den Viewport (Vulkan-Konvention). | `x`: x<br>`y`: y<br>`width`: Breite<br>`height`: Höhe (negativ für Y-Flip) | dieser Encoder | – |
| `DynamicRenderingEncoder setScissor(int x, int y, int width, int height)` | Setzt das Scissor-Rechteck (Ursprung oben links). | `x`: x<br>`y`: y<br>`width`: Breite<br>`height`: Höhe | dieser Encoder | – |
| `DynamicRenderingEncoder clearAttachment(int attachment, DynamicRenderingEncoder.ClearValue value)` | Löscht ein Color-Attachment innerhalb des laufenden Renderings. | `attachment`: Attachment-Index<br>`value`: Clear-Wert | dieser Encoder | – |
| `DynamicRenderingEncoder draw(float[] vertices)` | Zeichnet Dreiecke. | `vertices`: Vertexdaten (`x, y, r, g, b, a` je Vertex) | dieser Encoder | `IllegalStateException`: ohne laufendes Rendering oder gebundene Pipeline |
| `DynamicRenderingEncoder endRendering()` | Beendet das laufende Rendering. | – | dieser Encoder | – |
| `List<DynamicRenderingEncoder.Command> commands()` | Aufgezeichnete Befehle. | – | unveränderliche Sicht | – |
| `int descriptorSetBinds()` | Anzahl der Bindungen des globalen Sets in diesem Command-Buffer. | – | `0` oder `1` | – |
| `static int replay(List<DynamicRenderingEncoder.Command> commands, Function<String, RenderTarget> images, SoftwareRasterizer rasterizer, BindlessDescriptorHeap heap)` | Führt aufgezeichnete Befehle headless aus. Gerastert wird in Color-Attachment 0; Clears und Load-/Store-Ops gelten für alle Color-Attachments (`DONT_CARE` hinterlässt erkennbaren Müll: Magenta). | `commands`: Befehle<br>`images`: Auflösung von Ressourcennamen auf Render-Targets<br>`rasterizer`: Rasterisierer<br>`heap`: Bindless-Heap zur Prüfung der Push-Constant-Handles je Draw, oder `null` | Anzahl ausgeführter Draws | `IllegalStateException`: bei veraltetem Bindless-Handle |

## `DynamicRenderingEncoder.AttachmentInfo`

```text
static final record DynamicRenderingEncoder.AttachmentInfo
```

Attachment-Beschreibung (`VkRenderingAttachmentInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resource` | `String` | virtuelles Target |
| `physicalImage` | `int` | physisches Image (`-1` = importiert) |
| `format` | `GpuTextureFormat` | Format |
| `layout` | `DynamicRenderingEncoder.ImageLayout` | Layout während des Renderns |
| `loadOp` | `DynamicRenderingEncoder.LoadOp` | Load-Op |
| `storeOp` | `DynamicRenderingEncoder.StoreOp` | Store-Op |
| `clearValue` | `DynamicRenderingEncoder.ClearValue` | Clear-Wert oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttachmentInfo(String resource, int physicalImage, GpuTextureFormat format, DynamicRenderingEncoder.ImageLayout layout, DynamicRenderingEncoder.LoadOp loadOp, DynamicRenderingEncoder.StoreOp storeOp, DynamicRenderingEncoder.ClearValue clearValue)` | – | `resource`<br>`physicalImage`<br>`format`<br>`layout`<br>`loadOp`<br>`storeOp`<br>`clearValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String resource()` | – | – | – | – |
| `int physicalImage()` | – | – | – | – |
| `GpuTextureFormat format()` | – | – | – | – |
| `DynamicRenderingEncoder.ImageLayout layout()` | – | – | – | – |
| `DynamicRenderingEncoder.LoadOp loadOp()` | – | – | – | – |
| `DynamicRenderingEncoder.StoreOp storeOp()` | – | – | – | – |
| `DynamicRenderingEncoder.ClearValue clearValue()` | – | – | – | – |

## `DynamicRenderingEncoder.BeginRendering`

```text
static final record DynamicRenderingEncoder.BeginRendering implements DynamicRenderingEncoder.Command
```

`vkCmdBeginRendering`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `info` | `DynamicRenderingEncoder.RenderingInfo` | Rendering-Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BeginRendering(DynamicRenderingEncoder.RenderingInfo info)` | – | `info` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DynamicRenderingEncoder.RenderingInfo info()` | – | – | – | – |

## `DynamicRenderingEncoder.BindDescriptorSet`

```text
static final record DynamicRenderingEncoder.BindDescriptorSet implements DynamicRenderingEncoder.Command
```

`vkCmdBindDescriptorSets` für das globale Bindless-Set.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `set` | `long` | Set-Handle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BindDescriptorSet(long set)` | – | `set` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long set()` | – | – | – | – |

## `DynamicRenderingEncoder.BindPipeline`

```text
static final record DynamicRenderingEncoder.BindPipeline implements DynamicRenderingEncoder.Command
```

`vkCmdBindPipeline` (Pipeline mit festem Blend-Zustand).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pipeline` | `long` | Pipeline-Handle |
| `blend` | `RenderBlendMode` | Blend-Modus der Pipeline |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BindPipeline(long pipeline, RenderBlendMode blend)` | – | `pipeline`<br>`blend` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long pipeline()` | – | – | – | – |
| `RenderBlendMode blend()` | – | – | – | – |

## `DynamicRenderingEncoder.ClearAttachment`

```text
static final record DynamicRenderingEncoder.ClearAttachment implements DynamicRenderingEncoder.Command
```

`vkCmdClearAttachments` über die ganze Render-Area.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `attachment` | `int` | Color-Attachment-Index |
| `value` | `DynamicRenderingEncoder.ClearValue` | Clear-Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClearAttachment(int attachment, DynamicRenderingEncoder.ClearValue value)` | – | `attachment`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int attachment()` | – | – | – | – |
| `DynamicRenderingEncoder.ClearValue value()` | – | – | – | – |

## `DynamicRenderingEncoder.ClearValue`

```text
static final record DynamicRenderingEncoder.ClearValue
```

Clear-Wert (`VkClearValue`); bei Depth-Attachments trägt `r` die Tiefe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `float` | Rot bzw. Tiefe |
| `g` | `float` | Grün |
| `b` | `float` | Blau |
| `a` | `float` | Alpha |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClearValue(float r, float g, float b, float a)` | – | `r`<br>`g`<br>`b`<br>`a` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float a()` | – | – | – | – |

## `DynamicRenderingEncoder.Command`

```text
static sealed interface DynamicRenderingEncoder.Command
```

Aufgezeichneter Befehl.

## `DynamicRenderingEncoder.Draw`

```text
static final record DynamicRenderingEncoder.Draw implements DynamicRenderingEncoder.Command
```

`vkCmdDraw` mit Vertexdaten im Format von `RenderCommandBuffer` (headless statt Vertex-Buffer).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | Vertexdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draw(float[] vertices)` | Kopiert die Vertexdaten. | `vertices`: Vertexdaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] vertices()` | Kopie der Vertexdaten. | – | Vertexdaten | – |
| `int vertexCount()` | Anzahl Vertices. | – | Vertices | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `DynamicRenderingEncoder.EndRendering`

```text
static final record DynamicRenderingEncoder.EndRendering implements DynamicRenderingEncoder.Command
```

`vkCmdEndRendering`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EndRendering()` | – | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |

## `DynamicRenderingEncoder.ImageBarrier`

```text
static final record DynamicRenderingEncoder.ImageBarrier implements DynamicRenderingEncoder.Command
```

Sync2-Image-Barriere.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resource` | `String` | Ressource |
| `oldLayout` | `DynamicRenderingEncoder.ImageLayout` | altes Layout |
| `newLayout` | `DynamicRenderingEncoder.ImageLayout` | neues Layout |
| `srcStages` | `long` | Quell-Stages |
| `dstStages` | `long` | Ziel-Stages |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImageBarrier(String resource, DynamicRenderingEncoder.ImageLayout oldLayout, DynamicRenderingEncoder.ImageLayout newLayout, long srcStages, long dstStages)` | – | `resource`<br>`oldLayout`<br>`newLayout`<br>`srcStages`<br>`dstStages` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String resource()` | – | – | – | – |
| `DynamicRenderingEncoder.ImageLayout oldLayout()` | – | – | – | – |
| `DynamicRenderingEncoder.ImageLayout newLayout()` | – | – | – | – |
| `long srcStages()` | – | – | – | – |
| `long dstStages()` | – | – | – | – |

## `DynamicRenderingEncoder.ImageLayout`

```text
static final enum DynamicRenderingEncoder.ImageLayout
```

`VkImageLayout`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDEFINED` | Undefiniert. |
| `COLOR_ATTACHMENT_OPTIMAL` | Color-Attachment. |
| `DEPTH_ATTACHMENT_OPTIMAL` | Depth-Attachment. |
| `SHADER_READ_ONLY_OPTIMAL` | Shader-Lesezugriff. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DynamicRenderingEncoder.ImageLayout[] values()` | – | – | – | – |
| `static DynamicRenderingEncoder.ImageLayout valueOf(String name)` | – | `name` | – | – |

## `DynamicRenderingEncoder.LoadOp`

```text
static final enum DynamicRenderingEncoder.LoadOp
```

`VkAttachmentLoadOp`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOAD` | Vorhandenen Inhalt laden. |
| `CLEAR` | Mit Clear-Wert löschen. |
| `DONT_CARE` | Inhalt undefiniert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DynamicRenderingEncoder.LoadOp[] values()` | – | – | – | – |
| `static DynamicRenderingEncoder.LoadOp valueOf(String name)` | – | `name` | – | – |

## `DynamicRenderingEncoder.PushConstants`

```text
static final record DynamicRenderingEncoder.PushConstants implements DynamicRenderingEncoder.Command
```

`vkCmdPushConstants`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `values` | `int[]` | 32-Bit-Werte (z. B. Bindless-Handles) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PushConstants(int[] values)` | Kopiert die Werte. | `values`: Werte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] values()` | Kopie der Werte. | – | Werte | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `DynamicRenderingEncoder.RenderingInfo`

```text
static final record DynamicRenderingEncoder.RenderingInfo
```

Rendering-Beschreibung (`VkRenderingInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pass` | `String` | Pass-Name |
| `width` | `int` | Breite der Render-Area |
| `height` | `int` | Höhe der Render-Area |
| `colorAttachments` | `List<DynamicRenderingEncoder.AttachmentInfo>` | Color-Attachments |
| `depthAttachment` | `DynamicRenderingEncoder.AttachmentInfo` | Depth-Attachment oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderingInfo(String pass, int width, int height, List<DynamicRenderingEncoder.AttachmentInfo> colorAttachments, DynamicRenderingEncoder.AttachmentInfo depthAttachment)` | Kopiert die Attachment-Liste. | `pass`: Pass-Name<br>`width`: Breite<br>`height`: Höhe<br>`colorAttachments`: Color-Attachments<br>`depthAttachment`: Depth-Attachment | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pass()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<DynamicRenderingEncoder.AttachmentInfo> colorAttachments()` | – | – | – | – |
| `DynamicRenderingEncoder.AttachmentInfo depthAttachment()` | – | – | – | – |

## `DynamicRenderingEncoder.SetScissor`

```text
static final record DynamicRenderingEncoder.SetScissor implements DynamicRenderingEncoder.Command
```

`vkCmdSetScissor` (Ursprung oben links).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | x |
| `y` | `int` | y |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SetScissor(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `DynamicRenderingEncoder.SetViewport`

```text
static final record DynamicRenderingEncoder.SetViewport implements DynamicRenderingEncoder.Command
```

`vkCmdSetViewport` in Vulkan-Konvention (Ursprung oben links; negative Höhe = Y-Flip).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | x |
| `y` | `float` | y |
| `width` | `float` | Breite |
| `height` | `float` | Höhe (negativ für GL-kompatible Y-Richtung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SetViewport(float x, float y, float width, float height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `DynamicRenderingEncoder.StoreOp`

```text
static final enum DynamicRenderingEncoder.StoreOp
```

`VkAttachmentStoreOp`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORE` | Ergebnis speichern. |
| `DONT_CARE` | Ergebnis verwerfen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DynamicRenderingEncoder.StoreOp[] values()` | – | – | – | – |
| `static DynamicRenderingEncoder.StoreOp valueOf(String name)` | – | `name` | – | – |

## `DynamicScalePass`

```text
final class DynamicScalePass
```

Dynamic-Resolution-Scaling des Szenen-FBOs (`#1503`) zwischen 50 % und 100 % mit Ziel-GPU-Zeit 15 ms. Die Regelung übernimmt `DynamicResolutionScaler`. Das FBO wird einmal in voller Größe angelegt, nur der Viewport ändert sich; UI wird nach `GlPass#present` nativ gezeichnet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGET_NANOS` | `long` | `15000000` | Ziel-GPU-Zeit (15 ms). |
| `MIN_SCALE` | `float` | `0.5` | Untergrenze des linearen Faktors. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DynamicScalePass(int nativeWidth, int nativeHeight)` | Erzeugt den Regler. | `nativeWidth`: native Breite<br>`nativeHeight`: native Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float onFrameTime(long gpuNanos)` | Meldet die GPU-Zeit des letzten Bildes. | `gpuNanos`: GPU-Zeit | neuer Faktor | – |
| `int sceneWidth()` | Breite des Szenen-Viewports. | – | Pixel | – |
| `int sceneHeight()` | Höhe des Szenen-Viewports. | – | Pixel | – |

## `DynamicScalePass.GlPass`

```text
static final class DynamicScalePass.GlPass implements AutoCloseable
```

GL-Ziel des Passes (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(DynamicScalePass controller)` | Legt das Szenen-FBO in voller Größe an. | `controller`: Regler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginScene()` | Bindet das Szenen-FBO mit dem skalierten Viewport. | – | – | – |
| `void present(int targetFbo)` | Skaliert die Szene auf das native Ziel; danach ist das Ziel mit nativem Viewport für die UI gebunden. | `targetFbo`: Ziel | – | – |
| `void close()` | – | – | – | – |

## `DynamicTextureAtlas`

```text
final class DynamicTextureAtlas implements AutoCloseable
```

Dynamic shelf-packed RGBA8 premultiplied texture atlas for batching small sprites and UI icons into a single OpenGL `GL_TEXTURE_2D`, minimizing shader texture-bind switches. Stores premultiplied RGBA8 pixels on the CPU so regions can be packed, measured, and validated headlessly without an active OpenGL context, then uploaded via `uploadToOpenGl()` on demand.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_INITIAL_SIZE` | `int` | `512` | Default initial square dimension of the atlas texture in pixels. |
| `DEFAULT_MAX_SIZE` | `int` | `4096` | Default maximum square dimension supported when growing the atlas. |
| `DEFAULT_PADDING_PX` | `int` | `2` | Default gutter padding in pixels inserted between packed regions to prevent UV bleeding. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DynamicTextureAtlas()` | Creates a `DynamicTextureAtlas` with default initial size `{@value #DEFAULT_INITIAL_SIZE}`, maximum size `{@value #DEFAULT_MAX_SIZE}`, and `{@value #DEFAULT_PADDING_PX}`px gutter padding. | – | – |
| `DynamicTextureAtlas(int initialSize, int maxSize, int paddingPx)` | Creates a `DynamicTextureAtlas` with explicit capacity and gutter padding settings. | `initialSize`: initial atlas width and height in pixels (`> 0`)<br>`maxSize`: maximum atlas width and height in pixels (`>= initialSize`)<br>`paddingPx`: gutter padding in pixels between regions (`>= 0`) | `IllegalArgumentException`: if size constraints or padding are invalid |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DynamicTextureAtlas.AtlasRegion pack(String key, int width, int height, byte[] straightRgba)` | Packs straight RGBA8 pixels under `key` into the atlas, growing automatically if needed. If `key` has already been packed, returns the existing `AtlasRegion` cleanly. | `key`: unique non-blank sprite identifier<br>`width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`straightRgba`: tightly packed straight RGBA8 pixel bytes (`4 * width * height`) | packed `AtlasRegion` with normalized UVs | `IllegalArgumentException`: if arguments are invalid or the image exceeds `maxSize` |
| `DynamicTextureAtlas.AtlasRegion packFromFile(String key, Path imagePath)` | Decodes an image file via `TextureManager#readImageFileRgba` and packs it into the atlas. | `key`: unique region identifier (must not be null or blank)<br>`imagePath`: source PNG, JPEG, WebP, BMP, or TGA file path | packed `AtlasRegion` | – |
| `Optional<DynamicTextureAtlas.AtlasRegion> getRegion(String key)` | Looks up a previously packed region by key. | `key`: region identifier | matching `AtlasRegion`, or empty if not present | – |
| `boolean contains(String key)` | Returns whether `key` is packed inside this atlas. | `key`: region identifier | `true` if `key` is present | – |
| `DynamicTextureAtlas.BatchStats computeBatchStats(List<String> drawKeys)` | Computes texture-bind batching statistics for an ordered draw sequence of region keys. | `drawKeys`: ordered list of region keys queued for drawing | `BatchStats` quantifying bind reduction from atlas batching | – |
| `void uploadToOpenGl()` | Uploads or refreshes the CPU-side premultiplied RGBA8 atlas onto the active OpenGL context. | – | – | – |
| `List<DynamicTextureAtlas.AtlasRegion> regions()` | Alle gepackten Regionen (`#1993`). | – | Regionen | – |
| `int getRegionCount()` | Returns the number of regions currently packed in this atlas. | – | packed region count | – |
| `int getAtlasWidth()` | Returns current atlas width in pixels. | – | atlas width in pixels | – |
| `int getAtlasHeight()` | Returns current atlas height in pixels. | – | atlas height in pixels | – |
| `int getGlTextureId()` | Returns the OpenGL texture ID, or `0` if not uploaded. | – | OpenGL texture handle or `0` | – |
| `boolean isDirty()` | Returns whether CPU pixel changes still need GPU upload. | – | `true` if dirty | – |
| `byte[] getAtlasRgbaCopy()` | Returns a defensive copy of the premultiplied RGBA8 backing buffer. | – | copy of backing RGBA8 pixel bytes | – |
| `static DynamicTextureAtlas.TrimmedRgba trimTransparentBorders(int width, int height, byte[] straightRgba)` | Trims fully transparent borders (`alpha == 0`) from an RGBA8 sprite while preserving exact `(trimOffsetX, trimOffsetY)` so final rendered placement differs 0 px from the untrimmed source. | `width`: original width (`> 0`)<br>`height`: original height (`> 0`)<br>`straightRgba`: tightly packed RGBA8 buffer | `TrimmedRgba` preserving exact spatial offset | – |
| `void dispose()` | Releases OpenGL texture resources and clears packed regions. Safe to call repeatedly. | – | – | – |
| `void close()` | – | – | – | – |

## `DynamicTextureAtlas.AtlasRegion`

```text
static final record DynamicTextureAtlas.AtlasRegion
```

Immutable packed sprite region descriptor inside a `DynamicTextureAtlas`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `String` | unique asset/sprite key |
| `x` | `int` | packed top-left pixel X in the atlas |
| `y` | `int` | packed top-left pixel Y in the atlas |
| `width` | `int` | region width in pixels |
| `height` | `int` | region height in pixels |
| `uvRect` | `Rect2f` | normalized UV sub-rectangle `[u, v, uWidth, vHeight]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtlasRegion(String key, int x, int y, int width, int height, Rect2f uvRect)` | Validates non-null key, non-negative coordinates, and UV rectangle. | `key`<br>`x`<br>`y`<br>`width`<br>`height`<br>`uvRect` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String key()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `Rect2f uvRect()` | – | – | – | – |

## `DynamicTextureAtlas.BatchStats`

```text
static final record DynamicTextureAtlas.BatchStats
```

Aggregated draw-call batching telemetry comparing unbatched texture binds against atlas-batched draws.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `spriteCount` | `int` | number of sprites considered in the batch |
| `originalBindCount` | `int` | texture bind transitions required without atlas batching |
| `atlasBindCount` | `int` | texture bind transitions required when using the atlas |
| `bindReductionRatio` | `double` | fraction of texture binds eliminated in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BatchStats(int spriteCount, int originalBindCount, int atlasBindCount, double bindReductionRatio)` | – | `spriteCount`<br>`originalBindCount`<br>`atlasBindCount`<br>`bindReductionRatio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int spriteCount()` | – | – | – | – |
| `int originalBindCount()` | – | – | – | – |
| `int atlasBindCount()` | – | – | – | – |
| `double bindReductionRatio()` | – | – | – | – |

## `DynamicTextureAtlas.TrimmedRgba`

```text
static final record DynamicTextureAtlas.TrimmedRgba
```

Auto-cropped RGBA sprite buffer storing tight opaque bounds plus offsets relative to the original canvas so packed atlas quads render pixel-for-pixel aligned with untrimmed sprites while saving VRAM.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `originalWidth` | `int` | untrimmed image width in pixels |
| `originalHeight` | `int` | untrimmed image height in pixels |
| `trimOffsetX` | `int` | X pixel offset of trimmed box within original canvas |
| `trimOffsetY` | `int` | Y pixel offset of trimmed box within original canvas |
| `trimmedWidth` | `int` | trimmed box width (`>= 1`) |
| `trimmedHeight` | `int` | trimmed box height (`>= 1`) |
| `trimmedRgba` | `byte[]` | tightly packed straight RGBA8 pixels of size `trimmedWidth * trimmedHeight * 4` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrimmedRgba(int originalWidth, int originalHeight, int trimOffsetX, int trimOffsetY, int trimmedWidth, int trimmedHeight, byte[] trimmedRgba)` | – | `originalWidth`<br>`originalHeight`<br>`trimOffsetX`<br>`trimOffsetY`<br>`trimmedWidth`<br>`trimmedHeight`<br>`trimmedRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long savedBytes()` | Computes byte savings relative to the untrimmed RGBA buffer. | – | bytes saved by auto-cropping transparent margins | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int originalWidth()` | – | – | – | – |
| `int originalHeight()` | – | – | – | – |
| `int trimOffsetX()` | – | – | – | – |
| `int trimOffsetY()` | – | – | – | – |
| `int trimmedWidth()` | – | – | – | – |
| `int trimmedHeight()` | – | – | – | – |
| `byte[] trimmedRgba()` | – | – | – | – |

## `EmissiveMeshLightSampler`

```text
final class EmissiveMeshLightSampler
```

Emissive-Mesh-Licht-Sampler auf Basis einer Vose-Alias-Tabelle für Pfadtracing und ReSTIR (`#4712`). Gewichtet alle emittierenden Dreiecke eines Meshes nach ihrer abgestrahlten Gesamtleistung `Phi_i = pi * A_i * L_i`, baut daraus in `O(N)` eine Vose-Alias-Tabelle und sampelt Dreiecke sowie gleichverteilte Punkte auf dem gewählten Dreieck in `O(1)` samt exakter Flächen-PDF `areaPdf = (Phi_i / Phi_total) / A_i`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EmissiveMeshLightSampler build(List<EmissiveMeshLightSampler.EmissiveTriangle> inputTriangles)` | Baut einen `EmissiveMeshLightSampler` aus einer Liste emittierender Dreiecke. Degenerierte Dreiecke (Fläche `<= 0`) oder unbeleuchtete Dreiecke (Luminanz `<= 0`) werden verworfen. | `inputTriangles`: emittierende Dreiecke | aufgebauter Sampler mit Vose-Alias-Tabelle | `IllegalArgumentException`: wenn kein Dreieck positive Strahlungsleistung besitzt |
| `static EmissiveMeshLightSampler fromMesh(float[] positions, int[] indices, float er, float eg, float eb)` | Baut einen `EmissiveMeshLightSampler` aus Positions- und Indexarrays mit einheitlicher Emission. | `positions`: XYZ-Positionen (`vertexCount * 3`)<br>`indices`: Dreiecksindizes (durch 3 teilbar)<br>`er`: Strahldichte Rot<br>`eg`: Strahldichte Grün<br>`eb`: Strahldichte Blau | aufgebauter Sampler | – |
| `int triangleCount()` | Liefert die Anzahl der aktiven emittierenden Dreiecke. | – | Dreiecksanzahl | – |
| `double totalArea()` | Liefert die gesamte emittierende Oberfläche in `m^2`. | – | Gesamtfläche | – |
| `double totalRadiantPower()` | Liefert die gesamte abgestrahlte Luminanz-Leistung `sum(pi * A_i * L_i)`. | – | Gesamtleistung | – |
| `double[] totalRgbFlux()` | Liefert den gesamten abgestrahlten RGB-Strahlungsfluss `[Phi_R, Phi_G, Phi_B]`. | – | Kopie des RGB-Fluss-Tripels | – |
| `double triangleProbability(int triangleIndex)` | Liefert die analytische Auswahlwahrscheinlichkeit des angegebenen Dreiecks. | `triangleIndex`: Dreiecksindex | Auswahlwahrscheinlichkeit in `(0, 1]` | – |
| `EmissiveMeshLightSampler.LightSample sample(double uTriangle, double u1, double u2)` | Zieht in `O(1)` ein Dreieck aus der Alias-Tabelle und einen gleichverteilten Punkt darauf. | `uTriangle`: Zufallszahl in `[0, 1)` für die Dreieckswahl<br>`u1`: Zufallszahl in `[0, 1)` für baryzentrische Koordinate 1<br>`u2`: Zufallszahl in `[0, 1)` für baryzentrische Koordinate 2 | Oberflächensample samt exakter Flächen-PDF | – |

## `EmissiveMeshLightSampler.EmissiveTriangle`

```text
static final record EmissiveMeshLightSampler.EmissiveTriangle
```

Emittierendes Dreieck im Weltraum mit linearer Strahldichte `(er, eg, eb)` in `W/(sr·m^2)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x0` | `float` | Vertex 0 X |
| `y0` | `float` | Vertex 0 Y |
| `z0` | `float` | Vertex 0 Z |
| `x1` | `float` | Vertex 1 X |
| `y1` | `float` | Vertex 1 Y |
| `z1` | `float` | Vertex 1 Z |
| `x2` | `float` | Vertex 2 X |
| `y2` | `float` | Vertex 2 Y |
| `z2` | `float` | Vertex 2 Z |
| `er` | `float` | Emissions-Strahldichte Rot (`>= 0`) |
| `eg` | `float` | Emissions-Strahldichte Grün (`>= 0`) |
| `eb` | `float` | Emissions-Strahldichte Blau (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EmissiveTriangle(float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float er, float eg, float eb)` | Prüft nicht-negative Emissionswerte. | `x0`<br>`y0`<br>`z0`<br>`x1`<br>`y1`<br>`z1`<br>`x2`<br>`y2`<br>`z2`<br>`er`<br>`eg`<br>`eb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x0()` | – | – | – | – |
| `float y0()` | – | – | – | – |
| `float z0()` | – | – | – | – |
| `float x1()` | – | – | – | – |
| `float y1()` | – | – | – | – |
| `float z1()` | – | – | – | – |
| `float x2()` | – | – | – | – |
| `float y2()` | – | – | – | – |
| `float z2()` | – | – | – | – |
| `float er()` | – | – | – | – |
| `float eg()` | – | – | – | – |
| `float eb()` | – | – | – | – |

## `EmissiveMeshLightSampler.LightSample`

```text
static final record EmissiveMeshLightSampler.LightSample
```

Gezogenes Oberflächensample auf einem emittierenden Dreieck.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `triangleIndex` | `int` | Index des gezogenen Dreiecks im Sampler |
| `posX` | `double` | Sample-Position X |
| `posY` | `double` | Sample-Position Y |
| `posZ` | `double` | Sample-Position Z |
| `normalX` | `double` | normierte Dreiecksnormale X |
| `normalY` | `double` | normierte Dreiecksnormale Y |
| `normalZ` | `double` | normierte Dreiecksnormale Z |
| `er` | `float` | Strahldichte Rot |
| `eg` | `float` | Strahldichte Grün |
| `eb` | `float` | Strahldichte Blau |
| `areaPdf` | `double` | exakte Wahrscheinlichkeitsdichte je Flächeneinheit (`1 / m^2`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightSample(int triangleIndex, double posX, double posY, double posZ, double normalX, double normalY, double normalZ, float er, float eg, float eb, double areaPdf)` | – | `triangleIndex`<br>`posX`<br>`posY`<br>`posZ`<br>`normalX`<br>`normalY`<br>`normalZ`<br>`er`<br>`eg`<br>`eb`<br>`areaPdf` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int triangleIndex()` | – | – | – | – |
| `double posX()` | – | – | – | – |
| `double posY()` | – | – | – | – |
| `double posZ()` | – | – | – | – |
| `double normalX()` | – | – | – | – |
| `double normalY()` | – | – | – | – |
| `double normalZ()` | – | – | – | – |
| `float er()` | – | – | – | – |
| `float eg()` | – | – | – | – |
| `float eb()` | – | – | – | – |
| `double areaPdf()` | – | – | – | – |

## `EnvProbe2D`

```text
final class EnvProbe2D
```

Lokale 2D-Panorama-Probe für metallische und feuchte Highlights auf Sprites (`#1459`). Die Probe an der Position `(x, y, 0)` speichert ein equirektangulares HDR-Panorama (`u` = Azimut `atan2(y, x)`, `v` = Höhenwinkel zur Sprite-Normalen `+z`) der umgebenden Leuchtquellen. `reflect` spiegelt den Blick `(0,0,1)` an der Normalen und mischt die Proben abstandsgewichtet, damit die Reflexion von der Position abhängt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WIDTH` | `int` | `64` | Panoramabreite in Texeln. |
| `HEIGHT` | `int` | `32` | Panoramahöhe in Texeln. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uPanorama; uniform vec3 uNormal; uniform vec3 uTint; out vec4 fragColor; void main() { vec3 n = normalize(uNormal); vec3 r = 2.0 * n.z * n - vec3(0.0, 0.0, 1.0); ivec2 size = textureSize(uPanorama, 0); float x = (atan(r.y, r.x) / 6.28318530718 + 0.5) * float(size.x) - 0.5; float y = (asin(clamp(r.z, -1.0, 1.0)) / 3.14159265359 + 0.5) * float(size.y) - 0.5; int x0 = (int(floor(x)) + size.x) % size.x; int x1 = (x0 + 1) % size.x; int y0 = clamp(int(floor(y)), 0, size.y - 1); int y1 = clamp(int(floor(y)) + 1, 0, size.y - 1); vec2 f = vec2(x - floor(x), y - floor(y)); vec3 c = mix(mix(texelFetch(uPanorama, ivec2(x0, y0), 0).rgb, texelFetch(uPanorama, ivec2(x1, y0), 0).rgb, f.x), mix(texelFetch(uPanorama, ivec2(x0, y1), 0).rgb, texelFetch(uPanorama, ivec2(x1, y1), 0).rgb, f.x), f.y); fragColor = vec4(c * uTint, 1.0); } "` | GLSL-Reflexion einer Probe: Panorama als `RGB32F`/`RGBA32F`-Textur. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EnvProbe2D capture(double x, double y, List<EnvProbe2D.Emitter> emitters)` | Nimmt eine Probe auf. | `x`: Position x<br>`y`: Position y<br>`emitters`: Leuchtquellen | gefüllte Probe | – |
| `float[] panorama()` | Panorama zum Hochladen. | – | Kopie, `3 · WIDTH · HEIGHT` Floats | – |
| `float[] sample(double dx, double dy, double dz)` | Bilinear gefiltertes Panorama in einer Richtung. | `dx`: Richtung x<br>`dy`: Richtung y<br>`dz`: Richtung z (Einheitsvektor) | RGB | – |
| `static float[] reflect(List<EnvProbe2D> probes, double px, double py, double[] normal, float[] tint)` | Metallreflexion eines Sprite-Punkts aus mehreren Proben (Gewicht `1 / Abstand⁴`). | `probes`: Proben<br>`px`: Punkt x<br>`py`: Punkt y<br>`normal`: Einheitsnormale<br>`tint`: Metallfarbe (F0) | RGB | `IllegalArgumentException`: ohne Proben |

## `EnvProbe2D.Emitter`

```text
static final record EnvProbe2D.Emitter
```

Leuchtquelle (Neonröhre, Fackel) als Kugel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Welt x |
| `y` | `double` | Welt y |
| `z` | `double` | Höhe vor der Spielebene |
| `radius` | `double` | Kugelradius |
| `r` | `float` | Rot (HDR) |
| `g` | `float` | Grün |
| `b` | `float` | Blau |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Emitter(double x, double y, double z, double radius, float r, float g, float b)` | – | `x`<br>`y`<br>`z`<br>`radius`<br>`r`<br>`g`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |

## `EquirectCubeMapping`

```text
final class EquirectCubeMapping
```

Abbildung zwischen Equirectangular-Koordinaten (Panorama) und Richtungsvektoren (`#1762`). Die Koordinate `(u, v)` liegt in `[0, 1]²`, mit `u` für die Länge (0 ist −180°, 1 ist +180°) und `v` für die Breite (0 ist Zenit, 1 ist Nadir, 0,5 ist der Horizont). Die Richtung zeigt bei `u = 0,5` und `v = 0,5` nach `-z`, dem üblichen OpenGL-Vorwärts. Die Umrechnung zur Cubemap nutzt dieselben Richtungen. Der Import von `.hdr` über STB und der GPU-Shader sind nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] directionOf(double u, double v)` | Richtung zu einer Equirectangular-Koordinate. | `u`: Länge in `[0, 1]`<br>`v`: Breite in `[0, 1]` | Einheitsvektor `{x, y, z}` | – |
| `static double[] uvOf(double x, double y, double z)` | Equirectangular-Koordinate zu einer Richtung. | `x`: Richtungskomponente x<br>`y`: Richtungskomponente y<br>`z`: Richtungskomponente z | `{u, v}` in `[0, 1]²` | – |

## `EraseRevealCanvas`

```text
final class EraseRevealCanvas
```

CPU-Maske für Rubbel- und Wegwisch-Minispiele (`#1587`). Die Maske hält je Pixel einen Freilegungswert: `0` ist verdeckt, `255` freigelegt. Ein Pinselstrich legt alle Pixel innerhalb eines Kreises frei. Die Flächenabdeckung wird exakt als Anteil der freigelegten Pixel gezählt, ohne Rundung. Die Variante mit persistentem FBO und Compute-Reduktion braucht Compute-Shader (GL 4.3) und ist auf dem vorhandenen GL-4.1-Kontext nicht lauffähig; diese Klasse ist die CPU-Referenz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EraseRevealCanvas(int width, int height)` | Erzeugt eine vollständig verdeckte Maske. | `width`: Breite in Pixeln, positiv<br>`height`: Höhe in Pixeln, positiv | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void brush(double cx, double cy, double radius)` | Legt alle Pixel innerhalb eines Kreises frei. | `cx`: Mittelpunkt X in Pixeln<br>`cy`: Mittelpunkt Y in Pixeln<br>`radius`: Radius in Pixeln, nicht negativ | – | – |
| `double revealedPercent()` | Exakter Anteil der freigelegten Fläche. | – | Prozentwert `0.0..100.0`, ohne Rundung | – |
| `int valueAt(int x, int y)` | Freilegungswert eines Pixels. | `x`: X-Koordinate<br>`y`: Y-Koordinate | `0` verdeckt bis `255` freigelegt | – |

## `ExposureMonitor`

```text
final class ExposureMonitor
```

Histogramm, Falschfarben-Belichtung und Clipping-Erkennung für das Artist-Vorschaufenster (Kapitel 4, `#1778`). Arbeitet auf linearen Luminanzwerten vor dem Tone-Mapping, etwa aus einem RGBA16F-Puffer. Ein Wert von `1.0` entspricht 100 % IRE und gilt noch nicht als Clipping. Erst strikt darüber ist ein Pixel überbelichtet und wird leuchtend rot dargestellt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CLIP_LEVEL` | `float` | `1.0` | Schwelle für Weiß-Clipping in linearer Luminanz (100 % IRE). |
| `HISTOGRAM_BINS` | `int` | `101` | Anzahl der IRE-Histogrammklassen von 0 bis 100 Prozent. |
| `CLIP_ARGB` | `int` | `-57569` | Leuchtendes Rot für Weiß-Clipping (ARGB). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int falseColor(float linearLuminance)` | Falschfarbe für eine lineare Luminanz. Zonen: unter 5 % Violett (Schwarz-Clipping), bis 40 % Blau, bis 60 % Grün (mittleres Grau), bis 100 % Gelb (helle Lichter), darüber leuchtendes Rot. | `linearLuminance`: lineare Luminanz, 1.0 entspricht 100 % IRE | ARGB-Farbe | – |
| `static int[] histogram(float[] luminance)` | Histogramm in 101 IRE-Klassen. Werte über 100 % und NaN fallen nicht in die Klassen; Clipping zählt `clippedCount(float[])`. | `luminance`: lineare Luminanzwerte | Anzahl der Pixel je Klasse | – |
| `static int clippedCount(float[] luminance)` | Anzahl der Pixel strikt über `CLIP_LEVEL`. | `luminance`: lineare Luminanzwerte | Clipping-Pixel | – |

## `EyeGazeController`

```text
final class EyeGazeController
```

Prozedurale Augenbewegung mit Sakkaden, Fixationen, Lidmitnahme und Blinzeln (`#4870`). Erzeugt zufällige Blicksprünge (Sakkaden) zwischen Fixationsphasen, koppelt das obere Lid leicht an die vertikale Blickrichtung (Lidmitnahme) und löst Blinzelzyklen mit konfigurierbarem Mittelwert (Standard `4,0 s`) aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EyeGazeController(long seed)` | Erzeugt einen Controller mit Standardwerten (Mittelwert Blinzelintervall `4,0 s`, Streuung `0,8 s`). | `seed`: deterministischer RNG-Seed | – |
| `EyeGazeController(long seed, float meanBlinkInterval, float blinkStdDev, float blinkDuration, float maxSaccadeYawRad, float maxSaccadePitchRad, float lidFollowFactor)` | Erzeugt einen konfigurierbaren Augenbewegungs-Controller. | `seed`: deterministischer RNG-Seed<br>`meanBlinkInterval`: mittleres Blinzelintervall in Sekunden (&gt; 0)<br>`blinkStdDev`: Standardabweichung des Blinzelintervalls in Sekunden (&ge; 0)<br>`blinkDuration`: Dauer eines vollständigen Blinzelns in Sekunden (&gt; 0)<br>`maxSaccadeYawRad`: maximaler horizontaler Sakkadenwinkel in Radiant (&ge; 0)<br>`maxSaccadePitchRad`: maximaler vertikaler Sakkadenwinkel in Radiant (&ge; 0)<br>`lidFollowFactor`: Stärke der Lidmitnahme bei vertikaler Blickbewegung | `IllegalArgumentException`: bei ungültigen Zeit- oder Winkelwerten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(float dt)` | Schreitet Blinzel-, Sakkaden- und Lidmitnahme-Simulation um `dt` Sekunden fort. | `dt`: Zeitschritt in Sekunden (&ge; 0) | `true`, falls in diesem Schritt ein neues Blinzeln gestartet wurde | – |
| `float blinkClose()` | Liefert die aktuelle Augenschließung durch Blinzeln in `[0, 1]`. | – | `0` = offen, `1` = geschlossen | – |
| `float gazeYawRad()` | Liefert den horizontalen Blickwinkel (Sakkade) in Radiant. | – | Yaw in Radiant | – |
| `float gazePitchRad()` | Liefert den vertikalen Blickwinkel (Sakkade) in Radiant. | – | Pitch in Radiant | – |
| `float upperLidOffset()` | Liefert den vertikalen Versatz des oberen Augenlids (Lidmitnahme). | – | Lid-Versatz | – |

## `FabrikSolver2D`

```text
final class FabrikSolver2D
```

FABRIK-Solver (`#1044`) für offene und verzweigte 2D-Gelenkketten (Tentakel, Arme, Seile). Die Gelenke bilden einen Baum mit fester Wurzel (Gelenk 0); `parent[i] < i`. Segmentlängen ergeben sich aus der Startgeometrie und bleiben erhalten. Ziele liegen an Blättern (Endeffektoren). Jede Iteration besteht aus einem Backward-Pass (Blätter auf ihr Ziel, rückwärts zur Wurzel; an Verzweigungen wird der Mittelwert der Kandidaten genommen) und einem Forward-Pass (Wurzel zurück an die Basis, vorwärts zu den Blättern). Bei unverzweigten Ketten ohne Gelenkschranken ist die letzte Iteration des Budgets eine Rückfalllösung: konvergiert FABRIK bis dahin nicht (z. B. Ziele nahe der Wurzel oder an der Reichweitengrenze), wird die Kette als Kreisbogen analytisch auf das Ziel gelegt. Mit Gelenkschranken (`#1080`) klemmt der Forward-Pass jeden Winkel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FabrikSolver2D(double[] jointX, double[] jointY, int[] parent)` | Erzeugt einen Baum aus Gelenkpositionen. | `jointX`: Gelenk-X (Kopie)<br>`jointY`: Gelenk-Y (Kopie)<br>`parent`: Elternindex je Gelenk (`parent[0] = -1`, sonst `parent[i] < i`) | `IllegalArgumentException`: bei inkonsistenten Arrays oder Elternindizes |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FabrikSolver2D chain(double[] jointX, double[] jointY)` | Erzeugt eine offene Kette (Gelenk `i` hängt an `i - 1`). | `jointX`: Gelenk-X<br>`jointY`: Gelenk-Y | Solver | – |
| `void setTarget(int joint, double tx, double ty)` | Setzt das Ziel eines Endeffektors. | `joint`: Blattgelenk<br>`tx`: Ziel-X<br>`ty`: Ziel-Y | – | `IllegalArgumentException`: wenn das Gelenk kein Blatt ist |
| `void setConstraint(int joint, HingeConstraint2D constraint)` | Begrenzt den Winkel des Segments `parent[joint] -> joint` relativ zum Elternsegment (bei Segmenten an der Wurzel relativ zur X-Achse). | `joint`: Gelenkindex ab 1<br>`constraint`: Schranke | – | `IllegalArgumentException`: bei ungültigem Gelenkindex |
| `double jointAngle(int joint)` | Relativer Winkel des Segments `parent[joint] -> joint` zum Elternsegment. | `joint`: Gelenkindex ab 1 | Winkel in Radiant in `(-pi, pi]` | – |
| `int jointCount()` | Anzahl der Gelenke. | – | Anzahl | – |
| `double x(int joint)` | X eines Gelenks. | `joint`: Gelenkindex | X | – |
| `double y(int joint)` | Y eines Gelenks. | `joint`: Gelenkindex | Y | – |
| `double segmentLength(int joint)` | Länge des Segments zwischen Gelenk und Elterngelenk. | `joint`: Gelenkindex ab 1 | Länge | – |
| `FabrikSolver2D.Result solve(double tolerance, int maxIterations)` | Löst iterativ bis zur Konvergenzschwelle. | `tolerance`: maximaler Endeffektor-Abstand zum Ziel<br>`maxIterations`: Iterationsobergrenze | Ergebnis (bei unerreichbarem Ziel `converged = false`) | – |

## `FabrikSolver2D.Result`

```text
static final record FabrikSolver2D.Result
```

Ergebnis eines Solver-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `iterations` | `int` | Anzahl ausgeführter Backward/Forward-Iterationen |
| `converged` | `boolean` | `true`, wenn alle Endeffektoren innerhalb der Toleranz liegen |
| `maxError` | `double` | größter Abstand eines Endeffektors zu seinem Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int iterations, boolean converged, double maxError)` | – | `iterations`<br>`converged`<br>`maxError` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int iterations()` | – | – | – | – |
| `boolean converged()` | – | – | – | – |
| `double maxError()` | – | – | – | – |

## `FaceMorphMesh2D`

```text
final class FaceMorphMesh2D
```

Morph-Target-Controller für 2D-Gesichtsmeshes (`#1485`): Basis-Vertices plus dünn besetzte Posen, die gewichtet additiv überlagert werden. Vertices ohne aktive Pose bleiben bitgleich zur Basis.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FaceMorphMesh2D(float[] baseXy)` | Erzeugt das Mesh. | `baseXy`: verschachtelte Basispositionen `x0, y0, x1, y1, ...` | `IllegalArgumentException`: bei ungerader Länge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addTarget(String name, int[] vertices, float[] deltaXy)` | Fügt eine Pose hinzu oder ersetzt sie. | `name`: Name der Pose, z. B. `"smile"`<br>`vertices`: Indizes der Vertex-Gruppe<br>`deltaXy`: Verschiebungen `dx, dy` je Index | – | `IllegalArgumentException`: bei unpassenden Längen oder Indizes |
| `void setWeight(String name, float weight)` | Setzt das Gewicht einer Pose. | `name`: Pose<br>`weight`: Gewicht, wird auf `[0, 1]` begrenzt | – | `IllegalArgumentException`: bei unbekannter Pose |
| `float[] evaluate()` | Berechnet die überlagerte Pose. | – | neue Vertex-Positionen | – |

## `FacsFaceRig`

```text
final class FacsFaceRig
```

Gesichts-Rig auf Basis standardisierter FACS-Action-Units (`#4867`). Bildet benannte Action-Units (z. B. `ActionUnit#AU12` für Lächeln oder `ActionUnit#AU26` für Kieferöffnung) deterministisch auf gewichtete Blendshapes sowie einen optionalen Kiefer-Öffnungswinkel ab. Die resultierenden Blendshape-Gewichte werden auf `[0, 1]` geklemmt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FacsFaceRig()` | Erzeugt ein leeres Gesichts-Rig ohne vorregistrierte Action-Unit-Mappings. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FacsFaceRig withStandardMappings()` | Erzeugt ein Gesichts-Rig mit den dokumentierten Standard-Mappings für alle `ActionUnit`-Konstanten. | – | vorkonfiguriertes Gesichts-Rig | – |
| `void map(FacsFaceRig.ActionUnit unit, Map<String, Float> blendshapeWeights, float jawOpenRad)` | Registriert oder ersetzt das Mapping einer Action-Unit. | `unit`: Action-Unit<br>`blendshapeWeights`: Ziel-Blendshapes und deren Gewicht bei Aktivierung `1.0`<br>`jawOpenRad`: zusätzlicher Kiefer-Öffnungswinkel in Radiant bei Aktivierung `1.0` | – | – |
| `void setActivation(FacsFaceRig.ActionUnit unit, float value)` | Setzt die Aktivierung einer Action-Unit in `[0, 1]` (wird geklemmt). | `unit`: Action-Unit<br>`value`: Aktivierungsstärke | – | – |
| `float activation(FacsFaceRig.ActionUnit unit)` | Liefert die aktuelle Aktivierung einer Action-Unit. | `unit`: Action-Unit | Wert in `[0, 1]` | – |
| `FacsFaceRig.UnitMapping mapping(FacsFaceRig.ActionUnit unit)` | Liefert das registrierte Mapping einer Action-Unit. | `unit`: Action-Unit | Mapping oder `null`, falls nicht definiert | – |
| `void reset()` | Setzt alle Action-Unit-Aktivierungen auf `0`. | – | – | – |
| `Map<String, Float> evaluateBlendshapes()` | Berechnet alle resultierenden Blendshape-Gewichte (auf `[0, 1]` geklemmt). | – | Map aus Blendshape-Name und Gewicht (enthält nur aktive Beiträge &gt; 0) | – |
| `float evaluateJawOpenRad()` | Berechnet den kumulierten Kiefer-Öffnungswinkel in Radiant. | – | Winkel in Radiant (&ge; 0) | – |

## `FacsFaceRig.ActionUnit`

```text
static final enum FacsFaceRig.ActionUnit
```

Ausgewählte standardisierte FACS-Action-Units.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AU1` | Inner Brow Raiser. |
| `AU2` | Outer Brow Raiser. |
| `AU4` | Brow Lowerer. |
| `AU5` | Upper Lid Raiser. |
| `AU6` | Cheek Raiser. |
| `AU9` | Nose Wrinkler. |
| `AU12` | Lip Corner Puller (Lächeln). |
| `AU15` | Lip Corner Depressor. |
| `AU20` | Lip Stretcher. |
| `AU25` | Lips Part. |
| `AU26` | Jaw Drop (Kieferöffnung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FacsFaceRig.ActionUnit[] values()` | – | – | – | – |
| `static FacsFaceRig.ActionUnit valueOf(String name)` | – | `name` | – | – |

## `FacsFaceRig.UnitMapping`

```text
static final record FacsFaceRig.UnitMapping
```

Abbildung einer Action-Unit auf Blendshape-Gewichte und optionalen Kiefer-Öffnungswinkel in Radiant.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `blendshapeWeights` | `Map<String, Float>` | gewichtete Blendshape-Beiträge bei Aktivierung `1.0` |
| `jawOpenRad` | `float` | zusätzlicher Kiefer-Öffnungswinkel in Radiant bei Aktivierung `1.0` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnitMapping(Map<String, Float> blendshapeWeights, float jawOpenRad)` | Erzeugt eine unveränderliche Kopie der Gewichts-Map. | `blendshapeWeights`: Blendshape-Beiträge<br>`jawOpenRad`: Kiefer-Öffnungswinkel in Radiant | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Float> blendshapeWeights()` | – | – | – | – |
| `float jawOpenRad()` | – | – | – | – |

## `Flocking2D`

```text
final class Flocking2D
```

Boids-Gruppensteuerung (`#1083`) mit Separation, Alignment und Cohesion, Sichtkegel und Nachbarschaftsradius. Separation wirkt rundum, Alignment und Cohesion nur auf Nachbarn im Sichtkegel. Die weichen Steuerkräfte allein garantieren keinen Mindestabstand; deshalb schiebt nach der Integration eine Relaxation zu nahe Paare auseinander, bis `separationRadius` eingehalten ist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Flocking2D(Flocking2D.Config config)` | Erzeugt einen leeren Schwarm. | `config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(double x, double y, double vx, double vy)` | Fügt einen Agenten hinzu. | `x`: Position X<br>`y`: Position Y<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y | – | – |
| `int size()` | Anzahl der Agenten. | – | Anzahl | – |
| `double x(int i)` | Position X. | `i`: Agentenindex | X | – |
| `double y(int i)` | Position Y. | `i`: Agentenindex | Y | – |
| `double minDistance()` | Kleinster Abstand zweier Agenten. | – | Abstand oder unendlich bei weniger als zwei Agenten | – |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in Sekunden | – | – |

## `Flocking2D.Config`

```text
static final record Flocking2D.Config
```

Parameter des Schwarms.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `separationRadius` | `double` | Mindestabstand |
| `neighborRadius` | `double` | Nachbarschaftsradius |
| `viewAngleDeg` | `double` | Öffnungswinkel des Sichtkegels in Grad |
| `separationWeight` | `double` | Gewicht der Separation |
| `alignmentWeight` | `double` | Gewicht des Alignments |
| `cohesionWeight` | `double` | Gewicht der Cohesion |
| `maxSpeed` | `double` | Höchstgeschwindigkeit |
| `maxForce` | `double` | größte Beschleunigung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double separationRadius, double neighborRadius, double viewAngleDeg, double separationWeight, double alignmentWeight, double cohesionWeight, double maxSpeed, double maxForce)` | – | `separationRadius`<br>`neighborRadius`<br>`viewAngleDeg`<br>`separationWeight`<br>`alignmentWeight`<br>`cohesionWeight`<br>`maxSpeed`<br>`maxForce` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double separationRadius()` | – | – | – | – |
| `double neighborRadius()` | – | – | – | – |
| `double viewAngleDeg()` | – | – | – | – |
| `double separationWeight()` | – | – | – | – |
| `double alignmentWeight()` | – | – | – | – |
| `double cohesionWeight()` | – | – | – | – |
| `double maxSpeed()` | – | – | – | – |
| `double maxForce()` | – | – | – | – |

## `FlowField2D`

```text
final class FlowField2D
```

Flow-Field-Navigation (`#1084`): eine Breitensuche vom Ziel aus liefert eine Dijkstra-Map und je Zelle die Richtung zum Nachbarn mit kleinstem Zielabstand. Agenten fragen ihre Richtung in O(1) ab. Diagonalen sind nur erlaubt, wenn beide angrenzenden Zellen frei sind.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlowField2D generate(GridPathfinder2D.GridMap map, int goalX, int goalY)` | Erzeugt das Feld für ein Ziel. Ein blockiertes Ziel ergibt ein leeres Feld. | `map`: Begehbarkeitskarte<br>`goalX`: Ziel-X<br>`goalY`: Ziel-Y | Flow-Field | – |
| `int distance(int x, int y)` | Schrittzahl bis zum Ziel. | `x`: Zelle X<br>`y`: Zelle Y | Anzahl orthogonaler Schritte oder `-1`, wenn unerreichbar | – |
| `int stepX(int x, int y)` | Schrittrichtung in X. | `x`: Zelle X<br>`y`: Zelle Y | `-1`, `0` oder `1` (am Ziel und in unerreichbaren Zellen `0`) | – |
| `int stepY(int x, int y)` | Schrittrichtung in Y. | `x`: Zelle X<br>`y`: Zelle Y | `-1`, `0` oder `1` (am Ziel und in unerreichbaren Zellen `0`) | – |

## `FoliageSwayShader`

```text
final class FoliageSwayShader
```

Wind- und Atem-Sway im Vertex-Shader (`#1486`) für Gräser, Vorhänge und Haare. Die Vertex-Farbe steuert: Rot ist das Gewicht (`0` = verankert), Grün die Phasenverschiebung (Anteil einer Periode). Kosten auf der CPU: nur Uniforms je Zeichenaufruf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aPos; layout(location = 1) in vec4 aColor; layout(location = 2) in vec2 aUv; uniform mat4 uProjection; uniform float uTime; uniform vec2 uWind; uniform float uFrequency; uniform float uWavelength; uniform float uBreath; uniform float uBreathFrequency; out vec2 vPos; out vec2 vUv; const float TAU = 6.28318530718; void main() { float phase = aColor.g * TAU; float wave = sin(uTime * uFrequency * TAU + aPos.x / uWavelength * TAU + phase); float breath = sin(uTime * uBreathFrequency * TAU + phase); vec2 offset = uWind * wave + vec2(0.0, uBreath * breath); vPos = aPos + aColor.r * offset; vUv = aUv; gl_Position = uProjection * vec4(vPos, 0.0, 1.0); } "` | Vertex-Shader; `vPos` ist zugleich Transform-Feedback-Ausgang. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uTexture; out vec4 fragColor; void main() { fragColor = texture(uTexture, vUv); } "` | Fragment-Shader für texturierte Sprites. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] displace(FoliageSwayShader.Wind wind, double time, double x, double y, double weight, double phase)` | CPU-Referenz des Vertex-Shaders. | `wind`: Parameter<br>`time`: Zeit in Sekunden<br>`x`: Ursprung X<br>`y`: Ursprung Y<br>`weight`: Gewicht (Vertex-Rot)<br>`phase`: Phase (Vertex-Grün) | verschobene Position `{x, y}` | – |

## `FoliageSwayShader.Wind`

```text
static final record FoliageSwayShader.Wind
```

Wind-Parameter, identisch zu den Uniforms.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `windX` | `double` | maximale Auslenkung X |
| `windY` | `double` | maximale Auslenkung Y |
| `frequency` | `double` | Schwingungen je Sekunde |
| `wavelength` | `double` | Wellenlänge in Positionseinheiten, größer 0 |
| `breath` | `double` | Atemhub |
| `breathFrequency` | `double` | Atemzüge je Sekunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Wind(double windX, double windY, double frequency, double wavelength, double breath, double breathFrequency)` | – | `windX`<br>`windY`<br>`frequency`<br>`wavelength`<br>`breath`<br>`breathFrequency` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double windX()` | – | – | – | – |
| `double windY()` | – | – | – | – |
| `double frequency()` | – | – | – | – |
| `double wavelength()` | – | – | – | – |
| `double breath()` | – | – | – | – |
| `double breathFrequency()` | – | – | – | – |

## `FontAtlas`

```text
final class FontAtlas implements AutoCloseable
```

Dynamic RGBA8 premultiplied glyph texture atlas backed by LWJGL `STBTruetype` for TrueType/OpenType fonts, with a self-contained CPU procedural bitmap fallback for headless environments and missing font assets. All atlas texels are stored as premultiplied white coverage `(cov, cov, cov, cov)` so `RenderPipeline2D` can tint text directly with straight RGBA colors under `GL_ONE, GL_ONE_MINUS_SRC_ALPHA` blending.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FontAtlas createBuiltinFallback(float baseSize, boolean uploadGl)` | Creates a CPU-procedural bitmap fallback `FontAtlas` covering printable ASCII, German umlauts (`äöüÄÖÜß`), common punctuation, and deterministic replacement boxes without requiring a `.ttf` file or `java.awt`. | `baseSize`: target pixel height (`> 0`)<br>`uploadGl`: whether to upload the atlas immediately to the active OpenGL context | initialized fallback `FontAtlas` | – |
| `static FontAtlas createSdfBuiltinFallback(float baseSize, boolean uploadGl)` | Creates a CPU-procedural SDF fallback `FontAtlas` encoded for resolution-independent smooth signed-distance-field rendering. | `baseSize`: target pixel height (`> 0`)<br>`uploadGl`: whether to upload immediately to OpenGL | initialized SDF `FontAtlas` | – |
| `static FontAtlas fromTrueTypeBytes(byte[] fontBytes, float baseSize, boolean uploadGl)` | Bakes a `FontAtlas` from raw TrueType/OpenType bytes via LWJGL `STBTruetype`. | `fontBytes`: raw `.ttf` or `.otf` byte array<br>`baseSize`: target pixel height (`> 0`)<br>`uploadGl`: whether to upload the baked atlas immediately to OpenGL | initialized `FontAtlas` | `IllegalArgumentException`: if `fontBytes` is null/empty or invalid TTF/OTF data |
| `static FontAtlas fromTrueTypeBytesSdf(byte[] fontBytes, float baseSize, boolean uploadGl)` | Bakes a signed-distance-field (`GlyphFieldMode#SDF`) `FontAtlas` from raw TrueType/OpenType bytes via LWJGL `STBTruetype`. | `fontBytes`: raw `.ttf` or `.otf` byte array<br>`baseSize`: target pixel height (`> 0`)<br>`uploadGl`: whether to upload immediately to OpenGL | initialized SDF `FontAtlas` | – |
| `static FontAtlas fromTrueTypeFile(Path fontPath, float baseSize, boolean uploadGl)` | Loads and bakes a `FontAtlas` from a `.ttf` or `.otf` file on disk. | `fontPath`: path to font file<br>`baseSize`: target pixel height (`> 0`)<br>`uploadGl`: whether to upload immediately to OpenGL | initialized `FontAtlas` | `IOException`: if the file cannot be read |
| `void uploadToOpenGl()` | Uploads or refreshes the CPU-side premultiplied RGBA8 atlas into an OpenGL 2D texture. Must only be called when a current OpenGL context exists on the calling thread. | – | – | – |
| `FontAtlas.GlyphMetrics getGlyph(int codepoint)` | Returns metrics for `codepoint`, dynamically baking it into the atlas if it has not yet been rasterized. | `codepoint`: Unicode codepoint | non-null `GlyphMetrics` | – |
| `long getCacheHits()` | Anzahl bisheriger Glyphen-Cache-Treffer seit Erstellung oder letztem `resetCacheStats()`. | – | Cache-Treffer | – |
| `long getCacheMisses()` | Anzahl bisheriger Glyphen-Cache-Fehltreffer seit Erstellung oder letztem `resetCacheStats()`. | – | Cache-Fehltreffer | – |
| `double getCacheHitRate()` | Cache-Trefferrate in `[0.0, 1.0]`; ohne Zugriffe wird `1.0` geliefert. | – | Trefferrate | – |
| `int getAtlasGrowCount()` | Wie oft der Texturatlas vergrößert wurde seit Erstellung oder letztem `resetCacheStats()`. | – | Anzahl Atlas-Vergrößerungen | – |
| `void resetCacheStats()` | Setzt Cache-Treffer-, Fehltreffer- und Atlas-Wachstumszähler auf `0` zurück. | – | – | – |
| `void ensureCodepoints(String text)` | Ensures every codepoint in `text` is baked into the atlas and refreshes the OpenGL texture if it was already uploaded and modified. | `text`: text string to prepare (may be `null`) | – | – |
| `float getKerning(int cp1, int cp2, float fontSize)` | Computes horizontal pixel kerning adjustment between `cp1` and `cp2` scaled to `fontSize`. | `cp1`: left Unicode codepoint<br>`cp2`: right Unicode codepoint<br>`fontSize`: target pixel size | horizontal kerning offset in pixels | – |
| `float measureTextWidth(String text, float fontSize, float extraKerning)` | Measures the rendered horizontal advance width of `text` at `fontSize` with optional `extraKerning` added between adjacent codepoints. | `text`: text string to measure<br>`fontSize`: target pixel font size<br>`extraKerning`: additional inter-glyph horizontal spacing in pixels | measured width in pixels (`>= 0`) | – |
| `boolean hasGlyph(int codepoint)` | Returns whether `codepoint` is already cached in this atlas. | `codepoint`: Unicode code point | `true` if `codepoint` is already cached in this atlas | – |
| `boolean supportsCodepoint(int codepoint)` | Returns whether the backing TrueType font maps `codepoint` to a real glyph (no tofu substitute). | `codepoint`: Unicode code point | `false` for the built-in bitmap fallback and for unmapped codepoints | – |
| `int getGlTextureId()` | Returns the OpenGL texture ID. | – | OpenGL texture ID, or `0` if not uploaded (e.g. headless mode) | – |
| `float getBaseSize()` | Returns the atlas bake pixel size. | – | atlas bake pixel size | – |
| `float getAscent()` | Returns the distance above baseline at base size. | – | distance above baseline in pixels at `getBaseSize()` | – |
| `float getAscent(float fontSize)` | Returns the distance above baseline scaled to `fontSize`. | `fontSize`: target pixel size | distance above baseline scaled to `fontSize` | – |
| `float getDescent()` | Returns the signed descent below baseline at base size. | – | signed descent below baseline in pixels at `getBaseSize()` (typically `<= 0`) | – |
| `float getLineGap()` | Returns the recommended inter-line gap at base size. | – | recommended inter-line gap in pixels at `getBaseSize()` | – |
| `float getLineHeight()` | Returns the full line height at base size. | – | full line height `ascent - descent + lineGap` at `getBaseSize()` | – |
| `float getLineHeight(float fontSize)` | Returns the full line height scaled to `fontSize`. | `fontSize`: target pixel size | full line height scaled to `fontSize` | – |
| `List<Rect2f> glyphRects()` | Belegte Flächen der Glyphen in Atlas-Pixeln, für den Belegungs-Profiler (`#1993`). | – | Rechtecke | – |
| `int getAtlasWidth()` | Returns the atlas texture width in pixels. | – | atlas texture width in pixels | – |
| `int getAtlasHeight()` | Returns the atlas texture height in pixels. | – | atlas texture height in pixels | – |
| `static byte[] computeSdfFromCoverage(byte[] alphaCoverage, int width, int height, float spreadPx)` | Converts a 1-byte-per-pixel coverage bitmap into an 8-bit signed distance field centered at `0.5`. Inside pixels (`coverage >= 128`) store `> 128` approaching `255`; outside pixels store `< 128` approaching `0`. | `alphaCoverage`: 1-byte-per-pixel coverage buffer of size `width * height`<br>`width`: bitmap width in pixels (`> 0`)<br>`height`: bitmap height in pixels (`> 0`)<br>`spreadPx`: distance normalization radius in pixels (`> 0`) | 8-bit unsigned SDF buffer of size `width * height` | – |
| `static float evaluateMsdfMedian(float r, float g, float b)` | Evaluates the multi-channel SDF median `median(r, g, b)` used by MSDF shaders. | `r`: red signed distance channel in `[0, 1]`<br>`g`: green signed distance channel in `[0, 1]`<br>`b`: blue signed distance channel in `[0, 1]` | median signed distance value | – |
| `static float evaluateSdfCoverage(float signedDistance01, float pxRange, float smoothing)` | Evaluates anti-aliased SDF/MSDF alpha coverage from a normalized `[0, 1]` distance sample. | `signedDistance01`: normalized signed distance (`0.5` on glyph contour)<br>`pxRange`: screen-pixel SDF range (`> 0`)<br>`smoothing`: edge smoothing factor (`> 0`) | smooth alpha coverage in `[0, 1]` | – |
| `FontAtlas.GlyphFieldMode getFieldMode()` | Returns whether this atlas encodes bitmap coverage, SDF, or MSDF glyphs. | – | active `GlyphFieldMode` | – |
| `float getSdfSpreadPx()` | Returns the signed-distance spread radius in texels used for `GlyphFieldMode#SDF` and `GlyphFieldMode#MSDF`. | – | SDF spread in pixels | – |
| `boolean isBuiltinFallback()` | Returns whether this atlas uses CPU procedural fallback bitmaps. | – | `true` if this atlas uses CPU procedural fallback bitmaps | – |
| `boolean isDisposed()` | Returns whether this atlas has been disposed. | – | `true` if `dispose()` has been called | – |
| `byte[] getAtlasRgbaCopy()` | Returns a defensive copy of the CPU-side atlas pixel buffer. | – | defensive copy of the CPU-side RGBA8 premultiplied atlas buffer | – |
| `void dispose()` | Releases native STB font memory and deletes the OpenGL texture if allocated. | – | – | – |
| `void close()` | Alias for `dispose()` supporting try-with-resources. | – | – | – |

## `FontAtlas.GlyphFieldMode`

```text
static final enum FontAtlas.GlyphFieldMode
```

Sampling representation stored in a `FontAtlas` texture.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BITMAP` | Standard single-channel antialiased coverage bitmap. |
| `SDF` | Single-channel signed distance field centered at `0.5`. |
| `MSDF` | Multi-channel signed distance field evaluated via median(R, G, B). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FontAtlas.GlyphFieldMode[] values()` | – | – | – | – |
| `static FontAtlas.GlyphFieldMode valueOf(String name)` | – | `name` | – | – |

## `FontAtlas.GlyphMetrics`

```text
static final record FontAtlas.GlyphMetrics
```

Immutable metrics and normalized UV coordinates for a single baked glyph.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codepoint` | `int` | Unicode codepoint |
| `advanceWidth` | `float` | horizontal cursor advance in pixels at `getBaseSize()` |
| `leftSideBearing` | `float` | horizontal left bearing in pixels at `getBaseSize()` |
| `x0` | `float` | quad left offset relative to pen X at `getBaseSize()` |
| `y0` | `float` | quad top offset relative to baseline Y (negative = above baseline) |
| `x1` | `float` | quad right offset relative to pen X |
| `y1` | `float` | quad bottom offset relative to baseline Y (positive = below baseline) |
| `u0` | `float` | left UV coordinate in `[0, 1]` |
| `v0` | `float` | top UV coordinate in `[0, 1]` |
| `u1` | `float` | right UV coordinate in `[0, 1]` |
| `v1` | `float` | bottom UV coordinate in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphMetrics(int codepoint, float advanceWidth, float leftSideBearing, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1)` | – | `codepoint`<br>`advanceWidth`<br>`leftSideBearing`<br>`x0`<br>`y0`<br>`x1`<br>`y1`<br>`u0`<br>`v0`<br>`u1`<br>`v1` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float width()` | Returns the unscaled glyph bitmap width in pixels. | – | unscaled glyph bitmap width in pixels | – |
| `float height()` | Returns the unscaled glyph bitmap height in pixels. | – | unscaled glyph bitmap height in pixels | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codepoint()` | – | – | – | – |
| `float advanceWidth()` | – | – | – | – |
| `float leftSideBearing()` | – | – | – | – |
| `float x0()` | – | – | – | – |
| `float y0()` | – | – | – | – |
| `float x1()` | – | – | – | – |
| `float y1()` | – | – | – | – |
| `float u0()` | – | – | – | – |
| `float v0()` | – | – | – | – |
| `float u1()` | – | – | – | – |
| `float v1()` | – | – | – | – |

## `FontCascadeResolver`

```text
final class FontCascadeResolver
```

Font-Fallback-Kaskade pro Script-Block (`#2636`): löst fehlende Glyphen innerhalb eines Satzes auf Cluster-Ebene über eine gewichtete Kette `Primary → CJK → Arabic → Emoji → LastResort` auf. Ablauf von `layout(String, float)`: • Zerlegung in Grapheme-Cluster (Basis + Kombinationszeichen, ZWJ-Sequenzen, Variationsselektoren, Emoji-Modifikatoren, Regional-Indicator-Paare, Keycaps); ein Cluster wird nie auf zwei Schriften verteilt. • Je Cluster wird die Schrift mit der höchsten Punktzahl gewählt, die alle relevanten Codepoints abdeckt: `Punktzahl = Gewicht × Affinität(Rolle, Script-Block)`. So bevorzugt ein Han-Zeichen die CJK-Schrift selbst dann, wenn die Primärschrift es zufällig auch enthält. Findet keine Schrift alle Zeichen, entscheidet die `Role#LAST_RESORT`-Schrift (Glyphe 0). • Benachbarte Cluster derselben Schrift und Bidi-Ebene bilden einen Lauf, der mit `OpenTypeShaper` geformt wird (Arabisch RTL); die Läufe werden per `UnicodeBidiAlgorithm` visuell geordnet. • Alle Glyphen sitzen auf einer gemeinsamen Grundlinie (`y = 0`); Ascent/Descent der Zeile sind das Maximum der benutzten Schriften, die Größe wird je Schrift über `unitsPerEm` und `FontSlot#sizeScale()` normiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FontCascadeResolver(List<FontCascadeResolver.FontSlot> chain)` | Erzeugt einen Resolver aus einer Kaskade. | `chain`: Schriften in Kettenreihenfolge (gleiche Punktzahl: früher gewinnt); darf höchstens eine `Role#LAST_RESORT` enthalten | `IllegalArgumentException`: wenn die Kette leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<FontCascadeResolver.FontSlot> chain()` | Liefert die Kette. | – | unveränderliche Liste | – |
| `static int[] clusterStarts(String text)` | Zerlegt einen Text in Grapheme-Cluster. | `text`: Eingabetext | Startindizes (UTF-16) der Cluster in aufsteigender Folge | – |
| `int resolveCluster(int[] codepoints)` | Wählt die Schrift für einen Cluster. | `codepoints`: Codepoints des Clusters | Index in der Kette (die `Role#LAST_RESORT`-Schrift, wenn niemand alles abdeckt) | – |
| `List<FontCascadeResolver.Segment> segment(String text)` | Zerlegt den Text in Segmente je Schrift (logische Reihenfolge, ohne Bidi-Aufteilung). | `text`: Eingabetext | Segmente, die den Text lückenlos abdecken | – |
| `FontCascadeResolver.Layout layout(String text, float pixelSize)` | Setzt einen Text in einer Zeile mit gemeinsamer Grundlinie. | `text`: Eingabetext<br>`pixelSize`: Schriftgröße in Pixeln (Em-Höhe der Primärschrift) | positionierte Glyphen in visueller Reihenfolge samt Zeilenmetrik | – |

## `FontCascadeResolver.FontSlot`

```text
static final record FontCascadeResolver.FontSlot
```

Eintrag der Kaskade.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `role` | `FontCascadeResolver.Role` | Rolle der Schrift |
| `name` | `String` | Anzeigename (Diagnose) |
| `font` | `OpenTypeFontFile` | geparste Schrift |
| `weight` | `double` | Gewicht &gt; 0 (höher = bevorzugt, bei gleicher Affinität) |
| `sizeScale` | `double` | Optische Größenkorrektur (1,0 = keine); Emoji-Schriften werden damit angeglichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FontSlot(FontCascadeResolver.Role role, String name, OpenTypeFontFile font, double weight, double sizeScale)` | Validiert den Eintrag. | `role`: Rolle<br>`name`: Name<br>`font`: Schrift<br>`weight`: Gewicht<br>`sizeScale`: Größenkorrektur | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FontCascadeResolver.FontSlot of(FontCascadeResolver.Role role, String name, OpenTypeFontFile font)` | Erzeugt einen Eintrag mit Gewicht 1 und ohne Größenkorrektur. | `role`: Rolle<br>`name`: Name<br>`font`: Schrift | Eintrag | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FontCascadeResolver.Role role()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `OpenTypeFontFile font()` | – | – | – | – |
| `double weight()` | – | – | – | – |
| `double sizeScale()` | – | – | – | – |

## `FontCascadeResolver.Layout`

```text
static final record FontCascadeResolver.Layout
```

Ergebnis eines Satzlayouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glyphs` | `List<FontCascadeResolver.PositionedGlyph>` | Glyphen in visueller Reihenfolge (links nach rechts) |
| `segments` | `List<FontCascadeResolver.Segment>` | Segmente in logischer Reihenfolge |
| `width` | `float` | Gesamtbreite in Pixeln |
| `ascent` | `float` | Aufstieg über der gemeinsamen Grundlinie in Pixeln (Maximum aller benutzten Schriften) |
| `descent` | `float` | Abstieg unter der Grundlinie in Pixeln (positiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(List<FontCascadeResolver.PositionedGlyph> glyphs, List<FontCascadeResolver.Segment> segments, float width, float ascent, float descent)` | Kopiert die Listen. | `glyphs`: Glyphen<br>`segments`: Segmente<br>`width`: Breite<br>`ascent`: Aufstieg<br>`descent`: Abstieg | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasMissingGlyphs()` | Gibt an, ob mindestens eine Glyphe `.notdef` ist. | – | `true`, wenn Zeichen unaufgelöst blieben | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<FontCascadeResolver.PositionedGlyph> glyphs()` | – | – | – | – |
| `List<FontCascadeResolver.Segment> segments()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float ascent()` | – | – | – | – |
| `float descent()` | – | – | – | – |

## `FontCascadeResolver.PositionedGlyph`

```text
static final record FontCascadeResolver.PositionedGlyph
```

Positionierte Glyphe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotIndex` | `int` | Index der Schrift in der Kette |
| `role` | `FontCascadeResolver.Role` | Rolle dieser Schrift |
| `glyphId` | `int` | Glyph-ID in dieser Schrift (0 = `.notdef`) |
| `cluster` | `int` | UTF-16-Index des Ursprungs im Eingabetext |
| `x` | `float` | linke Pen-Position in Pixeln |
| `y` | `float` | vertikaler Versatz zur Grundlinie in Pixeln (nach oben positiv, 0 = auf der Grundlinie) |
| `advance` | `float` | Vorschub in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PositionedGlyph(int slotIndex, FontCascadeResolver.Role role, int glyphId, int cluster, float x, float y, float advance)` | – | `slotIndex`<br>`role`<br>`glyphId`<br>`cluster`<br>`x`<br>`y`<br>`advance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int slotIndex()` | – | – | – | – |
| `FontCascadeResolver.Role role()` | – | – | – | – |
| `int glyphId()` | – | – | – | – |
| `int cluster()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float advance()` | – | – | – | – |

## `FontCascadeResolver.Role`

```text
static final enum FontCascadeResolver.Role
```

Rolle einer Schrift in der Kaskade.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PRIMARY` | Hauptschrift (Latein/Standard). |
| `CJK` | Han, Kana, Hangul und CJK-Satzzeichen. |
| `ARABIC` | Arabische Schrift. |
| `EMOJI` | Farb- oder Monochrom-Emoji. |
| `LAST_RESORT` | Letzte Instanz, liefert `.notdef` (Glyphe 0), wenn niemand das Zeichen kennt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FontCascadeResolver.Role[] values()` | – | – | – | – |
| `static FontCascadeResolver.Role valueOf(String name)` | – | `name` | – | – |

## `FontCascadeResolver.Segment`

```text
static final record FontCascadeResolver.Segment
```

Zusammenhängender Textabschnitt, der von genau einer Schrift gesetzt wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotIndex` | `int` | Index in der Kette |
| `start` | `int` | erster UTF-16-Index |
| `end` | `int` | UTF-16-Index hinter dem letzten Zeichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(int slotIndex, int start, int end)` | – | `slotIndex`<br>`start`<br>`end` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int slotIndex()` | – | – | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |

## `FontFeatureSet`

```text
final class FontFeatureSet
```

Unveränderliche Menge von OpenType-Feature-Anweisungen (`#2649`), z. B. `smcp,onum,-liga`. Jedes Feature ist ein vierbuchstabiges Tag (GSUB/GPOS). Ein Präfix `-` deaktiviert ein Feature, das der Shaper standardmäßig anwendet (etwa `liga` oder `kern`); `tag=0` wirkt ebenso. Die Menge wird per Stil oder über den Inline-Tag `{ot=smcp,onum}` (siehe `TextTagParser.TextStyle#otFeatures()`) gesetzt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `FontFeatureSet` | – | Leere Menge: der Shaper verwendet seine Standard-Features. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FontFeatureSet parse(String spec)` | Parst eine kommagetrennte Feature-Liste. Syntax je Eintrag: `tag`, `+tag`, `tag=1` (aktivieren), `-tag`, `tag=0` (deaktivieren). Ungültige Tags (nicht genau vier ASCII-Zeichen) werden ignoriert. | `spec`: Liste, z. B. `"smcp,onum,-liga"`; `null` oder leer ergibt `EMPTY` | Feature-Menge | – |
| `static FontFeatureSet of(String... tags)` | Erzeugt eine Menge, die alle übergebenen Tags aktiviert. | `tags`: Feature-Tags | Feature-Menge | – |
| `FontFeatureSet with(String tag, boolean enabled)` | Liefert eine Kopie mit zusätzlich gesetztem Feature. | `tag`: vierbuchstabiges Feature-Tag<br>`enabled`: `true` aktiviert, `false` deaktiviert | neue Menge | – |
| `boolean isEnabled(String tag)` | Prüft, ob ein Feature ausdrücklich aktiviert wurde. | `tag`: Feature-Tag | `true`, wenn aktiviert | – |
| `boolean isDisabled(String tag)` | Prüft, ob ein Feature ausdrücklich deaktiviert wurde. | `tag`: Feature-Tag | `true`, wenn deaktiviert | – |
| `List<String> enabledTags()` | Liefert alle ausdrücklich aktivierten Tags in alphabetischer Reihenfolge. | – | Tags | – |
| `boolean isEmpty()` | Gibt an, ob keinerlei Anweisung gesetzt ist. | – | `true` bei leerer Menge | – |
| `String toSpec()` | Serialisiert die Menge in die Syntax von `parse(String)`. | – | Liste, z. B. `"onum,smcp,-liga"` | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `FontManager`

```text
final class FontManager implements AutoCloseable
```

Central font registry and `FontAtlas` cache for KAGAYAKI. Manages default, asset, in-memory, and optional system-discovered TrueType/OpenType fonts keyed by `(fontKey, pixelSize)`, always falling back cleanly to `FontAtlas#createBuiltinFallback(float, boolean)` when no font file is present. Exposes global accessibility controls for dyslexia-friendly typography and text scaling.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FontManager()` | Creates a `FontManager` using the built-in CPU bitmap fallback unless custom fonts are registered or a default font path is configured. | – | – |
| `FontManager(Path assetRoot, boolean systemFontFallbackEnabled)` | Creates a `FontManager` rooted at an optional project/assets directory. | `assetRoot`: optional root path for resolving relative font paths (may be `null`)<br>`systemFontFallbackEnabled`: whether missing fonts may fall back to OS system font discovery | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FontManager setResourceProvider(ResourceProvider resourceProvider)` | Bindet das Spielpaket an: Fehlt eine Schrift als lose Datei, wird sie von dort gelesen. | `resourceProvider`: Paketinhalt (`.vpak` oder JAR), `null` ohne Paket | `this` for fluent chaining | – |
| `static Optional<Path> discoverSystemFontPath(boolean dyslexiaFriendly)` | Probes common OS font locations and returns the first readable TrueType/OpenType font file. | `dyslexiaFriendly`: when `true`, prioritizes OpenDyslexic / Verdana / high-legibility faces | first discovered font `Path`, or empty if none exist | – |
| `FontManager registerFont(String fontKey, byte[] fontBytes)` | Registers an in-memory `.ttf`/`.otf` byte array under `fontKey`. | `fontKey`: logical font path or identifier<br>`fontBytes`: raw TrueType/OpenType bytes | `this` for fluent chaining | – |
| `FontManager registerFont(String fontKey, Path filePath)` | Loads and registers a `.ttf`/`.otf` file from disk under `fontKey`. | `fontKey`: logical font path or identifier<br>`filePath`: disk path to font file | `this` for fluent chaining | `IOException`: if the file cannot be read |
| `FontManager setAssetRoot(Path assetRoot)` | Sets the base directory used to resolve relative font paths. | `assetRoot`: project or assets directory (may be `null`) | `this` for fluent chaining | – |
| `Path getAssetRoot()` | Returns the configured asset root directory. | – | configured asset root directory, or `null` | – |
| `FontManager setDefaultFontPath(String defaultFontPath)` | Sets the default font path used when no `{font=...}` tag is active. | `defaultFontPath`: font path or registered key (may be `null` for built-in fallback) | `this` for fluent chaining | – |
| `String getDefaultFontPath()` | Returns the configured default font path. | – | configured default font path, or `null` | – |
| `FontManager setDyslexiaFontPath(String dyslexiaFontPath)` | Sets a dedicated font path used when `isDyslexiaFriendlyMode()` is enabled. | `dyslexiaFontPath`: font path or registered key (may be `null`) | `this` for fluent chaining | – |
| `String getDyslexiaFontPath()` | Returns the configured dyslexia-friendly font path. | – | configured dyslexia-friendly font path, or `null` | – |
| `FontManager setSystemFontFallbackEnabled(boolean enabled)` | Enables or disables automatic OS system font discovery as a fallback when no explicit font file is found. | `enabled`: `true` to allow system font fallback | `this` for fluent chaining | – |
| `boolean isSystemFontFallbackEnabled()` | Returns whether OS system font fallback is enabled. | – | `true` if OS system font fallback is enabled | – |
| `FontManager setDyslexiaFriendlyMode(boolean dyslexiaFriendlyMode)` | Enables or disables accessibility dyslexia-friendly typography mode (prefers high-legibility fonts when available and adds extra inter-character tracking / line spacing in layouts). | `dyslexiaFriendlyMode`: `true` to enable dyslexia-friendly mode | `this` for fluent chaining | – |
| `boolean isDyslexiaFriendlyMode()` | Returns whether dyslexia-friendly typography mode is active. | – | `true` if dyslexia-friendly typography mode is active | – |
| `FontManager setGlobalTextScale(float globalTextScale)` | Sets the global accessibility text scale multiplier (clamped to `[0.5, 3.0]`). | `globalTextScale`: scale multiplier (`> 0`, finite) | `this` for fluent chaining | `IllegalArgumentException`: if `globalTextScale` is not finite or `<= 0` |
| `Map<String, FontAtlas> cachedAtlases()` | Zurzeit gebackene Glyphen-Atlanten, benannt nach Schrift und Größe (`#1993`). | – | Name zu Atlas | – |
| `static int atlasGeneration()` | Zähler, der steigt, sobald Atlanten verworfen werden. Wer ein Layout aufbewahrt, baut es dann neu. | – | aktueller Stand | – |
| `float getGlobalTextScale()` | Returns the active global text scale multiplier. | – | active global text scale multiplier (default `1.0f`) | – |
| `void setLocaleTextScale(float factor)` | Setzt den Schriftfaktor der Sprache (`#1980`). | `factor`: Faktor (`> 0`) | – | – |
| `void setDeviceTextScale(float deviceTextScale)` | Setzt den gerätebedingten Schriftfaktor (`#5553`); er wirkt zusätzlich zur Spielereinstellung. | `deviceTextScale`: Faktor größer 0 | – | – |
| `FontManager setMinimumFontSize(float sizePx)` | Legt die kleinste Schriftgröße in logischen Pixeln fest, etwa für Handhelds (`#1958`). | `sizePx`: Mindestgröße; unter 6 gilt 6 | `this` | – |
| `float scaleFontSize(float requestedSizePx)` | Computes an accessibility-scaled pixel font size using `getGlobalTextScale()`. | `requestedSizePx`: requested pixel font size | scaled pixel size clamped to at least `6.0f` | – |
| `float getAccessibilityExtraKerning()` | Returns extra per-character kerning added by accessibility settings. | – | `1.5f` when `isDyslexiaFriendlyMode()` is active, otherwise `0.0f` | – |
| `FontManager setLineBreakRules(boolean keepAll, boolean loose)` | Umbruchregeln aus dem Projekt (`#2662`, `#2707`). | `keepAll`: Koreanisch nur an Leerzeichen trennen (`ko.wordBreak=keep-all`)<br>`loose`: kleine Kana und `ー` dürfen eine Zeile beginnen (`kinsoku=loose`) | diese Instanz | – |
| `boolean isKoreanKeepAll()` | Koreanischer Umbruch nur an Leerzeichen. | – | `true`, wenn Koreanisch nur an Leerzeichen getrennt wird | – |
| `void setScriptTypographyProfile(ScriptTypographyProfile profile)` | Setzt Zeilenhöhe und Laufweite je Schriftsystem. | `profile`: Profil (`#2759`) | – | – |
| `ScriptTypographyProfile getScriptTypographyProfile()` | Zeilenhöhe und Laufweite je Schriftsystem. | – | Profil | – |
| `void setParagraphLayout(boolean optimal, boolean justify)` | Absatzsatz für danach gesetzte Layouts (`#2654`, `#2665`). | `optimal`: Umbruch mit gleichmäßigen Zeilen statt Wort für Wort<br>`justify`: Blocksatz mit Wortabständen zwischen 0,75 und 1,8 Leerzeichen, schließt `optimal` ein | – | – |
| `void setBionicReading(boolean enabled)` | Schaltet fette Wortanfänge als Lesehilfe (`#2773`). | `enabled`: `true` zum Einschalten | – | – |
| `boolean isBionicReading()` | Fette Wortanfänge. | – | `true`, wenn eingeschaltet | – |
| `void setOpticalMarginAlignment(boolean enabled)` | Schaltet hängende Interpunktion. | `enabled`: Satzzeichen am Zeilenende dürfen über den Rand ragen (`#2653`) | – | – |
| `boolean isOpticalMarginAlignment()` | Hängende Interpunktion. | – | `true` bei hängender Interpunktion | – |
| `boolean isLooseKinsoku()` | Lockere Regeln für kleine Kana. | – | `true` im lockeren Kinsoku-Modus | – |
| `FontManager setReadingTypography(float newLetterSpacing, float newWordSpacing, float newLineHeight)` | Legt Zeichenabstand, zusätzlichen Wortabstand und Mindestzeilenhöhe des Lesbarkeitsmodus fest (`#1835`). Wirkt nur bei `isDyslexiaFriendlyMode()`. | `newLetterSpacing`: Pixel zwischen Zeichen<br>`newWordSpacing`: zusätzliche Pixel je Leerzeichen<br>`newLineHeight`: Mindest-Zeilenfaktor (`0` = keiner) | `this` | – |
| `float getAccessibilityWordSpacing()` | Zusätzlicher Wortabstand. | – | Pixel, außerhalb des Lesbarkeitsmodus `0` | – |
| `float getAccessibilityMinimumLineHeight()` | Mindest-Zeilenfaktor. | – | Faktor, außerhalb des Lesbarkeitsmodus `0` | – |
| `float getAccessibilityLineSpacingMultiplier()` | Returns the accessibility line spacing multiplier. | – | `1.25f` when `isDyslexiaFriendlyMode()` is active, otherwise `1.0f` | – |
| `FontAtlas getAtlas(String fontPath, float sizePx, boolean uploadGl)` | Retrieves or bakes a cached `FontAtlas` for the given font path and pixel size. If `fontPath` is `null` or blank, the configured default (or dyslexia font when active) is resolved, falling back cleanly to `FontAtlas#createBuiltinFallback(float, boolean)` if no font asset is available. | `fontPath`: optional font path/key (`null` selects default font)<br>`sizePx`: requested pixel height<br>`uploadGl`: whether to ensure the returned atlas is uploaded to OpenGL | non-null cached `FontAtlas` | – |
| `FontManager registerOpticalFamily(String family, String caption, String text, String display)` | Familie mit optischen Schnitten (`#2664`): Wird `family` verlangt, wählt die Pixelgröße den Schnitt. Bis 13 px gilt `caption`, ab 36 px `display`, dazwischen `text`. | `family`: Name, unter dem Skripte die Schrift verlangen<br>`caption`: Schnitt für kleine Größen<br>`text`: Schnitt für Fließtext<br>`display`: Schnitt für Titel | `this` for fluent chaining | – |
| `FontManager addFallbackFont(String fontKey)` | Appends a secondary fallback font path/key (e.g. `NotoSansCJK` or an Emoji font) to the glyph fallback chain consulted when the primary font lacks a codepoint. | `fontKey`: font key or path (non-blank) | `this` for fluent chaining | – |
| `List<String> getFallbackFontChain()` | Returns an unmodifiable view of configured secondary fallback font keys in priority order. | – | ordered fallback font keys | – |
| `void clearFallbackFonts()` | Clears the secondary fallback font chain. | – | – | – |
| `FontAtlas resolveAtlasForCodepoint(String primaryFontKey, float sizePx, int codepoint, boolean uploadGl)` | Resolves the first `FontAtlas` (primary font, then configured fallback chain) containing a real glyph for `codepoint`, avoiding replacement tofu boxes (`U+25A1`) when a fallback font covers CJK, symbol, or Emoji codepoints. | `primaryFontKey`: optional primary font key<br>`sizePx`: target pixel height<br>`codepoint`: Unicode codepoint<br>`uploadGl`: whether to ensure GL texture upload | primary or fallback `FontAtlas` | – |
| `void dispose()` | Disposes all cached `FontAtlas` instances and clears font caches. | – | – | – |
| `void close()` | Alias for `dispose()` supporting try-with-resources. | – | – | – |
| `boolean isDisposed()` | Returns whether this font manager has been disposed. | – | `true` if `dispose()` has been called | – |
| `int getCachedAtlasCount()` | Returns the number of cached `FontAtlas` entries. | – | number of cached `FontAtlas` entries currently held | – |

## `FontPack`

```text
final class FontPack
```

Vorgebackene Glyph-Atlanten (`.msdfpack`, `#2721`): Der Build rastert sie auf allen Kernen, der Start liest sie nur noch ein. Ein Eintrag gilt nur, solange die Schriftdatei unverändert ist (Länge und CRC).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"prebaked.msdfpack"` | Dateiname unter `assets/fonts`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int bake(Path target, Map<String, byte[]> fonts, List<Integer> sizes)` | Backt jede Schrift in jeder Größe, parallel, und schreibt das Paket. | `target`: Zieldatei<br>`fonts`: Schriftname relativ zu `assets/fonts` und Dateiinhalt<br>`sizes`: Pixelgrößen | Zahl der gebackenen Atlanten | `IOException`: wenn die Datei nicht geschrieben werden kann |

## `FootPlacementIk3D`

```text
final class FootPlacementIk3D
```

Analytische Zwei-Knochen-Fuß-IK auf unebenem Boden in 3D (`#1687`). Je Bein wird der Boden unter dem Fuß abgetastet. Das Becken sinkt so weit, dass beide Knöchel erreichbar sind; Hüfte, Knie und Knöchel erhalten Rotationen, die Sohle liegt entlang der Bodennormale auf. Bind-Richtung der Knochen ist `-Y`, das Knie beugt nach `+Z`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootPlacementIk3D(double thigh, double shin, double ankleHeight)` | Erzeugt den Löser. | `thigh`: Oberschenkellänge in Metern<br>`shin`: Unterschenkellänge in Metern<br>`ankleHeight`: Abstand Knöchel zu Sohle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FootPlacementIk3D.Result solve(Vector3d leftHip, Vector3d rightHip, FootPlacementIk3D.Ground ground)` | Setzt beide Füße auf den Boden. | `leftHip`: Position der linken Hüfte aus der Animation<br>`rightHip`: Position der rechten Hüfte<br>`ground`: Bodenabtastung an den Hüft-Koordinaten | Beckenversatz und Beinrotationen | – |

## `FootPlacementIk3D.Ground`

```text
static interface FootPlacementIk3D.Ground
```

Bodenabtastung (Vertikal-Raycast).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FootPlacementIk3D.Hit cast(double x, double z)` | Trifft den Boden unter einem Punkt. | `x`: Welt X<br>`z`: Welt Z | Trefferhöhe und Normale | – |

## `FootPlacementIk3D.Hit`

```text
static final record FootPlacementIk3D.Hit
```

Bodentreffer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `y` | `double` | Höhe |
| `normal` | `Vector3d` | Flächennormale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(double y, Vector3d normal)` | – | `y`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double y()` | – | – | – | – |
| `Vector3d normal()` | – | – | – | – |

## `FootPlacementIk3D.Leg`

```text
static final record FootPlacementIk3D.Leg
```

Gelöstes Bein; Rotationen lokal zum jeweiligen Elternknochen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hip` | `Quaterniond` | Hüftrotation |
| `knee` | `Quaterniond` | Knierotation |
| `ankle` | `Quaterniond` | Knöchelrotation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Leg(Quaterniond hip, Quaterniond knee, Quaterniond ankle)` | – | `hip`<br>`knee`<br>`ankle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Quaterniond hip()` | – | – | – | – |
| `Quaterniond knee()` | – | – | – | – |
| `Quaterniond ankle()` | – | – | – | – |

## `FootPlacementIk3D.Result`

```text
static final record FootPlacementIk3D.Result
```

Ergebnis für beide Beine.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pelvisOffset` | `double` | Absenkung des Beckens (`<= 0`) |
| `left` | `FootPlacementIk3D.Leg` | linkes Bein |
| `right` | `FootPlacementIk3D.Leg` | rechtes Bein |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(double pelvisOffset, FootPlacementIk3D.Leg left, FootPlacementIk3D.Leg right)` | – | `pelvisOffset`<br>`left`<br>`right` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double pelvisOffset()` | – | – | – | – |
| `FootPlacementIk3D.Leg left()` | – | – | – | – |
| `FootPlacementIk3D.Leg right()` | – | – | – | – |

## `FootPlanting2D`

```text
final class FootPlanting2D
```

Prozedurales Foot-Planting für Zwei- und Vierbeiner (`#1136`): Jedes Bein läuft phasenversetzt durch Stand und Schwung; die Fußsohle (Ferse bis Spitze) wird per vertikaler Strahlabfrage auf das Gelände gesetzt und das Knie analytisch gelöst. Koordinaten wie `SolidWorld2D`: Y zeigt nach unten, Boden ist eine Polylinie (`x0, y0, x1, y1, …`, x nicht fallend; gleiches x = senkrechte Stufe).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootPlanting2D(double[] ground, List<FootPlanting2D.Leg> legs, double stride, double stepHeight, double duty)` | Erzeugt das Laufmodell. | `ground`: Bodenpolylinie<br>`legs`: Beine<br>`stride`: Schrittlänge je Zyklus<br>`stepHeight`: Hubhöhe im Schwung<br>`duty`: Standanteil des Zyklus `(0, 1)` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double groundAt(double x)` | Vertikale Strahlabfrage: oberste Bodenhöhe (kleinstes Y) an `x`. | `x`: X | Boden-Y | – |
| `List<FootPlanting2D.Pose> update(double bodyX, double bodyY)` | Berechnet alle Beine. Die Hüfte sinkt nur so weit, dass die Standfüße erreichbar bleiben; ein nicht erreichbarer Fuß wird zur Hüfte hin angezogen und damit höchstens angehoben. | `bodyX`: Körperposition X (bestimmt auch die Phase)<br>`bodyY`: gewünschtes Hüft-Y | Posen in Bein-Reihenfolge | – |

## `FootPlanting2D.Leg`

```text
static final record FootPlanting2D.Leg
```

Bein.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hipOffset` | `double` | Abstand der Hüfte vom Körperbezugspunkt in X |
| `thigh` | `double` | Oberschenkellänge |
| `shin` | `double` | Unterschenkellänge |
| `footLength` | `double` | Sohlenlänge (Knöchel mittig) |
| `phase` | `double` | Phasenversatz im Schrittzyklus `[0, 1)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Leg(double hipOffset, double thigh, double shin, double footLength, double phase)` | – | `hipOffset`<br>`thigh`<br>`shin`<br>`footLength`<br>`phase` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double hipOffset()` | – | – | – | – |
| `double thigh()` | – | – | – | – |
| `double shin()` | – | – | – | – |
| `double footLength()` | – | – | – | – |
| `double phase()` | – | – | – | – |

## `FootPlanting2D.Pose`

```text
static final record FootPlanting2D.Pose
```

Gelöste Beinpose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hipX` | `double` | Hüfte X |
| `hipY` | `double` | Hüfte Y |
| `kneeX` | `double` | Knie X |
| `kneeY` | `double` | Knie Y |
| `heelX` | `double` | Ferse X |
| `heelY` | `double` | Ferse Y |
| `toeX` | `double` | Spitze X |
| `toeY` | `double` | Spitze Y |
| `planted` | `boolean` | `true` in der Standphase |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(double hipX, double hipY, double kneeX, double kneeY, double heelX, double heelY, double toeX, double toeY, boolean planted)` | – | `hipX`<br>`hipY`<br>`kneeX`<br>`kneeY`<br>`heelX`<br>`heelY`<br>`toeX`<br>`toeY`<br>`planted` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double hipX()` | – | – | – | – |
| `double hipY()` | – | – | – | – |
| `double kneeX()` | – | – | – | – |
| `double kneeY()` | – | – | – | – |
| `double heelX()` | – | – | – | – |
| `double heelY()` | – | – | – | – |
| `double toeX()` | – | – | – | – |
| `double toeY()` | – | – | – | – |
| `boolean planted()` | – | – | – | – |
