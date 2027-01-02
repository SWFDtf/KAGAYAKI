# `de.swfdtf.ecs`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Archetype`

```text
final class Archetype
```

Archetype: eindeutige Komponenten-Kombination samt SoA-Chunk-Layout und Chunk-Liste (`#3423`). Alle Chunks bis auf den letzten sind stets voll belegt (dichtes Packen per Swap-Remove mit der letzten Entity des Archetypes); leere Chunks gehen sofort an den `OffHeapBlockPool` zurück. Heap-Float-Spalten (`ComponentType#floatColumn()`) zählen zum 16-KiB-Budget der Chunk-Kapazität, belegen aber keinen Off-Heap-Spaltenbereich. Archetype-Graph (`#3429`): Jeder Archetype hält je Komponenten-Bit eine direkte, vorberechnete Add- und Remove-Kante (`ArchetypeEdge`) zum Ziel-Archetype. Die erste Transition über eine Kante löst das Ziel einmalig über die Masken-Map der Welt auf und cached es beidseitig; jede weitere Transition über dieselbe Kante ist ein direkter Array-Zugriff mit vorberechneten Spalten-Offsets ohne Hash-Lookup und ohne Allokation. Relationen (`#3450`) und Shared-Components (`#3455`): Neben der Komponenten-Maske gehören eine sortierte Menge von `(RelationType, TargetEntity)`-Paaren (`RelationType#pair(long)`) sowie unveränderliche Shared-Components (als Chunk-Metadaten für Instancing-Gruppierung) zum Archetype-Schlüssel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long mask()` | Liefert die Komponenten-Bitmaske. | – | Maske | – |
| `int pairCount()` | Liefert die Anzahl der Relations-Paare dieses Archetypes (`#3450`). | – | Paar-Anzahl | – |
| `long pair(int index)` | Liefert ein Relations-Paar (aufsteigend sortiert, `#3450`). | `index`: Paar-Index | Paar-ID (`RelationType#pair(long)`) | – |
| `boolean hasPair(long pair)` | Prüft, ob der Archetype ein Relations-Paar enthält (`#3450`). | `pair`: Paar-ID (`RelationType#pair(long)`) | `true`, wenn enthalten | – |
| `int sharedComponentCount()` | Liefert die Anzahl der Shared-Components dieses Archetypes (`#3455`). | – | Anzahl Shared-Components | – |
| `int sharedComponentHash()` | Liefert den deterministischen Hash aller Shared-Components dieses Archetypes (`#3455`). | – | Shared-Component-Hash (`0` ohne Shared-Components) | – |
| `boolean hasSharedComponent(SharedComponentType<?> type)` | Prüft, ob der Archetype eine Shared-Component des angegebenen Typs besitzt (`#3455`). | `type`: Shared-Component-Typ | `true`, wenn gesetzt | – |
| `<T> T sharedComponent(SharedComponentType<T> type)` | Liefert den Wert einer Shared-Component (`#3455`). | `type`: Shared-Component-Typ | Wert oder `null`, wenn nicht gesetzt | – |
| `Map<SharedComponentType<?>, Object> sharedComponents()` | Liefert alle Shared-Components dieses Archetypes als unveränderliche Map (`#3455`). | – | Map von Typ zu unveränderlichem Wert | – |
| `List<ComponentType> types()` | Liefert die enthaltenen Komponententypen (nach `ComponentType#id()` sortiert). | – | unveränderliche Typliste | – |
| `boolean contains(ComponentType type)` | Prüft, ob der Archetype einen Typ enthält. | `type`: Komponententyp | `true`, wenn enthalten | – |
| `int chunkCapacity()` | Liefert die Entity-Kapazität eines Chunks dieses Archetypes. | – | Zeilen pro Chunk | – |
| `int chunkCount()` | Liefert die Anzahl der Chunks. | – | Chunk-Anzahl | – |
| `ArchetypeChunk chunk(int index)` | Liefert einen Chunk. | `index`: Chunk-Index | Chunk | – |
| `int entityCount()` | Liefert die Anzahl der Entities dieses Archetypes. | – | Entity-Anzahl | – |
| `int columnOffset(ComponentType type)` | Liefert den Spaltenanfang eines Typs in jedem Chunk. | `type`: Komponententyp | Byte-Offset | `IllegalArgumentException`: wenn der Typ nicht enthalten ist oder in einer Heap-Float-Spalte liegt |
| `int gapCount()` | Zählt Lücken der Chunk-Belegung (`#3438`): freie Zeilen in allen Chunks außer dem letzten sowie belegte Zeilen, deren Entity tot ist oder deren Eintrag in der Entity-Location-Tabelle nicht auf genau diese Zeile zeigt. Durch Swap-and-Pop-Entfernung ist das Ergebnis stets `0`; die Methode dient der Verifikation. | – | Anzahl Lücken | – |

## `ArchetypeChunk`

```text
final class ArchetypeChunk
```

16-KiB-alignierter Off-Heap-Chunk im Structure-of-Arrays-Layout (`#3423`). Ein Chunk speichert bis zu `capacity()` Entities eines `Archetype`s: zuerst eine Spalte mit den 64-Bit-Handles, danach je Komponententyp eine zusammenhängende Spalte (16-Byte-aligniert). Für allokationsfreie Hot-Loops liefert `memory()` den nativen Puffer und `columnOffset(ComponentType)` den Spaltenanfang; Feldzugriffe erfolgen dann absolut, z. B. `memory.getFloat(posColumn + row * 12 + 4)`. Komponenten mit `ComponentType#floatColumn()` liegen stattdessen in einer je Chunk einmalig angelegten Heap-`float[]`-Spalte (`floatColumn(ComponentType)`, Feld `f` der Zeile `r` an Index `r * floatCount + f`). Schleifen über solche Spalten sind bounds-check-freundlich, werden von C2 vektorisiert und allokieren nichts (P0-Welle 9b: 1 Mio. Position/Velocity-Entities ≈ 0,5 ms statt ≈ 1,9 ms). Change-Detection (`#3431`): Jede Komponentenspalte trägt einen Versionsstempel (`columnVersion(ComponentType)`) mit dem globalen Change-Tick der Welt (`EcsWorld#changeTick()`) zum Zeitpunkt der letzten Schreiboperation. `setFloat`/`setInt`, strukturelle Änderungen (neue oder verschobene Zeilen) und `floatColumnForWrite(ComponentType)` stempeln automatisch; wer über `memory()` oder `floatColumn(ComponentType)` direkt schreibt, ruft `markChanged(ComponentType)` auf. Ein `Changed<T>`-Filter vergleicht nur diesen Stempel und berührt keine Entity-Spalte. Shared-Components (`#3455`): Unveränderliche Gruppierungskomponenten liegen als Chunk-Metadaten am besitzenden `Archetype` (`sharedComponent(SharedComponentType)`, `sharedComponentHash()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHUNK_BYTES` | `int` | `16384` | Größe eines Chunks in Bytes (16 KiB). |
| `CHUNK_ALIGNMENT` | `int` | `16384` | Alignment der Chunk-Basisadresse in Bytes. |
| `COLUMN_ALIGNMENT` | `int` | `16` | Alignment jeder Spalte innerhalb des Chunks in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Archetype archetype()` | Liefert den besitzenden Archetype. | – | Archetype | – |
| `ByteBuffer memory()` | Liefert den nativen Off-Heap-Speicher des Chunks (native Byte-Order, absolute Zugriffe). | – | Chunk-Speicher | – |
| `int size()` | Liefert die Anzahl belegter Zeilen. | – | Zeilenanzahl | – |
| `int capacity()` | Liefert die maximale Zeilenanzahl. | – | Kapazität | – |
| `boolean isFull()` | Prüft, ob der Chunk voll ist. | – | `true`, wenn `size() == capacity()` | – |
| `boolean isAligned()` | Prüft das 16-KiB-Alignment der nativen Basisadresse. | – | `true`, wenn der Chunk auf `CHUNK_ALIGNMENT` Bytes aligniert ist | – |
| `long entity(int row)` | Liefert das Handle der Entity in Zeile `row`. | `row`: Zeile | Entity-Handle | – |
| `int columnOffset(ComponentType type)` | Liefert den Byte-Offset der Spalte eines Komponententyps. | `type`: Komponententyp | Spaltenanfang in `memory()` | `IllegalArgumentException`: wenn der Archetype den Typ nicht enthält |
| `<T> T sharedComponent(SharedComponentType<T> type)` | Liefert den Wert einer Shared-Component-Metadate dieses Chunks (`#3455`). | `type`: Shared-Component-Typ | Wert oder `null`, wenn nicht gesetzt | – |
| `int sharedComponentHash()` | Liefert den deterministischen Hash aller Shared-Components dieses Chunks (`#3455`). | – | Shared-Component-Hash (`0` ohne Shared-Components) | – |
| `float[] floatColumn(ComponentType type)` | Liefert die Heap-`float[]`-Spalte einer Float-Spalten-Komponente (Länge `capacity() * type.floatCount()`; gültig sind die ersten `size() * type.floatCount()` Werte). Das Array ist die Speicherung selbst — Schreibzugriffe wirken direkt. | `type`: Komponententyp mit `ComponentType#floatColumn()` | Spalte | `IllegalArgumentException`: wenn der Archetype den Typ nicht als Float-Spalte enthält |
| `float[] floatColumnForWrite(ComponentType type)` | Liefert die Float-Spalte wie `floatColumn(ComponentType)` und stempelt die Spalte vorab als geändert (`markChanged(ComponentType)`). | `type`: Komponententyp mit `ComponentType#floatColumn()` | Spalte | `IllegalArgumentException`: wenn der Archetype den Typ nicht als Float-Spalte enthält |
| `long columnVersion(ComponentType type)` | Liefert den Versionsstempel einer Komponentenspalte: den Change-Tick der letzten Schreiboperation (`#3431`); `0`, wenn nie geschrieben. | `type`: Komponententyp | Versionsstempel | – |
| `void markChanged(ComponentType type)` | Stempelt eine Komponentenspalte mit dem aktuellen Change-Tick der Welt (`#3431`). | `type`: Komponententyp | – | `IllegalArgumentException`: wenn der Archetype den Typ nicht enthält |
| `float getFloat(ComponentType type, int row, int floatIndex)` | Liest ein `float`-Feld einer Komponente. | `type`: Komponententyp<br>`row`: Zeile<br>`floatIndex`: Index des Floats innerhalb der Komponente | Wert | – |
| `void setFloat(ComponentType type, int row, int floatIndex, float value)` | Schreibt ein `float`-Feld einer Komponente. | `type`: Komponententyp<br>`row`: Zeile<br>`floatIndex`: Index des Floats innerhalb der Komponente<br>`value`: Wert | – | – |
| `int getInt(ComponentType type, int row, int intIndex)` | Liest ein `int`-Feld einer Komponente. | `type`: Komponententyp<br>`row`: Zeile<br>`intIndex`: Index des Ints innerhalb der Komponente | Wert | – |
| `void setInt(ComponentType type, int row, int intIndex, int value)` | Schreibt ein `int`-Feld einer Komponente. | `type`: Komponententyp<br>`row`: Zeile<br>`intIndex`: Index des Ints innerhalb der Komponente<br>`value`: Wert | – | – |
| `long getLong(ComponentType type, int row, int longIndex)` | Liest ein `long`-Feld einer Off-Heap-Komponente (z. B. ein Entity-Handle). | `type`: Komponententyp (keine Heap-Float-Spalte)<br>`row`: Zeile<br>`longIndex`: Index des Longs innerhalb der Komponente | Wert | – |
| `void setLong(ComponentType type, int row, int longIndex, long value)` | Schreibt ein `long`-Feld einer Off-Heap-Komponente (z. B. ein Entity-Handle). | `type`: Komponententyp (keine Heap-Float-Spalte)<br>`row`: Zeile<br>`longIndex`: Index des Longs innerhalb der Komponente<br>`value`: Wert | – | – |

## `CommandBuffer`

```text
final class CommandBuffer
```

Deferred-Kommandopuffer eines einzelnen Workers für strukturelle ECS-Mutationen (`#3427`). Jeder Puffer gehört genau einem Worker-Thread (Single-Writer) und benötigt daher weder Locks noch CAS. Kommandos werden als `long`-Tripel in einem wachsenden Array kodiert. `spawn(long)` liefert ein vorläufiges Handle mit `EntityHandle#FLAG_DEFERRED` (Index = lokale Spawn-Nummer, Generation = Worker-ID), das in späteren Kommandos desselben Puffers verwendet werden darf und beim Flush durch das echte Handle ersetzt wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int workerId()` | Liefert die Worker-ID dieses Puffers. | – | Worker-ID | – |
| `long spawn(ComponentType... types)` | Zeichnet das Erzeugen einer Entity mit den angegebenen Komponenten auf. | `types`: Komponententypen | vorläufiges Handle (nur in diesem Puffer gültig) | – |
| `long spawn(long mask)` | Zeichnet das Erzeugen einer Entity mit Archetype-Maske auf. | `mask`: Archetype-Maske | vorläufiges Handle (nur in diesem Puffer gültig) | – |
| `void despawn(long handle)` | Zeichnet das Zerstören einer Entity auf. | `handle`: echtes oder vorläufiges Handle | – | – |
| `void addComponent(long handle, ComponentType type)` | Zeichnet das Hinzufügen einer Komponente auf. | `handle`: echtes oder vorläufiges Handle<br>`type`: Komponententyp | – | – |
| `void removeComponent(long handle, ComponentType type)` | Zeichnet das Entfernen einer Komponente auf. | `handle`: echtes oder vorläufiges Handle<br>`type`: Komponententyp | – | – |
| `int commandCount()` | Liefert die Anzahl aufgezeichneter Kommandos. | – | Kommandoanzahl | – |
| `boolean isEmpty()` | Prüft, ob keine Kommandos vorliegen. | – | `true`, wenn leer | – |
| `void clear()` | Verwirft alle Kommandos. | – | – | – |

## `CommandBufferSet`

```text
final class CommandBufferSet
```

Satz thread-lokaler `CommandBuffer` mit deterministischem Sync-Point-Flush (`#3427`). Jeder Worker bindet sich per `bindCurrentThread(int)` an seinen Puffer und schreibt danach über `current()` lock-frei hinein. `flush(EcsWorld)` wird am Sync-Point aufgerufen, nachdem alle Worker fertig sind (Happens-Before z. B. über `join`/`waitFor`), und spielt die Puffer strikt in Worker-ID-Reihenfolge und innerhalb eines Puffers in Aufzeichnungsreihenfolge ab. Damit hängen die vergebenen Entity-IDs und Archetypes nur von den aufgezeichneten Kommandos ab, nicht vom Thread-Timing.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CommandBufferSet(int workerCount)` | Erzeugt einen Satz mit einem Puffer pro Worker. | `workerCount`: Anzahl Worker (mindestens 1) | `IllegalArgumentException`: wenn `workerCount < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int workerCount()` | Liefert die Anzahl der Puffer. | – | Worker-Anzahl | – |
| `CommandBuffer forWorker(int workerId)` | Liefert den Puffer eines Workers. | `workerId`: Worker-ID | Puffer | – |
| `CommandBuffer bindCurrentThread(int workerId)` | Bindet den aufrufenden Thread an den Puffer `workerId`. | `workerId`: Worker-ID | gebundener Puffer | – |
| `void unbindCurrentThread()` | Löst die Bindung des aufrufenden Threads. | – | – | – |
| `CommandBuffer current()` | Liefert den an den aufrufenden Thread gebundenen Puffer. | – | Puffer | `IllegalStateException`: wenn der Thread nicht gebunden ist |
| `int pendingCommands()` | Liefert die Gesamtzahl aufgezeichneter Kommandos. | – | Kommandoanzahl | – |
| `long[] flush(EcsWorld world)` | Deterministischer Sync-Point-Flush: spielt alle Puffer in Worker-ID-Reihenfolge ab und leert sie. | `world`: Zielwelt | echte Handles aller Spawns in Flush-Reihenfolge | – |

## `ComponentObserver`

```text
interface ComponentObserver
```

Reaktiver Event-Hook auf Komponentenebene (`#3456`), z. B. für GPU-Buffer-Allokation bei `ObserverEvent#ON_ADD` oder Audio-Source-Cleanup bei `ObserverEvent#ON_REMOVE`. Bei `ObserverEvent#ON_REMOVE` (sowohl `EcsWorld#removeComponent` als auch `EcsWorld#despawn`) zeigt `chunk`/`row` garantiert noch auf die intakten, unveränderten Komponentendaten vor deren Freigabe oder Swap-Back-Überschreibung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onEvent(EcsWorld world, long entity, ComponentType type, ArchetypeChunk chunk, int row)` | Reagiert auf ein Komponenten-Ereignis einer Entity. | `world`: betroffene Welt<br>`entity`: Handle der Entity<br>`type`: betroffener Komponententyp<br>`chunk`: Chunk der Entity<br>`row`: Zeile der Entity im Chunk | – | – |

## `ComponentType`

```text
final record ComponentType
```

Beschreibung eines plain-old-data-Komponententyps mit fester Byte-Größe (`#3423`). Die `id` (0..63) ist zugleich die Bitposition in der 64-Bit-Archetype-Maske. Instanzen werden über `EcsWorld#component(String, int)` in deterministischer Registrierungsreihenfolge vergeben. Typen mit `floatColumn == true` (registriert über `EcsWorld#floatComponent(String, int)`) bestehen nur aus `float`-Feldern und liegen je Chunk in einer zusammenhängenden Heap-`float[]`-Spalte statt im Off-Heap-Puffer: Auf Java 21 vektorisiert C2 Schleifen über zwei `float[]` zuverlässig, über Direct-Buffer mit laufzeitabhängigen Spalten-Offsets dagegen nicht (P0-Welle 9b).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Bitposition in der Archetype-Maske (`0..MAX_COMPONENT_TYPES-1`) |
| `name` | `String` | eindeutiger Name (z. B. `"Position"`), wird von `Read`/`Write` referenziert |
| `sizeBytes` | `int` | Größe einer Komponenteninstanz in Bytes (`1..MAX_SIZE_BYTES`) |
| `floatColumn` | `boolean` | `true`, wenn die Komponente in einer Heap-`float[]`-Spalte gespeichert wird |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_COMPONENT_TYPES` | `int` | `64` | Maximale Anzahl Komponententypen pro Welt (Bits der Archetype-Maske). |
| `MAX_SIZE_BYTES` | `int` | `1024` | Maximale Größe einer Komponente in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ComponentType(int id, String name, int sizeBytes, boolean floatColumn)` | Validiert die Komponentenbeschreibung. | `id`: Bitposition<br>`name`: Name<br>`sizeBytes`: Größe in Bytes<br>`floatColumn`: Heap-`float[]`-Spalte statt Off-Heap-Spalte | `IllegalArgumentException`: bei Wertebereichsverletzung, leerem Namen oder einer Float-Spalten-Größe, die kein Vielfaches von 4 Bytes ist |
| `ComponentType(int id, String name, int sizeBytes)` | Erzeugt einen Off-Heap-Komponententyp (`floatColumn == false`). | `id`: Bitposition<br>`name`: Name<br>`sizeBytes`: Größe in Bytes | `IllegalArgumentException`: bei Wertebereichsverletzung oder leerem Namen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int floatCount()` | Liefert die Anzahl `float`-Felder je Komponenteninstanz (`sizeBytes / 4`). | – | Floats je Instanz | – |
| `long bit()` | Liefert das Masken-Bit dieses Typs. | – | `1L << id` | – |
| `static long maskOf(ComponentType... types)` | Bildet die Archetype-Maske aus mehreren Typen. | `types`: Komponententypen | ODER-verknüpfte Maske | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int sizeBytes()` | – | – | – | – |
| `boolean floatColumn()` | – | – | – | – |

## `DeclarativeEcsSystem`

```text
interface DeclarativeEcsSystem extends EcsSystem
```

ECS-System mit statisch eincompilierten Abhängigkeits-Metadaten (`#3445`). Implementierungen werden von `VJavaSystemCompiler` aus `.vjava`-Deklarationen (`@EcsSystem`, `@Query`, `@Read`, `@Write`, `@After`, `@Before`) erzeugt. Die Metadaten stehen als `static final`-Konstanten im generierten Bytecode; `SystemScheduler` liest sie über diese Interface-Methoden und benötigt keine Annotationen oder Reflection.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den eindeutigen Systemnamen. | – | Name | – |
| `List<String> reads()` | Liefert die gelesenen Komponenten. | – | Komponentennamen | – |
| `List<String> writes()` | Liefert die geschriebenen Komponenten. | – | Komponentennamen | – |
| `List<String> runsAfter()` | Liefert die Systeme, nach denen dieses System laufen muss (`@After`). | – | Systemnamen | – |
| `List<String> runsBefore()` | Liefert die Systeme, vor denen dieses System laufen muss (`@Before`). | – | Systemnamen | – |
| `List<String> queryAll()` | Liefert den `all`-Filter der deklarierten Query. | – | Komponentennamen | – |
| `List<String> queryAny()` | Liefert den `any`-Filter der deklarierten Query. | – | Komponentennamen | – |
| `List<String> queryNone()` | Liefert den `none`-Filter der deklarierten Query. | – | Komponentennamen | – |
| `List<String> queryChanged()` | Liefert den `changed`-Filter der deklarierten Query. | – | Komponentennamen | – |
| `boolean hasQuery()` | Prüft, ob eine Query deklariert wurde. | – | `true`, wenn mindestens ein Query-Filter gesetzt ist | – |
| `QueryDescriptor queryDescriptor(EcsWorld world)` | Löst die deklarierte Query gegen die Komponenten einer Welt auf. | `world`: Welt | Query-Deskriptor | `IllegalArgumentException`: wenn eine Komponente nicht registriert ist |
| `static ComponentType[] resolve(EcsWorld world, List<String> names)` | – | `world`<br>`names` | – | – |

## `EcsQuery`

```text
final class EcsQuery
```

Kompilierte Query mit inkrementell gepflegter Archetype-Liste (`#3430`) und `Changed<T>`-Filter über Chunk-Versionsstempel (`#3431`). Erzeugung über `EcsWorld#query(QueryDescriptor)`. Die Welt bietet jeden Archetype genau einmal an (`offer(Archetype)`): beim Kompilieren die bestehenden, danach jeden neuen bei seiner Erstentstehung. Nur dort wird die Maske ausgewertet (`matchEvaluations()`); die Frame-Iteration läuft ausschließlich über die gecachte Archetype-Liste ohne jede Masken-Berechnung. `forEachChangedChunk(Consumer)` prüft je Chunk nur die Versionsstempel der Changed-Spalten gegen den Change-Tick des letzten Laufs — O(ChunkCount), ohne Zugriff auf die Entity-Spalte.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QueryDescriptor descriptor()` | Liefert den Deskriptor. | – | Deskriptor | – |
| `int archetypeCount()` | Liefert die Anzahl passender Archetypes. | – | Anzahl | – |
| `Archetype archetype(int index)` | Liefert einen passenden Archetype. | `index`: Index in `[0, archetypeCount())` | Archetype | `IndexOutOfBoundsException`: bei ungültigem Index |
| `long matchEvaluations()` | Liefert, wie oft insgesamt ein Archetype gegen den Deskriptor geprüft wurde (einmal je Archetype). | – | Anzahl Masken-Auswertungen | – |
| `long chunksTested()` | Liefert die Gesamtzahl der in `forEachChangedChunk(Consumer)` geprüften Chunks. | – | Anzahl geprüfter Chunks | – |
| `long lastRunTick()` | Liefert den Change-Tick, bis zu dem der letzte `forEachChangedChunk(Consumer)`-Lauf Änderungen gesehen hat. | – | Change-Tick (`0` vor dem ersten Lauf) | – |
| `void forEachChunk(Consumer<ArchetypeChunk> action)` | Ruft `action` für jeden Chunk aller passenden Archetypes auf (ohne Changed-Filter, ohne Masken-Prüfung, allokationsfrei). | `action`: Chunk-Verarbeitung | – | – |
| `int forEachChangedChunk(Consumer<ArchetypeChunk> action)` | Ruft `action` nur für Chunks auf, deren Changed-Spalten seit dem letzten Lauf geschrieben wurden (bei leerem Changed-Filter: alle Chunks). Unveränderte Chunks werden allein über `ArchetypeChunk#columnVersion(ComponentType)` übersprungen. Danach gilt der aktuelle Change-Tick als gesehen und die Welt schaltet ihn weiter, sodass spätere Schreibzugriffe beim nächsten Lauf erkannt werden. | `action`: Chunk-Verarbeitung | Anzahl besuchter Chunks | – |

## `EcsSystem`

```text
interface EcsSystem
```

Ein ECS-System, das pro Tick über Komponenten-Chunks einer `EcsWorld` iteriert (`#3424`). Komponentenzugriffe werden per `Read`/`Write` an der Klasse oder programmatisch über `SystemScheduler#add(EcsSystem, java.util.Set, java.util.Set)` deklariert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(EcsWorld world, double deltaSeconds)` | Führt das System für einen Tick aus. | `world`: Welt<br>`deltaSeconds`: Zeitschritt in Sekunden | – | – |
| `String name()` | Liefert den eindeutigen Namen des Systems im Scheduler. | – | Name, standardmäßig der einfache Klassenname | – |

## `EcsWorld`

```text
final class EcsWorld implements AutoCloseable
```

ECS-Welt: Entity-Registry, Komponententypen, Archetypes und Off-Heap-Chunks (`#3422`–`#3427`). Strukturelle Mutationen (`spawn`, `despawn`, `addComponent`, `removeComponent`) sind nicht thread-sicher und gehören auf den Haupt-Thread bzw. in den deterministischen Sync-Point eines `CommandBufferSet`. Komponenten-Iteration über `forEachChunk(long, Consumer)` ist allokationsfrei und darf von parallelen Systemen mit disjunkten Schreibzugriffen genutzt werden. P1-Welle 7: Add/Remove-Component folgen den gecachten, vorberechneten Kanten des Archetype-Graphen (`#3429`); `query(QueryDescriptor)` liefert inkrementell abonnierte Queries (`#3430`); jede Spalte trägt einen Change-Tick-Stempel (`#3431`); `sparseTag(String)` speichert flüchtige Tags ohne Archetype-Wechsel (`#3428`); `resources()` hält typsichere Singleton-Ressourcen (`#3436`). P1-Welle 8 &amp; P2: `addPair(long, RelationType, long)` macht `(RelationType, TargetEntity)`-Paare zum Archetype-Bestandteil (`#3450`); `setSharedComponent` gruppiert Entities über unveränderliche Shared-Components in gemeinsame Chunks (`#3455`); `onAdd`/`onRemove`/`onSet` feuern deterministische reaktive Observer auf Komponentenebene (`#3456`); `toBinarySnapshot()`/ `fromBinarySnapshot(byte[])` serialisieren und laden Welten binär per Zstd (`#3452`). Welten mit eigenem ID-Raum (`EcsWorld(int, int)`) stempeln ihre Handles mit der ID-Raum-Nummer und lehnen fremde Handles ab (`#3451`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARALLEL_CHUNK_BATCH` | `int` | `32` | Anzahl Chunks pro Job bei `forEachChunkParallel(long, Consumer, JobSystem)`. |
| `MAX_ID_SPACE` | `int` | `127` | Größte ID-Raum-Nummer einer isolierten Welt (`#3451`; Bit 7 ist `EntityHandle#FLAG_DEFERRED`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EcsWorld()` | Erzeugt eine Welt mit `EntityRegistry#DEFAULT_CAPACITY` Entity-Slots. | – | – |
| `EcsWorld(int maxEntities)` | Erzeugt eine Welt mit fester Entity-Kapazität. | `maxEntities`: maximale Anzahl Entity-Slots | `IllegalArgumentException`: wenn `maxEntities < 1` |
| `EcsWorld(int maxEntities, int idSpace)` | Erzeugt eine Welt mit eigenem ID-Raum (`#3451`): alle Handles tragen `idSpace` im Flag-Byte; Handles anderer ID-Räume gelten in dieser Welt als nicht lebendig. | `maxEntities`: maximale Anzahl Entity-Slots<br>`idSpace`: ID-Raum-Nummer (`0..``MAX_ID_SPACE`; `0` = Standardwelt) | `IllegalArgumentException`: wenn `maxEntities < 1` oder `idSpace` außerhalb des Bereichs |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ComponentType component(String name, int sizeBytes)` | Registriert (oder liefert) einen Komponententyp; IDs werden in Registrierungsreihenfolge vergeben. | `name`: eindeutiger Name<br>`sizeBytes`: Größe in Bytes | Komponententyp | `IllegalArgumentException`: bei Größenkonflikt mit bestehender Registrierung oder mehr als 64 Typen |
| `ComponentType floatComponent(String name, int floatCount)` | Registriert (oder liefert) einen reinen `float`-Komponententyp, der je Chunk in einer Heap- `float[]`-Spalte liegt (`ArchetypeChunk#floatColumn(ComponentType)`); für vektorisierbare, allokationsfreie Hot-Loops (z. B. Position/Velocity). | `name`: eindeutiger Name<br>`floatCount`: Floats je Instanz | Komponententyp mit `ComponentType#floatColumn()` | `IllegalArgumentException`: bei Größen-/Speicherkonflikt mit bestehender Registrierung oder mehr als 64 Typen |
| `<T> SharedComponentType<T> sharedComponent(String name, Class<T> valueType)` | Registriert (oder liefert) einen Shared-Component-Typ (`#3455`). | `name`: eindeutiger Name<br>`valueType`: Wertklasse (z. B. `MeshMaterialKey`) | Shared-Component-Typ | `IllegalArgumentException`: bei Typkonflikt mit bestehender Registrierung |
| `SharedComponentType<?> sharedComponentType(String name)` | Sucht einen registrierten Shared-Component-Typ per Name (`#3455`). | `name`: Name | Typ oder `null` | – |
| `SharedComponentType<?> sharedComponentType(int id)` | Sucht einen registrierten Shared-Component-Typ per ID (`#3455`). | `id`: Typ-ID | Typ | `IllegalArgumentException`: bei unbekannter ID |
| `<T> boolean setSharedComponent(long handle, SharedComponentType<T> type, T value)` | Setzt (oder ersetzt) eine unveränderliche Shared-Component einer Entity und verschiebt sie in den entsprechenden Archetype-/Chunk-Batch (`#3455`). | `handle`: lebendes Handle<br>`type`: Shared-Component-Typ<br>`value`: unveränderlicher Wert (nicht `null`) | `true`, wenn sich der Wert geändert hat (oder neu gesetzt wurde) | `IllegalArgumentException`: wenn das Handle nicht lebt oder der Wert nicht zum Typ passt |
| `boolean removeSharedComponent(long handle, SharedComponentType<?> type)` | Entfernt eine Shared-Component von einer Entity (`#3455`). | `handle`: lebendes Handle<br>`type`: Shared-Component-Typ | `true`, wenn die Shared-Component vorhanden war | `IllegalArgumentException`: wenn das Handle nicht lebt |
| `<T> T getSharedComponent(long handle, SharedComponentType<T> type)` | Liefert den aktuellen Shared-Component-Wert einer Entity (`#3455`). | `handle`: Handle<br>`type`: Shared-Component-Typ | Wert oder `null`, wenn tot oder nicht gesetzt | – |
| `<T> long spawnShared(SharedComponentType<T> sharedType, T sharedValue, ComponentType... types)` | Erzeugt eine Entity direkt im Archetype mit einer Shared-Component (`#3455`). | `sharedType`: Shared-Component-Typ<br>`sharedValue`: unveränderlicher Wert<br>`types`: Komponententypen | Handle | – |
| `<T> List<Archetype> sharedArchetypes(SharedComponentType<T> type, T value)` | Liefert alle Archetypes mit der angegebenen Shared-Component-Ausprägung in O(1) über den Shared-Index (`#3455`). | `type`: Shared-Component-Typ<br>`value`: gesuchter Wert | unveränderliche Liste passender Archetypes | – |
| `<T> void forEachSharedChunk(long requiredMask, SharedComponentType<T> type, T value, Consumer<ArchetypeChunk> action)` | Iteriert über alle nicht-leeren Chunks, die `requiredMask` und die Shared-Component `(type, value)` tragen (`#3455`). | `requiredMask`: benötigte Komponenten-Maske<br>`type`: Shared-Component-Typ<br>`value`: gesuchter Wert<br>`action`: Chunk-Verarbeitung | – | – |
| `ObserverHandle observe(ObserverEvent event, ComponentType type, ComponentObserver observer)` | Registriert einen reaktiven Observer für ein Komponenten-Ereignis (`#3456`). Observer desselben Typs und Ereignisses feuern deterministisch in Registrierungsreihenfolge. | `event`: Ereignisart (`ObserverEvent#ON_ADD`, `ObserverEvent#ON_REMOVE`, `ObserverEvent#ON_SET`)<br>`type`: Komponententyp<br>`observer`: Callback | Abmelde-Handle | – |
| `ObserverHandle onAdd(ComponentType type, ComponentObserver observer)` | Registriert einen `ObserverEvent#ON_ADD`-Observer (`#3456`). | `type`: Komponententyp<br>`observer`: Callback | Abmelde-Handle | – |
| `ObserverHandle onRemove(ComponentType type, ComponentObserver observer)` | Registriert einen `ObserverEvent#ON_REMOVE`-Observer (`#3456`). Feuert deterministisch beim `removeComponent` und beim `despawn` vor Freigabe der Komponentendaten. | `type`: Komponententyp<br>`observer`: Callback | Abmelde-Handle | – |
| `ObserverHandle onSet(ComponentType type, ComponentObserver observer)` | Registriert einen `ObserverEvent#ON_SET`-Observer (`#3456`). | `type`: Komponententyp<br>`observer`: Callback | Abmelde-Handle | – |
| `void notifySet(long handle, ComponentType type)` | Benachrichtigt registrierte `ObserverEvent#ON_SET`-Observer explizit nach direkten Speicherzugriffen (`#3456`). | `handle`: lebendes Handle<br>`type`: Komponententyp | – | `IllegalArgumentException`: wenn das Handle nicht lebt oder die Komponente nicht besitzt |
| `int idSpace()` | Liefert die ID-Raum-Nummer dieser Welt (`#3451`). | – | ID-Raum (`0` = Standardwelt) | – |
| `RelationType relation(String name)` | Registriert (oder liefert) einen Relationstyp (`#3450`); IDs werden ab 1 in Registrierungsreihenfolge vergeben. | `name`: eindeutiger Name (z. B. `ChildOf`) | Relationstyp | `IllegalArgumentException`: bei mehr als `RelationType#MAX_RELATION_TYPES` Relationstypen |
| `boolean addPair(long handle, RelationType relation, long target)` | Fügt das Paar `(relation, target)` hinzu und verschiebt die Entity in den Archetype mit diesem Paar (`#3450`). | `handle`: Entity<br>`relation`: Relationstyp dieser Welt<br>`target`: lebendes Ziel dieser Welt | `true`, wenn das Paar neu ist | `IllegalArgumentException`: wenn Entity oder Ziel nicht leben |
| `boolean removePair(long handle, RelationType relation, long target)` | Entfernt das Paar `(relation, target)` (`#3450`). | `handle`: Entity<br>`relation`: Relationstyp<br>`target`: Ziel (darf bereits zerstört sein) | `true`, wenn das Paar vorhanden war | `IllegalArgumentException`: wenn die Entity nicht lebt |
| `boolean hasPair(long handle, RelationType relation, long target)` | Prüft, ob eine Entity das Paar `(relation, target)` besitzt (`#3450`). | `handle`: Entity<br>`relation`: Relationstyp<br>`target`: Ziel | `true`, wenn lebendig und Paar vorhanden | – |
| `List<Archetype> pairArchetypes(RelationType relation, long target)` | Liefert genau die Archetypes, die das Paar `(relation, target)` enthalten (`#3450`): ein Hash-Zugriff auf den Paar-Index, keine Prüfung anderer Archetypes. | `relation`: Relationstyp<br>`target`: Ziel | unveränderliche Sicht (leer, wenn kein Archetype das Paar trägt) | – |
| `void forEachPairChunk(RelationType relation, long target, Consumer<ArchetypeChunk> action)` | Query nach `(relation, target)`: ruft `action` für jeden nicht-leeren Chunk der passenden Archetypes auf (`#3450`). Kosten O(MatchingArchetypes + Chunks); andere Archetypes werden nicht besucht. | `relation`: Relationstyp<br>`target`: Ziel (z. B. Eltern-Entity bei `ChildOf`)<br>`action`: Chunk-Verarbeitung | – | – |
| `ComponentType componentType(String name)` | Sucht einen registrierten Komponententyp per Name. | `name`: Name | Typ oder `null` | – |
| `ComponentType componentType(int id)` | Sucht einen registrierten Komponententyp per ID. | `id`: Typ-ID | Typ | `IllegalArgumentException`: wenn die ID nicht registriert ist |
| `long spawn(ComponentType... types)` | Erzeugt eine Entity mit den angegebenen (genullten) Komponenten. | `types`: Komponententypen | Handle | – |
| `long spawnWithMask(long mask)` | Erzeugt eine Entity mit der Komponenten-Maske `mask`. | `mask`: Archetype-Maske (nur registrierte Typen) | Handle | `IllegalArgumentException`: bei unbekannten Typ-Bits |
| `boolean despawn(long handle)` | Zerstört eine Entity. Registrierte `ObserverEvent#ON_REMOVE`-Observer feuern deterministisch vor Freigabe bzw. Swap-Remove der Komponentendaten (`#3456`). | `handle`: Handle | `true`, wenn die Entity lebte | – |
| `boolean isAlive(long handle)` | Prüft, ob ein Handle lebt. | `handle`: Handle | `true`, wenn lebendig | – |
| `boolean addComponent(long handle, ComponentType type)` | Fügt eine (genullte) Komponente hinzu und verschiebt die Entity in den neuen Archetype. | `handle`: Handle<br>`type`: Komponententyp | `true`, wenn die Komponente neu ist | `IllegalArgumentException`: wenn das Handle nicht lebt |
| `boolean removeComponent(long handle, ComponentType type)` | Entfernt eine Komponente und verschiebt die Entity in den neuen Archetype. Ein registrierter `ObserverEvent#ON_REMOVE`-Observer feuert deterministisch vor der Migration (`#3456`). | `handle`: Handle<br>`type`: Komponententyp | `true`, wenn die Komponente vorhanden war | `IllegalArgumentException`: wenn das Handle nicht lebt |
| `boolean hasComponent(long handle, ComponentType type)` | Prüft, ob eine Entity eine Komponente besitzt. | `handle`: Handle<br>`type`: Komponententyp | `true`, wenn lebendig und Komponente vorhanden | – |
| `long archetypeMask(long handle)` | Liefert die Archetype-Maske einer Entity. | `handle`: Handle | Maske | `IllegalArgumentException`: wenn das Handle nicht lebt |
| `float getFloat(long handle, ComponentType type, int floatIndex)` | Liest ein `float`-Feld einer Komponente. | `handle`: Handle<br>`type`: Komponententyp<br>`floatIndex`: Float-Index innerhalb der Komponente | Wert | – |
| `void setFloat(long handle, ComponentType type, int floatIndex, float value)` | Schreibt ein `float`-Feld einer Komponente. | `handle`: Handle<br>`type`: Komponententyp<br>`floatIndex`: Float-Index innerhalb der Komponente<br>`value`: Wert | – | – |
| `int getInt(long handle, ComponentType type, int intIndex)` | Liest ein `int`-Feld einer Komponente. | `handle`: Handle<br>`type`: Komponententyp<br>`intIndex`: Int-Index innerhalb der Komponente | Wert | – |
| `void setInt(long handle, ComponentType type, int intIndex, int value)` | Schreibt ein `int`-Feld einer Komponente. | `handle`: Handle<br>`type`: Komponententyp<br>`intIndex`: Int-Index innerhalb der Komponente<br>`value`: Wert | – | – |
| `long getLong(long handle, ComponentType type, int longIndex)` | Liest ein `long`-Feld einer Off-Heap-Komponente. | `handle`: Handle<br>`type`: Komponententyp<br>`longIndex`: Long-Index innerhalb der Komponente | Wert | – |
| `void setLong(long handle, ComponentType type, int longIndex, long value)` | Schreibt ein `long`-Feld einer Off-Heap-Komponente. | `handle`: Handle<br>`type`: Komponententyp<br>`longIndex`: Long-Index innerhalb der Komponente<br>`value`: Wert | – | – |
| `ArchetypeChunk chunkOf(long handle)` | Liefert den Chunk, in dem eine Entity liegt (O(1) über die Entity-Location-Tabelle, `#3438`). | `handle`: Handle | Chunk | `IllegalArgumentException`: wenn das Handle nicht lebt |
| `int rowOf(long handle)` | Liefert die Chunk-Zeile einer Entity (O(1) über die Entity-Location-Tabelle, `#3438`). | `handle`: Handle | Zeile im Chunk `chunkOf(long)` | `IllegalArgumentException`: wenn das Handle nicht lebt |
| `void forEachChunk(long requiredMask, Consumer<ArchetypeChunk> action)` | Ruft `action` für jeden nicht-leeren Chunk aller Archetypes auf, die `requiredMask` enthalten. Die Iteration erzeugt keine Heap-Objekte. | `requiredMask`: benötigte Komponenten-Bits<br>`action`: Chunk-Verarbeitung | – | – |
| `void forEachChunkParallel(long requiredMask, Consumer<ArchetypeChunk> action, JobSystem jobs)` | Parallele Variante von `forEachChunk(long, Consumer)`: verteilt Chunk-Bereiche zu je `PARALLEL_CHUNK_BATCH` Chunks als Kind-Jobs auf das `JobSystem` und kehrt erst zurück, wenn alle fertig sind. Heap-Allokationen entstehen nur für die Job-Verwaltung (O(Chunks / Batch)), nicht pro Entity. `action` muss für verschiedene Chunks parallel aufrufbar sein. | `requiredMask`: benötigte Komponenten-Bits<br>`action`: Chunk-Verarbeitung<br>`jobs`: Job-System | – | `CompletionException`: wenn `action` fehlschlägt |
| `EcsQuery query(QueryDescriptor descriptor)` | Kompiliert eine Query und abonniert sie für alle bestehenden und künftigen Archetypes (`#3430`). Jeder Archetype wird genau einmal gegen den Deskriptor geprüft: beim Kompilieren (bestehende) bzw. bei seiner Erstentstehung (neue). | `descriptor`: Query-Deskriptor | kompilierte Query | – |
| `SparseTagStorage sparseTag(String name)` | Liefert (oder erzeugt) einen Sparse-Set-Tag-Speicher (`#3428`). Tags ändern weder Archetype noch Chunk-Inhalt; beim `despawn(long)` wird die Entity aus allen Tag-Speichern entfernt. | `name`: Tag-Name | Tag-Speicher mit Kapazität der Entity-Registry | – |
| `ResourceRegistry resources()` | Liefert die Singleton-Ressourcen der Welt (`#3436`). | – | Ressourcen-Registry | – |
| `long changeTick()` | Liefert den aktuellen globalen Change-Tick, mit dem Schreibzugriffe Spalten stempeln (`#3431`). | – | Change-Tick (monoton, startet bei 1) | – |
| `long advanceChangeTick()` | Erhöht den globalen Change-Tick; nachfolgende Schreibzugriffe erhalten einen größeren Stempel. | – | neuer Change-Tick | – |
| `List<Archetype> archetypes()` | Liefert alle Archetypes in Erzeugungsreihenfolge. | – | unveränderliche Sicht | – |
| `int entityCount()` | Liefert die Anzahl lebendiger Entities. | – | Anzahl | – |
| `EntityRegistry registry()` | Liefert die Entity-Registry. | – | Registry | – |
| `OffHeapBlockPool chunkPool()` | Liefert den Off-Heap-Chunk-Pool. | – | Pool | – |
| `long[] aliveEntities()` | Liefert alle lebendigen Entities in deterministischer Reihenfolge (aufsteigender Slot-Index). | – | Handles | – |
| `long[] instantiate(Prefab prefab)` | Instanziiert ein Prefab (`#3442`); Kurzform für `Prefab#instantiate(EcsWorld)`. | `prefab`: Prefab | neue Handles in Prefab-Reihenfolge | – |
| `byte[] toBinarySnapshot()` | Serialisiert diese Welt verlustfrei als Zstd-komprimierten Binär-Snapshot inkl. XXH3-Prüfsumme (`#3452`). | – | Binär-Snapshot | – |
| `static EcsWorld fromBinarySnapshot(byte[] data)` | Lädt eine neue Welt aus einem Binär-Snapshot inkl. Prüfsummen-Verifikation (`#3452`). | `data`: Binär-Snapshot aus `toBinarySnapshot()` | wiederhergestellte Welt | `IllegalArgumentException`: bei ungültigem Format oder Prüfsummenfehler |
| `void restoreFromBinarySnapshot(byte[] data)` | Stellt den Zustand dieser Welt in-place aus einem Binär-Snapshot wieder her (`#3452`). | `data`: Binär-Snapshot | – | `IllegalArgumentException`: bei ungültigem Format, Prüfsummenfehler oder inkompatibler Kapazität |
| `void close()` | Gibt alle Chunks an den Pool zurück und schließt ihn. | – | – | – |

## `EntityHandle`

```text
final class EntityHandle
```

Bit-Layout und Hilfsfunktionen für 64-Bit-Entity-Handles (`#3422`). 63 56 55 32 31 0 +----------+---------------------+---------------------------------+ | Flags | Generation (24 Bit)| Index (32 Bit) | +----------+---------------------+---------------------------------+ Handles sind reine `long`-Werte (keine Objekte, kein GC-Druck). Die Generation 0 wird nie vergeben, daher ist `NULL` nie lebendig.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NULL` | `long` | `0` | Ungültiges Null-Handle. |
| `MAX_GENERATION` | `int` | `16777215` | Größte darstellbare Generation (24 Bit). |
| `MAX_FLAGS` | `int` | `255` | Größter Flag-Wert (8 Bit). |
| `FLAG_DEFERRED` | `int` | `128` | Flag für vorläufige Handles aus einem `CommandBuffer` (vor dem Sync-Point-Flush). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long pack(int index, int generation, int flags)` | Packt Index, Generation und Flags in ein Handle. | `index`: Slot-Index (nicht negativ)<br>`generation`: Generation (`0..MAX_GENERATION`)<br>`flags`: Flags (`0..MAX_FLAGS`) | gepacktes Handle | `IllegalArgumentException`: bei Wertebereichsverletzung |
| `static int index(long handle)` | Liefert den Slot-Index. | `handle`: Handle | Index (untere 32 Bit) | – |
| `static int generation(long handle)` | Liefert die Generation. | `handle`: Handle | Generation (24 Bit) | – |
| `static int flags(long handle)` | Liefert die Flags. | `handle`: Handle | Flags (8 Bit) | – |
| `static long withFlags(long handle, int flags)` | Ersetzt die Flags eines Handles; Index und Generation bleiben unverändert. | `handle`: Handle<br>`flags`: neue Flags (`0..MAX_FLAGS`) | neues Handle | `IllegalArgumentException`: bei Wertebereichsverletzung |
| `static boolean isDeferred(long handle)` | Prüft, ob das Handle ein vorläufiges `CommandBuffer`-Handle ist. | `handle`: Handle | `true`, wenn `FLAG_DEFERRED` gesetzt ist | – |
| `static String format(long handle)` | Formatiert ein Handle lesbar. | `handle`: Handle | Text der Form `Entity(index:generation[/flags])` | – |

## `EntityRegistry`

```text
final class EntityRegistry
```

Generationelle Entity-ID-Registry mit lock-freier Recycling-Queue (`#3422`). Pro Slot wird ein Zustandswort `(generation << 1) | aliveBit` gehalten. `isAlive(long)` ist ein einziger Array-Zugriff mit Vergleich (O(1)). Freigegebene Slots landen in einem lock-freien Treiber-Stack mit ABA-Tag; ein Slot, dessen Generation das 24-Bit-Maximum erreicht, wird dauerhaft stillgelegt, statt überzulaufen — dadurch können veraltete Handles nie fälschlich als lebendig gelten. Alle Operationen sind thread-sicher und allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CAPACITY` | `int` | `1048576` | Standardkapazität (`2^20` Slots). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntityRegistry()` | Erzeugt eine Registry mit `DEFAULT_CAPACITY`. | – | – |
| `EntityRegistry(int capacity)` | Erzeugt eine Registry mit fester Slot-Kapazität. | `capacity`: maximale Anzahl gleichzeitig adressierbarer Slots (mindestens 1) | `IllegalArgumentException`: wenn `capacity < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long spawn()` | Erzeugt eine neue Entity ohne Flags. | – | lebendiges Handle | `IllegalStateException`: wenn alle Slots belegt oder stillgelegt sind |
| `long spawn(int flags)` | Erzeugt eine neue Entity mit Benutzer-Flags (Flags beeinflussen die Gültigkeitsprüfung nicht). | `flags`: Flags (`0..EntityHandle.MAX_FLAGS`) | lebendiges Handle | `IllegalStateException`: wenn alle Slots belegt oder stillgelegt sind<br>`IllegalArgumentException`: bei ungültigen Flags |
| `boolean despawn(long handle)` | Zerstört eine Entity; das Handle (und alle Kopien) werden sofort ungültig. | `handle`: Handle | `true`, wenn die Entity lebte und nun zerstört ist | – |
| `boolean isAlive(long handle)` | O(1)-Gültigkeitsprüfung. | `handle`: Handle | `true`, wenn das Handle auf eine lebendige Entity der passenden Generation zeigt | – |
| `int aliveCount()` | Liefert die Anzahl lebendiger Entities. | – | Anzahl | – |
| `int capacity()` | Liefert die Slot-Kapazität. | – | Kapazität | – |
| `int highWater()` | Liefert die Anzahl jemals benutzter Slots. | – | Höchststand der Slot-Indizes | – |
| `int retiredSlots()` | Liefert die Anzahl wegen Generations-Erschöpfung stillgelegter Slots. | – | stillgelegte Slots | – |
| `int generationOf(int index)` | Liefert die aktuelle Generation eines Slots (Diagnose). | `index`: Slot-Index | Generation (0 = nie benutzt) | – |

## `EventStream`

```text
final class EventStream<E>
```

Typisierter Frame-Event-Strom mit Auto-Clear-Phase (`#3447`), z. B. für `CollisionEvent` oder `DialogTrigger`. Events liegen in Ring-Chunks fester Größe; jeder Chunk enthält nur Events eines Ticks. Ein im Tick `t` gesendetes Event ist in den Ticks `t` und `t + 1` lesbar und wird beim Übergang nach `t + 2` (`update()`, Auto-Clear) garantiert verworfen: die Slots werden genullt und der Chunk wiederverwendet. Jeder `Reader` besitzt einen eigenen Sequenz-Cursor und liest jedes Event höchstens einmal. Liest ein System in jedem Tick, sieht es jedes Event genau einmal — unabhängig davon, ob es vor oder nach dem Sender läuft. Verworfene, ungelesene Events zählt `Reader#missed()`. Nebenläufigkeit: ein Schreiber, beliebig viele parallele Leser — aber nicht gleichzeitig mit `send(Object)` oder `update()`. Im Scheduler deklarieren Sender und Auto-Clear den Schlüssel `accessKey(Class)` als Write, Leser als Read; der Scheduler serialisiert dann die Konflikte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIFETIME_TICKS` | `int` | `2` | Anzahl Ticks, die ein Event lesbar bleibt. |
| `DEFAULT_CHUNK_EVENTS` | `int` | `64` | Standard-Kapazität eines Ring-Chunks. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EventStream(Class<E> type)` | Erzeugt einen Strom mit `DEFAULT_CHUNK_EVENTS` Events je Chunk. | `type`: Event-Typ | – |
| `EventStream(Class<E> type, int chunkEvents)` | Erzeugt einen Strom. | `type`: Event-Typ<br>`chunkEvents`: Events je Ring-Chunk (`>= 1`) | `IllegalArgumentException`: wenn `chunkEvents < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String accessKey(Class<?> type)` | Liefert den Scheduler-Schlüssel eines Event-Typs (`event:<Klassenname>`). | `type`: Event-Typ | Schlüssel für `SystemScheduler`/`PhasePipeline`-Reads/Writes | – |
| `Class<E> type()` | Liefert den Event-Typ. | – | Typ | – |
| `long tick()` | Liefert den aktuellen Tick des Stroms. | – | Tick (startet bei 0, +1 je `update()`) | – |
| `long send(E event)` | Sendet ein Event im aktuellen Tick. | `event`: Event | Sequenznummer des Events | – |
| `int update()` | Auto-Clear-Phase: schaltet den Tick weiter und verwirft alle Events, die vor `LIFETIME_TICKS` Ticks gesendet wurden (Slots genullt, Chunk zurück in den Pool). | – | Anzahl verworfener Events | – |
| `int liveCount()` | Liefert die Anzahl aktuell lesbarer Events. | – | Anzahl | – |
| `int retainedSlots()` | Zählt alle noch belegten Event-Slots aller Chunks (Ring und Pool); nach dem Verfall `== liveCount()`. | – | belegte Slots | – |
| `long expiredCount()` | Liefert die Anzahl bisher verworfener Events. | – | Anzahl | – |
| `long nextSequence()` | Liefert die Sequenznummer des nächsten Events. | – | Sequenznummer | – |
| `EventStream.Reader<E> reader()` | Erzeugt einen Leser, der ab dem ältesten noch lesbaren Event liest. | – | Leser mit eigenem Cursor | – |
| `EcsSystem autoClearSystem()` | Erzeugt das Auto-Clear-System dieses Stroms (für `SystemPhase#CLEANUP`). | – | System, das `update()` aufruft | – |

## `EventStream.Reader`

```text
static final class EventStream.Reader<E>
```

Leser mit eigenem Sequenz-Cursor; liest jedes Event höchstens einmal.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int read(Consumer<? super E> action)` | Liefert alle seit dem letzten Aufruf gesendeten, noch lesbaren Events in Sendereihenfolge. Allokationsfrei. | `action`: Event-Verarbeitung | Anzahl gelesener Events | – |
| `long missed()` | Liefert die Anzahl ungelesen verworfener Events. | – | Anzahl | – |
| `long cursor()` | Liefert den Cursor (Sequenznummer des nächsten ungelesenen Events). | – | Cursor | – |

## `HotReloadableSystemLoader`

```text
final class HotReloadableSystemLoader implements AutoCloseable
```

Isolierter, hot-reloadfähiger `URLClassLoader`-Verwalter für kompilierte `.vjava`-ECS-Systeme (`#3454`). Jede Generation kompilierter Systeme wird über einen eigenen, child-first-isolierten `URLClassLoader` geladen und über `PhasePipeline#replace(SystemPhase, EcsSystem)` im laufenden Frame oder an einer Phasen-Barriere in die laufende Pipeline eingehängt, ohne die `EcsWorld` oder deren Entity-Daten zu berühren. Der vorherige `URLClassLoader` wird sofort geschlossen (`URLClassLoader#close()`) und alle starken Referenzen auf die alte Generation werden gelöst, sodass die alten Klassen und der ClassLoader vollständig vom Garbage Collector freigegeben werden können (keine Memory-Leaks).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotReloadableSystemLoader()` | Erzeugt einen Loader mit dem Klassenlader der ECS-Engine als Eltern-ClassLoader. | – | – |
| `HotReloadableSystemLoader(ClassLoader parentLoader)` | Erzeugt einen Loader mit explizitem Eltern-ClassLoader. | `parentLoader`: Eltern-ClassLoader (muss `de.swfdtf.ecs` auflösen können) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HotReloadableSystemLoader attach(PhasePipeline pipeline, SystemPhase defaultPhase)` | Bindet den Loader an eine `PhasePipeline`, in der geladene Systeme automatisch registriert bzw. beim Hot-Reload in-place ausgetauscht werden. | `pipeline`: Ziel-Pipeline<br>`defaultPhase`: Standardphase für Systeme ohne explizite Zuordnung | dieser Loader | – |
| `HotReloadableSystemLoader assignPhase(String systemName, SystemPhase phase)` | Ordnet einem Systemnamen eine explizite `SystemPhase` in der gebundenen Pipeline zu. | `systemName`: Systemname<br>`phase`: Zielphase | dieser Loader | – |
| `static Path stageClasses(VJavaSystemCompiler.CompiledSystems compiled, Path targetDir)` | Schreibt den Bytecode eines `VJavaSystemCompiler.CompiledSystems` als `.class`-Dateien in ein Zielverzeichnis (für Hintergrund-Vorbereitung vor dem Frame-Swap). | `compiled`: Kompilat<br>`targetDir`: Zielverzeichnis | das Zielverzeichnis | `IOException`: bei Schreibfehlern |
| `List<DeclarativeEcsSystem> reload(VJavaSystemCompiler.CompiledSystems compiled)` | Lädt oder tauscht Systeme aus einem `VJavaSystemCompiler.CompiledSystems` über einen frischen, isolierten `URLClassLoader` aus. | `compiled`: kompiliertes `.vjava`-Systemmodul | aktive Systeminstanzen der neuen Generation | `IllegalStateException`: bei Lade- oder Schreibfehlern |
| `List<DeclarativeEcsSystem> reloadFromDirectory(Path classesRoot, String factoryClass)` | Lädt oder tauscht vorkompilierte Systeme direkt aus einem `.class`-Verzeichnis oder einer JAR-Datei über einen frischen `URLClassLoader` aus (schnellster Pfad für den Austausch im laufenden Frame). | `classesRoot`: Verzeichnis oder JAR mit den kompilierten `.class`-Dateien<br>`factoryClass`: Binärname der generierten Factory (`VJavaSystemCompiler.CompiledSystems#factoryClass()`) | aktive Systeminstanzen der neuen Generation | – |
| `List<DeclarativeEcsSystem> reloadFromUrl(URL classesUrl, String factoryClass)` | Lädt oder tauscht vorkompilierte Systeme direkt von einer `URL` über einen frischen `URLClassLoader` aus. | `classesUrl`: URL des Klassenverzeichnisses oder JARs<br>`factoryClass`: Binärname der Factory | aktive Systeminstanzen der neuen Generation | – |
| `int generation()` | Liefert die aktuelle Generation (startet bei 0 vor dem ersten Laden). | – | Generationszähler | – |
| `URLClassLoader currentClassLoader()` | Liefert den aktuell aktiven, isolierten `URLClassLoader` oder `null` vor dem ersten Laden bzw. nach `close()`. | – | aktiver `URLClassLoader` oder `null` | – |
| `List<DeclarativeEcsSystem> currentSystems()` | Liefert die aktuell geladenen Systeme in Deklarationsreihenfolge. | – | unveränderliche Systemliste | – |
| `DeclarativeEcsSystem system(String name)` | Liefert das aktive System mit dem Namen `name` oder `null`. | `name`: Systemname | System oder `null` | – |
| `long lastReloadNanos()` | Liefert die Dauer des letzten Reload-Austauschs in Nanosekunden. | – | Dauer in Nanosekunden | – |
| `void close()` | Schließt den aktiven `URLClassLoader`, entfernt geladene Systeme aus der gebundenen Pipeline und räumt eigene temporäre Klassenverzeichnisse auf (idempotent). | – | – | – |

## `InstancedBatchCollector`

```text
final class InstancedBatchCollector
```

Extrahiert Instanced-Draw-Calls direkt aus Shared-Component-gruppierten Chunks (`#3455`). Da Entities mit identischem `MeshMaterialKey` und `RenderLayer` automatisch in denselben Archetypes und Chunks liegen, entsteht pro eindeutiger `(RenderLayer, MeshMaterialKey)`-Gruppe genau ein instanziierter Draw-Call (`DrawCall`) — deterministisch nach `RenderLayer` und `MeshMaterialKey` sortiert, ohne einzelne Entities umzusortieren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<InstancedBatchCollector.DrawCall> collect(EcsWorld world, long requiredMask, SharedComponentType<MeshMaterialKey> meshMaterialType, SharedComponentType<RenderLayer> layerType)` | Sammelt alle Instanced-Draw-Calls für Entities mit `requiredMask` und `MeshMaterialKey`. | `world`: ECS-Welt<br>`requiredMask`: erforderliche Komponenten-Maske (z. B. Transform)<br>`meshMaterialType`: registrierte Shared-Component `MeshMaterialKey`<br>`layerType`: optionale Shared-Component `RenderLayer` (darf `null` sein) | deterministisch sortierte Liste von Draw-Calls (genau einer je `(RenderLayer, MeshMaterialKey)`) | – |
| `static int collect(EcsWorld world, long requiredMask, SharedComponentType<MeshMaterialKey> meshMaterialType, SharedComponentType<RenderLayer> layerType, InstancedBatchCollector.DrawCallSink sink)` | Sammelt alle Instanced-Draw-Calls und übergibt sie in deterministischer Reihenfolge an `sink`. | `world`: ECS-Welt<br>`requiredMask`: erforderliche Komponenten-Maske<br>`meshMaterialType`: registrierte Shared-Component `MeshMaterialKey`<br>`layerType`: optionale Shared-Component `RenderLayer` (darf `null` sein)<br>`sink`: Empfänger der Draw-Calls | Anzahl erzeugter Draw-Calls | – |

## `InstancedBatchCollector.DrawCall`

```text
static final record InstancedBatchCollector.DrawCall
```

Ein einzelner Instanced-Draw-Call für alle Entities mit demselben `MeshMaterialKey` (und optional `RenderLayer`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `meshMaterial` | `MeshMaterialKey` | Mesh-/Material-Schlüssel |
| `renderLayer` | `RenderLayer` | optionale Render-Ebene (kann `null` sein) |
| `sharedHash` | `int` | Shared-Component-Hash der Gruppe |
| `instanceCount` | `int` | Gesamtanzahl Instanzen über alle Chunks dieses Draw-Calls |
| `chunks` | `List<ArchetypeChunk>` | alle zugehörigen Chunks (unveränderlich) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrawCall(MeshMaterialKey meshMaterial, RenderLayer renderLayer, int sharedHash, int instanceCount, List<ArchetypeChunk> chunks)` | Erzeugt eine unveränderliche Draw-Call-Beschreibung. | `meshMaterial`: Mesh-/Material-Schlüssel<br>`renderLayer`: Render-Ebene (darf `null` sein)<br>`sharedHash`: Shared-Component-Hash<br>`instanceCount`: Instanzanzahl<br>`chunks`: Chunks | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int chunkCount()` | Liefert die Anzahl der Chunks dieses Draw-Calls. | – | Chunk-Anzahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MeshMaterialKey meshMaterial()` | – | – | – | – |
| `RenderLayer renderLayer()` | – | – | – | – |
| `int sharedHash()` | – | – | – | – |
| `int instanceCount()` | – | – | – | – |
| `List<ArchetypeChunk> chunks()` | – | – | – | – |

## `InstancedBatchCollector.DrawCallSink`

```text
static interface InstancedBatchCollector.DrawCallSink
```

Empfänger der erzeugten Instanced-Draw-Calls.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void emit(InstancedBatchCollector.DrawCall drawCall)` | Nimmt einen gebatchten Instanced-Draw-Call entgegen. | `drawCall`: Draw-Call-Beschreibung inkl. Instanzzahl und Chunks | – | – |

## `IsolatedWorld`

```text
final class IsolatedWorld implements AutoCloseable
```

Isolierte ECS-Welt mit eigenem Scheduler und eigenem ID-Raum (`#3451`), z. B. Hauptszene, Minigame, UI-Preview oder Background-Simulation. Jede Instanz besitzt eine eigene `EcsWorld` (Entity-Registry, Chunk-Pool, Ressourcen) mit eigener ID-Raum-Nummer und eine eigene `PhasePipeline`. Es gibt keinen statischen, geteilten Zustand: Welten verschiedener Instanzen teilen weder Objekte noch Locks. Handles einer Welt tragen deren ID-Raum im Flag-Byte und gelten in jeder anderen Welt als nicht lebendig (`EcsWorld#isAlive(long)`). `tickParallel(double, int, IsolatedWorld...)` tickt mehrere Welten gleichzeitig auf je einem eigenen Plattform-Thread; zwischen den Welten gibt es während der Ticks keinerlei Synchronisation (erst der abschließende `Thread#join()` im aufrufenden Thread).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IsolatedWorld(String name, int idSpace, int maxEntities)` | Erzeugt eine isolierte Welt. | `name`: Name (z. B. `"main"`, `"minigame"`)<br>`idSpace`: ID-Raum-Nummer (`1..``EcsWorld#MAX_ID_SPACE`; je Welt eindeutig)<br>`maxEntities`: maximale Anzahl Entity-Slots | `IllegalArgumentException`: bei ungültigem ID-Raum oder Kapazität |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen. | – | Name | – |
| `int idSpace()` | Liefert die ID-Raum-Nummer. | – | ID-Raum | – |
| `EcsWorld world()` | Liefert die eigene ECS-Welt. | – | Welt | – |
| `PhasePipeline pipeline()` | Liefert den eigenen Scheduler (Phasen-Pipeline). | – | Pipeline | – |
| `boolean owns(long handle)` | Prüft, ob ein Handle aus dem ID-Raum dieser Welt stammt. | `handle`: Handle | `true`, wenn das Flag-Byte dem ID-Raum entspricht | – |
| `long ticks()` | Liefert die Anzahl ausgeführter Ticks. | – | Ticks | – |
| `void tick(double deltaSeconds)` | Führt einen Tick sequentiell auf dem aufrufenden Thread aus (alle Phasen der eigenen Pipeline). | `deltaSeconds`: Zeitschritt | – | – |
| `static void tickParallel(double deltaSeconds, int tickCount, IsolatedWorld... worlds)` | Tickt mehrere isolierte Welten parallel: jede Welt läuft `tickCount` Ticks auf einem eigenen Thread, ohne Synchronisation mit den anderen Welten. | `deltaSeconds`: Zeitschritt je Tick<br>`tickCount`: Anzahl Ticks je Welt<br>`worlds`: Welten (paarweise verschieden, eindeutige ID-Räume) | – | `IllegalArgumentException`: bei doppelter Welt oder doppeltem ID-Raum<br>`IllegalStateException`: wenn ein Tick fehlschlägt oder der Aufrufer unterbrochen wird |
| `void close()` | Schließt die eigene ECS-Welt. | – | – | – |

## `MeshMaterialKey`

```text
final record MeshMaterialKey implements Comparable<MeshMaterialKey>
```

Unveränderliche Shared-Component für Mesh-/Material-Instancing-Gruppierung (`#3455`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `meshId` | `int` | Mesh-Kennung |
| `materialId` | `int` | Material-Kennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshMaterialKey(int meshId, int materialId)` | – | `meshId`<br>`materialId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(MeshMaterialKey other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int meshId()` | – | – | – | – |
| `int materialId()` | – | – | – | – |

## `ObserverEvent`

```text
final enum ObserverEvent
```

Ereignisarten für reaktive Komponenten-Observer (`#3456`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ON_ADD` | Wird ausgelöst, nachdem eine Komponente neu hinzugefügt oder gespawnt wurde. |
| `ON_REMOVE` | Wird deterministisch ausgelöst, bevor eine Komponente entfernt oder eine Entity despawnt wird. |
| `ON_SET` | Wird ausgelöst, nachdem ein Komponentenwert beschrieben wurde. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ObserverEvent[] values()` | – | – | – | – |
| `static ObserverEvent valueOf(String name)` | – | `name` | – | – |

## `ObserverHandle`

```text
final class ObserverHandle implements AutoCloseable
```

Abmelde-Handle für einen registrierten `ComponentObserver` (`#3456`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isActive()` | Prüft, ob der Observer noch registriert ist. | – | `true`, wenn aktiv | – |
| `void unregister()` | Meldet den Observer ab (idempotent). | – | – | – |
| `void close()` | Entspricht `unregister()`. | – | – | – |

## `PhasePipeline`

```text
final class PhasePipeline
```

Deterministische System-Phasen-Pipeline (`#3437`). Systeme werden einer festen `SystemPhase` zugeordnet. `run(EcsWorld, double, Executor)` führt die Stufen strikt in Enum-Reihenfolge aus; innerhalb einer Stufe plant ein `SystemScheduler` Parallel-Batches. Nach jeder Stufe folgt eine explizite Sync-Barriere: Der Scheduler-Lauf kehrt erst nach dem Join aller Systeme zurück, danach werden die `CommandBuffer` der Stufe deterministisch (System-Registrierungsreihenfolge) in die Welt geflusht. Strukturelle Änderungen einer Stufe sind damit erst in der nächsten Stufe sichtbar. Jedes System einer Stufe besitzt einen eigenen Puffer (Single-Writer) und erreicht ihn während seines `update` über `commands()`. Über `replace(SystemPhase, EcsSystem)` lassen sich Systeme zur Laufzeit (auch zwischen Phasen im laufenden Frame, `#3454`) ohne Verlust der Registrierungsreihenfolge austauschen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhasePipeline()` | Erzeugt eine leere Pipeline. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PhasePipeline add(SystemPhase phase, EcsSystem system)` | Registriert ein System mit Zugriffen aus seinen Annotationen (`Read`, `Write` …) bzw. statischen Metadaten bei `DeclarativeEcsSystem`. | `phase`: Stufe<br>`system`: System | diese Pipeline | `IllegalArgumentException`: bei doppeltem Systemnamen in derselben Stufe |
| `PhasePipeline add(SystemPhase phase, EcsSystem system, Set<String> reads, Set<String> writes)` | Registriert ein System mit programmatisch deklarierten Zugriffen. | `phase`: Stufe<br>`system`: System<br>`reads`: gelesene Komponenten<br>`writes`: geschriebene Komponenten | diese Pipeline | `IllegalArgumentException`: bei doppeltem Systemnamen in derselben Stufe |
| `PhasePipeline replace(SystemPhase phase, EcsSystem system)` | Ersetzt ein bestehendes System desselben Namens in-place (Hot-Reload, `#3454`). Bleiben Zugriffe und Ordnungskanten unverändert, wird die Instanz in O(1) ohne Schedule-Neuaufbau getauscht; alle Referenzen auf die vorherige Systeminstanz werden sofort gelöst. | `phase`: Stufe<br>`system`: neues System mit demselben Namen | diese Pipeline | `IllegalArgumentException`: wenn kein System dieses Namens in der Stufe registriert ist |
| `PhasePipeline replace(SystemPhase phase, EcsSystem system, Set<String> reads, Set<String> writes)` | Ersetzt ein bestehendes System desselben Namens mit explizit deklarierten Zugriffen (`#3454`). | `phase`: Stufe<br>`system`: neues System<br>`reads`: gelesene Komponenten<br>`writes`: geschriebene Komponenten | diese Pipeline | `IllegalArgumentException`: wenn kein System dieses Namens in der Stufe registriert ist |
| `boolean remove(SystemPhase phase, String systemName)` | Entfernt ein System aus einer Stufe und gibt alle Referenzen darauf frei. | `phase`: Stufe<br>`systemName`: Systemname | `true`, wenn das System vorhanden war | – |
| `PhasePipeline runAfter(SystemPhase phase, String system, String predecessor)` | Erzwingt innerhalb einer Stufe, dass `system` nach `predecessor` läuft. | `phase`: Stufe<br>`system`: später laufendes System<br>`predecessor`: früher laufendes System | diese Pipeline | – |
| `PhasePipeline onBarrier(PhasePipeline.BarrierListener barrierListener)` | Setzt den Barrieren-Beobachter. | `barrierListener`: Beobachter oder `null` | diese Pipeline | – |
| `CommandBuffer commands()` | Liefert den Kommandopuffer des gerade auf diesem Thread laufenden Systems. | – | Puffer | `IllegalStateException`: außerhalb eines von der Pipeline ausgeführten `update` |
| `List<String> systems(SystemPhase phase)` | Liefert die Systemnamen einer Stufe in Registrierungsreihenfolge. | `phase`: Stufe | Systemnamen | – |
| `void runSequential(EcsWorld world, double deltaSeconds)` | Führt alle Stufen sequentiell auf dem aufrufenden Thread aus. | `world`: Welt<br>`deltaSeconds`: Zeitschritt | – | – |
| `void run(EcsWorld world, double deltaSeconds, Executor executor)` | Führt alle Stufen strikt in `SystemPhase`-Reihenfolge aus; nach jeder Stufe Join + Flush. | `world`: Welt<br>`deltaSeconds`: Zeitschritt<br>`executor`: Executor für Parallel-Batches oder `null` für sequentielle Ausführung | – | `CompletionException`: wenn ein System fehlschlägt |

## `PhasePipeline.BarrierListener`

```text
static interface PhasePipeline.BarrierListener
```

Beobachter der Sync-Barrieren (z. B. für Profiling, Hot-Reload oder Tests).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onBarrier(SystemPhase phase, int flushedCommands, long[] spawned)` | Wird nach Join und CommandBuffer-Flush einer Stufe aufgerufen. | `phase`: abgeschlossene Stufe<br>`flushedCommands`: Anzahl geflushter Kommandos<br>`spawned`: echte Handles der in dieser Stufe aufgezeichneten Spawns | – | – |

## `Prefab`

```text
final class Prefab
```

Prefab-Template eines Entity-Subgraphen mit byteweisem Archetype-Klonen (`#3442`). `capture(EcsWorld, long[], ComponentType...)` kopiert die Komponentenzeilen der Template-Entities einmalig in einen zusammenhängenden Direct-Buffer (Off-Heap-Spalten) bzw. `float[]` (Heap-Float-Spalten) und merkt sich für jedes Handle-Feld (z. B. `Parent`), auf welche Template-Entity es zeigt. `instantiate` reserviert je Template-Entity eine Zeile im vorab aufgelösten Archetype, kopiert die Komponentenbytes per Bulk-`ByteBuffer.put` (Java-21-Ersatz für das dort noch als Preview geführte `MemorySegment.copy`) und schreibt interne Handles auf die neuen Entities um (Entity-ID-Remapping). Handles auf Entities außerhalb des Prefabs bleiben unverändert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Prefab capture(EcsWorld world, long[] entities, ComponentType... handleFields)` | Erfasst einen Entity-Subgraphen als Prefab. | `world`: Quellwelt<br>`entities`: Template-Entities (Reihenfolge = Reihenfolge der Instanz-Handles)<br>`handleFields`: Off-Heap-Komponenten mit genau einem 8-Byte-Entity-Handle (z. B. `Parent`) | Prefab | `IllegalArgumentException`: bei toten Entities oder ungeeigneten Handle-Feldern |
| `int entityCount()` | Liefert die Anzahl Entities je Instanz. | – | Entity-Anzahl | – |
| `long[] instantiate(EcsWorld world)` | Instanziiert das Prefab einmal. | `world`: Zielwelt (muss alle Komponententypen mit denselben IDs kennen, typischerweise die Quellwelt) | neue Handles in Template-Reihenfolge | – |
| `void instantiate(EcsWorld world, long[] out, int offset)` | Instanziiert das Prefab einmal und schreibt die neuen Handles nach `out[offset ...]`. | `world`: Zielwelt<br>`out`: Ziel für die neuen Handles<br>`offset`: Startposition in `out` | – | – |

## `QueryDescriptor`

```text
final record QueryDescriptor
```

Typisierter, beim Start kompilierter Query-Deskriptor mit den Filtern `All`, `Any`, `None` und `Changed` als vorberechnete 64-Bit-Masken (`#3430`, `#3431`). `Changed<T>` impliziert `All<T>`: ein Changed-Typ wird automatisch in `all()` aufgenommen. `changedTypes()` hält die Changed-Typen als Array, damit die Frame-Iteration keine Maske zerlegen muss.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `all` | `long` | Bits, die ein Archetype vollständig enthalten muss |
| `any` | `long` | Bits, von denen ein Archetype mindestens eines enthalten muss (`0` = keine Bedingung) |
| `none` | `long` | Bits, die ein Archetype nicht enthalten darf |
| `changedTypes` | `ComponentType[]` | Typen mit `Changed<T>`-Filter |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueryDescriptor(long all, long any, long none, ComponentType[] changedTypes)` | Validiert den Deskriptor und übernimmt die Changed-Typen in `all`. | `all`: All-Maske<br>`any`: Any-Maske<br>`none`: None-Maske<br>`changedTypes`: Changed-Typen | `IllegalArgumentException`: wenn `none` mit `all` überlappt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ComponentType[] changedTypes()` | Liefert die Changed-Typen (Kopie). | – | Changed-Typen | – |
| `boolean matches(long mask)` | Prüft, ob ein Archetype mit Maske `mask` den Filtern genügt. | `mask`: Archetype-Maske | `true`, wenn passend | – |
| `static QueryDescriptor.Builder builder()` | Startet einen neuen Builder. | – | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long all()` | – | – | – | – |
| `long any()` | – | – | – | – |
| `long none()` | – | – | – | – |

## `QueryDescriptor.Builder`

```text
static final class QueryDescriptor.Builder
```

Builder für `QueryDescriptor`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QueryDescriptor.Builder all(ComponentType... types)` | Fügt `All`-Typen hinzu. | `types`: Typen | dieser Builder | – |
| `QueryDescriptor.Builder any(ComponentType... types)` | Fügt `Any`-Typen hinzu. | `types`: Typen | dieser Builder | – |
| `QueryDescriptor.Builder none(ComponentType... types)` | Fügt `None`-Typen hinzu. | `types`: Typen | dieser Builder | – |
| `QueryDescriptor.Builder changed(ComponentType... types)` | Fügt `Changed<T>`-Typen hinzu (implizit auch `All`). | `types`: Typen | dieser Builder | – |
| `QueryDescriptor build()` | Erzeugt den Deskriptor. | – | Deskriptor | `IllegalArgumentException`: wenn `none` mit `all` überlappt |

## `Read`

```text
@interface Read
```

Deklariert die Komponenten, auf die ein `EcsSystem` lesend zugreift (`#3424`). Der `SystemScheduler` leitet daraus Konflikte, Reihenfolge und Parallel-Batches ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String[] value()` | Liefert die Komponentennamen (siehe `ComponentType#name()`). | – | Komponentennamen | – |

## `ReadResource`

```text
@interface ReadResource
```

Deklariert die Singleton-Ressourcen (`ResourceRegistry`), auf die ein `EcsSystem` lesend (geteilt, parallel mit anderen Lesern) zugreift (`#3436`). Der `SystemScheduler` nimmt sie als Schlüssel `SystemScheduler#resourceKey(Class)` in seine Konfliktmatrix auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<?>[] value()` | Liefert die Ressourcentypen. | – | Ressourcentypen | – |

## `RelationType`

```text
final record RelationType
```

Typ einer First-Class-Relation (`#3450`), z. B. `ChildOf`, `EquippedIn` oder `Targets`. Ein Paar `(RelationType, TargetEntity)` wird kompakt in 64 Bit kodiert (`pair(long)`): die Relation-ID belegt das Flag-Byte (Bits 56..63) des Ziel-Handles, Index und Generation des Ziels bleiben erhalten. Paare sind Bestandteil des Archetype-Schlüssels; eine Entity mit `(ChildOf, a)` liegt daher in einem anderen Archetype als eine mit `(ChildOf, b)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Relation-ID (`1..``MAX_RELATION_TYPES`) |
| `name` | `String` | Name |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RELATION_TYPES` | `int` | `255` | Höchste Relation-ID (Flag-Byte des Ziel-Handles; `0` ist reserviert). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelationType(int id, String name)` | Validiert ID und Namen. | `id`: Relation-ID<br>`name`: Name | `IllegalArgumentException`: bei ID außerhalb `1..MAX_RELATION_TYPES` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long pair(long target)` | Kodiert das Paar `(this, target)`. | `target`: Ziel-Entity | 64-Bit-Paar-ID | – |
| `static int relationId(long pair)` | Liefert die Relation-ID eines Paares. | `pair`: Paar-ID | Relation-ID | – |
| `static long target(long pair)` | Liefert Index und Generation des Ziels eines Paares (Flag-Byte genullt). | `pair`: Paar-ID | Ziel ohne Flags | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `RenderLayer`

```text
final record RenderLayer implements Comparable<RenderLayer>
```

Unveränderliche Shared-Component für Render-Ebenen und Sortierreihenfolge (`#3455`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layer` | `int` | logische Render-Ebene (z. B. 0 = Hintergrund, 1 = Welt, 2 = Vordergrund) |
| `sortOrder` | `int` | sekundäre Sortierordnung innerhalb der Ebene |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderLayer(int layer, int sortOrder)` | – | `layer`<br>`sortOrder` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(RenderLayer other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int layer()` | – | – | – | – |
| `int sortOrder()` | – | – | – | – |

## `ResourceRegistry`

```text
final class ResourceRegistry
```

Typsichere Singleton-Ressourcen einer `EcsWorld` (z. B. `Time`, `InputState`, `PhysicsWorld`) mit Read/Write-Lock-Guards (`#3436`). Jede Ressource ist genau einmal je Typ registriert und durch ein eigenes `ReentrantReadWriteLock` geschützt: `read(Class)` liefert einen geteilten Guard (beliebig viele Leser parallel), `write(Class)` einen exklusiven. Systeme deklarieren ihre Zugriffe per `ReadResource` / `WriteResource`; der `SystemScheduler` legt Leser in denselben Parallel-Batch und serialisiert Schreiber. Die Locks sichern dieselbe Regel zur Laufzeit auch außerhalb des Schedulers ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourceRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> void insert(Class<T> type, T value)` | Registriert oder ersetzt eine Ressource (exklusiv bezüglich laufender Guards). | `type`: Ressourcentyp<br>`value`: Wert | – | – |
| `boolean contains(Class<?> type)` | Prüft, ob eine Ressource registriert ist. | `type`: Ressourcentyp | `true`, wenn vorhanden | – |
| `<T> ResourceRegistry.Guard<T> read(Class<T> type)` | Öffnet einen geteilten Lese-Guard. | `type`: Ressourcentyp | Guard (mit try-with-resources schließen) | `IllegalArgumentException`: wenn die Ressource fehlt |
| `<T> ResourceRegistry.Guard<T> write(Class<T> type)` | Öffnet einen exklusiven Schreib-Guard. | `type`: Ressourcentyp | Guard (mit try-with-resources schließen) | `IllegalArgumentException`: wenn die Ressource fehlt |

## `ResourceRegistry.Guard`

```text
static final class ResourceRegistry.Guard<T> implements AutoCloseable
```

Zugriffs-Guard auf eine Ressource; hält bis `close()` das Lese- bzw. Schreib-Lock.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `T get()` | Liefert die Ressource. | – | Wert | `IllegalStateException`: wenn der Guard geschlossen ist |
| `void set(T value)` | Ersetzt die Ressource (nur Schreib-Guard). | `value`: neuer Wert | – | `IllegalStateException`: wenn der Guard geschlossen oder nur lesend ist |
| `boolean isExclusive()` | Prüft, ob der Guard exklusiv ist. | – | `true` für Schreib-Guards | – |
| `void close()` | Gibt das Lock frei (idempotent). | – | – | – |

## `SchedulerCycleException`

```text
final class SchedulerCycleException extends IllegalStateException
```

Wird vom `SystemScheduler` geworfen, wenn explizite Ordnungsabhängigkeiten einen Zyklus bilden (`#3424`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchedulerCycleException(List<String> cycle)` | Erzeugt die Ausnahme. | `cycle`: Systemnamen entlang des Zyklus (erstes Element wiederholt sich am Ende) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> cycle()` | Liefert die Systemnamen entlang des Zyklus. | – | unveränderliche Liste | – |

## `SharedComponentType`

```text
final record SharedComponentType<T>
```

Typ-Deskriptor einer unveränderlichen Shared-Component (`#3455`), die als Chunk-/Archetype-Metadaten statt pro Entity-Zeile gespeichert wird (z. B. `MeshMaterialKey`, `RenderLayer`). Entities mit demselben Wert (gleicher `hashCode` und `equals`) landen im selben `Archetype` und damit in denselben `ArchetypeChunk`s, was automatisches Instancing-Batching ohne per-Entity-Sortierung ermöglicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | eindeutige Typ-ID innerhalb einer `EcsWorld` |
| `name` | `String` | eindeutiger Name |
| `valueType` | `Class<T>` | Laufzeitklasse des Werttyps |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SharedComponentType(int id, String name, Class<T> valueType)` | Validiert die Shared-Component-Beschreibung. | `id`: Typ-ID (&ge; 0)<br>`name`: nicht-leerer Name<br>`valueType`: Wertklasse | `IllegalArgumentException`: bei ungültiger ID oder leerem Namen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `T cast(Object value)` | Prüft und wandelt einen Wert in den Zieltyp `T`. | `value`: Wert (darf nicht `null` sein) | typisierter Wert | `IllegalArgumentException`: wenn der Wert nicht vom Typ `valueType()` ist |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `Class<T> valueType()` | – | – | – | – |

## `SparseTagStorage`

```text
final class SparseTagStorage
```

Sparse-Set-Speicher für flüchtige Tag-Komponenten mit hoher Änderungsrate (`#3428`). Ein dichtes `long[]` hält die getaggten Handles, ein dünnes `int[]` (indiziert über `EntityHandle#index(long)`) deren Position im dichten Array. Insert, Delete (Swap-Remove) und Lookup sind O(1), allokationsfrei und berühren weder Archetype noch Chunk — es entstehen keine Archetype-Migrationen und keine Chunk-Umkopiervorgänge. Veraltete Einträge im dünnen Array werden nie gelöscht, sondern über den Vergleich mit dem dichten Array (inkl. Generation) verworfen. Nicht thread-sicher; wie strukturelle Weltmutationen auf dem Haupt-Thread bzw. im Sync-Point verwenden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SparseTagStorage(String name, int capacity)` | Erzeugt einen leeren Tag-Speicher. | `name`: Tag-Name<br>`capacity`: maximale Entity-Index-Anzahl | `IllegalArgumentException`: wenn `capacity < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Tag-Namen. | – | Name | – |
| `boolean has(long handle)` | Prüft in O(1), ob ein Handle getaggt ist (Generation muss übereinstimmen). | `handle`: Entity-Handle | `true`, wenn getaggt | – |
| `boolean add(long handle)` | Taggt ein Handle in O(1). | `handle`: Entity-Handle (lebendig) | `true`, wenn neu getaggt | – |
| `boolean remove(long handle)` | Entfernt das Tag eines Handles in O(1) per Swap-Remove. | `handle`: Entity-Handle | `true`, wenn das Handle getaggt war | – |
| `boolean toggle(long handle)` | Schaltet das Tag eines Handles um. | `handle`: Entity-Handle (lebendig) | neuer Zustand (`true` = getaggt) | – |
| `int size()` | Liefert die Anzahl getaggter Handles. | – | Anzahl | – |
| `long entity(int denseIndex)` | Liefert das getaggte Handle an einer dichten Position (Iteration in `[0, size())`). | `denseIndex`: dichte Position | Handle | `IndexOutOfBoundsException`: bei ungültiger Position |
| `void clear()` | Entfernt alle Tags in O(1). | – | – | – |

## `StructArray`

```text
@interface StructArray
```

Legt die feste Länge einer primitiven Array-Komponente eines Records für `ValueStructLayout` fest (`#3432`), z. B. `@StructArray(4) float[] color` als eingebetteter Vektor.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int value()` | Liefert die feste Elementanzahl. | – | Länge (`>= 1`) | – |

## `SystemPhase`

```text
final enum SystemPhase
```

Feste Ausführungsstufen der deterministischen System-Pipeline (`#3437`) in Ausführungsreihenfolge. Zwischen zwei Stufen liegt jeweils eine Sync-Barriere: Alle Systeme der Stufe sind beendet und alle in der Stufe aufgezeichneten `CommandBuffer`-Kommandos wurden in die Welt geflusht, bevor die nächste Stufe beginnt (`PhasePipeline`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Eingaben einsammeln und in Komponenten/Ressourcen übertragen. |
| `FIXED_UPDATE` | Simulation mit festem Zeitschritt (Physik, Netcode). |
| `LOGIC` | Spiellogik. |
| `POST_LOGIC` | Nachgelagerte Logik (Transform-Propagation, Constraints). |
| `RENDER_EXTRACT` | Extraktion der Render-Daten (Snapshots für den Render-Thread). |
| `CLEANUP` | Aufräumen (Despawns, Event-Puffer leeren). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SystemPhase[] values()` | – | – | – | – |
| `static SystemPhase valueOf(String name)` | – | `name` | – | – |

## `SystemScheduler`

```text
final class SystemScheduler
```

DAG-System-Scheduler mit Read/Write-Konfliktanalyse (`#3424`). Ablauf von `build()`: • Explizite Ordnungen (`runAfter(String, String)`) bilden einen Graphen; Zyklen führen zu `SchedulerCycleException`. • Topologische Sortierung (Kahn) mit Registrierungsreihenfolge als stabilem Tie-Break. • Jedes Systempaar mit Write/Write- oder Read/Write-Überschneidung erhält eine Kante in Richtung dieser Ordnung — dadurch können Konfliktkanten nie einen Zyklus erzeugen. • Batch-Bildung per längstem Pfad: Systeme eines Batches haben paarweise keine Kante und dürfen parallel laufen. Singleton-Ressourcen (`#3436`): `ReadResource`/`WriteResource` gehen als Schlüssel `resourceKey(Class)` in dieselbe Konfliktmatrix ein — mehrere Leser derselben Ressource landen im selben Parallel-Batch, ein Schreiber wird gegenüber allen Lesern und Schreibern serialisiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RESOURCE_PREFIX` | `String` | `"resource:"` | Präfix der Ressourcen-Schlüssel in der Konfliktmatrix (`#3436`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SystemScheduler()` | Erzeugt einen leeren Scheduler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String resourceKey(Class<?> resourceType)` | Liefert den Konfliktmatrix-Schlüssel einer Singleton-Ressource (`#3436`). | `resourceType`: Ressourcentyp | `RESOURCE_PREFIX` + voll qualifizierter Klassenname | – |
| `SystemScheduler add(EcsSystem system)` | Registriert ein System mit Zugriffen aus seinen `Read`/`Write`- und `ReadResource`/`WriteResource`-Annotationen. | `system`: System | dieser Scheduler | `IllegalArgumentException`: bei doppeltem Systemnamen |
| `SystemScheduler add(DeclarativeEcsSystem system)` | Registriert ein deklaratives System (`#3445`) ausschließlich über seine statisch eincompilierten Metadaten (ohne Annotationen/Reflection): Reads/Writes gehen in die Konfliktmatrix, `runsAfter`/ `runsBefore` werden zu expliziten Ordnungskanten. | `system`: deklaratives System | dieser Scheduler | `IllegalArgumentException`: bei doppeltem Systemnamen |
| `SystemScheduler add(EcsSystem system, Set<String> reads, Set<String> writes)` | Registriert ein System mit programmatisch deklarierten Zugriffen. | `system`: System<br>`reads`: gelesene Komponentennamen<br>`writes`: geschriebene Komponentennamen | dieser Scheduler | `IllegalArgumentException`: bei doppeltem Systemnamen |
| `SystemScheduler runAfter(String system, String predecessor)` | Erzwingt, dass `system` nach `predecessor` läuft. | `system`: später laufendes System<br>`predecessor`: früher laufendes System | dieser Scheduler | – |
| `SystemScheduler.Schedule build()` | Analysiert Konflikte, sortiert topologisch und bildet Parallel-Batches. | – | Ausführungsplan | `SchedulerCycleException`: wenn explizite Abhängigkeiten zyklisch sind<br>`IllegalArgumentException`: wenn `runAfter` unbekannte Systeme referenziert |

## `SystemScheduler.Conflict`

```text
static final record SystemScheduler.Conflict
```

Erkannter Konflikt zwischen zwei Systemen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `first` | `String` | System, das laut Plan zuerst läuft |
| `second` | `String` | System, das danach läuft |
| `kind` | `SystemScheduler.ConflictKind` | Konfliktart |
| `component` | `String` | betroffene Komponente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conflict(String first, String second, SystemScheduler.ConflictKind kind, String component)` | – | `first`<br>`second`<br>`kind`<br>`component` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String first()` | – | – | – | – |
| `String second()` | – | – | – | – |
| `SystemScheduler.ConflictKind kind()` | – | – | – | – |
| `String component()` | – | – | – | – |

## `SystemScheduler.ConflictKind`

```text
static final enum SystemScheduler.ConflictKind
```

Art eines Komponenten-Zugriffskonflikts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WRITE_WRITE` | Beide Systeme schreiben dieselbe Komponente. |
| `READ_WRITE` | Ein System liest, das andere schreibt dieselbe Komponente. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SystemScheduler.ConflictKind[] values()` | – | – | – | – |
| `static SystemScheduler.ConflictKind valueOf(String name)` | – | `name` | – | – |

## `SystemScheduler.Schedule`

```text
static final record SystemScheduler.Schedule
```

Ergebnis von `build()`: Ausführungsreihenfolge, Parallel-Batches und Konflikte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `order` | `List<String>` | topologische Reihenfolge aller Systeme |
| `batches` | `List<List<String>>` | Systemnamen je Parallel-Batch (Batches laufen nacheinander) |
| `conflicts` | `List<SystemScheduler.Conflict>` | erkannte Konflikte |
| `systems` | `List<EcsSystem>` | Systeme in Plan-Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Schedule(List<String> order, List<List<String>> batches, List<SystemScheduler.Conflict> conflicts, List<EcsSystem> systems)` | Erzeugt einen unveränderlichen Plan. | `order`: Reihenfolge<br>`batches`: Batches<br>`conflicts`: Konflikte<br>`systems`: Systeme | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void runSequential(EcsWorld world, double deltaSeconds)` | Führt alle Systeme sequentiell in Plan-Reihenfolge aus. | `world`: Welt<br>`deltaSeconds`: Zeitschritt | – | – |
| `void run(EcsWorld world, double deltaSeconds, Executor executor)` | Führt die Batches nacheinander aus, Systeme innerhalb eines Batches parallel auf `executor`. | `world`: Welt<br>`deltaSeconds`: Zeitschritt<br>`executor`: Executor (z. B. `de.swfdtf.core.JobSystem`) | – | `CompletionException`: wenn ein System fehlschlägt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> order()` | – | – | – | – |
| `List<List<String>> batches()` | – | – | – | – |
| `List<SystemScheduler.Conflict> conflicts()` | – | – | – | – |
| `List<EcsSystem> systems()` | – | – | – | – |

## `TransformHierarchy`

```text
final class TransformHierarchy
```

Hierarchische Parent-Child-Beziehungen mit Breadth-First-Level-Sortierung (`#3441`). Knoten tragen eine `Depth`-Komponente (`depth(int)`: Wurzel = 0). `rebuild()` sortiert alle Knoten stabil nach Tiefe in ein zusammenhängendes Structure-of-Arrays-Layout (lokale und Welt-Matrizen als `float[16 * n]`, spaltenweise 4×4). Alle Knoten einer Tiefe liegen dadurch in einem lückenlosen Bereich, und ihre Eltern liegen vollständig im Bereich der vorherigen Tiefe. Die Propagation `world[child] = world[parent] * local[child]` läuft Tiefe für Tiefe; innerhalb einer Tiefe schreibt jeder Knoten nur seine eigene Matrix und liest nur bereits fertige Eltern-Matrizen — die Bereiche können daher ohne Locks parallel bearbeitet werden (`propagateParallel(ForkJoinPool)`). Strukturelle Änderungen (`addRoot`, `addChild`) erfordern ein erneutes `rebuild()`; `setLocal(int, float[])` wirkt auch nach dem Rebuild direkt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MATRIX_FLOATS` | `int` | `16` | Floats je 4×4-Matrix. |
| `PARALLEL_GRAIN` | `int` | `1024` | Mindestanzahl Knoten je parallelem Teilauftrag. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransformHierarchy(int capacity)` | Erzeugt eine leere Hierarchie. | `capacity`: maximale Knotenanzahl | `IllegalArgumentException`: wenn `capacity < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addRoot(long entity)` | Legt einen Wurzelknoten (Tiefe 0) mit Einheitsmatrix an. | `entity`: zugehörige Entity | Knoten-ID | – |
| `int addChild(long entity, int parent)` | Legt einen Kindknoten (Tiefe = Elterntiefe + 1) mit Einheitsmatrix an. | `entity`: zugehörige Entity<br>`parent`: Knoten-ID des Elternknotens | Knoten-ID | `IllegalArgumentException`: wenn `parent` nicht existiert |
| `int nodeCount()` | Liefert die Anzahl Knoten. | – | Knotenanzahl | – |
| `int depth(int node)` | Liefert die `Depth`-Komponente eines Knotens. | `node`: Knoten-ID | Tiefe (Wurzel = 0) | – |
| `int parent(int node)` | Liefert den Elternknoten. | `node`: Knoten-ID | Eltern-ID oder `-1` für Wurzeln | – |
| `long entity(int node)` | Liefert die Entity eines Knotens. | `node`: Knoten-ID | Entity-Handle | – |
| `void setLocal(int node, float[] matrix)` | Setzt die lokale Matrix (spaltenweise 4×4). | `node`: Knoten-ID<br>`matrix`: 16 Floats | – | – |
| `void rebuild()` | Sortiert alle Knoten stabil nach Tiefe (Breadth-First-Level-Ordnung) in das SoA-Layout. | – | – | – |
| `int levelCount()` | Liefert die Anzahl Tiefenstufen (nach `rebuild()`). | – | Stufenanzahl | – |
| `int levelSize(int level)` | Liefert die Anzahl Knoten einer Tiefenstufe (nach `rebuild()`). | `level`: Tiefe | Knotenanzahl | – |
| `int sortedIndex(int node)` | Liefert die Position eines Knotens im tiefensortierten Layout. | `node`: Knoten-ID | sortierter Index | – |
| `void propagate()` | Propagiert alle Weltmatrizen sequentiell Tiefe für Tiefe. | – | – | – |
| `void propagateLevel(int level)` | Propagiert eine einzelne Tiefenstufe sequentiell (alle flacheren Stufen müssen bereits propagiert sein). | `level`: Tiefe | – | – |
| `void propagateParallel(ForkJoinPool pool)` | Propagiert alle Weltmatrizen parallel: Tiefe für Tiefe, innerhalb einer Tiefe in Bereichen von mindestens `PARALLEL_GRAIN` Knoten per Work-Stealing. Ergebnis ist bitgleich zu `propagate()`. | `pool`: Fork-Join-Pool | – | – |
| `void worldMatrix(int node, float[] out)` | Kopiert die Weltmatrix eines Knotens. | `node`: Knoten-ID<br>`out`: Ziel (16 Floats) | – | – |
| `float[] worldMatrices()` | Liefert die Weltmatrizen im tiefensortierten Layout (die Speicherung selbst). | – | `float[16 * nodeCount]` | – |
| `static void multiply(float[] a, int ao, float[] b, int bo, float[] out, int oo)` | Multipliziert zwei spaltenweise 4×4-Matrizen: `out = a * b`. | `a`: linke Matrix<br>`ao`: Offset in `a`<br>`b`: rechte Matrix<br>`bo`: Offset in `b`<br>`out`: Ziel<br>`oo`: Offset in `out` | – | – |

## `ValueStructLayout`

```text
final class ValueStructLayout<R extends Record>
```

Value-Struct-Layout für Java-Records zur direkten Off-Heap-Speicherung (`#3432`). Bildet einen Record nach den Regeln von `MemoryLayout.structLayout(...)` mit expliziten Padding-Layouts (C-ABI) ab: jedes Feld liegt auf einem Vielfachen seiner natürlichen Ausrichtung, die Struct-Ausrichtung ist das Maximum der Feldausrichtungen und die Struct-Größe wird auf diese aufgerundet (Array-Stride = `byteSize()`). Unterstützt alle acht primitiven Typen (`boolean` als 1 Byte), primitive Vektoren fester Länge (`StructArray`) und verschachtelte Records als eingebettete Structs. `java.lang.foreign` ist in Java 21 noch Preview; das Layout arbeitet deshalb auf direkten `ByteBuffer`s in nativer Byte-Order (Umstellung auf `MemorySegment`/`VarHandle` ab Java 22 ohne Layout-Änderung möglich). Feldzugriffe ohne Boxing erfolgen über `offsetOf(String)` und absolute Puffer-Zugriffe; `write`/`read` konvertieren ganze Records per Reflection.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <R extends Record> ValueStructLayout<R> of(Class<R> carrier)` | Erzeugt das Layout eines Records. | `carrier`: Record-Klasse | Layout | `IllegalArgumentException`: bei nicht unterstützten Komponententypen oder fehlender `StructArray` |
| `Class<R> carrier()` | Liefert die Record-Klasse. | – | Record-Klasse | – |
| `List<ValueStructLayout.Field> fields()` | Liefert die Felder in Deklarationsreihenfolge. | – | unveränderliche Feldliste | – |
| `int byteSize()` | Liefert die Struct-Größe inklusive Tail-Padding (= Array-Stride). | – | Bytes | – |
| `int byteAlignment()` | Liefert die Struct-Ausrichtung (Maximum der Feldausrichtungen). | – | Bytes | – |
| `int offsetOf(String path)` | Liefert den Byte-Offset eines (verschachtelten) Felds, z. B. `"transform.position"`. | `path`: durch Punkte getrennter Feldpfad | Offset relativ zum Struct-Anfang | `IllegalArgumentException`: bei unbekanntem Pfad |
| `ValueStructLayout.Field field(String name)` | Sucht ein direktes Feld per Name. | `name`: Feldname | Feld oder `null` | – |
| `ByteBuffer allocate(int count)` | Allokiert einen Off-Heap-Puffer (native Byte-Order) für `count` Structs, dessen Basis auf `byteAlignment()` ausgerichtet ist. | `count`: Anzahl Structs | direkter Puffer der Größe `count * byteSize()` | `IllegalArgumentException`: wenn `count < 1` |
| `void write(ByteBuffer buffer, int offset, R value)` | Schreibt einen Record an `offset` in `buffer`. | `buffer`: Zielpuffer<br>`offset`: Struct-Anfang (muss auf `byteAlignment()` ausgerichtet sein)<br>`value`: Record | – | `IllegalArgumentException`: bei falscher Ausrichtung, zu kleinem Puffer oder falscher Vektorlänge |
| `R read(ByteBuffer buffer, int offset)` | Liest einen Record ab `offset` aus `buffer`. | `buffer`: Quellpuffer<br>`offset`: Struct-Anfang (muss auf `byteAlignment()` ausgerichtet sein) | Record | `IllegalArgumentException`: bei falscher Ausrichtung oder zu kleinem Puffer |

## `ValueStructLayout.Field`

```text
static final record ValueStructLayout.Field
```

Feld des Layouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Komponentenname |
| `kind` | `ValueStructLayout.Kind` | Feldart (bei Vektoren: Elementart) |
| `offset` | `int` | Byte-Offset relativ zum Struct-Anfang |
| `byteSize` | `int` | Größe in Bytes |
| `byteAlignment` | `int` | Ausrichtung in Bytes |
| `length` | `int` | Elementanzahl (`0` = Skalar bzw. Struct, sonst Vektorlänge) |
| `struct` | `ValueStructLayout<?>` | Layout des verschachtelten Structs oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Field(String name, ValueStructLayout.Kind kind, int offset, int byteSize, int byteAlignment, int length, ValueStructLayout<?> struct)` | – | `name`<br>`kind`<br>`offset`<br>`byteSize`<br>`byteAlignment`<br>`length`<br>`struct` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ValueStructLayout.Kind kind()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int byteSize()` | – | – | – | – |
| `int byteAlignment()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `ValueStructLayout<?> struct()` | – | – | – | – |

## `ValueStructLayout.Kind`

```text
static final enum ValueStructLayout.Kind
```

Feldart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOLEAN` | `boolean` (1 Byte, 0/1). |
| `BYTE` | `byte`. |
| `CHAR` | `char`. |
| `SHORT` | `short`. |
| `INT` | `int`. |
| `FLOAT` | `float`. |
| `LONG` | `long`. |
| `DOUBLE` | `double`. |
| `STRUCT` | Verschachtelter Struct. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ValueStructLayout.Kind[] values()` | – | – | – | – |
| `static ValueStructLayout.Kind valueOf(String name)` | – | `name` | – | – |
| `int primitiveSize()` | Liefert die Größe eines Elements (0 für `STRUCT`). | – | Bytes | – |

## `VJavaSystemCompiler`

```text
final class VJavaSystemCompiler
```

`.vjava`-Compiler für deklarative ECS-Systeme (`#3445`). Syntax (je Annotation eine Zeile, Body als vJava-Java-Block): &#64;EcsSystem("Movement") &#64;Query(all = \{"Position", "Velocity"\}, none = \{"Frozen"\}) &#64;Read(\{"Velocity"\}) &#64;Write(\{"Position"\}) &#64;After(\{"Input"\}) &#64;Before(\{"Render"\}) &#64;-&gt;\{ query.forEachChunk(chunk -&gt; \{ ... \}); \}&lt;&lt; Für jedes System wird eine Java-21-Klasse im Paket `GENERATED_PACKAGE` erzeugt, die `DeclarativeEcsSystem` implementiert: Name, Reads, Writes, `@After`/`@Before` und die Query-Filter stehen als `static final`-Konstanten im Bytecode; die Klasse trägt keine Laufzeit-Annotationen. Im Body stehen `world`, `deltaSeconds`, die kompilierte `query` (sofern deklariert) und für jede referenzierte Komponente eine gleichnamige `ComponentType`-Variable zur Verfügung. Bytecode entsteht per In-Memory-`javac`; eine generierte Factory (`Supplier`) instanziiert alle Systeme, die einmalig per `MethodHandle` (ohne `java.lang.reflect`) erzeugt wird.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GENERATED_PACKAGE` | `String` | `"de.swfdtf.ecs.gen"` | Paket der generierten Klassen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaSystemCompiler.SystemDeclaration> parse(String source)` | Parst alle `@EcsSystem`-Deklarationen eines `.vjava`-Quelltexts. | `source`: Quelltext | Deklarationen in Quelltext-Reihenfolge | `IllegalArgumentException`: bei Syntaxfehlern (mit Zeilennummer) |
| `static VJavaSystemCompiler.CompiledSystems compile(String module, String source)` | Parst und kompiliert alle Systeme eines `.vjava`-Moduls zu Bytecode. | `module`: Modulname (Java-Bezeichner-Teil der Factory, z. B. `main`)<br>`source`: Quelltext | Kompilat | `IllegalArgumentException`: bei Syntaxfehlern<br>`IllegalStateException`: bei Java-Compilerfehlern oder fehlendem System-`javac` |
| `static String generateSource(VJavaSystemCompiler.SystemDeclaration decl)` | Erzeugt den Java-Quelltext der System-Klasse einer Deklaration. | `decl`: Deklaration | Java-Quelltext | – |

## `VJavaSystemCompiler.CompiledSystems`

```text
static final record VJavaSystemCompiler.CompiledSystems
```

Ergebnis einer Kompilierung: generierter Quelltext, Bytecode und Factory.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `String` | Modulname |
| `declarations` | `List<VJavaSystemCompiler.SystemDeclaration>` | Deklarationen in Quelltext-Reihenfolge |
| `sources` | `Map<String, String>` | generierter Java-Quelltext je Binärname |
| `classBytes` | `Map<String, byte[]>` | Bytecode je Binärname |
| `factoryClass` | `String` | Binärname der Factory |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompiledSystems(String module, List<VJavaSystemCompiler.SystemDeclaration> declarations, Map<String, String> sources, Map<String, byte[]> classBytes, String factoryClass)` | Erzeugt ein unveränderliches Ergebnis. | `module`: Modul<br>`declarations`: Deklarationen<br>`sources`: Quelltexte<br>`classBytes`: Bytecode<br>`factoryClass`: Factory | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DeclarativeEcsSystem> instantiate()` | Lädt den Bytecode in einen eigenen Class-Loader und instanziiert alle Systeme über die generierte Factory. | – | Systeme in Deklarationsreihenfolge | `IllegalStateException`: wenn das Laden scheitert |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String module()` | – | – | – | – |
| `List<VJavaSystemCompiler.SystemDeclaration> declarations()` | – | – | – | – |
| `Map<String, String> sources()` | – | – | – | – |
| `Map<String, byte[]> classBytes()` | – | – | – | – |
| `String factoryClass()` | – | – | – | – |

## `VJavaSystemCompiler.SystemDeclaration`

```text
static final record VJavaSystemCompiler.SystemDeclaration
```

Deklaration eines Systems aus dem `.vjava`-Quelltext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Systemname (Java-Bezeichner) |
| `reads` | `List<String>` | gelesene Komponenten |
| `writes` | `List<String>` | geschriebene Komponenten |
| `after` | `List<String>` | Vorgänger-Systeme |
| `before` | `List<String>` | Nachfolger-Systeme |
| `all` | `List<String>` | Query-`all` |
| `any` | `List<String>` | Query-`any` |
| `none` | `List<String>` | Query-`none` |
| `changed` | `List<String>` | Query-`changed` |
| `body` | `String` | Java-Body von `update` |
| `line` | `int` | Zeile der `@EcsSystem`-Annotation (1-basiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SystemDeclaration(String name, List<String> reads, List<String> writes, List<String> after, List<String> before, List<String> all, List<String> any, List<String> none, List<String> changed, String body, int line)` | Erzeugt eine unveränderliche Deklaration. | `name`: Name<br>`reads`: Reads<br>`writes`: Writes<br>`after`: After<br>`before`: Before<br>`all`: All<br>`any`: Any<br>`none`: None<br>`changed`: Changed<br>`body`: Body<br>`line`: Zeile | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> reads()` | – | – | – | – |
| `List<String> writes()` | – | – | – | – |
| `List<String> after()` | – | – | – | – |
| `List<String> before()` | – | – | – | – |
| `List<String> all()` | – | – | – | – |
| `List<String> any()` | – | – | – | – |
| `List<String> none()` | – | – | – | – |
| `List<String> changed()` | – | – | – | – |
| `String body()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `WorldBinarySerializer`

```text
final class WorldBinarySerializer
```

Schneller binärer World-Snapshot-Serializer mit Bulk-Chunk-Reads, Zstd-Kompression und XXH3-64-Prüfsumme (`#3452`). Format `KWS1` (Little Endian): • 24-Byte-Kopf: `int magic ('KWS1')`, `int version (1)`, `int flags (bit 0 = Zstd)`, `int uncompressedLength`, `long xxh3Checksum` (über die Nutzlast). • Nutzlast (Zstd-Frame nach RFC 8878): ID-Raum, Change-Tick, Entity-Registry-Zustandswörter, Komponenten-, Relations- und Shared-Component-Definitionen, alle Archetypes samt Chunks (Zeilenanzahl, Spalten-Versionsstempel, Bulk-Handles und Bulk-Komponentenspalten) sowie Sparse-Tags. Java 21 führt `MemorySegment` als Preview-API; Bulk-Reads/-Writes laufen daher direkt über `ByteBuffer#get(int, byte[], int, int)`/`ByteBuffer#put(int, byte[], int, int)` auf den Off-Heap-Chunks sowie Bulk-`FloatBuffer`-Kopien auf Heap-Float-Spalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT_MAGIC` | `int` | `827545419` | Magic des Binär-Snapshot-Formats (`"KWS1"`). |
| `FORMAT_VERSION` | `int` | `1` | Aktuelle Formatversion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] serialize(EcsWorld world)` | Serialisiert eine `EcsWorld` verlustfrei als Zstd-komprimierten `KWS1`-Snapshot inkl. XXH3-64-Prüfsumme. | `world`: zu serialisierende Welt | Binär-Snapshot | – |
| `static EcsWorld deserialize(byte[] data)` | Prüft Header und XXH3-64-Prüfsumme, dekomprimiert den Snapshot und baut daraus eine neue `EcsWorld`. | `data`: Binär-Snapshot | wiederhergestellte Welt | `IllegalArgumentException`: bei beschädigtem Header, Prüfsummen- oder Formatfehler |
| `static void deserializeInto(byte[] data, EcsWorld target)` | Prüft Header und XXH3-64-Prüfsumme und stellt den Zustand in-place in `target` wieder her. | `data`: Binär-Snapshot<br>`target`: Zielwelt (muss passenden ID-Raum und ausreichende Kapazität besitzen) | – | `IllegalArgumentException`: bei Prüfsummen-, Format- oder Kapazitätsfehler |
| `static long verifyChecksum(byte[] data)` | Verifiziert Header und XXH3-64-Prüfsumme eines Snapshots ohne Dekompression und liefert die Prüfsumme. | `data`: Binär-Snapshot | geprüfte XXH3-64-Prüfsumme | `IllegalArgumentException`: bei ungültigem Header oder Prüfsummenfehler |

## `WorldDeltaEngine`

```text
final class WorldDeltaEngine
```

Delta-Snapshot-Diff-Engine mit Chunk-Versions-Überspringen und Byte-Level-XOR-Diffing (`#3453`) für Rewind, Replay und Netzwerk-Replikation. Beim Diffing zweier `WorldStateSnapshot`s werden unveränderte Spalten in O(1) über ihre `ArchetypeChunk#columnVersion(ComponentType)`-Stempel übersprungen; für geänderte Spalten wird ein Byte-Level-XOR (`base[i] ^ target[i]`) in dünnbesetzter Zero-Run-Kodierung (Varint-Null-Lauf + Nicht-Null-Bytes) gebildet und das gesamte Delta per Zstd (`EcsZstdCodec`) komprimiert. Basis- und Ziel-Prüfsummen (XXH3-64) im 32-Byte-Kopf (`KWD1`) sichern exakte Rekonstruktion ab.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DELTA_MAGIC` | `int` | `826562379` | Magic des Delta-Paket-Formats (`"KWD1"`). |
| `DELTA_VERSION` | `int` | `1` | Aktuelle Delta-Formatversion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldDeltaEngine.WorldStateSnapshot capture(EcsWorld world)` | Erfasst den aktuellen Zustand einer `EcsWorld` als `WorldStateSnapshot`. | `world`: Welt | Snapshot inkl. Spalten-Versionsstempeln und XXH3-64-Prüfsumme | – |
| `static WorldDeltaEngine.WorldStateSnapshot fromBinarySnapshot(byte[] binarySnapshot)` | Erzeugt einen `WorldStateSnapshot` aus einem serialisierten `KWS1`-Binär-Snapshot. | `binarySnapshot`: Binär-Snapshot aus `WorldBinarySerializer#serialize(EcsWorld)` | Snapshot | – |
| `static byte[] diff(WorldDeltaEngine.WorldStateSnapshot base, WorldDeltaEngine.WorldStateSnapshot target)` | Berechnet ein komprimiertes Delta-Paket von `base` nach `target`. | `base`: Ausgangszustand<br>`target`: Zielzustand | Delta-Paket (`KWD1`) | – |
| `static WorldDeltaEngine.DeltaResult diffWithStats(WorldDeltaEngine.WorldStateSnapshot base, WorldDeltaEngine.WorldStateSnapshot target)` | Berechnet ein Delta-Paket samt Diagnosestatistiken über Versions-Skipping und XOR-Bytes. | `base`: Ausgangszustand<br>`target`: Zielzustand | Delta-Ergebnis | – |
| `static byte[] diffSnapshots(byte[] baseBinarySnapshot, byte[] targetBinarySnapshot)` | Berechnet ein Delta-Paket direkt zwischen zwei `KWS1`-Binär-Snapshots. | `baseBinarySnapshot`: Ausgangs-Snapshot<br>`targetBinarySnapshot`: Ziel-Snapshot | Delta-Paket (`KWD1`) | – |
| `static WorldDeltaEngine.WorldStateSnapshot apply(WorldDeltaEngine.WorldStateSnapshot base, byte[] deltaPacket)` | Wendet ein Delta-Paket auf `base` an und verifiziert per XXH3-64, dass der Zielzustand exakt rekonstruiert wurde. | `base`: Ausgangszustand<br>`deltaPacket`: Delta-Paket (`KWD1`) | exakt rekonstruierter Zielzustand | `IllegalArgumentException`: bei Prüfsummen-, Basis- oder Formatfehler |
| `static void applyToWorld(EcsWorld world, byte[] deltaPacket)` | Wendet ein Delta-Paket direkt auf eine `EcsWorld` (im Ausgangszustand) an. | `world`: Welt im Ausgangszustand (wird in-place in den Zielzustand überführt)<br>`deltaPacket`: Delta-Paket (`KWD1`) | – | – |
| `static byte[] applyToBinarySnapshot(byte[] baseBinarySnapshot, byte[] deltaPacket)` | Wendet ein Delta-Paket auf einen `KWS1`-Binär-Snapshot an und liefert den rekonstruierten `KWS1`-Ziel-Snapshot. | `baseBinarySnapshot`: Ausgangs-Snapshot<br>`deltaPacket`: Delta-Paket (`KWD1`) | rekonstruierter `KWS1`-Ziel-Snapshot | – |

## `WorldDeltaEngine.DeltaResult`

```text
static final record WorldDeltaEngine.DeltaResult
```

Ergebnis eines Delta-Diffs inkl. Diagnosestatistiken.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `packet` | `byte[]` | komprimiertes Delta-Paket (`KWD1`) |
| `stats` | `WorldDeltaEngine.DiffStats` | Diff-Statistiken |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeltaResult(byte[] packet, WorldDeltaEngine.DiffStats stats)` | Erzeugt ein Delta-Ergebnis. | `packet`: Paketbytes<br>`stats`: Statistiken | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `byte[] packet()` | – | – | – | – |
| `WorldDeltaEngine.DiffStats stats()` | – | – | – | – |

## `WorldDeltaEngine.DiffStats`

```text
static final record WorldDeltaEngine.DiffStats
```

Statistiken eines Delta-Laufs (Diagnose für Chunk-Versions-Skipping und XOR-Dichte).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chunksCompared` | `int` | verglichene Chunks |
| `chunksSkippedByVersion` | `int` | vollständig per Versionsstempel übersprungene Chunks |
| `columnsCompared` | `int` | verglichene Komponentenspalten |
| `columnsSkippedByVersion` | `int` | per Versionsstempel übersprungene Komponentenspalten |
| `xorNonZeroBytes` | `int` | Anzahl Nicht-Null-XOR-Bytes über alle geänderten Spalten |
| `deltaBytes` | `int` | Gesamtgröße des erzeugten Delta-Pakets in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiffStats(int chunksCompared, int chunksSkippedByVersion, int columnsCompared, int columnsSkippedByVersion, int xorNonZeroBytes, int deltaBytes)` | – | `chunksCompared`<br>`chunksSkippedByVersion`<br>`columnsCompared`<br>`columnsSkippedByVersion`<br>`xorNonZeroBytes`<br>`deltaBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int chunksCompared()` | – | – | – | – |
| `int chunksSkippedByVersion()` | – | – | – | – |
| `int columnsCompared()` | – | – | – | – |
| `int columnsSkippedByVersion()` | – | – | – | – |
| `int xorNonZeroBytes()` | – | – | – | – |
| `int deltaBytes()` | – | – | – | – |

## `WorldDeltaEngine.WorldStateSnapshot`

```text
static final class WorldDeltaEngine.WorldStateSnapshot
```

Unveränderlicher In-Memory-Welt-Snapshot inkl. Chunk-Versionsstempeln und kanonischer XXH3-64-Prüfsumme.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long stateChecksum()` | Liefert die kanonische XXH3-64-Prüfsumme dieses Weltzustands. | – | 64-Bit-Prüfsumme | – |
| `long changeTick()` | Liefert den Change-Tick dieses Zustands. | – | Change-Tick | – |
| `int archetypeCount()` | Liefert die Anzahl der Archetypes. | – | Archetype-Anzahl | – |
| `byte[] toBinarySnapshot()` | Exportiert diesen Zustand als vollständigen `KWS1`-Binär-Snapshot (`WorldBinarySerializer`). | – | komprimierter Vollsnapshot | – |
| `EcsWorld toWorld()` | Baut aus diesem Zustand eine neue `EcsWorld`. | – | neue Welt | – |
| `void restoreInto(EcsWorld target)` | Stellt diesen Zustand in-place in `target` wieder her. | `target`: Zielwelt | – | – |

## `WorldSnapshotBuffer`

```text
final class WorldSnapshotBuffer
```

Double-Buffered World-State-Snapshots für den Render-Thread (`#3443`). Zwei Snapshot-Puffer: Der Render-Thread liest den Front -Puffer (`acquire()`), während die Simulation den nächsten Tick in der Welt berechnet und anschließend per `publish(EcsWorld, long)` in den Back -Puffer extrahiert und beide tauscht. Ein Snapshot enthält für jede Entity mit allen konfigurierten Komponenten die Werte genau eines Ticks — Transform/Sprite-Paare können daher nicht reißen. Synchronisation ohne Locks: Leser zählen sich je Puffer in einem `AtomicInteger` ein und prüfen danach erneut, dass der Puffer noch Front ist (sonst Rückzug und neuer Versuch). Der einzige Schreiber wartet vor dem Beschreiben des Back-Puffers, bis dessen Leserzahl `0` ist (nur möglich, wenn ein Leser einen veralteten Snapshot länger als einen Tick hält). Die volatile Front-Umschaltung veröffentlicht die Daten (Happens-Before). `publish` darf nur von einem Thread (Simulation) aufgerufen werden; `acquire()` von beliebig vielen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldSnapshotBuffer(ComponentType... types)` | Erzeugt einen Snapshot-Puffer für Entities, die alle `types` besitzen. | `types`: zu extrahierende Komponenten (z. B. Transform, Sprite) | `IllegalArgumentException`: wenn keine Typen angegeben sind oder eine Größe kein Vielfaches von 4 ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void publish(EcsWorld world, long tick)` | Extrahiert den aktuellen Weltzustand in den Back-Puffer und macht ihn zum Front-Puffer (nur Simulations-Thread). | `world`: Welt<br>`tick`: Simulations-Tick dieses Snapshots | – | – |
| `WorldSnapshotBuffer.Snapshot acquire()` | Liefert den aktuellen Front-Snapshot; muss per `Snapshot#close()` (try-with-resources) freigegeben werden. | – | Snapshot (allokationsfrei, wiederverwendet) | – |

## `WorldSnapshotBuffer.Snapshot`

```text
final class WorldSnapshotBuffer.Snapshot implements AutoCloseable
```

Unveränderliche Sicht auf einen konsistenten Weltzustand eines Ticks.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long tick()` | Liefert den Simulations-Tick des Snapshots (`-1`, wenn noch nichts veröffentlicht wurde). | – | Tick | – |
| `int size()` | Liefert die Anzahl Entities. | – | Anzahl | – |
| `long entity(int i)` | Liefert das Handle der `i`-ten Entity. | `i`: Index | Handle | – |
| `float getFloat(ComponentType type, int i, int floatIndex)` | Liest ein `float`-Feld. | `type`: Komponententyp<br>`i`: Entity-Index im Snapshot<br>`floatIndex`: Float-Index innerhalb der Komponente | Wert | – |
| `int getInt(ComponentType type, int i, int intIndex)` | Liest ein `int`-Feld. | `type`: Komponententyp<br>`i`: Entity-Index im Snapshot<br>`intIndex`: Int-Index innerhalb der Komponente | Wert | – |
| `void close()` | Gibt den Snapshot frei (Leserzähler dekrementieren). | – | – | – |

## `Write`

```text
@interface Write
```

Deklariert die Komponenten, auf die ein `EcsSystem` schreibend (impliziert Lesen) zugreift (`#3424`). Der `SystemScheduler` leitet daraus Konflikte, Reihenfolge und Parallel-Batches ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String[] value()` | Liefert die Komponentennamen (siehe `ComponentType#name()`). | – | Komponentennamen | – |

## `WriteResource`

```text
@interface WriteResource
```

Deklariert die Singleton-Ressourcen (`ResourceRegistry`), auf die ein `EcsSystem` schreibend (exklusiv) zugreift (`#3436`). Der `SystemScheduler` nimmt sie als Schlüssel `SystemScheduler#resourceKey(Class)` in seine Konfliktmatrix auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<?>[] value()` | Liefert die Ressourcentypen. | – | Ressourcentypen | – |
