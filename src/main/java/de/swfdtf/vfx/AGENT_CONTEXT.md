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

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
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
