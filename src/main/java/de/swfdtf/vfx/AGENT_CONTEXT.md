# Package `de.swfdtf.vfx` — AGENT_CONTEXT

## Zweck des Pakets
Partikel-/VFX-System (P0-Welle 19, `#4825`/`#4826`): datengetriebene Emitter mit Modul-Stack und `.kagvfx`-Format sowie
eine Laufzeit mit globalem Partikelbudget, Prioritäts-Drosselung, CPU-/GPU-Planung und Instanz-Pool.

- **Datenmodell (`#4825`)**: `EmitterAsset` = Kopfdaten (Name, `VfxSimTarget`, Priorität, `maxParticles`, Zyklusdauer,
  Schleife) + geordneter Stack aus `VfxModule`s. Modultypen (`VfxModuleType`) gehören zu einer `VfxStage`
  (`SPAWN → INIT → UPDATE → RENDER`) und haben ein typisiertes Parameterschema (`VfxParamType`, Werte als `VfxParam`).
  Ungültige Stacks (absteigende Stufen, doppelte Module, kein Spawn-/Render-Modul, falsche Parametertypen, semantisch
  unsinnige Werte) werden im Konstruktor und beim Laden mit `VfxFormatException` abgelehnt. `toJson()`/`toBytes()`
  schreiben kanonisches JSON (feste Reihenfolge, `Float.toString`), `fromJson`/`fromBytes` lesen strikt (Gson-
  `JsonReader` mit `Strictness.STRICT`, keine unbekannten/doppelten Schlüssel) → byte-identischer Round-Trip.
- **Laufzeit (`#4826`)**: `VfxWorld` verwaltet Instanzen (Handles mit Generation, Pool mit Best-Fit nach CPU-Kapazität),
  teilt je Frame den Bedarf `min(maxParticles, lebend + Spawn)` nach Priorität (Gleichstand: ältere zuerst) aus dem
  globalen Budget (Standard 1 Mio.) und für CPU-Emitter zusätzlich aus dem CPU-Budget zu, simuliert CPU-Emitter als
  SoA-Arrays (allokationsfrei) und dispatcht GPU-Emitter über die SPI `GpuParticleBackend`. Ein Zeit-Governor senkt
  das CPU-Budget proportional, wenn ein Update das CPU-Zeitziel überschreitet. `HeadlessGpuParticleBackend` ist die
  headless Referenz (zählt Partikel analytisch, keine echte GPU).

**Einschränkungen:** Keine echte GPU-Simulation (nur SPI + analytische Referenz); Render-Module liefern nur Daten
(`writeRenderData` für CPU-Instanzen), kein Zeichnen; das bestehende 2D-`graphics.ParticleSystem` bleibt unverändert.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine internen Abhängigkeiten.
- Externe Bibliotheken: `com.google.gson` (`JsonReader`, `JsonToken`, `Strictness`) in `EmitterAsset`.
- Kein LWJGL (Fitness-Regel): die GL-Fassungen liegen im Grafikpaket (`GlParticleDevice`,
  `GlWaterCausticsRenderer`, `GlVolumetricLightRenderer`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `FluidSim2D` | `final class` | MAC-Gitter-Fluid: Vorticity, semi-Lagrange-Geschwindigkeit, Jacobi-Projektion, massenerhaltender Dichtetransport, RGBA-Textur `(u, v, dichte, curl)` (`#1442`). |
| `WaterCausticsPass` | `final class` | Gedämpfte Wellengleichung + Kaustiken `1/\|det J\|`; CPU-Referenz (`#1443`). |
| `VolumetricLight2D` | `final class` | God-Rays per Raymarch gegen RGBA-Occluder, `T = (1-a) + a·rgb` je Scheibe; CPU-Referenz (`#1448`). |
| `CpuEmitterExecutor` | `final class` | SoA-CPU-Emitter mit Kollisionsebenen und Ereignissen, ohne Vector-API (`#4843`). |
| `CpuParticleListener` (+ `Kind`) | `interface` | Empfänger für `COLLISION`/`DEATH` (`#4843`). |
| `GpuEmitterExecutor` | `final class` | Übersetzt Modul-Stack in Transform-Feedback-Shader (GL 4.1, kein Compute, keine Dead-List) (`#4842`). |
| `GpuParticleSimulator` | `final class` | Ping-Pong-Simulation + indirekter Draw über `ParticleDevice`; ohne SSBO/Bitonic-Sort/Vulkan (`#1441`). |
| `EmitterProgram` | `record` (paketintern) | Simulationswerte aus dem Modul-Stack für die Executoren (`#4842`, `#4843`). |
| `SpawnClock` | `final class` (paketintern) | Spawn-Zählung aus Rate/Burst/Zyklus (`#4842`, `#4843`). |
| `ParticleDevice` | `interface` | GPU-Gerät hinter den GPU-Executoren; GL-Fassung in `graphics` (`#1441`, `#4842`). |
| `VfxStage` | `enum` | Stufen `SPAWN`, `INIT`, `UPDATE`, `RENDER` in gültiger Stack-Reihenfolge (`#4825`). |
| `VfxParamType` | `enum` | Parametertypen `FLOAT`, `INT`, `BOOL`, `VEC3`, `COLOR`, `STRING` (`#4825`). |
| `VfxParam` (+ `FloatValue`, `IntValue`, `BoolValue`, `Vec3Value`, `ColorValue`, `TextValue`) | `sealed interface` | Typisierter Parameterwert; Gleitkommawerte müssen endlich sein (`#4825`). |
| `VfxModuleType` (+ `ParamSpec`) | `enum` | Modulkatalog mit Stufe und Parameterschema (Name, Typ, Standardwert, kanonische Reihenfolge) (`#4825`). |
| `VfxModule` | `record` | Modultyp + vollständige, typgeprüfte Parameter in Schema-Reihenfolge; `of(type, overrides)` (`#4825`). |
| `VfxSimTarget` | `enum` | Simulationsziel `CPU`, `GPU` (`#4825`, `#4826`). |
| `VfxFormatException` | `final class` | Ungültige `.kagvfx`-Daten oder ungültiger Modul-Stack (`#4825`). |
| `EmitterAsset` | `record` | Emitter mit Modul-Stack, Validierung, kanonischem JSON und strikter Lese-Funktion (`#4825`). |
| `GpuParticleBackend` | `interface` | SPI für GPU-Emitter (`allocate`, `dispatch`, `aliveCount`, `release`, `submitFrame`) (`#4826`). |
| `HeadlessGpuParticleBackend` | `final class` | Headless Referenz: analytische Partikelzahl je Slot, zählt Dispatches/Frames (`#4826`). |
| `VfxFrameStats` | `record` | Kennzahlen des letzten Updates (Zeit, Instanzen, gedrosselt, CPU-/GPU-Partikel, Zuteilung, CPU-Budget) (`#4826`). |
| `VfxWorld` | `final class` | VFX-Laufzeit mit Budget-Zuteilung nach Priorität, CPU-Simulation, GPU-Dispatch, Instanz-Pool, Zeit-Governor (`#4826`). |
| `VfxRandomStream` | `final class` | Seedbarer PCG32-Strom je Emitter-Instanz, `state()`/`restore` (`#4849`). |
| `EmitterShapeModule` (+ `Point`, `Sphere`, `Cone`, `Box`, `Torus`, `MeshSurface`, `Bones`) | `sealed interface` | Emitter-Formen, flächen- bzw. längengleichmäßig; `VfxWorld.setShape` (`#4846`). |
| `BezierCurve` / `ColorGradient` | `record` | Kubische Bezier-Kurve bzw. Farbverlauf über die normierte Lebenszeit (`#4845`). |
| `LifetimeCurveModule` (+ `Range`, `ColorRange`) | `record` | Farbe, Größe, Rotation, Geschwindigkeit über die Lebenszeit mit Zufallsbereich; `VfxWorld.setLifetimeCurves` (`#4845`). |
| `SubEmitterModule` (+ `Trigger`) | `record` | Kind-Emitter bei Geburt, Tod, Kollision mit Vererbung; `VfxWorld.addSubEmitter`, `setCollisionPlane` (`#4847`). |
| `VfxScriptApi` (+ `BoneSource`) | `final class` | `vfx.play/stop/attach/set` mit Typprüfung und Vervollständigung, driftfreies Folgen von Bones (`#4848`). |
| `RefractionDistortionPass` | `final class` | Snell-Brechung über Normal-Map auf RGBA-Puffern; `ior == 1` kopiert bit-identisch (`#1472`). |
| `WaterImpulseEmitter` | `final class` | Wellenfeld mit absorbierender Randzone; Dipol-Impulse je Lauf-Ereignis, Sprung-Impuls (`#1473`). |
| `CurlAdvectionModule` | `final class` | Divergenzfreies Curl-Noise-Feld aus Strömungspotential-Moden, RK2-Advektion (`#1474`). |
| `SdfParticleCollider` (+ `Field`) | `final class` | Partikel-Kollision an signiertem Distanzfeld, Normale per zentraler Differenz, Restitution (`#1475`). |
| `RibbonTrailMesh` | `final class` | Catmull-Rom-Ribbon mit konstanter Querschnittsnormale, Verjüngung und UV-Dehnung (`#1476`). |
| `LightningArcVfx` | `final class` | Midpoint-Displacement-Blitz mit exakten Endpunkten und HDR-Kern-/Halo-Raster (`#1477`). |
| `DeformableGroundPass` | `final class` | Displacement-Textur mit Abdruck, Schleifspur und byte-identischer Speicherung (`#1478`). |
| `ShockwaveRingPass` | `final class` | Ease-Out-Ring mit quadratischem Falloff (exakt 0.0 am Ende), Brechung und chromatische Aberration (`#1479`). |
| `VerletCloth2D` | `final class` | Verlet-Kette mit Windkopplung und Abstandsbedingungen, fixierter erster Knoten (`#1480`). |
| `OpticalFlowFlipbook` | `final class` | Block-Matching-Fluss und bewegungskompensierte Zwischenbilder ohne Geisterbild (`#1481`). |
| `LitSmokeFluid2D` | `final class` | Lichtmarschierung mit Selbstabschattung über ein Dichtefeld, lichtzugewandte Konturen (`#1519`). |
| `GrayScottFxPass` | `final class` | Gray-Scott-Reaktions-Diffusion mit Feed/Kill, begrenzt auf [0, 1] (`#1520`). |
| `FoliageBendField` | `final class` | Weltverfolgende Offset-Textur mit exponentiellem Zurückfedern (`#1521`). |
| `ThinFilmIridescence` | `final class` | Airy-Dünnschichtreflexion, CIE-Fit zu sRGB, Newton-Maxima (`#1529`). |
| `WetSurfacePass` | `final class` | Nass-Roughness und Kreiswellen-Regenpfützen, überdachte Zonen bleiben trocken (`#1545`). |
| `FluidParticleBridge` | `final class` | Partikel werden mit dem Geschwindigkeitsfeld eines `FluidSim2D` bilinear mitgeführt; CPU-Referenz (`#1546`). |
| `LayeredFogVolume` (+ `Light`) | `final class` | Geschichteter Nebel mit scrollendem fBm-Rauschen und lokaler Lichtfärbung; CPU-Raymarch (`#1547`). |
| `GpuBoidsPass` | `final class` | Schwarm nach Reynolds mit räumlichem Gitter; CPU-Referenz ohne Compute-Shader (`#1548`). |
| `SdfRayLaser` (+ `Sdf`, `Hit`, `Spark`) | `final class` | Strahl per Sphere-Tracing gegen ein 2D-Distanzfeld, Funken am Treffer; CPU-Referenz (`#1561`). |
| `ConfettiVfxEmitter` | `final class` | Drehende Rechtecke mit zweiseitiger Beleuchtung und Sekundärfarbe auf der Rückseite; ohne Backface-Culling (`#1575`). |
| `FrostCreepPass` | `final class` | Eisdeckung von den Rändern zur Mitte, monoton im Fortschritt; CPU-Referenz (`#1577`). |
| `NightSkyShader` | `final class` | Prozeduraler Nachthimmel als Funktion der Weltkoordinate, nahtlos bei ganzzahligem Scroll (`#1578`). |
| `PersistentDecalBuffer` (+ `Decal`) | `final class` | Decals je Sektor, Entladen gibt den Speicher frei (`#1591`). |
| `ThermalConvectionPass` | `final class` | Verschiebungsfeld im Konvektionskegel über einer Feuerquelle, außerhalb exakt null (`#1592`). |
| `ArcaneCircleShader` (+ `Ring`) | `final class` | Konzentrische Runen-Ringe als Instanzdaten in einem Batch (`#1599`). |
| `SpectralDispersion2D` | `final class` | Prisma-Ablenkung für sieben Bänder nach Cauchy und Snellius (`#1607`). |
| `ImmersedBoundaryFluid` | `final class` | Zwei-Wege-Kopplung eines Rechtecks an ein `FluidSim2D` (`#1612`). |
| `PhotonCaustics2D` | `final class` | Strahlverfolgung durch eine plankonvexe Linse mit exaktem Brennpunkt (`#1615`). |
| `AcousticRippleField` | `final class` | Druckwellenfeld aus Quellen mit Pegeln, Interferenz; ohne OpenAL-Anbindung (`#1620`). |
| `ParticleLightModule` (+ `ParticleLight`) | `final class` | Kapitel 20 (`#4890`): Budgetbegrenzte Min-Heap-Auswahl der hellsten Partikel-Punktlichter (Standard 64). |
| `DecalSpawnModule` (+ `Decal`) | `final class` | Kapitel 20 (`#4897`): Ringpuffer-Decal-Spawner mit Ausblendung und Recycling ab Kapazität (Standard 500). |
| `VectorFieldModule` | `final class` | Kapitel 20 (`#4889`): Analytische Kraftfelder (Wirbel mit RK4, Attraktor, Drag) und trilineare 3D-Gitterabtastung. |
| `PrewarmModule` | `final class` | Kapitel 20 (`#4900`): Deterministische Vorsimulation (Warm-Up) für `VfxWorld` in festen Zeitschritten. |
| `VfxParameterBinding` (+ `Target`, `ColorRgba`, `Binding`) | `final class` | Kapitel 20 (`#4904`): Direkte State-Key-Bindung für Rate, Größenskalierung und RGBA-Tönung einer CPU-Effekt-Instanz. |
| `ParticleAttributeLayout` (+ `AttributeType`, `AttributeSlot`, `Builder`) | `final class` | Kapitel 20 (`#4940`): SoA-Attribut-Schema mit Eliminierung ungenutzter Attribute (0 Bytes). |
| `BlackbodyFireShading` | `final class` | Kapitel 20 (`#4946`): Planck-Schwarzkörper-Emission nach CIE 1931 / sRGB mit Rauch-Beer-Lambert-Dämpfung. |
| `ParticleMorphTargets` | `final class` | Kapitel 20 (`#4948`): Deterministischer Smoothstep-Morph von Partikeln auf Zieloberflächenpunkte. |
| `TextGlyphEmitter` (+ `ContourPoint`) | `final class` | Kapitel 20 (`#4949`): Kontur-Partikel-Emitter aus binären Glyphenmasken mit Rück-Rasterung. |
| `AudioReactiveModule` (+ `BandEnergies`) | `final class` | Kapitel 20 (`#4950`): Hann-DFT-Bandanalyse (Bass/Mitten/Höhen) mit direkter Modulation einer `VfxWorld`-Instanz. |
| `VfxSimCache` (+ `CachedFrame`) | `final class` | Kapitel 20 (`#4951`): Bitgenauer Simulations-Cache und Random-Access-Scrubbing für `VfxWorld`. |
| `BoneTrailRenderer` (+ `SocketSample`, `RibbonSlice`) | `final class` | Kapitel 20 (`#4952`): Catmull-Rom-Unterteilung für glatte Waffen-Trails zwischen zwei Bone-Sockets. |
| `WeatherVolumeEmitter` (+ `RoofHeightMap`) | `final class` | Kapitel 20 (`#4953`): Kamera-zentriertes Wettervolumen mit Dach-Okklusion per Höhenkarte. |
| `VfxCameraImpulse` (+ `Falloff`, `Sample`) | `final class` | Kapitel 20 (`#4958`): Kamera-Impulse und Post-Effekte (Chromatik, Vignette) mit konfigurierbarem Distanzabfall. |
| `RibbonOutputModule` (+ `RibbonVertexPair`) | `final class` | Kapitel 20 (`#4959`): Verdrehungsfreies Parallel-Transport-Ribbon mit Breiten-, UV- und Twist-Kurve. |
| `PersistentVfxHandle` (+ `Entry`) | `final class` | Kapitel 20 (`#4960`): Persistente VFX-Handle-Verwaltung über Szenenwechsel ohne Neustart oder Sprung. |
| `VfxScalabilityProfile` (+ `Tier`) | `final class` | Kapitel 20 (`#4961`): Plattformspezifische Qualitätsskalierung (Spawn-Faktor, Modul-Filter) ohne Asset-Änderung. |
| `VfxNoise` | `final class` (paketintern) | Wert-Rauschen und fBm für die prozeduralen Effekte (`#1577`, `#1578`, `#1592`, `#1547`). |

Erweiterung `FluidSim2D#velocity(float, float, float[])` für die Geschwindigkeitsabtastung (`#1546`, `#1612`).

## Öffentliche API-Signaturen

### `EmitterAsset`
```java
public record EmitterAsset(String name, VfxSimTarget simulation, int priority, int maxParticles, float duration,
                           boolean looping, List<VfxModule> modules) {
    public static final String EXTENSION = ".kagvfx", FORMAT = "kagvfx"; public static final int VERSION = 1
    public VfxModule module(VfxModuleType type); public String toJson(); public byte[] toBytes()
    public static EmitterAsset fromJson(String json); public static EmitterAsset fromBytes(byte[] data)   // VfxFormatException
}
```

### `VfxModule` / `VfxModuleType` / `VfxParam`
```java
public record VfxModule(VfxModuleType type, Map<String, VfxParam> params) {
    public static VfxModule of(VfxModuleType type, Map<String, VfxParam> overrides); public static VfxModule of(VfxModuleType type)
    public VfxStage stage(); public float floatParam(String n); public int intParam(String n); public VfxParam param(String n)
}
public enum VfxModuleType { SPAWN_RATE, SPAWN_BURST, INIT_LIFETIME, INIT_POSITION_SPHERE, INIT_VELOCITY_CONE, INIT_SIZE, INIT_COLOR,
    UPDATE_GRAVITY, UPDATE_DRAG, UPDATE_COLOR_OVER_LIFE, UPDATE_SIZE_OVER_LIFE, RENDER_SPRITE, RENDER_RIBBON, RENDER_MESH;
    public record ParamSpec(String name, VfxParamType type, VfxParam defaultValue)
    public VfxStage stage(); public List<ParamSpec> params(); public ParamSpec param(String name) }
public sealed interface VfxParam { VfxParamType type(); static void requireFinite(float v)
    record FloatValue(float value); record IntValue(int value); record BoolValue(boolean value)
    record Vec3Value(float x, float y, float z); record ColorValue(float r, float g, float b, float a); record TextValue(String value) }
```

### `VfxWorld`
```java
public final class VfxWorld {
    public static final int DEFAULT_PARTICLE_BUDGET = 1_000_000; public static final int MAX_INSTANCES = 65536
    public VfxWorld(int particleBudget, int cpuParticleBudget, float cpuTimeTargetMillis, GpuParticleBackend gpu, long seed)
    public int spawn(EmitterAsset asset, float x, float y, float z); public boolean isAlive(int h); public void stop(int h)
    public int particleCount(int h); public int grantedParticles(int h); public boolean isThrottled(int h); public int instanceCount()
    public long poolHits(); public long instancesCreated(); public int cpuParticleBudget(); public int particleBudget()
    public VfxFrameStats lastStats(); public int writeRenderData(int h, float[] out /* x y z size r g b a */); public void update(float dt)
}
public interface GpuParticleBackend { void allocate(int slot, int capacity); void dispatch(int slot, int spawnCount, int maxAlive, float dt, float meanLifetime)
    int aliveCount(int slot); void release(int slot); void submitFrame() }
public final class HeadlessGpuParticleBackend implements GpuParticleBackend { public long dispatchCount(); public long submittedFrames() }
public record VfxFrameStats(long frame, long updateNanos, int activeInstances, int throttledInstances, int cpuParticles,
                            int gpuParticles, long grantedParticles, int cpuParticleBudget) { int totalParticles() }
```

### Ergänzungen der Ziele 4845 bis 4849
```java
// VfxWorld zusätzlich (Kurven/Form/Sub-Emitter/Setter nur für CPU-Instanzen; nicht Teil von .kagvfx)
int spawn(EmitterAsset a, float x, float y, float z, long seed); void setPosition(int h, float x, float y, float z); boolean position(int h, float[] out)
void setLifetimeCurves(int h, LifetimeCurveModule c); void setShape(int h, EmitterShapeModule s); void addSubEmitter(int h, SubEmitterModule m)
void setCollisionPlane(int h, float y); void setSpawnRate(int h, float r); void setSizeScale(int h, float s); void setTint(int h, float r, float g, float b, float a)
int writeAges(int h, float[] out); int writeRotations(int h, float[] out); void setSubEmitterListener(IntConsumer l); long subEmitterSpawns()
// VfxScriptApi
void registerEffect(String name, EmitterAsset a); void bindBones(String object, BoneSource s); int handle(String id); void check(String cmd, List<String> args)
void execute(String cmd, List<String> args, Function<String, Object> evaluator); void update(float dt); List<String> complete(String linePrefix)
// Anbindung: runtime.setHostCommandHandler("vfx", api::execute)
```
Bitidentische Wiederholungen nur mit ruhendem Zeit-Governor (`cpuTimeTargetMillis = Float.POSITIVE_INFINITY`).
`VfxScriptApi` ist noch nicht in Studio-/Standalone-Schleife oder Editor-Vervollständigung eingebunden.

### Fluid, Wasser, Licht, Executoren (P1-34 A)
```java
public final class FluidSim2D { public FluidSim2D(int w, int h, int jacobiIterations, float vorticity)
    public void addDensity(int x, int y, float a); public void addVelocity(int x, int y, float du, float dv); public void step(float dt)
    public double totalDensity(); public float density(int x, int y); public float maxDivergence(); public void writeTexture(FloatBuffer out) }
public final class WaterCausticsPass { public WaterCausticsPass(int w, int h, float waveSpeed, float damping, float strength)
    public void drop(float x, float y, float radius, float depth); public void step(); public float h(int x, int y)
    public void caustics(float[] out); public int width(); public int height(); public float strength(); public void copyHeights(FloatBuffer out) }
public final class VolumetricLight2D { public VolumetricLight2D(int w, int h)
    public void light(float x, float y, float r, float g, float b, float reach); public void fill(int x, int y, int w, int h, float r, float g, float b, float a)
    public void render(float[] rgbOut); public void copyOccluder(FloatBuffer out) /* + width/height/lightX/lightY/red/green/blue/range */ }
public final class CpuEmitterExecutor { public CpuEmitterExecutor(EmitterAsset asset, long seed); public void addPlane(float nx, float ny, float nz, float d, float restitution)
    public void setListener(CpuParticleListener l); public int emit(int n, float x, float y, float z); public void update(float dt)
    public int count(); public long droppedEvents(); public int writePositions(float[] out) }
public final class GpuEmitterExecutor implements AutoCloseable { public GpuEmitterExecutor(EmitterAsset asset, int capacity, ParticleDevice device); public static String updateShader(EmitterAsset asset)
    public void update(float dt); public int capacity() }
public final class GpuParticleSimulator implements AutoCloseable { public GpuParticleSimulator(EmitterAsset asset, int capacity, ParticleDevice device)
    public void step(float dt); public void draw() }
public interface ParticleDevice extends AutoCloseable { void create(String updateShader, int capacity)
    void dispatch(float dt, int spawnStart, int spawnCount, int seed); void draw(); void readPositionAge(float[] out) }
```

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
