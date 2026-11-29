# Package `de.swfdtf.ecs` — AGENT_CONTEXT

## Zweck des Pakets
Data-oriented Entity-Component-System für KAGAYAKI v2.x (P0-Welle 1, `#3422`–`#3424`, `#3427`): generationelle
64-Bit-Entity-Handles mit lock-freier Recycling-Queue, Archetype-Speicher in 16-KiB-alignierten Off-Heap-Chunks im
Structure-of-Arrays-Layout, ein DAG-System-Scheduler mit `@Read`/`@Write`-Konfliktanalyse und Parallel-Batches sowie
thread-lokale Deferred-Command-Buffer mit deterministischem Sync-Point-Flush. Strukturelle Mutationen der `EcsWorld`
sind single-threaded (Haupt-Thread bzw. Sync-Point); Komponenten-Iteration ist allokationsfrei und parallelisierbar.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`OffHeapBlockPool` als Chunk-Speicher in `EcsWorld`/`Archetype`; `JobSystem` für `EcsWorld.forEachChunkParallel`)
- Externe Bibliotheken: keine (nur `java.base`).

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
    public float getFloat(ComponentType type, int row, int floatIndex)
    public void setFloat(ComponentType type, int row, int floatIndex, float value)
    public int getInt(ComponentType type, int row, int intIndex)
    public void setInt(ComponentType type, int row, int intIndex, int value)
}
```

### `EcsWorld`
```java
public final class EcsWorld implements AutoCloseable {
    public static final int PARALLEL_CHUNK_BATCH = 32;
    public EcsWorld()
    public EcsWorld(int maxEntities)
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
    public SystemScheduler()
    public SystemScheduler add(EcsSystem system)                                  // liest @Read/@Write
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
