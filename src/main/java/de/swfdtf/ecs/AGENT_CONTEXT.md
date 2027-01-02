# Package `de.swfdtf.ecs` — AGENT_CONTEXT

## Zweck des Pakets
Data-oriented Entity-Component-System für KAGAYAKI v2.x (P0-Welle 1, `#3422`–`#3424`, `#3427`): generationelle
64-Bit-Entity-Handles mit lock-freier Recycling-Queue, Archetype-Speicher in 16-KiB-alignierten Off-Heap-Chunks im
Structure-of-Arrays-Layout, ein DAG-System-Scheduler mit `@Read`/`@Write`-Konfliktanalyse und Parallel-Batches sowie
thread-lokale Deferred-Command-Buffer mit deterministischem Sync-Point-Flush. Strukturelle Mutationen der `EcsWorld`
sind single-threaded (Haupt-Thread bzw. Sync-Point); Komponenten-Iteration ist allokationsfrei und parallelisierbar.
P1-Welle 7 (`#3428`–`#3432`, `#3436`) ergänzt Sparse-Set-Tags, den Archetype-Graphen mit Edge-Cache, kompilierte Queries,
Change-Detection über Spalten-Versionsstempel, ein Value-Struct-Layout für Records und Singleton-Ressourcen mit RW-Locks.
P1-Welle 7 Teil B (`#3437`, `#3438`, `#3441`–`#3443`, `#3445`) ergänzt die Phasen-Pipeline, lückenlose Kompaktierung,
den Transform-Tree, Prefab-Klonen, Double-Buffered-Snapshots und deklarative `.vjava`-Systeme.
P1-Welle 8 (`#3447`, `#3450`, `#3451`) ergänzt typisierte Frame-Event-Ströme mit Auto-Clear, First-Class-Relationen
als Archetype-Bestandteil und isolierte Welten mit eigenem Scheduler und ID-Raum.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`OffHeapBlockPool` als Chunk-Speicher in `EcsWorld`/`Archetype`; `JobSystem` für `EcsWorld.forEachChunkParallel`)
- Externe Bibliotheken: keine (`java.base`; `java.compiler` für `VJavaSystemCompiler`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `EntityHandle` | `final class` | Bit-Layout & Helfer für 64-Bit-Handles (32-Bit-Index, 24-Bit-Generation, 8-Bit-Flags, `FLAG_DEFERRED`) (`#3422`). |
| `EntityRegistry` | `final class` | Thread-sichere, allokationsfreie Generations-Registry mit lock-freiem Treiber-Stack (ABA-Tag), O(1)-`isAlive` und Slot-Stilllegung statt Generations-Überlauf (`#3422`). |
| `ComponentType` | `record` | POD-Komponententyp (`id` = Masken-Bit 0..63, `name`, `sizeBytes`) inkl. `maskOf(...)` (`#3423`). |
| `Archetype` | `final class` | Komponenten-Kombination mit SoA-Chunk-Layout (16-Byte-alignierte Spalten) und dicht gepackter Chunk-Liste (`#3423`). |
| `ArchetypeChunk` | `final class` | 16-KiB-alignierter Off-Heap-Chunk: Handle-Spalte + eine Spalte pro Komponente, absolute Feldzugriffe (`#3423`). |
| `EcsWorld` | `final class` | ECS-Welt: Komponenten-Registrierung, Spawn/Despawn, Add/Remove-Component mit Archetype-Wechsel, allokationsfreie (`forEachChunk`) und parallele (`forEachChunkParallel`) Chunk-Iteration. |
| `EcsSystem` | `@FunctionalInterface` | Vertrag eines ECS-Systems (`update(EcsWorld, double)`, `name()`) (`#3424`). |
| `Read` | `@interface` | Deklariert gelesene Komponenten eines Systems (`#3424`). |
| `Write` | `@interface` | Deklariert geschriebene Komponenten eines Systems (`#3424`). |
| `SystemScheduler` | `final class` | DAG-Scheduler: Konfliktanalyse (Write/Write, Read/Write), topologische Sortierung, Batch-Bildung, Ausführung auf `Executor` (`#3424`). |
| `SystemScheduler.ConflictKind` | `enum` | Konfliktart (`WRITE_WRITE`, `READ_WRITE`). |
| `SystemScheduler.Conflict` | `record` | Erkannter Konflikt (`first`, `second`, `kind`, `component`). |
| `SystemScheduler.Schedule` | `record` | Ausführungsplan (`order`, `batches`, `conflicts`, `systems`) mit `run(...)`/`runSequential(...)`. |
| `SchedulerCycleException` | `final class` | `IllegalStateException` bei zyklischen expliziten Abhängigkeiten inkl. Zyklus-Pfad (`#3424`). |
| `CommandBuffer` | `final class` | Single-Writer-Kommandopuffer pro Worker (`spawn`, `despawn`, `addComponent`, `removeComponent`) mit vorläufigen Handles (`#3427`). |
| `CommandBufferSet` | `final class` | Thread-lokale Puffer-Bindung und deterministischer Flush in Worker-ID-Reihenfolge (`#3427`). |
| `SparseTagStorage` | `final class` | Sparse-Set für flüchtige Tags: O(1)-Insert/Delete/Lookup/Toggle ohne Archetype-Migration oder Chunk-Kopie (`#3428`). |
| `QueryDescriptor` | `record` | Kompilierter Query-Deskriptor (`all`/`any`/`none`-Masken, `changedTypes`) inkl. `Builder` (`#3430`). |
| `QueryDescriptor.Builder` | `final class` | Builder für `All`/`Any`/`None`/`Changed`-Filter. |
| `EcsQuery` | `final class` | Kompilierte Query mit inkrementeller Archetype-Subscription und `Changed<T>`-Iteration über Versionsstempel (`#3430`, `#3431`). |
| `ValueStructLayout<R>` | `final class` | C-ABI-Struct-Layout für Records (Primitive, `@StructArray`-Vektoren, verschachtelte Records) auf direkten `ByteBuffer`s (`#3432`). |
| `ValueStructLayout.Kind` | `enum` | Feldart (`BOOLEAN` … `DOUBLE`, `STRUCT`). |
| `ValueStructLayout.Field` | `record` | Feld (`name`, `kind`, `offset`, `byteSize`, `byteAlignment`, `length`, `struct`). |
| `StructArray` | `@interface` | Feste Länge einer primitiven Array-Komponente (Vektor) für `ValueStructLayout` (`#3432`). |
| `ResourceRegistry` | `final class` | Typsichere Singleton-Ressourcen je Klasse mit `ReentrantReadWriteLock` (`#3436`). |
| `ResourceRegistry.Guard<T>` | `final class` | `AutoCloseable`-Lese-/Schreib-Guard (`get`, `set`, `isExclusive`). |
| `ReadResource` | `@interface` | Deklariert gelesene Ressourcen eines Systems (Scheduler-Schlüssel `resource:<Klasse>`) (`#3436`). |
| `WriteResource` | `@interface` | Deklariert exklusiv geschriebene Ressourcen eines Systems (`#3436`). |
| `SystemPhase` | `enum` | Feste Ausführungsstufen `INPUT`, `FIXED_UPDATE`, `LOGIC`, `POST_LOGIC`, `RENDER_EXTRACT`, `CLEANUP` (`#3437`). |
| `PhasePipeline` | `final class` | Phasen-Pipeline: Stufen strikt in Enum-Reihenfolge, je Stufe DAG-Scheduler, Sync-Barriere mit CommandBuffer-Flush (`#3437`). |
| `PhasePipeline.BarrierListener` | `@FunctionalInterface` | Beobachter der Sync-Barrieren (`phase`, `flushedCommands`, `spawned`). |
| `TransformHierarchy` | `final class` | Parent-Child-Transform-Baum mit `Depth`, Breadth-First-Level-Sortierung (SoA) und lock-freier paralleler Matrix-Propagation je Tiefe (`#3441`). |
| `Prefab` | `final class` | Prefab-Template eines Entity-Subgraphen: byteweises Klonen der Komponentenzeilen inkl. Entity-ID-Remapping von Handle-Feldern (`#3442`). |
| `WorldSnapshotBuffer` | `final class` | Double-Buffered Snapshots ausgewählter Komponenten für den Render-Thread (lock-freie Leserzählung) (`#3443`). |
| `WorldSnapshotBuffer.Snapshot` | `final class` | Konsistente, wiederverwendete Sicht eines Ticks (`AutoCloseable`). |
| `DeclarativeEcsSystem` | `interface` | `EcsSystem` mit statisch eincompilierten Metadaten (Reads/Writes/After/Before/Query) (`#3445`). |
| `VJavaSystemCompiler` | `final class` | `.vjava`-Compiler für `@EcsSystem`/`@Query`/`@Read`/`@Write`/`@After`/`@Before` + `@->{ … }<<` → Java-Quelltext → In-Memory-Bytecode (`#3445`). |
| `VJavaSystemCompiler.SystemDeclaration` | `record` | Geparste System-Deklaration inkl. Body und Zeile. |
| `VJavaSystemCompiler.CompiledSystems` | `record` | Quelltexte, Bytecode, Factory; `instantiate()` per `MethodHandle`. |
| `EventStream<E>` | `final class` | Typisierter Frame-Event-Strom (`CollisionEvent`, `DialogTrigger` …) in Ring-Chunks je Tick, Auto-Clear nach 2 Ticks (`update`, `autoClearSystem`), Scheduler-Schlüssel `event:<Klasse>` (`#3447`). |
| `EventStream.Reader<E>` | `final class` | Leser mit eigenem Sequenz-Cursor: liest jedes Event höchstens einmal (`read`, `missed`, `cursor`). |
| `RelationType` | `record` | First-Class-Relation (`id` 1..255, `name`), Paar-Kodierung `pair(target)` = Relation-ID im Flag-Byte des Ziel-Handles (`#3450`). |
| `IsolatedWorld` | `final class` | Isolierte Welt (Hauptszene, Minigame, UI-Preview, Background-Sim) mit eigener `EcsWorld` (eigener ID-Raum), eigener `PhasePipeline`; `tickParallel` je Welt auf eigenem Thread (`#3451`). |
| `WorldBinarySerializer` | `final class` | Binärer World-Snapshot-Serializer (`KWS1`) mit Bulk-Chunk-Reads, Zstd-Kompression (`EcsZstdCodec`, RFC 8878) und XXH3-64-Prüfsumme (`#3452`). |
| `WorldDeltaEngine` | `final class` | Delta-Snapshot-Diff-Engine (`KWD1`) mit Chunk-Versions-Überspringen und dünnbesetztem Byte-Level-XOR-Diffing + Zstd für Rewind, Replay und Netz-Replikation (`#3453`). |
| `WorldDeltaEngine.WorldStateSnapshot` | `final class` | Unveränderlicher In-Memory-Welt-Snapshot inkl. Spalten-Versionsstempeln und XXH3-64-Prüfsumme (`#3453`). |
| `WorldDeltaEngine.DiffStats` / `DeltaResult` | `record` | Diff-Statistiken (übersprungene Chunks/Spalten, XOR-Bytes, Paketgröße) und Delta-Ergebnis (`#3453`). |
| `HotReloadableSystemLoader` | `final class` | Isolierter, child-first-`URLClassLoader`-Austausch für kompilierte `.vjava`-Systeme inkl. In-Place-Swap in `PhasePipeline` und sauberem `ClassLoader.close()` ohne Leaks (`#3454`). |
| `SharedComponentType<T>` | `record` | Typ-Deskriptor einer unveränderlichen Shared-Component als Chunk-/Archetype-Metadaten (`#3455`). |
| `MeshMaterialKey` | `record` | Unveränderlicher Mesh-/Material-Schlüssel (`meshId`, `materialId`) für Instancing-Gruppierung (`#3455`). |
| `RenderLayer` | `record` | Unveränderliche Render-Ebene (`layer`, `sortOrder`) für sortierte Instanced-Batches (`#3455`). |
| `InstancedBatchCollector` | `final class` | Extrahiert genau einen sortierten `DrawCall` je eindeutiger `(RenderLayer, MeshMaterialKey)`-Shared-Component-Gruppe (`DrawCall`, `DrawCallSink`) (`#3455`). |
| `ArchetypeEdge` | `final class` | Zwischengespeicherte Übergangskante zwischen zwei Archetypen. |
| `EcsZstdCodec` | `final class` | Zstd-Kompression für die binären World-Snapshots. |
| `ObserverEvent` | `enum` | Ereignisarten reaktiver Komponenten-Observer (`ON_ADD`, `ON_REMOVE`, `ON_SET`) (`#3456`). |
| `ComponentObserver` | `@FunctionalInterface` | Event-Hook auf Komponentenebene (`onEvent(world, entity, type, chunk, row)`) (`#3456`). |
| `ObserverHandle` | `final class` | `AutoCloseable`-Abmelde-Handle für einen registrierten `ComponentObserver` (`#3456`). |

## Öffentliche API-Signaturen

### `EntityHandle`
```java
public final class EntityHandle {
    public static final long NULL = 0L;
    public static final int MAX_GENERATION = (1 << 24) - 1;
    public static final int MAX_FLAGS = 0xFF;
    public static final int FLAG_DEFERRED = 0x80;
    public static long pack(int index, int generation, int flags)
    public static int index(long handle)
    public static int generation(long handle)
    public static int flags(long handle)
    public static long withFlags(long handle, int flags)
    public static boolean isDeferred(long handle)
    public static String format(long handle)
}
```

### `EntityRegistry`
```java
public final class EntityRegistry {
    public static final int DEFAULT_CAPACITY = 1 << 20;
    public EntityRegistry()
    public EntityRegistry(int capacity)
    public long spawn()
    public long spawn(int flags)
    public boolean despawn(long handle)
    public boolean isAlive(long handle)               // O(1)
    public int aliveCount()
    public int capacity()
    public int highWater()
    public int retiredSlots()
    public int generationOf(int index)
}
```

### `ComponentType`
```java
public record ComponentType(int id, String name, int sizeBytes, boolean floatColumn) {
    public static final int MAX_COMPONENT_TYPES = 64;
    public static final int MAX_SIZE_BYTES = 1024;
    public ComponentType(int id, String name, int sizeBytes)   // floatColumn = false
    public int floatCount()                                    // sizeBytes / 4
    public long bit()
    public static long maskOf(ComponentType... types)
}
```

### `Archetype`
```java
public final class Archetype {
    public long mask()
    public List<ComponentType> types()
    public boolean contains(ComponentType type)
    public int chunkCapacity()
    public int chunkCount()
    public ArchetypeChunk chunk(int index)
    public int entityCount()
    public int columnOffset(ComponentType type)
    public int gapCount()                            // 0 dank Swap-and-Pop (#3438)
    public int pairCount()                           // Relations-Paare im Archetype-Schlüssel (#3450)
    public long pair(int index)                      // aufsteigend sortiert
    public boolean hasPair(long pair)
}
```

### `ArchetypeChunk`
```java
public final class ArchetypeChunk {
    public static final int CHUNK_BYTES = 16 * 1024;
    public static final int CHUNK_ALIGNMENT = CHUNK_BYTES;
    public static final int COLUMN_ALIGNMENT = 16;
    public Archetype archetype()
    public ByteBuffer memory()                        // native Byte-Order, absolute Zugriffe
    public int size()
    public int capacity()
    public boolean isFull()
    public boolean isAligned()
    public long entity(int row)
    public int columnOffset(ComponentType type)
    public float[] floatColumn(ComponentType type)    // Heap-SoA-Spalte (P0-Welle 9b), Index row * floatCount + i
    public float[] floatColumnForWrite(ComponentType type)   // wie floatColumn + markChanged (#3431)
    public long columnVersion(ComponentType type)     // Change-Tick der letzten Schreiboperation (#3431)
    public void markChanged(ComponentType type)
    public float getFloat(ComponentType type, int row, int floatIndex)
    public void setFloat(ComponentType type, int row, int floatIndex, float value)
    public int getInt(ComponentType type, int row, int intIndex)
    public void setInt(ComponentType type, int row, int intIndex, int value)
    public long getLong(ComponentType type, int row, int longIndex)          // z. B. Entity-Handles (#3442)
    public void setLong(ComponentType type, int row, int longIndex, long value)
}
```

### `EcsWorld`
```java
public final class EcsWorld implements AutoCloseable {
    public static final int PARALLEL_CHUNK_BATCH = 32;
    public EcsWorld()
    public EcsWorld(int maxEntities)
    public static final int MAX_ID_SPACE = 0x7F;
    public EcsWorld(int maxEntities, int idSpace)                       // eigener ID-Raum im Flag-Byte (#3451)
    public int idSpace()
    public RelationType relation(String name)                          // #3450
    public boolean addPair(long handle, RelationType relation, long target)
    public boolean removePair(long handle, RelationType relation, long target)
    public boolean hasPair(long handle, RelationType relation, long target)
    public List<Archetype> pairArchetypes(RelationType relation, long target)          // Paar-Index, O(1)
    public void forEachPairChunk(RelationType relation, long target, Consumer<ArchetypeChunk> action)
    public ComponentType component(String name, int sizeBytes)
    public ComponentType floatComponent(String name, int floatCount)   // Heap-float[]-Spalte (#3423)
    public ComponentType componentType(String name)
    public ComponentType componentType(int id)
    public long spawn(ComponentType... types)
    public long spawnWithMask(long mask)
    public boolean despawn(long handle)
    public boolean isAlive(long handle)
    public boolean addComponent(long handle, ComponentType type)
    public boolean removeComponent(long handle, ComponentType type)
    public boolean hasComponent(long handle, ComponentType type)
    public long archetypeMask(long handle)
    public float getFloat(long handle, ComponentType type, int floatIndex)
    public void setFloat(long handle, ComponentType type, int floatIndex, float value)
    public void forEachChunk(long requiredMask, Consumer<ArchetypeChunk> action)
    public void forEachChunkParallel(long requiredMask, Consumer<ArchetypeChunk> action, JobSystem jobs)
    public List<Archetype> archetypes()
    public int entityCount()
    public EntityRegistry registry()
    public OffHeapBlockPool chunkPool()
    public long[] aliveEntities()
    public EcsQuery query(QueryDescriptor descriptor)                  // #3430
    public SparseTagStorage sparseTag(String name)                     // #3428
    public ResourceRegistry resources()                                // #3436
    public long changeTick()                                           // #3431
    public long advanceChangeTick()
    public ArchetypeChunk chunkOf(long handle)                          // O(1)-Location (#3438)
    public int rowOf(long handle)
    public long[] instantiate(Prefab prefab)                           // #3442
    @Override public void close()
}
```

### `EcsSystem`, `Read` & `Write`
```java
@FunctionalInterface
public interface EcsSystem {
    void update(EcsWorld world, double deltaSeconds);
    default String name()
}

@Retention(RUNTIME) @Target(TYPE)
public @interface Read { String[] value(); }

@Retention(RUNTIME) @Target(TYPE)
public @interface Write { String[] value(); }
```

### `SystemScheduler`, `SystemScheduler.Schedule`, `SystemScheduler.Conflict` & `SystemScheduler.ConflictKind`
```java
public final class SystemScheduler {
    public static final String RESOURCE_PREFIX = "resource:";
    public static String resourceKey(Class<?> resourceType)                        // #3436
    public SystemScheduler()
    public SystemScheduler add(EcsSystem system)              // liest @Read/@Write/@ReadResource/@WriteResource
    public SystemScheduler add(DeclarativeEcsSystem system)   // statische Metadaten, After/Before (#3445)
    public SystemScheduler add(EcsSystem system, Set<String> reads, Set<String> writes)
    public SystemScheduler runAfter(String system, String predecessor)
    public Schedule build()                                                       // wirft SchedulerCycleException

    public enum ConflictKind { WRITE_WRITE, READ_WRITE }
    public record Conflict(String first, String second, ConflictKind kind, String component)
    public record Schedule(List<String> order, List<List<String>> batches, List<Conflict> conflicts,
                           List<EcsSystem> systems) {
        public void runSequential(EcsWorld world, double deltaSeconds)
        public void run(EcsWorld world, double deltaSeconds, Executor executor)
    }
}
```

### `SparseTagStorage`
```java
public final class SparseTagStorage {
    public SparseTagStorage(String name, int capacity)
    public String name()
    public boolean has(long handle)
    public boolean add(long handle)
    public boolean remove(long handle)
    public boolean toggle(long handle)
    public int size()
    public long entity(int denseIndex)
    public void clear()
}
```

### `QueryDescriptor` & `EcsQuery`
```java
public record QueryDescriptor(long all, long any, long none, ComponentType[] changedTypes) {
    public boolean matches(long mask)
    public static Builder builder()          // all(...), any(...), none(...), changed(...), build()
}

public final class EcsQuery {
    public QueryDescriptor descriptor()
    public int archetypeCount()
    public Archetype archetype(int index)
    public long matchEvaluations()           // 1 je Archetype (bei Kompilierung bzw. Erstentstehung)
    public long chunksTested()
    public long lastRunTick()
    public void forEachChunk(Consumer<ArchetypeChunk> action)
    public int forEachChangedChunk(Consumer<ArchetypeChunk> action)
}
```

### `ValueStructLayout` & `StructArray`
```java
public final class ValueStructLayout<R extends Record> {
    public enum Kind { BOOLEAN, BYTE, CHAR, SHORT, INT, FLOAT, LONG, DOUBLE, STRUCT; public int primitiveSize() }
    public record Field(String name, Kind kind, int offset, int byteSize, int byteAlignment, int length,
                        ValueStructLayout<?> struct)
    public static <R extends Record> ValueStructLayout<R> of(Class<R> carrier)
    public Class<R> carrier()
    public List<Field> fields()
    public int byteSize()                    // inkl. Tail-Padding = Array-Stride
    public int byteAlignment()
    public int offsetOf(String path)         // z. B. "transform.position.y"
    public Field field(String name)
    public ByteBuffer allocate(int count)    // direkt, native Order, Basis aligniert
    public void write(ByteBuffer buffer, int offset, R value)
    public R read(ByteBuffer buffer, int offset)
}

@Retention(RUNTIME) @Target(RECORD_COMPONENT)
public @interface StructArray { int value(); }
```

### `ResourceRegistry`, `ReadResource` & `WriteResource`
```java
public final class ResourceRegistry {
    public <T> void insert(Class<T> type, T value)
    public boolean contains(Class<?> type)
    public <T> Guard<T> read(Class<T> type)          // geteilt
    public <T> Guard<T> write(Class<T> type)         // exklusiv
    public static final class Guard<T> implements AutoCloseable {
        public T get()
        public void set(T value)
        public boolean isExclusive()
        @Override public void close()
    }
}

@Retention(RUNTIME) @Target(TYPE) public @interface ReadResource { Class<?>[] value(); }
@Retention(RUNTIME) @Target(TYPE) public @interface WriteResource { Class<?>[] value(); }
```

### `SchedulerCycleException`
```java
public final class SchedulerCycleException extends IllegalStateException {
    public SchedulerCycleException(List<String> cycle)
    public List<String> cycle()
}
```

### `CommandBuffer` & `CommandBufferSet`
```java
public final class CommandBuffer {
    public int workerId()
    public long spawn(ComponentType... types)        // vorläufiges Handle (FLAG_DEFERRED)
    public long spawn(long mask)
    public void despawn(long handle)
    public void addComponent(long handle, ComponentType type)
    public void removeComponent(long handle, ComponentType type)
    public int commandCount()
    public boolean isEmpty()
    public void clear()
}

public final class CommandBufferSet {
    public CommandBufferSet(int workerCount)
    public int workerCount()
    public CommandBuffer forWorker(int workerId)
    public CommandBuffer bindCurrentThread(int workerId)
    public void unbindCurrentThread()
    public CommandBuffer current()
    public int pendingCommands()
    public long[] flush(EcsWorld world)              // Worker-ID- dann Aufzeichnungsreihenfolge
}
```

### `SystemPhase` & `PhasePipeline`
```java
public enum SystemPhase { INPUT, FIXED_UPDATE, LOGIC, POST_LOGIC, RENDER_EXTRACT, CLEANUP }

public final class PhasePipeline {
    @FunctionalInterface
    public interface BarrierListener { void onBarrier(SystemPhase phase, int flushedCommands, long[] spawned); }
    public PhasePipeline()
    public PhasePipeline add(SystemPhase phase, EcsSystem system)
    public PhasePipeline add(SystemPhase phase, EcsSystem system, Set<String> reads, Set<String> writes)
    public PhasePipeline runAfter(SystemPhase phase, String system, String predecessor)
    public PhasePipeline onBarrier(BarrierListener barrierListener)
    public CommandBuffer commands()                  // Puffer des laufenden Systems
    public List<String> systems(SystemPhase phase)
    public void runSequential(EcsWorld world, double deltaSeconds)
    public void run(EcsWorld world, double deltaSeconds, Executor executor)
}
```

### `TransformHierarchy`
```java
public final class TransformHierarchy {
    public static final int MATRIX_FLOATS = 16;
    public static final int PARALLEL_GRAIN = 1024;
    public TransformHierarchy(int capacity)
    public int addRoot(long entity)
    public int addChild(long entity, int parent)
    public int nodeCount()
    public int depth(int node)                       // Depth-Komponente
    public int parent(int node)
    public long entity(int node)
    public void setLocal(int node, float[] matrix)   // spaltenweise 4x4
    public void rebuild()                            // Breadth-First-Level-Sortierung
    public int levelCount()
    public int levelSize(int level)
    public int sortedIndex(int node)
    public void propagate()
    public void propagateLevel(int level)
    public void propagateParallel(ForkJoinPool pool)
    public void worldMatrix(int node, float[] out)
    public float[] worldMatrices()
    public static void multiply(float[] a, int ao, float[] b, int bo, float[] out, int oo)
}
```

### `Prefab`
```java
public final class Prefab {
    public static Prefab capture(EcsWorld world, long[] entities, ComponentType... handleFields)
    public int entityCount()
    public long[] instantiate(EcsWorld world)
    public void instantiate(EcsWorld world, long[] out, int offset)
}
```

### `WorldSnapshotBuffer`
```java
public final class WorldSnapshotBuffer {
    public WorldSnapshotBuffer(ComponentType... types)
    public void publish(EcsWorld world, long tick)   // nur Simulations-Thread
    public Snapshot acquire()                        // try-with-resources
    public final class Snapshot implements AutoCloseable {
        public long tick()
        public int size()
        public long entity(int i)
        public float getFloat(ComponentType type, int i, int floatIndex)
        public int getInt(ComponentType type, int i, int intIndex)
        @Override public void close()
    }
}
```

### `DeclarativeEcsSystem` & `VJavaSystemCompiler`
```java
public interface DeclarativeEcsSystem extends EcsSystem {
    String name();
    List<String> reads();
    List<String> writes();
    List<String> runsAfter();
    List<String> runsBefore();
    List<String> queryAll();
    List<String> queryAny();
    List<String> queryNone();
    List<String> queryChanged();
    default boolean hasQuery()
    default QueryDescriptor queryDescriptor(EcsWorld world)
}

public final class VJavaSystemCompiler {
    public static final String GENERATED_PACKAGE = "de.swfdtf.ecs.gen";
    public record SystemDeclaration(String name, List<String> reads, List<String> writes, List<String> after,
                                    List<String> before, List<String> all, List<String> any, List<String> none,
                                    List<String> changed, String body, int line)
    public record CompiledSystems(String module, List<SystemDeclaration> declarations, Map<String, String> sources,
                                  Map<String, byte[]> classBytes, String factoryClass) {
        public List<DeclarativeEcsSystem> instantiate()
    }
    public static List<SystemDeclaration> parse(String source)
    public static CompiledSystems compile(String module, String source)
    public static String generateSource(SystemDeclaration decl)
}
```

### `EventStream`, `RelationType` & `IsolatedWorld` (P1-Welle 8)
```java
public final class EventStream<E> {
    public static final int LIFETIME_TICKS = 2;
    public static final int DEFAULT_CHUNK_EVENTS = 64;
    public EventStream(Class<E> type); public EventStream(Class<E> type, int chunkEvents)
    public static String accessKey(Class<?> type)    // "event:<Klasse>"
    public Class<E> type(); public long tick(); public long nextSequence()
    public long send(E event)                        // aktueller Tick
    public int update()                              // Auto-Clear: Tick++ und Verfall nach 2 Ticks
    public int liveCount(); public int retainedSlots(); public long expiredCount()
    public Reader<E> reader()
    public EcsSystem autoClearSystem()               // für SystemPhase.CLEANUP
    public static final class Reader<E> { public int read(Consumer<? super E> action); public long missed(); public long cursor() }
}

public record RelationType(int id, String name) {
    public static final int MAX_RELATION_TYPES = 255;
    public long pair(long target)
    public static int relationId(long pair)
    public static long target(long pair)
}

public final class IsolatedWorld implements AutoCloseable {
    public IsolatedWorld(String name, int idSpace, int maxEntities)    // idSpace 1..127
    public String name(); public int idSpace(); public EcsWorld world(); public PhasePipeline pipeline()
    public boolean owns(long handle); public long ticks()
    public void tick(double deltaSeconds)
    public static void tickParallel(double deltaSeconds, int tickCount, IsolatedWorld... worlds)
    @Override public void close()
}
```

### Binär-Serializer, Delta-Diff, Hot-Reload, Shared-Components & Observer (Ziele 3452 bis 3456)
```java
public final class WorldBinarySerializer {
    public static final int FORMAT_MAGIC = 0x3153574B;
    public static final int FORMAT_VERSION = 1;
    public static byte[] serialize(EcsWorld world)
    public static EcsWorld deserialize(byte[] data)
    public static void deserializeInto(byte[] data, EcsWorld target)
    public static long verifyChecksum(byte[] data)
}

public final class WorldDeltaEngine {
    public static final int DELTA_MAGIC = 0x3144574B;
    public static final int DELTA_VERSION = 1;
    public record DiffStats(int chunksCompared, int chunksSkippedByVersion, int columnsCompared,
                            int columnsSkippedByVersion, int xorNonZeroBytes, int deltaBytes)
    public record DeltaResult(byte[] packet, DiffStats stats)
    public static final class WorldStateSnapshot {
        public long stateChecksum(); public long changeTick(); public int archetypeCount()
        public byte[] toBinarySnapshot(); public EcsWorld toWorld(); public void restoreInto(EcsWorld target)
    }
    public static WorldStateSnapshot capture(EcsWorld world)
    public static WorldStateSnapshot fromBinarySnapshot(byte[] binarySnapshot)
    public static byte[] diff(WorldStateSnapshot base, WorldStateSnapshot target)
    public static DeltaResult diffWithStats(WorldStateSnapshot base, WorldStateSnapshot target)
    public static byte[] diffSnapshots(byte[] baseBinarySnapshot, byte[] targetBinarySnapshot)
    public static WorldStateSnapshot apply(WorldStateSnapshot base, byte[] deltaPacket)
    public static void applyToWorld(EcsWorld world, byte[] deltaPacket)
    public static byte[] applyToBinarySnapshot(byte[] baseBinarySnapshot, byte[] deltaPacket)
}

public final class HotReloadableSystemLoader implements AutoCloseable {
    public HotReloadableSystemLoader(); public HotReloadableSystemLoader(ClassLoader parentLoader)
    public HotReloadableSystemLoader attach(PhasePipeline pipeline, SystemPhase defaultPhase)
    public HotReloadableSystemLoader assignPhase(String systemName, SystemPhase phase)
    public static Path stageClasses(VJavaSystemCompiler.CompiledSystems compiled, Path targetDir) throws IOException
    public List<DeclarativeEcsSystem> reload(VJavaSystemCompiler.CompiledSystems compiled)
    public List<DeclarativeEcsSystem> reloadFromDirectory(Path classesRoot, String factoryClass)
    public List<DeclarativeEcsSystem> reloadFromUrl(URL classesUrl, String factoryClass)
    public int generation(); public URLClassLoader currentClassLoader()
    public List<DeclarativeEcsSystem> currentSystems(); public DeclarativeEcsSystem system(String name)
    public long lastReloadNanos(); @Override public void close()
}

public record SharedComponentType<T>(int id, String name, Class<T> valueType) { public T cast(Object value) }
public record MeshMaterialKey(int meshId, int materialId) implements Comparable<MeshMaterialKey>
public record RenderLayer(int layer, int sortOrder) implements Comparable<RenderLayer>
public final class InstancedBatchCollector {
    @FunctionalInterface public interface DrawCallSink { void emit(DrawCall drawCall); }
    public record DrawCall(MeshMaterialKey meshMaterial, RenderLayer renderLayer, int sharedHash, int instanceCount,
                           List<ArchetypeChunk> chunks) { public int chunkCount() }
    public static List<DrawCall> collect(EcsWorld world, long requiredMask,
                                         SharedComponentType<MeshMaterialKey> meshMaterialType,
                                         SharedComponentType<RenderLayer> layerType)
    public static int collect(EcsWorld world, long requiredMask,
                              SharedComponentType<MeshMaterialKey> meshMaterialType,
                              SharedComponentType<RenderLayer> layerType, DrawCallSink sink)
}

public enum ObserverEvent { ON_ADD, ON_REMOVE, ON_SET }
@FunctionalInterface public interface ComponentObserver {
    void onEvent(EcsWorld world, long entity, ComponentType type, ArchetypeChunk chunk, int row);
}
public final class ObserverHandle implements AutoCloseable {
    public boolean isActive(); public void unregister(); @Override public void close()
}
```

## Architektur-Hinweise
- **Determinismus (`#3427`)**: Entity-IDs hängen nur vom Weltzustand vor dem Flush und den aufgezeichneten Kommandos ab
  (Flush-Reihenfolge Worker 0..n-1, LIFO-Recycling der Registry). Der Flush muss nach dem Join aller Worker erfolgen.
- **Off-Heap (`#3423`)**: `java.lang.foreign.MemorySegment` ist in Java 21 Preview; Chunks nutzen deshalb 16-KiB-alignierte
  Direct-Buffer-Slices aus dem `OffHeapBlockPool` (Umstellung auf `MemorySegment` ab Java 22 ohne API-Bruch möglich).
- **Heap-Float-Spalten (P0-Welle 9b, `#3423`)**: Für Hot-Loops über reine `float`-Komponenten (Position/Velocity)
  `floatComponent(...)` verwenden und direkt über `chunk.floatColumn(type)` iterieren (keine ByteBuffer-Zugriffe, keine
  Interface-Dispatches): 1 Mio. Entities < 1,2 ms bei 0 Byte Allokation. Die Spalten zählen zum 16-KiB-Chunk-Budget;
  `getFloat`/`setFloat` und Archetyp-Wechsel/Despawn behandeln beide Speicherarten. Der Off-Heap-Pfad bleibt ≈ 1,9 ms.
- **Scheduler (`#3424`)**: Konfliktkanten folgen der topologischen Ordnung der expliziten Abhängigkeiten (Tie-Break:
  Registrierungsreihenfolge) und können daher keinen Zyklus erzeugen; nur explizite `runAfter`-Zyklen werden abgelehnt.
- **Sparse-Tags (`#3428`)**: `world.sparseTag(name)` für hochfrequent wechselnde Zustände (Stunned, Highlighted …):
  keine Archetype-Migration, keine Chunk-Kopie; `despawn` entfernt das Tag. 100.000 Toggles ≈ 0,38 ms (Apple M3).
- **Archetype-Graph (`#3429`)**: `Archetype` hält je Komponenten-Bit eine Add-/Remove-Kante; nur die erste Transition
  über eine Kante nutzt die Masken-Map (`archetypeLookups`). Kanten-Traversierung < 1 ns, volle Migration inkl.
  Zeilenkopie ≈ 57 ns (mit JaCoCo), 0 Byte Allokation.
- **Queries & Change-Detection (`#3430`, `#3431`)**: Die Welt bietet jeden neuen Archetype allen Queries genau einmal
  an; Iteration nutzt nur die gecachte Liste. Schreibzugriffe stempeln `columnVersion` mit `changeTick()`;
  `forEachChangedChunk` vergleicht nur Stempel (O(ChunkCount), keine Entity-Spalte) und schaltet den Tick danach weiter.
  Direkte Schreibzugriffe über `memory()`/`floatColumn()` müssen `markChanged`/`floatColumnForWrite` nutzen.
- **Value-Structs (`#3432`)**: `java.lang.foreign.MemoryLayout` ist in Java 21 Preview; `ValueStructLayout` bildet dessen
  `structLayout`-Regeln (natürliche Ausrichtung, explizites Padding, Tail-Padding) auf direkten `ByteBuffer`s nach.
  Ganze Records werden per Reflection konvertiert (Boxing an der Record-Grenze); boxing-freie Feldzugriffe über
  `offsetOf(path)`.
- **Ressourcen (`#3436`)**: Ressourcen-Zugriffe gehen als `resource:<Klasse>` in die Scheduler-Konfliktmatrix ein; die
  `ReentrantReadWriteLock`-Guards sichern die Exklusivität zusätzlich zur Laufzeit ab.
- **Phasen-Pipeline (`#3437`)**: Jede Stufe besitzt einen `CommandBufferSet` mit einem Puffer je System
  (Registrierungsreihenfolge = Worker-ID). Barriere = Join aller Batches im Scheduler + deterministischer Flush;
  strukturelle Änderungen einer Stufe sind erst in der folgenden sichtbar.
- **Kompaktierung (`#3438`)**: `despawn` entfernt per Swap-and-Pop mit der letzten Entity des Archetypes und
  aktualisiert genau einen Eintrag der Location-Tabelle (`slotOf`); `Archetype.gapCount()` verifiziert 0 Lücken.
- **Transform-Tree (`#3441`)**: Level-sortiertes SoA-Layout; je Tiefe schreibt jeder Knoten nur seine Matrix und liest
  nur fertige Eltern → Fork/Join ohne Locks, bitgleich zur sequentiellen Propagation. 50.000 Nodes / Tiefe 10:
  ≈ 0,57 ms parallel gesamt (Apple M3, ≈ 0,06 ms je Tiefe). In JaCoCo-Excludes (Messgenauigkeit).
- **Prefabs (`#3442`)**: `MemorySegment.copy` ist in Java 21 Preview → Bulk-`ByteBuffer.put` aus einem Direct-Template;
  Archetypes und Spalten-Offsets werden je Zielwelt gecacht. 1.000 × 10 Entities ≈ 0,67 ms (mit JaCoCo).
- **Snapshots (`#3443`)**: Zwei Puffer, Leserzähler je Puffer mit Re-Check der Front; der Schreiber wartet nur,
  falls ein Leser einen veralteten Snapshot länger als einen Tick hält.
- **Deklarative Systeme (`#3445`)**: Der `VJavaSystemCompiler` arbeitet auf dem `.vjava`-Quelltext (ignoriert alle
  übrigen Zeilen) und erzeugt Java-Quelltext → In-Memory-`javac` → Bytecode. Metadaten als `static final`-Konstanten,
  keine Laufzeit-Annotationen; `SystemScheduler.add(DeclarativeEcsSystem)` nutzt nur Interface-Aufrufe. Einzige
  dynamische Stelle: einmaliger Factory-Konstruktoraufruf per `MethodHandle` (kein `java.lang.reflect`).
- **Event-Ströme (`#3447`)**: Jeder Ring-Chunk enthält nur Events eines Ticks; `update()` (Auto-Clear-System in
  `CLEANUP`) verwirft Chunks mit `tick <= aktuell - 2` und nullt die Slots. Leser vor dem Sender lesen ein Event im
  Folgetick, Leser danach im selben Tick — jeweils genau einmal. Sender/Auto-Clear deklarieren `accessKey` als Write,
  Leser als Read.
- **Relationen (`#3450`)**: Der Archetype-Schlüssel ist (Maske, sortierte Paare); paarlose Archetypes bleiben in der
  Masken-Map. Ein Paar-Index (`Paar → Archetypes`) macht `(ChildOf, parent)`-Queries O(MatchingArchetypes).
  Komponenten-Kanten erhalten die Paare. Ein zerstörtes Ziel entfernt keine Paare (Generation im Paar verhindert
  Verwechslung mit einem recycelten Slot); `Prefab` kopiert keine Paare.
- **Isolation (`#3451`)**: Welten mit `idSpace != 0` stempeln Handles mit dem ID-Raum (Flag-Byte) und lehnen fremde
  Handles ab. Keine statischen, veränderlichen Zustände im Paket; `IsolatedWorldTest` prüft per Objektgraph, dass vier
  Welten keine Lock-/Monitor-Objekte teilen, und per `ThreadMXBean`, dass die Welt-Threads in den Ticks weder
  blockieren noch warten (Messfenster je Tick ab Tick 1; der erste Tick eines frischen Threads enthält JVM-internes
  Linking).

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
- Archetypen, Chunks und Befehlspuffer: [ADR-0002](../../../../../../docs/adr/0002-ecs-archetypen-und-chunks.md)
