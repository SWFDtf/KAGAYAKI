# `de.swfdtf.state`: SaveSlotData.SaveMetadata bis TamperEvidenceReceiptChain

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SaveSlotData.SaveMetadata`

```text
static final record SaveSlotData.SaveMetadata
```

Lightweight save-slot header metadata stored alongside the full state so save/load grids can render previews and PNG thumbnails without deserializing full game state or custom classes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotId` | `String` | canonical slot identifier (e.g., `"slot_1"`, `"quick"`, `"auto_1"`) |
| `customName` | `String` | player-defined or auto-generated slot title (nullable) |
| `savedAt` | `Instant` | UTC timestamp when saved |
| `currentLabel` | `String` | active `.vjava` label at save time (nullable) |
| `dialoguePreview` | `String` | snippet of current dialogue or scene description (nullable) |
| `playtimeSeconds` | `double` | accumulated session playtime in seconds |
| `gameVersion` | `String` | game version string from project metadata |
| `thumbnailWidth` | `int` | PNG thumbnail width in pixels (`0` if absent) |
| `thumbnailHeight` | `int` | PNG thumbnail height in pixels (`0` if absent) |
| `thumbnailPng` | `byte[]` | encoded PNG bytes (defensively copied; empty array if absent) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveMetadata(String slotId, String customName, Instant savedAt, String currentLabel, String dialoguePreview, double playtimeSeconds, String gameVersion, int thumbnailWidth, int thumbnailHeight, byte[] thumbnailPng)` | Defensively copies thumbnail PNG bytes. | `slotId`<br>`customName`<br>`savedAt`<br>`currentLabel`<br>`dialoguePreview`<br>`playtimeSeconds`<br>`gameVersion`<br>`thumbnailWidth`<br>`thumbnailHeight`<br>`thumbnailPng` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] thumbnailPng()` | Returns a defensive copy of the encoded PNG thumbnail bytes. | – | copy of PNG thumbnail bytes | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `String slotId()` | – | – | – | – |
| `String customName()` | – | – | – | – |
| `Instant savedAt()` | – | – | – | – |
| `String currentLabel()` | – | – | – | – |
| `String dialoguePreview()` | – | – | – | – |
| `double playtimeSeconds()` | – | – | – | – |
| `String gameVersion()` | – | – | – | – |
| `int thumbnailWidth()` | – | – | – | – |
| `int thumbnailHeight()` | – | – | – | – |

## `SaveSlotQueryService`

```text
final class SaveSlotQueryService
```

Query, search, sorting, and tagging service built on top of `SaveManager`. Safely scans `.ksav` files in `SaveManager#getSavesDir()` and loads them via `SaveManager#loadSlot(String)`, skipping corrupt or concurrently removed slot files.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSlotQueryService(SaveManager saveManager)` | Creates a query service backed by `saveManager`. | `saveManager`: save manager instance (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addTag(String slotId, String tag)` | Associates a tag with `slotId`. | `slotId`: save slot identifier (must not be `null` or blank)<br>`tag`: tag label (must not be `null` or blank) | – | – |
| `void removeTag(String slotId, String tag)` | Removes a tag from `slotId` if present. | `slotId`: save slot identifier (must not be `null` or blank)<br>`tag`: tag label to remove (must not be `null` or blank) | – | – |
| `Set<String> getTags(String slotId)` | Returns an unmodifiable set of tags associated with `slotId`. | `slotId`: save slot identifier (must not be `null` or blank) | immutable set of tags (empty if none exist) | – |
| `List<SaveSlotData> search(String query)` | Searches all available save slots case-insensitively across slot ID, script label, caption/title/dialogue preview, and assigned tags. | `query`: search query string (must not be `null`; blank returns all slots newest-first) | unmodifiable list of matching `SaveSlotData` sorted newest-first | – |
| `List<SaveSlotData> filterByTag(String tag)` | Returns all available save slots carrying `tag` (case-insensitive match), sorted newest-first. | `tag`: tag name to filter by (must not be `null`) | unmodifiable list of matching `SaveSlotData` | – |
| `List<SaveSlotData> filterByLabel(String currentLabel)` | Returns all available save slots whose active script label equals `currentLabel`, sorted newest-first. | `currentLabel`: script label name (must not be `null`) | unmodifiable list of matching `SaveSlotData` | – |
| `List<SaveSlotData> listSortedByNewest()` | Lists all safely loadable save slots ordered from newest to oldest `savedAt` timestamp. | – | unmodifiable list of `SaveSlotData` sorted newest-first | – |
| `List<SaveSlotData> listSortedByPlaytime()` | Lists all safely loadable save slots ordered by accumulated playtime descending. | – | unmodifiable list of `SaveSlotData` sorted by playtime descending | – |
| `Optional<SaveSlotData> findLatestSlot()` | Returns the most recently saved slot if at least one valid slot exists. | – | newest `SaveSlotData` wrapped in `Optional`, or `Optional#empty()` if none exist | – |

## `SaveSlotStressFuzzCli`

```text
final class SaveSlotStressFuzzCli
```

Feeds damaged save images to `KStateV2Codec`; only `CorruptSaveHeaderException` may come out (`#2394`). Command line: `[inputs] [seed]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] damage(byte[] valid, Random random)` | Damages one image. Half of the results get valid checksums again, so that the parser itself is reached. | `valid`: intact image<br>`random`: source | damaged copy | – |
| `static int run(String[] args, PrintStream out)` | Command line without `System.exit`. | `args`: number of inputs and seed, both optional<br>`out`: report | 0 if only controlled exceptions occurred, else 1 | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `SaveValueCodec`

```text
final class SaveValueCodec
```

Type-preserving JSON codec for KAGAYAKI persistence and save slots. Cleanly encodes and decodes primitives, boxed numbers (preserving exact Java types such as `Integer` vs `Long` vs `Float` vs `Double`), `String`, `Enum`, `List`, `RevertableList`, `Map`, `RevertableMap`, `Set`, primitive/object arrays, `Transform2D`, `ColorMatrix4f`, `Rect2f`, and arbitrary custom Java objects (including `@->{ ... }<<` `VJavaUserTypes` classes) via reflective `__vjavaClass` serialization and constructor/field reconstruction.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_VJAVA_CLASS` | `String` | `"__vjavaClass"` | JSON discriminator field for custom Java and `VJavaUserTypes` classes. |
| `KEY_FIELDS` | `String` | `"fields"` | JSON payload field holding serialized reflective object fields. |
| `KEY_KTYPE` | `String` | `"__ktype"` | JSON discriminator field for strongly typed built-in wrappers, arrays, and collections. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void registerProjectType(Class<?> type, SaveValueCodec.ProjectTypes types)` | Meldet eine Projektklasse an. | `type`: Klasse<br>`types`: Zustaendiger | – | – |
| `static ClassLoader projectLoader(ClassLoader parent, SaveValueCodec.ProjectTypes types)` | Klassenlader fuer `decode`, der Projektobjekte wiederherstellen kann. | `parent`: Klassenlader fuer alles andere<br>`types`: Projektklassen | Klassenlader | – |
| `static boolean isProjectValue(Object value)` | Ob der Wert zu einer angemeldeten Projektklasse gehoert. | `value`: Wert | ob Projektobjekt | – |
| `static Gson createGson(boolean prettyPrinting)` | Creates a configured `Gson` instance with lossless adapters for `Instant`, `byte[]` (Base64), `ColorMatrix4f`, and `Transform2D` (including `NaN` alignments). | `prettyPrinting`: `true` for indented JSON, `false` for compact JSON | configured `Gson` instance | – |
| `static JsonElement encode(Object value)` | Encodes an arbitrary Java value into a type-preserving `JsonElement`. | `value`: source value (may be `null`) | encoded `JsonElement` | – |
| `static JsonObject encodeMap(Map<String, ?> map)` | Encodes a string-keyed variable map into a `JsonObject`. | `map`: source map (must not be `null`) | encoded `JsonObject` | – |
| `static Object decode(JsonElement element, ClassLoader optionalUserClassLoader)` | Decodes a `JsonElement` produced by `encode(Object)` back into Java objects, resolving custom `__vjavaClass` types with `optionalUserClassLoader`. | `element`: JSON element (may be `null`)<br>`optionalUserClassLoader`: optional classloader holding compiled `VJavaUserTypes` (nullable) | decoded Java value | – |
| `static Map<String, Object> decodeMap(JsonObject obj, ClassLoader optionalUserClassLoader)` | Decodes a top-level `JsonObject` variable map encoded via `encodeMap(Map)`. | `obj`: source JSON object (nullable)<br>`optionalUserClassLoader`: optional user classloader (nullable) | mutable `LinkedHashMap` of decoded variables | – |

## `SaveValueCodec.ProjectTypes`

```text
static interface SaveValueCodec.ProjectTypes
```

Klassen eines Projekts (`.java`-Dateien). Sie werden nicht per Reflexion serialisiert und nur ueber den Klassenlader wiederhergestellt, der genau diese Klassen kennt; die Namensliste oben bleibt unveraendert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String typeName(Class<?> type)` | Name, unter dem `type` gespeichert wird. | `type`: Klasse eines Werts | Binaername oder `null`, wenn die Klasse nicht zum Projekt gehoert | – |
| `Map<String, Object> saveState(Object value)` | Zustand eines Projektobjekts. | `value`: Objekt | Feldname und Wert | – |
| `Object restore(String typeName, Map<String, Object> state)` | Baut ein Objekt wieder auf. | `typeName`: gespeicherter Name<br>`state`: Feldname und Wert | neues Objekt | – |
| `Object restoreEnum(String typeName, String constant)` | Enum-Konstante des Projekts. | `typeName`: gespeicherter Name<br>`constant`: Konstantenname | Konstante | – |
| `Object copy(Object value)` | Kopie fuer einen Rollback-Punkt. | `value`: Projektobjekt | Kopie | – |
| `boolean sameState(Object a, Object b)` | Ob zwei Projektobjekte denselben gespeicherten Zustand haben. | `a`: erstes<br>`b`: zweites | ob gleich | – |

## `SaveWorkflowServices`

```text
final class SaveWorkflowServices
```

High-level save integrity, portable \`.vsave\` packaging, cloud-sync merging, multi-profile isolation, quick-save rings, trash/undo recovery, telemetry, and migration batch validation services (`#0520`–`#0595`, excluding P3 `#0530`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatWasdArenaBadge(String arenaLabel, float x, float y)` | Formats descriptive WASD arena save metadata subtitles showing current coordinates (`#1003`). | `arenaLabel`: optional arena label (nullable)<br>`x`: player X coordinate<br>`y`: player Y coordinate | formatted save badge string | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager
```

Multi-profile isolation, OS save root resolution, cloud-sync persistent conflict resolution, New-Game+, label compatibility fallback, content-hash read tracking, episode import, codex timeline, chapter stats JSON, opt-in telemetry, and bonus scene unlocks (`#0527`, `#0528`, `#0529`, `#0531`, `#0536`, `#0548`, `#0558`, `#0564`, `#0565`, `#0574`, `#0585`, `#0591`, `#0593`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudSyncAndProfileManager()` | Creates a `CloudSyncAndProfileManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolveProfileDirectory(Path baseSavesDir, String profileId)` | Resolves isolated per-player save directory `<baseSavesDir>/<profile>/` (`#0529`). | `baseSavesDir`: root saves directory<br>`profileId`: player profile identifier | normalized profile save directory path | – |
| `static Path resolvePlatformSaveDirectory(String appName, boolean portableMode, Path installDir, boolean installDirWritable, Path userHome, String osName)` | Resolves OS-appropriate save directory falling back from portable `installDir/saves` to user home AppData / Application Support / XDG when read-only (`#0536`). | `appName`: application folder name<br>`portableMode`: whether portable mode is preferred when writable<br>`installDir`: installation directory<br>`installDirWritable`: whether `installDir` is writable<br>`userHome`: user home path<br>`osName`: target OS name (`System.getProperty("os.name")`) | resolved save directory path | – |
| `static SaveWorkflowServices.CloudSyncAndProfileManager.CloudMergeResult mergePersistentSnapshots(SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput local, SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput remote)` | Resolves cloud-sync conflict via union merge of persistent unlocks and newest-wins for save slot (`#0531`). | `local`: local device persistent state<br>`remote`: remote cloud persistent state | conflict-free `CloudMergeResult` | – |
| `static void resetRunKeepPersistent(StateStore runStore, PersistentAccess persistent, Set<String> carryOverKeys)` | Resets run-local variables cleanly for New-Game+ while preserving carried-over keys and keeping cross-save `PersistentAccess` meta-data completely intact (`#0528`). | `runStore`: active run state store<br>`persistent`: persistent meta store<br>`carryOverKeys`: variable keys retained into New-Game+ | – | – |
| `static SaveWorkflowServices.CloudSyncAndProfileManager.LabelResolution resolveLabelCompatibility(String savedLabel, String chapterStartFallback, Set<String> availableLabels, Map<String, String> renameAliases)` | Resolves a saved label safely against renamed aliases or chapter fallback (`#0527`). | `savedLabel`: label recorded in save<br>`chapterStartFallback`: fallback chapter start label<br>`availableLabels`: valid labels in current script build<br>`renameAliases`: map of deprecated label name to new label name | `LabelResolution` without throwing on missing label | – |
| `static String computeContentLineId(String label, String sentenceText)` | Generates a content-hash line ID invariant to line insertions above in a label (`#0548`). | `label`: enclosing label name<br>`sentenceText`: dialogue sentence text | deterministic content-hash read identifier | – |
| `static boolean shouldStopSkipAtLine(PreferencesState prefs, PersistentAccess persistent, String contentLineId)` | Evaluates whether skip mode should stop at `contentLineId` (`#0564`). | `prefs`: player preferences<br>`persistent`: persistent read-line store<br>`contentLineId`: current line ID | `true` when skip must stop because line is unread and skipUnread is disabled | – |
| `static Map<String, Object> importPreviousEpisodeSave(SaveRepository previousRepo, String slotId, Set<String> allowedExportKeys, StateStore targetStore)` | Imports allowlisted state variables from a completed prior episode save (`#0558`). | `previousRepo`: prior episode save repository<br>`slotId`: source slot ID<br>`allowedExportKeys`: allowlisted keys permitted to transfer<br>`targetStore`: target episode state store | map of imported key/value pairs | `IOException`: if slot does not exist or cannot be decoded |
| `static double calculateDiscoveryPercent(Set<String> visitedLabels, Set<String> allStoryLabels)` | Computes overall chapter discovery percentage in `[0.0, 100.0]` (`#0574`). | `visitedLabels`: visited story labels<br>`allStoryLabels`: all story labels in project | percentage from `0.0` to `100.0` | – |
| `static String exportChapterStatsJson(Map<String, Double> chapterDurationsSec, Set<String> visitedLabels, Set<String> allStoryLabels)` | Exports chapter duration and discovery analytics as stable JSON (`#0591`). | `chapterDurationsSec`: elapsed seconds per chapter<br>`visitedLabels`: visited story labels<br>`allStoryLabels`: all story labels | formatted UTF-8 JSON report | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.BetaDecisionTelemetry`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager.BetaDecisionTelemetry
```

Opt-in local-only betatest decision telemetry collecting zero network requests (`#0585`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BetaDecisionTelemetry()` | Creates a `BetaDecisionTelemetry` instance with opt-in disabled by default. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOptInEnabled(boolean optInEnabled)` | Enables or disables local anonymous decision logging. | `optInEnabled`: `true` only after explicit player consent | – | – |
| `boolean isOptInEnabled()` | Returns whether telemetry opt-in is enabled. | – | `true` when enabled | – |
| `void recordDecision(String label, String option)` | Records a decision step locally only when opted in. | `label`: choice menu label<br>`option`: chosen option index or caption | – | – |
| `String exportLocalJson()` | Exports locally collected choice sequence as UTF-8 JSON without making any network calls. | – | local telemetry JSON string | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.BonusSceneUnlockRegistry`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager.BonusSceneUnlockRegistry
```

Unlocks and queries post-ending bonus scenes persistently across runs (`#0593`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BonusSceneUnlockRegistry(PersistentAccess persistentAccess)` | Creates a `BonusSceneUnlockRegistry` backed by `persistentAccess`. | `persistentAccess`: persistent storage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void unlockBonusScene(String bonusSceneId)` | Persistently unlocks `bonusSceneId`. | `bonusSceneId`: bonus scene identifier | – | – |
| `boolean isBonusSceneUnlocked(String bonusSceneId)` | Returns whether `bonusSceneId` was unlocked across any prior run. | `bonusSceneId`: bonus scene identifier | `true` if unlocked | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.CloudMergeResult`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.CloudMergeResult
```

Result of merging two conflicting device/cloud states (`#0531`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mergedReadLines` | `Set<String>` | union of read lines |
| `mergedEndings` | `Set<String>` | union of endings |
| `mergedCgs` | `Set<String>` | union of CGs |
| `mergedTracks` | `Set<String>` | union of music tracks |
| `mergedAchievements` | `Set<String>` | union of achievements |
| `winningLatestSlot` | `Optional<SaveSlotData>` | newer save slot by timestamp (remote wins on exact tie) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudMergeResult(Set<String> mergedReadLines, Set<String> mergedEndings, Set<String> mergedCgs, Set<String> mergedTracks, Set<String> mergedAchievements, Optional<SaveSlotData> winningLatestSlot)` | – | `mergedReadLines`<br>`mergedEndings`<br>`mergedCgs`<br>`mergedTracks`<br>`mergedAchievements`<br>`winningLatestSlot` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> mergedReadLines()` | – | – | – | – |
| `Set<String> mergedEndings()` | – | – | – | – |
| `Set<String> mergedCgs()` | – | – | – | – |
| `Set<String> mergedTracks()` | – | – | – | – |
| `Set<String> mergedAchievements()` | – | – | – | – |
| `Optional<SaveSlotData> winningLatestSlot()` | – | – | – | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord
```

Codex glossary unlock event entry (`#0565`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryId` | `String` | codex entry ID |
| `chapterId` | `String` | chapter/label where unlocked |
| `unlockedAt` | `Instant` | UTC unlock timestamp |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexUnlockRecord(String entryId, String chapterId, Instant unlockedAt)` | – | `entryId`<br>`chapterId`<br>`unlockedAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryId()` | – | – | – | – |
| `String chapterId()` | – | – | – | – |
| `Instant unlockedAt()` | – | – | – | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockTimeline`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockTimeline
```

Tracks codex unlock chronology and chapter provenance (`#0565`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexUnlockTimeline()` | Creates an empty `CodexUnlockTimeline`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordUnlock(String entryId, String chapterId, Instant unlockedAt)` | Records unlock if not already present in timeline. | `entryId`: codex entry ID<br>`chapterId`: chapter where unlocked<br>`unlockedAt`: UTC timestamp | – | – |
| `List<SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord> listChronological()` | Returns timeline records sorted chronologically. | – | immutable chronological list | – |
| `List<SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord> listAlphabetical()` | Returns timeline records sorted alphabetically by entry ID. | – | immutable alphabetical list | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.LabelResolution`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.LabelResolution
```

Outcome of resolving a possibly renamed or removed label on save load (`#0527`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetLabel` | `String` | resolved valid target label |
| `usedFallback` | `boolean` | `true` if fallback alias or chapter start was selected |
| `notice` | `String` | optional player-facing notice message |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelResolution(String targetLabel, boolean usedFallback, String notice)` | – | `targetLabel`<br>`usedFallback`<br>`notice` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean usedFallback()` | – | – | – | – |
| `String notice()` | – | – | – | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput
```

Snapshot payload used during cloud-sync merge (`#0531`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `updatedAt` | `Instant` | UTC modification timestamp |
| `readLines` | `Set<String>` | unlocked read line IDs |
| `endings` | `Set<String>` | unlocked endings |
| `cgs` | `Set<String>` | unlocked gallery CG IDs |
| `tracks` | `Set<String>` | unlocked music track IDs |
| `achievements` | `Set<String>` | unlocked achievement IDs |
| `latestSlot` | `Optional<SaveSlotData>` | newest save slot metadata/payload (optional) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentMergeInput(Instant updatedAt, Set<String> readLines, Set<String> endings, Set<String> cgs, Set<String> tracks, Set<String> achievements, Optional<SaveSlotData> latestSlot)` | Defensively copies sets. | `updatedAt`<br>`readLines`<br>`endings`<br>`cgs`<br>`tracks`<br>`achievements`<br>`latestSlot` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant updatedAt()` | – | – | – | – |
| `Set<String> readLines()` | – | – | – | – |
| `Set<String> endings()` | – | – | – | – |
| `Set<String> cgs()` | – | – | – | – |
| `Set<String> tracks()` | – | – | – | – |
| `Set<String> achievements()` | – | – | – | – |
| `Optional<SaveSlotData> latestSlot()` | – | – | – | – |

## `SaveWorkflowServices.SaveIntegrityAndCodec`

```text
static final class SaveWorkflowServices.SaveIntegrityAndCodec
```

Save integrity signing/verification, GZIP/UTF-8 auto-detection, \`.vsave\` transport packaging, persistent auto-repair, and reflective snapshot diffing (`#0520`, `#0521`, `#0534`, `#0556`, `#0562`, `#0569`, `#0583`, `#0589`, `#0592`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveIntegrityAndCodec()` | Creates a `SaveIntegrityAndCodec`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String computeHmacSha256Hex(byte[] payload, byte[] secret)` | Computes lowercase hex HMAC-SHA256 for `payload` using `secret`. | `payload`: payload bytes<br>`secret`: HMAC key bytes | 64-character hex digest | – |
| `static String wrapSignedJson(String utf8Json, String secret)` | Wraps raw UTF-8 JSON inside an integrity envelope containing an HMAC-SHA256 signature (`#0520`). | `utf8Json`: valid JSON string<br>`secret`: integrity secret passphrase | signed JSON envelope string | – |
| `static String verifyAndUnwrapSignedJson(String signedEnvelope, String secret)` | Validates JSON structural completeness and HMAC-SHA256 signature, rejecting truncated or tampered save payloads before object deserialization (`#0520`). | `signedEnvelope`: signed JSON string<br>`secret`: expected integrity secret | verified inner JSON string | `IOException`: if JSON is truncated, malformed, or HMAC verification fails |
| `static JsonElement validateNonTruncatedJson(String rawJson)` | Validates that JSON text parses completely and is not truncated. | `rawJson`: candidate JSON text | parsed root `JsonElement` | – |
| `static byte[] encodeJsonPayload(Object value, boolean compressGzip, boolean prettyPrint)` | Serializes an arbitrary object/JSON payload to UTF-8 bytes, optionally pretty-printed (`#0569`) and GZIP-compressed (`#0534`, `#0592`). | `value`: object or already-built `JsonElement`<br>`compressGzip`: `true` to GZIP-compress bytes<br>`prettyPrint`: `true` for readable indented JSON | UTF-8 JSON bytes or GZIP bytes | `IOException`: if GZIP compression fails |
| `static String decodeAutoDetectGzipOrJson(byte[] rawBytes)` | Auto-detects GZIP magic header (`0x1F 0x8B`) vs plain UTF-8 JSON object (`0x7B`) and decodes cleanly into a UTF-8 JSON string (`#0534`, `#0592`). | `rawBytes`: raw save bytes | decoded UTF-8 JSON string | `IOException`: if bytes are empty, truncated, or neither valid GZIP nor valid JSON |
| `static byte[] exportVsavePackage(SaveSlotData slot, String projectId)` | Exports a `SaveSlotData` into a portable `.vsave` ZIP bundle including embedded PNG thumbnail and `projectId` manifest (`#0521`). | `slot`: save slot snapshot<br>`projectId`: originating project ID | portable `.vsave` ZIP bytes | `IOException`: if ZIP packaging fails |
| `static SaveWorkflowServices.SaveIntegrityAndCodec.ImportedVsaveResult importVsavePackage(byte[] vsaveBytes, String expectedProjectId, SaveRepository repository, String targetSlotId)` | Validates `expectedProjectId` compatibility and imports a portable `.vsave` ZIP bundle into `repository` under `targetSlotId` (`#0521`). | `vsaveBytes`: portable `.vsave` archive bytes<br>`expectedProjectId`: target project ID that must match the manifest<br>`repository`: target save repository (nullable to decode without writing)<br>`targetSlotId`: target slot ID when importing into `repository` | imported `ImportedVsaveResult` | `IOException`: if package is corrupt or project IDs mismatch |
| `static SaveWorkflowServices.SaveIntegrityAndCodec.PersistentRepairReport repairPersistentJsonIfCorrupt(Path persistentJsonFile)` | Checks `persistentJsonFile`; if empty or syntactically corrupt, moves it to `<name>.corrupt` and recreates a clean JSON file with warning (`#0562`). | `persistentJsonFile`: path to persistent JSON file | `PersistentRepairReport` | `IOException`: if filesystem operations fail |
| `static String resolveSafeShowPosition(String transformName, Set<String> validTransforms)` | Resolves old removed/unknown transform names safely to `"center"` (`#0556`). | `transformName`: saved transform name (nullable)<br>`validTransforms`: known valid transform names | valid transform name or `"center"` | – |
| `static List<String> previewMissingMods(Collection<String> requiredMods, Set<String> installedMods)` | Returns sorted list of mod/plugin IDs required by a save that are missing locally (`#0583`). | `requiredMods`: required mod IDs recorded in save<br>`installedMods`: currently installed mod IDs | immutable sorted list of missing mod IDs | – |
| `static Optional<String> diffSnapshots(Object expected, Object actual)` | Compares two snapshots recursively and returns the first differing field path and values if unequal (`#0589`). | `expected`: expected snapshot object<br>`actual`: actual snapshot object | descriptive mismatch message if unequal, or `Optional#empty()` when identical | – |
| `static void assertSnapshotsEqual(Object expected, Object actual)` | Assertion helper failing with the exact differing field path when snapshots diverge (`#0589`). | `expected`: expected snapshot object<br>`actual`: actual snapshot object | – | `AssertionError`: if any field differs |
| `static String encodeSealedSecret(String secretId, String value)` | Encodes a signed obfuscated secret token deterministically without external keys (`#0557`). | `secretId`: secret identifier<br>`value`: secret value | portable signed token | – |
| `static Optional<Map.Entry<String, String>> decodeSealedSecret(String token)` | Verifies and decodes a sealed secret token created by `encodeSealedSecret` (`#0557`). | `token`: signed sealed token | `Map.entry(secretId, value)` if valid | – |

## `SaveWorkflowServices.SaveIntegrityAndCodec.ImportedVsaveResult`

```text
static final record SaveWorkflowServices.SaveIntegrityAndCodec.ImportedVsaveResult
```

Result returned by `importVsavePackage`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotData` | `SaveSlotData` | imported `SaveSlotData` |
| `projectId` | `String` | embedded project identifier from the package manifest |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportedVsaveResult(SaveSlotData slotData, String projectId)` | – | `slotData`<br>`projectId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SaveSlotData slotData()` | – | – | – | – |
| `String projectId()` | – | – | – | – |

## `SaveWorkflowServices.SaveIntegrityAndCodec.PersistentRepairReport`

```text
static final record SaveWorkflowServices.SaveIntegrityAndCodec.PersistentRepairReport
```

Report returned by persistent file auto-repair (`#0562`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `repaired` | `boolean` | `true` if corrupt/empty file was repaired |
| `backupPath` | `Optional<Path>` | path to `.corrupt` backup if created (nullable) |
| `warningMessage` | `String` | diagnostic user-facing warning message |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentRepairReport(boolean repaired, Optional<Path> backupPath, String warningMessage)` | – | `repaired`<br>`backupPath`<br>`warningMessage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean repaired()` | – | – | – | – |
| `Optional<Path> backupPath()` | – | – | – | – |
| `String warningMessage()` | – | – | – | – |

## `SaveWorkflowServices.SaveWorkflowController`

```text
static final class SaveWorkflowServices.SaveWorkflowController
```

Save/load UX workflow controller handling async background saving, timed-choice/hook preconditions, quick-save ring buffers, pre-choice slots, quit autosaves, trash undo recovery, clock-driven indicators, deterministic PRNG seeds, batch checkpoint QA, and default-variable documentation (`#0526`, `#0537`–`#0542`, `#0545`–`#0547`, `#0561`, `#0563`, `#0567`, `#0568`, `#0570`, `#0572`, `#0575`, `#0576`, `#0579`, `#0580`, `#0586`, `#0588`, `#0590`, `#0594`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveWorkflowController(SaveRepository repository, Clock clock)` | Creates a synchronous `SaveWorkflowController` using `Runnable::run`. | `repository`: backing save repository<br>`clock`: injected clock for deterministic testing (`#0567`) | – |
| `SaveWorkflowController(SaveRepository repository, Clock clock, Executor ioExecutor)` | Creates a `SaveWorkflowController` with configurable async I/O executor (`#0546`). | `repository`: backing save repository<br>`clock`: injected clock<br>`ioExecutor`: background executor for non-blocking disk/storage writes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSavePrecondition(BooleanSupplier precondition, Supplier<String> denyReason)` | Configures a custom save precondition hook (e.g. disabling save during real-time minigames) (`#0539`). | `precondition`: supplier returning `true` when saving is permitted<br>`denyReason`: supplier returning explanation shown when denied | – | – |
| `void setAllowSaveInTimedChoice(boolean allowSaveInTimedChoice)` | Sets whether saving is allowed while a timed `menu` choice is active (`#0575`). | `allowSaveInTimedChoice`: `true` to allow saving during timed choices | – | – |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome saveSlot(String slotId, SaveSlotData snapshot, boolean inTimedChoice, boolean studioCheatUsed)` | Saves an immutable snapshot to `slotId`, checking preconditions, timed-choice rules, developer taint marking (`#0545`), per-slot write lock (`#0588`), and async dispatch (`#0546`), while activating the non-blocking 0.8 s save indicator (`#0579`). | `slotId`: target slot ID<br>`snapshot`: immutable save slot snapshot<br>`inTimedChoice`: whether a timed `menu` choice is active<br>`studioCheatUsed`: whether studio warp/cheats were used in this run | `SaveOutcome` | – |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome quickSaveRing(SaveSlotData snapshot)` | Saves into a rotating 3-slot quick-save ring (`quick-1..quick-3`) where `quick-1` is always the newest snapshot (`#0538`). | `snapshot`: current state snapshot | completed `SaveOutcome` for `quick-1` | `IOException`: if ring rotation fails |
| `Optional<SaveSlotData> quickLoadLatest()` | Loads the latest quick-save slot (`quick-1`) (`#0538`). | – | loaded `SaveSlotData` if present | `IOException`: if decoding fails |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome savePreChoice(SaveSlotData snapshot)` | Saves automatic branch backup slot `last_choice` right before presenting choices (`#0590`). | `snapshot`: current pre-choice snapshot | `SaveOutcome` | – |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome autosaveOnQuit(PreferencesState prefs, SaveSlotData snapshot)` | Executes automatic save on normal quit when `PreferencesState#isAutosaveOnQuit()` is true (`#0526`). | `prefs`: user preferences<br>`snapshot`: closing state snapshot | `SaveOutcome` | – |
| `SaveSlotData updateSlotNote(String slotId, String noteText)` | Updates the custom player note on an existing save slot without modifying state (`#0541`). | `slotId`: existing slot ID<br>`noteText`: updated player note | updated `SaveSlotData` | `IOException`: if slot missing or write fails |
| `boolean deleteSlot(String slotId, boolean confirmed)` | Deletes `slotId` into the session trash bin when `confirmed == true` (`#0542`, `#0568`). | `slotId`: target slot ID<br>`confirmed`: whether deletion was explicitly confirmed | `true` if deleted and placed in undo trash | `IOException`: if storage error occurs |
| `Optional<String> undoLastDelete()` | Restores the most recently deleted save slot (including thumbnail and metadata) (`#0542`). | – | restored slot ID if trash had an entry | `IOException`: if write fails |
| `boolean isSaveIndicatorVisible()` | Returns whether non-blocking \`"Speichert…"\` HUD badge is visible at current clock instant (`#0579`). | – | `true` within 0.8 s after last save | – |
| `static boolean shouldConfirmBeforeLoad(boolean inActiveGameplay, boolean hasUnsavedProgress)` | Returns whether loading requires a confirmation dialog to protect unsaved progress (`#0547`). | `inActiveGameplay`: `false` on main menu, `true` during gameplay<br>`hasUnsavedProgress`: `true` if unstored steps exist since last save | `true` when prompt should be shown | – |
| `static boolean shouldConfirmBeforeNewGame(boolean hasUnsavedProgress)` | Returns whether starting a New Game requires a confirmation reminder (`#0572`). | `hasUnsavedProgress`: `true` when current run has unsaved steps | `true` when reminder prompt should be shown | – |
| `List<SaveSlotData.SaveMetadata> listMetadataPage(String chapterFilter, String sortMode, int pageIndex, int pageSize)` | Lists paginated metadata filtered by optional chapter label and sorted by `sortMode` (`"LAST_SAVED"` or `"SLOT_NUMBER"`) (`#0561`, `#0580`, `#0594`). | `chapterFilter`: optional label/chapter filter (null or blank means all chapters)<br>`sortMode`: sort mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`)<br>`pageIndex`: 0-based page index<br>`pageSize`: items per page (clamped `[6, 100]`) | immutable list of matching `SaveMetadata` | `IOException`: if repository inspection fails |
| `List<SaveWorkflowServices.SaveWorkflowController.BatchCheckpointResult> batchValidateCheckpoints(List<String> slotIds, SaveMigrationService migrationService, int targetVersion)` | Loads and migrates a list of QA checkpoints sequentially, producing PASS/FAIL reports (`#0570`). | `slotIds`: checkpoint slot IDs to test<br>`migrationService`: configured migration service<br>`targetVersion`: target save schema version | list of `BatchCheckpointResult` | – |
| `static String exportDefaultVariablesMarkdown(List<SaveWorkflowServices.SaveWorkflowController.DefaultVariableDoc> declarations)` | Exports markdown table documenting project `default` variables for co-authors (`#0576`). | `declarations`: declared default variable docs | formatted Markdown table string | – |
| `static double nextDeterministicRandom(StateStore store)` | Stores/restores deterministic PRNG seed in `StateStore` to keep RNG reproducible across QuickSave/QuickLoad (`#0540`). | `store`: state store | next deterministic random double in `[0, 1)` with updated seed saved | – |
| `static SaveSlotData syncVoiceBookmark(SaveSlotData slot, SaveSlotData.SavedVoiceBookmark bookmark, boolean trackEnded)` | Synchronizes active voice bookmark metadata into save state and clears on track end (`#0586`). | `slot`: current save slot<br>`bookmark`: active bookmark or `null` to clear<br>`trackEnded`: whether the voice clip finished playing | updated `SaveSlotData` | – |
| `Optional<SaveSlotData> loadSlot(String slotId)` | Loads and decodes `slotId` cleanly from `SaveRepository`. | `slotId`: validated slot ID | decoded `SaveSlotData` if present | `IOException`: if file cannot be decoded |

## `SaveWorkflowServices.SaveWorkflowController.BatchCheckpointResult`

```text
static final record SaveWorkflowServices.SaveWorkflowController.BatchCheckpointResult
```

Single-slot report entry from QA batch checkpoint validation (`#0570`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotId` | `String` | slot identifier |
| `passed` | `boolean` | `true` when load + migration succeeded |
| `sourceVersion` | `int` | original schema version |
| `targetVersion` | `int` | migrated schema version |
| `migrationTrail` | `List<String>` | applied migration steps |
| `errorMessage` | `String` | error description when `passed == false` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BatchCheckpointResult(String slotId, boolean passed, int sourceVersion, int targetVersion, List<String> migrationTrail, String errorMessage)` | Defensively copies migration trail. | `slotId`<br>`passed`<br>`sourceVersion`<br>`targetVersion`<br>`migrationTrail`<br>`errorMessage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String slotId()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `int sourceVersion()` | – | – | – | – |
| `int targetVersion()` | – | – | – | – |
| `List<String> migrationTrail()` | – | – | – | – |
| `String errorMessage()` | – | – | – | – |

## `SaveWorkflowServices.SaveWorkflowController.DefaultVariableDoc`

```text
static final record SaveWorkflowServices.SaveWorkflowController.DefaultVariableDoc
```

Variable documentation metadata extracted from project `default` declarations (`#0576`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | variable name |
| `typeName` | `String` | declared/inferred type name |
| `defaultValue` | `String` | initial default value literal |
| `description` | `String` | author note |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DefaultVariableDoc(String name, String typeName, String defaultValue, String description)` | – | `name`<br>`typeName`<br>`defaultValue`<br>`description` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String typeName()` | – | – | – | – |
| `String defaultValue()` | – | – | – | – |
| `String description()` | – | – | – | – |

## `SaveWorkflowServices.SaveWorkflowController.PlaytimeAccumulator`

```text
static final class SaveWorkflowServices.SaveWorkflowController.PlaytimeAccumulator
```

Active session playtime accumulator continuing accurately across save/load timestamps (`#0537`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlaytimeAccumulator(Clock clock)` | Creates a `PlaytimeAccumulator` driven by `clock`. | `clock`: injected clock source | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void resumeFromSave(double loadedPlaytimeSeconds)` | Resumes playtime counting from `loadedPlaytimeSeconds` saved in a loaded slot. | `loadedPlaytimeSeconds`: accumulated playtime seconds from save metadata | – | – |
| `double getTotalPlaytimeSeconds()` | Returns total accumulated active playtime in seconds. | – | total playtime seconds | – |

## `SaveWorkflowServices.SaveWorkflowController.SaveOutcome`

```text
static final record SaveWorkflowServices.SaveWorkflowController.SaveOutcome
```

Result of attempting a save operation through precondition checks (`#0539`, `#0575`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `saved` | `boolean` | `true` if save succeeded or was dispatched |
| `slotId` | `String` | target slot identifier |
| `message` | `String` | toast / denial reason message |
| `writeFuture` | `CompletableFuture<Void>` | completion future for async disk flush (`#0546`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveOutcome(boolean saved, String slotId, String message, CompletableFuture<Void> writeFuture)` | – | `saved`<br>`slotId`<br>`message`<br>`writeFuture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean saved()` | – | – | – | – |
| `String slotId()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `CompletableFuture<Void> writeFuture()` | – | – | – | – |

## `SaveWorkflowServices.SessionResetCoordinator`

```text
static final class SaveWorkflowServices.SessionResetCoordinator
```

Resets active session variables, WASD motion controllers, and audio state cleanly when returning to the title screen so repeated runs behave identically (`#1012`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionResetCoordinator()` | Creates a `SessionResetCoordinator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void resetToTitle(StateStore store, Runnable clearMotionAndAudio)` | Clears transient campaign state and runs optional subsystem cleanup (`#1012`). | `store`: campaign state store (must not be `null`)<br>`clearMotionAndAudio`: optional motion/tween/audio reset hook (nullable) | – | – |

## `SchemaBackwardCompatGenerator`

```text
final class SchemaBackwardCompatGenerator
```

Writes a `SaveMigrationStep` skeleton from two schema snapshots (`#2357`); only fields whose type changed get a TODO. Command line: `<old.schema> <new.schema> <fromVersion> <toVersion> <outDir>`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generate(SchemaEvolutionValidator.Snapshot before, SchemaEvolutionValidator.Snapshot after, int fromVersion, int toVersion)` | Builds the source file. | `before`: old schema<br>`after`: new schema<br>`fromVersion`: source version<br>`toVersion`: target version | Java source of the class `className` | – |
| `static String className(SchemaEvolutionValidator.Snapshot after, int fromVersion, int toVersion)` | Name of the generated class. | `after`: new schema<br>`fromVersion`: source version<br>`toVersion`: target version | simple class name | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Command line without `System.exit`. | `args`: see class description<br>`out`: normal output<br>`err`: error output | 0 done, 1 error, 2 wrong usage | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `SchemaCanonicalFingerprint`

```text
final class SchemaCanonicalFingerprint
```

SHA-256 over field id, type and nullability of a `SaveRecord`, independent of layout, comments, methods and declaration order (`#2347`). For annotation processors, because `FieldId` is gone at run time. Primitive components are not nullable, all others are.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String of(TypeElement record)` | Fingerprint of a record as seen by the compiler. | `record`: annotated record | 64 hex digits | `IllegalArgumentException`: if a component has no or a duplicate field id |

## `SchemaDocMarkdownPublisher`

```text
final class SchemaDocMarkdownPublisher
```

Markdown reference of `SaveRecord` types for modding wikis: field ids, types and default values, sorted by name and id (`#2390`). For annotation processors, like `SchemaCanonicalFingerprint`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String render(String version, Collection<? extends TypeElement> records)` | Renders the reference. | `version`: version of the game or mod API<br>`records`: annotated records | Markdown | – |

## `SchemaEvolutionValidator`

```text
final class SchemaEvolutionValidator
```

Build-Prüfung der Schema-Evolution von `SaveRecord`-Typen gegen historische Snapshots (`#2250`). Gradle-Task `verifySaveSchema` ruft `main(String[])` auf; Exit-Code `1` bei Verstößen bricht den Build ab. Gefunden werden `@SaveRecord`-Records über ihre Klassendateien (die Annotation hat `CLASS`-Retention, daher Konstantenpool-Suche nach `Lde/swfdtf/state/SaveRecord;`); die Felder liefern die Record-Komponenten (`Optional<…>` = optional, sonst Pflichtfeld). Snapshots (`<FQCN>[.<Suffix>].schema`) nennen Record, `Compatibility` und Felder; jeder Snapshot eines Records wird geprüft. Regeln: (1) Ein im Snapshot vorhandenes Pflichtfeld darf nur mit `DeprecatedField`-Fallback entfernt werden (in jedem Modus — ältere Leser bzw. Spielstände verlören es sonst still); (2) ein neues Pflichtfeld bricht `Compatibility#BACKWARD` und `Compatibility#FULL` (alte Spielstände haben es nicht); (3) Typänderungen sind immer unzulässig; (4) ein `@DeprecatedField` für ein noch vorhandenes Feld ist widersprüchlich.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SchemaEvolutionValidator.Snapshot snapshotOf(Class<?> recordType, SchemaEvolutionValidator.Compatibility compatibility)` | Erzeugt den aktuellen Snapshot eines Records. | `recordType`: Record-Klasse<br>`compatibility`: Modus | Snapshot | – |
| `static List<String> validate(SchemaEvolutionValidator.Snapshot historic, Class<?> recordType)` | Prüft einen Record gegen einen historischen Snapshot. | `historic`: Snapshot<br>`recordType`: aktueller Record | Verstöße (leer = kompatibel) | – |
| `static List<String> discover(Path classesDir)` | Findet alle `@SaveRecord`-Klassen eines Klassenverzeichnisses. | `classesDir`: Klassenverzeichnis | voll qualifizierte Klassennamen (sortiert) | `IOException`: bei E/A-Fehlern |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt die Prüfung aus. Argumente: `--snapshots <dir>`, beliebig viele `--classes <dir>` (Suche nach `@SaveRecord`) und/oder `--record <FQCN>`, optional `--update` (Snapshots `<FQCN>.schema` neu schreiben statt prüfen). | `args`: Argumente<br>`out`: Ausgabe<br>`err`: Fehlerausgabe | `0` kompatibel, `1` Verstöße, `2` Aufruf-/Ladefehler | – |
| `static void main(String[] args)` | Einstieg für den Gradle-Task `verifySaveSchema`; beendet die JVM bei Verstößen mit Exit-Code `1`. | `args`: siehe `run(String[], PrintStream, PrintStream)` | – | – |

## `SchemaEvolutionValidator.Compatibility`

```text
static final enum SchemaEvolutionValidator.Compatibility
```

Kompatibilitätsmodus eines Snapshots.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BACKWARD` | Neuer Code liest alte Spielstände. |
| `FORWARD` | Alter Code liest neue Spielstände. |
| `FULL` | Beides. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SchemaEvolutionValidator.Compatibility[] values()` | – | – | – | – |
| `static SchemaEvolutionValidator.Compatibility valueOf(String name)` | – | `name` | – | – |

## `SchemaEvolutionValidator.FieldSpec`

```text
static final record SchemaEvolutionValidator.FieldSpec
```

Feld eines Schemas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `type` | `String` | generischer Java-Typ |
| `required` | `boolean` | Pflichtfeld |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldSpec(String name, String type, boolean required)` | – | `name`<br>`type`<br>`required` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `boolean required()` | – | – | – | – |

## `SchemaEvolutionValidator.Snapshot`

```text
static final record SchemaEvolutionValidator.Snapshot
```

Schema-Snapshot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `recordName` | `String` | voll qualifizierter Record-Name |
| `compatibility` | `SchemaEvolutionValidator.Compatibility` | Modus |
| `fields` | `List<SchemaEvolutionValidator.FieldSpec>` | Felder in Deklarationsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(String recordName, SchemaEvolutionValidator.Compatibility compatibility, List<SchemaEvolutionValidator.FieldSpec> fields)` | Kopiert die Felder. | `recordName`<br>`compatibility`<br>`fields` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SchemaEvolutionValidator.Snapshot parse(String text)` | Parst die Textform (`record`, `compatibility`, `field <name> <typ> required\|optional`). | `text`: Text | Snapshot | `IllegalArgumentException`: bei Syntaxfehlern |
| `String format()` | Liefert die Textform. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String recordName()` | – | – | – | – |
| `SchemaEvolutionValidator.Compatibility compatibility()` | – | – | – | – |
| `List<SchemaEvolutionValidator.FieldSpec> fields()` | – | – | – | – |

## `SchemaMigrationChain`

```text
final class SchemaMigrationChain
```

Picks the shortest path over registered migration steps and applies it in memory (`#2303`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchemaMigrationChain()` | Creates an empty chain. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SchemaMigrationChain register(int from, int to, UnaryOperator<Map<String, Object>> transform)` | Registers a step. | `from`: source version<br>`to`: target version, greater than `from`<br>`transform`: rewrites the fields; untouched fields stay | this chain | – |
| `List<Integer> path(int from, int to)` | Versions passed on the shortest way. | `from`: version of the save<br>`to`: wanted version | versions including both ends | – |
| `Map<String, Object> migrate(Map<String, Object> fields, int from, int to)` | Migrates a save. | `fields`: fields of the save; not modified<br>`from`: version of the save<br>`to`: wanted version | migrated fields | – |

## `SchemaMigrationFuzzHarness`

```text
final class SchemaMigrationFuzzHarness
```

Generates random but valid old saves, including missing optional fields, and runs them through the migration chain to the newest schema (`#2318`). Field types: int, long, boolean, String.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> run(SchemaMigrationChain chain, SortedMap<Integer, SchemaEvolutionValidator.Snapshot> schemas, int saves, long seed)` | Fuzzes every version below the newest. | `chain`: migrations<br>`schemas`: schema per version<br>`saves`: number of generated saves<br>`seed`: seed | one line per broken save, empty if all migrate cleanly | – |

## `SchemaRegistryCompiler`

```text
final class SchemaRegistryCompiler extends AbstractProcessor
```

Annotation-Prozessor (`#2249`): erzeugt zur Compile-Zeit für jeden `SaveRecord`-Record einen reflektionsfreien `BinaryCodec`-Adapter `<Name>BinaryCodec` (Singleton `INSTANCE`) im selben Paket. Der Adapter ruft Accessoren und den kanonischen Konstruktor direkt auf – kein `java.lang.reflect`, kein `ObjectInputStream`, keine `MethodHandle`s; GraalVM Native Image braucht daher keine Reflection-Konfiguration. Zum Abschluss schreibt der Prozessor eine leere `{@value #REFLECT_CONFIG_RESOURCE}` und den Index `{@value #INDEX_RESOURCE}` (`Record=Codec` je Zeile). Unterstützte Komponententypen: alle Primitive, `String`, `byte[]` und andere `@SaveRecord`-Records. Aktivierung: `javac -processor de.swfdtf.state.SchemaRegistryCompiler`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAVE_RECORD_ANNOTATION` | `String` | `"de.swfdtf.state.SaveRecord"` | Voll qualifizierter Name von `SaveRecord`. |
| `REFLECT_CONFIG_RESOURCE` | `String` | `"META-INF/native-image/de.swfdtf/save-records/reflect-config.json"` | Native-Image-Reflection-Konfiguration (immer leeres Array). |
| `INDEX_RESOURCE` | `String` | `"META-INF/kagayaki/save-records.idx"` | Index der erzeugten Codecs. |
| `CODEC_SUFFIX` | `String` | `"BinaryCodec"` | Suffix der erzeugten Codec-Klassen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchemaRegistryCompiler()` | Erzeugt den Prozessor (Aufruf durch `javac`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SourceVersion getSupportedSourceVersion()` | – | – | – | – |
| `boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)` | – | `annotations`<br>`roundEnv` | – | – |
| `static String codecSimpleName(String qualifiedRecordName, String packageName)` | Name der Codec-Klasse eines Records ohne Paket (verschachtelte Records: `Outer_InnerBinaryCodec`). | `qualifiedRecordName`: voll qualifizierter Record-Name<br>`packageName`: Paketname (`""` für das Standardpaket) | einfacher Klassenname des Codecs | – |

## `SchemaRegistryDiffLinter`

```text
final class SchemaRegistryDiffLinter extends AbstractProcessor
```

Build check of `SaveRecord` classes against a ledger of all field ids ever released (`#2307`). Option `-Akagayaki.schemaLedger=<file>` with one line `<record> <id> <type>` per field, and `<record> <id> removed <type>` for a field that was dropped on purpose. `KSCHEMA001` duplicate id, `KSCHEMA002` type of a field changed, `KSCHEMA003` removed id used again with another type, `KSCHEMA004` field gone without a `removed` line, `KSCHEMA005` ledger unreadable.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchemaRegistryDiffLinter()` | Creates the processor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round)` | – | `annotations`<br>`round` | – | – |
| `static List<String> compare(String record, Map<Integer, String> fields, List<String> ledger)` | Compares one record with the ledger. | `record`: qualified record name<br>`fields`: type by field id as compiled now<br>`ledger`: ledger lines | problems | – |
| `Set<String> getSupportedAnnotationTypes()` | – | – | – | – |
| `Set<String> getSupportedOptions()` | – | – | – | – |
| `SourceVersion getSupportedSourceVersion()` | – | – | – | – |

## `ScriptContinuation`

```text
final record ScriptContinuation
```

Serialisierbare Coroutine-Continuations für Save/Load &amp; Rollback (`#1038`). Ein AST- und interpreterunabhängiger Schnappschuss aller laufenden `async`-Skripte eines Schedulers: je Coroutine Funktionsname, Zustand, Instruktionszeiger (Index des nächsten Ops der State-Machine), nächste Quellzeile, lokale Slots sowie die Warte-Beziehungen (`waiter`/`child`) — zusammen der gesamte asynchrone Ausführungsstack. Der Schnappschuss ist binär (`toBytes()`, Format `KCNT1`) und als JSON (`toJson()`) kodierbar; beide Formate sind verlustfrei (Gleitkommazahlen als rohe IEEE-754-Bits). Erlaubte Slot-Werte: `null`, `Boolean`, `Long`, `Double`, `String`, `UNIT`, `AdtValue` (Records/Enum-Varianten) und `CoroutineRef` (Verweis auf eine Coroutine desselben Schnappschusses). Erzeugt und angewendet wird der Schnappschuss im Paket `de.swfdtf.parser` (`CoroutineScheduler.capture()/restore(...)`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Tick-Zähler des Schedulers |
| `coroutines` | `List<ScriptContinuation.CoroutineState>` | alle erreichbaren Coroutines (IDs = Listenindex) |
| `active` | `List<Integer>` | IDs der registrierten Coroutines in Scheduler-Reihenfolge |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1262702164` | Magic des Binärformats (`"KCNT"`). |
| `VERSION` | `int` | `1` | Formatversion. |
| `UNIT` | `Object` | – | Platzhalter für den vJava-Wert `Unit`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptContinuation(long tick, List<ScriptContinuation.CoroutineState> coroutines, List<Integer> active)` | Kopiert die Listen. | `tick`: Tick<br>`coroutines`: Coroutines<br>`active`: aktive IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Kodiert den Schnappschuss binär (`KCNT1`, Big Endian). | – | Bytes | – |
| `static ScriptContinuation fromBytes(byte[] data)` | Dekodiert einen binären Schnappschuss. | `data`: Bytes aus `toBytes()` | Schnappschuss | `IllegalArgumentException`: bei falschem Format |
| `String toJson()` | Kodiert den Schnappschuss als JSON (Gleitkommazahlen zusätzlich als rohe Bits, verlustfrei). | – | JSON-Text | – |
| `static ScriptContinuation fromJson(String json)` | Dekodiert einen JSON-Schnappschuss. | `json`: JSON aus `toJson()` | Schnappschuss | `IllegalArgumentException`: bei falschem Format |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `List<ScriptContinuation.CoroutineState> coroutines()` | – | – | – | – |
| `List<Integer> active()` | – | – | – | – |

## `ScriptContinuation.AdtValue`

```text
static final record ScriptContinuation.AdtValue
```

Interpreterunabhängiger Record/Enum-Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | Art (z. B. `RECORD`, `ENUM_VARIANT`) |
| `typeName` | `String` | Typname |
| `ctorName` | `String` | Konstruktor-/Variantenname |
| `fieldNames` | `List<String>` | Feldnamen |
| `values` | `List<Object>` | Feldwerte (gleiche Regeln wie Slots) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdtValue(String kind, String typeName, String ctorName, List<String> fieldNames, List<Object> values)` | Validiert den Wert. | `kind`: Art<br>`typeName`: Typ<br>`ctorName`: Konstruktor<br>`fieldNames`: Felder<br>`values`: Werte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String typeName()` | – | – | – | – |
| `String ctorName()` | – | – | – | – |
| `List<String> fieldNames()` | – | – | – | – |
| `List<Object> values()` | – | – | – | – |

## `ScriptContinuation.CoroutineRef`

```text
static final record ScriptContinuation.CoroutineRef
```

Verweis auf eine Coroutine desselben Schnappschusses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Coroutine-ID (Index in `ScriptContinuation#coroutines()`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoroutineRef(int id)` | – | `id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |

## `ScriptContinuation.CoroutineState`

```text
static final record ScriptContinuation.CoroutineState
```

Zustand einer Coroutine.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `function` | `String` | qualifizierter Funktionsname (`modul::name`) |
| `state` | `int` | Zustandscode der State-Machine (interpreterdefiniert) |
| `programCounter` | `int` | Index des nächsten Ops |
| `line` | `int` | Quellzeile des nächsten Ops (`0` = unbekannt) |
| `sleepRemaining` | `double` | verbleibende Schlafzeit in Sekunden |
| `awaitPending` | `boolean` | `true`, wenn das Ergebnis eines `await` beim Fortsetzen zu speichern ist |
| `waiterId` | `int` | ID der auf diese Coroutine wartenden Coroutine oder `-1` |
| `childId` | `int` | ID der erwarteten Kind-Coroutine oder `-1` |
| `registered` | `boolean` | beim Scheduler registriert |
| `result` | `Object` | Rückgabewert (nur bei beendeten Coroutines) |
| `slots` | `List<Object>` | lokale Slots des Frames |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoroutineState(String function, int state, int programCounter, int line, double sleepRemaining, boolean awaitPending, int waiterId, int childId, boolean registered, Object result, List<Object> slots)` | Validiert und kopiert die Slots (`null`-Werte erlaubt). | `function`: Funktion<br>`state`: Zustand<br>`programCounter`: Programmzähler<br>`line`: Zeile<br>`sleepRemaining`: Schlafzeit<br>`awaitPending`: wartendes Await-Ergebnis<br>`waiterId`: Wartender<br>`childId`: Kind<br>`registered`: registriert<br>`result`: Ergebnis<br>`slots`: Slots | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String function()` | – | – | – | – |
| `int state()` | – | – | – | – |
| `int programCounter()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `double sleepRemaining()` | – | – | – | – |
| `boolean awaitPending()` | – | – | – | – |
| `int waiterId()` | – | – | – | – |
| `int childId()` | – | – | – | – |
| `boolean registered()` | – | – | – | – |
| `Object result()` | – | – | – | – |
| `List<Object> slots()` | – | – | – | – |

## `SealedSaveEnvelope`

```text
final class SealedSaveEnvelope
```

Encrypted save with a readable, authenticated metadata preamble (`#2283`) and precise failure codes (`#2284`). Layout: magic, key id, length of the `CrossSaveCipher` envelope, CRC32C of these twelve bytes, then the envelope. The metadata is the envelope header: readable without key, covered by the AEAD tag.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] seal(int keyId, byte[] key, byte[] metadata, byte[] payload)` | Encrypts a save. | `keyId`: id of the key<br>`key`: secret<br>`metadata`: readable metadata<br>`payload`: secret content | file bytes | – |
| `static byte[] peekMetadata(byte[] file)` | Reads the metadata without a key. It is only trustworthy after `open`. | `file`: file bytes | metadata | `SealedSaveEnvelope.OpenException`<br>`OpenException`: if the preamble or length is damaged |
| `static CrossSaveCipher.Opened open(byte[] file, int keyId, byte[] key)` | Decrypts a save. | `file`: file bytes<br>`keyId`: id of the given key<br>`key`: secret | metadata and payload | `SealedSaveEnvelope.OpenException`<br>`OpenException`: with the failure code |

## `SealedSaveEnvelope.Failure`

```text
static final enum SealedSaveEnvelope.Failure
```

Why a save could not be opened.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADER_CORRUPT` | Preamble damaged or foreign. |
| `AEAD_TAG_MISMATCH` | Content or metadata changed. |
| `TRUNCATED_STREAM` | File ends early. |
| `WRONG_KEY_ID` | Sealed with another key. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SealedSaveEnvelope.Failure[] values()` | – | – | – | – |
| `static SealedSaveEnvelope.Failure valueOf(String name)` | – | `name` | – | – |

## `SealedSaveEnvelope.OpenException`

```text
static final class SealedSaveEnvelope.OpenException extends Exception
```

Failure with its code.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SealedSaveEnvelope.Failure failure()` | The code. | – | failure | – |

## `SeasonalEventTimeLockFlag`

```text
final class SeasonalEventTimeLockFlag
```

Unlocks a timed bonus only from a server-signed token; the local clock is never read (`#2367`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SeasonalEventTimeLockFlag.Token sign(PrivateKey key, String eventId, Instant opens, Instant closes, Instant serverTime)` | Server side: issues a token. | `key`: server key<br>`eventId`: event<br>`opens`: start<br>`closes`: end<br>`serverTime`: now on the server | signed token | `InvalidKeyException`: for a foreign key type |
| `static boolean unlocked(PublicKey serverKey, String eventId, SeasonalEventTimeLockFlag.Token token)` | Game side. | `serverKey`: trusted key<br>`eventId`: event the scene belongs to<br>`token`: stored token, may be `null` | `true` if the token is genuine and was issued inside its window | – |

## `SeasonalEventTimeLockFlag.Token`

```text
static final record SeasonalEventTimeLockFlag.Token
```

Server statement.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `eventId` | `String` | event |
| `opens` | `Instant` | start of the window |
| `closes` | `Instant` | end of the window |
| `serverTime` | `Instant` | server time when signing |
| `signature` | `byte[]` | Ed25519 over the other fields |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(String eventId, Instant opens, Instant closes, Instant serverTime, byte[] signature)` | – | `eventId`<br>`opens`<br>`closes`<br>`serverTime`<br>`signature` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String eventId()` | – | – | – | – |
| `Instant opens()` | – | – | – | – |
| `Instant closes()` | – | – | – | – |
| `Instant serverTime()` | – | – | – | – |
| `byte[] signature()` | – | – | – | – |

## `SegmentDirectoryContainer`

```text
final class SegmentDirectoryContainer
```

Save file made of typed segments with a directory at a fixed place at the end (`#2305`). Each segment has its own SHA-256, so it can be verified alone, and damage to an optional segment does not cost the save (`#2308`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] write(Map<String, byte[]> segments)` | Builds a file. | `segments`: four-letter type to payload, for example `STAT` | file bytes: payloads, directory, entry count, magic | – |
| `static SegmentDirectoryContainer open(byte[] data)` | Reads the directory without touching the payloads. | `data`: file bytes | container | `IllegalArgumentException`: if the directory is missing or inconsistent |
| `Optional<byte[]> segment(String type)` | Reads one verified segment. | `type`: four-letter type | payload, empty if the segment is missing or damaged | – |
| `byte[] thumbnail()` | The thumbnail for the save list (`#2308`). | – | `THMB` segment, or a grey placeholder image if it is missing or damaged | – |
| `byte[] require(String type)` | Reads a segment the game cannot do without. | `type`: four-letter type | payload | `IllegalStateException`: if it is missing or damaged |

## `SegmentedAeadStream`

```text
final class SegmentedAeadStream
```

Segmentierte AEAD-Verschlüsselung großer Save-Streams (`#2242`, STREAM-Konstruktion). Der Klartext wird in 64-KiB-Chunks zerlegt. Jeder Chunk erhält einen eigenen Schlüssel (`HKDF-SHA256(Master, Stream-Salt, "KAGAYAKI/segaead/v1" | Index)`, Rekeying je Chunk) und wird mit ChaCha20-Poly1305 versiegelt; das AAD enthält den fortlaufenden Chunk-Index (64 Bit) und das Last-Chunk-Flag. Vertauschte, fehlende oder abgeschnittene Chunks scheitern daher beim ersten betroffenen Chunk mit `StreamTamperException`, bevor dessen Klartext ausgeliefert wird. Format: `"KSEG" | Version 1 | 32-Byte-Salt | Chunk*`; jeder Chunk ist `Klartextlänge + 16` Bytes, alle außer dem letzten haben exakt 64 KiB Klartext; der letzte darf leer sein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHUNK_SIZE` | `int` | `65536` | Klartextgröße eines Chunks. |
| `TAG_LENGTH` | `int` | `16` | Länge des Poly1305-Tags. |
| `HEADER_LENGTH` | `int` | `37` | Länge des Stream-Headers. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OutputStream encrypting(OutputStream sink, byte[] masterKey)` | Öffnet einen verschlüsselnden Stream; `OutputStream#close()` schreibt den letzten Chunk. | `sink`: Ziel (wird beim Schließen mitgeschlossen)<br>`masterKey`: 32-Byte-Schlüssel | verschlüsselnder Stream | `IOException`: beim Schreiben des Headers |
| `static InputStream decrypting(InputStream source, byte[] masterKey)` | Öffnet einen entschlüsselnden Stream. | `source`: Quelle (wird beim Schließen mitgeschlossen)<br>`masterKey`: 32-Byte-Schlüssel | entschlüsselnder Stream; Lesefehler durch Manipulation als `StreamTamperException` | – |

## `SelectiveSlotSyncFilter`

```text
final class SelectiveSlotSyncFilter
```

Decides which save slots may be synced: no developer-tainted, ephemeral or glob-excluded ones (`#2281`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectiveSlotSyncFilter(List<String> excludeGlobs)` | Creates a filter. | `excludeGlobs`: patterns on the slot id with `*` and `?`, for example `debug-*` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean mayUpload(String slotId, Map<String, ?> variables)` | Tests a slot. | `slotId`: slot id<br>`variables`: slot variables | `true` if the slot may be uploaded | – |

## `SessionState`

```text
final class SessionState
```

Tier 1 transient runtime session state (never written directly to save files as-is). Tracks the current play session start timestamp, accumulated active playtime in seconds, active save slot identifier, most recent auto-save timestamp, and transient boolean flags.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionState()` | Creates a new `SessionState` starting at `Instant#now()` with zero playtime. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void updatePlaytime(double dt)` | Advances accumulated playtime by `dt` seconds when `dt` is finite and positive. | `dt`: elapsed frame delta in seconds | – | – |
| `void setFlag(String key, boolean value)` | Sets or clears a transient boolean session flag. | `key`: flag identifier (must not be `null`)<br>`value`: boolean flag value | – | – |
| `boolean getFlag(String key)` | Returns the boolean value of `key`, or `false` if unset. | `key`: flag identifier (must not be `null`) | flag value or `false` | – |
| `boolean getFlag(String key, boolean defaultValue)` | Returns the boolean value of `key`, or `defaultValue` if unset. | `key`: flag identifier (must not be `null`)<br>`defaultValue`: fallback value | stored flag value or `defaultValue` | – |
| `boolean hasFlag(String key)` | Returns whether `key` is present in session flags. | `key`: flag identifier (must not be `null`) | `true` if set | – |
| `Boolean removeFlag(String key)` | Removes a single transient flag if present. | `key`: flag identifier (must not be `null`) | previous flag value or `null` | – |
| `Map<String, Boolean> getSessionFlags()` | Returns an immutable snapshot of all transient session flags. | – | unmodifiable copy of session flags | – |
| `Instant getSessionStartTime()` | Returns the session start timestamp. | – | timestamp when the current session started or was reset | – |
| `void setSessionStartTime(Instant sessionStartTime)` | Sets the session start timestamp. | `sessionStartTime`: session start timestamp (must not be `null`) | – | – |
| `double getPlaytimeSeconds()` | Returns the accumulated playtime in seconds. | – | accumulated playtime in seconds | – |
| `void setPlaytimeSeconds(double playtimeSeconds)` | Sets accumulated playtime in seconds (for example when loading a save slot). | `playtimeSeconds`: playtime in seconds (`>= 0` and finite) | – | – |
| `String getActiveSaveSlotId()` | Returns the currently active save slot identifier. | – | identifier of the currently active save slot, or `null` if unsaved | – |
| `void setActiveSaveSlotId(String activeSaveSlotId)` | Updates the currently active save slot identifier. | `activeSaveSlotId`: save slot identifier (nullable) | – | – |
| `Instant getLastAutoSaveTime()` | Returns the timestamp of the most recent auto-save. | – | timestamp of the most recent auto-save, or `null` if none in this session | – |
| `void setLastAutoSaveTime(Instant lastAutoSaveTime)` | Updates the most recent auto-save timestamp. | `lastAutoSaveTime`: timestamp of last auto-save (nullable) | – | – |
| `void markAutoSaved()` | Records `Instant#now()` as the most recent auto-save time. | – | – | – |
| `void reset()` | Resets all session timers, active slot reference, and flags for a fresh game session. | – | – | – |

## `ShadowSimulationDesyncDetector`

```text
final class ShadowSimulationDesyncDetector<I>
```

Debug check that runs every tick a second time on an isolated clone and compares both states right away (`#2323`). Values have to be the immutable types of `KStateV2Codec`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShadowSimulationDesyncDetector(Map<String, ?> initial, BiConsumer<Map<String, Object>, I> step)` | Starts both copies from the same state. | `initial`: start state<br>`step`: simulation of one tick | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OptionalLong tick(I input)` | Advances one tick. | `input`: input of the tick | number of this tick if the copies now differ, otherwise empty | – |
| `Map<String, Object> state()` | State of the main copy. | – | copy | – |

## `ShamirSecretSharing`

```text
final class ShamirSecretSharing
```

Splits a key into `n` fragments over GF(256), any `k` of which restore it (`#2321`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ShamirSecretSharing.Share> split(byte[] secret, int k, int n, Random random)` | Splits a secret. | `secret`: secret<br>`k`: fragments needed, at least 2<br>`n`: fragments created, at most 255<br>`random`: coefficient source; use `java.security.SecureRandom` outside tests | fragments | – |
| `static byte[] combine(List<ShamirSecretSharing.Share> shares)` | Restores the secret from at least `k` different fragments. Fewer give a wrong result. | `shares`: fragments | secret | – |

## `ShamirSecretSharing.Share`

```text
static final record ShamirSecretSharing.Share
```

One fragment.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | point, 1 to 255 |
| `data` | `byte[]` | one byte per secret byte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Share(int x, byte[] data)` | – | `x`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `SiblingChoicePreview`

```text
final class SiblingChoicePreview
```

Tooltip lines for a branch point in the flowchart: seen options in plain text, others masked (`#2267`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> lines(BranchingTimelineStore timeline, ContentHash node, String menuId, List<String> options, String mask)` | Lists the options of a menu at one node. | `timeline`: store holding the visited branches<br>`node`: branch point<br>`menuId`: menu shown there<br>`options`: all option texts of the menu<br>`mask`: text for options never taken, for example `"???"` | one line per option, in menu order | – |

## `SignalBinding`

```text
final class SignalBinding
```

Bindung eines `SignalNode` an eine Senke, typischerweise eine `UiNode`-Eigenschaft (`#1824`). Zählt ihre Aufrufe, damit gezielte Aktualisierung prüfbar ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SignalNode source()` | Liefert den gebundenen Knoten. | – | Quelle | – |
| `long invocations()` | Liefert die Anzahl der Aufrufe (inkl. des initialen Abgleichs). | – | Aufrufe | – |
| `boolean isDisposed()` | Liefert, ob die Bindung gelöst wurde. | – | `true` nach `dispose()` | – |
| `void dispose()` | Löst die Bindung. | – | – | – |

## `SignalBinding.Sink`

```text
static interface SignalBinding.Sink
```

Empfänger von Wertänderungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onSignal(SignalNode node)` | Wird mit dem geänderten Knoten aufgerufen. | `node`: Knoten (Wert über `SignalNode#getDouble()`/`SignalNode#getValue()`) | – | – |

## `SignalGraph`

```text
final class SignalGraph
```

Gerichteter azyklischer Abhängigkeitsgraph für reaktives Data-Binding (`#1824`). Knoten werden in Erzeugungsreihenfolge registriert; da ein `ComputedSignal` nur bereits existierende Knoten als Abhängigkeiten annimmt, ist der Graph per Konstruktion azyklisch und die Registrierungsreihenfolge eine topologische Ordnung. Ändert sich eine Quelle, landet sie in einer Min-Heap-Warteschlange (Schlüssel: topologischer Index). Beim Abarbeiten wird jeder Knoten höchstens einmal neu berechnet; nur bei tatsächlicher Wertänderung werden seine Bindings benachrichtigt und seine direkten Abhängigen eingereiht (gezielte Dirty-Propagation, glitch-frei). Warteschlange und Eingabepuffer sind vorab allokiert: im Steady-State entstehen keine Heap-Allokationen. Nicht thread-sicher; gedacht für den Update-Thread der Engine.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SignalGraph()` | Erzeugt einen leeren Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiSignal signal(String name, double initial)` | Erzeugt ein Quell-Signal. | `name`: Name<br>`initial`: Startwert | Signal | – |
| `UiSignal signalOf(String name, Object initial)` | Erzeugt ein Quell-Signal mit Objektwert. | `name`: Name<br>`initial`: Startwert oder `null` | Signal | – |
| `ComputedSignal computed(String name, ComputedSignal.Computation computation, SignalNode... dependencies)` | Erzeugt ein abgeleitetes Signal. | `name`: Name<br>`computation`: Berechnung<br>`dependencies`: Abhängigkeiten (müssen zu diesem Graphen gehören) | abgeleitetes Signal | `IllegalArgumentException`: bei Knoten eines fremden Graphen |
| `void batch(Runnable changes)` | Führt mehrere Änderungen gebündelt aus; propagiert wird erst am Ende (jeder Knoten höchstens einmal). | `changes`: Änderungen | – | – |
| `int size()` | Liefert die Anzahl der Knoten. | – | Knotenanzahl | – |
| `long propagations()` | Liefert die Anzahl verarbeiteter Knoten-Neuberechnungen seit Erzeugung. | – | Propagationsschritte | – |

## `SignalNode`

```text
abstract class SignalNode
```

Knoten im reaktiven Signal-Graphen (`#1824`): Basis von `UiSignal` (Quelle) und `ComputedSignal` (abgeleitet). Ein Knoten kennt seine direkten Abhängigen und Bindings; Änderungen werden von `SignalGraph` in topologischer Reihenfolge und nur entlang tatsächlich geänderter Werte propagiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Diagnosenamen (bei Store-Signalen der Pfad). | – | Name | – |
| `SignalGraph graph()` | Liefert den Graphen. | – | Graph | – |
| `double getDouble()` | Liefert den numerischen Wert (`NaN`, falls der Objektwert keine Zahl/kein Boolean ist). | – | Wert | – |
| `Object getValue()` | Liefert den Objektwert (bei `ComputedSignal` immer `null`). | – | Objektwert | – |
| `int dependentCount()` | Liefert die Anzahl direkter Abhängiger. | – | Anzahl | – |
| `int bindingCount()` | Liefert die Anzahl aktiver Bindings. | – | Anzahl | – |
| `SignalBinding bind(SignalBinding.Sink sink)` | Bindet eine Senke (z. B. eine `UiNode`-Eigenschaft) an diesen Knoten; sie wird sofort einmal mit dem aktuellen Wert und danach bei jeder tatsächlichen Wertänderung aufgerufen. | `sink`: Senke | Binding-Handle | – |
| `String toString()` | – | – | – | – |

## `SignalStateStore`

```text
final class SignalStateStore implements StateStore
```

`StateStore`-Dekorator, der einzelne State-Pfade als `UiSignal` in einem `SignalGraph` veröffentlicht (`#1824`, MVVM-Data-Binding). Schreibzugriffe über `set(String, Object)` gehen an den Delegate und aktualisieren – falls für den Pfad ein Signal existiert – genau dieses Signal; die Propagation erreicht nur die davon abhängigen `ComputedSignal`s und Bindings. Pfad-Lookup und Propagation sind im Steady-State allokationsfrei (vorausgesetzt, der Delegate alloziert beim Überschreiben eines vorhandenen Schlüssels nicht, wie `SimpleStateStore`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SignalStateStore(StateStore delegate)` | Erzeugt den Dekorator mit eigenem Graphen. | `delegate`: dekorierter Store | – |
| `SignalStateStore(StateStore delegate, SignalGraph graph)` | Erzeugt den Dekorator auf einem vorhandenen Graphen. | `delegate`: dekorierter Store<br>`graph`: Signal-Graph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SignalGraph graph()` | Liefert den Signal-Graphen. | – | Graph | – |
| `StateStore delegate()` | Liefert den dekorierten Store. | – | Delegate | – |
| `UiSignal signal(String path)` | Liefert (und erzeugt beim ersten Zugriff) das Signal eines State-Pfades. | `path`: State-Pfad, z. B. `"player.hp"` | Signal mit dem aktuellen Wert | – |
| `Set<String> observedPaths()` | Liefert die Pfade, für die Signale existieren. | – | beobachtete Pfade | – |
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

## `SimplePersistentAccess`

```text
class SimplePersistentAccess implements PersistentAccess
```

In-memory implementation of `PersistentAccess` used by M3 runtime and unit tests before disk-backed M4 `PersistentState` is wired in.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimplePersistentAccess()` | Creates a new empty in-memory `SimplePersistentAccess` store. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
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
| `Set<String> getReadLines()` | Returns an immutable copy of all read dialogue line identifiers (`#2225`). | – | immutable copy of all read dialogue line identifiers | – |
| `Map<String, Object> getDataSnapshot()` | Returns an immutable copy of all custom persistent key-value pairs (`#2225`). | – | immutable copy of all custom persistent key-value pairs | – |

## `SimpleStateStore`

```text
class SimpleStateStore implements StateStore
```

Lightweight thread-safe in-memory `StateStore` implementation used during M3 script execution and standalone unit tests prior to attaching full M4 `RevertableStateStore`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimpleStateStore()` | Creates a new empty in-memory `SimpleStateStore`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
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
| `void resetRollbackBlock()` | Resets the rollback-blocked flag (used when starting a new session or test). | – | – | – |
| `void clear()` | – | – | – | – |

## `SkeletonPoseSnapshot`

```text
final record SkeletonPoseSnapshot
```

Momentaufnahme einer Skelett-Pose für das Savegame (`#1107`): lokale Knochenwinkel, aktive IK-Ziele mit Gewicht und die Geschwindigkeiten der Spring-Bones. Alle Gleitkommawerte werden als rohe IEEE-754-Bits kodiert, damit eine Wiederherstellung bitgenau ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Simulationstick der Aufnahme |
| `localAngles` | `float[]` | lokale Knochenwinkel in Radiant |
| `ikTargets` | `SkeletonPoseSnapshot.IkTarget[]` | aktive IK-Ziele |
| `springVelocities` | `float[]` | Geschwindigkeiten der Spring-Bones |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263555377` | Format-Magic des Binärformats (`"KPS1"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkeletonPoseSnapshot(long tick, float[] localAngles, SkeletonPoseSnapshot.IkTarget[] ikTargets, float[] springVelocities)` | Validiert die Momentaufnahme und kopiert die Arrays. | `tick`: Simulationstick<br>`localAngles`: lokale Knochenwinkel<br>`ikTargets`: aktive IK-Ziele<br>`springVelocities`: Spring-Bone-Geschwindigkeiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean sameBits(SkeletonPoseSnapshot other)` | Prüft bitgenaue Gleichheit aller Komponenten (auch `NaN` und `-0.0` werden unterschieden). | `other`: Vergleichsobjekt | `true`, wenn alle Werte identische Bits besitzen | – |
| `byte[] encode()` | Kodiert die Momentaufnahme in ein Big-Endian-Binärformat. | – | kodierte Bytes | – |
| `static SkeletonPoseSnapshot decode(byte[] data)` | Dekodiert eine mit `encode()` erzeugte Momentaufnahme. | `data`: kodierte Bytes | wiederhergestellte Momentaufnahme | `IllegalArgumentException`: bei falschem Magic |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `float[] localAngles()` | – | – | – | – |
| `SkeletonPoseSnapshot.IkTarget[] ikTargets()` | – | – | – | – |
| `float[] springVelocities()` | – | – | – | – |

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
