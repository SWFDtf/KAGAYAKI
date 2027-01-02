# `de.swfdtf.state`: NpcNavProgress bis RgaSequence.Op

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `NpcNavProgress`

```text
final record NpcNavProgress
```

Persistierter Patrouillenfortschritt eines NPC (`#1108`): Wegpunktindex, Bogenlänge und verbleibende Pausenzeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `npcId` | `long` | stabile NPC-Kennung |
| `waypointIndex` | `int` | Index des zuletzt passierten Wegpunkts |
| `arcLength` | `double` | zurückgelegte Bogenlänge auf dem `NavPath` |
| `pauseRemaining` | `int` | verbleibende Pausenzeit in Ticks |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263423537` | Format-Magic des Binärformats (`"KNP1"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NpcNavProgress(long npcId, int waypointIndex, double arcLength, int pauseRemaining)` | – | `npcId`<br>`waypointIndex`<br>`arcLength`<br>`pauseRemaining` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encodeAll(List<NpcNavProgress> progress)` | Kodiert eine Liste von Fortschritten. | `progress`: Fortschritte aller NPCs einer Szene | kodierte Bytes (Magic, Anzahl, je Eintrag fester Satz) | – |
| `static List<NpcNavProgress> decodeAll(byte[] data)` | Dekodiert eine mit `encodeAll(List)` erzeugte Liste. | `data`: kodierte Bytes | Fortschritte in gespeicherter Reihenfolge | `IllegalArgumentException`: bei falschem Magic |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long npcId()` | – | – | – | – |
| `int waypointIndex()` | – | – | – | – |
| `double arcLength()` | – | – | – | – |
| `int pauseRemaining()` | – | – | – | – |

## `ObjectiveTrigger`

```text
sealed interface ObjectiveTrigger
```

Reaktive Bindung eines Quest-Ziels an ein Eingangsereignis des `QuestEventBus` (`#4043`). Ein Trigger liefert je passendem Ereignis das Fortschritts-Inkrement (`0` = passt nicht). Dieselben Trigger dienen als Fehlschlag-Auslöser (`QuestDefinition.Objective#failTrigger()`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | Liefert den gebundenen Ereignistyp. | – | Ereignistyp | – |
| `int increment(QuestEvent event)` | Liefert das Inkrement für ein Ereignis. | `event`: Ereignis | Inkrement (`0`, wenn das Ereignis nicht passt) | – |

## `ObjectiveTrigger.DialogueFlagObjective`

```text
static final record ObjectiveTrigger.DialogueFlagObjective implements ObjectiveTrigger
```

Erfüllt, wenn ein Dialog-Flag auf `true` gesetzt wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `String` | Flag-Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueFlagObjective(String flag)` | Prüft die Komponenten. | `flag` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String flag()` | – | – | – | – |

## `ObjectiveTrigger.ItemObjective`

```text
static final record ObjectiveTrigger.ItemObjective implements ObjectiveTrigger
```

Zählt erhaltene Gegenstände.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemId` | `String` | Gegenstands-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemObjective(String itemId)` | Prüft die Komponenten. | `itemId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String itemId()` | – | – | – | – |

## `ObjectiveTrigger.KillObjective`

```text
static final record ObjectiveTrigger.KillObjective implements ObjectiveTrigger
```

Zählt besiegte Entitäten, deren Typ oder ID `target` entspricht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Entitätstyp oder -ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KillObjective(String target)` | Prüft die Komponenten. | `target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |

## `ObjectiveTrigger.LocationObjective`

```text
static final record ObjectiveTrigger.LocationObjective implements ObjectiveTrigger
```

Erfüllt beim Betreten eines Ortes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locationId` | `String` | Orts-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocationObjective(String locationId)` | Prüft die Komponenten. | `locationId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locationId()` | – | – | – | – |

## `ObservableFilteredList`

```text
final class ObservableFilteredList<K, E> extends AbstractList<E>
```

Gefilterte und sortierte Sicht auf eine Liste (`#1860`). Eine Einzeländerung findet alte und neue Position per binärer Suche (`O(log n)` Vergleiche) statt neu zu sortieren. Elemente sind unveränderlich zu behandeln: Änderungen kommen als neue Instanz mit gleichem Schlüssel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObservableFilteredList(Function<? super E, ? extends K> key, Predicate<? super E> filter, Comparator<? super E> comparator)` | Erzeugt eine leere Sicht. | `key`: stabiler Schlüssel eines Elements<br>`filter`: Prädikat<br>`comparator`: Sortierung; Gleichstände behalten die Einfügereihenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(ObservableFilteredList.Listener listener)` | Registriert einen Beobachter. | `listener`: Beobachter | – | – |
| `void upsert(E item)` | Fügt ein Element ein oder ersetzt das mit gleichem Schlüssel. | `item`: Element | – | – |
| `void removeKey(K itemKey)` | Entfernt ein Element. | `itemKey`: Schlüssel | – | – |
| `void sync(Collection<? extends E> source)` | Gleicht mit dem Stand der Quellliste ab; nur geänderte Elemente werden umsortiert. | `source`: Quellliste | – | – |
| `void sync(StateStore store, String path, Class<E> type)` | Gleicht mit einer Liste im `StateStore` ab; fehlt sie, wird die Sicht leer. | `store`: Variablen<br>`path`: Name der Listen-Variable<br>`type`: Elementtyp | – | – |
| `E get(int index)` | – | `index` | – | – |
| `int size()` | – | – | – | – |

## `ObservableFilteredList.Listener`

```text
static interface ObservableFilteredList.Listener
```

Beobachter einzelner Änderungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void changed(int oldIndex, int newIndex)` | Ein Element hat die Sicht verlassen, betreten oder die Position gewechselt. | `oldIndex`: alte Position oder `-1`<br>`newIndex`: neue Position oder `-1` | – | – |

## `ObservedRemoveSet`

```text
final class ObservedRemoveSet<E>
```

Observed-remove set for cloud sync of collections (`#2273`). A remove only cancels the additions it has seen, so merging is commutative, associative and idempotent. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObservedRemoveSet()` | Creates an empty set. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(E element)` | Adds an element. | `element`: element | – | – |
| `void remove(E element)` | Removes the additions of an element known here. | `element`: element | – | – |
| `void merge(ObservedRemoveSet<E> other)` | Takes over the state of another replica. | `other`: replica | – | – |
| `Set<E> elements()` | Present elements. | – | copy | – |

## `OfflineSyncOutboxQueue`

```text
final class OfflineSyncOutboxQueue implements AutoCloseable
```

Persistent outbox for sync operations with idempotency keys and jittered exponential backoff (`#2276`). Operations are journalled in a `WriteAheadSaveLog` and removed once the endpoint accepted them. A lost acknowledgement leads to a second send with the same key; the endpoint has to ignore known keys.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OfflineSyncOutboxQueue open(Path file, DoubleSupplier random)` | Opens the outbox and restores unsent operations. | `file`: journal file<br>`random`: jitter source in `[0, 1)` | outbox | `IOException`: on file errors |
| `String enqueue(byte[] payload)` | Stores an operation durably. | `payload`: operation | its idempotency key | `IOException`: on file errors |
| `int flush(OfflineSyncOutboxQueue.Endpoint endpoint, long nowMillis)` | Sends pending operations in order unless a backoff is running. | `endpoint`: receiver<br>`nowMillis`: current time | number of operations acknowledged | `IOException`: if the journal cannot be written |
| `int size()` | Number of unsent operations. | – | count | – |
| `long nextAttemptMillis()` | Earliest time of the next attempt. | – | time in milliseconds, 0 if none is scheduled | – |
| `void close()` | – | – | – | `IOException` |

## `OfflineSyncOutboxQueue.Endpoint`

```text
static interface OfflineSyncOutboxQueue.Endpoint
```

Receiving side.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(String key, byte[] payload)` | Applies one operation; must ignore a key it has already applied. | `key`: idempotency key<br>`payload`: operation | – | `IOException`: if unreachable or the answer got lost |

## `PersistentAccess`

```text
interface PersistentAccess
```

Contract for global cross-save persistent storage exposed as `persistent` inside `@->{ ... }<<` Java script blocks. Stores custom persistent variables, seen dialogue line hashes (for unread/read Skip), unlocked CG gallery entries, music tracks, reached story endings, and unlocked achievements.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String key, Object value)` | Stores a global persistent variable. | `key`: property key<br>`value`: property value | – | – |
| `Object get(String key)` | Retrieves a global persistent variable or `null`. | `key`: property key | stored value or `null` | – |
| `Object getOrDefault(String key, Object defaultValue)` | Retrieves a global persistent variable or `defaultValue`. | `key`: property key<br>`defaultValue`: fallback value | stored or fallback value | – |
| `boolean has(String key)` | Returns whether `key` is defined in persistent storage. | `key`: property key | `true` if present | – |
| `void markLineRead(String lineId)` | Marks a dialogue line identifier as read across all save files. | `lineId`: canonical line identifier | – | – |
| `boolean isLineRead(String lineId)` | Returns whether a dialogue line identifier was previously read. | `lineId`: canonical line identifier | `true` if read | – |
| `void unlockCg(String cgId)` | Unlocks a CG gallery entry by ID. | `cgId`: CG identifier | – | – |
| `boolean isCgUnlocked(String cgId)` | Returns whether a CG gallery entry is unlocked. | `cgId`: CG identifier | `true` if unlocked | – |
| `void unlockTrack(String trackId)` | Unlocks a music room track by ID/path. | `trackId`: track identifier | – | – |
| `boolean isTrackUnlocked(String trackId)` | Returns whether a music room track is unlocked. | `trackId`: track identifier | `true` if unlocked | – |
| `void unlockEnding(String endingId)` | Records a reached story ending by ID. | `endingId`: ending identifier | – | – |
| `boolean isEndingUnlocked(String endingId)` | Returns whether a story ending has been reached. | `endingId`: ending identifier | `true` if reached | – |
| `void unlockAchievement(String achievementId)` | Unlocks an achievement by ID. | `achievementId`: achievement identifier | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | Returns whether an achievement is unlocked. | `achievementId`: achievement identifier | `true` if unlocked | – |
| `Set<String> getUnlockedCgs()` | Returns an immutable view of unlocked CG IDs. | – | immutable view of unlocked CG IDs | – |
| `Set<String> getUnlockedTracks()` | Returns an immutable view of unlocked track IDs. | – | immutable view of unlocked track IDs | – |
| `Set<String> getUnlockedEndings()` | Returns an immutable view of unlocked ending IDs. | – | immutable view of unlocked ending IDs | – |
| `Set<String> getUnlockedAchievements()` | Returns an immutable view of unlocked achievement IDs. | – | immutable view of unlocked achievement IDs | – |

## `PersistentRedBlackTree`

```text
final class PersistentRedBlackTree<K extends Comparable<? super K>, V>
```

Immutable sorted map as left-leaning red-black tree with path copying (`#2313`). Reads allocate nothing.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <K extends Comparable<? super K>, V> PersistentRedBlackTree<K, V> empty()` | The empty map. | – | empty map | – |
| `int size()` | Number of entries. | – | size | – |
| `V get(K key)` | Looks a key up. | `key`: key | value or `null` | – |
| `PersistentRedBlackTree<K, V> put(K key, V value)` | Adds or replaces an entry. | `key`: key<br>`value`: value | new map | – |
| `PersistentRedBlackTree<K, V> remove(K key)` | Removes a key. | `key`: key | new map, or this one if the key is absent | – |
| `void forRange(K from, K to, BiConsumer<? super K, ? super V> action)` | Visits the entries from `from` (inclusive) to `to` (exclusive) in order. | `from`: lower bound<br>`to`: upper bound<br>`action`: receiver | – | – |

## `PersistentState`

```text
final class PersistentState implements PersistentAccess
```

Tier 3 cross-save persistent storage implementing `PersistentAccess` and backed by GZIP-compressed JSON at `saves/persistent.dat`. Persists global custom properties, read dialogue line IDs, unlocked CGs, music room tracks, reached endings, and unlocked achievements atomically across save slots and game sessions.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"persistent.dat"` | Standard persistent storage file name inside the saves directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentState()` | Creates an empty `PersistentState`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PersistentState load(Path savesDir)` | Loads persistent data from `savesDir/persistent.dat`, returning a fresh instance if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`) | loaded or fresh `PersistentState` | `IOException`: if the file exists but cannot be read, decompressed, or parsed |
| `static PersistentState load(Path savesDir, ClassLoader optionalUserClassLoader)` | Loads persistent data from `savesDir/persistent.dat` with an optional user classloader for custom serialized classes, returning a fresh instance if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`)<br>`optionalUserClassLoader`: optional classloader for `__vjavaClass` objects (nullable) | loaded or fresh `PersistentState` | `IOException`: if the file exists but cannot be read, decompressed, or parsed |
| `void bindSavesDir(Path savesDir)` | Binds this `PersistentState` to `savesDir` so critical unlocks and flags flush immediately to disk without requiring an explicit save call. | `savesDir`: saves directory path (nullable to disable auto-flush) | – | – |
| `Path getBoundSavesDir()` | Returns the bound saves directory used for immediate unlock flushing, if any. | – | bound saves directory path, or `null` | – |
| `void save(Path savesDir)` | Atomically writes all persistent data as GZIP-compressed JSON to `savesDir/persistent.dat`. | `savesDir`: saves directory path (must not be `null`) | – | `IOException`: if creating directories or writing/moving the file fails |
| `void set(String key, Object value)` | – | `key`<br>`value` | – | – |
| `Object get(String key)` | – | `key` | – | – |
| `Object getOrDefault(String key, Object defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean has(String key)` | – | `key` | – | – |
| `void markLineRead(String lineId)` | – | `lineId` | – | – |
| `boolean isLineRead(String lineId)` | – | `lineId` | – | – |
| `void unlockCg(String cgId)` | – | `cgId` | – | – |
| `boolean isCgUnlocked(String cgId)` | – | `cgId` | – | – |
| `void unlockTrack(String trackId)` | – | `trackId` | – | – |
| `boolean isTrackUnlocked(String trackId)` | – | `trackId` | – | – |
| `void unlockEnding(String endingId)` | – | `endingId` | – | – |
| `boolean isEndingUnlocked(String endingId)` | – | `endingId` | – | – |
| `void unlockAchievement(String achievementId)` | – | `achievementId` | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | – | `achievementId` | – | – |
| `Set<String> getUnlockedCgs()` | – | – | – | – |
| `Set<String> getUnlockedTracks()` | – | – | – | – |
| `Set<String> getUnlockedEndings()` | – | – | – | – |
| `Set<String> getUnlockedAchievements()` | – | – | – | – |
| `Set<String> getReadLines()` | Returns an immutable view of all read dialogue line identifiers. | – | immutable view of all read dialogue line identifiers | – |
| `Map<String, Object> getDataSnapshot()` | Returns an immutable copy of all custom persistent key-value pairs. | – | immutable copy of all custom persistent key-value pairs | – |
| `void clear()` | Clears all stored persistent variables, read line records, and unlocks in memory. | – | – | – |

## `PersistentStateTrie`

```text
final class PersistentStateTrie
```

Persistenter, unveränderlicher State-Graph als 32-Wege-Hash-Array-Mapped-Trie (HAMT) mit Copy-on-Write und Structural-Sharing (`#2223`). Jeder innere Knoten trägt eine 32-Bit-Bitmap und ein dicht gepacktes Kind-Array (Popcount-Indizierung). Eine Mutation kopiert nur den Pfad von der Wurzel zum geänderten Blatt (≤ 7 Knoten); alle übrigen Knoten werden geteilt. `fork()` ist O(1) und kopiert nichts. Instanzen sind unveränderlich und damit thread-sicher. Schlüssel dürfen nicht `null` sein, Werte schon.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PersistentStateTrie empty()` | Leerer Trie. | – | leerer Trie | – |
| `static PersistentStateTrie of(Map<String, ?> values)` | Baut einen Trie aus einer Map. | `values`: Ausgangswerte | Trie mit allen Einträgen | – |
| `PersistentStateTrie put(String key, Object value)` | Liefert eine neue Version mit gesetztem Wert (Pfad-Kopie, Rest geteilt). | `key`: Schlüssel<br>`value`: Wert (darf `null` sein) | neue Version, oder `this`, falls der Wert bereits identisch gesetzt ist | – |
| `PersistentStateTrie remove(String key)` | Liefert eine neue Version ohne den Schlüssel. | `key`: Schlüssel | neue Version, oder `this`, falls der Schlüssel fehlt | – |
| `Object get(String key)` | Liest einen Wert. | `key`: Schlüssel | Wert oder `null` | – |
| `boolean containsKey(String key)` | Prüft, ob ein Schlüssel vorhanden ist. | `key`: Schlüssel | `true`, falls vorhanden | – |
| `int size()` | Anzahl der Einträge. | – | Eintragszahl | – |
| `PersistentStateTrie fork()` | O(1)-Snapshot-Fork: eine neue Handle-Instanz, die dieselbe Wurzel teilt (keine Tiefenkopie). | – | Fork mit identischer Wurzel | – |
| `boolean sharesRootWith(PersistentStateTrie other)` | Prüft, ob zwei Versionen exakt dieselbe Wurzel teilen. | `other`: andere Version | `true` bei identischer Wurzel | – |
| `void forEach(BiConsumer<String, Object> action)` | Iteriert alle Einträge (Reihenfolge durch die Hash-Struktur bestimmt, aber deterministisch). | `action`: Callback | – | – |
| `int nodeCount()` | Anzahl aller Knoten (innere Knoten und Blätter) dieser Version. | – | Knotenzahl | – |
| `static double sharedNodeRatio(PersistentStateTrie previous, PersistentStateTrie next)` | Anteil der Knoten von `next`, die identisch (per Referenz) aus `previous` übernommen wurden. | `previous`: ältere Version<br>`next`: neuere Version | geteilter Anteil in `[0, 1]` | – |

## `PerSlotNonceGenerator`

```text
final class PerSlotNonceGenerator
```

192-bit XChaCha nonces for repeated saves of one slot (`#2288`): 128 random bits fixed per generator plus a 64-bit counter, so one generator never repeats and two generators collide only if their random parts do.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LENGTH` | `int` | `24` | Nonce length in bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PerSlotNonceGenerator(SecureRandom random)` | Creates a generator. | `random`: entropy source | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] next()` | Next nonce. | – | fresh 24-byte array | – |

## `PnCounterStateValue`

```text
final class PnCounterStateValue
```

Counter for statistics across devices (`#2274`): each device only grows its own increase and decrease totals, and a merge keeps the larger ones. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PnCounterStateValue()` | Creates a counter at zero. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(String device, long delta)` | Changes the counter on one device. | `device`: device id<br>`delta`: positive or negative change | – | – |
| `void merge(PnCounterStateValue other)` | Takes over the state of another replica. | `other`: replica | – | – |
| `long value()` | Current value. | – | sum of increases minus sum of decreases | – |

## `PredictedProjectile`

```text
final class PredictedProjectile
```

Client-seitige Projektilvorhersage und Abgleich mit Server-Projektilen über Spawn-IDs (`#5057`): Beim lokalen Schuss wird sofort ein vorhergesagtes Projektil mit eindeutiger `spawnId` erzeugt. Trifft später der autoritative Server-Spawn mit derselben `spawnId` ein, verschmilzt das bestehende Projektil nahtlos ohne Doppel-Spawn und ohne sichtbaren Positionssprung (der visuelle Versatz klingt exponentiell ab). Unbestätigte Vorhersagen verfallen nach `predictionTimeoutSeconds`. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_TIMEOUT_SECONDS` | `double` | `0.5` | Standard-Ablaufzeit unbestätigter Projektilvorhersagen in Sekunden. |
| `DEFAULT_BLEND_RATE` | `double` | `18.0` | Standard-Abklingrate des visuellen Versatzes beim Verschmelzen (1/s). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictedProjectile()` | Erzeugt einen Projektil-Vorhersage-Verwalter mit Standardparametern. | – | – |
| `PredictedProjectile(double predictionTimeoutSeconds, double mergeBlendRate)` | Erzeugt einen Projektil-Vorhersage-Verwalter. | `predictionTimeoutSeconds`: Ablaufzeit unbestätigter Vorhersagen in Sekunden (`> 0`)<br>`mergeBlendRate`: exponentielle Abklingrate des visuellen Versatzes in `1/s` (`> 0`) | `IllegalArgumentException`: bei nicht positiven Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long spawnPredicted(Vec3 origin, Vec3 velocity, double nowSeconds)` | Spawnt sofort ein lokal vorhergesagtes Projektil und vergibt eine eindeutige `spawnId`. | `origin`: Startposition<br>`velocity`: Startgeschwindigkeit in m/s<br>`nowSeconds`: aktuelle Client-Zeit in Sekunden | vergebene `spawnId` zur Übermittlung an den Server | – |
| `boolean reconcileServerSpawn(long spawnId, int serverEntityId, Vec3 serverPosition, Vec3 serverVelocity, double serverAgeSeconds, double nowSeconds)` | Gleicht einen autoritativen Server-Projektil-Spawn mit lokalen Vorhersagen ab. Existiert bereits ein Projektil mit derselben `spawnId`, werden Server-ID, Position und Geschwindigkeit nahtlos übernommen, ohne ein zweites Projektil oder ein weiteres sichtbares Spawn-Ereignis auszulösen. | `spawnId`: vom Schützen mitgesendete Spawn-ID (`<= 0` für fremde Projektile)<br>`serverEntityId`: autoritative Entitäts-ID des Servers (`>= 0`)<br>`serverPosition`: autoritative Position<br>`serverVelocity`: autoritative Geschwindigkeit<br>`serverAgeSeconds`: Alter des Projektils auf dem Server in Sekunden (`>= 0`)<br>`nowSeconds`: aktuelle Client-Zeit in Sekunden | `true`, wenn ein vorhergesagtes Projektil verschmolzen wurde; `false` bei neuem Fremd-Spawn | – |
| `boolean reconcileServerUpdate(int serverEntityId, Vec3 serverPosition, Vec3 serverVelocity)` | Aktualisiert ein bereits bekanntes Server-Projektil unter Erhalt der visuellen Stetigkeit. | `serverEntityId`: Server-Entitäts-ID<br>`serverPosition`: autoritative Position<br>`serverVelocity`: autoritative Geschwindigkeit | `true`, wenn das Projektil existiert | – |
| `boolean despawnServer(int serverEntityId)` | Entfernt ein Projektil anhand seiner Server-Entitäts-ID. | `serverEntityId`: Server-Entitäts-ID | `true`, wenn ein Projektil entfernt wurde | – |
| `void step(double dtSeconds, double nowSeconds)` | Simuliert alle aktiven Projektile um `dtSeconds` vorwärts, lässt Verschmelzungsversätze abklingen und bereinigt abgelaufene unbestätigte Vorhersagen. | `dtSeconds`: Zeitschritt in Sekunden (`>= 0`)<br>`nowSeconds`: aktuelle Zeit in Sekunden | – | – |
| `PredictedProjectile.Snapshot bySpawnId(long spawnId)` | Momentaufnahme eines Projektils über seine `spawnId`. | `spawnId`: client-seitige Spawn-ID | Snapshot oder `null` | – |
| `PredictedProjectile.Snapshot byServerEntityId(int serverEntityId)` | Momentaufnahme eines Projektils über seine Server-Entitäts-ID. | `serverEntityId`: autoritative Entitäts-ID | Snapshot oder `null` | – |
| `List<PredictedProjectile.Snapshot> activeProjectiles()` | Unveränderliche Liste aller aktuell aktiven Projektile. | – | aktive Projektile | – |
| `PredictedProjectile.Stats stats()` | Aktuelle Diagnosezähler. | – | Statistik | – |

## `PredictedProjectile.Authority`

```text
static final enum PredictedProjectile.Authority
```

Autoritätsstatus eines verfolgten Projektils.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PREDICTED` | Lokal vorhergesagt, noch nicht vom Server bestätigt. |
| `CONFIRMED` | Vorhergesagt und mit einem autoritativen Server-Projektil verschmolzen. |
| `REMOTE` | Autoritativer Spawn eines anderen Spielers ohne lokale Vorhersage. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PredictedProjectile.Authority[] values()` | – | – | – | – |
| `static PredictedProjectile.Authority valueOf(String name)` | – | `name` | – | – |

## `PredictedProjectile.Snapshot`

```text
static final record PredictedProjectile.Snapshot
```

Unveränderliche Momentaufnahme eines aktiven Projektils.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `spawnId` | `long` | client-seitige Korrelations-ID (`0` bei rein fremden Projektilen) |
| `serverEntityId` | `int` | autoritative Server-Entitäts-ID (`-1`, solange unbestätigt) |
| `position` | `Vec3` | logische (vorhergesagte oder autoritative) Position |
| `visualPosition` | `Vec3` | geglättete Darstellungsposition |
| `velocity` | `Vec3` | Geschwindigkeit in m/s |
| `ageSeconds` | `double` | Alter des Projektils in Sekunden |
| `authority` | `PredictedProjectile.Authority` | Autoritätsstatus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(long spawnId, int serverEntityId, Vec3 position, Vec3 visualPosition, Vec3 velocity, double ageSeconds, PredictedProjectile.Authority authority)` | – | `spawnId`<br>`serverEntityId`<br>`position`<br>`visualPosition`<br>`velocity`<br>`ageSeconds`<br>`authority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long spawnId()` | – | – | – | – |
| `int serverEntityId()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 visualPosition()` | – | – | – | – |
| `Vec3 velocity()` | – | – | – | – |
| `double ageSeconds()` | – | – | – | – |
| `PredictedProjectile.Authority authority()` | – | – | – | – |

## `PredictedProjectile.Stats`

```text
static final record PredictedProjectile.Stats
```

Diagnosezähler für Spawn- und Verschmelzungsvorgänge.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `activeCount` | `int` | aktuell aktive Projektile |
| `predictedSpawns` | `long` | Anzahl lokal vorhergesagter Spawns |
| `mergedSpawns` | `long` | Anzahl nahtlos verschmolzener Server-Bestätigungen |
| `remoteSpawns` | `long` | Anzahl fremder Projektile ohne lokale Vorhersage |
| `expiredPredictions` | `long` | Anzahl abgelaufener unbestätigter Vorhersagen |
| `visibleSpawnEvents` | `long` | Gesamtzahl sichtbarer Spawn-Ereignisse (bleibt beim Verschmelzen unverändert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stats(int activeCount, long predictedSpawns, long mergedSpawns, long remoteSpawns, long expiredPredictions, long visibleSpawnEvents)` | – | `activeCount`<br>`predictedSpawns`<br>`mergedSpawns`<br>`remoteSpawns`<br>`expiredPredictions`<br>`visibleSpawnEvents` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int activeCount()` | – | – | – | – |
| `long predictedSpawns()` | – | – | – | – |
| `long mergedSpawns()` | – | – | – | – |
| `long remoteSpawns()` | – | – | – | – |
| `long expiredPredictions()` | – | – | – | – |
| `long visibleSpawnEvents()` | – | – | – | – |

## `PredictionReconciler`

```text
final class PredictionReconciler<S, I>
```

Client-seitige Vorhersage mit Server-Reconciliation (`#5037`): Der Client simuliert eigene Eingaben sofort (`predict`), puffert sie mit fortlaufender Sequenznummer und spielt nach einer Server-Korrektur (`reconcile`) alle noch unbestätigten Eingaben auf dem autoritativen Zustand neu ab. Der `Simulator` muss deterministisch und derselbe wie auf dem Server sein; die Korrektur ist der mit `distance` gemessene Abstand zwischen dem bisher angezeigten und dem neu berechneten Zustand. Nicht thread-sicher (gehört dem Simulations-Thread).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictionReconciler(S initial, PredictionReconciler.Simulator<S, I> simulator, ToDoubleBiFunction<S, S> distance)` | Erzeugt den Reconciler. | `initial`: Anfangszustand<br>`simulator`: deterministischer Simulationsschritt<br>`distance`: Abstandsmaß zwischen zwei Zuständen (z. B. Meter) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int predict(I input)` | Wendet eine Eingabe sofort lokal an und puffert sie bis zur Bestätigung. | `input`: Eingabe | Sequenznummer (ab 1), die zusammen mit der Eingabe an den Server gesendet wird | – |
| `double reconcile(int acknowledgedSequence, S authoritative)` | Verarbeitet einen autoritativen Zustand: Bestätigte Eingaben werden verworfen, die unbestätigten auf dem Serverzustand neu abgespielt. | `acknowledgedSequence`: höchste vom Server verarbeitete Sequenznummer<br>`authoritative`: Serverzustand nach dieser Eingabe | Korrekturdistanz zwischen bisherigem und neuem vorhergesagtem Zustand (0 = keine Abweichung) | – |
| `S state()` | Aktuell angezeigter (vorhergesagter) Zustand. | – | vorhergesagter Zustand | – |
| `int pendingInputs()` | Anzahl der noch unbestätigten Eingaben. | – | Länge des Eingabepuffers | – |
| `double maxCorrection()` | Größte bisher aufgetretene Korrektur. | – | maximale Korrekturdistanz | – |
| `long replayedInputs()` | Gesamtzahl der bei Korrekturen neu abgespielten Eingaben. | – | Anzahl Wiederholungen | – |

## `PredictionReconciler.Simulator`

```text
static interface PredictionReconciler.Simulator<S, I>
```

Ein deterministischer Simulationsschritt (feste Schrittweite).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `S step(S state, I input)` | Berechnet den Folgezustand. | `state`: Zustand vor dem Schritt<br>`input`: Eingabe dieses Schritts | Zustand nach dem Schritt | – |

## `PreferencesState`

```text
final class PreferencesState
```

Tier 4 cross-save user preferences persisted as human-readable JSON in `saves/preferences.json`. Stores audio channel volumes, typewriter and auto-forward timing, skip behavior, display/render mode, language, dialogue presentation mode, and accessibility options.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"preferences.json"` | Standard preferences file name inside the saves directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreferencesState()` | Creates a `PreferencesState` initialized with engine defaults. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PreferencesState load(Path savesDir)` | Loads user preferences from `savesDir/preferences.json`, returning a fresh instance with default values if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`) | loaded and normalized `PreferencesState` | `IOException`: if the file exists but cannot be read or parsed |
| `void save(Path savesDir)` | Saves user preferences atomically (temp write + move) to `savesDir/preferences.json`. | `savesDir`: saves directory path (must not be `null`) | – | `IOException`: if creating directories or writing the file fails |
| `void normalizeDefaults()` | Normalizes out-of-range or missing configuration fields to safe defaults. | – | – | – |
| `void resetToDefaults()` | Resets all user preferences back to clean engine factory defaults (`#0552`). | – | – | – |
| `void resetToDefaults(Path savesDir)` | Resets all user preferences to defaults and atomically persists them to `savesDir`. | `savesDir`: saves directory where `preferences.json` is written | – | `IOException`: if writing the reset file fails |
| `float getMasterVolume()` | Returns the master volume. | – | master volume in `[0, 1]` | – |
| `void setMasterVolume(float masterVolume)` | Sets the master volume. | `masterVolume`: master volume in `[0, 1]` | – | – |
| `float getMusicVolume()` | Returns the music volume. | – | music volume in `[0, 1]` | – |
| `void setMusicVolume(float musicVolume)` | Sets the music volume. | `musicVolume`: music volume in `[0, 1]` | – | – |
| `float getSoundVolume()` | Returns the sound effect volume. | – | sound effect volume in `[0, 1]` | – |
| `void setSoundVolume(float soundVolume)` | Sets the sound effect volume. | `soundVolume`: sound effect volume in `[0, 1]` | – | – |
| `float getVoiceVolume()` | Returns the voice volume. | – | voice volume in `[0, 1]` | – |
| `void setVoiceVolume(float voiceVolume)` | Sets the voice volume. | `voiceVolume`: voice volume in `[0, 1]` | – | – |
| `float getAmbientVolume()` | Returns the ambient audio volume. | – | ambient audio volume in `[0, 1]` | – |
| `void setAmbientVolume(float ambientVolume)` | Sets the ambient audio volume. | `ambientVolume`: ambient audio volume in `[0, 1]` | – | – |
| `float getTextSpeedCps()` | Returns the typewriter text speed. | – | typewriter speed in characters per second (`0` for instant) | – |
| `void setTextSpeedCps(float textSpeedCps)` | Sets the typewriter text speed. | `textSpeedCps`: typewriter speed in characters per second | – | – |
| `float getAutoForwardDelaySeconds()` | Returns the auto-forward delay in seconds. | – | auto-forward delay in seconds | – |
| `void setAutoForwardDelaySeconds(float autoForwardDelaySeconds)` | Sets the auto-forward delay in seconds. | `autoForwardDelaySeconds`: auto-forward delay in seconds | – | – |
| `boolean isSkipUnread()` | Returns whether unread lines may be skipped. | – | whether unread lines may be skipped | – |
| `void setSkipUnread(boolean skipUnread)` | Sets whether unread lines may be skipped. | `skipUnread`: whether unread lines may be skipped | – | – |
| `boolean isSkipAfterChoices()` | Returns whether skip continues after menu choices. | – | whether skip continues automatically after player menu choices | – |
| `void setSkipAfterChoices(boolean skipAfterChoices)` | Sets whether skip continues after menu choices. | `skipAfterChoices`: whether skip continues after choices | – | – |
| `boolean isFullscreen()` | Returns whether fullscreen display is enabled. | – | whether fullscreen display is enabled | – |
| `void setFullscreen(boolean fullscreen)` | Sets whether fullscreen display is enabled. | `fullscreen`: fullscreen display flag | – | – |
| `String getRenderMode()` | Returns the render backend mode. | – | render backend mode (`"2D"` or `"3D"`) | – |
| `void setRenderMode(String renderMode)` | Sets the render backend mode. | `renderMode`: render backend mode (`"2D"` or `"3D"`) | – | – |
| `String getLanguage()` | Returns the active translation language identifier. | – | active translation language identifier | – |
| `void setLanguage(String language)` | Sets the active translation language identifier. | `language`: translation language identifier | – | – |
| `String getDialogueMode()` | Returns the preferred dialogue presentation mode. | – | preferred dialogue presentation mode (`"ADV"`, `"NVL"`, `"BUBBLE"`) | – |
| `void setDialogueMode(String dialogueMode)` | Sets the preferred dialogue presentation mode. | `dialogueMode`: preferred dialogue presentation mode | – | – |
| `boolean isSelfVoicing()` | Returns whether self-voicing TTS mode is enabled. | – | whether TTS / self-voicing accessibility mode is enabled | – |
| `void setSelfVoicing(boolean selfVoicing)` | Sets whether self-voicing TTS mode is enabled. | `selfVoicing`: self-voicing accessibility flag | – | – |
| `String getColorVision()` | Farbfehlsichtigkeit für die Korrektur (`#1834`). | – | `none`, `protanopia`, `deuteranopia` oder `tritanopia` | – |
| `void setColorVision(String value)` | Setzt die Farbfehlsichtigkeit; Unbekanntes wird zu `none`. | `value`: Wert | – | – |
| `boolean isHighContrastDyslexiaFont()` | Returns whether high-contrast and dyslexia-friendly font mode is enabled. | – | whether high-contrast &amp; dyslexia-friendly font mode is enabled | – |
| `void setHighContrastDyslexiaFont(boolean highContrastDyslexiaFont)` | Sets whether high-contrast and dyslexia-friendly font mode is enabled. | `highContrastDyslexiaFont`: dyslexia/high-contrast accessibility flag | – | – |
| `float getUiTextScale()` | Returns the UI accessibility text scale multiplier. | – | UI accessibility text scale multiplier | – |
| `void setUiTextScale(float uiTextScale)` | Sets the UI accessibility text scale multiplier. | `uiTextScale`: UI accessibility text scale multiplier (`> 0`) | – | – |
| `float getGamepadDeadzone()` | Returns the configured analog gamepad deadzone threshold. | – | deadzone threshold in `[0.0, 0.95]` | – |
| `void setGamepadDeadzone(float gamepadDeadzone)` | Sets the analog gamepad deadzone threshold. | `gamepadDeadzone`: deadzone threshold in `[0.0, 0.95]` | – | – |
| `String getActionBar()` | Aktionsleiste (`#2489`). | – | `off`, `pill` oder `one_hand` | – |
| `void setActionBar(String value)` | Wählt die Aktionsleiste; Unbekanntes schaltet sie ab. | `value`: `off`, `pill` oder `one_hand` | – | – |
| `float getAxialDeadzone()` | Innere Totzone je Stick-Achse (`#2458`); derselbe Wert wie `getGamepadDeadzone()`. | – | Schwelle | – |
| `void setAxialDeadzone(float value)` | Setzt die innere Totzone je Stick-Achse. | `value`: Schwelle in `[0.0, 0.95]` | – | – |
| `float getStickOuterThreshold()` | Ausschlag, ab dem ein Stick als voll ausgelenkt gilt (`#2458`). | – | `[0.7, 1.0]` | – |
| `void setStickOuterThreshold(float value)` | Setzt den äußeren Anschlag der Sticks. | `value`: Ausschlag, wird auf `[0.7, 1.0]` begrenzt | – | – |
| `float getTextboxOpacity()` | Returns dialogue textbox background opacity in `[0.0, 1.0]`. | – | textbox opacity | – |
| `void setTextboxOpacity(float textboxOpacity)` | Sets dialogue textbox background opacity in `[0.0, 1.0]`. | `textboxOpacity`: opacity in `[0.0, 1.0]` | – | – |
| `int getDoubleClickMs()` | Liefert: Doppelklick-Fenster in ms (150 bis 800, 0 = Standard, #1996). | – | Wert | – |
| `void setDoubleClickMs(int value)` | Setzt: Doppelklick-Fenster in ms (150 bis 800, 0 = Standard, #1996). | `value`: Wert | – | – |
| `int getKeyRepeatDelayMs()` | Liefert: Verzögerung der Tastenwiederholung in ms (0 = System, #1996). | – | Wert | – |
| `void setKeyRepeatDelayMs(int value)` | Setzt: Verzögerung der Tastenwiederholung in ms (0 = System, #1996). | `value`: Wert | – | – |
| `int getKeyRepeatRate()` | Liefert: Tastenwiederholungen je Sekunde (0 = System, #1996). | – | Wert | – |
| `void setKeyRepeatRate(int value)` | Setzt: Tastenwiederholungen je Sekunde (0 = System, #1996). | `value`: Wert | – | – |
| `int getLongPressMs()` | Liefert: Long-Press-Dauer in ms (0 = Standard, #1996). | – | Wert | – |
| `void setLongPressMs(int value)` | Setzt: Long-Press-Dauer in ms (0 = Standard, #1996). | `value`: Wert | – | – |
| `boolean isStaticStatusVignette()` | Liefert: Status-Randfärbung steht still statt zu pulsieren (#1995). | – | Wert | – |
| `void setStaticStatusVignette(boolean value)` | Setzt: Status-Randfärbung steht still statt zu pulsieren (#1995). | `value`: Wert | – | – |
| `boolean isPauseOnFocusLoss()` | Liefert: Spiel hält bei Fokusverlust an (#2000). | – | Wert | – |
| `void setPauseOnFocusLoss(boolean value)` | Setzt: Spiel hält bei Fokusverlust an (#2000). | `value`: Wert | – | – |
| `boolean isResumeOnClick()` | Liefert: nach Fokusverlust erst auf Klick fortsetzen (#2000). | – | Wert | – |
| `void setResumeOnClick(boolean value)` | Setzt: nach Fokusverlust erst auf Klick fortsetzen (#2000). | `value`: Wert | – | – |
| `boolean isReduceMotion()` | Returns whether reduced-motion accessibility mode is enabled. | – | `true` when reduced motion is active | – |
| `void setReduceMotion(boolean reduceMotion)` | Sets reduced-motion accessibility mode. | `reduceMotion`: `true` to suppress flashes/shakes and snap UI hovers | – | – |
| `int getSafezoneMarginPx()` | Returns edge HUD safezone margin in pixels `[0..64]`. | – | safezone margin in pixels | – |
| `void setSafezoneMarginPx(int safezoneMarginPx)` | Sets edge HUD safezone margin in pixels clamped to `[0..64]`. | `safezoneMarginPx`: safezone margin in pixels | – | – |
| `String getAccessibilityCursorStyle()` | Returns accessibility cursor style (`DEFAULT`, `LARGE_YELLOW`, `INVERTED`). | – | cursor style identifier | – |
| `void setAccessibilityCursorStyle(String accessibilityCursorStyle)` | Sets accessibility cursor style (`DEFAULT`, `LARGE_YELLOW`, `INVERTED`). | `accessibilityCursorStyle`: cursor style identifier | – | – |
| `String getTextBackdropMode()` | Returns dialogue text backdrop mode (`BOX`, `DARK_STRIP`, `NONE`). | – | text backdrop mode | – |
| `void setTextBackdropMode(String textBackdropMode)` | Sets dialogue text backdrop mode (`BOX`, `DARK_STRIP`, `NONE`). | `textBackdropMode`: backdrop mode name | – | – |
| `boolean isSafeLetterboxUltrawide()` | Returns whether ultrawide safe-letterbox expansion is enabled. | – | `true` when 21:9 expansion is permitted | – |
| `void setSafeLetterboxUltrawide(boolean safeLetterboxUltrawide)` | Sets ultrawide safe-letterbox expansion toggle. | `safeLetterboxUltrawide`: expansion flag | – | – |
| `boolean isChoiceNumberHotkeysEnabled()` | Returns whether 1..9 numeric hotkeys are enabled in choice menus. | – | `true` when numeric choice hotkeys are enabled | – |
| `void setChoiceNumberHotkeysEnabled(boolean choiceNumberHotkeysEnabled)` | Sets whether 1..9 numeric hotkeys are enabled in choice menus. | `choiceNumberHotkeysEnabled`: numeric hotkeys toggle | – | – |
| `static float toPerceptualGain(float linear)` | Converts a normalized linear volume slider value `[0, 1]` to a perceptual gain curve (`v^2`) for smooth low-volume control (`#0442`). | `linear`: linear slider value in `[0, 1]` | perceptual gain multiplier in `[0, 1]` | – |
| `float getUiVolume()` | Returns UI sound effect volume in `[0, 1]`. | – | UI SFX volume | – |
| `void setUiVolume(float uiVolume)` | Sets UI sound effect volume in `[0, 1]`. | `uiVolume`: UI SFX volume | – | – |
| `boolean isMuteOnFocusLoss()` | Returns whether audio mutes smoothly when the window loses focus. | – | `true` if focus-loss mute is enabled | – |
| `void setMuteOnFocusLoss(boolean muteOnFocusLoss)` | Enables or disables smooth muting when the window loses focus. | `muteOnFocusLoss`: focus-loss mute flag | – | – |
| `boolean isStopVoiceOnAdvance()` | Returns whether active voice clips stop when advancing dialogue. | – | `true` to interrupt active voice on advance | – |
| `void setStopVoiceOnAdvance(boolean stopVoiceOnAdvance)` | Configures whether active voice clips stop when advancing dialogue. | `stopVoiceOnAdvance`: interrupt flag | – | – |
| `boolean isMonoAudio()` | Returns whether stereo audio is folded down to mono for accessibility. | – | `true` when mono downmix is active | – |
| `void setMonoAudio(boolean monoAudio)` | Enables or disables accessibility mono audio downmix. | `monoAudio`: mono downmix flag | – | – |
| `boolean isAccessibilityAudioCues()` | Returns whether accessibility screen-reader navigation sound cues are enabled. | – | `true` when accessibility audio cues are enabled | – |
| `void setAccessibilityAudioCues(boolean accessibilityAudioCues)` | Enables or disables accessibility screen-reader navigation sound cues. | `accessibilityAudioCues`: accessibility audio cue flag | – | – |
| `boolean isAutosaveOnQuit()` | Returns whether automatic saving on quit / close is enabled (`#0526`). | – | `true` if autosave-on-quit is enabled | – |
| `void setAutosaveOnQuit(boolean autosaveOnQuit)` | Enables or disables automatic saving on normal game exit. | `autosaveOnQuit`: autosave-on-quit toggle | – | – |
| `double getAutoReadVoiceWaitSeconds()` | Returns extra auto-read wait time in seconds after a voice clip finishes (`#0553`). | – | post-voice wait seconds in `[0, 10]` | – |
| `void setAutoReadVoiceWaitSeconds(double autoReadVoiceWaitSeconds)` | Sets extra auto-read wait time in seconds after a voice clip finishes. | `autoReadVoiceWaitSeconds`: wait duration clamped to `[0, 10]` | – | – |
| `String getSaveSlotSortMode()` | Returns save-slot sorting mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`) (`#0580`). | – | save-slot sort mode | – |
| `void setSaveSlotSortMode(String saveSlotSortMode)` | Sets save-slot sorting mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`). | `saveSlotSortMode`: sort mode identifier | – | – |
| `boolean isInvertCameraY()` | Returns whether camera Y axis is inverted for 3D / pan controls (`#0622`). | – | `true` if Y axis is inverted | – |
| `void setInvertCameraY(boolean invertCameraY)` | Sets whether camera Y axis is inverted for 3D / pan controls. | `invertCameraY`: invert Y flag | – | – |
| `float getCameraSensitivity()` | Returns camera mouse/stick sensitivity multiplier in `[0.2, 3.0]` (`#0623`). | – | sensitivity multiplier | – |
| `void setCameraSensitivity(float cameraSensitivity)` | Sets camera mouse/stick sensitivity multiplier clamped to `[0.2, 3.0]`. | `cameraSensitivity`: sensitivity multiplier | – | – |
| `boolean isScrollWheelRollbackEnabled()` | Returns whether scroll-wheel up triggers rollback (`#0602`). | – | `true` when mouse wheel rollback is enabled | – |
| `void setScrollWheelRollbackEnabled(boolean scrollWheelRollbackEnabled)` | Enables or disables scroll-wheel rollback/roll-forward. | `scrollWheelRollbackEnabled`: toggle flag | – | – |
| `String getRightClickBehavior()` | Returns right-click behavior (`"MENU"` or `"ROLLBACK"`) (`#0638`). | – | right-click mode | – |
| `void setRightClickBehavior(String rightClickBehavior)` | Sets right-click behavior (`"MENU"` or `"ROLLBACK"`). | `rightClickBehavior`: mode string | – | – |
| `boolean isTouchControlsEnabled()` | Returns whether optional on-screen touch controls overlay is enabled (`#0607`). | – | `true` if enabled | – |
| `void setTouchControlsEnabled(boolean touchControlsEnabled)` | Enables or disables optional on-screen touch controls overlay. | `touchControlsEnabled`: touch controls flag | – | – |
| `boolean isSimplifyHoldInputs()` | Returns whether mash inputs are replaced with accessibility hold actions (`#0609`). | – | `true` if simplified hold mode is enabled | – |
| `void setSimplifyHoldInputs(boolean simplifyHoldInputs)` | Enables or disables simplified accessibility hold mode for timed mash prompts. | `simplifyHoldInputs`: hold accessibility flag | – | – |
| `boolean isToggleSkipSprintMode()` | Returns whether skip/sprint uses toggle mode instead of holding keys (`#0627`). | – | `true` for toggle mode | – |
| `void setToggleSkipSprintMode(boolean toggleSkipSprintMode)` | Sets toggle vs hold mode for skip and sprint inputs. | `toggleSkipSprintMode`: toggle flag | – | – |
| `boolean isHideCursorOnGamepad()` | Returns whether the cursor hides automatically when using gamepad navigation (`#0614`). | – | `true` to hide cursor on gamepad inactivity | – |
| `void setHideCursorOnGamepad(boolean hideCursorOnGamepad)` | Enables or disables cursor hiding after mouse inactivity on gamepad input. | `hideCursorOnGamepad`: hide flag | – | – |
| `int getMinClickIntervalMs()` | Returns mouse switch debounce interval in milliseconds `[0, 80]` (`#0628`). | – | minimum interval between clicks in milliseconds | – |
| `void setMinClickIntervalMs(int minClickIntervalMs)` | Sets mouse switch debounce interval clamped to `[0, 80]` ms. | `minClickIntervalMs`: minimum click interval ms | – | – |
| `boolean isDisableBackspaceTrigger()` | Returns whether Backspace rollback trigger is disabled to prevent accidental triggers (`#0676`). | – | `true` if Backspace trigger is disabled | – |
| `void setDisableBackspaceTrigger(boolean disableBackspaceTrigger)` | Enables or disables disabling Backspace rollback trigger. | `disableBackspaceTrigger`: disable flag | – | – |
| `float getLineSpacing()` | Returns typography line-height multiplier in `[1.0, 2.2]` (`#0693`). | – | line spacing factor | – |
| `void setLineSpacing(float lineSpacing)` | Sets typography line-height multiplier clamped to `[1.0, 2.2]`. | `lineSpacing`: line spacing factor | – | – |
| `float getLetterSpacing()` | Returns extra per-character horizontal tracking in pixels `[0.0, 8.0]` (`#0693`). | – | letter spacing in px | – |
| `void setLetterSpacing(float letterSpacing)` | Sets extra per-character horizontal tracking clamped to `[0.0, 8.0]` pixels. | `letterSpacing`: letter spacing in px | – | – |
| `boolean isTextCharFadeInEnabled()` | Returns whether smooth 80 ms per-character typewriter fade-in is enabled (`#0744`). | – | `true` if character fade-in is enabled | – |
| `void setTextCharFadeInEnabled(boolean textCharFadeInEnabled)` | Enables or disables smooth per-character typewriter fade-in. | `textCharFadeInEnabled`: fade-in toggle | – | – |
| `boolean isSharedReadLinesAcrossLanguages()` | Returns whether seen dialogue line history is shared across language switches (`#0760`). | – | `true` when shared via stable `lineId` | – |
| `void setSharedReadLinesAcrossLanguages(boolean sharedReadLinesAcrossLanguages)` | Sets whether seen dialogue history is shared across languages or separated per language. | `sharedReadLinesAcrossLanguages`: share toggle | – | – |
| `float getDisplayGamma()` | Returns calibrated display gamma in `[0.5, 2.2]` (`#1007`). | – | calibrated display gamma | – |
| `void setDisplayGamma(float displayGamma)` | Sets calibrated display gamma clamped to `[0.5, 2.2]` (`#1007`). | `displayGamma`: display gamma value | – | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `boolean isChoiceStatHints()` | Stat-Hinweise an Entscheidungen (#1900). | – | `true`, wenn aktiv | – |
| `void setChoiceStatHints(boolean choiceStatHints)` | Schaltet: Stat-Hinweise an Entscheidungen (#1900). | `choiceStatHints`: aktiv | – | – |
| `double getSwitchScanSeconds()` | Taktintervall der Ein-Tasten-Bedienung (`#1881`). | – | Sekunden; `0` = ausgeschaltet | – |
| `void setSwitchScanSeconds(double seconds)` | Schaltet die Ein-Tasten-Bedienung (`#1881`). | `seconds`: Taktintervall, höchstens `10`; `0` oder ungültig schaltet aus | – | – |
| `boolean isFlashProtection()` | Blitzschutz (`#1882`): dämpft schnelle Helligkeitswechsel in Bühne und Oberfläche. | – | `true`, wenn aktiv (Voreinstellung) | – |
| `void setFlashProtection(boolean flashProtection)` | Schaltet den Blitzschutz (`#1882`). | `flashProtection`: aktiv | – | – |
| `float getUiScale()` | UI-Skalierung des Layouts (`#1960`). | – | Faktor von 0,75 bis 1,75 | – |
| `void setUiScale(float uiScale)` | Setzt die UI-Skalierung (`#1960`). | `uiScale`: Faktor, wird auf 0,75 bis 1,75 geklemmt | – | – |
| `double getDwellClickSeconds()` | Verweildauer des Verweil-Klicks (`#1954`). | – | Sekunden, `0` bedeutet aus | – |
| `void setDwellClickSeconds(double seconds)` | Setzt die Verweildauer (`#1954`). | `seconds`: Sekunden von 0,3 bis 2,0; `0` schaltet ab | – | – |
| `boolean isWireframeSkin()` | Kontur-Skin ohne Texturen (`#1956`). | – | `true`, wenn aktiv | – |
| `void setWireframeSkin(boolean wireframeSkin)` | Schaltet den Kontur-Skin (`#1956`). | `wireframeSkin`: aktiv | – | – |
| `String getDeviceProfile()` | Gerätevoreinstellung für Ränder und Skalierung (`#1958`). | – | Profilname, `auto` erkennt nach Auflösung | – |
| `void setDeviceProfile(String deviceProfile)` | Wählt die Gerätevoreinstellung (`#1958`). | `deviceProfile`: Profilname | – | – |
| `boolean isMotionStageShake()` | Bühnen-Erschütterung (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionStageShake(boolean motionStageShake)` | Schaltet: Bühnen-Erschütterung (#1911). | `motionStageShake`: aktiv | – | – |
| `boolean isMotionUiParallax()` | UI-Parallaxe (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionUiParallax(boolean motionUiParallax)` | Schaltet: UI-Parallaxe (#1911). | `motionUiParallax`: aktiv | – | – |
| `boolean isMotionAutoScroll()` | Auto-Scrollen (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionAutoScroll(boolean motionAutoScroll)` | Schaltet: Auto-Scrollen (#1911). | `motionAutoScroll`: aktiv | – | – |
| `boolean isMotionSpringOvershoot()` | Feder-Überschwingen (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionSpringOvershoot(boolean motionSpringOvershoot)` | Schaltet: Feder-Überschwingen (#1911). | `motionSpringOvershoot`: aktiv | – | – |
| `String getCaptionPreset()` | Untertitel-Vorgabe (`#1987`). | – | Name aus `CaptionStylePresetsBar.Preset`; leer ohne Wahl | – |
| `void setCaptionPreset(String value)` | Setzt die Untertitel-Vorgabe. | `value`: Name oder leer | – | – |
| `float getCaptionScale()` | Untertitelgröße (`#2753`). | – | Faktor | – |
| `void setCaptionScale(float value)` | Setzt die Untertitelgröße. | `value`: Faktor von 0,75 bis 2 | – | – |
| `float getCaptionOpacity()` | Deckkraft der Untertitel-Box (`#2753`). | – | 0 bis 1; negativ folgt der Vorgabe | – |
| `void setCaptionOpacity(float value)` | Setzt die Deckkraft der Untertitel-Box. | `value`: 0 bis 1; negativ folgt der Vorgabe | – | – |
| `boolean isCaptionSpeakerPrefix()` | Sprechername vor dem Untertitel (`#2753`). | – | an oder aus | – |
| `void setCaptionSpeakerPrefix(boolean value)` | Schaltet den Sprechernamen vor Untertiteln. | `value`: an oder aus | – | – |
| `boolean isVerticalReading()` | Lesemodus Tategaki statt Yokogaki (`#2750`). | – | Vorgabe des Spielers | – |
| `void setVerticalReading(boolean value)` | Wählt Tategaki oder Yokogaki. | `value`: senkrecht | – | – |
| `boolean isVerticalTextActive()` | Ob jetzt senkrecht gesetzt wird: gewählt und Japanisch oder Chinesisch aktiv. | – | senkrecht | – |
| `static boolean supportsVerticalText(String language)` | Ob die Sprache senkrecht geschrieben werden kann. | `language`: Sprachname oder Kürzel | Japanisch oder Chinesisch | – |
| `boolean isVoiceSubtitles()` | Ob vertonte Zeilen auch als Text erscheinen (`#2691`). | – | Vorgabe des Spielers | – |
| `void setVoiceSubtitles(boolean value)` | Schaltet den Text vertonter Zeilen. | `value`: anzeigen | – | – |
| `boolean isClickRipples()` | Ringe um Mausklicks (`#1979`). | – | an oder aus | – |
| `void setClickRipples(boolean value)` | Schaltet die Klick-Ringe. | `value`: an oder aus | – | – |
| `boolean isBionicReading()` | Lesehilfe: Wortanfänge fett (`#2773`). | – | `true`, wenn eingeschaltet | – |
| `void setBionicReading(boolean value)` | Schaltet die Lesehilfe. | `value`: `true` für fette Wortanfänge | – | – |
| `boolean isStreamerMode()` | Maskiert Pfade und Namen für Aufnahmen (`#1966`). | – | ob der Streamer-Modus läuft | – |
| `void setStreamerMode(boolean value)` | Schaltet den Streamer-Modus. | `value`: an oder aus | – | – |
| `boolean isUiRumble()` | Barrierefreiheit: Rumble-Impulse der Oberfläche (`#1975`). | – | ob sie erlaubt sind | – |
| `void setUiRumble(boolean value)` | Erlaubt oder sperrt Rumble-Impulse der Oberfläche. | `value`: an oder aus | – | – |
| `Map<String, String> getHudLayout()` | Vom Spieler angeordnete HUD-Elemente (`#1967`): Kennung auf `"ankerX,ankerY,größe,sichtbar"`. | – | Kopie | – |
| `void setHudLayout(Map<String, String> value)` | Ersetzt die HUD-Anordnung. | `value`: Einträge | – | – |
| `String getSecondSubtitleLanguage()` | Language of the second subtitle line (`#2080`). | – | language name, `original` for the script text, or empty when off | – |
| `void setSecondSubtitleLanguage(String value)` | Sets the language of the second subtitle line. | `value`: language name, `original`, or empty to switch it off | – | – |
| `float getSecondSubtitleSize()` | Font size of the second line. | – | size in logical pixels, `14..48` | – |
| `void setSecondSubtitleSize(float value)` | Sets the font size of the second line. | `value`: size in logical pixels | – | – |
| `String getSecondSubtitleColor()` | Color of the second line. | – | `#rrggbb` | – |
| `void setSecondSubtitleColor(String value)` | Sets the color of the second line. | `value`: `#rrggbb` | – | – |
| `boolean isSecondSubtitleAbove()` | Position of the second line. | – | `true` above the primary line, otherwise below | – |
| `void setSecondSubtitleAbove(boolean value)` | Sets the position of the second line. | `value`: `true` above the primary line | – | – |
| `int getAvOffsetMillis()` | Audio/video offset from the calibration assistant (`#2109`). | – | milliseconds in `[-300, 300]`; positive means the audio is heard late | – |
| `void setAvOffsetMillis(int millis)` | Stores the audio/video offset. | `millis`: milliseconds, clamped to `[-300, 300]` | – | – |
| `boolean isAudioDescription()` | Whether the audio description track plays (`#2199`). | – | `true` when switched on | – |
| `void setAudioDescription(boolean value)` | Switches the audio description track. | `value`: `true` to play it | – | – |
| `boolean isAccessibilitySdhCaptions()` | Returns whether sound and music cues are captioned for deaf and hard-of-hearing players (`#2692`). | – | `true` when switched on | – |
| `void setAccessibilitySdhCaptions(boolean value)` | Switches the SDH cues. | `value`: `true` to caption them as `[cue]` | – | – |

## `PrimitiveTypedArrayCodec`

```text
final class PrimitiveTypedArrayCodec
```

Writes primitive arrays directly into bytes, without boxing a single element (`#2255`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(int[] values)` | Encodes an `int[]`. | `values`: array | big-endian bytes | – |
| `static byte[] encode(double[] values)` | Encodes a `double[]`. | `values`: array | big-endian bytes | – |
| `static int[] decodeInts(byte[] data)` | Decodes an `int[]`. | `data`: encoded bytes | array | – |
| `static double[] decodeDoubles(byte[] data)` | Decodes a `double[]`. | `data`: encoded bytes | array | – |

## `PrngStreamIsolator`

```text
final class PrngStreamIsolator
```

Separate deterministic random streams per subsystem (`#2293`): drawing more particles never moves the story stream. Each stream is seeded from the run seed and its name only. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrngStreamIsolator(long seed)` | Creates the isolator. | `seed`: seed of the run | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Xoroshiro128PlusPlus stream(String name)` | Stream of a subsystem. | `name`: for example `story` or `particles` | the same generator on every call | – |

## `QuestCondition`

```text
sealed interface QuestCondition
```

Kombinierte Ziel-Bedingung einer `QuestDefinition.Transition` (`#4041`): `Done` (ein Ziel abgeschlossen), `AllOf` (UND), `AnyOf` (ODER) und `AtLeastN` (mindestens `n` Terme).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | Wertet die Bedingung aus. | `done`: liefert, ob ein Ziel abgeschlossen ist | `true`, wenn erfüllt | – |
| `void collectObjectives(Set<String> out)` | Sammelt alle referenzierten Ziel-IDs. | `out`: Zielmenge | – | – |
| `static QuestCondition done(String objectiveId)` | Kurzform für `Done`. | `objectiveId`: Ziel | Bedingung | – |
| `static QuestCondition allOf(String... objectiveIds)` | Kurzform für `AllOf` über abgeschlossene Ziele. | `objectiveIds`: Ziele | Bedingung | – |
| `static QuestCondition anyOf(String... objectiveIds)` | Kurzform für `AnyOf` über abgeschlossene Ziele. | `objectiveIds`: Ziele | Bedingung | – |
| `static QuestCondition atLeast(int n, String... objectiveIds)` | Kurzform für `AtLeastN` über abgeschlossene Ziele. | `n`: Mindestanzahl<br>`objectiveIds`: Ziele | Bedingung | – |

## `QuestCondition.AllOf`

```text
static final record QuestCondition.AllOf implements QuestCondition
```

Alle Terme erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AllOf(List<QuestCondition> terms)` | Kopiert die Terme. | `terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.AnyOf`

```text
static final record QuestCondition.AnyOf implements QuestCondition
```

Mindestens ein Term erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnyOf(List<QuestCondition> terms)` | Kopiert die Terme. | `terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.AtLeastN`

```text
static final record QuestCondition.AtLeastN implements QuestCondition
```

Mindestens `n` Terme erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `n` | `int` | Mindestanzahl (`0..terms.size()`) |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtLeastN(int n, List<QuestCondition> terms)` | Prüft und kopiert die Komponenten. | `n`<br>`terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int n()` | – | – | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.Done`

```text
static final record QuestCondition.Done implements QuestCondition
```

Ein einzelnes Ziel ist abgeschlossen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Done(String objectiveId)` | Prüft die Komponenten. | `objectiveId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |

## `QuestDefinition`

```text
final class QuestDefinition
```

Unveränderliche Definition einer phasenbasierten Quest (`#4041`, `#4042`): Phasen bilden einen zyklenfreien Graphen, verbunden über `Transition`s mit kombinierten `QuestCondition`s (`AllOf`/`AnyOf`/`AtLeastN`); `FailTransition`s schalten beim Scheitern eines Ziels alternative Folge-Quests frei. Ziele sind `ObjectiveKind#REQUIRED` oder nicht-blockierend `ObjectiveKind#OPTIONAL` (mit eigener Bonus-Belohnung) und können verborgen sein. Laufzeit: `QuestJournal`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.Builder builder(String questId)` | Erzeugt einen Builder. | `questId`: Quest-ID | Builder | – |
| `String id()` | Liefert die Quest-ID. | – | ID | – |
| `String startPhase()` | Liefert die Startphase. | – | Phasen-ID | – |
| `List<String> phaseIds()` | Liefert alle Phasen-IDs in Deklarationsreihenfolge (die erste ist die Startphase). | – | Phasen-IDs | – |
| `QuestDefinition.Phase phase(String phaseId)` | Liefert eine Phase. | `phaseId`: Phasen-ID | Phase | – |
| `QuestDefinition.Objective objective(String objectiveId)` | Liefert ein Ziel. | `objectiveId`: Ziel-ID | Ziel | – |
| `List<QuestDefinition.FailTransition> failTransitions()` | Liefert die Fehlschlag-Kanten. | – | Kanten | – |
| `List<String> unlockOnSuccess()` | Liefert die bei Erfolg freigeschalteten Folge-Quests. | – | Quest-IDs | – |
| `String reward()` | Liefert die Haupt-Belohnung. | – | Belohnung oder `null` | – |
| `List<QuestDefinition.Transition> transitions(String phaseId)` | Liefert die effektiven Übergänge einer Phase (leer definiert = alle Pflichtziele schließen die Quest ab). | `phaseId`: Phase | Übergänge | – |

## `QuestDefinition.Builder`

```text
static final class QuestDefinition.Builder
```

Builder mit Validierung beim `build()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestDefinition.Builder objective(QuestDefinition.Objective objective)` | Fügt ein Ziel hinzu. | `objective`: Ziel | dieser Builder | – |
| `QuestDefinition.Builder phase(QuestDefinition.Phase phase)` | Fügt eine Phase hinzu (die erste ist die Startphase). | `phase`: Phase | dieser Builder | – |
| `QuestDefinition.Builder onFail(String objectiveId, String... unlockQuests)` | Fügt eine Fehlschlag-Kante hinzu. | `objectiveId`: Ziel<br>`unlockQuests`: Folge-Quests | dieser Builder | – |
| `QuestDefinition.Builder onSuccess(String... questIds)` | Setzt die bei Erfolg freigeschalteten Folge-Quests. | `questIds`: Quest-IDs | dieser Builder | – |
| `QuestDefinition.Builder reward(String rewardId)` | Setzt die Haupt-Belohnung. | `rewardId`: Belohnung | dieser Builder | – |
| `QuestDefinition build()` | Validiert und baut: mindestens eine Phase, bekannte Ziele/Phasen in Phasen, Bedingungen und Fehlschlag-Kanten, jedes Ziel in genau einer Phase, zyklenfreier Phasengraph. | – | Definition | `IllegalArgumentException`: bei Strukturfehlern<br>`IllegalStateException`: bei Zyklen |

## `QuestDefinition.FailTransition`

```text
static final record QuestDefinition.FailTransition
```

Fehlschlag-Kante: scheitert `objectiveId`, wechselt die Quest nach `QuestJournal.Status#FAILED` und die Folge-Quests werden aktiviert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |
| `unlockQuests` | `List<String>` | Folge-Quests |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FailTransition(String objectiveId, List<String> unlockQuests)` | Prüft und kopiert die Komponenten. | `objectiveId`<br>`unlockQuests` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |
| `List<String> unlockQuests()` | – | – | – | – |

## `QuestDefinition.Objective`

```text
static final record QuestDefinition.Objective
```

Quest-Ziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `title` | `String` | Journal-Titel |
| `kind` | `QuestDefinition.ObjectiveKind` | Pflicht oder optional |
| `hidden` | `boolean` | erst bei Fortschritt im Journal sichtbar |
| `trigger` | `ObjectiveTrigger` | Fortschritts-Trigger |
| `target` | `int` | Zielwert (`>= 1`) |
| `failTrigger` | `ObjectiveTrigger` | Fehlschlag-Trigger oder `null` |
| `bonusReward` | `String` | Bonus-Belohnung (nur optionale Ziele) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Objective(String id, String title, QuestDefinition.ObjectiveKind kind, boolean hidden, ObjectiveTrigger trigger, int target, ObjectiveTrigger failTrigger, String bonusReward)` | Prüft die Komponenten. | `id`<br>`title`<br>`kind`<br>`hidden`<br>`trigger`<br>`target`<br>`failTrigger`<br>`bonusReward` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.Objective required(String id, ObjectiveTrigger trigger, int target)` | Pflichtziel. | `id`: ID<br>`trigger`: Trigger<br>`target`: Zielwert | Ziel | – |
| `static QuestDefinition.Objective optional(String id, ObjectiveTrigger trigger, int target, String bonusReward)` | Optionales Ziel mit Bonus-Belohnung. | `id`: ID<br>`trigger`: Trigger<br>`target`: Zielwert<br>`bonusReward`: Bonus-Belohnung | Ziel | – |
| `QuestDefinition.Objective asHidden()` | Liefert eine verborgene Kopie. | – | Ziel | – |
| `QuestDefinition.Objective failingOn(ObjectiveTrigger fail)` | Liefert eine Kopie mit Fehlschlag-Trigger. | `fail`: Trigger | Ziel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `QuestDefinition.ObjectiveKind kind()` | – | – | – | – |
| `boolean hidden()` | – | – | – | – |
| `ObjectiveTrigger trigger()` | – | – | – | – |
| `int target()` | – | – | – | – |
| `ObjectiveTrigger failTrigger()` | – | – | – | – |
| `String bonusReward()` | – | – | – | – |

## `QuestDefinition.ObjectiveKind`

```text
static final enum QuestDefinition.ObjectiveKind
```

Art eines Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REQUIRED` | Pflichtziel; sein Scheitern lässt die Quest scheitern. |
| `OPTIONAL` | Nicht-blockierendes optionales Ziel (`OptionalObjective`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.ObjectiveKind[] values()` | – | – | – | – |
| `static QuestDefinition.ObjectiveKind valueOf(String name)` | – | `name` | – | – |

## `QuestDefinition.Phase`

```text
static final record QuestDefinition.Phase
```

Phase.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `objectives` | `List<String>` | Ziele der Phase |
| `transitions` | `List<QuestDefinition.Transition>` | Übergänge; leer = `AllOf(Pflichtziele)` schließt die Quest ab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Phase(String id, List<String> objectives, List<QuestDefinition.Transition> transitions)` | Prüft und kopiert die Komponenten. | `id`<br>`objectives`<br>`transitions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<String> objectives()` | – | – | – | – |
| `List<QuestDefinition.Transition> transitions()` | – | – | – | – |

## `QuestDefinition.Transition`

```text
static final record QuestDefinition.Transition
```

Phasenübergang; die erste erfüllte Transition der aktiven Phase gewinnt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `when` | `QuestCondition` | Bedingung |
| `toPhase` | `String` | Zielphase oder `null` = Quest abgeschlossen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transition(QuestCondition when, String toPhase)` | Prüft die Komponenten. | `when`<br>`toPhase` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `QuestCondition when()` | – | – | – | – |
| `String toPhase()` | – | – | – | – |

## `QuestEvent`

```text
sealed interface QuestEvent
```

Spiel- und Quest-Ereignisse des `QuestEventBus` (`#4043`). Eingangsereignisse (`EntityKilled`, `ItemAcquired`, `LocationEntered`, `DialogueFlagSet`) treiben Quest-Ziele reaktiv an; Ausgangsereignisse (`ObjectiveProgressed`, `ObjectiveCompleted`, `ObjectiveFailed`, `QuestStatusChanged`, `PhaseChanged`, `RewardGranted`) meldet das `QuestJournal`.

## `QuestEvent.DialogueFlagSet`

```text
static final record QuestEvent.DialogueFlagSet implements QuestEvent
```

Ein Dialog-Flag wurde gesetzt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `String` | Flag-Name |
| `value` | `boolean` | neuer Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueFlagSet(String flag, boolean value)` | Prüft die Komponenten. | `flag`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String flag()` | – | – | – | – |
| `boolean value()` | – | – | – | – |

## `QuestEvent.EntityKilled`

```text
static final record QuestEvent.EntityKilled implements QuestEvent
```

Eine Entität wurde besiegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entityType` | `String` | Gegnertyp (z. B. `wolf`) |
| `entityId` | `String` | Instanz-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntityKilled(String entityType, String entityId)` | Prüft die Komponenten. | `entityType`<br>`entityId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entityType()` | – | – | – | – |
| `String entityId()` | – | – | – | – |

## `QuestEvent.ItemAcquired`

```text
static final record QuestEvent.ItemAcquired implements QuestEvent
```

Gegenstände wurden erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemId` | `String` | Gegenstands-ID |
| `count` | `int` | Anzahl (`>= 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemAcquired(String itemId, int count)` | Prüft die Komponenten. | `itemId`<br>`count` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String itemId()` | – | – | – | – |
| `int count()` | – | – | – | – |

## `QuestEvent.LocationEntered`

```text
static final record QuestEvent.LocationEntered implements QuestEvent
```

Ein Ort wurde betreten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locationId` | `String` | Orts-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocationEntered(String locationId)` | Prüft die Komponenten. | `locationId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locationId()` | – | – | – | – |

## `QuestEvent.ObjectiveCompleted`

```text
static final record QuestEvent.ObjectiveCompleted implements QuestEvent
```

Ein Quest-Ziel wurde abgeschlossen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |
| `optional` | `boolean` | `true` bei optionalem Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveCompleted(String questId, String objectiveId, boolean optional)` | – | `questId`<br>`objectiveId`<br>`optional` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |
| `boolean optional()` | – | – | – | – |

## `QuestEvent.ObjectiveFailed`

```text
static final record QuestEvent.ObjectiveFailed implements QuestEvent
```

Ein Quest-Ziel ist gescheitert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveFailed(String questId, String objectiveId)` | – | `questId`<br>`objectiveId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |

## `QuestEvent.ObjectiveProgressed`

```text
static final record QuestEvent.ObjectiveProgressed implements QuestEvent
```

Fortschritt eines zählenden Quest-Ziels (ein Ereignis je Inkrement).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |
| `progress` | `int` | neuer Zählerstand |
| `target` | `int` | Zielwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveProgressed(String questId, String objectiveId, int progress, int target)` | – | `questId`<br>`objectiveId`<br>`progress`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |
| `int progress()` | – | – | – | – |
| `int target()` | – | – | – | – |

## `QuestEvent.PhaseChanged`

```text
static final record QuestEvent.PhaseChanged implements QuestEvent
```

Eine aktive Quest ist in eine neue Phase gewechselt (`#4044`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `from` | `String` | alte Phase |
| `to` | `String` | neue Phase |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhaseChanged(String questId, String from, String to)` | – | `questId`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |

## `QuestEvent.QuestStatusChanged`

```text
static final record QuestEvent.QuestStatusChanged implements QuestEvent
```

Statuswechsel einer Quest.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `from` | `QuestJournal.Status` | alter Status |
| `to` | `QuestJournal.Status` | neuer Status |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestStatusChanged(String questId, QuestJournal.Status from, QuestJournal.Status to)` | – | `questId`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `QuestJournal.Status from()` | – | – | – | – |
| `QuestJournal.Status to()` | – | – | – | – |

## `QuestEvent.RewardGranted`

```text
static final record QuestEvent.RewardGranted implements QuestEvent
```

Eine Belohnung wurde ausgeschüttet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `rewardId` | `String` | Belohnung |
| `bonus` | `boolean` | `true` bei Bonus-Belohnung eines optionalen Ziels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RewardGranted(String questId, String rewardId, boolean bonus)` | – | `questId`<br>`rewardId`<br>`bonus` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String rewardId()` | – | – | – | – |
| `boolean bonus()` | – | – | – | – |

## `QuestEventBus`

```text
final class QuestEventBus
```

Synchroner, typisierter Ereignis-Bus für `QuestEvent`s (`#4043`). Abonnenten werden exakt nach Ereignistyp indiziert; `publish(QuestEvent)` ruft nur die passenden Abonnenten in Registrierungsreihenfolge auf. Verschachteltes Veröffentlichen aus einem Abonnenten heraus wird sofort zugestellt. Lebt bewusst in `state`, da das Paket nicht von `core` abhängen darf; ein Adapter kann Engine-Ereignisse hierher weiterreichen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestEventBus()` | Erzeugt einen Bus ohne Abonnenten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T extends QuestEvent> Runnable subscribe(Class<T> type, Consumer<? super T> listener)` | Abonniert einen Ereignistyp. | `type`: exakter Ereignistyp<br>`listener`: Abonnent | Handle, dessen `Runnable#run()` das Abonnement beendet | – |
| `void publish(QuestEvent event)` | Stellt ein Ereignis synchron allen Abonnenten seines Typs zu. | `event`: Ereignis | – | – |
| `int listenerCount(Class<? extends QuestEvent> type)` | Liefert die Zahl der Abonnenten eines Typs. | `type`: Ereignistyp | Anzahl | – |

## `QuestGraph`

```text
final class QuestGraph
```

Unveränderlicher, validierter Quest-/Missions-DAG (`#4026`): ein `NodeKind#START`-Knoten, verzweigende `NodeKind#OBJECTIVE`-Knoten und ein oder mehrere `NodeKind#ENDING`s, verbunden über `Edge`s mit `QuestPrecondition`-Gates. Der Validator (`Builder#build()`) läuft beim Laden und lehnt Zyklen mit `IllegalStateException` (inklusive Zykluspfad) ab. Textformat (`parse(String)`), eine Anweisung je Zeile, `#` leitet Kommentare ein: quest rescue start intro Die Prinzessin ist verschwunden objective find\_map Karte finden ending good Gerettet intro -&gt; find\_map find\_map -&gt; good when has\_map &amp;&amp; !alarm

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestGraph.Builder builder(String questId)` | Erzeugt einen Builder. | `questId`: Quest-ID | Builder | – |
| `static QuestGraph parse(String text)` | Lädt und validiert einen Graphen aus dem Textformat. | `text`: Quelltext | validierter Graph | `IllegalArgumentException`: bei Syntax- oder Strukturfehlern<br>`IllegalStateException`: bei Zyklen |
| `String id()` | Liefert die Quest-ID. | – | ID | – |
| `String startId()` | Liefert den Startknoten. | – | Knoten-ID | – |
| `QuestGraph.Node node(String nodeId)` | Liefert einen Knoten. | `nodeId`: Knoten-ID | Knoten | `IllegalArgumentException`: wenn unbekannt |
| `List<QuestGraph.Node> nodes()` | Liefert alle Knoten in Deklarationsreihenfolge. | – | Knoten | – |
| `List<QuestGraph.Edge> edges()` | Liefert alle Kanten in Deklarationsreihenfolge. | – | Kanten | – |
| `List<QuestGraph.Edge> outgoing(String nodeId)` | Liefert die ausgehenden Kanten eines Knotens in Deklarationsreihenfolge (Priorität). | `nodeId`: Knoten-ID | Kanten | – |
| `List<String> endings()` | Liefert alle Enden. | – | Knoten-IDs | – |

## `QuestGraph.Builder`

```text
static final class QuestGraph.Builder
```

Builder mit Validierung beim `build()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestGraph.Builder node(String nodeId, QuestGraph.NodeKind kind, String title)` | Fügt einen Knoten hinzu. | `nodeId`: Knoten-ID<br>`kind`: Art<br>`title`: Titel | dieser Builder | – |
| `QuestGraph.Builder edge(String from, String to, QuestPrecondition gate)` | Fügt eine Kante hinzu. | `from`: Quelle<br>`to`: Ziel<br>`gate`: Bedingung (`null` = immer) | dieser Builder | – |
| `QuestGraph build()` | Validiert und baut den Graphen: bekannte Kantenenden, genau ein Start, mindestens ein Ende, Enden ohne ausgehende Kanten, keine Kanten in den Start, alle Knoten vom Start erreichbar, zyklenfrei. | – | Graph | `IllegalArgumentException`: bei Strukturfehlern<br>`IllegalStateException`: bei Zyklen (Meldung enthält den Zykluspfad) |

## `QuestGraph.Edge`

```text
static final record QuestGraph.Edge
```

Gerichtete Kante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quellknoten |
| `to` | `String` | Zielknoten |
| `gate` | `QuestPrecondition` | Bedingung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to, QuestPrecondition gate)` | Prüft die Komponenten. | `from`<br>`to`<br>`gate` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `QuestPrecondition gate()` | – | – | – | – |

## `QuestGraph.Node`

```text
static final record QuestGraph.Node
```

Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `kind` | `QuestGraph.NodeKind` | Art |
| `title` | `String` | Anzeigetitel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String id, QuestGraph.NodeKind kind, String title)` | Prüft die Komponenten. | `id`<br>`kind`<br>`title` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `QuestGraph.NodeKind kind()` | – | – | – | – |
| `String title()` | – | – | – | – |

## `QuestGraph.NodeKind`

```text
static final enum QuestGraph.NodeKind
```

Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `START` | Einstiegsphase (genau einer). |
| `OBJECTIVE` | Ziel, das abgeschlossen werden muss, bevor Kanten weiterführen. |
| `ENDING` | Quest-Ende (keine ausgehenden Kanten). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestGraph.NodeKind[] values()` | – | – | – | – |
| `static QuestGraph.NodeKind valueOf(String name)` | – | `name` | – | – |

## `QuestJournal`

```text
final class QuestJournal
```

Ereignisgetriebene Laufzeit für `QuestDefinition`s (`#4041`, `#4042`, `#4043`). Das Journal abonniert die Eingangsereignisse des `QuestEventBus` genau einmal je Typ; ein Ereignis erreicht nur die Ziele der aktiven Phasen, deren `ObjectiveTrigger` auf diesen Typ gebunden ist — es gibt kein Polling pro Frame. Fortschritt meldet `QuestEvent.ObjectiveProgressed` (je Inkrement), Abschluss sofort `QuestEvent.ObjectiveCompleted`. Danach werden die Übergänge der Phase geprüft (die erste erfüllte gewinnt). Scheitert ein Pflichtziel, wechselt die Quest nach `Status#FAILED` und die Folge-Quests der `QuestDefinition.FailTransition`s werden aktiviert. Beim Abschluss wird die Haupt-Belohnung und für jedes abgeschlossene optionale Ziel dessen Bonus-Belohnung (`QuestEvent.RewardGranted`) ausgeschüttet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestJournal(QuestEventBus bus)` | Erzeugt ein Journal am Bus. | `bus`: Ereignis-Bus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(QuestDefinition def, boolean locked)` | Registriert eine Quest. | `def`: Definition<br>`locked`: `true` = `Status#LOCKED` (nur über Kanten aktivierbar), sonst `Status#INACTIVE` | – | – |
| `void start(String questId)` | Startet eine nicht begonnene Quest. | `questId`: Quest | – | `IllegalStateException`: wenn die Quest nicht `Status#INACTIVE` ist |
| `List<String> questIds()` | Alle angemeldeten Quests in Anmeldereihenfolge (`#2001`). | – | Quest-IDs | – |
| `QuestJournal.Status status(String questId)` | Liefert den Status. | `questId`: Quest | Status | – |
| `String phase(String questId)` | Liefert die aktive bzw. letzte Phase. | `questId`: Quest | Phasen-ID oder `null`, wenn nie aktiv | – |
| `int progress(String questId, String objectiveId)` | Liefert den Zählerstand eines Ziels. | `questId`: Quest<br>`objectiveId`: Ziel | Zählerstand | – |
| `List<QuestJournal.JournalEntry> journal(String questId)` | Liefert die im Journal sichtbaren Ziele der aktiven bzw. letzten Phase; verborgene Ziele erst ab Fortschritt. | `questId`: Quest | Einträge in Deklarationsreihenfolge | – |

## `QuestJournal.JournalEntry`

```text
static final record QuestJournal.JournalEntry
```

Sichtbarer Journal-Eintrag eines Ziels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |
| `title` | `String` | Titel |
| `optional` | `boolean` | optional |
| `progress` | `int` | Zählerstand |
| `target` | `int` | Zielwert |
| `done` | `boolean` | abgeschlossen |
| `failed` | `boolean` | gescheitert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JournalEntry(String objectiveId, String title, boolean optional, int progress, int target, boolean done, boolean failed)` | – | `objectiveId`<br>`title`<br>`optional`<br>`progress`<br>`target`<br>`done`<br>`failed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `boolean optional()` | – | – | – | – |
| `int progress()` | – | – | – | – |
| `int target()` | – | – | – | – |
| `boolean done()` | – | – | – | – |
| `boolean failed()` | – | – | – | – |

## `QuestJournal.Status`

```text
static final enum QuestJournal.Status
```

Quest-Status.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCKED` | Gesperrt, bis eine Kante sie freischaltet. |
| `INACTIVE` | Registriert, nicht begonnen. |
| `ACTIVE` | Läuft. |
| `COMPLETED` | Regulär abgeschlossen. |
| `FAILED` | Gescheitert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestJournal.Status[] values()` | – | – | – | – |
| `static QuestJournal.Status valueOf(String name)` | – | `name` | – | – |

## `QuestPrecondition`

```text
interface QuestPrecondition
```

Bedingungs-Gate einer `QuestGraph`-Kante (`#4026`), ausgewertet gegen den `StateStore`. Textform (`parse(String)`): durch `&&` verknüpfte Terme `key`, `!key`, `key >= n`, `key > n`, `key <= n`, `key < n`, `key == wert`, `key != wert`; leer oder `true` = immer.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(StateStore state)` | Wertet die Bedingung aus. | `state`: Spielzustand | `true`, wenn erfüllt | – |
| `String describe()` | Liefert die kanonische Textform. | – | Text | – |
| `static QuestPrecondition always()` | Immer erfüllte Bedingung. | – | Bedingung | – |
| `static QuestPrecondition flag(String key)` | Erfüllt, wenn `key` wahr ist. | `key`: Variablenname | Bedingung | – |
| `static QuestPrecondition notFlag(String key)` | Erfüllt, wenn `key` nicht wahr ist. | `key`: Variablenname | Bedingung | – |
| `static QuestPrecondition compare(String key, String operator, double value)` | Numerischer Vergleich. | `key`: Variablenname<br>`operator`: `>=`, `>`, `<=` oder `<`<br>`value`: Vergleichswert | Bedingung | – |
| `static QuestPrecondition equalsValue(String key, String value, boolean negate)` | Gleichheit über die Textform des Werts. | `key`: Variablenname<br>`value`: erwarteter Wert<br>`negate`: `true` für Ungleichheit | Bedingung | – |
| `static QuestPrecondition all(List<QuestPrecondition> terms)` | Konjunktion. | `terms`: Teilbedingungen | Bedingung | – |
| `static QuestPrecondition parse(String text)` | Parst die Textform. | `text`: Bedingungstext | Bedingung | `IllegalArgumentException`: bei Syntaxfehlern |
| `static QuestPrecondition parseTerm(String term)` | – | `term` | – | – |
| `static String requireKey(String key, String term)` | – | `key`<br>`term` | – | – |
| `static String formatNumber(double value)` | – | `value` | – | – |
| `static QuestPrecondition of(String text, Predicate<StateStore> predicate)` | – | `text`<br>`predicate` | – | – |

## `QuestTracker`

```text
final class QuestTracker
```

Laufzeit eines `QuestGraph` (`#4026`). Der Tracker hält selbst keinen Zustand: aktive Phase, Status, Ende, Pfad und abgeschlossene Ziele stehen ausschließlich unter `quest.<id>.*` im `StateStore` und werden bei jeder Änderung sofort dorthin geschrieben. Dadurch wirken Save/Load (`.ksav`, `KST2`) und Rollback (`RevertableStateStore`) ohne Zusatzcode auch auf Quests; bestehende Spielstände ohne `quest.*`-Schlüssel gelten als „nicht begonnen“. Schlüssel: `quest.<id>.status` (`active`/`completed`), `.phase` (aktiver Knoten), `.ending`, `.path` (kommagetrennte besuchte Knoten), `.done.<ziel>` (`true`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestTracker(QuestGraph graph, StateStore state)` | Bindet einen Graphen an einen Spielzustand. | `graph`: Quest-Graph<br>`state`: Spielzustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestGraph graph()` | Liefert den Graphen. | – | Graph | – |
| `QuestTracker.Status status()` | Liefert den Status (aus dem Spielzustand). | – | Status | – |
| `String activePhase()` | Liefert die aktive Phase. | – | Knoten-ID oder `null`, wenn nicht begonnen | `IllegalStateException`: wenn der Spielstand einen unbekannten Knoten enthält |
| `String ending()` | Liefert das erreichte Ende. | – | Knoten-ID oder `null` | – |
| `List<String> path()` | Liefert den bisher besuchten Pfad. | – | Knoten-IDs in Besuchsreihenfolge | – |
| `boolean isDone(String objectiveId)` | Liefert, ob ein Ziel abgeschlossen ist. | `objectiveId`: Ziel | `true`, wenn abgeschlossen | – |
| `String start()` | Startet die Quest (idempotent) und rückt so weit wie möglich vor. | – | aktive Phase | – |
| `String completeObjective(String objectiveId)` | Schließt das aktive Ziel ab und rückt vor. | `objectiveId`: Ziel (muss die aktive Phase sein) | aktive Phase danach | `IllegalStateException`: wenn das Ziel nicht aktiv ist |
| `boolean advance()` | Rückt vor, solange eine Kante der aktiven Phase passierbar ist: der Start immer, ein Ziel erst nach seinem Abschluss; die erste erfüllte Kante in Deklarationsreihenfolge gewinnt. Wird ein Ende erreicht, ist die Quest abgeschlossen. Terminiert, da der Graph zyklenfrei ist. | – | `true`, wenn mindestens ein Schritt erfolgte | – |

## `QuestTracker.Status`

```text
static final enum QuestTracker.Status
```

Status einer Quest.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INACTIVE` | Nicht begonnen. |
| `ACTIVE` | Läuft. |
| `COMPLETED` | Ein Ende wurde erreicht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestTracker.Status[] values()` | – | – | – | – |
| `static QuestTracker.Status valueOf(String name)` | – | `name` | – | – |

## `QuoteBook`

```text
class QuoteBook
```

Persistent player quote-book store recording favorite dialogue lines across saves.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuoteBook(PersistentAccess persistentAccess)` | Creates a `QuoteBook` backed by `persistentAccess` and loads any stored entries. | `persistentAccess`: cross-save persistent storage (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<QuoteBook.QuoteEntry> addQuote(String speaker, String text, String label)` | Bookmarks a dialogue line and persists it immediately. | `speaker`: speaker display name (nullable)<br>`text`: dialogue text (must not be `null` or blank)<br>`label`: script label (nullable) | newly created `QuoteEntry`, or `Optional#empty()` if `text` is blank | – |
| `List<QuoteBook.QuoteEntry> listQuotes()` | Returns an unmodifiable snapshot of bookmarked quotes in insertion order. | – | immutable list of quotes | – |
| `boolean removeQuote(String quoteId)` | Removes a quote entry matching `quoteId`. | `quoteId`: unique entry identifier | `true` if an entry was removed | – |
| `void clear()` | Clears all bookmarked quotes and updates persistent storage. | – | – | – |
| `int size()` | Returns the number of stored quotes. | – | quote count | – |

## `QuoteBook.QuoteEntry`

```text
static final record QuoteBook.QuoteEntry
```

Immutable quote-book entry record.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique entry identifier |
| `speaker` | `String` | speaker display name (may be empty for narrator) |
| `text` | `String` | bookmarked dialogue text |
| `label` | `String` | script label active when bookmarked |
| `timestampEpochMs` | `long` | creation timestamp in epoch milliseconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuoteEntry(String id, String speaker, String text, String label, long timestampEpochMs)` | Normalizes nullable string fields on construction. | `id`<br>`speaker`<br>`text`<br>`label`<br>`timestampEpochMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `long timestampEpochMs()` | – | – | – | – |

## `RandomStreams`

```text
final class RandomStreams
```

Deterministische, voneinander isolierte Zufallsströme pro System (`#1161`). Jeder benannte Strom (Coroutine, Steering-Agent, Partikeleffekt …) wird aus dem Hauptseed und dem FNV-1a-Hash seines Namens abgeleitet. Zusätzliche Ziehungen in einem Strom verändern damit keine anderen Ströme.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RandomStreams(long masterSeed)` | Erstellt die Stromverwaltung. | `masterSeed`: Hauptseed des Spielstands | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Xoroshiro128PlusPlus stream(String name)` | Liefert den Strom eines Systems; wiederholte Aufrufe mit demselben Namen liefern denselben Generator. | `name`: eindeutiger Systemname | Zufallsgenerator des Systems | – |

## `ReadOnlySaveMount`

```text
final class ReadOnlySaveMount implements SaveRepository
```

Saves on write protected media: reading only, no lock, log or temp files (`#2336`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadOnlySaveMount(Path directory)` | Mounts a directory without touching it. | `directory`: save directory | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(String slotId, byte[] bytes)` | – | `slotId`<br>`bytes` | – | `IOException` |
| `Optional<byte[]> read(String slotId)` | – | `slotId` | – | `IOException` |
| `Optional<byte[]> readBackup(String slotId)` | – | `slotId` | – | `IOException` |
| `boolean exists(String slotId)` | – | `slotId` | – | `IOException` |
| `boolean delete(String slotId)` | – | `slotId` | – | `IOException` |
| `List<String> listSlotIds()` | – | – | – | `IOException` |

## `RecoveryKeyCode`

```text
final class RecoveryKeyCode
```

Readable Base32 transfer code for a 32 byte save key, with checksum (`#2282`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String encode(byte[] key)` | Encodes a key. | `key`: 32 bytes | groups of four characters separated by dashes | – |
| `static byte[] decode(String code)` | Decodes a code; case, spaces and dashes are ignored. | `code`: code | key | `IllegalArgumentException`: if the code is mistyped |

## `ReflectionAccess`

```text
final class ReflectionAccess
```

Reflexionszugriff auf JDK und Android (ART). ART kennt weder Module noch `trySetAccessible`; dort ersetzt eine eigene Regel die Modulkapselung: nicht öffentliche Mitglieder von Plattformklassen bleiben gesperrt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isAndroidRuntime()` | `{@return {@code true} auf der Android-Laufzeit}` | – | – | – |
| `static <T extends AccessibleObject & Member> boolean tryOpen(T member)` | Versucht, ein Mitglied für Reflexion zu öffnen. Auf dem JDK ist das `trySetAccessible()`. | `member`: zu öffnendes Mitglied | `true`, wenn der Zugriff erlaubt ist | – |
| `static boolean isRecord(Class<?> type)` | Record-Prüfung. D8 ersetzt `java.lang.Record` durch eine eigene Basisklasse, und `Class.isRecord()` fehlt vor Android 14. | `type`: Klasse | `true` für Records | – |

## `RelationshipAffinityTracker`

```text
class RelationshipAffinityTracker
```

Tracks character affinity / trust scores, resolves qualitative `RelationshipTier` levels from point thresholds, and notifies listeners upon score changes. Can operate standalone with an internal in-memory map or synchronized directly against a `StateStore` under keys `"affinity.<characterId>"` so affinity values participate seamlessly in checkpoints, rollback, and save slots. Thread-safe across script execution, rollback, and UI HUD threads.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_PREFIX` | `String` | `"affinity."` | Key prefix used when storing affinity scores inside a `StateStore`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelationshipAffinityTracker()` | Creates a standalone in-memory `RelationshipAffinityTracker`. | – | – |
| `RelationshipAffinityTracker(StateStore backingStore)` | Creates a `RelationshipAffinityTracker` synchronized with `backingStore` using keys `"affinity.<characterId>"`. | `backingStore`: state store used for persistence and rollback (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addPoints(String characterId, int delta)` | Adds `delta` (positive or negative) to the character's current affinity score, clamping on 32-bit overflow, and notifies listeners if the score changed. | `characterId`: character identifier (must not be `null` or blank)<br>`delta`: points to add or subtract | updated affinity score | – |
| `void setPoints(String characterId, int points)` | Sets a character's affinity score to `points` (clamped to active bounds) and notifies listeners if the score changed. | `characterId`: character identifier (must not be `null` or blank)<br>`points`: target affinity score | – | – |
| `void setBounds(int minPoints, int maxPoints)` | Configures inclusive min/max affinity point bounds (e.g. `[-100, 100]`) (`#0566`). | `minPoints`: minimum allowed points<br>`maxPoints`: maximum allowed points (`>= minPoints`) | – | – |
| `void addTierThresholdListener(Consumer<RelationshipAffinityTracker.AffinityChangeEvent> listener)` | Registers a listener fired at most once per reached `RelationshipTier` rank per character (`#0566`). | `listener`: tier threshold event consumer | – | – |
| `int getPoints(String characterId)` | Returns the current affinity points for `characterId`, defaulting to `0`. | `characterId`: character identifier (must not be `null` or blank) | current affinity points | – |
| `RelationshipAffinityTracker.RelationshipTier getTier(String characterId)` | Returns the current `RelationshipTier` for `characterId`. | `characterId`: character identifier (must not be `null` or blank) | current `RelationshipTier` | – |
| `Map<String, Integer> getAllAffinities()` | Returns an unmodifiable snapshot map of all tracked character IDs to their affinity points. | – | unmodifiable map of character IDs to affinity points | – |
| `void addListener(Consumer<RelationshipAffinityTracker.AffinityChangeEvent> listener)` | Registers a listener notified whenever a character's affinity points change. | `listener`: change event consumer (must not be `null`) | – | – |
| `void removeListener(Consumer<RelationshipAffinityTracker.AffinityChangeEvent> listener)` | Unregisters a previously added affinity change listener. | `listener`: listener to remove (must not be `null`) | – | – |

## `RelationshipAffinityTracker.AffinityChangeEvent`

```text
static final record RelationshipAffinityTracker.AffinityChangeEvent
```

Immutable event emitted when a character's affinity score changes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `characterId` | `String` | character identifier (non-null, non-blank) |
| `previousPoints` | `int` | affinity score before the update |
| `newPoints` | `int` | affinity score after the update |
| `previousTier` | `RelationshipAffinityTracker.RelationshipTier` | tier before the update |
| `newTier` | `RelationshipAffinityTracker.RelationshipTier` | tier after the update |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AffinityChangeEvent(String characterId, int previousPoints, int newPoints, RelationshipAffinityTracker.RelationshipTier previousTier, RelationshipAffinityTracker.RelationshipTier newTier)` | Validates event payload fields. | `characterId`<br>`previousPoints`<br>`newPoints`<br>`previousTier`<br>`newTier` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String characterId()` | – | – | – | – |
| `int previousPoints()` | – | – | – | – |
| `int newPoints()` | – | – | – | – |
| `RelationshipAffinityTracker.RelationshipTier previousTier()` | – | – | – | – |
| `RelationshipAffinityTracker.RelationshipTier newTier()` | – | – | – | – |

## `RelationshipAffinityTracker.RelationshipTier`

```text
static final enum RelationshipAffinityTracker.RelationshipTier
```

Qualitative relationship tiers derived from numeric affinity points. • `HOSTILE`: `points < 0` • `STRANGER`: `0 <= points < 10` • `ACQUAINTANCE`: `10 <= points < 25` • `FRIEND`: `25 <= points < 50` • `TRUSTED`: `50 <= points < 80` • `DEVOTED`: `points >= 80`

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOSTILE` | Negative affinity (`points < 0`). |
| `STRANGER` | Initial neutral tier (`0 <= points < 10`). |
| `ACQUAINTANCE` | Casual acquaintance tier (`10 <= points < 25`). |
| `FRIEND` | Friendly tier (`25 <= points < 50`). |
| `TRUSTED` | Trusted ally tier (`50 <= points < 80`). |
| `DEVOTED` | Highest devotion tier (`points >= 80`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelationshipAffinityTracker.RelationshipTier[] values()` | – | – | – | – |
| `static RelationshipAffinityTracker.RelationshipTier valueOf(String name)` | – | `name` | – | – |
| `int getMinPoints()` | Returns the inclusive minimum point threshold for this tier. | – | inclusive minimum affinity points | – |
| `static RelationshipAffinityTracker.RelationshipTier fromPoints(int points)` | Resolves the `RelationshipTier` corresponding to the given point total. | `points`: numeric affinity score | matching `RelationshipTier` | – |

## `RenpySaveMetadataImporter`

```text
final class RenpySaveMetadataImporter
```

Takes story flags that a Ren'Py port exported as a flat JSON table into a `KStateV2` image (`#2381`). The mapping is flat YAML, one line per flag: `old_name: new.name, int`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] importTable(String json, String mapping)` | Converts the mapped flags; unmapped entries are left out. | `json`: exported table<br>`mapping`: mapping YAML; types are boolean, int, long, double and string | `KStateV2` bytes | `IllegalArgumentException`: if a line or a value cannot be converted |

## `ReplayBundle`

```text
final record ReplayBundle
```

Portable replay container: build and content identity, initial snapshot, input stream and checksums, closed by SHA-256 (`#2298`). The bytes of `toBytes` can be signed with `Ed25519`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectHash` | `String` | hash of the project |
| `scriptHash` | `String` | hash of the scripts |
| `engineBuild` | `String` | engine build id |
| `initialState` | `byte[]` | initial state snapshot |
| `inputs` | `byte[]` | compressed input stream |
| `checksums` | `SortedMap<Long, Long>` | state checksum per tick |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayBundle(String projectHash, String scriptHash, String engineBuild, byte[] initialState, byte[] inputs, SortedMap<Long, Long> checksums)` | – | `projectHash`<br>`scriptHash`<br>`engineBuild`<br>`initialState`<br>`inputs`<br>`checksums` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Serializes the bundle. | – | `.vreplay` bytes | – |
| `static ReplayBundle read(byte[] data)` | Reads and verifies a bundle. | `data`: `.vreplay` bytes | bundle | `IOException`: if damaged or not a replay |
| `List<String> mismatches(String project, String script, String build)` | Compares with the running game before playback. | `project`: current project hash<br>`script`: current script hash<br>`build`: current engine build | warnings, empty if everything matches | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String projectHash()` | – | – | – | – |
| `String scriptHash()` | – | – | – | – |
| `String engineBuild()` | – | – | – | – |
| `byte[] initialState()` | – | – | – | – |
| `byte[] inputs()` | – | – | – | – |
| `SortedMap<Long, Long> checksums()` | – | – | – | – |

## `ReplayChecksumDiffReportHtml`

```text
final class ReplayChecksumDiffReportHtml
```

Self-contained HTML page for a replay desync: tick graph, state diff and events (`#2386`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String render(SortedMap<Long, Long> expected, Map<Long, Long> actual, Map<?, ?> stateExpected, Map<?, ?> stateActual, List<String> events)` | Builds the page. | `expected`: recorded checksum per tick<br>`actual`: checksum per tick of this run<br>`stateExpected`: state at the first differing tick, recorded<br>`stateActual`: state at that tick now<br>`events`: event history, oldest first | HTML without any external reference | – |

## `ReplayCompressor`

```text
final class ReplayCompressor
```

Verlustfreier Kompressor für Speedrun-Eingaben (`#1198`): gleiche aufeinanderfolgende Eingabemasken werden als Lauf `(Länge, Maske)` gespeichert (Run-Length-Encoding). Die Maske wird auf die tatsächlich benutzte Bitbreite gepackt, also nur so viele Bytes wie die höchste gesetzte Bitstelle aller Frames verlangt. Format (Big-Endian Header): `int frames`, `byte maskBytes`, danach je Lauf ein LEB128-Längenwert und `maskBytes` Bytes der Maske in Little-Endian-Reihenfolge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(long[] masks)` | Komprimiert die Eingabemasken aller Frames. | `masks`: Eingabemaske je Frame (bis zu 64 Bit) | komprimierte Bytes | – |
| `static long[] decode(byte[] data)` | Entpackt einen mit `encode(long[])` erzeugten Strom verlustfrei. | `data`: komprimierte Bytes | Eingabemasken in Frame-Reihenfolge | `IllegalArgumentException`: wenn ein Lauf die Frame-Anzahl überschreitet |

## `ReplayCoverageHeatmap`

```text
final class ReplayCoverageHeatmap
```

Counts how often replay runs reached each label and choice and exports `coverage.json` (`#2300`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayCoverageHeatmap(Set<String> allLabels, Set<String> allChoices)` | Starts with everything the script offers. | `allLabels`: labels of the project<br>`allChoices`: choice edges of the project | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addRun(Collection<String> visitedLabels, Collection<String> visitedChoices)` | Adds one run; unknown names are ignored. | `visitedLabels`: labels reached<br>`visitedChoices`: choices taken | – | – |
| `String toJson()` | Machine readable report. | – | JSON with percentages, hit counts and untested names | – |

## `ReplayKeyframeSeekIndex`

```text
final class ReplayKeyframeSeekIndex
```

Full state keyframes inside a `.vreplay` file, so that seeking starts at the last keyframe instead of tick 0 (`#2292`). The keyframes sit behind the regular content; `ReplayBundle#read` ignores them.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] embed(ReplayBundle bundle, Map<Long, byte[]> keyframes)` | Writes a replay with keyframes. | `bundle`: replay<br>`keyframes`: encoded `KStateV2Codec` state by tick; tick 0 is the start state | `.vreplay` bytes | `IOException`: on encoding errors |
| `static ReplayKeyframeSeekIndex read(byte[] replay)` | Reads the keyframes of a replay. | `replay`: `.vreplay` bytes | index, empty for a replay without keyframes | `IOException`: if the replay is damaged |
| `Map<String, Object> seek(long tick, ObjLongConsumer<Map<String, Object>> step)` | State at a tick. | `tick`: target<br>`step`: simulation: advances the state to the given tick | state after `tick` | `IllegalStateException`: if there is no keyframe at or before the target |

## `ReplaySpeedController`

```text
final class ReplaySpeedController
```

Replay speed from 0.25x to 16x (`#2297`): the speed only changes how many fixed logic ticks run per rendered frame, never the tick length, so the state at a given tick is the same at every speed. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplaySpeedController()` | Creates a controller at normal speed and tick zero. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSpeed(double value)` | Sets the speed. | `value`: ticks per frame, clamped to `[0.25, 16]` | – | – |
| `int frame(long lastTick, LongConsumer step)` | Runs the ticks due for one rendered frame. | `lastTick`: tick to stop at<br>`step`: advances the simulation by one tick; receives the tick index | ticks run | – |
| `long tick()` | Next tick to run. | – | tick index | – |

## `ReplicaAdapter`

```text
interface ReplicaAdapter<T>
```

Vom `ReplicatedFieldCompiler` erzeugter, reflektionsfreier Zugriff auf die `Replicated`-Felder einer Klasse (`#5035`). Feldwerte werden als vorzeichenlose Rohbits in `long` abgebildet (Breite siehe `FieldType#width()`), die Felder sind in Deklarationsreihenfolge indiziert (maximal 64).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int fieldCount()` | Anzahl der replizierten Felder. | – | Feldanzahl (0–64) | – |
| `String fieldName(int index)` | Name des Feldes. | `index`: Feldindex | Feldname | – |
| `ReplicaAdapter.FieldType fieldType(int index)` | Typ des Feldes. | `index`: Feldindex | Feldtyp | – |
| `boolean ownerOnly(int index)` | Gibt an, ob das Feld nur an den Besitzer repliziert wird. | `index`: Feldindex | `true` bei `ownerOnly` | – |
| `void extract(T source, long[] out)` | Liest alle replizierten Felder als Rohbits. | `source`: Quellobjekt<br>`out`: Zielarray der Länge `fieldCount()` | – | – |
| `void apply(long[] values, T target)` | Schreibt Rohbits zurück in die Felder des Zielobjekts. | `values`: Rohbits (Länge `fieldCount()`)<br>`target`: Zielobjekt | – | – |
| `long dirtyMask(T previous, T current)` | Bitmaske der Felder, die sich zwischen zwei Objekten unterscheiden (Bit `i` = Feld `i`). | `previous`: bisheriger Zustand<br>`current`: neuer Zustand | Dirty-Maske | – |

## `ReplicaAdapter.FieldType`

```text
static final enum ReplicaAdapter.FieldType
```

Primitive Feldtypen mit ihrer Breite auf dem Draht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOLEAN` | `boolean`, 1 Byte. |
| `BYTE` | `byte`, 1 Byte. |
| `SHORT` | `short`, 2 Byte. |
| `CHAR` | `char`, 2 Byte. |
| `INT` | `int`, 4 Byte. |
| `FLOAT` | `float`, 4 Byte. |
| `LONG` | `long`, 8 Byte. |
| `DOUBLE` | `double`, 8 Byte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReplicaAdapter.FieldType[] values()` | – | – | – | – |
| `static ReplicaAdapter.FieldType valueOf(String name)` | – | `name` | – | – |
| `int width()` | Breite im Binärformat. | – | Anzahl Bytes | – |

## `Replicated`

```text
@interface Replicated
```

Markiert ein Feld als repliziert (`#5035`). `ReplicatedFieldCompiler` erzeugt zur Compile-Zeit für jede Klasse mit solchen Feldern einen reflektionsfreien `ReplicaAdapter` `<Name>ReplicaAdapter` (Wert-Extraktion, Anwendung und Dirty-Maske). Das Feld muss nicht-privat, nicht-statisch und nicht-final sein und einen primitiven Typ haben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean ownerOnly() default false` | Wenn `true`, wird das Feld ausschließlich an den besitzenden Client repliziert. | – | `true` für Besitzer-exklusive Felder | – |

## `ReplicatedFieldCompiler`

```text
final class ReplicatedFieldCompiler extends AbstractProcessor
```

Annotation-Prozessor (`#5035`): erzeugt für jede Klasse mit `Replicated`-Feldern einen `ReplicaAdapter` `<Name>ReplicaAdapter` (Singleton `INSTANCE`) im selben Paket. Der Adapter greift direkt auf die Felder zu (kein `java.lang.reflect`) und liefert Rohbit-Extraktion, Anwendung und Dirty-Maske; die Besitzer-Bedingung (`ownerOnly`) wird als Metadatum eingetragen und vom `SnapshotReplicator` durchgesetzt. Aktivierung: `javac -processor de.swfdtf.state.ReplicatedFieldCompiler`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REPLICATED_ANNOTATION` | `String` | `"de.swfdtf.state.Replicated"` | Voll qualifizierter Name von `Replicated`. |
| `ADAPTER_SUFFIX` | `String` | `"ReplicaAdapter"` | Suffix der erzeugten Adapter-Klassen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplicatedFieldCompiler()` | Erzeugt den Prozessor (Aufruf durch `javac`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SourceVersion getSupportedSourceVersion()` | – | – | – | – |
| `boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)` | – | `annotations`<br>`roundEnv` | – | – |
| `static String adapterSimpleName(String qualifiedName, String packageName)` | Name der Adapter-Klasse ohne Paket (verschachtelte Klassen: `Outer_InnerReplicaAdapter`). | `qualifiedName`: voll qualifizierter Klassenname<br>`packageName`: Paketname (`""` für das Standardpaket) | einfacher Klassenname des Adapters | – |

## `ReplicationPrioritizer`

```text
final class ReplicationPrioritizer
```

Prioritäts-Akkumulator für das Snapshot-Budget (`#5052`): verteilt ein begrenztes Byte-Budget pro Tick nach Distanz, Wichtigkeit und Wartezeit auf relevante Entitäten. Nicht gesendete Entitäten sammeln weiter Priorität und erhalten kurz vor Ablauf der maximalen Wartezeit einen Starvation-Boost, sodass keine relevante Entität dauerhaft verhungert. Nach dem Versand wird der Akkumulator einer Entität auf null zurückgesetzt. Nicht mehr relevante Entitäten werden aus dem internen Zustand entfernt. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplicationPrioritizer()` | Erzeugt einen Priorisierer mit Standardkonfiguration. | – | – |
| `ReplicationPrioritizer(ReplicationPrioritizer.Config config)` | Erzeugt einen Priorisierer mit gegebener Konfiguration. | `config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ReplicationPrioritizer.Allocation select(List<ReplicationPrioritizer.EntitySnapshotInfo> relevantEntities, int budgetBytes, double nowSeconds)` | Wählt unter dem gegebenen Byte-Budget die zu replizierenden Entitäten für den Zeitpunkt `nowSeconds`. | `relevantEntities`: Liste der für diesen Client relevanten Entitäten<br>`budgetBytes`: verfügbares Budget in Bytes (`>= 0`)<br>`nowSeconds`: monoton wachsende Simulationszeit in Sekunden | Auswahl samt verbrauchtem Budget und maximaler Rest-Wartezeit | `IllegalArgumentException`: bei negativem Budget oder ungültiger Zeit |
| `double stalenessSeconds(int entityId, double nowSeconds)` | Zeit in Sekunden seit dem letzten Versand einer verfolgten Entität. | `entityId`: Entitäts-ID<br>`nowSeconds`: aktueller Zeitpunkt in Sekunden | Wartezeit in Sekunden oder `-1.0`, wenn die Entität nicht verfolgt wird | – |
| `double accumulatorOf(int entityId)` | Aktueller Akkumulatorwert einer verfolgten Entität. | `entityId`: Entitäts-ID | Akkumulatorwert oder `0.0` bei unbekannter Entität | – |
| `int trackedCount()` | Anzahl aktuell verfolgter relevanter Entitäten. | – | Anzahl | – |
| `ReplicationPrioritizer.Config config()` | Aktive Konfiguration. | – | Konfiguration | – |
| `void reset()` | Löscht alle Akkumulatoren und setzt die Zeitbasis zurück. | – | – | – |

## `ReplicationPrioritizer.Allocation`

```text
static final record ReplicationPrioritizer.Allocation
```

Ergebnis einer Budget-Verteilung für einen Tick.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entityIds` | `int[]` | ausgewählte Entitäts-IDs in absteigender Prioritätsreihenfolge |
| `bytesUsed` | `int` | verbrauchte Bytes (`<= budgetBytes`) |
| `maxStalenessSeconds` | `double` | größte verbleibende Wartezeit aller relevanten Entitäten nach diesem Tick |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Allocation(int[] entityIds, int bytesUsed, double maxStalenessSeconds)` | – | `entityIds`<br>`bytesUsed`<br>`maxStalenessSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int[] entityIds()` | – | – | – | – |
| `int bytesUsed()` | – | – | – | – |
| `double maxStalenessSeconds()` | – | – | – | – |

## `ReplicationPrioritizer.Config`

```text
static final record ReplicationPrioritizer.Config
```

Konfiguration des Prioritäts-Akkumulators.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `distanceScale` | `double` | Distanzskala in Weltraumeinheiten für den Abfall `1 / (1 + d / scale)` |
| `waitWeightPerSecond` | `double` | linearer Wartezeit-Multiplikator je Sekunde seit dem letzten Update |
| `maxWaitSeconds` | `double` | Ziel-Höchstwartezeit in Sekunden, vor deren Ablauf ein Boost greift |
| `starvationBoost` | `double` | zusätzliche Priorität bei Annäherung an `maxWaitSeconds` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double distanceScale, double waitWeightPerSecond, double maxWaitSeconds, double starvationBoost)` | Validiert die Konfigurationswerte. | `distanceScale`<br>`waitWeightPerSecond`<br>`maxWaitSeconds`<br>`starvationBoost` | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReplicationPrioritizer.Config defaults()` | Standardkonfiguration (Skala 25 m, Wartegewicht 2/s, Ziel-Maximalwartezeit 1,0 s, Boost 1000). | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double distanceScale()` | – | – | – | – |
| `double waitWeightPerSecond()` | – | – | – | – |
| `double maxWaitSeconds()` | – | – | – | – |
| `double starvationBoost()` | – | – | – | – |

## `ReplicationPrioritizer.EntitySnapshotInfo`

```text
static final record ReplicationPrioritizer.EntitySnapshotInfo
```

Beschreibung einer für den aktuellen Tick relevanten Entität.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entityId` | `int` | eindeutige Entitäts-ID |
| `distance` | `double` | Abstand zum Betrachter (`>= 0`) |
| `importance` | `double` | Basiswichtigkeit (`> 0`) |
| `byteCost` | `int` | serialisierte Größe dieses Updates in Bytes (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntitySnapshotInfo(int entityId, double distance, double importance, int byteCost)` | Validiert die Entitätsangaben. | `entityId`<br>`distance`<br>`importance`<br>`byteCost` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int entityId()` | – | – | – | – |
| `double distance()` | – | – | – | – |
| `double importance()` | – | – | – | – |
| `int byteCost()` | – | – | – | – |

## `Revertable`

```text
interface Revertable<S>
```

Contract for mutable state containers and domain objects that support deterministic checkpoint capture and rollback restoration.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `S captureState()` | Captures an isolated snapshot of this object's current state so subsequent mutations do not affect the returned snapshot. | – | captured state snapshot | – |
| `void restoreState(S snapshot)` | Restores this object's internal state from a previously captured `snapshot` without mutating the snapshot itself. | `snapshot`: previously captured state snapshot (must not be `null`) | – | – |

## `RevertableList`

```text
class RevertableList<E> extends AbstractList<E> implements Revertable<List<E>>
```

`ArrayList`-backed `List` implementing `Revertable` with deep-safe snapshot cloning and restoration.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RevertableList()` | Creates an empty `RevertableList`. | – | – |
| `RevertableList(int initialCapacity)` | Creates an empty `RevertableList` with the specified initial capacity. | `initialCapacity`: initial list capacity (`>= 0`) | – |
| `RevertableList(Collection<? extends E> initial)` | Creates a `RevertableList` containing all elements from `initial` in iteration order. | `initial`: initial elements (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `E get(int index)` | – | `index` | – | – |
| `int size()` | – | – | – | – |
| `E set(int index, E element)` | – | `index`<br>`element` | – | – |
| `void add(int index, E element)` | – | `index`<br>`element` | – | – |
| `E remove(int index)` | – | `index` | – | – |
| `void clear()` | – | – | – | – |
| `List<E> captureState()` | Captures an unmodifiable deep-safe snapshot of all elements in this list. | – | unmodifiable cloned snapshot list | – |
| `void restoreState(List<E> snapshot)` | Replaces all elements in this list with deep-cloned copies from `snapshot`. | `snapshot`: previously captured snapshot list (must not be `null`) | – | – |

## `RevertableMap`

```text
class RevertableMap<K, V> extends AbstractMap<K, V> implements Revertable<Map<K, V>>
```

`LinkedHashMap`-backed `Map` implementing `Revertable` with deep-safe snapshot cloning and restoration. Provides `cloneValue(Object)` to safely isolate `Revertable` containers, `List`, `Map`, `Set`, primitive and object arrays, `Transform2D`, and `Serializable` values while safely preserving references to custom non-`Serializable` `@->{ ... }<<` POJOs without throwing.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RevertableMap()` | Creates an empty `RevertableMap`. | – | – |
| `RevertableMap(Map<? extends K, ? extends V> initial)` | Creates a `RevertableMap` initialized with all entries from `initial`. | `initial`: initial map entries (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | – | – | – | – |
| `boolean isEmpty()` | – | – | – | – |
| `boolean containsKey(Object key)` | – | `key` | – | – |
| `boolean containsValue(Object value)` | – | `value` | – | – |
| `V get(Object key)` | – | `key` | – | – |
| `V put(K key, V value)` | – | `key`<br>`value` | – | – |
| `V remove(Object key)` | – | `key` | – | – |
| `void putAll(Map<? extends K, ? extends V> m)` | – | `m` | – | – |
| `void clear()` | – | – | – | – |
| `Set<K> keySet()` | – | – | – | – |
| `Collection<V> values()` | – | – | – | – |
| `Set<Map.Entry<K, V>> entrySet()` | – | – | – | – |
| `Map<K, V> captureState()` | Captures an unmodifiable deep-safe snapshot of all keys and values currently in this map. | – | unmodifiable snapshot map preserving insertion order | – |
| `void restoreState(Map<K, V> snapshot)` | Replaces all entries in this map with deep-cloned copies from `snapshot`. | `snapshot`: previously captured snapshot map (must not be `null`) | – | – |
| `static Object cloneValue(Object value)` | Deep-clones an arbitrary state value safely. Handles `null`, immutable primitives/JDK value objects, `Revertable` containers and custom `Revertable` objects, `List`, `Map`, `Set`, primitive and object arrays, `Transform2D`, and `Serializable` objects. Non-`Serializable` custom POJOs (including `@->{ ... }<<` classes) and objects whose serialization fails are preserved by reference without throwing. | `value`: source value (may be `null`) | deep-cloned value, or original reference for immutable / non-serializable POJOs | – |
| `static boolean deepEquals(Object a, Object b)` | Deep-compares two arbitrary state values, including array contents and nested collections. | `a`: first value (may be `null`)<br>`b`: second value (may be `null`) | `true` if both values are structurally equal | – |

## `RevertableStateStore`

```text
class RevertableStateStore implements StateStore
```

Deterministic transactional `StateStore` backed by `RevertableMap` with full rollback, roll-forward trail preservation, diverging-branch trimming, `HistoryLog` checkpoint jump-back, and `blockRollback()` point-of-no-return barriers. Runtime execution snapshots are handled as opaque `Object` values via optional `setRuntimeHooks(Supplier, Consumer)` callbacks so `de.swfdtf.state` stays decoupled from `de.swfdtf.parser`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_ROLLBACK_DEPTH` | `int` | `200` | Default maximum number of retained rollback checkpoints. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RevertableStateStore()` | Creates an empty `RevertableStateStore` with no recorded checkpoints. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setRuntimeHooks(Supplier<Object> snapshotter, Consumer<Object> restorer)` | Attaches optional runtime snapshot capture and restore hooks (typically wired to `ScriptRuntime::snapshotExecution` and `ScriptRuntime::restoreExecution`). | `snapshotter`: supplier producing a runtime execution snapshot (may be `null`)<br>`restorer`: consumer restoring a previously captured runtime snapshot (may be `null`) | – | – |
| `long recordCheckpoint(String summary)` | Captures a checkpoint using the registered runtime snapshot hook (if any) and the given summary. | `summary`: descriptive label for this checkpoint (nullable) | unique checkpoint ID | – |
| `long recordCheckpoint(Object runtimeSnapshot, String summary)` | Captures a checkpoint with an explicit runtime snapshot and summary. If the store was previously rolled back and future checkpoints exist ahead of the cursor: advancing cleanly with an identical variable state, runtime snapshot, summary, and barrier flag preserves the existing roll-forward trail; any diverging state or branch trims invalidated future checkpoints before appending the new checkpoint. | `runtimeSnapshot`: explicit runtime execution snapshot (nullable)<br>`summary`: descriptive label for this checkpoint (nullable) | unique checkpoint ID | – |
| `int getMaxRollbackDepth()` | Returns the configured maximum number of retained rollback checkpoints. | – | maximum retained checkpoint depth (`>= 1`) | – |
| `void setMaxRollbackDepth(int maxRollbackDepth)` | Sets the maximum number of retained rollback checkpoints, immediately evicting the oldest checkpoints if the current buffer exceeds `maxRollbackDepth`. | `maxRollbackDepth`: maximum checkpoint depth (`>= 1`) | – | – |
| `boolean canRollback()` | Returns whether stepping back one checkpoint is permitted without crossing a `blockRollback()` barrier. | – | `true` if `rollback()` will succeed | – |
| `boolean rollback()` | Rolls back variables and runtime state to the immediately preceding checkpoint, unless blocked by a `blockRollback()` barrier or already at the earliest checkpoint. | – | `true` if rollback succeeded, `false` if blocked or unavailable | – |
| `boolean canRollForward()` | Returns whether stepping forward along an intact roll-forward trail is available. | – | `true` if `rollForward()` will succeed | – |
| `boolean rollForward()` | Steps forward one checkpoint along the preserved roll-forward trail and restores its state. | – | `true` if roll-forward succeeded, `false` if at the latest checkpoint | – |
| `boolean jumpToCheckpoint(long checkpointId)` | Jumps directly to the checkpoint identified by `checkpointId` (for example, from a `HistoryLog` jump-back action), refusing if the path backward would cross any `blockRollback()` barrier. | `checkpointId`: target checkpoint ID | `true` if the checkpoint was found and restored, `false` if not found or blocked | – |
| `RevertableStateStore.Checkpoint getCurrentCheckpoint()` | Returns the checkpoint at the current cursor position, or `null` if no checkpoints exist. | – | active `Checkpoint` or `null` | – |
| `List<RevertableStateStore.Checkpoint> getCheckpoints()` | Returns an immutable copy of all checkpoints currently stored on the timeline. | – | ordered list of checkpoints | – |
| `int getCursorIndex()` | Returns the 0-based index of the current checkpoint, or `-1` when empty. | – | cursor index | – |
| `void clearCheckpoints()` | Clears the recorded checkpoint history without clearing current variable values. | – | – | – |
| `void set(String key, Object value)` | – | `key`<br>`value` | – | – |
| `Object get(String key)` | – | `key` | – | – |
| `Object getOrDefault(String key, Object defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `String getString(String key, String defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `int getInt(String key, int defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `double getDouble(String key, double defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean getBoolean(String key, boolean defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean has(String key)` | – | `key` | – | – |
| `Object remove(String key)` | – | `key` | – | – |
| `Set<String> keys()` | – | – | – | – |
| `Map<String, Object> snapshotMap()` | – | – | – | – |
| `void restoreMap(Map<String, Object> snapshot)` | – | `snapshot` | – | – |
| `void blockRollback()` | – | – | – | – |
| `boolean isRollbackBlocked()` | – | – | – | – |
| `void clear()` | – | – | – | – |

## `RevertableStateStore.Checkpoint`

```text
static final record RevertableStateStore.Checkpoint
```

Immutable snapshot checkpoint capturing variable state and optional runtime execution state.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | monotonically increasing unique checkpoint ID |
| `variablesSnapshot` | `Map<String, Object>` | deep-isolated snapshot of all `StateStore` variables |
| `runtimeSnapshot` | `Object` | optional deep-isolated runtime execution snapshot (nullable) |
| `summary` | `String` | human-readable checkpoint summary (e.g., dialogue preview or label) |
| `rollbackBarrierBefore` | `boolean` | `true` if `blockRollback()` was triggered prior to recording this checkpoint, blocking rollback past it |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Checkpoint(long id, Map<String, Object> variablesSnapshot, Object runtimeSnapshot, String summary, boolean rollbackBarrierBefore)` | Creates a defensive immutable copy of the variable snapshot map. | `id`<br>`variablesSnapshot`<br>`runtimeSnapshot`<br>`summary`<br>`rollbackBarrierBefore` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `Map<String, Object> variablesSnapshot()` | – | – | – | – |
| `Object runtimeSnapshot()` | – | – | – | – |
| `String summary()` | – | – | – | – |
| `boolean rollbackBarrierBefore()` | – | – | – | – |

## `RgaSequence`

```text
final class RgaSequence<T>
```

Replicated Growable Array für geordnete Listen wie Wegpunkte und Splines (`#1221`). Elemente werden relativ zu ihrem Vorgänger eingefügt; gleichzeitige Einfügungen am selben Ort sortieren sich nach Stempel, sodass alle Repliken dieselbe Reihenfolge erhalten. Gelöschte Elemente bleiben als Grabsteine erhalten. Operationen, deren Abhängigkeit (Vorgänger oder Ziel) noch fehlt, werden zwischengespeichert und nachgeholt; das Ergebnis hängt damit nicht von der Reihenfolge der Lieferung ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RgaSequence(String replica)` | Erstellt eine leere Sequenz für eine Replik. | `replica`: eindeutige Replik-Kennung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RgaSequence.Op<T> insertAfter(RgaSequence.Id after, T value)` | Fügt lokal hinter einem Element ein; `head()` bezeichnet den Anfang. | `after`: Kennung des Vorgängers<br>`value`: Wert (nicht `null`) | erzeugte Operation zum Versand an andere Repliken | – |
| `RgaSequence.Op<T> delete(RgaSequence.Id id)` | Löscht lokal ein Element. | `id`: Kennung des Elements | erzeugte Operation zum Versand an andere Repliken | – |
| `static RgaSequence.Id head()` | Liefert die Kennung des Sequenzanfangs für Einfügungen am Anfang. | – | Anfangs-Kennung | – |
| `void apply(RgaSequence.Op<T> op)` | Spielt eine Operation einer anderen Replik ein. Fehlt eine Abhängigkeit, wird sie zurückgehalten. | `op`: Operation | – | – |
| `List<T> values()` | Liefert die sichtbaren Werte in Reihenfolge (ohne Grabsteine). | – | Werte | – |
| `List<RgaSequence.Id> ids()` | Liefert die Kennungen der sichtbaren Elemente in Reihenfolge. | – | Kennungen | – |
| `int pendingCount()` | Liefert die Anzahl noch nicht anwendbarer Operationen. | – | Anzahl wartender Operationen | – |

## `RgaSequence.Id`

```text
static final record RgaSequence.Id implements Comparable<RgaSequence.Id>
```

Eindeutige Element-Kennung: Lamport-Zähler und Replik-Kennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `counter` | `long` | Lamport-Zähler |
| `replica` | `String` | Replik-Kennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Id(long counter, String replica)` | – | `counter`<br>`replica` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(RgaSequence.Id other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long counter()` | – | – | – | – |
| `String replica()` | – | – | – | – |

## `RgaSequence.Op`

```text
static final record RgaSequence.Op<T>
```

Operation für den Austausch zwischen Repliken. Bei einer Einfügung ist `after` der Vorgänger, bei einer Löschung ist `id` das gelöschte Element.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `RgaSequence.Id` | Kennung des eingefügten bzw. gelöschten Elements |
| `after` | `RgaSequence.Id` | Kennung des Vorgängers (bei Einfügung) |
| `value` | `T` | eingefügter Wert (bei Einfügung) |
| `delete` | `boolean` | `true` für eine Löschung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Op(RgaSequence.Id id, RgaSequence.Id after, T value, boolean delete)` | – | `id`<br>`after`<br>`value`<br>`delete` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `RgaSequence.Id id()` | – | – | – | – |
| `RgaSequence.Id after()` | – | – | – | – |
| `T value()` | – | – | – | – |
| `boolean delete()` | – | – | – | – |
