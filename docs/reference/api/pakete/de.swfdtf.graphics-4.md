# `de.swfdtf.graphics`: DioramaTurntable bis FramingTransposer.Settings

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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
| `static int atlasGeneration()` | Zähler, der steigt, sobald Atlanten verworfen werden. Wer ein Layout aufbewahrt, baut es dann neu. | – | aktueller Stand | – |
| `float getGlobalTextScale()` | Returns the active global text scale multiplier. | – | active global text scale multiplier (default `1.0f`) | – |
| `void setLocaleTextScale(float factor)` | Setzt den Schriftfaktor der Sprache (`#1980`). | `factor`: Faktor (`> 0`) | – | – |
| `void setDeviceTextScale(float deviceTextScale)` | Setzt den gerätebedingten Schriftfaktor (`#5553`); er wirkt zusätzlich zur Spielereinstellung. | `deviceTextScale`: Faktor größer 0 | – | – |
| `FontManager setMinimumFontSize(float sizePx)` | Legt die kleinste Schriftgröße in logischen Pixeln fest, etwa für Handhelds (`#1958`). | `sizePx`: Mindestgröße; unter 6 gilt 6 | `this` | – |
| `float scaleFontSize(float requestedSizePx)` | Computes an accessibility-scaled pixel font size using `getGlobalTextScale()`. | `requestedSizePx`: requested pixel font size | scaled pixel size clamped to at least `6.0f` | – |
| `float getAccessibilityExtraKerning()` | Returns extra per-character kerning added by accessibility settings. | – | `1.5f` when `isDyslexiaFriendlyMode()` is active, otherwise `0.0f` | – |
| `FontManager setReadingTypography(float newLetterSpacing, float newWordSpacing, float newLineHeight)` | Legt Zeichenabstand, zusätzlichen Wortabstand und Mindestzeilenhöhe des Lesbarkeitsmodus fest (`#1835`). Wirkt nur bei `isDyslexiaFriendlyMode()`. | `newLetterSpacing`: Pixel zwischen Zeichen<br>`newWordSpacing`: zusätzliche Pixel je Leerzeichen<br>`newLineHeight`: Mindest-Zeilenfaktor (`0` = keiner) | `this` | – |
| `float getAccessibilityWordSpacing()` | Zusätzlicher Wortabstand. | – | Pixel, außerhalb des Lesbarkeitsmodus `0` | – |
| `float getAccessibilityMinimumLineHeight()` | Mindest-Zeilenfaktor. | – | Faktor, außerhalb des Lesbarkeitsmodus `0` | – |
| `float getAccessibilityLineSpacingMultiplier()` | Returns the accessibility line spacing multiplier. | – | `1.25f` when `isDyslexiaFriendlyMode()` is active, otherwise `1.0f` | – |
| `FontAtlas getAtlas(String fontPath, float sizePx, boolean uploadGl)` | Retrieves or bakes a cached `FontAtlas` for the given font path and pixel size. If `fontPath` is `null` or blank, the configured default (or dyslexia font when active) is resolved, falling back cleanly to `FontAtlas#createBuiltinFallback(float, boolean)` if no font asset is available. | `fontPath`: optional font path/key (`null` selects default font)<br>`sizePx`: requested pixel height<br>`uploadGl`: whether to ensure the returned atlas is uploaded to OpenGL | non-null cached `FontAtlas` | – |
| `FontManager addFallbackFont(String fontKey)` | Appends a secondary fallback font path/key (e.g. `NotoSansCJK` or an Emoji font) to the glyph fallback chain consulted when the primary font lacks a codepoint. | `fontKey`: font key or path (non-blank) | `this` for fluent chaining | – |
| `List<String> getFallbackFontChain()` | Returns an unmodifiable view of configured secondary fallback font keys in priority order. | – | ordered fallback font keys | – |
| `void clearFallbackFonts()` | Clears the secondary fallback font chain. | – | – | – |
| `FontAtlas resolveAtlasForCodepoint(String primaryFontKey, float sizePx, int codepoint, boolean uploadGl)` | Resolves the first `FontAtlas` (primary font, then configured fallback chain) containing a real glyph for `codepoint`, avoiding replacement tofu boxes (`U+25A1`) when a fallback font covers CJK, symbol, or Emoji codepoints. | `primaryFontKey`: optional primary font key<br>`sizePx`: target pixel height<br>`codepoint`: Unicode codepoint<br>`uploadGl`: whether to ensure GL texture upload | primary or fallback `FontAtlas` | – |
| `void dispose()` | Disposes all cached `FontAtlas` instances and clears font caches. | – | – | – |
| `void close()` | Alias for `dispose()` supporting try-with-resources. | – | – | – |
| `boolean isDisposed()` | Returns whether this font manager has been disposed. | – | `true` if `dispose()` has been called | – |
| `int getCachedAtlasCount()` | Returns the number of cached `FontAtlas` entries. | – | number of cached `FontAtlas` entries currently held | – |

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

## `FootprintTrail`

```text
final class FootprintTrail
```

Fußspuren in Schnee oder Schlamm: Eindruck in die Bodenhöhe plus daraus abgeleitete Normal-Decals, gespeist von Fuß-Kontaktpunkten, in einem Ringpuffer fester Größe (`#1733`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootprintTrail(int capacity, double length, double width, double depth, double lifetime)` | Erzeugt den Ringpuffer. | `capacity`: maximale Zahl gleichzeitiger Spuren<br>`length`: Abdrucklänge<br>`width`: Abdruckbreite<br>`depth`: Eindrucktiefe<br>`lifetime`: Lebensdauer in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onFootContact(Vec3 contact, double heading)` | Setzt eine Spur an einem Fuß-Kontaktpunkt; bei vollem Puffer ersetzt sie die älteste. | `contact`: Kontaktpunkt<br>`heading`: Laufrichtung in Radiant (0 = +X) | – | – |
| `void update(double dt, double snowfallPerSecond)` | Schreibt Zeit und Schneefall fort. | `dt`: Zeitschritt<br>`snowfallPerSecond`: neu gefallene Schneehöhe je Sekunde (0 bei Schlamm) | – | – |
| `int size()` | `{@return Zahl belegter Pufferplätze, nie größer als capacity()}` | – | – | – |
| `int capacity()` | `{@return Puffergröße}` | – | – | – |
| `double alphaOf(int age)` | Deckkraft einer Spur. | `age`: 0 = neueste | 0..1 | – |
| `double heightOffset(double x, double z)` | Höhenversatz des Bodens (0 oder negativ). | `x`: Weltposition x<br>`z`: Weltposition z | Versatz | – |
| `float[] bakeNormals(double originX, double originZ, double size, int resolution)` | Backt das Normal-Decal eines Bodenausschnitts (RGB je Texel, Y oben, Bereich -1..1). | `originX`: linke Kante<br>`originZ`: vordere Kante<br>`size`: Kantenlänge<br>`resolution`: Texel je Kante | `resolution*resolution*3` Werte | – |

## `FootstepEventDetector`

```text
final class FootstepEventDetector
```

Erkennt Fußtritt-Ereignisse genau dann, wenn ein Fußknochen die Bodenschwelle von oben nach unten unterschreitet (`#1184`). Pro Fuß wird der Zeitpunkt des Unterschreitens zwischen zwei Abtastwerten linear interpoliert; auch die Weltkoordinate des Fußes wird an diesem Zeitpunkt interpoliert. Jeder Gehzyklus mit genau einem Abwärtsdurchgang eines Fußes erzeugt damit genau ein Ereignis je Fuß.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootstepEventDetector(double threshold)` | Erzeugt einen Detektor mit fester Bodenschwelle. | `threshold`: Bodenschwelle der Fußhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(double time, double leftHeight, double leftX, double rightHeight, double rightX, List<FootstepEventDetector.FootstepEvent> out)` | Verarbeitet einen Abtastwert beider Füße und hängt entstandene Ereignisse an `out` an. | `time`: Zeitpunkt des Abtastwerts, streng monoton steigend<br>`leftHeight`: Höhe des linken Fußknochens<br>`leftX`: Weltkoordinate X des linken Fußes<br>`rightHeight`: Höhe des rechten Fußknochens<br>`rightX`: Weltkoordinate X des rechten Fußes<br>`out`: Ziel für entstandene Ereignisse | – | – |

## `FootstepEventDetector.Foot`

```text
static final enum FootstepEventDetector.Foot
```

Fuß, der das Ereignis erzeugt hat.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Linker Fuß. |
| `RIGHT` | Rechter Fuß. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FootstepEventDetector.Foot[] values()` | – | – | – | – |
| `static FootstepEventDetector.Foot valueOf(String name)` | – | `name` | – | – |

## `FootstepEventDetector.FootstepEvent`

```text
static final record FootstepEventDetector.FootstepEvent
```

Ein Fußtritt-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `foot` | `FootstepEventDetector.Foot` | Fuß |
| `time` | `double` | interpolierte Zeit des Bodenkontakts |
| `worldX` | `double` | interpolierte Weltkoordinate X des Fußes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootstepEvent(FootstepEventDetector.Foot foot, double time, double worldX)` | – | `foot`<br>`time`<br>`worldX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FootstepEventDetector.Foot foot()` | – | – | – | – |
| `double time()` | – | – | – | – |
| `double worldX()` | – | – | – | – |

## `ForceField2D`

```text
final record ForceField2D
```

Räumlich begrenzte Kraftfelder: Förderbänder, Windtunnel, Drag- und Wirbelzonen (`#1094`). Ein Feld wirkt, solange der Bezugspunkt eines Körpers in seinem Rechteck liegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `ForceField2D.Kind` | Art des Feldes |
| `minX` | `double` | linke Kante |
| `minY` | `double` | obere Kante |
| `maxX` | `double` | rechte Kante |
| `maxY` | `double` | untere Kante |
| `x` | `double` | Bandgeschwindigkeit bzw. Beschleunigung X; bei Drag der Beiwert je Sekunde; bei Wirbel die Stärke |
| `y` | `double` | Bandgeschwindigkeit bzw. Beschleunigung Y; sonst ungenutzt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ForceField2D(ForceField2D.Kind kind, double minX, double minY, double maxX, double maxY, double x, double y)` | – | `kind`<br>`minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contains(double px, double py)` | Enthält das Feld den Punkt? | `px`: Punkt X<br>`py`: Punkt Y | `true` innerhalb (Ränder inklusive) | – |
| `static ForceField2D.Effect sample(List<ForceField2D> fields, double px, double py, double vx, double vy)` | Summiert die Wirkung der Felder. | `fields`: Felder<br>`px`: Bezugspunkt X<br>`py`: Bezugspunkt Y<br>`vx`: Eigengeschwindigkeit X<br>`vy`: Eigengeschwindigkeit Y | Gesamtwirkung | – |
| `static void step(PlatformerMotor2D motor, List<ForceField2D> fields, double dt, double moveX, boolean jumpPressed)` | Schritt eines `PlatformerMotor2D` durch die Felder. Bezugspunkt ist die Fußmitte; Bandbewegung wird mit Kollision ausgeführt, ohne die Eigengeschwindigkeit zu verändern. | `motor`: Motor<br>`fields`: Felder<br>`dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe<br>`jumpPressed`: Sprungtaste in diesem Tick | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ForceField2D.Kind kind()` | – | – | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `ForceField2D.Effect`

```text
static final record ForceField2D.Effect
```

Wirkung aller Felder an einem Punkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `carryX` | `double` | mitführende Geschwindigkeit X |
| `carryY` | `double` | mitführende Geschwindigkeit Y |
| `ax` | `double` | Beschleunigung X |
| `ay` | `double` | Beschleunigung Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Effect(double carryX, double carryY, double ax, double ay)` | – | `carryX`<br>`carryY`<br>`ax`<br>`ay` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double carryX()` | – | – | – | – |
| `double carryY()` | – | – | – | – |
| `double ax()` | – | – | – | – |
| `double ay()` | – | – | – | – |

## `ForceField2D.Kind`

```text
static final enum ForceField2D.Kind
```

Art eines Feldes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONVEYOR` | Trägt den Körper mit fester Geschwindigkeit mit. |
| `ACCELERATION` | Konstante Beschleunigung (Wind). |
| `DRAG` | Bremst proportional zur Geschwindigkeit. |
| `VORTEX` | Tangentiale Beschleunigung um die Feldmitte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ForceField2D.Kind[] values()` | – | – | – | – |
| `static ForceField2D.Kind valueOf(String name)` | – | `name` | – | – |

## `FormationMovement2D`

```text
final class FormationMovement2D
```

Formationsbewegung mehrerer Begleiter um einen Anführer (`#1097`). Slots liegen im Bezugssystem des Anführers (`back`: hinter ihm, `side`: rechts von ihm bei Bildschirmkoordinaten). Die Formation dreht sich starr mit dem Bewegungsvektor; Abstände zwischen den Slots bleiben damit erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormationMovement2D(List<FormationMovement2D.Slot> slots, double initialHeading)` | Erzeugt eine Formation. | `slots`: Slots<br>`initialHeading`: Ausrichtung in rad, solange der Anführer steht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<FormationMovement2D.Slot> wedge(int count, double spacing)` | Keil hinter dem Anführer, abwechselnd links und rechts. | `count`: Begleiter<br>`spacing`: Reihen- und Seitenabstand | Slots | – |
| `static List<FormationMovement2D.Slot> circle(int count, double radius)` | Gleichmäßiger Kreis um den Anführer. | `count`: Begleiter<br>`radius`: Radius | Slots | – |
| `static List<FormationMovement2D.Slot> escort(int count, double spacing)` | Eskorte in Zweierreihen neben und hinter dem Anführer. | `count`: Begleiter<br>`spacing`: Abstand | Slots | – |
| `List<FormationMovement2D.Pose> update(double leaderX, double leaderY, double leaderVx, double leaderVy)` | Berechnet die Posen der Begleiter. | `leaderX`: Anführer X<br>`leaderY`: Anführer Y<br>`leaderVx`: Geschwindigkeit X<br>`leaderVy`: Geschwindigkeit Y | Posen in Slot-Reihenfolge | – |

## `FormationMovement2D.Pose`

```text
static final record FormationMovement2D.Pose
```

Zustand eines Begleiters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position X |
| `y` | `double` | Position Y |
| `heading` | `double` | Ausrichtung in rad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(double x, double y, double heading)` | – | `x`<br>`y`<br>`heading` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double heading()` | – | – | – | – |

## `FormationMovement2D.Slot`

```text
static final record FormationMovement2D.Slot
```

Anker-Slot relativ zum Anführer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `back` | `double` | Abstand nach hinten |
| `side` | `double` | seitlicher Versatz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slot(double back, double side)` | – | `back`<br>`side` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double back()` | – | – | – | – |
| `double side()` | – | – | – | – |

## `FractureMeshSplitter`

```text
final class FractureMeshSplitter
```

Zerlegt ein Sprite entlang eines Voronoi-Musters in einzelne Scherben-Meshes mit exakten UVs und Masseneigenschaften für die Physik (`#1550`). Jede Zelle entsteht, indem das Sprite-Rechteck nacheinander an den Mittelsenkrechten zu allen anderen Keimen beschnitten wird (Halbebenen-Clipping in `double`). Die Zellen sind konvex, überdecken das Sprite lückenlos und werden als Fächer trianguliert. Lokale Koordinaten sind das Sprite-Rechteck `[0, w] × [0, h]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] randomSites(double width, double height, int count, long seed)` | Erzeugt gleichverteilte, reproduzierbare Keime. | `width`: Sprite-Breite<br>`height`: Sprite-Höhe<br>`count`: Anzahl<br>`seed`: Startwert | Keime `x,y,…` | – |
| `static List<FractureMeshSplitter.Shard> split(double width, double height, double[] sites, double[] uvRect)` | Zerlegt das Sprite; doppelte Keime zählen nur einmal. | `width`: Sprite-Breite (`> 0`)<br>`height`: Sprite-Höhe (`> 0`)<br>`sites`: Keime `x,y,…` (mindestens einer, innerhalb oder auf dem Rand des Sprites)<br>`uvRect`: UV-Ausschnitt `u0,v0,u1,v1` des Sprites im Atlas | Scherben | `IllegalArgumentException`: bei ungültigen Maßen oder Keimen außerhalb des Sprites |

## `FractureMeshSplitter.Shard`

```text
static final record FractureMeshSplitter.Shard
```

Eine Scherbe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `double[]` | Eckpunkte `x,y` relativ zum Schwerpunkt |
| `uvs` | `double[]` | Texturkoordinaten `u,v` je Eckpunkt |
| `triangles` | `int[]` | Indizes, je drei pro Dreieck |
| `centroidX` | `double` | Schwerpunkt X im Sprite |
| `centroidY` | `double` | Schwerpunkt Y im Sprite |
| `area` | `double` | Fläche (bei Dichte 1 zugleich die Masse) |
| `inertia` | `double` | polares Flächenträgheitsmoment um den Schwerpunkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shard(double[] positions, double[] uvs, int[] triangles, double centroidX, double centroidY, double area, double inertia)` | – | `positions`<br>`uvs`<br>`triangles`<br>`centroidX`<br>`centroidY`<br>`area`<br>`inertia` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] positions()` | – | – | – | – |
| `double[] uvs()` | – | – | – | – |
| `int[] triangles()` | – | – | – | – |
| `double centroidX()` | – | – | – | – |
| `double centroidY()` | – | – | – | – |
| `double area()` | – | – | – | – |
| `double inertia()` | – | – | – | – |

## `Framebuffer`

```text
final class Framebuffer
```

Offscreen OpenGL framebuffer object (FBO) backed by an `RGBA8` color texture attachment configured with `GL_LINEAR` filtering for aspect-preserving logical canvas rendering.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Framebuffer()` | Creates an uninitialized `Framebuffer` configured for `1920x1080`. | – | – |
| `Framebuffer(int width, int height)` | Creates an uninitialized `Framebuffer` with the specified dimensions. Call `init()` on an active OpenGL context before binding or reading pixels. | `width`: framebuffer width in pixels (`> 0`)<br>`height`: framebuffer height in pixels (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init()` | Allocates the OpenGL `RGBA8` color texture and FBO attachment, verifying completeness. If already initialized, disposes the previous FBO before re-allocating. | – | – | `IllegalStateException`: if the FBO fails OpenGL completeness checks |
| `void resize(int width, int height)` | Resizes the color attachment texture to `width x height`, allocating GPU objects if `init()` has not yet been called. | `width`: new width in pixels (`> 0`)<br>`height`: new height in pixels (`> 0`) | – | – |
| `void bind()` | Binds this framebuffer as the active render target and updates `glViewport` to its dimensions. | – | – | `IllegalStateException`: if the framebuffer has not been initialized |
| `void unbind()` | Binds the default window framebuffer (`0`). | – | – | – |
| `byte[] readPixelsRgba()` | Reads back the FBO color contents as tightly packed RGBA8 bytes in top-to-bottom row order (`row 0` is the top edge of the logical scene, `4 * width * height` bytes total). | – | top-to-bottom RGBA8 pixel byte array | `IllegalStateException`: if the framebuffer has not been initialized |
| `int getTextureId()` | Returns the OpenGL color texture ID. | – | OpenGL texture ID attached to color attachment 0, or `0` if uninitialized | – |
| `int getFboId()` | Returns the native OpenGL framebuffer object ID. | – | native OpenGL framebuffer object ID, or `0` if uninitialized | – |
| `int getWidth()` | Returns the framebuffer width in pixels. | – | framebuffer width in pixels | – |
| `int getHeight()` | Returns the framebuffer height in pixels. | – | framebuffer height in pixels | – |
| `boolean isInitialized()` | Returns whether the FBO and texture attachment are initialized. | – | `true` if the FBO and texture attachment are currently allocated | – |
| `void dispose()` | Releases the OpenGL framebuffer object and color texture attachment. Safe to invoke multiple times. | – | – | – |
| `void restoreAfterContextLoss()` | Stellt das FBO nach einem Kontextverlust im aktuellen Kontext neu her (`#5560`). Die alten Namen werden verworfen, nicht gelöscht (sie gehörten dem zerstörten Kontext). | – | – | – |
| `void forgetContextResources()` | Verwirft die GL-Namen ohne GL-Aufrufe (`#5560`). | – | – | – |

## `FramebufferProbe`

```text
final class FramebufferProbe
```

Analysen auf top-down RGBA8-Puffern eines Framebuffers: Luminanz-Histogramm, RGB-Parade und Pipetten-Abtastung (`#1381`, `#1399`). Die Luminanz nutzt ganzzahlige Gewichte `54 / 183 / 19`, die sich exakt zu `256` summieren. Ein vollweißer Pixel ergibt daher exakt den Wert `255`, also Luminanz `1.0` im rechten Randbereich des Histogramms.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BINS` | `int` | `256` | Anzahl der Histogramm-Bins pro Kanal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] lumaHistogram(byte[] rgba)` | Berechnet das Luminanz-Histogramm über alle Pixel. | `rgba`: top-down RGBA8-Bytes, Länge `width * height * 4` | 256 Bins, Index ist die Luminanz `0..255` | – |
| `static int[][] rgbParade(byte[] rgba)` | Berechnet die RGB-Parade: je ein Histogramm für Rot, Grün und Blau. | `rgba`: top-down RGBA8-Bytes | Array `[rot, grün, blau]` mit je 256 Bins | – |
| `static int luma(int r, int g, int b)` | Liefert die Luminanz eines Pixels mit ganzzahligen Gewichten. | `r`: Rotkanal `0..255`<br>`g`: Grünkanal `0..255`<br>`b`: Blaukanal `0..255` | Luminanz `0..255` | – |
| `static int[] sampleRgb(byte[] topDownRgba, int width, int height, float logicalX, float logicalY, float scale)` | Tastet die Farbe an einer logischen Fensterposition ab, z. B. nach einem Mausklick. Die Position liegt im Ursprung oben links, wie GLFW sie liefert. Sie wird mit dem Skalierungsfaktor (Retina) in Framebuffer-Pixel umgerechnet. Der Framebuffer-Puffer ist bereits top-down, eine weitere Spiegelung entfällt. | `topDownRgba`: top-down RGBA8-Bytes des Framebuffers<br>`width`: Framebuffer-Breite in Pixeln<br>`height`: Framebuffer-Höhe in Pixeln<br>`logicalX`: logische X-Koordinate im Fenster<br>`logicalY`: logische Y-Koordinate im Fenster, Ursprung oben<br>`scale`: Framebuffer-Pixel je logischer Einheit, z. B. `2.0` auf Retina | Farbe als `{r, g, b}` | `IllegalArgumentException`: wenn die Position außerhalb des Puffers liegt |
| `static String toHex(int[] rgb)` | Formatiert eine RGB-Farbe als Hex-Wert in Kleinbuchstaben. | `rgb`: Farbe als `{r, g, b}` | z. B. `"#1a2b3c"` | – |

## `FrameGraph2D`

```text
final class FrameGraph2D
```

Deklarativer Render-Graph für 2D-Render-Pässe (`#1422`). Pässe deklarieren, welche Texturen sie lesen und schreiben; die Ausführungsreihenfolge ergibt sich daraus als DAG (Kahn-Sortierung, bei Gleichstand Deklarationsreihenfolge). `compile(Set)` erkennt Zyklen (`FrameGraphCycleException` mit Zykluspfad), entfernt Pässe ohne Beitrag zu einem importierten Ziel oder Seiteneffekt, handelt je transienter Textur das Format aus (Präferenz des Schreibers ∩ Akzeptanz aller Leser ∩ Gerätefähigkeit, bevorzugt ein Format, für das bereits eine freie physische Textur existiert), berechnet Lebensdauern und legt transiente Texturen mit disjunkter Lebensdauer und gleichem Deskriptor auf dieselbe physische FBO-Textur (Aliasing). Zwischen Schreib- und Lesezugriffen werden Barrieren eingeplant. Die Planung ist rein CPU-seitig und headless; `Compiled#execute()` ruft die Pass-Callbacks in Reihenfolge auf, die dann die physischen Texturindizes auf GL-FBOs abbilden. Regeln: Jede transiente Textur hat genau einen schreibenden Pass (SSA-Form); importierte Texturen (z. B. der Backbuffer) haben höchstens einen Schreiber und werden nie aliasiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameGraph2D()` | Erzeugt einen leeren Render-Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameGraph2D aliasAwareFormatNegotiation(boolean enabled)` | Schaltet die aliasing-bewusste Formataushandlung um (Standard: an). Aus = stets das erste passende Format. | `enabled`: `true` für aliasing-bewusste Wahl | dieser Graph | – |
| `FrameGraph2D.ResourceHandle createTexture(String name, int width, int height, GpuTextureFormat... preferred)` | Deklariert eine transiente Textur, deren Speicher der Graph verwaltet. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`preferred`: Formatpräferenzen des Schreibers, absteigend (mindestens eine) | Handle | `IllegalArgumentException`: bei ungültigen Abmessungen oder ohne Format |
| `FrameGraph2D.ResourceHandle importTexture(String name, int width, int height, GpuTextureFormat format)` | Importiert eine extern verwaltete Textur (z. B. Backbuffer); sie wird nie aliasiert. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`format`: festes Format | Handle | – |
| `FrameGraph2D.Pass addPass(String name, FrameGraph2D.PassExecutor executor)` | Deklariert einen Pass. | `name`: eindeutiger Name<br>`executor`: Callback | Pass zur Deklaration der Zugriffe | `IllegalArgumentException`: bei doppeltem Namen |
| `FrameGraph2D.Compiled compile(Set<GpuTextureFormat> supportedFormats)` | Kompiliert den Graphen: Validierung, Zyklenerkennung, Culling, Sortierung, Formataushandlung, Aliasing und Barrierenplanung. | `supportedFormats`: vom Gerät unterstützte Render-Target-Formate | kompilierter Ausführungsplan | `FrameGraphCycleException`: bei zirkulären Abhängigkeiten<br>`IllegalStateException`: bei mehrfach/nie geschriebenen Texturen oder unlösbarer Formataushandlung |

## `FrameGraph2D.Access`

```text
static final enum FrameGraph2D.Access
```

Zugriffszustand einer Textur für die Barrierenplanung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDEFINED` | Inhalt undefiniert (frisch allokiert oder durch Aliasing verworfen). |
| `RENDER_TARGET_WRITE` | Als Render-Target-/Color-Attachment beschrieben. |
| `SHADER_READ` | Als Textur im Shader gelesen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameGraph2D.Access[] values()` | – | – | – | – |
| `static FrameGraph2D.Access valueOf(String name)` | – | `name` | – | – |

## `FrameGraph2D.Barrier`

```text
static final record FrameGraph2D.Barrier
```

Eingeplante Zustandsbarriere vor einem Pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resource` | `String` | virtuelle Textur |
| `physical` | `String` | physischer Schlüssel (`"T<n>"` für transiente, `"import:<name>"` für importierte) |
| `before` | `FrameGraph2D.Access` | Zustand vor der Barriere |
| `after` | `FrameGraph2D.Access` | Zustand nach der Barriere |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Barrier(String resource, String physical, FrameGraph2D.Access before, FrameGraph2D.Access after)` | – | `resource`<br>`physical`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String resource()` | – | – | – | – |
| `String physical()` | – | – | – | – |
| `FrameGraph2D.Access before()` | – | – | – | – |
| `FrameGraph2D.Access after()` | – | – | – | – |

## `FrameGraph2D.Compiled`

```text
final class FrameGraph2D.Compiled
```

Kompilierter, ausführbarer Plan.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> passOrder()` | Liefert die Ausführungsreihenfolge der verbliebenen Pässe. | – | Pass-Namen in Reihenfolge | – |
| `List<String> culledPasses()` | Liefert die entfernten Pässe (ohne Beitrag zu einem Ziel oder Seiteneffekt). | – | Pass-Namen | – |
| `int transientResourceCount()` | Liefert die Anzahl der genutzten transienten (virtuellen) Texturen = FBO-Allokationen ohne Aliasing. | – | Anzahl | – |
| `int physicalTextureCount()` | Liefert die Anzahl der physischen Texturen nach Aliasing = tatsächliche FBO-Allokationen. | – | Anzahl | – |
| `List<FrameGraph2D.PhysicalTexture> physicalTextures()` | Liefert die physischen Texturen. | – | unveränderliche Liste | – |
| `double allocationReduction()` | Liefert die relative Einsparung an FBO-Allokationen gegenüber einer Allokation je transienter Textur. | – | Anteil `0..1` | – |
| `int physicalIndex(FrameGraph2D.ResourceHandle handle)` | Liefert den physischen Index einer Textur. | `handle`: virtuelle Textur | Index, `-1` für importierte oder entfernte | – |
| `GpuTextureFormat format(FrameGraph2D.ResourceHandle handle)` | Liefert das ausgehandelte Format. | `handle`: virtuelle Textur | Format oder `null`, wenn ungenutzt | – |
| `int[] lifetime(FrameGraph2D.ResourceHandle handle)` | Liefert die Lebensdauer als Pass-Indizes der Ausführungsreihenfolge. | `handle`: virtuelle Textur | `{erster, letzter}`, `{-1, -1}` wenn ungenutzt | – |
| `List<FrameGraph2D.Barrier> barriersBefore(String passName)` | Liefert die vor einem Pass einzuplanenden Barrieren. | `passName`: Pass-Name | Barrieren (leer bei unbekanntem/entferntem Pass) | – |
| `void execute()` | Führt alle Pässe in Reihenfolge aus. | – | – | – |

## `FrameGraph2D.FrameGraphCycleException`

```text
static final class FrameGraph2D.FrameGraphCycleException extends IllegalStateException
```

Ausnahme für zirkuläre Pass-Abhängigkeiten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> cycle()` | Liefert den gefundenen Zyklus als Pass-Namen. | – | Zykluspfad, erster und letzter Eintrag identisch | – |

## `FrameGraph2D.Pass`

```text
final class FrameGraph2D.Pass
```

Deklarierter Pass; Zugriffe werden fluent ergänzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Pass-Namen. | – | Name | – |
| `FrameGraph2D.Pass reads(FrameGraph2D.ResourceHandle handle, GpuTextureFormat... accepted)` | Deklariert einen Lesezugriff. | `handle`: gelesene Textur<br>`accepted`: akzeptierte Formate (leer = beliebig) | dieser Pass | – |
| `FrameGraph2D.Pass writes(FrameGraph2D.ResourceHandle handle)` | Deklariert einen Schreibzugriff (Color-Attachment; mehrere Schreibziele = MRT). | `handle`: geschriebene Textur | dieser Pass | – |
| `FrameGraph2D.Pass sideEffect()` | Markiert den Pass als Seiteneffekt (wird nie entfernt, z. B. Readback oder Screenshot). | – | dieser Pass | – |

## `FrameGraph2D.PassContext`

```text
static interface FrameGraph2D.PassContext
```

Ausführungskontext eines Passes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String passName()` | Liefert den Namen des laufenden Passes. | – | Pass-Name | – |
| `int physicalTexture(FrameGraph2D.ResourceHandle handle)` | Liefert den physischen Texturindex einer transienten Textur (`-1` für importierte). | `handle`: virtuelle Textur | physischer Index | – |
| `GpuTextureFormat format(FrameGraph2D.ResourceHandle handle)` | Liefert das ausgehandelte Format einer Textur. | `handle`: virtuelle Textur | Format | – |

## `FrameGraph2D.PassExecutor`

```text
static interface FrameGraph2D.PassExecutor
```

Callback eines Passes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void execute(FrameGraph2D.PassContext context)` | Führt den Pass aus. | `context`: Ausführungskontext | – | – |

## `FrameGraph2D.PhysicalTexture`

```text
static final record FrameGraph2D.PhysicalTexture
```

Physische Textur (ein FBO-Color-Attachment) nach dem Aliasing.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | physischer Index |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `format` | `GpuTextureFormat` | ausgehandeltes Format |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicalTexture(int index, int width, int height, GpuTextureFormat format)` | – | `index`<br>`width`<br>`height`<br>`format` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long bytes()` | Liefert den Speicherbedarf der Textur. | – | Bytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `GpuTextureFormat format()` | – | – | – | – |

## `FrameGraph2D.ResourceHandle`

```text
static final record FrameGraph2D.ResourceHandle
```

Handle einer virtuellen Textur im Graphen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | fortlaufende ID |
| `name` | `String` | Anzeigename |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourceHandle(int id, String name)` | – | `id`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `FrameGraph3D`

```text
final class FrameGraph3D
```

Deklarativer Render-Graph für 3D-Render-Pässe (`#1622`). Baut auf `FrameGraph2D` auf (Sortierung, Zyklenerkennung, Culling, Formataushandlung, Lebensdauer-Analyse und transientes Aliasing werden wiederverwendet) und ergänzt, was 3D-Pässe zusätzlich brauchen: • Pass-Kategorien (`PassKind`: Depth-Prepass, Shadow, Light-Culling, Forward+/G-Buffer, Lighting, Volumetrics, Post-FX, Present), • getrennte Color- und Depth-Targets (`GpuTextureFormat#isDepth()`) mit der Regel „höchstens ein Depth-Attachment je Pass“, • VRAM-Bilanz: Speicherbedarf mit und ohne Aliasing (`Compiled#vramSavings()`). Transiente Targets mit disjunkter Lebensdauer und gleichem Deskriptor (Größe, Format) erhalten dasselbe physische Textur-Handle (`Compiled#physicalHandle(FrameGraph2D.ResourceHandle)`). Die Ausführungsreihenfolge folgt den Datenabhängigkeiten, bei Gleichstand der Deklarationsreihenfolge — wer z. B. Shadow-Kaskaden und deren Auflösung in eine Screen-Space-Schattenmaske verschränkt deklariert, lässt alle Kaskaden auf eine physische Shadow-Map fallen. Die Planung ist headless; das Abbilden der physischen Handles auf GL-FBOs übernehmen die Pass-Callbacks.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameGraph3D()` | Erzeugt einen leeren 3D-Render-Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameGraph2D.ResourceHandle createColorTarget(String name, int width, int height, GpuTextureFormat... preferred)` | Deklariert ein transientes Color-Target. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`preferred`: Formatpräferenzen (keine Tiefenformate) | Handle | `IllegalArgumentException`: bei Tiefenformaten, fehlendem Format oder ungültiger Größe |
| `FrameGraph2D.ResourceHandle createDepthTarget(String name, int width, int height, GpuTextureFormat... preferred)` | Deklariert ein transientes Depth-Target (Tiefenpuffer oder Shadow-Map). | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`preferred`: Formatpräferenzen (nur Tiefenformate) | Handle | `IllegalArgumentException`: bei Farbformaten, fehlendem Format oder ungültiger Größe |
| `FrameGraph2D.ResourceHandle importTarget(String name, int width, int height, GpuTextureFormat format)` | Importiert ein extern verwaltetes Target (Backbuffer, History-Puffer); es wird nie aliasiert. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`format`: festes Format | Handle | – |
| `FrameGraph3D.Pass addPass(String name, FrameGraph3D.PassKind kind, FrameGraph2D.PassExecutor executor)` | Deklariert einen Pass. | `name`: eindeutiger Name<br>`kind`: Kategorie<br>`executor`: Callback | Pass zur Deklaration der Zugriffe | `IllegalArgumentException`: bei doppeltem Namen |
| `FrameGraph3D.Compiled compile(Set<GpuTextureFormat> supportedFormats)` | Kompiliert den Graphen (siehe `FrameGraph2D#compile(Set)`). | `supportedFormats`: vom Gerät unterstützte Formate (Color und Depth) | kompilierter Plan | `FrameGraph2D.FrameGraphCycleException`: bei zirkulären Abhängigkeiten<br>`IllegalStateException`: bei SSA-Verletzungen oder unlösbarer Formataushandlung |

## `FrameGraph3D.Compiled`

```text
final class FrameGraph3D.Compiled
```

Kompilierter 3D-Ausführungsplan.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameGraph2D.Compiled plan()` | Liefert den zugrunde liegenden Plan (Lebensdauern, Barrieren, Formate). | – | 2D-Plan | – |
| `List<String> passOrder()` | Liefert die Ausführungsreihenfolge. | – | Pass-Namen | – |
| `FrameGraph3D.PassKind passKind(String passName)` | Liefert die Kategorie eines Passes. | `passName`: Pass-Name | Kategorie | `IllegalArgumentException`: bei unbekanntem Pass |
| `List<FrameGraph2D.ResourceHandle> colorAttachments(String passName)` | Liefert die Color-Attachments eines Passes in Deklarationsreihenfolge. | `passName`: Pass-Name | Targets (leer für reine Depth-Pässe) | – |
| `FrameGraph2D.ResourceHandle depthAttachment(String passName)` | Liefert das Depth-Attachment eines Passes. | `passName`: Pass-Name | Target oder `null` | – |
| `int physicalHandle(FrameGraph2D.ResourceHandle handle)` | Liefert das physische Textur-Handle eines transienten Targets. | `handle`: virtuelles Target | physischer Index, `-1` für importierte oder entfernte Targets | – |
| `long vramBytesWithoutAliasing()` | Liefert den VRAM-Bedarf, wenn jedes genutzte transiente Target eine eigene Textur bekäme. | – | Bytes | – |
| `long vramBytesWithAliasing()` | Liefert den VRAM-Bedarf der physischen Texturen nach Aliasing. | – | Bytes | – |
| `double vramSavings()` | Liefert die relative VRAM-Einsparung durch Aliasing. | – | Anteil `0..1` | – |
| `void execute()` | Führt alle Pässe in Reihenfolge aus. | – | – | – |

## `FrameGraph3D.Pass`

```text
final class FrameGraph3D.Pass
```

Deklarierter 3D-Pass; Zugriffe werden fluent ergänzt und an `FrameGraph2D.Pass` weitergereicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Pass-Namen. | – | Name | – |
| `FrameGraph3D.PassKind kind()` | Liefert die Kategorie. | – | Pass-Kategorie | – |
| `FrameGraph3D.Pass reads(FrameGraph2D.ResourceHandle handle, GpuTextureFormat... accepted)` | Deklariert einen Lesezugriff (Textur-Sampling oder Depth-Test gegen ein fremdes Depth-Target). | `handle`: gelesenes Target<br>`accepted`: akzeptierte Formate (leer = beliebig) | dieser Pass | – |
| `FrameGraph3D.Pass writes(FrameGraph2D.ResourceHandle handle)` | Deklariert einen Schreibzugriff; Depth-Targets werden zum Depth-Attachment, alle anderen zu Color-Attachments (mehrere = MRT). | `handle`: geschriebenes Target | dieser Pass | `IllegalStateException`: wenn der Pass bereits ein Depth-Target schreibt |
| `FrameGraph3D.Pass sideEffect()` | Markiert den Pass als Seiteneffekt (wird nie entfernt). | – | dieser Pass | – |

## `FrameGraph3D.PassKind`

```text
static final enum FrameGraph3D.PassKind
```

Kategorie eines 3D-Passes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEPTH_PREPASS` | Tiefen-Vorpass (Early-Z, ggf. Bewegungsvektoren). |
| `SHADOW` | Shadow-Map-Pass (eine Kaskade bzw. ein Licht). |
| `LIGHT_CULLING` | Clustered-Light-Culling (Froxel-Zuweisung). |
| `FORWARD_PLUS` | Clustered-Forward+-Hauptpass. |
| `GBUFFER` | Deferred-G-Buffer-Pass. |
| `LIGHTING` | Beleuchtungs-/Auflösungs-Pass (z. B. Deferred-Lighting, Schattenmaske, SSAO). |
| `VOLUMETRIC` | Volumetrische Effekte (Nebel, Lichtschächte). |
| `POST_FX` | Nachbearbeitung (Bloom, Tonemapping, AA). |
| `PRESENT` | Ausgabe in den Backbuffer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameGraph3D.PassKind[] values()` | – | – | – | – |
| `static FrameGraph3D.PassKind valueOf(String name)` | – | `name` | – | – |

## `FramingTransposer`

```text
final class FramingTransposer
```

Cinemachine-artiger Framing-Transposer mit Dead-Zone und Soft-Zone (`#1639`). Der Transposer verschiebt eine `VirtualCamera` (nur die Position, die Orientierung bleibt) so, dass das Ziel relativ zu zwei Bildschirmzonen liegt. Alle Zonen sind Halbausdehnungen in normierten Bildschirmkoordinaten (`−1..1`, Bildmitte `0`): • Dead-Zone: Bewegt sich das Ziel innerhalb, bleibt die Kamera bitgenau unverändert (es wird dasselbe `VirtualCamera.State`-Objekt zurückgegeben). • Soft-Zone: Zwischen Dead- und Soft-Zonen-Rand wird die Kamera mit der Dämpfungskonstante (`1 − e^(−dt/damping)`, bildratenunabhängig) nachgeführt, bis das Ziel wieder am Dead-Zone-Rand liegt. • Außerhalb der Soft-Zone wird hart abgeklemmt: Der Anteil jenseits des Soft-Zonen-Rands wird in demselben Tick ungedämpft nachgeholt, das Ziel liegt danach höchstens auf dem Soft-Zonen-Rand. Die Look-Ahead-Prädiktion verschiebt den Zielpunkt um `geglättete Geschwindigkeit · lookAheadTime` (Betrag auf `Settings#maxLookAhead()` geklemmt); die Geschwindigkeit wird aus aufeinanderfolgenden Zielpositionen gewonnen und mit `Settings#lookAheadSmoothing()` (Sekunden) geglättet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FramingTransposer(FramingTransposer.Settings settings, VirtualCamera.State initial)` | Erzeugt einen Transposer. | `settings`: Parameter<br>`initial`: Anfangszustand der Kamera (Orientierung, Sichtfeld und DoF bleiben erhalten) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualCamera.State state()` | Liefert den aktuellen Kamerazustand. | – | Zustand | – |
| `double[] screenPosition(Vec3 point)` | Liefert die normierte Bildschirmposition eines Weltpunkts für den aktuellen Zustand. | `point`: Weltpunkt | `{x, y}` in `−1..1` oder `null`, wenn der Punkt hinter der Kamera liegt | – |
| `VirtualCamera.State update(Vec3 target, double dt)` | Führt die Kamera um einen Zeitschritt nach. | `target`: Zielposition (Welt)<br>`dt`: Zeitschritt in Sekunden | neuer Kamerazustand; dasselbe Objekt wie zuvor, wenn die Kamera nicht bewegt wurde | – |

## `FramingTransposer.Settings`

```text
static final record FramingTransposer.Settings
```

Parameter des Transposers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `deadHalfWidth` | `double` | Dead-Zone-Halbbreite `0..1` |
| `deadHalfHeight` | `double` | Dead-Zone-Halbhöhe `0..1` |
| `softHalfWidth` | `double` | Soft-Zone-Halbbreite (`≥ deadHalfWidth`, `≤ 1`) |
| `softHalfHeight` | `double` | Soft-Zone-Halbhöhe (`≥ deadHalfHeight`, `≤ 1`) |
| `dampingX` | `double` | Dämpfungskonstante horizontal in Sekunden (`0` = sofort) |
| `dampingY` | `double` | Dämpfungskonstante vertikal in Sekunden (`0` = sofort) |
| `aspect` | `double` | Seitenverhältnis des Bildes |
| `lookAheadTime` | `double` | Vorausschauzeit in Sekunden (`0` = aus) |
| `lookAheadSmoothing` | `double` | Glättungszeit der Geschwindigkeit in Sekunden (`0` = ungeglättet) |
| `maxLookAhead` | `double` | größte Look-Ahead-Strecke in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(double deadHalfWidth, double deadHalfHeight, double softHalfWidth, double softHalfHeight, double dampingX, double dampingY, double aspect, double lookAheadTime, double lookAheadSmoothing, double maxLookAhead)` | Prüft die Parameter. | `deadHalfWidth`<br>`deadHalfHeight`<br>`softHalfWidth`<br>`softHalfHeight`<br>`dampingX`<br>`dampingY`<br>`aspect`<br>`lookAheadTime`<br>`lookAheadSmoothing`<br>`maxLookAhead` | `IllegalArgumentException`: bei Zonen außerhalb `[0, 1]`, Soft-Zone kleiner als Dead-Zone, negativen Zeiten oder nicht positivem Seitenverhältnis |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double deadHalfWidth()` | – | – | – | – |
| `double deadHalfHeight()` | – | – | – | – |
| `double softHalfWidth()` | – | – | – | – |
| `double softHalfHeight()` | – | – | – | – |
| `double dampingX()` | – | – | – | – |
| `double dampingY()` | – | – | – | – |
| `double aspect()` | – | – | – | – |
| `double lookAheadTime()` | – | – | – | – |
| `double lookAheadSmoothing()` | – | – | – | – |
| `double maxLookAhead()` | – | – | – | – |
