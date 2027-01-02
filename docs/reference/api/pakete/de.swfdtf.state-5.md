# `de.swfdtf.state`: SkeletonPoseSnapshot.IkTarget bis ZstdDictionaryTrainer

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SkeletonPoseSnapshot.IkTarget`

```text
static final record SkeletonPoseSnapshot.IkTarget
```

Aktives IK-Ziel einer Gliederkette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chainId` | `int` | Kettenkennung |
| `x` | `float` | Zielposition X |
| `y` | `float` | Zielposition Y |
| `weight` | `float` | Einflussgewicht in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IkTarget(int chainId, float x, float y, float weight)` | – | `chainId`<br>`x`<br>`y`<br>`weight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int chainId()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float weight()` | – | – | – | – |

## `SkipModeController`

```text
class SkipModeController
```

Controls fast dialogue skipping behavior in Visual Novel gameplay. Supports three modes (`SkipMode#OFF`, `SkipMode#READ_ONLY`, `SkipMode#ALL`) and an optional choice-boundary safety stop (`stopOnChoice`) that disables skipping when a player choice menu is encountered. Thread-safe across input handling, script stepping, and preferences synchronization.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkipModeController()` | Creates a `SkipModeController` initialized to `SkipMode#OFF` with `stopOnChoice` enabled. | – | – |
| `SkipModeController(SkipModeController.SkipMode initialMode, boolean stopOnChoice)` | Creates a `SkipModeController` with explicit initial mode and choice-stop setting. | `initialMode`: initial skip mode (must not be `null`)<br>`stopOnChoice`: whether encountering a choice disables active skipping | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMode(SkipModeController.SkipMode mode)` | Sets the active dialogue skip mode. | `mode`: target skip mode (must not be `null`) | – | – |
| `SkipModeController.SkipMode getMode()` | Returns the current dialogue skip mode. | – | current `SkipMode` | – |
| `SkipModeController.SkipMode cycleMode()` | Cycles through skip modes in order: `SkipMode#OFF` `->` `SkipMode#READ_ONLY` `->` `SkipMode#ALL` `->` `SkipMode#OFF`. | – | the newly active `SkipMode` | – |
| `void setStopOnChoice(boolean stopOnChoice)` | Configures whether encountering a narrative choice disables active skipping. | `stopOnChoice`: `true` to stop skipping at choices, `false` to continue skipping after choices | – | – |
| `boolean isStopOnChoice()` | Returns whether encountering a narrative choice disables active skipping. | – | `true` if skipping stops on choices | – |
| `boolean shouldSkipLine(boolean alreadyRead)` | Determines whether a dialogue line should be skipped under the current skip mode. | `alreadyRead`: `true` if the line was previously marked as read | `true` if the line should be skipped immediately | – |
| `void onChoiceEncountered()` | Notifies the controller that execution reached a player choice menu. When `stopOnChoice` is enabled, skipping is disabled (`SkipMode#OFF`). | – | – | – |
| `boolean isSkippingActive()` | Returns whether dialogue skipping is currently active (i.e., mode is not `SkipMode#OFF`). | – | `true` if skipping is active | – |

## `SkipModeController.SkipMode`

```text
static final enum SkipModeController.SkipMode
```

Dialogue skip strategy modes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Skipping is inactive. |
| `READ_ONLY` | Only previously read dialogue lines are skipped. |
| `ALL` | Both read and unread dialogue lines are skipped. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SkipModeController.SkipMode[] values()` | – | – | – | – |
| `static SkipModeController.SkipMode valueOf(String name)` | – | `name` | – | – |

## `SnapshotPinRegistry`

```text
final class SnapshotPinRegistry<T>
```

Keeps snapshot roots alive while a background export reads them; only pinned versions wait for reclamation (`#2342`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SnapshotPinRegistry()` | Creates an empty registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long publish(T root, Runnable release)` | Adds a version. | `root`: snapshot root<br>`release`: frees it | version id | – |
| `SnapshotPinRegistry<T>.Handle pin(long id)` | Pins a version. | `id`: version id | handle | `IllegalStateException`: if the version is retired or gone |
| `void retire(long id)` | Marks a version as obsolete. It is freed now, or when its last pin closes. | `id`: version id | – | – |
| `int liveVersions()` | Versions not yet freed. | – | count | – |

## `SnapshotPinRegistry.Handle`

```text
final class SnapshotPinRegistry.Handle implements AutoCloseable
```

Pin on one version; close with try-with-resources.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `T root()` | The pinned root. | – | root | – |
| `void close()` | – | – | – | – |

## `SnapshotReplicator`

```text
final class SnapshotReplicator
```

Zustands-Replikation mit Delta-Kompression (`#5034`): Der `Server` sendet Snapshots als Delta gegen den zuletzt vom jeweiligen Client bestätigten Snapshot, je Entität mit einer Feld-Dirty-Maske; der `Client` rekonstruiert daraus den Zustand. Fehlt eine Bestätigung (oder liegt sie nicht mehr im Verlauf), fällt der Server auf einen Vollsnapshot zurück. Felder mit `Replicated#ownerOnly()` (`#5035`) werden ausschließlich an den besitzenden Client übertragen. Wire-Format (Little Endian): `int tick, int baselineTick (-1 = voll), varint Entitätsanzahl,` je Entität `varint id, varint Maske, Werte der gesetzten Bits in Feldbreite`, dann `varint Anzahl entfernter Entitäten, varint ids`. Nicht thread-sicher; die Klassen gehören dem jeweiligen Netzwerk-/Simulations-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HISTORY` | `int` | `64` | Anzahl der vorgehaltenen Snapshots je Seite. |

## `SnapshotReplicator.Client`

```text
static final class SnapshotReplicator.Client<T>
```

Client-Seite: wendet Pakete an und hält den bestätigten Zustandsverlauf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Client(ReplicaAdapter<T> adapter)` | Erzeugt den Client für einen Entitätstyp. | `adapter`: erzeugter `ReplicaAdapter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int apply(byte[] packet)` | Wendet ein Paket an. Veraltete Pakete (Tick &le; letzter angewandter) und Deltas gegen eine unbekannte Baseline werden verworfen. | `packet`: Paket des Servers | angewandter Tick (zum Bestätigen) oder `-1`, wenn das Paket verworfen wurde | `IllegalArgumentException`: bei abgeschnittenem oder ungültigem Paket |
| `int latestTick()` | Zuletzt angewandter Tick. | – | Tick oder `-1` | – |
| `Set<Integer> entityIds()` | Ids aller Entitäten des neuesten Zustands. | – | aufsteigend sortierte IDs | – |
| `boolean read(int entityId, T target)` | Schreibt den neuesten Zustand einer Entität in ein Objekt. | `entityId`: Entität<br>`target`: Zielobjekt | `true` wenn die Entität existiert | – |

## `SnapshotReplicator.Server`

```text
static final class SnapshotReplicator.Server<T>
```

Server-Seite: hält einen Snapshot-Verlauf und kodiert Deltas je Client.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Server(ReplicaAdapter<T> adapter)` | Erzeugt den Server für einen Entitätstyp. | `adapter`: erzeugter `ReplicaAdapter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int record(Map<Integer, T> entities, Map<Integer, Integer> owners)` | Hält den aktuellen Weltzustand als neuen Snapshot fest. | `entities`: Entitäten nach ID<br>`owners`: besitzender Client je Entität (fehlende Einträge = kein Besitzer) | Tick-Nummer des Snapshots (streng aufsteigend ab 1) | – |
| `void ack(int clientId, int tick)` | Vermerkt die Bestätigung eines Snapshots durch einen Client (nur Fortschritt zählt). | `clientId`: Client<br>`tick`: bestätigte Tick-Nummer | – | – |
| `byte[] encode(int clientId)` | Kodiert den neuesten Snapshot als Delta gegen den letzten bestätigten (sonst voll). | `clientId`: Empfänger | Paket | – |
| `byte[] encodeFull(int clientId)` | Kodiert den neuesten Snapshot vollständig (ohne Baseline). | `clientId`: Empfänger | Paket | – |

## `SparseTileGrid`

```text
final class SparseTileGrid
```

Sparse two dimensional grid of tile or fog values for large world maps (`#2358`). Chunks of 64×64 are addressed by their Morton code; a chunk takes nothing when empty, one byte when uniform, one bit per tile with two values and one byte per tile otherwise. The value 0 means unexplored.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SparseTileGrid()` | Creates an empty grid. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte get(int x, int y)` | Value of a tile. | `x`: column, not negative<br>`y`: row, not negative | value, 0 if never set | – |
| `void set(int x, int y, byte value)` | Sets a tile. | `x`: column, not negative<br>`y`: row, not negative<br>`value`: new value | – | – |
| `long estimatedBytes()` | Estimated heap use of the content. | – | bytes | – |

## `SpeedrunSplitExporter`

```text
final class SpeedrunSplitExporter
```

Chapter splits of a signed replay as LiveSplit `.lss` file (`#2364`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] sign(PrivateKey key, byte[] replay, List<SpeedrunSplitExporter.Split> splits)` | Signs replay and splits together. | `key`: runner key<br>`replay`: `.vreplay` bytes<br>`splits`: splits in order | Ed25519 signature | `GeneralSecurityException`: if the key is unusable |
| `static String toLss(byte[] replay, List<SpeedrunSplitExporter.Split> splits, byte[] signature, PublicKey key, int ticksPerSecond)` | Verifies and converts. | `replay`: `.vreplay` bytes<br>`splits`: splits in order<br>`signature`: from `sign`<br>`key`: public key of the runner<br>`ticksPerSecond`: logic rate | LiveSplit XML with the split times in game time | `IOException`: if the replay is damaged<br>`IllegalArgumentException`: if signature or splits do not fit the replay |

## `SpeedrunSplitExporter.Split`

```text
static final record SpeedrunSplitExporter.Split
```

End of a chapter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | chapter |
| `tick` | `long` | logic tick at which it ended |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Split(String name, long tick)` | – | `name`<br>`tick` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long tick()` | – | – | – | – |

## `SplitMix64`

```text
final class SplitMix64
```

SplitMix64-Generator (`#1161`); dient als Seed-Expansion für `Xoroshiro128PlusPlus`. Nicht kryptografisch.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitMix64(long seed)` | Erstellt den Generator mit einem Startwert. | `seed`: Startwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long nextLong()` | Liefert die nächste 64-Bit-Zahl. | – | pseudozufällige Zahl | – |

## `StateCodec`

```text
interface StateCodec<T>
```

Binärer Codec für einen typisierten State-Wert (`#1106`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode(T value)` | Kodiert einen Wert in Bytes. | `value`: Wert (nicht `null`) | kodierte Bytes | – |
| `T decode(byte[] data)` | Dekodiert Bytes zurück in einen Wert. | `data`: kodierte Bytes | dekodierter Wert | – |

## `StateCodecProvider`

```text
interface StateCodecProvider<T>
```

Service interface with which a module adds a binary serializer for its own type (`#2339`). Register implementations in `META-INF/services/de.swfdtf.state.StateCodecProvider`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<T> type()` | Type handled. | – | class | – |
| `String typeTag()` | Stable name stored with the data; never change it once saves exist. | – | type tag | – |
| `StateCodec<T> codec()` | The serializer. | – | codec | – |
| `static Map<String, Class<?>> registerAll(StateCodecRegistry registry, ClassLoader loader)` | Loads all providers into a registry. | `registry`: target<br>`loader`: class loader that sees the modules | type per tag | `IllegalStateException`: if two modules use the same tag |
| `static <T> void register(StateCodecRegistry registry, StateCodecProvider<T> provider)` | – | `registry`<br>`provider` | – | – |

## `StateCodecRegistry`

```text
final class StateCodecRegistry
```

Registry der `StateCodec`s je Werttyp (`#1106`): eingebaute Codecs für Grundtypen, Enums über ihren Namen sowie frei registrierbare Codecs für Structs.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateCodecRegistry()` | Erstellt eine Registry mit den eingebauten Codecs für Grundtypen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> void register(Class<T> type, StateCodec<T> stateCodec)` | Registriert oder ersetzt den Codec eines Werttyps. | `type`: Werttyp<br>`stateCodec`: Codec für diesen Typ | – | – |
| `<E extends Enum<E>> void registerEnum(Class<E> type)` | Registriert einen Enum-Typ, der über seinen Namen kodiert wird. | `type`: Enum-Typ | – | – |
| `<T> StateCodec<T> codecFor(Class<T> type)` | Liefert den Codec eines Werttyps. | `type`: Werttyp | registrierter Codec | `IllegalStateException`: wenn für den Typ kein Codec registriert ist |

## `StateCoreEnhancements`

```text
final class StateCoreEnhancements
```

Core state views, reactive change bus, variable key guards, exact `BigDecimal` currency helpers, compact delta-diff rollback buffers, and chapter-entry checkpoints (`#0524`, `#0525`, `#0532`, `#0533`, `#0543`, `#0544`, `#0549`, `#0559`, `#0577`, `#0578`, `#0582`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RESERVED_INTERNAL_PREFIX` | `String` | `"_internal_"` | Reserved prefix blocked from arbitrary user state mutation (`#0578`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String validateStateKey(String key)` | Validates that a variable key is non-null, non-blank, and does not overwrite reserved engine keys beginning with `{@value #RESERVED_INTERNAL_PREFIX}` (`#0578`). | `key`: candidate variable key | validated key | – |

## `StateCoreEnhancements.ChapterEntryCheckpointService`

```text
static final class StateCoreEnhancements.ChapterEntryCheckpointService
```

Maintains invisible chapter-entry checkpoints allowing "Restart Chapter" recovery (`#0549`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterEntryCheckpointService()` | Creates a new `ChapterEntryCheckpointService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordChapterEntry(String chapterId, SaveSlotData snapshot)` | Stores or updates the chapter-start snapshot for `chapterId`. | `chapterId`: chapter label or ID<br>`snapshot`: captured chapter entry save snapshot | – | – |
| `Optional<SaveSlotData> getChapterEntry(String chapterId)` | Retrieves the chapter-entry snapshot to restart from the beginning of `chapterId`. | `chapterId`: chapter label or ID | chapter-entry save snapshot if recorded | – |
| `void clear()` | Clears all recorded chapter entry points. | – | – | – |

## `StateCoreEnhancements.DeltaRollbackBuffer`

```text
static final class StateCoreEnhancements.DeltaRollbackBuffer
```

Delta-compressed rollback buffer storing per-step changed keys and periodic keyframes for low-heap replay reconstruction (`#0544`, `#0559`, `#0577`, `#0582`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeltaRollbackBuffer(int maxDepth, int keyframeInterval)` | Creates a `DeltaRollbackBuffer` with capacity `maxDepth` and `keyframeInterval`. | `maxDepth`: maximum retained steps (`>= 1`)<br>`keyframeInterval`: periodic full keyframe interval (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordStep(Map<String, Object> stateSnapshot, boolean blockedBefore)` | Records a state snapshot as a minimal diff relative to the previous frame (`#0544`). | `stateSnapshot`: current full variable state map<br>`blockedBefore`: whether `block_rollback` prevents rewinding past this frame | – | – |
| `StateCoreEnhancements.RollbackOutcome rollback()` | Rewinds one step back, reconstructing the exact state from the nearest keyframe (`#0577`). | – | `RollbackOutcome` containing reconstructed state or friendly boundary message (`#0559`) | – |
| `void clearHistory(boolean installBarrier)` | Executes `history_clear` optionally combined with a `block_rollback` barrier (`#0582`). | `installBarrier`: `true` to keep current frame locked as non-rewindable barrier | – | – |
| `int size()` | Returns the number of retained frames. | – | frame count | – |
| `int totalStoredEntries()` | Counts total per-key entries stored inside delta/keyframe frames for memory inspection (`#0577`). | – | total stored map/key entries across all frames | – |

## `StateCoreEnhancements.ObservableStateBus`

```text
static final class StateCoreEnhancements.ObservableStateBus
```

Reactive property-change dispatcher and bounded Studio variable audit log (`#0525`, `#0533`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObservableStateBus(StateStore delegate)` | Creates an `ObservableStateBus` wrapping `delegate` using UTC system clock. | `delegate`: underlying `StateStore` | – |
| `ObservableStateBus(StateStore delegate, Clock clock, int maxAuditEntriesPerKey)` | Creates an `ObservableStateBus` with custom clock and bounded audit history per key. | `delegate`: underlying `StateStore`<br>`clock`: clock source<br>`maxAuditEntriesPerKey`: max audit events kept per variable key (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Consumer<StateCoreEnhancements.StateChangeEvent> listener)` | Registers a global property-change listener. | `listener`: consumer receiving change events | – | – |
| `void addKeyListener(String key, Consumer<StateCoreEnhancements.StateChangeEvent> listener)` | Registers a listener filtered to a single variable key. | `key`: variable key<br>`listener`: consumer receiving matching events | – | – |
| `boolean set(String key, Object newValue, String labelContext)` | Updates `key` and fires change listeners and audit logs ONLY when `newValue` differs structurally from the existing value (`#0525`, `#0533`). | `key`: validated variable key<br>`newValue`: new variable value<br>`labelContext`: originating label/scene name (nullable) | `true` if value changed and listeners were notified | – |
| `List<StateCoreEnhancements.StateChangeEvent> getAuditHistory(String key)` | Returns the chronological change audit history recorded for `key` (`#0533`). | `key`: variable key | immutable chronological list of changes | – |

## `StateCoreEnhancements.RollbackOutcome`

```text
static final record StateCoreEnhancements.RollbackOutcome
```

Outcome returned by `DeltaRollbackBuffer#rollback()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `success` | `boolean` | `true` when rollback stepped back |
| `state` | `Optional<Map<String, Object>>` | reconstructed state map if successful |
| `statusText` | `String` | user-facing status/feedback text (`#0559`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackOutcome(boolean success, Optional<Map<String, Object>> state, String statusText)` | – | `success`<br>`state`<br>`statusText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean success()` | – | – | – | – |
| `Optional<Map<String, Object>> state()` | – | – | – | – |
| `String statusText()` | – | – | – | – |

## `StateCoreEnhancements.StateChangeEvent`

```text
static final record StateCoreEnhancements.StateChangeEvent
```

Event published when a watched state variable actually changes value (`#0525`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `String` | variable key |
| `oldValue` | `Object` | previous value (nullable) |
| `newValue` | `Object` | updated value (nullable) |
| `labelContext` | `String` | active script label context for debugging (nullable) |
| `timestamp` | `Instant` | event UTC timestamp |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateChangeEvent(String key, Object oldValue, Object newValue, String labelContext, Instant timestamp)` | Normalizes timestamp cleanly. | `key`<br>`oldValue`<br>`newValue`<br>`labelContext`<br>`timestamp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String key()` | – | – | – | – |
| `Object oldValue()` | – | – | – | – |
| `Object newValue()` | – | – | – | – |
| `String labelContext()` | – | – | – | – |
| `Instant timestamp()` | – | – | – | – |

## `StateCoreEnhancements.TypeSafeStateView`

```text
static final class StateCoreEnhancements.TypeSafeStateView
```

Read-only strongly typed wrapper for nested `Map` / `List` structures inside `StateStore` (`#0524`, `#0543`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypeSafeStateView(StateStore store)` | Creates a read-only view backed by a defensive snapshot of `store`. | `store`: source state store | – |
| `TypeSafeStateView(Map<String, Object> root)` | Creates a read-only view from an arbitrary map snapshot. | `root`: root map (defensively copied cleanly) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> Optional<T> getOptional(String dotPath, Class<T> expectedType)` | Traverses nested maps along `dotPath` (e.g. `"player.stats.hp"`) and returns the target value cast safely to `expectedType`, or `Optional#empty()` if missing. | `dotPath`: dot-separated key path<br>`expectedType`: expected value class | optional typed value | `StateTypeMismatchException`: if an intermediate segment is not a map or leaf type differs |
| `<T> Optional<List<T>> getNestedList(String dotPath, Class<T> elementType)` | Reads a typed nested `List`, validating all element types safely. | `dotPath`: dot-separated key path<br>`elementType`: expected list element class | immutable list or `Optional#empty()` if missing | – |
| `Optional<Map<String, Object>> getNestedMap(String dotPath)` | Reads a read-only nested `Map`. | `dotPath`: dot-separated key path | immutable string-keyed map or `Optional#empty()` if missing | – |
| `Optional<BigDecimal> getBigDecimal(String dotPath)` | Reads an exact `BigDecimal` currency/precision value without binary float drift (`#0543`). | `dotPath`: dot-separated key path | optional exact `BigDecimal` | – |
| `static BigDecimal addCurrency(StateStore store, String key, String deltaDecimal)` | Adds `deltaDecimal` to a currency key stored as `BigDecimal` safely (`#0543`). | `store`: mutable state store<br>`key`: variable key<br>`deltaDecimal`: exact decimal string (e.g. `"0.20"` or `"-1.50"`) | resulting `BigDecimal` stored in `store` | – |

## `StateCoreEnhancements.TypeSafeStateView.StateTypeMismatchException`

```text
static final class StateCoreEnhancements.TypeSafeStateView.StateTypeMismatchException extends RuntimeException
```

Exception raised when a stored variable exists with an incompatible runtime type.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateTypeMismatchException(String message)` | Creates a mismatch exception describing the failing key path and expected/actual types. | `message`: diagnostic detail message | – |

## `StateDiffInspector`

```text
final class StateDiffInspector
```

Snapshot-Diff-Inspektor (`#1199`): vergleicht zwei verschachtelte Momentaufnahmen und liefert jede abweichende Stelle als pfadgenauen Eintrag. Verschachtelte `Map`s werden mit Punkt-Pfaden durchlaufen, alle anderen Werte mit `Objects#deepEquals(Object, Object)` verglichen (Arrays inhaltlich, Gleitkommawerte über ihre Bits).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<StateDiffInspector.Change> diff(Map<?, ?> before, Map<?, ?> after)` | Vergleicht zwei Momentaufnahmen. | `before`: erste Momentaufnahme<br>`after`: zweite Momentaufnahme | abweichende Stellen, sortiert nach Pfad; leer bei identischen Zuständen | – |

## `StateDiffInspector.Change`

```text
static final record StateDiffInspector.Change
```

Ein abweichender Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Punkt-Pfad zum Wert, etwa `pos.x` |
| `before` | `Object` | Wert in der ersten Momentaufnahme (`null`, wenn der Schlüssel fehlt) |
| `after` | `Object` | Wert in der zweiten Momentaufnahme (`null`, wenn der Schlüssel fehlt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(String path, Object before, Object after)` | – | `path`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `Object before()` | – | – | – | – |
| `Object after()` | – | – | – | – |

## `StateKey`

```text
final record StateKey<T>
```

Statisch typisiertes Handle für einen Eintrag in `TypedStateStore` (`#1106`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger, nicht leerer Schlüsselname |
| `type` | `Class<T>` | Java-Typ des Werts; bestimmt Rückgabetyp und Codec |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateKey(String name, Class<T> type)` | Validiert den Schlüssel. | `name`: eindeutiger, nicht leerer Schlüsselname<br>`type`: Werttyp | `IllegalArgumentException`: wenn der Name leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Class<T> type()` | – | – | – | – |

## `StateStore`

```text
interface StateStore
```

Contract for the mutable Visual Novel variable store exposed as `state` inside `@->{ ... }<<` Java blocks and script expressions. In M3 this is backed by `SimpleStateStore`; in M4 it is backed by `RevertableStateStore` with full deterministic rollback and roll-forward.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String key, Object value)` | Binds or overwrites a named variable. Passing `null` removes or clears the variable. | `key`: variable name (must not be `null`)<br>`value`: variable value | – | – |
| `Object get(String key)` | Returns the raw value associated with `key`, or `null` if unset. | `key`: variable name | stored value or `null` | – |
| `Object getOrDefault(String key, Object defaultValue)` | Returns the stored value or `defaultValue` if `key` is unset or `null`. | `key`: variable name<br>`defaultValue`: fallback value | stored or fallback value | – |
| `String getString(String key, String defaultValue)` | Returns the string representation of `key`, or `defaultValue` if unset. | `key`: variable name<br>`defaultValue`: fallback string | string value | – |
| `int getInt(String key, int defaultValue)` | Returns an integer value for `key`, coercing `Number` or numeric strings when possible. | `key`: variable name<br>`defaultValue`: fallback integer | integer value | – |
| `double getDouble(String key, double defaultValue)` | Returns a double value for `key`, coercing `Number` or numeric strings when possible. | `key`: variable name<br>`defaultValue`: fallback double | double value | – |
| `boolean getBoolean(String key, boolean defaultValue)` | Returns a boolean value for `key`, supporting truthy numbers/strings/collections. | `key`: variable name<br>`defaultValue`: fallback boolean | boolean value | – |
| `boolean has(String key)` | Returns whether `key` exists in this store. | `key`: variable name | `true` if present | – |
| `Object remove(String key)` | Removes a variable from the store. | `key`: variable name | previous value or `null` | – |
| `Set<String> keys()` | Returns an immutable snapshot of all defined variable keys. | – | key set | – |
| `Map<String, Object> snapshotMap()` | Produces a shallow/deep-safe snapshot map of all entries for checkpointing. | – | snapshot map | – |
| `void restoreMap(Map<String, Object> snapshot)` | Replaces current variables with the contents of `snapshot`. | `snapshot`: previously captured map | – | – |
| `void blockRollback()` | Marks an irreversible point-of-no-return barrier preventing rollback past this step. | – | – | – |
| `boolean isRollbackBlocked()` | Returns whether rollback has been blocked at the current checkpoint boundary. | – | `true` if rollback is blocked | – |
| `void transaction(Consumer<StateStore> block)` | Executes a multi-variable mutation block atomically against this store (`#0532`). If `block` throws a `RuntimeException`, all intermediate changes made inside the transaction are rolled back using a pre-transaction snapshot before rethrowing. | `block`: batch operation receiving this store (must not be `null`) | – | – |
| `void clear()` | Clears all stored variables. | – | – | – |

## `StateTransaction`

```text
final class StateTransaction implements AutoCloseable
```

Transaktionale Änderung über mehrere `ModuleStateScopes`-Namespaces (`#1159`). Alle Schreibzugriffe werden journalisiert. `commit()` übernimmt sie endgültig, `rollback()` stellt jeden berührten Schlüssel in seinen Ausgangszustand zurück, auch wenn er vorher nicht existierte. Ohne Commit wird beim Schließen automatisch zurückgerollt, sodass eine Ausnahme im Skript-Schritt keinen halben Zustand hinterlässt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateTransaction(ModuleStateScopes scopes)` | Startet eine Transaktion über den angegebenen Speicher. | `scopes`: Ziel-Speicher | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String scope, String key, Object value)` | Schreibt einen Wert innerhalb der Transaktion. | `scope`: Namespace<br>`key`: Schlüssel<br>`value`: Wert (nicht `null`) | – | `IllegalStateException`: wenn die Transaktion bereits abgeschlossen ist |
| `void commit()` | Übernimmt alle Änderungen endgültig. | – | – | `IllegalStateException`: wenn die Transaktion bereits abgeschlossen ist |
| `void rollback()` | Stellt alle berührten Schlüssel in umgekehrter Reihenfolge wieder her. Ohne Wirkung nach Abschluss. | – | – | – |
| `void close()` | Macht eine nicht committete Transaktion rückgängig. | – | – | – |
| `boolean isOpen()` | Liefert, ob die Transaktion noch offen ist. | – | `true` vor Commit oder Rollback | – |

## `StreamingSaveReader`

```text
final class StreamingSaveReader implements AutoCloseable
```

Liest Spielstände von `StreamingSaveWriter` gezielt segmentweise (`#2251`): `open(Path)` liest nur den 16-Byte-Trailer und das TOC am Dateiende; `read(Segment)` liest und dekomprimiert danach ausschließlich das angeforderte Segment per positionsgenauem Kanal-Lesen — der Rest (z. B. ein 10-MB- `Segment#STATE`) wird weder gelesen noch dekomprimiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StreamingSaveReader open(Path file)` | Öffnet einen Spielstand und liest Trailer und TOC. | `file`: Datei | Reader (schließen!) | `IOException`: bei E/A-Fehlern oder beschädigtem Footer |
| `static StreamingSaveReader.SlotPreview readPreview(Path file)` | Liest Metadaten und Vorschaubild eines Slots, ohne andere Segmente anzufassen. | `file`: Datei | Vorschau | `IOException`: bei E/A-Fehlern, fehlenden Segmenten oder Prüfsummenfehlern |
| `Optional<StreamingSaveReader.TocEntry> entry(StreamingSaveReader.Segment segment)` | Liefert den TOC-Eintrag eines Segments. | `segment`: Segmentart | Eintrag, falls vorhanden | – |
| `Optional<byte[]> read(StreamingSaveReader.Segment segment)` | Liest genau ein Segment (Rohdaten, geprüft per CRC32C). | `segment`: Segmentart | Rohdaten, falls vorhanden | `IOException`: bei E/A-, Dekompressions- oder Prüfsummenfehlern |
| `void close()` | – | – | – | `IOException` |

## `StreamingSaveReader.Codec`

```text
static final enum StreamingSaveReader.Codec
```

Speicherform eines Segments.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORED` | Unverändert (z. B. bereits komprimiertes PNG). |
| `DEFLATE` | Deflate-komprimiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StreamingSaveReader.Codec[] values()` | – | – | – | – |
| `static StreamingSaveReader.Codec valueOf(String name)` | – | `name` | – | – |

## `StreamingSaveReader.Segment`

```text
static final enum StreamingSaveReader.Segment
```

Segmentart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `METADATA` | Slot-Metadaten. |
| `THUMBNAIL` | Vorschaubild (z. B. PNG). |
| `TIMELINE` | Timeline-/Verlaufsdaten. |
| `STATE` | Spielzustand. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StreamingSaveReader.Segment[] values()` | – | – | – | – |
| `static StreamingSaveReader.Segment valueOf(String name)` | – | `name` | – | – |

## `StreamingSaveReader.SlotPreview`

```text
static final record StreamingSaveReader.SlotPreview
```

Vorschau eines Slots.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `metadata` | `byte[]` | Metadaten-Rohbytes |
| `thumbnail` | `byte[]` | Vorschaubild-Rohbytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SlotPreview(byte[] metadata, byte[] thumbnail)` | – | `metadata`<br>`thumbnail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `byte[] metadata()` | – | – | – | – |
| `byte[] thumbnail()` | – | – | – | – |

## `StreamingSaveReader.TocEntry`

```text
static final record StreamingSaveReader.TocEntry
```

TOC-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segment` | `StreamingSaveReader.Segment` | Segmentart |
| `codec` | `StreamingSaveReader.Codec` | Speicherform |
| `offset` | `long` | Byte-Offset in der Datei |
| `storedLength` | `long` | gespeicherte Länge |
| `rawLength` | `long` | Rohlänge |
| `crc32c` | `int` | CRC32C der Rohdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TocEntry(StreamingSaveReader.Segment segment, StreamingSaveReader.Codec codec, long offset, long storedLength, long rawLength, int crc32c)` | – | `segment`<br>`codec`<br>`offset`<br>`storedLength`<br>`rawLength`<br>`crc32c` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StreamingSaveReader.Segment segment()` | – | – | – | – |
| `StreamingSaveReader.Codec codec()` | – | – | – | – |
| `long offset()` | – | – | – | – |
| `long storedLength()` | – | – | – | – |
| `long rawLength()` | – | – | – | – |
| `int crc32c()` | – | – | – | – |

## `StreamingSaveWriter`

```text
final class StreamingSaveWriter
```

Schreibt segmentierte Spielstände mit TOC-Footer (`#2251`) für `StreamingSaveReader`. Layout (Big-Endian): Header `"KSSV"` + Version (`u16`) + reserviert (`u16`); danach die Segmente einzeln (je nach `StreamingSaveReader.Codec` roh oder Deflate-komprimiert); danach das TOC mit `u32`-Anzahl und je Eintrag `u8` Segment, `u8` Codec, `i64` Offset, `i64` gespeicherte Länge, `i64` Rohlänge, `u32` CRC32C der Rohdaten; am Dateiende der 16-Byte-Trailer `i64` TOC-Offset, `i32` TOC-Länge, `"KSSF"`. Geschrieben wird atomar über eine `.tmp`-Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void write(Path target, List<StreamingSaveWriter.SegmentData> segments)` | Schreibt einen Spielstand. | `target`: Zieldatei<br>`segments`: Segmente (jede Segmentart höchstens einmal) | – | `IOException`: bei E/A-Fehlern |

## `StreamingSaveWriter.SegmentData`

```text
static final record StreamingSaveWriter.SegmentData
```

Zu schreibendes Segment.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segment` | `StreamingSaveReader.Segment` | Segmentart |
| `data` | `byte[]` | Rohdaten |
| `codec` | `StreamingSaveReader.Codec` | Speicherform |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SegmentData(StreamingSaveReader.Segment segment, byte[] data, StreamingSaveReader.Codec codec)` | Prüft die Komponenten. | `segment`<br>`data`<br>`codec` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StreamingSaveReader.Segment segment()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |
| `StreamingSaveReader.Codec codec()` | – | – | – | – |

## `StreamTamperException`

```text
final class StreamTamperException extends IOException
```

Manipulation eines `SegmentedAeadStream` erkannt (Truncation, Reordering, Bitfehler) (`#2242`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StreamTamperException(String message, long chunkIndex)` | Erzeugt die Ausnahme. | `message`: Beschreibung<br>`chunkIndex`: Chunk-Index oder `-1` für den Header | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long chunkIndex()` | Index des fehlerhaften Chunks. | – | Chunk-Index oder `-1` für den Header | – |

## `StringInternPoolSegment`

```text
final class StringInternPoolSegment
```

String table for binary saves (`#2253`): every distinct string is written once, the body refers to it by index. Layout: string count, each string with its length, reference count, each reference.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(List<String> strings)` | Encodes a string sequence with deduplication. | `strings`: keys and values in body order | segment bytes | – |
| `static List<String> decode(byte[] segment)` | Restores the sequence. | `segment`: bytes from `encode` | strings in body order; equal strings are the same instance | `IllegalArgumentException`: if the segment is damaged |

## `StructSchema`

```text
final record StructSchema
```

Versioniertes Schema eines `.vjava`-Structs oder -Enums (`#1039`). Der `fingerprint()` ist ein deterministischer FNV-1a-64-Hash über die kanonische Form (`KIND Name{feld:Typ;...}`) und hängt nur von Art, Name, Feldnamen, Feldtypen und deren Reihenfolge ab — nicht von der Versionsnummer. Damit fällt eine Strukturänderung ohne Versionssprung beim Laden auf. Für Enums sind die `fields()` die Varianten (Typ = Payload-Beschreibung, z. B. `""`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `StructSchema.Kind` | Art |
| `name` | `String` | Typname |
| `version` | `int` | Schema-Version (`>= 1`) |
| `fields` | `List<StructSchema.Field>` | Felder bzw. Varianten in Deklarationsreihenfolge (Namen eindeutig) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StructSchema(StructSchema.Kind kind, String name, int version, List<StructSchema.Field> fields)` | Validiert das Schema. | `kind`: Art<br>`name`: Typname<br>`version`: Version<br>`fields`: Felder | `IllegalArgumentException`: bei Version `< 1` oder doppelten Feldnamen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StructSchema struct(String name, int version, String... namesAndTypes)` | Kurzform für ein Struct-Schema aus `name, typ, name, typ, ...`. | `name`: Typname<br>`version`: Version<br>`namesAndTypes`: abwechselnd Feldname und Typ | Schema | `IllegalArgumentException`: bei ungerader Argumentzahl |
| `static StructSchema enumeration(String name, int version, String... variants)` | Kurzform für ein Enum-Schema. | `name`: Typname<br>`version`: Version<br>`variants`: Variantennamen | Schema | – |
| `List<String> fieldNames()` | Liefert die Feldnamen in Deklarationsreihenfolge. | – | Namen | – |
| `String canonicalForm()` | Liefert die kanonische Form, über die der Fingerprint gebildet wird. | – | z. B. `STRUCT Player{name:String;hp:Int;}` | – |
| `String fingerprint()` | Liefert den deterministischen Schema-Fingerprint (FNV-1a 64 über `canonicalForm()`). | – | 16-stelliger Hex-String | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StructSchema.Kind kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `List<StructSchema.Field> fields()` | – | – | – | – |

## `StructSchema.Field`

```text
static final record StructSchema.Field
```

Feld (bzw. Enum-Variante).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `type` | `String` | Typbeschreibung (z. B. `Int`, `String`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Field(String name, String type)` | Validiert das Feld. | `name`: Name<br>`type`: Typbeschreibung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |

## `StructSchema.Kind`

```text
static final enum StructSchema.Kind
```

Art des Schemas.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STRUCT` | Struct/Record mit benannten Feldern. |
| `ENUM` | Enum mit Varianten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StructSchema.Kind[] values()` | – | – | – | – |
| `static StructSchema.Kind valueOf(String name)` | – | `name` | – | – |

## `StructSchemaRegistry`

```text
final class StructSchemaRegistry
```

Schema-Versionierung &amp; Migrations-Hooks für `.vjava`-Structs und -Enums (`#1039`). `toJson(List)` verankert für jeden vorkommenden Typ Version und deterministischen Fingerprint (`StructSchema#fingerprint()`) samt Feldliste im Savegame. `fromJson(String)` vergleicht beim Laden die gespeicherten Schemata mit den aktuell registrierten: Ist die gespeicherte Version älter, wird jede Instanz über die Kette der @Migrate(from, to)-Hooks in die aktuelle Version überführt. Danach muss jede Instanz exakt die Felder des aktuellen Schemas besitzen (bzw. eine gültige Enum-Variante) — sonst schlägt das Laden fehl, statt still Daten zu verlieren. Eine geänderte Struktur ohne Versionssprung (gleiche Version, anderer Fingerprint) wird ebenfalls abgelehnt. Feldwerte werden typerhaltend über `SaveValueCodec` kodiert. Enum-Instanzen tragen ihre Variante im Feld `VARIANT_FIELD`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT` | `String` | `"KSCHEMA1"` | Formatkennung im JSON. |
| `VARIANT_FIELD` | `String` | `"$variant"` | Feldname der Variante in Enum-Instanzen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StructSchemaRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StructSchemaRegistry register(StructSchema schema)` | Registriert das aktuelle Schema eines Typs (ersetzt ein früheres). | `schema`: Schema | diese Registry | – |
| `StructSchema schema(String type)` | Liefert das aktuelle Schema eines Typs. | `type`: Typname | Schema oder `null` | – |
| `StructSchemaRegistry migration(String type, int from, int to, UnaryOperator<Map<String, Object>> converter)` | Registriert einen Migrations-Hook programmatisch. | `type`: Typname<br>`from`: Quellversion<br>`to`: Zielversion (`> from`)<br>`converter`: Konverter (erhält eine veränderbare Feldkopie) | diese Registry | `IllegalArgumentException`: bei `to <= from` oder doppeltem Hook |
| `StructSchemaRegistry registerMigrations(Object holder)` | Registriert alle `Migrate`-annotierten Methoden eines Hook-Objekts. | `holder`: Objekt mit Methoden `Map<String, Object> m(Map<String, Object>)` | diese Registry | `IllegalArgumentException`: bei falscher Signatur |
| `String toJson(List<StructSchemaRegistry.Instance> instances)` | Kodiert Instanzen samt Schema-Tabelle (Version, Fingerprint, Felder je Typ) als JSON. | `instances`: Instanzen registrierter Typen | JSON-Text | `IllegalArgumentException`: bei unregistriertem Typ oder Instanz, die nicht zum Schema passt |
| `List<StructSchemaRegistry.Instance> fromJson(String json)` | Lädt Instanzen und migriert sie in die aktuell registrierten Schema-Versionen. | `json`: JSON aus `toJson(List)` | Instanzen im aktuellen Schema (Reihenfolge erhalten) | `SchemaMigrationException`: bei fehlendem Hook, Downgrade, Fingerprint-Konflikt oder verlustbehafteter Migration |

## `StructSchemaRegistry.Instance`

```text
static final record StructSchemaRegistry.Instance
```

Instanz eines Structs/Enums.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `String` | Typname |
| `fields` | `Map<String, Object>` | Feldwerte (Enums: nur `VARIANT_FIELD`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Instance(String type, Map<String, Object> fields)` | Kopiert die Felder unter Erhalt der Reihenfolge. | `type`: Typname<br>`fields`: Feldwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String type()` | – | – | – | – |
| `Map<String, Object> fields()` | – | – | – | – |

## `StructSchemaRegistry.SchemaMigrationException`

```text
static final class StructSchemaRegistry.SchemaMigrationException extends IllegalStateException
```

Fehler beim Laden/Migrieren versionierter Instanzen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchemaMigrationException(String message)` | Erzeugt die Ausnahme. | `message`: Meldung | – |

## `SubByteHuffmanEventEncoder`

```text
final class SubByteHuffmanEventEncoder
```

Huffman coding for replay events of tick delta and key code, so that frequent events take less than a byte (`#2354`). The stream starts with the event count and the code table.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(List<SubByteHuffmanEventEncoder.Event> events)` | Packs events. Each byte of the varint form of the events is Huffman coded. | `events`: events | packed stream | – |
| `static List<SubByteHuffmanEventEncoder.Event> decode(byte[] data)` | Unpacks events. | `data`: stream from `encode` | events | `IllegalArgumentException`: if the stream is damaged |

## `SubByteHuffmanEventEncoder.Event`

```text
static final record SubByteHuffmanEventEncoder.Event
```

One input event.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tickDelta` | `int` | ticks since the previous event, not negative |
| `keyCode` | `int` | key, not negative |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(int tickDelta, int keyCode)` | – | `tickDelta`<br>`keyCode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int tickDelta()` | – | – | – | – |
| `int keyCode()` | – | – | – | – |

## `SyncConflictDryRunSimulator`

```text
final class SyncConflictDryRunSimulator
```

Three-way comparison of two save directories that only reads (`#2279`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SyncConflictDryRunSimulator.Report simulate(CloudSyncManifest.ManifestDocument base, Path local, Path remote)` | Simulates a sync. | `base`: manifest of the last common state<br>`local`: local save directory<br>`remote`: directory holding the other side | what a sync would do; a deletion counts as a change | `IOException`: on read errors |

## `SyncConflictDryRunSimulator.Report`

```text
static final record SyncConflictDryRunSimulator.Report
```

Audit result; paths are sorted.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `takeLocal` | `List<String>` | changed only locally |
| `takeRemote` | `List<String>` | changed only remotely |
| `same` | `List<String>` | changed on both sides in the same way |
| `conflicts` | `List<String>` | changed on both sides differently |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<String> takeLocal, List<String> takeRemote, List<String> same, List<String> conflicts)` | – | `takeLocal`<br>`takeRemote`<br>`same`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> takeLocal()` | – | – | – | – |
| `List<String> takeRemote()` | – | – | – | – |
| `List<String> same()` | – | – | – | – |
| `List<String> conflicts()` | – | – | – | – |

## `TamperEvidenceReceiptChain`

```text
final class TamperEvidenceReceiptChain
```

Hash chain over local checkpoints: every receipt includes the one before (`#2333`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TamperEvidenceReceiptChain()` | Creates an empty chain. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TamperEvidenceReceiptChain.Receipt append(byte[] save)` | Appends a checkpoint. | `save`: bytes of the checkpoint | receipt; keep the newest one elsewhere to detect a rewritten or shortened chain | – |
| `List<TamperEvidenceReceiptChain.Receipt> receipts()` | All links. | – | copy | – |
| `static boolean verify(List<TamperEvidenceReceiptChain.Receipt> chain, ContentHash head)` | Checks a stored chain. | `chain`: links in order<br>`head`: expected newest hash | `true` if nothing was inserted, removed or changed | – |

## `TamperEvidenceReceiptChain.Receipt`

```text
static final record TamperEvidenceReceiptChain.Receipt
```

One link.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `long` | position, from 0 |
| `saveHash` | `ContentHash` | hash of the checkpoint |
| `hash` | `ContentHash` | hash over previous link, position and checkpoint |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Receipt(long index, ContentHash saveHash, ContentHash hash)` | – | `index`<br>`saveHash`<br>`hash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long index()` | – | – | – | – |
| `ContentHash saveHash()` | – | – | – | – |
| `ContentHash hash()` | – | – | – | – |

## `ThreeWayMergeEngine`

```text
final class ThreeWayMergeEngine
```

Deterministischer Drei-Wege-Merge-Resolver für Save-DAGs zweier Geräte (`#2225`). Die Basis ist der niedrigste gemeinsame Vorfahr (`LCA`) beider Köpfe im `MerkleTimelineDag`. Je Feld gilt: nur eine Seite geändert → diese Seite; beide identisch geändert → dieser Wert; echter Konflikt → die kausal neuere Seite laut `VectorClock`; sind die Uhren nebenläufig, wird verlustarm und symmetrisch kombiniert (Boolean-ODER, numerisches Maximum, sonst größerer Wert in natürlicher/lexikografischer Ordnung, vorhandener Wert schlägt Löschung). Das Ergebnis ist unabhängig davon, welches Gerät den Merge ausführt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThreeWayMergeEngine()` | Erzeugt einen zustandslosen Merge-Resolver. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ThreeWayMergeEngine.MergeResult merge(MerkleTimelineDag dag, ContentHash localHead, VectorClock localClock, ContentHash remoteHead, VectorClock remoteClock, String mergingDevice)` | Führt zwei Köpfe desselben (ggf. per `MerkleTimelineDag#importFrom` vereinigten) DAGs zusammen und speichert bei echter Divergenz einen Merge-Knoten mit beiden Eltern. | `dag`: DAG mit beiden Historien<br>`localHead`: lokaler Kopf<br>`localClock`: lokale Vektoruhr<br>`remoteHead`: entfernter Kopf<br>`remoteClock`: entfernte Vektoruhr<br>`mergingDevice`: Gerät, das den Merge ausführt (Uhr wird dafür erhöht) | Merge-Ergebnis | – |
| `ThreeWayMergeEngine.FieldMerge mergeFields(Map<String, ?> base, Map<String, ?> local, Map<String, ?> remote, VectorClock localClock, VectorClock remoteClock)` | Feldweiser Drei-Wege-Merge zweier Zustände gegen eine gemeinsame Basis. | `base`: LCA-Zustand<br>`local`: lokaler Zustand<br>`remote`: entfernter Zustand<br>`localClock`: lokale Vektoruhr<br>`remoteClock`: entfernte Vektoruhr | zusammengeführter Zustand und Konfliktprotokoll | – |
| `List<ThreeWayMergeEngine.FieldDecision> mergePersistent(PersistentAccess base, PersistentAccess local, PersistentAccess remote, VectorClock localClock, VectorClock remoteClock, PersistentAccess target)` | Führt die `PersistentAccess`-Daten zweier Geräte verlustfrei in `target` zusammen: Freischaltungen (CGs, Tracks, Endings, Achievements) und gelesene Zeilen werden vereinigt, Variablen feldweise per `mergeFields` gegen `base` gemergt. Variablen und gelesene Zeilen lassen sich nur für `PersistentState` und `SimplePersistentAccess` aufzählen; für andere Implementierungen werden nur die Freischalt-Mengen übernommen. | `base`: gemeinsamer Vorgängerstand (oder `null`)<br>`local`: lokale Daten<br>`remote`: entfernte Daten<br>`localClock`: lokale Vektoruhr<br>`remoteClock`: entfernte Vektoruhr<br>`target`: Ziel (darf `local` sein) | Konfliktprotokoll der Variablen | – |

## `ThreeWayMergeEngine.FieldDecision`

```text
static final record ThreeWayMergeEngine.FieldDecision
```

Entscheidung für ein konfliktbehaftetes Feld.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `String` | Feldname |
| `resolution` | `ThreeWayMergeEngine.Resolution` | Auflösungsregel |
| `value` | `Object` | Ergebniswert (`null`, wenn das Feld entfällt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldDecision(String key, ThreeWayMergeEngine.Resolution resolution, Object value)` | – | `key`<br>`resolution`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String key()` | – | – | – | – |
| `ThreeWayMergeEngine.Resolution resolution()` | – | – | – | – |
| `Object value()` | – | – | – | – |

## `ThreeWayMergeEngine.FieldMerge`

```text
static final record ThreeWayMergeEngine.FieldMerge
```

Ergebnis eines feldweisen Merges.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `state` | `Map<String, Object>` | zusammengeführter Zustand (sortiert) |
| `conflicts` | `List<ThreeWayMergeEngine.FieldDecision>` | echte Konflikte samt Auflösung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldMerge(Map<String, Object> state, List<ThreeWayMergeEngine.FieldDecision> conflicts)` | – | `state`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> state()` | – | – | – | – |
| `List<ThreeWayMergeEngine.FieldDecision> conflicts()` | – | – | – | – |

## `ThreeWayMergeEngine.MergeResult`

```text
static final record ThreeWayMergeEngine.MergeResult
```

Ergebnis eines DAG-Merges.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `head` | `ContentHash` | neuer Kopf (Merge-Knoten oder Fast-Forward-Ziel) |
| `base` | `Optional<ContentHash>` | verwendete LCA-Basis, falls vorhanden |
| `state` | `Map<String, Object>` | zusammengeführter Zustand |
| `clock` | `VectorClock` | zusammengeführte Vektoruhr |
| `conflicts` | `List<ThreeWayMergeEngine.FieldDecision>` | echte Konflikte samt Auflösung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MergeResult(ContentHash head, Optional<ContentHash> base, Map<String, Object> state, VectorClock clock, List<ThreeWayMergeEngine.FieldDecision> conflicts)` | – | `head`<br>`base`<br>`state`<br>`clock`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ContentHash head()` | – | – | – | – |
| `Optional<ContentHash> base()` | – | – | – | – |
| `Map<String, Object> state()` | – | – | – | – |
| `VectorClock clock()` | – | – | – | – |
| `List<ThreeWayMergeEngine.FieldDecision> conflicts()` | – | – | – | – |

## `ThreeWayMergeEngine.Resolution`

```text
static final enum ThreeWayMergeEngine.Resolution
```

Wie ein einzelnes Feld aufgelöst wurde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCAL` | Nur lokal geändert. |
| `REMOTE` | Nur remote geändert. |
| `SAME` | Beide Seiten identisch geändert oder unverändert. |
| `CLOCK_LOCAL` | Konflikt, lokale Uhr ist kausal neuer. |
| `CLOCK_REMOTE` | Konflikt, Remote-Uhr ist kausal neuer. |
| `COMBINED` | Konflikt bei nebenläufigen Uhren, deterministisch kombiniert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ThreeWayMergeEngine.Resolution[] values()` | – | – | – | – |
| `static ThreeWayMergeEngine.Resolution valueOf(String name)` | – | `name` | – | – |

## `TimelineGarbageCollector`

```text
final class TimelineGarbageCollector
```

Mark-and-Sweep-Bereinigung des `MerkleTimelineDag` mit Pinning (`#2233`). Wurzeln der Markierungsphase sind alle angepinnten Knoten (Story-Anker, Enden, benannte Saves, Bookmarks, aktive Köpfe) sowie optionale Zusatzwurzeln (z. B. `ConflictQuarantineStore#pinnedNodes()`). Markiert wird jeweils der komplette Merkle-Subtree, also alle Vorfahren, da die Knoten-ID eines Checkpoints über seine Eltern gebildet wird. Alle übrigen Knoten (verworfene Auto-Abzweige) und deren nicht mehr referenzierte Payloads werden entfernt. Die Bereinigung läuft atomar unter dem Monitor des DAGs.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineGarbageCollector()` | Erzeugt einen Collector ohne Pins. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineGarbageCollector pin(ContentHash node, TimelineGarbageCollector.PinKind kind, String name)` | Pinnt einen Knoten; ein vorhandener Pin gleicher Art und gleichen Namens wird ersetzt. | `node`: Knoten-ID<br>`kind`: Pin-Art<br>`name`: Name | dieser Collector | – |
| `boolean unpin(TimelineGarbageCollector.PinKind kind, String name)` | Entfernt einen Pin. | `kind`: Pin-Art<br>`name`: Name | `true`, wenn der Pin existierte | – |
| `List<TimelineGarbageCollector.Pin> pins()` | Liefert alle Pins in Anlegereihenfolge. | – | unveränderliche Pin-Liste | – |
| `Set<ContentHash> mark(MerkleTimelineDag dag, Collection<ContentHash> extraRoots)` | Markierungsphase: alle Knoten der gepinnten Merkle-Subtrees. | `dag`: DAG<br>`extraRoots`: zusätzliche Wurzeln | markierte Knoten | `IllegalStateException`: wenn ein Pin auf einen unbekannten Knoten zeigt |
| `TimelineGarbageCollector.GcReport collect(MerkleTimelineDag dag)` | Führt Mark-and-Sweep ohne Zusatzwurzeln aus. | `dag`: DAG | Bericht | – |
| `TimelineGarbageCollector.GcReport collect(MerkleTimelineDag dag, Collection<ContentHash> extraRoots)` | Führt Mark-and-Sweep aus: entfernt alle Knoten außerhalb der gepinnten Subtrees. | `dag`: DAG<br>`extraRoots`: zusätzliche Wurzeln (z. B. Quarantäne-Äste) | Bericht | – |

## `TimelineGarbageCollector.GcReport`

```text
static final record TimelineGarbageCollector.GcReport
```

Ergebnis eines Bereinigungslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `markedNodes` | `int` | Anzahl markierter (behaltener) Knoten |
| `sweptNodes` | `int` | Anzahl entfernter Knoten |
| `sweptPayloads` | `int` | Anzahl entfernter Payloads |
| `swept` | `Set<ContentHash>` | IDs der entfernten Knoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GcReport(int markedNodes, int sweptNodes, int sweptPayloads, Set<ContentHash> swept)` | Kopiert die Menge entfernter Knoten. | `markedNodes`: markierte Knoten<br>`sweptNodes`: entfernte Knoten<br>`sweptPayloads`: entfernte Payloads<br>`swept`: entfernte Knoten-IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int markedNodes()` | – | – | – | – |
| `int sweptNodes()` | – | – | – | – |
| `int sweptPayloads()` | – | – | – | – |
| `Set<ContentHash> swept()` | – | – | – | – |

## `TimelineGarbageCollector.Pin`

```text
static final record TimelineGarbageCollector.Pin
```

Angepinnter Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `node` | `ContentHash` | Knoten-ID |
| `kind` | `TimelineGarbageCollector.PinKind` | Pin-Art |
| `name` | `String` | eindeutiger Name innerhalb der Pin-Art |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pin(ContentHash node, TimelineGarbageCollector.PinKind kind, String name)` | Validiert den Pin. | `node`: Knoten-ID<br>`kind`: Pin-Art<br>`name`: Name | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ContentHash node()` | – | – | – | – |
| `TimelineGarbageCollector.PinKind kind()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `TimelineGarbageCollector.PinKind`

```text
static final enum TimelineGarbageCollector.PinKind
```

Art eines Pins.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORY_ANCHOR` | Story-Anker (z. B. Kapitelbeginn). |
| `ENDING` | Erreichtes Ende. |
| `NAMED_SAVE` | Benannter, manueller Spielstand. |
| `BOOKMARK` | Lesezeichen. |
| `HEAD` | Aktiver Timeline-Kopf. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineGarbageCollector.PinKind[] values()` | – | – | – | – |
| `static TimelineGarbageCollector.PinKind valueOf(String name)` | – | `name` | – | – |

## `TimelineMergeAnchor`

```text
final class TimelineMergeAnchor
```

Joins two played routes in one node with both as parents and checks flags along its history (`#2315`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineNode merge(MerkleTimelineDag dag, ContentHash routeA, ContentHash routeB, String label)` | Commits the merge node. | `dag`: timeline<br>`routeA`: end of the first route<br>`routeB`: end of the second route<br>`label`: description | merge node; its state holds the variables of A, overwritten by those of B | – |
| `static boolean allSet(MerkleTimelineDag dag, ContentHash node, String... flags)` | Tests whether every flag was true somewhere among the node and its ancestors. | `dag`: timeline<br>`node`: node, for example the merge anchor<br>`flags`: boolean variables | `true` if all were set | – |

## `TimelineNode`

```text
final record TimelineNode
```

Unveränderlicher, inhaltsadressierter Story-Checkpoint im `MerkleTimelineDag` (`#2224`). Die Knoten-ID ist der `BLAKE3`-Hash über Payload-Hash, Eltern-Links (in gegebener Reihenfolge) und die Choice-Edge-Metadaten. Zwei Knoten mit identischem Inhalt und identischer Herkunft sind daher derselbe Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `ContentHash` | Inhaltsadresse des Knotens |
| `payloadHash` | `ContentHash` | Inhaltsadresse des Spielzustands-Payloads |
| `parents` | `List<ContentHash>` | Eltern-Knoten (leer für die Wurzel, zwei oder mehr für Merges) |
| `edge` | `TimelineNode.ChoiceEdge` | Choice-Kante, über die der Knoten erreicht wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineNode(ContentHash id, ContentHash payloadHash, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)` | Validiert und kopiert die Eltern-Liste. | `id`: Inhaltsadresse des Knotens<br>`payloadHash`: Inhaltsadresse des Payloads<br>`parents`: Eltern-Knoten<br>`edge`: Choice-Kante | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineNode create(ContentHash payloadHash, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)` | Erzeugt einen Knoten und berechnet dessen Inhaltsadresse. | `payloadHash`: Payload-Hash<br>`parents`: Eltern-Knoten<br>`edge`: Choice-Kante | neuer Knoten | – |
| `static ContentHash computeId(ContentHash payloadHash, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)` | Berechnet die kanonische Knoten-ID. | `payloadHash`: Payload-Hash<br>`parents`: Eltern-Knoten<br>`edge`: Choice-Kante | BLAKE3-Inhaltsadresse | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ContentHash id()` | – | – | – | – |
| `ContentHash payloadHash()` | – | – | – | – |
| `List<ContentHash> parents()` | – | – | – | – |
| `TimelineNode.ChoiceEdge edge()` | – | – | – | – |

## `TimelineNode.ChoiceEdge`

```text
static final record TimelineNode.ChoiceEdge
```

Metadaten der Auswahl-Kante, über die ein Checkpoint erreicht wurde.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `choiceId` | `String` | ID des Auswahlmenüs (leer, wenn keine Auswahl) |
| `optionIndex` | `int` | gewählter Index (`-1`, wenn keine Auswahl) |
| `label` | `String` | freie Beschreibung (z. B. Label/Kapitel) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChoiceEdge(String choiceId, int optionIndex, String label)` | Validiert die Kante. | `choiceId`: ID des Auswahlmenüs<br>`optionIndex`: gewählter Index<br>`label`: Beschreibung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineNode.ChoiceEdge none(String label)` | Kante ohne Auswahl (Wurzel, linearer Fortschritt oder Merge). | `label`: Beschreibung | Kante ohne Auswahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String choiceId()` | – | – | – | – |
| `int optionIndex()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `TimelineSubtreeExporter`

```text
final class TimelineSubtreeExporter
```

Packs one branch with its whole history and attachments (thumbnails, schema manifests) into a `.vtree` file (`#2266`). The file ends with its BLAKE3 hash.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] export(MerkleTimelineDag dag, ContentHash tip, Map<String, byte[]> attachments)` | Exports a node and its ancestors. | `dag`: timeline<br>`tip`: end of the branch<br>`attachments`: extra files by name | `.vtree` bytes | – |
| `static TimelineSubtreeExporter.Imported importInto(MerkleTimelineDag dag, byte[] data)` | Imports into a timeline, which may be empty. | `dag`: target<br>`data`: `.vtree` bytes | tip and attachments | `IOException`: if damaged |

## `TimelineSubtreeExporter.Imported`

```text
static final record TimelineSubtreeExporter.Imported
```

Result of an import.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tip` | `ContentHash` | exported node |
| `attachments` | `Map<String, byte[]>` | attachments by name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Imported(ContentHash tip, Map<String, byte[]> attachments)` | – | `tip`<br>`attachments` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ContentHash tip()` | – | – | – | – |
| `Map<String, byte[]> attachments()` | – | – | – | – |

## `TimelineUndoRedoStack`

```text
final class TimelineUndoRedoStack
```

Remembers where jumps came from so that the player can go back and forward; moves the head only (`#2270`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineUndoRedoStack(BranchingTimelineStore timeline)` | Wraps a timeline. | `timeline`: store | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<String, Object> jump(ContentHash node)` | Jumps to a node and forgets the forward history. | `node`: target | state there | – |
| `Optional<Map<String, Object>> back()` | Returns to where the last jump started. | – | state there, empty if there is no earlier jump | – |
| `Optional<Map<String, Object>> forward()` | Undoes `back`. | – | state there, empty if there is nothing ahead | – |

## `TransactionalBatchCommitObserver`

```text
final class TransactionalBatchCommitObserver
```

Tells listeners about a state change only after it is safely on disk (`#2309`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransactionalBatchCommitObserver()` | Creates an observer without listeners. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Runnable listener)` | Adds a UI, audio or achievement listener. | `listener`: callback | – | – |
| `void commit(TransactionalBatchCommitObserver.Persist persist)` | Persists a batch and then notifies. | `persist`: write including `fsync` | – | `IOException`: from `persist`; no listener runs then |

## `TransactionalBatchCommitObserver.Persist`

```text
static interface TransactionalBatchCommitObserver.Persist
```

Writes and forces a batch to disk.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void run()` | Returns only when the data is durable. | – | – | `IOException`: if writing or syncing fails |

## `TranslationEntry`

```text
final record TranslationEntry
```

AST-free immutable translation entry representing a single dialogue line or UI string mapping.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | optional block or line identifier (e.g., `"start_5"`, `"strings"`, or `null`) |
| `sourceText` | `String` | original source language text (nullable if ID-only override) |
| `translatedText` | `String` | target translated text (nullable or empty when untranslated) |
| `context` | `String` | optional context such as speaker ID or source location (nullable) |
| `lineNumber` | `int` | 1-based source line number (`0` if unspecified) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationEntry(String id, String sourceText, String translatedText, String context, int lineNumber)` | Validates that `lineNumber` is non-negative. | `id`<br>`sourceText`<br>`translatedText`<br>`context`<br>`lineNumber` | `IllegalArgumentException`: if `lineNumber` is negative |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String sourceText()` | – | – | – | – |
| `String translatedText()` | – | – | – | – |
| `String context()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `TranslationMemory`

```text
final class TranslationMemory
```

In-memory Translation Memory storing source-to-translation pairs with exact 100% lookup and normalized Levenshtein fuzzy matching for minor script edits.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FUZZY_THRESHOLD` | `double` | `0.75` | Default normalized similarity threshold above which a match is emitted as `fuzzy`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationMemory()` | Creates a `TranslationMemory` with `DEFAULT_FUZZY_THRESHOLD`. | – | – |
| `TranslationMemory(double fuzzyThreshold)` | Creates a `TranslationMemory` with an explicit fuzzy similarity threshold. | `fuzzyThreshold`: minimum normalized similarity in `(0.0, 1.0]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void learn(String source, String translation)` | Learns or updates a source-to-translation mapping in memory. | `source`: source dialogue or UI text (must not be `null`)<br>`translation`: translated text (must not be `null`) | – | – |
| `Optional<TranslationMemory.MatchResult> match(String source)` | Looks up an exact 100% match or the highest-scoring fuzzy match exceeding the threshold. | `source`: query source string (nullable) | matching `MatchResult` or `Optional#empty()` if none meets threshold | – |
| `int size()` | Returns the number of learned source-to-translation entries. | – | number of stored entries | – |
| `void clear()` | Clears all stored translation memory entries. | – | – | – |

## `TranslationMemory.MatchResult`

```text
static final record TranslationMemory.MatchResult
```

Matched translation lookup result.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceText` | `String` | original stored source string |
| `translatedText` | `String` | stored translation string |
| `similarity` | `double` | similarity score in `[0.0, 1.0]` (`1.0` for exact match) |
| `fuzzy` | `boolean` | `true` if matched heuristically rather than exact 100% |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MatchResult(String sourceText, String translatedText, double similarity, boolean fuzzy)` | – | `sourceText`<br>`translatedText`<br>`similarity`<br>`fuzzy` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceText()` | – | – | – | – |
| `String translatedText()` | – | – | – | – |
| `double similarity()` | – | – | – | – |
| `boolean fuzzy()` | – | – | – | – |

## `TypedStateStore`

```text
final class TypedStateStore
```

Typsicherer State-Speicher (`#1106`): Werte werden nur über `StateKey`-Handles geschrieben und gelesen. Der Rückgabetyp von `get(StateKey)` folgt dem Handle, ein falscher Typ wird daher bereits beim Kompilieren abgelehnt. Persistenz erfolgt über den `StateCodecRegistry`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypedStateStore(StateCodecRegistry codecs)` | Erstellt einen leeren Speicher. | `codecs`: Codec-Registry für Persistenz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> void put(StateKey<T> key, T value)` | Schreibt einen Wert unter einem Handle. | `key`: Handle<br>`value`: Wert (nicht `null`) | – | `IllegalStateException`: wenn der Name bereits mit einem anderen Typ belegt ist |
| `<T> Optional<T> find(StateKey<T> key)` | Liest einen Wert, falls vorhanden. | `key`: Handle | Wert oder leer | `ClassCastException`: wenn der gespeicherte Wert nicht dem Typ des Handles entspricht |
| `<T> T get(StateKey<T> key)` | Liest einen Wert, der vorhanden sein muss. | `key`: Handle | Wert | `NoSuchElementException`: wenn kein Wert gespeichert ist |
| `boolean remove(StateKey<?> key)` | Entfernt einen Wert. | `key`: Handle | `true`, wenn ein Wert entfernt wurde | – |
| `Map<String, Object> snapshot()` | Liefert eine unveränderliche Momentaufnahme aller Werte, sortiert nach Schlüsselname. | – | Schlüsselname auf Wert | – |
| `<T> byte[] encode(StateKey<T> key)` | Kodiert den Wert eines Handles mit dem Codec seines Typs. | `key`: Handle | kodierte Bytes | – |
| `<T> void restore(StateKey<T> key, byte[] data)` | Dekodiert Bytes und schreibt das Ergebnis unter dem Handle. | `key`: Handle<br>`data`: kodierte Bytes | – | – |

## `UiBindingTransaction`

```text
final class UiBindingTransaction
```

Transaktionales Settings-Binding mit Display-Rollback (`#1845`). Formularänderungen werden zunächst nur gesammelt (`set(String, Object)`); `apply(long)` übergibt sie als atomaren Diff-Patch an den Anwender, `discard()` verwirft sie. Berührt ein Patch einen Grafikschlüssel (z. B. Auflösung, Vollbild), startet ein Bestätigungstimer von exakt `CONFIRM_TIMEOUT_NANOS` ns: Ohne `confirm()` stellt `update(long)` ab genau diesem Zeitpunkt den Vorzustand der Grafikschlüssel wieder her (übrige Einstellungen des Patches bleiben gültig). Die Zeit wird als monotone Nanosekunde übergeben, damit die 15,0-s-Grenze ohne Rundungsfehler gilt. Die Klasse ist nicht threadsicher (UI-Thread).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONFIRM_TIMEOUT_NANOS` | `long` | `15000000000` | Bestätigungsfrist für Grafikwechsel: 15,0 s. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiBindingTransaction(Map<String, ?> initial, Set<String> displayKeys, Consumer<UiBindingTransaction.DiffPatch> applier)` | Erzeugt eine Transaktion. | `initial`: aktuell gültige Einstellungen<br>`displayKeys`: Schlüssel, deren Änderung eine Bestätigung verlangt<br>`applier`: wendet Patches an (Anwenden und Rollback) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String key, Object value)` | Sammelt eine Formularänderung (ohne sie anzuwenden). | `key`: Einstellungsschlüssel<br>`value`: neuer Wert | – | – |
| `Object get(String key)` | Liefert den Wert inklusive ungespeicherter Änderung. | `key`: Schlüssel | Formularwert | – |
| `UiBindingTransaction.DiffPatch pendingPatch()` | Liefert den ausstehenden Diff-Patch. | – | Patch der gesammelten Änderungen | – |
| `UiBindingTransaction.DiffPatch apply(long nowNanos)` | Wendet alle gesammelten Änderungen atomar an; Grafikänderungen starten den Bestätigungstimer. | `nowNanos`: aktuelle monotone Zeit in ns | angewendeter Patch | – |
| `void discard()` | Verwirft alle gesammelten, noch nicht angewendeten Änderungen. | – | – | – |
| `boolean confirm()` | Bestätigt einen ausstehenden Grafikwechsel. | – | `true`, wenn eine Bestätigung ausstand | – |
| `boolean update(long nowNanos)` | Prüft den Bestätigungstimer; ab exakt `CONFIRM_TIMEOUT_NANOS` nach dem Anwenden wird der Vorzustand der Grafikschlüssel wiederhergestellt. | `nowNanos`: aktuelle monotone Zeit in ns | `true`, wenn in diesem Aufruf zurückgerollt wurde | – |
| `long remainingNanos(long nowNanos)` | Liefert die verbleibende Bestätigungszeit. | `nowNanos`: aktuelle monotone Zeit in ns | verbleibende ns (0 ohne ausstehende Bestätigung) | – |
| `UiBindingTransaction.Phase phase()` | Liefert den aktuellen Zustand der Transaktion. | – | Phase | – |
| `Map<String, Object> committedValues()` | Liefert die aktuell gültigen (angewendeten) Einstellungen. | – | unveränderliche Kopie | – |
| `Set<String> displayKeys()` | Liefert die Grafikschlüssel mit Bestätigungspflicht. | – | Schlüsselmenge | – |

## `UiBindingTransaction.DiffPatch`

```text
static final record UiBindingTransaction.DiffPatch
```

Atomarer Diff-Patch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `before` | `Map<String, Object>` | alte Werte der geänderten Schlüssel |
| `after` | `Map<String, Object>` | neue Werte der geänderten Schlüssel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiffPatch(Map<String, Object> before, Map<String, Object> after)` | Erzeugt unveränderliche Kopien. | `before`: alte Werte<br>`after`: neue Werte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isEmpty()` | Prüft, ob der Patch leer ist. | – | `true` ohne Änderungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> before()` | – | – | – | – |
| `Map<String, Object> after()` | – | – | – | – |

## `UiBindingTransaction.Phase`

```text
static final enum UiBindingTransaction.Phase
```

Zustand der Transaktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLEAN` | Keine ungespeicherten Änderungen. |
| `EDITING` | Formularänderungen gesammelt, noch nicht angewendet. |
| `AWAITING_CONFIRMATION` | Grafikwechsel angewendet, Bestätigung ausstehend. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiBindingTransaction.Phase[] values()` | – | – | – | – |
| `static UiBindingTransaction.Phase valueOf(String name)` | – | `name` | – | – |

## `UiSignal`

```text
final class UiSignal extends SignalNode
```

Beschreibbares Quell-Signal (`#1824`). Setzen eines gleichen Wertes ist ein No-Op; jede echte Änderung markiert nur die direkten Abhängigen als schmutzig und wird allokationsfrei propagiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDouble(double newValue)` | Setzt einen numerischen Wert. | `newValue`: Wert | – | – |
| `void setValue(Object newValue)` | Setzt einen Objektwert; `Number` und `Boolean` liefern zusätzlich einen numerischen Wert (`true = 1`), alle anderen Objekte `NaN`. | `newValue`: Wert oder `null` | – | – |

## `UiViewStateSerializer`

```text
final class UiViewStateSerializer
```

Ansichtszustand der Oberfläche je Spielerprofil (`#1925`): Rollpositionen, offene Baumknoten, Sortierspalten, Splitter und Filter. Er liegt in `ui-viewstate.json` neben, aber getrennt von den Spielständen und wird nach jeder Änderung beim `flush()` geschrieben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiViewStateSerializer(Path savesDir, String profile)` | Lädt den Zustand eines Profils; eine fehlende oder beschädigte Datei ergibt einen leeren Zustand. | `savesDir`: Speicherordner<br>`profile`: Profilname, leer oder `null` für das Standardprofil | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(String key, String value)` | Merkt einen Wert, etwa den gewählten Filter. | `key`: Schlüssel, z. B. `codex.filter`<br>`value`: Wert, `null` entfernt | – | – |
| `String get(String key, String fallback)` | Liest einen Wert. | `key`: Schlüssel<br>`fallback`: Ersatz | Wert oder Ersatz | – |
| `void putNumber(String key, float value)` | Merkt eine Zahl (Rollposition, Splitter-Anteil). | `key`: Schlüssel<br>`value`: Wert | – | – |
| `float getNumber(String key, float fallback)` | Liest eine Zahl. | `key`: Schlüssel<br>`fallback`: Ersatz | Wert oder Ersatz | – |
| `void putSet(String key, Collection<String> entries)` | Merkt eine Menge, etwa die offenen Baumknoten. | `key`: Schlüssel<br>`entries`: Einträge ohne Zeilenumbruch | – | – |
| `List<String> getSet(String key)` | Liest eine Menge. | `key`: Schlüssel | Einträge in gespeicherter Reihenfolge | – |
| `void flush()` | Schreibt Änderungen atomar auf die Platte. | – | – | `IOException`: bei Schreibfehlern |

## `UnknownFieldPreservationBag`

```text
final class UnknownFieldPreservationBag
```

Keeps the fields of a newer save schema that an older client does not know, and writes them back unchanged (`#2304`). Works on the top-level fields of one `BinaryCodec` object.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnknownFieldPreservationBag collect(byte[] encoded, Set<Integer> knownIds)` | Collects the unknown fields. | `encoded`: object as written by the newer client<br>`knownIds`: field ids of this client's schema | bag | – |
| `byte[] appendTo(byte[] encoded)` | Adds the kept fields to a re-encoded object. | `encoded`: object as written by this client, ending with the end marker | object including the unknown fields | – |

## `VectorClock`

```text
final class VectorClock
```

Unveränderliche Vektoruhr (Geräte-ID → Zähler) für die kausale Ordnung von Save-Ständen über Geräte hinweg (`#2225`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VectorClock empty()` | Leere Vektoruhr. | – | leere Uhr | – |
| `static VectorClock of(Map<String, Long> counters)` | Erzeugt eine Uhr aus expliziten Zählern. | `counters`: Geräte-ID → Zähler (nicht negativ) | Vektoruhr | – |
| `VectorClock increment(String deviceId)` | Erhöht den Zähler eines Geräts um eins. | `deviceId`: Geräte-ID | neue Uhr | – |
| `VectorClock merge(VectorClock other)` | Bildet das komponentenweise Maximum. | `other`: andere Uhr | vereinigte Uhr | – |
| `VectorClock.Order compare(VectorClock other)` | Vergleicht diese Uhr kausal mit einer anderen. | `other`: andere Uhr | kausale Beziehung | – |
| `long get(String deviceId)` | Zähler eines Geräts (`0`, falls unbekannt). | `deviceId`: Geräte-ID | Zähler | – |
| `Map<String, Long> counters()` | Unveränderliche, sortierte Sicht auf alle Zähler. | – | Zähler | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `VectorClock.Order`

```text
static final enum VectorClock.Order
```

Kausale Beziehung zweier Vektoruhren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEFORE` | Diese Uhr liegt kausal vor der anderen. |
| `AFTER` | Diese Uhr liegt kausal nach der anderen. |
| `EQUAL` | Beide Uhren sind identisch. |
| `CONCURRENT` | Keine Uhr dominiert (nebenläufige Änderungen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VectorClock.Order[] values()` | – | – | – | – |
| `static VectorClock.Order valueOf(String name)` | – | `name` | – | – |

## `VectorClockCompactor`

```text
final class VectorClockCompactor
```

Removes device entries that a confirmed cloud checkpoint already covers (`#2319`). Before comparing a compacted clock, merge the checkpoint clock into it.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BYTES` | `int` | `2048` | Size the clock is kept below. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VectorClock compact(VectorClock clock, VectorClock checkpoint, Map<String, Instant> lastSeen, Instant now)` | Compacts a clock. Covered entries are dropped when inactive for 90 days, and oldest first while the clock is larger than `MAX_BYTES`. Entries the checkpoint does not cover always stay. | `clock`: clock of a save<br>`checkpoint`: clock confirmed by the cloud<br>`lastSeen`: last activity per device<br>`now`: current time | compacted clock | – |

## `WalCheckpointCompactor`

```text
final class WalCheckpointCompactor implements AutoCloseable
```

Key-value journal whose write-ahead log is folded into a base file at a fixed size (`#2302`). The base file is written beside the old one and moved into place before the log is truncated, so a crash at any point leaves base plus log complete. Methods are synchronized; call `put` from a save thread.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WalCheckpointCompactor open(Path base, Path wal, long maxWalBytes)` | Opens and recovers the journal. | `base`: base segment file<br>`wal`: log file<br>`maxWalBytes`: log size that triggers a checkpoint | journal | `IOException`: on file errors |
| `void put(String key, byte[] value)` | Stores a value. | `key`: key<br>`value`: value | – | `IOException`: on write errors |
| `void checkpoint()` | Writes the base file and truncates the log. | – | – | `IOException`: on write errors |
| `byte[] get(String key)` | Reads a value. | `key`: key | value, or `null` | – |
| `void close()` | – | – | – | `IOException` |

## `WalGroupCommitScheduler`

```text
final class WalGroupCommitScheduler implements AutoCloseable
```

Appends commits to a log and shares one disk flush among all that arrive within a window (`#2328`). A commit counts as done only after the flush that covers it.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WalGroupCommitScheduler(Path file, long windowMillis, WalGroupCommitScheduler.Flush flush)` | Opens the log for appending. | `file`: log file<br>`windowMillis`: collection window, 8 ms for the game<br>`flush`: normally `channel -> channel.force(false)` | `IOException`: if the file cannot be opened |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<Void> commit(byte[] record)` | Queues one record. | `record`: bytes to append | completes after the record is durable, or fails with the write error | – |
| `int flushes()` | Number of flushes so far. | – | count | – |
| `void close()` | – | – | – | `IOException` |

## `WalGroupCommitScheduler.Flush`

```text
static interface WalGroupCommitScheduler.Flush
```

Forces written data to disk.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void force(FileChannel channel)` | Flushes. | `channel`: log | – | `IOException`: on failure |

## `WorldClock`

```text
final class WorldClock
```

Ingame-Kalender und Tageszeit-Scheduler (`#4050`): konfigurierbare Zeit-Skala, Tagesabschnitte (`DayPart#DAWN`, `DayPart#DAY`, `DayPart#DUSK`, `DayPart#NIGHT`), Wochentage und Monate sowie registrierbare Zeitfenster-Callbacks. Die Zeit läuft in ganzen Ingame-Minuten. Beim Vorspulen (`advanceMinutes(long)`) werden alle im Intervall liegenden Ereignisse (Tageswechsel, Wochen-/Monatswechsel, Tagesabschnittswechsel, Fenster-Beginn und -Ende) zuerst bestimmt und dann strikt chronologisch ausgeliefert; bei gleicher Minute gilt die Reihenfolge der Ereignisarten (`EventKind`), danach die Registrierungsreihenfolge. Während eines Callbacks zeigt `totalMinutes()` die Minute des gerade gelieferten Ereignisses. Die Klasse ist nicht thread-sicher und gehört dem Simulations-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MINUTES_PER_DAY` | `int` | `1440` | Minuten pro Ingame-Tag. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldClock(WorldClock.Config config)` | Erzeugt eine Uhr bei Ingame-Minute 0 (Tag 1, Jahr 1, 00:00, erster Wochentag). | `config`: Konfiguration | – |
| `WorldClock(WorldClock.Config config, long startMinutes)` | Erzeugt eine Uhr mit Startzeit. | `config`: Konfiguration<br>`startMinutes`: Ingame-Minuten seit Beginn (&ge; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Consumer<WorldClock.ClockEvent> listener)` | Registriert einen globalen Listener für alle Ereignisse (in chronologischer Reihenfolge). | `listener`: Listener | – | – |
| `void registerWindow(String id, int startMinuteOfDay, int endMinuteOfDay, Consumer<WorldClock.ClockEvent> onEnter, Consumer<WorldClock.ClockEvent> onExit)` | Registriert ein Zeitfenster `[startMinuteOfDay, endMinuteOfDay)`; ist das Ende kleiner als der Beginn, läuft das Fenster über Mitternacht. Beim Registrieren wird kein Callback ausgelöst. | `id`: Fenster-ID<br>`startMinuteOfDay`: Beginn in Minuten seit Mitternacht (0–1439)<br>`endMinuteOfDay`: Ende in Minuten seit Mitternacht (0–1439, ungleich Beginn)<br>`onEnter`: Callback beim Betreten (nullable)<br>`onExit`: Callback beim Verlassen (nullable) | – | – |
| `void advanceReal(double realSeconds)` | Spult die Uhr um reale Sekunden vor (Ingame-Zeit = reale Sekunden × `Config#timeScale()`); Reste unterhalb einer Ingame-Minute bleiben erhalten. | `realSeconds`: reale Sekunden (&ge; 0) | – | – |
| `void advanceHours(long hours)` | Spult die Uhr um Ingame-Stunden vor. | `hours`: Ingame-Stunden (&ge; 0) | – | – |
| `void advanceMinutes(long minutes)` | Spult die Uhr um Ingame-Minuten vor und liefert alle Ereignisse im Intervall chronologisch aus. | `minutes`: Ingame-Minuten (&ge; 0) | – | `IllegalStateException`: bei Aufruf aus einem Callback heraus |
| `long totalMinutes()` | Gesamte vergangene Ingame-Zeit. | – | Ingame-Minuten seit Beginn | – |
| `WorldClock.CalendarDate date()` | Aktuelles Kalenderdatum samt Uhrzeit. | – | Kalenderdatum | – |
| `WorldClock.DayPart dayPart()` | Aktueller Tagesabschnitt. | – | Tagesabschnitt | – |
| `double timeScale()` | Zeitskala der Uhr. | – | Ingame-Sekunden pro realer Sekunde | – |

## `WorldClock.Calendar`

```text
static final record WorldClock.Calendar
```

Kalenderdefinition aus Monaten (Name, Länge in Tagen) und Wochentagen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `monthNames` | `List<String>` | Monatsnamen in Jahresreihenfolge (mindestens einer) |
| `monthLengths` | `List<Integer>` | Länge jedes Monats in Tagen (gleiche Anzahl wie `monthNames`, jeweils &gt; 0) |
| `weekdayNames` | `List<String>` | Wochentagsnamen in Wochenreihenfolge (mindestens einer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Calendar(List<String> monthNames, List<Integer> monthLengths, List<String> weekdayNames)` | Validiert und kopiert die Listen. | `monthNames`<br>`monthLengths`<br>`weekdayNames` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldClock.Calendar standard()` | Gregorianisch anmutender Standardkalender (12 Monate, 365 Tage, 7 Wochentage). | – | Standardkalender | – |
| `int daysPerYear()` | Anzahl der Tage eines Jahres. | – | Summe aller Monatslängen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> monthNames()` | – | – | – | – |
| `List<Integer> monthLengths()` | – | – | – | – |
| `List<String> weekdayNames()` | – | – | – | – |

## `WorldClock.CalendarDate`

```text
static final record WorldClock.CalendarDate
```

Kalenderdatum und Uhrzeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `year` | `int` | Jahr (ab 1) |
| `month` | `int` | Monat (ab 1) |
| `dayOfMonth` | `int` | Tag im Monat (ab 1) |
| `weekday` | `int` | Wochentag-Index (ab 0) |
| `weekdayName` | `String` | Wochentagsname |
| `monthName` | `String` | Monatsname |
| `hour` | `int` | Stunde (0–23) |
| `minute` | `int` | Minute (0–59) |
| `dayIndex` | `long` | laufende Tagesnummer seit Beginn (ab 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CalendarDate(int year, int month, int dayOfMonth, int weekday, String weekdayName, String monthName, int hour, int minute, long dayIndex)` | – | `year`<br>`month`<br>`dayOfMonth`<br>`weekday`<br>`weekdayName`<br>`monthName`<br>`hour`<br>`minute`<br>`dayIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int year()` | – | – | – | – |
| `int month()` | – | – | – | – |
| `int dayOfMonth()` | – | – | – | – |
| `int weekday()` | – | – | – | – |
| `String weekdayName()` | – | – | – | – |
| `String monthName()` | – | – | – | – |
| `int hour()` | – | – | – | – |
| `int minute()` | – | – | – | – |
| `long dayIndex()` | – | – | – | – |

## `WorldClock.ClockEvent`

```text
static final record WorldClock.ClockEvent
```

Ein ausgeliefertes Uhr-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minute` | `long` | Ingame-Minute (seit Beginn) des Ereignisses |
| `kind` | `WorldClock.EventKind` | Art des Ereignisses |
| `name` | `String` | Name des Tagesabschnitts (`EventKind#DAY_PART_CHANGED`) bzw. Fenster-ID, sonst leer |
| `date` | `WorldClock.CalendarDate` | Kalenderdatum zum Zeitpunkt des Ereignisses |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClockEvent(long minute, WorldClock.EventKind kind, String name, WorldClock.CalendarDate date)` | – | `minute`<br>`kind`<br>`name`<br>`date` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long minute()` | – | – | – | – |
| `WorldClock.EventKind kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `WorldClock.CalendarDate date()` | – | – | – | – |

## `WorldClock.Config`

```text
static final record WorldClock.Config
```

Konfiguration der Uhr.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeScale` | `double` | Ingame-Sekunden pro realer Sekunde (&gt; 0) |
| `dawnStartHour` | `int` | Beginn des Morgengrauens (volle Stunde, 0–23) |
| `dayStartHour` | `int` | Beginn des Tages (&gt; `dawnStartHour`) |
| `duskStartHour` | `int` | Beginn der Dämmerung (&gt; `dayStartHour`) |
| `nightStartHour` | `int` | Beginn der Nacht (&gt; `duskStartHour`, &lt; 24) |
| `calendar` | `WorldClock.Calendar` | Kalenderdefinition |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double timeScale, int dawnStartHour, int dayStartHour, int duskStartHour, int nightStartHour, WorldClock.Calendar calendar)` | Validiert die Konfiguration. | `timeScale`<br>`dawnStartHour`<br>`dayStartHour`<br>`duskStartHour`<br>`nightStartHour`<br>`calendar` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldClock.Config standard()` | Standardkonfiguration: 60 Ingame-Sekunden pro realer Sekunde, Dawn 05:00, Day 07:00, Dusk 18:00, Night 20:00, Standardkalender. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double timeScale()` | – | – | – | – |
| `int dawnStartHour()` | – | – | – | – |
| `int dayStartHour()` | – | – | – | – |
| `int duskStartHour()` | – | – | – | – |
| `int nightStartHour()` | – | – | – | – |
| `WorldClock.Calendar calendar()` | – | – | – | – |

## `WorldClock.DayPart`

```text
static final enum WorldClock.DayPart
```

Tagesabschnitte; `NIGHT` reicht über Mitternacht hinweg bis zum Morgengrauen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAWN` | Morgengrauen. |
| `DAY` | Tag. |
| `DUSK` | Abenddämmerung. |
| `NIGHT` | Nacht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldClock.DayPart[] values()` | – | – | – | – |
| `static WorldClock.DayPart valueOf(String name)` | – | `name` | – | – |

## `WorldClock.EventKind`

```text
static final enum WorldClock.EventKind
```

Art eines Uhr-Ereignisses; die Ordinalzahl bestimmt die Reihenfolge innerhalb derselben Minute.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAY_CHANGED` | Ein neuer Kalendertag beginnt (Mitternacht). |
| `WEEK_CHANGED` | Ein neuer Wochenzyklus beginnt (erster Wochentag). |
| `MONTH_CHANGED` | Ein neuer Monat beginnt. |
| `DAY_PART_CHANGED` | Der Tagesabschnitt wechselt. |
| `WINDOW_ENTERED` | Ein Zeitfenster beginnt. |
| `WINDOW_EXITED` | Ein Zeitfenster endet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldClock.EventKind[] values()` | – | – | – | – |
| `static WorldClock.EventKind valueOf(String name)` | – | `name` | – | – |

## `WriteAheadSaveLog`

```text
final class WriteAheadSaveLog implements AutoCloseable
```

Append-Only-Journal für State-Transaktionen vor der Checkpoint-Materialisierung (`#2248`). Datei: `"KWAL" | Version 1 | Record*`; Record: `int Länge | int CRC32C(Länge ‖ Nutzlast) | Nutzlast` (Big Endian). `CRC32C` nutzt die Hardware-Intrinsics der JVM (SSE4.2 / ARMv8-CRC). Jeder Record wird mit einem einzigen `write` angehängt und optional per `force` synchronisiert. `open(Path, boolean)` führt die Wiederherstellung aus: Records werden bis zum ersten unvollständigen oder prüfsummenfalschen Record übernommen, der abgerissene Rest (z. B. nach Prozess-Kill mitten im Schreiben) wird abgeschnitten. `replay()` liefert die wiederhergestellten Transaktionen in Schreibreihenfolge.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RECORD_BYTES` | `int` | `67108864` | Maximale Nutzlast eines Records (Schutz vor Müll-Längen). |
| `FILE_HEADER_LENGTH` | `int` | `5` | Länge des Dateiheaders. |
| `RECORD_HEADER_LENGTH` | `int` | `8` | Länge des Record-Headers (Länge + CRC32C). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WriteAheadSaveLog open(Path file, boolean syncEachRecord)` | Öffnet (oder erzeugt) das Journal und stellt es wieder her. | `file`: Journal-Datei<br>`syncEachRecord`: `true`: `force` nach jedem Record (Dauerhaftigkeit gegen Stromausfall) | geöffnetes Journal | `IOException`: bei Ein-/Ausgabefehlern oder fremdem Dateiformat |
| `static byte[] frame(byte[] payload)` | Rahmt eine Transaktion als Record (Länge, CRC32C, Nutzlast). | `payload`: Transaktion | Record-Bytes | – |
| `void append(byte[] payload)` | Hängt eine Transaktion an. | `payload`: Transaktion | – | `IOException`: bei Schreibfehlern |
| `List<byte[]> replay()` | Beim Öffnen wiederhergestellte Transaktionen (Recovery-Replay), in Schreibreihenfolge. | – | unveränderliche Liste | – |
| `WriteAheadSaveLog.Recovery recovery()` | Statistik der Wiederherstellung. | – | Recovery-Ergebnis | – |
| `long appendedSinceOpen()` | Seit dem Öffnen angehängte Records. | – | Anzahl | – |
| `void checkpointCompleted()` | Verwirft alle Records, nachdem der Checkpoint materialisiert und dauerhaft gespeichert wurde. | – | – | `IOException`: bei Ein-/Ausgabefehlern |
| `void close()` | – | – | – | `IOException` |

## `WriteAheadSaveLog.Recovery`

```text
static final record WriteAheadSaveLog.Recovery
```

Ergebnis der Wiederherstellung beim Öffnen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `recoveredRecords` | `int` | übernommene Records |
| `truncatedBytes` | `long` | abgeschnittene Bytes eines abgerissenen Endes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Recovery(int recoveredRecords, long truncatedBytes)` | – | `recoveredRecords`<br>`truncatedBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int recoveredRecords()` | – | – | – | – |
| `long truncatedBytes()` | – | – | – | – |

## `XChaCha20Poly1305`

```text
final class XChaCha20Poly1305
```

`AEAD_XCHACHA20_POLY1305` nach draft-irtf-cfrg-xchacha-03 (`#2226`). Das JDK bietet nur `ChaCha20-Poly1305` mit 96-Bit-Nonce. Die 192-Bit-Nonce-Variante entsteht durch `hChaCha20(byte[], byte[])`-Subkey-Ableitung aus den ersten 16 Nonce-Bytes; die restlichen 8 Bytes bilden (mit 4 Null-Bytes davor) die IETF-Nonce für `javax.crypto`. Manipulierte Ciphertexte, Tags, Nonces oder AAD führen deterministisch zu `AEADBadTagException`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_LENGTH` | `int` | `32` | Schlüssellänge in Byte. |
| `NONCE_LENGTH` | `int` | `24` | Nonce-Länge in Byte. |
| `TAG_LENGTH` | `int` | `16` | Tag-Länge in Byte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encrypt(byte[] key, byte[] nonce, byte[] aad, byte[] plaintext)` | Verschlüsselt und authentifiziert. | `key`: 32-Byte-Schlüssel<br>`nonce`: 24-Byte-Nonce (pro Schlüssel eindeutig!)<br>`aad`: zusätzlich authentifizierte Daten (darf leer sein)<br>`plaintext`: Klartext | Ciphertext gefolgt vom 16-Byte-Tag | – |
| `static byte[] decrypt(byte[] key, byte[] nonce, byte[] aad, byte[] ciphertext)` | Prüft und entschlüsselt. | `key`: 32-Byte-Schlüssel<br>`nonce`: 24-Byte-Nonce<br>`aad`: zusätzlich authentifizierte Daten<br>`ciphertext`: Ciphertext inklusive Tag | Klartext | `AEADBadTagException`: wenn Ciphertext, Tag, Nonce oder AAD manipuliert wurden |
| `static byte[] hChaCha20(byte[] key, byte[] nonce16)` | HChaCha20-Subkey-Ableitung (20 Runden ohne finale Addition, Ausgabe Wörter 0..3 und 12..15). | `key`: 32-Byte-Schlüssel<br>`nonce16`: 16-Byte-Nonce-Präfix | 32-Byte-Subkey | – |

## `Xoroshiro128PlusPlus`

```text
final class Xoroshiro128PlusPlus
```

Xoroshiro128++-Generator (`#1161`) mit 128 Bit Zustand. Nicht kryptografisch; der Zustand darf nicht vollständig null sein.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Xoroshiro128PlusPlus(long s0, long s1)` | Erstellt den Generator aus zwei Zustandsworten. | `s0`: erstes Zustandswort<br>`s1`: zweites Zustandswort (nicht zugleich null mit `s0`) | `IllegalArgumentException`: wenn beide Worte null sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long nextLong()` | Liefert die nächste 64-Bit-Zahl. | – | pseudozufällige Zahl | – |
| `double nextDouble()` | Liefert eine Zahl in `[0, 1)`. | – | Gleitkommazahl | – |
| `int nextInt(int bound)` | Liefert eine Ganzzahl in `[0, bound)` per Modulo-Reduktion (mit geringer Verzerrung bei großen Grenzen). | `bound`: obere Grenze (exklusiv, positiv) | Ganzzahl | `IllegalArgumentException`: bei nicht positiver Grenze |

## `ZstdBlockCodec`

```text
final class ZstdBlockCodec
```

Zstandard-Kompressor/-Dekompressor (RFC 8878) in reinem Java für Save-Deltas (`#2228`, `#2231`). Abgegrenzte Teilmenge mit echter Kompression: Der Encoder sucht LZ77-Treffer per Hash-Kette (auch in einem optionalen Raw-Content-Wörterbuch, das als „Vorgeschichte“ vor den Daten liegt) und schreibt spezifikationskonforme `Compressed`-Blöcke aus `Raw`-Literalen und FSE-kodierten Sequenzen mit den vordefinierten Verteilungen (`Predefined_Mode`). Ist ein Block so nicht kleiner, wird er als `Raw`-Block abgelegt. Diese Frames dekodiert jedes Zstd-Werkzeug (`zstd -d [-D dict]`). Der Decoder liest `Raw`-, `RLE`- und `Compressed`-Blöcke mit `Raw`-/`RLE`- Literalen und vordefinierten Sequenztabellen (inklusive Repeat-Offsets); Huffman-Literale und übertragene FSE-Tabellen fremder Encoder werden mit `IllegalArgumentException` abgelehnt. Die Klasse ist zustandslos und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAME_MAGIC` | `int` | `-47205080` | Zstd-Frame-Magic (Little Endian). |
| `MAX_BLOCK_SIZE` | `int` | `131072` | Maximale (dekomprimierte) Blockgröße laut Spezifikation. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] compress(byte[] src)` | Komprimiert Daten ohne Wörterbuch zu einem Zstd-Frame. | `src`: Quelldaten | Zstd-Frame | – |
| `static byte[] compress(byte[] src, byte[] dictionary)` | Komprimiert Daten mit einem Raw-Content-Wörterbuch zu einem Zstd-Frame (Dictionary-ID 0). | `src`: Quelldaten<br>`dictionary`: Wörterbuch-Inhalt (darf leer sein) | Zstd-Frame | – |
| `static byte[] decompress(byte[] frame)` | Dekomprimiert einen Zstd-Frame ohne Wörterbuch. | `frame`: Zstd-Frame | dekomprimierte Daten | `IllegalArgumentException`: bei beschädigten oder nicht unterstützten Frames |
| `static byte[] decompress(byte[] frame, byte[] dictionary)` | Dekomprimiert einen Zstd-Frame mit Raw-Content-Wörterbuch. | `frame`: Zstd-Frame<br>`dictionary`: beim Komprimieren verwendetes Wörterbuch | dekomprimierte Daten | `IllegalArgumentException`: bei beschädigten oder nicht unterstützten Frames |

## `ZstdDictionaryTrainer`

```text
final class ZstdDictionaryTrainer
```

Trainiert ein projektspezifisches Zstd-Wörterbuch für kleine Save-Deltas (`#2231`). Vorgehen (vereinfachter COVER-Algorithmus): Für jedes `d`-Gramm (`{@value #DMER}` Byte) wird gezählt, in wie vielen Proben es vorkommt. Die Probendaten werden in Epochen geteilt; je Epoche wird das `k`-Byte- Segment mit der höchsten Summe noch nicht abgedeckter `d`-Gramm-Häufigkeiten gewählt, danach werden dessen `d`-Gramme auf 0 gesetzt. Explizit übergebene Tokens (Projekt-Keys, Labelnamen, Enum-Tokens) stehen am Wörterbuch-Anfang, die wertvollsten Segmente am Ende (kleinste Offsets beim Komprimieren). Ergebnis ist ein Raw-Content-Wörterbuch für `ZstdBlockCodec#compress(byte[], byte[])`; es ist auch mit `zstd -D` verwendbar. Instanzen sind nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DICTIONARY_SIZE` | `int` | `16384` | Standardgröße des Wörterbuchs in Byte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ZstdDictionaryTrainer()` | Erzeugt einen Trainer mit `DEFAULT_DICTIONARY_SIZE`. | – | – |
| `ZstdDictionaryTrainer(int dictionarySize)` | Erzeugt einen Trainer mit vorgegebener Zielgröße. | `dictionarySize`: maximale Wörterbuchgröße in Byte (mindestens 256) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ZstdDictionaryTrainer addTokens(Collection<String> projectTokens)` | Fügt Projekt-Tokens hinzu (Keys, Labelnamen, Enum-Tokens). | `projectTokens`: Tokens | dieser Trainer | – |
| `ZstdDictionaryTrainer addSample(byte[] sample)` | Fügt eine Trainingsprobe hinzu (z. B. ein reales Save-Delta). | `sample`: Probe (wird kopiert) | dieser Trainer | – |
| `byte[] train()` | Trainiert das Wörterbuch. | – | Raw-Content-Wörterbuch (höchstens die Zielgröße) | – |
